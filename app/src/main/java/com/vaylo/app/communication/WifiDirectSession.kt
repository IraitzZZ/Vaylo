package com.vaylo.app.communication

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pManager
import android.os.Handler
import android.os.Looper
import java.io.Closeable
import java.net.InetAddress

internal enum class NearbyStatus(val active: Boolean = false) {
    Idle,
    Starting(true),
    Discovering(true),
    Pairing(true),
    Opening(true),
    Connected(true),
    Closing(true),
    PermissionDenied,
    Unsupported,
    WifiOff,
    LocationOff,
    ExistingGroup,
    Busy,
    DiscoveryFailed,
    SearchFinished,
    ConnectionFailed,
    Cancelled,
    Disconnected,
    LinkLost,
}

internal data class NearbyPeer(val id: String, val name: String)

internal data class NearbyState(
    val status: NearbyStatus = NearbyStatus.Idle,
    val peers: List<NearbyPeer> = emptyList(),
    val messages: List<RideMessage> = emptyList(),
    val received: String? = null,
    val sending: Boolean = false,
    val sent: Boolean = false,
)

// Platform callbacks, controls and state updates all run on the main looper.
internal class WifiDirectSession(
    context: Context,
    private val publish: (NearbyState) -> Unit,
) : Closeable {
    private val app = context.applicationContext
    private val manager = app.getSystemService(WifiP2pManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var channel: WifiP2pManager.Channel? = null
    private var link: PeerTextLink? = null
    private var deadline: Runnable? = null
    private var canFormGroup = false
    private var registered = false
    private var disposed = false
    private var state = NearbyState()
        set(value) {
            field = value
            if (!disposed) publish(value)
        }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val wifi = manager ?: return
            val current = channel ?: return
            whileActive(current) {
                when (intent.action) {
                    WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                        wifi.requestP2pState(current) { p2pState ->
                            whileActive(current) {
                                if (p2pState != WifiP2pManager.WIFI_P2P_STATE_ENABLED) {
                                    finish(NearbyStatus.WifiOff)
                                }
                            }
                        }
                    }
                    WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> readPeers(wifi, current)
                    WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                        if (canFormGroup) readConnection(wifi, current)
                    }
                }
            }
        }
    }

    fun discover() {
        if (disposed || state.status.active) return
        val wifi = manager
        when {
            wifi == null || !app.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT) ->
                state = NearbyState(NearbyStatus.Unsupported)
            !hasPermission() -> permissionDenied()
            app.getSystemService(LocationManager::class.java)?.isLocationEnabled != true ->
                state = NearbyState(NearbyStatus.LocationOff)
            else -> start(wifi)
        }
    }

    fun permissionDenied() {
        if (!disposed && !state.status.active) state = NearbyState(NearbyStatus.PermissionDenied)
    }

    fun connect(peer: NearbyPeer) {
        val wifi = manager ?: return
        val current = channel ?: return
        if (state.status != NearbyStatus.Discovering || peer !in state.peers) return
        val config = WifiP2pConfig().apply { deviceAddress = peer.id }
        state = NearbyState(NearbyStatus.Pairing)
        expireAfter(45_000, NearbyStatus.ConnectionFailed)
        whileActive(current) {
            if (app.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED) {
                finish(NearbyStatus.PermissionDenied)
                return@whileActive
            }
            wifi.connect(current, config, action { failure ->
                whileActive(current) {
                    if (state.status == NearbyStatus.Pairing) {
                        if (failure == null) readConnection(wifi, current)
                        else if (failure == WifiP2pManager.BUSY) finish(NearbyStatus.Busy)
                        else finish(NearbyStatus.ConnectionFailed)
                    }
                }
            })
        }
    }

    fun send(message: String) {
        if (state.status != NearbyStatus.Connected || state.sending || message.isBlank()) return
        if (link?.send(message) == true) state = state.copy(
            sending = true, sent = false,
            messages = state.messages.appendMessage(RideMessage(message, "Tú", false)),
        )
    }

    fun clearHistory() {
        state = state.copy(messages = emptyList(), received = null)
    }

    fun stop() {
        when (state.status) {
            NearbyStatus.Connected -> finish(NearbyStatus.Disconnected)
            NearbyStatus.Starting, NearbyStatus.Discovering, NearbyStatus.Pairing, NearbyStatus.Opening ->
                finish(NearbyStatus.Cancelled)
            else -> Unit
        }
    }

    override fun close() {
        disposed = true
        finish(NearbyStatus.Cancelled)
    }

    private fun start(wifi: WifiP2pManager) {
        state = NearbyState(NearbyStatus.Starting)
        try {
            var initialized: WifiP2pManager.Channel? = null
            val current = wifi.initialize(app, Looper.getMainLooper()) {
                if (initialized != null && channel === initialized && state.status != NearbyStatus.Closing) {
                    finish(NearbyStatus.LinkLost, cleanGroup = false)
                }
            }
            if (current == null) {
                finish(NearbyStatus.DiscoveryFailed)
                return
            }
            initialized = current
            channel = current
            val filter = IntentFilter().apply {
                addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            }
            // These system notifications only trigger fresh queries to WifiP2pManager.
            app.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            registered = true
            expireAfter(8_000, NearbyStatus.DiscoveryFailed)
            wifi.requestP2pState(current) { p2pState ->
                whileActive(current) {
                    if (p2pState == WifiP2pManager.WIFI_P2P_STATE_ENABLED) checkInitialGroup(wifi, current)
                    else finish(NearbyStatus.WifiOff)
                }
            }
        } catch (_: SecurityException) {
            finish(NearbyStatus.PermissionDenied)
        }
    }

    private fun checkInitialGroup(wifi: WifiP2pManager, current: WifiP2pManager.Channel) {
        wifi.requestConnectionInfo(current) { info ->
            whileActive(current) {
                if (info?.groupFormed == true) {
                    finish(NearbyStatus.ExistingGroup)
                    return@whileActive
                }
                canFormGroup = true
                state = NearbyState(NearbyStatus.Discovering)
                expireAfter(75_000, NearbyStatus.SearchFinished)
                if (app.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED) {
                    finish(NearbyStatus.PermissionDenied)
                    return@whileActive
                }
                wifi.discoverPeers(current, action { failure ->
                    whileActive(current) {
                        if (state.status == NearbyStatus.Discovering) {
                            when (failure) {
                                null -> readPeers(wifi, current)
                                WifiP2pManager.BUSY -> finish(NearbyStatus.Busy)
                                else -> finish(NearbyStatus.DiscoveryFailed)
                            }
                        }
                    }
                })
            }
        }
    }

    private fun readPeers(wifi: WifiP2pManager, current: WifiP2pManager.Channel) {
        if (state.status != NearbyStatus.Discovering) return
        if (app.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED) {
            finish(NearbyStatus.PermissionDenied)
            return
        }
        wifi.requestPeers(current) { peers ->
            whileActive(current) {
                if (state.status != NearbyStatus.Discovering) return@whileActive
                state = state.copy(peers = peers.deviceList
                    .filter { it.status == WifiP2pDevice.AVAILABLE || it.status == WifiP2pDevice.INVITED }
                    .mapNotNull { peer ->
                        peer.deviceAddress?.takeIf(String::isNotBlank)?.let { address ->
                            NearbyPeer(address, peer.deviceName.orEmpty())
                        }
                    }
                    .sortedBy { it.name })
            }
        }
    }

    private fun readConnection(wifi: WifiP2pManager, current: WifiP2pManager.Channel) {
        wifi.requestConnectionInfo(current) { info ->
            whileActive(current) {
                if (info?.groupFormed != true) {
                    if (state.status == NearbyStatus.Opening || state.status == NearbyStatus.Connected) {
                        finish(NearbyStatus.LinkLost)
                    }
                    return@whileActive
                }
                if (state.status != NearbyStatus.Discovering && state.status != NearbyStatus.Pairing) return@whileActive
                state = NearbyState(NearbyStatus.Opening)
                expireAfter(33_000, NearbyStatus.ConnectionFailed)
                wifi.stopPeerDiscovery(current, null)
                if (app.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED) {
                    finish(NearbyStatus.PermissionDenied)
                    return@whileActive
                }
                wifi.requestGroupInfo(current) { group ->
                    whileActive(current) groupInfo@{
                        if (state.status != NearbyStatus.Opening) return@groupInfo
                        val interfaceName = group?.getInterface()
                        if (interfaceName.isNullOrBlank()) finish(NearbyStatus.ConnectionFailed)
                        else openLink(interfaceName, info.isGroupOwner, info.groupOwnerAddress)
                    }
                }
            }
        }
    }

    private fun openLink(interfaceName: String, owner: Boolean, ownerAddress: InetAddress?) {
        lateinit var transport: PeerTextLink
        // Drain bursts in order while bounding work queued by a remote peer.
        val inbox = ArrayDeque<RideMessage>()
        val deliverMessages = Runnable {
            val batch = synchronized(inbox) { inbox.toList().also { inbox.clear() } }
            if (link === transport && batch.isNotEmpty()) state = state.copy(
                received = batch.last().text,
                messages = (state.messages + batch).takeLast(50),
            )
        }
        transport = PeerTextLink(
            interfaceName, owner, ownerAddress,
            onConnected = {
                main.post {
                    if (link === transport) {
                        clearDeadline()
                        state = NearbyState(NearbyStatus.Connected)
                    }
                }
            },
            onReceived = { message ->
                synchronized(inbox) {
                    if (inbox.isEmpty()) main.post(deliverMessages)
                    if (inbox.size == 50) inbox.removeFirst()
                    inbox.addLast(RideMessage(message, "Wi-Fi Direct", true))
                }
            },
            onSent = {
                main.post { if (link === transport) state = state.copy(sending = false, sent = true) }
            },
            onClosed = {
                main.post {
                    if (link === transport) {
                        val wasConnected = state.status == NearbyStatus.Connected
                        finish(if (wasConnected) NearbyStatus.LinkLost else NearbyStatus.ConnectionFailed)
                    }
                }
            },
        )
        link = transport
        transport.start()
    }

    private fun finish(result: NearbyStatus, cleanGroup: Boolean = canFormGroup) {
        if (state.status == NearbyStatus.Closing) return
        val hasNegotiation = state.status == NearbyStatus.Pairing ||
            state.status == NearbyStatus.Opening || state.status == NearbyStatus.Connected
        clearDeadline()
        link?.close()
        link = null
        canFormGroup = false
        val current = channel
        val wifi = manager
        if (current == null || wifi == null || !cleanGroup || !hasPermission()) {
            releaseChannel(result)
            return
        }

        state = NearbyState(NearbyStatus.Closing)
        fun done() {
            if (channel === current) releaseChannel(result)
        }
        deadline = Runnable { done() }.also { main.postDelayed(it, 4_000) }
        // Stop negotiation first. A group can already have formed while cancellation was in flight.
        try {
            wifi.stopPeerDiscovery(current, null)
            if (!hasNegotiation) {
                done()
                return
            }
            wifi.cancelConnect(current, action {
                if (channel !== current) return@action
                try {
                    wifi.requestConnectionInfo(current) { info ->
                        if (channel !== current) return@requestConnectionInfo
                        try {
                            if (info?.groupFormed == true) wifi.removeGroup(current, action { done() })
                            else done()
                        } catch (_: SecurityException) {
                            done()
                        }
                    }
                } catch (_: SecurityException) {
                    done()
                }
            })
        } catch (_: SecurityException) {
            done()
        }
    }

    private fun releaseChannel(result: NearbyStatus) {
        clearDeadline()
        if (registered) {
            app.unregisterReceiver(receiver)
            registered = false
        }
        val current = channel
        channel = null
        current?.close()
        state = NearbyState(result)
    }

    private fun whileActive(current: WifiP2pManager.Channel, block: () -> Unit) {
        if (disposed || channel !== current || state.status == NearbyStatus.Closing) return
        try {
            block()
        } catch (_: SecurityException) {
            finish(NearbyStatus.PermissionDenied)
        }
    }

    private fun hasPermission() =
        app.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED

    private fun expireAfter(delayMs: Long, status: NearbyStatus) {
        clearDeadline()
        deadline = Runnable { finish(status) }.also { main.postDelayed(it, delayMs) }
    }

    private fun clearDeadline() {
        deadline?.let(main::removeCallbacks)
        deadline = null
    }

    private fun action(result: (Int?) -> Unit) = object : WifiP2pManager.ActionListener {
        override fun onSuccess() = result(null)
        override fun onFailure(reason: Int) = result(reason)
    }
}
