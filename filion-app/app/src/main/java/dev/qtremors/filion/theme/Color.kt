package dev.qtremors.filion.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Neutral Slate Scheme Tokens
val Slate900 = Color(0xFF0F172A)
val Slate800 = Color(0xFF1E293B)
val Slate700 = Color(0xFF334155)
val Slate600 = Color(0xFF475569)
val Slate500 = Color(0xFF64748B)
val Slate400 = Color(0xFF94A3B8)
val Slate300 = Color(0xFFCBD5E1)
val Slate200 = Color(0xFFE2E8F0)
val Slate100 = Color(0xFFF1F5F9)
val Slate50 = Color(0xFFF8FAFC)

// Baseline Neutral Light Scheme
val LightColorScheme = lightColorScheme(
    primary = Slate900,
    onPrimary = Color.White,
    primaryContainer = Slate200,
    onPrimaryContainer = Slate900,
    secondary = Slate700,
    onSecondary = Color.White,
    secondaryContainer = Slate100,
    onSecondaryContainer = Slate800,
    tertiary = Slate600,
    onTertiary = Color.White,
    tertiaryContainer = Slate200,
    onTertiaryContainer = Slate900,
    background = Color(0xFFFAFAFA),
    onBackground = Slate900,
    surface = Color(0xFFFAFAFA),
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F5F7),
    surfaceContainer = Color(0xFFECECEE),
    surfaceContainerHigh = Color(0xFFE4E4E7),
    surfaceContainerHighest = Color(0xFFDCDCE0),
    surfaceBright = Color.White,
    outline = Slate400,
    outlineVariant = Slate300
)

// Baseline Neutral Dark Scheme
val DarkColorScheme = darkColorScheme(
    primary = Slate100,
    onPrimary = Slate900,
    primaryContainer = Slate800,
    onPrimaryContainer = Slate100,
    secondary = Slate300,
    onSecondary = Slate900,
    secondaryContainer = Slate800,
    onSecondaryContainer = Slate200,
    tertiary = Slate400,
    onTertiary = Slate900,
    tertiaryContainer = Slate700,
    onTertiaryContainer = Slate100,
    background = Color(0xFF121214),
    onBackground = Color(0xFFEDEDF0),
    surface = Color(0xFF121214),
    onSurface = Color(0xFFEDEDF0),
    surfaceVariant = Color(0xFF222226),
    onSurfaceVariant = Slate400,
    surfaceContainerLowest = Color(0xFF0C0C0E),
    surfaceContainerLow = Color(0xFF16161B),
    surfaceContainer = Color(0xFF1B1B21),
    surfaceContainerHigh = Color(0xFF24242B),
    surfaceContainerHighest = Color(0xFF2E2E36),
    surfaceBright = Color(0xFF1E1E25),
    outline = Slate400,
    outlineVariant = Slate700
)

// OLED (Pure Black) Color Scheme
val OledColorScheme = darkColorScheme(
    primary = Slate100,
    onPrimary = Color.Black,
    primaryContainer = Slate800,
    onPrimaryContainer = Slate100,
    secondary = Slate300,
    onSecondary = Color.Black,
    secondaryContainer = Slate800,
    onSecondaryContainer = Slate200,
    tertiary = Slate400,
    onTertiary = Color.Black,
    tertiaryContainer = Slate700,
    onTertiaryContainer = Slate100,
    background = Color.Black,
    surface = Color.Black,
    surfaceVariant = Color(0xFF121212),
    onSurface = Color.White,
    onBackground = Color.White,
    onSurfaceVariant = Color(0xFFC7C7C7),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF08080A),
    surfaceContainer = Color(0xFF0F0F12),
    surfaceContainerHigh = Color(0xFF1A1A1E),
    surfaceContainerHighest = Color(0xFF26262C),
    surfaceBright = Color(0xFF141418),
    outline = Color(0xFF9A9AA0),
    outlineVariant = Color(0xFF45454B)
)

data class SemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color
)

val LightSemanticColors = SemanticColors(
    success = Color(0xFF2E6C30),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFB1F1B5),
    warning = Color(0xFF8B5000),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFFDCBE)
)

val DarkSemanticColors = SemanticColors(
    success = Color(0xFF96D799),
    onSuccess = Color(0xFF00390A),
    successContainer = Color(0xFF13531D),
    warning = Color(0xFFFFB870),
    onWarning = Color(0xFF4A2800),
    warningContainer = Color(0xFF693C00)
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }
