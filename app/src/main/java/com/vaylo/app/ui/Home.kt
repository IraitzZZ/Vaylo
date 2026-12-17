package com.vaylo.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
internal fun HomeScreen(nav: Navigator, book: RideBook, log: RideLog, name: String, status: String,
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
    Spacer(Modifier.height(1.dp))
    Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(Color.Black)) {
        Image(painterResource(if (nav.mode == "Moto") R.drawable.carretera else R.drawable.rutas),
            null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Column(Modifier.fillMaxWidth().heightIn(min = 260.dp)
            .background(Brush.verticalGradient(listOf(Color(0x70070509), Color(0x24070509), Color(0xFA09080B))))
            .padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(onClick = { settings = true }, shape = CircleShape,
                    color = Color(0xD9121015), contentColor = Color.White) {
                    Row(Modifier.padding(14.dp, 12.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(painterResource(vehicleIcon(nav.mode)), null)
                        Text(nav.mode, style = type.labelLarge)
                        Icon(painterResource(R.drawable.ic_chevron_down), "Ajustar conducción", Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(if (rides.size == 1) "1 salida" else rides.size.toString() + " salidas", color = Color.White, style = type.labelLarge)
            }
            Spacer(Modifier.height(30.dp))
            Text(if (name.isBlank()) "¿Adónde vamos?" else "Hola, " + name,
                style = type.headlineMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(nav.destination?.title ?: "Viaje libre  ·  " + (if (nav.voice) "Voz activada" else "Sin voz"),
                style = type.bodyMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            PrimaryAction({
                if (nav.destination == null || (nav.route != null && nav.settings.engine == "Vaylo")) nav.start()
                select(Section.Map)
            }) {
                Icon(painterResource(R.drawable.ic_drive), null)
                Spacer(Modifier.width(10.dp))
                Text(if (nav.destination != null && (nav.route == null || nav.settings.engine == "OsmAnd")) "Preparar ruta" else "Modo conducción")
            }
        }
    }
    Surface(onClick = { search("") }, shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.ic_search), null, tint = colors.primary)
            Text("Buscar destino", Modifier.weight(1f), style = type.titleMedium)
            Icon(painterResource(R.drawable.ic_right), null)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Shortcut(Section.Map, "Mapa GPS", Modifier.weight(1f), select)
        Shortcut(Section.Group, status, Modifier.weight(1f), select)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Shortcut(Section.Road, if (warnings.size == 1) "1 aviso" else warnings.size.toString() + " avisos", Modifier.weight(1f), select)
        Shortcut(Section.Garage, when {
            due == 1 -> "1 pendiente"
            due > 1 -> "$due pendientes"
            book.garage.isEmpty() -> "Añadir vehículo"
            book.garage.size == 1 -> "1 vehículo"
            else -> book.garage.size.toString() + " vehículos"
        }, Modifier.weight(1f), select)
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
    Surface(onClick = { select(section) }, modifier = modifier, shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.size(38.dp).background(colors.primaryContainer, CircleShape), Alignment.Center) {
                    Icon(painterResource(section.icon), null, tint = colors.primary, modifier = Modifier.size(21.dp))
                }
                Icon(painterResource(R.drawable.ic_right), null, Modifier.size(18.dp), tint = colors.outline)
            }
            Text(section.label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Text(detail, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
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
