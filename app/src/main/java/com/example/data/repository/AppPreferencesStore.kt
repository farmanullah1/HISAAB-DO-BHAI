package com.example.data.repository

import android.content.Context
import com.example.core.finance.HomeDashboardConfigCodec
import com.example.core.finance.HomeSectionItemConfig
import com.example.core.sms.CustomBankRule
import com.example.core.sms.CustomBankRuleCodec
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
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
    }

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
