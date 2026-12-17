package com.vaylo.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vaylo.app.R
import com.vaylo.app.RideBook
import com.vaylo.app.communication.RideMessage
import java.time.LocalDate

internal fun vehicleIcon(mode: String) = if (mode == "Moto") R.drawable.ic_motorcycle else R.drawable.ic_car

@Composable
internal fun HomeScreen(nav: Navigator, book: RideBook, log: RideLog, status: String,
                        messages: List<RideMessage>, select: (Section) -> Unit, search: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    var settings by rememberSaveable { mutableStateOf(false) }
    val trip = book.trips.firstOrNull { it.visited < it.stops.size }
    val today = LocalDate.now()
    val due = book.garage.sumOf { bike -> bike.reminders.count { it.due(bike.km, today) } }
    val rides = book.motorcycleRides.filter { it.type == nav.mode }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(10000)
            now = System.currentTimeMillis()
        }
    }
    val warnings = messages.filter { it.isCurrentAlert(now) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Shortcut(Section.Routes, "Preparar itinerario", Modifier.weight(1f), select)
        Shortcut(Section.Group, status, Modifier.weight(1f), select)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Shortcut(Section.Road, if (warnings.size == 1) "1 aviso" else warnings.size.toString() + " avisos", Modifier.weight(1f), select)
        Shortcut(Section.Garage, when {
            due == 1 -> "1 pendiente"
            due > 1 -> "$due pendientes"
            book.garage.isEmpty() -> "Añadir vehículo"
            book.garage.size == 1 -> "1 vehículo"
            else -> book.garage.size.toString() + " vehículos"
        }, Modifier.weight(1f), select)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer,
    ) {
        Column {
            Image(
                painterResource(if (nav.mode == "Moto") R.drawable.carretera else R.drawable.rutas),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(144.dp),
                contentScale = ContentScale.Crop,
            )
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = { settings = true },
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Icon(painterResource(vehicleIcon(nav.mode)), null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(nav.mode)
                        Spacer(Modifier.width(8.dp))
                        Icon(painterResource(R.drawable.ic_chevron_down), "Ajustar conducción", Modifier.size(16.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    Text(if (rides.size == 1) "1 salida" else "${rides.size} salidas",
                        color = colors.onSurfaceVariant, style = type.labelLarge)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(nav.destination?.title ?: "Tu próxima ruta", style = type.headlineMedium,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        when {
                            nav.destination == null -> "Viaje libre"
                            nav.route == null -> "Destino por preparar"
                            else -> "Ruta preparada"
                        } + " · " + if (nav.voice) "Indicaciones con voz" else "Indicaciones sin voz",
                        style = type.bodyMedium, color = colors.onSurfaceVariant,
                    )
                }
                PrimaryAction({
                    if (nav.destination == null || nav.route != null) nav.start()
                    select(Section.Map)
                }) {
                    Icon(painterResource(R.drawable.ic_drive), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (nav.destination != null && nav.route == null) "Preparar ruta" else "Modo conducción")
                }
                OutlinedButton(
                    onClick = { search("") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                ) {
                    Icon(painterResource(R.drawable.ic_search), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Buscar destino")
                }
            }
        }
    }
    if (warnings.isNotEmpty()) {
        Surface(onClick = { select(Section.Road) }, color = colors.primaryContainer,
            shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Text(warnings.last().text, Modifier.padding(14.dp), style = type.titleMedium)
        }
    }
    Panel(trip?.name ?: "Próxima salida") {
        if (trip != null) {
            LinearProgressIndicator(progress = { trip.visited.toFloat() / trip.stops.size },
                modifier = Modifier.fillMaxWidth())
            Hint(trip.visited.toString() + " de " + trip.stops.size + " paradas completadas")
            val next = trip.stops[trip.visited]
            SecondaryAction({ search(next) }) { Text("Ir a " + next) }
        } else Hint("Organiza las paradas y compártelas con el grupo.")
        TextButton({ select(Section.Routes) }) {
            Icon(painterResource(R.drawable.ic_routes), null)
            Spacer(Modifier.width(8.dp))
            Text(if (trip == null) "Crear itinerario" else "Ver itinerarios")
        }
    }
    CheckBeforeDriving(nav.mode, log)
    Hint("Prepara el viaje en parado. La guía GPS funciona con Vaylo en pantalla.")
    if (settings) DriveSettings(nav) { settings = false }
}

@Composable
private fun Shortcut(section: Section, detail: String, modifier: Modifier, select: (Section) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = { select(section) }, modifier = modifier, shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainer) {
        Row(Modifier.padding(12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painterResource(section.icon), null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(section.label, style = MaterialTheme.typography.titleMedium, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                Text(detail, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CheckBeforeDriving(mode: String, log: RideLog) {
    val items = listOf("Neumáticos y frenos", "Luces e intermitentes", "Combustible o carga") +
        when (mode) {
            "Moto" -> listOf("Casco y protecciones", "Cadena o transmisión")
            "Furgoneta" -> listOf("Carga y puertas aseguradas", "Altura y gálibos")
            else -> listOf("Cinturones y retrovisores", "Equipaje asegurado")
        }
    val key = "checks:$mode"
    val date = LocalDate.now().toString()
    val marked = log[key].takeIf { it.firstOrNull() == date }.orEmpty().filter { it in items }
    var expanded by rememberSaveable(mode) { mutableStateOf(false) }
    Panel("Antes de salir · " + mode) {
        LinearProgressIndicator(progress = { marked.size.toFloat() / items.size }, Modifier.fillMaxWidth())
        SecondaryAction({ expanded = !expanded }) {
            Text((if (expanded) "Ocultar" else "Revisar") + " · " + marked.size + " de " + items.size)
        }
        if (expanded) {
            items.forEach { item ->
                val checked = item in marked
                Row(Modifier.fillMaxWidth().clickable {
                    log.set(key, listOf(date) + if (checked) marked - item else marked + item)
                }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked, null)
                    Text(item, Modifier.padding(start = 12.dp))
                }
            }
            TextButton({ log.set(key, emptyList()) }) { Text("Reiniciar revisión") }
        }
    }
}
