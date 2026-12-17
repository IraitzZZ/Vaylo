package com.vaylo.app.ui.group

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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

@Composable
internal fun VoiceControls(group: VoiceGroup, invitation: GroupInvite?) {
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
    val preview by produceState(emptyList<VoiceMember>(), group, invitation, showPreview) {
        value = emptyList()
        while (showPreview) {
            value = group.previewMembers()
            delay(1_000)
        }
    }
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = colors.surfaceContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(Modifier.size(52.dp), shape = CircleShape,
                    color = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_mic), contentDescription = null)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text("Voz de ruta", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                    val count = voice.members.size + 1
                    Text(when {
                        active && count == 1 -> "1 participante"
                        active -> "$count participantes"
                        voice.phase == VoicePhase.Starting -> "Entrando al canal…"
                        showPreview && preview.size == 1 -> "1 participante en el canal"
                        showPreview && preview.isNotEmpty() -> "${preview.size} participantes en el canal"
                        else -> "Canal de voz del grupo"
                    }, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = colors.onSurfaceVariant)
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
                VoiceParticipant("Tú", voice.micMuted)
                voice.members.forEach { member ->
                    VoiceParticipant(meshAlias(member.participant), member.micMuted)
                }
                if (voice.members.isEmpty()) {
                    Text("Esperando a que entren tus compañeros.", color = colors.onSurfaceVariant)
                }
                HorizontalDivider()
                val unknown = stringResource(R.string.voice_route_pending)
                Text(
                    if (voice.route.bluetooth) "Intercomunicador Bluetooth" else "Dispositivos de audio",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(stringResource(R.string.voice_input, voice.route.microphone ?: unknown))
                Text(stringResource(R.string.voice_output, voice.route.speaker ?: unknown))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(voice.micMuted, { group.service?.mute(!voice.micMuted) },
                        { Text(if (voice.micMuted) "Activar micro" else "Silenciar micro") },
                        modifier = Modifier.weight(1f))
                    FilterChip(voice.deafened, { group.service?.deafen(!voice.deafened) },
                        { Text(if (voice.deafened) "Activar audio" else "Silenciar audio") },
                        modifier = Modifier.weight(1f))
                }
                OutlinedButton({ group.service?.end(keepMesh = true) }, Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)) {
                    Text("Salir del canal de voz")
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

@Composable
private fun VoiceParticipant(name: String, muted: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(Modifier.size(38.dp), shape = CircleShape, color = colors.secondaryContainer,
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
