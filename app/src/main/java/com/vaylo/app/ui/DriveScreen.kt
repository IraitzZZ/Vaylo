package com.vaylo.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.vaylo.app.communication.mesh.GroupInvite
import com.vaylo.app.communication.mesh.NeighborStatus
import com.vaylo.app.communication.mesh.meshAlias
import com.vaylo.app.communication.voice.GroupVoiceState
import com.vaylo.app.communication.voice.VoiceGroup
import com.vaylo.app.communication.voice.VoicePhase
import com.vaylo.app.ui.group.VoiceControls
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val asphalt = Color(0xFF101722)
private val panelColor = Color(0xFF1C2A3B)
private val muted = Color(0xFFCCD8E8)
private val mint = Color(0xFF74EDC7)
private val coral = Color(0xFFFF9E9B)
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

@Composable
internal fun DriveScreen(
    nav: Navigator, messages: List<RideMessage>, book: RideBook, log: RideLog,
    save: (RideBook) -> Unit, sharing: Boolean,
    group: VoiceGroup, voice: GroupVoiceState, invitation: GroupInvite?,
) {
    var revision by remember { mutableIntStateOf(0) }
    val signal = gpsSignal(nav, revision)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var exit by rememberSaveable { mutableStateOf(false) }
    var voiceOpen by rememberSaveable { mutableStateOf(false) }
    var view by rememberSaveable { mutableStateOf("route") }
    val boards = listOf("route" to "Ruta", sportPanel.id to sportPanel.name, "track" to "Seguimiento") +
        nav.settings.panels.map { it.id to it.name }
    val board = boards.firstOrNull { it.first == view } ?: boards.first()
    BackHandler {
        if (board.first == "route") exit = true else view = "route"
    }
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
    val online = internetAvailable()
    val alert = warning?.text ?: when {
        speeding -> "Aviso personal · ${nav.limit} km/h"
        nav.problem != null -> nav.problem
        !online -> "Sin internet · Mapa parcial"
        silent -> "Indicaciones de voz no disponibles"
        else -> null
    }

    Surface(Modifier.fillMaxSize(), color = asphalt, contentColor = Color.White) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(8.dp)) {
            val landscape = maxWidth > maxHeight && maxWidth >= 510.dp
            val voiceWidth = (maxWidth * .30f).coerceIn(180.dp, 320.dp)
            val voiceHeight = maxHeight * .35f
            val route: @Composable (Modifier) -> Unit = { modifier ->
                DriveMap(nav, modifier, signal, elapsed, now, alert, speeding, peers) { revision++ }
            }
            val content: @Composable (Modifier) -> Unit = { modifier ->
                Box(modifier) {
                    when (board.first) {
                        "route" -> route(Modifier.fillMaxSize())
                        "track" -> StreetMap(nav, Modifier.fillMaxSize(), night = true, showTrack = true, peers = peers) {
                            Surface(Modifier.padding(8.dp), color = panelColor,
                                contentColor = Color.White, shape = MaterialTheme.shapes.medium) {
                                Text(meters(nav.distance) + " recorridos" +
                                    if (sharing) " · Compartiendo posición" else "", Modifier.padding(12.dp))
                            }
                        }
                        else -> {
                            val panel = if (board.first == sportPanel.id) sportPanel
                                else nav.settings.panels.firstOrNull { it.id == board.first } ?: sportPanel
                            DashboardPage(panel, nav, elapsed, now, alert)
                        }
                    }
                }
            }
            val controls: @Composable () -> Unit = {
                var menu by remember { mutableStateOf(false) }
                Box {
                    DriveButton(R.drawable.ic_menu, "Cuadros · ${board.second}", { menu = true })
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        boards.forEach { (id, name) ->
                            DropdownMenuItem(text = { Text(name) }, onClick = {
                                view = id
                                menu = false
                            })
                        }
                    }
                }
                DriveButton(
                    if (nav.voice && !silent) R.drawable.ic_sound else R.drawable.ic_mute,
                    if (nav.voice) "Silenciar indicaciones" else "Activar indicaciones",
                    nav::toggleSpeech,
                )
                DriveButton(R.drawable.ic_close, "Finalizar viaje", { exit = true }, color = coral)
            }
            val voicePanel: @Composable (Modifier) -> Unit = { modifier ->
                DriveVoicePanel(voice, modifier, { voiceOpen = true }) { group.service?.mute(!voice.micMuted) }
            }
            if (landscape) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.width(56.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(timeFormat.format(Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())),
                            Modifier.padding(vertical = 4.dp), color = muted, style = MaterialTheme.typography.labelLarge)
                        controls()
                    }
                    content(Modifier.weight(1f).fillMaxHeight())
                    voicePanel(Modifier.width(voiceWidth).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(painterResource(vehicleIcon(nav.mode)), nav.mode, tint = mint)
                        Text(nav.mode, Modifier.weight(1f), color = muted, maxLines = 1,
                            style = MaterialTheme.typography.titleMedium)
                        controls()
                    }
                    content(Modifier.weight(1f).fillMaxWidth())
                    voicePanel(Modifier.fillMaxWidth().heightIn(max = voiceHeight))
                }
            }
        }
    }

    if (voiceOpen) AlertDialog(
        onDismissRequest = { voiceOpen = false },
        text = {
            val mesh by group.meshState.collectAsState()
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VoiceControls(group, invitation)
                if (!voice.phase.active && mesh.neighbors.none { it.status == NeighborStatus.Connected }) {
                    Text("Conecta con tus compañeros desde Grupo antes de iniciar la voz.")
                }
            }
        },
        confirmButton = { TextButton({ voiceOpen = false }) { Text("Listo") } },
    )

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
private fun DriveMap(
    nav: Navigator, modifier: Modifier, signal: Signal, elapsed: Int, now: Long, alert: String?,
    speeding: Boolean, peers: List<Place>, retryGps: () -> Unit,
) {
    val guide = nav.guide
    val route = nav.route
    Surface(modifier, shape = MaterialTheme.shapes.large, color = panelColor) {
        StreetMap(nav, Modifier.fillMaxSize(), night = true, peers = peers, zoomButtons = true) {
            Column(Modifier.align(Alignment.TopStart).padding(8.dp).widthIn(max = 270.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (guide != null || route != null) {
                    Surface(color = Color(0xFF17483E), contentColor = Color.White, shape = MaterialTheme.shapes.large) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            val title = when {
                                guide == null -> "Situando en ruta…"
                                guide.arrived -> "Has llegado"
                                guide.offRoute -> "Fuera de ruta"
                                else -> "${guide.turn.arrow}  ${meters(guide.next)}"
                            }
                            Text(title, color = mint, style = MaterialTheme.typography.titleLarge)
                            if (guide?.offRoute == true) {
                                TextButton(nav::calculate, enabled = !nav.loading,
                                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                                    Text(if (nav.loading) "Calculando…" else "Recalcular")
                                }
                            } else if (guide != null && !guide.arrived) {
                                Text(guide.turn.text, style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (signal != Signal.Active) GpsButton(signal, retry = retryGps)
                if (alert != null) {
                    Surface(color = asphalt, contentColor = coral, shape = MaterialTheme.shapes.medium) {
                        Text(alert, Modifier.padding(8.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Surface(Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 28.dp),
                color = asphalt, contentColor = Color.White, shape = MaterialTheme.shapes.large) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(nav.speed?.toString() ?: "—", color = if (speeding) coral else Color.White,
                            fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 34.sp)
                        Text("km/h", color = muted, style = MaterialTheme.typography.labelMedium)
                    }
                    Column {
                        val arrival = guide?.takeUnless { it.offRoute || it.arrived }
                        Text(arrival?.let { durationLabel(it.seconds) } ?: durationLabel(elapsed),
                            color = mint, style = MaterialTheme.typography.titleMedium)
                        Text(if (arrival == null) meters(nav.distance) + " recorridos"
                            else meters(arrival.left) + " · " + timeFormat.format(
                                Instant.ofEpochMilli(now + arrival.seconds * 1000L).atZone(ZoneId.systemDefault())),
                            color = muted, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            if (signal == Signal.Active) Box(Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 10.dp)) {
                DriveButton(R.drawable.ic_locate, "Centrar en mi posición", { nav.following = true }, mint)
            }
        }
    }
}

@Composable
private fun DriveVoicePanel(voice: GroupVoiceState, modifier: Modifier, manage: () -> Unit, mute: () -> Unit) {
    Surface(modifier, color = panelColor, contentColor = Color.White, shape = MaterialTheme.shapes.large) {
        val active = voice.phase == VoicePhase.Running
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(manage, Modifier.weight(1f), contentPadding = PaddingValues(0.dp)) {
                    Column(Modifier.fillMaxWidth()) {
                        Text("Grupo de voz", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text(when (voice.phase) {
                            VoicePhase.Running -> "${voice.members.size + 1} en el canal"
                            VoicePhase.Starting -> "Conectando…"
                            VoicePhase.LinkLost -> "Conexión perdida"
                            VoicePhase.Failed -> "Error de audio"
                            VoicePhase.PermissionDenied -> "Permiso de micrófono pendiente"
                            VoicePhase.Idle -> "Canal inactivo"
                        }, color = if (active) mint else muted, style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (active) DriveButton(
                    if (voice.micMuted) R.drawable.ic_mic_off else R.drawable.ic_mic,
                    if (voice.micMuted) "Activar micrófono" else "Silenciar micrófono",
                    mute, if (voice.micMuted) coral else mint,
                )
            }
            if (active) {
                HorizontalDivider(color = muted.copy(alpha = .23f))
                LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    item { DriveVoiceMember("Tú", voice.micMuted) }
                    items(voice.members, key = { it.participant.toString() }) { member ->
                        DriveVoiceMember(meshAlias(member.participant), member.micMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun DriveVoiceMember(name: String, micMuted: Boolean) {
    Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(painterResource(if (micMuted) R.drawable.ic_mic_off else R.drawable.ic_mic),
            if (micMuted) "Micrófono silenciado" else "Micrófono activo",
            Modifier.size(18.dp), tint = if (micMuted) muted else mint)
        Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun DriveButton(icon: Int, label: String, action: () -> Unit, color: Color = Color.White) {
    FilledTonalIconButton(action, modifier = Modifier.size(48.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = asphalt, contentColor = color)) {
        Icon(painterResource(icon), label)
    }
}
