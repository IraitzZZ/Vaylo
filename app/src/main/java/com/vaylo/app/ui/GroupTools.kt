package com.vaylo.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.vaylo.app.R
import com.vaylo.app.RideBook
import com.vaylo.app.communication.mesh.ClusterState
import com.vaylo.app.communication.mesh.NeighborStatus
import com.vaylo.app.communication.mesh.meshAlias
import com.vaylo.app.communication.voice.VoiceGroup
import kotlinx.coroutines.delay

@Composable
internal fun GroupPlans(
    mesh: ClusterState, book: RideBook, ready: Boolean, send: (String) -> Unit,
) {
    val trip = ChooseTrip(book)
    var km by rememberSaveable { mutableStateOf("") }
    val position = km.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
    val route = trip?.name.orEmpty()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000)
            now = System.currentTimeMillis()
        }
    }
    val positions = mesh.messages.filter { it.incoming && it.text.startsWith("Km · $route · ") &&
        now - it.time in 0..300_000 }.asReversed().distinctBy { it.author }
        .mapNotNull { msg -> msg.text.substringAfterLast(" · ").toDoubleOrNull()
            ?.takeIf { it.isFinite() && it >= 0 }?.let { msg.author to it } }
    Panel("Posición en la ruta") {
        Hint("Acordad el nombre de la ruta y el sentido. El kilómetro se introduce en parado y vence a los cinco minutos.")
        Field("Kilómetro recorrido", km, 8) { km = it }
        PrimaryAction(enabled = ready && trip != null && position != null, onClick = {
            send("Km · $route · $position")
        }) { Text("Compartir posición") }
        positions.sortedByDescending { it.second }.forEach { (name, value) -> Text("$name · km $value") }
        val behind = positions.filter { (_, value) -> position != null && value < position }.maxByOrNull { it.second }
        if (behind != null) {
            Text("Detrás · ${behind.first}")
            listOf("Reduce el ritmo", "Pararemos pronto", "Deja más distancia").forEach { signal ->
                SecondaryAction(enabled = ready, onClick = { send("Para ${behind.first} · $signal") }) {
                    Text(signal)
                }
            }
        }
        mesh.messages.filter { it.incoming && it.text.startsWith("Para ${mesh.alias} · ") }
            .takeLast(5).forEach { Text(it.text) }
    }
    Panel("Reagrupamiento") {
        val next = trip?.stops?.getOrNull(trip.visited)
        Hint(next ?: "Elige un itinerario con paradas pendientes.")
        if (positions.size >= 2) {
            val spread = positions.maxOf { it.second } - positions.minOf { it.second }
            if (spread >= 1) Text("El grupo está repartido en %.1f km. Acordad un punto de encuentro.".format(spread))
        }
        if (next != null) PrimaryAction(enabled = ready, onClick = { send("Encuentro · ${next.take(108)}") }) {
            Text("Proponer la próxima parada")
        }
        mesh.messages.filter { it.incoming && it.text.startsWith("Encuentro · ") }.takeLast(3)
            .forEach { Text(it.text) }
    }
}

private data class Pending(val time: Long, val text: String)

private fun pending(log: RideLog, room: String): List<Pending> = log["outbox:$room"].mapNotNull { raw ->
    val time = raw.substringBefore('|').toLongOrNull() ?: return@mapNotNull null
    Pending(time, raw.substringAfter('|'))
}

internal fun enqueue(log: RideLog, room: String, text: String) {
    log.add("outbox:$room", "${System.currentTimeMillis()}|$text")
}

@Composable
internal fun OutboxDispatch(mesh: ClusterState, group: VoiceGroup, log: RideLog) {
    val room = mesh.invitation?.serviceSuffix() ?: return
    val entries = pending(log, room)
    val connected = mesh.neighbors.any { it.status == NeighborStatus.Connected }
    LaunchedEffect(room, entries, connected, mesh.atCapacity) {
        if (entries.isEmpty()) return@LaunchedEffect
        val now = System.currentTimeMillis()
        val remaining = entries.filter { now - it.time in 0 until RideMessageWindow }
        when {
            remaining != entries -> log.set("outbox:$room", remaining.map { "${it.time}|${it.text}" })
            connected && !mesh.atCapacity -> {
                delay(400)
                if (group.meshState.value.invitation?.serviceSuffix() == room &&
                    group.mesh.trySend(remaining.last().text)) {
                    log.set("outbox:$room", remaining.dropLast(1).map { "${it.time}|${it.text}" })
                }
            }
            else -> {
                delay((remaining.minOf { it.time } + RideMessageWindow - now).coerceAtLeast(1))
                val refreshed = pending(log, room).filter {
                    System.currentTimeMillis() - it.time in 0 until RideMessageWindow
                }
                log.set("outbox:$room", refreshed.map { "${it.time}|${it.text}" })
            }
        }
    }
}

private const val RideMessageWindow = 30 * 60_000L

@Composable
internal fun Outbox(mesh: ClusterState, log: RideLog) {
    var draft by rememberSaveable { mutableStateOf("") }
    Panel("Mensajes diferidos") {
        val room = mesh.invitation?.serviceSuffix()
        Hint("Se intenta el envío al recuperar vecinos del mismo grupo. Los pendientes caducan a los 30 minutos.")
        if (room == null) Hint("Crea un grupo o únete por invitación para usar la bandeja.")
        else {
            Field("Mensaje", draft, 120) { draft = it }
            PrimaryAction(enabled = draft.isNotBlank(), onClick = {
                enqueue(log, room, draft.trim())
                draft = ""
            }) { Text("Dejar pendiente") }
            pending(log, room).filter { System.currentTimeMillis() - it.time < RideMessageWindow }
                .forEach { Text(it.text) }
            if (pending(log, room).isNotEmpty()) TextButton(onClick = { log.set("outbox:$room", emptyList()) }) {
                Text("Vaciar bandeja")
            }
        }
    }
}

@Composable
internal fun LinkHistory(mesh: ClusterState, log: RideLog) {
    Panel("Mapa de enlaces") {
        val neighbors = mesh.neighbors.filter { it.status == NeighborStatus.Connected }
        if (neighbors.isEmpty()) Hint("Sin enlaces de malla activos.")
        neighbors.forEach { Text("Tú → ${it.name}") }
        mesh.route?.let {
            Text("${it.origin} → ${it.via.name} → Tú")
            Hint("${it.hops} saltos · observado ${clock(it.observedAt)}")
        }
        mesh.lastMessage?.let { message ->
            Hint(stringResource(R.string.mesh_received, meshAlias(message.sender), message.hopsTaken))
        }
        Hint("El grupo por invitación sigue funcionando entre vecinos cuando quien lo creó se marcha.")
    }
    Panel("Historial de conexión") {
        log["link"].forEach { Text(it.replace(" | ", " · ")) }
        if (log["link"].isNotEmpty()) Delete("historial de conexión") { log.set("link", emptyList()) }
    }
}
