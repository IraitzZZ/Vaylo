package com.vaylo.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val instrument = Color(0xFF18181F)
private val instrumentRed = Color(0xFFFF4E69)
private val dim = Color(0xFFC7C4CE)

internal val sportPanel = Dashboard("sport", "Deportivo",
    listOf(Widget.Gauge, Widget.Distance, Widget.Duration, Widget.Average, Widget.Altitude))

@Composable
internal fun DashboardPage(panel: Dashboard, nav: Navigator, elapsed: Int, now: Long, warning: String?) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxWidth
        val wideGauge = width >= 580.dp && Widget.Gauge in panel.widgets
        val columns = if (width > 640.dp && !wideGauge) 3 else 2
        val widgets = if (wideGauge) panel.widgets - Widget.Gauge else panel.widgets
        val rows = buildList {
            val current = mutableListOf<Widget>()
            widgets.forEach { widget ->
                if (widget == Widget.Gauge || widget == Widget.Next || widget == Widget.Warning) {
                    if (current.isNotEmpty()) add(current.toList())
                    current.clear()
                    add(listOf(widget))
                } else {
                    current.add(widget)
                    if (current.size == columns) {
                        add(current.toList())
                        current.clear()
                    }
                }
            }
            if (current.isNotEmpty()) add(current.toList())
        }
        Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (wideGauge) {
                val gaugeSize = minOf(200.dp, this@BoxWithConstraints.maxHeight - 24.dp).coerceAtLeast(92.dp)
                Surface(Modifier.width(width * .36f).fillMaxHeight(), color = instrument,
                    contentColor = Color.White, shape = MaterialTheme.shapes.large) {
                    Box(contentAlignment = Alignment.Center) { SpeedGauge(nav, gaugeSize) }
                }
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { widget ->
                            Surface(Modifier.weight(1f), color = instrument, contentColor = Color.White,
                                shape = MaterialTheme.shapes.large) {
                                if (widget == Widget.Gauge) SpeedGauge(nav)
                                else Column(Modifier.padding(13.dp)) {
                                    Text(widget.title, color = dim, style = MaterialTheme.typography.labelLarge)
                                    Text(widgetValue(widget, nav, elapsed, now, warning),
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun widgetValue(widget: Widget, nav: Navigator, elapsed: Int, now: Long, warning: String?): String {
    val fix = nav.fix
    val guide = nav.guide?.takeUnless { it.offRoute }
    return when (widget) {
        Widget.Gauge, Widget.Speed -> nav.speed?.let { "$it km/h" }
        Widget.Distance -> meters(nav.distance)
        Widget.Duration -> durationLabel(elapsed)
        Widget.Average -> if (elapsed < 5) null else "%.0f km/h".format(nav.distance * 3.6 / elapsed)
        Widget.Clock -> clock(now).takeLast(5)
        Widget.Altitude -> fix?.takeIf { it.hasAltitude() }?.let { "${it.altitude.roundToInt()} m" }
        Widget.Accuracy -> fix?.let { "±${it.accuracy.roundToInt()} m" }
        Widget.Heading -> fix?.takeIf { it.hasBearing() }?.let { "${it.bearing.roundToInt()}°" }
        Widget.Arrival -> guide?.let { clock(now + it.seconds * 1000L).takeLast(5) }
        Widget.Remaining -> guide?.let { meters(it.left) }
        Widget.Next -> guide?.let { if (it.arrived) "Has llegado" else it.turn.arrow + " " + it.turn.text }
        Widget.Warning -> warning ?: "Sin avisos"
        Widget.Destination -> nav.destination?.title
    } ?: "—"
}

@Composable
private fun SpeedGauge(nav: Navigator, diameter: androidx.compose.ui.unit.Dp = 200.dp) {
    val speed = nav.speed
    val alert = nav.limit > 0 && (speed ?: 0) > nav.limit
    Box(Modifier.fillMaxWidth().height(diameter + 4.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(diameter)) {
            val radius = size.minDimension * .41f
            val top = Offset(center.x - radius, center.y - radius)
            val bounds = Size(radius * 2, radius * 2)
            val style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
            drawArc(Color(0xFF393844), 145f, 250f, false, top, bounds, style = style)
            if (speed != null) {
                val angle = (speed / 180f).coerceIn(0f, 1f) * 250f
                drawArc(instrumentRed, 145f, angle, false, top, bounds, style = style)
            }
            for (step in 0..18) {
                val angle = Math.toRadians(145.0 + 250.0 * step / 18.0)
                val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                val inner = radius - if (step % 3 == 0) 16.dp.toPx() else 11.dp.toPx()
                drawLine(dim, center + dir * inner, center + dir * (radius - 7.dp.toPx()), 1.dp.toPx())
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(speed?.toString() ?: "—", color = if (alert) instrumentRed else Color.White,
                fontSize = (diameter.value * .29f).sp, fontWeight = FontWeight.Bold, lineHeight = (diameter.value * .31f).sp)
            Text("km/h", color = dim)
            if (alert) Text("Aviso personal", color = instrumentRed, style = MaterialTheme.typography.labelMedium)
        }
    }
}
