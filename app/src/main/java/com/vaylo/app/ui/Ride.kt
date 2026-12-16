package com.vaylo.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.vaylo.app.communication.RideMessage
import com.vaylo.app.communication.mesh.NeighborStatus
import com.vaylo.app.communication.voice.VoiceGroup
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun Conversation(messages: List<RideMessage>) {
    if (messages.isEmpty()) return
    Panel("Actividad del grupo") {
        Hint("Últimos 50 mensajes de esta sesión. El envío no garantiza la entrega.")
        val format = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
        messages.asReversed().forEach {
            val side = if (it.incoming) Alignment.Start else Alignment.End
            Column(Modifier.fillMaxWidth(), horizontalAlignment = side) {
                Hint("${it.author} · ${format.format(Instant.ofEpochMilli(it.time))}")
                Spacer(Modifier.height(5.dp))
                Surface(
                    modifier = Modifier.widthIn(max = 320.dp),
                    shape = RoundedCornerShape(18.dp, 18.dp, if (it.incoming) 18.dp else 5.dp,
                        if (it.incoming) 5.dp else 18.dp),
                    color = if (it.incoming) MaterialTheme.colorScheme.surfaceContainerHighest
                        else MaterialTheme.colorScheme.primary,
                ) { Text(it.text, Modifier.padding(horizontal = 15.dp, vertical = 10.dp)) }
            }
        }
    }
}

@Composable
internal fun Road(messages: List<RideMessage>, ready: Boolean, send: (String) -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    var hidden by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var direction by rememberSaveable { mutableStateOf("") }
    var segment by rememberSaveable { mutableStateOf("") }
    val alerts = messages.filter { it.isCurrentAlert(now) && it.id.toString() !in hidden }
        .filter { alert ->
            val fields = alert.text.split(" · ", limit = 4)
            (direction.isBlank() || fields.size < 4 || (fields[3] == "Ambos sentidos" || fields[3].contains(direction.trim(), true))) &&
                (segment.isBlank() || fields.getOrNull(2)?.contains(segment.trim(), true) == true)
        }.asReversed()
    if (!ready) Hint("Conecta un grupo desde Grupo para enviar señales y avisos.")
    Panel("Filtrar avisos") {
        Field("Tramo aproximado", segment) { segment = it }
        Field("Hacia", direction) { direction = it }
    }
    Panel("Avisos recientes · ${alerts.size}") {
        if (alerts.isEmpty()) Hint("Sin avisos activos. Los avisos duran 30 minutos en esta sesión.")
        alerts.forEach { alert ->
            key(alert.id) {
                Text(alert.text.removePrefix("Aviso · "))
                Hint("${alert.author} · Caduca en ${(alert.time + RideMessage.ALERT_TTL - now + 59999) / 60000} min")
                Row {
                    if (alert.incoming) TextButton(enabled = ready, onClick = {
                        send("Confirmo · " + alert.text.removePrefix("Aviso · ").take(105))
                    }) { Text("Confirmar al grupo") }
                    TextButton(onClick = { hidden = (hidden + alert.id.toString()).takeLast(50) }) { Text("Ocultar") }
                }
            }
        }
    }
    Panel("Informar al grupo") {
        var type by rememberSaveable { mutableStateOf("Gravilla") }
        var place by rememberSaveable { mutableStateOf("") }
        var toward by rememberSaveable { mutableStateOf("") }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Gravilla", "Obstáculo", "Obras", "Bache", "Niebla", "Lluvia", "Viento", "Corte").forEach {
                FilterChip(selected = type == it, onClick = { type = it }, label = { Text(it) })
            }
        }
        Field("Tramo o lugar aproximado", place, 55) { place = it }
        Field("Sentido (opcional)", toward, 35) { toward = it }
        PrimaryAction(enabled = ready && place.isNotBlank(), onClick = {
            send("Aviso · $type · ${place.trim()} · ${toward.trim().ifBlank { "Ambos sentidos" }}")
            place = ""
        }) { Text("Compartir aviso") }
    }
    Panel("Señales rápidas") {
        Hint("Cada botón envía un mensaje al grupo. Úsalos solo en parado.")
        listOf("Necesito repostar", "Vamos a parar", "Voy más atrás").forEach {
            SecondaryAction(enabled = ready, onClick = { send(it) }, modifier = Modifier.fillMaxWidth()) { Text(it) }
        }
    }
}

