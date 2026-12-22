package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.example.core.i18n.DateDisplayPrefs
import com.example.core.money.MoneyFormatConfig

enum class GlassIntensityPreset(val label: String) {
    SOLID("Solid"),
    SUBTLE("Subtle"),
    RICH("Rich");

    companion object {
        fun fromNameOrDefault(raw: String?): GlassIntensityPreset =
            entries.firstOrNull { it.name == raw } ?: RICH
    }
}

enum class UiDensityPreset(val label: String, val spacingMultiplier: Float) {
    COMPACT("Compact", 0.85f),
    DEFAULT("Default", 1.0f),
    COZY("Cozy", 1.18f);

    companion object {
        fun fromNameOrDefault(raw: String?): UiDensityPreset =
            entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}

enum class FontScalePreset(val label: String, val multiplier: Float) {
    SMALL("Small", 0.92f),
    DEFAULT("Default", 1.0f),
    LARGE("Large", 1.12f);

    companion object {
        fun fromNameOrDefault(raw: String?): FontScalePreset =
            entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}

@Immutable
data class UiComfortPrefs(
    val glassIntensity: GlassIntensityPreset = GlassIntensityPreset.RICH,
    val density: UiDensityPreset = UiDensityPreset.DEFAULT,
    val fontScale: FontScalePreset = FontScalePreset.DEFAULT
)

val LocalMoneyFormat = compositionLocalOf { MoneyFormatConfig() }
val LocalDatePrefs = compositionLocalOf { DateDisplayPrefs() }
val LocalUiComfort = compositionLocalOf { UiComfortPrefs() }
val LocalMaskedWalletIds = compositionLocalOf { emptySet<Long>() }
val LocalBudgetCycleStartDay = compositionLocalOf { 1 }
