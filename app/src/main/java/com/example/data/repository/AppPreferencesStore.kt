package com.example.data.repository

import android.content.Context
import com.example.core.finance.HeroDateWindow
import com.example.core.finance.HomeDashboardConfigCodec
import com.example.core.finance.HomeQuickActionKey
import com.example.core.finance.HomeSectionItemConfig
import com.example.core.finance.KeypadIncrementPreset
import com.example.core.finance.QuietHoursPreset
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.DateDisplayPrefs
import com.example.core.i18n.WeekStartDay
import com.example.core.money.CurrencyStyle
import com.example.core.money.MoneyFormatConfig
import com.example.core.money.NumberGrouping
import com.example.core.sms.CustomBankRule
import com.example.core.sms.CustomBankRuleCodec
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.FontScalePreset
import com.example.ui.theme.GlassIntensityPreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.UiDensityPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class AppPreferencesStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE)

    private val _privacyMode = MutableStateFlow(prefs.getBoolean("privacy_mode", false))
    val privacyMode: Flow<Boolean> = _privacyMode

    fun setPrivacyMode(enabled: Boolean) {
        prefs.edit().putBoolean("privacy_mode", enabled).apply()
        _privacyMode.value = enabled
    }

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: Flow<ThemeMode> = _themeMode

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _themeMode.value = mode
    }

    private val _amoledMode = MutableStateFlow(prefs.getBoolean("amoled_mode", true))
    val amoledMode: Flow<Boolean> = _amoledMode

    fun setAmoledMode(enabled: Boolean) {
        prefs.edit().putBoolean("amoled_mode", enabled).apply()
        _amoledMode.value = enabled
    }

    private val _accentPreset = MutableStateFlow(readAccentPreset())
    val accentPreset: Flow<AccentPreset> = _accentPreset

    fun setAccentPreset(preset: AccentPreset) {
        prefs.edit().putString("accent_preset", preset.name).apply()
        _accentPreset.value = preset
    }

    private val _reduceMotion = MutableStateFlow(prefs.getBoolean("reduce_motion", false))
    val reduceMotion: Flow<Boolean> = _reduceMotion

    fun setReduceMotion(enabled: Boolean) {
        prefs.edit().putBoolean("reduce_motion", enabled).apply()
        _reduceMotion.value = enabled
    }

    private val _reduceTransparency = MutableStateFlow(prefs.getBoolean("reduce_transparency", false))
    val reduceTransparency: Flow<Boolean> = _reduceTransparency

    fun setReduceTransparency(enabled: Boolean) {
        prefs.edit().putBoolean("reduce_transparency", enabled).apply()
        _reduceTransparency.value = enabled
    }

    private val _useWallpaperColors = MutableStateFlow(prefs.getBoolean("use_wallpaper_colors", false))
    val useWallpaperColors: Flow<Boolean> = _useWallpaperColors

    fun setUseWallpaperColors(enabled: Boolean) {
        prefs.edit().putBoolean("use_wallpaper_colors", enabled).apply()
        _useWallpaperColors.value = enabled
    }

    private val _homeLayoutConfig = MutableStateFlow(
        HomeDashboardConfigCodec.decode(prefs.getString("home_layout_config", null))
    )
    val homeLayoutConfig: Flow<List<HomeSectionItemConfig>> = _homeLayoutConfig

    fun updateHomeLayoutConfig(items: List<HomeSectionItemConfig>) {
        prefs.edit().putString("home_layout_config", HomeDashboardConfigCodec.encode(items)).apply()
        _homeLayoutConfig.value = items
    }

    fun resetHomeLayoutConfig() {
        updateHomeLayoutConfig(HomeDashboardConfigCodec.defaultConfig)
    }

    private val _dismissedAlertIds = MutableStateFlow(
        prefs.getStringSet("dismissed_alert_ids", emptySet())?.toSet() ?: emptySet()
    )
    val dismissedAlertIds: Flow<Set<String>> = _dismissedAlertIds

    fun dismissSmartAlert(id: String) {
        val updated = _dismissedAlertIds.value + id
        prefs.edit().putStringSet("dismissed_alert_ids", updated).apply()
        _dismissedAlertIds.value = updated
    }

    fun resetDismissedAlerts() {
        prefs.edit().remove("dismissed_alert_ids").apply()
        _dismissedAlertIds.value = emptySet()
    }

    private val _lastBackupEpochMs = MutableStateFlow(
        prefs.getLong("last_backup_epoch_ms", -1L).takeIf { it > 0L }
    )
    val lastBackupEpochMs: Flow<Long?> = _lastBackupEpochMs

    fun markBackupCompleted(epochMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("last_backup_epoch_ms", epochMs).apply()
        _lastBackupEpochMs.value = epochMs
    }

    private val _pinnedPlanRoutes = MutableStateFlow(readPinnedPlanRoutes())
    val pinnedPlanRoutes: Flow<Set<String>> = _pinnedPlanRoutes

    fun togglePinPlanRoute(routeKey: String) {
        val current = _pinnedPlanRoutes.value
        val updated = if (routeKey in current) current - routeKey else current + routeKey
        prefs.edit().putStringSet("pinned_plan_routes", updated).apply()
        _pinnedPlanRoutes.value = updated
    }

    private val _recentPlanRoutes = MutableStateFlow(readRecentPlanRoutes())
    val recentPlanRoutes: Flow<List<String>> = _recentPlanRoutes

    fun recordRecentPlanRoute(routeKey: String) {
        if (routeKey.isBlank()) return
        val updated = (listOf(routeKey) + _recentPlanRoutes.value.filterNot { it == routeKey }).take(5)
        prefs.edit().putString("recent_plan_routes", updated.joinToString(",")).apply()
        _recentPlanRoutes.value = updated
    }

    private val _pinnedWalletIds = MutableStateFlow(readPinnedWalletIds())
    val pinnedWalletIds: Flow<Set<Long>> = _pinnedWalletIds

    fun togglePinWallet(accountId: Long) {
        val current = _pinnedWalletIds.value
        val updated = if (accountId in current) current - accountId else current + accountId
        prefs.edit().putStringSet("pinned_wallet_ids", updated.map { it.toString() }.toSet()).apply()
        _pinnedWalletIds.value = updated
    }

    private val _customBankRules = MutableStateFlow(readCustomBankRules())
    val customBankRules: Flow<List<CustomBankRule>> = _customBankRules

    fun saveCustomBankRule(rule: CustomBankRule) {
        val clean = rule.copy(
            id = rule.id.ifBlank { java.util.UUID.randomUUID().toString() },
            label = rule.label.trim().take(40),
            senderOrKeyword = rule.senderOrKeyword.trim().take(60),
            amountRegex = rule.amountRegex.trim().take(160),
            merchantRegex = rule.merchantRegex.trim().take(160)
        )
        if (clean.label.isBlank() || clean.senderOrKeyword.isBlank()) return
        val updated = (_customBankRules.value.filterNot { it.id == clean.id } + clean).takeLast(20)
        prefs.edit().putString("custom_bank_rules_json", CustomBankRuleCodec.encodeList(updated)).apply()
        _customBankRules.value = updated
    }

    fun deleteCustomBankRule(ruleId: String) {
        val updated = _customBankRules.value.filterNot { it.id == ruleId }
        prefs.edit().putString("custom_bank_rules_json", CustomBankRuleCodec.encodeList(updated)).apply()
        _customBankRules.value = updated
    }

    private val _heroDateWindow = MutableStateFlow(readHeroDateWindow())
    val heroDateWindow: Flow<HeroDateWindow> = _heroDateWindow

    fun setHeroDateWindow(window: HeroDateWindow) {
        prefs.edit().putString("hero_date_window", window.name).apply()
        _heroDateWindow.value = window
    }

    private val _appLanguage = MutableStateFlow(readAppLanguage())
    val appLanguage: Flow<AppLanguage> = _appLanguage

    fun setAppLanguage(language: AppLanguage) {
        prefs.edit().putString("app_language", language.name).apply()
        _appLanguage.value = language
    }

    private val _backupReminderSnoozeUntilEpochMs = MutableStateFlow(
        prefs.getLong("backup_reminder_snooze_until_epoch_ms", -1L).takeIf { it > 0L }
    )
    val backupReminderSnoozeUntilEpochMs: Flow<Long?> = _backupReminderSnoozeUntilEpochMs

    fun snoozeBackupReminderUntil(epochMs: Long?) {
        if (epochMs == null || epochMs <= 0L) {
            prefs.edit().remove("backup_reminder_snooze_until_epoch_ms").apply()
            _backupReminderSnoozeUntilEpochMs.value = null
        } else {
            prefs.edit().putLong("backup_reminder_snooze_until_epoch_ms", epochMs).apply()
            _backupReminderSnoozeUntilEpochMs.value = epochMs
        }
    }

    // --- Room v9 Customization Presets ---
    private val _activeLedgerId = MutableStateFlow(prefs.getLong("active_ledger_id", 1L).coerceAtLeast(1L))
    val activeLedgerId: Flow<Long> = _activeLedgerId

    fun setActiveLedgerId(ledgerId: Long) {
        val safe = ledgerId.coerceAtLeast(1L)
        prefs.edit().putLong("active_ledger_id", safe).apply()
        _activeLedgerId.value = safe
    }

    private val _moneyFormatConfig = MutableStateFlow(readMoneyFormatConfig())
    val moneyFormatConfig: Flow<MoneyFormatConfig> = _moneyFormatConfig

    fun setMoneyFormatConfig(config: MoneyFormatConfig) {
        prefs.edit()
            .putString("currency_style", config.style.name)
            .putString("number_grouping", config.grouping.name)
            .putBoolean("show_decimals", config.showDecimals)
            .apply()
        _moneyFormatConfig.value = config
    }

    private val _dateDisplayPrefs = MutableStateFlow(readDateDisplayPrefs())
    val dateDisplayPrefs: Flow<DateDisplayPrefs> = _dateDisplayPrefs

    fun setDateDisplayPrefs(value: DateDisplayPrefs) {
        prefs.edit()
            .putBoolean("show_hijri_everywhere", value.showHijriEverywhere)
            .putString("week_start_day", value.weekStartDay.name)
            .apply()
        _dateDisplayPrefs.value = value
    }

    private val _budgetCycleStartDay = MutableStateFlow(prefs.getInt("budget_cycle_start_day", 1).coerceIn(1, 28))
    val budgetCycleStartDay: Flow<Int> = _budgetCycleStartDay

    fun setBudgetCycleStartDay(day: Int) {
        val safe = day.coerceIn(1, 28)
        prefs.edit().putInt("budget_cycle_start_day", safe).apply()
        _budgetCycleStartDay.value = safe
    }

    private val _glassIntensity = MutableStateFlow(readGlassIntensity())
    val glassIntensity: Flow<GlassIntensityPreset> = _glassIntensity

    fun setGlassIntensity(preset: GlassIntensityPreset) {
        prefs.edit()
            .putString("glass_intensity", preset.name)
            .putBoolean("reduce_transparency", preset == GlassIntensityPreset.SOLID)
            .apply()
        _glassIntensity.value = preset
        _reduceTransparency.value = (preset == GlassIntensityPreset.SOLID)
    }

    private val _uiDensity = MutableStateFlow(readUiDensity())
    val uiDensity: Flow<UiDensityPreset> = _uiDensity

    fun setUiDensity(preset: UiDensityPreset) {
        prefs.edit().putString("ui_density", preset.name).apply()
        _uiDensity.value = preset
    }

    private val _fontScalePreset = MutableStateFlow(readFontScalePreset())
    val fontScalePreset: Flow<FontScalePreset> = _fontScalePreset

    fun setFontScalePreset(preset: FontScalePreset) {
        prefs.edit().putString("font_scale_preset", preset.name).apply()
        _fontScalePreset.value = preset
    }

    private val _homeQuickActions = MutableStateFlow(
        HomeQuickActionKey.decode(prefs.getString("home_quick_actions", null))
    )
    val homeQuickActions: Flow<List<HomeQuickActionKey>> = _homeQuickActions

    fun setHomeQuickActions(actions: List<HomeQuickActionKey>) {
        val safe = (actions + HomeQuickActionKey.DEFAULT_SLOTS).distinct().take(4)
        prefs.edit().putString("home_quick_actions", HomeQuickActionKey.encode(safe)).apply()
        _homeQuickActions.value = safe
    }

    private val _keypadPreset = MutableStateFlow(
        KeypadIncrementPreset.fromNameOrDefault(prefs.getString("keypad_preset", null))
    )
    val keypadPreset: Flow<KeypadIncrementPreset> = _keypadPreset

    fun setKeypadPreset(preset: KeypadIncrementPreset) {
        prefs.edit().putString("keypad_preset", preset.name).apply()
        _keypadPreset.value = preset
    }

    private val _maskedWalletIds = MutableStateFlow(readMaskedWalletIds())
    val maskedWalletIds: Flow<Set<Long>> = _maskedWalletIds

    fun toggleMaskedWallet(accountId: Long) {
        val current = _maskedWalletIds.value
        val updated = if (accountId in current) current - accountId else current + accountId
        prefs.edit().putStringSet("masked_wallet_ids", updated.map { it.toString() }.toSet()).apply()
        _maskedWalletIds.value = updated
    }

    private val _quietHoursPreset = MutableStateFlow(
        QuietHoursPreset.fromNameOrDefault(prefs.getString("quiet_hours_preset", null))
    )
    val quietHoursPreset: Flow<QuietHoursPreset> = _quietHoursPreset

    fun setQuietHoursPreset(preset: QuietHoursPreset) {
        prefs.edit().putString("quiet_hours_preset", preset.name).apply()
        _quietHoursPreset.value = preset
    }

    private val _quietHoursBypassPrayer = MutableStateFlow(prefs.getBoolean("quiet_hours_bypass_prayer", true))
    val quietHoursBypassPrayer: Flow<Boolean> = _quietHoursBypassPrayer

    fun setQuietHoursBypassPrayer(bypass: Boolean) {
        prefs.edit().putBoolean("quiet_hours_bypass_prayer", bypass).apply()
        _quietHoursBypassPrayer.value = bypass
    }

    fun isSeededV2(): Boolean = prefs.getBoolean("hisaab_seeded_v2", false)

    fun markSeededV2() {
        prefs.edit().putBoolean("hisaab_seeded_v2", true).apply()
    }

    fun isMigration1Done(): Boolean = prefs.getBoolean("hisaab_migration_1_done", false)

    fun markMigration1Done() {
        prefs.edit().putBoolean("hisaab_migration_1_done", true).apply()
    }

    fun reloadPreferencesFromStorage() {
        _privacyMode.value = prefs.getBoolean("privacy_mode", false)
        _themeMode.value = readThemeMode()
        _amoledMode.value = prefs.getBoolean("amoled_mode", true)
        _accentPreset.value = readAccentPreset()
        _reduceMotion.value = prefs.getBoolean("reduce_motion", false)
        _reduceTransparency.value = prefs.getBoolean("reduce_transparency", false)
        _useWallpaperColors.value = prefs.getBoolean("use_wallpaper_colors", false)
        _homeLayoutConfig.value = HomeDashboardConfigCodec.decode(prefs.getString("home_layout_config", null))
        _dismissedAlertIds.value = prefs.getStringSet("dismissed_alert_ids", emptySet())?.toSet() ?: emptySet()
        _lastBackupEpochMs.value = prefs.getLong("last_backup_epoch_ms", -1L).takeIf { it > 0L }
        _pinnedPlanRoutes.value = readPinnedPlanRoutes()
        _recentPlanRoutes.value = readRecentPlanRoutes()
        _pinnedWalletIds.value = readPinnedWalletIds()
        _customBankRules.value = readCustomBankRules()
        _heroDateWindow.value = readHeroDateWindow()
        _appLanguage.value = readAppLanguage()
        _backupReminderSnoozeUntilEpochMs.value =
            prefs.getLong("backup_reminder_snooze_until_epoch_ms", -1L).takeIf { it > 0L }
        _activeLedgerId.value = prefs.getLong("active_ledger_id", 1L).coerceAtLeast(1L)
        _moneyFormatConfig.value = readMoneyFormatConfig()
        _dateDisplayPrefs.value = readDateDisplayPrefs()
        _budgetCycleStartDay.value = prefs.getInt("budget_cycle_start_day", 1).coerceIn(1, 28)
        _glassIntensity.value = readGlassIntensity()
        _uiDensity.value = readUiDensity()
        _fontScalePreset.value = readFontScalePreset()
        _homeQuickActions.value = HomeQuickActionKey.decode(prefs.getString("home_quick_actions", null))
        _keypadPreset.value = KeypadIncrementPreset.fromNameOrDefault(prefs.getString("keypad_preset", null))
        _maskedWalletIds.value = readMaskedWalletIds()
        _quietHoursPreset.value = QuietHoursPreset.fromNameOrDefault(prefs.getString("quiet_hours_preset", null))
        _quietHoursBypassPrayer.value = prefs.getBoolean("quiet_hours_bypass_prayer", true)
    }

    private fun readMoneyFormatConfig(): MoneyFormatConfig {
        val style = runCatching {
            CurrencyStyle.valueOf(prefs.getString("currency_style", CurrencyStyle.SYMBOL.name) ?: CurrencyStyle.SYMBOL.name)
        }.getOrDefault(CurrencyStyle.SYMBOL)
        val grouping = runCatching {
            NumberGrouping.valueOf(prefs.getString("number_grouping", NumberGrouping.LAKH_CRORE.name) ?: NumberGrouping.LAKH_CRORE.name)
        }.getOrDefault(NumberGrouping.LAKH_CRORE)
        val showDecimals = prefs.getBoolean("show_decimals", false)
        return MoneyFormatConfig(style = style, grouping = grouping, showDecimals = showDecimals)
    }

    private fun readDateDisplayPrefs(): DateDisplayPrefs = DateDisplayPrefs(
        showHijriEverywhere = prefs.getBoolean("show_hijri_everywhere", false),
        weekStartDay = WeekStartDay.fromNameOrDefault(prefs.getString("week_start_day", null))
    )

    private fun readGlassIntensity(): GlassIntensityPreset {
        val raw = prefs.getString("glass_intensity", null)
        return if (raw != null) {
            GlassIntensityPreset.fromNameOrDefault(raw)
        } else if (prefs.getBoolean("reduce_transparency", false)) {
            GlassIntensityPreset.SOLID
        } else {
            GlassIntensityPreset.RICH
        }
    }

    private fun readUiDensity(): UiDensityPreset =
        UiDensityPreset.fromNameOrDefault(prefs.getString("ui_density", null))

    private fun readFontScalePreset(): FontScalePreset =
        FontScalePreset.fromNameOrDefault(prefs.getString("font_scale_preset", null))

    private fun readMaskedWalletIds(): Set<Long> =
        prefs.getStringSet("masked_wallet_ids", emptySet())
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            ?: emptySet()

    private fun readAppLanguage(): AppLanguage =
        AppLanguage.fromNameOrDefault(prefs.getString("app_language", AppLanguage.ENGLISH.name))

    private fun readHeroDateWindow(): HeroDateWindow = runCatching {
        HeroDateWindow.valueOf(
            prefs.getString("hero_date_window", HeroDateWindow.CALENDAR_MONTH.name)
                ?: HeroDateWindow.CALENDAR_MONTH.name
        )
    }.getOrDefault(HeroDateWindow.CALENDAR_MONTH)

    private fun readCustomBankRules(): List<CustomBankRule> =
        CustomBankRuleCodec.decodeList(prefs.getString("custom_bank_rules_json", null))

    private fun readPinnedWalletIds(): Set<Long> =
        prefs.getStringSet("pinned_wallet_ids", emptySet())
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            ?: emptySet()

    private fun readPinnedPlanRoutes(): Set<String> =
        prefs.getStringSet("pinned_plan_routes", emptySet())?.toSet() ?: emptySet()

    private fun readRecentPlanRoutes(): List<String> =
        prefs.getString("recent_plan_routes", null)
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?.take(5)
            ?: emptyList()

    private fun readThemeMode(): ThemeMode = runCatching {
        ThemeMode.valueOf(prefs.getString("theme_mode", ThemeMode.LIGHT.name) ?: ThemeMode.LIGHT.name)
    }.getOrDefault(ThemeMode.LIGHT)

    private fun readAccentPreset(): AccentPreset = runCatching {
        AccentPreset.valueOf(
            prefs.getString("accent_preset", AccentPreset.EMERALD_NOOR.name) ?: AccentPreset.EMERALD_NOOR.name
        )
    }.getOrDefault(AccentPreset.EMERALD_NOOR)
}
