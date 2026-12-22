package com.example.ui.screens.home

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.finance.HomeQuickActionKey
import com.example.ui.components.LocalHaptics
import com.example.ui.components.rememberPressScale
import com.example.ui.theme.Elev
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.hisaabGlass

@Composable
fun QuickActionsRow(
    onExpense: () -> Unit,
    onIncome: () -> Unit,
    onTransfer: () -> Unit,
    onKarz: () -> Unit,
    slots: List<HomeQuickActionKey> = HomeQuickActionKey.DEFAULT_SLOTS,
    onSlotAction: (HomeQuickActionKey) -> Unit = { key ->
        when (key) {
            HomeQuickActionKey.EXPENSE -> onExpense()
            HomeQuickActionKey.INCOME -> onIncome()
            HomeQuickActionKey.TRANSFER -> onTransfer()
            HomeQuickActionKey.KARZ -> onKarz()
            else -> onExpense()
        }
    },
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val safeSlots = (slots + HomeQuickActionKey.DEFAULT_SLOTS).distinct().take(4)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        safeSlots.forEach { key ->
            val (label, icon, accent, tag) = when (key) {
                HomeQuickActionKey.EXPENSE -> ActionVisual(
                    stringResource(R.string.home_action_expense),
                    Icons.Default.ArrowUpward,
                    colors.expense,
                    "quick_action_expense"
                )
                HomeQuickActionKey.INCOME -> ActionVisual(
                    stringResource(R.string.home_action_income),
                    Icons.Default.ArrowDownward,
                    colors.income,
                    "quick_action_income"
                )
                HomeQuickActionKey.TRANSFER -> ActionVisual(
                    stringResource(R.string.home_action_transfer),
                    Icons.Default.SwapHoriz,
                    colors.transfer,
                    "quick_action_transfer"
                )
                HomeQuickActionKey.KARZ -> ActionVisual(
                    stringResource(R.string.home_action_karz),
                    Icons.Default.Handshake,
                    colors.debt,
                    "quick_action_karz"
                )
                HomeQuickActionKey.IMPORT -> ActionVisual(
                    stringResource(R.string.home_action_import),
                    Icons.Default.UploadFile,
                    colors.primary,
                    "quick_action_import"
                )
                HomeQuickActionKey.SPLIT_BILL -> ActionVisual(
                    stringResource(R.string.home_action_split),
                    Icons.Default.GroupWork,
                    colors.accent,
                    "quick_action_split"
                )
                HomeQuickActionKey.RECEIPTS -> ActionVisual(
                    stringResource(R.string.home_action_receipts),
                    Icons.Default.ReceiptLong,
                    colors.primary,
                    "quick_action_receipts"
                )
                HomeQuickActionKey.FORECAST -> ActionVisual(
                    stringResource(R.string.home_action_forecast),
                    Icons.Default.Timeline,
                    colors.income,
                    "quick_action_forecast"
                )
            }
            QuickActionTile(
                label = label,
                icon = icon,
                accentColor = accent,
                testTag = tag,
                onClick = { onSlotAction(key) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private data class ActionVisual(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String
)

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val haptics = LocalHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction)
    val shape = RoundedCornerShape(Radius.m)

    Column(
        modifier = modifier
            .heightIn(min = 72.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .hisaabGlass(shape = shape, variant = GlassVariant.Card, elevation = Elev.card)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button
            ) {
                haptics?.tick()
                onClick()
            }
            .testTag(testTag)
            .padding(horizontal = 4.dp, vertical = Space.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HomeQuickActionsCustomizeDialog(
    currentSlots: List<HomeQuickActionKey>,
    onSave: (List<HomeQuickActionKey>) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    val selected = remember(currentSlots) {
        mutableStateListOf<HomeQuickActionKey>().apply {
            addAll((currentSlots + HomeQuickActionKey.DEFAULT_SLOTS).distinct().take(4))
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = { Text(stringResource(R.string.settings_quick_actions_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.settings_quick_actions_pick_4, selected.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                HomeQuickActionKey.entries.forEach { key ->
                    val isChecked = key in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.s))
                            .clickable {
                                if (isChecked) {
                                    selected.remove(key)
                                } else if (selected.size < 4) {
                                    selected.add(key)
                                }
                            }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                if (checked && selected.size < 4 && !isChecked) {
                                    selected.add(key)
                                } else if (!checked) {
                                    selected.remove(key)
                                }
                            }
                        )
                        Text(
                            text = key.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.ink
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(selected.toList()) },
                enabled = selected.size == 4
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
