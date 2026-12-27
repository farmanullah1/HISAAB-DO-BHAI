package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.NotificationsPaused
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.finance.QuietHoursPreset
import com.example.data.model.AccountWithBalance
import com.example.ui.security.VaultLockTimeoutPreset
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes

@Composable
fun SettingsPrivacyAlertsCard(
    lockTimeoutPreset: VaultLockTimeoutPreset,
    quietHoursPreset: QuietHoursPreset,
    quietHoursBypassPrayer: Boolean,
    accounts: List<AccountWithBalance>,
    maskedWalletIds: Set<Long>,
    onLockTimeoutChange: (VaultLockTimeoutPreset) -> Unit,
    onQuietHoursChange: (QuietHoursPreset) -> Unit,
    onQuietHoursBypassPrayerChange: (Boolean) -> Unit,
    onToggleMaskedWallet: (Long) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    var showMaskedDialog by remember { mutableStateOf(false) }

    GlassSectionCard(title = stringResource(R.string.settings_privacy_alerts_section)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PresetLabelRow(Icons.Default.LockClock, stringResource(R.string.settings_lock_timeout))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultLockTimeoutPreset.entries.forEach { preset ->
                    PresetChip(
                        label = preset.label,
                        selected = lockTimeoutPreset == preset,
                        onClick = { onLockTimeoutChange(preset) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lock_timeout_${preset.name.lowercase()}")
                    )
                }
            }

            PresetLabelRow(Icons.Default.NotificationsPaused, stringResource(R.string.settings_quiet_hours))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuietHoursPreset.entries.forEach { preset ->
                    PresetChip(
                        label = preset.label,
                        selected = quietHoursPreset == preset,
                        onClick = { onQuietHoursChange(preset) },
                        modifier = Modifier.testTag("quiet_hours_${preset.name.lowercase()}")
                    )
                }
            }

            if (quietHoursPreset != QuietHoursPreset.OFF) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_quiet_bypass_prayer_title),
                    subtitle = stringResource(R.string.settings_quiet_bypass_prayer_sub),
                    checked = quietHoursBypassPrayer,
                    onCheckedChange = onQuietHoursBypassPrayerChange,
                    testTag = "quiet_hours_bypass_prayer_switch"
                )
            }

            // Per-wallet masking trigger
            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = glass.subtleFill,
                border = BorderStroke(1.dp, glass.borderEdge),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(Radius.m))
                    .clickable { showMaskedDialog = true }
                    .testTag("manage_masked_wallets_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.settings_masked_wallets_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink
                            )
                            Text(
                                text = if (maskedWalletIds.isEmpty()) {
                                    stringResource(R.string.settings_masked_wallets_none)
                                } else {
                                    pluralStringResource(R.plurals.settings_masked_wallets_count, maskedWalletIds.size, maskedWalletIds.size)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_edit_action),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
            }
        }
    }

    if (showMaskedDialog) {
        AlertDialog(
            onDismissRequest = { showMaskedDialog = false },
            containerColor = colors.surfaceRaised,
            title = { Text(stringResource(R.string.settings_masked_wallets_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.settings_masked_wallets_dialog_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                    accounts.forEach { acc ->
                        val isMasked = acc.account.id in maskedWalletIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.s))
                                .clickable { onToggleMaskedWallet(acc.account.id) }
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isMasked,
                                onCheckedChange = { onToggleMaskedWallet(acc.account.id) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = acc.account.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.ink
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMaskedDialog = false }) {
                    Text(stringResource(R.string.action_done))
                }
            }
        )
    }
}
