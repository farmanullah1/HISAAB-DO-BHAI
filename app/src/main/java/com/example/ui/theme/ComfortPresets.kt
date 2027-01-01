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
    val fontScale: FontScalePreset = FontScalePreset.DEFAULT,
    val cornerRadius: com.example.core.preferences.CornerRadiusPreset = com.example.core.preferences.CornerRadiusPreset.BALANCED,
    val cardSurfaceStyle: com.example.core.preferences.CardSurfaceStyle = com.example.core.preferences.CardSurfaceStyle.HAIRLINE_GLASS,
    val backdropStyle: com.example.core.preferences.BackdropStyle = com.example.core.preferences.BackdropStyle.AMBIENT_GLOW,
    val fontPreset: com.example.core.preferences.AppFontPreset = com.example.core.preferences.AppFontPreset.JAKARTA_INTER,
    val monoNumerals: Boolean = false
)

val LocalMoneyFormat = compositionLocalOf { MoneyFormatConfig() }
val LocalDatePrefs = compositionLocalOf { DateDisplayPrefs() }
val LocalUiComfort = compositionLocalOf { UiComfortPrefs() }
val LocalMaskedWalletIds = compositionLocalOf { emptySet<Long>() }
val LocalBudgetCycleStartDay = compositionLocalOf { 1 }
val LocalCardSurfaceStyle = compositionLocalOf { com.example.core.preferences.CardSurfaceStyle.HAIRLINE_GLASS }
val LocalBackdropStyle = compositionLocalOf { com.example.core.preferences.BackdropStyle.AMBIENT_GLOW }
val LocalCornerRadius = compositionLocalOf { com.example.core.preferences.CornerRadiusPreset.BALANCED }
val LocalHapticStrength = compositionLocalOf { com.example.core.preferences.HapticStrengthPreset.SUBTLE }
val LocalConfirmSounds = compositionLocalOf { false }
val LocalNavBarStyle = compositionLocalOf { com.example.core.preferences.NavBarStyle.LABELS }
val LocalHeroCardStyle = compositionLocalOf { com.example.core.preferences.HeroCardStyle.BALANCE_PACE }
val LocalGreetingStyle = compositionLocalOf { com.example.core.preferences.GreetingStyle.SALAM }
val LocalLedgerRowPrefs = compositionLocalOf { com.example.core.preferences.LedgerRowDisplayPrefs() }
val LocalAlertCategoryPrefs = compositionLocalOf { com.example.core.preferences.AlertCategoryPrefs() }
val LocalZakatDefaults = compositionLocalOf { com.example.core.preferences.ZakatDefaultsPrefs() }
val LocalPrivacyExtras = compositionLocalOf { com.example.core.preferences.PrivacyExtrasPrefs() }
val LocalEntryWorkflowPrefs = compositionLocalOf { com.example.core.preferences.EntryWorkflowPrefs() }
val LocalCustomThemeOverrides = compositionLocalOf { com.example.core.preferences.CustomThemeOverrides() }
val LocalNavChromeConfig = compositionLocalOf { com.example.core.preferences.NavChromeConfig() }
val LocalScreenCustomization = compositionLocalOf { com.example.core.preferences.ScreenCustomizationConfig() }

@Immutable
data class StudioNavActions(
    val onOpenSettings: () -> Unit = {},
    val onOpenStudioTab: (String) -> Unit = {},
    val pendingStudioTab: String? = null,
    val onConsumeStudioTab: () -> Unit = {}
)

val LocalStudioNav = compositionLocalOf { StudioNavActions() }
