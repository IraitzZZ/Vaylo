package com.vaylo.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.vaylo.app.RideBook
import com.vaylo.app.Trip
import com.vaylo.app.communication.RideMessage
import com.vaylo.app.communication.mesh.NeighborStatus
import com.vaylo.app.communication.mesh.RouteTransfer
import com.vaylo.app.communication.voice.VoiceGroup
import kotlin.math.abs
import java.util.UUID

@Composable
internal fun ChooseTrip(book: RideBook): Trip? {
    var id by rememberSaveable { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    val selection = book.trips.firstOrNull { it.id == id } ?: book.trips.firstOrNull()
    if (selection == null) Hint("Guarda un itinerario en Rutas para seleccionarlo aquí.")
    else Box {
        SecondaryAction(onClick = { expanded = true }) { Text(selection.name) }
        DropdownMenu(expanded, { expanded = false }) {
            book.trips.forEach { trip ->
                DropdownMenuItem(text = { Text(trip.name) }, onClick = { id = trip.id; expanded = false })
            }
        }
    }
    return selection
}

@Composable
internal fun TripPlanning(
    book: RideBook, messages: List<RideMessage>, ready: Boolean,
    send: (String) -> Unit, group: VoiceGroup, log: RideLog,
) {
    val mesh by group.meshState.collectAsState()
    val trip = ChooseTrip(book)
    Panel("Paradas por autonomía") {
        var ranges by rememberSaveable { mutableStateOf("") }
        var distances by rememberSaveable { mutableStateOf("") }
        Field("Autonomías en km, separadas por comas", ranges, 90) { ranges = it }
        Field("Distancia acumulada a cada parada (km)", distances, 120) { distances = it }
        val rangeValues = ranges.split(',').map { it.trim().toIntOrNull()?.takeIf { n -> n in 1..10000 } }
        val distanceValues = distances.split(',').map { it.trim().toIntOrNull()?.takeIf { n -> n in 1..10000 } }
        val usable = rangeValues.filterNotNull().minOrNull()?.times(0.85)?.toInt()
        if (trip != null && usable != null && rangeValues.none { it == null } &&
            distanceValues.none { it == null } && distanceValues.size == trip.stops.size) {
            val km = distanceValues.filterNotNull()
            if (km.zipWithNext().any { (a, b) -> b <= a }) Hint("Introduce distancias de menor a mayor.")
            else {
                val index = km.indexOfLast { it <= usable }
                Text("Margen del grupo · $usable km con un 15 % de reserva")
                Text(trip.stops.getOrNull(index)?.let { "Última parada alcanzable · $it" }
                    ?: "Añade una parada más cercana.")
                Hint("Comprueba que se puede repostar o recargar en la parada elegida.")
            }
        } else Hint("Introduce una autonomía por vehículo y una distancia por parada, desde la salida.")
    }
    Panel("Relevo de guía") {
        val neighbors = mesh.neighbors.filter { it.status == NeighborStatus.Connected }
        if (neighbors.isEmpty()) Hint("Conecta un vecino por malla para cederle el itinerario y el progreso.")
        neighbors.forEach { neighbor ->
            SecondaryAction(enabled = trip != null, onClick = {
                if (trip != null) {
                    group.mesh.sendRoute(RouteTransfer(trip, neighbor.name), neighbor.endpoint)
                    log.add("guide", "${neighbor.name} · ${trip.name} · ${clock(System.currentTimeMillis())}")
                }
            }) { Text("Enviar relevo a ${neighbor.name}") }
        }
        log["guide"].firstOrNull()?.let { Hint("Último relevo enviado · $it") }
    }
    DetourPoll(messages, ready, send)
    Panel("Ensayo de viaje") {
        var first by rememberSaveable { mutableFloatStateOf(0f) }
        var second by rememberSaveable { mutableFloatStateOf(80f) }
        var reach by rememberSaveable { mutableFloatStateOf(100f) }
        Hint("Posiciones ficticias en una carretera recta. El alcance real cambia con el terreno y el dispositivo.")
        Text("Guía · ${first.toInt()} m")
        Slider(first, { first = it }, valueRange = 0f..500f)
        Text("Último vehículo · ${second.toInt()} m")
        Slider(second, { second = it }, valueRange = 0f..500f)
        Text("Alcance supuesto · ${reach.toInt()} m")
        Slider(reach, { reach = it }, valueRange = 10f..500f)
        val distance = abs(first - second)
        Text("${distance.toInt()} m entre vehículos · " + if (distance <= reach) "dentro del alcance" else "enlace perdido")
    }
}

@Composable
private fun DetourPoll(messages: List<RideMessage>, ready: Boolean, send: (String) -> Unit) {
    var first by rememberSaveable { mutableStateOf("") }
    var second by rememberSaveable { mutableStateOf("") }
    val poll = messages.lastOrNull { it.text.startsWith("Desvío|") }?.text?.split('|', limit = 5)
    Panel("Votación de desvíos") {
        Field("Opción A", first, 40) { first = it.filterNot { c -> c == '|' } }
        Field("Opción B", second, 40) { second = it.filterNot { c -> c == '|' } }
        PrimaryAction(enabled = ready && first.isNotBlank() && second.isNotBlank() && first.trim() != second.trim(),
            onClick = { send("Desvío|${UUID.randomUUID().toString().take(8)}|${first.trim()}|${second.trim()}") }) {
            Text("Abrir votación")
        }
        if (poll?.size == 4) {
            val prefix = "Voto|${poll[1]}|"
            val votes = messages.filter { it.text == prefix + "0" || it.text == prefix + "1" }
                .asReversed().distinctBy { it.author }
            poll.drop(2).forEachIndexed { index, label ->
                SecondaryAction(enabled = ready, onClick = { send(prefix + index) }) {
                    Text("$label · ${votes.count { it.text == prefix + index }}")
                }
            }
        }
    }
}
