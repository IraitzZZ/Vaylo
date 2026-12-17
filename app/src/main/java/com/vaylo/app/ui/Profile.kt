package com.vaylo.app.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vaylo.app.MotorcycleRide
import com.vaylo.app.ProfilePhoto
import com.vaylo.app.R
import com.vaylo.app.RideBook
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date

@Composable
internal fun ProfileButton(photo: Bitmap?, open: () -> Unit) {
    IconButton(onClick = open, modifier = Modifier.semantics { contentDescription = "Abrir perfil" }) {
        ProfileAvatar(photo, Modifier.size(36.dp))
    }
}

@Composable
private fun ProfileAvatar(photo: Bitmap?, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.clip(CircleShape).background(colors.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (photo == null) {
            Icon(painterResource(R.drawable.ic_profile), null, Modifier.fillMaxSize(.55f), colors.primary)
        } else {
            val image = remember(photo) { photo.asImageBitmap() }
            Image(image, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
internal fun ProfileScreen(
    name: String,
    saveName: (String) -> Unit,
    photo: ProfilePhoto,
    log: RideLog,
    book: RideBook,
    save: (RideBook) -> Unit,
    close: () -> Unit,
    openGarage: () -> Unit,
    openSetup: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var addingRide by rememberSaveable { mutableStateOf(false) }
    var addingVehicle by rememberSaveable { mutableStateOf(false) }
    val number = remember { NumberFormat.getIntegerInstance() }
    Column(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(colors.surfaceContainer)
                .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = close) { Icon(painterResource(R.drawable.ic_back), "Volver") }
            Text("Perfil", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        }
        HorizontalDivider(color = colors.outlineVariant)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item("identity") { ProfileIdentity(name, saveName, photo) }
            item("stats") {
                Panel("Tu actividad") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileStat("En moto", number.format(book.motorcycleRides.count { it.type == "Moto" }), Modifier.weight(1f))
                        ProfileStat("Km registrados", number.format(book.recordedRideKm), Modifier.weight(1f))
                        ProfileStat("En coche", number.format(book.motorcycleRides.count { it.type == "Coche" }), Modifier.weight(1f))
                    }
                    Hint("Furgoneta · " + book.motorcycleRides.count { it.type == "Furgoneta" } +
                        "    /    Rutas guardadas · " + book.trips.size)
                    if (addingRide) {
                        RideEntry(book, log, cancel = { addingRide = false }) {
                            save(book.record(it))
                            addingRide = false
                        }
                    } else {
                        PrimaryAction(onClick = { addingRide = true }) { Text("Registrar salida") }
                    }
                }
            }
            item("vehicles") {
                Panel("Mis vehículos") {
                    if (book.garage.isEmpty() && !addingVehicle) Hint("Añade tu primer vehículo.")
                    book.garage.forEach { vehicle ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(vehicleIcon(log.vehicleType(vehicle.id))), null, Modifier.size(22.dp), colors.primary)
                            Column(Modifier.weight(1f)) {
                                Text(vehicle.name, style = MaterialTheme.typography.titleMedium)
                                Hint("${number.format(vehicle.km)} km")
                            }
                        }
                    }
                    if (addingVehicle) {
                        VehicleForm(log,
                            add = { vehicle -> save(book.save(vehicle)); addingVehicle = false },
                            cancel = { addingVehicle = false },
                        )
                    } else {
                        SecondaryAction(onClick = { addingVehicle = true }) { Text("Añadir vehículo") }
                    }
                    if (book.garage.isNotEmpty()) {
                        TextButton(onClick = openGarage) { Text("Abrir garaje") }
                    }
                }
            }
            item("setup") {
                SecondaryAction(onClick = openSetup) { Text("Configurar permisos y batería") }
            }
            item("history") {
                Text("Historial de salidas", Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge)
                if (book.motorcycleRides.isEmpty()) Hint("Tus salidas registradas aparecerán aquí.")
            }
            items(book.motorcycleRides, key = { it.id }) { ride ->
                var summary by rememberSaveable { mutableStateOf(false) }
                if (summary) RideSummary(ride, saved = false) { summary = false }
                val date = remember(ride.recordedAt) {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(ride.recordedAt))
                }
                Panel(date) {
                    Text(listOfNotNull(ride.type, ride.vehicleName, ride.durationSeconds?.let { durationLabel(it) }).joinToString(" · "))
                    ride.distanceLabel()?.let { Hint(it) }
                    TextButton({ summary = true }) { Text("Ver y compartir resumen") }
                    Delete("esta salida") { save(book.copy(motorcycleRides = book.motorcycleRides - ride)) }
                }
            }
        }
    }
}

@Composable
private fun ProfileIdentity(name: String, saveName: (String) -> Unit, photo: ProfilePhoto) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf(name) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photo.update(uri)
    }
    Panel(name.ifBlank { "Mi perfil" }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProfileAvatar(photo.image, Modifier.size(68.dp))
            Column(Modifier.weight(1f)) {
                TextButton(onClick = {
                    pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }, enabled = !photo.busy) {
                    Text(if (photo.image == null) "Añadir foto" else "Cambiar foto")
                }
                if (photo.image != null) {
                    TextButton(onClick = { photo.update(null) }, enabled = !photo.busy) { Text("Quitar foto") }
                }
            }
        }
        if (photo.error) Hint("No se pudo actualizar la foto. Inténtalo otra vez.")
        if (editing) {
            Field("Nombre", draft, 40) { draft = it }
            Row {
                TextButton(onClick = { saveName(draft.trim()); editing = false }) { Text("Guardar nombre") }
                TextButton(onClick = { editing = false }) { Text("Cancelar") }
            }
        } else {
            TextButton(onClick = { draft = name; editing = true }) {
                Text(if (name.isBlank()) "Añadir nombre" else "Editar nombre")
            }
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.clip(MaterialTheme.shapes.small).background(colors.surfaceContainerHigh).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = colors.primary)
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun RideEntry(book: RideBook, log: RideLog, cancel: () -> Unit, record: (MotorcycleRide) -> Unit) {
    var kilometers by rememberSaveable { mutableStateOf("") }
    val vehicle = if (book.garage.isNotEmpty()) {
        Hint("Vehículo de la salida")
        ChooseVehicle(book)
    } else null
    var type by rememberSaveable { mutableStateOf("Moto") }
    if (vehicle == null) VehicleOptions(vehicleTypes, type) { type = it }
    Field("Distancia en km (opcional)", kilometers, 7, KeyboardOptions(keyboardType = KeyboardType.Number)) {
        if (it.all { char -> char in '0'..'9' }) kilometers = it
    }
    PrimaryAction(onClick = {
        record(MotorcycleRide(System.currentTimeMillis(), kilometers.toIntOrNull(), vehicle?.name,
            type = vehicle?.let { log.vehicleType(it.id) } ?: type))
    }) { Text("Guardar salida") }
    TextButton(onClick = cancel) { Text("Cancelar") }
}
