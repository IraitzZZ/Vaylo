package com.vaylo.app.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal enum class Widget(val title: String) {
    Gauge("Velocímetro deportivo"), Speed("Velocidad"), Average("Velocidad media"),
    Distance("Distancia"), Duration("Duración"), Clock("Hora"), Altitude("Altitud"),
    Accuracy("Precisión GPS"), Heading("Rumbo"), Remaining("Distancia restante"),
    Arrival("Hora de llegada"), Next("Próximo giro"), Warning("Avisos"), Destination("Destino")
}

internal data class Dashboard(val id: String, val name: String, val widgets: List<Widget>)

internal class DashboardSettings(context: Context) {
    private val prefs = context.getSharedPreferences("dashboards", Context.MODE_PRIVATE)
    var appearance by mutableStateOf(prefs.getString("appearance", "Sistema") ?: "Sistema")
        private set
    var engine by mutableStateOf(prefs.getString("engine", "Vaylo") ?: "Vaylo")
        private set
    var panels by mutableStateOf(read())
        private set

    private fun read(): List<Dashboard> = runCatching {
        val array = JSONArray(prefs.getString("panels", "[]"))
        List(array.length()) { index ->
            val item = array.getJSONObject(index)
            val widgets = item.getJSONArray("widgets")
            Dashboard(item.getString("id"), item.getString("name"), List(widgets.length()) {
                Widget.valueOf(widgets.getString(it))
            })
        }
    }.getOrDefault(emptyList())

    fun appearance(value: String) {
        appearance = value
        prefs.edit().putString("appearance", value).apply()
    }

    fun engine(value: String) {
        engine = value
        prefs.edit().putString("engine", value).apply()
    }

    fun save(panel: Dashboard) {
        val next = panels.toMutableList()
        val index = next.indexOfFirst { it.id == panel.id }
        if (index >= 0) next[index] = panel else next.add(panel)
        persist(next)
    }

    fun remove(panel: Dashboard) = persist(panels.filterNot { it.id == panel.id })

    private fun persist(value: List<Dashboard>) {
        panels = value
        val data = JSONArray(value.map { panel ->
            JSONObject().put("id", panel.id).put("name", panel.name)
                .put("widgets", JSONArray(panel.widgets.map { it.name }))
        })
        prefs.edit().putString("panels", data.toString()).apply()
    }
}

@Composable
internal fun SettingsScreen(nav: Navigator, openSetup: () -> Unit) {
    val settings = nav.settings
    var editor by rememberSaveable { mutableStateOf<String?>(null) }
    var setup by rememberSaveable { mutableStateOf(false) }
    Panel("Apariencia") {
        VehicleOptions(listOf("Sistema", "Claro", "Oscuro"), settings.appearance, settings::appearance)
    }
    Panel("Navegación") {
        VehicleOptions(listOf("Vaylo", "OsmAnd"), settings.engine, settings::engine)
        Hint(if (settings.engine == "OsmAnd")
            "El botón de navegación abre OsmAnd. Descarga allí los mapas de la zona para calcular sin conexión."
        else "Vaylo calcula rutas en línea con OSRM. La aplicación del coche usa esta ruta.")
        SecondaryAction({ setup = true }) { Text("Vehículo, voz y aviso de velocidad") }
    }
    Panel("Mis cuadros") {
        Hint("Crea cuadros con hasta seis indicadores. En Modo conducción, desliza en horizontal para cambiar de vista.")
        settings.panels.forEach { panel ->
            SecondaryAction({ editor = panel.id }) {
                Text(panel.name + " · " + panel.widgets.size + " indicadores")
            }
        }
        PrimaryAction({ editor = "" }, enabled = settings.panels.size < 8) { Text("Crear cuadro") }
    }
    Panel("Android Auto") {
        Hint("Conecta el teléfono a un coche compatible. En la pantalla del coche, Vaylo muestra la ruta preparada en el teléfono y las indicaciones.")
        Hint("Esta compilación de prueba se puede usar con Desktop Head Unit. Los cuadros personalizados se configuran y visualizan en el teléfono.")
    }
    Panel("Permisos") {
        SecondaryAction(openSetup) { Text("Permisos y batería") }
    }
    editor?.let { id ->
        key(id) {
            DashboardEditor(settings.panels.firstOrNull { it.id == id },
                save = { settings.save(it); editor = null },
                remove = { settings.remove(it); editor = null },
                close = { editor = null })
        }
    }
    if (setup) DriveSettings(nav) { setup = false }
}

@Composable
private fun DashboardEditor(panel: Dashboard?, save: (Dashboard) -> Unit, remove: (Dashboard) -> Unit,
                            close: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(panel?.name ?: "") }
    var widgets by rememberSaveable { mutableStateOf(ArrayList(panel?.widgets?.map { it.name }
        ?: listOf(Widget.Gauge.name, Widget.Distance.name))) }
    var removing by rememberSaveable { mutableStateOf(false) }
    AlertDialog(onDismissRequest = close, title = { Text(if (panel == null) "Crear cuadro" else "Editar cuadro") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Field("Nombre", name, 26) { name = it }
                widgets.forEachIndexed { index, id ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(Widget.valueOf(id).title, Modifier.weight(1f))
                        TextButton(onClick = {
                            widgets = ArrayList(widgets).apply { add(index - 1, removeAt(index)) }
                        }, enabled = index > 0, contentPadding = PaddingValues(4.dp)) {
                            Icon(androidx.compose.ui.res.painterResource(com.vaylo.app.R.drawable.ic_up), "Subir")
                        }
                        TextButton(onClick = { widgets = ArrayList(widgets - id) },
                            contentPadding = PaddingValues(4.dp)) {
                            Icon(androidx.compose.ui.res.painterResource(com.vaylo.app.R.drawable.ic_close), "Quitar")
                        }
                    }
                }
                if (widgets.size < 6) {
                    HorizontalDivider()
                    Widget.entries.filterNot { it.name in widgets }.forEach { widget ->
                        TextButton({ widgets = ArrayList(widgets + widget.name) }) {
                            Text("+ " + widget.title)
                        }
                    }
                }
                if (panel != null) TextButton({ removing = true }) { Text("Eliminar cuadro") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                save(Dashboard(panel?.id ?: UUID.randomUUID().toString(), name.trim(),
                    widgets.map(Widget::valueOf)))
            }, enabled = name.isNotBlank() && widgets.isNotEmpty()) { Text("Guardar") }
        },
        dismissButton = { TextButton(close) { Text("Cancelar") } })
    if (removing && panel != null) AlertDialog(onDismissRequest = { removing = false },
        title = { Text("¿Eliminar " + panel.name + "?") },
        confirmButton = { TextButton({ remove(panel) }) { Text("Eliminar") } },
        dismissButton = { TextButton({ removing = false }) { Text("Cancelar") } })
}
