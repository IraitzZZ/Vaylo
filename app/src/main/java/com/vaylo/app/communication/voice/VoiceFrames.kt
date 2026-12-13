package com.vaylo.app.communication.voice

import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

internal const val VOICE_RATE = 8_000
internal const val VOICE_SAMPLES = 320
internal const val MAX_VOICE_HOPS = 4
private const val VOICE_VERSION: Byte = 0x61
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
) {
    fun encode(): ByteArray = ByteBuffer.allocate(HEADER_BYTES + VOICE_SAMPLES)
        .put(VOICE_VERSION)
        .putLong(room.mostSignificantBits).putLong(room.leastSignificantBits)
        .putLong(stream.participant.mostSignificantBits).putLong(stream.participant.leastSignificantBits)
        .putLong(stream.flow.mostSignificantBits).putLong(stream.flow.leastSignificantBits)
        .putInt(sequence).put(hopsLeft.toByte()).put(samples).array()

    companion object {
        fun isVoice(bytes: ByteArray) = bytes.firstOrNull() == VOICE_VERSION

        fun decode(bytes: ByteArray): VoiceFrame? {
            if (bytes.size != HEADER_BYTES + VOICE_SAMPLES || !isVoice(bytes)) return null
            val input = ByteBuffer.wrap(bytes)
            input.get()
            val room = UUID(input.long, input.long)
            val stream = VoiceStream(UUID(input.long, input.long), UUID(input.long, input.long))
            val sequence = input.int
            val hops = input.get().toInt()
            if (sequence < 0 || hops !in 0 until MAX_VOICE_HOPS) return null
            return VoiceFrame(room, stream, sequence, hops, ByteArray(VOICE_SAMPLES).also { input.get(it) })
        }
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
