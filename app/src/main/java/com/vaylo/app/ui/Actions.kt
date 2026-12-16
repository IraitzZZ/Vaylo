package com.vaylo.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .965f else 1f,
        spring(dampingRatio = .72f, stiffness = 750f), label = "Pulsación")
    val palette = MaterialTheme.colorScheme
    Button(
        onClick = onClick, enabled = enabled, interactionSource = interaction,
        shape = MaterialTheme.shapes.medium,
        colors = if (primary) ButtonDefaults.buttonColors() else ButtonDefaults.buttonColors(
            containerColor = palette.primaryContainer, contentColor = palette.primary,
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp).graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
        content = content,
    )
}
