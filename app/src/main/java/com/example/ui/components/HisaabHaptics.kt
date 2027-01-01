package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.example.core.preferences.HapticStrengthPreset

class HisaabHaptics(
    private val view: View,
    private val enabled: () -> Boolean,
    private val strength: () -> HapticStrengthPreset = { HapticStrengthPreset.SUBTLE },
    private val confirmSounds: () -> Boolean = { false }
) {
    fun tick() {
        val level = strength()
        if (!enabled() || level == HapticStrengthPreset.OFF) return
        val constant = if (level == HapticStrengthPreset.CRISP) {
            HapticFeedbackConstants.VIRTUAL_KEY
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    fun confirm() {
        val level = strength()
        if (enabled() && level != HapticStrengthPreset.OFF) {
            val constant = when {
                level == HapticStrengthPreset.CRISP && Build.VERSION.SDK_INT >= 30 -> HapticFeedbackConstants.CONFIRM
                level == HapticStrengthPreset.CRISP -> HapticFeedbackConstants.LONG_PRESS
                Build.VERSION.SDK_INT >= 30 -> HapticFeedbackConstants.CONFIRM
                else -> HapticFeedbackConstants.CONTEXT_CLICK
            }
            view.performHapticFeedback(constant)
        }
        if (confirmSounds()) {
            view.playSoundEffect(SoundEffectConstants.CLICK)
        }
    }

    fun reject() {
        val level = strength()
        if (!enabled() || level == HapticStrengthPreset.OFF) return
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT
            else HapticFeedbackConstants.LONG_PRESS
        )
    }
}

val LocalHaptics = compositionLocalOf<HisaabHaptics?> { null }

/** Provide once near the root; respects Settings → Haptic strength & Confirm sounds. */
@Composable
fun rememberHaptics(
    enabled: () -> Boolean,
    strength: () -> HapticStrengthPreset = { HapticStrengthPreset.SUBTLE },
    confirmSounds: () -> Boolean = { false }
): HisaabHaptics {
    val view = LocalView.current
    return remember(view) { HisaabHaptics(view, enabled, strength, confirmSounds) }
}
