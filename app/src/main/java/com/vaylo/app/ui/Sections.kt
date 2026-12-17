package com.vaylo.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import com.vaylo.app.R
import kotlinx.coroutines.launch

internal enum class Section(
    val label: String, val icon: Int, val photo: Int,
    val headline: String, val description: String,
) {
    Home("Inicio", R.drawable.ic_home, R.drawable.carretera, "Todo a mano.",
        "Desde Inicio puedes preparar tu moto o coche y abrir el panel de conducción. Toca el menú de arriba a la izquierda para cambiar de sección."),
    Map("Navegador", R.drawable.ic_map, R.drawable.rutas, "Elige tu destino.",
        "Busca una dirección o mantén pulsado el mapa. Calcula la ruta con internet y activa el panel en parado. La guía GPS funciona con Vaylo en pantalla."),
    Group("Grupo", R.drawable.ic_group, R.drawable.grupo, "Rodad en grupo.",
        "Empareja el intercomunicador con tu móvil. Crea un grupo, comparte el QR y entra en el canal de voz para hablar durante la ruta."),
    Road("Carretera", R.drawable.ic_alerts, R.drawable.carretera, "Avisa a tiempo.",
        "En una parada segura, elige el peligro e indica el tramo. El grupo verá el aviso durante 30 minutos. También puedes pedir una parada o repostaje."),
    Routes("Rutas", R.drawable.ic_routes, R.drawable.rutas, "Acordad las paradas.",
        "Guarda un itinerario para consultarlo sin conexión. Compártelo con el grupo y marca cada parada al llegar."),
    Garage("Garaje", R.drawable.ic_motorcycle, R.drawable.garaje, "Cuida tu vehículo.",
        "Añade tu vehículo y actualiza el kilometraje. Registra el mantenimiento y consulta aquí cuándo toca la próxima revisión."),
    Settings("Ajustes", R.drawable.ic_settings, R.drawable.seguridad, "", ""),
    Session("Sesión", R.drawable.ic_session, R.drawable.seguridad, "Tú decides qué compartir.",
        "Revisa los enlaces y el micrófono, pide ayuda al grupo o confirma que has llegado. Puedes cerrar la sesión y repetir esta guía aquí."),
}

internal val Section.tools get() = when (this) {
    Section.Home -> listOf("Inicio")
    Section.Map -> listOf("Navegador")
    Section.Group -> listOf("Canal de voz", "Chat del grupo", "Compañeros", "Bandeja de salida", "Mapa de enlaces")
    Section.Road -> listOf("Avisos", "Sensores y cobertura")
    Section.Routes -> listOf("Itinerarios", "Planificar", "Diario")
    Section.Garage -> listOf("Mantenimiento", "Consumo", "Equipo y perfil", "Diagnóstico")
    Section.Settings -> listOf("Ajustes")
    Section.Session -> listOf("Privacidad y ayuda")
}

@Composable
internal fun RideCover(
    section: Section,
    title: String,
    description: String? = null,
    height: Dp = 176.dp,
) {
    Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(Color(0xFF171419))) {
        Image(
            painterResource(section.photo), null, Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
        Column(
            Modifier.fillMaxWidth().heightIn(min = height)
                .background(Brush.verticalGradient(
                    0f to Color(0x11110D12),
                    .45f to Color(0x55110D12),
                    1f to Color(0xFA110D12),
                ))
                .padding(20.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Box(Modifier.size(24.dp, 3.dp).background(Color(0xFFFF657A), CircleShape))
            Spacer(Modifier.height(9.dp))
            Text(title, Modifier.semantics { heading() }, color = Color.White,
                style = MaterialTheme.typography.headlineMedium)
            if (description != null) {
                Spacer(Modifier.height(4.dp))
                Text(description, color = Color(0xFFF7EEF2), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
internal fun Tour(setupOnly: Boolean, finish: () -> Unit) {
    val pages = if (setupOnly) emptyList() else Section.entries.filterNot { it == Section.Settings }
    val pageCount = pages.size + 2
    val pager = rememberPagerState { pageCount }
    val scope = rememberCoroutineScope()
    val index = pager.currentPage
    fun move(delta: Int) {
        scope.launch { pager.animateScrollToPage((index + delta).coerceIn(0, pageCount - 1)) }
    }
    BackHandler { if (index == 0) finish() else move(-1) }
    Column(Modifier.widthIn(max = 600.dp).fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Wordmark()
            Spacer(Modifier.weight(1f))
            TextButton(onClick = finish) { Text("Saltar") }
        }
        HorizontalPager(pager, Modifier.weight(1f), pageSpacing = 16.dp) { i ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp,
                    if (i < pages.size) Alignment.CenterVertically else Alignment.Top),
            ) {
                val section = pages.getOrNull(i)
                when {
                    section != null -> {
                        Box(Modifier.graphicsLayer {
                            val distance = abs(pager.currentPage - i + pager.currentPageOffsetFraction)
                                .coerceIn(0f, 1f)
                            scaleX = 1f - .09f * distance
                            scaleY = scaleX
                            alpha = 1f - .55f * distance
                        }) { RideCover(section, section.headline, height = 220.dp) }
                        Text(section.description, style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    i == pages.size -> PermissionSetup()
                    else -> BatterySetup()
                }
            }
        }
        Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0 until pageCount).forEach { page ->
                val width by animateDpAsState(if (page == index) 26.dp else 7.dp, label = "Progreso")
                Box(Modifier.size(width, 7.dp).background(
                    if (page == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    CircleShape,
                ))
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${index + 1} de $pageCount", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.weight(1f))
            if (index > 0) TextButton(onClick = { move(-1) }) { Text("Atrás") }
            if (index == pageCount - 1) PrimaryAction(modifier = Modifier.weight(1f), onClick = finish) {
                Text(if (setupOnly) "Listo" else "Empezar")
            }
            else PrimaryAction(modifier = Modifier.weight(1f), onClick = { move(1) }) { Text("Siguiente") }
        }
    }
}

@Composable
internal fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
internal fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
