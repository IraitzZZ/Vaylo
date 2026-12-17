package com.vaylo.app.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.vaylo.app.MotorcycleRide
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date

internal fun MotorcycleRide.distanceLabel(): String? =
    (distanceMeters?.toDouble() ?: distanceKm?.times(1_000.0))?.let(::meters)

@Composable
internal fun RideSummary(ride: MotorcycleRide, saved: Boolean = true, close: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stats = remember(ride) { ride.summaryStats() }
    var sharing by remember { mutableStateOf(false) }
    var shareError by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (saved) "Salida guardada" else "Resumen de salida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(ride.vehicleName ?: ride.type, style = MaterialTheme.typography.titleMedium)
                stats.forEach { (label, value) -> Text("$label · $value") }
                if (shareError) Text("No se pudo preparar la imagen para compartir.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(enabled = !sharing, onClick = {
                sharing = true
                shareError = false
                scope.launch {
                    try {
                        val image = withContext(Dispatchers.IO) { summaryImage(context, ride, stats) }
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", image)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = ClipData.newRawUri("Resumen de salida", uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Compartir salida"))
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        shareError = true
                    } finally {
                        sharing = false
                    }
                }
            }) { Text("Compartir imagen") }
        },
        dismissButton = { TextButton(close) { Text("Cerrar") } },
    )
}

private fun MotorcycleRide.summaryStats(): List<Pair<String, String>> = buildList {
    distanceLabel()?.let { add("Distancia" to it) }
    durationSeconds?.let { add("Duración" to durationLabel(it)) }
    val seconds = durationSeconds ?: 0
    val distance = distanceMeters?.toDouble() ?: distanceKm?.times(1_000.0)
    if (seconds > 0 && distance != null && distance > 0.0) {
        add("Velocidad media" to "%.1f km/h".format(distance * 3.6 / seconds))
    }
}

private fun summaryImage(context: Context, ride: MotorcycleRide, stats: List<Pair<String, String>>): File {
    val bitmap = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
    try {
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fun text(value: String, y: Float, size: Float, color: Int, bold: Boolean = false) {
            paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            paint.textSize = size
            paint.color = color
            canvas.drawText(value, 96f, y, paint)
        }
        canvas.drawColor(Color.rgb(17, 16, 19))
        val white = Color.rgb(249, 246, 247)
        val faded = Color.rgb(189, 182, 191)
        val accent = Color.rgb(255, 117, 135)
        text("Vaylo", 158f, 64f, accent, bold = true)
        text("Salida en ${ride.type.lowercase()}", 270f, 78f, white, bold = true)
        val date = DateFormat.getDateInstance(DateFormat.LONG).format(Date(ride.recordedAt))
        text(date, 340f, 40f, faded)
        stats.forEachIndexed { index, (label, value) ->
            val y = 475f + index * 190
            text(label, y, 42f, faded)
            text(value, y + 78, 70f, white, bold = true)
        }
        val directory = File(context.cacheDir, "ride-summaries").apply { mkdirs() }
        val image = File.createTempFile("salida-", ".png", directory)
        image.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        return image
    } finally {
        bitmap.recycle()
    }
}
