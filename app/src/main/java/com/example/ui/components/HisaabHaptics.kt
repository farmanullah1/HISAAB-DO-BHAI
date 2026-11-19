package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

class HisaabHaptics(private val view: View, private val enabled: () -> Boolean) {
    fun tick() {
        if (enabled()) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun confirm() {
        if (!enabled()) return
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM
            else HapticFeedbackConstants.CONTEXT_CLICK
        )
    }

    fun reject() {
        if (!enabled()) return
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT
            else HapticFeedbackConstants.LONG_PRESS
        )
    }
}

val LocalHaptics = compositionLocalOf<HisaabHaptics?> { null }

/** Provide once in MainActivity's setContent; `enabled` reads the Settings → Haptics switch. */
@Composable
fun rememberHaptics(enabled: () -> Boolean): HisaabHaptics {
    val view = LocalView.current
    return remember(view) { HisaabHaptics(view, enabled) }
}
