package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.finance.HeroDateWindow
import com.example.core.finance.HomeDashboardConfigCodec
import com.example.core.finance.HomeQuickActionKey
import com.example.core.finance.HomeSectionItemConfig
import com.example.core.finance.KeypadIncrementPreset
import com.example.core.finance.QuietHoursPreset
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.DateDisplayPrefs
import com.example.core.money.MoneyFormatConfig
import com.example.core.sms.CustomBankRule
import com.example.data.repository.HisaabRepository
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.FontScalePreset
import com.example.ui.theme.GlassIntensityPreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.UiDensityPreset
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

class PreferencesDelegate(
    private val repository: HisaabRepository,
    runner: ViewModelActionRunner
) {
    val lastBackupEpochMs: StateFlow<Long?> = runner.stateInSafe(repository.lastBackupEpochMs, null, "backup status")
    val backupReminderSnoozeUntilEpochMs: StateFlow<Long?> =
        runner.stateInSafe(repository.backupReminderSnoozeUntilEpochMs, null, "backup reminder")
    val dismissedAlertCount: StateFlow<Int> = runner.stateInSafe(repository.dismissedAlertIds.map { it.size }, 0, "alerts")
    val privacyMode: StateFlow<Boolean> = runner.stateInSafe(repository.privacyMode, false, "privacy settings")
    val themeMode: StateFlow<ThemeMode> = runner.stateInSafe(repository.themeMode, ThemeMode.LIGHT, "theme settings")
    val amoledMode: StateFlow<Boolean> = runner.stateInSafe(repository.amoledMode, true, "display settings")
    val accentPreset: StateFlow<AccentPreset> = runner.stateInSafe(repository.accentPreset, AccentPreset.SOLAR_GOLD, "theme accent")
    val reduceMotion: StateFlow<Boolean> = runner.stateInSafe(repository.reduceMotion, false, "motion settings")
    val reduceTransparency: StateFlow<Boolean> = runner.stateInSafe(repository.reduceTransparency, false, "transparency settings")
    val useWallpaperColors: StateFlow<Boolean> = runner.stateInSafe(repository.useWallpaperColors, false, "wallpaper colors")
    val homeLayoutConfig: StateFlow<List<HomeSectionItemConfig>> =
        runner.stateInSafe(repository.homeLayoutConfig, HomeDashboardConfigCodec.defaultConfig, "home layout")
    val heroDateWindow: StateFlow<HeroDateWindow> =
        runner.stateInSafe(repository.heroDateWindow, HeroDateWindow.CALENDAR_MONTH, "hero date window")
    val appLanguage: StateFlow<AppLanguage> =
        runner.stateInSafe(repository.appLanguage, AppLanguage.ENGLISH, "language settings")
    val pinnedPlanRoutes: StateFlow<Set<String>> = runner.stateInSafe(repository.pinnedPlanRoutes, emptySet(), "pinned plans")
    val recentPlanRoutes: StateFlow<List<String>> = runner.stateInSafe(repository.recentPlanRoutes, emptyList(), "recent plans")
    val pinnedWalletIds: StateFlow<Set<Long>> = runner.stateInSafe(repository.pinnedWalletIds, emptySet(), "pinned wallets")
    val customBankRules: StateFlow<List<CustomBankRule>> = runner.stateInSafe(repository.customBankRules, emptyList(), "bank rules")
    val activeLedgerId: StateFlow<Long> = runner.stateInSafe(repository.activeLedgerId, 1L, "active ledger")
    val moneyFormatConfig: StateFlow<MoneyFormatConfig> =
        runner.stateInSafe(repository.moneyFormatConfig, MoneyFormatConfig(), "money format")
    val dateDisplayPrefs: StateFlow<DateDisplayPrefs> =
        runner.stateInSafe(repository.dateDisplayPrefs, DateDisplayPrefs(), "date preferences")
    val budgetCycleStartDay: StateFlow<Int> =
        runner.stateInSafe(repository.budgetCycleStartDay, 1, "budget cycle")
    val glassIntensity: StateFlow<GlassIntensityPreset> =
        runner.stateInSafe(repository.glassIntensity, GlassIntensityPreset.RICH, "glass intensity")
    val uiDensity: StateFlow<UiDensityPreset> =
        runner.stateInSafe(repository.uiDensity, UiDensityPreset.DEFAULT, "layout density")
    val fontScalePreset: StateFlow<FontScalePreset> =
        runner.stateInSafe(repository.fontScalePreset, FontScalePreset.DEFAULT, "text size")
    val homeQuickActions: StateFlow<List<HomeQuickActionKey>> =
        runner.stateInSafe(repository.homeQuickActions, HomeQuickActionKey.DEFAULT_SLOTS, "quick actions")
    val keypadPreset: StateFlow<KeypadIncrementPreset> =
        runner.stateInSafe(repository.keypadPreset, KeypadIncrementPreset.BALANCED, "keypad preset")
    val maskedWalletIds: StateFlow<Set<Long>> =
        runner.stateInSafe(repository.maskedWalletIds, emptySet(), "masked wallets")
    val quietHoursPreset: StateFlow<QuietHoursPreset> =
        runner.stateInSafe(repository.quietHoursPreset, QuietHoursPreset.OFF, "quiet hours")
    val quietHoursBypassPrayer: StateFlow<Boolean> =
        runner.stateInSafe(repository.quietHoursBypassPrayer, true, "quiet hours prayer bypass")
    val safeToSpendEnabled: StateFlow<Boolean> =
        runner.stateInSafe(repository.safeToSpendEnabled, true, "safe to spend toggle")
    val safeToSpendIncludeBills: StateFlow<Boolean> =
        runner.stateInSafe(repository.safeToSpendIncludeBills, true, "safe to spend bills")
    val safeToSpendBufferPercent: StateFlow<Int> =
        runner.stateInSafe(repository.safeToSpendBufferPercent, 10, "safe to spend buffer")
    val zakatAutoSyncAssets: StateFlow<Boolean> =
        runner.stateInSafe(repository.zakatAutoSyncAssets, true, "zakat asset sync")

    fun setPrivacyMode(enabled: Boolean) = repository.setPrivacyMode(enabled)
    fun setThemeMode(mode: ThemeMode) = repository.setThemeMode(mode)
    fun setAmoledMode(enabled: Boolean) = repository.setAmoledMode(enabled)
    fun setAccentPreset(preset: AccentPreset) = repository.setAccentPreset(preset)
    fun setReduceMotion(enabled: Boolean) = repository.setReduceMotion(enabled)
    fun setReduceTransparency(enabled: Boolean) = repository.setReduceTransparency(enabled)
    fun setUseWallpaperColors(enabled: Boolean) = repository.setUseWallpaperColors(enabled)
    fun updateHomeLayoutConfig(items: List<HomeSectionItemConfig>) = repository.updateHomeLayoutConfig(items)
    fun resetHomeLayoutConfig() = repository.resetHomeLayoutConfig()
    fun setHeroDateWindow(window: HeroDateWindow) = repository.setHeroDateWindow(window)
    fun setAppLanguage(language: AppLanguage) = repository.setAppLanguage(language)
    fun snoozeBackupReminderUntil(epochMs: Long?) = repository.snoozeBackupReminderUntil(epochMs)

    fun toggleHeroDateWindow() {
        val next = if (heroDateWindow.value == HeroDateWindow.CALENDAR_MONTH) {
            HeroDateWindow.ROLLING_30_DAYS
        } else {
            HeroDateWindow.CALENDAR_MONTH
        }
        setHeroDateWindow(next)
    }

    fun dismissSmartAlert(id: String) = repository.dismissSmartAlert(id)
    fun resetDismissedAlerts() = repository.resetDismissedAlerts()
    fun togglePinPlan(routeKey: String) = repository.togglePinPlanRoute(routeKey)
    fun recordPlanVisit(routeKey: String) = repository.recordRecentPlanRoute(routeKey)
    fun togglePinWallet(accountId: Long) = repository.togglePinWallet(accountId)
    fun saveCustomBankRule(rule: CustomBankRule) = repository.saveCustomBankRule(rule)
    fun deleteCustomBankRule(ruleId: String) = repository.deleteCustomBankRule(ruleId)
    fun setActiveLedgerId(ledgerId: Long) = repository.setActiveLedgerId(ledgerId)
    fun setMoneyFormatConfig(config: MoneyFormatConfig) = repository.setMoneyFormatConfig(config)
    fun setDateDisplayPrefs(value: DateDisplayPrefs) = repository.setDateDisplayPrefs(value)
    fun setBudgetCycleStartDay(day: Int) = repository.setBudgetCycleStartDay(day)
    fun setGlassIntensity(preset: GlassIntensityPreset) = repository.setGlassIntensity(preset)
    fun setUiDensity(preset: UiDensityPreset) = repository.setUiDensity(preset)
    fun setFontScalePreset(preset: FontScalePreset) = repository.setFontScalePreset(preset)
    fun setHomeQuickActions(actions: List<HomeQuickActionKey>) = repository.setHomeQuickActions(actions)
    fun setKeypadPreset(preset: KeypadIncrementPreset) = repository.setKeypadPreset(preset)
    fun toggleMaskedWallet(accountId: Long) = repository.toggleMaskedWallet(accountId)
    fun setQuietHoursPreset(preset: QuietHoursPreset) = repository.setQuietHoursPreset(preset)
    fun setQuietHoursBypassPrayer(bypass: Boolean) = repository.setQuietHoursBypassPrayer(bypass)
    fun setSafeToSpendEnabled(enabled: Boolean) = repository.setSafeToSpendEnabled(enabled)
    fun setSafeToSpendIncludeBills(include: Boolean) = repository.setSafeToSpendIncludeBills(include)
    fun setSafeToSpendBufferPercent(percent: Int) = repository.setSafeToSpendBufferPercent(percent)
    fun setZakatAutoSyncAssets(enabled: Boolean) = repository.setZakatAutoSyncAssets(enabled)
}

