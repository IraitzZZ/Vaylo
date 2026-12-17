package com.vaylo.app.communication.mesh

import com.vaylo.app.communication.RideMessage
import com.vaylo.app.communication.appendMessage
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import com.vaylo.app.communication.voice.VoiceFrame
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

internal enum class ClusterStatus(val active: Boolean = false) {
    Idle, Starting(true), Searching(true), Ready(true), Unavailable, PermissionDenied, Failed,
}

internal enum class NeighborStatus { Found, Connecting, Verify, AwaitingPeer, Connected, Disconnected }

internal data class MeshNeighbor(
    val endpoint: String,
    val name: String,
    val status: NeighborStatus,
    val code: String? = null,
    val discovered: Boolean = false,
) {
    val canConnect get() = discovered && (status == NeighborStatus.Found || status == NeighborStatus.Disconnected)
}

internal data class ObservedRoute(val origin: String, val via: MeshNeighbor, val hops: Int, val observedAt: Long = System.currentTimeMillis())

internal data class ClusterState(
    val status: ClusterStatus = ClusterStatus.Idle,
    val alias: String = "",
    val neighbors: List<MeshNeighbor> = emptyList(),
    val messages: List<RideMessage> = emptyList(),
    val routes: List<RouteTransfer> = emptyList(),
    val lastMessage: MeshMessage? = null,
    val route: ObservedRoute? = null,
    val transferFailed: Boolean = false,
    val atCapacity: Boolean = false,
    val invitation: GroupInvite? = null,
)

// Compose renders snapshots. Nearby callbacks and relay decisions are serialized on the main looper.
internal class ClusterSession(context: Context, private val publish: (ClusterState) -> Unit) {
    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val voiceMain = Handler(Looper.getMainLooper())
    private var epoch = 0
    private var client: ConnectionsClient? = null
    private var relay: MeshRelay? = null
    var participant: UUID? = null
        private set
    var voiceReceiver: ((String, VoiceFrame) -> Unit)? = null
    var voicePresenceObserver: ((VoiceFrame) -> Unit)? = null
    private val pendingVoiceInput = AtomicInteger()
    private val voiceTransfers = mutableMapOf<Long, VoiceTransfer>()
    private val pendingAttempts = mutableMapOf<String, Any>()
    private val inviteProofs = mutableMapOf<String, InviteProof>()
    private val inviteRequests = mutableMapOf<String, Int>()
    private var state = ClusterState()
        set(value) {
            field = value
            publish(value)
        }

