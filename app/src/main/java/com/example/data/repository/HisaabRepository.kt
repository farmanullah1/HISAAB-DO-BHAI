package com.example.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import com.example.core.backup.BackupRestoreSummary
import com.example.core.backup.BackupVerificationReport
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.BudgetProgressItem
import com.example.data.model.CategoryBudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategorySpendingItem
import com.example.data.model.CategoryType
import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.data.model.ContributionStatus
import com.example.data.model.DebtDirection
import com.example.data.model.DebtWithDetails
import com.example.data.model.FxRateSnapshotEntity
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.KarzInstallmentEntity
import com.example.data.model.KarzSummary
import com.example.data.model.MonthlySummary
import com.example.data.model.NeedEntity
import com.example.data.model.PendingRecurringItem
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.ReservedAmountEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.model.ZakatCalculationEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.io.File

class HisaabRepository(
    context: Context,
    private val dao: HisaabDao,
    private val database: HisaabDatabase? = null
) {
    private val context: Context = context.applicationContext

    private val db: HisaabDatabase by lazy {
        database ?: runCatching {
            val field = dao.javaClass.getDeclaredField("__db")
            field.isAccessible = true
            field.get(dao) as? HisaabDatabase
        }.getOrNull() ?: HisaabDatabase.getInstance(this.context)
    }

    private val preferencesStore = AppPreferencesStore(this.context)
    private val customizationStore = CustomizationPreferencesStore(this.context, preferencesStore)
    private val transactionLedgerRepository = TransactionLedgerRepository(this.context, dao) { db }
    private val karzLedgerRepository = KarzLedgerRepository(dao) { db }
    private val kametiZakatRepository = KametiZakatRepository(dao) { db }
    private val goalsNeedsRepository = GoalsNeedsRepository(dao) { db }
    private val hisaabBackupRepository = HisaabBackupRepository(
        context = this.context,
        dao = dao,
        dbProvider = { db },
        onExportPreferences = {
            val prefs = this.context.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE)
            if (prefs.getBoolean("studio_include_prefs_in_backup", true)) {
                com.example.core.preferences.PreferencesPresetCodec.toJsonObject(
                    customizationStore.buildCurrentPayload()
                )
            } else null
        },
        onRestorePreferences = { prefsObj ->
            val payload = com.example.core.preferences.PreferencesPresetCodec.fromJsonObject(prefsObj)
            customizationStore.applyPayload(payload)
            reloadAllPreferences()
        },
        onPreferencesReloadNeeded = { reloadAllPreferences() },
        onBackupExported = { markBackupCompleted() }
    )
    private val v9FeaturesRepository = V9FeaturesRepository(dao) { db }
    private val seedMutex = Mutex()
    private val accountManagementRepository = AccountManagementRepository(dao, { db }, seedMutex)
    private val recurringBudgetRepository = RecurringBudgetRepository(dao, { db }, preferencesStore.activeLedgerId)
    val physicalAssetsRepository = PhysicalAssetsRepository(dao)
    val subscriptionLogRepository = SubscriptionLogRepository(dao)
    private val seedHelper = HisaabSeedHelper(
        context = this.context,
        dao = dao,
        dbProvider = { db },
        preferencesStore = preferencesStore,
        seedMutex = seedMutex,
        onCheckRecurring = { recurringBudgetRepository.checkAndGenerateRecurringOccurrences() }
    )

    val transactionRepository: TransactionRepository get() = transactionLedgerRepository
    val debtRepository: DebtRepository get() = karzLedgerRepository
    val kametiRepository: KametiRepository get() = kametiZakatRepository
    val backupRepository: BackupRepository get() = hisaabBackupRepository
    val v9Features: V9FeaturesRepository get() = v9FeaturesRepository

    val privacyMode: Flow<Boolean> = preferencesStore.privacyMode
    fun setPrivacyMode(enabled: Boolean) = preferencesStore.setPrivacyMode(enabled)

    val themeMode: Flow<com.example.ui.theme.ThemeMode> = preferencesStore.themeMode
    fun setThemeMode(mode: com.example.ui.theme.ThemeMode) = preferencesStore.setThemeMode(mode)

    val amoledMode: Flow<Boolean> = preferencesStore.amoledMode
    fun setAmoledMode(enabled: Boolean) = preferencesStore.setAmoledMode(enabled)

    val accentPreset: Flow<com.example.ui.theme.AccentPreset> = preferencesStore.accentPreset
    fun setAccentPreset(preset: com.example.ui.theme.AccentPreset) = preferencesStore.setAccentPreset(preset)

    val heroDateWindow: Flow<com.example.core.finance.HeroDateWindow> = preferencesStore.heroDateWindow
    fun setHeroDateWindow(window: com.example.core.finance.HeroDateWindow) = preferencesStore.setHeroDateWindow(window)

    val appLanguage: Flow<com.example.core.i18n.AppLanguage> = preferencesStore.appLanguage
    fun setAppLanguage(language: com.example.core.i18n.AppLanguage) = preferencesStore.setAppLanguage(language)

    val activeLedgerId: Flow<Long> = preferencesStore.activeLedgerId
    fun setActiveLedgerId(ledgerId: Long) = preferencesStore.setActiveLedgerId(ledgerId)

    val moneyFormatConfig: Flow<com.example.core.money.MoneyFormatConfig> = preferencesStore.moneyFormatConfig
    fun setMoneyFormatConfig(config: com.example.core.money.MoneyFormatConfig) = preferencesStore.setMoneyFormatConfig(config)

    val dateDisplayPrefs: Flow<com.example.core.i18n.DateDisplayPrefs> = preferencesStore.dateDisplayPrefs
    fun setDateDisplayPrefs(value: com.example.core.i18n.DateDisplayPrefs) = preferencesStore.setDateDisplayPrefs(value)

    val budgetCycleStartDay: Flow<Int> = preferencesStore.budgetCycleStartDay
    fun setBudgetCycleStartDay(day: Int) = preferencesStore.setBudgetCycleStartDay(day)

    val glassIntensity: Flow<com.example.ui.theme.GlassIntensityPreset> = preferencesStore.glassIntensity
    fun setGlassIntensity(preset: com.example.ui.theme.GlassIntensityPreset) = preferencesStore.setGlassIntensity(preset)

    val uiDensity: Flow<com.example.ui.theme.UiDensityPreset> = preferencesStore.uiDensity
    fun setUiDensity(preset: com.example.ui.theme.UiDensityPreset) = preferencesStore.setUiDensity(preset)

    val fontScalePreset: Flow<com.example.ui.theme.FontScalePreset> = preferencesStore.fontScalePreset
    fun setFontScalePreset(preset: com.example.ui.theme.FontScalePreset) = preferencesStore.setFontScalePreset(preset)

    val homeQuickActions: Flow<List<com.example.core.finance.HomeQuickActionKey>> = preferencesStore.homeQuickActions
    fun setHomeQuickActions(actions: List<com.example.core.finance.HomeQuickActionKey>) = preferencesStore.setHomeQuickActions(actions)

    val keypadPreset: Flow<com.example.core.finance.KeypadIncrementPreset> = preferencesStore.keypadPreset
    fun setKeypadPreset(preset: com.example.core.finance.KeypadIncrementPreset) = preferencesStore.setKeypadPreset(preset)

    val maskedWalletIds: Flow<Set<Long>> = preferencesStore.maskedWalletIds
    fun toggleMaskedWallet(accountId: Long) = preferencesStore.toggleMaskedWallet(accountId)

    val quietHoursPreset: Flow<com.example.core.finance.QuietHoursPreset> = preferencesStore.quietHoursPreset
    fun setQuietHoursPreset(preset: com.example.core.finance.QuietHoursPreset) = preferencesStore.setQuietHoursPreset(preset)

    val quietHoursBypassPrayer: Flow<Boolean> = preferencesStore.quietHoursBypassPrayer
    fun setQuietHoursBypassPrayer(bypass: Boolean) = preferencesStore.setQuietHoursBypassPrayer(bypass)

    // --- Customization Studio ---
    val cornerRadius: Flow<com.example.core.preferences.CornerRadiusPreset> = customizationStore.cornerRadius
    fun setCornerRadius(preset: com.example.core.preferences.CornerRadiusPreset) = customizationStore.setCornerRadius(preset)

    val cardSurfaceStyle: Flow<com.example.core.preferences.CardSurfaceStyle> = customizationStore.cardSurfaceStyle
    fun setCardSurfaceStyle(style: com.example.core.preferences.CardSurfaceStyle) = customizationStore.setCardSurfaceStyle(style)

    val backdropStyle: Flow<com.example.core.preferences.BackdropStyle> = customizationStore.backdropStyle
    fun setBackdropStyle(style: com.example.core.preferences.BackdropStyle) = customizationStore.setBackdropStyle(style)

    val fontPreset: Flow<com.example.core.preferences.AppFontPreset> = customizationStore.fontPreset
    fun setFontPreset(preset: com.example.core.preferences.AppFontPreset) = customizationStore.setFontPreset(preset)

    val monoNumerals: Flow<Boolean> = customizationStore.monoNumerals
    fun setMonoNumerals(enabled: Boolean) = customizationStore.setMonoNumerals(enabled)

    val startupTab: Flow<com.example.core.preferences.StartupTabPreset> = customizationStore.startupTab
    fun setStartupTab(preset: com.example.core.preferences.StartupTabPreset) = customizationStore.setStartupTab(preset)

    val lastVisitedTab: Flow<String> = customizationStore.lastVisitedTab
    fun recordVisitedTab(tabKey: String) = customizationStore.recordVisitedTab(tabKey)

    val navBarStyle: Flow<com.example.core.preferences.NavBarStyle> = customizationStore.navBarStyle
    fun setNavBarStyle(style: com.example.core.preferences.NavBarStyle) = customizationStore.setNavBarStyle(style)

    val heroCardStyle: Flow<com.example.core.preferences.HeroCardStyle> = customizationStore.heroCardStyle
    fun setHeroCardStyle(style: com.example.core.preferences.HeroCardStyle) = customizationStore.setHeroCardStyle(style)

    val greetingStyle: Flow<com.example.core.preferences.GreetingStyle> = customizationStore.greetingStyle
    fun setGreetingStyle(style: com.example.core.preferences.GreetingStyle) = customizationStore.setGreetingStyle(style)

    val hapticStrength: Flow<com.example.core.preferences.HapticStrengthPreset> = customizationStore.hapticStrength
    fun setHapticStrength(preset: com.example.core.preferences.HapticStrengthPreset) = customizationStore.setHapticStrength(preset)

    val confirmSoundsEnabled: Flow<Boolean> = customizationStore.confirmSoundsEnabled
    fun setConfirmSoundsEnabled(enabled: Boolean) = customizationStore.setConfirmSoundsEnabled(enabled)

    val entryWorkflowPrefs: Flow<com.example.core.preferences.EntryWorkflowPrefs> = customizationStore.entryWorkflowPrefs
    fun setEntryWorkflowPrefs(value: com.example.core.preferences.EntryWorkflowPrefs) = customizationStore.setEntryWorkflowPrefs(value)

    val ledgerRowPrefs: Flow<com.example.core.preferences.LedgerRowDisplayPrefs> = customizationStore.ledgerRowPrefs
    fun setLedgerRowPrefs(value: com.example.core.preferences.LedgerRowDisplayPrefs) = customizationStore.setLedgerRowPrefs(value)

    val alertCategoryPrefs: Flow<com.example.core.preferences.AlertCategoryPrefs> = customizationStore.alertCategoryPrefs
    fun setAlertCategoryPrefs(value: com.example.core.preferences.AlertCategoryPrefs) = customizationStore.setAlertCategoryPrefs(value)

    val zakatDefaults: Flow<com.example.core.preferences.ZakatDefaultsPrefs> = customizationStore.zakatDefaults
    fun setZakatDefaults(value: com.example.core.preferences.ZakatDefaultsPrefs) = customizationStore.setZakatDefaults(value)

    val privacyExtras: Flow<com.example.core.preferences.PrivacyExtrasPrefs> = customizationStore.privacyExtras
    fun setPrivacyExtras(value: com.example.core.preferences.PrivacyExtrasPrefs) = customizationStore.setPrivacyExtras(value)

    val includePrefsInBackup: Flow<Boolean> = customizationStore.includePrefsInBackup
    fun setIncludePrefsInBackup(enabled: Boolean) = customizationStore.setIncludePrefsInBackup(enabled)

    val savedCustomizationPresets: Flow<List<com.example.core.preferences.SavedCustomizationPreset>> = customizationStore.savedPresets
    fun saveCurrentAsPreset(name: String) = customizationStore.saveCurrentAsPreset(name)
    fun deleteSavedPreset(id: String) = customizationStore.deleteSavedPreset(id)
    fun exportCustomizationPresetJson(): String =
        com.example.core.preferences.PreferencesPresetCodec.encodePayload(customizationStore.buildCurrentPayload())
    fun importCustomizationPresetJson(raw: String): Result<com.example.core.preferences.CustomizationPresetPayload> =
        com.example.core.preferences.PreferencesPresetCodec.decodePayload(raw).onSuccess { customizationStore.applyPayload(it) }
    fun applyCustomizationPayload(payload: com.example.core.preferences.CustomizationPresetPayload) =
        customizationStore.applyPayload(payload)
    fun resetAllCustomizations() = customizationStore.resetAllCustomizations()
    val customThemeOverrides: Flow<com.example.core.preferences.CustomThemeOverrides> = customizationStore.customThemeOverrides
    fun setCustomThemeOverrides(value: com.example.core.preferences.CustomThemeOverrides) = customizationStore.setCustomThemeOverrides(value)
    val navChromeConfig: Flow<com.example.core.preferences.NavChromeConfig> = customizationStore.navChromeConfig
    fun setNavChromeConfig(value: com.example.core.preferences.NavChromeConfig) = customizationStore.setNavChromeConfig(value)
    val screenCustomization: Flow<com.example.core.preferences.ScreenCustomizationConfig> = customizationStore.screenCustomization
    fun setScreenCustomization(value: com.example.core.preferences.ScreenCustomizationConfig) = customizationStore.setScreenCustomization(value)
    fun reloadAllPreferences() {
        preferencesStore.reloadPreferencesFromStorage()
        customizationStore.reloadFromStorage()
    }

    val activeLedgerBooks = v9FeaturesRepository.activeLedgerBooks
    val allLedgerBooks = v9FeaturesRepository.allLedgerBooks
    val paydayRules = v9FeaturesRepository.paydayRules
    val qadaLogs = v9FeaturesRepository.qadaLogs
    val ramadanPlans = v9FeaturesRepository.ramadanPlans
    val ramadanDailyLogs = v9FeaturesRepository.ramadanDailyLogs
    val csvMappingProfiles = v9FeaturesRepository.csvMappingProfiles
    val allReceipts = v9FeaturesRepository.allReceipts
    val allReceiptServiceLogs = v9FeaturesRepository.allReceiptServiceLogs
    val forecastScenarios = v9FeaturesRepository.forecastScenarios
    val fxRateSnapshots: Flow<List<FxRateSnapshotEntity>> = v9FeaturesRepository.fxRateSnapshots
    val snoozedPaydayMonthKeys: Flow<Set<String>> = preferencesStore.snoozedPaydayMonthKeys
    fun snoozePaydayRuleForMonth(ruleId: Long, monthKey: String) =
        preferencesStore.snoozePaydayRuleForMonth(ruleId, monthKey)
    val csvDriftThresholdPercent: Flow<Int> = preferencesStore.csvDriftThresholdPercent
    fun setCsvDriftThresholdPercent(percent: Int) =
        preferencesStore.setCsvDriftThresholdPercent(percent)
    val categoryDriftThresholds: Flow<Map<Long, Int>> = preferencesStore.categoryDriftThresholds
    fun setCategoryDriftThreshold(categoryId: Long, percent: Int?) =
        preferencesStore.setCategoryDriftThreshold(categoryId, percent)
    val rememberLedgerFilters: Flow<Boolean> = preferencesStore.rememberLedgerFilters
    fun setRememberLedgerFilters(enabled: Boolean) = preferencesStore.setRememberLedgerFilters(enabled)
    fun getLastLedgerDateWindow(): String = preferencesStore.getLastLedgerDateWindow()
    fun setLastLedgerDateWindow(name: String) = preferencesStore.setLastLedgerDateWindow(name)
    fun getLastLedgerAccountId(): Long? = preferencesStore.getLastLedgerAccountId()
    fun setLastLedgerAccountId(accountId: Long?) = preferencesStore.setLastLedgerAccountId(accountId)
    val lastDismissedCycleSnapshotPeriod: Flow<String?> = preferencesStore.lastDismissedCycleSnapshotPeriod
    fun dismissCycleSnapshotPrompt(period: String) = preferencesStore.dismissCycleSnapshotPrompt(period)
    val safeToSpendEnabled: Flow<Boolean> = preferencesStore.safeToSpendEnabled
    fun setSafeToSpendEnabled(enabled: Boolean) = preferencesStore.setSafeToSpendEnabled(enabled)
    val safeToSpendIncludeBills: Flow<Boolean> = preferencesStore.safeToSpendIncludeBills
    fun setSafeToSpendIncludeBills(include: Boolean) = preferencesStore.setSafeToSpendIncludeBills(include)
    val safeToSpendBufferPercent: Flow<Int> = preferencesStore.safeToSpendBufferPercent
    fun setSafeToSpendBufferPercent(percent: Int) = preferencesStore.setSafeToSpendBufferPercent(percent)
    val zakatAutoSyncAssets: Flow<Boolean> = preferencesStore.zakatAutoSyncAssets
    fun setZakatAutoSyncAssets(enabled: Boolean) = preferencesStore.setZakatAutoSyncAssets(enabled)
    val activePhysicalAssets: Flow<List<com.example.data.model.PhysicalAssetEntity>> =
        physicalAssetsRepository.activeAssetsFlow
    val allSubscriptionPriceLogs: Flow<List<com.example.data.model.SubscriptionPriceLogEntity>> =
        subscriptionLogRepository.allLogsFlow
    suspend fun savePhysicalAsset(asset: com.example.data.model.PhysicalAssetEntity): Long =
        physicalAssetsRepository.saveAsset(asset)
    suspend fun deletePhysicalAsset(asset: com.example.data.model.PhysicalAssetEntity) =
        physicalAssetsRepository.deleteAsset(asset)
    val autoCategoryRules: Flow<List<com.example.data.model.AutoCategoryRuleEntity>> =
        v9FeaturesRepository.smartRulesRepo.rules
    val allTransactionSplits: Flow<List<com.example.data.model.TransactionSplitEntity>> =
        v9FeaturesRepository.transactionSplitsRepo.allSplits
    fun observeSplitsForTransaction(transactionId: Long): Flow<List<com.example.data.model.TransactionSplitEntity>> =
        v9FeaturesRepository.transactionSplitsRepo.observeSplitsForTransaction(transactionId)
    suspend fun saveAutoCategoryRule(
        merchantPattern: String,
        matchMode: String = com.example.data.model.AutoCategoryRuleEntity.MATCH_CONTAINS,
        categoryId: Long,
        transactionType: String = com.example.data.model.AutoCategoryRuleEntity.TYPE_EXPENSE,
        priority: Int = 100,
        isEnabled: Boolean = true,
        existingId: Long = 0L
    ): Long = v9FeaturesRepository.smartRulesRepo.saveRule(
        merchantPattern, matchMode, categoryId, transactionType, priority, isEnabled, existingId
    )
    suspend fun setAutoCategoryRuleEnabled(rule: com.example.data.model.AutoCategoryRuleEntity, enabled: Boolean) =
        v9FeaturesRepository.smartRulesRepo.setRuleEnabled(rule, enabled)
    suspend fun setAutoCategoryRulePriority(rule: com.example.data.model.AutoCategoryRuleEntity, priority: Int) =
        v9FeaturesRepository.smartRulesRepo.setRulePriority(rule, priority)
    suspend fun deleteAutoCategoryRule(rule: com.example.data.model.AutoCategoryRuleEntity) =
        v9FeaturesRepository.smartRulesRepo.deleteRule(rule)
    suspend fun replaceTransactionSplits(
        transactionId: Long,
        parentAmountPaisa: Long,
        lines: List<com.example.core.finance.SplitDraftLine>
    ): Result<Int> = v9FeaturesRepository.transactionSplitsRepo.replaceSplits(transactionId, parentAmountPaisa, lines)
    suspend fun clearTransactionSplits(transactionId: Long) =
        v9FeaturesRepository.transactionSplitsRepo.clearSplitsForTransaction(transactionId)
    fun getAllKametiContributionsFlow() = dao.getAllKametiContributionsFlow()
    fun getAllKametiPayoutsFlow() = dao.getAllKametiPayoutsFlow()

    val reduceMotion: Flow<Boolean> = preferencesStore.reduceMotion
    fun setReduceMotion(enabled: Boolean) = preferencesStore.setReduceMotion(enabled)

    val reduceTransparency: Flow<Boolean> = preferencesStore.reduceTransparency
    fun setReduceTransparency(enabled: Boolean) = preferencesStore.setReduceTransparency(enabled)

    val useWallpaperColors: Flow<Boolean> = preferencesStore.useWallpaperColors
    fun setUseWallpaperColors(enabled: Boolean) = preferencesStore.setUseWallpaperColors(enabled)

    val homeLayoutConfig: Flow<List<com.example.core.finance.HomeSectionItemConfig>> = preferencesStore.homeLayoutConfig
    fun updateHomeLayoutConfig(items: List<com.example.core.finance.HomeSectionItemConfig>) =
        preferencesStore.updateHomeLayoutConfig(items)
    fun resetHomeLayoutConfig() = preferencesStore.resetHomeLayoutConfig()

    val dismissedAlertIds: Flow<Set<String>> = preferencesStore.dismissedAlertIds
    fun dismissSmartAlert(id: String) = preferencesStore.dismissSmartAlert(id)
    fun resetDismissedAlerts() = preferencesStore.resetDismissedAlerts()

    val lastBackupEpochMs: Flow<Long?> = preferencesStore.lastBackupEpochMs
    fun markBackupCompleted(epochMs: Long = System.currentTimeMillis()) =
        preferencesStore.markBackupCompleted(epochMs)

    val backupReminderSnoozeUntilEpochMs: Flow<Long?> = preferencesStore.backupReminderSnoozeUntilEpochMs
    fun snoozeBackupReminderUntil(epochMs: Long?) =
        preferencesStore.snoozeBackupReminderUntil(epochMs)

    val pinnedPlanRoutes: Flow<Set<String>> = preferencesStore.pinnedPlanRoutes
    fun togglePinPlanRoute(routeKey: String) = preferencesStore.togglePinPlanRoute(routeKey)

    val recentPlanRoutes: Flow<List<String>> = preferencesStore.recentPlanRoutes
    fun recordRecentPlanRoute(routeKey: String) = preferencesStore.recordRecentPlanRoute(routeKey)

    val pinnedWalletIds: Flow<Set<Long>> = preferencesStore.pinnedWalletIds
    fun togglePinWallet(accountId: Long) = preferencesStore.togglePinWallet(accountId)

    val customBankRules: Flow<List<com.example.core.sms.CustomBankRule>> = preferencesStore.customBankRules
    fun saveCustomBankRule(rule: com.example.core.sms.CustomBankRule) = preferencesStore.saveCustomBankRule(rule)
    fun deleteCustomBankRule(ruleId: String) = preferencesStore.deleteCustomBankRule(ruleId)

    fun getImportHistoryFlow(limit: Int = 50): Flow<List<com.example.data.database.ImportHistoryRecord>> =
        dao.getImportHistoryFlow(limit)

    val recentAuditLogs: Flow<List<com.example.data.model.AuditLogEntity>> = dao.getRecentAuditLogsFlow(200)

    fun reloadPreferencesFromStorage() = preferencesStore.reloadPreferencesFromStorage()

    suspend fun seedInitialDataIfNeeded() = seedHelper.seedInitialDataIfNeeded()

    /**
     * Idempotent migration to safely merge separate "Cash" and "Wallet" into "Cash Wallet".
     */
    suspend fun migrateCashAndWalletIfNeeded() = seedHelper.migrateCashAndWalletIfNeeded()

    val totalBalancePaisa: Flow<Long> = dao.getTotalBalanceFlow().map { it ?: 0L }

    val activeReservedTotalPaisa: Flow<Long> = dao.getActiveReservedTotalFlow().map { it ?: 0L }

    val remainingBalancePaisa: Flow<Long> = combine(
        totalBalancePaisa,
        activeReservedTotalPaisa
    ) { total, reserved ->
        total - reserved
    }.flowOn(Dispatchers.IO)

    val reservedAmounts: Flow<List<ReservedAmountEntity>> = dao.getAllReservedAmountsFlow()

    val accountsWithBalances: Flow<List<AccountWithBalance>> = buildAccountsWithBalancesFlow(dao)

    val allAccounts: Flow<List<AccountEntity>> = dao.getAllAccountsFlow()

    fun getCategoriesByType(type: CategoryType): Flow<List<CategoryEntity>> =
        dao.getCategoriesByTypeFlow(type)

    val allCategories: Flow<List<CategoryEntity>> = dao.getAllCategoriesFlow()

    val transactionsWithDetails: Flow<List<TransactionItem>> = buildTransactionsWithDetailsFlow(dao)

    val monthlySummary: Flow<MonthlySummary> = buildMonthlySummaryFlow(transactionsWithDetails, heroDateWindow)

    val activeNeeds: Flow<List<NeedEntity>> = goalsNeedsRepository.activeNeeds
    val doneNeeds: Flow<List<NeedEntity>> = goalsNeedsRepository.doneNeeds

    // --- Budgets, Spending & Recurring Rules (delegated) ---
    val budgetProgressList: Flow<List<BudgetProgressItem>> = recurringBudgetRepository.budgetProgressList
    val categorySpendingList: Flow<List<CategorySpendingItem>> = recurringBudgetRepository.categorySpendingList
    val recurringRules: Flow<List<RecurringRuleEntity>> = recurringBudgetRepository.recurringRules
    val pendingRecurringItems: Flow<List<PendingRecurringItem>> = recurringBudgetRepository.pendingRecurringItems

    // --- Karz (Debt & Loan Management) Flows ---
    val allDebtsWithDetails: Flow<List<DebtWithDetails>> = karzLedgerRepository.allDebtsWithDetails
    val karzSummary: Flow<KarzSummary> = karzLedgerRepository.karzSummary
    fun getDebtDetailsFlow(debtId: Long): Flow<DebtWithDetails?> = karzLedgerRepository.getDebtDetailsFlow(debtId)

    suspend fun checkAndGenerateRecurringOccurrences() =
        recurringBudgetRepository.checkAndGenerateRecurringOccurrences()

    suspend fun confirmRecurringPayment(occurrenceId: Long): Long =
        recurringBudgetRepository.confirmRecurringPayment(occurrenceId)

    suspend fun skipRecurringPayment(occurrenceId: Long) =
        recurringBudgetRepository.skipRecurringPayment(occurrenceId)

    suspend fun addRecurringRule(
        title: String,
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        categoryId: Long,
        frequency: RecurringFrequency,
        startDateEpochMs: Long,
        note: String
    ): Long = recurringBudgetRepository.addRecurringRule(
        title, type, amountPaisa, accountId, categoryId, frequency, startDateEpochMs, note
    )

    suspend fun updateRecurringRule(
        rule: RecurringRuleEntity,
        priceChangeSource: String = com.example.data.model.SubscriptionPriceLogEntity.SOURCE_MANUAL,
        priceChangeNote: String = ""
    ) = recurringBudgetRepository.updateRecurringRule(rule, priceChangeSource, priceChangeNote)

    suspend fun rebalanceCategoryBudgets(
        sourceCategoryId: Long,
        targetCategoryId: Long,
        monthKey: String,
        sourceCurrentLimitPaisa: Long,
        sourceSpentPaisa: Long,
        targetCurrentLimitPaisa: Long,
        shiftAmountPaisa: Long,
        ledgerId: Long = 1L
    ): Result<Pair<Long, Long>> = recurringBudgetRepository.rebalanceCategoryBudgets(
        sourceCategoryId = sourceCategoryId,
        targetCategoryId = targetCategoryId,
        monthKey = monthKey,
        sourceCurrentLimitPaisa = sourceCurrentLimitPaisa,
        sourceSpentPaisa = sourceSpentPaisa,
        targetCurrentLimitPaisa = targetCurrentLimitPaisa,
        shiftAmountPaisa = shiftAmountPaisa,
        ledgerId = ledgerId
    )

    suspend fun setRecurringRuleActive(rule: RecurringRuleEntity, active: Boolean) =
        recurringBudgetRepository.setRecurringRuleActive(rule, active)

    suspend fun deleteRecurringRule(rule: RecurringRuleEntity) =
        recurringBudgetRepository.deleteRecurringRule(rule)

    // --- Actions ---
    suspend fun recordExpense(
        amountPaisa: Long,
        fromAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        recurringOccurrenceId: Long? = null,
        receiptPaths: List<String> = emptyList()
    ): Long = transactionLedgerRepository.recordExpense(
        amountPaisa = amountPaisa,
        fromAccountId = fromAccountId,
        categoryId = categoryId,
        note = note,
        dateEpochMs = dateEpochMs,
        receiptPath = receiptPath,
        recurringOccurrenceId = recurringOccurrenceId,
        receiptPaths = receiptPaths
    )

    suspend fun recordIncome(
        amountPaisa: Long,
        toAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        recurringOccurrenceId: Long? = null,
        receiptPaths: List<String> = emptyList()
    ): Long = transactionLedgerRepository.recordIncome(
        amountPaisa = amountPaisa,
        toAccountId = toAccountId,
        categoryId = categoryId,
        note = note,
        dateEpochMs = dateEpochMs,
        receiptPath = receiptPath,
        recurringOccurrenceId = recurringOccurrenceId,
        receiptPaths = receiptPaths
    )

    suspend fun recordTransfer(
        amountPaisa: Long,
        fromAccountId: Long,
        toAccountId: Long,
        note: String,
        dateEpochMs: Long
    ): Long = transactionLedgerRepository.recordTransfer(
        amountPaisa = amountPaisa,
        fromAccountId = fromAccountId,
        toAccountId = toAccountId,
        note = note,
        dateEpochMs = dateEpochMs
    )

    suspend fun deleteTransaction(txId: Long): TransactionEntity? =
        transactionLedgerRepository.deleteTransaction(txId)

    suspend fun deleteTransactionGroup(txId: Long): List<TransactionEntity> =
        transactionLedgerRepository.deleteTransactionGroup(txId)

    suspend fun restoreTransaction(tx: TransactionEntity) =
        transactionLedgerRepository.restoreTransaction(tx)

    suspend fun batchDeleteTransactions(txIds: Collection<Long>): List<TransactionEntity> =
        transactionLedgerRepository.batchDeleteTransactions(txIds)

    suspend fun restoreTransactions(txs: List<TransactionEntity>) =
        transactionLedgerRepository.restoreTransactions(txs)

    suspend fun batchAddTagToTransactions(txIds: Collection<Long>, rawTag: String): Int =
        transactionLedgerRepository.batchAddTagToTransactions(txIds, rawTag)

    suspend fun getTransactionById(txId: Long): TransactionEntity? =
        transactionLedgerRepository.getTransactionById(txId)

    suspend fun updateTransaction(
        txId: Long,
        type: TransactionType,
        amountPaisa: Long,
        fromAccountId: Long?,
        toAccountId: Long?,
        categoryId: Long?,
        note: String,
        dateEpochMs: Long,
        receiptPath: String?,
        receiptPaths: List<String>? = null
    ) = transactionLedgerRepository.updateTransaction(
        txId = txId,
        type = type,
        amountPaisa = amountPaisa,
        fromAccountId = fromAccountId,
        toAccountId = toAccountId,
        categoryId = categoryId,
        note = note,
        dateEpochMs = dateEpochMs,
        receiptPath = receiptPath,
        receiptPaths = receiptPaths
    )

    // --- Reusable Transaction Templates ---
    val topTemplates: Flow<List<com.example.data.model.TxnTemplateEntity>>
        get() = goalsNeedsRepository.topTemplates

    suspend fun saveTemplate(
        label: String,
        type: TransactionType,
        amountPaisa: Long?,
        accountId: Long?,
        categoryId: Long?,
        note: String
    ): Long = goalsNeedsRepository.saveTemplate(label, type, amountPaisa, accountId, categoryId, note)

    suspend fun markTemplateUsed(templateId: Long) = goalsNeedsRepository.markTemplateUsed(templateId)

    suspend fun archiveTemplate(templateId: Long) = goalsNeedsRepository.archiveTemplate(templateId)

    // --- Savings Goals & Money Jars ---
    data class SavingsGoalProgress(
        val goal: com.example.data.model.SavingsGoalEntity,
        val savedPaisa: Long
    ) {
        val progress: Float
            get() = if (goal.targetPaisa > 0L) (savedPaisa.toFloat() / goal.targetPaisa.toFloat()).coerceIn(0f, 1f) else 0f
        val remainingPaisa: Long
            get() = (goal.targetPaisa - savedPaisa).coerceAtLeast(0L)
        val isCompleted: Boolean
            get() = goal.targetPaisa > 0L && savedPaisa >= goal.targetPaisa
    }

    val savingsGoalsWithProgress: Flow<List<SavingsGoalProgress>>
        get() = goalsNeedsRepository.savingsGoalsWithProgress

    val totalGoalsSavedPaisa: Flow<Long>
        get() = goalsNeedsRepository.totalGoalsSavedPaisa

    fun getGoalEntriesFlow(goalId: Long): Flow<List<com.example.data.model.GoalEntryEntity>> =
        goalsNeedsRepository.getGoalEntriesFlow(goalId)

    suspend fun createSavingsGoal(
        name: String,
        targetPaisa: Long,
        targetEpochDay: Long? = null,
        initialSavedPaisa: Long = 0L
    ): Long = goalsNeedsRepository.createSavingsGoal(name, targetPaisa, targetEpochDay, initialSavedPaisa)

    suspend fun updateSavingsGoal(
        goalId: Long,
        name: String,
        targetPaisa: Long,
        targetEpochDay: Long?
    ) = goalsNeedsRepository.updateSavingsGoal(goalId, name, targetPaisa, targetEpochDay)

    suspend fun addGoalContribution(
        goalId: Long,
        amountPaisa: Long,
        note: String = "",
        deductAccountId: Long? = null
    ) = goalsNeedsRepository.addGoalContribution(goalId, amountPaisa, note, deductAccountId)

    suspend fun archiveSavingsGoal(goalId: Long) = goalsNeedsRepository.archiveSavingsGoal(goalId)


    fun getReceiptsForTransactionFlow(transactionId: Long): Flow<List<ReceiptAttachmentEntity>> =
        transactionLedgerRepository.getReceiptsForTransactionFlow(transactionId)

    suspend fun getReceiptsForTransactionOnce(transactionId: Long): List<ReceiptAttachmentEntity> =
        transactionLedgerRepository.getReceiptsForTransactionOnce(transactionId)

    suspend fun addReceiptToTransaction(txId: Long, rawPath: String): Boolean =
        transactionLedgerRepository.addReceiptToTransaction(txId, rawPath)

    suspend fun removeReceiptFromTransaction(txId: Long, receiptId: Long) =
        transactionLedgerRepository.removeReceiptFromTransaction(txId, receiptId)

    suspend fun saveReceiptImage(uri: Uri): String? =
        transactionLedgerRepository.saveReceiptImage(uri)

    // --- Reserved Money & Needs ---
    suspend fun addReservedAmount(
        title: String,
        amountPaisa: Long,
        targetDateEpochMs: Long?,
        note: String,
        accountId: Long? = null
    ): Long = goalsNeedsRepository.addReservedAmount(title, amountPaisa, targetDateEpochMs, note, accountId)

    suspend fun updateReservedAmount(reserved: ReservedAmountEntity) =
        goalsNeedsRepository.updateReservedAmount(reserved)

    suspend fun toggleReservedAmountActive(reserved: ReservedAmountEntity) =
        goalsNeedsRepository.toggleReservedAmountActive(reserved)

    suspend fun deleteReservedAmount(reserved: ReservedAmountEntity) =
        goalsNeedsRepository.deleteReservedAmount(reserved)

    suspend fun addNeed(
        name: String,
        expectedPricePaisa: Long?,
        whereToGet: String,
        externalUrl: String,
        note: String
    ): Long = goalsNeedsRepository.addNeed(name, expectedPricePaisa, whereToGet, externalUrl, note)

    suspend fun updateNeed(need: NeedEntity) = goalsNeedsRepository.updateNeed(need)

    suspend fun toggleNeedDone(need: NeedEntity) = goalsNeedsRepository.toggleNeedDone(need)

    suspend fun deleteNeed(needId: Long): NeedEntity? = goalsNeedsRepository.deleteNeed(needId)

    suspend fun restoreNeed(need: NeedEntity) = goalsNeedsRepository.restoreNeed(need)

    suspend fun clearAllDoneNeeds() = goalsNeedsRepository.clearAllDoneNeeds()

    suspend fun buyNeed(
        need: NeedEntity,
        accountId: Long,
        actualAmountPaisa: Long,
        categoryId: Long? = null
    ): Long = goalsNeedsRepository.buyNeed(need, accountId, actualAmountPaisa, categoryId)

    suspend fun upsertOnboardingAccount(
        name: String,
        type: AccountType,
        openingBalancePaisa: Long,
        colorHex: String,
        allowOverdraft: Boolean = false
    ): Long = accountManagementRepository.upsertOnboardingAccount(name, type, openingBalancePaisa, colorHex, allowOverdraft)

    suspend fun addAccount(
        name: String,
        type: AccountType,
        openingBalancePaisa: Long,
        colorHex: String,
        allowOverdraft: Boolean = false
    ): Long = accountManagementRepository.addAccount(name, type, openingBalancePaisa, colorHex, allowOverdraft)

    suspend fun updateAccount(account: AccountEntity) = accountManagementRepository.updateAccount(account)

    suspend fun recordAccountReconciliation(
        accountId: Long,
        diffPaisa: Long,
        categoryId: Long,
        note: String
    ): Long = accountManagementRepository.recordAccountReconciliation(accountId, diffPaisa, categoryId, note)

    suspend fun addCategory(
        name: String,
        type: CategoryType,
        iconKey: String,
        colorHex: String,
        monthlyLimitPaisa: Long? = null
    ): Long = accountManagementRepository.addCategory(name, type, iconKey, colorHex, monthlyLimitPaisa)

    suspend fun updateCategory(category: CategoryEntity) = accountManagementRepository.updateCategory(category)

    suspend fun deleteCategory(category: CategoryEntity) = accountManagementRepository.deleteCategory(category)

    // --- Karz Operations (Debt & Loan Management) ---
    suspend fun createDebt(
        personName: String,
        direction: DebtDirection,
        amountPaisa: Long,
        dateEpochMs: Long,
        dueDateEpochMs: Long? = null,
        description: String = "",
        phoneNumber: String = "",
        notes: String = "",
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        isInterestEnabled: Boolean = false,
        interestRatePercent: Double = 0.0,
        kind: com.example.data.model.DebtKind = com.example.data.model.DebtKind.MONEY,
        itemDescription: String = "",
        itemQuantity: Double? = null,
        itemUnit: String = "",
        estimatedValuePaisa: Long? = null,
        receiptPath: String? = null
    ): Long = karzLedgerRepository.createDebt(
        personName = personName,
        direction = direction,
        amountPaisa = amountPaisa,
        dateEpochMs = dateEpochMs,
        dueDateEpochMs = dueDateEpochMs,
        description = description,
        phoneNumber = phoneNumber,
        notes = notes,
        accountId = accountId,
        recordCashMovement = recordCashMovement,
        isInterestEnabled = isInterestEnabled,
        interestRatePercent = interestRatePercent,
        kind = kind,
        itemDescription = itemDescription,
        itemQuantity = itemQuantity,
        itemUnit = itemUnit,
        estimatedValuePaisa = estimatedValuePaisa,
        receiptPath = receiptPath
    )

    suspend fun recordDebtRepayment(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        note: String = "",
        returnedItemQuantity: Double? = null,
        receiptPath: String? = null
    ): Long = karzLedgerRepository.recordDebtRepayment(
        debtId = debtId,
        amountPaisa = amountPaisa,
        dateEpochMs = dateEpochMs,
        accountId = accountId,
        recordCashMovement = recordCashMovement,
        note = note,
        returnedItemQuantity = returnedItemQuantity,
        receiptPath = receiptPath
    )

    suspend fun recordAdditionalAdvance(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        note: String = "",
        additionalItemQuantity: Double? = null,
        receiptPath: String? = null
    ): Long = karzLedgerRepository.recordAdditionalAdvance(
        debtId = debtId,
        amountPaisa = amountPaisa,
        dateEpochMs = dateEpochMs,
        accountId = accountId,
        recordCashMovement = recordCashMovement,
        note = note,
        additionalItemQuantity = additionalItemQuantity,
        receiptPath = receiptPath
    )

    suspend fun settleDebtWithAdjustment(debtId: Long, reason: String) =
        karzLedgerRepository.settleDebtWithAdjustment(debtId, reason)

    suspend fun updateDebtDueDate(debtId: Long, newDueDateEpochMs: Long?) =
        karzLedgerRepository.updateDebtDueDate(debtId, newDueDateEpochMs)

    suspend fun updateDebtDetails(debtId: Long, personName: String, notes: String, phoneNumber: String) =
        karzLedgerRepository.updateDebtDetails(debtId, personName, notes, phoneNumber)

    suspend fun deleteDebt(debtId: Long) = karzLedgerRepository.deleteDebt(debtId)

    suspend fun attachReceiptToDebtEvent(eventId: Long, receiptPath: String?) =
        karzLedgerRepository.attachReceiptToDebtEvent(eventId, receiptPath)

    suspend fun scheduleKarzReminder(debtId: Long, title: String, dateEpochDay: Long): Long =
        karzLedgerRepository.scheduleKarzReminder(debtId, title, dateEpochDay)

    // --- Karz Installments ---
    fun getInstallmentsForDebtFlow(debtId: Long): Flow<List<KarzInstallmentEntity>> =
        karzLedgerRepository.getInstallmentsForDebtFlow(debtId)

    suspend fun splitDebtIntoInstallments(
        debtId: Long,
        count: Int,
        isWeekly: Boolean,
        firstDueDateEpochDay: Long
    ) = karzLedgerRepository.splitDebtIntoInstallments(debtId, count, isWeekly, firstDueDateEpochDay)

    suspend fun recordKarzInstallmentPayment(
        installment: KarzInstallmentEntity,
        amountPaisa: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        dateEpochMs: Long,
        note: String,
        receiptPath: String? = null
    ): Long = karzLedgerRepository.recordKarzInstallmentPayment(
        installment = installment,
        amountPaisa = amountPaisa,
        accountId = accountId,
        recordCashMovement = recordCashMovement,
        dateEpochMs = dateEpochMs,
        note = note,
        receiptPath = receiptPath
    )

    suspend fun rescheduleInstallment(installment: KarzInstallmentEntity, newDueDateEpochDay: Long) =
        karzLedgerRepository.rescheduleInstallment(installment, newDueDateEpochDay)

    // --- Kameti (Committee Savings) ---
    fun getAllKametisFlow(): Flow<List<KametiEntity>> = kametiZakatRepository.getAllKametisFlow()

    suspend fun getKametiById(id: Long): KametiEntity? = kametiZakatRepository.getKametiById(id)

    fun getContributionsForKametiFlow(kametiId: Long): Flow<List<KametiContributionEntity>> =
        kametiZakatRepository.getContributionsForKametiFlow(kametiId)

    fun getPayoutForKametiFlow(kametiId: Long): Flow<KametiPayoutEntity?> =
        kametiZakatRepository.getPayoutForKametiFlow(kametiId)

    suspend fun createKameti(
        name: String,
        memberCount: Int,
        contributionPaisa: Long,
        cadence: KametiCadence,
        startDateEpochDay: Long,
        totalInstallments: Int,
        myPayoutInstallment: Int,
        expectedPayoutPaisa: Long?,
        note: String,
        customIntervalDays: Int? = null,
        memberNames: List<String> = emptyList()
    ): Long = kametiZakatRepository.createKameti(
        name = name,
        memberCount = memberCount,
        contributionPaisa = contributionPaisa,
        cadence = cadence,
        startDateEpochDay = startDateEpochDay,
        totalInstallments = totalInstallments,
        myPayoutInstallment = myPayoutInstallment,
        expectedPayoutPaisa = expectedPayoutPaisa,
        note = note,
        customIntervalDays = customIntervalDays,
        memberNames = memberNames
    )

    suspend fun recordKametiContribution(
        contributionId: Long,
        accountId: Long,
        amountPaisa: Long,
        dateEpochDay: Long,
        note: String,
        receiptPath: String? = null
    ): Long = kametiZakatRepository.recordKametiContribution(
        contributionId = contributionId,
        accountId = accountId,
        amountPaisa = amountPaisa,
        dateEpochDay = dateEpochDay,
        note = note,
        receiptPath = receiptPath
    )

    suspend fun updateKametiContributionDueDate(
        contributionId: Long,
        newDueDateEpochDay: Long,
        shiftFollowingPending: Boolean = false
    ) = kametiZakatRepository.updateContributionDueDate(
        contributionId = contributionId,
        newDueDateEpochDay = newDueDateEpochDay,
        shiftFollowingPending = shiftFollowingPending
    )

    suspend fun updateKametiContributionStatus(
        contributionId: Long,
        targetStatus: ContributionStatus,
        isDelayed: Boolean = false,
        reason: String = ""
    ) = kametiZakatRepository.updateContributionStatus(
        contributionId = contributionId,
        targetStatus = targetStatus,
        isDelayed = isDelayed,
        reason = reason
    )

    suspend fun attachReceiptToKametiContribution(
        contributionId: Long,
        receiptPath: String?
    ) = kametiZakatRepository.attachReceiptToContribution(contributionId, receiptPath)

    suspend fun updateKametiSchedule(
        kametiId: Long,
        name: String,
        contributionPaisa: Long,
        cadence: KametiCadence,
        customIntervalDays: Int?,
        startDateEpochDay: Long,
        totalInstallments: Int,
        myPayoutInstallment: Int,
        expectedPayoutPaisa: Long?,
        memberNames: List<String>,
        note: String
    ) = kametiZakatRepository.updateKametiSchedule(
        kametiId = kametiId,
        name = name,
        contributionPaisa = contributionPaisa,
        cadence = cadence,
        customIntervalDays = customIntervalDays,
        startDateEpochDay = startDateEpochDay,
        totalInstallments = totalInstallments,
        myPayoutInstallment = myPayoutInstallment,
        expectedPayoutPaisa = expectedPayoutPaisa,
        memberNames = memberNames,
        note = note
    )

    suspend fun claimKametiPayout(
        payoutId: Long,
        kametiId: Long,
        accountId: Long,
        receivedAmountPaisa: Long,
        dateEpochDay: Long,
        note: String
    ): Long = kametiZakatRepository.claimKametiPayout(payoutId, kametiId, accountId, receivedAmountPaisa, dateEpochDay, note)

    suspend fun archiveKameti(kametiId: Long) = kametiZakatRepository.archiveKameti(kametiId)

    // --- Zakat & Charity ---
    fun getAllCharityRecordsFlow(): Flow<List<CharityRecordEntity>> = kametiZakatRepository.getAllCharityRecordsFlow()

    fun getAllZakatCalculationsFlow(): Flow<List<ZakatCalculationEntity>> = kametiZakatRepository.getAllZakatCalculationsFlow()

    suspend fun saveZakatCalculation(calculation: ZakatCalculationEntity): Long =
        kametiZakatRepository.saveZakatCalculation(calculation)

    suspend fun recordCharityPayment(
        category: CharityCategory,
        recipientName: String,
        amountPaisa: Long,
        dateEpochDay: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        note: String,
        zakatCalculationId: Long? = null
    ): Long = kametiZakatRepository.recordCharityPayment(
        category = category,
        recipientName = recipientName,
        amountPaisa = amountPaisa,
        dateEpochDay = dateEpochDay,
        accountId = accountId,
        recordCashMovement = recordCashMovement,
        note = note,
        zakatCalculationId = zakatCalculationId
    )

    // --- Category Budgets ---
    fun getAllCategoryBudgetsFlow(): Flow<List<CategoryBudgetEntity>> =
        recurringBudgetRepository.getAllCategoryBudgetsFlow()

    suspend fun saveCategoryBudget(
        categoryId: Long,
        monthKey: String,
        limitPaisa: Long,
        rolloverEnabled: Boolean = false,
        carryoverPaisa: Long = 0L,
        ledgerId: Long = 1L
    ): Long = recurringBudgetRepository.saveCategoryBudget(
        categoryId = categoryId,
        monthKey = monthKey,
        limitPaisa = limitPaisa,
        rolloverEnabled = rolloverEnabled,
        carryoverPaisa = carryoverPaisa,
        ledgerId = ledgerId
    )

    suspend fun logFxRateSnapshot(
        currencyCode: String,
        fxRateMicros: Long,
        epochDay: Long = java.time.LocalDate.now().toEpochDay(),
        note: String = ""
    ): Long = v9FeaturesRepository.logFxRateSnapshot(currencyCode, fxRateMicros, epochDay, note)

    suspend fun updateFxRateSnapshot(
        snapshot: FxRateSnapshotEntity,
        fxRateMicros: Long,
        epochDay: Long,
        note: String
    ) = v9FeaturesRepository.updateFxRateSnapshot(snapshot, fxRateMicros, epochDay, note)

    suspend fun deleteFxRateSnapshot(snapshot: FxRateSnapshotEntity) =
        v9FeaturesRepository.deleteFxRateSnapshot(snapshot)

    suspend fun importFxRateSnapshots(csvText: String): Int =
        v9FeaturesRepository.importFxRateSnapshots(csvText)

    suspend fun batchUpdateTransactionCategory(ids: Set<Long>, categoryId: Long): Int =
        v9FeaturesRepository.batchUpdateTransactionCategory(ids, categoryId)

    suspend fun batchUpdateTransactionCategoryWithUndo(ids: Set<Long>, categoryId: Long): Map<Long, Long?> =
        v9FeaturesRepository.batchUpdateTransactionCategoryWithUndo(ids, categoryId)

    suspend fun restoreTransactionCategories(previousByTxId: Map<Long, Long?>): Int =
        v9FeaturesRepository.restoreTransactionCategories(previousByTxId)

    suspend fun moveTransactionsToLedger(ids: Set<Long>, targetLedgerId: Long): Int =
        v9FeaturesRepository.moveTransactionsToLedger(ids, targetLedgerId)

    suspend fun moveTransactionsToLedgerWithUndo(ids: Set<Long>, targetLedgerId: Long): Map<Long, Long> =
        v9FeaturesRepository.moveTransactionsToLedgerWithUndo(ids, targetLedgerId)

    suspend fun restoreTransactionLedgers(previousByTxId: Map<Long, Long>): Int =
        v9FeaturesRepository.restoreTransactionLedgers(previousByTxId)

    suspend fun moveAccountsToLedger(accountIds: Set<Long>, targetLedgerId: Long): Int =
        v9FeaturesRepository.moveAccountsToLedger(accountIds, targetLedgerId)

    suspend fun exportDataAsJsonFile(): File =
        hisaabBackupRepository.exportDataAsJsonFile()

    suspend fun restoreDataFromJson(jsonString: String): Result<String> =
        hisaabBackupRepository.restoreDataFromJson(jsonString)

    suspend fun verifyBackupJson(jsonString: String): Result<BackupVerificationReport> =
        hisaabBackupRepository.verifyBackupJson(jsonString)

    suspend fun verifyEncryptedBackup(
        bytes: ByteArray,
        passphrase: CharArray
    ): Result<BackupVerificationReport> =
        hisaabBackupRepository.verifyEncryptedBackup(bytes, passphrase)

    suspend fun createEncryptedBackup(passphrase: CharArray): ByteArray =
        hisaabBackupRepository.createEncryptedBackup(passphrase)

    suspend fun restoreEncryptedBackup(
        bytes: ByteArray,
        passphrase: CharArray
    ): Result<BackupRestoreSummary> =
        hisaabBackupRepository.restoreEncryptedBackup(bytes, passphrase)

    suspend fun hasImportFingerprint(fingerprint: String): Boolean =
        transactionLedgerRepository.hasImportFingerprint(fingerprint)

    suspend fun getDuplicateImportDetail(fingerprint: String): com.example.data.database.ImportHistoryRecord? =
        transactionLedgerRepository.getDuplicateImportDetail(fingerprint)

    suspend fun importBankTransaction(
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        note: String,
        dateEpochMs: Long,
        fingerprint: String,
        categoryId: Long? = null,
        allowDuplicate: Boolean = false
    ): Long = transactionLedgerRepository.importBankTransaction(
        type = type,
        amountPaisa = amountPaisa,
        accountId = accountId,
        note = note,
        dateEpochMs = dateEpochMs,
        fingerprint = fingerprint,
        categoryId = categoryId,
        allowDuplicate = allowDuplicate
    )

    // --- Custom User Reminders ---
    suspend fun addUserReminder(title: String, dateEpochDay: Long): Long =
        recurringBudgetRepository.addUserReminder(title, dateEpochDay)

    suspend fun toggleUserReminderDone(reminderId: Long) =
        recurringBudgetRepository.toggleUserReminderDone(reminderId)

    suspend fun deleteUserReminder(reminderId: Long) =
        recurringBudgetRepository.deleteUserReminder(reminderId)

    private val dueRepository: DueRepository by lazy { DueRepository(dao) }

    fun observeDuesRange(fromDay: Long, toDay: Long): Flow<List<com.example.core.dues.DueItem>> =
        dueRepository.observeRange(fromDay, toDay)

    suspend fun getDiagnosticsMetrics(): DiagnosticsMetrics = withContext(Dispatchers.IO) {
        DiagnosticsMetrics(
            accountsCount = dao.getAccountsCount(),
            debtsCount = dao.getDebtsCount(),
            needsCount = dao.getNeedsCount(),
            recurringCount = dao.getRecurringRulesCount()
        )
    }

    suspend fun buildMonthlySnapshotData(
        yearMonth: java.time.YearMonth = java.time.YearMonth.now()
    ): com.example.core.export.MonthlySnapshotData = withContext(Dispatchers.IO) {
        val zone = java.time.ZoneId.systemDefault()
        val startMs = yearMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
        val categories = dao.getAllCategoriesList().associate { it.id to it.name }
        val splitsByTx = dao.getAllTransactionSplitsOnce().groupBy { it.transactionId }
        val monthTxns = dao.getAllTransactionsOnce().filter {
            it.voidedAtEpochMs == null && it.dateEpochMs in startMs..endMs
        }
        val income = monthTxns.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaisa }
        val expense = monthTxns.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaisa }
        val catTotals = mutableMapOf<String, Long>()
        monthTxns.filter { it.type == TransactionType.EXPENSE }.forEach { tx ->
            val splits = splitsByTx[tx.id].orEmpty()
            if (splits.isNotEmpty()) {
                splits.forEach { sp ->
                    val name = categories[sp.categoryId] ?: "Uncategorized"
                    catTotals[name] = (catTotals[name] ?: 0L) + sp.amountPaisa
                }
            } else {
                val name = tx.categoryId?.let { id -> categories[id] } ?: "Uncategorized"
                catTotals[name] = (catTotals[name] ?: 0L) + tx.amountPaisa
            }
        }
        val topCategories = catTotals.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { com.example.core.export.SnapshotCategoryTotal(it.key, it.value) }
        com.example.core.export.MonthlySnapshotData(
            period = yearMonth.toString(),
            createdAtEpochMs = System.currentTimeMillis(),
            transactionCount = monthTxns.size,
            incomePaisa = income,
            expensePaisa = expense,
            netPaisa = income - expense,
            topCategories = topCategories
        )
    }

    data class DiagnosticsMetrics(
        val accountsCount: Int,
        val debtsCount: Int,
        val needsCount: Int,
        val recurringCount: Int
    )

    companion object {
        const val MAX_RECEIPTS_PER_TRANSACTION = 5

        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var INSTANCE: HisaabRepository? = null

        fun getInstance(context: Context): HisaabRepository {
            return INSTANCE ?: synchronized(this) {
                val db = HisaabDatabase.getInstance(context)
                val repo = HisaabRepository(context.applicationContext, db.dao(), db)
                INSTANCE = repo
                repo
            }
        }
    }
}
