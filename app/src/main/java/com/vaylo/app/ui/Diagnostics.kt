package com.vaylo.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.vaylo.app.RideBook
import com.vaylo.app.communication.ObdReader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch

@SuppressLint("MissingPermission")
@Composable
internal fun Diagnostics(book: RideBook, log: RideLog) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bike = ChooseVehicle(book)
    var devices by remember { mutableStateOf(emptyList<BluetoothDevice>()) }
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    val manager = context.getSystemService(BluetoothManager::class.java)
    fun listDevices() {
        devices = runCatching { manager?.adapter?.bondedDevices.orEmpty().toList() }.getOrDefault(emptyList())
        result = if (devices.isEmpty()) "Empareja el adaptador Bluetooth clásico desde los ajustes de Android." else ""
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) listDevices() else result = "Hace falta permiso de Dispositivos cercanos."
    }
    Panel("Lectura OBD-II") {
        Hint("Usa un ELM327 Bluetooth clásico con el vehículo estacionado. Se consultan códigos almacenados.")
        SecondaryAction(enabled = !running, onClick = {
            if (context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED)
                listDevices()
            else permission.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }) { Text("Ver adaptadores emparejados") }
        devices.forEach { device ->
            SecondaryAction(enabled = !running && bike != null, onClick = {
                val vehicle = bike ?: return@SecondaryAction
                running = true
                result = "Consultando códigos…"
                scope.launch {
                    try {
                        val codes = ObdReader.read(device)
                        result = if (codes.isEmpty()) "Sin códigos almacenados" else codes.joinToString(", ")
                        log.add("obd:${vehicle.id}", "${clock(System.currentTimeMillis())} · $result")
                    } catch (_: TimeoutCancellationException) {
                        result = "El adaptador tardó demasiado en responder."
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        result = "No se pudo leer. Comprueba el adaptador, el contacto y la compatibilidad OBD-II."
                    } finally {
                        running = false
                    }
                }
            }) { Text(runCatching { device.name }.getOrNull() ?: device.address) }
        }
        if (result.isNotEmpty()) Hint(result)
        if (bike != null) {
            val key = "obd:${bike.id}"
            log[key].forEach { Text(it) }
            if (log[key].isNotEmpty()) Delete("historial OBD-II") { log.set(key, emptyList()) }
        }
    }
}
