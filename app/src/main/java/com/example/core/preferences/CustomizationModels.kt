package com.example.core.preferences

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

enum class CornerRadiusPreset(
    val label: String,
    val smallDp: Int,
    val mediumDp: Int,
    val largeDp: Int,
    val extraLargeDp: Int
) {
    SHARP("Sharp", 6, 8, 10, 12),
    BALANCED("Balanced", 14, 18, 24, 30),
    SOFT("Soft", 18, 22, 28, 34),
    PILL("Pill", 20, 26, 32, 38);

    companion object {
        fun fromNameOrDefault(raw: String?): CornerRadiusPreset =
            entries.firstOrNull { it.name == raw } ?: BALANCED
    }
}

enum class CardSurfaceStyle(val label: String) {
    HAIRLINE_GLASS("Glass"),
    ELEVATED("Elevated"),
    FLAT_MINIMAL("Flat"),
    HIGH_CONTRAST("High Contrast");

    companion object {
        fun fromNameOrDefault(raw: String?): CardSurfaceStyle =
            entries.firstOrNull { it.name == raw } ?: HAIRLINE_GLASS
    }
}

enum class BackdropStyle(val label: String) {
    AMBIENT_GLOW("Glow"),
    SOFT_GRADIENT("Gradient"),
    MINIMAL_SOLID("Minimal"),
    SUBTLE_GRID("Grid");

    companion object {
        fun fromNameOrDefault(raw: String?): BackdropStyle =
            entries.firstOrNull { it.name == raw } ?: AMBIENT_GLOW
    }
}

enum class AppFontPreset(val label: String, val subtitle: String) {
    JAKARTA_INTER("Jakarta", "Modern balanced"),
    OUTFIT_INTER("Outfit", "Geometric friendly"),
    SPACE_INTER("Space", "Crisp technical"),
    PLAYFAIR_OPENSANS("Playfair", "Editorial classic");

    companion object {
        fun fromNameOrDefault(raw: String?): AppFontPreset =
            entries.firstOrNull { it.name == raw } ?: JAKARTA_INTER
    }
}

enum class StartupTabPreset(val label: String) {
    HOME("Home"),
    LEDGER("Ledger"),
    KARZ("Karz"),
    PLANS("Plans"),
    LAST_USED("Last Used");

    companion object {
        fun fromNameOrDefault(raw: String?): StartupTabPreset =
            entries.firstOrNull { it.name == raw } ?: HOME
    }
}

enum class NavBarStyle(val label: String) {
    LABELS("Labels"),
    COMPACT_ICONS("Compact"),
    ACTIVE_ONLY("Active Only");

    companion object {
        fun fromNameOrDefault(raw: String?): NavBarStyle =
            entries.firstOrNull { it.name == raw } ?: LABELS
    }
}

enum class HeroCardStyle(val label: String) {
    BALANCE_PACE("Balance + Pace"),
    COMPACT("Compact"),
    CASHFLOW_SPLIT("Cashflow Split"),
    PRIVACY_DEFAULT("Masked");

    companion object {
        fun fromNameOrDefault(raw: String?): HeroCardStyle =
            entries.firstOrNull { it.name == raw } ?: BALANCE_PACE
    }
}

enum class GreetingStyle(val label: String) {
    SALAM("Salam"),
    DATE_HIJRI("Date & Hijri"),
    LEDGER_BOOK("Book Name"),
    MINIMAL("Minimal");

    companion object {
        fun fromNameOrDefault(raw: String?): GreetingStyle =
            entries.firstOrNull { it.name == raw } ?: SALAM
    }
}

enum class HapticStrengthPreset(val label: String) {
    OFF("Off"),
    SUBTLE("Subtle"),
    CRISP("Crisp");

    companion object {
        fun fromNameOrDefault(raw: String?): HapticStrengthPreset =
            entries.firstOrNull { it.name == raw } ?: SUBTLE
    }
}

