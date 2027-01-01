package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.backup.BackupRestoreSummary
import com.example.core.backup.BackupVerificationReport
import com.example.core.dues.DueItem
import com.example.core.export.StatementFormat
import com.example.core.finance.ComputedParticipantShare
import com.example.core.finance.HeroDateWindow
import com.example.core.finance.HomeSectionItemConfig
import com.example.core.finance.NetWorthSnapshot
import com.example.core.finance.SmartAlertItem
import com.example.core.sms.CustomBankRule
import com.example.data.database.ImportHistoryRecord
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.AuditLogEntity
import com.example.data.model.BudgetProgressItem
import com.example.data.model.CategoryBudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategorySpendingItem
import com.example.data.model.CategoryType
import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.data.model.ContributionStatus
import com.example.data.model.DebtDirection
import com.example.data.model.DebtKind
import com.example.data.model.DebtWithDetails
import com.example.data.model.GoalEntryEntity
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
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.model.TxnTemplateEntity
import com.example.data.model.ZakatCalculationEntity
import com.example.data.repository.HisaabRepository
import com.example.ui.security.SecurityManager
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

data class UiBannerMessage(
    val id: Long,
    val message: String,
    val isError: Boolean,
    val retryAction: (() -> Unit)? = null
)

class HisaabViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HisaabRepository.getInstance(application)
    val securityManager = SecurityManager.getInstance(application)

    private val runner = ViewModelActionRunner(application, viewModelScope)
    private val preferences = PreferencesDelegate(repository, runner)
    private val goals = GoalsNeedsDelegate(repository, runner)
    private val karz = KarzDelegate(
        scope = viewModelScope,
        debtRepository = repository.debtRepository,
        transactionRepository = repository.transactionRepository,
        runner = runner
    )
    private val kameti = KametiDelegate(repository.kametiRepository, runner)
    private val zakat = ZakatDelegate(repository.kametiRepository, runner)
    private val transactionsFlow: StateFlow<List<TransactionItem>> =
        runner.stateInSafe(repository.transactionsWithDetails, emptyList(), "transactions")
    private val home = HomeDashboardDelegate(
        repository = repository,
        preferences = preferences,
        runner = runner,
        debts = karz.debts,
        allKametis = kameti.allKametis,
        savingsGoals = goals.savingsGoals,
        transactions = transactionsFlow
    )
    private val ledger = LedgerTransactionsDelegate(
        application = application,
        repository = repository,
        transactionRepository = repository.transactionRepository,
        backupRepository = repository.backupRepository,
        runner = runner,
        activeAccounts = home.activeAccounts,
        accountsWithBalances = home.accountsWithBalances,
        expenseCategories = home.expenseCategories,
        incomeCategories = home.incomeCategories
    )

    val bannerMessage: StateFlow<UiBannerMessage?> = runner.bannerMessage
    val lastBackupEpochMs: StateFlow<Long?> = preferences.lastBackupEpochMs
    val dismissedAlertCount: StateFlow<Int> = preferences.dismissedAlertCount

    init {
        runner.launchSafe(
            errorPrefix = "Unable to initialize local ledger",
            retryAction = { retrySeed() }
        ) {
            repository.seedInitialDataIfNeeded()
        }
    }

    private fun retrySeed() {
        runner.launchSafe("Unable to initialize local ledger") {
            repository.seedInitialDataIfNeeded()
        }
    }

    fun dismissBanner() = runner.dismissBanner()
    fun retryBannerAction() = runner.retryBannerAction()
    fun reportError(message: String, retryAction: (() -> Unit)? = null) = runner.reportError(message, retryAction)
    fun reportSuccess(message: String) = runner.reportSuccess(message)

    // --- Preferences & Appearance ---
    val privacyMode: StateFlow<Boolean> = preferences.privacyMode
    fun setPrivacyMode(enabled: Boolean) = preferences.setPrivacyMode(enabled)

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
    fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)

    val amoledMode: StateFlow<Boolean> = preferences.amoledMode
    fun setAmoledMode(enabled: Boolean) = preferences.setAmoledMode(enabled)

    val accentPreset: StateFlow<AccentPreset> = preferences.accentPreset
    fun setAccentPreset(preset: AccentPreset) = preferences.setAccentPreset(preset)

    val reduceMotion: StateFlow<Boolean> = preferences.reduceMotion
    fun setReduceMotion(enabled: Boolean) = preferences.setReduceMotion(enabled)

    val reduceTransparency: StateFlow<Boolean> = preferences.reduceTransparency
    fun setReduceTransparency(enabled: Boolean) = preferences.setReduceTransparency(enabled)

    val useWallpaperColors: StateFlow<Boolean> = preferences.useWallpaperColors
    fun setUseWallpaperColors(enabled: Boolean) = preferences.setUseWallpaperColors(enabled)

    val homeLayoutConfig: StateFlow<List<HomeSectionItemConfig>> = preferences.homeLayoutConfig
    fun updateHomeLayoutConfig(items: List<HomeSectionItemConfig>) = preferences.updateHomeLayoutConfig(items)
    fun resetHomeLayoutConfig() = preferences.resetHomeLayoutConfig()

    val heroDateWindow: StateFlow<HeroDateWindow> = preferences.heroDateWindow
    fun setHeroDateWindow(window: HeroDateWindow) = preferences.setHeroDateWindow(window)
    fun toggleHeroDateWindow() = preferences.toggleHeroDateWindow()

    val appLanguage: StateFlow<com.example.core.i18n.AppLanguage> = preferences.appLanguage
    fun setAppLanguage(language: com.example.core.i18n.AppLanguage) = preferences.setAppLanguage(language)

    val activeLedgerId: StateFlow<Long> = preferences.activeLedgerId
    fun setActiveLedgerId(ledgerId: Long) = preferences.setActiveLedgerId(ledgerId)

    val moneyFormatConfig: StateFlow<com.example.core.money.MoneyFormatConfig> = preferences.moneyFormatConfig
    fun setMoneyFormatConfig(config: com.example.core.money.MoneyFormatConfig) = preferences.setMoneyFormatConfig(config)

    val dateDisplayPrefs: StateFlow<com.example.core.i18n.DateDisplayPrefs> = preferences.dateDisplayPrefs
    fun setDateDisplayPrefs(value: com.example.core.i18n.DateDisplayPrefs) = preferences.setDateDisplayPrefs(value)

    val budgetCycleStartDay: StateFlow<Int> = preferences.budgetCycleStartDay
    fun setBudgetCycleStartDay(day: Int) = preferences.setBudgetCycleStartDay(day)

    val glassIntensity: StateFlow<com.example.ui.theme.GlassIntensityPreset> = preferences.glassIntensity
    fun setGlassIntensity(preset: com.example.ui.theme.GlassIntensityPreset) = preferences.setGlassIntensity(preset)

    val uiDensity: StateFlow<com.example.ui.theme.UiDensityPreset> = preferences.uiDensity
    fun setUiDensity(preset: com.example.ui.theme.UiDensityPreset) = preferences.setUiDensity(preset)

    val fontScalePreset: StateFlow<com.example.ui.theme.FontScalePreset> = preferences.fontScalePreset
    fun setFontScalePreset(preset: com.example.ui.theme.FontScalePreset) = preferences.setFontScalePreset(preset)

    val homeQuickActions: StateFlow<List<com.example.core.finance.HomeQuickActionKey>> = preferences.homeQuickActions
    fun setHomeQuickActions(actions: List<com.example.core.finance.HomeQuickActionKey>) = preferences.setHomeQuickActions(actions)

    val keypadPreset: StateFlow<com.example.core.finance.KeypadIncrementPreset> = preferences.keypadPreset
    fun setKeypadPreset(preset: com.example.core.finance.KeypadIncrementPreset) = preferences.setKeypadPreset(preset)

    val maskedWalletIds: StateFlow<Set<Long>> = preferences.maskedWalletIds
    fun toggleMaskedWallet(accountId: Long) = preferences.toggleMaskedWallet(accountId)

    val quietHoursPreset: StateFlow<com.example.core.finance.QuietHoursPreset> = preferences.quietHoursPreset
    fun setQuietHoursPreset(preset: com.example.core.finance.QuietHoursPreset) = preferences.setQuietHoursPreset(preset)

    val quietHoursBypassPrayer: StateFlow<Boolean> = preferences.quietHoursBypassPrayer
    fun setQuietHoursBypassPrayer(bypass: Boolean) = preferences.setQuietHoursBypassPrayer(bypass)

    val safeToSpendEnabled: StateFlow<Boolean> = preferences.safeToSpendEnabled
    fun setSafeToSpendEnabled(enabled: Boolean) = preferences.setSafeToSpendEnabled(enabled)
    val safeToSpendIncludeBills: StateFlow<Boolean> = preferences.safeToSpendIncludeBills
    fun setSafeToSpendIncludeBills(include: Boolean) = preferences.setSafeToSpendIncludeBills(include)
    val safeToSpendBufferPercent: StateFlow<Int> = preferences.safeToSpendBufferPercent
    fun setSafeToSpendBufferPercent(percent: Int) = preferences.setSafeToSpendBufferPercent(percent)
    val zakatAutoSyncAssets: StateFlow<Boolean> = preferences.zakatAutoSyncAssets
    fun setZakatAutoSyncAssets(enabled: Boolean) = preferences.setZakatAutoSyncAssets(enabled)

    // --- Customization Studio ---
    val cornerRadius: StateFlow<com.example.core.preferences.CornerRadiusPreset> = preferences.cornerRadius
    fun setCornerRadius(preset: com.example.core.preferences.CornerRadiusPreset) = preferences.setCornerRadius(preset)
    val cardSurfaceStyle: StateFlow<com.example.core.preferences.CardSurfaceStyle> = preferences.cardSurfaceStyle
    fun setCardSurfaceStyle(style: com.example.core.preferences.CardSurfaceStyle) = preferences.setCardSurfaceStyle(style)
    val backdropStyle: StateFlow<com.example.core.preferences.BackdropStyle> = preferences.backdropStyle
    fun setBackdropStyle(style: com.example.core.preferences.BackdropStyle) = preferences.setBackdropStyle(style)
    val fontPreset: StateFlow<com.example.core.preferences.AppFontPreset> = preferences.fontPreset
    fun setFontPreset(preset: com.example.core.preferences.AppFontPreset) = preferences.setFontPreset(preset)
    val monoNumerals: StateFlow<Boolean> = preferences.monoNumerals
    fun setMonoNumerals(enabled: Boolean) = preferences.setMonoNumerals(enabled)
    val startupTab: StateFlow<com.example.core.preferences.StartupTabPreset> = preferences.startupTab
    fun setStartupTab(preset: com.example.core.preferences.StartupTabPreset) = preferences.setStartupTab(preset)
    val lastVisitedTab: StateFlow<String> = preferences.lastVisitedTab
    fun recordVisitedTab(tabKey: String) = preferences.recordVisitedTab(tabKey)
    val navBarStyle: StateFlow<com.example.core.preferences.NavBarStyle> = preferences.navBarStyle
    fun setNavBarStyle(style: com.example.core.preferences.NavBarStyle) = preferences.setNavBarStyle(style)
    val heroCardStyle: StateFlow<com.example.core.preferences.HeroCardStyle> = preferences.heroCardStyle
    fun setHeroCardStyle(style: com.example.core.preferences.HeroCardStyle) = preferences.setHeroCardStyle(style)
    val greetingStyle: StateFlow<com.example.core.preferences.GreetingStyle> = preferences.greetingStyle
    fun setGreetingStyle(style: com.example.core.preferences.GreetingStyle) = preferences.setGreetingStyle(style)
    val hapticStrength: StateFlow<com.example.core.preferences.HapticStrengthPreset> = preferences.hapticStrength
    fun setHapticStrength(preset: com.example.core.preferences.HapticStrengthPreset) = preferences.setHapticStrength(preset)
    val confirmSoundsEnabled: StateFlow<Boolean> = preferences.confirmSoundsEnabled
    fun setConfirmSoundsEnabled(enabled: Boolean) = preferences.setConfirmSoundsEnabled(enabled)
    val entryWorkflowPrefs: StateFlow<com.example.core.preferences.EntryWorkflowPrefs> = preferences.entryWorkflowPrefs
    fun setEntryWorkflowPrefs(value: com.example.core.preferences.EntryWorkflowPrefs) = preferences.setEntryWorkflowPrefs(value)
    val ledgerRowPrefs: StateFlow<com.example.core.preferences.LedgerRowDisplayPrefs> = preferences.ledgerRowPrefs
    fun setLedgerRowPrefs(value: com.example.core.preferences.LedgerRowDisplayPrefs) = preferences.setLedgerRowPrefs(value)
    val alertCategoryPrefs: StateFlow<com.example.core.preferences.AlertCategoryPrefs> = preferences.alertCategoryPrefs
    fun setAlertCategoryPrefs(value: com.example.core.preferences.AlertCategoryPrefs) = preferences.setAlertCategoryPrefs(value)
    val zakatDefaults: StateFlow<com.example.core.preferences.ZakatDefaultsPrefs> = preferences.zakatDefaults
    fun setZakatDefaults(value: com.example.core.preferences.ZakatDefaultsPrefs) = preferences.setZakatDefaults(value)
    val privacyExtras: StateFlow<com.example.core.preferences.PrivacyExtrasPrefs> = preferences.privacyExtras
    fun setPrivacyExtras(value: com.example.core.preferences.PrivacyExtrasPrefs) = preferences.setPrivacyExtras(value)
    val includePrefsInBackup: StateFlow<Boolean> = preferences.includePrefsInBackup
    fun setIncludePrefsInBackup(enabled: Boolean) = preferences.setIncludePrefsInBackup(enabled)
    val savedCustomizationPresets: StateFlow<List<com.example.core.preferences.SavedCustomizationPreset>> = preferences.savedCustomizationPresets
    fun saveCurrentAsPreset(name: String) = preferences.saveCurrentAsPreset(name)
    fun deleteSavedPreset(id: String) = preferences.deleteSavedPreset(id)
    fun exportCustomizationPresetJson(): String = preferences.exportCustomizationPresetJson()
    fun importCustomizationPresetJson(raw: String) = preferences.importCustomizationPresetJson(raw)
    fun applyCustomizationPayload(payload: com.example.core.preferences.CustomizationPresetPayload) = preferences.applyCustomizationPayload(payload)
    fun resetAllCustomizations() = preferences.resetAllCustomizations()
    val customThemeOverrides: StateFlow<com.example.core.preferences.CustomThemeOverrides> = preferences.customThemeOverrides
    fun setCustomThemeOverrides(value: com.example.core.preferences.CustomThemeOverrides) = preferences.setCustomThemeOverrides(value)
    val navChromeConfig: StateFlow<com.example.core.preferences.NavChromeConfig> = preferences.navChromeConfig
    fun setNavChromeConfig(value: com.example.core.preferences.NavChromeConfig) = preferences.setNavChromeConfig(value)
    val screenCustomization: StateFlow<com.example.core.preferences.ScreenCustomizationConfig> = preferences.screenCustomization
    fun setScreenCustomization(value: com.example.core.preferences.ScreenCustomizationConfig) = preferences.setScreenCustomization(value)

    // --- Room v9 Features ---
    val activeLedgerBooks: StateFlow<List<com.example.data.model.LedgerBookEntity>> =
        runner.stateInSafe(repository.activeLedgerBooks, emptyList(), "ledger books")
    val allLedgerBooks: StateFlow<List<com.example.data.model.LedgerBookEntity>> =
        runner.stateInSafe(repository.allLedgerBooks, emptyList(), "all ledger books")
    val paydayRules: StateFlow<List<com.example.data.model.PaydayRuleEntity>> =
        runner.stateInSafe(repository.paydayRules, emptyList(), "payday rules")
    val qadaLogs: StateFlow<List<com.example.data.model.QadaPrayerLogEntity>> =
        runner.stateInSafe(repository.qadaLogs, emptyList(), "qada prayer log")
    val ramadanPlans: StateFlow<List<com.example.data.model.RamadanPlanEntity>> =
        runner.stateInSafe(repository.ramadanPlans, emptyList(), "ramadan plans")
    val ramadanDailyLogs: StateFlow<List<com.example.data.model.RamadanDailyLogEntity>> =
        runner.stateInSafe(repository.ramadanDailyLogs, emptyList(), "ramadan daily checklist")
    val csvMappingProfiles: StateFlow<List<com.example.data.model.CsvMappingProfileEntity>> =
        runner.stateInSafe(repository.csvMappingProfiles, emptyList(), "csv mapping profiles")
    val snoozedPaydayMonthKeys: StateFlow<Set<String>> =
        runner.stateInSafe(repository.snoozedPaydayMonthKeys, emptySet(), "snoozed payday banners")
    val csvDriftThresholdPercent: StateFlow<Int> =
        runner.stateInSafe(repository.csvDriftThresholdPercent, 15, "csv drift threshold")
    fun setCsvDriftThresholdPercent(percent: Int) = repository.setCsvDriftThresholdPercent(percent)
    val categoryDriftThresholds: StateFlow<Map<Long, Int>> =
        runner.stateInSafe(repository.categoryDriftThresholds, emptyMap(), "category drift thresholds")
    fun setCategoryDriftThreshold(categoryId: Long, percent: Int?) =
        repository.setCategoryDriftThreshold(categoryId, percent)
    val rememberLedgerFilters: StateFlow<Boolean> =
        runner.stateInSafe(repository.rememberLedgerFilters, false, "remember ledger filters")
    fun setRememberLedgerFilters(enabled: Boolean) = repository.setRememberLedgerFilters(enabled)
    fun getLastLedgerDateWindow(): String = repository.getLastLedgerDateWindow()
    fun setLastLedgerDateWindow(name: String) = repository.setLastLedgerDateWindow(name)
    fun getLastLedgerAccountId(): Long? = repository.getLastLedgerAccountId()
    fun setLastLedgerAccountId(accountId: Long?) = repository.setLastLedgerAccountId(accountId)
    val lastDismissedCycleSnapshotPeriod: StateFlow<String?> =
        runner.stateInSafe(repository.lastDismissedCycleSnapshotPeriod, null, "cycle snapshot prompt")
    fun dismissCycleSnapshotPrompt(period: String) = repository.dismissCycleSnapshotPrompt(period)
    val autoCategoryRules: StateFlow<List<com.example.data.model.AutoCategoryRuleEntity>> =
        runner.stateInSafe(repository.autoCategoryRules, emptyList(), "auto category rules")
    val allTransactionSplits: StateFlow<List<com.example.data.model.TransactionSplitEntity>> =
        runner.stateInSafe(repository.allTransactionSplits, emptyList(), "transaction splits")
    val physicalAssets: StateFlow<List<com.example.data.model.PhysicalAssetEntity>> =
        runner.stateInSafe(repository.activePhysicalAssets, emptyList(), "physical assets")
    val subscriptionPriceLogs: StateFlow<List<com.example.data.model.SubscriptionPriceLogEntity>> =
        runner.stateInSafe(repository.allSubscriptionPriceLogs, emptyList(), "subscription price history")
    val allReceipts: StateFlow<List<com.example.data.model.ReceiptAttachmentEntity>> =
        runner.stateInSafe(repository.allReceipts, emptyList(), "receipt vault")
    val allReceiptServiceLogs: StateFlow<List<com.example.data.model.ReceiptServiceLogEntity>> =
        runner.stateInSafe(repository.allReceiptServiceLogs, emptyList(), "receipt service logs")
    val forecastScenarios: StateFlow<List<com.example.data.model.ForecastScenarioEntity>> =
        runner.stateInSafe(repository.forecastScenarios, emptyList(), "forecast scenarios")
    val allKametiContributions: StateFlow<List<com.example.data.model.KametiContributionEntity>> =
        runner.stateInSafe(repository.getAllKametiContributionsFlow(), emptyList(), "kameti contributions")
    val allKametiPayouts: StateFlow<List<com.example.data.model.KametiPayoutEntity>> =
        runner.stateInSafe(repository.getAllKametiPayoutsFlow(), emptyList(), "kameti payouts")
    val fxRateSnapshots: StateFlow<List<com.example.data.model.FxRateSnapshotEntity>> =
        runner.stateInSafe(repository.fxRateSnapshots, emptyList(), "fx rate history")

    fun logFxRateSnapshot(
        currencyCode: String,
        fxRateMicros: Long,
        epochDay: Long = java.time.LocalDate.now().toEpochDay(),
        note: String = "",
        onDone: () -> Unit = {}
    ) {
        runner.launchSafe("Unable to log FX rate") {
            repository.logFxRateSnapshot(currencyCode, fxRateMicros, epochDay, note)
            reportSuccess("Logged $currencyCode FX rate")
            onDone()
        }
    }

    fun updateFxRateSnapshot(
        snapshot: com.example.data.model.FxRateSnapshotEntity,
        fxRateMicros: Long,
        epochDay: Long,
        note: String
    ) {
        runner.launchSafe("Unable to update FX snapshot") {
            repository.updateFxRateSnapshot(snapshot, fxRateMicros, epochDay, note)
            reportSuccess("Updated ${snapshot.currencyCode} FX rate")
        }
    }

    fun deleteFxRateSnapshot(snapshot: com.example.data.model.FxRateSnapshotEntity) {
        runner.launchSafe("Unable to delete FX snapshot") {
            repository.deleteFxRateSnapshot(snapshot)
        }
    }

    fun importFxRateSnapshots(csvText: String, onDone: (Int) -> Unit = {}) {
        runner.launchSafe("Unable to import FX rate CSV") {
            val inserted = repository.importFxRateSnapshots(csvText)
            if (inserted > 0) {
                reportSuccess("Imported $inserted FX rate ${if (inserted == 1) "entry" else "entries"}")
            } else {
                reportSuccess("No new FX rate rows found to import")
            }
            onDone(inserted)
        }
    }

    private var lastBatchCategoryUndo: Map<Long, Long?> = emptyMap()

    fun batchUpdateTransactionCategory(
        ids: Set<Long>,
        categoryId: Long,
        categoryName: String,
        onDone: (Int) -> Unit = {}
    ) {
        runner.launchSafe("Unable to update categories") {
            val previousByTxId = repository.batchUpdateTransactionCategoryWithUndo(ids, categoryId)
            val updated = previousByTxId.size
            if (updated > 0) {
                lastBatchCategoryUndo = previousByTxId
                reportSuccess("Updated $updated ${if (updated == 1) "entry" else "entries"} to $categoryName")
            } else {
                lastBatchCategoryUndo = emptyMap()
                reportSuccess("No matching entries for $categoryName (transfers skipped)")
            }
            onDone(updated)
        }
    }

    fun undoLastBatchCategoryUpdate(onDone: (Int) -> Unit = {}) {
        val snapshot = lastBatchCategoryUndo
        if (snapshot.isEmpty()) return
        lastBatchCategoryUndo = emptyMap()
        runner.launchSafe("Unable to undo category update") {
            val restored = repository.restoreTransactionCategories(snapshot)
            reportSuccess("Restored categories on $restored ${if (restored == 1) "entry" else "entries"}")
            onDone(restored)
        }
    }

    private var lastBatchMoveUndo: Map<Long, Long> = emptyMap()

    fun moveTransactionsToLedger(
        ids: Set<Long>,
        targetLedgerId: Long,
        targetBookName: String? = null,
        onDone: (Int) -> Unit = {}
    ) {
        runner.launchSafe("Unable to move transactions") {
            val previousByTxId = repository.moveTransactionsToLedgerWithUndo(ids, targetLedgerId)
            val moved = previousByTxId.size
            if (moved > 0) {
                lastBatchMoveUndo = previousByTxId
                val dest = targetBookName?.takeIf { it.isNotBlank() } ?: "selected book"
                reportSuccess("Moved $moved ${if (moved == 1) "entry" else "entries"} to $dest")
            } else {
                lastBatchMoveUndo = emptyMap()
            }
            onDone(moved)
        }
    }

    fun undoLastBatchMoveToLedger(onDone: (Int) -> Unit = {}) {
        val snapshot = lastBatchMoveUndo
        if (snapshot.isEmpty()) return
        lastBatchMoveUndo = emptyMap()
        runner.launchSafe("Unable to undo book move") {
            val restored = repository.restoreTransactionLedgers(snapshot)
            reportSuccess("Moved $restored ${if (restored == 1) "entry" else "entries"} back")
            onDone(restored)
        }
    }

    fun moveAccountsToLedger(
        accountIds: Set<Long>,
        targetLedgerId: Long,
        targetBookName: String? = null,
        onDone: (Int) -> Unit = {}
    ) {
        runner.launchSafe("Unable to move wallets") {
            val moved = repository.moveAccountsToLedger(accountIds, targetLedgerId)
            val dest = targetBookName?.takeIf { it.isNotBlank() } ?: "selected book"
            reportSuccess("Moved $moved ${if (moved == 1) "wallet" else "wallets"} to $dest")
            onDone(moved)
        }
    }

    fun createLedgerBook(name: String, iconKey: String, colorHex: String, onCreated: (Long) -> Unit = {}) {
        runner.launchSafe("Unable to create book") {
            val id = repository.v9Features.createLedgerBook(name, iconKey, colorHex)
            onCreated(id)
        }
    }

    fun renameLedgerBook(book: com.example.data.model.LedgerBookEntity, newName: String) {
        runner.launchSafe("Unable to rename book") {
            repository.v9Features.renameLedgerBook(book, newName)
        }
    }

    fun updateLedgerBookDetails(
        book: com.example.data.model.LedgerBookEntity,
        name: String,
        iconKey: String,
        colorHex: String,
        onDone: () -> Unit = {}
    ) {
        runner.launchSafe("Unable to update book") {
            repository.v9Features.updateLedgerBookDetails(book, name, iconKey, colorHex)
            reportSuccess("Book updated")
            onDone()
        }
    }

    fun archiveLedgerBook(book: com.example.data.model.LedgerBookEntity, archived: Boolean) {
        runner.launchSafe("Unable to update book") {
            val changed = repository.v9Features.setLedgerBookArchived(book, archived)
            if (!changed) {
                reportSuccess(if (book.isDefault) "Default book cannot be archived" else "Keep at least one active book")
                return@launchSafe
            }
            if (archived && activeLedgerId.value == book.id) {
                setActiveLedgerId(1L)
            }
        }
    }

    fun savePaydayRule(rule: com.example.data.model.PaydayRuleEntity, onDone: () -> Unit = {}) {
        runner.launchSafe("Unable to save payday rule") {
            repository.v9Features.savePaydayRule(rule)
            onDone()
        }
    }

    fun deletePaydayRule(rule: com.example.data.model.PaydayRuleEntity) {
        runner.launchSafe("Unable to delete payday rule") {
            repository.v9Features.deletePaydayRule(rule)
        }
    }

    fun snoozePaydayRuleForMonth(ruleId: Long, monthKey: String = java.time.YearMonth.now().toString()) {
        repository.snoozePaydayRuleForMonth(ruleId, monthKey)
    }

    fun executePaydaySplit(
        rule: com.example.data.model.PaydayRuleEntity,
        actualIncomePaisa: Long,
        categoryId: Long,
        note: String = "",
        onDone: () -> Unit = {}
    ) {
        runner.launchSafe("Unable to run payday split") {
            repository.v9Features.executePaydaySplit(rule, actualIncomePaisa, categoryId, note)
            reportSuccess("Payday income & reserves saved")
            onDone()
        }
    }

    fun logQadaDelta(prayer: com.example.data.model.QadaPrayerType, delta: Int, note: String = "") {
        runner.launchSafe("Unable to update Qada count") {
            repository.v9Features.logQadaDelta(prayer, delta, note)
        }
    }

    fun upsertRamadanPlan(plan: com.example.data.model.RamadanPlanEntity, onDone: () -> Unit = {}) {
        runner.launchSafe("Unable to save Ramadan plan") {
            repository.v9Features.upsertRamadanPlan(plan)
            reportSuccess("Ramadan & Fitrana plan saved")
            onDone()
        }
    }

    fun upsertRamadanDailyLog(entry: com.example.data.model.RamadanDailyLogEntity) {
        runner.launchSafe("Unable to save daily checklist") {
            repository.v9Features.upsertRamadanDailyLog(entry)
        }
    }

    fun toggleKhatamJuz(hijriYear: Int, juzNumber: Int) {
        runner.launchSafe("Unable to update Khatam progress") {
            repository.v9Features.toggleKhatamJuz(hijriYear, juzNumber)
        }
    }

    fun saveCsvMappingProfile(profile: com.example.data.model.CsvMappingProfileEntity, onDone: () -> Unit = {}) {
        runner.launchSafe("Unable to save mapping profile") {
            repository.v9Features.saveCsvMappingProfile(profile)
            reportSuccess("CSV profile saved")
            onDone()
        }
    }

    fun deleteCsvMappingProfile(profile: com.example.data.model.CsvMappingProfileEntity) {
        runner.launchSafe("Unable to delete mapping profile") {
            repository.v9Features.deleteCsvMappingProfile(profile)
            reportSuccess("CSV profile deleted")
        }
    }

    fun updateReceiptWarranty(
        receipt: com.example.data.model.ReceiptAttachmentEntity,
        itemName: String?,
        vendorName: String?,
        expiryEpochDay: Long?,
        reminderEnabled: Boolean,
        alertLeadDays: Int = receipt.warrantyAlertLeadDays,
        claimStatus: String = receipt.warrantyClaimStatus,
        serviceLogNote: String = receipt.serviceLogNote,
        onDone: () -> Unit = {}
    ) {
        runner.launchSafe("Unable to update warranty") {
            repository.v9Features.updateReceiptWarranty(
                receipt = receipt,
                itemName = itemName,
                vendorName = vendorName,
                expiryEpochDay = expiryEpochDay,
                reminderEnabled = reminderEnabled,
                alertLeadDays = alertLeadDays,
                claimStatus = claimStatus,
                serviceLogNote = serviceLogNote
            )
            onDone()
        }
    }

    fun addReceiptServiceLog(
        receiptId: Long,
        epochDay: Long = java.time.LocalDate.now().toEpochDay(),
        status: String,
        note: String,
        costPaisa: Long = 0L,
        onDone: () -> Unit = {}
    ) {
        runner.launchSafe("Unable to add service log") {
            repository.v9Features.addReceiptServiceLog(receiptId, epochDay, status, note, costPaisa)
            reportSuccess("Service log added")
            onDone()
        }
    }

    fun deleteReceiptServiceLog(log: com.example.data.model.ReceiptServiceLogEntity) {
        runner.launchSafe("Unable to delete service log") {
            repository.v9Features.deleteReceiptServiceLog(log)
        }
    }

    fun saveForecastScenario(
        name: String,
        ledgerId: Long,
        delayKametiDays: Int,
        bonusIncomePaisa: Long,
        bonusDayOffset: Int,
        oneTimeExpensePaisa: Long,
        oneTimeExpenseDayOffset: Int,
        onDone: () -> Unit = {}
    ) {
        runner.launchSafe("Unable to save scenario") {
            repository.v9Features.saveForecastScenario(
                name = name,
                ledgerId = ledgerId,
                delayKametiDays = delayKametiDays,
                bonusIncomePaisa = bonusIncomePaisa,
                bonusDayOffset = bonusDayOffset,
                oneTimeExpensePaisa = oneTimeExpensePaisa,
                oneTimeExpenseDayOffset = oneTimeExpenseDayOffset
            )
            reportSuccess("Scenario saved")
            onDone()
        }
    }

    fun deleteForecastScenario(scenario: com.example.data.model.ForecastScenarioEntity) {
        runner.launchSafe("Unable to delete scenario") {
            repository.v9Features.deleteForecastScenario(scenario)
            reportSuccess("Scenario removed")
        }
    }

    suspend fun getExistingImportFingerprints(): Set<String> =
        repository.v9Features.getExistingFingerprints()

    fun commitCsvImport(
        rows: List<com.example.core.csv.ParsedCsvRow>,
        accountId: Long,
        expenseCategoryId: Long,
        incomeCategoryId: Long,
        ledgerId: Long = activeLedgerId.value,
        onDone: (Int) -> Unit = {}
    ) {
        runner.launchSafe("CSV import failed") {
            val count = repository.v9Features.commitCsvImport(
                rows = rows,
                accountId = accountId,
                defaultExpenseCategoryId = expenseCategoryId,
                defaultIncomeCategoryId = incomeCategoryId,
                ledgerId = ledgerId
            )
            reportSuccess("Imported $count transactions")
            onDone(count)
        }
    }

    val backupReminderSnoozeUntilEpochMs: StateFlow<Long?> = preferences.backupReminderSnoozeUntilEpochMs
    fun snoozeBackupReminderUntil(epochMs: Long?) = preferences.snoozeBackupReminderUntil(epochMs)

    val pinnedPlanRoutes: StateFlow<Set<String>> = preferences.pinnedPlanRoutes
    fun togglePinPlan(routeKey: String) = preferences.togglePinPlan(routeKey)

    val recentPlanRoutes: StateFlow<List<String>> = preferences.recentPlanRoutes
    fun recordPlanVisit(routeKey: String) = preferences.recordPlanVisit(routeKey)

    val pinnedWalletIds: StateFlow<Set<Long>> = preferences.pinnedWalletIds
    fun togglePinWallet(accountId: Long) = preferences.togglePinWallet(accountId)

    fun dismissSmartAlert(id: String) = preferences.dismissSmartAlert(id)
    fun resetDismissedAlerts() = preferences.resetDismissedAlerts()

    // --- Home Dashboard State ---
    val totalBalancePaisa: StateFlow<Long> = home.totalBalancePaisa
    val remainingBalancePaisa: StateFlow<Long> = home.remainingBalancePaisa
    val activeReservedTotalPaisa: StateFlow<Long> = home.activeReservedTotalPaisa
    val reservedAmounts: StateFlow<List<ReservedAmountEntity>> = home.reservedAmounts
    val accountAuditLogs: StateFlow<List<AuditLogEntity>> = home.accountAuditLogs
    val accountsWithBalances: StateFlow<List<AccountWithBalance>> = home.accountsWithBalances
    val activeAccounts: StateFlow<List<AccountEntity>> = home.activeAccounts
    val allCategories: StateFlow<List<CategoryEntity>> = ledger.allCategories
    val expenseCategories: StateFlow<List<CategoryEntity>> = home.expenseCategories
    val incomeCategories: StateFlow<List<CategoryEntity>> = home.incomeCategories
    val transactions: StateFlow<List<TransactionItem>> = transactionsFlow
    val monthlySummary: StateFlow<MonthlySummary> = home.monthlySummary
    val activeNeeds: StateFlow<List<NeedEntity>> = goals.activeNeeds
    val doneNeeds: StateFlow<List<NeedEntity>> = goals.doneNeeds
    val budgetProgressList: StateFlow<List<BudgetProgressItem>> = home.budgetProgressList
    val categorySpendingList: StateFlow<List<CategorySpendingItem>> = home.categorySpendingList
    val pendingRecurringItems: StateFlow<List<PendingRecurringItem>> = home.pendingRecurringItems
    val recurringRules: StateFlow<List<RecurringRuleEntity>> = ledger.recurringRules
    val debts: StateFlow<List<DebtWithDetails>> = karz.debts
    val karzSummary: StateFlow<KarzSummary> = karz.karzSummary
    val topTemplates: StateFlow<List<TxnTemplateEntity>> = goals.topTemplates
    val savingsGoals: StateFlow<List<HisaabRepository.SavingsGoalProgress>> = goals.savingsGoals
    val totalGoalsSavedPaisa: StateFlow<Long> = goals.totalGoalsSavedPaisa
    val allKametis: StateFlow<List<KametiEntity>> = kameti.allKametis
    val netWorthSnapshot: StateFlow<NetWorthSnapshot> = home.netWorthSnapshot
    val smartAlerts: StateFlow<List<SmartAlertItem>> = home.smartAlerts

    // --- Ledger & Transactions ---
    fun recordExpense(
        amountPaisa: Long,
        fromAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        onComplete: () -> Unit = {},
        onError: () -> Unit = {},
        receiptPaths: List<String> = emptyList()
    ) = ledger.recordExpense(amountPaisa, fromAccountId, categoryId, note, dateEpochMs, receiptPath, onComplete, onError, receiptPaths)

    fun recordIncome(
        amountPaisa: Long,
        toAccountId: Long,
        categoryId: Long,
        note: String,
        dateEpochMs: Long,
        receiptPath: String? = null,
        onComplete: () -> Unit = {},
        onError: () -> Unit = {},
        receiptPaths: List<String> = emptyList()
    ) = ledger.recordIncome(amountPaisa, toAccountId, categoryId, note, dateEpochMs, receiptPath, onComplete, onError, receiptPaths)

    fun recordTransfer(
        amountPaisa: Long,
        fromAccountId: Long,
        toAccountId: Long,
        note: String,
        dateEpochMs: Long,
        onComplete: () -> Unit = {},
        onError: () -> Unit = {}
    ) = ledger.recordTransfer(amountPaisa, fromAccountId, toAccountId, note, dateEpochMs, onComplete, onError)

    fun deleteTransaction(txId: Long) = ledger.deleteTransaction(txId)
    fun undoDeleteTransaction() = ledger.undoDeleteTransaction()
    fun batchDeleteTransactions(txIds: Set<Long>, onComplete: (Int) -> Unit = {}) = ledger.batchDeleteTransactions(txIds, onComplete)
    fun undoBatchDeleteTransactions() = ledger.undoBatchDeleteTransactions()
    fun batchAddTagToTransactions(txIds: Set<Long>, tag: String, onComplete: (Int) -> Unit = {}) = ledger.batchAddTagToTransactions(txIds, tag, onComplete)

    fun updateTransaction(
        txId: Long,
        type: TransactionType,
        amountPaisa: Long,
        fromAccountId: Long?,
        toAccountId: Long?,
        categoryId: Long?,
        note: String,
        dateEpochMs: Long,
        receiptPath: String?,
        onComplete: () -> Unit = {},
        onError: () -> Unit = {},
        receiptPaths: List<String>? = null
    ) = ledger.updateTransaction(txId, type, amountPaisa, fromAccountId, toAccountId, categoryId, note, dateEpochMs, receiptPath, onComplete, onError, receiptPaths)

    fun getReceiptsForTransaction(transactionId: Long): Flow<List<ReceiptAttachmentEntity>> = ledger.getReceiptsForTransaction(transactionId)
    fun addReceiptToTransaction(txId: Long, path: String) = ledger.addReceiptToTransaction(txId, path)
    fun removeReceiptFromTransaction(txId: Long, receiptId: Long) = ledger.removeReceiptFromTransaction(txId, receiptId)
    suspend fun saveReceiptImage(uri: Uri): String? = ledger.saveReceiptImage(uri)

    suspend fun exportStatement(
        periodLabel: String,
        filteredTransactions: List<TransactionItem>,
        format: StatementFormat,
        scopedAccountId: Long? = null
    ): File = ledger.exportStatement(periodLabel, filteredTransactions, format, scopedAccountId)

    fun confirmRecurringPayment(occurrenceId: Long) = ledger.confirmRecurringPayment(occurrenceId)
    fun skipRecurringPayment(occurrenceId: Long) = ledger.skipRecurringPayment(occurrenceId)
    fun addRecurringRule(title: String, type: TransactionType, amountPaisa: Long, accountId: Long, categoryId: Long, frequency: RecurringFrequency, startDateEpochMs: Long, note: String) =
        ledger.addRecurringRule(title, type, amountPaisa, accountId, categoryId, frequency, startDateEpochMs, note)
    fun updateRecurringRule(rule: RecurringRuleEntity) = ledger.updateRecurringRule(rule)
    fun updateRecurringRuleFromCsvDrift(rule: RecurringRuleEntity) {
        runner.launchSafe("Unable to update recurring rule") {
            repository.updateRecurringRule(
                rule = rule,
                priceChangeSource = com.example.data.model.SubscriptionPriceLogEntity.SOURCE_CSV_DRIFT,
                priceChangeNote = "Updated from CSV drift alert"
            )
            reportSuccess("Updated ${rule.title} and logged price change")
        }
    }
    fun toggleRecurringRuleActive(rule: RecurringRuleEntity) = ledger.toggleRecurringRuleActive(rule)
    fun deleteRecurringRule(rule: RecurringRuleEntity) = ledger.deleteRecurringRule(rule)

    fun upsertOnboardingAccount(name: String, type: AccountType, openingBalancePaisa: Long, colorHex: String, allowOverdraft: Boolean = false) =
        ledger.upsertOnboardingAccount(name, type, openingBalancePaisa, colorHex, allowOverdraft)
    fun addAccount(name: String, type: AccountType, openingBalancePaisa: Long, colorHex: String, allowOverdraft: Boolean = false) =
        ledger.addAccount(name, type, openingBalancePaisa, colorHex, allowOverdraft)
    fun updateAccount(account: AccountEntity) = ledger.updateAccount(account)
    fun reconcileAccount(accountId: Long, diffPaisa: Long, note: String) = ledger.reconcileAccount(accountId, diffPaisa, note)
    fun addCategory(name: String, type: CategoryType, iconKey: String, colorHex: String, limitPaisa: Long?) =
        ledger.addCategory(name, type, iconKey, colorHex, limitPaisa)
    fun updateCategory(category: CategoryEntity) = ledger.updateCategory(category)

    val categoryBudgets: StateFlow<List<CategoryBudgetEntity>> = ledger.categoryBudgets
    fun saveCategoryBudget(
        categoryId: Long,
        monthKey: String,
        limitPaisa: Long,
        rolloverEnabled: Boolean = false,
        carryoverPaisa: Long = 0L,
        ledgerId: Long = activeLedgerId.value,
        onComplete: () -> Unit = {}
    ) = ledger.saveCategoryBudget(categoryId, monthKey, limitPaisa, rolloverEnabled, carryoverPaisa, ledgerId, onComplete)

    fun recordQuickExpense(title: String, amountPaisa: Long, categoryName: String, onSuccess: (String) -> Unit = {}) =
        ledger.recordQuickExpense(title, amountPaisa, categoryName, onSuccess)

    // --- Backup & Vault ---
    suspend fun createEncryptedBackup(passphrase: CharArray): File = ledger.createEncryptedBackup(passphrase)
    suspend fun verifyEncryptedBackup(bytes: ByteArray, passphrase: CharArray): Result<BackupVerificationReport> = ledger.verifyEncryptedBackup(bytes, passphrase)
    suspend fun restoreEncryptedBackup(bytes: ByteArray, passphrase: CharArray): Result<BackupRestoreSummary> = ledger.restoreEncryptedBackup(bytes, passphrase)
    suspend fun exportJsonFile(): File = ledger.exportJsonFile()
    suspend fun verifyBackupJson(jsonString: String): Result<BackupVerificationReport> = ledger.verifyBackupJson(jsonString)
    suspend fun restoreDataFromJson(jsonString: String): Result<String> = ledger.restoreDataFromJson(jsonString)

    fun onVaultResetCompleted() {
        ledger.clearUndoCaches()
        goals.clearUndoCaches()
        runner.clearBanner()
        repository.reloadAllPreferences()
        runner.launchSafe("Unable to re-initialize local ledger") {
            repository.seedInitialDataIfNeeded()
        }
    }

    // --- Templates, Goals, Needs & Reserved ---
    fun saveTemplate(label: String, type: TransactionType, amountPaisa: Long?, accountId: Long?, categoryId: Long?, note: String, onComplete: () -> Unit = {}) =
        goals.saveTemplate(label, type, amountPaisa, accountId, categoryId, note, onComplete)
    fun markTemplateUsed(templateId: Long) = goals.markTemplateUsed(templateId)
    fun archiveTemplate(templateId: Long) = goals.archiveTemplate(templateId)
    fun getGoalEntries(goalId: Long): Flow<List<GoalEntryEntity>> = goals.getGoalEntries(goalId)
    fun createSavingsGoal(name: String, targetPaisa: Long, targetEpochDay: Long? = null, initialSavedPaisa: Long = 0L, onComplete: () -> Unit = {}) =
        goals.createSavingsGoal(name, targetPaisa, targetEpochDay, initialSavedPaisa, onComplete)
    fun updateSavingsGoal(goalId: Long, name: String, targetPaisa: Long, targetEpochDay: Long? = null, onComplete: () -> Unit = {}) =
        goals.updateSavingsGoal(goalId, name, targetPaisa, targetEpochDay, onComplete)
    fun addGoalContribution(goalId: Long, amountPaisa: Long, note: String = "", deductAccountId: Long? = null, onComplete: () -> Unit = {}) =
        goals.addGoalContribution(goalId, amountPaisa, note, deductAccountId, onComplete)
    fun archiveSavingsGoal(goalId: Long) = goals.archiveSavingsGoal(goalId)
    fun addNeed(name: String, pricePaisa: Long?, where: String, externalUrl: String, note: String) = goals.addNeed(name, pricePaisa, where, externalUrl, note)
    fun updateNeed(need: NeedEntity) = goals.updateNeed(need)
    fun toggleNeedDone(need: NeedEntity) = goals.toggleNeedDone(need)
    fun deleteNeed(needId: Long) = goals.deleteNeed(needId)
    fun undoDeleteNeed() = goals.undoDeleteNeed()
    fun clearAllDoneNeeds() = goals.clearAllDoneNeeds()
    fun buyNeed(need: NeedEntity, accountId: Long, actualAmountPaisa: Long, categoryId: Long? = null, onComplete: (Long) -> Unit = {}) =
        goals.buyNeed(need, accountId, actualAmountPaisa, categoryId, onComplete)
    fun addReservedAmount(
        title: String,
        amountPaisa: Long,
        targetDateEpochMs: Long?,
        note: String,
        accountId: Long? = null
    ) = goals.addReservedAmount(title, amountPaisa, targetDateEpochMs, note, accountId)
    fun updateReservedAmount(reserved: ReservedAmountEntity) = goals.updateReservedAmount(reserved)
    fun toggleReservedAmountActive(reserved: ReservedAmountEntity) = goals.toggleReservedAmountActive(reserved)
    fun deleteReservedAmount(reserved: ReservedAmountEntity) = goals.deleteReservedAmount(reserved)

    // --- Karz & Bill Splitter ---
    fun getDebtDetails(debtId: Long): Flow<DebtWithDetails?> = karz.getDebtDetails(debtId)
    fun recordBillSplit(title: String, shares: List<ComputedParticipantShare>, logMyShareAsExpense: Boolean, accountId: Long?, categoryId: Long?, onComplete: () -> Unit = {}) =
        karz.recordBillSplit(title, shares, logMyShareAsExpense, accountId, categoryId, onComplete)

    fun createDebt(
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
        kind: DebtKind = DebtKind.MONEY,
        itemDescription: String = "",
        itemQuantity: Double? = null,
        itemUnit: String = "",
        estimatedValuePaisa: Long? = null,
        receiptPath: String? = null,
        onSuccess: (Long) -> Unit = {}
    ) = karz.createDebt(personName, direction, amountPaisa, dateEpochMs, dueDateEpochMs, description, phoneNumber, notes, accountId, recordCashMovement, kind, itemDescription, itemQuantity, itemUnit, estimatedValuePaisa, receiptPath, onSuccess)

    fun recordDebtRepayment(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        note: String = "",
        returnedItemQuantity: Double? = null,
        receiptPath: String? = null,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) = karz.recordDebtRepayment(debtId, amountPaisa, dateEpochMs, accountId, recordCashMovement, note, returnedItemQuantity, receiptPath, onComplete)

    fun recordAdditionalAdvance(
        debtId: Long,
        amountPaisa: Long,
        dateEpochMs: Long,
        accountId: Long? = null,
        recordCashMovement: Boolean = false,
        note: String = "",
        additionalItemQuantity: Double? = null,
        receiptPath: String? = null,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) = karz.recordAdditionalAdvance(debtId, amountPaisa, dateEpochMs, accountId, recordCashMovement, note, additionalItemQuantity, receiptPath, onComplete)

    fun settleDebtWithAdjustment(debtId: Long, reason: String, onComplete: () -> Unit = {}) = karz.settleDebtWithAdjustment(debtId, reason, onComplete)
    fun updateDebtDueDate(debtId: Long, newDueDateEpochMs: Long?) = karz.updateDebtDueDate(debtId, newDueDateEpochMs)
    fun updateDebtDetails(debtId: Long, personName: String, notes: String, phoneNumber: String) = karz.updateDebtDetails(debtId, personName, notes, phoneNumber)
    fun deleteDebt(debtId: Long, onComplete: () -> Unit = {}) = karz.deleteDebt(debtId, onComplete)
    fun getInstallmentsForDebt(debtId: Long): Flow<List<KarzInstallmentEntity>> = karz.getInstallmentsForDebt(debtId)
    fun splitDebtIntoInstallments(debtId: Long, count: Int, isWeekly: Boolean, firstDueDateEpochDay: Long, onComplete: () -> Unit = {}) =
        karz.splitDebtIntoInstallments(debtId, count, isWeekly, firstDueDateEpochDay, onComplete)
    fun recordKarzInstallmentPayment(installment: KarzInstallmentEntity, amountPaisa: Long, accountId: Long?, recordCashMovement: Boolean, dateEpochMs: Long, note: String, receiptPath: String? = null, onComplete: () -> Unit = {}) =
        karz.recordKarzInstallmentPayment(installment, amountPaisa, accountId, recordCashMovement, dateEpochMs, note, receiptPath, onComplete)
    fun rescheduleInstallment(installment: KarzInstallmentEntity, newDueDateEpochDay: Long, onComplete: () -> Unit = {}) =
        karz.rescheduleInstallment(installment, newDueDateEpochDay, onComplete)
    fun attachReceiptToDebtEvent(eventId: Long, receiptPath: String?, onComplete: () -> Unit = {}) = karz.attachReceiptToDebtEvent(eventId, receiptPath, onComplete)
    fun scheduleKarzReminder(debtId: Long, title: String, dateEpochDay: Long, onComplete: () -> Unit = {}) = karz.scheduleKarzReminder(debtId, title, dateEpochDay, onComplete)

    // --- Kameti ---
    fun getContributionsForKameti(kametiId: Long): Flow<List<KametiContributionEntity>> = kameti.getContributionsForKameti(kametiId)
    fun getPayoutForKameti(kametiId: Long): Flow<KametiPayoutEntity?> = kameti.getPayoutForKameti(kametiId)
    fun createKameti(name: String, memberCount: Int, contributionPaisa: Long, cadence: KametiCadence, startDateEpochDay: Long, totalInstallments: Int, myPayoutInstallment: Int, expectedPayoutPaisa: Long?, note: String, customIntervalDays: Int? = null, memberNames: List<String> = emptyList(), onComplete: (Long) -> Unit = {}) =
        kameti.createKameti(name, memberCount, contributionPaisa, cadence, startDateEpochDay, totalInstallments, myPayoutInstallment, expectedPayoutPaisa, note, customIntervalDays, memberNames, onComplete)
    fun recordKametiContribution(contributionId: Long, accountId: Long, amountPaisa: Long, dateEpochDay: Long, note: String, receiptPath: String? = null, onComplete: () -> Unit = {}) =
        kameti.recordKametiContribution(contributionId, accountId, amountPaisa, dateEpochDay, note, receiptPath, onComplete)
    fun updateKametiContributionDueDate(contributionId: Long, newDueDateEpochDay: Long, shiftFollowingPending: Boolean = false) =
        kameti.updateKametiContributionDueDate(contributionId, newDueDateEpochDay, shiftFollowingPending)
    fun updateKametiContributionStatus(contributionId: Long, targetStatus: ContributionStatus, isDelayed: Boolean = false, reason: String = "") =
        kameti.updateKametiContributionStatus(contributionId, targetStatus, isDelayed, reason)
    fun attachReceiptToKametiContribution(contributionId: Long, receiptPath: String?) = kameti.attachReceiptToKametiContribution(contributionId, receiptPath)
    fun updateKametiSchedule(kametiId: Long, name: String, contributionPaisa: Long, cadence: KametiCadence, customIntervalDays: Int?, startDateEpochDay: Long, totalInstallments: Int, myPayoutInstallment: Int, expectedPayoutPaisa: Long?, memberNames: List<String>, note: String, onComplete: () -> Unit = {}) =
        kameti.updateKametiSchedule(kametiId, name, contributionPaisa, cadence, customIntervalDays, startDateEpochDay, totalInstallments, myPayoutInstallment, expectedPayoutPaisa, memberNames, note, onComplete)
    fun claimKametiPayout(payoutId: Long, kametiId: Long, accountId: Long, receivedAmountPaisa: Long, dateEpochDay: Long, note: String, onComplete: () -> Unit = {}) =
        kameti.claimKametiPayout(payoutId, kametiId, accountId, receivedAmountPaisa, dateEpochDay, note, onComplete)
    fun archiveKameti(kametiId: Long, onComplete: () -> Unit = {}) = kameti.archiveKameti(kametiId, onComplete)

    // --- Zakat & Charity ---
    val charityRecords: StateFlow<List<CharityRecordEntity>> = zakat.charityRecords
    val zakatCalculations: StateFlow<List<ZakatCalculationEntity>> = zakat.zakatCalculations
    fun saveZakatCalculation(calculation: ZakatCalculationEntity, onComplete: (Long) -> Unit = {}) = zakat.saveZakatCalculation(calculation, onComplete)
    fun recordCharityPayment(category: CharityCategory, recipientName: String, amountPaisa: Long, dateEpochDay: Long, accountId: Long?, recordCashMovement: Boolean, note: String, zakatCalculationId: Long? = null, onComplete: () -> Unit = {}) =
        zakat.recordCharityPayment(category, recipientName, amountPaisa, dateEpochDay, accountId, recordCashMovement, note, zakatCalculationId, onComplete)

    // --- Bank SMS Import ---
    val customBankRules: StateFlow<List<CustomBankRule>> = preferences.customBankRules
    fun saveCustomBankRule(rule: CustomBankRule) = preferences.saveCustomBankRule(rule)
    fun deleteCustomBankRule(ruleId: String) = preferences.deleteCustomBankRule(ruleId)
    val importHistory: StateFlow<List<ImportHistoryRecord>> = ledger.importHistory
    suspend fun hasImportFingerprint(fingerprint: String): Boolean = ledger.hasImportFingerprint(fingerprint)
    suspend fun getDuplicateImportDetail(fingerprint: String): ImportHistoryRecord? = ledger.getDuplicateImportDetail(fingerprint)
    fun importBankTransaction(type: TransactionType, amountPaisa: Long, accountId: Long, note: String, dateEpochMs: Long, fingerprint: String, categoryId: Long? = null, allowDuplicate: Boolean = false, onComplete: (Long) -> Unit = {}) =
        ledger.importBankTransaction(type, amountPaisa, accountId, note, dateEpochMs, fingerprint, categoryId, allowDuplicate, onComplete)

    // --- Custom User Reminders & Dues ---
    fun addUserReminder(title: String, dateEpochDay: Long, onComplete: () -> Unit = {}) = goals.addUserReminder(title, dateEpochDay, onComplete)
    fun toggleUserReminderDone(reminderId: Long) = goals.toggleUserReminderDone(reminderId)
    fun deleteUserReminder(reminderId: Long) = goals.deleteUserReminder(reminderId)
    fun observeDuesRange(fromDay: Long, toDay: Long): Flow<List<DueItem>> = runner.catchSafe(repository.observeDuesRange(fromDay, toDay), emptyList(), "dues calendar")

    // --- Unified Auto-Categorization Rules (Room v14) ---
    fun saveAutoCategoryRule(
        merchantPattern: String,
        matchMode: String = com.example.data.model.AutoCategoryRuleEntity.MATCH_CONTAINS,
        categoryId: Long,
        transactionType: String = com.example.data.model.AutoCategoryRuleEntity.TYPE_EXPENSE,
        priority: Int = 100,
        isEnabled: Boolean = true,
        existingId: Long = 0L,
        onDone: () -> Unit = {}
    ) {
        runner.launchSafe("Unable to save smart rule") {
            repository.saveAutoCategoryRule(merchantPattern, matchMode, categoryId, transactionType, priority, isEnabled, existingId)
            reportSuccess("Saved smart rule for \"$merchantPattern\"")
            onDone()
        }
    }

    fun setAutoCategoryRuleEnabled(rule: com.example.data.model.AutoCategoryRuleEntity, enabled: Boolean) {
        runner.launchSafe("Unable to update smart rule") {
            repository.setAutoCategoryRuleEnabled(rule, enabled)
        }
    }

    fun setAutoCategoryRulePriority(rule: com.example.data.model.AutoCategoryRuleEntity, priority: Int) {
        runner.launchSafe("Unable to reorder smart rule") {
            repository.setAutoCategoryRulePriority(rule, priority)
        }
    }

    fun deleteAutoCategoryRule(rule: com.example.data.model.AutoCategoryRuleEntity) {
        runner.launchSafe("Unable to delete smart rule") {
            repository.deleteAutoCategoryRule(rule)
            reportSuccess("Removed smart rule")
        }
    }

    // --- Multi-Category Transaction Splits (Room v14) ---
    fun observeSplitsForTransaction(transactionId: Long): Flow<List<com.example.data.model.TransactionSplitEntity>> =
        runner.catchSafe(repository.observeSplitsForTransaction(transactionId), emptyList(), "transaction splits")

    fun saveTransactionSplits(
        transactionId: Long,
        parentAmountPaisa: Long,
        lines: List<com.example.core.finance.SplitDraftLine>,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        runner.launchSafe("Unable to save split categories") {
            val result = repository.replaceTransactionSplits(transactionId, parentAmountPaisa, lines)
            result.fold(
                onSuccess = { count ->
                    val msg = if (count == 0) "Cleared split categories" else "Split across $count categories"
                    reportSuccess(msg)
                    onResult(true, null)
                },
                onFailure = { err ->
                    reportError(err.message ?: "Split total does not match receipt amount")
                    onResult(false, err.message)
                }
            )
        }
    }

    // --- Quick Monthly Snapshot Archive (Cycle-Close Prompt) ---
    fun archiveMonthlySnapshot(
        yearMonth: java.time.YearMonth,
        onDone: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        runner.launchSafe("Unable to save monthly snapshot") {
            val data = repository.buildMonthlySnapshotData(yearMonth)
            val entry = com.example.core.export.MonthlySnapshotArchive.saveSnapshot(
                getApplication<Application>().filesDir,
                data
            )
            val msg = "Archived ${entry.period} snapshot (${entry.transactionCount} entries)"
            reportSuccess(msg)
            onDone(true, msg)
        }
    }

    // --- v20 Physical Assets & Envelope Rebalancing ---
    fun savePhysicalAsset(asset: com.example.data.model.PhysicalAssetEntity, onDone: () -> Unit = {}) {
        runner.launchSafe("Unable to save asset") {
            repository.savePhysicalAsset(asset)
            reportSuccess("Saved ${asset.name}")
            onDone()
        }
    }

    fun deletePhysicalAsset(asset: com.example.data.model.PhysicalAssetEntity) {
        runner.launchSafe("Unable to delete asset") {
            repository.deletePhysicalAsset(asset)
            reportSuccess("Removed ${asset.name}")
        }
    }

    fun rebalanceCategoryBudgets(
        sourceCategoryId: Long,
        targetCategoryId: Long,
        monthKey: String,
        sourceCurrentLimitPaisa: Long,
        sourceSpentPaisa: Long,
        targetCurrentLimitPaisa: Long,
        shiftAmountPaisa: Long,
        ledgerId: Long = activeLedgerId.value,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        runner.launchSafe("Unable to rebalance budgets") {
            val result = repository.rebalanceCategoryBudgets(
                sourceCategoryId, targetCategoryId, monthKey,
                sourceCurrentLimitPaisa, sourceSpentPaisa,
                targetCurrentLimitPaisa, shiftAmountPaisa, ledgerId
            )
            result.fold(
                onSuccess = {
                    reportSuccess("Rebalanced budget envelopes")
                    onResult(true, null)
                },
                onFailure = { err ->
                    reportError(err.message ?: "Unable to rebalance envelopes")
                    onResult(false, err.message)
                }
            )
        }
    }
}