    fun start(invitation: GroupInvite? = null) {
        if (state.status.active) return
        if (GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(app) != ConnectionResult.SUCCESS) {
            state = ClusterState(ClusterStatus.Unavailable)
            return
        }
        if (permissions.any { app.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) {
            permissionDenied()
            return
        }

        val run = ++epoch
        val sender = UUID.randomUUID()
        participant = sender
        val alias = meshAlias(sender)
        val nearby = Nearby.getConnectionsClient(app)
        // Keep discovery compatible across builds with different application IDs.
        val service = if (invitation == null) "com.vaylo.app.mesh.v1"
            else "com.vaylo.app.invite.v1.${invitation.serviceSuffix()}"
        client = nearby
        relay = MeshRelay(sender) { neighbors, message ->
            nearby.sendPayload(neighbors, Payload.fromBytes(message.encode()))
                .addOnFailureListener { inSession(run) { state = state.copy(transferFailed = true) } }
        }
        state = ClusterState(ClusterStatus.Starting, alias, invitation = invitation)
        nearby.startAdvertising(
            alias, service, lifecycle(run, nearby),
            AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build(),
        ).addOnSuccessListener {
            inSession(run) {
                nearby.startDiscovery(
                    service, discovery(run),
                    DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build(),
                ).addOnSuccessListener {
                    inSession(run) {
                        state = state.copy(status = ClusterStatus.Searching)
                        main.postDelayed({
                            if (epoch == run) {
                                nearby.stopDiscovery()
                                state = state.copy(status = ClusterStatus.Ready)
                            }
                        }, 60_000)
                    }
                }.addOnFailureListener { inSession(run) { stop(ClusterStatus.Failed) } }
            }
        }.addOnFailureListener { inSession(run) { stop(ClusterStatus.Failed) } }
    }

    fun permissionDenied() {
        if (!state.status.active) state = ClusterState(ClusterStatus.PermissionDenied)
    }

    fun connect(endpoint: String) {
        val nearby = client ?: return
        val neighbor = neighbor(endpoint)?.takeIf { it.canConnect } ?: return
        val run = epoch
        update(neighbor.copy(status = NeighborStatus.Connecting))
        expireConnection(run, endpoint, NeighborStatus.Connecting)
        nearby.requestConnection(state.alias, endpoint, lifecycle(run, nearby))
            .addOnFailureListener {
                inSession(run) {
                    if (neighbor(endpoint)?.status == NeighborStatus.Connecting) {
                        disconnected(endpoint)
                        if (state.invitation != null) scheduleInviteConnection(run, endpoint, 1_800)
                    }
                }
            }
    }

    fun verify(endpoint: String, matches: Boolean) {
        val nearby = client ?: return
        val neighbor = neighbor(endpoint)?.takeIf { it.status == NeighborStatus.Verify } ?: return
        val run = epoch
        if (!matches) {
            disconnected(endpoint)
            nearby.rejectConnection(endpoint)
            return
        }
        update(neighbor.copy(status = NeighborStatus.AwaitingPeer, code = null))
        expireConnection(run, endpoint, NeighborStatus.AwaitingPeer)
        nearby.acceptConnection(endpoint, receiver(run)).addOnFailureListener {
            inSession(run) {
                if (neighbor(endpoint)?.status == NeighborStatus.AwaitingPeer) {
                    nearby.disconnectFromEndpoint(endpoint)
                    disconnected(endpoint)
                }
            }
        }
    }

    fun send(text: String) {
        trySend(text)
    }

    fun trySend(text: String): Boolean {
        val activeRelay = relay ?: return false
        if (activeRelay.atCapacity || connectedEndpoints().isEmpty() ||
            text.isBlank() || text.length > MeshMessage.MAX_TEXT_LENGTH
        ) return false
        state = state.copy(
            transferFailed = false,
            messages = state.messages.appendMessage(RideMessage(text, "Tú", false)),
        )
        activeRelay.send(text, connectedEndpoints())
        state = state.copy(atCapacity = activeRelay.atCapacity)
        return true
    }

    fun clearHistory() {
        state = state.copy(messages = emptyList(), lastMessage = null, route = null, routes = emptyList())
    }

    fun sendRoute(transfer: RouteTransfer, endpoint: String? = null) {
        val targets = connectedEndpoints().filter { endpoint == null || it == endpoint }
        val payload = transfer.encode()
        if (targets.isEmpty() || payload.size > RouteTransfer.LIMIT) return
        val run = epoch
        client?.sendPayload(targets, Payload.fromBytes(payload))
            ?.addOnFailureListener { inSession(run) { state = state.copy(transferFailed = true) } }
    }

    fun disconnect(endpoint: String) {
        if (neighbor(endpoint)?.status != NeighborStatus.Connected) return
        client?.disconnectFromEndpoint(endpoint)
        disconnected(endpoint)
    }

    fun sendVoice(frame: VoiceFrame, except: String? = null) {
        val nearby = client ?: return
        val run = epoch
        val bytes = frame.encode()
        for (endpoint in connectedEndpoints()) {
            if (endpoint == except || voiceTransfers.values.count { it.endpoint == endpoint } >= 3) continue
            val payload = Payload.fromBytes(bytes)
            voiceTransfers[payload.id] = VoiceTransfer(endpoint, except == null)
            nearby.sendPayload(endpoint, payload).addOnFailureListener {
                inSession(run) { voiceTransfers.remove(payload.id) }
            }
            // Keep the slot occupied until Nearby confirms cancellation or completion.
            main.postDelayed({
                if (epoch == run && payload.id in voiceTransfers) nearby.cancelPayload(payload.id)
            }, 240)
        }
    }

    fun cancelLocalVoice() {
        val nearby = client ?: return
        voiceTransfers.filterValues { it.local }.keys.forEach { nearby.cancelPayload(it) }
    }

    fun stop(status: ClusterStatus = ClusterStatus.Idle) {
        ++epoch
        val nearby = client
        client = null
        relay = null
        participant = null
        voiceReceiver = null
        voiceTransfers.clear()
        pendingAttempts.clear()
        inviteProofs.clear()
        inviteRequests.clear()
        main.removeCallbacksAndMessages(null)
        nearby?.stopDiscovery()
        nearby?.stopAdvertising()
        nearby?.stopAllEndpoints()
        state = ClusterState(status)
    }

    private fun discovery(run: Int) = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            inSession(run) {
                val old = neighbor(endpointId)
                if (old != null) {
                    update(old.copy(discovered = true))
                } else if (state.neighbors.size < MAX_NEIGHBORS) {
                    update(MeshNeighbor(endpointId, info.endpointName.take(40), NeighborStatus.Found, discovered = true))
                }
                if (state.invitation != null && neighbor(endpointId)?.canConnect == true) {
                    if (old?.discovered != true) inviteRequests.remove(endpointId)
                    // Offset simultaneous requests without assigning a permanent initiator.
                    val delay = if (state.alias < info.endpointName) 0L else 1_200L
                    scheduleInviteConnection(run, endpointId, delay)
                }
            }
        }

