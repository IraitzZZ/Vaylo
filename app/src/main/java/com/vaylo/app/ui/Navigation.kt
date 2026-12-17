package com.vaylo.app.ui

import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vaylo.app.R

@Composable
internal fun NavigationFrame(
    section: Section,
    tool: Int,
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
                Wordmark(Modifier.padding(12.dp))
                PrimaryAction(drive) {
                    Icon(painterResource(vehicleIcon(mode)), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Conducir · " + mode, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val groups = listOf(
                    "Viaje" to listOf(Section.Home, Section.Map, Section.Routes),
                    "En ruta" to listOf(Section.Group, Section.Road, Section.Session),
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
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText(if (section == Section.Home) "Vaylo" else section.label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge.copy(color = colors.onSurface),
                        autoSize = TextAutoSize.StepBased(12.sp, 22.sp), maxLines = 1)
                    status()
                }
                HorizontalDivider(color = colors.outlineVariant)
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Column(Modifier.widthIn(max = if (section == Section.Map) 3000.dp else 760.dp).fillMaxSize()) {
                        if (section.tools.size > 1) SectionTools(section, tool, selectTool)
                        content(Modifier.weight(1f).fillMaxWidth())
                    }
                }
                if (!wide) MainNavigation(section, select) { scope.launch { drawer.open() } }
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
private fun MainNavigation(section: Section, select: (Section) -> Unit, openMenu: () -> Unit) {
    val destinations = listOf(Section.Home, Section.Map, Section.Group, Section.Routes)
    HorizontalDivider()
    NavigationBar(windowInsets = WindowInsets(0)) {
        destinations.forEach { destination ->
            val label = if (destination == Section.Group) "Voz" else destination.label
            NavigationBarItem(
                selected = section == destination,
                onClick = { select(destination) },
                icon = { Icon(painterResource(destination.icon), null, Modifier.size(20.dp)) },
                label = { Text(label, maxLines = 1) },
                alwaysShowLabel = true,
            )
        }
        NavigationBarItem(
            selected = section !in destinations,
            onClick = openMenu,
            icon = { Icon(painterResource(R.drawable.ic_menu), null, Modifier.size(20.dp)) },
            label = { Text("Más") },
            alwaysShowLabel = true,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectionTools(section: Section, tool: Int, select: (Int) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        section.tools.forEachIndexed { index, name ->
            FilterChip(
                selected = tool == index,
                onClick = { select(index) },
                label = { Text(name) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
internal fun ConnectionBadge(status: String, connected: Boolean, inVoice: Boolean, muted: Boolean, open: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = when {
        !inVoice -> status
        muted -> "Micro silenciado"
        else -> "Voz conectada"
    }
    val action = if (inVoice) "Abrir canal de voz" else "Abrir ajustes de sesión"
    Surface(
        onClick = open,
        shape = MaterialTheme.shapes.medium,
        color = if (inVoice || connected) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (inVoice || connected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        modifier = Modifier.widthIn(max = 134.dp).heightIn(min = 48.dp)
            .semantics { contentDescription = "$label. $action" },
    ) {
        Row(
            Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(7.dp).background(
                if (inVoice || connected) colors.primary else colors.outline, CircleShape,
            ))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
