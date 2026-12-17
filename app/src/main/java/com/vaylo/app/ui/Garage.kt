package com.vaylo.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import com.vaylo.app.R
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import com.vaylo.app.RideBook
import com.vaylo.app.ServiceEntry
import com.vaylo.app.Vehicle
import java.time.LocalDate

@Composable
internal fun Garage(book: RideBook, save: (RideBook) -> Unit, log: RideLog) {
    var adding by rememberSaveable { mutableStateOf(book.garage.isEmpty()) }
    val today = LocalDate.now()
    val due = book.garage.sumOf { vehicle -> vehicle.reminders.count { it.due(vehicle.km, today) } }
    if (book.garage.isNotEmpty()) {
        val vehicles = book.garage.size
        val vehicleLabel = if (vehicles == 1) "1 vehículo" else "$vehicles vehículos"
        val reminderLabel = if (due == 1) "1 revisión pendiente" else "$due revisiones pendientes"
        Text("$vehicleLabel · $reminderLabel", style = MaterialTheme.typography.titleMedium)
    }
    if (!adding) {
        PrimaryAction(onClick = { adding = true }) { Text("Añadir vehículo") }
    } else {
        Panel("Nuevo vehículo") {
            if (book.garage.isEmpty()) Hint("Añade tu vehículo para guardar el kilometraje y sus revisiones.")
            VehicleForm(log,
                add = { vehicle -> save(book.save(vehicle)); adding = false },
                cancel = if (book.garage.isNotEmpty()) ({ adding = false }) else null,
            )
        }
    }
    book.garage.forEach { bike ->
        key(bike.id) {
            Panel(bike.name) {
                val colors = MaterialTheme.colorScheme
                val type = log.vehicleType(bike.id)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(50.dp).background(colors.primaryContainer, CircleShape), Alignment.Center) {
                        Icon(painterResource(vehicleIcon(type)), null, tint = colors.primary)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("${"%,d".format(bike.km)} km", style = MaterialTheme.typography.headlineMedium)
                        Hint(type)
                    }
                }
                var editKm by rememberSaveable { mutableStateOf(false) }
                TextButton({ editKm = !editKm }) { Text(if (editKm) "Cancelar" else "Editar kilometraje") }
                if (editKm) {
                    var current by rememberSaveable(bike.km) { mutableStateOf(bike.km.toString()) }
                    Distance("Kilómetros", current) { current = it }
                    val minimum = bike.history.maxOfOrNull { it.km } ?: 0
                    val value = current.toIntOrNull()
                    if (value != bike.km) {
                        if (value == null || value < minimum) Hint("Introduce al menos $minimum km.")
                        PrimaryAction(enabled = value != null && value >= minimum,
                            onClick = {
                            save(book.save(bike.copy(km = current.toInt())))
                            editKm = false
                        }) {
                            Text("Actualizar kilometraje")
                        }
                    }
                }
                if (bike.reminders.isEmpty()) Hint("Registra una revisión para programar el próximo servicio.")
                bike.reminders.sortedByDescending { it.due(bike.km, today) }.forEach { reminder ->
                    val pending = reminder.due(bike.km, today)
                    Surface(color = if (pending) colors.errorContainer else colors.surfaceContainerHigh,
                        contentColor = if (pending) colors.onErrorContainer else colors.onSurface,
                        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(if (pending) "Revisión pendiente" else "Próxima revisión",
                                style = MaterialTheme.typography.labelLarge)
                            Text(reminder.task, style = MaterialTheme.typography.titleMedium)
                            val nextKm = reminder.nextKm
                            if (nextKm != null && nextKm > reminder.km) {
                                val progress = ((bike.km - reminder.km).toFloat() /
                                    (nextKm - reminder.km)).coerceIn(0f, 1f)
                                LinearProgressIndicator({ progress }, Modifier.fillMaxWidth(),
                                    color = if (pending) colors.error else colors.primary)
                            }
                            if (nextKm != null) Text(if (nextKm <= bike.km) "Vencida a los $nextKm km"
                                else "Quedan ${nextKm - bike.km} km · Revisión a los $nextKm km",
                                style = MaterialTheme.typography.bodyMedium)
                            reminder.nextDate?.let { date ->
                                Text(date.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                                    style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Maintenance(bike) { save(book.save(it)) }
                if (bike.history.isNotEmpty()) {
                    var history by rememberSaveable { mutableStateOf(false) }
                    SecondaryAction({ history = !history }) {
                        Text(if (history) "Ocultar historial" else "Historial · ${bike.history.size} entradas")
                    }
                    if (history) {
                        ExportText("Vaylo-mantenimiento.txt", bike.name + "\n" +
                            bike.history.joinToString("\n") { "${it.date} · ${it.km} km · ${it.task}" })
                        bike.history.forEachIndexed { index, item ->
                            HorizontalDivider()
                            Text(item.task)
                            Hint("${item.date} · ${item.km} km")
                            Delete(item.task) {
                                save(book.save(bike.copy(history = bike.history.toMutableList().apply { removeAt(index) })))
                            }
                        }
                    }
                }
                HorizontalDivider()
                Delete(bike.name) { save(book.copy(garage = book.garage - bike)) }
            }
        }
    }
}

@Composable
internal fun VehicleForm(log: RideLog, add: (Vehicle) -> Unit, cancel: (() -> Unit)?) {
    var name by rememberSaveable { mutableStateOf("") }
    var km by rememberSaveable { mutableStateOf("") }
    val distance = km.toIntOrNull()
    var type by rememberSaveable { mutableStateOf("Moto") }
    VehicleOptions(vehicleTypes, type) { type = it }
    Field("Marca y modelo", name) { name = it }
    Distance("Kilometraje actual", km) { km = it }
    PrimaryAction(enabled = name.isNotBlank() && distance != null, onClick = {
        distance?.let {
            val vehicle = Vehicle(name.trim(), it)
            log.set("profile:" + vehicle.id, listOf(type))
            add(vehicle)
        }
    }) { Text("Añadir al garaje") }
    if (cancel != null) TextButton(onClick = cancel) { Text("Cancelar") }
}

@Composable
private fun Distance(label: String, value: String, update: (String) -> Unit) {
    Field(label, value, 8, KeyboardOptions(keyboardType = KeyboardType.Number)) { if (it.all { c -> c in '0'..'9' }) update(it) }
}

@Composable
private fun Maintenance(bike: Vehicle, save: (Vehicle) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    SecondaryAction(onClick = { expanded = !expanded }) {
        Text(if (expanded) "Cancelar" else "Registrar revisión")
    }
    if (!expanded) return
    var task by rememberSaveable { mutableStateOf("") }
    var km by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf("") }
    Field("Trabajo realizado", task) { task = it }
    Hint("Se guardará hoy con ${bike.km} km. Repetir el nombre sustituye el recordatorio anterior.")
    Distance("Próxima revisión en el km (opcional)", km) { km = it }
    Field("Próxima fecha (AAAA-MM-DD)", date, 10) { date = it }
    val next = runCatching { LocalDate.parse(date) }.getOrNull()
    val today = LocalDate.now()
    val validKm = km.isEmpty() || km.toInt() > bike.km
    val validDate = date.isEmpty() || (next != null && next > today)
    if (!validKm) Hint("El kilometraje debe superar el actual.")
    if (!validDate) Hint("Escribe una fecha futura válida o deja el campo vacío.")
    PrimaryAction(enabled = task.isNotBlank() && validDate && validKm, onClick = {
        val entry = ServiceEntry(task.trim(), bike.km, today, km.toIntOrNull(), next)
        save(bike.copy(history = listOf(entry) + bike.history))
        expanded = false
    }) { Text("Guardar revisión") }
}
