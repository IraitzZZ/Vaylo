package com.vaylo.app.communication

import java.util.UUID

internal data class RideMessage(
    val text: String,
    val author: String,
    val incoming: Boolean,
    val time: Long = System.currentTimeMillis(),
    val id: UUID = UUID.randomUUID(),
) {
    fun isCurrentAlert(now: Long) = text.startsWith("Aviso · ") && now - time in 0 until ALERT_TTL

    companion object {
        const val ALERT_TTL = 30 * 60_000L
    }
}

internal fun List<RideMessage>.appendMessage(message: RideMessage) = (this + message).takeLast(50)
