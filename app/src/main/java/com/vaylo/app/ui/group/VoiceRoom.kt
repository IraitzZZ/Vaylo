package com.vaylo.app.ui.group

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vaylo.app.R
import com.vaylo.app.communication.mesh.GroupInvite
import com.vaylo.app.communication.mesh.meshAlias
import com.vaylo.app.communication.voice.VoiceGroup
import com.vaylo.app.communication.voice.VoiceMember
import com.vaylo.app.communication.voice.VoicePhase
import com.vaylo.app.ui.PrimaryAction
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VoiceChannelEntry(group: VoiceGroup, invitation: GroupInvite?, openGroupSetup: () -> Unit) {
    var showRoom by rememberSaveable { mutableStateOf(false) }
    val voice by group.voiceState.collectAsState()
    val preview = rememberVoicePreview(group, invitation, !voice.phase.active)
    val connected = voice.phase == VoicePhase.Running
    val members = if (connected) voice.members else preview
    val count = members.size + if (connected) 1 else 0
    val colors = MaterialTheme.colorScheme

    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer, border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(onClick = { showRoom = true }, modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small, color = colors.surfaceContainerHigh) {
                Row(Modifier.heightIn(min = 60.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_sound), null, Modifier.size(20.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Voz de ruta", style = MaterialTheme.typography.titleMedium)
                        Text(when {
                            count == 0 -> "Nadie en el canal"
                            count == 1 -> "1 en el canal"
                            else -> "$count en el canal"
                        }, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    }
                    Icon(painterResource(R.drawable.ic_right), null, Modifier.size(16.dp))
                }
            }
            if (connected) VoiceParticipant("Tú", voice.micMuted)
            members.take(3).forEach { member -> VoiceParticipant(meshAlias(member.participant), member.micMuted) }
            if (members.size > 3) TextButton({ showRoom = true }) {
                Text("Ver todos los participantes")
            }
        }
    }

    if (showRoom) ModalBottomSheet(onDismissRequest = { showRoom = false }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            VoiceControls(group, invitation, closeRoom = { showRoom = false }, openGroupSetup = {
                showRoom = false
                openGroupSetup()
            })
        }
    }
}

@Composable
private fun rememberVoicePreview(group: VoiceGroup, invitation: GroupInvite?, enabled: Boolean): List<VoiceMember> {
    val preview by produceState(emptyList<VoiceMember>(), group, invitation, enabled) {
        value = emptyList()
        while (enabled && invitation != null) {
            value = group.previewMembers()
            delay(1_000)
        }
    }
    return preview
}

