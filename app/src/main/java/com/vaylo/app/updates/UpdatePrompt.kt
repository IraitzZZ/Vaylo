package com.vaylo.app.updates

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

@Composable
internal fun UpdatePrompt(updates: UpdateController, busy: Boolean) {
    val context = LocalContext.current
    if (context.packageName != GITHUB_PACKAGE) return
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var deferredCode by rememberSaveable { mutableLongStateOf(0L) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(updates, lifecycle, busy) {
        if (!busy) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                updates.check()
                delay(60_000)
            }
        }
    }

    val ready = updates.ready
    if (!busy && ready != null && ready.release.code != deferredCode) {
        AlertDialog(
            onDismissRequest = { deferredCode = ready.release.code },
            title = { Text("Vaylo ${ready.release.version} listo para instalar") },
            text = { Text(error ?: "Vaylo ya descargó la actualización. Confirma la instalación cuando Android te lo pida.") },
            dismissButton = { TextButton({ deferredCode = ready.release.code }) { Text("Ahora no") } },
            confirmButton = {
                TextButton(onClick = {
                    try {
                        if (!ready.file.isFile) {
                            updates.retry()
                        } else if (!context.packageManager.canRequestPackageInstalls()) {
                            context.startActivity(Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.fromParts("package", context.packageName, null),
                            ))
                            error = "Permite que Vaylo instale actualizaciones, regresa y toca Instalar."
                        } else {
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", ready.file)
                            context.startActivity(Intent(Intent.ACTION_VIEW)
                                .setDataAndType(uri, "application/vnd.android.package-archive")
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                            error = null
                            deferredCode = ready.release.code
                        }
                    } catch (_: ActivityNotFoundException) {
                        error = "Android no pudo abrir el instalador. Puedes intentarlo de nuevo."
                    } catch (_: SecurityException) {
                        error = "Android bloqueó el instalador. Revisa el permiso de instalación de Vaylo."
                    }
                }) { Text("Instalar") }
            },
        )
    }
}
