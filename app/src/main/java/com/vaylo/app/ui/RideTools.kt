package com.vaylo.app.ui

import android.content.Context
import androidx.compose.foundation.horizontalScroll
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
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEachIndexed { index, name ->
            FilterChip(selected == index, onClick = { select(index) }, label = { Text(name) },
                modifier = Modifier.testTag("tool-$name"))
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