@Composable
internal fun Session(
    status: String, group: VoiceGroup, directActive: Boolean, ready: Boolean,
    send: (String) -> Unit, log: RideLog, clear: () -> Unit, leave: () -> Unit, replay: () -> Unit,
) {
    val voice by group.voiceState.collectAsState()
    val mesh by group.meshState.collectAsState()
    val context = LocalContext.current
    Panel(status) {
        mesh.neighbors.filter { it.status == NeighborStatus.Connected }.forEach { Text(it.name) }
        listOf("Micrófono" to Manifest.permission.RECORD_AUDIO, "Bluetooth" to Manifest.permission.BLUETOOTH_CONNECT,
            "Ubicación aproximada" to Manifest.permission.ACCESS_COARSE_LOCATION).forEach { (label, permission) ->
            Hint("$label · " + if (context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED)
                "permitido" else "sin permiso")
        }
        Hint("La posición de ruta y las coordenadas se comparten solo al pulsar enviar.")
        Delete("historial de mensajes") { clear() }

        if (voice.phase.active) {
            Text(if (voice.micMuted) "Micrófono silenciado" else "Voz activa")
            SecondaryAction(onClick = { group.service?.mute(!voice.micMuted) }) {
                Text(if (voice.micMuted) "Activar micrófono" else "Silenciar micrófono")
            }
        } else Hint("Micrófono apagado")
        Hint("Los mensajes se borran al cerrar la sesión. Las rutas guardadas y el garaje se conservan en este móvil.")
        if (directActive || mesh.status.active || voice.phase.active) {
            PrimaryAction(onClick = leave) { Text("Cerrar sesión de grupo") }
        }
    }
    Panel("Ayuda y llegada") {
        Hint("Solo para compañeros conectados. No garantiza recepción ni avisa a emergencias. En caso de peligro, llama a emergencias.")
        if (ready) Help(send) else Hint("Conéctate desde Grupo para pedir ayuda.")
        val lastArrival = log["arrival"].firstOrNull()
        if (lastArrival != null) Hint("Última llegada · $lastArrival")
        SecondaryAction(onClick = {
            val arrival = clock(System.currentTimeMillis())
            log.add("arrival", arrival)
            val room = mesh.invitation?.serviceSuffix()
            if (ready) send("He llegado bien · $arrival")
            else if (room != null) enqueue(log, room, "He llegado bien · $arrival")
            else log.set("arrivalPending", listOf(arrival))
        }) { Text("Registrar llegada") }
        val pending = log["arrivalPending"].firstOrNull()
        if (pending != null) SecondaryAction(enabled = ready, onClick = {
            send("He llegado bien · $pending")
            log.set("arrivalPending", emptyList())
        }) { Text("Enviar llegada guardada al grupo actual") }
    }
    TextButton(onClick = replay) { Text("Repetir recorrido guiado") }
}

@Composable
private fun Help(send: (String) -> Unit) {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.LOCATION_SERVICE) as LocationManager }
    var reason by rememberSaveable { mutableStateOf("") }
    var coords by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<CancellationSignal?>(null) }
    fun locate() {
        error = false
        val precise = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!precise && !coarse) {
            error = true
            return
        }
        val signal = CancellationSignal()
        pending = signal
        try {
            val provider = if (precise && manager.isProviderEnabled(LocationManager.GPS_PROVIDER))
                LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
            manager.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
                if (pending === signal) {
                    pending = null
                    error = location == null
                    if (location != null) coords = String.format(Locale.ROOT, "%.5f, %.5f", location.latitude, location.longitude)
                }
            }
        } catch (_: RuntimeException) {
            pending = null
            error = true
        }
    }
    DisposableEffect(Unit) { onDispose { pending?.cancel() } }
    LaunchedEffect(pending) {
        val signal = pending ?: return@LaunchedEffect
        delay(20000)
        if (pending === signal) {
            signal.cancel()
            pending = null
            error = true
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { locate() }
    Field("Motivo o lugar", reason, 65) { reason = it }
    Hint("La ubicación es opcional. Se añade una vez al mensaje y otros participantes pueden retransmitirla.")
    if (coords.isEmpty()) {
        TextButton(enabled = pending == null, onClick = {
            permission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }) { Text(if (pending == null) "Añadir ubicación actual" else "Buscando ubicación…") }
    } else {
        Text(coords)
        TextButton(onClick = { coords = "" }) { Text("Quitar ubicación") }
    }
    if (error) Hint("Sin ubicación. Revisa los permisos o escribe dónde estás.")
    PrimaryAction(enabled = reason.isNotBlank() && pending == null, onClick = {
        send("Necesito ayuda · " + reason.trim() + if (coords.isEmpty()) "" else " · $coords")
        coords = ""
        reason = ""
    }) { Text("Pedir ayuda al grupo") }
}
