package com.vaylo.app.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.vaylo.app.ui.theme.VayloRed

@Composable
internal fun PrimaryAction(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = Action(onClick, modifier, enabled, true, content)

@Composable
internal fun SecondaryAction(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = Action(onClick, modifier, enabled, false, content)

@Composable
private fun Action(
    onClick: () -> Unit, modifier: Modifier, enabled: Boolean, primary: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = if (primary) ButtonDefaults.buttonColors(
            containerColor = VayloRed, contentColor = Color.White,
        ) else ButtonDefaults.buttonColors(
            containerColor = colors.secondaryContainer, contentColor = colors.onSecondaryContainer,
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        content = content,
    )
}
