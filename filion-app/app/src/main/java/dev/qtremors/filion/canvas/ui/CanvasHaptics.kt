package dev.qtremors.filion.canvas.ui

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import dev.qtremors.filion.settings.CanvasHapticsLevel

/**
 * Dispatches Canvas haptic feedback according to the user's selected intensity.
 */
object CanvasHaptics {

    fun performTap(haptic: HapticFeedback, level: CanvasHapticsLevel) {
        if (level == CanvasHapticsLevel.OFF) return
        runCatching {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun performStrokeTick(haptic: HapticFeedback, level: CanvasHapticsLevel) {
        if (level != CanvasHapticsLevel.FULL) return
        runCatching {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun performEraseHit(haptic: HapticFeedback, level: CanvasHapticsLevel) {
        if (level == CanvasHapticsLevel.OFF) return
        runCatching {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
}
