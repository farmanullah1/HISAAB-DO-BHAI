package com.example.ui.screens

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.security.SecurityManager
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionType
import com.example.domain.Money
import com.example.ui.components.AddAccountDialog
import com.example.ui.components.AddCategoryDialog
import com.example.ui.components.AddRecurringRuleDialog
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.CreateEncryptedBackupDialog
import com.example.ui.components.RestoreEncryptedBackupDialog
import com.example.ui.components.UnencryptedJsonWarningDialog
import com.example.ui.components.BackupRestoreSummaryDialog
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.InlineErrorText
import com.example.ui.components.ReconciliationDialog
import com.example.ui.components.RestoreDataDialog
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.components.hisaabSwitchColors
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.core.backup.BackupRestoreSummary
import kotlinx.coroutines.launch
import android.os.Build
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.ui.text.font.FontWeight
import com.example.core.export.StatementFormat
import com.example.data.model.TransactionItem
import com.example.ui.components.StatementExportDialog
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.ThemeMode
import java.io.File
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private val SETTINGS_RECURRING_DATE_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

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
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onAmoledModeChange: (Boolean) -> Unit = {},
    onAccentPresetChange: (AccentPreset) -> Unit = {},
    onUseWallpaperColorsChange: (Boolean) -> Unit = {},
    onReduceMotionChange: (Boolean) -> Unit = {},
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
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val securityManager = remember { SecurityManager.getInstance(context) }
    val isLockConfigured by securityManager.isLockConfigured.collectAsStateWithLifecycle()
    val isBiometricEnabled by securityManager.isBiometricEnabled.collectAsStateWithLifecycle()
    val isFlagSecureEnabled by securityManager.isFlagSecureEnabled.collectAsStateWithLifecycle()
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HisaabTopBar(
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
                    horizontal = if (isWideScreen) 24.dp else Space.l,
                    vertical = Space.m
                ),
                verticalArrangement = Arrangement.spacedBy(Space.l)
            ) {

            // Appearance & Theme Section
            item {
                ClaySectionCard(
                    title = "APPEARANCE & THEME"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Choose Light, Dark, or System mode, switch Pure Black AMOLED for OLED battery savings, and customize your accent palette.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )

                        // Live Theme & Surface Contrast Preview Card
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.canvas,
                            border = BorderStroke(1.dp, colors.outlineStrong),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val isWallpaperActive = useWallpaperColors && Build.VERSION.SDK_INT >= 31
                                    Text(
                                        text = if (isWallpaperActive) {
                                            "LIVE PREVIEW · WALLPAPER"
                                        } else {
                                            "LIVE PREVIEW · ${accentPreset.displayName.uppercase()}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(9999.dp),
                                        color = colors.primaryContainer
                                    ) {
                                        Text(
                                            text = if (colors.isDark) (if (amoledMode) "AMOLED" else "Dark") else "Light",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.surface,
                                    border = BorderStroke(1.dp, colors.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Cash Wallet",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.ink
                                            )
                                            Text(
                                                text = "Sample card contrast check",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.inkSecondary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "+Rs. 12,500",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.income
                                            )
                                            Text(
                                                text = "−Rs. 1,450",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.expense
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3 Theme Options: Light (Default), Dark, System
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeChoiceTile(
                                title = "Light",
                                subtitle = "Default",
                                icon = Icons.Default.LightMode,
                                isSelected = themeMode == ThemeMode.LIGHT,
                                onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_light_button")
                            )

                            ThemeChoiceTile(
                                title = "Dark",
                                subtitle = "Low light",
                                icon = Icons.Default.DarkMode,
                                isSelected = themeMode == ThemeMode.DARK,
                                onClick = { onThemeModeChange(ThemeMode.DARK) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_dark_button")
                            )

                            ThemeChoiceTile(
                                title = "System",
                                subtitle = "Auto sync",
                                icon = Icons.Default.BrightnessAuto,
                                isSelected = themeMode == ThemeMode.SYSTEM,
                                onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_system_button")
                            )
                        }

                        // Curated Accent Palette Presets
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Palette, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Accent Palette",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AccentPreset.entries.forEach { preset ->
                                    val isSelected = accentPreset == preset
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) colors.primaryContainer else colors.surfaceRaised)
                                            .border(
                                                if (isSelected) 2.dp else 1.dp,
                                                if (isSelected) colors.primary else colors.outline,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { onAccentPresetChange(preset) }
                                            .padding(vertical = 10.dp, horizontal = 6.dp)
                                            .testTag("accent_preset_${preset.name.lowercase()}"),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color(preset.swatchHex))
                                                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = preset.displayName.substringBefore(' '),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.onPrimaryContainer else colors.ink
                                        )
                                    }
                                }
                            }
                        }

                        // Pure Black AMOLED mode toggle (for OLED screens)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceRaised)
                                .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Contrast,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Pure Black AMOLED Theme",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Pitch black background for OLED battery savings",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = amoledMode,
                                onCheckedChange = { onAmoledModeChange(it) },
                                colors = hisaabSwitchColors(),
                                modifier = Modifier.testTag("amoled_mode_switch")
                            )
                        }

                        // Reduce Motion Toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceRaised)
                                .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SlowMotionVideo,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Reduce Motion",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Instant theme & progress transitions without animation",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = reduceMotion,
                                onCheckedChange = { onReduceMotionChange(it) },
                                colors = hisaabSwitchColors(),
                                modifier = Modifier.testTag("reduce_motion_switch")
                            )
                        }

                        if (Build.VERSION.SDK_INT >= 31) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceRaised)
                                    .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Wallpaper Dynamic Colors",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Harmonize primary surfaces and accents with your device wallpaper",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                                Switch(
                                    checked = useWallpaperColors,
                                    onCheckedChange = { onUseWallpaperColorsChange(it) },
                                    colors = hisaabSwitchColors()
                                )
                            }
                        }
                    }
                }
            }

            // Accounts Section
            item {
                ClaySectionCard(
                    title = "ACCOUNTS & WALLETS",
                    actionTitle = "+ Add Account",
                    onAction = { showAddAccountDialog = true }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        accounts.forEach { item ->
                            val color = runCatching {
                                Color(android.graphics.Color.parseColor(item.account.colorHex))
                            }.getOrDefault(colors.primary)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceRaised)
                                    .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                    .clickable { editingAccount = item.account }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = item.account.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.ink
                                        )
                                        val typeLabel = when (item.account.type) {
                                            AccountType.CASH_WALLET -> "Cash Wallet"
                                            AccountType.BANK -> "Bank Account"
                                            AccountType.SAVINGS -> "Savings"
                                            AccountType.OTHER -> "Other"
                                        }
                                        Text(
                                            text = typeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkSecondary
                                        )
                                    }
                                }

                                Text(
                                    text = Money.formatPkr(item.balancePaisa),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink
                                )
                            }
                        }
                    }
                }
            }

            // Categories Section
            item {
                ClaySectionCard(
                    title = "CATEGORIES & BUDGET LIMITS",
                    actionTitle = "+ Add Category",
                    onAction = { showAddCategoryDialog = true }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        categories.forEach { cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceRaised)
                                    .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                    .clickable { editingCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(colors.primaryContainer.copy(alpha = 0.5f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = CategoryIconHelper.getIcon(cat.iconKey),
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.ink
                                        )
                                        Text(
                                            text = cat.type.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkSecondary
                                        )
                                    }
                                }

                                cat.monthlyLimitPaisa?.let { limit ->
                                    Text(
                                        text = "Limit: ${Money.formatPkr(limit)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recurring Rules Section
            item {
                ClaySectionCard(
                    title = "RECURRING RULES & BILLS",
                    actionTitle = "+ New Rule",
                    onAction = { showAddRecurringDialog = true }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (recurringRules.isEmpty()) {
                            Text(
                                text = "No recurring rules set. Add rent, salary, or utility schedules for automated due reminders.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        } else {
                            val sortedRules = remember(recurringRules) {
                                recurringRules.sortedByDescending { it.isActive }
                            }
                            sortedRules.forEach { rule ->
                                val nextDueLabel = remember(rule.nextDueEpochMs) {
                                    Instant.ofEpochMilli(rule.nextDueEpochMs)
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDate()
                                        .format(SETTINGS_RECURRING_DATE_FMT)
                                }
                                val freqLabel = rule.frequency.name.lowercase().replaceFirstChar { it.uppercase() }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (rule.isActive) colors.surfaceRaised else colors.surface)
                                        .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                        .clickable { editingRecurringRule = rule }
                                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                                        .testTag("edit_recurring_rule_${rule.id}"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Alarm,
                                            contentDescription = null,
                                            tint = if (rule.isActive) colors.primary else colors.inkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = rule.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (rule.isActive) colors.ink else colors.inkSecondary
                                                )
                                                if (!rule.isActive) {
                                                    Surface(
                                                        shape = RoundedCornerShape(9999.dp),
                                                        color = colors.surfaceSunken,
                                                        border = BorderStroke(1.dp, colors.outline)
                                                    ) {
                                                        Text(
                                                            text = "Paused",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.inkSecondary,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = if (rule.isActive) {
                                                    "$freqLabel · ${Money.formatPkr(rule.amountPaisa)} · Next $nextDueLabel"
                                                } else {
                                                    "$freqLabel · ${Money.formatPkr(rule.amountPaisa)} · Paused"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.inkSecondary
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onToggleRecurringRuleActive(rule) },
                                            modifier = Modifier
                                                .size(Sizes.minTouch)
                                                .testTag("toggle_recurring_rule_${rule.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (rule.isActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (rule.isActive) "Pause rule" else "Resume rule",
                                                tint = if (rule.isActive) colors.inkSecondary else colors.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteRecurringRule(rule) },
                                            modifier = Modifier
                                                .size(Sizes.minTouch)
                                                .testTag("delete_recurring_rule_${rule.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete rule",
                                                tint = colors.inkSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Financial Integrity & Reconciliation
            item {
                ClaySectionCard(title = "FINANCIAL INTEGRITY TOOLS") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceRaised)
                                .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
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

            // Biometric & Financial Vault Security Section
            item {
                ClaySectionCard(title = "BIOMETRIC LOCK & FINANCIAL VAULT") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Master App Lock Toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceRaised)
                                .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = colors.ink,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Require Lock to Open App",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Locks app after 15s in background or on launch",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = isLockConfigured,
                                onCheckedChange = { enabled ->
                                    if (enabled && !securityManager.hasVaultPin()) {
                                        showSetPinDialog = true
                                    } else {
                                        securityManager.setLockConfigured(enabled)
                                    }
                                },
                                colors = hisaabSwitchColors(),
                                modifier = Modifier.testTag("app_lock_switch")
                            )
                        }

                        // Biometric (Fingerprint/Face) Toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceRaised)
                                .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = null,
                                    tint = colors.ink,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Enable Fingerprint Biometrics",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Fast biometric unlock with device sensor",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = isBiometricEnabled,
                                onCheckedChange = { securityManager.setBiometricEnabled(it) },
                                enabled = isLockConfigured,
                                colors = hisaabSwitchColors(),
                                modifier = Modifier.testTag("biometric_switch")
                            )
                        }

                        // Change 4-digit Vault PIN Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceRaised)
                                .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                .clickable { showSetPinDialog = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Password,
                                    contentDescription = null,
                                    tint = colors.ink,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Change 4-Digit Vault PIN",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = if (securityManager.hasVaultPin()) "Custom PIN configured" else "Default PIN: 1234",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { showSetPinDialog = true },
                                border = BorderStroke(1.dp, colors.outline),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                                modifier = Modifier.heightIn(min = Sizes.minTouch).testTag("change_pin_button")
                            ) {
                                Text("Edit PIN", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        // Window FLAG_SECURE Toggle (Privacy Shield in Recents)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceRaised)
                                .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = colors.ink,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Recent Apps Privacy Shield",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Blocks system screenshots in app switcher",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = isFlagSecureEnabled,
                                onCheckedChange = { enabled ->
                                    val activity = context as? android.app.Activity
                                    securityManager.setFlagSecureEnabled(activity, enabled)
                                },
                                colors = hisaabSwitchColors(),
                                modifier = Modifier.testTag("flag_secure_switch")
                            )
                        }
                    }
                }
            }

            // Data Export & Restore Section
            item {
                ClaySectionCard(title = "DATA BACKUP & RESTORE") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val backupBadgeInfo = remember(lastBackupEpochMs) {
                            if (lastBackupEpochMs == null) {
                                Pair("No local backup recorded yet", true)
                            } else {
                                val ageDays = ((System.currentTimeMillis() - lastBackupEpochMs).coerceAtLeast(0L)) / 86_400_000L
                                val dateStr = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(lastBackupEpochMs))
                                val label = if (ageDays == 0L) "Last backup: Today ($dateStr)" else "Last backup: ${ageDays}d ago ($dateStr)"
                                Pair(label, ageDays >= 30L)
                            }
                        }
                        val badgeColor = if (backupBadgeInfo.second) colors.warning else colors.income
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backup_status_badge")
                        ) {
                            Text(
                                text = backupBadgeInfo.first,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }

                        Text(
                            text = "Hisaab backups are 100% offline and encrypted using AES-256-GCM authenticated encryption (PBKDF2-HMAC-SHA256, 310,000 iterations). Your passphrase protects your data anywhere you store it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )

                        // Primary Encrypted Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showEncryptedBackupDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("create_hisaab_backup_button")
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isExportingEncrypted) "Encrypting..." else "Encrypted Backup (.hisaab)")
                            }

                            Button(
                                onClick = { showEncryptedRestoreDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentContainer,
                                    contentColor = colors.ink
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("restore_hisaab_backup_button")
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore .hisaab")
                            }
                        }

                        HorizontalDivider(color = colors.outline, thickness = 1.dp)

                        // Secondary Plain JSON Actions
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Unencrypted Plain JSON (Advanced)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                color = colors.ink
                            )
                            Text(
                                text = "Exports plaintext JSON without password protection. Use with caution.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showUnencryptedExportWarningDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.outline),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .testTag("export_json_button")
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isExporting) "Exporting..." else "Plain JSON (Unencrypted)")
                            }

                            OutlinedButton(
                                onClick = { showRestoreDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.outline),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .testTag("restore_json_button")
                            ) {
                                Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore Plain JSON")
                            }
                        }

                        if (onGenerateStatement != null) {
                            HorizontalDivider(color = colors.outline, thickness = 1.dp)
                            OutlinedButton(
                                onClick = { showStatementExportDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.primary),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_export_statement_button")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Export Monthly Statement (PDF & CSV)")
                            }
                        }
                    }
                }
            }

            // Prayer & Mosques Timetable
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

            // Home-Screen Widgets & Finance Reminders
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

            // Diagnostics & System Health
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

            // About Hisaab Do Bhai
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
                            text = "Version 5.1 (Clay Noor) · Pakistani Rupee (PKR) · 100% Offline",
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
        var newPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showSetPinDialog = false },
            modifier = Modifier.widthIn(max = 500.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = colors.surface,
            title = {
                Text(
                    text = "Configure 4-Digit Vault PIN",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Enter a 4-digit numeric code to unlock your private ledger if fingerprint is unavailable.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = {
                            if (it.length <= 4 && it.all { c -> c.isDigit() }) {
                                newPin = it
                                pinError = ""
                            }
                        },
                        label = { Text("4-Digit PIN") },
                        singleLine = true,
                        isError = pinError.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("vault_pin_input"),
                        colors = hisaabOutlinedTextFieldColors()
                    )
                    InlineErrorText(error = pinError.ifEmpty { null })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPin.length == 4) {
                            securityManager.setVaultPin(newPin)
                            securityManager.setLockConfigured(true)
                            showSetPinDialog = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Vault PIN updated and lock enabled")
                            }
                        } else {
                            pinError = "PIN must be exactly 4 digits"
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = Sizes.minTouch).testTag("save_pin_button")
                ) {
                    Text("Save PIN")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSetPinDialog = false },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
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

