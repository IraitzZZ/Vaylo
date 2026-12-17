package com.vaylo.app.car

import android.Manifest
import android.content.Intent
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import java.util.Locale
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.View
import androidx.car.app.AppManager
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.DateTimeWithZone
import androidx.car.app.model.Distance
import androidx.car.app.model.Template
import androidx.car.app.navigation.NavigationManager
import androidx.car.app.navigation.model.Destination
import androidx.car.app.navigation.model.Maneuver
import androidx.car.app.navigation.model.MessageInfo
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.navigation.model.RoutingInfo
import androidx.car.app.navigation.model.Step
import androidx.car.app.navigation.model.TravelEstimate
import androidx.car.app.navigation.model.Trip
import androidx.car.app.validation.HostValidator
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.vaylo.app.VayloApplication
import com.vaylo.app.ui.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.TimeZone

class VayloCarService : CarAppService() {
    override fun createHostValidator(): HostValidator = HostValidator.Builder(this)
        .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample).build()

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen =
            CarNavigationScreen(carContext, (application as VayloApplication).navigator)
    }
}

private class CarNavigationScreen(context: CarContext, private val nav: Navigator) : Screen(context) {
    private val navigation = context.getCarService(NavigationManager::class.java)
    private val appManager = context.getCarService(AppManager::class.java)
    private val map = CarMap(context, nav)
    private val voice = ProjectedVoice(context)
    private var running = false
    private var updateJob: Job? = null
    private var selectedRoute: RoadRoute? = null

    init {
        navigation.setNavigationManagerCallback(object : androidx.car.app.navigation.NavigationManagerCallback {
            override fun onStopNavigation() = stop()
        })
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                voice.open()
                appManager.setSurfaceCallback(map)
                nav.listen(this@CarNavigationScreen)
                updateJob = lifecycleScope.launch {
                    while (isActive) {
                        nav.expireFix()
                        if (running && !nav.carNavigationActive) stop()
                        if (running) updateGuidance()
                        map.draw()
                        invalidate()
                        delay(1000)
                    }
                }
            }

            override fun onStop(owner: LifecycleOwner) {
                voice.close()
                updateJob?.cancel()
                nav.unlisten(this@CarNavigationScreen)
                appManager.setSurfaceCallback(null)
                map.release()
            }

            override fun onDestroy(owner: LifecycleOwner) {
                stop()
                navigation.clearNavigationManagerCallback()
            }
        })
    }

    private fun start() {
        val route = nav.route ?: return
        selectedRoute = route
        navigation.navigationStarted()
        running = true
        nav.carNavigationActive = true
        updateGuidance()
        invalidate()
    }

    private fun stop() {
        if (!running) return
        running = false
        nav.carNavigationActive = false
        selectedRoute = null
        voice.reset()
        navigation.navigationEnded()
        invalidate()
    }

    private fun updateGuidance() {
        val guidance = nav.guide
        if (nav.route !== selectedRoute || guidance?.arrived == true) {
            stop()
            return
        }
        voice.guide(guidance, nav.voice)
        val destination = nav.destination
        if (guidance == null || destination == null || guidance.offRoute) {
            navigation.updateTrip(Trip.Builder().setLoading(true).build())
            return
        }
        val next = estimate(guidance.next, guidance.seconds)
        navigation.updateTrip(Trip.Builder()
            .addDestination(Destination.Builder().setName(destination.title).build(),
                estimate(guidance.left, guidance.seconds))
            .addStep(guidance.step(), next)
            .build())
    }

    override fun onGetTemplate(): Template {
        val guidance = nav.guide
        val actions = ActionStrip.Builder()
        val template = NavigationTemplate.Builder()
        if (running) {
            actions.addAction(Action.Builder().setTitle("Terminar").setOnClickListener(::stop).build())
            when {
                guidance == null -> template.setNavigationInfo(MessageInfo.Builder("Buscando GPS").build())
                guidance.offRoute -> template.setNavigationInfo(MessageInfo.Builder("Fuera de ruta")
                    .setText("Detente para recalcular en el teléfono").build())
                else -> {
                    template.setNavigationInfo(RoutingInfo.Builder()
                        .setCurrentStep(guidance.step(), distance(guidance.next)).build())
                    template.setDestinationTravelEstimate(estimate(guidance.left, guidance.seconds))
                }
            }
        } else {
            when {
                nav.locationState() == Signal.Permission -> {
                    actions.addAction(Action.Builder().setTitle("Permitir GPS").setOnClickListener {
                        carContext.requestPermissions(listOf(Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION)) { _, _ ->
                            nav.listen(this)
                            invalidate()
                        }
                    }.build())
                    template.setNavigationInfo(MessageInfo.Builder("Ubicación precisa")
                        .setText("Concede el permiso en el teléfono").build())
                }
                nav.route != null && guidance?.arrived != true -> {
                    actions.addAction(Action.Builder().setTitle("Iniciar").setOnClickListener(::start).build())
                    template.setNavigationInfo(MessageInfo.Builder("Ruta en Vaylo")
                        .setText(nav.destination?.title ?: "Destino seleccionado").build())
                }
                else -> {
                    actions.addAction(Action.Builder().setTitle("Centrar").setOnClickListener { map.draw() }.build())
                    template.setNavigationInfo(MessageInfo.Builder(
                        if (guidance?.arrived == true) "Has llegado" else "Mapa").setText(
                        "Prepara una ruta en Vaylo con el coche estacionado").build())
                }
            }
        }
        return template.setActionStrip(actions.build()).build()
    }
}

