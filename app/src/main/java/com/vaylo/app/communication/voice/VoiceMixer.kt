package com.vaylo.app.communication.voice

import android.os.SystemClock
import java.util.TreeMap
import kotlin.math.sqrt

// Each stream advances independently. Missing frames contribute silence, and old
// frames are dropped instead of increasing the playback delay.
internal class VoiceMixer {
    private class Stream(var lastArrival: Long) {
        val frames = TreeMap<Int, ByteArray>()
        var next: Int? = null
    }

    private val streams = mutableMapOf<VoiceStream, Stream>()
    private val sum = IntArray(VOICE_SAMPLES)

    @Synchronized
    fun offer(frame: VoiceFrame) {
        val now = SystemClock.elapsedRealtime()
        prune(now)
        val buffer = streams[frame.stream] ?: run {
            if (streams.size >= 8) return
            Stream(now).also { streams[frame.stream] = it }
        }
        val cursor = buffer.next
        if (cursor != null && frame.sequence < cursor) return
        if (cursor != null && frame.sequence - cursor >= WINDOW_FRAMES) {
            buffer.frames.clear()
            buffer.next = null
        }
        buffer.lastArrival = now
        buffer.frames[frame.sequence] = frame.samples
        while (buffer.frames.size > WINDOW_FRAMES) buffer.frames.pollFirstEntry()
    }

    @Synchronized
    fun render(output: ShortArray) {
        prune(SystemClock.elapsedRealtime())
        sum.fill(0)
        var voices = 0
        for (stream in streams.values) {
            var next = stream.next
            if (next == null && stream.frames.size >= START_FRAMES) next = stream.frames.firstKey()
            if (next == null) continue
            if (stream.frames.isNotEmpty() && stream.frames.lastKey() - next >= WINDOW_FRAMES) {
                next = stream.frames.lastKey() - START_FRAMES + 1
                stream.frames.headMap(next).clear()
            }
            val frame = stream.frames.remove(next)
            stream.next = next + 1
            if (frame == null) continue
            voices++
            for (index in sum.indices) sum[index] += MuLaw.decode(frame[index])
        }
        val gain = sqrt(voices.coerceAtLeast(1).toDouble())
        for (index in output.indices) {
            output[index] = (sum[index] / gain).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    @Synchronized
    fun clear() = streams.clear()

    private fun prune(now: Long) {
        streams.values.removeAll { now - it.lastArrival > 400 }
    }

    private companion object {
        const val START_FRAMES = 3
        const val WINDOW_FRAMES = 8
    }
}
