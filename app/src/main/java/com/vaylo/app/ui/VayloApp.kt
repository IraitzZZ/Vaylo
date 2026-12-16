package com.vaylo.app.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    BackHandler(enabled = section != Section.Group) { section = Section.Group }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (tour) {
                Tour {
                    prefs.edit().putBoolean("tourSeen", true).apply()
                    tour = false
                }
                return@Column
            }
            Column(Modifier.weight(1f).widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 16.dp)) {
                Brand {
                    TextButton(onClick = { section = Section.Session }) {
                        Text(if (voice.phase.active && !voice.micMuted) "Micrófono activo" else status)
                    }
                }
                holder.SaveableStateProvider(section.name) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Cover(section)
                        if (mesh.transferFailed) Hint(stringResource(R.string.mesh_transfer_failed))
                        if (mesh.atCapacity) Hint(stringResource(R.string.mesh_capacity))
                        when (section) {
                            Section.Group -> {
                                GroupControls(mode, { mode = it }, mesh.status.active || voice.phase.active,
                                    nearbyState, session)
                                Conversation(messages)
                                Hint("Usa Vaylo en parado. Los participantes pueden leer y retransmitir los mensajes.")
                            }
                            Section.Road -> Road(messages, ready, send)
                            Section.Routes -> Routes(book, save, messages, ready, send)
                            Section.Garage -> Garage(book, save)
                            Section.Session -> Session(status, group, nearbyState.status.active, ready, send,
                                leave = { session.stop(); group.stopGroup(); mode = GroupMode.Invite; section = Section.Group },
                                replay = { tour = true })
                        }
                    }
                }
            }
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                windowInsets = WindowInsets(0, 0, 0, 0),
            ) {
                Section.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = section == destination,
                        onClick = {
                            section = destination
                        },
                        icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                        label = { Text(destination.label, fontSize = 11.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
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
        OutlinedButton(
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
