package com.vaylo.app.communication.mesh

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.util.UUID

internal data class MeshMessage(
    val id: UUID,
    val sender: UUID,
    val remainingHops: Int,
    val text: String,
) {
    val hopsTaken: Int get() = MAX_HOPS - remainingHops

    fun encode(): ByteArray {
        val body = text.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(HEADER_SIZE + body.size)
            .put(VERSION)
            .putLong(id.mostSignificantBits).putLong(id.leastSignificantBits)
            .putLong(sender.mostSignificantBits).putLong(sender.leastSignificantBits)
            .put(remainingHops.toByte())
            .put(body)
            .array()
    }

    companion object {
        const val MAX_HOPS = 4
        const val MAX_TEXT_LENGTH = 120
        private const val VERSION: Byte = 1
        private const val HEADER_SIZE = 34
        private const val MAX_TEXT_BYTES = MAX_TEXT_LENGTH * 3

        fun decode(bytes: ByteArray): MeshMessage? {
            if (bytes.size !in (HEADER_SIZE + 1)..(HEADER_SIZE + MAX_TEXT_BYTES)) return null
            val input = ByteBuffer.wrap(bytes)
            if (input.get() != VERSION) return null
            val id = UUID(input.long, input.long)
            val sender = UUID(input.long, input.long)
            val remaining = input.get().toInt()
            if (remaining !in 0 until MAX_HOPS) return null
            val text = try {
                Charsets.UTF_8.newDecoder().decode(input).toString()
            } catch (_: CharacterCodingException) {
                return null
            }
            if (text.isBlank() || text.length > MAX_TEXT_LENGTH) return null
            return MeshMessage(id, sender, remaining, text)
        }
    }
}

internal fun meshAlias(sender: UUID): String = "Vaylo ${sender.toString().take(8)}"

// Keep every accepted ID for this session. At capacity, drop new traffic instead of
// evicting IDs that could still return through a loop.
internal class MeshRelay(
    private val sender: UUID,
    private val transmit: (List<String>, MeshMessage) -> Unit,
) {
    private val seen = mutableSetOf<UUID>()
    val atCapacity: Boolean get() = seen.size >= 1_024

    fun send(text: String, neighbors: List<String>) {
        if (atCapacity || text.isBlank() || text.length > MeshMessage.MAX_TEXT_LENGTH || neighbors.isEmpty()) return
        val message = MeshMessage(UUID.randomUUID(), sender, MeshMessage.MAX_HOPS - 1, text)
        seen.add(message.id)
        transmit(neighbors, message)
    }

    fun receive(bytes: ByteArray, ingress: String, neighbors: List<String>): MeshMessage? {
        val message = MeshMessage.decode(bytes) ?: return null
        if (atCapacity || message.sender == sender || !seen.add(message.id)) return null
        if (message.remainingHops > 0) {
            val others = neighbors.filter { it != ingress }
            if (others.isNotEmpty()) transmit(others, message.copy(remainingHops = message.remainingHops - 1))
        }
        return message
    }
}
