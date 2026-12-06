package dev.qtremors.filion.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.qtremors.filion.R
import dev.qtremors.filion.theme.FilionMotion
import dev.qtremors.filion.theme.LocalReducedMotionEnabled
import dev.qtremors.filion.theme.accentSwatchColors
import dev.qtremors.filion.theme.titleMediumBold
import dev.qtremors.filion.ui.rememberFilionHaptics

@Composable
fun ThemeModeSelector(
    currentMode: ThemeMode,
    onModeSelected: (ThemeMode) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Text(
            text = stringResource(R.string.theme_mode),
            style = MaterialTheme.typography.titleMediumBold,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ThemeMode.entries.forEach { mode ->
                val (label, icon) = when (mode) {
                    ThemeMode.SYSTEM -> stringResource(R.string.theme_system) to Icons.Default.SettingsSuggest
                    ThemeMode.LIGHT -> stringResource(R.string.theme_light) to Icons.Default.LightMode
                    ThemeMode.DARK -> stringResource(R.string.theme_dark) to Icons.Default.DarkMode
                    ThemeMode.OLED -> stringResource(R.string.theme_oled) to Icons.Default.Contrast
                }

                ThemeModeCard(
                    mode = mode,
                    label = label,
                    icon = icon,
                    isSelected = currentMode == mode,
                    modifier = Modifier.weight(1f),
                    onClick = onModeSelected
                )
            }
        }
    }
}

@Composable
fun ThemeModeCard(
    mode: ThemeMode,
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: (ThemeMode) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotionEnabled.current
    val haptics = rememberFilionHaptics()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.94f else 1f,
        animationSpec = FilionMotion.pressSpring(),
        label = "cardScale"
    )

    val cornerRadius by animateDpAsState(
        targetValue = if (isSelected) 28.dp else 16.dp,
        animationSpec = FilionMotion.spatialSpring(),
        label = "themeCardCorner"
    )
    val colorSpec = FilionMotion.rememberTween<androidx.compose.ui.graphics.Color>(180)
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        animationSpec = colorSpec,
        label = "containerColor"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = colorSpec,
        label = "contentColor"
    )

    Column(
        modifier = modifier
            .selectable(
                selected = isSelected,
                onClick = {
                    haptics.tap()
                    onClick(mode)
                },
                role = Role.RadioButton,
                interactionSource = interactionSource,
                indication = null
            )
            .semantics { contentDescription = label }
            .padding(horizontal = 4.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            contentColor = contentColor,
            border = if (!isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AccentColorSelector(
    currentAccent: ThemeAccent,
    dynamicColorActive: Boolean,
    onAccentSelected: (ThemeAccent) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.accent_color),
                style = MaterialTheme.typography.titleMediumBold
            )
            if (dynamicColorActive) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = stringResource(R.string.accent_color_wallpaper_active),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ThemeAccent.entries.forEach { accent ->
                val label = when (accent) {
                    ThemeAccent.COBALT -> stringResource(R.string.accent_cobalt)
                    ThemeAccent.SLATE -> stringResource(R.string.accent_slate)
                    ThemeAccent.EMERALD -> stringResource(R.string.accent_emerald)
                    ThemeAccent.AMBER -> stringResource(R.string.accent_amber)
                    ThemeAccent.ROSE -> stringResource(R.string.accent_rose)
                    ThemeAccent.VIOLET -> stringResource(R.string.accent_violet)
                }
                AccentSwatchItem(
                    accent = accent,
                    label = label,
                    isSelected = !dynamicColorActive && currentAccent == accent,
                    dimmed = dynamicColorActive,
                    modifier = Modifier.weight(1f),
                    onClick = onAccentSelected
                )
            }
        }
    }
}

@Composable
private fun AccentSwatchItem(
    accent: ThemeAccent,
    label: String,
    isSelected: Boolean,
    dimmed: Boolean,
    modifier: Modifier = Modifier,
    onClick: (ThemeAccent) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = LocalReducedMotionEnabled.current
    val haptics = rememberFilionHaptics()
    val swatch = remember(accent) { accentSwatchColors(accent) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.90f else 1f,
        animationSpec = FilionMotion.pressSpring(),
        label = "swatchScale"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (isSelected) 16.dp else 24.dp,
        animationSpec = FilionMotion.spatialSpring(),
        label = "swatchCorner"
    )

    Column(
        modifier = modifier
            .selectable(
                selected = isSelected,
                onClick = {
                    haptics.tap()
                    onClick(accent)
                },
                role = Role.RadioButton,
                interactionSource = interactionSource,
                indication = null
            )
            .semantics { contentDescription = label }
            .padding(horizontal = 2.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = if (isSelected) {
                BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            },
            modifier = Modifier
                .size(46.dp)
                .alpha(if (dimmed) 0.65f else 1f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Top half: vibrant primary tone
                    drawArc(
                        color = swatch.primary,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset.Zero,
                        size = Size(w, h)
                    )
                    // Bottom-left quadrant: tonal container
                    drawArc(
                        color = swatch.container,
                        startAngle = 90f,
                        sweepAngle = 90f,
                        useCenter = true,
                        topLeft = Offset.Zero,
                        size = Size(w, h)
                    )
                    // Bottom-right quadrant: complementary tertiary
                    drawArc(
                        color = swatch.tertiary,
                        startAngle = 0f,
                        sweepAngle = 90f,
                        useCenter = true,
                        topLeft = Offset.Zero,
                        size = Size(w, h)
                    )
                }

                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        modifier = Modifier.size(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
