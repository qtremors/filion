package dev.qtremors.filion.canvas.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.settings.CanvasHapticsLevel
import dev.qtremors.filion.theme.FilionMotion
import dev.qtremors.filion.ui.ExpressiveSwitch
import dev.qtremors.filion.ui.rememberFilionHaptics

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CanvasSettingsPanel(
    hapticsLevel: CanvasHapticsLevel,
    onHapticsLevelChange: (CanvasHapticsLevel) -> Unit,
    pinTopToolbar: Boolean,
    onPinTopToolbarChange: (Boolean) -> Unit,
    progressiveBlur: Boolean,
    onProgressiveBlurChange: (Boolean) -> Unit,
    stylusOnlyMode: Boolean,
    onStylusOnlyModeChange: (Boolean) -> Unit,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val haptics = rememberFilionHaptics()
    val slideSpring = FilionMotion.rememberSpring<IntOffset>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = slideSpring) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = slideSpring) + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.canvas_options),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.canvas_haptics),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        val levels = listOf(
                            CanvasHapticsLevel.OFF to stringResource(R.string.canvas_haptics_off),
                            CanvasHapticsLevel.MINIMAL to stringResource(R.string.canvas_haptics_minimal),
                            CanvasHapticsLevel.FULL to stringResource(R.string.canvas_haptics_full)
                        )
                        levels.forEachIndexed { index, (level, label) ->
                            ToggleButton(
                                checked = hapticsLevel == level,
                                onCheckedChange = {
                                    onHapticsLevelChange(level)
                                    if (level != CanvasHapticsLevel.OFF) haptics.tap()
                                },
                                modifier = Modifier.weight(1f),
                                shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    levels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                            ) {
                                Text(label, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                CanvasOptionToggleRow(
                    title = stringResource(R.string.canvas_pin_top_bar),
                    checked = pinTopToolbar,
                    onCheckedChange = {
                        haptics.tap()
                        onPinTopToolbarChange(it)
                    }
                )

                CanvasOptionToggleRow(
                    title = stringResource(R.string.canvas_edge_blur),
                    checked = progressiveBlur,
                    onCheckedChange = {
                        haptics.tap()
                        onProgressiveBlurChange(it)
                    }
                )

                CanvasOptionToggleRow(
                    title = stringResource(R.string.canvas_stylus_only),
                    checked = stylusOnlyMode,
                    onCheckedChange = {
                        haptics.tap()
                        onStylusOnlyModeChange(it)
                    }
                )
            }
        }
    }
}

@Composable
private fun CanvasOptionToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        ExpressiveSwitch(
            checked = checked,
            onCheckedChange = null
        )
    }
}
