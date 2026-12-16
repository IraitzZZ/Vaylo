package com.vaylo.app.ui

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.graphicsLayer
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vaylo.app.R
import com.vaylo.app.RideBook
import com.vaylo.app.communication.NearbyState
import com.vaylo.app.communication.NearbyStatus
import com.vaylo.app.communication.WifiDirectSession
import com.vaylo.app.communication.mesh.NeighborStatus
import com.vaylo.app.Connections
import com.vaylo.app.ui.group.ClusterPanel
import com.vaylo.app.ui.group.NearbyConnectionPanel

@Composable
internal fun VayloApp(connections: Connections) {
    val context = LocalContext.current.applicationContext
    val prefs = remember { context.getSharedPreferences("vaylo", Context.MODE_PRIVATE) }
    var tour by rememberSaveable { mutableStateOf(!prefs.getBoolean("tourSeen", false)) }
    var section by rememberSaveable { mutableStateOf(Section.Group) }
    var tool by rememberSaveable(section) { mutableStateOf(0) }
    val log = rememberRideLog()
    val holder = rememberSaveableStateHolder()
    var book by remember {
        mutableStateOf(prefs.getString("book", null)?.let(RideBook::decode) ?: RideBook())
    }
    val save: (RideBook) -> Unit = {
        prefs.edit().putString("book", it.encode()).apply()
        book = it
    }
    val group = connections.group
    val voice by group.voiceState.collectAsState()
    val mesh by group.meshState.collectAsState()
    OutboxDispatch(mesh, group, log)
    var mode by rememberSaveable { mutableStateOf(GroupMode.Invite) }
    val nearbyState = connections.nearby
    val session = connections.direct
    val direct = nearbyState.status == NearbyStatus.Connected
    val neighbors = mesh.neighbors.count { it.status == NeighborStatus.Connected }
    val messages = if (direct) nearbyState.messages else mesh.messages
    val ready = if (direct) !nearbyState.sending else neighbors > 0 && !mesh.atCapacity
    val send: (String) -> Unit = { text ->
        if (direct) session.send(text) else group.mesh.send(text)
        Toast.makeText(context, "Envío iniciado · Entrega sin confirmar", Toast.LENGTH_SHORT).show()
    }
    val status = when {
        direct -> "Wi-Fi Direct"
        neighbors > 0 -> "$neighbors en directo"
        mesh.status.active || nearbyState.status.active -> "Sin vecinos"
        else -> "Sin grupo"
    }
    val hadConnection = neighbors > 0 || direct
    val hasSession = mesh.status.active || nearbyState.status.active
    LaunchedEffect(hadConnection, hasSession) {
        val latest = log["link"].firstOrNull()?.substringBefore(" | ")
        val entry = if (hadConnection) "Enlace disponible" else "Sin enlace"
        if (entry != latest && (hasSession || latest == "Enlace disponible")) {
            val position = mesh.messages.lastOrNull { !it.incoming && it.text.startsWith("Km · ") }
                ?.text?.removePrefix("Km · ")
            val detail = listOfNotNull(clock(System.currentTimeMillis()), position?.let { "Última posición · $it km" })
            log.add("link", "$entry | ${detail.joinToString(" · ")}")
        }
    }
    BackHandler(enabled = tool > 0 || section != Section.Group) {
        if (tool > 0) tool = 0 else section = Section.Group
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (tour) {
                Tour {
                    prefs.edit().putBoolean("tourSeen", true).apply()
                    tour = false
                }
                return@Column
            }
            NavigationFrame(section, select = { destination ->
                if (section == destination) tool = 0 else section = destination
            }) { frame ->
                Column(frame.padding(horizontal = 16.dp)) {
                    Brand {
                        ConnectionBadge(status, hadConnection, voice.phase.active && !voice.micMuted) {
                            section = Section.Session
                        }
                    }
                    key(section) {
                        if (section.tools.size > 1) ToolTabs(section.tools, tool) { tool = it }
                    }
                    holder.SaveableStateProvider(section.name + "/" + tool) {
                        val entrance = remember { Animatable(0f) }
                        LaunchedEffect(Unit) { entrance.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) }
                        Column(
                            Modifier.fillMaxSize().graphicsLayer {
                                alpha = .35f + .65f * entrance.value
                                translationY = 16.dp.toPx() * (1f - entrance.value)
                            }.verticalScroll(rememberScrollState()).padding(top = 12.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (tool == 0) Cover(section, detail = when (section) {
                                Section.Group -> if (hasSession) status else "Conecta con tus compañeros"
                                Section.Road -> "Avisos y señales del grupo"
                                Section.Routes -> book.trips.firstOrNull()?.let { trip ->
                                    trip.stops.getOrNull(trip.visited)?.let { "Próxima parada · $it" } ?: trip.name
                                } ?: "Planifica el recorrido"
                                Section.Garage -> book.garage.firstOrNull()?.let { "${it.name} · ${it.km} km" }
                                    ?: "Vehículos y revisiones"
                                Section.Session -> if (voice.phase.active) "Voz conectada" else "Privacidad y ayuda"
                            })
                            if (mesh.transferFailed) Hint(stringResource(R.string.mesh_transfer_failed))
                            if (mesh.atCapacity) Hint(stringResource(R.string.mesh_capacity))
                            when (section) {
                                Section.Group -> when (tool) {
                                    1 -> GroupPlans(mesh, book, ready, send)
                                    2 -> Outbox(mesh, log)
                                    3 -> LinkHistory(mesh, log)
                                    else -> {
                                        GroupControls(mode, { mode = it }, mesh.status.active || voice.phase.active,
                                            nearbyState, session)
                                        Conversation(messages.filterNot {
                                            it.incoming && it.text.startsWith("Para Vaylo ") &&
                                                !it.text.startsWith("Para ${mesh.alias} · ")
                                        })
                                        Hint("Usa Vaylo en parado. Los participantes pueden leer y retransmitir los mensajes.")
                                    }
                                }
                                Section.Road -> when (tool) {
                                    1 -> RoadSensors(ready, send, log)
                                    else -> Road(messages, ready, send)
                                }
                                Section.Routes -> when (tool) {
                                    1 -> TripPlanning(book, messages, ready, send, group, log)
                                    2 -> TripJournal(book, log)
                                    else -> Routes(book, save, messages, ready, send, mesh, group)
                                }
                                Section.Garage -> when (tool) {
                                    1 -> RunningCosts(book, log)
                                    2 -> GarageEquipment(book, messages, ready, send, log)
                                    3 -> Diagnostics(book, log)
                                    else -> Garage(book, save)
                                }
                                Section.Session -> Session(status, group, nearbyState.status.active, ready, send, log,
                                    clear = { group.mesh.clearHistory(); session.clearHistory() },
                                    leave = { session.stop(); group.stopGroup(); mode = GroupMode.Invite; section = Section.Group },
                                    replay = { tour = true })
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class GroupMode { Invite, ManualMesh, Direct }


@Composable
private fun GroupControls(
    mode: GroupMode, change: (GroupMode) -> Unit, active: Boolean,
    nearbyState: NearbyState, session: WifiDirectSession,
) {
    if (mode == GroupMode.Invite) {
        ClusterPanel(advanced = false)
        if (!active) {
            TextButton(onClick = { change(GroupMode.ManualMesh) }) {
                Text(stringResource(R.string.invite_advanced))
            }
        }
    } else {
        val canSwitch = !nearbyState.status.active && !active
        TextButton(onClick = { change(GroupMode.Invite) }, enabled = canSwitch) {
            Text(stringResource(R.string.invite_back))
        }
        SecondaryAction(
            onClick = {
                change(if (mode == GroupMode.ManualMesh) GroupMode.Direct else GroupMode.ManualMesh)
            },
            enabled = canSwitch,
        ) {
            Text(stringResource(
                if (mode == GroupMode.ManualMesh) R.string.mesh_use_direct
                else R.string.invite_manual_mesh,
            ))
        }
        when (mode) {
            GroupMode.ManualMesh -> ClusterPanel(advanced = true)
            GroupMode.Direct -> NearbyConnectionPanel(nearbyState, session)
            GroupMode.Invite -> Unit
        }
    }
}