class PreferencesViewModel(
    application: Application,
    private val repository: HisaabRepository = HisaabRepository.getInstance(application)
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, HisaabRepository.getInstance(application))

    private val runner = ViewModelActionRunner(application, viewModelScope)
    val delegate = PreferencesDelegate(repository, runner)

    val privacyMode = delegate.privacyMode
    val themeMode = delegate.themeMode
    val amoledMode = delegate.amoledMode
    val accentPreset = delegate.accentPreset
    val reduceMotion = delegate.reduceMotion
    val reduceTransparency = delegate.reduceTransparency
    val useWallpaperColors = delegate.useWallpaperColors
    val homeLayoutConfig = delegate.homeLayoutConfig
    val heroDateWindow = delegate.heroDateWindow
    val appLanguage = delegate.appLanguage
    val pinnedPlanRoutes = delegate.pinnedPlanRoutes
    val recentPlanRoutes = delegate.recentPlanRoutes
    val pinnedWalletIds = delegate.pinnedWalletIds
    val customBankRules = delegate.customBankRules
    val dismissedAlertCount = delegate.dismissedAlertCount
    val lastBackupEpochMs = delegate.lastBackupEpochMs
    val backupReminderSnoozeUntilEpochMs = delegate.backupReminderSnoozeUntilEpochMs
    val activeLedgerId = delegate.activeLedgerId
    val moneyFormatConfig = delegate.moneyFormatConfig
    val dateDisplayPrefs = delegate.dateDisplayPrefs
    val budgetCycleStartDay = delegate.budgetCycleStartDay
    val glassIntensity = delegate.glassIntensity
    val uiDensity = delegate.uiDensity
    val fontScalePreset = delegate.fontScalePreset
    val homeQuickActions = delegate.homeQuickActions
    val keypadPreset = delegate.keypadPreset
    val maskedWalletIds = delegate.maskedWalletIds
    val quietHoursPreset = delegate.quietHoursPreset
    val quietHoursBypassPrayer = delegate.quietHoursBypassPrayer
    val safeToSpendEnabled = delegate.safeToSpendEnabled
    val safeToSpendIncludeBills = delegate.safeToSpendIncludeBills
    val safeToSpendBufferPercent = delegate.safeToSpendBufferPercent
    val zakatAutoSyncAssets = delegate.zakatAutoSyncAssets
}
