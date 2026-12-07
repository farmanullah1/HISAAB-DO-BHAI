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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.screens.settings.ClaySectionCard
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
    accentPreset: AccentPreset = AccentPreset.EMERALD_NOOR,
    useWallpaperColors: Boolean = false,
    reduceMotion: Boolean = false,
    reduceTransparency: Boolean = false,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onAmoledModeChange: (Boolean) -> Unit = {},
    onAccentPresetChange: (AccentPreset) -> Unit = {},
    onUseWallpaperColorsChange: (Boolean) -> Unit = {},
    onReduceMotionChange: (Boolean) -> Unit = {},
    onReduceTransparencyChange: (Boolean) -> Unit = {},
    onAddAccount: (name: String, type: AccountType, openingPaisa: Long, colorHex: String) -> Unit,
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
    onRestoreEncryptedBackup: (suspend (ByteArray, CharArray) -> Result<BackupRestoreSummary>)? = null,
    onExportJson: suspend () -> File,
    onRestoreJson: suspend (String) -> Result<String>,
    lastBackupEpochMs: Long? = null,
    allTransactions: List<TransactionItem> = emptyList(),
    onGenerateStatement: (suspend (periodLabel: String, filtered: List<TransactionItem>, format: StatementFormat, scopedAccountId: Long?) -> File)? = null,
    onNavigateToPrayerSettings: () -> Unit = {},
    onNavigateToWidgets: () -> Unit = {},
    onNavigateToDiagnostics: () -> Unit = {},
    onReconcileAccount: ((accountId: Long, diffPaisa: Long, note: String) -> Unit)? = null,
    pinnedWalletIds: Set<Long> = emptySet(),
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
    val pinLength by securityManager.pinLength.collectAsStateWithLifecycle()
    val biometricStatus = remember(isBiometricEnabled, isLockConfigured) {
        securityManager.getBiometricStatus()
    }
    var showSetPinDialog by remember { mutableStateOf(false) }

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
                subtitle = "Accounts, categories, backup & theme"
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
                item {
                    SettingsAppearanceSectionCard(
                        themeMode = themeMode,
                        amoledMode = amoledMode,
                        accentPreset = accentPreset,
                        useWallpaperColors = useWallpaperColors,
                        reduceMotion = reduceMotion,
                        reduceTransparency = reduceTransparency,
                        onThemeModeChange = onThemeModeChange,
                        onAmoledModeChange = onAmoledModeChange,
                        onAccentPresetChange = onAccentPresetChange,
                        onUseWallpaperColorsChange = onUseWallpaperColorsChange,
                        onReduceMotionChange = onReduceMotionChange,
                        onReduceTransparencyChange = onReduceTransparencyChange
                    )
                }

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
                    SettingsRecurringSectionCard(
                        recurringRules = recurringRules,
                        onNewRule = { showAddRecurringDialog = true },
                        onEditRule = { editingRecurringRule = it },
                        onToggleRuleActive = onToggleRecurringRuleActive,
                        onDeleteRule = onDeleteRecurringRule
                    )
                }

                item {
                    ClaySectionCard(title = "FINANCIAL INTEGRITY TOOLS") {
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

                item {
                    ClaySectionCard(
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
                    ClaySectionCard(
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
                    ClaySectionCard(
                        title = "DIAGNOSTICS & SYSTEM HEALTH",
                        actionTitle = "Inspect",
                        onAction = onNavigateToDiagnostics
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Inspect Room database schema version (v6), table metrics, alarm/notification status, and generate non-sensitive technical logs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }

                item {
                    ClaySectionCard(title = "ABOUT HISAAB DO BHAI") {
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
            onSave = { name, type, opening, colorHex ->
                onAddAccount(name, type, opening, colorHex)
                showAddAccountDialog = false
            }
        )
    }

    editingAccount?.let { acc ->
        AddAccountDialog(
            initialAccount = acc,
            onDismiss = { editingAccount = null },
            onSave = { name, type, opening, colorHex ->
                onUpdateAccount(
                    acc.copy(
                        name = name,
                        type = type,
                        openingBalancePaisa = opening,
                        colorHex = colorHex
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
