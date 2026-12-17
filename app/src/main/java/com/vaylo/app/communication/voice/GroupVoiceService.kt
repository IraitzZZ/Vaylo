package com.vaylo.app.communication.voice

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import com.vaylo.app.MainActivity
import com.vaylo.app.R
import com.vaylo.app.communication.mesh.ClusterSession
import com.vaylo.app.communication.mesh.ClusterState
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal enum class VoicePhase(val active: Boolean = false) {
    Idle, Starting(true), Running(true), PermissionDenied, Failed, LinkLost,
}

internal data class GroupVoiceState(
    val phase: VoicePhase = VoicePhase.Idle,
    val micMuted: Boolean = false,
    val deafened: Boolean = false,
    val route: VoiceRoute = VoiceRoute(null, null),
    val members: List<VoiceMember> = emptyList(),
)

// The foreground service and the screen use the same local mesh. The service
// keeps ownership while audio is active, including with the screen locked.
internal class VoiceGroup private constructor(private val app: Context) {
    private val mutableMesh = MutableStateFlow(ClusterState())
    val meshState = mutableMesh.asStateFlow()
    private val mutableVoice = MutableStateFlow(GroupVoiceState())
    val voiceState = mutableVoice.asStateFlow()
    var service: GroupVoiceService? = null
    private var previewRoom: UUID? = null
    private var preview: VoicePresence? = null
    val mesh = ClusterSession(app) { next ->
        mutableMesh.value = next
        if (!next.status.active) {
            previewRoom = null
            preview = null
        }
        if (voiceState.value.phase == VoicePhase.Running && !next.status.active) {
            service?.end(VoicePhase.LinkLost, keepMesh = true)
        }
    }

    init {
        mesh.voicePresenceObserver = observe@{ frame ->
            val invitation = meshState.value.invitation ?: return@observe
            val participant = mesh.participant ?: return@observe
            val room = voiceRoom(invitation.code)
            if (frame.room != room) return@observe
            if (previewRoom != room) {
                previewRoom = room
                preview = VoicePresence(room, participant)
            }
            preview?.accept(frame, SystemClock.elapsedRealtime())
        }
    }

    fun previewMembers(): List<VoiceMember> =
        preview?.members(SystemClock.elapsedRealtime()).orEmpty()

    fun publish(state: GroupVoiceState) {
        mutableVoice.value = state
    }

    fun start(code: String) {
        if (voiceState.value.phase.active || code.trim().length !in 6..32 ||
            !meshState.value.status.active
        ) return
        if (app.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permissionDenied()
            return
        }
        publish(GroupVoiceState(VoicePhase.Starting))
        val intent = Intent(app, GroupVoiceService::class.java)
            .putExtra(GroupVoiceService.ROOM, voiceRoom(code).toString())
        try {
            app.startForegroundService(intent)
        } catch (_: RuntimeException) {
            publish(GroupVoiceState(VoicePhase.Failed))
        }
    }

    fun permissionDenied() {
        if (!voiceState.value.phase.active) publish(GroupVoiceState(VoicePhase.PermissionDenied))
    }

    fun stopGroup() {
        val owner = service
        if (owner != null) {
            owner.end()
        } else {
            mesh.stop()
            publish(GroupVoiceState())
        }
    }

    fun leavePanel() {
        if (!voiceState.value.phase.active) stopGroup()
    }

    companion object {
        private var instance: VoiceGroup? = null

        fun get(context: Context): VoiceGroup = instance ?: VoiceGroup(context.applicationContext)
            .also { instance = it }
    }
}

