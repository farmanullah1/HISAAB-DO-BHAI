package com.example.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.preferences.AlertCategoryPrefs
import com.example.core.preferences.BuiltInThemePresets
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
import com.example.ui.components.LocalHaptics
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes

@Composable
internal fun StudioSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.minTouch)
            .clip(RoundedCornerShape(Radius.m))
            .background(glass.subtleFill)
            .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = hisaabSwitchColors(),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
internal fun SettingsSavedPresetsCard(
    savedPresets: List<SavedCustomizationPreset>,
    includePrefsInBackup: Boolean,
    onIncludePrefsInBackupChange: (Boolean) -> Unit,
    onApplyPreset: (CustomizationPresetPayload) -> Unit,
    onSaveCurrentPreset: (String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onExportPresetJson: () -> String,
    onImportPresetJson: (String) -> Result<CustomizationPresetPayload>,
    onResetAllCustomizations: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val context = LocalContext.current
    val haptics = LocalHaptics.current

    var showSaveDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    GlassSectionCard(title = "THEME PRESETS & BACKUP") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                Text(
                    text = "Built-in Starter Looks",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BuiltInThemePresets.ALL.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(Radius.m),
                                color = glass.subtleFill,
                                border = BorderStroke(1.dp, glass.borderEdge),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.m))
                                    .clickable {
                                        haptics?.confirm()
                                        onApplyPreset(preset.payload)
                                        onFeedback("Applied \"${preset.name}\"")
                                    }
                                    .testTag("builtin_preset_${preset.id}")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${preset.payload.themeMode.lowercase().replaceFirstChar { it.uppercase() }} · ${preset.payload.cardSurfaceStyle.lowercase().replace('_', ' ')}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (savedPresets.isNotEmpty()) {
                Text(
                    text = "Your Saved Presets (${savedPresets.size}/${PreferencesPresetCodec.MAX_SAVED_PRESETS})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    savedPresets.forEach { saved ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.m))
                                .background(glass.subtleFill)
                                .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                                .clickable {
                                    haptics?.confirm()
                                    onApplyPreset(saved.payload)
                                    onFeedback("Applied \"${saved.name}\"")
                                }
                                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                .testTag("saved_preset_${saved.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = saved.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Tap to apply",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics?.tick()
                                    onDeletePreset(saved.id)
                                    onFeedback("Deleted \"${saved.name}\"")
                                },
                                modifier = Modifier.testTag("delete_preset_${saved.id}")
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Delete preset ${saved.name}",
                                    tint = colors.expense
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        presetName = ""
                        showSaveDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("save_preset_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save Look", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val json = onExportPresetJson()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Hisaab Preset", json))
                        haptics?.confirm()
                        onFeedback("Preset JSON copied to clipboard")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("copy_preset_json_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy JSON", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        importText = ""
                        importError = null
                        showImportDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("import_preset_json_button")
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import JSON", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("reset_customizations_button")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = colors.expense, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset Style", color = colors.expense, maxLines = 1)
                }
            }

            StudioSwitchRow(
                title = "Include look in backups",
                subtitle = "Embed theme & studio preferences inside encrypted .hisaab and JSON backups",
                checked = includePrefsInBackup,
                onCheckedChange = onIncludePrefsInBackupChange,
                testTag = "include_prefs_backup_switch"
            )
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Current Look") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it.take(32) },
                    label = { Text("Preset name") },
                    placeholder = { Text("e.g., Late Night Gold") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("preset_name_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = presetName.trim().ifBlank { "My Look" }
                        onSaveCurrentPreset(trimmed)
                        showSaveDialog = false
                        haptics?.confirm()
                        onFeedback("Saved \"$trimmed\"")
                    },
                    modifier = Modifier.testTag("confirm_save_preset_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Preset JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = importText,
                        onValueChange = {
                            importText = it
                            importError = null
                        },
                        label = { Text("Paste exported preset JSON") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("import_preset_input")
                    )
                    importError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.expense)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportPresetJson(importText).fold(
                            onSuccess = {
                                showImportDialog = false
                                haptics?.confirm()
                                onFeedback("Imported customization preset")
                            },
                            onFailure = { err ->
                                importError = err.message ?: "Invalid preset JSON"
                            }
                        )
                    },
                    modifier = Modifier.testTag("confirm_import_preset_button")
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Customizations?") },
            text = {
                Text("This resets theme, fonts, glass style, Home card order, and studio defaults back to Solar Classic. Your transactions, wallets, and backups stay untouched.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetAllCustomizations()
                        showResetConfirm = false
                        haptics?.confirm()
                        onFeedback("Customizations reset to default")
                    },
                    modifier = Modifier.testTag("confirm_reset_customizations_button")
                ) { Text("Reset", color = colors.expense) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun SettingsHomeNavFeelCard(
    startupTab: StartupTabPreset,
    navBarStyle: NavBarStyle,
    heroCardStyle: HeroCardStyle,
    greetingStyle: GreetingStyle,
    hapticStrength: HapticStrengthPreset,
    confirmSoundsEnabled: Boolean,
    onStartupTabChange: (StartupTabPreset) -> Unit,
    onNavBarStyleChange: (NavBarStyle) -> Unit,
    onHeroCardStyleChange: (HeroCardStyle) -> Unit,
    onGreetingStyleChange: (GreetingStyle) -> Unit,
    onHapticStrengthChange: (HapticStrengthPreset) -> Unit,
    onConfirmSoundsChange: (Boolean) -> Unit,
    onOpenHomeLayoutCustomize: () -> Unit,
    onOpenQuickActionsCustomize: () -> Unit,
    onOpenWidgetThemes: () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val haptics = LocalHaptics.current

    GlassSectionCard(title = "HOME, NAVIGATION & FEEL") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenHomeLayoutCustomize,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("open_home_layout_customizer")
                ) {
                    Icon(Icons.Default.DashboardCustomize, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Home Cards", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenWidgetThemes,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("open_widget_themes_button")
                ) {
                    Icon(Icons.Default.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Widgets", maxLines = 1)
                }
            }

            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = glass.subtleFill,
                border = BorderStroke(1.dp, glass.borderEdge),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(Radius.m))
                    .clickable(onClick = onOpenQuickActionsCustomize)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("open_quick_actions_from_studio")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Home Quick Actions", style = MaterialTheme.typography.titleSmall, color = colors.ink)
                        Text("Customize shortcut buttons on the Home dashboard", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    }
                    Text("Edit", style = MaterialTheme.typography.labelLarge, color = colors.primary, fontWeight = FontWeight.Bold)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Default Startup Tab", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.ink)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StartupTabPreset.entries.chunked(3).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { preset ->
                                PresetChip(
                                    label = preset.label,
                                    selected = startupTab == preset,
                                    onClick = { onStartupTabChange(preset) },
                                    modifier = Modifier.weight(1f).testTag("startup_tab_${preset.name.lowercase()}")
                                )
                            }
                            if (row.size < 3) Spacer(Modifier.weight((3 - row.size).toFloat()))
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Navigation Bar Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.ink)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavBarStyle.entries.forEach { style ->
                        PresetChip(
                            label = style.label,
                            selected = navBarStyle == style,
                            onClick = { onNavBarStyleChange(style) },
                            modifier = Modifier.weight(1f).testTag("nav_bar_style_${style.name.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Home Hero Card", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.ink)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HeroCardStyle.entries.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { style ->
                                PresetChip(
                                    label = style.label,
                                    selected = heroCardStyle == style,
                                    onClick = { onHeroCardStyleChange(style) },
                                    modifier = Modifier.weight(1f).testTag("hero_card_style_${style.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Home Greeting Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.ink)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GreetingStyle.entries.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { style ->
                                PresetChip(
                                    label = style.label,
                                    selected = greetingStyle == style,
                                    onClick = { onGreetingStyleChange(style) },
                                    modifier = Modifier.weight(1f).testTag("greeting_style_${style.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Haptic Strength", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.ink)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HapticStrengthPreset.entries.forEach { preset ->
                        PresetChip(
                            label = preset.label,
                            selected = hapticStrength == preset,
                            onClick = {
                                onHapticStrengthChange(preset)
                                if (preset != HapticStrengthPreset.OFF) haptics?.tick()
                            },
                            modifier = Modifier.weight(1f).testTag("haptic_strength_${preset.name.lowercase()}")
                        )
                    }
                }
            }

            StudioSwitchRow(
                title = "Confirmation Click Sounds",
                subtitle = "Play a subtle system click on save and preset confirmations",
                checked = confirmSoundsEnabled,
                onCheckedChange = onConfirmSoundsChange,
                testTag = "confirm_sounds_switch"
            )
        }
    }
}

@Composable
internal fun SettingsWorkflowDefaultsCard(
    entryWorkflowPrefs: EntryWorkflowPrefs,
    ledgerRowPrefs: LedgerRowDisplayPrefs,
    alertCategoryPrefs: AlertCategoryPrefs,
    zakatDefaults: ZakatDefaultsPrefs,
    privacyExtras: PrivacyExtrasPrefs,
    onEntryWorkflowChange: (EntryWorkflowPrefs) -> Unit,
    onLedgerRowPrefsChange: (LedgerRowDisplayPrefs) -> Unit,
    onAlertCategoryPrefsChange: (AlertCategoryPrefs) -> Unit,
    onZakatDefaultsChange: (ZakatDefaultsPrefs) -> Unit,
    onPrivacyExtrasChange: (PrivacyExtrasPrefs) -> Unit
) {
    val colors = HisaabTheme.colors

    GlassSectionCard(title = "WORKFLOW, ALERTS & ZAKAT DEFAULTS") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Default Entry Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.ink)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DefaultEntryMode.entries.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { mode ->
                                PresetChip(
                                    label = mode.label,
                                    selected = entryWorkflowPrefs.defaultEntryMode == mode,
                                    onClick = { onEntryWorkflowChange(entryWorkflowPrefs.copy(defaultEntryMode = mode)) },
                                    modifier = Modifier.weight(1f).testTag("entry_mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Amount Keypad Layout", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.ink)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeypadLayoutPreset.entries.forEach { preset ->
                        PresetChip(
                            label = preset.label,
                            selected = entryWorkflowPrefs.keypadLayout == preset,
                            onClick = { onEntryWorkflowChange(entryWorkflowPrefs.copy(keypadLayout = preset)) },
                            modifier = Modifier.weight(1f).testTag("keypad_layout_${preset.name.lowercase()}")
                        )
                    }
                }
            }

            StudioSwitchRow(
                title = "Require Category",
                subtitle = "Prompt to pick a category before saving expenses or income",
                checked = entryWorkflowPrefs.requireCategory,
                onCheckedChange = { onEntryWorkflowChange(entryWorkflowPrefs.copy(requireCategory = it)) },
                testTag = "require_category_switch"
            )
            StudioSwitchRow(
                title = "Auto-focus Note Field",
                subtitle = "Open the note input automatically when adding an entry",
                checked = entryWorkflowPrefs.autoFocusNote,
                onCheckedChange = { onEntryWorkflowChange(entryWorkflowPrefs.copy(autoFocusNote = it)) },
                testTag = "auto_focus_note_switch"
            )

            Spacer(Modifier.height(4.dp))
            Text("Ledger Row Display", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.ink)
            StudioSwitchRow(
                title = "Show Category Icons",
                subtitle = "Display colored icon badges next to each entry",
                checked = ledgerRowPrefs.showCategoryIcons,
                onCheckedChange = { onLedgerRowPrefsChange(ledgerRowPrefs.copy(showCategoryIcons = it)) },
                testTag = "row_category_icons_switch"
            )
            StudioSwitchRow(
                title = "Show Wallet Badge",
                subtitle = "Show which account paid or received the entry",
                checked = ledgerRowPrefs.showWalletBadge,
                onCheckedChange = { onLedgerRowPrefsChange(ledgerRowPrefs.copy(showWalletBadge = it)) },
                testTag = "row_wallet_badge_switch"
            )
            StudioSwitchRow(
                title = "Show Relative Dates",
                subtitle = "Display Today / Yesterday instead of full dates",
                checked = ledgerRowPrefs.showRelativeDates,
                onCheckedChange = { onLedgerRowPrefsChange(ledgerRowPrefs.copy(showRelativeDates = it)) },
                testTag = "row_relative_dates_switch"
            )
            StudioSwitchRow(
                title = "Show Daily Totals",
                subtitle = "Show net spending totals on each day header",
                checked = ledgerRowPrefs.showDailyTotals,
                onCheckedChange = { onLedgerRowPrefsChange(ledgerRowPrefs.copy(showDailyTotals = it)) },
                testTag = "row_daily_totals_switch"
            )

            Spacer(Modifier.height(4.dp))
            Text("Smart Alert Categories", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.ink)
            StudioSwitchRow(
                title = "Budget Warnings",
                subtitle = "Warn when category spending approaches monthly limits",
                checked = alertCategoryPrefs.budgetWarnings,
                onCheckedChange = { onAlertCategoryPrefsChange(alertCategoryPrefs.copy(budgetWarnings = it)) },
                testTag = "alert_budget_switch"
            )
            StudioSwitchRow(
                title = "Upcoming Bill Reminders",
                subtitle = "Show alerts for due recurring bills and kametis",
                checked = alertCategoryPrefs.billReminders,
                onCheckedChange = { onAlertCategoryPrefsChange(alertCategoryPrefs.copy(billReminders = it)) },
                testTag = "alert_bills_switch"
            )
            StudioSwitchRow(
                title = "Overdue Karz Nudges",
                subtitle = "Highlight overdue receivables and payables",
                checked = alertCategoryPrefs.karzOverdue,
                onCheckedChange = { onAlertCategoryPrefsChange(alertCategoryPrefs.copy(karzOverdue = it)) },
                testTag = "alert_karz_switch"
            )
            StudioSwitchRow(
                title = "Savings Goal Pace",
                subtitle = "Notify when a goal falls behind its target date",
                checked = alertCategoryPrefs.goalPace,
                onCheckedChange = { onAlertCategoryPrefsChange(alertCategoryPrefs.copy(goalPace = it)) },
                testTag = "alert_goal_pace_switch"
            )
            StudioSwitchRow(
                title = "Backup Reminder Nudge",
                subtitle = "Remind periodically to create an encrypted backup",
                checked = alertCategoryPrefs.backupNudge,
                onCheckedChange = { onAlertCategoryPrefsChange(alertCategoryPrefs.copy(backupNudge = it)) },
                testTag = "alert_backup_switch"
            )

            Spacer(Modifier.height(4.dp))
            Text("Zakat & Prayer Defaults", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.ink)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZakatNisabBasis.entries.forEach { basis ->
                    PresetChip(
                        label = basis.label.substringBefore(" ("),
                        selected = zakatDefaults.nisabBasis == basis,
                        onClick = { onZakatDefaultsChange(zakatDefaults.copy(nisabBasis = basis)) },
                        modifier = Modifier.weight(1f).testTag("zakat_nisab_${basis.name.lowercase()}")
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZakatRateBasis.entries.forEach { rate ->
                    PresetChip(
                        label = rate.label,
                        selected = zakatDefaults.rateBasis == rate,
                        onClick = { onZakatDefaultsChange(zakatDefaults.copy(rateBasis = rate)) },
                        modifier = Modifier.weight(1f).testTag("zakat_rate_${rate.name.lowercase()}")
                    )
                }
            }
            StudioSwitchRow(
                title = "Show Prayer Banner on Home",
                subtitle = "Keep next Salah time visible on the dashboard",
                checked = zakatDefaults.showPrayerBanner,
                onCheckedChange = { onZakatDefaultsChange(zakatDefaults.copy(showPrayerBanner = it)) },
                testTag = "show_prayer_banner_switch"
            )

            Spacer(Modifier.height(4.dp))
            Text("Extra Privacy Controls", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.ink)
            StudioSwitchRow(
                title = "Tap-to-Reveal Peek",
                subtitle = "Tap masked balance on Home to briefly peek when Privacy Mode is on",
                checked = privacyExtras.privacyPeekEnabled,
                onCheckedChange = { onPrivacyExtrasChange(privacyExtras.copy(privacyPeekEnabled = it)) },
                testTag = "privacy_peek_switch"
            )
            StudioSwitchRow(
                title = "Hide Details on Shares by Default",
                subtitle = "Pre-enable privacy masking on exported Karz & receipt cards",
                checked = privacyExtras.defaultShareHideDetails,
                onCheckedChange = { onPrivacyExtrasChange(privacyExtras.copy(defaultShareHideDetails = it)) },
                testTag = "default_share_hide_details_switch"
            )
        }
    }
}
