package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.finance.TransactionTagCodec
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.model.TxnTemplateEntity
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.GlassTopBar
import com.example.ui.components.InlineErrorText
import com.example.ui.components.LocalHaptics
import com.example.ui.components.NumericKeypad
import com.example.ui.screens.addtransaction.AccountAndCategorySection
import com.example.ui.screens.addtransaction.AmountHeroAndQuickActions
import com.example.ui.screens.addtransaction.DateReceiptNoteTagsSection
import com.example.ui.screens.addtransaction.SaveTemplateDialog
import com.example.ui.screens.addtransaction.SavedTemplatesStrip
import com.example.ui.screens.addtransaction.TransactionTypeSegmentedBar
import com.example.ui.screens.addtransaction.rememberAddTransactionState
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Space
import com.example.ui.util.showDatePickerSafely
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
    keypadIncrements: List<Long> = listOf(100L, 500L, 1000L, 5000L),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = HisaabTheme.colors
    val workflowPrefs = com.example.ui.theme.LocalEntryWorkflowPrefs.current
    val screenConfig = com.example.ui.theme.LocalScreenCustomization.current
    val resolvedInitialType = remember(initialType, editingTransaction?.id, workflowPrefs.defaultEntryMode) {
        if (editingTransaction != null || initialType != TransactionType.EXPENSE) {
            initialType
        } else {
            when (workflowPrefs.defaultEntryMode) {
                com.example.core.preferences.DefaultEntryMode.EXPENSE -> TransactionType.EXPENSE
                com.example.core.preferences.DefaultEntryMode.INCOME -> TransactionType.INCOME
                com.example.core.preferences.DefaultEntryMode.TRANSFER -> TransactionType.TRANSFER
                com.example.core.preferences.DefaultEntryMode.REMEMBER_LAST -> {
                    val saved = context.getSharedPreferences("hisaab_prefs", android.content.Context.MODE_PRIVATE)
                        .getString("studio_last_entry_mode", null)
                    when (saved) {
                        TransactionType.INCOME.name -> TransactionType.INCOME
                        TransactionType.TRANSFER.name -> TransactionType.TRANSFER
                        else -> TransactionType.EXPENSE
                    }
                }
            }
        }
    }

    val state = rememberAddTransactionState(
        accounts = accounts,
        expenseCategories = expenseCategories,
        incomeCategories = incomeCategories,
        initialType = resolvedInitialType,
        editingTransaction = editingTransaction,
        initialAmountPaisa = initialAmountPaisa,
        initialNote = initialNote,
        initialAccountId = initialAccountId,
        initialCategoryId = initialCategoryId,
        initialReceiptPaths = initialReceiptPaths,
        requireCategory = workflowPrefs.requireCategory
    )

    LaunchedEffect(resolvedInitialType, editingTransaction?.id) {
        if (editingTransaction == null) {
            state.selectedType = resolvedInitialType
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
                            state.addReceiptPath(savedPath)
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

    val dateFormatter = remember { SimpleDateFormat("EEEE, MMM dd, yyyy", Locale.US) }

    fun showDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = state.selectedDateEpochMs }
        context.showDatePickerSafely(
            year = cal.get(Calendar.YEAR),
            monthZeroIndexed = cal.get(Calendar.MONTH),
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
            onDateSet = { year, month, dayOfMonth ->
                val newCal = Calendar.getInstance().apply {
                    timeInMillis = state.selectedDateEpochMs
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                state.selectedDateEpochMs = newCal.timeInMillis
            },
            onFailure = { err -> onError(err.message ?: "Unable to open date picker") }
        )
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
                title = if (state.isEditMode) "Edit Transaction" else "New Transaction",
                subtitle = if (state.isEditMode) "Update amount, account, or note" else "Log an offline ledger entry",
                onBack = onNavigateBack,
                actions = {
                    if (onSaveTemplate != null && state.selectedType != TransactionType.TRANSFER) {
                        IconButton(
                            onClick = { state.showSaveTemplateDialog = true },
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
                TransactionTypeSegmentedBar(
                    selectedType = state.selectedType,
                    onSelectType = { type ->
                        state.selectType(type, expenseCategories, incomeCategories, requireCategory = workflowPrefs.requireCategory)
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (screenConfig.addShowTemplatesStrip && !state.isEditMode && templates.isNotEmpty()) {
                    SavedTemplatesStrip(
                        templates = templates,
                        onApplyTemplate = { tpl ->
                            state.applyTemplate(tpl, accounts)
                            onUseTemplate(tpl.id)
                        },
                        onArchiveTemplate = { tpl ->
                            onArchiveTemplate(tpl.id)
                            scope.launch {
                                snackbarHostState.showSnackbar("Removed template \"${tpl.label}\"")
                            }
                        }
                    )
                }

                AmountHeroAndQuickActions(
                    state = state,
                    expenseCategories = expenseCategories,
                    incomeCategories = incomeCategories,
                    showSaveTemplateAction = !state.isEditMode && onSaveTemplate != null && state.selectedType != TransactionType.TRANSFER,
                    onOpenSaveTemplate = { state.showSaveTemplateDialog = true }
                )

                Spacer(modifier = Modifier.height(14.dp))

                AccountAndCategorySection(
                    state = state,
                    accounts = accounts,
                    expenseCategories = expenseCategories,
                    incomeCategories = incomeCategories,
                    priorTransactions = priorTransactions
                )

                Spacer(modifier = Modifier.height(16.dp))

                DateReceiptNoteTagsSection(
                    state = state,
                    dateFormatter = dateFormatter,
                    onPickDate = ::showDatePicker,
                    onPickReceiptPhoto = {
                        runCatching {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }.onFailure { err ->
                            onError(err.message ?: "Photo picker is unavailable on this device")
                        }
                    },
                    autoFocusNote = workflowPrefs.autoFocusNote && !state.isEditMode,
                    showReceiptsSection = screenConfig.addShowReceiptsSection,
                    showTagsSection = screenConfig.addShowTagsSection
                )

                Spacer(modifier = Modifier.height(18.dp))

                NumericKeypad(
                    onDigit = state::appendDigit,
                    onDot = state::appendDot,
                    onBackspace = state::backspace,
                    onQuickAdd = { incrementPkr -> state.addRupees(incrementPkr) },
                    increments = screenConfig.customKeypadChips.ifEmpty { keypadIncrements }
                )

                val inlineMsg = when {
                    state.submitAttempted && state.validationError != null -> state.validationError
                    state.selectedType == TransactionType.TRANSFER &&
                        state.selectedFromAccountId != null &&
                        state.selectedFromAccountId == state.selectedToAccountId -> "Choose a different destination account for transfers"
                    else -> null
                }
                if (inlineMsg != null) {
                    InlineErrorText(
                        error = inlineMsg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = Space.s)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        state.submitAttempted = true
                        if (!state.isValid || state.isSaving) {
                            if (!state.isValid) haptics?.reject()
                            return@Button
                        }
                        state.isSaving = true
                        val finalAmount = state.amountPaisa
                        val encodedNote = TransactionTagCodec.encode(state.note, state.selectedTags)
                        val onSuccessCallback: () -> Unit = {
                            if (!state.isEditMode) {
                                context.getSharedPreferences("hisaab_prefs", android.content.Context.MODE_PRIVATE)
                                    .edit()
                                    .putString("studio_last_entry_mode", state.selectedType.name)
                                    .apply()
                            }
                            haptics?.confirm()
                            state.isSaving = false
                            if (!state.isEditMode && screenConfig.addStayAfterSave) {
                                state.keypadBuffer = ""
                                state.note = ""
                                state.selectedTags = emptySet()
                                state.receiptFilePaths = emptyList()
                                state.submitAttempted = false
                                scope.launch {
                                    snackbarHostState.showSnackbar("Saved — ready for next entry")
                                }
                            } else {
                                onTransactionSaved()
                            }
                        }
                        val onFailureCallback: () -> Unit = {
                            haptics?.reject()
                            state.isSaving = false
                        }
                        val primaryReceipt = state.receiptFilePaths.firstOrNull()

                        if (editingTransaction != null && (onUpdateTransactionWithReceipts != null || onUpdateTransaction != null)) {
                            val updateWithReceipts = onUpdateTransactionWithReceipts
                            if (updateWithReceipts != null) {
                                updateWithReceipts(
                                    editingTransaction.id,
                                    state.selectedType,
                                    finalAmount,
                                    state.selectedFromAccountId,
                                    state.selectedToAccountId,
                                    state.selectedCategoryId,
                                    encodedNote,
                                    state.selectedDateEpochMs,
                                    state.receiptFilePaths,
                                    onSuccessCallback,
                                    onFailureCallback
                                )
                            } else {
                                onUpdateTransaction?.invoke(
                                    editingTransaction.id,
                                    state.selectedType,
                                    finalAmount,
                                    state.selectedFromAccountId,
                                    state.selectedToAccountId,
                                    state.selectedCategoryId,
                                    encodedNote,
                                    state.selectedDateEpochMs,
                                    primaryReceipt,
                                    onSuccessCallback,
                                    onFailureCallback
                                )
                            }
                        } else {
                            when (state.selectedType) {
                                TransactionType.EXPENSE -> {
                                    val fromAccId = state.selectedFromAccountId
                                    val catId = state.selectedCategoryId
                                    if (fromAccId == null || catId == null) {
                                        state.isSaving = false
                                        onError("Select an account and category first")
                                        return@Button
                                    }
                                    if (onSaveExpenseWithReceipts != null) {
                                        onSaveExpenseWithReceipts(
                                            finalAmount,
                                            fromAccId,
                                            catId,
                                            encodedNote,
                                            state.selectedDateEpochMs,
                                            state.receiptFilePaths,
                                            onSuccessCallback,
                                            onFailureCallback
                                        )
                                    } else {
                                        onSaveExpense(
                                            finalAmount,
                                            fromAccId,
                                            catId,
                                            encodedNote,
                                            state.selectedDateEpochMs,
                                            primaryReceipt,
                                            onSuccessCallback,
                                            onFailureCallback
                                        )
                                    }
                                }
                                TransactionType.INCOME -> {
                                    val toAccId = state.selectedToAccountId
                                    val catId = state.selectedCategoryId
                                    if (toAccId == null || catId == null) {
                                        state.isSaving = false
                                        onError("Select an account and category first")
                                        return@Button
                                    }
                                    if (onSaveIncomeWithReceipts != null) {
                                        onSaveIncomeWithReceipts(
                                            finalAmount,
                                            toAccId,
                                            catId,
                                            encodedNote,
                                            state.selectedDateEpochMs,
                                            state.receiptFilePaths,
                                            onSuccessCallback,
                                            onFailureCallback
                                        )
                                    } else {
                                        onSaveIncome(
                                            finalAmount,
                                            toAccId,
                                            catId,
                                            encodedNote,
                                            state.selectedDateEpochMs,
                                            primaryReceipt,
                                            onSuccessCallback,
                                            onFailureCallback
                                        )
                                    }
                                }
                                TransactionType.TRANSFER -> {
                                    val fromAccId = state.selectedFromAccountId
                                    val toAccId = state.selectedToAccountId
                                    if (fromAccId == null || toAccId == null) {
                                        state.isSaving = false
                                        onError("Select both source and destination accounts")
                                        return@Button
                                    }
                                    onSaveTransfer(
                                        finalAmount,
                                        fromAccId,
                                        toAccId,
                                        encodedNote,
                                        state.selectedDateEpochMs,
                                        onSuccessCallback,
                                        onFailureCallback
                                    )
                                }
                                else -> state.isSaving = false
                            }
                        }
                    },
                    enabled = !state.isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isValid) colors.primary else colors.surfaceRaised,
                        contentColor = if (state.isValid) colors.onPrimary else colors.inkSecondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_transaction_button")
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Saving...", style = MaterialTheme.typography.titleMedium)
                    } else {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.isEditMode) "Save Changes" else "Save Transaction",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }

    if (state.showSaveTemplateDialog && onSaveTemplate != null) {
        SaveTemplateDialog(
            initialLabel = state.note.ifBlank { "Daily Preset" }.take(24),
            onDismiss = { state.showSaveTemplateDialog = false },
            onSave = { trimmedLabel ->
                val accId = if (state.selectedType == TransactionType.INCOME) {
                    state.selectedToAccountId
                } else {
                    state.selectedFromAccountId
                }
                onSaveTemplate(
                    trimmedLabel,
                    state.selectedType,
                    state.amountPaisa.takeIf { it > 0L },
                    accId,
                    state.selectedCategoryId,
                    TransactionTagCodec.encode(state.note, state.selectedTags)
                )
                state.showSaveTemplateDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("Saved template \"$trimmedLabel\"")
                }
            }
        )
    }
}
