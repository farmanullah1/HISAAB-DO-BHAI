package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Share
import com.example.ui.karz.KarzSlipPreviewDialog
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.ui.components.EmptyState
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccountEntity
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.domain.Money
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

import com.example.core.money.InstallmentSplitter
import com.example.core.money.PkrFormatter
import com.example.data.model.InstallmentStatus
import com.example.data.model.KarzInstallmentEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtDetailScreen(
    debtDetails: DebtWithDetails?,
    accounts: List<AccountEntity>,
    privacyMode: Boolean,
    onRecordRepayment: (debtId: Long, amountPaisa: Long, dateEpochMs: Long, accountId: Long?, recordCashMovement: Boolean, note: String) -> Unit,
    onRecordAdvance: (debtId: Long, amountPaisa: Long, dateEpochMs: Long, accountId: Long?, recordCashMovement: Boolean, note: String) -> Unit,
    onSettleWithAdjustment: (debtId: Long, reason: String) -> Unit,
    onChangeDueDate: (debtId: Long, newDueDateEpochMs: Long?) -> Unit,
    onDeleteDebt: (debtId: Long) -> Unit,
    onNavigateBack: () -> Unit,
    installments: List<KarzInstallmentEntity> = emptyList(),
    onSplitInstallments: ((debtId: Long, count: Int, isWeekly: Boolean, firstDueDateEpochDay: Long) -> Unit)? = null,
    onPayInstallment: ((installment: KarzInstallmentEntity, amountPaisa: Long, accountId: Long?, trackCash: Boolean, note: String) -> Unit)? = null,
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

    var showRepaymentDialog by remember { mutableStateOf(false) }
    var isFullSettlementRequested by remember { mutableStateOf(false) }
    var showAdvanceDialog by remember { mutableStateOf(false) }
    var showSettleDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSlipPreviewDialog by remember { mutableStateOf(false) }
    var showSplitInstallmentDialog by remember { mutableStateOf(false) }
    var payingInstallment by remember { mutableStateOf<KarzInstallmentEntity?>(null) }

    val colors = HisaabTheme.colors

    if (debtDetails == null) {
        var loadingTimedOut by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(1000L)
            loadingTimedOut = true
        }
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = colors.canvas,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                HisaabTopBar(
                    title = "Debt Details",
                    onBack = onNavigateBack,
                    backTestTag = "debt_detail_back_button"
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(Space.l),
                contentAlignment = Alignment.Center
            ) {
                if (!loadingTimedOut) {
                    CircularProgressIndicator(color = colors.primary)
                } else {
                    EmptyState(
                        icon = Icons.Default.Handshake,
                        title = "Loan record not found",
                        body = "This debt record may have been deleted or settled.",
                        actionLabel = "Go Back",
                        onAction = onNavigateBack
                    )
                }
            }
        }
        return
    }

    val debt = debtDetails.debt
    val isGave = debt.direction == DebtDirection.I_GAVE
    val progress = if (debtDetails.totalPrincipalPaisa > 0) {
        (debtDetails.totalRepaidPaisa.toFloat() / debtDetails.totalPrincipalPaisa.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val isSettled = debt.status == DebtStatus.SETTLED || debtDetails.outstandingPaisa == 0L
    val isWrittenOff = debt.status == DebtStatus.WRITTEN_OFF

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            HisaabTopBar(
                title = debt.personName,
                subtitle = if (isGave) "Receivable loan ledger" else "Payable loan ledger",
                onBack = onNavigateBack,
                backTestTag = "debt_detail_back_button",
                actions = {
                    IconButton(
                        onClick = { showSlipPreviewDialog = true },
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .testTag("share_karz_top_bar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Slip",
                            tint = colors.primary
                        )
                    }
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .testTag("delete_debt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Debt",
                            tint = colors.expense
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("debt_detail_content"),
            contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.l)
        ) {
            // Outstanding Hero Card
            item {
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
                        // Direction Badge & Status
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

                            // Status Chip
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

                        // Repayment Progress Bar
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

            // Quick Actions: Record Repayment / Add Advance
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isSettled && !isWrittenOff) {
                        Button(
                            onClick = {
                                isFullSettlementRequested = true
                                showRepaymentDialog = true
                            },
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
                            onClick = {
                                isFullSettlementRequested = false
                                showRepaymentDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("record_repayment_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline)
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
                            onClick = { showAdvanceDialog = true },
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

            // Installment Plan & Schedule Card
            if (debt.kind == com.example.data.model.DebtKind.MONEY && !isSettled) {
                item {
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
                                        onClick = { showSplitInstallmentDialog = true },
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
                                    text = "${installments.count { it.status == InstallmentStatus.PAID }} of ${installments.size} Paid · Total ${PkrFormatter.format(debtDetails.outstandingPaisa)} remaining",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                installments.forEach { inst ->
                                    val isPaid = inst.status == InstallmentStatus.PAID
                                    val dateText = remember(inst.dueDateEpochDay) {
                                        java.time.LocalDate.ofEpochDay(inst.dueDateEpochDay).format(java.time.format.DateTimeFormatter.ofPattern("MMM dd, yyyy"))
                                    }
                                    Surface(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.surfaceRaised,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline)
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
                                                        onClick = { payingInstallment = inst },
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
            }

            // WhatsApp Karz Slip & PDF Statement Share Banner Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, colors.outline, RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = androidx.compose.material3.ripple(),
                            onClick = { showSlipPreviewDialog = true }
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

            // Key Debt Information Grid Card
            item {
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

                        // Given/Taken Date
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Initial Date", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                            Text(text = dateFormatter.format(Date(debt.dateEpochMs)), style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                        }

                        // Due Date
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
                                                    onChangeDueDate(debt.id, newCal.timeInMillis)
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

                        // Contact phone
                        if (debt.phoneNumber.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Phone", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                                Text(text = debt.phoneNumber, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            }
                        }

                        // Linked Account
                        if (debtDetails.linkedAccountName != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Linked Account", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                                Text(text = debtDetails.linkedAccountName, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            }
                        }

                        // Notes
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

            // Settle / Write-off action button (if outstanding remains)
            if (!isSettled && !isWrittenOff) {
                item {
                    OutlinedButton(
                        onClick = { showSettleDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline)
                    ) {
                        Text(
                            text = "Settle / Write Off with Adjustment Reason",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            // Chronological Activity Timeline Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ACTIVITY HISTORY (${debtDetails.events.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }

            // Event items
            items(
                items = debtDetails.events.reversed(),
                key = { it.id }
            ) { event ->
                DebtEventRow(
                    event = event,
                    isGave = isGave,
                    privacyMode = privacyMode
                )
            }
        }
    }

    // Repayment Dialog
    if (showRepaymentDialog) {
        DebtRepaymentDialog(
            debt = debt,
            maxAmountPaisa = debtDetails.outstandingPaisa,
            initialFullAmount = isFullSettlementRequested,
            accounts = accounts,
            onDismiss = { showRepaymentDialog = false },
            onConfirm = { amountPaisa, dateEpoch, accountId, trackCash, note ->
                showRepaymentDialog = false
                onRecordRepayment(debt.id, amountPaisa, dateEpoch, accountId, trackCash, note)
            }
        )
    }

    // Additional Advance Dialog
    if (showAdvanceDialog) {
        DebtAdvanceDialog(
            debt = debt,
            accounts = accounts,
            onDismiss = { showAdvanceDialog = false },
            onConfirm = { amountPaisa, dateEpoch, accountId, trackCash, note ->
                showAdvanceDialog = false
                onRecordAdvance(debt.id, amountPaisa, dateEpoch, accountId, trackCash, note)
            }
        )
    }

    // Settle / Write Off Dialog
    if (showSettleDialog) {
        var reason by remember { mutableStateOf("") }
        var attempted by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showSettleDialog = false },
            modifier = Modifier.widthIn(max = 500.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = colors.surface,
            title = {
                Text(
                    text = "Settle / Write Off Debt",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Outstanding balance: ${Money.formatPkr(debtDetails.outstandingPaisa)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                    Text(
                        text = "Enter reason for balance adjustment or write-off (e.g. debt forgiven, mutual discount, cash resolved externally):",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        placeholder = { Text("Reason (required)") },
                        isError = attempted && reason.isBlank(),
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    if (attempted && reason.isBlank()) {
                        InlineErrorText("Please enter a short reason for settling or writing off")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        attempted = true
                        if (reason.isNotBlank()) {
                            showSettleDialog = false
                            onSettleWithAdjustment(debt.id, reason.trim())
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Confirm Settlement")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSettleDialog = false },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            modifier = Modifier.widthIn(max = 500.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = colors.surface,
            title = {
                Text(
                    text = "Delete Debt Record?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
            },
            text = {
                Text(
                    "This will permanently remove this debt and its activity history. Any past cash movements in accounts will remain intact.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteDebt(debt.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.expense,
                        contentColor = colors.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            }
        )
    }

    if (showSplitInstallmentDialog && debtDetails != null) {
        var countText by remember { mutableStateOf("3") }
        var isWeekly by remember { mutableStateOf(false) }
        var attempted by remember { mutableStateOf(false) }
        val count = countText.toIntOrNull()
        val countValid = count != null && count in 2..120
        val previewAmounts = remember(count, debtDetails.outstandingPaisa) {
            if (count != null && count in 2..120 && debtDetails.outstandingPaisa > 0L) {
                InstallmentSplitter.split(debtDetails.outstandingPaisa, count)
            } else emptyList()
        }

        AlertDialog(
            onDismissRequest = { showSplitInstallmentDialog = false },
            modifier = Modifier.widthIn(max = 500.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = colors.surface,
            title = {
                Text(
                    text = "Split into Installments",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Divide outstanding balance of ${PkrFormatter.format(debtDetails.outstandingPaisa)} into scheduled installments.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                    OutlinedTextField(
                        value = countText,
                        onValueChange = { input -> countText = input.filter { it.isDigit() } },
                        label = { Text("Number of Installments (2-120)") },
                        isError = attempted && !countValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = hisaabOutlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (attempted && !countValid) {
                        InlineErrorText("Enter an installment count between 2 and 120")
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, colors.outline, RoundedCornerShape(10.dp))
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (!isWeekly) colors.primaryContainer else Color.Transparent)
                                .clickable { isWeekly = false }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Monthly",
                                color = if (!isWeekly) colors.onPrimaryContainer else colors.inkSecondary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (!isWeekly) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isWeekly) colors.primaryContainer else Color.Transparent)
                                .clickable { isWeekly = true }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Weekly",
                                color = if (isWeekly) colors.onPrimaryContainer else colors.inkSecondary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isWeekly) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    if (previewAmounts.isNotEmpty()) {
                        Text(
                            "Preview Schedule (${previewAmounts.size} parts):",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        previewAmounts.take(3).forEachIndexed { idx, amt ->
                            Text(
                                "• Part ${idx + 1}: ${PkrFormatter.format(amt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.ink
                            )
                        }
                        if (previewAmounts.size > 3) {
                            Text("... and ${previewAmounts.size - 3} more", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        attempted = true
                        if (countValid && count != null) {
                            onSplitInstallments?.invoke(
                                debt.id,
                                count,
                                isWeekly,
                                java.time.LocalDate.now().plusDays(if (isWeekly) 7L else 30L).toEpochDay()
                            )
                            showSplitInstallmentDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Confirm Schedule")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSplitInstallmentDialog = false },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            }
        )
    }

    if (payingInstallment != null) {
        val inst = payingInstallment!!
        var selectedAccId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
        var recordCash by remember { mutableStateOf(true) }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { payingInstallment = null },
            modifier = Modifier.widthIn(max = 500.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = colors.surface,
            title = {
                Text(
                    text = "Pay Installment ${inst.number}/${inst.totalCount}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Amount due: ${PkrFormatter.format(inst.scheduledPaisa - inst.paidPaisa)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                    if (accounts.isNotEmpty()) {
                        Text("Account:", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            accounts.forEach { acc ->
                                val isSelected = acc.id == selectedAccId
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            1.dp,
                                            if (isSelected) colors.primary else colors.outline,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedAccId = acc.id },
                                    color = if (isSelected) colors.primaryContainer else colors.surfaceRaised
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = if (isSelected) "●" else "○",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) colors.onPrimaryContainer else colors.inkSecondary,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                        Text(
                                            text = acc.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Payment Note (Optional)") },
                        colors = hisaabOutlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPayInstallment?.invoke(
                            inst,
                            inst.scheduledPaisa - inst.paidPaisa,
                            selectedAccId,
                            recordCash,
                            note
                        )
                        payingInstallment = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Record Payment")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { payingInstallment = null },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            }
        )
    }

    if (showSlipPreviewDialog && debtDetails != null) {
        KarzSlipPreviewDialog(
            debtDetails = debtDetails,
            onDismiss = { showSlipPreviewDialog = false },
            onError = onError
        )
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
        DebtEventType.REPAYMENT -> Pair(
            colors.income,
            "Repayment Recorded"
        )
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

@Composable
fun DebtRepaymentDialog(
    debt: com.example.data.model.DebtEntity,
    maxAmountPaisa: Long,
    accounts: List<AccountEntity>,
    initialFullAmount: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (amountPaisa: Long, dateEpochMs: Long, accountId: Long?, recordCash: Boolean, note: String) -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

    var amountInput by remember {
        mutableStateOf(if (initialFullAmount) Money.toDecimalString(maxAmountPaisa) else "")
    }
    var note by remember { mutableStateOf("") }
    var dateEpochMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var recordCashMovement by remember { mutableStateOf(true) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var attempted by remember { mutableStateOf(false) }

    val amountPaisa = Money.parsePaisa(amountInput) ?: 0L
    val isValid = amountPaisa > 0L && amountPaisa <= maxAmountPaisa
    val amountError = if (attempted && !isValid) {
        if (amountPaisa <= 0L) "Enter a payment amount greater than 0"
        else "Amount cannot exceed ${Money.formatPkr(maxAmountPaisa)}"
    } else null

    val dialogTitle = if (debt.direction == DebtDirection.I_TOOK) {
        if (initialFullAmount) "Mark as Paid Back" else "Record Partial Repayment"
    } else {
        if (initialFullAmount) "Mark as Received in Full" else "Record Partial Receipt"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Outstanding remaining: ${Money.formatPkr(maxAmountPaisa)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )

                // Quick settlement chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, if (amountPaisa == maxAmountPaisa) colors.primary else colors.outline, RoundedCornerShape(8.dp))
                            .background(if (amountPaisa == maxAmountPaisa) colors.primaryContainer else colors.surfaceRaised)
                            .clickable { amountInput = Money.toDecimalString(maxAmountPaisa) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Full (${Money.formatPkr(maxAmountPaisa)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (amountPaisa == maxAmountPaisa) colors.onPrimaryContainer else colors.ink,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (maxAmountPaisa > 10000L) {
                        val halfPaisa = maxAmountPaisa / 2
                        Box(
                            modifier = Modifier
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, if (amountPaisa == halfPaisa) colors.primary else colors.outline, RoundedCornerShape(8.dp))
                                .background(if (amountPaisa == halfPaisa) colors.primaryContainer else colors.surfaceRaised)
                                .clickable { amountInput = Money.toDecimalString(halfPaisa) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "50% (${Money.formatPkr(halfPaisa)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (amountPaisa == halfPaisa) colors.onPrimaryContainer else colors.ink
                            )
                        }
                    }
                }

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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                InlineErrorText(amountError)

                // Date Picker Button
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, colors.outline, RoundedCornerShape(8.dp))
                        .clickable {
                            runCatching {
                                val cal = Calendar.getInstance().apply { timeInMillis = dateEpochMs }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val newCal = Calendar.getInstance().apply { set(y, m, d) }
                                        dateEpochMs = newCal.timeInMillis
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                        },
                    color = colors.surfaceRaised
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkSecondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Date: ${dateFormatter.format(Date(dateEpochMs))}", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    }
                }

                // Account Movement Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Track cash in account", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    Switch(
                        checked = recordCashMovement,
                        onCheckedChange = { recordCashMovement = it },
                        colors = hisaabSwitchColors()
                    )
                }

                if (recordCashMovement) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accounts.forEach { acc ->
                            val sel = selectedAccountId == acc.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, if (sel) colors.primary else colors.outline, RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.primaryContainer else colors.surfaceRaised)
                                    .clickable { selectedAccountId = acc.id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = acc.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) colors.onPrimaryContainer else colors.ink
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
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (!isValid) return@Button
                    onConfirm(
                        amountPaisa,
                        dateEpochMs,
                        if (recordCashMovement) selectedAccountId else null,
                        recordCashMovement,
                        note.trim()
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Confirm Repayment")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}

@Composable
fun DebtAdvanceDialog(
    debt: com.example.data.model.DebtEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (amountPaisa: Long, dateEpochMs: Long, accountId: Long?, recordCash: Boolean, note: String) -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

    var amountInput by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var dateEpochMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var recordCashMovement by remember { mutableStateOf(true) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var attempted by remember { mutableStateOf(false) }

    val amountPaisa = Money.parsePaisa(amountInput) ?: 0L
    val isValid = amountPaisa > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = if (debt.direction == DebtDirection.I_GAVE) "Give Additional Money" else "Borrow Additional Money",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            amountInput = input
                        }
                    },
                    label = { Text("Advance Amount (PKR) *") },
                    singleLine = true,
                    isError = attempted && !isValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (attempted && !isValid) {
                    InlineErrorText("Enter a valid amount greater than 0")
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, colors.outline, RoundedCornerShape(8.dp))
                        .clickable {
                            runCatching {
                                val cal = Calendar.getInstance().apply { timeInMillis = dateEpochMs }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val newCal = Calendar.getInstance().apply { set(y, m, d) }
                                        dateEpochMs = newCal.timeInMillis
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                        },
                    color = colors.surfaceRaised
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkSecondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Date: ${dateFormatter.format(Date(dateEpochMs))}", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Track cash in account", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    Switch(
                        checked = recordCashMovement,
                        onCheckedChange = { recordCashMovement = it },
                        colors = hisaabSwitchColors()
                    )
                }

                if (recordCashMovement) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accounts.forEach { acc ->
                            val sel = selectedAccountId == acc.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, if (sel) colors.primary else colors.outline, RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.primaryContainer else colors.surfaceRaised)
                                    .clickable { selectedAccountId = acc.id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = acc.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) colors.onPrimaryContainer else colors.ink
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
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (!isValid) return@Button
                    onConfirm(
                        amountPaisa,
                        dateEpochMs,
                        if (recordCashMovement) selectedAccountId else null,
                        recordCashMovement,
                        note.trim()
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Confirm Advance")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}
