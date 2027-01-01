package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.DateDisplayPrefs
import com.example.core.i18n.LocaleHelper
import com.example.core.money.MoneyFormatConfig

import com.example.core.preferences.AlertCategoryPrefs
import com.example.core.preferences.CustomThemeOverrides
import com.example.core.preferences.EntryWorkflowPrefs
import com.example.core.preferences.GreetingStyle
import com.example.core.preferences.HapticStrengthPreset
import com.example.core.preferences.HeroCardStyle
import com.example.core.preferences.LedgerRowDisplayPrefs
import com.example.core.preferences.NavBarStyle
import com.example.core.preferences.NavChromeConfig
import com.example.core.preferences.PrivacyExtrasPrefs
import com.example.core.preferences.ScreenCustomizationConfig
import com.example.core.preferences.ZakatDefaultsPrefs
import com.example.ui.components.LocalHaptics
import com.example.ui.components.rememberHaptics

enum class ThemeMode { SYSTEM, LIGHT, DARK }

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

@Composable
fun HisaabAppTheme(
    mode: ThemeMode = ThemeMode.LIGHT,
    amoled: Boolean = true,
    accent: AccentPreset = AccentPreset.SOLAR_GOLD,
    useWallpaperColors: Boolean = false,
    reduceMotion: Boolean = false,
    reduceTransparency: Boolean = false,
    language: AppLanguage = AppLanguage.ENGLISH,
    comfortPrefs: UiComfortPrefs = UiComfortPrefs(),
    moneyFormat: MoneyFormatConfig = MoneyFormatConfig(),
    datePrefs: DateDisplayPrefs = DateDisplayPrefs(),
    maskedWalletIds: Set<Long> = emptySet(),
    budgetCycleStartDay: Int = 1,
    hapticStrength: HapticStrengthPreset = HapticStrengthPreset.SUBTLE,
    confirmSoundsEnabled: Boolean = false,
    navBarStyle: NavBarStyle = NavBarStyle.LABELS,
    heroCardStyle: HeroCardStyle = HeroCardStyle.BALANCE_PACE,
    greetingStyle: GreetingStyle = GreetingStyle.SALAM,
    ledgerRowPrefs: LedgerRowDisplayPrefs = LedgerRowDisplayPrefs(),
    alertCategoryPrefs: AlertCategoryPrefs = AlertCategoryPrefs(),
    zakatDefaults: ZakatDefaultsPrefs = ZakatDefaultsPrefs(),
    privacyExtras: PrivacyExtrasPrefs = PrivacyExtrasPrefs(),
    entryWorkflowPrefs: EntryWorkflowPrefs = EntryWorkflowPrefs(),
    customThemeOverrides: CustomThemeOverrides = CustomThemeOverrides(),
    navChromeConfig: NavChromeConfig = NavChromeConfig(),
    screenCustomization: ScreenCustomizationConfig = ScreenCustomizationConfig(),
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val baseContext = LocalContext.current
    val baseDensity = LocalDensity.current
    val localizedContext = remember(baseContext, language) {
        LocaleHelper.wrapContext(baseContext, language)
    }
    val effectiveDensity = remember(baseDensity, comfortPrefs.fontScale, screenCustomization.fontScaleMultiplier) {
        val combined = comfortPrefs.fontScale.multiplier * screenCustomization.fontScaleMultiplier.coerceIn(0.85f, 1.30f)
        Density(
            density = baseDensity.density,
            fontScale = (baseDensity.fontScale * combined).coerceIn(0.78f, 2.2f)
        )
    }
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val typography = remember(language, comfortPrefs.fontPreset, comfortPrefs.monoNumerals) {
        typographyFor(
            language = language,
            fontPreset = comfortPrefs.fontPreset,
            monoNumerals = comfortPrefs.monoNumerals
        )
    }
    val shapes = remember(comfortPrefs.cornerRadius) { shapesFor(comfortPrefs.cornerRadius) }
    val baseTokens = if (useWallpaperColors && Build.VERSION.SDK_INT >= 31) {
        val dynamicScheme = if (dark) dynamicDarkColorScheme(baseContext) else dynamicLightColorScheme(baseContext)
        harmonizeWithDynamicScheme(dynamicScheme = dynamicScheme, dark = dark, amoled = amoled)
    } else {
        tokensFor(dark = dark, amoled = amoled, accent = accent)
    }
    val rawTokens = remember(baseTokens, customThemeOverrides) {
        applyCustomThemeOverrides(baseTokens, customThemeOverrides)
    }
    val effectiveReduceTransparency = reduceTransparency || comfortPrefs.glassIntensity == GlassIntensityPreset.SOLID
    val tokens = animateHisaabColors(target = rawTokens, reduceMotion = reduceMotion)
    val glassTokens = remember(
        tokens,
        amoled,
        effectiveReduceTransparency,
        reduceMotion,
        comfortPrefs.glassIntensity,
        customThemeOverrides.glassOpacity,
        customThemeOverrides.glassBorderOpacity
    ) {
        computeGlassTokens(
            colors = tokens,
            amoled = amoled,
            reduceTransparency = effectiveReduceTransparency,
            reduceMotion = reduceMotion,
            glassIntensity = comfortPrefs.glassIntensity,
            glassOpacityScale = customThemeOverrides.glassOpacity,
            borderOpacityScale = customThemeOverrides.glassBorderOpacity
        )
    }
    val scheme = tokens.toMaterial()
    val currentHapticStrength = androidx.compose.runtime.rememberUpdatedState(hapticStrength)
    val currentConfirmSounds = androidx.compose.runtime.rememberUpdatedState(confirmSoundsEnabled)
    val haptics = rememberHaptics(
        enabled = { currentHapticStrength.value != HapticStrengthPreset.OFF },
        strength = { currentHapticStrength.value },
        confirmSounds = { currentConfirmSounds.value }
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = com.example.ui.util.findActivity(view.context)
            activity?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalDensity provides effectiveDensity,
        LocalLayoutDirection provides layoutDirection,
        LocalAppLanguage provides language,
        LocalHisaabColors provides tokens,
        LocalHisaabGlass provides glassTokens,
        LocalReduceMotion provides reduceMotion,
        LocalReduceTransparency provides effectiveReduceTransparency,
        LocalUiComfort provides comfortPrefs,
        LocalCardSurfaceStyle provides comfortPrefs.cardSurfaceStyle,
        LocalBackdropStyle provides comfortPrefs.backdropStyle,
        LocalCornerRadius provides comfortPrefs.cornerRadius,
        LocalHapticStrength provides hapticStrength,
        LocalConfirmSounds provides confirmSoundsEnabled,
        LocalNavBarStyle provides navBarStyle,
        LocalHeroCardStyle provides heroCardStyle,
        LocalGreetingStyle provides greetingStyle,
        LocalLedgerRowPrefs provides ledgerRowPrefs,
        LocalAlertCategoryPrefs provides alertCategoryPrefs,
        LocalZakatDefaults provides zakatDefaults,
        LocalPrivacyExtras provides privacyExtras,
        LocalEntryWorkflowPrefs provides entryWorkflowPrefs,
        LocalCustomThemeOverrides provides customThemeOverrides,
        LocalNavChromeConfig provides navChromeConfig,
        LocalScreenCustomization provides screenCustomization,
        LocalHaptics provides haptics,
        LocalMoneyFormat provides moneyFormat,
        LocalDatePrefs provides datePrefs,
        LocalMaskedWalletIds provides maskedWalletIds,
        LocalBudgetCycleStartDay provides budgetCycleStartDay.coerceIn(1, 28),
        LocalContentColor provides tokens.ink
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
