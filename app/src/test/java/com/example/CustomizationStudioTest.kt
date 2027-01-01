package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.core.backup.BackupJsonValidator
import com.example.core.preferences.AppFontPreset
import com.example.core.preferences.BackdropStyle
import com.example.core.preferences.BuiltInThemePresets
import com.example.core.preferences.CardSurfaceStyle
import com.example.core.preferences.ContrastHelper
import com.example.core.preferences.CornerRadiusPreset
import com.example.core.preferences.CustomThemeOverrides
import com.example.core.preferences.CustomizationPresetPayload
import com.example.core.preferences.DeepCustomizationCodec
import com.example.core.preferences.DefaultEntryMode
import com.example.core.preferences.FabAction
import com.example.core.preferences.FabPosition
import com.example.core.preferences.FabStyle
import com.example.core.preferences.FabVisibility
import com.example.core.preferences.GreetingStyle
import com.example.core.preferences.HapticStrengthPreset
import com.example.core.preferences.HeaderStyle
import com.example.core.preferences.HeroCardStyle
import com.example.core.preferences.KarzViewPreset
import com.example.core.preferences.KeypadLayoutPreset
import com.example.core.preferences.LedgerSortPreset
import com.example.core.preferences.NavBarStyle
import com.example.core.preferences.NavChromeConfig
import com.example.core.preferences.NavIndicatorStyle
import com.example.core.preferences.NavTabKey
import com.example.core.preferences.PlansLayoutPreset
import com.example.core.preferences.PreferencesPresetCodec
import com.example.core.preferences.RowDensityPreset
import com.example.core.preferences.SavedCustomizationPreset
import com.example.core.preferences.ScreenCustomizationConfig
import com.example.core.preferences.StartupTabPreset
import com.example.core.preferences.SwipeActionPreset
import com.example.core.preferences.TabItemConfig
import com.example.core.preferences.TransitionStyle
import com.example.core.preferences.ZakatNisabBasis
import com.example.core.preferences.ZakatRateBasis
import com.example.data.repository.AppPreferencesStore
import com.example.data.repository.CustomizationPreferencesStore
import com.example.ui.theme.HisaabLight
import com.example.ui.theme.applyCustomThemeOverrides
import com.example.ui.theme.contrastRatioBetween
import com.example.ui.theme.shapesFor
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CustomizationStudioTest {

    @Test
    fun preferencesPresetCodec_roundTripsAllFields() {
        val original = CustomizationPresetPayload(
            themeMode = "DARK",
            amoledMode = false,
            accentPreset = "MIDNIGHT_SAPPHIRE",
            useWallpaperColors = true,
            glassIntensity = "SUBTLE",
            uiDensity = "COZY",
            fontScalePreset = "LARGE",
            cornerRadius = CornerRadiusPreset.SOFT.name,
            cardSurfaceStyle = CardSurfaceStyle.ELEVATED.name,
            backdropStyle = BackdropStyle.SUBTLE_GRID.name,
            fontPreset = AppFontPreset.PLAYFAIR_OPENSANS.name,
            monoNumerals = true,
            startupTab = StartupTabPreset.LEDGER.name,
            navBarStyle = NavBarStyle.ACTIVE_ONLY.name,
            heroCardStyle = HeroCardStyle.CASHFLOW_SPLIT.name,
            greetingStyle = GreetingStyle.DATE_HIJRI.name,
            hapticStrength = HapticStrengthPreset.CRISP.name,
            confirmSoundsEnabled = true,
            defaultEntryMode = DefaultEntryMode.REMEMBER_LAST.name,
            keypadLayout = KeypadLayoutPreset.PHONE.name,
            requireCategory = true,
            autoFocusNote = true,
            showCategoryIcons = false,
            showWalletBadge = false,
            showRelativeDates = false,
            showDailyTotals = false,
            alertBudgetWarnings = false,
            alertBillReminders = false,
            alertKarzOverdue = false,
            alertGoalPace = false,
            alertBackupNudge = false,
            zakatNisabBasis = ZakatNisabBasis.GOLD.name,
            zakatRateBasis = ZakatRateBasis.SOLAR_2_577.name,
            showPrayerBanner = false,
            privacyPeekEnabled = false,
            defaultShareHideDetails = true,
            reduceMotion = true
        )

        val encoded = PreferencesPresetCodec.encodePayload(original)
        val decoded = PreferencesPresetCodec.decodePayload(encoded).getOrThrow()

        assertEquals(original, decoded)
    }

    @Test
    fun preferencesPresetCodec_rejectsCorruptAndEmptyJson() {
        assertTrue(PreferencesPresetCodec.decodePayload("").isFailure)
        assertTrue(PreferencesPresetCodec.decodePayload("   ").isFailure)
        assertTrue(PreferencesPresetCodec.decodePayload("{not json").isFailure)
    }

    @Test
    fun preferencesPresetCodec_fallsBackOnUnknownEnumValues() {
        val obj = JSONObject().apply {
            put("cornerRadius", "ULTRA_ROUND_FUTURE")
            put("cardSurfaceStyle", "NEON_FUTURE")
            put("backdropStyle", "STARFIELD_FUTURE")
            put("fontPreset", "COMIC_FUTURE")
            put("startupTab", "ANALYTICS_FUTURE")
            put("navBarStyle", "FLOATING_FUTURE")
            put("heroCardStyle", "GALAXY_FUTURE")
            put("greetingStyle", "POETRY_FUTURE")
            put("hapticStrength", "MAX_FUTURE")
            put("defaultEntryMode", "SCAN_FUTURE")
            put("keypadLayout", "HEX_FUTURE")
            put("zakatNisabBasis", "PLATINUM_FUTURE")
            put("zakatRateBasis", "CUSTOM_FUTURE")
        }

        val decoded = PreferencesPresetCodec.fromJsonObject(obj)
        assertEquals(CornerRadiusPreset.BALANCED.name, decoded.cornerRadius)
        assertEquals(CardSurfaceStyle.HAIRLINE_GLASS.name, decoded.cardSurfaceStyle)
        assertEquals(BackdropStyle.AMBIENT_GLOW.name, decoded.backdropStyle)
        assertEquals(AppFontPreset.JAKARTA_INTER.name, decoded.fontPreset)
        assertEquals(StartupTabPreset.HOME.name, decoded.startupTab)
        assertEquals(NavBarStyle.LABELS.name, decoded.navBarStyle)
        assertEquals(HeroCardStyle.BALANCE_PACE.name, decoded.heroCardStyle)
        assertEquals(GreetingStyle.SALAM.name, decoded.greetingStyle)
        assertEquals(HapticStrengthPreset.SUBTLE.name, decoded.hapticStrength)
        assertEquals(DefaultEntryMode.EXPENSE.name, decoded.defaultEntryMode)
        assertEquals(KeypadLayoutPreset.CALCULATOR.name, decoded.keypadLayout)
        assertEquals(ZakatNisabBasis.SILVER.name, decoded.zakatNisabBasis)
        assertEquals(ZakatRateBasis.LUNAR_2_5.name, decoded.zakatRateBasis)
    }

    @Test
    fun preferencesPresetCodec_capsSavedPresetsAtTwelve() {
        val fourteenPresets = (1..14).map { i ->
            SavedCustomizationPreset(
                id = "preset_$i",
                name = "Preset $i",
                payload = CustomizationPresetPayload()
            )
        }
        val encoded = PreferencesPresetCodec.encodeSavedList(fourteenPresets)
        val decoded = PreferencesPresetCodec.decodeSavedList(encoded)

        assertEquals(12, PreferencesPresetCodec.MAX_SAVED_PRESETS)
        assertEquals(PreferencesPresetCodec.MAX_SAVED_PRESETS, decoded.size)
        assertEquals("preset_1", decoded.first().id)
        assertEquals("preset_12", decoded.last().id)
    }

    @Test
    fun builtInThemePresets_hasFourUniqueValidPresets() {
        val all = BuiltInThemePresets.ALL
        assertEquals(4, all.size)
        assertEquals(4, all.map { it.id }.toSet().size)
        assertTrue(all.all { it.name.isNotBlank() })
    }

    @Test
    fun shapesFor_progressesRadiiAcrossPresets() {
        val sharp = shapesFor(CornerRadiusPreset.SHARP)
        val balanced = shapesFor(CornerRadiusPreset.BALANCED)
        val soft = shapesFor(CornerRadiusPreset.SOFT)
        val pill = shapesFor(CornerRadiusPreset.PILL)

        assertTrue(CornerRadiusPreset.SHARP.mediumDp < CornerRadiusPreset.BALANCED.mediumDp)
        assertTrue(CornerRadiusPreset.BALANCED.mediumDp < CornerRadiusPreset.SOFT.mediumDp)
        assertTrue(CornerRadiusPreset.SOFT.mediumDp < CornerRadiusPreset.PILL.mediumDp)
        assertEquals(sharp.small, shapesFor(CornerRadiusPreset.SHARP).small)
        assertEquals(balanced.medium, shapesFor(CornerRadiusPreset.BALANCED).medium)
        assertEquals(soft.large, shapesFor(CornerRadiusPreset.SOFT).large)
        assertEquals(pill.extraLarge, shapesFor(CornerRadiusPreset.PILL).extraLarge)
    }

    @Test
    fun zakatRateBasis_exposesExactPercentages() {
        assertEquals(2.5, ZakatRateBasis.LUNAR_2_5.percent, 0.0001)
        assertEquals(2.577, ZakatRateBasis.SOLAR_2_577.percent, 0.0001)
    }

    @Test
    fun customizationPreferencesStore_saveApplyDeleteAndReset() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val appPrefs = AppPreferencesStore(context)
        val store = CustomizationPreferencesStore(context, appPrefs)

        store.resetAllCustomizations()
        store.setCornerRadius(CornerRadiusPreset.PILL)
        store.setMonoNumerals(true)
        store.setConfirmSoundsEnabled(true)
        store.setNavBarStyle(NavBarStyle.COMPACT_ICONS)

        val saved = store.saveCurrentAsPreset("Night Study")
        assertEquals(1, store.savedPresets.first().size)
        assertEquals("Night Study", saved.name)

        store.resetAllCustomizations()
        assertEquals(CornerRadiusPreset.BALANCED, store.cornerRadius.first())
        assertFalse(store.monoNumerals.first())
        assertFalse(store.confirmSoundsEnabled.first())
        assertEquals(NavBarStyle.LABELS, store.navBarStyle.first())

        store.applyPayload(saved.payload)
        assertEquals(CornerRadiusPreset.PILL, store.cornerRadius.first())
        assertTrue(store.monoNumerals.first())
        assertTrue(store.confirmSoundsEnabled.first())
        assertEquals(NavBarStyle.COMPACT_ICONS, store.navBarStyle.first())

        store.deleteSavedPreset(saved.id)
        assertTrue(store.savedPresets.first().isEmpty())
    }

    @Test
    fun backupJsonValidator_acceptsOptionalPreferencesKeyAtSchemaV11() {
        val root = JSONObject().apply {
            put("schemaVersion", 11)
            put("exportedAtEpochMs", 1_700_000_000_000L)
            put("preferences", PreferencesPresetCodec.toJsonObject(CustomizationPresetPayload(monoNumerals = true)))
            put("accounts", JSONArray())
            put("categories", JSONArray())
            put("transactions", JSONArray())
            put("people", JSONArray())
            put("debts", JSONArray())
            put("debtRepayments", JSONArray())
            put("budgets", JSONArray())
            put("goals", JSONArray())
            put("recurringRules", JSONArray())
            put("zakatCalculations", JSONArray())
            put("billSplitGroups", JSONArray())
            put("billSplitMembers", JSONArray())
            put("billSplitExpenses", JSONArray())
            put("billSplitShares", JSONArray())
            put("txnTemplates", JSONArray())
            put("transactionReceipts", JSONArray())
            put("kametiCircles", JSONArray())
            put("kametiMembers", JSONArray())
            put("kametiContributions", JSONArray())
            put("kametiPayouts", JSONArray())
            put("incomeAllocationRules", JSONArray())
            put("transactionSplits", JSONArray())
            put("categorizationRules", JSONArray())
            put("physicalAssets", JSONArray())
            put("subscriptionPriceLogs", JSONArray())
        }

        // Should not throw for schema v11 with optional preferences payload.
        BackupJsonValidator.validate(root)
        assertTrue(BackupJsonValidator.ALLOWED_TOP_LEVEL_KEYS.contains("preferences"))
    }

    @Test
    fun contrastHelper_parsesFormatsAndFixesContrast() {
        val parsed = ContrastHelper.parseHexRgb("#1A2B3C")
        assertEquals(0xFF1A2B3C.toInt(), parsed)
        assertEquals("#1A2B3C", ContrastHelper.formatHexRgb(parsed!!))
        assertEquals(0xFF00AAFF.toInt(), ContrastHelper.parseHexRgb("00aaff"))
        assertEquals(null, ContrastHelper.parseHexRgb("#12"))
        assertEquals(null, ContrastHelper.parseHexRgb("ZZZZZZ"))

        val blackWhite = ContrastHelper.contrastRatio(0xFF000000.toInt(), 0xFFFFFFFF.toInt())
        assertTrue(blackWhite >= 20.9)

        val lowFg = 0xFFCCCCCC.toInt()
        val whiteBg = 0xFFFFFFFF.toInt()
        assertTrue(ContrastHelper.contrastRatio(lowFg, whiteBg) < 4.5)
        val fixed = ContrastHelper.autoFixForContrast(lowFg, whiteBg, minRatio = 4.5)
        assertTrue(ContrastHelper.contrastRatio(fixed, whiteBg) >= 4.5)
    }

    @Test
    fun navChromeConfig_normalizedEnforcesBoundsDedupsAndTrimsLabels() {
        val tooMany = NavChromeConfig(
            tabs = listOf(
                TabItemConfig(NavTabKey.HOME, visible = true, customLabel = "  SuperLongHomeLabel "),
                TabItemConfig(NavTabKey.HOME, visible = false, customLabel = "Duplicate"),
                TabItemConfig(NavTabKey.KARZ, visible = true),
                TabItemConfig(NavTabKey.PLANS, visible = true),
                TabItemConfig(NavTabKey.LEDGER, visible = true),
                TabItemConfig(NavTabKey.ZAKAT, visible = true),
                TabItemConfig(NavTabKey.SETTINGS, visible = true)
            )
        ).normalized()
        assertEquals(5, tooMany.visibleTabs().size)
        assertEquals(NavTabKey.entries.size, tooMany.tabs.size)
        assertEquals(12, tooMany.tabs.first { it.key == NavTabKey.HOME }.customLabel.length)
        assertTrue(tooMany.isSettingsHiddenFromBar)

        val tooFew = NavChromeConfig(
            tabs = listOf(TabItemConfig(NavTabKey.KARZ, visible = true))
        ).normalized()
        assertEquals(2, tooFew.visibleTabs().size)
        assertTrue(tooFew.isSettingsHiddenFromBar)
    }

    @Test
    fun screenCustomizationConfig_normalizedClampsScalesAndChips() {
        val normalized = ScreenCustomizationConfig(
            bookName = "   " + "A".repeat(40),
            bookSubtitle = "B".repeat(60),
            fontScaleMultiplier = 2.5f,
            amountScaleMultiplier = 0.2f,
            budgetAlertThresholdPct = 15,
            customGoldNisabGrams = 9999f,
            customSilverNisabGrams = 0.5f,
            customKeypadChips = listOf(100L, -5L, 200L)
        ).normalized()

        assertEquals(28, normalized.bookName.length)
        assertEquals(48, normalized.bookSubtitle.length)
        assertEquals(1.30f, normalized.fontScaleMultiplier, 0.001f)
        assertEquals(0.85f, normalized.amountScaleMultiplier, 0.001f)
        assertEquals(50, normalized.budgetAlertThresholdPct)
        assertEquals(null, normalized.customGoldNisabGrams)
        assertEquals(null, normalized.customSilverNisabGrams)
        assertEquals(ScreenCustomizationConfig.DEFAULT_KEYPAD_CHIPS, normalized.customKeypadChips)
    }

    @Test
    fun deepCustomizationCodec_roundTripsAllV2Objects() {
        val theme = CustomThemeOverrides(
            enabled = true,
            primaryArgb = 0xFF0F766E.toInt(),
            accentArgb = 0xFFD97706.toInt(),
            canvasArgb = 0xFFF8FAFC.toInt(),
            heroGradientAngleDeg = 135,
            heroSheenEnabled = false,
            heroLatticeEnabled = false,
            glassOpacity = 0.8f,
            glassBorderOpacity = 1.2f,
            cardElevationScale = 1.5f
        )
        assertEquals(theme.normalized(), DeepCustomizationCodec.decodeThemeOverrides(DeepCustomizationCodec.encodeThemeOverrides(theme)))

        val nav = NavChromeConfig(
            tabs = listOf(
                TabItemConfig(NavTabKey.LEDGER, visible = true, customLabel = "Book"),
                TabItemConfig(NavTabKey.HOME, visible = true, customLabel = "Main"),
                TabItemConfig(NavTabKey.SETTINGS, visible = true),
                TabItemConfig(NavTabKey.KARZ, visible = false),
                TabItemConfig(NavTabKey.PLANS, visible = false),
                TabItemConfig(NavTabKey.ZAKAT, visible = false)
            ),
            indicatorStyle = NavIndicatorStyle.GLOW,
            fabVisibility = FabVisibility.ALL_TABS,
            fabPosition = FabPosition.CENTER,
            fabStyle = FabStyle.EXTENDED,
            fabAction = FabAction.QUICK_MENU
        )
        assertEquals(nav.normalized(), DeepCustomizationCodec.decodeNavChrome(DeepCustomizationCodec.encodeNavChrome(nav)))

        val screen = ScreenCustomizationConfig(
            headerStyle = HeaderStyle.CENTERED,
            showHeaderSubtitle = false,
            transitionStyle = TransitionStyle.SCALE,
            bookName = "Family Ledger",
            bookSubtitle = "Lahore Home",
            fontScaleMultiplier = 1.1f,
            amountScaleMultiplier = 1.15f,
            homeShowQuickActions = false,
            homeShowSafeToSpend = false,
            homeShowHeroSparkline = false,
            ledgerDefaultSort = LedgerSortPreset.HIGHEST_AMOUNT,
            ledgerDefaultFilter = "EXPENSE",
            ledgerShowSummaryBar = false,
            ledgerRowDensity = RowDensityPreset.COMPACT,
            ledgerSwipeLeft = SwipeActionPreset.EDIT,
            ledgerSwipeRight = SwipeActionPreset.DUPLICATE,
            karzDefaultView = KarzViewPreset.AGING,
            karzDefaultDirection = "I_TOOK",
            karzShowSettledSection = false,
            karzReminderPrefix = "Assalam-o-Alaikum",
            plansGridLayout = PlansLayoutPreset.COMPACT_TILES,
            plansShowPinnedStrip = false,
            plansShowRecentStrip = false,
            budgetAlertThresholdPct = 90,
            customGoldNisabGrams = 87.48f,
            customSilverNisabGrams = 612.36f,
            customKeypadChips = listOf(50L, 250L, 750L, 2500L),
            addShowTemplatesStrip = false,
            addShowTagsSection = false,
            addShowReceiptsSection = false,
            addStayAfterSave = true
        )
        assertEquals(screen.normalized(), DeepCustomizationCodec.decodeScreenConfig(DeepCustomizationCodec.encodeScreenConfig(screen)))
    }

    @Test
    fun preferencesPresetCodec_v2RoundTripsNestedAndLoadsLegacyV1Json() {
        val v2Payload = CustomizationPresetPayload(
            customThemeOverrides = CustomThemeOverrides(enabled = true, primaryArgb = 0xFF1D4ED8.toInt()),
            navChromeConfig = NavChromeConfig(indicatorStyle = NavIndicatorStyle.UNDERLINE),
            screenCustomization = ScreenCustomizationConfig(bookName = "Office Cash", budgetAlertThresholdPct = 75)
        )
        val encoded = PreferencesPresetCodec.encodePayload(v2Payload)
        val decoded = PreferencesPresetCodec.decodePayload(encoded).getOrThrow()
        assertEquals(v2Payload, decoded)

        // Legacy v1 payload without V2 nested keys should deserialize with safe defaults.
        val legacyV1 = JSONObject().apply {
            put("themeMode", "DARK")
            put("monoNumerals", true)
        }
        val legacyDecoded = PreferencesPresetCodec.fromJsonObject(legacyV1)
        assertEquals("DARK", legacyDecoded.themeMode)
        assertTrue(legacyDecoded.monoNumerals)
        assertEquals(CustomThemeOverrides(), legacyDecoded.customThemeOverrides)
        assertEquals(NavChromeConfig().normalized(), legacyDecoded.navChromeConfig.normalized())
        assertEquals(ScreenCustomizationConfig(), legacyDecoded.screenCustomization)
    }

    @Test
    fun applyCustomThemeOverrides_respectsEnabledFlagAndDerivesReadableOnPrimary() {
        val base = HisaabLight
        val disabled = applyCustomThemeOverrides(
            base,
            CustomThemeOverrides(enabled = false, primaryArgb = 0xFF112233.toInt())
        )
        assertEquals(base, disabled)

        val brightYellow = 0xFFFFEE58.toInt()
        val enabled = applyCustomThemeOverrides(
            base,
            CustomThemeOverrides(enabled = true, primaryArgb = brightYellow)
        )
        assertEquals(Color(brightYellow), enabled.primary)
        assertTrue(contrastRatioBetween(enabled.onPrimary, enabled.primary) >= 4.5)
    }

    @Test
    fun budgetPaceCalculator_honorsCustomApproachingThresholdAndClamps() {
        val cat = com.example.data.model.CategoryEntity(
            id = 1L,
            name = "Groceries",
            type = com.example.data.model.CategoryType.EXPENSE,
            iconKey = "groceries",
            colorHex = "#0F766E"
        )
        val item = com.example.data.model.BudgetProgressItem(
            category = cat,
            spentPaisa = 60_000L,
            limitPaisa = 100_000L
        )
        val defaultPace = com.example.core.finance.BudgetPaceCalculator.calculate(listOf(item))
        assertEquals(com.example.core.finance.BudgetAlertStatus.ON_TRACK, defaultPace.overallStatus)

        val strictPace = com.example.core.finance.BudgetPaceCalculator.calculate(
            listOf(item),
            approachingThresholdPct = 55
        )
        assertEquals(com.example.core.finance.BudgetAlertStatus.APPROACHING, strictPace.overallStatus)

        val clampedLow = com.example.core.finance.BudgetPaceCalculator.calculate(
            listOf(item.copy(spentPaisa = 49_000L)),
            approachingThresholdPct = 10
        )
        assertEquals(com.example.core.finance.BudgetAlertStatus.ON_TRACK, clampedLow.overallStatus)
    }

    @Test
    fun customThemeOverrides_roundTripsSeparateDarkAndCategoryColorsAndNormalizesKeys() {
        val raw = CustomThemeOverrides(
            enabled = true,
            useSeparateDarkOverrides = true,
            primaryArgb = 0xFF157F56.toInt(),
            darkPrimaryArgb = 0xFF32B583.toInt(),
            heroTopArgb = 0xFF176B4B.toInt(),
            darkHeroTopArgb = 0xFF0A2E20.toInt(),
            categoryColorOverrides = mapOf("  Groceries  " to 0xFFD97706.toInt(), "" to 0xFF000000.toInt())
        )
        val encoded = com.example.core.preferences.DeepCustomizationCodec.encodeThemeOverrides(raw)
        val decoded = com.example.core.preferences.DeepCustomizationCodec.decodeThemeOverrides(encoded)

        assertTrue(decoded.useSeparateDarkOverrides)
        assertEquals(0xFF157F56.toInt(), decoded.primaryArgb)
        assertEquals(0xFF32B583.toInt(), decoded.darkPrimaryArgb)
        assertEquals(0xFFD97706.toInt(), decoded.resolveCategoryColorArgb("groceries"))
        assertEquals(0xFFD97706.toInt(), decoded.resolveCategoryColorArgb("GROCERIES"))
        org.junit.Assert.assertNull(decoded.resolveCategoryColorArgb("unknown"))
        assertEquals(1, decoded.categoryColorOverrides.size)
    }

    @Test
    fun applyCustomThemeOverrides_usesDarkPaletteOnlyWhenEnabledAndDark() {
        val overrides = CustomThemeOverrides(
            enabled = true,
            useSeparateDarkOverrides = true,
            primaryArgb = 0xFF157F56.toInt(),
            darkPrimaryArgb = 0xFF32B583.toInt()
        )
        val lightResult = applyCustomThemeOverrides(HisaabLight, overrides)
        val darkResult = applyCustomThemeOverrides(com.example.ui.theme.HisaabDark, overrides)
        assertEquals(Color(0xFF157F56.toInt()), lightResult.primary)
        assertEquals(Color(0xFF32B583.toInt()), darkResult.primary)

        val sharedDark = applyCustomThemeOverrides(
            com.example.ui.theme.HisaabDark,
            overrides.copy(useSeparateDarkOverrides = false)
        )
        assertEquals(Color(0xFF157F56.toInt()), sharedDark.primary)
    }

    @Test
    fun resolveCategoryColor_respectsEnabledFlagAndCaseInsensitiveLookup() {
        val fallback = Color(0xFF123456.toInt())
        val custom = 0xFFBE185D.toInt()
        val overrides = CustomThemeOverrides(
            enabled = true,
            categoryColorOverrides = mapOf("Dining" to custom)
        ).normalized()

        assertEquals(Color(custom), com.example.ui.theme.resolveCategoryColor("dining", fallback, overrides))
        assertEquals(fallback, com.example.ui.theme.resolveCategoryColor("dining", fallback, overrides.copy(enabled = false)))
        assertEquals(fallback, com.example.ui.theme.resolveCategoryColor("Travel", fallback, overrides))
    }

    @Test
    fun zakatSummaryCsvExporter_writesHeadersSortsDescendingAndRespectsPrivacy() {
        val points = listOf(
            com.example.core.zakat.ZakatYearComparisonPoint(
                year = 2025,
                calculationId = 1L,
                standard = "SILVER",
                eligibleWealthPaisa = 500_000_00L,
                nisabThresholdPaisa = 150_000_00L,
                zakatPayablePaisa = 12_500_00L,
                zakatPaidPaisa = 10_000_00L,
                nisabReached = true
            ),
            com.example.core.zakat.ZakatYearComparisonPoint(
                year = 2026,
                calculationId = 2L,
                standard = "GOLD",
                eligibleWealthPaisa = 800_000_00L,
                nisabThresholdPaisa = 2_000_000_00L,
                zakatPayablePaisa = 0L,
                zakatPaidPaisa = 0L,
                nisabReached = false
            )
        )
        val fullCsv = com.example.core.export.ZakatSummaryCsvExporter.buildCsv(points, includeAmounts = true)
        assertTrue(fullCsv.contains("year,standard,nisab_reached,eligible_wealth_pkr,nisab_threshold_pkr,zakat_payable_pkr,zakat_paid_pkr,remaining_pkr"))
        assertTrue(fullCsv.indexOf("2026,GOLD,NO") < fullCsv.indexOf("2025,SILVER,YES"))
        assertTrue(fullCsv.contains("2500.00"))

        val maskedCsv = com.example.core.export.ZakatSummaryCsvExporter.buildCsv(points, includeAmounts = false)
        assertTrue(maskedCsv.contains("HIDDEN"))
        assertFalse(maskedCsv.contains("12500.00"))
    }
}
