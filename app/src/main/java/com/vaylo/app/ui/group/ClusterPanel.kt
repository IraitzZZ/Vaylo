package com.vaylo.app.ui.group

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.vaylo.app.communication.mesh.ClusterState
import com.vaylo.app.communication.mesh.ClusterStatus
import com.vaylo.app.communication.mesh.GroupInvite
import com.vaylo.app.communication.mesh.MeshMessage
import com.vaylo.app.communication.mesh.MeshNeighbor
import com.vaylo.app.communication.mesh.NeighborStatus
import com.vaylo.app.communication.mesh.meshAlias
import com.vaylo.app.communication.voice.VoiceGroup
import com.vaylo.app.communication.voice.VoicePhase

@Composable
internal fun ClusterPanel(advanced: Boolean) {
    val context = LocalContext.current.applicationContext
    val group = remember(context) { VoiceGroup.get(context) }
    val state by group.meshState.collectAsState()
    val voice by group.voiceState.collectAsState()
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
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(if (advanced) R.string.mesh_title else R.string.invite_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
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
                if (connected.isNotEmpty() || voice.phase != VoicePhase.Idle) {
                    VoiceControls(group, state.invitation)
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
                MeshMessages(state, session::send)
                SecondaryAction(onClick = group::stopGroup) {
                    Text(stringResource(if (advanced) R.string.mesh_stop else R.string.invite_leave))
                }
            } else {
                if (voice.phase != VoicePhase.Idle) VoiceControls(group, null)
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
private fun VoiceControls(group: VoiceGroup, invitation: GroupInvite?) {
    val context = LocalContext.current
    val voice by group.voiceState.collectAsState()
    val mesh by group.meshState.collectAsState()
    var code by remember { mutableStateOf("") }
    var subgroup by rememberSaveable { mutableStateOf(false) }
    val sessionCode = if (subgroup || invitation == null) code else invitation.code
    val requestAudio = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            group.start(sessionCode)
        } else {
            group.permissionDenied()
        }
    }

    HorizontalDivider()
    Text(
        stringResource(R.string.voice_title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    when (voice.phase) {
        VoicePhase.Starting -> Text(stringResource(R.string.voice_starting))
        VoicePhase.Running -> {
            Text(stringResource(R.string.voice_active))
            val unknown = stringResource(R.string.voice_route_pending)
            Text(stringResource(R.string.voice_input, voice.route.microphone ?: unknown))
            Text(stringResource(R.string.voice_output, voice.route.speaker ?: unknown))
            FilterChip(
                selected = voice.micMuted,
                onClick = { group.service?.mute(!voice.micMuted) },
                label = { Text(stringResource(R.string.voice_mute)) },
            )
            FilterChip(
                selected = voice.deafened,
                onClick = { group.service?.deafen(!voice.deafened) },
                label = { Text(stringResource(R.string.voice_deafen)) },
            )
            SecondaryAction(onClick = { group.service?.end(keepMesh = true) }) { Text("Terminar voz") }
        }
        else -> {
            if (voice.phase == VoicePhase.PermissionDenied) Text(stringResource(R.string.voice_permission))
            if (voice.phase == VoicePhase.Failed) Text(stringResource(R.string.voice_failed))
            if (voice.phase == VoicePhase.LinkLost) Text(stringResource(R.string.voice_link_lost))
            if (mesh.neighbors.any { it.status == NeighborStatus.Connected }) {
                if (invitation != null) {
                    FilterChip(selected = subgroup, onClick = { subgroup = !subgroup },
                        label = { Text("Canal de voz por código") })
                }
                if (invitation == null || subgroup) {
                    Text(stringResource(R.string.voice_setup), style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = code,
                        onValueChange = { if (it.length <= 32) code = it },
                        label = { Text(stringResource(R.string.voice_code)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                } else {
                    Text(stringResource(R.string.invite_voice_hint), style = MaterialTheme.typography.bodyMedium)
                }
                PrimaryAction(
                    enabled = sessionCode.trim().length >= 6,
                    onClick = {
                        val missing = listOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
                            .filter { context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
                        if (missing.isEmpty()) group.start(sessionCode)
                        else requestAudio.launch(missing.toTypedArray())
                    },
                ) { Text(stringResource(R.string.voice_start)) }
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
        PrimaryAction(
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