private fun distance(meters: Double): Distance = if (meters < 1000)
    Distance.create(meters, Distance.UNIT_METERS) else Distance.create(meters / 1000, Distance.UNIT_KILOMETERS)

private fun estimate(meters: Double, seconds: Int): TravelEstimate =
    TravelEstimate.Builder(distance(meters),
        DateTimeWithZone.create(System.currentTimeMillis() + seconds * 1000L, TimeZone.getDefault()))
        .setRemainingTimeSeconds(seconds.toLong()).build()

private fun Guidance.step(): Step {
    val type = when (turn.arrow) {
        "←" -> Maneuver.TYPE_TURN_NORMAL_LEFT
        "→" -> Maneuver.TYPE_TURN_NORMAL_RIGHT
        "↖" -> Maneuver.TYPE_TURN_SLIGHT_LEFT
        "↗" -> Maneuver.TYPE_TURN_SLIGHT_RIGHT
        "↶" -> Maneuver.TYPE_U_TURN_LEFT
        "⚑" -> Maneuver.TYPE_DESTINATION
        "↺" -> Maneuver.TYPE_UNKNOWN
        else -> Maneuver.TYPE_STRAIGHT
    }
    return Step.Builder(turn.text).setManeuver(Maneuver.Builder(type).build()).build()
}

private class CarMap(private val context: CarContext, private val nav: Navigator) : SurfaceCallback {
    private var surface: SurfaceContainer? = null
    private var visible = Rect()
    private var view: StreetView? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        release()
        surface = surfaceContainer
        val width = surfaceContainer.width
        val height = surfaceContainer.height
        if (width <= 0 || height <= 0) return
        visible.set(0, 0, width, height)
        configureStreetMap(context)
        view = StreetView(context, nav, interactive = false).apply {
            measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
            layout(0, 0, width, height)
        }
        draw()
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {
        if (!visibleArea.isEmpty) visible.set(visibleArea)
        draw()
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) = release()

    fun release() {
        view?.onDetach()
        view = null
        surface = null
    }

    fun draw() {
        val target = surface?.surface ?: return
        val map = view ?: return
        if (!target.isValid) return
        val here = nav.fix?.point
        map.render(nav.route, nav.destination, here, here != null, context.isDarkMode)
        val canvas = try {
            target.lockCanvas(null)
        } catch (_: IllegalStateException) {
            return
        } catch (_: IllegalArgumentException) {
            return
        }
        try {
            map.draw(canvas)
            val label = "© OpenStreetMap · OSRM"
            val scale = (surface?.dpi ?: 160).coerceAtLeast(160) / 160f
            paint.textSize = 12 * scale
            val x = visible.left + 8 * scale
            val y = visible.bottom - 8 * scale
            paint.color = Color.rgb(16, 16, 20)
            canvas.drawRect(x - 4 * scale, y - 14 * scale,
                x + paint.measureText(label) + 4 * scale, y + 4 * scale, paint)
            paint.color = Color.WHITE
            canvas.drawText(label, x, y, paint)
        } finally {
            runCatching { target.unlockCanvasAndPost(canvas) }
        }
    }
}


private class ProjectedVoice(private val context: CarContext) {
    private var engine: TextToSpeech? = null
    private var generation = 0
    private var ready = false
    private var lastCue = ""

    fun open() {
        val token = ++generation
        engine = TextToSpeech(context.applicationContext) { status ->
            context.mainExecutor.execute {
                if (token == generation && status == TextToSpeech.SUCCESS) {
                    engine?.let { speech ->
                        ready = speech.setLanguage(Locale.forLanguageTag("es-ES")) >= 0
                        speech.setAudioAttributes(AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    }
                }
            }
        }
    }

    fun guide(guide: Guidance?, enabled: Boolean) {
        if (!enabled) {
            engine?.stop()
            return
        }
        if (!ready || guide == null) return
        val cue = when {
            guide.offRoute -> "Fuera de ruta"
            guide.next <= 45 -> "Ahora, " + guide.turn.text
            guide.next <= 250 -> "Próximo giro. " + guide.turn.text
            else -> return
        }
        val id = cue + guide.turn.at
        if (id == lastCue) return
        lastCue = id
        engine?.speak(cue, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun reset() {
        lastCue = ""
        engine?.stop()
    }

    fun close() {
        generation++
        ready = false
        engine?.shutdown()
        engine = null
    }
}
