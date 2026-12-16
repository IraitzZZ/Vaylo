package com.vaylo.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.vaylo.app.RideBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@Composable
internal fun TripJournal(book: RideBook, log: RideLog) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val trip = ChooseTrip(book)
    var note by rememberSaveable { mutableStateOf("") }
    val photos = trip?.let { log["photos:${it.id}"].map(Uri::parse) }.orEmpty()
    var status by remember { mutableStateOf("") }
    var exporting by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { picked ->
        if (trip != null && picked.isNotEmpty()) {
            val permitted = picked.distinct().take(10).filter { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }.isSuccess
            }
            if (permitted.isNotEmpty()) {
                log.set("photos:${trip.id}", permitted.map(Uri::toString))
                status = "${permitted.size} fotos vinculadas"
            } else status = "No se pudo conservar el acceso a las fotos."
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { target ->
        if (target == null || trip == null) return@rememberLauncherForActivityResult
        val selected = photos
        val body = "${trip.name}\n" + trip.stops.mapIndexed { i, stop ->
            (if (i < trip.visited) "✓ " else "• ") + stop
        }.joinToString("\n") + "\n\n" + log["journal:${trip.id}"].joinToString("\n")
        exporting = true
        scope.launch {
            status = withContext(Dispatchers.IO) {
                try {
                    ZipOutputStream(context.contentResolver.openOutputStream(target) ?: error("Sin archivo")).use { zip ->
                        zip.putNextEntry(ZipEntry("diario.txt"))
                        zip.write(body.encodeToByteArray())
                        zip.closeEntry()
                        selected.forEachIndexed { index, uri ->
                            val extension = android.webkit.MimeTypeMap.getSingleton()
                                .getExtensionFromMimeType(context.contentResolver.getType(uri)).orEmpty()
                                .filter { it.isLetterOrDigit() }.ifBlank { "img" }
                            zip.putNextEntry(ZipEntry("foto-${index + 1}.$extension"))
                            (context.contentResolver.openInputStream(uri) ?: error("Foto no disponible")).use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                    "Diario guardado"
                } catch (_: Exception) {
                    "Exportación incompleta. Vuelve a seleccionar las fotos e inténtalo de nuevo."
                }
            }
            exporting = false
        }
    }
    if (trip != null) Panel("Diario de viaje") {
        Field("Nota de la parada", note, 200) { note = it }
        SecondaryAction(enabled = note.isNotBlank(), onClick = {
            log.add("journal:${trip.id}", "${clock(System.currentTimeMillis())} · ${note.trim()}")
            note = ""
        }) { Text("Guardar nota") }
        log["journal:${trip.id}"].forEach { Text(it) }
        SecondaryAction(enabled = !exporting, onClick = { picker.launch(arrayOf("image/*")) }) {
            Text("Elegir fotos (${photos.size})")
        }
        PrimaryAction(enabled = !exporting, onClick = { export.launch("Vaylo-diario.zip") }) {
            Text(if (exporting) "Exportando…" else "Exportar diario y fotos")
        }
        if (status.isNotEmpty()) Hint(status)
    }
}
