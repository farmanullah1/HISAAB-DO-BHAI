package com.example.ui.screens.debt

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.money.PkrFormatter
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtWithDetails
import com.example.data.model.InstallmentStatus
import com.example.data.model.KarzInstallmentEntity
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale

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
    val debt = debtDetails.debt

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, colors.outline, RoundedCornerShape(20.dp)),
        color = colors.surface,
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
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
                            if (isGave) colors.income.copy(alpha = 0.12f)
                            else colors.expense.copy(alpha = 0.12f)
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
                            text = if (isGave) "I Lent Money" else "I Borrowed Money",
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
                        .background(statusColor.copy(alpha = 0.12f))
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

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isGave) "Amount ${debt.personName} Owes You" else "Amount You Owe ${debt.personName}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )
            Text(
                text = if (privacyMode) "••••••" else Money.formatPkr(debtDetails.outstandingPaisa),
                style = MaterialTheme.typography.headlineLarge,
                color = if (isGave) colors.income else colors.expense,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = if (isGave) colors.income else colors.expense,
                trackColor = colors.surfaceSunken
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Repaid: ${if (privacyMode) "••••" else Money.formatPkr(debtDetails.totalRepaidPaisa)} (${(progress * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Text(
                    text = "Total: ${if (privacyMode) "••••" else Money.formatPkr(debtDetails.totalPrincipalPaisa)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }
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
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!isSettled && !isWrittenOff) {
            Button(
                onClick = onFullSettlement,
                modifier = Modifier
                    .weight(1.2f)
                    .height(48.dp)
                    .testTag("mark_paid_back_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.onPrimary)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isGave) "Receive All" else "Mark as Paid Back",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onPartialRepayment,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("record_repayment_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Icon(Icons.Default.Payments, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Partial",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.ink
                )
            }

            IconButton(
                onClick = onAddAdvance,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                    .testTag("record_advance_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = if (isGave) "+ Add Advance" else "+ Borrow More", tint = colors.ink)
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.income.copy(alpha = 0.1f))
                    .padding(12.dp),
                color = Color.Transparent
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
}

@Composable
fun DebtInstallmentPlanCard(
    installments: List<KarzInstallmentEntity>,
    outstandingPaisa: Long,
    privacyMode: Boolean,
    onSplitPlan: () -> Unit,
    onPayInstallment: (KarzInstallmentEntity) -> Unit
) {
    val colors = HisaabTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, colors.outline, RoundedCornerShape(16.dp)),
        color = colors.surface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                    Button(
                        onClick = onSplitPlan,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = Sizes.minTouch)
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
                    val dateText = remember(inst.dueDateEpochDay) {
                        LocalDate.ofEpochDay(inst.dueDateEpochDay).format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceRaised,
                        border = BorderStroke(1.dp, colors.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Installment ${inst.number} of ${inst.totalCount}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.ink
                                )
                                Text(
                                    text = "Due: $dateText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (privacyMode) "Rs. •••••" else PkrFormatter.format(inst.scheduledPaisa),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                if (!isPaid) {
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
    }
}

@Composable
fun DebtShareSlipBannerCard(onClick: () -> Unit) {
    val colors = HisaabTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, colors.outline, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                onClick = onClick
            )
            .testTag("open_karz_slip_preview_card"),
        color = colors.surface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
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
                        text = "Send a polite reminder or itemized PDF statement",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }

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
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val debt = debtDetails.debt

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, colors.outline, RoundedCornerShape(16.dp)),
        color = colors.surface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                Text(text = "Initial Date", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                Text(text = dateFormatter.format(Date(debt.dateEpochMs)), style = MaterialTheme.typography.bodyMedium, color = colors.ink)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Due Date", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                Row(
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            runCatching {
                                val cal = Calendar.getInstance().apply {
                                    timeInMillis = debt.dueDateEpochMs ?: System.currentTimeMillis()
                                }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val newCal = Calendar.getInstance().apply { set(y, m, d) }
                                        onChangeDueDate(newCal.timeInMillis)
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }.onFailure { err ->
                                onError(err.message ?: "Unable to open date picker")
                            }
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
                    Text(text = debt.phoneNumber, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                }
            }

            if (debtDetails.linkedAccountName != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Linked Account", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    Text(text = debtDetails.linkedAccountName, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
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
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.US) }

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

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, colors.outline, RoundedCornerShape(14.dp)),
        color = colors.surface,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceRaised),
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
                if (event.note.isNotBlank()) {
                    Text(
                        text = event.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
                Text(
                    text = dateFormatter.format(Date(event.dateEpochMs)),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = colors.inkSecondary
                )
            }

            Text(
                text = if (privacyMode) "••••••" else Money.formatPkr(event.amountPaisa),
                style = MaterialTheme.typography.titleMedium,
                color = badgeColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
