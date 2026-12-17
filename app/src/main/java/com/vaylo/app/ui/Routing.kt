package com.vaylo.app.ui

import android.content.Context
import android.location.Address
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.*

internal data class Point(val lat: Double, val lon: Double) {
    fun distance(other: Point): Double {
        val x = (other.lon - lon) * cos(Math.toRadians(lat))
        return 111195 * hypot(other.lat - lat, x)
    }
    fun coordinates() = "%.6f, %.6f".format(Locale.US, lat, lon)
    fun osrm() = "%.6f,%.6f".format(Locale.US, lon, lat)
}

internal data class Place(val title: String, val point: Point)
internal data class Turn(val at: Double, val text: String, val arrow: String, val seconds: Double)
internal data class Guidance(val turn: Turn, val next: Double, val left: Double,
                             val seconds: Int, val offRoute: Boolean, val arrived: Boolean)

internal fun meters(distance: Double): String = when {
    distance < 1000 -> (distance.roundToInt()).toString() + " m"
    distance < 10000 -> "%.1f km".format(distance / 1000)
    else -> (distance / 1000).roundToInt().toString() + " km"
}

internal fun durationLabel(seconds: Int): String {
    val minutes = ceil(seconds / 60.0).toInt()
    if (seconds in 1..59) return "$seconds s"
    return if (minutes < 60) "$minutes min" else "%d h %02d".format(minutes / 60, minutes % 60)
}

// Project onto segments, not just vertices. This also handles long straight stretches.
internal class RoadRoute(val line: List<Point>, val turns: List<Turn>, val seconds: Int) {
    val length = turns.last().at
    private val offsets = DoubleArray(line.size).apply {
        for (i in 1 until size) this[i] = this[i - 1] + line[i - 1].distance(line[i])
    }

    fun guide(here: Point, previous: Double?): Guidance {
        val scale = cos(Math.toRadians(here.lat))
        var best = Double.MAX_VALUE
        var distance = Double.MAX_VALUE
        var position = 0.0
        for (i in 1 until line.size) {
            val a = line[i - 1]
            val b = line[i]
            val x = (here.lon - a.lon) * scale
            val y = here.lat - a.lat
            val dx = (b.lon - a.lon) * scale
            val dy = b.lat - a.lat
            val t = ((x * dx + y * dy) / max(1e-20, dx * dx + dy * dy)).coerceIn(0.0, 1.0)
            val lateral = hypot(x - dx * t, y - dy * t) * 111195
            val along = offsets[i - 1] + (offsets[i] - offsets[i - 1]) * t
            val score = lateral + min(35.0, abs(along - (previous ?: 0.0)) * .035)
            if (score < best) {
                best = score
                distance = lateral
                position = along
            }
        }
        val index = turns.indexOfFirst { it.at > position + 2 }.takeIf { it >= 0 } ?: turns.lastIndex
        val turn = turns[index]
        val before = turns[max(0, index - 1)]
        val fraction = ((position - before.at) / max(1.0, turn.at - before.at)).coerceIn(0.0, 1.0)
        val eta = seconds - (before.seconds + fraction * (turn.seconds - before.seconds))
        val remaining = max(0.0, length - position)
        return Guidance(turn, max(0.0, turn.at - position), remaining, max(0, eta.roundToInt()),
            distance > 75, remaining < 30 && distance < 35)
    }
}

