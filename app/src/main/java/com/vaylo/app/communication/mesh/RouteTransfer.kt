package com.vaylo.app.communication.mesh

import com.vaylo.app.Trip
import org.json.JSONArray
import org.json.JSONObject

internal data class RouteTransfer(val trip: Trip, val guide: String? = null) {
    fun encode(): ByteArray = byteArrayOf(MARKER) + JSONObject().put("name", trip.name)
        .put("stops", JSONArray(trip.stops)).put("visited", trip.visited)
        .put("guide", guide).toString().toByteArray()

    companion object {
        const val MARKER: Byte = 0x72
        const val LIMIT = 12_000

        fun decode(bytes: ByteArray): RouteTransfer? = runCatching {
            require(bytes.size in 2..LIMIT && bytes[0] == MARKER)
            val json = JSONObject(bytes.decodeToString(1, throwOnInvalidSequence = true))
            val name = json.getString("name")
            val items = json.getJSONArray("stops")
            require(name.isNotBlank() && name.length <= 50 && items.length() in 2..500)
            val stops = List(items.length()) { items.getString(it) }
            require(stops.all { it.isNotBlank() } && stops.sumOf { it.length } <= 1000)
            val visited = json.getInt("visited")
            require(visited in 0..stops.size)
            val guide = if (json.has("guide")) json.getString("guide").take(32) else null
            RouteTransfer(Trip(name, stops, visited), guide)
        }.getOrNull()
    }
}
