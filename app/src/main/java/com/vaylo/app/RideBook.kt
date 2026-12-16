package com.vaylo.app

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

internal data class Trip(
    val name: String,
    val stops: List<String>,
    val visited: Int = 0,
    val id: String = UUID.randomUUID().toString(),
) {
    val message get() = "Ruta · $name · " + stops.joinToString(" → ")

    companion object {
        fun parse(text: String): Trip? {
            if (!text.startsWith("Ruta · ") || text.length > 120 || text.any { it.isISOControl() }) return null
            val parts = text.removePrefix("Ruta · ").split(" · ")
            if (parts.size != 2 || parts.first().isBlank()) return null
            val stops = parts.last().split(" → ").map { it.trim() }
            if (stops.size < 2 || stops.any { it.isBlank() }) return null
            return Trip(parts.first().trim(), stops)
        }
    }
}

internal data class ServiceEntry(
    val task: String,
    val km: Int,
    val date: LocalDate,
    val nextKm: Int?,
    val nextDate: LocalDate?,
) {
    fun due(odometer: Int, today: LocalDate) =
        (nextKm != null && odometer >= nextKm) || (nextDate != null && today >= nextDate)
}

internal data class Vehicle(
    val name: String,
    val km: Int,
    val history: List<ServiceEntry> = emptyList(),
    val id: String = UUID.randomUUID().toString(),
) {
    val reminders get() = history.distinctBy { it.task.lowercase() }
        .filter { it.nextKm != null || it.nextDate != null }
}

private fun <T> JSONArray.readItems(read: (JSONObject) -> T) = List(length()) { read(getJSONObject(it)) }

internal data class RideBook(val trips: List<Trip> = emptyList(), val garage: List<Vehicle> = emptyList()) {
    fun save(trip: Trip) = copy(trips = listOf(trip) + trips.filterNot { it.id == trip.id })
    fun save(vehicle: Vehicle) = copy(garage = listOf(vehicle) + garage.filterNot { it.id == vehicle.id })

    fun encode(): String = JSONObject()
        .put("trips", JSONArray(trips.map {
            JSONObject().put("id", it.id).put("name", it.name)
                .put("stops", JSONArray(it.stops)).put("visited", it.visited)
        }))
        .put("garage", JSONArray(garage.map { bike ->
            JSONObject().put("id", bike.id).put("name", bike.name).put("km", bike.km)
                .put("history", JSONArray(bike.history.map {
                    JSONObject().put("task", it.task).put("km", it.km).put("date", it.date.toString())
                        .put("nextKm", it.nextKm).put("nextDate", it.nextDate?.toString())
                }))
        })).toString()

    companion object {
        fun decode(raw: String): RideBook {
            val root = JSONObject(raw)
            return RideBook(
                root.getJSONArray("trips").readItems { item ->
                    val stops = item.getJSONArray("stops")
                    Trip(item.getString("name"), List(stops.length()) { stops.getString(it) },
                        item.getInt("visited"), item.getString("id"))
                },
                root.getJSONArray("garage").readItems { item ->
                    val history = item.getJSONArray("history").readItems {
                        ServiceEntry(it.getString("task"), it.getInt("km"), LocalDate.parse(it.getString("date")),
                            if (it.has("nextKm")) it.getInt("nextKm") else null,
                            if (it.has("nextDate")) LocalDate.parse(it.getString("nextDate")) else null)
                    }
                    Vehicle(item.getString("name"), item.getInt("km"), history, item.getString("id"))
                },
            )
        }
    }
}
