package com.example.core.preferences

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

// -----------------------------------------------------------------------------
// 1. Custom Theme & Color Builder
// -----------------------------------------------------------------------------

@Immutable
data class CustomThemeOverrides(
    val enabled: Boolean = false,
    val primaryArgb: Int? = null,
    val accentArgb: Int? = null,
    val canvasArgb: Int? = null,
    val surfaceRaisedArgb: Int? = null,
    val incomeArgb: Int? = null,
    val expenseArgb: Int? = null,
    val transferArgb: Int? = null,
    val heroTopArgb: Int? = null,
    val heroBottomArgb: Int? = null,
    val heroGradientAngleDeg: Int = 135,
    val heroSheenEnabled: Boolean = true,
    val heroLatticeEnabled: Boolean = true,
    val glassOpacity: Float = 1.0f,
    val glassBorderOpacity: Float = 1.0f,
    val cardElevationScale: Float = 1.0f,
    // Separate Dark/AMOLED override slots (used when useSeparateDarkOverrides && base.isDark)
    val useSeparateDarkOverrides: Boolean = false,
    val darkPrimaryArgb: Int? = null,
    val darkAccentArgb: Int? = null,
    val darkCanvasArgb: Int? = null,
    val darkSurfaceRaisedArgb: Int? = null,
    val darkIncomeArgb: Int? = null,
    val darkExpenseArgb: Int? = null,
    val darkTransferArgb: Int? = null,
    val darkHeroTopArgb: Int? = null,
    val darkHeroBottomArgb: Int? = null,
    // Per-category color overrides keyed by lowercase trimmed category name
    val categoryColorOverrides: Map<String, Int> = emptyMap()
) {
    fun effectivePrimaryArgb(isDark: Boolean): Int? =
        if (isDark && useSeparateDarkOverrides) darkPrimaryArgb ?: primaryArgb else primaryArgb

    fun effectiveAccentArgb(isDark: Boolean): Int? =
        if (isDark && useSeparateDarkOverrides) darkAccentArgb ?: accentArgb else accentArgb

    fun effectiveCanvasArgb(isDark: Boolean): Int? =
        if (isDark && useSeparateDarkOverrides) darkCanvasArgb ?: canvasArgb else canvasArgb

    fun effectiveSurfaceRaisedArgb(isDark: Boolean): Int? =
        if (isDark && useSeparateDarkOverrides) darkSurfaceRaisedArgb ?: surfaceRaisedArgb else surfaceRaisedArgb

    fun effectiveIncomeArgb(isDark: Boolean): Int? =
        if (isDark && useSeparateDarkOverrides) darkIncomeArgb ?: incomeArgb else incomeArgb

    fun effectiveExpenseArgb(isDark: Boolean): Int? =
        if (isDark && useSeparateDarkOverrides) darkExpenseArgb ?: expenseArgb else expenseArgb

    fun effectiveTransferArgb(isDark: Boolean): Int? =
        if (isDark && useSeparateDarkOverrides) darkTransferArgb ?: transferArgb else transferArgb

    fun effectiveHeroTopArgb(isDark: Boolean): Int? =
        if (isDark && useSeparateDarkOverrides) darkHeroTopArgb ?: heroTopArgb else heroTopArgb

    fun effectiveHeroBottomArgb(isDark: Boolean): Int? =
        if (isDark && useSeparateDarkOverrides) darkHeroBottomArgb ?: heroBottomArgb else heroBottomArgb

    fun resolveCategoryColorArgb(categoryName: String?): Int? {
        if (categoryName.isNullOrBlank() || categoryColorOverrides.isEmpty()) return null
        return categoryColorOverrides[categoryName.trim().lowercase()]
    }

    fun normalized(): CustomThemeOverrides {
        val cleanCatMap = LinkedHashMap<String, Int>()
        categoryColorOverrides.entries.forEach { (k, v) ->
            val key = k.trim().lowercase().take(32)
            if (key.isNotEmpty() && cleanCatMap.size < 32) {
                cleanCatMap[key] = v
            }
        }
        return copy(
            heroGradientAngleDeg = heroGradientAngleDeg.coerceIn(0, 360),
            glassOpacity = glassOpacity.coerceIn(0.2f, 1.0f),
            glassBorderOpacity = glassBorderOpacity.coerceIn(0.0f, 1.0f),
            cardElevationScale = cardElevationScale.coerceIn(0.0f, 2.0f),
            categoryColorOverrides = cleanCatMap
        )
    }
}

