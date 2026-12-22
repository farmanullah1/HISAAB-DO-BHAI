package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.backup.BackupHealthHelper
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

/**
 * Calm offline-only monthly backup reminder card powered by [BackupHealthHelper.evaluateReminder].
 * Supports "Back Up Now" and a 30-day "Remind Next Month" snooze action.
 */
@Composable
fun BackupReminderCard(
    lastBackupEpochMs: Long?,
    snoozeUntilEpochMs: Long?,
    onBackupNow: () -> Unit,
    onSnoozeNextMonth: (snoozeUntilEpochMs: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val state = remember(lastBackupEpochMs, snoozeUntilEpochMs) {
        BackupHealthHelper.evaluateReminder(
            lastBackupEpochMs = lastBackupEpochMs,
            snoozeUntilEpochMs = snoozeUntilEpochMs
        )
    }
    if (!state.shouldRemind) return

    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass

    Surface(
        shape = RoundedCornerShape(Radius.l),
        color = colors.primaryContainer.copy(alpha = if (glass.isTranslucent) 0.78f else 0.96f),
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("backup_reminder_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer
                    )
                    Text(
                        text = state.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        onSnoozeNextMonth(System.currentTimeMillis() + BackupHealthHelper.SNOOZE_DURATION_MS)
                    },
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("backup_reminder_snooze_button")
                ) {
                    Text(
                        text = stringResource(R.string.backup_reminder_snooze),
                        color = colors.inkSecondary
                    )
                }
                GlassButton(
                    onClick = onBackupNow,
                    variant = GlassButtonVariant.Primary,
                    testTag = "backup_reminder_action_button"
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(Space.xs))
                    Text(stringResource(R.string.backup_reminder_action))
                }
            }
        }
    }
}
