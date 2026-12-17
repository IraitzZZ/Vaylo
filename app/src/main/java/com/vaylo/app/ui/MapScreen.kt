package com.vaylo.app.ui

import android.Manifest
import android.content.Intent
import android.content.Context
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.vaylo.app.R
import com.vaylo.app.RideBook
import com.vaylo.app.car.ProjectedLocationService
import com.vaylo.app.communication.RideMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun GpsButton(signal: Signal, modifier: Modifier = Modifier, retry: () -> Unit) {
    val context = LocalContext.current
    var asked by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        asked = true
        retry()
    }
    FilledTonalButton(modifier = modifier.heightIn(min = 48.dp), onClick = {
        when {
            signal == Signal.Permission && !asked -> request.launch(arrayOf(
                Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
            signal == Signal.Permission -> context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + context.packageName)))
            signal == Signal.Disabled -> context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            else -> retry()
        }
    }) {
        Icon(painterResource(R.drawable.ic_locate), null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (asked && signal == Signal.Permission) "Ajustes de ubicación" else signal.label)
    }
}

@Composable
internal fun MapScreen(nav: Navigator, book: RideBook, log: RideLog, modifier: Modifier,
                       messages: List<RideMessage>, ready: Boolean, sharing: Boolean,
                       setSharing: (Boolean) -> Unit) {
    var revision by remember { mutableIntStateOf(0) }
    val signal = gpsSignal(nav, revision)
    var confirmSharing by rememberSaveable { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(10000)
            now = System.currentTimeMillis()
        }
    }
    val peers = recentPositions(messages, now)
    var settings by rememberSaveable { mutableStateOf(false) }
    var steps by rememberSaveable { mutableStateOf(false) }
    val route = nav.route
    val place = nav.destination
    val context = LocalContext.current
    val night = nav.settings.appearance == "Oscuro" ||
        (nav.settings.appearance == "Sistema" && isSystemInDarkTheme())
    val online = internetAvailable()
    val colors = MaterialTheme.colorScheme
    val map: @Composable (Modifier) -> Unit = { size ->
        StreetMap(nav, size, night, peers = peers) {
            Surface(onClick = { nav.search = "" }, modifier = Modifier.padding(12.dp).fillMaxWidth(),
                shape = MaterialTheme.shapes.large, shadowElevation = 5.dp) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(painterResource(R.drawable.ic_search), null, tint = colors.primary)
                    Text(place?.title ?: "¿Adónde vas?", Modifier.weight(1f), maxLines = 1,
                        overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                    Icon(painterResource(R.drawable.ic_right), null)
                }
            }
            Column(Modifier.align(Alignment.BottomEnd).padding(10.dp),
                horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (signal == Signal.Active) {
                    FilledIconButton(onClick = {
                        nav.fix?.point?.let {
                            log.set("parking:" + nav.mode, listOf(it.lat.toString(), it.lon.toString(),
                                clock(System.currentTimeMillis())))
                            Toast.makeText(context, "Aparcamiento guardado en el buscador", Toast.LENGTH_SHORT).show()
                        }
                    }, modifier = Modifier.size(48.dp)) {
                        Icon(painterResource(R.drawable.ic_park), "Guardar aparcamiento")
                    }
                    FilledTonalIconButton(onClick = { nav.following = true }, modifier = Modifier.size(48.dp)) {
                        Icon(painterResource(R.drawable.ic_locate), "Seguir mi posición")
                    }
                } else GpsButton(signal) { revision++ }
            }
        }
    }
    val panel: @Composable (Modifier) -> Unit = { size ->
        Column(size.verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(vehicleIcon(nav.mode)), null, tint = colors.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(when {
                        route != null -> meters(route.length) + "  ·  " + durationLabel(route.seconds)
                        place != null -> "Destino seleccionado"
                        else -> "Viaje libre"
                    }, style = MaterialTheme.typography.titleMedium)
                    Hint(nav.mode + if (nav.limit > 0) " · Aviso a " + nav.limit + " km/h" else " · Sin aviso de velocidad")
                }
                IconButton(onClick = { settings = true }) {
                    Icon(painterResource(R.drawable.ic_session), "Configurar conducción")
                }
                if (place != null) IconButton(onClick = { nav.target(null) }) {
                    Icon(painterResource(R.drawable.ic_close), "Quitar destino")
                }
            }
            if (peers.isNotEmpty()) Hint("Posiciones recientes del grupo · " + peers.size)
            if (ready || sharing) {
                SecondaryAction({ if (sharing) setSharing(false) else confirmSharing = true }) {
                    Text(if (sharing) "Dejar de compartir posición" else "Compartir posición con el grupo")
                }
                if (sharing) Hint("Ubicación compartida con el grupo mientras Vaylo esté en pantalla.")
            }
            if (!online) Hint("Sin internet. El GPS sigue disponible. El mapa puede estar incompleto.")
            if (place == null) Hint("Busca una dirección o mantén pulsado el mapa. P guarda dónde has aparcado.")
            else {
                if (route == null) Hint("Calcular envía tu posición y destino a OSRM. Ruta de coche para todos los vehículos.")
                if (route != null) {
                    SecondaryAction({ steps = true }) {
                        Icon(painterResource(R.drawable.ic_routes), null)
                        Spacer(Modifier.width(10.dp))
                        Text("Revisar indicaciones")
                    }
                    SecondaryAction({
                        val prepared = ProjectedLocationService.prepare(context)
                        Toast.makeText(context, if (prepared) "Abre Vaylo en Android Auto e inicia la ruta"
                            else "Android no pudo preparar el GPS", Toast.LENGTH_LONG).show()
                    }, enabled = signal == Signal.Active) {
                        Icon(painterResource(R.drawable.ic_car), null)
                        Spacer(Modifier.width(10.dp))
                        Text("Preparar Android Auto")
                    }
                }
                if (nav.guide?.offRoute == true) Hint("Estás fuera de la ruta calculada.")
                nav.problem?.let { Text(it, color = colors.error) }
                if (nav.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                SecondaryAction({ nav.calculate() }, enabled = nav.fix != null && !nav.loading) {
                    Text(if (route == null) "Calcular con Vaylo" else "Recalcular con Vaylo")
                }
                if (nav.settings.engine != "OsmAnd") {
                    TextButton({ openOsmAnd(context, place, nav.mode) }) { Text("Navegar con OsmAnd") }
                }
            }
            if (place != null && nav.settings.engine == "OsmAnd") {
                PrimaryAction({ openOsmAnd(context, place, nav.mode) }) { Text("Navegar con OsmAnd") }
                if (route != null) SecondaryAction(nav::start) { Text("Iniciar ruta en Vaylo") }
            } else {
                PrimaryAction(nav::start, enabled = !nav.loading && (place == null || route != null)) {
                    Icon(painterResource(R.drawable.ic_drive), null)
                    Spacer(Modifier.width(10.dp))
                    Text(if (route != null) "Iniciar navegación" else "Modo conducción")
                }
            }

        }
    }
    BoxWithConstraints(modifier) {
        if (maxWidth > 590.dp && maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize()) {
                map(Modifier.weight(1f).fillMaxHeight())
                panel(Modifier.width(310.dp).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                map(Modifier.weight(1f).fillMaxWidth())
                panel(Modifier.fillMaxWidth().heightIn(max = this@BoxWithConstraints.maxHeight * .52f))
            }
        }
    }
    if (confirmSharing) AlertDialog(
        onDismissRequest = { confirmSharing = false }, title = { Text("Compartir posición") },
        text = { Text("Los miembros del grupo pueden ver tus coordenadas y retransmitirlas. Vaylo envía la posición cada 30 segundos si hay GPS y sigue en pantalla.") },
        confirmButton = { TextButton({ setSharing(true); confirmSharing = false }, enabled = ready) { Text("Compartir") } },
        dismissButton = { TextButton({ confirmSharing = false }) { Text("Cancelar") } },
    )
    if (steps && route != null) RouteSteps(route) { steps = false }
    nav.search?.let { DestinationSearch(it, nav, book, log) }
    if (settings) DriveSettings(nav) { settings = false }
}