object ContrastHelper {
    fun parseHexRgb(raw: String): Int? {
        val clean = raw.trim().removePrefix("#").uppercase()
        if (clean.length != 6) return null
        val rgb = clean.toLongOrNull(16) ?: return null
        return (0xFF000000L or rgb).toInt()
    }

    fun formatHexRgb(argb: Int): String =
        String.format("#%06X", 0xFFFFFF and argb)

    fun relativeLuminance(argb: Int): Double {
        fun channel(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    fun contrastRatio(fgArgb: Int, bgArgb: Int): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    fun bestOnColorArgb(bgArgb: Int): Int {
        val white = 0xFFFFFFFF.toInt()
        val dark = 0xFF151411.toInt()
        return if (contrastRatio(white, bgArgb) >= contrastRatio(dark, bgArgb)) white else dark
    }

    /**
     * Adjusts [fgArgb] toward white or black until it reaches [minRatio] contrast against [bgArgb].
     */
    fun autoFixForContrast(fgArgb: Int, bgArgb: Int, minRatio: Double = 4.5): Int {
        if (contrastRatio(fgArgb, bgArgb) >= minRatio) return fgArgb
        val bgLum = relativeLuminance(bgArgb)
        val target = if (bgLum < 0.5) 255 else 0
        val r0 = (fgArgb shr 16) and 0xFF
        val g0 = (fgArgb shr 8) and 0xFF
        val b0 = fgArgb and 0xFF
        for (step in 1..20) {
            val t = step / 20.0
            val r = (r0 + (target - r0) * t).toInt().coerceIn(0, 255)
            val g = (g0 + (target - g0) * t).toInt().coerceIn(0, 255)
            val b = (b0 + (target - b0) * t).toInt().coerceIn(0, 255)
            val candidate = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            if (contrastRatio(candidate, bgArgb) >= minRatio) return candidate
        }
        return bestOnColorArgb(bgArgb)
    }
}

// -----------------------------------------------------------------------------
// 2. Navigation Tabs, Indicator & FAB Customization
// -----------------------------------------------------------------------------

enum class NavTabKey(val defaultLabel: String) {
    HOME("Home"),
    LEDGER("Ledger"),
    KARZ("Karz"),
    PLANS("Plans"),
    ZAKAT("Zakat"),
    SETTINGS("Settings");

    companion object {
        fun fromNameOrNull(raw: String?): NavTabKey? =
            entries.firstOrNull { it.name == raw }
    }
}

@Immutable
data class TabItemConfig(
    val key: NavTabKey,
    val visible: Boolean,
    val customLabel: String = ""
) {
    fun displayLabel(): String = customLabel.trim().take(12).ifBlank { key.defaultLabel }
}

enum class NavIndicatorStyle(val label: String) {
    PILL("Pill"),
    OUTLINE("Outline"),
    UNDERLINE("Underline"),
    DOT("Dot"),
    GLOW("Glow");

    companion object {
        fun fromNameOrDefault(raw: String?): NavIndicatorStyle =
            entries.firstOrNull { it.name == raw } ?: PILL
    }
}

enum class FabVisibility(val label: String) {
    HOME_ONLY("Home Only"),
    ALL_TABS("All Tabs"),
    HIDDEN("Hidden");

    companion object {
        fun fromNameOrDefault(raw: String?): FabVisibility =
            entries.firstOrNull { it.name == raw } ?: HOME_ONLY
    }
}

enum class FabPosition(val label: String) {
    END("Right"),
    START("Left"),
    CENTER("Center");

    companion object {
        fun fromNameOrDefault(raw: String?): FabPosition =
            entries.firstOrNull { it.name == raw } ?: END
    }
}

enum class FabStyle(val label: String) {
    STANDARD("Standard"),
    COMPACT("Compact"),
    EXTENDED("Extended");

    companion object {
        fun fromNameOrDefault(raw: String?): FabStyle =
            entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class FabAction(val label: String) {
    ADD_EXPENSE("Add Expense"),
    ADD_INCOME("Add Income"),
    TRANSFER("Transfer"),
    QUICK_CALC("Calculator"),
    QUICK_MENU("Quick Menu");

    companion object {
        fun fromNameOrDefault(raw: String?): FabAction =
            entries.firstOrNull { it.name == raw } ?: ADD_EXPENSE
    }
}

@Immutable
data class NavChromeConfig(
    val tabs: List<TabItemConfig> = DEFAULT_TABS,
    val indicatorStyle: NavIndicatorStyle = NavIndicatorStyle.PILL,
    val fabVisibility: FabVisibility = FabVisibility.HOME_ONLY,
    val fabPosition: FabPosition = FabPosition.END,
    val fabStyle: FabStyle = FabStyle.STANDARD,
    val fabAction: FabAction = FabAction.ADD_EXPENSE
) {
    fun visibleTabs(): List<TabItemConfig> = normalized().tabs.filter { it.visible }

    val isSettingsHiddenFromBar: Boolean
        get() = normalized().tabs.none { it.key == NavTabKey.SETTINGS && it.visible }

    fun normalized(): NavChromeConfig {
        val seen = LinkedHashMap<NavTabKey, TabItemConfig>()
        tabs.forEach { item ->
            if (!seen.containsKey(item.key)) {
                seen[item.key] = item.copy(customLabel = item.customLabel.trim().take(12))
            }
        }
        DEFAULT_TABS.forEach { def ->
            if (!seen.containsKey(def.key)) {
                seen[def.key] = def.copy(visible = false)
            }
        }
        val list = seen.values.toMutableList()
        var visibleCount = list.count { it.visible }
        if (visibleCount < 2) {
            list.forEachIndexed { idx, item ->
                if (!item.visible && (item.key == NavTabKey.HOME || item.key == NavTabKey.SETTINGS) && visibleCount < 2) {
                    list[idx] = item.copy(visible = true)
                    visibleCount++
                }
            }
            if (visibleCount < 2) {
                for (i in list.indices) {
                    if (!list[i].visible) {
                        list[i] = list[i].copy(visible = true)
                        visibleCount++
                        if (visibleCount >= 2) break
                    }
                }
            }
        } else if (visibleCount > 5) {
            var remaining = 5
            for (i in list.indices) {
                if (list[i].visible) {
                    if (remaining > 0) remaining-- else list[i] = list[i].copy(visible = false)
                }
            }
        }
        return copy(tabs = list)
    }

    companion object {
        val DEFAULT_TABS: List<TabItemConfig> = listOf(
            TabItemConfig(NavTabKey.HOME, visible = true),
            TabItemConfig(NavTabKey.KARZ, visible = true),
            TabItemConfig(NavTabKey.PLANS, visible = true),
            TabItemConfig(NavTabKey.SETTINGS, visible = true),
            TabItemConfig(NavTabKey.LEDGER, visible = false),
            TabItemConfig(NavTabKey.ZAKAT, visible = false)
        )
    }
}

// -----------------------------------------------------------------------------
// 3. Per-Screen Customization, Headers, Transitions & Branding
// -----------------------------------------------------------------------------

enum class HeaderStyle(val label: String) {
    LEFT("Left"),
    CENTERED("Centered"),
    COMPACT("Compact");

    companion object {
        fun fromNameOrDefault(raw: String?): HeaderStyle =
            entries.firstOrNull { it.name == raw } ?: LEFT
    }
}

enum class TransitionStyle(val label: String) {
    SLIDE_FADE("Slide"),
    CROSSFADE("Fade"),
    SCALE("Scale"),
    INSTANT("Instant");

    companion object {
        fun fromNameOrDefault(raw: String?): TransitionStyle =
            entries.firstOrNull { it.name == raw } ?: SLIDE_FADE
    }
}

enum class LedgerSortPreset(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    HIGHEST_AMOUNT("Highest"),
    LOWEST_AMOUNT("Lowest");

    companion object {
        fun fromNameOrDefault(raw: String?): LedgerSortPreset =
            entries.firstOrNull { it.name == raw } ?: NEWEST
    }
}

enum class RowDensityPreset(val label: String, val verticalPaddingDp: Int) {
    COMPACT("Compact", 9),
    STANDARD("Standard", 14),
    SPACIOUS("Spacious", 18);

    companion object {
        fun fromNameOrDefault(raw: String?): RowDensityPreset =
            entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class SwipeActionPreset(val label: String) {
    DELETE("Delete"),
    EDIT("Edit"),
    DUPLICATE("Duplicate"),
    NONE("Disabled");

    companion object {
        fun fromNameOrDefault(raw: String?): SwipeActionPreset =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class KarzViewPreset(val label: String) {
    BY_PERSON("By Person"),
    BY_ENTRY("By Entry"),
    AGING("Aging");

    companion object {
        fun fromNameOrDefault(raw: String?): KarzViewPreset =
            entries.firstOrNull { it.name == raw } ?: BY_PERSON
    }
}

enum class PlansLayoutPreset(val label: String) {
    LIST("List"),
    GRID_2("2-Column"),
    COMPACT_TILES("Compact");

    companion object {
        fun fromNameOrDefault(raw: String?): PlansLayoutPreset =
            entries.firstOrNull { it.name == raw } ?: LIST
    }
}

@Immutable
data class ScreenCustomizationConfig(
    // Global header, branding, motion & continuous scale
    val headerStyle: HeaderStyle = HeaderStyle.LEFT,
    val showHeaderSubtitle: Boolean = true,
    val transitionStyle: TransitionStyle = TransitionStyle.SLIDE_FADE,
    val bookName: String = "",
    val bookSubtitle: String = "",
    val fontScaleMultiplier: Float = 1.0f,
    val amountScaleMultiplier: Float = 1.0f,
    // Home extras
    val homeShowQuickActions: Boolean = true,
    val homeShowSafeToSpend: Boolean = true,
    val homeShowHeroSparkline: Boolean = true,
    // Ledger screen
    val ledgerDefaultSort: LedgerSortPreset = LedgerSortPreset.NEWEST,
    val ledgerDefaultFilter: String = "ALL",
    val ledgerShowSummaryBar: Boolean = true,
    val ledgerRowDensity: RowDensityPreset = RowDensityPreset.STANDARD,
    val ledgerSwipeLeft: SwipeActionPreset = SwipeActionPreset.DELETE,
    val ledgerSwipeRight: SwipeActionPreset = SwipeActionPreset.EDIT,
    // Karz screen
    val karzDefaultView: KarzViewPreset = KarzViewPreset.BY_PERSON,
    val karzDefaultDirection: String = "ALL",
    val karzShowSettledSection: Boolean = true,
    val karzReminderPrefix: String = "",
    // Plans Hub
    val plansGridLayout: PlansLayoutPreset = PlansLayoutPreset.LIST,
    val plansShowPinnedStrip: Boolean = true,
    val plansShowRecentStrip: Boolean = true,
    val budgetAlertThresholdPct: Int = 80,
    // Zakat overrides
    val customGoldNisabGrams: Float? = null,
    val customSilverNisabGrams: Float? = null,
    // Add Transaction screen
    val customKeypadChips: List<Long> = DEFAULT_KEYPAD_CHIPS,
    val addShowTemplatesStrip: Boolean = true,
    val addShowTagsSection: Boolean = true,
    val addShowReceiptsSection: Boolean = true,
    val addStayAfterSave: Boolean = false
) {
    fun normalized(): ScreenCustomizationConfig {
        val cleanChips = customKeypadChips.filter { it in 1L..1_000_000L }.take(4)
        return copy(
            bookName = bookName.trim().take(28),
            bookSubtitle = bookSubtitle.trim().take(48),
            fontScaleMultiplier = fontScaleMultiplier.coerceIn(0.85f, 1.30f),
            amountScaleMultiplier = amountScaleMultiplier.coerceIn(0.85f, 1.35f),
            karzReminderPrefix = karzReminderPrefix.trim().take(80),
            budgetAlertThresholdPct = budgetAlertThresholdPct.coerceIn(50, 95),
            customGoldNisabGrams = customGoldNisabGrams?.takeIf { it in 1f..1000f },
            customSilverNisabGrams = customSilverNisabGrams?.takeIf { it in 1f..5000f },
            customKeypadChips = if (cleanChips.size == 4) cleanChips else DEFAULT_KEYPAD_CHIPS
        )
    }

    companion object {
        val DEFAULT_KEYPAD_CHIPS = listOf(100L, 500L, 1000L, 5000L)
    }
}

// -----------------------------------------------------------------------------
// 4. JSON Serialization Codec (Version-Tolerant)
// -----------------------------------------------------------------------------

object DeepCustomizationCodec {
    fun encodeThemeOverrides(v: CustomThemeOverrides): JSONObject = JSONObject().apply {
        val n = v.normalized()
        put("enabled", n.enabled)
        n.primaryArgb?.let { put("primaryArgb", it) }
        n.accentArgb?.let { put("accentArgb", it) }
        n.canvasArgb?.let { put("canvasArgb", it) }
        n.surfaceRaisedArgb?.let { put("surfaceRaisedArgb", it) }
        n.incomeArgb?.let { put("incomeArgb", it) }
        n.expenseArgb?.let { put("expenseArgb", it) }
        n.transferArgb?.let { put("transferArgb", it) }
        n.heroTopArgb?.let { put("heroTopArgb", it) }
        n.heroBottomArgb?.let { put("heroBottomArgb", it) }
        put("heroGradientAngleDeg", n.heroGradientAngleDeg)
        put("heroSheenEnabled", n.heroSheenEnabled)
        put("heroLatticeEnabled", n.heroLatticeEnabled)
        put("glassOpacity", n.glassOpacity.toDouble())
        put("glassBorderOpacity", n.glassBorderOpacity.toDouble())
        put("cardElevationScale", n.cardElevationScale.toDouble())
        put("useSeparateDarkOverrides", n.useSeparateDarkOverrides)
        n.darkPrimaryArgb?.let { put("darkPrimaryArgb", it) }
        n.darkAccentArgb?.let { put("darkAccentArgb", it) }
        n.darkCanvasArgb?.let { put("darkCanvasArgb", it) }
        n.darkSurfaceRaisedArgb?.let { put("darkSurfaceRaisedArgb", it) }
        n.darkIncomeArgb?.let { put("darkIncomeArgb", it) }
        n.darkExpenseArgb?.let { put("darkExpenseArgb", it) }
        n.darkTransferArgb?.let { put("darkTransferArgb", it) }
        n.darkHeroTopArgb?.let { put("darkHeroTopArgb", it) }
        n.darkHeroBottomArgb?.let { put("darkHeroBottomArgb", it) }
        if (n.categoryColorOverrides.isNotEmpty()) {
            put("categoryColorOverrides", JSONObject().apply {
                n.categoryColorOverrides.forEach { (k, v) -> put(k, v) }
            })
        }
    }

    fun decodeThemeOverrides(obj: JSONObject?): CustomThemeOverrides {
        if (obj == null) return CustomThemeOverrides()
        fun optIntOrNull(k: String): Int? = if (obj.has(k) && !obj.isNull(k)) obj.optInt(k) else null
        val catObj = obj.optJSONObject("categoryColorOverrides")
        val catMap = if (catObj != null) {
            buildMap {
                val keys = catObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (!catObj.isNull(key)) put(key, catObj.optInt(key))
                }
            }
        } else emptyMap()
        return CustomThemeOverrides(
            enabled = obj.optBoolean("enabled", false),
            primaryArgb = optIntOrNull("primaryArgb"),
            accentArgb = optIntOrNull("accentArgb"),
            canvasArgb = optIntOrNull("canvasArgb"),
            surfaceRaisedArgb = optIntOrNull("surfaceRaisedArgb"),
            incomeArgb = optIntOrNull("incomeArgb"),
            expenseArgb = optIntOrNull("expenseArgb"),
            transferArgb = optIntOrNull("transferArgb"),
            heroTopArgb = optIntOrNull("heroTopArgb"),
            heroBottomArgb = optIntOrNull("heroBottomArgb"),
            heroGradientAngleDeg = obj.optInt("heroGradientAngleDeg", 135),
            heroSheenEnabled = obj.optBoolean("heroSheenEnabled", true),
            heroLatticeEnabled = obj.optBoolean("heroLatticeEnabled", true),
            glassOpacity = obj.optDouble("glassOpacity", 1.0).toFloat(),
            glassBorderOpacity = obj.optDouble("glassBorderOpacity", 1.0).toFloat(),
            cardElevationScale = obj.optDouble("cardElevationScale", 1.0).toFloat(),
            useSeparateDarkOverrides = obj.optBoolean("useSeparateDarkOverrides", false),
            darkPrimaryArgb = optIntOrNull("darkPrimaryArgb"),
            darkAccentArgb = optIntOrNull("darkAccentArgb"),
            darkCanvasArgb = optIntOrNull("darkCanvasArgb"),
            darkSurfaceRaisedArgb = optIntOrNull("darkSurfaceRaisedArgb"),
            darkIncomeArgb = optIntOrNull("darkIncomeArgb"),
            darkExpenseArgb = optIntOrNull("darkExpenseArgb"),
            darkTransferArgb = optIntOrNull("darkTransferArgb"),
            darkHeroTopArgb = optIntOrNull("darkHeroTopArgb"),
            darkHeroBottomArgb = optIntOrNull("darkHeroBottomArgb"),
            categoryColorOverrides = catMap
        ).normalized()
    }

    fun encodeNavChrome(v: NavChromeConfig): JSONObject = JSONObject().apply {
        val n = v.normalized()
        val arr = JSONArray()
        n.tabs.forEach { tab ->
            arr.put(JSONObject().apply {
                put("key", tab.key.name)
                put("visible", tab.visible)
                put("customLabel", tab.customLabel)
            })
        }
        put("tabs", arr)
        put("indicatorStyle", n.indicatorStyle.name)
        put("fabVisibility", n.fabVisibility.name)
        put("fabPosition", n.fabPosition.name)
        put("fabStyle", n.fabStyle.name)
        put("fabAction", n.fabAction.name)
    }

    fun decodeNavChrome(obj: JSONObject?): NavChromeConfig {
        if (obj == null) return NavChromeConfig()
        val arr = obj.optJSONArray("tabs")
        val parsedTabs = if (arr != null) {
            buildList {
                for (i in 0 until arr.length()) {
                    val t = arr.optJSONObject(i) ?: continue
                    val key = NavTabKey.fromNameOrNull(t.optString("key")) ?: continue
                    add(
                        TabItemConfig(
                            key = key,
                            visible = t.optBoolean("visible", false),
                            customLabel = t.optString("customLabel", "")
                        )
                    )
                }
            }
        } else {
            NavChromeConfig.DEFAULT_TABS
        }
        return NavChromeConfig(
            tabs = parsedTabs,
            indicatorStyle = NavIndicatorStyle.fromNameOrDefault(obj.optString("indicatorStyle")),
            fabVisibility = FabVisibility.fromNameOrDefault(obj.optString("fabVisibility")),
            fabPosition = FabPosition.fromNameOrDefault(obj.optString("fabPosition")),
            fabStyle = FabStyle.fromNameOrDefault(obj.optString("fabStyle")),
            fabAction = FabAction.fromNameOrDefault(obj.optString("fabAction"))
        ).normalized()
    }

    fun encodeScreenConfig(v: ScreenCustomizationConfig): JSONObject = JSONObject().apply {
        val n = v.normalized()
        put("headerStyle", n.headerStyle.name)
        put("showHeaderSubtitle", n.showHeaderSubtitle)
        put("transitionStyle", n.transitionStyle.name)
        put("bookName", n.bookName)
        put("bookSubtitle", n.bookSubtitle)
        put("fontScaleMultiplier", n.fontScaleMultiplier.toDouble())
        put("amountScaleMultiplier", n.amountScaleMultiplier.toDouble())
        put("homeShowQuickActions", n.homeShowQuickActions)
        put("homeShowSafeToSpend", n.homeShowSafeToSpend)
        put("homeShowHeroSparkline", n.homeShowHeroSparkline)
        put("ledgerDefaultSort", n.ledgerDefaultSort.name)
        put("ledgerDefaultFilter", n.ledgerDefaultFilter)
        put("ledgerShowSummaryBar", n.ledgerShowSummaryBar)
        put("ledgerRowDensity", n.ledgerRowDensity.name)
        put("ledgerSwipeLeft", n.ledgerSwipeLeft.name)
        put("ledgerSwipeRight", n.ledgerSwipeRight.name)
        put("karzDefaultView", n.karzDefaultView.name)
        put("karzDefaultDirection", n.karzDefaultDirection)
        put("karzShowSettledSection", n.karzShowSettledSection)
        put("karzReminderPrefix", n.karzReminderPrefix)
        put("plansGridLayout", n.plansGridLayout.name)
        put("plansShowPinnedStrip", n.plansShowPinnedStrip)
        put("plansShowRecentStrip", n.plansShowRecentStrip)
        put("budgetAlertThresholdPct", n.budgetAlertThresholdPct)
        n.customGoldNisabGrams?.let { put("customGoldNisabGrams", it.toDouble()) }
        n.customSilverNisabGrams?.let { put("customSilverNisabGrams", it.toDouble()) }
        val chips = JSONArray()
        n.customKeypadChips.forEach { chips.put(it) }
        put("customKeypadChips", chips)
        put("addShowTemplatesStrip", n.addShowTemplatesStrip)
        put("addShowTagsSection", n.addShowTagsSection)
        put("addShowReceiptsSection", n.addShowReceiptsSection)
        put("addStayAfterSave", n.addStayAfterSave)
    }

    fun decodeScreenConfig(obj: JSONObject?): ScreenCustomizationConfig {
        if (obj == null) return ScreenCustomizationConfig()
        val chipsArr = obj.optJSONArray("customKeypadChips")
        val chips = if (chipsArr != null) {
            buildList {
                for (i in 0 until chipsArr.length()) {
                    add(chipsArr.optLong(i, 0L))
                }
            }
        } else {
            ScreenCustomizationConfig.DEFAULT_KEYPAD_CHIPS
        }
        fun optFloatOrNull(k: String): Float? =
            if (obj.has(k) && !obj.isNull(k)) obj.optDouble(k).toFloat().takeIf { it.isFinite() } else null

        return ScreenCustomizationConfig(
            headerStyle = HeaderStyle.fromNameOrDefault(obj.optString("headerStyle")),
            showHeaderSubtitle = obj.optBoolean("showHeaderSubtitle", true),
            transitionStyle = TransitionStyle.fromNameOrDefault(obj.optString("transitionStyle")),
            bookName = obj.optString("bookName", ""),
            bookSubtitle = obj.optString("bookSubtitle", ""),
            fontScaleMultiplier = obj.optDouble("fontScaleMultiplier", 1.0).toFloat(),
            amountScaleMultiplier = obj.optDouble("amountScaleMultiplier", 1.0).toFloat(),
            homeShowQuickActions = obj.optBoolean("homeShowQuickActions", true),
            homeShowSafeToSpend = obj.optBoolean("homeShowSafeToSpend", true),
            homeShowHeroSparkline = obj.optBoolean("homeShowHeroSparkline", true),
            ledgerDefaultSort = LedgerSortPreset.fromNameOrDefault(obj.optString("ledgerDefaultSort")),
            ledgerDefaultFilter = obj.optString("ledgerDefaultFilter", "ALL"),
            ledgerShowSummaryBar = obj.optBoolean("ledgerShowSummaryBar", true),
            ledgerRowDensity = RowDensityPreset.fromNameOrDefault(obj.optString("ledgerRowDensity")),
            ledgerSwipeLeft = SwipeActionPreset.fromNameOrDefault(obj.optString("ledgerSwipeLeft", SwipeActionPreset.DELETE.name)),
            ledgerSwipeRight = SwipeActionPreset.fromNameOrDefault(obj.optString("ledgerSwipeRight", SwipeActionPreset.EDIT.name)),
            karzDefaultView = KarzViewPreset.fromNameOrDefault(obj.optString("karzDefaultView")),
            karzDefaultDirection = obj.optString("karzDefaultDirection", "ALL"),
            karzShowSettledSection = obj.optBoolean("karzShowSettledSection", true),
            karzReminderPrefix = obj.optString("karzReminderPrefix", ""),
            plansGridLayout = PlansLayoutPreset.fromNameOrDefault(obj.optString("plansGridLayout")),
            plansShowPinnedStrip = obj.optBoolean("plansShowPinnedStrip", true),
            plansShowRecentStrip = obj.optBoolean("plansShowRecentStrip", true),
            budgetAlertThresholdPct = obj.optInt("budgetAlertThresholdPct", 80),
            customGoldNisabGrams = optFloatOrNull("customGoldNisabGrams"),
            customSilverNisabGrams = optFloatOrNull("customSilverNisabGrams"),
            customKeypadChips = chips,
            addShowTemplatesStrip = obj.optBoolean("addShowTemplatesStrip", true),
            addShowTagsSection = obj.optBoolean("addShowTagsSection", true),
            addShowReceiptsSection = obj.optBoolean("addShowReceiptsSection", true),
            addStayAfterSave = obj.optBoolean("addStayAfterSave", false)
        ).normalized()
    }
}
