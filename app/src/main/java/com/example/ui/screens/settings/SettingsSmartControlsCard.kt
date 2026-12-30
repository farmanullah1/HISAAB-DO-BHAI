package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.AppPreferencesStore
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes

/**
 * Unified Settings card exposing v20 Smart Controls & Workflow presets:
 * Safe-to-Spend rules & buffer, Zakat asset auto-sync, Ledger filter memory,
 * and default recurring bill drift threshold (+ shortcut to per-category overrides).
 */
@Composable
fun SettingsSmartControlsCard(
    safeToSpendEnabled: Boolean,
    safeToSpendIncludeBills: Boolean,
    safeToSpendBufferPercent: Int,
    zakatAutoSyncAssets: Boolean,
    rememberLedgerFilters: Boolean,
    csvDriftThresholdPercent: Int,
    onSafeToSpendEnabledChange: (Boolean) -> Unit,
    onSafeToSpendIncludeBillsChange: (Boolean) -> Unit,
    onSafeToSpendBufferPercentChange: (Int) -> Unit,
    onZakatAutoSyncAssetsChange: (Boolean) -> Unit,
    onRememberLedgerFiltersChange: (Boolean) -> Unit,
    onCsvDriftThresholdChange: (Int) -> Unit,
    onOpenRecurringOverrides: (() -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass

    GlassSectionCard(title = "Smart Controls & Workflows") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsToggleRow(
                title = "Safe-to-Spend on Home",
                subtitle = "Show your daily spending allowance based on cycle days and reserves",
                checked = safeToSpendEnabled,
                onCheckedChange = onSafeToSpendEnabledChange,
                testTag = "settings_safe_to_spend_switch"
            )

            if (safeToSpendEnabled) {
                SettingsToggleRow(
                    title = "Subtract upcoming cycle bills",
                    subtitle = "Hold back active recurring expenses due before your next cycle",
                    checked = safeToSpendIncludeBills,
                    onCheckedChange = onSafeToSpendIncludeBillsChange,
                    testTag = "settings_safe_include_bills_switch"
                )

                PresetLabelRow(Icons.Default.Speed, "Daily safety buffer")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 10, 20).forEach { pct ->
                        PresetChip(
                            label = if (pct == 0) "None" else "$pct%",
                            selected = safeToSpendBufferPercent == pct,
                            onClick = { onSafeToSpendBufferPercentChange(pct) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_buffer_pct_$pct")
                        )
                    }
                }
            }

            SettingsToggleRow(
                title = "Auto-sync Gold & Silver to Zakat",
                subtitle = "Pre-fill Zakat weights from active holdings in Net Worth",
                checked = zakatAutoSyncAssets,
                onCheckedChange = onZakatAutoSyncAssetsChange,
                testTag = "settings_zakat_autosync_switch"
            )

            SettingsToggleRow(
                title = "Remember Ledger filters",
                subtitle = "Restore your last date window and wallet filter across visits",
                checked = rememberLedgerFilters,
                onCheckedChange = onRememberLedgerFiltersChange,
                testTag = "settings_remember_ledger_filters_switch"
            )

            PresetLabelRow(Icons.Default.Tune, "Default bill drift alert")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppPreferencesStore.ALLOWED_DRIFT_THRESHOLDS.sorted().forEach { pct ->
                    PresetChip(
                        label = "$pct%",
                        selected = csvDriftThresholdPercent == pct,
                        onClick = { onCsvDriftThresholdChange(pct) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_drift_pct_$pct")
                    )
                }
            }

            if (onOpenRecurringOverrides != null) {
                Surface(
                    shape = RoundedCornerShape(Radius.m),
                    color = glass.subtleFill,
                    border = BorderStroke(1.dp, glass.borderEdge),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.m))
                        .clickable(onClick = onOpenRecurringOverrides)
                        .testTag("settings_open_recurring_overrides")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Per-category bill drift & price logs",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink
                            )
                            Text(
                                text = "Override sensitivity per category and view price hikes",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                    }
                }
            }
        }
    }
}