@Composable
internal fun ClaySectionCard(
    title: String,
    actionTitle: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = HisaabTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, colors.outline, RoundedCornerShape(18.dp)),
        color = colors.surface,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary,
                    letterSpacing = 0.8.sp
                )

                if (actionTitle != null && onAction != null) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(9999.dp))
                            .clickable { onAction() }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(colors.accentContainer)
                                .border(1.dp, colors.accent.copy(alpha = 0.6f), RoundedCornerShape(9999.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = actionTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            content()
        }
    }
}

@Composable
private fun ThemeChoiceTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val bgColor = if (isSelected) colors.primaryContainer else colors.surfaceRaised
    val borderColor = if (isSelected) colors.primary else colors.outline
    val iconColor = if (isSelected) colors.primary else colors.inkSecondary
    val titleColor = if (isSelected) colors.ink else colors.inkSecondary

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium
            ),
            color = titleColor
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) colors.primary else colors.inkSecondary
        )
    }
}

private fun shareExportedBackupFile(
    context: Context,
    file: File,
    mimeType: String,
    subject: String,
    text: String,
    chooserTitle: String,
    onError: (String) -> Unit
) {
    val uri = runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrElse { err ->
        onError("Unable to prepare backup file for sharing: ${err.message ?: "URI error"}")
        return
    }
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }.onFailure {
        onError("No sharing app available on this device")
    }
}

