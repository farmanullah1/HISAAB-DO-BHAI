package com.example.ui.screens.settings

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.example.R
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.CategoryEntity
import com.example.core.money.PkrFormatter
import com.example.data.model.RecurringRuleEntity
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.security.BiometricStatus
import com.example.ui.security.SecurityManager
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.util.findActivity
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
fun SettingsAccountsSectionCard(
    accounts: List<AccountWithBalance>,
    onAddAccount: () -> Unit,
    onEditAccount: (AccountEntity) -> Unit,
    pinnedWalletIds: Set<Long> = emptySet()
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    GlassSectionCard(
        title = "ACCOUNTS & WALLETS",
        actionTitle = "+ Add Account",
        onAction = onAddAccount
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            accounts.forEach { item ->
                val color = runCatching {
                    Color(item.account.colorHex.toColorInt())
                }.getOrDefault(colors.primary)
                val isPinned = item.account.id in pinnedWalletIds

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.m))
                        .background(glass.subtleFill)
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                        .clickable { onEditAccount(item.account) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isPinned) "★ ${item.account.name}" else item.account.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = com.example.core.finance.WalletActivityCalculator.accountTypeLabel(item.account.type),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(Space.s))

                    Text(
                        text = PkrFormatter.formatPaisa(item.balancePaisa),
                        style = AmountStyle.row,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsCategoriesSectionCard(
    categories: List<CategoryEntity>,
    onAddCategory: () -> Unit,
    onEditCategory: (CategoryEntity) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    GlassSectionCard(
        title = "CATEGORIES & BUDGET LIMITS",
        actionTitle = "+ Add Category",
        onAction = onAddCategory
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { cat ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.m))
                        .background(glass.subtleFill)
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                        .clickable { onEditCategory(cat) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cat.type.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    cat.monthlyLimitPaisa?.let { limit ->
                        Spacer(modifier = Modifier.width(Space.s))
                        Text(
                            text = "Limit: ${PkrFormatter.formatPaisa(limit)}",
                            style = AmountStyle.small,
                            color = colors.inkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsRecurringSectionCard(
    recurringRules: List<RecurringRuleEntity>,
    onNewRule: () -> Unit,
    onEditRule: (RecurringRuleEntity) -> Unit,
    onToggleRuleActive: (RecurringRuleEntity) -> Unit,
    onDeleteRule: (RecurringRuleEntity) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val locale = Locale.getDefault()
    val dateFormatter = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }
    GlassSectionCard(
        title = "RECURRING RULES & BILLS",
        actionTitle = "+ New Rule",
        onAction = onNewRule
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
                    val nextDueLabel = remember(rule.nextDueEpochMs, dateFormatter) {
                        Instant.ofEpochMilli(rule.nextDueEpochMs)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                            .format(dateFormatter)
                    }
                    val freqLabel = rule.frequency.name.lowercase().replaceFirstChar { it.uppercase() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.m))
                            .background(if (rule.isActive) glass.subtleFill else colors.surfaceSunken)
                            .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                            .clickable { onEditRule(rule) }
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
                                        "$freqLabel · ${PkrFormatter.formatPaisa(rule.amountPaisa)} · Next $nextDueLabel"
                                    } else {
                                        "$freqLabel · ${PkrFormatter.formatPaisa(rule.amountPaisa)} · Paused"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onToggleRuleActive(rule) },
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
                                onClick = { onDeleteRule(rule) },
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

@Composable
fun SettingsSecurityVaultCard(
    context: Context,
    securityManager: SecurityManager,
    isLockConfigured: Boolean,
    isBiometricEnabled: Boolean,
    isFlagSecureEnabled: Boolean,
    pinLength: Int,
    biometricStatus: BiometricStatus,
    onOpenSetPinDialog: () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    GlassSectionCard(title = "BIOMETRIC LOCK & FINANCIAL VAULT") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            onOpenSetPinDialog()
                        } else {
                            val updated = securityManager.setLockConfigured(enabled)
                            if (!updated && enabled) {
                                onOpenSetPinDialog()
                            }
                        }
                    },
                    colors = hisaabSwitchColors(),
                    modifier = Modifier.testTag("app_lock_switch")
                )
            }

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
                            text = "Enable Biometric Unlock",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                        Text(
                            text = biometricStatus.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
                Switch(
                    checked = isBiometricEnabled && biometricStatus == BiometricStatus.AVAILABLE,
                    onCheckedChange = { securityManager.setBiometricEnabled(it) },
                    enabled = isLockConfigured && biometricStatus == BiometricStatus.AVAILABLE,
                    colors = hisaabSwitchColors(),
                    modifier = Modifier.testTag("biometric_switch")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(Radius.m))
                    .background(glass.subtleFill)
                    .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                    .clickable { onOpenSetPinDialog() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Password,
                        contentDescription = null,
                        tint = colors.ink,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (securityManager.hasVaultPin()) {
                                "Change Vault PIN"
                            } else {
                                "Set Vault PIN (4–6 Digits)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                        Text(
                            text = if (securityManager.hasVaultPin()) {
                                "Custom $pinLength-digit salted PIN configured"
                            } else {
                                "No Vault PIN configured yet"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenSetPinDialog,
                    border = BorderStroke(1.dp, colors.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                    modifier = Modifier.heightIn(min = Sizes.minTouch).testTag("change_pin_button")
                ) {
                    Text(
                        text = if (securityManager.hasVaultPin()) "Change PIN" else "Set PIN",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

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
                        val activity = context.findActivity()
                        securityManager.setFlagSecureEnabled(activity, enabled)
                    },
                    colors = hisaabSwitchColors(),
                    modifier = Modifier.testTag("flag_secure_switch")
                )
            }
        }
    }
}

@Composable
fun SettingsBackupRestoreCard(
    lastBackupEpochMs: Long?,
    isExportingEncrypted: Boolean,
    isExporting: Boolean,
    hasStatementGenerator: Boolean,
    onCreateEncryptedBackup: () -> Unit,
    onRestoreEncryptedBackup: () -> Unit,
    onExportPlainJson: () -> Unit,
    onRestorePlainJson: () -> Unit,
    onExportStatement: () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    GlassSectionCard(title = "DATA BACKUP & RESTORE") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .background(glass.subtleFill)
                    .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vault_seal_gold),
                    contentDescription = "Encrypted Offline Vault",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, colors.accent.copy(alpha = 0.50f), RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AES-256-GCM Offline Vault",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                    Text(
                        text = "Zero-cloud authenticated local backup",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }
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
                text = "Hisaab backups are 100% offline and encrypted using AES-256-GCM authenticated encryption (PBKDF2-HMAC-SHA256, 600,000 iterations). Your passphrase protects your data anywhere you store it.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackBackupButtons = maxWidth < 360.dp
                if (stackBackupButtons) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCreateEncryptedBackup,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .testTag("create_hisaab_backup_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isExportingEncrypted) "Encrypting..." else "Encrypted Backup (.hisaab)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onRestoreEncryptedBackup,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentContainer,
                                contentColor = colors.ink
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .testTag("restore_hisaab_backup_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore .hisaab", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCreateEncryptedBackup,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .testTag("create_hisaab_backup_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isExportingEncrypted) "Encrypting..." else "Encrypted Backup (.hisaab)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onRestoreEncryptedBackup,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentContainer,
                                contentColor = colors.ink
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .testTag("restore_hisaab_backup_button")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore .hisaab", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.outline, thickness = 1.dp)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Unencrypted Plain JSON (Advanced)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Text(
                    text = "Exports plaintext JSON without password protection. Use with caution.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackJsonButtons = maxWidth < 360.dp
                if (stackJsonButtons) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportPlainJson,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.outline),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .testTag("export_json_button")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isExporting) "Exporting..." else "Plain JSON (Unencrypted)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onRestorePlainJson,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.outline),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .testTag("restore_json_button")
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore Plain JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportPlainJson,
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
                            Text(
                                text = if (isExporting) "Exporting..." else "Plain JSON (Unencrypted)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onRestorePlainJson,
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
                            Text("Restore Plain JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (hasStatementGenerator) {
                HorizontalDivider(color = colors.outline, thickness = 1.dp)
                GlassButton(
                    onClick = onExportStatement,
                    variant = GlassButtonVariant.Tonal,
                    testTag = "settings_export_statement_button",
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                ) {
                    Text("Export Monthly Statement (PDF & CSV)")
                }
            }
        }
    }
}