        override fun onEndpointLost(endpointId: String) {
            inSession(run) {
                val old = neighbor(endpointId) ?: return@inSession
                if (old.status == NeighborStatus.Found || old.status == NeighborStatus.Disconnected) {
                    state = state.copy(neighbors = state.neighbors.filterNot { it.endpoint == endpointId })
                } else {
                    update(old.copy(discovered = false))
                }
            }
        }
    }

    private fun lifecycle(run: Int, nearby: ConnectionsClient) = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            inSession(run) {
                val old = neighbor(endpointId)
                val invite = state.invitation
                val linkToken = if (invite != null) info.rawAuthenticationToken else null
                val invalid = if (invite == null) info.authenticationDigits.isBlank()
                    else linkToken == null || linkToken.isEmpty()
                if ((old == null && state.neighbors.size >= MAX_NEIGHBORS) || invalid) {
                    nearby.rejectConnection(endpointId)
                    if (old?.status == NeighborStatus.Connecting) disconnected(endpointId)
                    return@inSession
                }
                if (old?.status in listOf(NeighborStatus.Verify, NeighborStatus.AwaitingPeer, NeighborStatus.Connected)) {
                    return@inSession
                }
                update(MeshNeighbor(
                    endpointId, info.endpointName.take(40), NeighborStatus.Verify,
                    info.authenticationDigits, old?.discovered == true,
                ))
                if (invite != null && linkToken != null) {
                    inviteProofs[endpointId] = InviteProof(
                        invite.proof(linkToken, info.isIncomingConnection),
                        invite.proof(linkToken, !info.isIncomingConnection),
                    )
                    verify(endpointId, matches = true)
                } else {
                    expireConnection(run, endpointId, NeighborStatus.Verify)
                }
            }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            inSession(run) {
                val old = neighbor(endpointId)
                if (result.status.isSuccess && old?.status == NeighborStatus.AwaitingPeer) {
                    val proof = inviteProofs[endpointId]
                    if (state.invitation == null) {
                        markConnected(old)
                    } else if (proof == null) {
                        rejectInvite(endpointId)
                    } else if (proof.payloadId == null) {
                        val payload = Payload.fromBytes(proof.outgoing)
                        proof.payloadId = payload.id
                        nearby.sendPayload(endpointId, payload).addOnFailureListener {
                            inSession(run) {
                                if (inviteProofs[endpointId] === proof) rejectInvite(endpointId)
                            }
                        }
                    }
                } else if (result.status.isSuccess && old?.status == NeighborStatus.Connected) {
                    // Incoming and outgoing requests can share callbacks for the same endpoint.
                    return@inSession
                } else {
                    if (result.status.isSuccess) nearby.disconnectFromEndpoint(endpointId)
                    if (old?.status != NeighborStatus.Connected) disconnected(endpointId)
                }
            }
        }

        override fun onDisconnected(endpointId: String) = inSession(run) {
            val wasConnected = neighbor(endpointId)?.status == NeighborStatus.Connected
            disconnected(endpointId)
            if (wasConnected && state.invitation != null && neighbor(endpointId)?.canConnect == true) {
                inviteRequests.remove(endpointId)
                scheduleInviteConnection(run, endpointId, 1_800)
            }
        }
    }

    private fun receiver(run: Int) = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type != Payload.Type.BYTES) return
            val bytes = payload.asBytes() ?: return
            if (GroupInvite.isProof(bytes)) {
                if (bytes.size == 33) inSession(run) {
                    val proof = inviteProofs[endpointId] ?: return@inSession
                    if (MessageDigest.isEqual(bytes, proof.expected)) {
                        proof.received = true
                        completeInvite(endpointId, proof)
                    } else {
                        rejectInvite(endpointId)
                    }
                }
                return
            }
            if (bytes.firstOrNull() == RouteTransfer.MARKER) {
                val route = RouteTransfer.decode(bytes) ?: return
                inSession(run) {
                    if (neighbor(endpointId)?.status == NeighborStatus.Connected) {
                        state = state.copy(routes = (listOf(route) + state.routes).take(16))
                    }
                }
                return
            }
            if (VoiceFrame.isVoice(bytes)) {
                val frame = VoiceFrame.decode(bytes) ?: return
                if (pendingVoiceInput.incrementAndGet() > 48) {
                    pendingVoiceInput.decrementAndGet()
                    return
                }
                voiceMain.post {
                    try {
                        if (epoch == run && neighbor(endpointId)?.status == NeighborStatus.Connected) {
                            if (frame.presenceMuted != null) voicePresenceObserver?.invoke(frame)
                            voiceReceiver?.invoke(endpointId, frame)
                        }
                    } finally {
                        pendingVoiceInput.decrementAndGet()
                    }
                }
                return
            }
            inSession(run) {
                val via = neighbor(endpointId)?.takeIf { it.status == NeighborStatus.Connected } ?: return@inSession
                val activeRelay = relay ?: return@inSession
                val message = activeRelay.receive(bytes, endpointId, connectedEndpoints())
                state = state.copy(
                    lastMessage = message ?: state.lastMessage,
                    messages = if (message == null) state.messages else state.messages.appendMessage(
                        RideMessage(message.text, meshAlias(message.sender), true, id = message.id),
                    ),
                    atCapacity = activeRelay.atCapacity,
                )
                if (message != null && message.hopsTaken > 1) {
                    val route = ObservedRoute(meshAlias(message.sender), via, message.hopsTaken)
                    state = state.copy(route = route)
                    main.postDelayed({
                        if (epoch == run && state.route === route) state = state.copy(route = null)
                    }, 30_000)
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            if (update.status == PayloadTransferUpdate.Status.IN_PROGRESS) return
            inSession(run) {
                val proof = inviteProofs[endpointId]
                if (proof != null && proof.payloadId == update.payloadId) {
                    if (update.status == PayloadTransferUpdate.Status.SUCCESS) {
                        proof.sent = true
                        completeInvite(endpointId, proof)
                    } else {
                        rejectInvite(endpointId)
                    }
                    return@inSession
                }
                if (voiceTransfers.remove(update.payloadId) == null &&
                    update.status == PayloadTransferUpdate.Status.FAILURE
                ) state = state.copy(transferFailed = true)
            }
        }
    }

    private fun expireConnection(run: Int, endpoint: String, pending: NeighborStatus) {
        val attempt = Any()
        pendingAttempts[endpoint] = attempt
        main.postDelayed({
            if (epoch == run && pendingAttempts[endpoint] === attempt && neighbor(endpoint)?.status == pending) {
                if (pending == NeighborStatus.Verify) client?.rejectConnection(endpoint)
                else client?.disconnectFromEndpoint(endpoint)
                disconnected(endpoint)
            }
        }, 30_000)
    }

    private fun connectedEndpoints() = state.neighbors
        .filter { it.status == NeighborStatus.Connected }.map { it.endpoint }

    private fun neighbor(endpoint: String) = state.neighbors.find { it.endpoint == endpoint }

    private fun update(neighbor: MeshNeighbor) {
        val old = neighbor(neighbor.endpoint)
        val next = if (old == null) state.neighbors + neighbor else
            state.neighbors.map { if (it.endpoint == neighbor.endpoint) neighbor else it }
        state = state.copy(neighbors = next)
    }

    private fun disconnected(endpoint: String) {
        pendingAttempts.remove(endpoint)
        inviteProofs.remove(endpoint)
        val transfers = voiceTransfers.filterValues { it.endpoint == endpoint }.keys
        transfers.forEach { client?.cancelPayload(it) }
        voiceTransfers.keys.removeAll(transfers)
        neighbor(endpoint)?.let { update(it.copy(status = NeighborStatus.Disconnected, code = null)) }
        if (state.route?.via?.endpoint == endpoint) state = state.copy(route = null)
    }

    private fun inSession(run: Int, block: () -> Unit) {
        main.post {
            if (epoch == run && client != null) block()
        }
    }

    private fun markConnected(neighbor: MeshNeighbor) {
        pendingAttempts.remove(neighbor.endpoint)
        update(neighbor.copy(status = NeighborStatus.Connected, code = null))
    }

    private fun scheduleInviteConnection(run: Int, endpoint: String, delay: Long) {
        main.postDelayed({
            val attempts = inviteRequests[endpoint] ?: 0
            if (epoch == run && attempts < 2 && neighbor(endpoint)?.canConnect == true) {
                inviteRequests[endpoint] = attempts + 1
                connect(endpoint)
            }
        }, delay)
    }

    private fun completeInvite(endpoint: String, proof: InviteProof) {
        if (!proof.sent || !proof.received) return
        val peer = neighbor(endpoint)?.takeIf { it.status == NeighborStatus.AwaitingPeer } ?: return
        inviteProofs.remove(endpoint)
        markConnected(peer)
    }

    private fun rejectInvite(endpoint: String) {
        client?.disconnectFromEndpoint(endpoint)
        disconnected(endpoint)
    }

    private class InviteProof(val outgoing: ByteArray, val expected: ByteArray) {
        var payloadId: Long? = null
        var sent = false
        var received = false
    }

    private data class VoiceTransfer(val endpoint: String, val local: Boolean)

    companion object {
        private const val MAX_NEIGHBORS = 12
        val permissions = listOf(
            Manifest.permission.NEARBY_WIFI_DEVICES,
            Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
        )
    }
}
