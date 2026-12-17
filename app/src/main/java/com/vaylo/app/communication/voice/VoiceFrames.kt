package com.vaylo.app.communication.voice

import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

internal const val VOICE_RATE = 8_000
internal const val VOICE_SAMPLES = 320
internal const val MAX_VOICE_HOPS = 4
private const val VOICE_VERSION: Byte = 0x61
private const val PRESENCE_VERSION: Byte = 0x62
private const val HEADER_BYTES = 54

internal fun voiceRoom(code: String): UUID {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest(code.trim().uppercase(Locale.ROOT).toByteArray(Charsets.UTF_8))
    val buffer = ByteBuffer.wrap(digest)
    return UUID(buffer.long, buffer.long)
}

internal data class VoiceStream(val participant: UUID, val flow: UUID)

internal data class VoiceFrame(
    val room: UUID,
    val stream: VoiceStream,
    val sequence: Int,
    val hopsLeft: Int,
    val samples: ByteArray,
    val presenceMuted: Boolean? = null,
) {
    fun encode(): ByteArray {
        val muted = presenceMuted
        val buffer = ByteBuffer.allocate(HEADER_BYTES + if (muted == null) VOICE_SAMPLES else 1)
            .put(if (muted == null) VOICE_VERSION else PRESENCE_VERSION)
            .putLong(room.mostSignificantBits).putLong(room.leastSignificantBits)
            .putLong(stream.participant.mostSignificantBits).putLong(stream.participant.leastSignificantBits)
            .putLong(stream.flow.mostSignificantBits).putLong(stream.flow.leastSignificantBits)
            .putInt(sequence).put(hopsLeft.toByte())
        if (muted == null) buffer.put(samples) else buffer.put(if (muted) 1.toByte() else 0.toByte())
        return buffer.array()
    }

    companion object {
        fun isVoice(bytes: ByteArray) = when (bytes.firstOrNull()) {
            VOICE_VERSION, PRESENCE_VERSION -> true
            else -> false
        }

        fun decode(bytes: ByteArray): VoiceFrame? {
            val payloadSize = when (bytes.firstOrNull()) {
                VOICE_VERSION -> VOICE_SAMPLES
                PRESENCE_VERSION -> 1
                else -> return null
            }
            if (bytes.size != HEADER_BYTES + payloadSize) return null
            val input = ByteBuffer.wrap(bytes)
            input.get()
            val room = UUID(input.long, input.long)
            val stream = VoiceStream(UUID(input.long, input.long), UUID(input.long, input.long))
            val sequence = input.int
            val hops = input.get().toInt()
            if (sequence < 0 || hops !in 0 until MAX_VOICE_HOPS) return null
            if (payloadSize == 1) {
                val muted = input.get().toInt()
                if (muted !in 0..1) return null
                return VoiceFrame(room, stream, sequence, hops, ByteArray(0), presenceMuted = muted == 1)
            }
            return VoiceFrame(room, stream, sequence, hops, ByteArray(VOICE_SAMPLES).also { input.get(it) })
        }
    }
}

internal data class VoiceMember(val participant: UUID, val micMuted: Boolean)

internal class VoicePresence(private val room: UUID, private val local: UUID) {
    private data class Seen(val sequence: Int, val muted: Boolean, val timestamp: Long)
    private val streams = mutableMapOf<VoiceStream, Seen>()

    fun accept(frame: VoiceFrame, now: Long): Boolean {
        val muted = frame.presenceMuted ?: return false
        if (frame.room != room || frame.stream.participant == local) return false
        expire(now)
        val previous = streams[frame.stream]
        if (previous == null && streams.size >= 32 || previous != null && previous.sequence >= frame.sequence) {
            return false
        }
        streams[frame.stream] = Seen(frame.sequence, muted, now)
        return true
    }

    fun members(now: Long): List<VoiceMember> {
        expire(now)
        return streams.entries.sortedByDescending { it.value.timestamp }
            .distinctBy { it.key.participant }
            .map { VoiceMember(it.key.participant, it.value.muted) }
            .sortedBy { it.participant }
    }

    private fun expire(now: Long) {
        streams.entries.removeAll { now - it.value.timestamp >= 7_000 }
    }
}

// Keep a 64-packet replay window per original stream without unbounded packet IDs.
internal class VoiceRelay(private val room: UUID, private val local: UUID) {
    private val streams = mutableMapOf<VoiceStream, SequenceWindow>()

    fun accept(frame: VoiceFrame): Boolean {
        if (frame.room != room || frame.stream.participant == local) return false
        val window = streams[frame.stream] ?: run {
            if (streams.size >= 32) return false
            SequenceWindow().also { streams[frame.stream] = it }
        }
        return window.accept(frame.sequence)
    }

    private class SequenceWindow {
        private var highest = -1
        private var seen = 0L

        fun accept(sequence: Int): Boolean {
            if (sequence > highest) {
                val distance = sequence.toLong() - highest
                seen = if (distance >= 64) 1L else (seen shl distance.toInt()) or 1L
                highest = sequence
                return true
            }
            val distance = highest - sequence
            if (distance >= 64) return false
            val bit = 1L shl distance
            if (seen and bit != 0L) return false
            seen = seen or bit
            return true
        }
    }
}

// G.711 μ-law with the conventional bias and clipping for linear 16-bit samples.
internal object MuLaw {
    fun encode(sample: Short): Byte {
        val linear = sample.toInt()
        val sign = if (linear < 0) 0x80 else 0
        val biased = kotlin.math.abs(linear).coerceAtMost(32635) + 132
        val exponent = (24 - Integer.numberOfLeadingZeros(biased)).coerceIn(0, 7)
        val mantissa = (biased shr (exponent + 3)) and 0x0F
        return (sign or (exponent shl 4) or mantissa).inv().toByte()
    }

    private val linear = IntArray(256) { code ->
        val value = code xor 0xFF
        val magnitude = (((value and 15) shl 3) + 132) shl ((value shr 4) and 7)
        if (value and 0x80 != 0) 132 - magnitude else magnitude - 132
    }

    fun decode(sample: Byte): Int = linear[sample.toInt() and 0xFF]
}