@Composable
private fun RouteSteps(route: RoadRoute, close: () -> Unit) {
    Dialog(onDismissRequest = close) {
        Surface(shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text("Tu recorrido", style = MaterialTheme.typography.titleLarge)
                Hint(meters(route.length) + " · " + durationLabel(route.seconds) + " · Desde la salida")
                LazyColumn(Modifier.weight(1f, fill = false).padding(vertical = 12.dp)) {
                    itemsIndexed(route.turns) { index, turn ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(turn.arrow, color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.headlineMedium)
                            Column {
                                Hint(if (index == 0) "Salida" else meters(turn.at))
                                Text(turn.text, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        HorizontalDivider()
                    }
                }
                PrimaryAction(close) { Text("Volver al mapa") }
            }
        }
    }
}

@Composable
private fun DestinationSearch(initial: String, nav: Navigator, book: RideBook, log: RideLog) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf(initial) }
    var results by remember { mutableStateOf<List<Place>?>(null) }
    var busy by remember { mutableStateOf(false) }
    val parking = log.parked(nav.mode)
    Dialog(onDismissRequest = { nav.search = null }) {
        Surface(shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Buscar destino", style = MaterialTheme.typography.titleLarge)
                Field("Dirección o latitud, longitud", query, 150) { query = it; results = null }
                Hint("Las direcciones se consultan con el servicio de búsqueda de Android.")
                PrimaryAction(onClick = {
                    val term = query
                    busy = true
                    scope.launch {
                        try {
                            val found = searchPlaces(context, term.trim())
                            if (term == query) results = found
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            if (term == query) results = emptyList()
                        } finally {
                            busy = false
                        }
                    }
                }, enabled = query.isNotBlank() && !busy) { Text(if (busy) "Buscando…" else "Buscar") }
                if (results?.isEmpty() == true) Hint("Sin resultados. Prueba con la ciudad, coordenadas o una pulsación larga en el mapa.")
                results.orEmpty().forEach { place ->
                    SecondaryAction({ nav.target(place) }) { Text(place.title) }
                }
                if (parking != null) {
                    HorizontalDivider()
                    SecondaryAction({ nav.target(parking) }) { Text(parking.title) }
                    TextButton({ log.set("parking:" + nav.mode, emptyList()) }) { Text("Borrar aparcamiento") }
                }
                book.trips.filter { it.visited < it.stops.size }.take(4).forEach { trip ->
                    val stop = trip.stops[trip.visited]
                    TextButton({ query = stop; results = null }) { Text(trip.name + " · " + stop) }
                }
                TextButton({ nav.search = null }) { Text("Cerrar") }
            }
        }
    }
}

