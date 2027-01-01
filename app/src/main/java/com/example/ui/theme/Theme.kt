package com.example.ui.theme

import androidx.compose.runtime.Composable
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.DateDisplayPrefs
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

@Composable
fun HisaabTheme(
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
    HisaabAppTheme(
        mode = mode,
        amoled = amoled,
        accent = accent,
        useWallpaperColors = useWallpaperColors,
        reduceMotion = reduceMotion,
        reduceTransparency = reduceTransparency,
        language = language,
        comfortPrefs = comfortPrefs,
        moneyFormat = moneyFormat,
        datePrefs = datePrefs,
        maskedWalletIds = maskedWalletIds,
        budgetCycleStartDay = budgetCycleStartDay,
        hapticStrength = hapticStrength,
        confirmSoundsEnabled = confirmSoundsEnabled,
        navBarStyle = navBarStyle,
        heroCardStyle = heroCardStyle,
        greetingStyle = greetingStyle,
        ledgerRowPrefs = ledgerRowPrefs,
        alertCategoryPrefs = alertCategoryPrefs,
        zakatDefaults = zakatDefaults,
        privacyExtras = privacyExtras,
        entryWorkflowPrefs = entryWorkflowPrefs,
        customThemeOverrides = customThemeOverrides,
        navChromeConfig = navChromeConfig,
        screenCustomization = screenCustomization,
        content = content
    )
}

@Composable
fun HisaabTheme(
    darkTheme: Boolean,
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
    HisaabAppTheme(
        mode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
        amoled = amoled,
        accent = accent,
        useWallpaperColors = useWallpaperColors,
        reduceMotion = reduceMotion,
        reduceTransparency = reduceTransparency,
        language = language,
        comfortPrefs = comfortPrefs,
        moneyFormat = moneyFormat,
        datePrefs = datePrefs,
        maskedWalletIds = maskedWalletIds,
        budgetCycleStartDay = budgetCycleStartDay,
        hapticStrength = hapticStrength,
        confirmSoundsEnabled = confirmSoundsEnabled,
        navBarStyle = navBarStyle,
        heroCardStyle = heroCardStyle,
        greetingStyle = greetingStyle,
        ledgerRowPrefs = ledgerRowPrefs,
        alertCategoryPrefs = alertCategoryPrefs,
        zakatDefaults = zakatDefaults,
        privacyExtras = privacyExtras,
        entryWorkflowPrefs = entryWorkflowPrefs,
        customThemeOverrides = customThemeOverrides,
        navChromeConfig = navChromeConfig,
        screenCustomization = screenCustomization,
        content = content
    )
}
