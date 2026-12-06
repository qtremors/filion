package dev.qtremors.filion.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import dev.qtremors.filion.settings.ThemeAccent
import dev.qtremors.filion.settings.ThemeMode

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

@Immutable
data class AccentSwatchColors(
    val primary: Color,
    val container: Color,
    val tertiary: Color
)

@Immutable
private data class AccentTokens(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color
)

fun accentSwatchColors(accent: ThemeAccent): AccentSwatchColors = when (accent) {
    ThemeAccent.COBALT -> AccentSwatchColors(
        primary = Color(0xFF285CDD),
        container = Color(0xFFB5C4FF),
        tertiary = Color(0xFFE2BBDB)
    )
    ThemeAccent.SLATE -> AccentSwatchColors(
        primary = Color(0xFF475569),
        container = Color(0xFFCBD5E1),
        tertiary = Color(0xFF94A3B8)
    )
    ThemeAccent.EMERALD -> AccentSwatchColors(
        primary = Color(0xFF00875F),
        container = Color(0xFF6DDBAC),
        tertiary = Color(0xFFA5CCDF)
    )
    ThemeAccent.AMBER -> AccentSwatchColors(
        primary = Color(0xFFD97706),
        container = Color(0xFFFFB870),
        tertiary = Color(0xFFBECC9B)
    )
    ThemeAccent.ROSE -> AccentSwatchColors(
        primary = Color(0xFFD81E5B),
        container = Color(0xFFFFB1C0),
        tertiary = Color(0xFFECBE91)
    )
    ThemeAccent.VIOLET -> AccentSwatchColors(
        primary = Color(0xFF7348D8),
        container = Color(0xFFCCBDFF),
        tertiary = Color(0xFFEEB8C9)
    )
}

private fun lightAccentTokens(accent: ThemeAccent): AccentTokens = when (accent) {
    ThemeAccent.COBALT -> AccentTokens(
        primary = Color(0xFF285CDD),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDBE1FF),
        onPrimaryContainer = Color(0xFF001849),
        secondary = Color(0xFF585E72),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDDE1F9),
        onSecondaryContainer = Color(0xFF151B2C),
        tertiary = Color(0xFF735572),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFD6F7),
        onTertiaryContainer = Color(0xFF2B132C)
    )
    ThemeAccent.SLATE -> AccentTokens(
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
        onTertiaryContainer = Slate900
    )
    ThemeAccent.EMERALD -> AccentTokens(
        primary = Color(0xFF006C4C),
        onPrimary = Color.White,
        primaryContainer = Color(0xFF8AF8C7),
        onPrimaryContainer = Color(0xFF002114),
        secondary = Color(0xFF4D6357),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCFE9D9),
        onSecondaryContainer = Color(0xFF092016),
        tertiary = Color(0xFF3E6373),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFC1E8FB),
        onTertiaryContainer = Color(0xFF001F29)
    )
    ThemeAccent.AMBER -> AccentTokens(
        primary = Color(0xFF8A5100),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDCBE),
        onPrimaryContainer = Color(0xFF2C1600),
        secondary = Color(0xFF725A42),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFEDCBE),
        onSecondaryContainer = Color(0xFF281806),
        tertiary = Color(0xFF57633B),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFDAE8B6),
        onTertiaryContainer = Color(0xFF151F02)
    )
    ThemeAccent.ROSE -> AccentTokens(
        primary = Color(0xFFB81D46),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFD9DF),
        onPrimaryContainer = Color(0xFF3F0013),
        secondary = Color(0xFF75565B),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFD9DF),
        onSecondaryContainer = Color(0xFF2B1519),
        tertiary = Color(0xFF7A5732),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFDCBC),
        onTertiaryContainer = Color(0xFF2C1600)
    )
    ThemeAccent.VIOLET -> AccentTokens(
        primary = Color(0xFF6344B5),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE7DEFF),
        onPrimaryContainer = Color(0xFF1F0060),
        secondary = Color(0xFF615B71),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE7DFF8),
        onSecondaryContainer = Color(0xFF1D192B),
        tertiary = Color(0xFF7D5261),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFD9E3),
        onTertiaryContainer = Color(0xFF31111E)
    )
}

