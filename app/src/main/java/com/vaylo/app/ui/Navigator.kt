package com.vaylo.app.ui

import android.app.Application
import android.location.Location
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlin.math.max
import kotlin.math.roundToInt

internal val vehicleTypes = listOf("Moto", "Coche", "Furgoneta")
internal fun RideLog.vehicleType(id: String) = get("profile:" + id).firstOrNull() ?: "Moto"
internal val Location.point get() = Point(latitude, longitude)

internal class Navigator(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("navigation", 0)
    var mode by mutableStateOf(prefs.getString("mode", "Moto") ?: "Moto")
        private set
    var voice by mutableStateOf(prefs.getBoolean("voice", true))
        private set
    var limit by mutableIntStateOf(prefs.getInt(mode, 0))
        private set
    var driving by mutableStateOf(false)
        private set
    var started by mutableLongStateOf(0L)
        private set
    var distance by mutableDoubleStateOf(0.0)
        private set
    var fix by mutableStateOf<Location?>(null)
        private set
    var guide by mutableStateOf<Guidance?>(null)
        private set
    var destination by mutableStateOf<Place?>(null)
        private set
    var route by mutableStateOf<RoadRoute?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var problem by mutableStateOf<String?>(null)
        private set
    var search by mutableStateOf<String?>(null)
    var following by mutableStateOf(true)
    private var anchor: Location? = null
    private var request: Job? = null
    private var lastRequest = -2000L
    private var progress: Double? = null
    private var matching: Job? = null

    fun choose(type: String) {
        mode = type
        prefs.edit().putString("mode", type).apply()
        limit = prefs.getInt(mode, 0)
    }

    fun threshold(value: Int) {
        limit = value
        prefs.edit().putInt(mode, value).apply()
    }

    fun toggleSpeech() {
        voice = !voice
        prefs.edit().putBoolean("voice", voice).apply()
    }

    fun start() {
        started = System.currentTimeMillis()
        distance = 0.0
        anchor = null
        following = true
        driving = true
    }

    fun finish() {
        driving = false
        anchor = null
    }

    fun target(place: Place?) {
        request?.cancel()
        matching?.cancel()
        loading = false
        destination = place
        route = null
        progress = null
        guide = null
        problem = null
        search = null
        following = place == null
    }

    fun calculate() {
        val from = fix?.point ?: return
        val to = destination?.point ?: return
        val now = SystemClock.elapsedRealtime()
        if (loading || now - lastRequest < 1200) return
        lastRequest = now
        problem = null
        loading = true
        request = viewModelScope.launch {
            try {
                val result = calculateRoute(from, to)
                ensureActive()
                route = result
                progress = null
                guide = null
                following = driving
                match()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                problem = "No se pudo calcular. Comprueba internet o elige un punto más cerca de la carretera."
            } finally {
                if (isActive) loading = false
            }
        }
    }

    private fun match() {
        matching?.cancel()
        val path = route ?: return
        val here = fix?.point ?: return
        val previous = progress
        matching = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) { path.guide(here, previous) }
            if (!result.offRoute) progress = path.length - result.left
            guide = result
        }
    }

    fun update(value: Location?) {
        if (value == null || !value.hasAccuracy() || value.accuracy > 50 ||
            SystemClock.elapsedRealtime() - value.elapsedRealtimeMillis !in 0..10000L) {
            fix = null
            anchor = null
            matching?.cancel()
            guide = null
            return
        }
        fix = value
        match()
        if (!driving || value.accuracy > 25) return
        val last = anchor
        if (last == null || value.elapsedRealtimeMillis - last.elapsedRealtimeMillis > 15000L) {
            anchor = value
            return
        }
        val dt = (value.elapsedRealtimeMillis - last.elapsedRealtimeMillis) / 1000.0
        val delta = last.distanceTo(value)
        if (value.hasSpeed() && value.speed < .7f) {
            anchor = value
        } else if (dt > 0 && delta > max(4f, value.accuracy * .65f) && delta / dt < 85) {
            distance += delta
            anchor = value
        }
    }

    val speed: Int? get() = fix?.takeIf { it.hasSpeed() }?.let { (it.speed * 3.6).roundToInt() }
}

internal fun RideLog.parked(mode: String): Place? {
    val data = get("parking:$mode")
    val lat = data.getOrNull(0)?.toDoubleOrNull() ?: return null
    val lon = data.getOrNull(1)?.toDoubleOrNull() ?: return null
    return Place("Aparcamiento · " + data.getOrNull(2).orEmpty(), Point(lat, lon))
}
