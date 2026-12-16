package com.vaylo.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.telephony.ServiceState
import android.telephony.TelephonyManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlin.math.sqrt

@Composable
internal fun RoadSensors(ready: Boolean, send: (String) -> Unit, log: RideLog) {
    val context = LocalContext.current
    val sensors = context.getSystemService(SensorManager::class.java)
    val sensor = sensors?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    var detecting by remember { mutableStateOf(false) }
    var peak by remember { mutableFloatStateOf(0f) }
    var place by remember { mutableStateOf("") }
    DisposableEffect(detecting, sensor) {
        var last = 0L
        val listener = object : SensorEventListener {
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            override fun onSensorChanged(event: SensorEvent) {
                val now = SystemClock.elapsedRealtime()
                val acceleration = sqrt(event.values.take(3).sumOf { (it * it).toDouble() }).toFloat()
                if (acceleration > 14 && now - last > 2500) {
                    peak = acceleration
                    last = now
                }
            }
        }
        val lifecycle = (context as? LifecycleOwner)?.lifecycle
        fun register() {
            if (detecting && sensor != null) sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> register()
                Lifecycle.Event.ON_STOP -> sensors?.unregisterListener(listener)
                else -> Unit
            }
        }
        if (lifecycle == null) register() else lifecycle.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            sensors?.unregisterListener(listener)
        }
    }
    Panel("Posibles baches") {
        Hint("Usa un soporte estable. Un impacto puede tener otras causas. Revisa la observación en una parada.")
        FilterChip(detecting, { detecting = !detecting }, { Text("Detectar impactos en esta pantalla") },
            enabled = sensor != null)
        if (sensor == null) Hint("Este móvil no ofrece el sensor necesario.")
        if (peak > 0) {
            Text("Posible impacto · ${peak.toInt()} m/s²")
            Field("Tramo aproximado", place) { place = it }
            PrimaryAction(enabled = ready && place.isNotBlank(), onClick = {
                send("Aviso · Bache · ${place.trim()} · Ambos sentidos")
                peak = 0f
            }) { Text("Confirmar y compartir") }
            TextButton(onClick = { peak = 0f }) { Text("Descartar impacto") }
        }
    }

    var segment by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val state = if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED &&
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        ) {
            try {
                context.getSystemService(TelephonyManager::class.java)?.serviceState?.state
            } catch (_: SecurityException) {
                null
            }
        } else null
        result = when (state) {
            ServiceState.STATE_IN_SERVICE -> "Con servicio"
            ServiceState.STATE_OUT_OF_SERVICE -> "Sin servicio"
            ServiceState.STATE_EMERGENCY_ONLY -> "Solo emergencias"
            ServiceState.STATE_POWER_OFF -> "Radio apagada"
            else -> "No se pudo consultar la red móvil. Revisa los permisos."
        }
        if (state in setOf(ServiceState.STATE_IN_SERVICE, ServiceState.STATE_OUT_OF_SERVICE,
                ServiceState.STATE_EMERGENCY_ONLY)) {
            log.add("mobile", "${segment.trim()} · $result · ${clock(System.currentTimeMillis())}")
        }
    }
    Panel("Tramos sin cobertura móvil") {
        Hint("La medición se guarda solo en este móvil. Indica el tramo y toma muestras en paradas seguras.")
        Field("Tramo", segment) { segment = it }
        PrimaryAction(enabled = segment.isNotBlank(), onClick = {
            permission.launch(arrayOf(Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }) { Text("Medir servicio móvil") }
        if (result.isNotEmpty()) Text(result)
        log["mobile"].forEach { Text(it) }
        if (log["mobile"].isNotEmpty()) Delete("mediciones") { log.set("mobile", emptyList()) }
    }
}