private fun darkAccentTokens(accent: ThemeAccent, isOled: Boolean): AccentTokens = when (accent) {
    ThemeAccent.COBALT -> AccentTokens(
        primary = Color(0xFFB5C4FF),
        onPrimary = Color(0xFF1C2D61),
        primaryContainer = Color(0xFF344479),
        onPrimaryContainer = Color(0xFFDBE1FF),
        secondary = Color(0xFFC1C5DD),
        onSecondary = Color(0xFF2A3042),
        secondaryContainer = Color(0xFF414659),
        onSecondaryContainer = Color(0xFFDDE1F9),
        tertiary = Color(0xFFE2BBDB),
        onTertiary = Color(0xFF422742),
        tertiaryContainer = Color(0xFF5B3D57),
        onTertiaryContainer = Color(0xFFFFD6F7)
    )
    ThemeAccent.SLATE -> AccentTokens(
        primary = Slate100,
        onPrimary = if (isOled) Color.Black else Slate900,
        primaryContainer = Slate800,
        onPrimaryContainer = Slate100,
        secondary = Slate300,
        onSecondary = if (isOled) Color.Black else Slate900,
        secondaryContainer = Slate800,
        onSecondaryContainer = Slate200,
        tertiary = Slate400,
        onTertiary = if (isOled) Color.Black else Slate900,
        tertiaryContainer = Slate700,
        onTertiaryContainer = Slate100
    )
    ThemeAccent.EMERALD -> AccentTokens(
        primary = Color(0xFF6DDBAC),
        onPrimary = Color(0xFF003826),
        primaryContainer = Color(0xFF005138),
        onPrimaryContainer = Color(0xFF8AF8C7),
        secondary = Color(0xFFB3CCBE),
        onSecondary = Color(0xFF1F352A),
        secondaryContainer = Color(0xFF354B40),
        onSecondaryContainer = Color(0xFFCFE9D9),
        tertiary = Color(0xFFA5CCDF),
        onTertiary = Color(0xFF083543),
        tertiaryContainer = Color(0xFF254B5B),
        onTertiaryContainer = Color(0xFFC1E8FB)
    )
    ThemeAccent.AMBER -> AccentTokens(
        primary = Color(0xFFFFB870),
        onPrimary = Color(0xFF492900),
        primaryContainer = Color(0xFF693C00),
        onPrimaryContainer = Color(0xFFFFDCBE),
        secondary = Color(0xFFE1C1A4),
        onSecondary = Color(0xFF402C18),
        secondaryContainer = Color(0xFF58422C),
        onSecondaryContainer = Color(0xFFFEDCBE),
        tertiary = Color(0xFFBECC9B),
        onTertiary = Color(0xFF293411),
        tertiaryContainer = Color(0xFF3F4B25),
        onTertiaryContainer = Color(0xFFDAE8B6)
    )
    ThemeAccent.ROSE -> AccentTokens(
        primary = Color(0xFFFFB1C0),
        onPrimary = Color(0xFF660021),
        primaryContainer = Color(0xFF8F0931),
        onPrimaryContainer = Color(0xFFFFD9DF),
        secondary = Color(0xFFE4BDC3),
        onSecondary = Color(0xFF43292E),
        secondaryContainer = Color(0xFF5B3F44),
        onSecondaryContainer = Color(0xFFFFD9DF),
        tertiary = Color(0xFFECBE91),
        onTertiary = Color(0xFF462A09),
        tertiaryContainer = Color(0xFF5F401D),
        onTertiaryContainer = Color(0xFFFFDCBC)
    )
    ThemeAccent.VIOLET -> AccentTokens(
        primary = Color(0xFFCCBDFF),
        onPrimary = Color(0xFF340F84),
        primaryContainer = Color(0xFF4B2B9B),
        onPrimaryContainer = Color(0xFFE7DEFF),
        secondary = Color(0xFFCBC3DC),
        onSecondary = Color(0xFF322E41),
        secondaryContainer = Color(0xFF494458),
        onSecondaryContainer = Color(0xFFE7DFF8),
        tertiary = Color(0xFFEEB8C9),
        onTertiary = Color(0xFF492533),
        tertiaryContainer = Color(0xFF633B4A),
        onTertiaryContainer = Color(0xFFFFD9E3)
    )
}

private fun ColorScheme.withAccentTokens(tokens: AccentTokens): ColorScheme = copy(
    primary = tokens.primary,
    onPrimary = tokens.onPrimary,
    primaryContainer = tokens.primaryContainer,
    onPrimaryContainer = tokens.onPrimaryContainer,
    secondary = tokens.secondary,
    onSecondary = tokens.onSecondary,
    secondaryContainer = tokens.secondaryContainer,
    onSecondaryContainer = tokens.onSecondaryContainer,
    tertiary = tokens.tertiary,
    onTertiary = tokens.onTertiary,
    tertiaryContainer = tokens.tertiaryContainer,
    onTertiaryContainer = tokens.onTertiaryContainer
)

/**
 * Applies true pure-black OLED surface hierarchy while preserving accent roles.
 * Full-screen scaffolds and resting top bars use [ColorScheme.surfaceContainer] (#000000),
 * modal sheets use [ColorScheme.surfaceContainerLow] (#0E0E12), and cards use [ColorScheme.surfaceBright] (#141418).
 */
fun ColorScheme.toOledSurfaceScheme(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceVariant = Color(0xFF16161B),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0E0E12),
    surfaceContainer = Color.Black,
    surfaceContainerHigh = Color(0xFF1E1E24),
    surfaceContainerHighest = Color(0xFF282830),
    surfaceBright = Color(0xFF141418),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFC7C7CE),
    outline = Color(0xFF9A9AA2),
    outlineVariant = Color(0xFF42424A)
)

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
val OledColorScheme = DarkColorScheme.toOledSurfaceScheme().withAccentTokens(
    darkAccentTokens(ThemeAccent.SLATE, isOled = true)
)

fun filionColorScheme(
    themeMode: ThemeMode,
    effectivelyDark: Boolean,
    accent: ThemeAccent
): ColorScheme = when {
    themeMode == ThemeMode.OLED ->
        OledColorScheme.withAccentTokens(darkAccentTokens(accent, isOled = true))
    effectivelyDark ->
        DarkColorScheme.withAccentTokens(darkAccentTokens(accent, isOled = false))
    else ->
        LightColorScheme.withAccentTokens(lightAccentTokens(accent))
}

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
