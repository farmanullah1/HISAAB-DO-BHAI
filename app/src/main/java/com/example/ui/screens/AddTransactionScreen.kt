package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.core.finance.CategorySuggestionEngine
import com.example.core.finance.TransactionTagCodec
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.GlassTopBar
import com.example.ui.components.HisaabFilterChip
import com.example.ui.components.InlineErrorText
import com.example.ui.components.LocalHaptics
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.util.showDatePickerSafely
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.model.TxnTemplateEntity
import com.example.domain.Money
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.NumericKeypad
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun paisaToBufferString(paisa: Long): String {
    if (paisa <= 0L) return ""
    val whole = paisa / 100L
    val cents = (paisa % 100L).toInt()
    return if (cents == 0) whole.toString() else "$whole.${cents.toString().padStart(2, '0')}"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionScreen(
    accounts: List<AccountEntity>,
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    initialType: TransactionType = TransactionType.EXPENSE,
    editingTransaction: TransactionEntity? = null,
    initialAmountPaisa: Long? = null,
    initialNote: String = "",
    initialAccountId: Long? = null,
    initialCategoryId: Long? = null,
    templates: List<TxnTemplateEntity> = emptyList(),
    onUseTemplate: (Long) -> Unit = {},
    onSaveTemplate: ((label: String, type: TransactionType, amountPaisa: Long?, accountId: Long?, categoryId: Long?, note: String) -> Unit)? = null,
    onArchiveTemplate: (Long) -> Unit = {},
    onSaveExpense: (amountPaisa: Long, fromAccountId: Long, categoryId: Long, note: String, dateEpochMs: Long, receiptPath: String?, onComplete: () -> Unit, onError: () -> Unit) -> Unit,
    onSaveIncome: (amountPaisa: Long, toAccountId: Long, categoryId: Long, note: String, dateEpochMs: Long, receiptPath: String?, onComplete: () -> Unit, onError: () -> Unit) -> Unit,
    onSaveTransfer: (amountPaisa: Long, fromAccountId: Long, toAccountId: Long, note: String, dateEpochMs: Long, onComplete: () -> Unit, onError: () -> Unit) -> Unit,
    onUpdateTransaction: ((txId: Long, type: TransactionType, amountPaisa: Long, fromAccId: Long?, toAccId: Long?, categoryId: Long?, note: String, dateEpochMs: Long, receiptPath: String?, onComplete: () -> Unit, onError: () -> Unit) -> Unit)? = null,
    onSaveReceiptImage: suspend (Uri) -> String?,
    onTransactionSaved: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    onError: (String) -> Unit = {},
    priorTransactions: List<TransactionItem> = emptyList(),
    initialReceiptPaths: List<String> = emptyList(),
    onSaveExpenseWithReceipts: ((amountPaisa: Long, fromAccountId: Long, categoryId: Long, note: String, dateEpochMs: Long, receiptPaths: List<String>, onComplete: () -> Unit, onError: () -> Unit) -> Unit)? = null,
    onSaveIncomeWithReceipts: ((amountPaisa: Long, toAccountId: Long, categoryId: Long, note: String, dateEpochMs: Long, receiptPaths: List<String>, onComplete: () -> Unit, onError: () -> Unit) -> Unit)? = null,
    onUpdateTransactionWithReceipts: ((txId: Long, type: TransactionType, amountPaisa: Long, fromAccId: Long?, toAccId: Long?, categoryId: Long?, note: String, dateEpochMs: Long, receiptPaths: List<String>, onComplete: () -> Unit, onError: () -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass

    val isEditMode = editingTransaction != null
    val startingType = editingTransaction?.type?.takeIf {
        it == TransactionType.EXPENSE || it == TransactionType.INCOME || it == TransactionType.TRANSFER
    } ?: initialType

    val validPrefillAccountId = remember(accounts, initialAccountId) {
        initialAccountId?.takeIf { id -> accounts.any { it.id == id } }
    }

    var selectedType by remember(editingTransaction?.id, initialType) { mutableStateOf(startingType) }
    var keypadBuffer by remember(editingTransaction?.id, initialAmountPaisa) {
        val prefill = editingTransaction?.amountPaisa ?: initialAmountPaisa?.takeIf { it > 0L }
        mutableStateOf(prefill?.let { paisaToBufferString(it) } ?: "")
    }
    var selectedFromAccountId by remember(accounts, editingTransaction?.id, validPrefillAccountId) {
        val initialFrom = editingTransaction?.fromAccountId
            ?: (if (startingType != TransactionType.INCOME) validPrefillAccountId else null)
            ?: accounts.firstOrNull()?.id
        mutableStateOf(initialFrom)
    }
    var selectedToAccountId by remember(accounts, editingTransaction?.id, validPrefillAccountId) {
        val initialTo = editingTransaction?.toAccountId
            ?: if (startingType == TransactionType.INCOME && validPrefillAccountId != null) {
                validPrefillAccountId
            } else {
                val fromId = editingTransaction?.fromAccountId ?: validPrefillAccountId ?: accounts.firstOrNull()?.id
                accounts.firstOrNull { it.id != fromId }?.id ?: accounts.firstOrNull()?.id
            }
        mutableStateOf(initialTo)
    }
    var selectedCategoryId by remember(selectedType, expenseCategories, incomeCategories, editingTransaction?.id, initialCategoryId) {
        val initialCat = if (editingTransaction != null && editingTransaction.type == selectedType) {
            editingTransaction.categoryId
        } else if (selectedType == TransactionType.EXPENSE) {
            initialCategoryId?.takeIf { id -> expenseCategories.any { it.id == id } }
                ?: expenseCategories.firstOrNull()?.id
        } else if (selectedType == TransactionType.INCOME) {
            initialCategoryId?.takeIf { id -> incomeCategories.any { it.id == id } }
                ?: incomeCategories.firstOrNull()?.id
        } else {
            null
        }
        mutableStateOf(initialCat)
    }
    val initialParsedNote = remember(editingTransaction?.id, initialNote) {
        val rawNote = editingTransaction?.note ?: initialNote
        TransactionTagCodec.parse(rawNote)
    }
    var note by remember(editingTransaction?.id, initialNote) { mutableStateOf(initialParsedNote.cleanNote) }
    var selectedTags by remember(editingTransaction?.id, initialNote) { mutableStateOf(initialParsedNote.tags.toSet()) }
    var customTagInput by remember { mutableStateOf("") }
    var selectedDateEpochMs by remember(editingTransaction?.id) {
        mutableLongStateOf(editingTransaction?.dateEpochMs ?: System.currentTimeMillis())
    }
    var receiptFilePaths by remember(editingTransaction?.id, initialReceiptPaths) {
        val seed = initialReceiptPaths.ifEmpty { listOfNotNull(editingTransaction?.receiptPath) }.distinct().take(5)
        mutableStateOf(seed)
    }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var submitAttempted by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(initialType, editingTransaction?.id) {
        if (editingTransaction == null) {
            selectedType = initialType
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching { onSaveReceiptImage(uri) }
                    .onSuccess { savedPath ->
                        if (savedPath != null) {
                            receiptFilePaths = (receiptFilePaths + savedPath).distinct().take(5)
                        } else {
                            onError("Could not attach receipt image")
                        }
                    }
                    .onFailure {
                        onError("Could not attach receipt image: ${it.message ?: "Read failed"}")
                    }
            }
        }
    }

    val amountPaisa by remember {
        derivedStateOf { Money.keypadBufferToPaisa(keypadBuffer) }
    }

    val isValid: Boolean by remember {
        derivedStateOf {
            if (amountPaisa <= 0L) return@derivedStateOf false
            when (selectedType) {
                TransactionType.EXPENSE -> selectedFromAccountId != null && selectedCategoryId != null
                TransactionType.INCOME -> selectedToAccountId != null && selectedCategoryId != null
                TransactionType.TRANSFER -> selectedFromAccountId != null &&
                    selectedToAccountId != null &&
                    selectedFromAccountId != selectedToAccountId
                else -> false
            }
        }
    }

    val dateFormatter = remember { SimpleDateFormat("EEEE, MMM dd, yyyy", Locale.US) }

    fun showDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedDateEpochMs }
        context.showDatePickerSafely(
            year = cal.get(Calendar.YEAR),
            monthZeroIndexed = cal.get(Calendar.MONTH),
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
            onDateSet = { year, month, dayOfMonth ->
                val newCal = Calendar.getInstance().apply {
                    timeInMillis = selectedDateEpochMs
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                selectedDateEpochMs = newCal.timeInMillis
            },
            onFailure = { err -> onError(err.message ?: "Unable to open date picker") }
        )
    }

    val validationError: String? = remember(amountPaisa, selectedType, selectedFromAccountId, selectedToAccountId, selectedCategoryId) {
        when {
            amountPaisa <= 0L -> "Enter an amount greater than Rs. 0"
            selectedType == TransactionType.EXPENSE && selectedFromAccountId == null -> "Create or select a payment account first"
            selectedType == TransactionType.EXPENSE && selectedCategoryId == null -> "Select an expense category"
            selectedType == TransactionType.INCOME && selectedToAccountId == null -> "Create or select a deposit account first"
            selectedType == TransactionType.INCOME && selectedCategoryId == null -> "Select an income category"
            selectedType == TransactionType.TRANSFER && (selectedFromAccountId == null || selectedToAccountId == null) -> "Both source and destination accounts are required"
            selectedType == TransactionType.TRANSFER && selectedFromAccountId == selectedToAccountId -> "Source and destination accounts must be different"
            else -> null
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                GlassSnackbar(
                    message = data.visuals.message,
                    actionLabel = data.visuals.actionLabel,
                    onAction = { data.performAction() }
                )
            }
        },
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            GlassTopBar(
                title = if (isEditMode) "Edit Transaction" else "New Transaction",
                subtitle = if (isEditMode) "Update amount, account, or note" else "Log an offline ledger entry",
                onBack = onNavigateBack,
                actions = {
                    if (onSaveTemplate != null && selectedType != TransactionType.TRANSFER) {
                        IconButton(
                            onClick = { showSaveTemplateDialog = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = "Save as template", tint = colors.primary)
                        }
                    }
                }
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isWideScreen = maxWidth >= 600.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isWideScreen) 32.dp else Space.l, vertical = Space.m),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Segmented Control
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(glass.subtleFill)
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.pill))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER).forEach { type ->
                        val isSelected = selectedType == type
                        val label = when (type) {
                            TransactionType.EXPENSE -> "Expense"
                            TransactionType.INCOME -> "Income"
                            TransactionType.TRANSFER -> "Transfer"
                            else -> ""
                        }

                        val activeBg = when (type) {
                            TransactionType.EXPENSE -> colors.expense.copy(alpha = 0.16f)
                            TransactionType.INCOME -> colors.income.copy(alpha = 0.16f)
                            else -> colors.primaryContainer
                        }
                        val activeColor = when (type) {
                            TransactionType.EXPENSE -> colors.expense
                            TransactionType.INCOME -> colors.income
                            else -> colors.primary
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(if (isSelected) activeBg else Color.Transparent)
                                .then(if (isSelected) Modifier.border(1.dp, activeColor.copy(alpha = 0.5f), RoundedCornerShape(Radius.pill)) else Modifier)
                                .clickable {
                                    selectedType = type
                                    if (type == TransactionType.EXPENSE) {
                                        selectedCategoryId = expenseCategories.firstOrNull()?.id
                                    } else if (type == TransactionType.INCOME) {
                                        selectedCategoryId = incomeCategories.firstOrNull()?.id
                                    }
                                }
                                .padding(vertical = 10.dp)
                                .testTag("tab_${type.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) activeColor else colors.inkSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Saved Reusable Templates Strip (if any)
                if (!isEditMode && templates.isNotEmpty()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SAVED TEMPLATES (LONG-PRESS TO ARCHIVE)",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            templates.forEach { tpl ->
                                Surface(
                                    shape = RoundedCornerShape(Radius.pill),
                                    color = colors.primaryContainer,
                                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .heightIn(min = Sizes.minTouch)
                                        .combinedClickable(
                                            onClick = {
                                                val tplType = runCatching { TransactionType.valueOf(tpl.type) }.getOrDefault(TransactionType.EXPENSE)
                                                selectedType = tplType
                                                tpl.amountPaisa?.let { keypadBuffer = paisaToBufferString(it) }
                                                tpl.accountId?.let { accId ->
                                                    if (accounts.any { it.id == accId }) {
                                                        if (tplType == TransactionType.INCOME) selectedToAccountId = accId
                                                        else selectedFromAccountId = accId
                                                    }
                                                }
                                                tpl.categoryId?.let { catId -> selectedCategoryId = catId }
                                                val parsedTpl = TransactionTagCodec.parse(tpl.note)
                                                note = parsedTpl.cleanNote.ifBlank { tpl.label }
                                                selectedTags = parsedTpl.tags.toSet()
                                                onUseTemplate(tpl.id)
                                            },
                                            onLongClick = {
                                                onArchiveTemplate(tpl.id)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Removed template \"${tpl.label}\"")
                                                }
                                            }
                                        )
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = tpl.label + (tpl.amountPaisa?.let { " · Rs. ${it / 100}" } ?: ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                // Amount Display Card
                GlassCard(
                    variant = GlassVariant.Card,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = when (selectedType) {
                                TransactionType.EXPENSE -> "EXPENSE AMOUNT"
                                TransactionType.INCOME -> "INCOME AMOUNT"
                                TransactionType.TRANSFER -> "TRANSFER AMOUNT"
                                else -> "AMOUNT (PKR)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        val displayAmountText = if (keypadBuffer.isEmpty()) "0.00" else keypadBuffer
                        Text(
                            text = "Rs. $displayAmountText",
                            style = AmountStyle.hero,
                            color = when (selectedType) {
                                TransactionType.EXPENSE -> colors.expense
                                TransactionType.INCOME -> colors.income
                                TransactionType.TRANSFER -> colors.transfer
                                else -> colors.ink
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("live_amount_display")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Add Presets (clean English copy)
                if (!isEditMode && selectedType == TransactionType.EXPENSE) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickPresetChip(label = "Coffee / Tea · Rs 150") {
                            keypadBuffer = "150"
                            note = "Tea & Snacks"
                            expenseCategories.firstOrNull { it.name.contains("Food", ignoreCase = true) }?.id?.let {
                                selectedCategoryId = it
                            }
                        }
                        QuickPresetChip(label = "Fuel · Rs 1,000") {
                            keypadBuffer = "1000"
                            note = "Fuel / Commute"
                            expenseCategories.firstOrNull { it.name.contains("Fuel", ignoreCase = true) || it.name.contains("Transport", ignoreCase = true) }?.id?.let {
                                selectedCategoryId = it
                            }
                        }
                        QuickPresetChip(label = "Groceries · Rs 2,500") {
                            keypadBuffer = "2500"
                            note = "Daily Groceries"
                            expenseCategories.firstOrNull { it.name.contains("Groceries", ignoreCase = true) }?.id?.let {
                                selectedCategoryId = it
                            }
                        }
                        QuickPresetChip(label = "Charity · Rs 200") {
                            keypadBuffer = "200"
                            note = "Charity / Sadqah"
                            expenseCategories.firstOrNull { it.name.contains("Other", ignoreCase = true) || it.name.contains("Charity", ignoreCase = true) }?.id?.let {
                                selectedCategoryId = it
                            }
                        }
                    }
                } else if (!isEditMode && selectedType == TransactionType.INCOME) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickPresetChip(label = "Salary · Rs 100K") {
                            keypadBuffer = "100000"
                            note = "Monthly Salary"
                            incomeCategories.firstOrNull { it.name.contains("Salary", ignoreCase = true) }?.id?.let {
                                selectedCategoryId = it
                            }
                        }
                        QuickPresetChip(label = "Freelance · Rs 25K") {
                            keypadBuffer = "25000"
                            note = "Freelance Project"
                            incomeCategories.firstOrNull { it.name.contains("Freelance", ignoreCase = true) }?.id?.let {
                                selectedCategoryId = it
                            }
                        }
                        QuickPresetChip(label = "Gift · Rs 5,000") {
                            keypadBuffer = "5000"
                            note = "Gift Received"
                            incomeCategories.firstOrNull { it.name.contains("Gift", ignoreCase = true) }?.id?.let {
                                selectedCategoryId = it
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick Amount Bumpers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(100, 500, 1000, 5000).forEach { bump ->
                        Box(
                            modifier = Modifier
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(colors.surfaceRaised)
                                .border(1.dp, colors.outline, RoundedCornerShape(Radius.pill))
                                .clickable {
                                    val current = keypadBuffer.toLongOrNull() ?: 0L
                                    keypadBuffer = (current + bump).toString()
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+$bump",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = colors.ink
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(colors.surfaceRaised)
                            .border(1.dp, colors.outline, RoundedCornerShape(Radius.pill))
                            .clickable { keypadBuffer = "" }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = colors.inkSecondary
                        )
                    }
                    if (!isEditMode && onSaveTemplate != null && selectedType != TransactionType.TRANSFER) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(colors.primaryContainer)
                                .border(1.dp, colors.primary.copy(alpha = 0.4f), RoundedCornerShape(Radius.pill))
                                .clickable { showSaveTemplateDialog = true }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+ Save Template",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (selectedType) {
                    TransactionType.EXPENSE -> {
                        AccountChipGroup(
                            title = "Pay From Account",
                            accounts = accounts,
                            selectedAccountId = selectedFromAccountId,
                            onAccountSelected = { selectedFromAccountId = it }
                        )
                    }
                    TransactionType.INCOME -> {
                        AccountChipGroup(
                            title = "Deposit To Account",
                            accounts = accounts,
                            selectedAccountId = selectedToAccountId,
                            onAccountSelected = { selectedToAccountId = it }
                        )
                    }
                    TransactionType.TRANSFER -> {
                        AccountChipGroup(
                            title = "From Account",
                            accounts = accounts,
                            selectedAccountId = selectedFromAccountId,
                            onAccountSelected = { selectedFromAccountId = it }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        AccountChipGroup(
                            title = "To Account (Must be different)",
                            accounts = accounts,
                            selectedAccountId = selectedToAccountId,
                            onAccountSelected = { selectedToAccountId = it }
                        )
                    }
                    else -> {}
                }

                if (selectedType != TransactionType.TRANSFER) {
                    Spacer(modifier = Modifier.height(16.dp))
                    val categories = if (selectedType == TransactionType.EXPENSE) expenseCategories else incomeCategories
                    val suggestions = remember(note, selectedType, categories, priorTransactions) {
                        CategorySuggestionEngine.suggest(
                            noteOrMerchant = note,
                            type = selectedType,
                            categories = categories,
                            priorTransactions = priorTransactions,
                            maxSuggestions = 3
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (suggestions.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Suggested (local rules)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(bottom = 10.dp)
                            ) {
                                suggestions.forEach { suggestion ->
                                    GlassFilterChip(
                                        label = "${suggestion.category.name} · ${if (suggestion.isFromHistory) "History" else "Rule"}",
                                        selected = selectedCategoryId == suggestion.category.id,
                                        onClick = { selectedCategoryId = suggestion.category.id },
                                        modifier = Modifier.testTag("suggested_category_chip_${suggestion.category.id}")
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Category",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                val isSelected = selectedCategoryId == cat.id
                                val catColor = runCatching {
                                    Color(android.graphics.Color.parseColor(cat.colorHex))
                                }.getOrDefault(colors.ink)

                                Row(
                                    modifier = Modifier
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(Radius.pill))
                                        .background(if (isSelected) colors.primaryContainer else colors.surface)
                                        .border(
                                            1.dp,
                                            if (isSelected) colors.primary else colors.outline,
                                            RoundedCornerShape(Radius.pill)
                                        )
                                        .clickable { selectedCategoryId = cat.id }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("category_chip_${cat.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = CategoryIconHelper.getIcon(cat.iconKey),
                                        contentDescription = cat.name,
                                        tint = if (isSelected) colors.primary else catColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) colors.onPrimaryContainer else colors.ink
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Date Picker Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(12.dp))
                        .background(glass.subtleFill)
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(12.dp))
                        .clickable { showDatePicker() }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("date_picker_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Calendar icon",
                            tint = colors.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = dateFormatter.format(Date(selectedDateEpochMs)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.ink
                        )
                    }

                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Optional Multi-Receipt Photo Attachments (up to 5)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Space.xs)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(12.dp))
                            .background(glass.subtleFill)
                            .border(1.dp, glass.borderEdge, RoundedCornerShape(12.dp))
                            .clickable(enabled = receiptFilePaths.size < 5) {
                                runCatching {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }.onFailure { err ->
                                    onError(err.message ?: "Photo picker is unavailable on this device")
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("attach_receipt_button"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = "Attach receipt",
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (receiptFilePaths.isEmpty()) {
                                    "Attach Receipt Photos (Local)"
                                } else {
                                    "${receiptFilePaths.size}/5 Receipt${if (receiptFilePaths.size > 1) "s" else ""} Attached"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.ink
                            )
                        }

                        Text(
                            text = if (receiptFilePaths.size < 5) "+ Photo" else "Max 5",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (receiptFilePaths.size < 5) colors.primary else colors.inkSecondary
                        )
                    }

                    if (receiptFilePaths.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            receiptFilePaths.forEachIndexed { idx, path ->
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(Radius.pill))
                                        .background(colors.primaryContainer)
                                        .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(Radius.pill))
                                        .padding(start = 12.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                        contentDescription = null,
                                        tint = colors.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Receipt ${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onPrimaryContainer,
                                        fontWeight = FontWeight.Medium
                                    )
                                    IconButton(
                                        onClick = { receiptFilePaths = receiptFilePaths.filterNot { it == path } },
                                        modifier = Modifier
                                            .size(Sizes.minTouch)
                                            .testTag("remove_receipt_$idx")
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove receipt ${idx + 1}",
                                            tint = colors.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_note_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Tags section
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Tags (optional)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    val tagOptions = remember(selectedTags) {
                        (TransactionTagCodec.PRESET_TAGS + selectedTags).distinct()
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tagOptions.forEach { tag ->
                            val isSelected = tag in selectedTags
                            HisaabFilterChip(
                                label = "#$tag",
                                selected = isSelected,
                                onClick = {
                                    selectedTags = if (isSelected) selectedTags - tag else selectedTags + tag
                                },
                                modifier = Modifier.testTag("tx_tag_chip_$tag")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customTagInput,
                            onValueChange = { if (it.length <= 25) customTagInput = it },
                            label = { Text("Add custom tag") },
                            placeholder = { Text("e.g. groceries") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val normalized = TransactionTagCodec.normalizeTag(customTagInput)
                                    if (normalized.isNotEmpty()) {
                                        haptics?.tick()
                                        selectedTags = selectedTags + normalized
                                        customTagInput = ""
                                    }
                                    focusManager.clearFocus()
                                }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = hisaabOutlinedTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_tag_input")
                        )
                        OutlinedButton(
                            onClick = {
                                val normalized = TransactionTagCodec.normalizeTag(customTagInput)
                                if (normalized.isNotEmpty()) {
                                    haptics?.tick()
                                    selectedTags = selectedTags + normalized
                                    customTagInput = ""
                                }
                            },
                            enabled = TransactionTagCodec.normalizeTag(customTagInput).isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier
                                .heightIn(min = Sizes.minTouch)
                                .testTag("add_custom_tag_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add", color = colors.ink)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                NumericKeypad(
                    onDigit = { digit ->
                        if (keypadBuffer == "0") {
                            keypadBuffer = digit.toString()
                        } else if (keypadBuffer.contains('.')) {
                            val decimals = keypadBuffer.substringAfter('.')
                            if (decimals.length < 2) keypadBuffer += digit
                        } else if (keypadBuffer.length < 9) {
                            keypadBuffer += digit
                        }
                    },
                    onDot = {
                        if (!keypadBuffer.contains('.')) {
                            keypadBuffer = if (keypadBuffer.isEmpty()) "0." else "$keypadBuffer."
                        }
                    },
                    onBackspace = {
                        if (keypadBuffer.isNotEmpty()) {
                            keypadBuffer = keypadBuffer.dropLast(1)
                        }
                    },
                    onQuickAdd = { incrementPkr ->
                        keypadBuffer = Money.addRupeesToKeypadBuffer(keypadBuffer, incrementPkr.toLong())
                    }
                )

                if (submitAttempted && validationError != null) {
                    InlineErrorText(
                        error = validationError,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = Space.s)
                    )
                } else if (selectedType == TransactionType.TRANSFER &&
                    selectedFromAccountId != null &&
                    selectedFromAccountId == selectedToAccountId
                ) {
                    InlineErrorText(
                        error = "Choose a different destination account for transfers",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = Space.s)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        submitAttempted = true
                        if (!isValid || isSaving) {
                            if (!isValid) haptics?.reject()
                            return@Button
                        }
                        isSaving = true
                        val finalAmount = amountPaisa
                        val encodedNote = TransactionTagCodec.encode(note, selectedTags)
                        val onSuccessCallback: () -> Unit = {
                            haptics?.confirm()
                            isSaving = false
                            onTransactionSaved()
                        }
                        val onFailureCallback: () -> Unit = {
                            haptics?.reject()
                            isSaving = false
                        }

                        val primaryReceipt = receiptFilePaths.firstOrNull()
                        if (editingTransaction != null && (onUpdateTransactionWithReceipts != null || onUpdateTransaction != null)) {
                            val updateWithReceipts = onUpdateTransactionWithReceipts
                            if (updateWithReceipts != null) {
                                updateWithReceipts(
                                    editingTransaction.id,
                                    selectedType,
                                    finalAmount,
                                    selectedFromAccountId,
                                    selectedToAccountId,
                                    selectedCategoryId,
                                    encodedNote,
                                    selectedDateEpochMs,
                                    receiptFilePaths,
                                    onSuccessCallback,
                                    onFailureCallback
                                )
                            } else {
                                onUpdateTransaction?.invoke(
                                    editingTransaction.id,
                                    selectedType,
                                    finalAmount,
                                    selectedFromAccountId,
                                    selectedToAccountId,
                                    selectedCategoryId,
                                    encodedNote,
                                    selectedDateEpochMs,
                                    primaryReceipt,
                                    onSuccessCallback,
                                    onFailureCallback
                                )
                            }
                        } else {
                            when (selectedType) {
                                TransactionType.EXPENSE -> {
                                    val fromAccId = selectedFromAccountId
                                    val catId = selectedCategoryId
                                    if (fromAccId == null || catId == null) {
                                        isSaving = false
                                        onError?.invoke("Select an account and category first")
                                        return@Button
                                    }
                                    if (onSaveExpenseWithReceipts != null) {
                                        onSaveExpenseWithReceipts(
                                            finalAmount,
                                            fromAccId,
                                            catId,
                                            encodedNote,
                                            selectedDateEpochMs,
                                            receiptFilePaths,
                                            onSuccessCallback,
                                            onFailureCallback
                                        )
                                    } else {
                                        onSaveExpense(
                                            finalAmount,
                                            fromAccId,
                                            catId,
                                            encodedNote,
                                            selectedDateEpochMs,
                                            primaryReceipt,
                                            onSuccessCallback,
                                            onFailureCallback
                                        )
                                    }
                                }
                                TransactionType.INCOME -> {
                                    val toAccId = selectedToAccountId
                                    val catId = selectedCategoryId
                                    if (toAccId == null || catId == null) {
                                        isSaving = false
                                        onError?.invoke("Select an account and category first")
                                        return@Button
                                    }
                                    if (onSaveIncomeWithReceipts != null) {
                                        onSaveIncomeWithReceipts(
                                            finalAmount,
                                            toAccId,
                                            catId,
                                            encodedNote,
                                            selectedDateEpochMs,
                                            receiptFilePaths,
                                            onSuccessCallback,
                                            onFailureCallback
                                        )
                                    } else {
                                        onSaveIncome(
                                            finalAmount,
                                            toAccId,
                                            catId,
                                            encodedNote,
                                            selectedDateEpochMs,
                                            primaryReceipt,
                                            onSuccessCallback,
                                            onFailureCallback
                                        )
                                    }
                                }
                                TransactionType.TRANSFER -> {
                                    val fromAccId = selectedFromAccountId
                                    val toAccId = selectedToAccountId
                                    if (fromAccId == null || toAccId == null) {
                                        isSaving = false
                                        onError?.invoke("Select both source and destination accounts")
                                        return@Button
                                    }
                                    onSaveTransfer(
                                        finalAmount,
                                        fromAccId,
                                        toAccId,
                                        encodedNote,
                                        selectedDateEpochMs,
                                        onSuccessCallback,
                                        onFailureCallback
                                    )
                                }
                                else -> {
                                    isSaving = false
                                }
                            }
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isValid) colors.primary else colors.surfaceRaised,
                        contentColor = if (isValid) colors.onPrimary else colors.inkSecondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_transaction_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Saving...",
                            style = MaterialTheme.typography.titleMedium
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEditMode) "Save Changes" else "Save Transaction",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }

    if (showSaveTemplateDialog && onSaveTemplate != null) {
        var tplLabel by remember { mutableStateOf(note.ifBlank { "Daily Preset" }.take(24)) }
        var tplAttempted by remember { mutableStateOf(false) }
        GlassDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            title = "Save Reusable Template",
            actions = {
                TextButton(
                    onClick = { showSaveTemplateDialog = false },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
                GlassButton(
                    onClick = {
                        tplAttempted = true
                        if (tplLabel.isBlank()) return@GlassButton
                        val accId = if (selectedType == TransactionType.INCOME) selectedToAccountId else selectedFromAccountId
                        onSaveTemplate(
                            tplLabel.trim(),
                            selectedType,
                            amountPaisa.takeIf { it > 0L },
                            accId,
                            selectedCategoryId,
                            TransactionTagCodec.encode(note, selectedTags)
                        )
                        showSaveTemplateDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar("Saved template \"${tplLabel.trim()}\"")
                        }
                    },
                    variant = GlassButtonVariant.Primary
                ) {
                    Text("Save Template")
                }
            }
        ) {
            OutlinedTextField(
                value = tplLabel,
                onValueChange = { if (it.length <= 24) tplLabel = it },
                label = { Text("Template label (max 24 chars)") },
                singleLine = true,
                isError = tplAttempted && tplLabel.isBlank(),
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            if (tplAttempted && tplLabel.isBlank()) {
                InlineErrorText("Enter a short template label")
            }
        }
    }
}

@Composable
private fun AccountChipGroup(
    title: String,
    accounts: List<AccountEntity>,
    selectedAccountId: Long?,
    onAccountSelected: (Long) -> Unit
) {
    val colors = HisaabTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            accounts.forEach { account ->
                val isSelected = selectedAccountId == account.id
                val accountColor = runCatching {
                    Color(android.graphics.Color.parseColor(account.colorHex))
                }.getOrDefault(colors.ink)

                Row(
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(if (isSelected) colors.primaryContainer else colors.surface)
                        .border(
                            1.dp,
                            if (isSelected) colors.primary else colors.outline,
                            RoundedCornerShape(Radius.pill)
                        )
                        .clickable { onAccountSelected(account.id) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("account_chip_${account.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accountColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) colors.onPrimaryContainer else colors.ink
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickPresetChip(
    label: String,
    onClick: () -> Unit
) {
    val colors = HisaabTheme.colors
    Box(
        modifier = Modifier
            .heightIn(min = Sizes.minTouch)
            .clip(RoundedCornerShape(Radius.pill))
            .background(colors.accentContainer)
            .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(Radius.pill))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink
        )
    }
}
