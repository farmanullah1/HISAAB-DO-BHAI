package com.example.ui.screens.home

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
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
import com.example.core.finance.SafeToSpendBreakdown
import com.example.core.finance.SafeToSpendStatus
import com.example.core.money.PkrFormatter
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.components.LocalHaptics
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@Composable
fun SafeToSpendPill(
    breakdown: SafeToSpendBreakdown,
    privacyMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val haptics = LocalHaptics.current

    val accentColor = when (breakdown.status) {
        SafeToSpendStatus.HEALTHY -> colors.income
        SafeToSpendStatus.TIGHT -> colors.warning
        SafeToSpendStatus.OVER_PACE -> colors.error
    }
    val statusIcon = when (breakdown.status) {
        SafeToSpendStatus.HEALTHY -> Icons.Default.CheckCircle
        SafeToSpendStatus.TIGHT -> Icons.Default.Speed
        SafeToSpendStatus.OVER_PACE -> Icons.Default.Warning
    }
    val statusLabel = when (breakdown.status) {
        SafeToSpendStatus.HEALTHY -> "On pace"
        SafeToSpendStatus.TIGHT -> "Tight"
        SafeToSpendStatus.OVER_PACE -> "Over pace"
    }

    Surface(
        shape = RoundedCornerShape(Radius.l),
        color = glass.cardFill,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.minTouch)
            .clip(RoundedCornerShape(Radius.l))
            .clickable {
                haptics?.tick()
                onClick()
            }
            .testTag("home_safe_to_spend_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.l, vertical = Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = statusLabel,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(Space.s))
                Column {
                    Text(
                        text = if (privacyMode) "Safe today: Rs •••"
                        else "Safe today: ${PkrFormatter.format(breakdown.dailyAllowancePaisa)}",
                        style = AmountStyle.row,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = "${breakdown.daysRemainingInCycle} ${if (breakdown.daysRemainingInCycle == 1) "day" else "days"} left in cycle · $statusLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(Radius.pill),
                color = accentColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "Details",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun SafeToSpendBreakdownDialog(
    breakdown: SafeToSpendBreakdown,
    privacyMode: Boolean,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = HisaabTheme.colors
    fun fmt(paisa: Long): String = if (privacyMode) "Rs ••••" else PkrFormatter.format(paisa)

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Safe-to-Spend Today",
        actions = {
            GlassButton(
                onClick = {
                    onDismiss()
                    onOpenSettings()
                },
                variant = GlassButtonVariant.Quiet,
                leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) }
            ) {
                Text("Tune in Settings")
            }
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Primary
            ) {
                Text("Close")
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Text(
                text = if (privacyMode) "Rs •••• / day"
                else "${PkrFormatter.format(breakdown.dailyAllowancePaisa)} / day",
                style = AmountStyle.card,
                fontWeight = FontWeight.Bold,
                color = when (breakdown.status) {
                    SafeToSpendStatus.HEALTHY -> colors.income
                    SafeToSpendStatus.TIGHT -> colors.warning
                    SafeToSpendStatus.OVER_PACE -> colors.error
                }
            )
            Text(
                text = "Rounded down across ${breakdown.daysRemainingInCycle} remaining cycle days.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
            HorizontalDivider(color = colors.outline)
            BreakdownLine("Available after reserves", fmt(breakdown.availableBalancePaisa))
            if (breakdown.reservedPaisa > 0L) {
                BreakdownLine("Reserved money held back", "− ${fmt(breakdown.reservedPaisa)}")
            }
            if (breakdown.includeUpcomingBills) {
                BreakdownLine("Upcoming bills this cycle", "− ${fmt(breakdown.upcomingBillsPaisa)}")
            } else {
                BreakdownLine("Upcoming bills", "Excluded (Settings)")
            }
            BreakdownLine("Safety buffer (${breakdown.bufferPercent}%)", "− ${fmt(breakdown.bufferPaisa)}")
            HorizontalDivider(color = colors.outline)
            BreakdownLine(
                "Daily pool remaining",
                fmt(breakdown.spendablePoolPaisa.coerceAtLeast(0L)),
                bold = true
            )
        }
    }
}

@Composable
private fun BreakdownLine(label: String, value: String, bold: Boolean = false) {
    val colors = HisaabTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            color = if (bold) colors.ink else colors.inkSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = AmountStyle.small,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = colors.ink
        )
    }
}
