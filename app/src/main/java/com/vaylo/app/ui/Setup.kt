package com.vaylo.app.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.vaylo.app.communication.mesh.ClusterSession

private enum class SetupPermission(
    val title: String, val description: String, val permissions: List<String>,
) {
    Nearby("Dispositivos cercanos", "Conectar con el grupo por Bluetooth y Wi-Fi.",
        ClusterSession.permissions),
    Microphone("Micrófono", "Hablar con el grupo en el canal de voz.",
        listOf(Manifest.permission.RECORD_AUDIO)),
    Camera("Cámara", "Escanear las invitaciones QR.",
        listOf(Manifest.permission.CAMERA)),
    Notifications("Notificaciones", "Ver cuándo está activa la sesión de voz.",
        listOf(Manifest.permission.POST_NOTIFICATIONS)),
    Location("Ubicación", "Adjuntar tu posición cuando tú lo elijas.",
        listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)),
}

@Composable
internal fun PermissionSetup() {
    val context = LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    var settingsFailed by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        revision++
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { revision++ }
    val allowed = remember(revision, context) {
        SetupPermission.entries.filter { option ->
            val grants = option.permissions.map { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
            if (option == SetupPermission.Location) grants.any { it } else grants.all { it }
        }
    }

    Text("Permisos de Vaylo", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
    Hint("Activa las funciones que quieras usar. Puedes volver a esta pantalla desde Perfil.")
    SetupPermission.entries.forEach { option ->
        Panel(option.title) {
            Hint(option.description)
            if (option in allowed) {
                Text("Concedido", Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            } else {
                SecondaryAction(onClick = {
                    request.launch(option.permissions.toTypedArray())
                }) { Text("Permitir ${option.title.lowercase()}") }
            }
        }
    }
    TextButton(onClick = {
        settingsFailed = !openSettings(context, appDetails(context))
    }) { Text("Abrir ajustes de Vaylo") }
    if (settingsFailed) Hint("Busca Vaylo en Ajustes de Android → Aplicaciones.")
}

@Composable
internal fun BatterySetup() {
    val context = LocalContext.current
    val power = remember(context) { context.getSystemService(PowerManager::class.java) }
    var exempt by remember(context) { mutableStateOf(power.isIgnoringBatteryOptimizations(context.packageName)) }
    var settingsFailed by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        exempt = power.isIgnoringBatteryOptimizations(context.packageName)
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        exempt = power.isIgnoringBatteryOptimizations(context.packageName)
    }

    Text("Batería en segundo plano", Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineMedium)
    Hint("Permite que Android mantenga la actividad del grupo con la pantalla apagada durante la ruta.")
    Panel("Optimización de batería") {
        Text(
            if (exempt) "Exención activa" else "Optimización activa",
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (!exempt) {
            PrimaryAction(onClick = {
                try {
                    request.launch(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.fromParts("package", context.packageName, null)))
                } catch (_: ActivityNotFoundException) {
                    settingsFailed = !openBatterySettings(context)
                } catch (_: SecurityException) {
                    settingsFailed = !openBatterySettings(context)
                }
            }) { Text("Solicitar uso sin restricciones") }
        }
        TextButton(onClick = { settingsFailed = !openBatterySettings(context) }) {
            Text("Abrir ajustes de batería")
        }
        Hint("En algunos móviles también puedes elegir «Sin restricciones» en Ajustes → Aplicaciones → Vaylo → Batería.")
        if (settingsFailed) Hint("Abre los ajustes de batería de Android para revisar Vaylo.")
    }
}

private fun appDetails(context: Context) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    Uri.fromParts("package", context.packageName, null))

private fun openBatterySettings(context: Context) = openSettings(context,
    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), appDetails(context))

private fun openSettings(context: Context, vararg intents: Intent): Boolean = intents.any { intent ->
    try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
