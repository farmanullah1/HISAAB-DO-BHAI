package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccountEntity
import com.example.data.model.DebtDirection
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.data.model.KarzInstallmentEntity
import com.example.ui.charts.KarzRepaymentTrendCard
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassTopBar
import com.example.ui.components.ReceiptViewerDialog
import com.example.ui.karz.KarzSlipPreviewDialog
import com.example.ui.screens.debt.DebtAdvanceDialog
import com.example.ui.screens.debt.DebtDeleteConfirmationDialog
import com.example.ui.screens.debt.DebtDetailsTermsCard
import com.example.ui.screens.debt.DebtEventRow
import com.example.ui.screens.debt.DebtHeroSummaryCard
import com.example.ui.screens.debt.DebtInstallmentPlanCard
import com.example.ui.screens.debt.DebtPayInstallmentDialog
import com.example.ui.screens.debt.DebtQuickActionsRow
import com.example.ui.screens.debt.DebtRepaymentDialog
import com.example.ui.screens.debt.DebtSettleWriteOffDialog
import com.example.ui.screens.debt.DebtShareSlipBannerCard
import com.example.ui.screens.debt.DebtSplitInstallmentsDialog
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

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
    onRecordRepaymentWithMeta: ((debtId: Long, amountPaisa: Long, dateEpochMs: Long, accountId: Long?, recordCashMovement: Boolean, note: String, returnedItemQuantity: Double?, receiptPath: String?) -> Unit)? = null,
    onRecordAdvanceWithMeta: ((debtId: Long, amountPaisa: Long, dateEpochMs: Long, accountId: Long?, recordCashMovement: Boolean, note: String, additionalItemQuantity: Double?, receiptPath: String?) -> Unit)? = null,
    onPayInstallmentWithReceipt: ((installment: KarzInstallmentEntity, amountPaisa: Long, accountId: Long?, trackCash: Boolean, note: String, receiptPath: String?) -> Unit)? = null,
    onRescheduleInstallment: ((installment: KarzInstallmentEntity, newDueDateEpochDay: Long) -> Unit)? = null,
    onSaveReceiptImage: (suspend (Uri) -> String?)? = null,
    onAttachEventReceipt: ((eventId: Long, receiptPath: String?) -> Unit)? = null,
    onScheduleReminder: ((debtId: Long, title: String, dateEpochDay: Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()
    val dateFormatter = remember(locale) { SimpleDateFormat("MMM dd, yyyy", locale) }
    val scope = rememberCoroutineScope()

    var showRepaymentDialog by remember { mutableStateOf(false) }
    var isFullSettlementRequested by remember { mutableStateOf(false) }
    var showAdvanceDialog by remember { mutableStateOf(false) }
    var showSettleDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSlipPreviewDialog by remember { mutableStateOf(false) }
    var showSplitInstallmentDialog by remember { mutableStateOf(false) }
    var payingInstallment by remember { mutableStateOf<KarzInstallmentEntity?>(null) }
    var viewingReceiptPath by remember { mutableStateOf<String?>(null) }
    var pendingAttachEventId by remember { mutableStateOf<Long?>(null) }

    val attachReceiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetId = pendingAttachEventId
        pendingAttachEventId = null
        if (uri != null && targetId != null && onSaveReceiptImage != null && onAttachEventReceipt != null) {
            scope.launch {
                val savedPath = onSaveReceiptImage(uri)
                if (savedPath != null) {
                    onAttachEventReceipt(targetId, savedPath)
                }
            }
        }
    }

    val colors = HisaabTheme.colors

    if (debtDetails == null) {
        var loadingTimedOut by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(1000L)
            loadingTimedOut = true
        }
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                GlassTopBar(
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

    val subtitleText = buildString {
        append(if (isGave) "Receivable" else "Payable")
        append(if (debt.kind == DebtKind.ITEM_SERVICE) " · Item / Service" else " · Cash Loan")
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            GlassTopBar(
                title = debt.personName,
                subtitle = subtitleText,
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
            item {
                DebtHeroSummaryCard(
                    debtDetails = debtDetails,
                    isGave = isGave,
                    isSettled = isSettled,
                    isWrittenOff = isWrittenOff,
                    progress = progress,
                    privacyMode = privacyMode
                )
            }

            item {
                DebtQuickActionsRow(
                    isGave = isGave,
                    isSettled = isSettled,
                    isWrittenOff = isWrittenOff,
                    onFullSettlement = {
                        isFullSettlementRequested = true
                        showRepaymentDialog = true
                    },
                    onPartialRepayment = {
                        isFullSettlementRequested = false
                        showRepaymentDialog = true
                    },
                    onAddAdvance = { showAdvanceDialog = true }
                )
            }

            if (debtDetails.events.size >= 2) {
                item(key = "karz_repayment_trend") {
                    KarzRepaymentTrendCard(
                        events = debtDetails.events,
                        originalPrincipalPaisa = debt.originalPrincipalPaisa,
                        progressFraction = progress,
                        privacyMode = privacyMode
                    )
                }
            }

            if (debt.kind == DebtKind.MONEY && !isSettled) {
                item {
                    DebtInstallmentPlanCard(
                        installments = installments,
                        outstandingPaisa = debtDetails.outstandingPaisa,
                        privacyMode = privacyMode,
                        onSplitPlan = { showSplitInstallmentDialog = true },
                        onPayInstallment = { payingInstallment = it },
                        onRescheduleInstallment = onRescheduleInstallment
                    )
                }
            }

            item {
                DebtShareSlipBannerCard(onClick = { showSlipPreviewDialog = true })
            }

            item {
                DebtDetailsTermsCard(
                    debtDetails = debtDetails,
                    dateFormatter = dateFormatter,
                    onChangeDueDate = { newDue -> onChangeDueDate(debt.id, newDue) },
                    onError = onError,
                    onScheduleReminder = onScheduleReminder
                )
            }

            if (!isSettled && !isWrittenOff) {
                item {
                    GlassButton(
                        onClick = { showSettleDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        variant = GlassButtonVariant.Quiet,
                        testTag = "settle_write_off_button"
                    ) {
                        Text(
                            text = "Settle / Write Off with Adjustment Reason",
                            color = colors.inkSecondary
                        )
                    }
                }
            }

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

            items(
                items = debtDetails.events.reversed(),
                key = { it.id }
            ) { event ->
                DebtEventRow(
                    event = event,
                    isGave = isGave,
                    privacyMode = privacyMode,
                    onViewReceipt = { path -> viewingReceiptPath = path },
                    onAttachReceipt = if (onSaveReceiptImage != null && onAttachEventReceipt != null) {
                        { targetEvent ->
                            pendingAttachEventId = targetEvent.id
                            runCatching {
                                attachReceiptPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }.onFailure {
                                pendingAttachEventId = null
                                onError("Photo picker is unavailable on this device.")
                            }
                        }
                    } else null
                )
            }
        }
    }

    if (showRepaymentDialog) {
        DebtRepaymentDialog(
            debt = debt,
            maxAmountPaisa = debtDetails.outstandingPaisa,
            initialFullAmount = isFullSettlementRequested,
            remainingItemQuantity = debtDetails.remainingItemQuantity,
            onSaveReceiptImage = onSaveReceiptImage,
            accounts = accounts,
            onDismiss = { showRepaymentDialog = false },
            onConfirm = { amountPaisa, dateEpoch, accountId, trackCash, note ->
                showRepaymentDialog = false
                onRecordRepayment(debt.id, amountPaisa, dateEpoch, accountId, trackCash, note)
            },
            onConfirmWithMeta = if (onRecordRepaymentWithMeta != null) {
                { amountPaisa, dateEpoch, accountId, trackCash, note, returnedQty, receiptPath ->
                    showRepaymentDialog = false
                    onRecordRepaymentWithMeta(
                        debt.id,
                        amountPaisa,
                        dateEpoch,
                        accountId,
                        trackCash,
                        note,
                        returnedQty,
                        receiptPath
                    )
                }
            } else null
        )
    }

    if (showAdvanceDialog) {
        DebtAdvanceDialog(
            debt = debt,
            accounts = accounts,
            onDismiss = { showAdvanceDialog = false },
            onConfirm = { amountPaisa, dateEpoch, accountId, trackCash, note ->
                showAdvanceDialog = false
                onRecordAdvance(debt.id, amountPaisa, dateEpoch, accountId, trackCash, note)
            },
            onSaveReceiptImage = onSaveReceiptImage,
            onConfirmWithMeta = if (onRecordAdvanceWithMeta != null) {
                { amountPaisa, dateEpoch, accountId, trackCash, note, addedQty, receiptPath ->
                    showAdvanceDialog = false
                    onRecordAdvanceWithMeta(
                        debt.id,
                        amountPaisa,
                        dateEpoch,
                        accountId,
                        trackCash,
                        note,
                        addedQty,
                        receiptPath
                    )
                }
            } else null
        )
    }

    if (showSettleDialog) {
        DebtSettleWriteOffDialog(
            outstandingPaisa = debtDetails.outstandingPaisa,
            onDismiss = { showSettleDialog = false },
            onConfirm = { reason ->
                showSettleDialog = false
                onSettleWithAdjustment(debt.id, reason)
            }
        )
    }

    if (showDeleteDialog) {
        DebtDeleteConfirmationDialog(
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                onDeleteDebt(debt.id)
            }
        )
    }

    if (showSplitInstallmentDialog) {
        DebtSplitInstallmentsDialog(
            outstandingPaisa = debtDetails.outstandingPaisa,
            onDismiss = { showSplitInstallmentDialog = false },
            onConfirm = { count, isWeekly, firstDueDateEpochDay ->
                onSplitInstallments?.invoke(debt.id, count, isWeekly, firstDueDateEpochDay)
                showSplitInstallmentDialog = false
            }
        )
    }

    payingInstallment?.let { inst ->
        DebtPayInstallmentDialog(
            installment = inst,
            accounts = accounts,
            onDismiss = { payingInstallment = null },
            onConfirm = { amountPaisa, accountId, trackCash, note ->
                onPayInstallment?.invoke(inst, amountPaisa, accountId, trackCash, note)
                payingInstallment = null
            },
            onSaveReceiptImage = onSaveReceiptImage,
            onConfirmWithReceipt = if (onPayInstallmentWithReceipt != null) {
                { amountPaisa, accountId, trackCash, note, receiptPath ->
                    onPayInstallmentWithReceipt(inst, amountPaisa, accountId, trackCash, note, receiptPath)
                    payingInstallment = null
                }
            } else null
        )
    }

    if (showSlipPreviewDialog) {
        KarzSlipPreviewDialog(
            debtDetails = debtDetails,
            onDismiss = { showSlipPreviewDialog = false },
            onError = onError
        )
    }

    viewingReceiptPath?.let { path ->
        ReceiptViewerDialog(
            filePath = path,
            onDismiss = { viewingReceiptPath = null }
        )
    }
}
