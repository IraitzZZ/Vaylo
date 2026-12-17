package com.vaylo.app.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.vaylo.app.RideBook
import com.vaylo.app.Trip
import com.vaylo.app.communication.mesh.ClusterState
import com.vaylo.app.communication.mesh.NeighborStatus
import com.vaylo.app.communication.mesh.RouteTransfer
import com.vaylo.app.communication.voice.VoiceGroup
import com.vaylo.app.communication.RideMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun Delete(label: String, remove: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    TextButton(onClick = { confirm = true }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("¿Eliminar $label?") },
        text = { Text("Se borrará del móvil con todo su historial.") },
        confirmButton = { TextButton(onClick = { confirm = false; remove() }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancelar") } },
    )
}

@Composable
internal fun Field(
    label: String, value: String, max: Int = 50,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    update: (String) -> Unit,
) {
    val palette = MaterialTheme.colorScheme
    OutlinedTextField(value, { if (it.length <= max) update(it) }, Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = palette.surfaceContainerHighest.copy(alpha = .7f),
            unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
            focusedContainerColor = palette.surfaceContainer,
        ),
        shape = MaterialTheme.shapes.small,
        label = { Text(label) }, singleLine = true, keyboardOptions = keyboardOptions)
}

@Composable
internal fun Routes(
    book: RideBook, save: (RideBook) -> Unit, messages: List<RideMessage>,
    ready: Boolean, send: (String) -> Unit, mesh: ClusterState, group: VoiceGroup,
    navigate: (String) -> Unit,
) {
    var edit by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var places by rememberSaveable { mutableStateOf("") }
    fun open(trip: Trip?) {
        edit = trip?.id ?: ""
        name = trip?.name.orEmpty()
        places = trip?.stops?.joinToString("\n").orEmpty()
    }
    if (edit == null) {
        Panel(if (book.trips.isEmpty()) "Tu primer itinerario" else "Gestionar itinerarios") {
            if (book.trips.isEmpty()) Hint("Añade las paradas de tu próxima salida y llévalas en el móvil.")
            PrimaryAction(onClick = { open(null) }) { Text("Nueva ruta") }
            ImportRoute { save(book.save(it)) }
        }
    } else {
        Panel(if (edit == "") "Nueva ruta" else "Editar ruta") {
            Field("Nombre", name) { name = it }
            OutlinedTextField(places, { if (it.length <= 1000) places = it }, Modifier.fillMaxWidth(),
                minLines = 3, maxLines = 7, label = { Text("Una parada por línea") },
                placeholder = { Text("Sotres\nPoncebos\nArenas de Cabrales") })
            val stops = places.lines().map { it.trim() }.filter { it.isNotBlank() }
            val trip = Trip(name.trim(), stops)
            Hint("Incluye al menos dos lugares. Al editar se reinicia el progreso.")
            Row {
                PrimaryAction(modifier = Modifier.weight(1f), enabled = name.isNotBlank() && stops.size >= 2, onClick = {
                    save(book.save(if (edit.isNullOrEmpty()) trip else trip.copy(id = edit!!)))
                    edit = null
                }) { Text("Guardar") }
                TextButton(onClick = { edit = null }) { Text("Cancelar") }
            }
        }
    }
    val linked = mesh.neighbors.any { it.status == NeighborStatus.Connected }
    mesh.routes.distinctBy { it.trip.message to it.guide }.filter { transfer ->
        book.trips.none { it.message == transfer.trip.message && it.visited == transfer.trip.visited }
    }.forEach { transfer ->
        Panel(if (transfer.guide != null) "Relevo de guía · ${transfer.trip.name}" else "Ruta recibida · ${transfer.trip.name}") {
            Text(transfer.trip.stops.joinToString(" → "))
            Hint("${transfer.trip.visited} paradas completadas")
            PrimaryAction(onClick = { save(book.save(transfer.trip)) }) { Text("Guardar itinerario") }
        }
    }
    val incoming = messages.filter { it.incoming }.mapNotNull { Trip.parse(it.text) }
        .distinctBy { it.message }.filter { trip -> book.trips.none { it.message == trip.message } }
    incoming.forEach { trip ->
        Panel("Del grupo · ${trip.name}") {
            Text(trip.stops.joinToString(" → "))
            PrimaryAction(onClick = { save(book.save(trip)) }) { Text("Guardar en el móvil") }
        }
    }
    Hint("Las paradas se guardan sin conexión. Abrir una en otra app de mapas puede requerir datos.")
    if (!ready) Hint("Conecta un grupo para compartir rutas y puntos de encuentro.")
    val context = LocalContext.current
    book.trips.forEach { trip ->
        key(trip.id) {
            Panel(trip.name) {
                Text("${trip.visited} de ${trip.stops.size} paradas")
                val progress by animateFloatAsState(trip.visited.toFloat() / trip.stops.size, label = "Ruta")
                LinearProgressIndicator(progress = { progress },
                    modifier = Modifier.fillMaxWidth())
                trip.stops.forEachIndexed { index, place ->
                    val current = index == trip.visited
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = CircleShape, modifier = Modifier.size(32.dp),
                            color = when {
                                current -> MaterialTheme.colorScheme.primary
                                index < trip.visited -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                            }) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(if (index < trip.visited) "✓" else "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Text(place, style = if (current) MaterialTheme.typography.titleMedium
                            else MaterialTheme.typography.bodyLarge)
                    }
                }
                val next = trip.stops.getOrNull(trip.visited)
                if (next != null) {
                    PrimaryAction({ navigate(next) }) { Text("Navegar a $next") }
                    SecondaryAction(onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(next))))
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "Instala una app de mapas", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Abrir en otra app") }
                    PrimaryAction(onClick = { save(book.save(trip.copy(visited = trip.visited + 1))) }) {
                        Text("Marcar llegada")
                    }
                    val meeting = "Encuentro · $next"
                    if (meeting.length <= 120) TextButton(enabled = ready, onClick = { send(meeting) }) {
                        Text("Proponer encuentro en $next")
                    }
                } else Text("Ruta completada")
                if (trip.visited > 0) TextButton(onClick = {
                    save(book.save(trip.copy(visited = if (next == null) 0 else trip.visited - 1)))
                }) { Text(if (next == null) "Repetir ruta" else "Deshacer llegada") }
                if (linked) {
                    SecondaryAction(onClick = { group.mesh.sendRoute(RouteTransfer(trip)) }) {
                        Text("Transferir itinerario al grupo")
                    }
                } else if (Trip.parse(trip.message)?.message == trip.message) {
                    SecondaryAction(enabled = ready, onClick = { send(trip.message) }) { Text("Compartir ruta") }
                } else Hint("Para compartir, usa hasta 120 caracteres en total y evita los símbolos · y →.")
                ExportText("Vaylo-ruta.json", RouteTransfer(trip).encode().decodeToString(1),
                    "Exportar itinerario", "application/json")
                Row {
                    TextButton(onClick = { open(trip) }, enabled = edit == null) { Text("Editar") }
                    if (edit != trip.id) Delete(trip.name) {
                        save(book.copy(trips = book.trips - trip))
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportRoute(save: (Trip) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val transfer = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readNBytes(RouteTransfer.LIMIT) }
                        ?: return@runCatching null
                    RouteTransfer.decode(byteArrayOf(RouteTransfer.MARKER) + bytes)
                }.getOrNull()
            }
            if (transfer == null) result = "El archivo no contiene un itinerario de Vaylo válido."
            else {
                save(transfer.trip)
                result = "Itinerario importado"
            }
        }
    }
    TextButton(onClick = { picker.launch(arrayOf("application/json", "text/plain")) }) { Text("Importar itinerario") }
    if (result.isNotEmpty()) Hint(result)
}
