package com.vaylo.app.ui.group

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vaylo.app.R
import com.vaylo.app.communication.mesh.ClusterSession
import com.vaylo.app.communication.mesh.ClusterState
import com.vaylo.app.communication.mesh.ClusterStatus
import com.vaylo.app.communication.mesh.MeshMessage
import com.vaylo.app.communication.mesh.MeshNeighbor
import com.vaylo.app.communication.mesh.NeighborStatus
import com.vaylo.app.communication.mesh.meshAlias

@Composable
internal fun ClusterPanel() {
    val context = LocalContext.current.applicationContext
    var state by remember { mutableStateOf(ClusterState()) }
    val session = remember(context) { ClusterSession(context) { state = it } }
    DisposableEffect(session) { onDispose { session.stop() } }
    val requestPermissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { granted ->
        if (ClusterSession.permissions.all { granted[it] == true }) session.start()
        else session.permissionDenied()
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.mesh_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(stringResource(R.string.mesh_privacy), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(state.status.message),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (state.status.active) {
                Text(stringResource(R.string.mesh_alias, state.alias))
                state.neighbors.forEach { neighbor ->
                    HorizontalDivider()
                    NeighborRow(neighbor, session)
                }
                MeshMessages(state, session::send)
                OutlinedButton(onClick = { session.stop() }) {
                    Text(stringResource(R.string.mesh_stop))
                }
            } else {
                Button(onClick = {
                    if (ClusterSession.permissions.all {
                            context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
                        }) {
                        session.start()
                    } else {
                        requestPermissions.launch(ClusterSession.permissions.toTypedArray())
                    }
                }) {
                    Text(stringResource(R.string.mesh_start))
                }
            }
        }
    }
}

@Composable
private fun NeighborRow(neighbor: MeshNeighbor, session: ClusterSession) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val name = neighbor.name.ifBlank { stringResource(R.string.nearby_unknown_peer) }
        Text(name, style = MaterialTheme.typography.titleMedium)
        Text(stringResource(neighbor.status.message))
        val code = neighbor.code
        when {
            code != null -> {
                Text(stringResource(R.string.mesh_code, code))
                Button(onClick = { session.verify(neighbor.endpoint, true) }) {
                    Text(stringResource(R.string.mesh_match))
                }
                OutlinedButton(onClick = { session.verify(neighbor.endpoint, false) }) {
                    Text(stringResource(R.string.mesh_reject))
                }
            }
            neighbor.canConnect -> OutlinedButton(onClick = { session.connect(neighbor.endpoint) }) {
                Text(stringResource(R.string.nearby_connect, name))
            }
            neighbor.status == NeighborStatus.Connected ->
                OutlinedButton(onClick = { session.disconnect(neighbor.endpoint) }) {
                    Text(stringResource(R.string.mesh_disconnect, name))
                }
        }
    }
}

@Composable
private fun MeshMessages(state: ClusterState, send: (String) -> Unit) {
    if (state.neighbors.any { it.status == NeighborStatus.Connected } && !state.atCapacity) {
        var text by remember { mutableStateOf("") }
        OutlinedTextField(
            value = text,
            onValueChange = { if (it.length <= MeshMessage.MAX_TEXT_LENGTH) text = it },
            label = { Text(stringResource(R.string.nearby_message_label)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Button(
            onClick = {
                send(text.trim())
                text = ""
            },
            enabled = text.isNotBlank(),
        ) {
            Text(stringResource(R.string.nearby_send))
        }
    }
    if (state.atCapacity) Text(stringResource(R.string.mesh_capacity))
    if (state.transferFailed) Text(stringResource(R.string.mesh_transfer_failed))
    Column(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        state.lastMessage?.let { message ->
            Text(stringResource(R.string.mesh_received, meshAlias(message.sender), message.hopsTaken))
            Text(message.text, style = MaterialTheme.typography.bodyLarge)
        }
        val route = state.route
        Text(
            if (route == null) stringResource(R.string.mesh_no_route)
            else stringResource(R.string.mesh_route, route.origin, route.via.name, route.hops),
        )
    }
}

private val ClusterStatus.message: Int
    get() = when (this) {
        ClusterStatus.Idle -> R.string.mesh_idle
        ClusterStatus.Starting -> R.string.mesh_starting
        ClusterStatus.Searching -> R.string.mesh_searching
        ClusterStatus.Ready -> R.string.mesh_ready
        ClusterStatus.Unavailable -> R.string.mesh_unavailable
        ClusterStatus.PermissionDenied -> R.string.mesh_permission
        ClusterStatus.Failed -> R.string.mesh_failed
    }

private val NeighborStatus.message: Int
    get() = when (this) {
        NeighborStatus.Found -> R.string.mesh_found
        NeighborStatus.Connecting -> R.string.mesh_connecting
        NeighborStatus.Verify -> R.string.mesh_verify
        NeighborStatus.AwaitingPeer -> R.string.mesh_awaiting
        NeighborStatus.Connected -> R.string.mesh_connected
        NeighborStatus.Disconnected -> R.string.mesh_disconnected
    }
