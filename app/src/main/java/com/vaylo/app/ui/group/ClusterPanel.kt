package com.vaylo.app.ui.group

import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.vaylo.app.ui.PrimaryAction
import com.vaylo.app.ui.SecondaryAction
import com.vaylo.app.communication.mesh.ClusterSession
import com.vaylo.app.communication.mesh.ClusterStatus
import com.vaylo.app.communication.mesh.GroupInvite
import com.vaylo.app.communication.mesh.MeshNeighbor
import com.vaylo.app.communication.mesh.NeighborStatus
import com.vaylo.app.communication.voice.VoiceGroup

@Composable
internal fun ClusterPanel(advanced: Boolean, onStart: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val group = remember(context) { VoiceGroup.get(context) }
    val state by group.meshState.collectAsState()
    val session = group.mesh
    var pendingCode by rememberSaveable { mutableStateOf<String?>(null) }
    var showQr by rememberSaveable { mutableStateOf(false) }
    var showLinks by rememberSaveable { mutableStateOf(false) }
    val connected = state.neighbors.filter { it.status == NeighborStatus.Connected }
    LaunchedEffect(connected.isNotEmpty()) { if (connected.isNotEmpty()) showQr = false }
    fun granted() = ClusterSession.permissions.all {
        context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
    }
    val requestPermissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        val invite = pendingCode?.let { GroupInvite.fromCode(it) }
        pendingCode = null
        if (granted() && (advanced || invite != null)) session.start(invite)
        else session.permissionDenied()
    }
    fun start(invite: GroupInvite?, revealQr: Boolean) {
        onStart()
        showQr = revealQr
        if (granted()) session.start(invite)
        else {
            pendingCode = invite?.code
            requestPermissions.launch(ClusterSession.permissions.toTypedArray())
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(if (advanced) R.string.mesh_title else R.string.invite_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            if (advanced) Text(stringResource(R.string.mesh_privacy), style = MaterialTheme.typography.bodyMedium)
            if (advanced || state.status.active || state.status != ClusterStatus.Idle) {
                val message = if (advanced) state.status.message else when (state.status) {
                    ClusterStatus.Starting, ClusterStatus.Searching, ClusterStatus.Ready -> when {
                        connected.isNotEmpty() -> R.string.invite_group_connected
                        state.status == ClusterStatus.Ready -> R.string.invite_wait_nearby
                        else -> R.string.invite_searching
                    }
                    else -> state.status.message
                }
                Text(stringResource(message), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            if (state.status.active) {
                Text(stringResource(R.string.mesh_alias, state.alias))
                if (!advanced && connected.isNotEmpty()) {
                    Text(stringResource(R.string.invite_connected_count, connected.size))
                    val unnamed = stringResource(R.string.nearby_unknown_peer)
                    Text(connected.joinToString(" · ") { it.name.ifBlank { unnamed } })
                }
                state.invitation?.let { InvitationCard(it, showQr) { showQr = !showQr } }
                if (!advanced && connected.isNotEmpty()) {
                    SecondaryAction(onClick = { showLinks = !showLinks }) {
                        Text(stringResource(if (showLinks) R.string.invite_hide_links else R.string.invite_manage_links))
                    }
                }
                val visibleNeighbors = when {
                    advanced -> state.neighbors
                    showLinks -> connected
                    else -> emptyList()
                }
                visibleNeighbors.forEach { neighbor ->
                    HorizontalDivider()
                    NeighborRow(neighbor, session)
                }
                SecondaryAction(onClick = group::stopGroup) {
                    Text(stringResource(if (advanced) R.string.mesh_stop else R.string.invite_leave))
                }
            } else {
                if (advanced) {
                    PrimaryAction(onClick = { start(null, false) }) { Text(stringResource(R.string.mesh_start)) }
                } else {
                    GroupInvitationEntry { invite, revealQr -> start(invite, revealQr) }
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
                PrimaryAction(onClick = { session.verify(neighbor.endpoint, true) }) {
                    Text(stringResource(R.string.mesh_match))
                }
                SecondaryAction(onClick = { session.verify(neighbor.endpoint, false) }) {
                    Text(stringResource(R.string.mesh_reject))
                }
            }
            neighbor.canConnect -> SecondaryAction(onClick = { session.connect(neighbor.endpoint) }) {
                Text(stringResource(R.string.nearby_connect, name))
            }
            neighbor.status == NeighborStatus.Connected ->
                SecondaryAction(onClick = { session.disconnect(neighbor.endpoint) }) {
                    Text(stringResource(R.string.mesh_disconnect, name))
                }
        }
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
