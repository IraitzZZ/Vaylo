package com.vaylo.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.sp
import com.vaylo.app.R
import kotlinx.coroutines.launch

internal enum class Section(
    val label: String, val icon: Int, val photo: Int,
    val headline: String, val description: String,
) {
    Group("Grupo", R.drawable.ic_group, R.drawable.grupo, "Rodad en grupo.",
        "Crea un grupo y enseña el QR o únete con un código. Con los móviles cerca podéis enviar mensajes y activar la voz sin datos móviles."),
    Road("Carretera", R.drawable.ic_alerts, R.drawable.carretera, "Avisa a tiempo.",
        "En una parada segura, elige el peligro e indica el tramo. El grupo verá el aviso durante 30 minutos. También puedes pedir una parada o repostaje."),
    Routes("Rutas", R.drawable.ic_routes, R.drawable.rutas, "Acordad las paradas.",
        "Guarda un itinerario para consultarlo sin conexión. Compártelo con el grupo y marca cada parada al llegar."),
    Garage("Garaje", R.drawable.ic_motorcycle, R.drawable.garaje, "Cuida tu moto.",
        "Añade tu vehículo y actualiza el kilometraje. Registra el mantenimiento y consulta aquí cuándo toca la próxima revisión."),
    Session("Sesión", R.drawable.ic_session, R.drawable.seguridad, "Tú decides qué compartir.",
        "Revisa los enlaces y el micrófono, pide ayuda al grupo o confirma que has llegado. Puedes cerrar la sesión y repetir esta guía aquí."),
}

internal val Section.tools get() = when (this) {
    Section.Group -> listOf("Conexión", "Compañeros", "Bandeja de salida", "Mapa de enlaces")
    Section.Road -> listOf("Avisos", "Sensores y cobertura")
    Section.Routes -> listOf("Itinerarios", "Planificar", "Diario")
    Section.Garage -> listOf("Mantenimiento", "Consumo", "Equipo y perfil", "Diagnóstico")
    Section.Session -> listOf("Privacidad y ayuda")
}

@Composable
internal fun Brand(action: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.vaylo), null, Modifier.size(30.dp))
        Spacer(Modifier.width(8.dp))
        Text("Vaylo", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.weight(1f))
        action()
    }
}

@Composable
internal fun Cover(section: Section, large: Boolean = false) {
    Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)) {
        Image(painterResource(section.photo), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Column(
            Modifier.fillMaxWidth().heightIn(min = if (large) 268.dp else 134.dp)
                .background(Brush.verticalGradient(listOf(Color(0x100D080B), Color(0xEE0D080B))))
                .padding(18.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(painterResource(section.icon), null, Modifier.padding(7.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.height(6.dp))
            Text(section.label, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
            if (!large) {
                val caption = when (section) {
                    Section.Group -> "Conecta a tus compañeros"
                    Section.Road -> "Comparte lo que pasa en el trayecto"
                    Section.Routes -> "Prepara la próxima salida"
                    Section.Garage -> "Cuida tu vehículo entre salidas"
                    Section.Session -> "Gestiona tu conexión y tus datos"
                }
                Text(caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val accent = MaterialTheme.colorScheme.primary
        Canvas(Modifier.matchParentSize()) {
            val road = Path().apply {
                moveTo(size.width * .76f, size.height * 1.12f)
                cubicTo(size.width * .60f, size.height * .68f, size.width * 1.04f,
                    size.height * .54f, size.width * .91f, -size.height * .14f)
            }
            drawPath(road, Color(0x660D080B), style = Stroke(width = 20.dp.toPx()))
            drawPath(road, accent.copy(alpha = .8f), style = Stroke(width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))))
        }
    }
}

@Composable
internal fun Tour(finish: () -> Unit) {
    val pages = Section.entries
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val index = pager.currentPage
    fun move(delta: Int) {
        scope.launch { pager.animateScrollToPage((index + delta).coerceIn(pages.indices)) }
    }
    BackHandler { if (index == 0) finish() else move(-1) }
    Column(Modifier.widthIn(max = 600.dp).fillMaxSize().padding(horizontal = 20.dp)) {
        Brand { TextButton(onClick = finish) { Text("Saltar") } }
        HorizontalPager(pager, Modifier.weight(1f), pageSpacing = 16.dp) { i ->
            val section = pages[i]
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                Cover(section, large = true)
                Text(section.headline, style = MaterialTheme.typography.headlineLarge, letterSpacing = (-1).sp)
                Text(section.description, style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LinearProgressIndicator(progress = { (index + 1f) / pages.size }, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${index + 1} de ${pages.size}", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.weight(1f))
            if (index > 0) TextButton(onClick = { move(-1) }) { Text("Atrás") }
            if (index == pages.lastIndex) Button(onClick = finish) { Text("Empezar") }
            else Button(onClick = { move(1) }) { Text("Siguiente") }
        }
    }
}

@Composable
internal fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f))) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
internal fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
