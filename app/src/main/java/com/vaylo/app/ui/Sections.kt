package com.vaylo.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.abs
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
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.vaylo), null, Modifier.size(30.dp))
        Spacer(Modifier.width(8.dp))
        Text("Vaylo", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.weight(1f))
        action()
    }
}

@Composable
internal fun Cover(section: Section, large: Boolean = false, detail: String = "") {
    Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge)) {
        Image(painterResource(section.photo), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Column(
            Modifier.fillMaxWidth().heightIn(min = if (large) 300.dp else 156.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE5091424))))
                .padding(22.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            if (large) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = .92f)) {
                    Row(Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(painterResource(section.icon), null, Modifier.size(20.dp), Color(0xFF005DCB))
                        Text(section.label, color = Color(0xFF101825), style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Text(section.label, Modifier.semantics { heading() }, color = Color.White,
                    style = MaterialTheme.typography.headlineLarge)
                Text(detail, color = Color(0xFFEAF2FF), maxLines = 2,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            }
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
                Box(Modifier.graphicsLayer {
                    val distance = abs(pager.currentPage - i + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                    scaleX = 1f - .09f * distance
                    scaleY = scaleX
                    alpha = 1f - .55f * distance
                }) { Cover(section, large = true) }
                Text(section.headline, style = MaterialTheme.typography.headlineLarge, letterSpacing = (-1).sp)
                Text(section.description, style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pages.indices.forEach { page ->
                val width by animateDpAsState(if (page == index) 26.dp else 7.dp, label = "Progreso")
                Box(Modifier.size(width, 7.dp).background(
                    if (page == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    CircleShape,
                ))
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${index + 1} de ${pages.size}", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.weight(1f))
            if (index > 0) TextButton(onClick = { move(-1) }) { Text("Atrás") }
            if (index == pages.lastIndex) PrimaryAction(modifier = Modifier.weight(1f), onClick = finish) { Text("Empezar") }
            else PrimaryAction(modifier = Modifier.weight(1f), onClick = { move(1) }) { Text("Siguiente") }
        }
    }
}

@Composable
internal fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f))) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
internal fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
