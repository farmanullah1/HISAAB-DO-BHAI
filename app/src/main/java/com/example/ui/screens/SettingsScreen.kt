package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.core.backup.BackupRestoreSummary
import com.example.core.backup.BackupVerificationReport
import com.example.core.export.StatementFormat
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.components.AddAccountDialog
import com.example.ui.components.AddCategoryDialog
import com.example.ui.components.AddRecurringRuleDialog
import com.example.ui.components.BackupRestoreSummaryDialog
import com.example.ui.components.CreateEncryptedBackupDialog
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.GlassTopBar
import com.example.ui.components.ReconciliationDialog
import com.example.ui.components.RestoreDataDialog
import com.example.ui.components.RestoreEncryptedBackupDialog
import com.example.ui.components.StatementExportDialog
import com.example.ui.components.UnencryptedJsonWarningDialog
import com.example.ui.screens.settings.GlassSectionCard
import com.example.ui.screens.settings.SettingsAccountsSectionCard
import com.example.ui.screens.settings.SettingsAppearanceSectionCard
import com.example.ui.screens.settings.SettingsBackupRestoreCard
import com.example.ui.screens.settings.SettingsCategoriesSectionCard
import com.example.ui.screens.settings.SettingsRecurringSectionCard
import com.example.ui.screens.settings.SettingsSecurityVaultCard
import com.example.ui.screens.settings.SettingsSetVaultPinDialog
import com.example.ui.screens.settings.shareExportedBackupFile
import com.example.ui.security.SecurityManager
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SettingsScreen(
    accounts: List<AccountWithBalance>,
    categories: List<CategoryEntity>,
    recurringRules: List<RecurringRuleEntity>,
    themeMode: ThemeMode = ThemeMode.LIGHT,
    amoledMode: Boolean = true,
    accentPreset: AccentPreset = AccentPreset.SOLAR_GOLD,
    useWallpaperColors: Boolean = false,
    reduceMotion: Boolean = false,
    reduceTransparency: Boolean = false,
    appLanguage: com.example.core.i18n.AppLanguage = com.example.core.i18n.AppLanguage.ENGLISH,
    glassIntensity: com.example.ui.theme.GlassIntensityPreset = com.example.ui.theme.GlassIntensityPreset.RICH,
    uiDensity: com.example.ui.theme.UiDensityPreset = com.example.ui.theme.UiDensityPreset.DEFAULT,
    fontScalePreset: com.example.ui.theme.FontScalePreset = com.example.ui.theme.FontScalePreset.DEFAULT,
    moneyFormat: com.example.core.money.MoneyFormatConfig = com.example.core.money.MoneyFormatConfig(),
    datePrefs: com.example.core.i18n.DateDisplayPrefs = com.example.core.i18n.DateDisplayPrefs(),
    budgetCycleStartDay: Int = 1,
    keypadPreset: com.example.core.finance.KeypadIncrementPreset = com.example.core.finance.KeypadIncrementPreset.BALANCED,
    homeQuickActions: List<com.example.core.finance.HomeQuickActionKey> = com.example.core.finance.HomeQuickActionKey.DEFAULT_SLOTS,
    maskedWalletIds: Set<Long> = emptySet(),
    quietHoursPreset: com.example.core.finance.QuietHoursPreset = com.example.core.finance.QuietHoursPreset.OFF,
    quietHoursBypassPrayer: Boolean = true,
    safeToSpendEnabled: Boolean = true,
    safeToSpendIncludeBills: Boolean = true,
    safeToSpendBufferPercent: Int = 10,
    zakatAutoSyncAssets: Boolean = true,
    rememberLedgerFilters: Boolean = true,
    csvDriftThresholdPercent: Int = 5,
    onSafeToSpendEnabledChange: (Boolean) -> Unit = {},
    onSafeToSpendIncludeBillsChange: (Boolean) -> Unit = {},
    onSafeToSpendBufferPercentChange: (Int) -> Unit = {},
    onZakatAutoSyncAssetsChange: (Boolean) -> Unit = {},
    onRememberLedgerFiltersChange: (Boolean) -> Unit = {},
    onCsvDriftThresholdChange: (Int) -> Unit = {},
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onAmoledModeChange: (Boolean) -> Unit = {},
    onAccentPresetChange: (AccentPreset) -> Unit = {},
    onUseWallpaperColorsChange: (Boolean) -> Unit = {},
    onReduceMotionChange: (Boolean) -> Unit = {},
    onReduceTransparencyChange: (Boolean) -> Unit = {},
    onAppLanguageChange: (com.example.core.i18n.AppLanguage) -> Unit = {},
    onGlassIntensityChange: (com.example.ui.theme.GlassIntensityPreset) -> Unit = {},
    onUiDensityChange: (com.example.ui.theme.UiDensityPreset) -> Unit = {},
    onFontScalePresetChange: (com.example.ui.theme.FontScalePreset) -> Unit = {},
    onMoneyFormatChange: (com.example.core.money.MoneyFormatConfig) -> Unit = {},
    onDatePrefsChange: (com.example.core.i18n.DateDisplayPrefs) -> Unit = {},
    onBudgetCycleStartDayChange: (Int) -> Unit = {},
    onKeypadPresetChange: (com.example.core.finance.KeypadIncrementPreset) -> Unit = {},
    onHomeQuickActionsChange: (List<com.example.core.finance.HomeQuickActionKey>) -> Unit = {},
    onToggleMaskedWallet: (Long) -> Unit = {},
    onQuietHoursChange: (com.example.core.finance.QuietHoursPreset) -> Unit = {},
    onQuietHoursBypassPrayerChange: (Boolean) -> Unit = {},
    cornerRadius: com.example.core.preferences.CornerRadiusPreset = com.example.core.preferences.CornerRadiusPreset.BALANCED,
    cardSurfaceStyle: com.example.core.preferences.CardSurfaceStyle = com.example.core.preferences.CardSurfaceStyle.HAIRLINE_GLASS,
    backdropStyle: com.example.core.preferences.BackdropStyle = com.example.core.preferences.BackdropStyle.AMBIENT_GLOW,
    fontPreset: com.example.core.preferences.AppFontPreset = com.example.core.preferences.AppFontPreset.JAKARTA_INTER,
    monoNumerals: Boolean = false,
    startupTab: com.example.core.preferences.StartupTabPreset = com.example.core.preferences.StartupTabPreset.HOME,
    navBarStyle: com.example.core.preferences.NavBarStyle = com.example.core.preferences.NavBarStyle.LABELS,
    heroCardStyle: com.example.core.preferences.HeroCardStyle = com.example.core.preferences.HeroCardStyle.BALANCE_PACE,
    greetingStyle: com.example.core.preferences.GreetingStyle = com.example.core.preferences.GreetingStyle.SALAM,
    hapticStrength: com.example.core.preferences.HapticStrengthPreset = com.example.core.preferences.HapticStrengthPreset.SUBTLE,
    confirmSoundsEnabled: Boolean = false,
    entryWorkflowPrefs: com.example.core.preferences.EntryWorkflowPrefs = com.example.core.preferences.EntryWorkflowPrefs(),
    ledgerRowPrefs: com.example.core.preferences.LedgerRowDisplayPrefs = com.example.core.preferences.LedgerRowDisplayPrefs(),
    alertCategoryPrefs: com.example.core.preferences.AlertCategoryPrefs = com.example.core.preferences.AlertCategoryPrefs(),
    zakatDefaults: com.example.core.preferences.ZakatDefaultsPrefs = com.example.core.preferences.ZakatDefaultsPrefs(),
    privacyExtras: com.example.core.preferences.PrivacyExtrasPrefs = com.example.core.preferences.PrivacyExtrasPrefs(),
    includePrefsInBackup: Boolean = true,
    savedCustomizationPresets: List<com.example.core.preferences.SavedCustomizationPreset> = emptyList(),
    homeLayoutConfig: List<com.example.core.finance.HomeSectionItemConfig> = com.example.core.finance.HomeDashboardConfigCodec.defaultConfig,
    dismissedAlertCount: Int = 0,
    onCornerRadiusChange: (com.example.core.preferences.CornerRadiusPreset) -> Unit = {},
    onCardSurfaceStyleChange: (com.example.core.preferences.CardSurfaceStyle) -> Unit = {},
    onBackdropStyleChange: (com.example.core.preferences.BackdropStyle) -> Unit = {},
    onFontPresetChange: (com.example.core.preferences.AppFontPreset) -> Unit = {},
    onMonoNumeralsChange: (Boolean) -> Unit = {},
    onStartupTabChange: (com.example.core.preferences.StartupTabPreset) -> Unit = {},
    onNavBarStyleChange: (com.example.core.preferences.NavBarStyle) -> Unit = {},
    onHeroCardStyleChange: (com.example.core.preferences.HeroCardStyle) -> Unit = {},
    onGreetingStyleChange: (com.example.core.preferences.GreetingStyle) -> Unit = {},
    onHapticStrengthChange: (com.example.core.preferences.HapticStrengthPreset) -> Unit = {},
    onConfirmSoundsChange: (Boolean) -> Unit = {},
    onEntryWorkflowChange: (com.example.core.preferences.EntryWorkflowPrefs) -> Unit = {},
    onLedgerRowPrefsChange: (com.example.core.preferences.LedgerRowDisplayPrefs) -> Unit = {},
    onAlertCategoryPrefsChange: (com.example.core.preferences.AlertCategoryPrefs) -> Unit = {},
    onZakatDefaultsChange: (com.example.core.preferences.ZakatDefaultsPrefs) -> Unit = {},
    onPrivacyExtrasChange: (com.example.core.preferences.PrivacyExtrasPrefs) -> Unit = {},
    onIncludePrefsInBackupChange: (Boolean) -> Unit = {},
    onSaveCurrentPreset: (String) -> Unit = {},
    onDeletePreset: (String) -> Unit = {},
    onExportPresetJson: () -> String = { "{}" },
    onImportPresetJson: (String) -> Result<com.example.core.preferences.CustomizationPresetPayload> = { Result.failure(IllegalStateException("Not configured")) },
    onApplyPresetPayload: (com.example.core.preferences.CustomizationPresetPayload) -> Unit = {},
    onResetAllCustomizations: () -> Unit = {},
    customThemeOverrides: com.example.core.preferences.CustomThemeOverrides = com.example.core.preferences.CustomThemeOverrides(),
    navChromeConfig: com.example.core.preferences.NavChromeConfig = com.example.core.preferences.NavChromeConfig(),
    screenCustomization: com.example.core.preferences.ScreenCustomizationConfig = com.example.core.preferences.ScreenCustomizationConfig(),
    onCustomThemeOverridesChange: (com.example.core.preferences.CustomThemeOverrides) -> Unit = {},
    onNavChromeConfigChange: (com.example.core.preferences.NavChromeConfig) -> Unit = {},
    onScreenCustomizationChange: (com.example.core.preferences.ScreenCustomizationConfig) -> Unit = {},
    onUpdateHomeLayoutConfig: (List<com.example.core.finance.HomeSectionItemConfig>) -> Unit = {},
    onResetHomeLayoutConfig: () -> Unit = {},
    onResetDismissedAlerts: () -> Unit = {},
    onAddAccount: (name: String, type: AccountType, openingPaisa: Long, colorHex: String, allowOverdraft: Boolean) -> Unit,
    onUpdateAccount: (AccountEntity) -> Unit,
    onAddCategory: (name: String, type: CategoryType, iconKey: String, colorHex: String, limitPaisa: Long?) -> Unit,
    onUpdateCategory: (CategoryEntity) -> Unit,
    onAddRecurringRule: (
        title: String,
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        categoryId: Long,
        frequency: RecurringFrequency,
        startDateEpochMs: Long,
        note: String
    ) -> Unit,
    onDeleteRecurringRule: (RecurringRuleEntity) -> Unit,
    onUpdateRecurringRule: (RecurringRuleEntity) -> Unit = {},
    onToggleRecurringRuleActive: (RecurringRuleEntity) -> Unit = {},
    onExportEncryptedBackup: (suspend (CharArray) -> File)? = null,
    onVerifyEncryptedBackup: (suspend (ByteArray, CharArray) -> Result<BackupVerificationReport>)? = null,
    onRestoreEncryptedBackup: (suspend (ByteArray, CharArray) -> Result<BackupRestoreSummary>)? = null,
    onExportJson: suspend () -> File,
    onVerifyJson: (suspend (String) -> Result<BackupVerificationReport>)? = null,
    onRestoreJson: suspend (String) -> Result<String>,
    lastBackupEpochMs: Long? = null,
    backupReminderSnoozeUntilEpochMs: Long? = null,
    onSnoozeBackupReminder: ((Long) -> Unit)? = null,
    allTransactions: List<TransactionItem> = emptyList(),
    onGenerateStatement: (suspend (periodLabel: String, filtered: List<TransactionItem>, format: StatementFormat, scopedAccountId: Long?) -> File)? = null,
    onNavigateToPrayerSettings: () -> Unit = {},
    onNavigateToWidgets: () -> Unit = {},
    onNavigateToDiagnostics: () -> Unit = {},
    onNavigateToRecurringRules: (() -> Unit)? = null,
    onReconcileAccount: ((accountId: Long, diffPaisa: Long, note: String) -> Unit)? = null,
    pinnedWalletIds: Set<Long> = emptySet(),
    openBackupOnStart: Boolean = false,
    onBackupShortcutHandled: () -> Unit = {},
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val securityManager = remember { SecurityManager.getInstance(context) }
    val isLockConfigured by securityManager.isLockConfigured.collectAsStateWithLifecycle()
    val isBiometricEnabled by securityManager.isBiometricEnabled.collectAsStateWithLifecycle()
    val isFlagSecureEnabled by securityManager.isFlagSecureEnabled.collectAsStateWithLifecycle()
    val lockTimeoutPreset by securityManager.lockTimeoutPreset.collectAsStateWithLifecycle()
    val pinLength by securityManager.pinLength.collectAsStateWithLifecycle()
    val biometricStatus = remember(isBiometricEnabled, isLockConfigured) {
        securityManager.getBiometricStatus()
    }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showQuickActionsDialog by remember { mutableStateOf(false) }
    var showHomeLayoutDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    val studioCategories = remember { listOf("All", "Presets", "Theme", "Tabs", "Screens", "Workflow", "Privacy", "Data") }

    var showAddAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }

    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    var showAddRecurringDialog by remember { mutableStateOf(false) }
    var editingRecurringRule by remember { mutableStateOf<RecurringRuleEntity?>(null) }
    var showReconciliationDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showEncryptedBackupDialog by remember { mutableStateOf(false) }
    var showEncryptedRestoreDialog by remember { mutableStateOf(false) }
    var showUnencryptedExportWarningDialog by remember { mutableStateOf(false) }
    var showStatementExportDialog by remember { mutableStateOf(false) }
    var restoreSummary by remember { mutableStateOf<BackupRestoreSummary?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var isExportingEncrypted by remember { mutableStateOf(false) }

    val studioNav = com.example.ui.theme.LocalStudioNav.current
    androidx.compose.runtime.LaunchedEffect(studioNav.pendingStudioTab) {
        val target = studioNav.pendingStudioTab
        if (target != null && target in studioCategories) {
            selectedCategory = target
            searchQuery = ""
            studioNav.onConsumeStudioTab()
        }
    }

    androidx.compose.runtime.LaunchedEffect(openBackupOnStart) {
        if (openBackupOnStart) {
            showEncryptedBackupDialog = true
            onBackupShortcutHandled()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                GlassSnackbar(
                    message = data.visuals.message,
                    actionLabel = data.visuals.actionLabel,
                    onAction = { data.performAction() }
                )
            }
        },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GlassTopBar(
                title = "Settings",
                subtitle = "Accounts, categories, backup & theme",
                showSettingsFallback = false
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth >= 600.dp
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_screen"),
                contentPadding = PaddingValues(
                    start = if (isWideScreen) 24.dp else Space.l,
                    end = if (isWideScreen) 24.dp else Space.l,
                    top = Space.m,
                    bottom = Space.xxl
                ),
                verticalArrangement = Arrangement.spacedBy(Space.l)
            ) {
                val q = searchQuery.trim().lowercase()
                fun matches(cat: String, keywords: String): Boolean {
                    val catOk = selectedCategory == "All" || selectedCategory == cat
                    val qOk = q.isEmpty() || cat.lowercase().contains(q) || keywords.lowercase().contains(q)
                    return catOk && qOk
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search customization settings...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(Radius.m),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_search_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            studioCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) },
                                    modifier = Modifier
                                        .heightIn(min = Sizes.minTouch)
                                        .testTag("settings_filter_${cat.lowercase().replace(' ', '_').replace("&", "and")}")
                                )
                            }
                        }
                    }
                }

                if (matches("Presets", "preset theme save export import json backup reset solar emerald obsidian contrast")) {
                    item {
                        com.example.ui.screens.settings.SettingsSavedPresetsCard(
                            savedPresets = savedCustomizationPresets,
                            includePrefsInBackup = includePrefsInBackup,
                            onIncludePrefsInBackupChange = onIncludePrefsInBackupChange,
                            onApplyPreset = onApplyPresetPayload,
                            onSaveCurrentPreset = onSaveCurrentPreset,
                            onDeletePreset = onDeletePreset,
                            onExportPresetJson = onExportPresetJson,
                            onImportPresetJson = onImportPresetJson,
                            onResetAllCustomizations = onResetAllCustomizations,
                            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                        )
                    }
                }

                if (matches("Theme", "theme dark light system amoled accent color palette hex rgb custom hero gradient angle sheen lattice wallpaper glass opacity border elevation radius corner font typography mono numerals density motion language")) {
                    item {
                        com.example.ui.screens.settings.StudioLiveMiniPreview(
                            overrides = customThemeOverrides,
                            navChrome = navChromeConfig,
                            screenConfig = screenCustomization
                        )
                    }
                    item {
                        SettingsAppearanceSectionCard(
                            themeMode = themeMode,
                            amoledMode = amoledMode,
                            accentPreset = accentPreset,
                            useWallpaperColors = useWallpaperColors,
                            reduceMotion = reduceMotion,
                            reduceTransparency = reduceTransparency,
                            appLanguage = appLanguage,
                            glassIntensity = glassIntensity,
                            uiDensity = uiDensity,
                            fontScalePreset = fontScalePreset,
                            cornerRadius = cornerRadius,
                            cardSurfaceStyle = cardSurfaceStyle,
                            backdropStyle = backdropStyle,
                            fontPreset = fontPreset,
                            monoNumerals = monoNumerals,
                            onThemeModeChange = onThemeModeChange,
                            onAmoledModeChange = onAmoledModeChange,
                            onAccentPresetChange = onAccentPresetChange,
                            onUseWallpaperColorsChange = onUseWallpaperColorsChange,
                            onReduceMotionChange = onReduceMotionChange,
                            onReduceTransparencyChange = onReduceTransparencyChange,
                            onAppLanguageChange = onAppLanguageChange,
                            onGlassIntensityChange = onGlassIntensityChange,
                            onUiDensityChange = onUiDensityChange,
                            onFontScalePresetChange = onFontScalePresetChange,
                            onCornerRadiusChange = onCornerRadiusChange,
                            onCardSurfaceStyleChange = onCardSurfaceStyleChange,
                            onBackdropStyleChange = onBackdropStyleChange,
                            onFontPresetChange = onFontPresetChange,
                            onMonoNumeralsChange = onMonoNumeralsChange
                        )
                    }
                    item {
                        val categoryNames = remember(categories) {
                            categories.map { it.name }.filter { it.isNotBlank() }.distinct().sorted()
                        }
                        com.example.ui.screens.settings.SettingsCustomColorBuilderCard(
                            overrides = customThemeOverrides,
                            onOverridesChange = onCustomThemeOverridesChange,
                            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            categoryNames = categoryNames
                        )
                    }
                }

                if (matches("Tabs", "tabs navigation bar reorder hide rename indicator pill underline dot glow fab floating button position style action home nav startup greeting haptics sound widgets quick actions")) {
                    if (selectedCategory == "Tabs") {
                        item {
                            com.example.ui.screens.settings.StudioLiveMiniPreview(
                                overrides = customThemeOverrides,
                                navChrome = navChromeConfig,
                                screenConfig = screenCustomization
                            )
                        }
                    }
                    item {
                        com.example.ui.screens.settings.SettingsTabAndFabStudioCard(
                            config = navChromeConfig,
                            onConfigChange = onNavChromeConfigChange,
                            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                        )
                    }
                    item {
                        com.example.ui.screens.settings.SettingsHomeNavFeelCard(
                            startupTab = startupTab,
                            navBarStyle = navBarStyle,
                            heroCardStyle = heroCardStyle,
                            greetingStyle = greetingStyle,
                            hapticStrength = hapticStrength,
                            confirmSoundsEnabled = confirmSoundsEnabled,
                            onStartupTabChange = onStartupTabChange,
                            onNavBarStyleChange = onNavBarStyleChange,
                            onHeroCardStyleChange = onHeroCardStyleChange,
                            onGreetingStyleChange = onGreetingStyleChange,
                            onHapticStrengthChange = onHapticStrengthChange,
                            onConfirmSoundsChange = onConfirmSoundsChange,
                            onOpenHomeLayoutCustomize = { showHomeLayoutDialog = true },
                            onOpenQuickActionsCustomize = { showQuickActionsDialog = true },
                            onOpenWidgetThemes = onNavigateToWidgets
                        )
                    }
                }

                if (matches("Screens", "header alignment subtitle transition slide fade scale instant book name branding home sparkline safe to spend ledger sort filter density swipe left right karz debts view settled reminder plans grid pinned recent budget threshold zakat nisab grams add transaction keypad chips templates tags receipts stay after save")) {
                    item {
                        com.example.ui.screens.settings.SettingsPerScreenStudioCard(
                            config = screenCustomization,
                            onConfigChange = onScreenCustomizationChange,
                            onOpenHomeLayoutEditor = { showHomeLayoutDialog = true },
                            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                        )
                    }
                }

                if (matches("Workflow", "formats currency date cycle keypad quick actions entry mode category note ledger row icons wallet relative dates daily totals alerts budget bills karz goals zakat nisab lunar solar prayer banner")) {
                    item {
                        com.example.ui.screens.settings.SettingsWorkflowDefaultsCard(
                            entryWorkflowPrefs = entryWorkflowPrefs,
                            ledgerRowPrefs = ledgerRowPrefs,
                            alertCategoryPrefs = alertCategoryPrefs,
                            zakatDefaults = zakatDefaults,
                            privacyExtras = privacyExtras,
                            onEntryWorkflowChange = onEntryWorkflowChange,
                            onLedgerRowPrefsChange = onLedgerRowPrefsChange,
                            onAlertCategoryPrefsChange = onAlertCategoryPrefsChange,
                            onZakatDefaultsChange = onZakatDefaultsChange,
                            onPrivacyExtrasChange = onPrivacyExtrasChange
                        )
                    }
                    item {
                        com.example.ui.screens.settings.SettingsFormatsCycleCard(
                            moneyFormat = moneyFormat,
                            datePrefs = datePrefs,
                            budgetCycleStartDay = budgetCycleStartDay,
                            keypadPreset = keypadPreset,
                            homeQuickActions = homeQuickActions,
                            onMoneyFormatChange = onMoneyFormatChange,
                            onDatePrefsChange = onDatePrefsChange,
                            onBudgetCycleStartDayChange = onBudgetCycleStartDayChange,
                            onKeypadPresetChange = onKeypadPresetChange,
                            onOpenQuickActionsCustomize = { showQuickActionsDialog = true }
                        )
                    }
                }

                if (matches("Privacy", "privacy lock timeout quiet hours prayer bypass masked wallet peek share")) {
                    item {
                        com.example.ui.screens.settings.SettingsPrivacyAlertsCard(
                            lockTimeoutPreset = lockTimeoutPreset,
                            quietHoursPreset = quietHoursPreset,
                            quietHoursBypassPrayer = quietHoursBypassPrayer,
                            accounts = accounts,
                            maskedWalletIds = maskedWalletIds,
                            onLockTimeoutChange = { securityManager.setLockTimeoutPreset(it) },
                            onQuietHoursChange = onQuietHoursChange,
                            onQuietHoursBypassPrayerChange = onQuietHoursBypassPrayerChange,
                            onToggleMaskedWallet = onToggleMaskedWallet
                        )
                    }
                }

                if (matches("Workflow", "safe to spend buffer bills zakat sync remember ledger filters csv drift")) {
                    item {
                        com.example.ui.screens.settings.SettingsSmartControlsCard(
                            safeToSpendEnabled = safeToSpendEnabled,
                            safeToSpendIncludeBills = safeToSpendIncludeBills,
                            safeToSpendBufferPercent = safeToSpendBufferPercent,
                            zakatAutoSyncAssets = zakatAutoSyncAssets,
                            rememberLedgerFilters = rememberLedgerFilters,
                            csvDriftThresholdPercent = csvDriftThresholdPercent,
                            onSafeToSpendEnabledChange = onSafeToSpendEnabledChange,
                            onSafeToSpendIncludeBillsChange = onSafeToSpendIncludeBillsChange,
                            onSafeToSpendBufferPercentChange = onSafeToSpendBufferPercentChange,
                            onZakatAutoSyncAssetsChange = onZakatAutoSyncAssetsChange,
                            onRememberLedgerFiltersChange = onRememberLedgerFiltersChange,
                            onCsvDriftThresholdChange = onCsvDriftThresholdChange,
                            onOpenRecurringOverrides = onNavigateToRecurringRules
                        )
                    }
                }

                if (matches("Data", "accounts wallets categories recurring bills reconciliation security pin backup restore encrypted json prayer widgets diagnostics about")) {

                item {
                    SettingsAccountsSectionCard(
                        accounts = accounts,
                        onAddAccount = { showAddAccountDialog = true },
                        onEditAccount = { editingAccount = it },
                        pinnedWalletIds = pinnedWalletIds
                    )
                }

                item {
                    SettingsCategoriesSectionCard(
                        categories = categories,
                        onAddCategory = { showAddCategoryDialog = true },
                        onEditCategory = { editingCategory = it }
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        if (onNavigateToRecurringRules != null) {
                            GlassSectionCard(
                                title = "RECURRING RULES MANAGER",
                                actionTitle = "Open Manager",
                                onAction = onNavigateToRecurringRules
                            ) {
                                Text(
                                    text = "View all ${recurringRules.size} recurring bills & income templates, pause/resume schedules, or log entries immediately.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }
                        SettingsRecurringSectionCard(
                            recurringRules = recurringRules,
                            onNewRule = { showAddRecurringDialog = true },
                            onEditRule = { editingRecurringRule = it },
                            onToggleRuleActive = onToggleRecurringRuleActive,
                            onDeleteRule = onDeleteRecurringRule
                        )
                    }
                }

                item {
                    GlassSectionCard(title = "FINANCIAL INTEGRITY TOOLS") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.m))
                                    .background(glass.subtleFill)
                                    .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                                    .clickable { showReconciliationDialog = true }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Balance,
                                    contentDescription = "Reconciliation",
                                    tint = colors.ink,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Account Reconciliation Tool",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Compare physical wallet/statement with Hisaab balance without automatic distortion",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    SettingsSecurityVaultCard(
                        context = context,
                        securityManager = securityManager,
                        isLockConfigured = isLockConfigured,
                        isBiometricEnabled = isBiometricEnabled,
                        isFlagSecureEnabled = isFlagSecureEnabled,
                        pinLength = pinLength,
                        biometricStatus = biometricStatus,
                        onOpenSetPinDialog = { showSetPinDialog = true }
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        if (onSnoozeBackupReminder != null) {
                            com.example.ui.components.BackupReminderCard(
                                lastBackupEpochMs = lastBackupEpochMs,
                                snoozeUntilEpochMs = backupReminderSnoozeUntilEpochMs,
                                onBackupNow = { showEncryptedBackupDialog = true },
                                onSnoozeNextMonth = onSnoozeBackupReminder
                            )
                        }
                        SettingsBackupRestoreCard(
                        lastBackupEpochMs = lastBackupEpochMs,
                        isExportingEncrypted = isExportingEncrypted,
                        isExporting = isExporting,
                        hasStatementGenerator = onGenerateStatement != null,
                        onCreateEncryptedBackup = { showEncryptedBackupDialog = true },
                        onRestoreEncryptedBackup = { showEncryptedRestoreDialog = true },
                        onExportPlainJson = { showUnencryptedExportWarningDialog = true },
                        onRestorePlainJson = { showRestoreDialog = true },
                        onExportStatement = { showStatementExportDialog = true }
                    )
                    }
                }

                item {
                    GlassSectionCard(
                        title = "PRAYER & MOSQUES TIMETABLE",
                        actionTitle = "Configure",
                        onAction = onNavigateToPrayerSettings
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Configure astronomical calculation methods (Karachi, MWL), Hanafi/Shafi Asr rules, minute adjustments, and manage your local mosque's jamaat timetable.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }

                item {
                    GlassSectionCard(
                        title = "HOME-SCREEN WIDGETS",
                        actionTitle = "Configure",
                        onAction = onNavigateToWidgets
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Configure privacy masking for prices/dues on home screen widgets, set daily dues reminders, and add widgets to your home screen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }

                item {
                    GlassSectionCard(
                        title = "DIAGNOSTICS & SYSTEM HEALTH",
                        actionTitle = "Inspect",
                        onAction = onNavigateToDiagnostics
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Inspect Room database schema version (v15), table metrics, alarm/notification status, and generate non-sensitive technical logs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }

                item {
                    GlassSectionCard(title = "ABOUT HISAAB DO BHAI") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "100% Offline & Local Privacy",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink
                                )
                            }

                            Text(
                                text = "Hisaab Do Bhai operates entirely on your device with no accounts, no telemetry, and no external AI dependencies. All monetary math uses exact integer paisa arithmetic, and account balances are derived deterministically from the ledger.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )

                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME} · Pakistani Rupee (PKR) · 100% Offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }

                }

                item {
                    Spacer(modifier = Modifier.height(30.dp))
                }
            }
        }
    }

    if (showAddAccountDialog) {
        AddAccountDialog(
            initialAccount = null,
            onDismiss = { showAddAccountDialog = false },
            onSave = { name, type, opening, colorHex, allowOverdraft ->
                onAddAccount(name, type, opening, colorHex, allowOverdraft)
                showAddAccountDialog = false
            }
        )
    }

    if (showQuickActionsDialog) {
        com.example.ui.screens.home.HomeQuickActionsCustomizeDialog(
            currentSlots = homeQuickActions,
            onSave = {
                onHomeQuickActionsChange(it)
                showQuickActionsDialog = false
            },
            onDismiss = { showQuickActionsDialog = false }
        )
    }

    if (showHomeLayoutDialog) {
        com.example.ui.screens.home.HomeCustomizeSheet(
            sections = homeLayoutConfig,
            dismissedAlertCount = dismissedAlertCount,
            onResetDismissedAlerts = onResetDismissedAlerts,
            onUpdateSections = onUpdateHomeLayoutConfig,
            onResetDefault = onResetHomeLayoutConfig,
            onDismiss = { showHomeLayoutDialog = false }
        )
    }

    editingAccount?.let { acc ->
        AddAccountDialog(
            initialAccount = acc,
            onDismiss = { editingAccount = null },
            onSave = { name, type, opening, colorHex, allowOverdraft ->
                onUpdateAccount(
                    acc.copy(
                        name = name,
                        type = type,
                        openingBalancePaisa = opening,
                        colorHex = colorHex,
                        allowOverdraft = allowOverdraft
                    )
                )
                editingAccount = null
            },
            onSaveWithCurrency = { name, type, opening, colorHex, allowOverdraft, currencyCode, fxRateMicros ->
                onUpdateAccount(
                    acc.copy(
                        name = name,
                        type = type,
                        openingBalancePaisa = opening,
                        colorHex = colorHex,
                        allowOverdraft = allowOverdraft,
                        currencyCode = currencyCode,
                        fxRateMicros = fxRateMicros
                    )
                )
                editingAccount = null
            }
        )
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            initialCategory = null,
            onDismiss = { showAddCategoryDialog = false },
            onSave = { name, type, iconKey, colorHex, limit ->
                onAddCategory(name, type, iconKey, colorHex, limit)
                showAddCategoryDialog = false
            }
        )
    }

    editingCategory?.let { cat ->
        AddCategoryDialog(
            initialCategory = cat,
            onDismiss = { editingCategory = null },
            onSave = { name, type, iconKey, colorHex, limit ->
                onUpdateCategory(
                    cat.copy(
                        name = name,
                        type = type,
                        iconKey = iconKey,
                        colorHex = colorHex,
                        monthlyLimitPaisa = limit
                    )
                )
                editingCategory = null
            }
        )
    }

    if (showAddRecurringDialog) {
        AddRecurringRuleDialog(
            accounts = accounts.map { it.account },
            categories = categories,
            onDismiss = { showAddRecurringDialog = false },
            onSave = { title, type, amount, accId, catId, freq, start, note ->
                onAddRecurringRule(title, type, amount, accId, catId, freq, start, note)
                showAddRecurringDialog = false
            }
        )
    }

    editingRecurringRule?.let { rule ->
        AddRecurringRuleDialog(
            accounts = accounts.map { it.account },
            categories = categories,
            editingRule = rule,
            onDismiss = { editingRecurringRule = null },
            onSave = { title, type, amount, accId, catId, freq, _, note ->
                onUpdateRecurringRule(
                    rule.copy(
                        title = title,
                        type = type,
                        amountPaisa = amount,
                        accountId = accId,
                        categoryId = catId,
                        frequency = freq,
                        note = note
                    )
                )
                editingRecurringRule = null
            }
        )
    }

    if (showReconciliationDialog) {
        ReconciliationDialog(
            accounts = accounts,
            onDismiss = { showReconciliationDialog = false },
            onRecordAdjustment = onReconcileAccount
        )
    }

    if (showRestoreDialog) {
        RestoreDataDialog(
            onDismiss = { showRestoreDialog = false },
            onVerify = onVerifyJson,
            onRestore = { json ->
                scope.launch {
                    val result = onRestoreJson(json)
                    showRestoreDialog = false
                    if (result.isSuccess) {
                        snackbarHostState.showSnackbar("Restore successful: ${result.getOrNull()}")
                    } else {
                        val msg = result.exceptionOrNull()?.message ?: "Invalid backup data"
                        onError("Restore failed: $msg")
                    }
                }
            }
        )
    }

    if (showEncryptedBackupDialog) {
        CreateEncryptedBackupDialog(
            onDismiss = { showEncryptedBackupDialog = false },
            onConfirm = { passphrase ->
                showEncryptedBackupDialog = false
                if (onExportEncryptedBackup != null) {
                    isExportingEncrypted = true
                    scope.launch {
                        try {
                            val file = onExportEncryptedBackup(passphrase)
                            isExportingEncrypted = false
                            shareExportedBackupFile(
                                context = context,
                                file = file,
                                mimeType = "application/octet-stream",
                                subject = "Hisaab Encrypted Backup (.hisaab)",
                                text = "Hisaab encrypted backup (${file.name}). Protect your passphrase.",
                                chooserTitle = "Save or share encrypted backup",
                                onError = onError
                            )
                            snackbarHostState.showSnackbar("Backup verified & created: ${file.name}")
                        } catch (e: Exception) {
                            isExportingEncrypted = false
                            onError("Encrypted backup failed: ${e.message ?: "Unknown error"}")
                        }
                    }
                }
            }
        )
    }

    if (showEncryptedRestoreDialog) {
        RestoreEncryptedBackupDialog(
            onDismiss = { showEncryptedRestoreDialog = false },
            onVerify = onVerifyEncryptedBackup,
            onRestore = { bytes, passphrase ->
                showEncryptedRestoreDialog = false
                if (onRestoreEncryptedBackup != null) {
                    scope.launch {
                        try {
                            val result = onRestoreEncryptedBackup(bytes, passphrase)
                            if (result.isSuccess) {
                                restoreSummary = result.getOrNull()
                            } else {
                                onError("Restore failed: ${result.exceptionOrNull()?.message ?: "Invalid passphrase or file"}")
                            }
                        } catch (e: Exception) {
                            onError("Restore failed: ${e.message ?: "Unknown error"}")
                        }
                    }
                }
            }
        )
    }

    restoreSummary?.let { summary ->
        BackupRestoreSummaryDialog(
            summary = summary,
            onDismiss = { restoreSummary = null }
        )
    }

    if (showUnencryptedExportWarningDialog) {
        UnencryptedJsonWarningDialog(
            onDismiss = { showUnencryptedExportWarningDialog = false },
            onConfirm = {
                showUnencryptedExportWarningDialog = false
                if (isExporting) return@UnencryptedJsonWarningDialog
                isExporting = true
                scope.launch {
                    try {
                        val file = onExportJson()
                        isExporting = false
                        shareExportedBackupFile(
                            context = context,
                            file = file,
                            mimeType = "application/json",
                            subject = "Hisaab Backup JSON",
                            text = "Hisaab JSON Backup file created (${file.name}).",
                            chooserTitle = "Save or share backup",
                            onError = onError
                        )
                        snackbarHostState.showSnackbar("Backup created: ${file.name}")
                    } catch (e: Exception) {
                        isExporting = false
                        onError("Backup export failed: ${e.message ?: "Unknown error"}")
                    }
                }
            }
        )
    }

    if (showSetPinDialog) {
        SettingsSetVaultPinDialog(
            securityManager = securityManager,
            onDismiss = { showSetPinDialog = false },
            onSaved = {
                showSetPinDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("Vault PIN saved and lock enabled")
                }
            }
        )
    }

    if (showStatementExportDialog && onGenerateStatement != null) {
        StatementExportDialog(
            allTransactions = allTransactions,
            accounts = accounts.map { it.account }.filter { !it.isArchived },
            onGenerateFile = onGenerateStatement,
            onDismiss = { showStatementExportDialog = false },
            onSuccess = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onError = onError
        )
    }
}
