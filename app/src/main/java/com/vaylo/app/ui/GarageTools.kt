package com.vaylo.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.vaylo.app.RideBook
import com.vaylo.app.Vehicle
import com.vaylo.app.communication.RideMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ChooseVehicle(book: RideBook): Vehicle? {
    var id by rememberSaveable { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    val bike = book.garage.firstOrNull { it.id == id } ?: book.garage.firstOrNull()
    if (bike == null) Hint("Añade un vehículo en Mantenimiento.")
    else androidx.compose.foundation.layout.Box {
        SecondaryAction(onClick = { expanded = true }) { Text(bike.name) }
        DropdownMenu(expanded, { expanded = false }) {
            book.garage.forEach {
                DropdownMenuItem(text = { Text(it.name) }, onClick = { id = it.id; expanded = false })
            }
        }
    }
    return bike
}

@Composable
internal fun ExportText(filename: String, text: String, label: String = "Exportar historial", mime: String = "text/plain") {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mime)) { uri ->
        if (uri != null) scope.launch {
            result = withContext(Dispatchers.IO) {
                try {
                    (context.contentResolver.openOutputStream(uri) ?: error("Sin archivo")).use {
                        it.write(text.encodeToByteArray())
                    }
                    "Archivo guardado"
                } catch (_: Exception) { "No se pudo guardar el archivo" }
            }
        }
    }
    TextButton(onClick = { picker.launch(filename) }) { Text(label) }
    if (result.isNotEmpty()) Hint(result)
}

@Composable
internal fun RunningCosts(book: RideBook, log: RideLog) {
    val bike = ChooseVehicle(book) ?: return
    var ride by rememberSaveable { mutableStateOf("") }
    var km by rememberSaveable { mutableStateOf("") }
    var liters by rememberSaveable { mutableStateOf("") }
    val distance = km.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.1..100000.0 }
    val fuel = liters.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.01..2000.0 }
    val key = "fuel:${bike.id}"
    Panel("Comparar consumo") {
        Field("Ruta o tipo de trayecto", ride) { ride = it }
        Field("Distancia (km)", km, 10) { km = it }
        Field("Combustible (L)", liters, 10) { liters = it }
        PrimaryAction(enabled = ride.isNotBlank() && distance != null && fuel != null, onClick = {
            if (distance != null && fuel != null) {
                log.add(key, "${ride.trim()} · %.2f L/100 km · %.1f km".format(fuel / distance * 100, distance))
                km = ""
                liters = ""
            }
        }) { Text("Guardar consumo") }
        var filter by rememberSaveable { mutableStateOf("") }
        Field("Comparar trayectos por nombre", filter) { filter = it }
        log[key].filter { it.substringBefore(" · ").contains(filter.trim(), ignoreCase = true) }.forEach { Text(it) }
        if (log[key].isNotEmpty()) Delete("registros de consumo") { log.set(key, emptyList()) }
    }
}

@Composable
internal fun GarageEquipment(
    book: RideBook, messages: List<RideMessage>, ready: Boolean, send: (String) -> Unit, log: RideLog,
) {
    Panel("Inventario de grupo") {
        var item by rememberSaveable { mutableStateOf("") }
        var who by rememberSaveable { mutableStateOf("") }
        Field("Herramienta o equipo", item, 44) { item = it }
        Field("Quién lo lleva", who, 44) { who = it }
        PrimaryAction(enabled = ready && item.isNotBlank() && who.isNotBlank(), onClick = {
            send("Equipo · ${item.trim()} · ${who.trim()}")
        }) { Text("Compartir equipo") }
        messages.asReversed().filter { it.text.startsWith("Equipo · ") }
            .distinctBy { it.text.split(" · ").getOrNull(1)?.lowercase() }
            .forEach { Text(it.text.removePrefix("Equipo · ")) }
    }
    val bike = ChooseVehicle(book) ?: return
    key(bike.id) { VehicleProfile(bike, book, log) }
}

@Composable
private fun VehicleProfile(bike: Vehicle, book: RideBook, log: RideLog) {
    val values = log["profile:${bike.id}"]
    val types = listOf("Moto", "Coche", "Furgoneta")
    var type by rememberSaveable { mutableStateOf(values.getOrNull(0) ?: types.first()) }
    var height by rememberSaveable { mutableStateOf(values.getOrNull(1).orEmpty()) }
    var width by rememberSaveable { mutableStateOf(values.getOrNull(2).orEmpty()) }
    val profileHeight = values.getOrNull(1)?.toIntOrNull()
    val profileWidth = values.getOrNull(2)?.toIntOrNull()
    Panel("Perfil de vehículo") {
        VehicleOptions(types, type) { type = it }
        Field("Altura (cm)", height, 3) { if (it.all(Char::isDigit)) height = it }
        Field("Anchura (cm)", width, 3) { if (it.all(Char::isDigit)) width = it }
        PrimaryAction(enabled = (height.toIntOrNull() ?: 0) > 0 && (width.toIntOrNull() ?: 0) > 0,
            onClick = { log.set("profile:${bike.id}", listOf(type, height, width)) }) { Text("Guardar perfil") }
        if (profileHeight != null) Hint("Guardado · ${values.first()}, $profileHeight cm de alto, $profileWidth cm de ancho")
    }
    val trip = ChooseTrip(book)
    if (trip != null) key(trip.id) {
        val restrictions = log["limits:${trip.id}"]
        var maxHeight by rememberSaveable { mutableStateOf(restrictions.getOrNull(0).orEmpty()) }
        var maxWidth by rememberSaveable { mutableStateOf(restrictions.getOrNull(1).orEmpty()) }
        var excluded by rememberSaveable { mutableStateOf(restrictions.getOrNull(2).orEmpty()) }
        Panel("Restricciones conocidas de la ruta") {
            Field("Altura máxima (cm)", maxHeight, 3) { if (it.all(Char::isDigit)) maxHeight = it }
            Field("Anchura máxima (cm)", maxWidth, 3) { if (it.all(Char::isDigit)) maxWidth = it }
            val options = listOf("Todos") + types
            VehicleOptions(options, excluded.ifEmpty { options.first() }) {
                excluded = if (it == options.first()) "" else it
            }
            Hint("Elige el tipo excluido por la señal o «Todos» si se permiten los tres.")
            PrimaryAction(onClick = { log.set("limits:${trip.id}", listOf(maxHeight, maxWidth, excluded)) }) {
                Text("Guardar restricciones")
            }
        }
    }
    var compatibleOnly by rememberSaveable { mutableStateOf(true) }
    Panel("Rutas para este vehículo") {
        FilterChip(compatibleOnly, { compatibleOnly = !compatibleOnly }, { Text("Ocultar incompatibles") })
        book.trips.forEach { route ->
            val limit = log["limits:${route.id}"]
            val fits = (limit.getOrNull(0)?.toIntOrNull()?.let { profileHeight == null || profileHeight <= it } ?: true) &&
                (limit.getOrNull(1)?.toIntOrNull()?.let { profileWidth == null || profileWidth <= it } ?: true) &&
                (limit.getOrNull(2).isNullOrEmpty() || values.firstOrNull() != limit[2])
            if (fits || !compatibleOnly) Text(route.name + when {
                !fits -> " · incompatible"
                limit.all { it.isBlank() } || profileHeight == null -> " · sin datos suficientes"
                else -> " · compatible con los límites guardados"
            })
        }
    }
}

@Composable
private fun VehicleOptions(options: List<String>, current: String, select: (String) -> Unit) {
    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(selected = option == current, onClick = { select(option) },
                label = { Text(option) })
        }
    }
}
