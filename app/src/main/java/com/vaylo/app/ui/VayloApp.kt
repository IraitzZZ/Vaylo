package com.vaylo.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.vaylo.app.communication.NearbyState
import com.vaylo.app.communication.WifiDirectSession
import com.vaylo.app.communication.voice.VoiceGroup
import com.vaylo.app.R
import com.vaylo.app.ui.group.ClusterPanel
import com.vaylo.app.ui.group.NearbyConnectionPanel

@Composable
fun VayloApp() {
    var section by rememberSaveable { mutableStateOf(PrototypeSection.Group) }
    val context = LocalContext.current.applicationContext
    val group = remember(context) { VoiceGroup.get(context) }
    val voice by group.voiceState.collectAsState()
    val mesh by group.meshState.collectAsState()
    var mode by rememberSaveable { mutableStateOf(GroupMode.Invite) }
    var nearbyState by remember { mutableStateOf(NearbyState()) }
    val session = remember(context) { WifiDirectSession(context) { nearbyState = it } }
    DisposableEffect(session) { onDispose { session.close() } }

    BackHandler(enabled = section != PrototypeSection.Group) {
        section = PrototypeSection.Group
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                key(section) {
                    SectionScreen(section) {
                        if (mode == GroupMode.Invite) {
                            ClusterPanel(advanced = false)
                            if (!mesh.status.active && !voice.phase.active) {
                                TextButton(onClick = { mode = GroupMode.ManualMesh }) {
                                    Text(stringResource(R.string.invite_advanced))
                                }
                            }
                        } else {
                            val canSwitch = !nearbyState.status.active && !mesh.status.active && !voice.phase.active
                            TextButton(onClick = { mode = GroupMode.Invite }, enabled = canSwitch) {
                                Text(stringResource(R.string.invite_back))
                            }
                            OutlinedButton(
                                onClick = {
                                    mode = if (mode == GroupMode.ManualMesh) GroupMode.Direct else GroupMode.ManualMesh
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
                }
            }
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                windowInsets = WindowInsets(0, 0, 0, 0),
            ) {
                PrototypeSection.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = section == destination,
                        onClick = {
                            if (section == PrototypeSection.Group && destination != section) {
                                session.stop()
                            }
                            section = destination
                        },
                        icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                        label = { Text(stringResource(destination.label)) },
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
