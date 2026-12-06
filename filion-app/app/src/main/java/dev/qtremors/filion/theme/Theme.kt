package dev.qtremors.filion.theme

import android.app.Activity
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import dev.qtremors.filion.settings.ThemeMode

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilionTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    hapticsEnabled: Boolean = true,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val effectivelyDark = when (themeMode) {
        ThemeMode.SYSTEM -> darkTheme
        ThemeMode.LIGHT -> false
        ThemeMode.DARK,
        ThemeMode.OLED -> true
    }

    val dynamicColorAvailable = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colorScheme = remember(context, themeMode, dynamicColorAvailable, effectivelyDark) {
        when {
            themeMode == ThemeMode.OLED && dynamicColorAvailable -> {
                dynamicDarkColorScheme(context).copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceVariant = Color(0xFF121212),
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF08080A),
                    surfaceContainer = Color(0xFF0F0F12),
                    surfaceContainerHigh = Color(0xFF1A1A1E),
                    surfaceContainerHighest = Color(0xFF26262C),
                    surfaceBright = Color(0xFF141418),
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            }
            themeMode == ThemeMode.OLED -> OledColorScheme
            dynamicColorAvailable -> {
                if (effectivelyDark) {
                    val base = dynamicDarkColorScheme(context)
                    base.copy(surfaceBright = base.surfaceContainerHigh)
                } else {
                    val base = dynamicLightColorScheme(context)
                    base.copy(surfaceBright = base.surfaceContainerLowest)
                }
            }
            effectivelyDark -> DarkColorScheme
            else -> LightColorScheme
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !effectivelyDark
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !effectivelyDark
        }
    }

    fun readReducedMotion(): Boolean = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        ) == 0f
    }.getOrDefault(false)

    var reducedMotionEnabled by remember(context) {
        mutableStateOf(readReducedMotion())
    }

    DisposableEffect(context) {
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reducedMotionEnabled = readReducedMotion()
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(uri, false, observer)
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    SideEffect {
        FilionMotion.reducedMotion = reducedMotionEnabled
    }

    val semanticColors = if (effectivelyDark) DarkSemanticColors else LightSemanticColors
    val motionScheme = remember(reducedMotionEnabled) {
        if (reducedMotionEnabled) MotionScheme.standard() else MotionScheme.expressive()
    }

    CompositionLocalProvider(
        LocalSpacing provides Spacing(),
        LocalSemanticColors provides semanticColors,
        LocalReducedMotionEnabled provides reducedMotionEnabled,
        LocalHapticsEnabled provides hapticsEnabled
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ExpressiveShapes,
            motionScheme = motionScheme,
            content = content
        )
    }
}
