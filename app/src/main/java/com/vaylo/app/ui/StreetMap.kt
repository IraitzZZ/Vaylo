package com.vaylo.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.vaylo.app.R
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import java.io.File
import com.vaylo.app.communication.RideMessage

private val Point.geo get() = GeoPoint(lat, lon)

internal class StreetView(context: Context, private val nav: Navigator, private val interactive: Boolean = true) : MapView(context) {
    private val density = resources.displayMetrics.density
    private val path = Polyline(this)
    private val trail = mutableListOf<Polyline>()
    private val groupMarkers = mutableListOf<Marker>()
    private var groupPlaces = emptyList<Place>()
    private val groupIcons = mutableMapOf<String, BitmapDrawable>()
    private var trailRevision = -1
    private val pin = Marker(this)
    private val gps = Marker(this)
    private var drawn: RoadRoute? = null
    private var target: Place? = null
    private var locked = false
    private var dark = false

    init {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        setTilesScaledToDpi(true)
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
        minZoomLevel = 3.0
        maxZoomLevel = 19.0
        controller.setZoom(5.5)
        controller.setCenter(GeoPoint(40.4, -3.7))
        path.outlinePaint.color = if (interactive && nav.driving) Color.rgb(112, 237, 199)
            else Color.rgb(209, 15, 54)
        path.outlinePaint.strokeWidth = 6 * density
        pin.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        pin.setOnMarkerClickListener { _, _ -> true }
        gps.icon = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.rgb(25, 99, 222))
            setStroke((3 * density).toInt(), Color.WHITE)
            setSize((22 * density).toInt(), (22 * density).toInt())
        }
        gps.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        gps.setOnMarkerClickListener { _, _ -> true }
        overlays.add(MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint) = false
            override fun longPressHelper(p: GeoPoint): Boolean {
                if (!interactive || nav.driving) return false
                val point = Point(p.latitude, p.longitude)
                nav.target(Place(point.coordinates(), point))
                return true
            }
        }))
        overlays.addAll(listOf(path, pin, gps))
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (interactive && event.actionMasked == MotionEvent.ACTION_MOVE) nav.following = false
        return super.dispatchTouchEvent(event)
    }

    fun render(route: RoadRoute?, place: Place?, here: Point?, follow: Boolean, night: Boolean, showTrack: Boolean = false, peers: List<Place> = emptyList()) {
        if (night != dark) {
            overlayManager.tilesOverlay.setColorFilter(if (night) TilesOverlay.INVERT_COLORS else null)
            dark = night
        }
        val revision = if (showTrack) nav.trackRevision else -1
        if (revision != trailRevision) {
            overlays.removeAll(trail.toSet())
            trail.clear()
            if (showTrack) nav.trackSegments().filter { it.size > 1 }.forEach { segment ->
                val trace = Polyline(this)
                trace.outlinePaint.color = Color.rgb(32, 190, 217)
                trace.outlinePaint.strokeWidth = 5 * density
                trace.setPoints(segment.map { it.geo })
                trail.add(trace)
            }
            overlays.addAll(overlays.indexOf(pin), trail)
            trailRevision = revision
        }
        if (groupPlaces != peers) {
            overlays.removeAll(groupMarkers.toSet())
            groupMarkers.clear()
            groupIcons.keys.retainAll(peers.map { it.title }.toSet())
            peers.forEach { place ->
                groupMarkers.add(Marker(this).apply {
                    position = place.point.geo
                    title = place.title
                    icon = groupIcons.getOrPut(place.title) { groupIcon(place.title) }
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                })
            }
            overlays.addAll(overlays.indexOf(gps), groupMarkers)
            groupPlaces = peers
        }
        gps.isEnabled = here != null
        if (here != null) gps.position = here.geo
        pin.isEnabled = place != null
        if (place != null) pin.position = place.point.geo
        if (target != place && place != null && !follow) {
            controller.setZoom(15.0)
            controller.setCenter(place.point.geo)
        }
        target = place
        if (drawn !== route) {
            drawn = route
            val points = route?.line.orEmpty().map { it.geo }
            path.setPoints(points)
            if (points.isNotEmpty() && !follow) {
                val box = BoundingBox.fromGeoPoints(points)
                post {
                    if (drawn === route && !nav.following && width > 0 && height > 0) {
                        zoomToBoundingBox(box, false, minOf((48 * density).toInt(), minOf(width, height) / 5))
                    }
                }
            }
        }
        if (follow && here != null) {
            if (!locked) controller.setZoom(if (nav.driving) 17.0 else 16.0)
            controller.setCenter(here.geo)
        }
        locked = follow && here != null
        invalidate()
    }
    fun showGroup(peers: List<Place>) {
        val points = (peers.map { it.point } + listOfNotNull(nav.fix?.point)).distinct().map { it.geo }
        if (points.isEmpty() || width == 0 || height == 0) return
        nav.following = false
        if (points.size == 1) {
            controller.setZoom(16.0)
            controller.setCenter(points.first())
        } else {
            zoomToBoundingBox(BoundingBox.fromGeoPoints(points), false, minOf(width, height) / 5,
                17.0, null)
        }
    }

    private fun groupIcon(name: String): BitmapDrawable {
        val label = name.take(22)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 12 * density
            typeface = Typeface.DEFAULT_BOLD
        }
        val width = (paint.measureText(label) + 16 * density).toInt().coerceAtLeast(24)
        val bitmap = Bitmap.createBitmap(width, (38 * density).toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        paint.color = Color.rgb(16, 23, 34)
        canvas.drawRoundRect(0f, 0f, canvas.width.toFloat(), 24 * density, 6 * density, 6 * density, paint)
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(label, canvas.width / 2f, 16 * density, paint)
        canvas.drawCircle(canvas.width / 2f, 31 * density, 6 * density, paint)
        paint.color = Color.rgb(25, 173, 132)
        canvas.drawCircle(canvas.width / 2f, 31 * density, 4 * density, paint)
        return BitmapDrawable(resources, bitmap)
    }

}

