package com.vaylo.app.ui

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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vaylo.app.R
import com.vaylo.app.communication.RideMessage
import com.vaylo.app.communication.mesh.MeshMessage
import com.vaylo.app.ui.theme.VayloRed
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun GroupChat(
    modifier: Modifier,
    hasSession: Boolean,
    connected: Boolean,
    room: String?,
    managing: Boolean,
    manage: (Boolean) -> Unit,
    messages: List<RideMessage>,
    ready: Boolean,
    send: (String) -> Unit,
    notice: @Composable () -> Unit,
    connection: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var draft by rememberSaveable(room) { mutableStateOf("") }
    Column(modifier) {
        if (hasSession) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (connected) "Enlace local activo" else "Esperando enlace",
                    Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                    color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelLarge,
                )
                TextButton(onClick = { manage(!managing) }) {
                    Text(if (managing) "Volver al chat" else "Gestionar grupo")
                }
            }
            HorizontalDivider(color = colors.outlineVariant)
        }
        if (!hasSession || managing) {
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!hasSession) {
                    RideCover(
                        Section.Group,
                        "Tu grupo de ruta",
                        "Habla con los compañeros que tienes cerca, incluso sin datos móviles.",
                    )
                }
                notice()
                connection()
            }
        } else {
            Column(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp)) { notice() }
                if (messages.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Panel("La conversación empieza aquí") {
                            Icon(painterResource(R.drawable.ic_chat), null, Modifier.size(26.dp),
                                colors.primary)
                            Hint(if (ready) "Envía el primer mensaje a tus compañeros."
                                else "Comparte la invitación y espera a que se conecte un compañero.")
                        }
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        reverseLayout = true,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        items(messages.asReversed(), key = { it.id.toString() }) { message ->
                            MessageRow(message)
                        }
                    }
                }
            }
            Composer(draft, { draft = it }, ready) {
                send(draft.trim())
                draft = ""
            }
        }
    }
}

@Composable
private fun MessageRow(message: RideMessage) {
    val colors = MaterialTheme.colorScheme
    val time = remember(message.time) {
        DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(message.time))
    }
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.incoming) Alignment.Start else Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("${message.author} · $time", style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant)
        Surface(
            modifier = Modifier.widthIn(max = 440.dp),
            shape = MaterialTheme.shapes.medium,
            color = if (message.incoming) colors.surfaceContainer else colors.primaryContainer,
            contentColor = if (message.incoming) colors.onSurface else colors.onPrimaryContainer,
        ) {
            Text(message.text, Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun Composer(draft: String, edit: (String) -> Unit, ready: Boolean, send: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    HorizontalDivider(color = colors.outlineVariant)
    Surface(color = colors.surfaceContainer) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= MeshMessage.MAX_TEXT_LENGTH) edit(it) },
                modifier = Modifier.weight(1f),
                enabled = ready,
                label = { Text("Mensaje") },
                placeholder = { Text("Escribe al grupo") },
                shape = MaterialTheme.shapes.medium,
                minLines = 1,
                maxLines = 3,
            )
            FilledIconButton(
                onClick = send,
                enabled = ready && draft.isNotBlank(),
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = VayloRed, contentColor = Color.White,
                ),
            ) {
                Icon(painterResource(R.drawable.ic_send), "Enviar mensaje")
            }
        }
    }
}
