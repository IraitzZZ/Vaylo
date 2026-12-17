package com.vaylo.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vaylo.app.MotorcycleRide
import com.vaylo.app.R
import com.vaylo.app.RideBook
import com.vaylo.app.communication.RideMessage
import com.vaylo.app.ui.theme.VayloRed
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val asphalt = Color(0xFF101014)
private val muted = Color(0xFFD1CDD6)
private val coral = Color(0xFFFF7184)

@Composable
internal fun DriveScreen(nav: Navigator, messages: List<RideMessage>, book: RideBook, log: RideLog,
                         save: (RideBook) -> Unit, sharing: Boolean) {
    var revision by remember { mutableIntStateOf(0) }
    val signal = gpsSignal(nav, revision)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var exit by rememberSaveable { mutableStateOf(false) }
    BackHandler { exit = true }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val elapsed = ((now - nav.started) / 1000).toInt().coerceAtLeast(0)
    val peers = recentPositions(messages, now)
    val warning = groupWarning(messages, now)
    val speeding = nav.limit > 0 && (nav.speed ?: 0) > nav.limit
    val silent = driveVoice(nav, warning, speeding)
    val guidance = nav.guide
    val online = internetAvailable()
    val alert = when {
        warning != null -> warning.text
        speeding -> "Aviso personal · " + nav.limit + " km/h"
        nav.problem != null -> nav.problem
        else -> null
    }
    val map: @Composable (Modifier) -> Unit = { size ->
        StreetMap(nav, size, night = true) {
            if (!online && alert == null) {
                Text("Sin internet · Mapa parcial", Modifier.align(Alignment.TopCenter)
                    .background(asphalt).padding(10.dp), color = Color.White)
            }

        }
    }
    val dashboard: @Composable (Modifier) -> Unit = { size ->
        Column(size.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (silent) Text("Voz en español no disponible", color = coral)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val speedColor = if (speeding) coral else Color.White
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(nav.speed?.toString() ?: "—", color = speedColor, fontWeight = FontWeight.Bold,
                        fontSize = if (nav.mode == "Moto") 54.sp else 46.sp, lineHeight = 58.sp, maxLines = 1)
                    Text("km/h", color = muted, style = MaterialTheme.typography.labelLarge)
                }
                Column(Modifier.weight(1f)) {
                    when {
                        signal != Signal.Active -> {
                            Text("Sin posición", style = MaterialTheme.typography.titleLarge)
                            Text("Se necesita GPS preciso", color = muted)
                        }
                        guidance == null -> {
                            Text(meters(nav.distance), style = MaterialTheme.typography.headlineMedium)
                            Text(if (nav.route == null) "Viaje libre" else "Situando en ruta…", color = muted)
                        }
                        guidance.arrived -> Text("Has llegado", style = MaterialTheme.typography.headlineMedium)
                        guidance.offRoute -> {
                            Text("Fuera de ruta", color = coral, style = MaterialTheme.typography.titleMedium)
                            Button(nav::calculate, enabled = !nav.loading) {
                                Text(if (nav.loading) "Calculando…" else "Recalcular")
                            }
                        }
                        else -> {
                            Text(guidance.turn.arrow + "  " + meters(guidance.next), color = coral,
                                style = MaterialTheme.typography.headlineMedium)
                            Text(guidance.turn.text, style = MaterialTheme.typography.titleMedium,
                                maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            HorizontalDivider(color = Color(0xFF393840))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (guidance != null && !guidance.offRoute && !guidance.arrived) {
                    val eta = Instant.ofEpochMilli(now + guidance.seconds * 1000L).atZone(ZoneId.systemDefault())
                    Metric("Llegada", eta.format(DateTimeFormatter.ofPattern("HH:mm")))
                    Metric("Quedan", meters(guidance.left))
                    Metric("Tiempo", durationLabel(guidance.seconds))
                } else {
                    Metric("Hora", clock(now).takeLast(5))
                    Metric("Duración", durationLabel(elapsed))
                    Metric("Altitud", nav.fix?.takeIf { it.hasAltitude() }?.let {
                        it.altitude.roundToInt().toString() + " m"
                    } ?: "—")
                }
            }
        }
    }
    Surface(Modifier.fillMaxSize(), color = asphalt, contentColor = Color.White) {
        val labels = listOf("Ruta", "Deportivo", "Seguimiento") + nav.settings.panels.map { it.name }
        val pager = rememberPagerState { labels.size }
        val scope = rememberCoroutineScope()
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (signal == Signal.Active) {
                    Icon(painterResource(vehicleIcon(nav.mode)), null, tint = coral)
                    Text(nav.mode + " · GPS ±" + nav.fix?.accuracy?.roundToInt() + " m",
                        Modifier.weight(1f), color = muted, style = MaterialTheme.typography.labelLarge)
                } else GpsButton(signal, Modifier.weight(1f)) { revision++ }
                FilledTonalIconButton(nav::toggleSpeech, modifier = Modifier.size(50.dp)) {
                    Icon(painterResource(if (nav.voice && !silent) R.drawable.ic_sound else R.drawable.ic_mute),
                        if (nav.voice) "Silenciar" else "Activar voz")
                }
                FilledIconButton({ exit = true }, modifier = Modifier.size(50.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = VayloRed, contentColor = Color.White)) {
                    Icon(painterResource(R.drawable.ic_close), "Finalizar viaje")
                }
            }

            PrimaryScrollableTabRow(selectedTabIndex = pager.currentPage, edgePadding = 6.dp,
                containerColor = asphalt, contentColor = Color.White) {
                labels.forEachIndexed { index, label ->
                    Tab(selected = pager.currentPage == index,
                        onClick = { scope.launch { pager.animateScrollToPage(index) } },
                        text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) })
                }
            }
            if (alert != null) Text(alert, Modifier.fillMaxWidth().background(VayloRed).padding(7.dp),
                color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { page ->
                when (page) {
                    0 -> BoxWithConstraints(Modifier.fillMaxSize()) {
                        if (maxWidth > maxHeight) {
                            val width = minOf(360.dp, maxWidth * .47f)
                            Row {
                                dashboard(Modifier.width(width).fillMaxHeight())
                                map(Modifier.weight(1f).fillMaxHeight())
                            }
                        } else {
                            val panelHeight = maxHeight * .52f
                            Column {
                                map(Modifier.weight(1f).fillMaxWidth())
                                dashboard(Modifier.fillMaxWidth().heightIn(max = panelHeight))
                            }
                        }
                    }
                    1 -> DashboardPage(sportPanel, nav, elapsed, now, alert)
                    2 -> StreetMap(nav, Modifier.fillMaxSize(), night = true, showTrack = true, peers = peers) {
                        Surface(Modifier.align(Alignment.TopStart).padding(10.dp),
                            color = asphalt, contentColor = Color.White, shape = MaterialTheme.shapes.medium) {
                            Text(meters(nav.distance) + " recorridos" +
                                if (sharing) " · Compartiendo posición" else "", Modifier.padding(12.dp))
                        }
                    }
                    else -> nav.settings.panels.getOrNull(page - 3)?.let {
                        DashboardPage(it, nav, elapsed, now, alert)
                    }
                }
            }
        }
    }
    if (exit) {
        val vehicles = book.garage.filter { log.vehicleType(it.id) == nav.mode }
        var chosen by rememberSaveable { mutableIntStateOf(0) }
        AlertDialog(onDismissRequest = { exit = false }, title = { Text("Finalizar viaje") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(nav.mode + " · " + durationLabel(elapsed) + " · " + meters(nav.distance),
                        style = MaterialTheme.typography.titleMedium)
                    Hint("Distancia aproximada por GPS en primer plano. Se guarda en el perfil en kilómetros enteros.")
                    if (vehicles.isNotEmpty()) {
                        val options = listOf("Sin asociar") + vehicles.mapIndexed { i, v -> (i+1).toString() + " · " + v.name }
                        VehicleOptions(options, options[chosen]) { chosen = options.indexOf(it) }
                    }
                    SecondaryAction({ nav.finish() }) { Text("Salir sin guardar") }
                }
            },
            confirmButton = {
                TextButton({
                    save(book.record(MotorcycleRide(nav.started, (nav.distance / 1000).roundToInt(),
                        vehicles.getOrNull(chosen - 1)?.name, type = nav.mode, durationSeconds = elapsed)))
                    nav.finish()
                }) { Text("Guardar salida") }
            },
            dismissButton = { TextButton({ exit = false }) { Text("Continuar") } })
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, color = muted, style = MaterialTheme.typography.labelMedium)
    }
}
