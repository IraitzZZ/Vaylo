package com.vaylo.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vaylo.app.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NavigationFrame(
    section: Section,
    tool: Int,
    detail: String?,
    select: (Section) -> Unit,
    selectTool: (Int) -> Unit,
    status: @Composable () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val keyboard = WindowInsets.isImeVisible
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val rail = maxWidth >= 700.dp || (maxWidth >= 560.dp && maxWidth > maxHeight)
        val sidebar = maxWidth >= 920.dp
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().background(colors.surfaceContainer)
                    .heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Wordmark(Modifier.weight(1f))
                status()
            }
            HorizontalDivider(color = colors.outlineVariant)
            Row(Modifier.weight(1f).fillMaxWidth()) {
                if (rail) {
                    Column(
                        Modifier.width(84.dp).fillMaxHeight().background(colors.surfaceContainerLow)
                            .verticalScroll(rememberScrollState()).selectableGroup().padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Section.entries.forEach { destination ->
                            Destination(destination, destination == section, Modifier.fillMaxWidth()) {
                                select(destination)
                            }
                        }
                    }
                    VerticalDivider(color = colors.outlineVariant)
                }
                if (sidebar) {
                    Column(
                        Modifier.width(216.dp).fillMaxHeight().background(colors.surfaceContainerLow)
                            .verticalScroll(rememberScrollState()).padding(12.dp).selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            if (section == Section.Group) "Canales" else "Herramientas",
                            Modifier.padding(horizontal = 10.dp, vertical = 8.dp).semantics { heading() },
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurfaceVariant,
                        )
                        section.tools.forEachIndexed { index, name ->
                            ToolRow(name, index == tool,
                                Modifier.selectable(index == tool, role = Role.Tab) { selectTool(index) })
                        }
                    }
                    VerticalDivider(color = colors.outlineVariant)
                }
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    Column(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                        PageHeading(section, tool, detail, !sidebar, selectTool)
                        content(Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
            if (!rail && !keyboard) {
                HorizontalDivider(color = colors.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().background(colors.surfaceContainer)
                        .padding(horizontal = 6.dp, vertical = 5.dp).selectableGroup(),
                ) {
                    Section.entries.forEach { destination ->
                        Destination(destination, destination == section, Modifier.weight(1f)) {
                            select(destination)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Wordmark(modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.vaylo), null, Modifier.size(32.dp))
        Text("Vaylo", style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun Destination(item: Section, active: Boolean, modifier: Modifier, navigate: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val tint = if (active) colors.primary else colors.onSurfaceVariant
    Column(
        modifier.clip(MaterialTheme.shapes.medium).selectable(active, role = Role.Tab, onClick = navigate)
            .heightIn(min = 53.dp).padding(vertical = 3.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(42.dp, 28.dp).background(
                if (active) colors.primaryContainer else Color.Transparent, CircleShape,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(item.icon), null, Modifier.size(19.dp), tint)
        }
        BasicText(
            item.label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = tint, textAlign = TextAlign.Center, lineHeight = 17.sp, letterSpacing = 0.sp,
            ),
            autoSize = TextAutoSize.StepBased(9.sp, 12.sp),
            maxLines = 1,
        )
    }
}

@Composable
private fun PageHeading(
    section: Section, tool: Int, detail: String?, showMenu: Boolean, selectTool: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(section.tools[tool], Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        if (showMenu && section.tools.size > 1) {
            key(section) { ToolMenu(section, tool, selectTool) }
        }
    }
}

@Composable
private fun ToolMenu(section: Section, tool: Int, select: (Int) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val label = if (section == Section.Group) "Canales" else "Herramientas"
    val colors = MaterialTheme.colorScheme
    Box {
        Surface(
            onClick = { expanded = true },
            modifier = Modifier.heightIn(min = 48.dp),
            shape = MaterialTheme.shapes.medium,
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurface,
        ) {
            Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium)
                Icon(painterResource(R.drawable.ic_chevron_down), null, Modifier.size(14.dp))
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.large,
            containerColor = colors.surfaceContainer,
        ) {
            Text(label, Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            section.tools.forEachIndexed { index, name ->
                DropdownMenuItem(
                    text = { ToolRow(name, tool == index) },
                    onClick = {
                        expanded = false
                        select(index)
                    },
                    modifier = Modifier.semantics { selected = tool == index },
                    contentPadding = PaddingValues(horizontal = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun ToolRow(name: String, active: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
            .background(if (active) colors.primaryContainer else Color.Transparent)
            .then(modifier).heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant
        Icon(painterResource(R.drawable.ic_channels), null, Modifier.size(18.dp), tint)
        Text(name, style = MaterialTheme.typography.labelLarge, color = tint)
    }
}

@Composable
internal fun ConnectionBadge(status: String, connected: Boolean, mic: Boolean, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = if (mic) "Micrófono activo" else status
    Surface(
        onClick = open,
        shape = MaterialTheme.shapes.medium,
        color = if (mic || connected) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (mic || connected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        modifier = Modifier.widthIn(max = 200.dp).heightIn(min = 48.dp)
            .semantics { contentDescription = "$label. Abrir ajustes de sesión" },
    ) {
        Row(
            Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(7.dp).background(
                if (mic || connected) colors.primary else colors.outline, CircleShape,
            ))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
