package com.vaylo.app.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vaylo.app.R

internal enum class PrototypeSection(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    @param:StringRes val focusTitle: Int,
    @param:StringRes val focusDescription: Int,
    val features: List<PrototypeFeature>,
) {
    Group(
        R.string.nav_group, R.drawable.ic_group, R.string.group_title, R.string.group_description,
        R.string.group_focus_title, R.string.group_focus_description,
        listOf(
            PrototypeFeature(R.string.group_members_title, R.string.group_members_description),
            PrototypeFeature(R.string.group_help_title, R.string.group_help_description),
        ),
    ),
    Routes(
        R.string.nav_routes, R.drawable.ic_routes, R.string.routes_title, R.string.routes_description,
        R.string.routes_focus_title, R.string.routes_focus_description,
        listOf(
            PrototypeFeature(R.string.routes_saved_title, R.string.routes_saved_description),
            PrototypeFeature(R.string.routes_location_title, R.string.routes_location_description),
        ),
    ),
    Alerts(
        R.string.nav_alerts, R.drawable.ic_alerts, R.string.alerts_title, R.string.alerts_description,
        R.string.alerts_focus_title, R.string.alerts_focus_description,
        listOf(
            PrototypeFeature(R.string.alerts_nearby_title, R.string.alerts_nearby_description),
            PrototypeFeature(R.string.alerts_report_title, R.string.alerts_report_description),
        ),
    ),
    Motorcycle(
        R.string.nav_motorcycle, R.drawable.ic_motorcycle,
        R.string.motorcycle_title, R.string.motorcycle_description,
        R.string.motorcycle_focus_title, R.string.motorcycle_focus_description,
        listOf(
            PrototypeFeature(R.string.motorcycle_reminders_title, R.string.motorcycle_reminders_description),
            PrototypeFeature(R.string.motorcycle_history_title, R.string.motorcycle_history_description),
        ),
    ),
}

internal data class PrototypeFeature(
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
)

@Composable
internal fun SectionScreen(section: PrototypeSection, groupContent: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(
                    if (section == PrototypeSection.Group) R.string.nearby_prototype_status
                    else R.string.prototype_status,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(section.title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(section.description),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (section == PrototypeSection.Group) groupContent()
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(section.focusTitle),
                    modifier = Modifier.semantics { heading() },
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(section.focusDescription),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Column {
            section.features.forEach { feature ->
                HorizontalDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(feature.title),
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(feature.description),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