class GroupVoiceService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private val capture = AtomicReference<VoiceFrame?>()
    private lateinit var group: VoiceGroup
    private var engine: VoiceAudio? = null
    private var cleaned = false
    private var ownsMesh = false
    private var sendPresence: (() -> Unit)? = null

    override fun onCreate() {
        super.onCreate()
        group = VoiceGroup.get(this)
        group.service = this
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == END) {
            end(keepMesh = true)
            return START_NOT_STICKY
        }
        if (cleaned || engine != null) return START_NOT_STICKY
        try {
            startForeground(
                NOTIFICATION_ID, notification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
            )
            if (group.voiceState.value.phase != VoicePhase.Starting) {
                end()
                return START_NOT_STICKY
            }
            val participant = group.mesh.participant
            val room = intent?.getStringExtra(ROOM)?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            if (room == null || participant == null ||
                !group.meshState.value.status.active
            ) {
                end(VoicePhase.Failed)
                return START_NOT_STICKY
            }
            ownsMesh = true
            open(room, participant)
        } catch (_: RuntimeException) {
            end(VoicePhase.Failed, keepMesh = true)
        }
        return START_NOT_STICKY
    }

    private fun open(room: UUID, participant: UUID) {
        val stream = VoiceStream(participant, UUID.randomUUID())
        val relay = VoiceRelay(room, participant)
        val presence = VoicePresence(room, participant)
        var presenceSequence = 0
        fun publishMembers(now: Long) {
            group.publish(group.voiceState.value.copy(members = presence.members(now)))
        }
        sendPresence = {
            val state = group.voiceState.value
            group.mesh.sendVoice(VoiceFrame(
                room, stream, presenceSequence++, MAX_VOICE_HOPS - 1, ByteArray(0),
                presenceMuted = state.micMuted,
            ))
        }
        val heartbeat = object : Runnable {
            override fun run() {
                sendPresence?.invoke()
                publishMembers(SystemClock.elapsedRealtime())
                main.postDelayed(this, 2_000)
            }
        }
        var sequence = 0
        val dispatch = Runnable {
            val frame = capture.getAndSet(null)
            if (frame != null && engine?.canSend == true) group.mesh.sendVoice(frame)
        }
        val audio = VoiceAudio(
            this,
            emit = { samples ->
                if (sequence < Int.MAX_VALUE) {
                    val frame = VoiceFrame(room, stream, sequence++, MAX_VOICE_HOPS - 1, samples)
                    if (capture.getAndSet(frame) == null) main.post(dispatch)
                }
            },
            publishRoute = { route -> group.publish(group.voiceState.value.copy(route = route)) },
            onFailure = { end(VoicePhase.Failed, keepMesh = true) },
        )
        engine = audio
        group.mesh.voiceReceiver = receive@{ ingress, frame ->
            if (frame.presenceMuted != null) {
                val now = SystemClock.elapsedRealtime()
                if (!presence.accept(frame, now)) return@receive
                publishMembers(now)
            } else {
                if (!relay.accept(frame)) return@receive
                audio.receive(frame)
            }
            if (frame.hopsLeft > 0) group.mesh.sendVoice(frame.copy(hopsLeft = frame.hopsLeft - 1), ingress)
        }
        audio.start()
        group.publish(group.voiceState.value.copy(phase = VoicePhase.Running))
        main.post(heartbeat)
    }

    internal fun mute(value: Boolean) {
        val audio = engine ?: return
        audio.micMuted = value
        if (value) {
            capture.set(null)
            group.mesh.cancelLocalVoice()
        }
        group.publish(group.voiceState.value.copy(micMuted = value))
        sendPresence?.invoke()
    }

    internal fun deafen(value: Boolean) {
        val audio = engine ?: return
        audio.deafened = value
        group.publish(group.voiceState.value.copy(deafened = value))
    }

    internal fun end(phase: VoicePhase = VoicePhase.Idle, keepMesh: Boolean = false) {
        if (keepMesh) {
            group.mesh.voiceReceiver = null
            group.mesh.cancelLocalVoice()
            ownsMesh = false
        }
        cleanup(phase)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        cleanup(VoicePhase.Idle)
        super.onDestroy()
    }

    private fun cleanup(phase: VoicePhase) {
        if (cleaned) return
        cleaned = true
        group.service = null
        engine?.micMuted = true
        engine?.close()
        engine = null
        sendPresence = null
        capture.set(null)
        main.removeCallbacksAndMessages(null)
        if (ownsMesh) group.mesh.stop()
        group.publish(GroupVoiceState(phase))
    }

    private fun notification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(
            CHANNEL, getString(R.string.voice_title), NotificationManager.IMPORTANCE_LOW,
        ))
        val show = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val end = PendingIntent.getService(
            this, 1, Intent(this, GroupVoiceService::class.java).setAction(END),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_group)
            .setContentTitle(getString(R.string.voice_title))
            .setContentText(getString(R.string.voice_notification))
            .setContentIntent(show)
            .addAction(Notification.Action.Builder(null, getString(R.string.voice_stop), end).build())
            .setOngoing(true)
            .build()
    }

    companion object {
        internal const val ROOM = "com.vaylo.app.voice.ROOM"
        private const val END = "com.vaylo.app.voice.END"
        private const val CHANNEL = "group_voice"
        private const val NOTIFICATION_ID = 61
    }
}
