package com.vaylo.app.ui

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import org.json.JSONArray
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal fun clock(time: Long): String =
    DateTimeFormatter.ofPattern("dd/MM · HH:mm").withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(time))

@Composable
internal fun ToolTabs(items: List<String>, selected: Int, select: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    LaunchedEffect(selected, scroll.maxValue) {
        if (scroll.maxValue != Int.MAX_VALUE && items.size > 1) {
            scroll.animateScrollTo(scroll.maxValue * selected / items.lastIndex)
        }
    }
    Row(Modifier.fillMaxWidth().clip(CircleShape).background(colors.surfaceContainerHighest)
        .horizontalScroll(scroll).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.SpaceEvenly) {
        items.forEachIndexed { index, name ->
            val active = selected == index
            val fill by animateColorAsState(if (active) colors.surfaceContainer else
                androidx.compose.ui.graphics.Color.Transparent, label = "Herramienta")
            Box(Modifier.clip(CircleShape).background(fill).testTag("tool-$name")
                .selectable(active, role = Role.Tab) { select(index) }
                .heightIn(min = 40.dp).padding(horizontal = 15.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center) {
                Text(name, style = MaterialTheme.typography.labelLarge,
                    color = if (active) colors.primary else colors.onSurfaceVariant)
            }
        }
    }
}

internal class RideLog(context: Context) {
    private val prefs = context.getSharedPreferences("ride_tools", Context.MODE_PRIVATE)
    private val records = mutableStateMapOf<String, List<String>>()

    operator fun get(key: String): List<String> = records[key] ?: runCatching {
        val array = JSONArray(prefs.getString(key, "[]"))
        List(array.length()) { array.getString(it) }
    }.getOrDefault(emptyList())

    fun add(key: String, value: String) = set(key, (listOf(value) + get(key)).take(80))

    fun set(key: String, entries: List<String>) {
        prefs.edit().putString(key, JSONArray(entries).toString()).apply()
        records[key] = entries
    }
}

@Composable
internal fun rememberRideLog(): RideLog {
    val context = LocalContext.current.applicationContext
    return remember(context) { RideLog(context) }
}
