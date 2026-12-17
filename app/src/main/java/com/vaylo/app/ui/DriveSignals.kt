package com.vaylo.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioAttributes
import android.os.SystemClock
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vaylo.app.communication.RideMessage
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
internal fun internetAvailable(): Boolean {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(ConnectivityManager::class.java) }
    var online by remember { mutableStateOf(true) }
    DisposableEffect(manager) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
            override fun onLost(network: Network) { online = false }
        }
        online = manager.getNetworkCapabilities(manager.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        manager.registerDefaultNetworkCallback(callback)
        onDispose { manager.unregisterNetworkCallback(callback) }
    }
    return online
}

internal enum class Signal(val label: String) {
    Permission("Permitir GPS preciso"), Disabled("Activar ubicación"), Searching("Buscando GPS…"),
    Active("GPS"), Missing("GPS no disponible")
}

@Composable
internal fun gpsSignal(nav: Navigator, revision: Int): Signal {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val view = LocalView.current
    val manager = remember { context.getSystemService(Context.LOCATION_SERVICE) as LocationManager }
    var state by remember { mutableStateOf(Signal.Searching) }
    DisposableEffect(owner, revision, nav.driving) {
        val listener = LocationListener { nav.update(it) }
        fun stop() {
            manager.removeUpdates(listener)
            nav.update(null)
            view.keepScreenOn = false
        }
        fun start() {
            view.keepScreenOn = nav.driving
            state = when {
                context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) !=
                    PackageManager.PERMISSION_GRANTED -> Signal.Permission
                !manager.hasProvider(LocationManager.GPS_PROVIDER) -> Signal.Missing
                !manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> Signal.Disabled
                else -> try {
                    manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener)
                    Signal.Searching
                } catch (_: SecurityException) { Signal.Permission }
            }
        }
        val events = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> start()
                Lifecycle.Event.ON_PAUSE -> stop()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(events)
        onDispose {
            owner.lifecycle.removeObserver(events)
            stop()
        }
    }
    LaunchedEffect(nav) {
        while (true) {
            delay(1000)
            nav.fix?.let {
                if (SystemClock.elapsedRealtime() - it.elapsedRealtimeMillis > 10000) nav.update(null)
            }
        }
    }
    return if (nav.fix != null) Signal.Active else state
}

internal fun groupWarning(messages: List<RideMessage>, now: Long) = messages.lastOrNull {
    it.incoming && now - it.time in 0..30000L && (it.isCurrentAlert(now) ||
        it.text.startsWith("Necesito ayuda") || it.text in listOf("Necesito repostar", "Vamos a parar", "Voy más atrás"))
}

@Composable
internal fun driveVoice(nav: Navigator, message: RideMessage?, speeding: Boolean): Boolean {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    var ready by remember { mutableStateOf<TextToSpeech?>(null) }
    var unavailable by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(false) }
    DisposableEffect(owner, nav.voice) {
        var alive = true
        var engine: TextToSpeech? = null
        unavailable = false
        if (nav.voice) {
            engine = TextToSpeech(context) { status ->
                context.mainExecutor.execute {
                    val speaker = engine
                    if (alive && speaker != null) {
                        if (status == TextToSpeech.SUCCESS && speaker.setLanguage(Locale.forLanguageTag("es-ES")) >= 0) {
                            speaker.setAudioAttributes(AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                            ready = speaker
                        } else unavailable = true
                    }
                }
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            active = event == Lifecycle.Event.ON_RESUME
            if (!active) engine?.stop()
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            alive = false
            owner.lifecycle.removeObserver(observer)
            ready = null
            engine?.stop()
            engine?.shutdown()
        }
    }
    val guide = nav.guide
    val turn = guide?.turn
    val stage = when {
        guide == null -> null
        guide.arrived -> "Has llegado al destino"
        guide.offRoute -> "Fuera de ruta. Recalcula cuando estés en un lugar seguro"
        guide.next < 45 -> "Ahora"
        guide.next < 280 -> "Pronto"
        else -> null
    }
    val spoken = remember(nav.route) { mutableSetOf<String>() }
    var speedReady by remember { mutableStateOf(true) }
    var lastWarning by remember { mutableLongStateOf(-30000L) }
    LaunchedEffect(active, ready, stage, turn, speeding, nav.speed?.let { it < nav.limit - 2 }, message?.id) {
        val speaker = ready ?: return@LaunchedEffect
        if (!active) return@LaunchedEffect
        fun say(key: String, text: String) {
            if (spoken.add(key)) speaker.speak(text, TextToSpeech.QUEUE_ADD, null, key)
        }
        if (guide?.offRoute == false) spoken.remove("off")
        if (guide != null && stage != null) {
            when {
                guide.offRoute -> say("off", stage)
                guide.arrived -> say("arrive", stage)
                else -> {
                    val prefix = if (stage == "Ahora") "Ahora" else "En " + guide.next.toInt() + " metros"
                    say(stage + guide.turn.at, prefix + ", " + guide.turn.text)
                }
            }
        }
        val now = SystemClock.elapsedRealtime()
        if (speeding && speedReady && now - lastWarning >= 30000L) {
            say("speed", "Superas tu aviso de velocidad")
            lastWarning = now
            speedReady = false
        } else if (nav.speed?.let { it < nav.limit - 2 } == true) {
            spoken.remove("speed")
            speedReady = true
        }
        if (message != null) {
            val kind = message.text.split(" · ", limit = 3).getOrNull(1)
            val notice = when {
                message.text.startsWith("Necesito ayuda") -> "Alguien del grupo necesita ayuda"
                message.text == "Necesito repostar" -> "El grupo solicita repostar"
                message.text == "Vamos a parar" -> "El grupo solicita una parada"
                message.text == "Voy más atrás" -> "Un compañero se ha quedado atrás"
                kind in roadHazards -> "Aviso del grupo, $kind"
                else -> "Nuevo aviso del grupo"
            }
            say(message.id.toString(), notice)
        }
    }
    return unavailable
}
