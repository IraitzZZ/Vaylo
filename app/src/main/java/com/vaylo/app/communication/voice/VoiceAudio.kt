package com.vaylo.app.communication.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioRouting
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.os.Handler
import android.os.Looper
import android.os.Process
import kotlin.concurrent.thread

internal data class VoiceRoute(val microphone: String?, val speaker: String?, val bluetooth: Boolean = false)

internal class VoiceAudio(
    private val context: Context,
    private val emit: (ByteArray) -> Unit,
    private val publishRoute: (VoiceRoute) -> Unit,
    private val onFailure: () -> Unit,
) : AutoCloseable {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val mixer = VoiceMixer()
    private var recorder: AudioRecord? = null
    private var player: AudioTrack? = null
    private var captureWorker: Thread? = null
    private var playbackWorker: Thread? = null
    private var focus: AudioFocusRequest? = null
    private var routed = false
    private var oldMode = AudioManager.MODE_NORMAL
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    @Volatile private var running = false
    @Volatile private var suspended = false
    @Volatile private var captureGate = 0
    @Volatile var micMuted = false
        set(value) {
            if (field == value) return
            field = value
            captureGate++
        }
    @Volatile var deafened = false
        set(value) {
            field = value
            if (value) mixer.clear()
        }

    private val routeListener = AudioRouting.OnRoutingChangedListener { reportRoute() }
    private val devices = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<AudioDeviceInfo>) = chooseRoute()
        override fun onAudioDevicesRemoved(removedDevices: Array<AudioDeviceInfo>) = chooseRoute()
    }

    fun start() {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            throw SecurityException("Microphone permission revoked")
        }
        val inputSize = AudioRecord.getMinBufferSize(
            VOICE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
        )
        val outputSize = AudioTrack.getMinBufferSize(
            VOICE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
        )
        check(inputSize > 0 && outputSize > 0)
        oldMode = audio.mode
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        routed = true
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener({ change ->
                // Pause both directions during competing calls or audio focus loss.
                suspended = change != AudioManager.AUDIOFOCUS_GAIN
                captureGate++
                if (suspended) mixer.clear()
                if (change == AudioManager.AUDIOFOCUS_LOSS && running) onFailure()
            }, main)
            .build()
        check(audio.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        focus = request
        audio.registerAudioDeviceCallback(devices, main)
        chooseRoute()

        val input = AudioRecord.Builder().setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
            .setAudioFormat(format(AudioFormat.CHANNEL_IN_MONO))
            .setBufferSizeInBytes(maxOf(inputSize, VOICE_SAMPLES * 4))
            .build().also { recorder = it }
        val output = AudioTrack.Builder().setAudioAttributes(attributes)
            .setAudioFormat(format(AudioFormat.CHANNEL_OUT_MONO))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(maxOf(outputSize, VOICE_SAMPLES * 4))
            .build().also { player = it }
        check(input.state == AudioRecord.STATE_INITIALIZED && output.state == AudioTrack.STATE_INITIALIZED)
        input.addOnRoutingChangedListener(routeListener, main)
        output.addOnRoutingChangedListener(routeListener, main)
        input.startRecording()
        check(input.recordingState == AudioRecord.RECORDSTATE_RECORDING)
        output.play()
        running = true
        captureWorker = thread(name = "VayloVoiceCapture") { capture(input) }
        playbackWorker = thread(name = "VayloVoicePlayback") { playback(output) }
        reportRoute()
    }

    val canSend: Boolean get() = running && !micMuted && !suspended

    fun receive(frame: VoiceFrame) {
        if (running && !deafened && !suspended) mixer.offer(frame)
    }

    private fun capture(input: AudioRecord) {
        var echo: AcousticEchoCanceler? = null
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            if (AcousticEchoCanceler.isAvailable()) {
                echo = runCatching { AcousticEchoCanceler.create(input.audioSessionId) }.getOrNull()
                runCatching { echo?.enabled = true }
            }
            val samples = ShortArray(VOICE_SAMPLES)
            var offset = 0
            var gate = captureGate
            var sending = false
            while (running) {
                if (offset == 0) {
                    gate = captureGate
                    sending = canSend
                }
                val read = input.read(samples, offset, samples.size - offset, AudioRecord.READ_BLOCKING)
                check(read > 0)
                offset += read
                if (offset == samples.size) {
                    if (sending && canSend && gate == captureGate) {
                        emit(ByteArray(samples.size) { MuLaw.encode(samples[it]) })
                    }
                    offset = 0
                }
            }
        } catch (_: RuntimeException) {
            notifyFailure()
        } finally {
            runCatching { echo?.release() }
            runCatching { input.release() }
        }
    }

    private fun playback(output: AudioTrack) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            val samples = ShortArray(VOICE_SAMPLES)
            var wasSilent = false
            while (running) {
                val silent = deafened || suspended
                if (silent && !wasSilent) {
                    output.pause()
                    output.flush()
                    if (!running) break
                    output.play()
                }
                wasSilent = silent
                if (silent) samples.fill(0) else mixer.render(samples)
                var offset = 0
                while (offset < samples.size && running) {
                    val written = output.write(samples, offset, samples.size - offset, AudioTrack.WRITE_BLOCKING)
                    check(written > 0)
                    offset += written
                }
            }
        } catch (_: RuntimeException) {
            notifyFailure()
        } finally {
            runCatching { output.release() }
        }
    }

    private fun format(channel: Int): AudioFormat = AudioFormat.Builder()
        .setSampleRate(VOICE_RATE).setChannelMask(channel)
        .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()

    private fun chooseRoute() {
        if (!routed) return
        val choices = audio.availableCommunicationDevices
        val preferred = choices.firstOrNull { it.isBluetoothVoice } ?: choices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        val speaker = choices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        runCatching {
            if (preferred != null && audio.setCommunicationDevice(preferred)) return@runCatching
            if (speaker == null || !audio.setCommunicationDevice(speaker)) audio.clearCommunicationDevice()
        }
        reportRoute()
    }

    private fun reportRoute() {
        if (!running) return
        val input = recorder?.routedDevice
        val output = player?.routedDevice
        publishRoute(VoiceRoute(
            input?.productName?.toString(),
            output?.productName?.toString(),
            input?.isBluetoothVoice == true && output?.isBluetoothVoice == true,
        ))
    }

    private fun notifyFailure() {
        main.post { if (running) onFailure() }
    }

    override fun close() {
        running = false
        mixer.clear()
        recorder?.let { input ->
            runCatching { input.removeOnRoutingChangedListener(routeListener) }
            runCatching { input.stop() }
            if (captureWorker == null) runCatching { input.release() }
        }
        player?.let { output ->
            runCatching { output.removeOnRoutingChangedListener(routeListener) }
            runCatching { output.pause() }
            runCatching { output.flush() }
            runCatching { output.stop() }
            if (playbackWorker == null) runCatching { output.release() }
        }
        if (routed) {
            routed = false
            runCatching { audio.unregisterAudioDeviceCallback(devices) }
            runCatching { audio.clearCommunicationDevice() }
            runCatching { if (audio.mode == AudioManager.MODE_IN_COMMUNICATION) audio.mode = oldMode }
        }
        focus?.let { runCatching { audio.abandonAudioFocusRequest(it) } }
        recorder = null
        player = null
        focus = null
    }
}

private val AudioDeviceInfo.isBluetoothVoice: Boolean
    get() = type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || type == AudioDeviceInfo.TYPE_BLE_HEADSET
