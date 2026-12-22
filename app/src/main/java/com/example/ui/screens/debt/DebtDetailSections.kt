package com.example.ui.screens.debt

import com.example.ui.util.showDatePickerSafely
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.finance.KarzCalculator
import com.example.core.money.PkrFormatter
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtKind
import com.example.data.model.DebtWithDetails
import com.example.data.model.InstallmentStatus
import com.example.data.model.KarzInstallmentEntity
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassProgress
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebtHeroSummaryCard(
    debtDetails: DebtWithDetails,
    isGave: Boolean,
    isSettled: Boolean,
    isWrittenOff: Boolean,
    progress: Float,
    privacyMode: Boolean
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val debt = debtDetails.debt
    val isItemService = debt.kind == DebtKind.ITEM_SERVICE

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        variant = GlassVariant.Card,
        shape = RoundedCornerShape(Radius.xl),
        contentPadding = PaddingValues(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isGave) colors.income.copy(alpha = 0.14f)
                        else colors.expense.copy(alpha = 0.14f)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isGave) Icons.AutoMirrored.Filled.CallMade else Icons.AutoMirrored.Filled.CallReceived,
                        contentDescription = null,
                        tint = if (isGave) colors.income else colors.expense,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isItemService) {
                            if (isGave) "Item / Service Provided" else "Item / Service Received"
                        } else {
                            if (isGave) "I Lent Money" else "I Borrowed Money"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGave) colors.income else colors.expense,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            val statusColor = when {
                isSettled -> colors.income
                isWrittenOff -> colors.inkSecondary
                debtDetails.isOverdue -> colors.expense
                debtDetails.isDueSoon -> colors.warning
                else -> colors.inkSecondary
            }
            val statusText = when {
                isSettled -> "Settled"
                isWrittenOff -> "Written Off"
                debtDetails.isOverdue -> "Overdue"
                debtDetails.isDueSoon -> "Due Soon"
                debtDetails.totalRepaidPaisa > 0 -> "Partially Paid"
                else -> "Active"
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(statusColor.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Kind & Cash-Impact clarity badges
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.s))
                    .background(if (isItemService) colors.accentContainer else colors.primaryContainer.copy(alpha = 0.7f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isItemService) Icons.Default.Inventory2 else Icons.Default.Payments,
                    contentDescription = null,
                    tint = if (isItemService) colors.ink else colors.onPrimaryContainer,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isItemService) "Item / Service Obligation" else "Cash Loan",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isItemService) colors.ink else colors.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.s))
                    .background(glass.subtleFill)
                    .border(0.75.dp, glass.borderEdge, RoundedCornerShape(Radius.s))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("debt_wallet_impact_badge"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = colors.inkSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = when {
                        isItemService -> "Ledger-only · Does not alter wallet balance"
                        debtDetails.linkedAccountName != null -> "Linked to ${debtDetails.linkedAccountName}"
                        else -> "Ledger-only · Does not alter wallet balance"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isItemService) {
            val breakdown = debtDetails.quantityBreakdown
            val baseDesc = debt.itemDescription.ifBlank { debt.description.ifBlank { "Item / Service" } }
            val itemHeadline = if (breakdown != null) {
                val remStr = KarzCalculator.formatQuantity(breakdown.remainingQuantity)
                val unitPart = if (breakdown.unit.isNotBlank()) " ${breakdown.unit}" else ""
                "$remStr$unitPart $baseDesc remaining"
            } else {
                baseDesc
            }
            Text(
                text = if (isGave) "Item / Service ${debt.personName} Owes You" else "Item / Service You Owe ${debt.personName}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )
            Text(
                text = if (privacyMode) "••••••" else itemHeadline,
                style = MaterialTheme.typography.headlineSmall,
                color = if (isGave) colors.income else colors.expense,
                fontWeight = FontWeight.Bold
            )
            if (breakdown != null && !privacyMode) {
                Spacer(modifier = Modifier.height(2.dp))
                val unitPart = if (breakdown.unit.isNotBlank()) " ${breakdown.unit}" else ""
                Text(
                    text = "Returned ${KarzCalculator.formatQuantity(breakdown.returnedQuantity)} of ${KarzCalculator.formatQuantity(breakdown.totalQuantity)}$unitPart",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (privacyMode) "Est. value: ••••••" else "Est. reference value: ${PkrFormatter.formatPaisa(debtDetails.outstandingPaisa)} remaining of ${PkrFormatter.formatPaisa(debt.estimatedValuePaisa ?: debtDetails.totalPrincipalPaisa)}",
                style = AmountStyle.small,
                color = colors.inkSecondary
            )
        } else {
            Text(
                text = if (isGave) "Amount ${debt.personName} Owes You" else "Amount You Owe ${debt.personName}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )
            Text(
                text = if (privacyMode) "••••••" else PkrFormatter.formatPaisa(debtDetails.outstandingPaisa),
                style = AmountStyle.hero,
                color = if (isGave) colors.income else colors.expense,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        GlassProgress(
            progress = progress,
            indicatorColor = if (isGave) colors.income else colors.expense,
            height = 8.dp
        )

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Settled: ${if (privacyMode) "••••" else PkrFormatter.formatPaisa(debtDetails.totalRepaidPaisa)} (${(progress * 100).toInt()}%)",
                style = AmountStyle.small,
                color = colors.inkSecondary
            )
            Text(
                text = "Total: ${if (privacyMode) "••••" else PkrFormatter.formatPaisa(debtDetails.totalPrincipalPaisa)}",
                style = AmountStyle.small,
                color = colors.inkSecondary
            )
        }
    }
}

@Composable
fun DebtQuickActionsRow(
    isGave: Boolean,
    isSettled: Boolean,
    isWrittenOff: Boolean,
    onFullSettlement: () -> Unit,
    onPartialRepayment: () -> Unit,
    onAddAdvance: () -> Unit
) {
    val colors = HisaabTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isSettled && !isWrittenOff) {
            GlassButton(
                onClick = onFullSettlement,
                modifier = Modifier.weight(1.25f),
                variant = GlassButtonVariant.Primary,
                testTag = "mark_paid_back_button",
                leadingIcon = {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            ) {
                Text(
                    text = if (isGave) "Receive All" else "Mark Paid Back",
                    maxLines = 1
                )
            }

            GlassButton(
                onClick = onPartialRepayment,
                modifier = Modifier.weight(1f),
                variant = GlassButtonVariant.Quiet,
                testTag = "record_repayment_button",
                leadingIcon = {
                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            ) {
                Text(
                    text = "Partial",
                    maxLines = 1
                )
            }

            GlassIconButton(
                onClick = onAddAdvance,
                variant = GlassButtonVariant.Quiet,
                testTag = "record_advance_button"
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = if (isGave) "Add Advance" else "Borrow More",
                    tint = colors.ink
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .background(colors.income.copy(alpha = 0.12f))
                    .border(1.dp, colors.income.copy(alpha = 0.3f), RoundedCornerShape(Radius.m))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.income)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSettled) "This debt has been completely settled!" else "This debt was written off.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.income,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun DebtInstallmentPlanCard(
    installments: List<KarzInstallmentEntity>,
    outstandingPaisa: Long,
    privacyMode: Boolean,
    onSplitPlan: () -> Unit,
    onPayInstallment: (KarzInstallmentEntity) -> Unit,
    onRescheduleInstallment: ((KarzInstallmentEntity, Long) -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val locale = Locale.getDefault()
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        variant = GlassVariant.Card,
        shape = RoundedCornerShape(Radius.l),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Installment Plan",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
            }

            if (installments.isEmpty()) {
                GlassButton(
                    onClick = onSplitPlan,
                    variant = GlassButtonVariant.Tonal,
                    testTag = "split_plan_button"
                ) {
                    Text("Split Plan", fontSize = 12.sp)
                }
            }
        }

        if (installments.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "${installments.count { it.status == InstallmentStatus.PAID }} of ${installments.size} Paid · Total ${PkrFormatter.format(outstandingPaisa)} remaining",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            installments.forEach { inst ->
                val isPaid = inst.status == InstallmentStatus.PAID
                val dateText = remember(inst.dueDateEpochDay, locale) {
                    runCatching {
                        LocalDate.ofEpochDay(inst.dueDateEpochDay)
                            .format(DateTimeFormatter.ofPattern("MMM dd, yyyy", locale))
                    }.getOrDefault("Unknown date")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(glass.subtleFill)
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Installment ${inst.number} of ${inst.totalCount}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (inst.status == InstallmentStatus.RESCHEDULED) {
                                "Rescheduled · Due: $dateText"
                            } else {
                                "Due: $dateText"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(Space.s))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(inst.scheduledPaisa),
                            style = AmountStyle.row,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        if (!isPaid) {
                            if (onRescheduleInstallment != null) {
                                IconButton(
                                    onClick = {
                                        val cur = runCatching { LocalDate.ofEpochDay(inst.dueDateEpochDay) }
                                            .getOrDefault(LocalDate.now())
                                        context.showDatePickerSafely(
                                            year = cur.year,
                                            monthZeroIndexed = cur.monthValue - 1,
                                            dayOfMonth = cur.dayOfMonth,
                                            onDateSet = { y, m, d ->
                                                runCatching { LocalDate.of(y, m + 1, d).toEpochDay() }
                                                    .onSuccess { newDay -> onRescheduleInstallment(inst, newDay) }
                                            },
                                            onFailure = { err ->
                                                android.widget.Toast.makeText(
                                                    context,
                                                    err.message ?: "Unable to open date picker",
                                                    android.widget.Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        )
                                    },
                                    modifier = Modifier
                                        .size(Sizes.minTouch)
                                        .testTag("reschedule_installment_${inst.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EventRepeat,
                                        contentDescription = "Reschedule installment",
                                        tint = colors.inkSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = { onPayInstallment(inst) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = Sizes.minTouch)
                            ) {
                                Text("Pay", fontSize = 12.sp)
                            }
                        } else {
                            Surface(
                                color = colors.income.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "PAID",
                                    color = colors.income,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
fun DebtShareSlipBannerCard(onClick: () -> Unit) {
    val colors = HisaabTheme.colors
    GlassCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("open_karz_slip_preview_card"),
        variant = GlassVariant.Card,
        shape = RoundedCornerShape(Radius.l),
        contentPadding = PaddingValues(14.dp)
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
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share",
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Shareable Slip & PDF Statement",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = "Send a reminder, receipt, final settlement, or PDF",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.accentContainer)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Share",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
            }
        }
    }
}

@Composable
fun DebtDetailsTermsCard(
    debtDetails: DebtWithDetails,
    dateFormatter: SimpleDateFormat,
    onChangeDueDate: (Long?) -> Unit,
    onError: (String) -> Unit,
    onScheduleReminder: ((debtId: Long, title: String, dateEpochDay: Long) -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val debt = debtDetails.debt
    val breakdown = debtDetails.quantityBreakdown

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        variant = GlassVariant.Card,
        shape = RoundedCornerShape(Radius.l),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "DETAILS & TERMS",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary,
                letterSpacing = 0.8.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Kind", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                Spacer(modifier = Modifier.width(Space.s))
                Text(
                    text = if (debt.kind == DebtKind.ITEM_SERVICE) "Item / Service (Non-cash)" else "Cash Loan",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.ink,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }

            if (debt.kind == DebtKind.ITEM_SERVICE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Item / Service", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    Spacer(modifier = Modifier.width(Space.s))
                    Text(
                        text = debt.itemDescription.ifBlank { debt.description }.ifBlank { "Item / Service" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (breakdown != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Quantity Remaining", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                        Spacer(modifier = Modifier.width(Space.s))
                        Text(
                            text = "${KarzCalculator.formatQuantity(breakdown.remainingQuantity)} of ${KarzCalculator.formatQuantity(breakdown.totalQuantity)} ${breakdown.unit}".trim(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Initial Date", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                Spacer(modifier = Modifier.width(Space.s))
                Text(
                    text = dateFormatter.format(Date(debt.dateEpochMs)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink,
                    textAlign = TextAlign.End
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Due Date",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(Space.s))
                Row(
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = debt.dueDateEpochMs ?: System.currentTimeMillis()
                            }
                            context.showDatePickerSafely(
                                year = cal.get(Calendar.YEAR),
                                monthZeroIndexed = cal.get(Calendar.MONTH),
                                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                                onDateSet = { y, m, d ->
                                    val newCal = Calendar.getInstance().apply { set(y, m, d) }
                                    onChangeDueDate(newCal.timeInMillis)
                                },
                                onFailure = { err -> onError(err.message ?: "Unable to open date picker") }
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (debt.dueDateEpochMs != null) dateFormatter.format(Date(debt.dueDateEpochMs)) else "Set Date",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primary,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Default.Edit, contentDescription = "Edit due date", modifier = Modifier.size(14.dp), tint = colors.inkSecondary)
                }
            }

            if (debt.phoneNumber.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Phone", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    Spacer(modifier = Modifier.width(Space.s))
                    Text(
                        text = debt.phoneNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Wallet Sync", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                Spacer(modifier = Modifier.width(Space.s))
                Text(
                    text = debtDetails.linkedAccountName ?: "Ledger-only (no cash entry)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Interest / Markup", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                Spacer(modifier = Modifier.width(Space.s))
                Text(
                    text = KarzCalculator.interestAuditSummary(debt),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }

            if (onScheduleReminder != null && debtDetails.outstandingPaisa > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Follow-up Reminder",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(Space.s))
                    GlassButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = debt.dueDateEpochMs ?: (System.currentTimeMillis() + 86_400_000L * 3)
                            }
                            context.showDatePickerSafely(
                                year = cal.get(Calendar.YEAR),
                                monthZeroIndexed = cal.get(Calendar.MONTH),
                                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                                onDateSet = { y, m, d ->
                                    runCatching { LocalDate.of(y, m + 1, d).toEpochDay() }
                                        .onSuccess { epochDay ->
                                            val label = "Karz follow-up: ${debt.personName} (${PkrFormatter.formatPaisa(debtDetails.outstandingPaisa)})"
                                            onScheduleReminder(debt.id, label, epochDay)
                                        }
                                },
                                onFailure = { err -> onError(err.message ?: "Unable to open reminder date picker") }
                            )
                        },
                        variant = GlassButtonVariant.Tonal,
                        testTag = "schedule_karz_reminder_button",
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    ) {
                        Text("Add Reminder", fontSize = 12.sp)
                    }
                }
            }

            if (debt.notes.isNotBlank() || debt.description.isNotBlank()) {
                Column {
                    Text(text = "Notes / Description", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = listOf(debt.description, debt.notes).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ink
                    )
                }
            }
        }
    }
}

@Composable
fun DebtEventRow(
    event: DebtEventEntity,
    isGave: Boolean,
    privacyMode: Boolean,
    modifier: Modifier = Modifier,
    onViewReceipt: ((String) -> Unit)? = null,
    onAttachReceipt: ((DebtEventEntity) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val locale = Locale.getDefault()
    val dateFormatter = remember(locale) { SimpleDateFormat("MMM dd, yyyy · hh:mm a", locale) }
    val cleanNote = remember(event.note) { KarzCalculator.displayNote(event.note) }

    val (badgeColor, title) = when (event.type) {
        DebtEventType.ORIGINAL_ADVANCE -> Pair(colors.primary, "Original Principal")
        DebtEventType.ADDITIONAL_ADVANCE -> Pair(
            if (isGave) colors.expense else colors.income,
            if (isGave) "Additional Lent" else "Additional Borrowed"
        )
        DebtEventType.REPAYMENT -> Pair(colors.income, "Repayment Recorded")
        DebtEventType.ADJUSTMENT -> Pair(colors.warning, "Adjustment")
        DebtEventType.WRITE_OFF -> Pair(colors.inkSecondary, "Written Off / Forgiven")
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        variant = GlassVariant.Card,
        shape = RoundedCornerShape(Radius.m),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(glass.subtleFill)
                    .border(0.75.dp, glass.borderEdge, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (event.type) {
                        DebtEventType.REPAYMENT -> Icons.Default.Payments
                        DebtEventType.ADDITIONAL_ADVANCE -> Icons.Default.Add
                        DebtEventType.WRITE_OFF -> Icons.Default.CheckCircle
                        else -> Icons.Default.Handshake
                    },
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink
                )
                if (cleanNote.isNotBlank()) {
                    Text(
                        text = cleanNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
                Text(
                    text = dateFormatter.format(Date(event.dateEpochMs)),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = colors.inkSecondary
                )
                val rPath = event.receiptPath
                if (rPath != null || onAttachReceipt != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (rPath != null && onViewReceipt != null) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .widthIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.primaryContainer)
                                    .clickable { onViewReceipt(rPath) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("view_event_receipt_${event.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = "View event receipt",
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "View Receipt",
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
                                    .background(glass.subtleFill)
                                    .border(0.75.dp, glass.borderEdge, RoundedCornerShape(8.dp))
                                    .clickable { onAttachReceipt(event) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("attach_event_receipt_${event.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AttachFile,
                                    contentDescription = "Attach receipt to event",
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Attach Receipt",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = colors.inkSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(Space.s))

            Text(
                text = if (privacyMode) "••••••" else PkrFormatter.formatPaisa(event.amountPaisa),
                style = AmountStyle.row,
                color = badgeColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
