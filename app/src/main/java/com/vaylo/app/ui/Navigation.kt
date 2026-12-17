package com.vaylo.app.ui

import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vaylo.app.R

@Composable
internal fun NavigationFrame(
    section: Section,
    tool: Int,
    detail: String?,
    select: (Section) -> Unit,
    selectTool: (Int) -> Unit,
    status: @Composable () -> Unit,
    mode: String,
    drive: () -> Unit,
    openProfile: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 860.dp
        val destinations: @Composable () -> Unit = {
            Column(
                Modifier.width(260.dp).fillMaxHeight().background(colors.surfaceContainerLow)
                    .verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(shape = MaterialTheme.shapes.large, color = Color(0xFF21171E),
                    contentColor = Color.White, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.background(Brush.horizontalGradient(listOf(
                        Color(0xFF3B1824), Color(0xFF20171D)))).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Wordmark()
                        PrimaryAction(drive) {
                            Icon(painterResource(vehicleIcon(mode)), null)
                            Spacer(Modifier.width(8.dp))
                            Text("Conducir · " + mode, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                val groups = listOf(
                    "Viaje" to listOf(Section.Home, Section.Map, Section.Routes),
                    "Grupo" to listOf(Section.Group, Section.Road, Section.Session),
                    "Tu espacio" to listOf(Section.Garage, Section.Settings),
                )
                groups.forEach { (title, items) ->
                    Text(title, Modifier.padding(start = 12.dp, top = 12.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                    items.forEach { item ->
                        NavigationDrawerItem(
                            modifier = Modifier.heightIn(min = 48.dp),
                            icon = { Icon(painterResource(item.icon), null, Modifier.size(21.dp)) },
                            label = { Text(item.label) },
                            selected = section == item,
                            shape = MaterialTheme.shapes.medium,
                            onClick = {
                                select(item)
                                scope.launch { drawer.close() }
                            },
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                NavigationDrawerItem(
                    icon = { Icon(painterResource(R.drawable.ic_profile), null) },
                    label = { Text("Mi perfil") }, selected = false,
                    onClick = {
                        openProfile()
                        scope.launch { drawer.close() }
                    },
                )
            }
        }
        val screen: @Composable () -> Unit = {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!wide) IconButton(onClick = { scope.launch { drawer.open() } }) {
                        Icon(painterResource(R.drawable.ic_menu), "Abrir menú")
                    }
                    BasicText(if (section == Section.Home) "Vaylo" else section.label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge.copy(color = colors.onSurface),
                        autoSize = TextAutoSize.StepBased(12.sp, 22.sp), maxLines = 1)
                    status()
                }
                HorizontalDivider(color = colors.outlineVariant)
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Column(Modifier.widthIn(max = if (section == Section.Map) 3000.dp else 760.dp).fillMaxSize()) {
                        if (section != Section.Home && section != Section.Map) {
                            PageHeading(section, tool, detail, true, selectTool)
                        }
                        content(Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
        }
        if (wide) {
            Row {
                destinations()
                VerticalDivider()
                Box(Modifier.weight(1f)) { screen() }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawer,
                gesturesEnabled = drawer.isOpen || section != Section.Map,
                drawerContent = { ModalDrawerSheet(Modifier.width(260.dp),
                    windowInsets = WindowInsets(0)) { destinations() } },
                content = screen,
            )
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
        modifier = Modifier.widthIn(max = 134.dp).heightIn(min = 48.dp)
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
