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
import com.example.domain.Money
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

@Composable
fun KametiRescheduleDialog(
    contribution: KametiContributionEntity,
    onDismiss: () -> Unit,
    onConfirm: (newDateEpochDay: Long, shiftFollowingPending: Boolean) -> Unit
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    var selectedDay by remember(contribution.id) { mutableStateOf(contribution.dueDateEpochDay) }
    var shiftFollowing by remember { mutableStateOf(false) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Reschedule Installment #${contribution.installmentIndex}",
        subtitle = "Adjust due date for irregular committee cycles",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = { onConfirm(selectedDay, shiftFollowing) },
                variant = GlassButtonVariant.Primary,
                testTag = "confirm_kameti_reschedule_button"
            ) {
                Text("Save Date")
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .clip(RoundedCornerShape(Radius.m))
                .background(glass.subtleFill)
                .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                .clickable {
                    val cur = runCatching { LocalDate.ofEpochDay(selectedDay) }.getOrDefault(LocalDate.now())
                    context.showDatePickerSafely(
                        year = cur.year,
                        monthZeroIndexed = cur.monthValue - 1,
                        dayOfMonth = cur.dayOfMonth,
                        onDateSet = { y, m, d ->
                            runCatching { LocalDate.of(y, m + 1, d).toEpochDay() }
                                .onSuccess { selectedDay = it }
                        }
                    )
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Due Date: ${
                    runCatching {
                        LocalDate.ofEpochDay(selectedDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                    }.getOrDefault("Unknown date")
                }",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Shift subsequent pending rounds",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.ink
                )
                Text(
                    text = "Moves later unpaid installments by the same day difference",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }
            Switch(
                checked = shiftFollowing,
                onCheckedChange = { shiftFollowing = it },
                colors = hisaabSwitchColors()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KametiScheduleSheet(
    editingKameti: KametiEntity? = null,
    existingContributions: List<KametiContributionEntity> = emptyList(),
    existingPayout: KametiPayoutEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        memberCount: Int,
        contributionPaisa: Long,
        cadence: KametiCadence,
        customIntervalDays: Int?,
        startDateEpochDay: Long,
        totalInstallments: Int,
        myPayoutInstallment: Int,
        expectedPayoutPaisa: Long?,
        memberNames: List<String>,
        note: String
    ) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    val initialCustomDays = remember(editingKameti) {
        editingKameti?.let { KametiCalculator.parseCustomIntervalDays(it.note) }
    }
    var name by remember(editingKameti) { mutableStateOf(editingKameti?.name.orEmpty()) }
    var memberCountText by remember(editingKameti) {
        mutableStateOf((editingKameti?.memberCount ?: 10).toString())
    }
    var totalInstallmentsText by remember(editingKameti) {
        mutableStateOf((editingKameti?.totalInstallments ?: 10).toString())
    }
    var contributionText by remember(editingKameti) {
        mutableStateOf(editingKameti?.let { Money.toDecimalString(it.contributionPaisa) }.orEmpty())
    }
    var expectedPayoutText by remember(editingKameti) {
        mutableStateOf(editingKameti?.expectedPayoutPaisa?.let { Money.toDecimalString(it) }.orEmpty())
    }
    var cadenceMode by remember(editingKameti) {
        mutableStateOf(
            when {
                initialCustomDays != null -> 2
                editingKameti?.cadence == KametiCadence.WEEKLY -> 1
                else -> 0
            }
        )
    }
    var customDaysText by remember(editingKameti) {
        mutableStateOf(initialCustomDays?.toString() ?: "15")
    }
    var startDateEpochDay by remember(editingKameti) {
        mutableStateOf(editingKameti?.startDateEpochDay ?: LocalDate.now().toEpochDay())
    }
    var myPayoutInstallmentText by remember(editingKameti) {
        mutableStateOf((editingKameti?.myPayoutInstallment ?: 1).toString())
    }
    var membersText by remember(editingKameti) {
        mutableStateOf(
            editingKameti?.let { KametiCalculator.parseRawMemberInputs(it.note).joinToString(", ") }.orEmpty()
        )
    }
    var note by remember(editingKameti) {
        mutableStateOf(editingKameti?.let { KametiCalculator.displayNote(it.note) }.orEmpty())
    }

    val members = memberCountText.toIntOrNull() ?: 0
    val totalInstallments = totalInstallmentsText.toIntOrNull() ?: 0
    val contributionPaisa = Money.parsePaisa(contributionText) ?: 0L
    val expectedPayoutPaisa = Money.parsePaisa(expectedPayoutText)?.takeIf { it > 0L }
    val myInstallment = myPayoutInstallmentText.toIntOrNull() ?: 0
    val customDays = if (cadenceMode == 2) customDaysText.toIntOrNull() else null
    val resolvedCadence = if (cadenceMode == 1) KametiCadence.WEEKLY else KametiCadence.MONTHLY

    val scheduleValidation = remember(
        editingKameti,
        existingContributions,
        existingPayout,
        totalInstallments,
        myInstallment,
        contributionPaisa,
        customDays,
        cadenceMode
    ) {
        if (editingKameti != null) {
            KametiCalculator.validateScheduleUpdate(
                kameti = editingKameti,
                contributions = existingContributions,
                payout = existingPayout,
                newTotalInstallments = totalInstallments,
                newMyPayoutInstallment = myInstallment,
                newContributionPaisa = contributionPaisa,
                customIntervalDays = customDays
            )
        } else {
            null
        }
    }

    val nameError = if (name.isBlank()) "Enter a committee pool name." else null
    val membersError = if (members < 2) "Needs at least 2 members." else null
    val installmentsError = if (totalInstallments !in 2..120) "Must be 2..120 installments." else null
    val amountError = if (contributionText.isNotBlank() && contributionPaisa <= 0L) "Enter a valid installment amount." else null
    val customDaysError = if (cadenceMode == 2 && (customDays == null || customDays !in 1..365)) "Enter 1..365 days." else null
    val turnError = if (totalInstallments >= 2 && myInstallment !in 1..totalInstallments) "Turn must be 1..$totalInstallments." else null
    val editValidationError = scheduleValidation?.takeIf { !it.isValid }?.errorMessage

    val isValid = nameError == null &&
        membersError == null &&
        installmentsError == null &&
        contributionPaisa > 0L &&
        customDaysError == null &&
        turnError == null &&
        editValidationError == null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceRaised
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingKameti == null) "New Committee" else "Edit Committee Schedule",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Committee Name *") },
                placeholder = { Text("e.g. Mohalla Committee, Office BC") },
                singleLine = true,
                isError = nameError != null,
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("kameti_name_input"),
                shape = RoundedCornerShape(Radius.m)
            )
            InlineErrorText(nameError)

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackPairs = maxWidth < 310.dp
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (stackPairs) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = memberCountText,
                                onValueChange = {
                                    val clean = it.filter { ch -> ch.isDigit() }
                                    memberCountText = clean
                                    if (editingKameti == null) {
                                        totalInstallmentsText = clean
                                    }
                                },
                                enabled = editingKameti == null,
                                label = { Text("Members *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                isError = membersError != null,
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(Radius.m)
                            )
                            InlineErrorText(membersError)
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = totalInstallmentsText,
                                onValueChange = { totalInstallmentsText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Rounds / Count *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                isError = installmentsError != null,
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("kameti_total_installments_input"),
                                shape = RoundedCornerShape(Radius.m)
                            )
                            InlineErrorText(installmentsError)
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = contributionText,
                                onValueChange = { contributionText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Installment (PKR) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                isError = amountError != null,
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("kameti_contribution_input"),
                                shape = RoundedCornerShape(Radius.m)
                            )
                            InlineErrorText(amountError)
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = myPayoutInstallmentText,
                                onValueChange = { myPayoutInstallmentText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("My Turn (No.) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                isError = turnError != null,
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("kameti_my_turn_input"),
                                shape = RoundedCornerShape(Radius.m)
                            )
                            InlineErrorText(turnError)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = memberCountText,
                                    onValueChange = {
                                        val clean = it.filter { ch -> ch.isDigit() }
                                        memberCountText = clean
                                        if (editingKameti == null) {
                                            totalInstallmentsText = clean
                                        }
                                    },
                                    enabled = editingKameti == null,
                                    label = { Text("Members *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    isError = membersError != null,
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(Radius.m)
                                )
                                InlineErrorText(membersError)
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = totalInstallmentsText,
                                    onValueChange = { totalInstallmentsText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Rounds / Count *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    isError = installmentsError != null,
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("kameti_total_installments_input"),
                                    shape = RoundedCornerShape(Radius.m)
                                )
                                InlineErrorText(installmentsError)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = contributionText,
                                    onValueChange = { contributionText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    label = { Text("Installment (PKR) *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    isError = amountError != null,
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("kameti_contribution_input"),
                                    shape = RoundedCornerShape(Radius.m)
                                )
                                InlineErrorText(amountError)
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = myPayoutInstallmentText,
                                    onValueChange = { myPayoutInstallmentText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("My Turn (No.) *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    isError = turnError != null,
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("kameti_my_turn_input"),
                                    shape = RoundedCornerShape(Radius.m)
                                )
                                InlineErrorText(turnError)
                            }
                        }
                    }

                    Text(
                        text = "Schedule Cadence",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, glass.borderEdge, RoundedCornerShape(10.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Monthly", "Weekly", "Custom Days").forEachIndexed { idx, label ->
                            val selected = cadenceMode == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) colors.primaryContainer else Color.Transparent)
                                    .clickable { cadenceMode = idx }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag("kameti_cadence_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colors.onPrimaryContainer else colors.inkSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (cadenceMode == 2) {
                        OutlinedTextField(
                            value = customDaysText,
                            onValueChange = { customDaysText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Days Between Rounds (1-365) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            isError = customDaysError != null,
                            colors = hisaabOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("kameti_custom_interval_input"),
                            shape = RoundedCornerShape(Radius.m)
                        )
                        InlineErrorText(customDaysError)
                    }

                    if (stackPairs) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.m))
                                .border(1.dp, colors.outline, RoundedCornerShape(Radius.m))
                                .clickable {
                                    val cur = runCatching { LocalDate.ofEpochDay(startDateEpochDay) }.getOrDefault(LocalDate.now())
                                    context.showDatePickerSafely(
                                        year = cur.year,
                                        monthZeroIndexed = cur.monthValue - 1,
                                        dayOfMonth = cur.dayOfMonth,
                                        onDateSet = { y, m, d ->
                                            runCatching { LocalDate.of(y, m + 1, d).toEpochDay() }
                                                .onSuccess { startDateEpochDay = it }
                                        }
                                    )
                                }
                                .padding(12.dp),
                            color = colors.surface
                        ) {
                            Column {
                                Text("Start Date", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                Text(
                                    text = runCatching {
                                        LocalDate.ofEpochDay(startDateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                                    }.getOrDefault("Unknown date"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.ink
                                )
                            }
                        }

                        OutlinedTextField(
                            value = expectedPayoutText,
                            onValueChange = { expectedPayoutText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Expected Payout (Opt.)") },
                            placeholder = { Text("Auto: pool total") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = hisaabOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.m)
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.m))
                                    .border(1.dp, colors.outline, RoundedCornerShape(Radius.m))
                                    .clickable {
                                        val cur = runCatching { LocalDate.ofEpochDay(startDateEpochDay) }.getOrDefault(LocalDate.now())
                                        context.showDatePickerSafely(
                                            year = cur.year,
                                            monthZeroIndexed = cur.monthValue - 1,
                                            dayOfMonth = cur.dayOfMonth,
                                            onDateSet = { y, m, d ->
                                                runCatching { LocalDate.of(y, m + 1, d).toEpochDay() }
                                                    .onSuccess { startDateEpochDay = it }
                                            }
                                        )
                                    }
                                    .padding(12.dp),
                                color = colors.surface
                            ) {
                                Column {
                                    Text("Start Date", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                    Text(
                                        text = runCatching {
                                            LocalDate.ofEpochDay(startDateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                                        }.getOrDefault("Unknown date"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.ink
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = expectedPayoutText,
                                onValueChange = { expectedPayoutText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Expected Payout (Opt.)") },
                                placeholder = { Text("Auto: pool total") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(Radius.m)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = membersText,
                onValueChange = { membersText = it },
                label = { Text("Member Names by Turn (Comma-separated, Opt.)") },
                placeholder = { Text("e.g. Ali, You, Bilal, Usman") },
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("kameti_members_input"),
                shape = RoundedCornerShape(Radius.m)
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Notes (Optional)") },
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Radius.m)
            )

            InlineErrorText(editValidationError)

            Button(
                onClick = {
                    val memberNames = membersText.split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                    onSave(
                        name.trim(),
                        members,
                        contributionPaisa,
                        resolvedCadence,
                        customDays,
                        startDateEpochDay,
                        totalInstallments,
                        myInstallment,
                        expectedPayoutPaisa ?: (contributionPaisa * members),
                        memberNames,
                        note.trim()
                    )
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .testTag("save_kameti_schedule_button"),
                shape = RoundedCornerShape(Radius.m),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text(if (editingKameti == null) "Create Committee" else "Save Schedule Changes")
            }
        }
    }
}

@Composable
fun RecordKametiContributionDialog(
    contribution: KametiContributionEntity,
    accounts: List<AccountEntity>,
    onSaveReceiptImage: (suspend (Uri) -> String?)? = null,
    onDismiss: () -> Unit,
    onConfirm: (accountId: Long, amountPaisa: Long, dateEpochDay: Long, note: String, receiptPath: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val remainingPaisa = (contribution.expectedPaisa - contribution.paidPaisa).coerceAtLeast(0L)
    var amountInput by remember(contribution.id) { mutableStateOf(Money.toDecimalString(remainingPaisa)) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: 0L) }
    LaunchedEffect(accounts) {
        if (selectedAccountId == 0L || accounts.none { it.id == selectedAccountId }) {
            selectedAccountId = accounts.firstOrNull()?.id ?: 0L
        }
    }
    var paymentDateEpochDay by remember { mutableStateOf(LocalDate.now().toEpochDay()) }
    var note by remember { mutableStateOf("") }
    var receiptPath by remember { mutableStateOf<String?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && onSaveReceiptImage != null) {
            scope.launch {
                receiptPath = onSaveReceiptImage(uri)
            }
        }
    }

    val amountPaisa = Money.parsePaisa(amountInput) ?: 0L
    val amountError = when {
        amountPaisa <= 0L -> "Enter an amount greater than zero"
        amountPaisa > remainingPaisa -> "Cannot exceed remaining ${PkrFormatter.format(remainingPaisa)}"
        else -> null
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Record Contribution #${contribution.installmentIndex}",
        subtitle = "Remaining due: ${PkrFormatter.format(remainingPaisa)} · Deducts from wallet atomically",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    if (amountError == null && selectedAccountId > 0L) {
                        onConfirm(selectedAccountId, amountPaisa, paymentDateEpochDay, note.trim(), receiptPath)
                    }
                },
                enabled = selectedAccountId > 0L && amountError == null,
                variant = GlassButtonVariant.Primary,
                testTag = "confirm_kameti_contribution_button"
            ) {
                Text("Confirm Payment")
            }
        }
    ) {
        OutlinedTextField(
            value = amountInput,
            onValueChange = { input ->
                if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                    amountInput = input
                }
            },
            label = { Text("Payment Amount (PKR) *") },
            singleLine = true,
            isError = amountError != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = hisaabOutlinedTextFieldColors(),
            shape = RoundedCornerShape(Radius.m),
            modifier = Modifier.fillMaxWidth().testTag("kameti_contribution_amount_input")
        )
        InlineErrorText(amountError)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .clip(RoundedCornerShape(Radius.m))
                .background(glass.subtleFill)
                .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                .clickable {
                    val cur = runCatching { LocalDate.ofEpochDay(paymentDateEpochDay) }.getOrDefault(LocalDate.now())
                    context.showDatePickerSafely(
                        year = cur.year,
                        monthZeroIndexed = cur.monthValue - 1,
                        dayOfMonth = cur.dayOfMonth,
                        onDateSet = { y, m, d ->
                            runCatching { LocalDate.of(y, m + 1, d).toEpochDay() }
                                .onSuccess { paymentDateEpochDay = it }
                        }
                    )
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkSecondary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Paid Date: ${
                    runCatching {
                        LocalDate.ofEpochDay(paymentDateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                    }.getOrDefault("Unknown date")
                }",
                style = MaterialTheme.typography.bodySmall,
                color = colors.ink
            )
        }

        if (accounts.isEmpty()) {
            InlineErrorText("Create an account in Settings first to record payments.")
        } else {
            Text("Wallet:", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { acc ->
                    val isSelected = acc.id == selectedAccountId
                    Box(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, if (isSelected) colors.primary else glass.borderEdge, RoundedCornerShape(8.dp))
                            .background(if (isSelected) colors.primaryContainer else glass.subtleFill)
                            .clickable { selectedAccountId = acc.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = acc.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (Optional)") },
            singleLine = true,
            shape = RoundedCornerShape(Radius.m),
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        if (onSaveReceiptImage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(10.dp))
                    .background(glass.subtleFill)
                    .border(1.dp, glass.borderEdge, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (receiptPath != null) "Receipt attached" else "Attach Receipt (Opt.)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ink
                    )
                }
                if (receiptPath != null) {
                    IconButton(onClick = { receiptPath = null }, modifier = Modifier.size(Sizes.minTouch)) {
                        Icon(Icons.Default.Close, contentDescription = "Remove receipt", tint = colors.inkSecondary)
                    }
                } else {
                    TextButton(
                        onClick = {
                            runCatching {
                                receiptPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        modifier = Modifier.heightIn(min = Sizes.minTouch)
                    ) {
                        Text("Pick Photo", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ClaimKametiPayoutDialog(
    kameti: KametiEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (accountId: Long, receivedPaisa: Long, dateEpochDay: Long, note: String) -> Unit
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val expectedPaisa = kameti.expectedPayoutPaisa ?: (kameti.contributionPaisa * kameti.memberCount)
    var amountText by remember { mutableStateOf(Money.toDecimalString(expectedPaisa)) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id ?: 0L) }
    LaunchedEffect(accounts) {
        if (selectedAccountId == 0L || accounts.none { it.id == selectedAccountId }) {
            selectedAccountId = accounts.firstOrNull()?.id ?: 0L
        }
    }
    var payoutDateEpochDay by remember { mutableStateOf(LocalDate.now().toEpochDay()) }
    var note by remember { mutableStateOf("") }
    val parsedAmount = Money.parsePaisa(amountText)
    val amountError = if (parsedAmount == null || parsedAmount <= 0L) "Enter a valid payout amount." else null
    val variancePaisa = parsedAmount?.let { it - expectedPaisa }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Claim Committee Payout",
        subtitle = "Expected: ${PkrFormatter.format(expectedPaisa)} · Credits wallet as capital return",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    val parsed = parsedAmount ?: 0L
                    if (parsed > 0L && selectedAccountId > 0L) {
                        onConfirm(selectedAccountId, parsed, payoutDateEpochDay, note.trim())
                    }
                },
                enabled = selectedAccountId > 0L && parsedAmount != null && parsedAmount > 0L,
                variant = GlassButtonVariant.Primary,
                testTag = "confirm_claim_payout_button"
            ) {
                Text("Claim Payout")
            }
        }
    ) {
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("Actual Received Amount (PKR) *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError = amountError != null,
            shape = RoundedCornerShape(Radius.m),
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("claim_payout_amount_input")
        )
        InlineErrorText(amountError)

        if (variancePaisa != null && variancePaisa != 0L) {
            Text(
                text = "Expected vs Actual variance: ${if (variancePaisa > 0L) "+" else ""}${PkrFormatter.format(variancePaisa)}",
                style = MaterialTheme.typography.labelMedium,
                color = if (variancePaisa >= 0L) colors.income else colors.warning,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .clip(RoundedCornerShape(Radius.m))
                .background(glass.subtleFill)
                .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                .clickable {
                    val cur = runCatching { LocalDate.ofEpochDay(payoutDateEpochDay) }.getOrDefault(LocalDate.now())
                    context.showDatePickerSafely(
                        year = cur.year,
                        monthZeroIndexed = cur.monthValue - 1,
                        dayOfMonth = cur.dayOfMonth,
                        onDateSet = { y, m, d ->
                            runCatching { LocalDate.of(y, m + 1, d).toEpochDay() }
                                .onSuccess { payoutDateEpochDay = it }
                        }
                    )
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkSecondary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Received Date: ${
                    runCatching {
                        LocalDate.ofEpochDay(payoutDateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                    }.getOrDefault("Unknown date")
                }",
                style = MaterialTheme.typography.bodySmall,
                color = colors.ink
            )
        }

        if (accounts.isEmpty()) {
            InlineErrorText("Create an account in Settings first to receive payouts.")
        } else {
            Text("Deposit Into Wallet:", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accounts.forEach { acc ->
                    val isSelected = acc.id == selectedAccountId
                    Box(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, if (isSelected) colors.primary else glass.borderEdge, RoundedCornerShape(8.dp))
                            .background(if (isSelected) colors.primaryContainer else glass.subtleFill)
                            .clickable { selectedAccountId = acc.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = acc.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (e.g. Organizer commission / Bonus)") },
            singleLine = true,
            shape = RoundedCornerShape(Radius.m),
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
