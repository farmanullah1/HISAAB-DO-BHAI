package com.example.ui.screens.kameti

import com.example.ui.util.showDatePickerSafely
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.finance.KametiAnalyticsSummary
import com.example.core.finance.KametiCalculator
import com.example.core.finance.KametiEffectiveStatus
import com.example.core.finance.KametiMemberTurnEntry
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.ContributionStatus
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)

@Composable
fun KametiContributionRow(
    entry: KametiMemberTurnEntry,
    privacyMode: Boolean,
    todayEpochDay: Long,
    onPayClick: (KametiContributionEntity) -> Unit,
    onRescheduleClick: (KametiContributionEntity) -> Unit,
    onStatusAction: (KametiContributionEntity, ContributionStatus, Boolean) -> Unit,
    onViewReceipt: (String) -> Unit,
    onAttachReceipt: ((KametiContributionEntity) -> Unit)? = null
) {
    val c = entry.contribution ?: return
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val locale = Locale.getDefault()
    val dateText = remember(c.dueDateEpochDay, locale) {
        runCatching {
            LocalDate.ofEpochDay(c.dueDateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy", locale))
        }.getOrDefault("Unknown date")
    }
    var menuExpanded by remember { mutableStateOf(false) }

    val statusColor = when (entry.effectiveStatus) {
        KametiEffectiveStatus.PAID_ON_TIME -> colors.income
        KametiEffectiveStatus.PAID_LATE -> colors.warning
        KametiEffectiveStatus.PARTIAL -> colors.primary
        KametiEffectiveStatus.DELAYED, KametiEffectiveStatus.MISSED -> colors.error
        KametiEffectiveStatus.SKIPPED -> colors.inkSecondary
        KametiEffectiveStatus.PENDING -> if (c.dueDateEpochDay == todayEpochDay) colors.primary else colors.inkSecondary
    }
    val isFullyPaid = c.status == ContributionStatus.PAID

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.m))
            .background(glass.subtleFill)
            .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("kameti_contrib_row_${c.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = when (entry.effectiveStatus) {
                        KametiEffectiveStatus.PAID_ON_TIME -> Icons.Default.CheckCircle
                        KametiEffectiveStatus.DELAYED, KametiEffectiveStatus.MISSED -> Icons.Default.WarningAmber
                        else -> Icons.Default.CalendarToday
                    },
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "#${c.installmentIndex} · ${entry.memberName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("Due $dateText")
                            if (c.lastPaidDateEpochDay != null) {
                                val paidStr = runCatching {
                                    LocalDate.ofEpochDay(c.lastPaidDateEpochDay)
                                        .format(DateTimeFormatter.ofPattern("MMM dd", locale))
                                }.getOrNull()
                                if (paidStr != null) append(" · Paid $paidStr")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(c.expectedPaisa),
                    style = AmountStyle.row,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                if (c.paidPaisa > 0L && c.paidPaisa < c.expectedPaisa && !privacyMode) {
                    Text(
                        text = "Paid ${PkrFormatter.format(c.paidPaisa)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = entry.effectiveStatus.label.uppercase(),
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                            .testTag("kameti_contrib_status_${c.id}")
                    )
                }

                if (entry.receiptPath != null) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .widthIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.primaryContainer)
                            .clickable { onViewReceipt(entry.receiptPath) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("view_kameti_receipt_${c.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = "View contribution receipt",
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Receipt",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = colors.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else if (onAttachReceipt != null) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .widthIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .border(0.75.dp, glass.borderEdge, RoundedCornerShape(8.dp))
                            .clickable { onAttachReceipt(c) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("attach_kameti_receipt_${c.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = "Attach contribution receipt",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Receipt",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            if (!isFullyPaid) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onRescheduleClick(c) },
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .testTag("reschedule_kameti_contrib_${c.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventRepeat,
                            contentDescription = "Reschedule due date",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .size(Sizes.minTouch)
                                .testTag("kameti_contrib_menu_${c.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More status actions",
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Mark Delayed") },
                                onClick = {
                                    menuExpanded = false
                                    onStatusAction(
                                        c,
                                        if (c.paidPaisa > 0L) ContributionStatus.PARTIAL else ContributionStatus.PENDING,
                                        true
                                    )
                                }
                            )
                            if (c.paidPaisa == 0L) {
                                DropdownMenuItem(
                                    text = { Text("Mark Missed") },
                                    onClick = {
                                        menuExpanded = false
                                        onStatusAction(c, ContributionStatus.MISSED, false)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Mark Skipped") },
                                    onClick = {
                                        menuExpanded = false
                                        onStatusAction(c, ContributionStatus.SKIPPED, false)
                                    }
                                )
                            }
                            if (c.status != ContributionStatus.PENDING || KametiCalculator.isExplicitlyDelayed(c.note)) {
                                DropdownMenuItem(
                                    text = { Text("Reset to Pending") },
                                    onClick = {
                                        menuExpanded = false
                                        onStatusAction(
                                            c,
                                            if (c.paidPaisa > 0L) ContributionStatus.PARTIAL else ContributionStatus.PENDING,
                                            false
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onPayClick(c) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .testTag("pay_kameti_contribution_${c.id}")
                    ) {
                        Text(if (c.paidPaisa > 0L) "Pay Rem." else "Pay", fontSize = 12.sp)
                    }
                }
            }
        }

        if (entry.cleanNote.isNotBlank()) {
            Text(
                text = entry.cleanNote,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
        }
    }
}

@Composable
fun KametiMemberRosterSection(
    summary: KametiAnalyticsSummary,
    privacyMode: Boolean
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        summary.members.forEach { member ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .background(
                        if (member.isUserPayoutTurn) colors.primaryContainer.copy(alpha = 0.55f)
                        else glass.subtleFill
                    )
                    .border(
                        width = if (member.isUserPayoutTurn) 1.dp else 0.75.dp,
                        color = if (member.isUserPayoutTurn) colors.primary else glass.borderEdge,
                        shape = RoundedCornerShape(Radius.m)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (member.isUserPayoutTurn) colors.primary else glass.subtleFill),
                        contentAlignment = Alignment.Center
                    ) {
                        if (member.isUserPayoutTurn) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Your payout turn",
                                tint = colors.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = member.installmentIndex.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (member.isUserPayoutTurn) "${member.memberName} ★ Your Payout Turn" else member.memberName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (member.isUserPayoutTurn) FontWeight.Bold else FontWeight.Medium,
                            color = colors.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val c = member.contribution
                        Text(
                            text = "Round #${member.installmentIndex} · ${member.effectiveStatus.label}" +
                                if (c != null && c.paidPaisa > 0L && !privacyMode) {
                                    " (${PkrFormatter.format(c.paidPaisa)} paid)"
                                } else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KametiTimelineSection(
    summary: KametiAnalyticsSummary,
    privacyMode: Boolean,
    onViewReceipt: (String) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val locale = Locale.getDefault()

    if (summary.timeline.isEmpty()) {
        Text(
            text = "No payments, status marks, or payout events recorded yet.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        summary.timeline.forEach { ev ->
            val dateStr = remember(ev.dateEpochDay, locale) {
                runCatching {
                    LocalDate.ofEpochDay(ev.dateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy", locale))
                }.getOrDefault("Unknown date")
            }
            val accent = when {
                ev.isPositive -> colors.income
                ev.isAlert -> colors.warning
                else -> colors.primary
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .background(glass.subtleFill)
                    .border(0.75.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ev.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                    Text(
                        text = "$dateStr · ${ev.detail}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    if (ev.receiptPath != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onViewReceipt(ev.receiptPath) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "View attached receipt",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (ev.amountPaisa != null) {
                    Spacer(modifier = Modifier.width(Space.s))
                    Text(
                        text = if (privacyMode) "Rs. •••••"
                        else "${if (ev.isPositive) "+" else "-"}${PkrFormatter.format(ev.amountPaisa)}",
                        style = AmountStyle.row,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