@Composable
internal fun VoiceControls(
    group: VoiceGroup,
    invitation: GroupInvite?,
    closeRoom: (() -> Unit)? = null,
    openGroupSetup: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val voice by group.voiceState.collectAsState()
    val mesh by group.meshState.collectAsState()
    var code by rememberSaveable { mutableStateOf("") }
    var subgroup by rememberSaveable { mutableStateOf(false) }
    var pendingCode by rememberSaveable { mutableStateOf<String?>(null) }
    val sessionCode = if (subgroup || invitation == null) code else invitation.code
    val requestAudio = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        val requestedCode = pendingCode
        pendingCode = null
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            requestedCode?.let(group::start)
        } else {
            group.permissionDenied()
        }
    }

    val colors = MaterialTheme.colorScheme
    val active = voice.phase == VoicePhase.Running
    val showPreview = !voice.phase.active && invitation != null && !subgroup
    val preview = rememberVoicePreview(group, invitation, showPreview)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(Modifier.size(44.dp), shape = MaterialTheme.shapes.small,
                    color = colors.surfaceContainerHigh,
                    contentColor = if (active) colors.primary else colors.onSurfaceVariant) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_mic), contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text("Voz de ruta", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                    val count = voice.members.size + 1
                    Text(when {
                        active && count == 1 -> "Conectado · 1 participante"
                        active -> "Conectado · $count participantes"
                        voice.phase == VoicePhase.Starting -> "Entrando al canal…"
                        showPreview && preview.size == 1 -> "1 participante en el canal"
                        showPreview && preview.isNotEmpty() -> "${preview.size} participantes en el canal"
                        else -> "Nadie en el canal"
                    }, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = colors.onSurfaceVariant)
                }
                if (closeRoom != null) {
                    IconButton(onClick = closeRoom) {
                        Icon(painterResource(R.drawable.ic_close), "Volver al grupo", Modifier.size(20.dp))
                    }
                }
            }

            when (voice.phase) {
                VoicePhase.PermissionDenied -> Text(stringResource(R.string.voice_permission), color = colors.error)
                VoicePhase.Failed -> Text(stringResource(R.string.voice_failed), color = colors.error)
                VoicePhase.LinkLost -> Text(stringResource(R.string.voice_link_lost), color = colors.error)
                else -> Unit
            }
            if (active) {
                HorizontalDivider()
                Column(Modifier.heightIn(max = 192.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    VoiceParticipant("Tú", voice.micMuted)
                    voice.members.forEach { member ->
                        VoiceParticipant(meshAlias(member.participant), member.micMuted)
                    }
                    if (voice.members.isEmpty()) {
                        Text("Esperando a que entren tus compañeros", color = colors.onSurfaceVariant)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(voice.micMuted, { group.service?.mute(!voice.micMuted) },
                        { Text(if (voice.micMuted) "Activar micro" else "Silenciar micro") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        leadingIcon = {
                            Icon(painterResource(if (voice.micMuted) R.drawable.ic_mic_off else R.drawable.ic_mic),
                                null, Modifier.size(18.dp))
                        })
                    FilterChip(voice.deafened, { group.service?.deafen(!voice.deafened) },
                        { Text(if (voice.deafened) "Activar audio" else "Silenciar audio") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        leadingIcon = {
                            Icon(painterResource(if (voice.deafened) R.drawable.ic_mute else R.drawable.ic_sound),
                                null, Modifier.size(18.dp))
                        })
                }
                OutlinedButton({ group.service?.end(keepMesh = true) }, Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)) {
                    Text("Salir del canal de voz")
                }
                Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
                    color = colors.surfaceContainerHigh) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val unknown = stringResource(R.string.voice_route_pending)
                        Text(
                            if (voice.route.bluetooth) "Intercomunicador Bluetooth" else "Dispositivos de audio",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(stringResource(R.string.voice_input, voice.route.microphone ?: unknown),
                            color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.voice_output, voice.route.speaker ?: unknown),
                            color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (voice.phase == VoicePhase.Starting) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                if (showPreview && preview.isNotEmpty()) {
                    HorizontalDivider()
                    preview.forEach { member -> VoiceParticipant(meshAlias(member.participant), member.micMuted) }
                }
                if (mesh.status.active) {
                    if (invitation != null) {
                        FilterChip(subgroup, { subgroup = !subgroup }, { Text("Usar otro código de voz") })
                    }
                    if (invitation == null || subgroup) {
                        OutlinedTextField(code, { if (it.length <= 32) code = it },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("Código de voz compartido") })
                    }
                }
                Text(
                    if (mesh.status.active) "Para usar el intercomunicador, conéctalo al Bluetooth del móvil."
                    else "Crea un grupo o únete con su QR o código. Cada motorista entra desde su móvil.",
                    color = colors.onSurfaceVariant,
                )
                if (!mesh.status.active && openGroupSetup != null) {
                    PrimaryAction(openGroupSetup) { Text("Crear grupo o usar una invitación") }
                } else {
                    PrimaryAction(
                        enabled = mesh.status.active && sessionCode.trim().length >= 6,
                        onClick = {
                            val missing = listOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
                                .filter { context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
                            if (missing.isEmpty()) group.start(sessionCode)
                            else {
                                pendingCode = sessionCode
                                requestAudio.launch(missing.toTypedArray())
                            }
                        },
                    ) { Text("Unirse al canal de voz") }
                }
            }
        }
    }
}

@Composable
private fun VoiceParticipant(name: String, muted: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(Modifier.size(36.dp), shape = CircleShape, color = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer) {
            Box(contentAlignment = Alignment.Center) {
                Text(name.substringAfter("Vaylo ").take(2).uppercase(), style = MaterialTheme.typography.labelLarge)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            Text(if (muted) "Micrófono silenciado" else "Micrófono activo",
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Icon(painterResource(if (muted) R.drawable.ic_mic_off else R.drawable.ic_mic),
            contentDescription = null, tint = if (muted) colors.onSurfaceVariant else colors.primary)
    }
}
