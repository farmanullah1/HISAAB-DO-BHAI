package com.example.data.repository

import android.content.Context
import androidx.core.content.edit
import com.example.core.preferences.AlertCategoryPrefs
import com.example.core.preferences.AppFontPreset
import com.example.core.preferences.BackdropStyle
import com.example.core.preferences.CardSurfaceStyle
import com.example.core.preferences.CornerRadiusPreset
import com.example.core.preferences.CustomizationPresetPayload
import com.example.core.preferences.DefaultEntryMode
import com.example.core.preferences.EntryWorkflowPrefs
import com.example.core.preferences.GreetingStyle
import com.example.core.preferences.HapticStrengthPreset
import com.example.core.preferences.HeroCardStyle
import com.example.core.preferences.KeypadLayoutPreset
import com.example.core.preferences.LedgerRowDisplayPrefs
import com.example.core.preferences.NavBarStyle
import com.example.core.preferences.PreferencesPresetCodec
import com.example.core.preferences.PrivacyExtrasPrefs
import com.example.core.preferences.SavedCustomizationPreset
import com.example.core.preferences.StartupTabPreset
import com.example.core.preferences.ZakatDefaultsPrefs
import com.example.core.preferences.ZakatNisabBasis
import com.example.core.preferences.ZakatRateBasis
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.FontScalePreset
import com.example.ui.theme.GlassIntensityPreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.UiDensityPreset
import com.example.core.preferences.CustomThemeOverrides
import com.example.core.preferences.DeepCustomizationCodec
import com.example.core.preferences.NavChromeConfig
import com.example.core.preferences.ScreenCustomizationConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject
import java.util.UUID

/**
 * Focused preferences delegate for the Customization Studio:
 * visual geometry/typography, navigation/startup defaults, haptics/sounds,
 * entry workflow, ledger row display, alert categories, Zakat defaults,
 * privacy extras, and saved/portable presets.
 */