@Composable
internal fun StreetMap(nav: Navigator, modifier: Modifier, night: Boolean,
                       showTrack: Boolean = false, peers: List<Place> = emptyList(),
                       zoomButtons: Boolean = false, controls: @Composable BoxScope.() -> Unit) {
    val context = LocalContext.current.applicationContext
    val uri = LocalUriHandler.current
    var streetView by remember { mutableStateOf<StreetView?>(null) }
    Box(modifier) {
        AndroidView(
            factory = { activity ->
                configureStreetMap(context)
                StreetView(activity, nav).also { streetView = it }
            },
            modifier = Modifier.fillMaxSize(),
            onRelease = { it.onDetach() },
            update = { it.render(nav.route, nav.destination, nav.fix?.point, nav.following, night, showTrack, peers) },
        )
        Surface(onClick = { runCatching { uri.openUri("https://www.openstreetmap.org/copyright") } },
            modifier = Modifier.align(Alignment.BottomStart),
            color = MaterialTheme.colorScheme.surface.copy(alpha = .94f)) {
            Text("© OpenStreetMap · OSRM", Modifier.padding(6.dp, 3.dp),
                style = MaterialTheme.typography.labelSmall)
        }
        if (zoomButtons) {
            Column(Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 64.dp)) {
                if (peers.isNotEmpty()) FilledTonalIconButton({ streetView?.showGroup(peers) }, Modifier.size(48.dp)) {
                    Icon(painterResource(R.drawable.ic_group), "Ver compañeros en el mapa")
                }
                FilledTonalIconButton({ streetView?.controller?.zoomIn() }, Modifier.size(48.dp)) {
                    Icon(painterResource(R.drawable.ic_plus), "Acercar mapa")
                }
                FilledTonalIconButton({ streetView?.controller?.zoomOut() }, Modifier.size(48.dp)) {
                    Text("−", style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { contentDescription = "Alejar mapa" })
                }
            }
        }
        if (!zoomButtons && peers.isNotEmpty()) {
            FilledTonalIconButton({ streetView?.showGroup(peers) },
                Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(48.dp)) {
                Icon(painterResource(R.drawable.ic_group), "Ver compañeros en el mapa")
            }
        }
        controls()
    }
}

internal fun configureStreetMap(context: Context) {
    Configuration.getInstance().apply {
        userAgentValue = MAP_AGENT
        osmdroidBasePath = File(context.cacheDir, "osm").apply { mkdirs() }
        osmdroidTileCache = File(osmdroidBasePath, "tiles").apply { mkdirs() }
    }
}

internal fun recentPositions(messages: List<RideMessage>, now: Long): List<Place> = messages.asReversed()
    .asSequence()
    .filter { it.incoming && now - it.time in 0..90000L && it.text.startsWith("Posición GPS · ") }
    .mapNotNull { message ->
        val pair = message.text.substringAfter("Posición GPS · ").split(",", limit = 2)
        val lat = pair.getOrNull(0)?.trim()?.toDoubleOrNull()
        val lon = pair.getOrNull(1)?.trim()?.toDoubleOrNull()
        if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) null
        else Place(message.author, Point(lat, lon))
    }
    .distinctBy { it.title }
    .take(16)
    .toList()
