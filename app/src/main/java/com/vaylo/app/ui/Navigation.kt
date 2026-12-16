package com.vaylo.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NavigationFrame(
    section: Section, select: (Section) -> Unit, content: @Composable (Modifier) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(
        listOf(colors.primaryContainer.copy(alpha = .62f), colors.background, colors.background)
    ))) {
        val rail = maxWidth >= 700.dp || (maxWidth > maxHeight && maxWidth >= 520.dp)
        val shape = RoundedCornerShape(34.dp)
        val dock = Modifier.clip(shape)
            .background(colors.surfaceContainer.copy(alpha = .96f))
            .border(1.dp, colors.outlineVariant, shape)
            .padding(5.dp).selectableGroup()
        val keyboard = WindowInsets.isImeVisible
        Box(Modifier.fillMaxSize().padding(
            start = if (rail) 106.dp else 0.dp,
            bottom = if (rail || keyboard) 0.dp else 86.dp,
        ),
            contentAlignment = Alignment.TopCenter) {
            content(Modifier.widthIn(max = 680.dp).fillMaxSize())
        }
        if (rail) {
            Column(Modifier.align(Alignment.CenterStart).padding(10.dp).width(88.dp)
                .then(dock).verticalScroll(rememberScrollState())) {
                Section.entries.forEach { item ->
                    Destination(item, item == section, Modifier.fillMaxWidth()) { select(item) }
                }
            }
        } else if (!keyboard) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(
                Brush.verticalGradient(listOf(Color.Transparent, colors.background.copy(alpha = .94f)))
            ).padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                BoxWithConstraints(Modifier.widthIn(max = 490.dp).fillMaxWidth().then(dock)) {
                    val cell = maxWidth / Section.entries.size
                    val offset by animateDpAsState(cell * section.ordinal,
                        spring(dampingRatio = .8f, stiffness = 520f), label = "Destino")
                    Box(Modifier.matchParentSize().offset(x = offset)) {
                        Box(Modifier.width(cell).fillMaxHeight().background(colors.primaryContainer, CircleShape))
                    }
                    Row {
                        Section.entries.forEach { item ->
                            Destination(item, item == section, Modifier.weight(1f)) { select(item) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Destination(item: Section, selected: Boolean, modifier: Modifier, navigate: () -> Unit) {
    val tint by animateColorAsState(if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant, label = "Color de pestaña")
    val scale by animateFloatAsState(if (selected) 1.12f else 1f,
        spring(dampingRatio = .55f), label = "Icono")
    Column(modifier.clip(CircleShape).selectable(selected, role = Role.Tab, onClick = navigate)
        .heightIn(min = 56.dp).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Icon(painterResource(item.icon), null, Modifier.size(23.dp).graphicsLayer {
            scaleX = scale
            scaleY = scale
        }, tint)
        androidx.compose.foundation.text.BasicText(
            item.label,
            style = MaterialTheme.typography.labelMedium.copy(color = tint, lineHeight = 15.sp,
                letterSpacing = (-.2).sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(8.sp, 11.sp),
            maxLines = 1,
        )
    }
}

@Composable
internal fun ConnectionBadge(status: String, connected: Boolean, mic: Boolean, open: () -> Unit) {
    val color by animateColorAsState(when {
        mic -> MaterialTheme.colorScheme.error
        connected -> Color(0xFF28B77D)
        else -> MaterialTheme.colorScheme.outline
    }, label = "Estado")
    Surface(onClick = open, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.heightIn(min = 40.dp)) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.size(8.dp).background(color, CircleShape))
            Text(if (mic) "Micrófono activo" else status, style = MaterialTheme.typography.labelLarge)
        }
    }
}