internal class CustomizationPreferencesStore(
    context: Context,
    private val appPreferencesStore: AppPreferencesStore
) {
    private val prefs = context.applicationContext
        .getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE)

    private val _cornerRadius = MutableStateFlow(readCornerRadius())
    val cornerRadius: Flow<CornerRadiusPreset> = _cornerRadius

    fun setCornerRadius(preset: CornerRadiusPreset) {
        prefs.edit { putString("studio_corner_radius", preset.name) }
        _cornerRadius.value = preset
    }

    private val _cardSurfaceStyle = MutableStateFlow(readCardSurfaceStyle())
    val cardSurfaceStyle: Flow<CardSurfaceStyle> = _cardSurfaceStyle

    fun setCardSurfaceStyle(style: CardSurfaceStyle) {
        prefs.edit { putString("studio_card_surface_style", style.name) }
        _cardSurfaceStyle.value = style
    }

    private val _backdropStyle = MutableStateFlow(readBackdropStyle())
    val backdropStyle: Flow<BackdropStyle> = _backdropStyle

    fun setBackdropStyle(style: BackdropStyle) {
        prefs.edit { putString("studio_backdrop_style", style.name) }
        _backdropStyle.value = style
    }

    private val _fontPreset = MutableStateFlow(readFontPreset())
    val fontPreset: Flow<AppFontPreset> = _fontPreset

    fun setFontPreset(preset: AppFontPreset) {
        prefs.edit { putString("studio_font_preset", preset.name) }
        _fontPreset.value = preset
    }

    private val _monoNumerals = MutableStateFlow(prefs.getBoolean("studio_mono_numerals", false))
    val monoNumerals: Flow<Boolean> = _monoNumerals

    fun setMonoNumerals(enabled: Boolean) {
        prefs.edit { putBoolean("studio_mono_numerals", enabled) }
        _monoNumerals.value = enabled
    }

    private val _startupTab = MutableStateFlow(readStartupTab())
    val startupTab: Flow<StartupTabPreset> = _startupTab

    fun setStartupTab(preset: StartupTabPreset) {
        prefs.edit { putString("studio_startup_tab", preset.name) }
        _startupTab.value = preset
    }

    private val _lastVisitedTab = MutableStateFlow(prefs.getString("studio_last_visited_tab", "HOME") ?: "HOME")
    val lastVisitedTab: Flow<String> = _lastVisitedTab

    fun recordVisitedTab(tabKey: String) {
        if (tabKey.isNotBlank()) {
            prefs.edit { putString("studio_last_visited_tab", tabKey) }
            _lastVisitedTab.value = tabKey
        }
    }

    private val _navBarStyle = MutableStateFlow(readNavBarStyle())
    val navBarStyle: Flow<NavBarStyle> = _navBarStyle

    fun setNavBarStyle(style: NavBarStyle) {
        prefs.edit { putString("studio_nav_bar_style", style.name) }
        _navBarStyle.value = style
    }

    private val _heroCardStyle = MutableStateFlow(readHeroCardStyle())
    val heroCardStyle: Flow<HeroCardStyle> = _heroCardStyle

    fun setHeroCardStyle(style: HeroCardStyle) {
        prefs.edit { putString("studio_hero_card_style", style.name) }
        _heroCardStyle.value = style
    }

    private val _greetingStyle = MutableStateFlow(readGreetingStyle())
    val greetingStyle: Flow<GreetingStyle> = _greetingStyle

    fun setGreetingStyle(style: GreetingStyle) {
        prefs.edit { putString("studio_greeting_style", style.name) }
        _greetingStyle.value = style
    }

    private val _hapticStrength = MutableStateFlow(readHapticStrength())
    val hapticStrength: Flow<HapticStrengthPreset> = _hapticStrength

    fun setHapticStrength(preset: HapticStrengthPreset) {
        prefs.edit { putString("studio_haptic_strength", preset.name) }
        _hapticStrength.value = preset
    }

    private val _confirmSoundsEnabled = MutableStateFlow(prefs.getBoolean("studio_confirm_sounds", false))
    val confirmSoundsEnabled: Flow<Boolean> = _confirmSoundsEnabled

    fun setConfirmSoundsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("studio_confirm_sounds", enabled) }
        _confirmSoundsEnabled.value = enabled
    }

    private val _entryWorkflowPrefs = MutableStateFlow(readEntryWorkflowPrefs())
    val entryWorkflowPrefs: Flow<EntryWorkflowPrefs> = _entryWorkflowPrefs

    fun setEntryWorkflowPrefs(value: EntryWorkflowPrefs) {
        prefs.edit {
            putString("studio_default_entry_mode", value.defaultEntryMode.name)
            putString("studio_keypad_layout", value.keypadLayout.name)
            putBoolean("studio_require_category", value.requireCategory)
            putBoolean("studio_auto_focus_note", value.autoFocusNote)
        }
        _entryWorkflowPrefs.value = value
    }

    private val _ledgerRowPrefs = MutableStateFlow(readLedgerRowPrefs())
    val ledgerRowPrefs: Flow<LedgerRowDisplayPrefs> = _ledgerRowPrefs

    fun setLedgerRowPrefs(value: LedgerRowDisplayPrefs) {
        prefs.edit {
            putBoolean("studio_row_category_icons", value.showCategoryIcons)
            putBoolean("studio_row_wallet_badge", value.showWalletBadge)
            putBoolean("studio_row_relative_dates", value.showRelativeDates)
            putBoolean("studio_row_daily_totals", value.showDailyTotals)
        }
        _ledgerRowPrefs.value = value
    }

    private val _alertCategoryPrefs = MutableStateFlow(readAlertCategoryPrefs())
    val alertCategoryPrefs: Flow<AlertCategoryPrefs> = _alertCategoryPrefs

    fun setAlertCategoryPrefs(value: AlertCategoryPrefs) {
        prefs.edit {
            putBoolean("studio_alert_budget", value.budgetWarnings)
            putBoolean("studio_alert_bills", value.billReminders)
            putBoolean("studio_alert_karz", value.karzOverdue)
            putBoolean("studio_alert_goals", value.goalPace)
            putBoolean("studio_alert_backup", value.backupNudge)
        }
        _alertCategoryPrefs.value = value
    }

    private val _zakatDefaults = MutableStateFlow(readZakatDefaults())
    val zakatDefaults: Flow<ZakatDefaultsPrefs> = _zakatDefaults

    fun setZakatDefaults(value: ZakatDefaultsPrefs) {
        prefs.edit {
            putString("studio_zakat_nisab", value.nisabBasis.name)
            putString("studio_zakat_rate", value.rateBasis.name)
            putBoolean("studio_show_prayer_banner", value.showPrayerBanner)
        }
        _zakatDefaults.value = value
    }

    private val _privacyExtras = MutableStateFlow(readPrivacyExtras())
    val privacyExtras: Flow<PrivacyExtrasPrefs> = _privacyExtras

    fun setPrivacyExtras(value: PrivacyExtrasPrefs) {
        prefs.edit {
            putBoolean("studio_privacy_peek", value.privacyPeekEnabled)
            putBoolean("studio_share_hide_details", value.defaultShareHideDetails)
        }
        _privacyExtras.value = value
    }

    private val _includePrefsInBackup = MutableStateFlow(prefs.getBoolean("studio_include_prefs_in_backup", true))
    val includePrefsInBackup: Flow<Boolean> = _includePrefsInBackup

    fun setIncludePrefsInBackup(enabled: Boolean) {
        prefs.edit { putBoolean("studio_include_prefs_in_backup", enabled) }
        _includePrefsInBackup.value = enabled
    }

    private val _customThemeOverrides = MutableStateFlow(readCustomThemeOverrides())
    val customThemeOverrides: Flow<CustomThemeOverrides> = _customThemeOverrides

    fun setCustomThemeOverrides(value: CustomThemeOverrides) {
        val clean = value.normalized()
        prefs.edit { putString("studio_custom_theme_json", DeepCustomizationCodec.encodeThemeOverrides(clean).toString()) }
        _customThemeOverrides.value = clean
    }

    private val _navChromeConfig = MutableStateFlow(readNavChromeConfig())
    val navChromeConfig: Flow<NavChromeConfig> = _navChromeConfig

    fun setNavChromeConfig(value: NavChromeConfig) {
        val clean = value.normalized()
        prefs.edit { putString("studio_nav_chrome_json", DeepCustomizationCodec.encodeNavChrome(clean).toString()) }
        _navChromeConfig.value = clean
    }

    private val _screenCustomization = MutableStateFlow(readScreenCustomization())
    val screenCustomization: Flow<ScreenCustomizationConfig> = _screenCustomization

    fun setScreenCustomization(value: ScreenCustomizationConfig) {
        val clean = value.normalized()
        prefs.edit { putString("studio_screen_config_json", DeepCustomizationCodec.encodeScreenConfig(clean).toString()) }
        _screenCustomization.value = clean
    }

    private val _savedPresets = MutableStateFlow(
        PreferencesPresetCodec.decodeSavedList(prefs.getString("studio_saved_presets_json", null))
    )
    val savedPresets: Flow<List<SavedCustomizationPreset>> = _savedPresets

    fun saveCurrentAsPreset(name: String): SavedCustomizationPreset {
        val cleanName = name.trim().take(32).ifBlank { "My Preset" }
        val preset = SavedCustomizationPreset(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            payload = buildCurrentPayload(),
            createdAtEpochMs = System.currentTimeMillis()
        )
        val updated = (listOf(preset) + _savedPresets.value).take(PreferencesPresetCodec.MAX_SAVED_PRESETS)
        prefs.edit { putString("studio_saved_presets_json", PreferencesPresetCodec.encodeSavedList(updated)) }
        _savedPresets.value = updated
        return preset
    }

    fun deleteSavedPreset(id: String) {
        val updated = _savedPresets.value.filterNot { it.id == id }
        prefs.edit { putString("studio_saved_presets_json", PreferencesPresetCodec.encodeSavedList(updated)) }
        _savedPresets.value = updated
    }

    fun buildCurrentPayload(): CustomizationPresetPayload {
        val entry = _entryWorkflowPrefs.value
        val row = _ledgerRowPrefs.value
        val alerts = _alertCategoryPrefs.value
        val zakat = _zakatDefaults.value
        val privacy = _privacyExtras.value
        return CustomizationPresetPayload(
            themeMode = prefs.getString("theme_mode", ThemeMode.LIGHT.name) ?: ThemeMode.LIGHT.name,
            amoledMode = prefs.getBoolean("amoled_mode", true),
            accentPreset = prefs.getString("accent_preset", AccentPreset.SOLAR_GOLD.name) ?: AccentPreset.SOLAR_GOLD.name,
            useWallpaperColors = prefs.getBoolean("use_wallpaper_colors", false),
            glassIntensity = prefs.getString("glass_intensity", GlassIntensityPreset.RICH.name) ?: GlassIntensityPreset.RICH.name,
            uiDensity = prefs.getString("ui_density", UiDensityPreset.DEFAULT.name) ?: UiDensityPreset.DEFAULT.name,
            fontScalePreset = prefs.getString("font_scale_preset", FontScalePreset.DEFAULT.name) ?: FontScalePreset.DEFAULT.name,
            cornerRadius = _cornerRadius.value.name,
            cardSurfaceStyle = _cardSurfaceStyle.value.name,
            backdropStyle = _backdropStyle.value.name,
            fontPreset = _fontPreset.value.name,
            monoNumerals = _monoNumerals.value,
            startupTab = _startupTab.value.name,
            navBarStyle = _navBarStyle.value.name,
            heroCardStyle = _heroCardStyle.value.name,
            greetingStyle = _greetingStyle.value.name,
            hapticStrength = _hapticStrength.value.name,
            confirmSoundsEnabled = _confirmSoundsEnabled.value,
            defaultEntryMode = entry.defaultEntryMode.name,
            keypadLayout = entry.keypadLayout.name,
            requireCategory = entry.requireCategory,
            autoFocusNote = entry.autoFocusNote,
            showCategoryIcons = row.showCategoryIcons,
            showWalletBadge = row.showWalletBadge,
            showRelativeDates = row.showRelativeDates,
            showDailyTotals = row.showDailyTotals,
            alertBudgetWarnings = alerts.budgetWarnings,
            alertBillReminders = alerts.billReminders,
            alertKarzOverdue = alerts.karzOverdue,
            alertGoalPace = alerts.goalPace,
            alertBackupNudge = alerts.backupNudge,
            zakatNisabBasis = zakat.nisabBasis.name,
            zakatRateBasis = zakat.rateBasis.name,
            showPrayerBanner = zakat.showPrayerBanner,
            privacyPeekEnabled = privacy.privacyPeekEnabled,
            defaultShareHideDetails = privacy.defaultShareHideDetails,
            reduceMotion = prefs.getBoolean("reduce_motion", false),
            customThemeOverrides = _customThemeOverrides.value,
            navChromeConfig = _navChromeConfig.value,
            screenCustomization = _screenCustomization.value
        )
    }

    fun applyPayload(payload: CustomizationPresetPayload) {
        val mode = runCatching { ThemeMode.valueOf(payload.themeMode) }.getOrDefault(ThemeMode.LIGHT)
        val accent = runCatching { AccentPreset.valueOf(payload.accentPreset) }.getOrDefault(AccentPreset.SOLAR_GOLD)
        val glass = GlassIntensityPreset.fromNameOrDefault(payload.glassIntensity)
        val density = UiDensityPreset.fromNameOrDefault(payload.uiDensity)
        val fontScale = FontScalePreset.fromNameOrDefault(payload.fontScalePreset)

        appPreferencesStore.setThemeMode(mode)
        appPreferencesStore.setAmoledMode(payload.amoledMode)
        appPreferencesStore.setAccentPreset(accent)
        appPreferencesStore.setUseWallpaperColors(payload.useWallpaperColors)
        appPreferencesStore.setGlassIntensity(glass)
        appPreferencesStore.setUiDensity(density)
        appPreferencesStore.setFontScalePreset(fontScale)
        appPreferencesStore.setReduceMotion(payload.reduceMotion)

        setCornerRadius(CornerRadiusPreset.fromNameOrDefault(payload.cornerRadius))
        setCardSurfaceStyle(CardSurfaceStyle.fromNameOrDefault(payload.cardSurfaceStyle))
        setBackdropStyle(BackdropStyle.fromNameOrDefault(payload.backdropStyle))
        setFontPreset(AppFontPreset.fromNameOrDefault(payload.fontPreset))
        setMonoNumerals(payload.monoNumerals)
        setStartupTab(StartupTabPreset.fromNameOrDefault(payload.startupTab))
        setNavBarStyle(NavBarStyle.fromNameOrDefault(payload.navBarStyle))
        setHeroCardStyle(HeroCardStyle.fromNameOrDefault(payload.heroCardStyle))
        setGreetingStyle(GreetingStyle.fromNameOrDefault(payload.greetingStyle))
        setHapticStrength(HapticStrengthPreset.fromNameOrDefault(payload.hapticStrength))
        setConfirmSoundsEnabled(payload.confirmSoundsEnabled)
        setEntryWorkflowPrefs(
            EntryWorkflowPrefs(
                defaultEntryMode = DefaultEntryMode.fromNameOrDefault(payload.defaultEntryMode),
                keypadLayout = KeypadLayoutPreset.fromNameOrDefault(payload.keypadLayout),
                requireCategory = payload.requireCategory,
                autoFocusNote = payload.autoFocusNote
            )
        )
        setLedgerRowPrefs(
            LedgerRowDisplayPrefs(
                showCategoryIcons = payload.showCategoryIcons,
                showWalletBadge = payload.showWalletBadge,
                showRelativeDates = payload.showRelativeDates,
                showDailyTotals = payload.showDailyTotals
            )
        )
        setAlertCategoryPrefs(
            AlertCategoryPrefs(
                budgetWarnings = payload.alertBudgetWarnings,
                billReminders = payload.alertBillReminders,
                karzOverdue = payload.alertKarzOverdue,
                goalPace = payload.alertGoalPace,
                backupNudge = payload.alertBackupNudge
            )
        )
        setZakatDefaults(
            ZakatDefaultsPrefs(
                nisabBasis = ZakatNisabBasis.fromNameOrDefault(payload.zakatNisabBasis),
                rateBasis = ZakatRateBasis.fromNameOrDefault(payload.zakatRateBasis),
                showPrayerBanner = payload.showPrayerBanner
            )
        )
        setPrivacyExtras(
            PrivacyExtrasPrefs(
                privacyPeekEnabled = payload.privacyPeekEnabled,
                defaultShareHideDetails = payload.defaultShareHideDetails
            )
        )
        setCustomThemeOverrides(payload.customThemeOverrides)
        setNavChromeConfig(payload.navChromeConfig)
        setScreenCustomization(payload.screenCustomization)
    }

    fun resetAllCustomizations() {
        applyPayload(CustomizationPresetPayload())
        appPreferencesStore.resetHomeLayoutConfig()
    }

    fun reloadFromStorage() {
        _cornerRadius.value = readCornerRadius()
        _cardSurfaceStyle.value = readCardSurfaceStyle()
        _backdropStyle.value = readBackdropStyle()
        _fontPreset.value = readFontPreset()
        _monoNumerals.value = prefs.getBoolean("studio_mono_numerals", false)
        _startupTab.value = readStartupTab()
        _lastVisitedTab.value = prefs.getString("studio_last_visited_tab", "HOME") ?: "HOME"
        _navBarStyle.value = readNavBarStyle()
        _heroCardStyle.value = readHeroCardStyle()
        _greetingStyle.value = readGreetingStyle()
        _hapticStrength.value = readHapticStrength()
        _confirmSoundsEnabled.value = prefs.getBoolean("studio_confirm_sounds", false)
        _entryWorkflowPrefs.value = readEntryWorkflowPrefs()
        _ledgerRowPrefs.value = readLedgerRowPrefs()
        _alertCategoryPrefs.value = readAlertCategoryPrefs()
        _zakatDefaults.value = readZakatDefaults()
        _privacyExtras.value = readPrivacyExtras()
        _includePrefsInBackup.value = prefs.getBoolean("studio_include_prefs_in_backup", true)
        _customThemeOverrides.value = readCustomThemeOverrides()
        _navChromeConfig.value = readNavChromeConfig()
        _screenCustomization.value = readScreenCustomization()
        _savedPresets.value = PreferencesPresetCodec.decodeSavedList(prefs.getString("studio_saved_presets_json", null))
    }

    private fun readCornerRadius() = CornerRadiusPreset.fromNameOrDefault(prefs.getString("studio_corner_radius", null))
    private fun readCardSurfaceStyle() = CardSurfaceStyle.fromNameOrDefault(prefs.getString("studio_card_surface_style", null))
    private fun readBackdropStyle() = BackdropStyle.fromNameOrDefault(prefs.getString("studio_backdrop_style", null))
    private fun readFontPreset() = AppFontPreset.fromNameOrDefault(prefs.getString("studio_font_preset", null))
    private fun readStartupTab() = StartupTabPreset.fromNameOrDefault(prefs.getString("studio_startup_tab", null))
    private fun readNavBarStyle() = NavBarStyle.fromNameOrDefault(prefs.getString("studio_nav_bar_style", null))
    private fun readHeroCardStyle() = HeroCardStyle.fromNameOrDefault(prefs.getString("studio_hero_card_style", null))
    private fun readGreetingStyle() = GreetingStyle.fromNameOrDefault(prefs.getString("studio_greeting_style", null))
    private fun readHapticStrength() = HapticStrengthPreset.fromNameOrDefault(prefs.getString("studio_haptic_strength", null))

    private fun readEntryWorkflowPrefs() = EntryWorkflowPrefs(
        defaultEntryMode = DefaultEntryMode.fromNameOrDefault(prefs.getString("studio_default_entry_mode", null)),
        keypadLayout = KeypadLayoutPreset.fromNameOrDefault(prefs.getString("studio_keypad_layout", null)),
        requireCategory = prefs.getBoolean("studio_require_category", false),
        autoFocusNote = prefs.getBoolean("studio_auto_focus_note", false)
    )

    private fun readLedgerRowPrefs() = LedgerRowDisplayPrefs(
        showCategoryIcons = prefs.getBoolean("studio_row_category_icons", true),
        showWalletBadge = prefs.getBoolean("studio_row_wallet_badge", true),
        showRelativeDates = prefs.getBoolean("studio_row_relative_dates", true),
        showDailyTotals = prefs.getBoolean("studio_row_daily_totals", true)
    )

    private fun readAlertCategoryPrefs() = AlertCategoryPrefs(
        budgetWarnings = prefs.getBoolean("studio_alert_budget", true),
        billReminders = prefs.getBoolean("studio_alert_bills", true),
        karzOverdue = prefs.getBoolean("studio_alert_karz", true),
        goalPace = prefs.getBoolean("studio_alert_goals", true),
        backupNudge = prefs.getBoolean("studio_alert_backup", true)
    )

    private fun readZakatDefaults() = ZakatDefaultsPrefs(
        nisabBasis = ZakatNisabBasis.fromNameOrDefault(prefs.getString("studio_zakat_nisab", null)),
        rateBasis = ZakatRateBasis.fromNameOrDefault(prefs.getString("studio_zakat_rate", null)),
        showPrayerBanner = prefs.getBoolean("studio_show_prayer_banner", true)
    )

    private fun readPrivacyExtras() = PrivacyExtrasPrefs(
        privacyPeekEnabled = prefs.getBoolean("studio_privacy_peek", true),
        defaultShareHideDetails = prefs.getBoolean("studio_share_hide_details", false)
    )

    private fun readCustomThemeOverrides(): CustomThemeOverrides {
        val raw = prefs.getString("studio_custom_theme_json", null) ?: return CustomThemeOverrides()
        return runCatching { DeepCustomizationCodec.decodeThemeOverrides(JSONObject(raw)) }
            .getOrDefault(CustomThemeOverrides())
    }

    private fun readNavChromeConfig(): NavChromeConfig {
        val raw = prefs.getString("studio_nav_chrome_json", null) ?: return NavChromeConfig()
        return runCatching { DeepCustomizationCodec.decodeNavChrome(JSONObject(raw)) }
            .getOrDefault(NavChromeConfig())
    }

    private fun readScreenCustomization(): ScreenCustomizationConfig {
        val raw = prefs.getString("studio_screen_config_json", null) ?: return ScreenCustomizationConfig()
        return runCatching { DeepCustomizationCodec.decodeScreenConfig(JSONObject(raw)) }
            .getOrDefault(ScreenCustomizationConfig())
    }
}