@Composable
internal fun DriveSettings(nav: Navigator, close: () -> Unit) {
    AlertDialog(onDismissRequest = close, title = { Text("Conducción") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VehicleOptions(vehicleTypes, nav.mode, nav::choose)
            HorizontalDivider()
            Text("Aviso personal en km/h", style = MaterialTheme.typography.titleMedium)
            VehicleOptions(listOf("No", "30", "50", "80", "90", "100", "120"),
                if (nav.limit == 0) "No" else nav.limit.toString()) { nav.threshold(it.toIntOrNull() ?: 0) }
            Hint("Se guarda por tipo de vehículo. Consulta siempre la señalización de la vía.")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Voz en español", Modifier.weight(1f))
                Switch(nav.voice, { nav.toggleSpeech() })
            }
            Hint("Configura el viaje en parado. La guía necesita GPS preciso y Vaylo en pantalla. El mapa y las rutas nuevas necesitan internet.")
        }
    }, confirmButton = { TextButton(close) { Text("Listo") } })
}

internal fun openOsmAnd(context: Context, place: Place, mode: String) {
    val profile = if (mode == "Moto") "motorcycle" else "car"
    val uri = Uri.Builder().scheme("osmand.api").authority("navigate")
        .appendQueryParameter("dest_lat", place.point.lat.toString())
        .appendQueryParameter("dest_lon", place.point.lon.toString())
        .appendQueryParameter("dest_name", place.title)
        .appendQueryParameter("profile", profile)
        .build()
    for (app in listOf("net.osmand", "net.osmand.plus")) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage(app))
            return
        } catch (_: android.content.ActivityNotFoundException) {
            continue
        }
    }
    Toast.makeText(context, "Instala OsmAnd y descarga el mapa de tu zona", Toast.LENGTH_LONG).show()
}