private fun instruction(step: JSONObject, offset: Double, time: Double): Turn {
    val m = step.getJSONObject("maneuver")
    val side = m.optString("modifier")
    val arrow = when (side) {
        "uturn" -> "↶"
        "slight left" -> "↖"
        "slight right" -> "↗"
        "left", "sharp left" -> "←"
        "right", "sharp right" -> "→"
        else -> "↑"
    }
    val direction = when {
        "left" in side -> " a la izquierda"
        "right" in side -> " a la derecha"
        else -> ""
    }
    val action = when (m.getString("type")) {
        "arrive" -> return Turn(offset, "Destino", "⚑", time)
        "roundabout", "rotary", "roundabout turn" -> {
            val exit = m.optInt("exit")
            val label = if (exit > 0) "Rotonda, salida $exit" else "Entra en la rotonda"
            return Turn(offset, label, "↺", time)
        }
        "exit roundabout", "exit rotary" -> "Sal de la rotonda"
        "merge", "on ramp" -> "Incorpórate$direction"
        "off ramp" -> "Toma la salida$direction"
        "fork" -> "Mantente$direction"
        else -> when {
            side == "uturn" -> "Cambia de sentido"
            direction.isEmpty() -> "Continúa"
            else -> "Gira$direction"
        }
    }
    val road = step.optString("name").ifBlank { step.optString("ref") }.take(65)
    return Turn(offset, action + if (road.isBlank()) "" else " por $road", arrow, time)
}

internal const val MAP_AGENT = "Vaylo/0.6.0 (Android, https://github.com/IraitzZZ/Vaylo)"

internal suspend fun calculateRoute(from: Point, to: Point): RoadRoute = withContext(Dispatchers.IO) {
    val url = "https://router.project-osrm.org/route/v1/driving/" + from.osrm() + ";" + to.osrm() +
        "?steps=true&geometries=geojson&overview=false"
    val request = URL(url).openConnection() as HttpURLConnection
    try {
        request.setRequestProperty("User-Agent", MAP_AGENT)
        request.connectTimeout = 8000
        request.readTimeout = 15000
        request.instanceFollowRedirects = false
        check(request.responseCode == 200)
        val bytes = request.inputStream.use { it.readNBytes(6_000_001) }
        check(bytes.size <= 6_000_000)
        val root = JSONObject(String(bytes, Charsets.UTF_8))
        val waypoints = root.getJSONArray("waypoints")
        for (i in 0..1) check(waypoints.getJSONObject(i).getDouble("distance") < 500)
        val route = root.getJSONArray("routes").getJSONObject(0)
        val steps = route.getJSONArray("legs").getJSONObject(0).getJSONArray("steps")
        val line = mutableListOf<Point>()
        val turns = mutableListOf<Turn>()
        var distance = 0.0
        var seconds = 0.0
        for (i in 0 until steps.length()) {
            val step = steps.getJSONObject(i)
            turns.add(instruction(step, distance, seconds))
            seconds += step.getDouble("duration")
            val coords = step.getJSONObject("geometry").getJSONArray("coordinates")
            for (j in 0 until coords.length()) {
                val pair = coords.getJSONArray(j)
                val point = Point(pair.getDouble(1), pair.getDouble(0))
                val last = line.lastOrNull()
                if (point == last) continue
                if (last != null) distance += last.distance(point)
                line.add(point)
            }
        }
        check(line.size > 1 && turns.size > 1)
        RoadRoute(line, turns, seconds.roundToInt())
    } finally {
        request.disconnect()
    }
}

internal suspend fun searchPlaces(context: Context, query: String): List<Place> {
    val pair = query.trim().split(',').map { it.trim().toDoubleOrNull() }
    if (pair.size == 2) {
        val lat = pair[0]
        val lon = pair[1]
        if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
            return listOf(Place(query, Point(lat, lon)))
        }
    }
    if (!Geocoder.isPresent()) return emptyList()
    return withTimeoutOrNull(10000) {
        suspendCancellableCoroutine<List<Place>> { result ->
            Geocoder(context, Locale.getDefault()).getFromLocationName(query, 5,
                object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) {
                        result.resume(addresses.filter { it.hasLatitude() && it.hasLongitude() }.map {
                            Place(it.getAddressLine(0) ?: query, Point(it.latitude, it.longitude))
                        })
                    }
                    override fun onError(errorMessage: String?) { result.resume(emptyList()) }
                })
        }
    }.orEmpty()
}