enum class DefaultEntryMode(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer"),
    REMEMBER_LAST("Last Used");

    companion object {
        fun fromNameOrDefault(raw: String?): DefaultEntryMode =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class KeypadLayoutPreset(val label: String) {
    CALCULATOR("Calculator"),
    PHONE("Phone Pad");

    companion object {
        fun fromNameOrDefault(raw: String?): KeypadLayoutPreset =
            entries.firstOrNull { it.name == raw } ?: CALCULATOR
    }
}

enum class ZakatNisabBasis(val label: String) {
    SILVER("Silver (52.5 tola)"),
    GOLD("Gold (7.5 tola)"),
    ASK("Ask Each Time");

    companion object {
        fun fromNameOrDefault(raw: String?): ZakatNisabBasis =
            entries.firstOrNull { it.name == raw } ?: SILVER
    }
}

enum class ZakatRateBasis(val label: String, val percent: Double) {
    LUNAR_2_5("Lunar 2.5%", 2.5),
    SOLAR_2_577("Solar 2.577%", 2.577);

    companion object {
        fun fromNameOrDefault(raw: String?): ZakatRateBasis =
            entries.firstOrNull { it.name == raw } ?: LUNAR_2_5
    }
}

@Immutable
data class LedgerRowDisplayPrefs(
    val showCategoryIcons: Boolean = true,
    val showWalletBadge: Boolean = true,
    val showRelativeDates: Boolean = true,
    val showDailyTotals: Boolean = true
)

@Immutable
data class AlertCategoryPrefs(
    val budgetWarnings: Boolean = true,
    val billReminders: Boolean = true,
    val karzOverdue: Boolean = true,
    val goalPace: Boolean = true,
    val backupNudge: Boolean = true
)

@Immutable
data class ZakatDefaultsPrefs(
    val nisabBasis: ZakatNisabBasis = ZakatNisabBasis.SILVER,
    val rateBasis: ZakatRateBasis = ZakatRateBasis.LUNAR_2_5,
    val showPrayerBanner: Boolean = true
)

@Immutable
data class PrivacyExtrasPrefs(
    val privacyPeekEnabled: Boolean = true,
    val defaultShareHideDetails: Boolean = false
)

@Immutable
data class EntryWorkflowPrefs(
    val defaultEntryMode: DefaultEntryMode = DefaultEntryMode.EXPENSE,
    val keypadLayout: KeypadLayoutPreset = KeypadLayoutPreset.CALCULATOR,
    val requireCategory: Boolean = false,
    val autoFocusNote: Boolean = false
)

/**
 * Snapshot of all non-secret visual and workflow customization preferences,
 * used by built-in theme presets, saved user presets, JSON import/export, and optional backup embedding.
 */
@Immutable
data class CustomizationPresetPayload(
    val themeMode: String = "LIGHT",
    val amoledMode: Boolean = true,
    val accentPreset: String = "SOLAR_GOLD",
    val useWallpaperColors: Boolean = false,
    val glassIntensity: String = "RICH",
    val uiDensity: String = "DEFAULT",
    val fontScalePreset: String = "DEFAULT",
    val cornerRadius: String = CornerRadiusPreset.BALANCED.name,
    val cardSurfaceStyle: String = CardSurfaceStyle.HAIRLINE_GLASS.name,
    val backdropStyle: String = BackdropStyle.AMBIENT_GLOW.name,
    val fontPreset: String = AppFontPreset.JAKARTA_INTER.name,
    val monoNumerals: Boolean = false,
    val startupTab: String = StartupTabPreset.HOME.name,
    val navBarStyle: String = NavBarStyle.LABELS.name,
    val heroCardStyle: String = HeroCardStyle.BALANCE_PACE.name,
    val greetingStyle: String = GreetingStyle.SALAM.name,
    val hapticStrength: String = HapticStrengthPreset.SUBTLE.name,
    val confirmSoundsEnabled: Boolean = false,
    val defaultEntryMode: String = DefaultEntryMode.EXPENSE.name,
    val keypadLayout: String = KeypadLayoutPreset.CALCULATOR.name,
    val requireCategory: Boolean = false,
    val autoFocusNote: Boolean = false,
    val showCategoryIcons: Boolean = true,
    val showWalletBadge: Boolean = true,
    val showRelativeDates: Boolean = true,
    val showDailyTotals: Boolean = true,
    val alertBudgetWarnings: Boolean = true,
    val alertBillReminders: Boolean = true,
    val alertKarzOverdue: Boolean = true,
    val alertGoalPace: Boolean = true,
    val alertBackupNudge: Boolean = true,
    val zakatNisabBasis: String = ZakatNisabBasis.SILVER.name,
    val zakatRateBasis: String = ZakatRateBasis.LUNAR_2_5.name,
    val showPrayerBanner: Boolean = true,
    val privacyPeekEnabled: Boolean = true,
    val defaultShareHideDetails: Boolean = false,
    val reduceMotion: Boolean = false,
    val customThemeOverrides: CustomThemeOverrides = CustomThemeOverrides(),
    val navChromeConfig: NavChromeConfig = NavChromeConfig(),
    val screenCustomization: ScreenCustomizationConfig = ScreenCustomizationConfig()
)

@Immutable
data class SavedCustomizationPreset(
    val id: String,
    val name: String,
    val payload: CustomizationPresetPayload,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

object BuiltInThemePresets {
    val ALL: List<SavedCustomizationPreset> = listOf(
        SavedCustomizationPreset(
            id = "builtin_solar_classic",
            name = "Solar Classic",
            payload = CustomizationPresetPayload(
                themeMode = "LIGHT",
                accentPreset = "SOLAR_GOLD",
                glassIntensity = "RICH",
                cornerRadius = CornerRadiusPreset.BALANCED.name,
                cardSurfaceStyle = CardSurfaceStyle.HAIRLINE_GLASS.name,
                backdropStyle = BackdropStyle.AMBIENT_GLOW.name,
                fontPreset = AppFontPreset.JAKARTA_INTER.name,
                monoNumerals = false
            )
        ),
        SavedCustomizationPreset(
            id = "builtin_emerald_calm",
            name = "Emerald Calm",
            payload = CustomizationPresetPayload(
                themeMode = "LIGHT",
                accentPreset = "EMERALD_NOOR",
                glassIntensity = "SUBTLE",
                cornerRadius = CornerRadiusPreset.SOFT.name,
                cardSurfaceStyle = CardSurfaceStyle.ELEVATED.name,
                backdropStyle = BackdropStyle.SOFT_GRADIENT.name,
                fontPreset = AppFontPreset.OUTFIT_INTER.name,
                monoNumerals = false
            )
        ),
        SavedCustomizationPreset(
            id = "builtin_obsidian_focus",
            name = "Obsidian Focus",
            payload = CustomizationPresetPayload(
                themeMode = "DARK",
                amoledMode = true,
                accentPreset = "MIDNIGHT_SAPPHIRE",
                glassIntensity = "SUBTLE",
                cornerRadius = CornerRadiusPreset.SHARP.name,
                cardSurfaceStyle = CardSurfaceStyle.FLAT_MINIMAL.name,
                backdropStyle = BackdropStyle.SUBTLE_GRID.name,
                fontPreset = AppFontPreset.SPACE_INTER.name,
                monoNumerals = true
            )
        ),
        SavedCustomizationPreset(
            id = "builtin_high_contrast",
            name = "High-Contrast Reader",
            payload = CustomizationPresetPayload(
                themeMode = "LIGHT",
                accentPreset = "SLATE_INDIGO",
                glassIntensity = "SOLID",
                fontScalePreset = "LARGE",
                cornerRadius = CornerRadiusPreset.BALANCED.name,
                cardSurfaceStyle = CardSurfaceStyle.HIGH_CONTRAST.name,
                backdropStyle = BackdropStyle.MINIMAL_SOLID.name,
                fontPreset = AppFontPreset.PLAYFAIR_OPENSANS.name,
                monoNumerals = true,
                reduceMotion = true
            )
        )
    )
}

object PreferencesPresetCodec {
    const val MAX_SAVED_PRESETS = 12
    const val FORMAT_VERSION = 2

    fun toJsonObject(payload: CustomizationPresetPayload): JSONObject = JSONObject().apply {
        put("presetFormatVersion", FORMAT_VERSION)
        put("themeMode", payload.themeMode)
        put("amoledMode", payload.amoledMode)
        put("accentPreset", payload.accentPreset)
        put("useWallpaperColors", payload.useWallpaperColors)
        put("glassIntensity", payload.glassIntensity)
        put("uiDensity", payload.uiDensity)
        put("fontScalePreset", payload.fontScalePreset)
        put("cornerRadius", payload.cornerRadius)
        put("cardSurfaceStyle", payload.cardSurfaceStyle)
        put("backdropStyle", payload.backdropStyle)
        put("fontPreset", payload.fontPreset)
        put("monoNumerals", payload.monoNumerals)
        put("startupTab", payload.startupTab)
        put("navBarStyle", payload.navBarStyle)
        put("heroCardStyle", payload.heroCardStyle)
        put("greetingStyle", payload.greetingStyle)
        put("hapticStrength", payload.hapticStrength)
        put("confirmSoundsEnabled", payload.confirmSoundsEnabled)
        put("defaultEntryMode", payload.defaultEntryMode)
        put("keypadLayout", payload.keypadLayout)
        put("requireCategory", payload.requireCategory)
        put("autoFocusNote", payload.autoFocusNote)
        put("showCategoryIcons", payload.showCategoryIcons)
        put("showWalletBadge", payload.showWalletBadge)
        put("showRelativeDates", payload.showRelativeDates)
        put("showDailyTotals", payload.showDailyTotals)
        put("alertBudgetWarnings", payload.alertBudgetWarnings)
        put("alertBillReminders", payload.alertBillReminders)
        put("alertKarzOverdue", payload.alertKarzOverdue)
        put("alertGoalPace", payload.alertGoalPace)
        put("alertBackupNudge", payload.alertBackupNudge)
        put("zakatNisabBasis", payload.zakatNisabBasis)
        put("zakatRateBasis", payload.zakatRateBasis)
        put("showPrayerBanner", payload.showPrayerBanner)
        put("privacyPeekEnabled", payload.privacyPeekEnabled)
        put("defaultShareHideDetails", payload.defaultShareHideDetails)
        put("reduceMotion", payload.reduceMotion)
        put("customThemeOverrides", DeepCustomizationCodec.encodeThemeOverrides(payload.customThemeOverrides))
        put("navChromeConfig", DeepCustomizationCodec.encodeNavChrome(payload.navChromeConfig))
        put("screenCustomization", DeepCustomizationCodec.encodeScreenConfig(payload.screenCustomization))
    }

    fun fromJsonObject(obj: JSONObject): CustomizationPresetPayload {
        val def = CustomizationPresetPayload()
        return CustomizationPresetPayload(
            themeMode = obj.optString("themeMode", def.themeMode),
            amoledMode = obj.optBoolean("amoledMode", def.amoledMode),
            accentPreset = obj.optString("accentPreset", def.accentPreset),
            useWallpaperColors = obj.optBoolean("useWallpaperColors", def.useWallpaperColors),
            glassIntensity = obj.optString("glassIntensity", def.glassIntensity),
            uiDensity = obj.optString("uiDensity", def.uiDensity),
            fontScalePreset = obj.optString("fontScalePreset", def.fontScalePreset),
            cornerRadius = CornerRadiusPreset.fromNameOrDefault(obj.optString("cornerRadius", def.cornerRadius)).name,
            cardSurfaceStyle = CardSurfaceStyle.fromNameOrDefault(obj.optString("cardSurfaceStyle", def.cardSurfaceStyle)).name,
            backdropStyle = BackdropStyle.fromNameOrDefault(obj.optString("backdropStyle", def.backdropStyle)).name,
            fontPreset = AppFontPreset.fromNameOrDefault(obj.optString("fontPreset", def.fontPreset)).name,
            monoNumerals = obj.optBoolean("monoNumerals", def.monoNumerals),
            startupTab = StartupTabPreset.fromNameOrDefault(obj.optString("startupTab", def.startupTab)).name,
            navBarStyle = NavBarStyle.fromNameOrDefault(obj.optString("navBarStyle", def.navBarStyle)).name,
            heroCardStyle = HeroCardStyle.fromNameOrDefault(obj.optString("heroCardStyle", def.heroCardStyle)).name,
            greetingStyle = GreetingStyle.fromNameOrDefault(obj.optString("greetingStyle", def.greetingStyle)).name,
            hapticStrength = HapticStrengthPreset.fromNameOrDefault(obj.optString("hapticStrength", def.hapticStrength)).name,
            confirmSoundsEnabled = obj.optBoolean("confirmSoundsEnabled", def.confirmSoundsEnabled),
            defaultEntryMode = DefaultEntryMode.fromNameOrDefault(obj.optString("defaultEntryMode", def.defaultEntryMode)).name,
            keypadLayout = KeypadLayoutPreset.fromNameOrDefault(obj.optString("keypadLayout", def.keypadLayout)).name,
            requireCategory = obj.optBoolean("requireCategory", def.requireCategory),
            autoFocusNote = obj.optBoolean("autoFocusNote", def.autoFocusNote),
            showCategoryIcons = obj.optBoolean("showCategoryIcons", def.showCategoryIcons),
            showWalletBadge = obj.optBoolean("showWalletBadge", def.showWalletBadge),
            showRelativeDates = obj.optBoolean("showRelativeDates", def.showRelativeDates),
            showDailyTotals = obj.optBoolean("showDailyTotals", def.showDailyTotals),
            alertBudgetWarnings = obj.optBoolean("alertBudgetWarnings", def.alertBudgetWarnings),
            alertBillReminders = obj.optBoolean("alertBillReminders", def.alertBillReminders),
            alertKarzOverdue = obj.optBoolean("alertKarzOverdue", def.alertKarzOverdue),
            alertGoalPace = obj.optBoolean("alertGoalPace", def.alertGoalPace),
            alertBackupNudge = obj.optBoolean("alertBackupNudge", def.alertBackupNudge),
            zakatNisabBasis = ZakatNisabBasis.fromNameOrDefault(obj.optString("zakatNisabBasis", def.zakatNisabBasis)).name,
            zakatRateBasis = ZakatRateBasis.fromNameOrDefault(obj.optString("zakatRateBasis", def.zakatRateBasis)).name,
            showPrayerBanner = obj.optBoolean("showPrayerBanner", def.showPrayerBanner),
            privacyPeekEnabled = obj.optBoolean("privacyPeekEnabled", def.privacyPeekEnabled),
            defaultShareHideDetails = obj.optBoolean("defaultShareHideDetails", def.defaultShareHideDetails),
            reduceMotion = obj.optBoolean("reduceMotion", def.reduceMotion),
            customThemeOverrides = DeepCustomizationCodec.decodeThemeOverrides(obj.optJSONObject("customThemeOverrides")),
            navChromeConfig = DeepCustomizationCodec.decodeNavChrome(obj.optJSONObject("navChromeConfig")),
            screenCustomization = DeepCustomizationCodec.decodeScreenConfig(obj.optJSONObject("screenCustomization"))
        )
    }

    fun encodePayload(payload: CustomizationPresetPayload): String = toJsonObject(payload).toString()

    fun decodePayload(raw: String): Result<CustomizationPresetPayload> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "Preset JSON is empty" }
        val json = JSONObject(trimmed)
        fromJsonObject(json)
    }

    fun encodeSavedList(list: List<SavedCustomizationPreset>): String {
        val arr = JSONArray()
        list.take(MAX_SAVED_PRESETS).forEach { preset ->
            arr.put(JSONObject().apply {
                put("id", preset.id)
                put("name", preset.name.trim().take(32))
                put("createdAtEpochMs", preset.createdAtEpochMs)
                put("payload", toJsonObject(preset.payload))
            })
        }
        return arr.toString()
    }

    fun decodeSavedList(raw: String?): List<SavedCustomizationPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until minOf(arr.length(), MAX_SAVED_PRESETS)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").trim().take(32).ifBlank { "Custom Preset" }
                    val payloadObj = obj.optJSONObject("payload") ?: continue
                    add(
                        SavedCustomizationPreset(
                            id = id,
                            name = name,
                            payload = fromJsonObject(payloadObj),
                            createdAtEpochMs = obj.optLong("createdAtEpochMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
