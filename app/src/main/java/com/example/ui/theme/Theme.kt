package com.example.ui.theme

import androidx.compose.runtime.Composable
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.DateDisplayPrefs
import com.example.core.money.MoneyFormatConfig

@Composable
fun HisaabTheme(
    mode: ThemeMode = ThemeMode.LIGHT,
    amoled: Boolean = true,
    accent: AccentPreset = AccentPreset.EMERALD_NOOR,
    useWallpaperColors: Boolean = false,
    reduceMotion: Boolean = false,
    reduceTransparency: Boolean = false,
    language: AppLanguage = AppLanguage.ENGLISH,
    comfortPrefs: UiComfortPrefs = UiComfortPrefs(),
    moneyFormat: MoneyFormatConfig = MoneyFormatConfig(),
    datePrefs: DateDisplayPrefs = DateDisplayPrefs(),
    maskedWalletIds: Set<Long> = emptySet(),
    budgetCycleStartDay: Int = 1,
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
        content = content
    )
}

@Composable
fun HisaabTheme(
    darkTheme: Boolean,
    amoled: Boolean = true,
    accent: AccentPreset = AccentPreset.EMERALD_NOOR,
    useWallpaperColors: Boolean = false,
    reduceMotion: Boolean = false,
    reduceTransparency: Boolean = false,
    language: AppLanguage = AppLanguage.ENGLISH,
    comfortPrefs: UiComfortPrefs = UiComfortPrefs(),
    moneyFormat: MoneyFormatConfig = MoneyFormatConfig(),
    datePrefs: DateDisplayPrefs = DateDisplayPrefs(),
    maskedWalletIds: Set<Long> = emptySet(),
    budgetCycleStartDay: Int = 1,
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
        content = content
    )
}
