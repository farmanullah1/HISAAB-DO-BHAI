package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.R
import com.example.core.export.StatementFormat
import com.example.core.finance.TransactionTagCodec
import com.example.core.sms.CustomBankRule
import com.example.data.database.ImportHistoryRecord
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.LedgerBookEntity
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.components.EmptyState
import com.example.ui.components.FilterPillOption
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassFilterRow
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.ImportBankMessageDialog
import com.example.ui.components.StatementExportDialog
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.navigation.ListDetailPane
import com.example.ui.screens.ledger.ActiveFilterChipsRow
import com.example.ui.screens.ledger.BatchAddTagDialog
import com.example.ui.screens.ledger.BatchCategoryDialog
import com.example.ui.screens.ledger.BatchDeleteConfirmDialog
import com.example.ui.screens.ledger.BatchMoveBookDialog
import com.example.ui.screens.ledger.BatchSelectionActionBar
import com.example.ui.screens.ledger.DateWindowFilter
import com.example.ui.screens.ledger.LedgerComputedState
import com.example.ui.screens.ledger.LedgerFilterSheet
import com.example.ui.screens.ledger.LedgerRow
import com.example.ui.screens.ledger.LedgerTopBar
import com.example.ui.screens.ledger.computeCustomBoundsMs
import com.example.ui.screens.ledger.computeDateWindowCutoffMs
import com.example.ui.screens.ledger.filterAndGroupTransactions
import com.example.ui.screens.ledger.rememberLedgerFilterState
import com.example.ui.theme.HisaabIcons
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LedgerScreen(
    transactions: List<TransactionItem>,
    privacyMode: Boolean,
    onNavigateBack: () -> Unit,
    onNavigateToAdd: () -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onUndoDelete: () -> Unit,
    onEditTransaction: ((Long) -> Unit)? = null,
    onSaveAsTemplate: ((label: String, item: TransactionItem) -> Unit)? = null,
    onDuplicateTransaction: ((TransactionItem) -> Unit)? = null,
    onMakeRecurring: ((TransactionItem, RecurringFrequency) -> Unit)? = null,
    onGenerateStatement: (suspend (periodLabel: String, filtered: List<TransactionItem>, format: StatementFormat, scopedAccountId: Long?) -> File)? = null,
    accounts: List<AccountEntity> = emptyList(),
    checkDuplicateFingerprint: (suspend (String) -> Boolean)? = null,
    onImportBankTransaction: ((TransactionType, Long, Long, String, Long, String) -> Unit)? = null,
    onBatchAddTag: ((Set<Long>, String) -> Unit)? = null,
    onBatchDeleteTransactions: ((Set<Long>) -> Unit)? = null,
    onUndoBatchDelete: (() -> Unit)? = null,
    initialCategoryFilter: String? = null,
    initialSearchQuery: String = "",
    onError: (String) -> Unit = {},
    expenseCategories: List<CategoryEntity> = emptyList(),
    incomeCategories: List<CategoryEntity> = emptyList(),
    importHistory: List<ImportHistoryRecord> = emptyList(),
    customBankRules: List<CustomBankRule> = emptyList(),
    getDuplicateImportDetail: (suspend (String) -> ImportHistoryRecord?)? = null,
    onSaveCustomBankRule: ((CustomBankRule) -> Unit)? = null,
    onDeleteCustomBankRule: ((String) -> Unit)? = null,
    onImportBankTransactionEnhanced: ((TransactionType, Long, Long, Long?, String, Long, String, Boolean) -> Unit)? = null,
    observeReceiptsForTransaction: ((Long) -> Flow<List<ReceiptAttachmentEntity>>)? = null,
    onSaveReceiptImage: (suspend (android.net.Uri) -> String?)? = null,
    onAddReceiptPath: ((Long, String) -> Unit)? = null,
    onRemoveReceipt: ((Long, Long) -> Unit)? = null,
    ledgerBooks: List<LedgerBookEntity> = emptyList(),
    activeLedgerId: Long = 1L,
    onBatchMoveToLedger: ((Set<Long>, Long, String) -> Unit)? = null,
    onUndoBatchMoveToLedger: (() -> Unit)? = null,
    onBatchUpdateCategory: ((Set<Long>, Long, String) -> Unit)? = null,
    onUndoBatchCategoryUpdate: (() -> Unit)? = null,
    receiptTxIds: Set<Long> = emptySet(),
    onOpenReceiptVault: (() -> Unit)? = null,
    initialOnlyUncategorized: Boolean = false,
    rememberLedgerFilters: Boolean = false,
    onToggleRememberFilters: ((Boolean) -> Unit)? = null,
    initialDateWindowName: String? = null,
    onDateWindowChanged: ((String) -> Unit)? = null,
    initialAccountId: Long? = null,
    onAccountFilterChanged: ((Long?) -> Unit)? = null,
    autoCategoryRules: List<com.example.data.model.AutoCategoryRuleEntity> = emptyList(),
    onSaveAutoCategoryRule: ((String, String, Long, String, Int) -> Unit)? = null,
    onToggleAutoCategoryRule: ((com.example.data.model.AutoCategoryRuleEntity, Boolean) -> Unit)? = null,
    onAdjustAutoCategoryRulePriority: ((com.example.data.model.AutoCategoryRuleEntity, Int) -> Unit)? = null,
    onDeleteAutoCategoryRule: ((com.example.data.model.AutoCategoryRuleEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val screenConfig = com.example.ui.theme.LocalScreenCustomization.current
    val locale = Locale.getDefault()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val supportsBatchActions = onBatchAddTag != null || onBatchDeleteTransactions != null ||
        (onBatchMoveToLedger != null && ledgerBooks.size >= 2) ||
        (onBatchUpdateCategory != null && (expenseCategories.isNotEmpty() || incomeCategories.isNotEmpty()))

    val resolvedInitialDateWindow = remember(initialDateWindowName, rememberLedgerFilters) {
        if (!rememberLedgerFilters) {
            DateWindowFilter.ALL
        } else {
            DateWindowFilter.entries.firstOrNull { it.name == initialDateWindowName } ?: DateWindowFilter.ALL
        }
    }
    val resolvedInitialAccountId = remember(initialAccountId, rememberLedgerFilters, accounts) {
        if (!rememberLedgerFilters) {
            null
        } else {
            initialAccountId?.takeIf { id -> accounts.isEmpty() || accounts.any { it.id == id } }
        }
    }

    val resolvedInitialTypeFilter = remember(
        screenConfig.ledgerDefaultFilter,
        initialOnlyUncategorized,
        initialCategoryFilter,
        initialSearchQuery
    ) {
        if (initialOnlyUncategorized || !initialCategoryFilter.isNullOrBlank() || initialSearchQuery.isNotBlank()) {
            null
        } else {
            when (screenConfig.ledgerDefaultFilter) {
                "EXPENSE" -> TransactionType.EXPENSE
                "INCOME" -> TransactionType.INCOME
                "TRANSFER" -> TransactionType.TRANSFER
                else -> null
            }
        }
    }

    val state = rememberLedgerFilterState(
        initialCategoryFilter = initialCategoryFilter,
        initialSearchQuery = initialSearchQuery,
        initialOnlyUncategorized = initialOnlyUncategorized,
        initialDateWindow = resolvedInitialDateWindow,
        initialAccountId = resolvedInitialAccountId,
        initialTypeFilter = resolvedInitialTypeFilter
    )
    LaunchedEffect(state.selectedDateWindow, rememberLedgerFilters) {
        if (rememberLedgerFilters && state.selectedDateWindow != DateWindowFilter.CUSTOM) {
            onDateWindowChanged?.invoke(state.selectedDateWindow.name)
        }
    }
    LaunchedEffect(state.selectedAccountId, rememberLedgerFilters) {
        if (rememberLedgerFilters) {
            onAccountFilterChanged?.invoke(state.selectedAccountId)
        }
    }
    var pendingAttachTxId by remember { mutableStateOf<Long?>(null) }
    var showSmartRulesDialog by remember { mutableStateOf(false) }
    val quickReceiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val txId = pendingAttachTxId
        pendingAttachTxId = null
        if (uri != null && txId != null && onSaveReceiptImage != null && onAddReceiptPath != null) {
            scope.launch {
                val savedPath = onSaveReceiptImage(uri)
                if (savedPath != null) {
                    onAddReceiptPath(txId, savedPath)
                    snackbarHostState.showSnackbar("Receipt attached")
                } else {
                    onError("Could not save selected receipt image")
                }
            }
        }
    }

    val sharedText by MainActivity.pendingSharedText.collectAsStateWithLifecycle()
    LaunchedEffect(sharedText) {
        val shared = sharedText
        if (!shared.isNullOrBlank()) {
            state.initialImportText = shared
            state.showImportDialog = true
            MainActivity.pendingSharedText.value = null
        }
    }

    val availableTags by produceState<List<Pair<String, Int>>>(
        initialValue = emptyList(),
        key1 = transactions
    ) {
        value = withContext(Dispatchers.Default) {
            TransactionTagCodec.extractAllTags(transactions)
        }
    }
    val availableCategories = remember(transactions) {
        transactions.mapNotNull { it.categoryName?.takeIf { name -> name.isNotBlank() } }
            .distinct()
            .sorted()
    }
    val dateBounds = remember(state.selectedDateWindow, state.customStartDate, state.customEndDate) {
        if (state.selectedDateWindow == DateWindowFilter.CUSTOM) {
            val (s, e) = computeCustomBoundsMs(state.customStartDate, state.customEndDate)
            s to e
        } else {
            computeDateWindowCutoffMs(state.selectedDateWindow) to null
        }
    }
    val cutoffStartMs = dateBounds.first
    val cutoffEndMs = dateBounds.second

    val ledgerComputed by produceState(
        initialValue = LedgerComputedState(),
        transactions,
        state.debouncedSearchQuery,
        state.selectedTypeFilter,
        state.selectedCategoryFilter,
        state.selectedAccountId,
        cutoffStartMs,
        cutoffEndMs,
        state.selectedTag,
        state.onlyUncategorized,
        state.onlyMissingReceipts,
        receiptTxIds,
        locale
    ) {
        value = withContext(Dispatchers.Default) {
            filterAndGroupTransactions(
                transactions = transactions,
                query = state.debouncedSearchQuery,
                typeFilter = state.selectedTypeFilter,
                categoryFilter = state.selectedCategoryFilter,
                accountId = state.selectedAccountId,
                cutoffStartMs = cutoffStartMs,
                cutoffEndMs = cutoffEndMs,
                tag = state.selectedTag,
                locale = locale,
                onlyUncategorized = state.onlyUncategorized,
                onlyMissingReceipts = state.onlyMissingReceipts,
                receiptTxIds = receiptTxIds
            )
        }
    }

    val filteredTransactions = ledgerComputed.filtered
    val groupedByDate = remember(ledgerComputed.groupedByDate, screenConfig.ledgerDefaultSort) {
        when (screenConfig.ledgerDefaultSort) {
            com.example.core.preferences.LedgerSortPreset.NEWEST -> ledgerComputed.groupedByDate
            com.example.core.preferences.LedgerSortPreset.OLDEST -> ledgerComputed.groupedByDate
                .entries.toList().asReversed()
                .associate { it.key to it.value.asReversed() }
            com.example.core.preferences.LedgerSortPreset.HIGHEST_AMOUNT -> ledgerComputed.groupedByDate
                .mapValues { (_, list) -> list.sortedByDescending { it.transaction.amountPaisa } }
            com.example.core.preferences.LedgerSortPreset.LOWEST_AMOUNT -> ledgerComputed.groupedByDate
                .mapValues { (_, list) -> list.sortedBy { it.transaction.amountPaisa } }
        }
    }
    val reviewQueueCount = remember(transactions, receiptTxIds) {
        var uncategorized = 0
        var missingReceipt = 0
        transactions.forEach { item ->
            val tx = item.transaction
            if (tx.type != TransactionType.TRANSFER && tx.categoryId == null && item.categoryName.isNullOrBlank()) {
                uncategorized++
            }
            if (tx.type == TransactionType.EXPENSE && tx.id !in receiptTxIds && tx.receiptPath.isNullOrBlank()) {
                missingReceipt++
            }
        }
        uncategorized + missingReceipt
    }

    LaunchedEffect(filteredTransactions, state.isSelectionMode) {
        if (!state.isSelectionMode) {
            if (state.batchSelectedIds.isNotEmpty()) state.batchSelectedIds = emptySet()
        } else {
            val validIds = filteredTransactions.asSequence().map { it.transaction.id }.toSet()
            val pruned = state.batchSelectedIds.intersect(validIds)
            if (pruned.size != state.batchSelectedIds.size) {
                state.batchSelectedIds = pruned
            }
        }
    }

    BackHandler(enabled = state.isSelectionMode) {
        state.exitSelectionMode()
    }

    val selectedItem = remember(transactions, state.selectedTxId) {
        transactions.find { it.transaction.id == state.selectedTxId }
    }

    if (state.showImportDialog && (onImportBankTransaction != null || onImportBankTransactionEnhanced != null)) {
        ImportBankMessageDialog(
            accounts = accounts,
            initialText = state.initialImportText,
            checkDuplicateFingerprint = { checkDuplicateFingerprint?.invoke(it) ?: false },
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            priorTransactions = transactions,
            importHistory = importHistory,
            customRules = customBankRules,
            getDuplicateDetail = getDuplicateImportDetail,
            onSaveCustomRule = onSaveCustomBankRule,
            onDeleteCustomRule = onDeleteCustomBankRule,
            onOpenTransaction = { txId -> state.selectedTxId = txId },
            onDismiss = {
                state.showImportDialog = false
                state.initialImportText = ""
            },
            onConfirm = { type, amountPaisa, accountId, note, dateEpochMs, fingerprint ->
                onImportBankTransaction?.invoke(type, amountPaisa, accountId, note, dateEpochMs, fingerprint)
                state.initialImportText = ""
            },
            onConfirmEnhanced = if (onImportBankTransactionEnhanced != null) {
                { type, amountPaisa, accountId, categoryId, note, dateEpochMs, fingerprint, allowDuplicate ->
                    onImportBankTransactionEnhanced(
                        type, amountPaisa, accountId, categoryId, note, dateEpochMs, fingerprint, allowDuplicate
                    )
                    state.initialImportText = ""
                }
            } else null
        )
    }

    if (state.showExportDialog && onGenerateStatement != null) {
        StatementExportDialog(
            allTransactions = filteredTransactions,
            accounts = accounts,
            onGenerateFile = onGenerateStatement,
            onDismiss = { state.showExportDialog = false },
            onSuccess = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onError = onError
        )
    }

    if (showSmartRulesDialog && onSaveAutoCategoryRule != null) {
        val allCats = remember(expenseCategories, incomeCategories) { expenseCategories + incomeCategories }
        com.example.ui.components.SmartRulesDialog(
            rules = autoCategoryRules,
            categories = allCats,
            onDismiss = { showSmartRulesDialog = false },
            onSaveRule = onSaveAutoCategoryRule,
            onToggleEnabled = { r, enabled -> onToggleAutoCategoryRule?.invoke(r, enabled) },
            onAdjustPriority = { r, prio -> onAdjustAutoCategoryRulePriority?.invoke(r, prio) },
            onDeleteRule = { r -> onDeleteAutoCategoryRule?.invoke(r) }
        )
    }

    if (state.showBatchTagDialog && onBatchAddTag != null) {
        BatchAddTagDialog(
            selectedCount = state.batchSelectedIds.size,
            existingTags = availableTags.map { it.first },
            onDismiss = { state.showBatchTagDialog = false },
            onConfirm = { normalizedTag ->
                val count = state.batchSelectedIds.size
                onBatchAddTag(state.batchSelectedIds, normalizedTag)
                state.showBatchTagDialog = false
                state.exitSelectionMode()
                scope.launch { snackbarHostState.showSnackbar("Tagged $count entries with #$normalizedTag") }
            }
        )
    }

    if (state.showBatchDeleteConfirm && onBatchDeleteTransactions != null) {
        val countToDelete = state.batchSelectedIds.size
        BatchDeleteConfirmDialog(
            selectedCount = countToDelete,
            onDismiss = { state.showBatchDeleteConfirm = false },
            onConfirm = {
                val ids = state.batchSelectedIds
                onBatchDeleteTransactions(ids)
                state.showBatchDeleteConfirm = false
                state.exitSelectionMode()
                scope.launch {
                    val res = snackbarHostState.showSnackbar(
                        message = "Deleted $countToDelete entries",
                        actionLabel = if (onUndoBatchDelete != null) "Undo" else null,
                        duration = SnackbarDuration.Long
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        onUndoBatchDelete?.invoke()
                    }
                }
            }
        )
    }

    if (state.showBatchMoveBookDialog && onBatchMoveToLedger != null && ledgerBooks.size >= 2) {
        val countToMove = state.batchSelectedIds.size
        BatchMoveBookDialog(
            selectedCount = countToMove,
            books = ledgerBooks,
            activeLedgerId = activeLedgerId,
            onDismiss = { state.showBatchMoveBookDialog = false },
            onConfirm = { targetBook ->
                val ids = state.batchSelectedIds
                onBatchMoveToLedger(ids, targetBook.id, targetBook.name)
                state.showBatchMoveBookDialog = false
                state.exitSelectionMode()
                if (onUndoBatchMoveToLedger != null) {
                    scope.launch {
                        val res = snackbarHostState.showSnackbar(
                            message = "Moved $countToMove ${if (countToMove == 1) "entry" else "entries"} to ${targetBook.name}",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Long
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            onUndoBatchMoveToLedger()
                        }
                    }
                }
            }
        )
    }

    if (state.showBatchCategoryDialog && onBatchUpdateCategory != null) {
        val countToUpdate = state.batchSelectedIds.size
        BatchCategoryDialog(
            selectedCount = countToUpdate,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            onDismiss = { state.showBatchCategoryDialog = false },
            onConfirm = { cat ->
                val ids = state.batchSelectedIds
                onBatchUpdateCategory(ids, cat.id, cat.name)
                state.showBatchCategoryDialog = false
                state.exitSelectionMode()
                if (onUndoBatchCategoryUpdate != null) {
                    scope.launch {
                        val res = snackbarHostState.showSnackbar(
                            message = "Updated $countToUpdate ${if (countToUpdate == 1) "entry" else "entries"} to ${cat.name}",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Long
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            onUndoBatchCategoryUpdate()
                        }
                    }
                }
            }
        )
    }

    val typeOptions = remember {
        listOf<FilterPillOption<TransactionType?>>(
            FilterPillOption(null, "All Types"),
            FilterPillOption(TransactionType.EXPENSE, "Expense"),
            FilterPillOption(TransactionType.INCOME, "Income"),
            FilterPillOption(TransactionType.TRANSFER, "Transfer")
        )
    }
    val dateWindowOptions = remember { DateWindowFilter.entries.map { FilterPillOption(it, it.label) } }
    val accountOptions = remember(accounts) { accounts.map { FilterPillOption<Long?>(it.id, it.name) } }

    if (state.showMoreFiltersSheet) {
        LedgerFilterSheet(
            state = state,
            dateWindowOptions = dateWindowOptions,
            accountOptions = accountOptions,
            availableCategories = availableCategories,
            availableTags = availableTags,
            filteredCount = filteredTransactions.size,
            rememberFilters = rememberLedgerFilters,
            onToggleRememberFilters = onToggleRememberFilters
        )
    }

    ListDetailPane(
        selectedId = state.selectedTxId,
        onSelect = { state.selectedTxId = it },
        list = {
            Scaffold(
                contentWindowInsets = WindowInsets.navigationBars,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        GlassSnackbar(
                            message = data.visuals.message,
                            actionLabel = data.visuals.actionLabel,
                            onAction = { data.performAction() }
                        )
                    }
                },
                topBar = {
                    LedgerTopBar(
                        state = state,
                        filteredTransactions = filteredTransactions,
                        supportsBatchActions = supportsBatchActions,
                        hasExport = onGenerateStatement != null,
                        hasBankImport = onImportBankTransaction != null || onImportBankTransactionEnhanced != null,
                        onNavigateBack = onNavigateBack
                    )
                },
                floatingActionButton = {
                    if (!state.isSelectionMode) {
                        FloatingActionButton(
                            onClick = onNavigateToAdd,
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Transaction")
                        }
                    }
                },
                bottomBar = {
                    AnimatedVisibility(visible = state.isSelectionMode) {
                        BatchSelectionActionBar(
                            selectedCount = state.batchSelectedIds.size,
                            onAddTag = if (onBatchAddTag != null) { { state.showBatchTagDialog = true } } else null,
                            onDelete = if (onBatchDeleteTransactions != null) { { state.showBatchDeleteConfirm = true } } else null,
                            onCancel = state::exitSelectionMode,
                            onMoveBook = if (onBatchMoveToLedger != null && ledgerBooks.size >= 2) {
                                { state.showBatchMoveBookDialog = true }
                            } else null,
                            onSetCategory = if (onBatchUpdateCategory != null && (expenseCategories.isNotEmpty() || incomeCategories.isNotEmpty())) {
                                { state.showBatchCategoryDialog = true }
                            } else null
                        )
                    }
                },
                containerColor = Color.Transparent,
                modifier = modifier.fillMaxSize()
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { state.searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Space.l, vertical = Space.xs),
                        placeholder = { Text("Search notes, #tags, categories, or wallets...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { state.searchQuery = "" },
                                    modifier = Modifier.size(Sizes.minTouch)
                                ) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(Radius.m),
                        colors = hisaabOutlinedTextFieldColors()
                    )

                    GlassFilterRow(
                        options = typeOptions,
                        selectedValue = state.selectedTypeFilter,
                        onSelect = { state.selectedTypeFilter = it },
                        showResetPill = state.hasActiveFilters,
                        onReset = state::resetAllFilters
                    )

                    ActiveFilterChipsRow(
                        state = state,
                        accountOptions = accountOptions,
                        reviewQueueCount = reviewQueueCount
                    )

                    if (onSaveAutoCategoryRule != null && (expenseCategories.isNotEmpty() || incomeCategories.isNotEmpty())) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (autoCategoryRules.isEmpty()) "Auto-categorize imports offline"
                                else "${autoCategoryRules.count { it.isEnabled }} active smart rules",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                            GlassButton(
                                onClick = { showSmartRulesDialog = true },
                                variant = GlassButtonVariant.Quiet,
                                testTag = "ledger_smart_rules_button"
                            ) {
                                Text("Smart Rules", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                            }
                        }
                    }

                    Spacer(Modifier.height(Space.xs))

                    if (screenConfig.ledgerShowSummaryBar && filteredTransactions.isNotEmpty()) {
                        val summaryTotals = remember(filteredTransactions) {
                            var inflow = 0L
                            var outflow = 0L
                            filteredTransactions.forEach { row ->
                                when (row.transaction.type) {
                                    TransactionType.INCOME,
                                    TransactionType.DEBT_BORROWED,
                                    TransactionType.DEBT_REPAYMENT_IN -> inflow += row.transaction.amountPaisa
                                    TransactionType.EXPENSE,
                                    TransactionType.DEBT_LENT,
                                    TransactionType.DEBT_REPAYMENT_OUT -> outflow += row.transaction.amountPaisa
                                    TransactionType.TRANSFER -> Unit
                                }
                            }
                            Triple(inflow, outflow, inflow - outflow)
                        }
                        val (inflowPaisa, outflowPaisa, netPaisa) = summaryTotals
                        val glass = HisaabTheme.glass
                        Surface(
                            shape = RoundedCornerShape(Radius.m),
                            color = glass.cardFill,
                            border = BorderStroke(1.dp, glass.borderEdge),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Space.l, vertical = Space.xs)
                                .testTag("ledger_summary_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Space.m, vertical = Space.s),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Inflow", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                    Text(
                                        text = if (privacyMode) "Rs ••••" else "+${com.example.core.money.PkrFormatter.format(inflowPaisa)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (privacyMode) colors.inkSecondary else colors.income,
                                        maxLines = 1
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Outflow", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                    Text(
                                        text = if (privacyMode) "Rs ••••" else "-${com.example.core.money.PkrFormatter.format(outflowPaisa)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (privacyMode) colors.inkSecondary else colors.expense,
                                        maxLines = 1
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text("Net", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                    val netText = when {
                                        privacyMode -> "Rs ••••"
                                        netPaisa > 0L -> "+${com.example.core.money.PkrFormatter.format(netPaisa)}"
                                        netPaisa < 0L -> "-${com.example.core.money.PkrFormatter.format(-netPaisa)}"
                                        else -> com.example.core.money.PkrFormatter.format(0L)
                                    }
                                    Text(
                                        text = netText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            privacyMode -> colors.inkSecondary
                                            netPaisa > 0L -> colors.income
                                            netPaisa < 0L -> colors.expense
                                            else -> colors.ink
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (filteredTransactions.isEmpty()) {
                        EmptyState(
                            icon = HisaabIcons.Ledger,
                            title = "No transactions found",
                            body = if (state.hasActiveFilters) {
                                "Adjust or reset your active filters to view entries."
                            } else {
                                "Add an expense or income entry to start your ledger."
                            },
                            actionLabel = if (state.hasActiveFilters) "Reset filters" else "Add transaction",
                            illustrationRes = if (!state.hasActiveFilters) R.drawable.img_empty_liquid_gold_1798366510551 else null,
                            actionTestTag = if (state.hasActiveFilters) "ledger_reset_filters_action" else "ledger_empty_add_action",
                            onAction = {
                                if (state.hasActiveFilters) state.resetAllFilters() else onNavigateToAdd()
                            },
                            secondaryActions = if (!state.hasActiveFilters && (onImportBankTransaction != null || onImportBankTransactionEnhanced != null || onOpenReceiptVault != null)) {
                                {
                                    Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                                        if (onImportBankTransaction != null || onImportBankTransactionEnhanced != null) {
                                            GlassButton(
                                                onClick = { state.showImportDialog = true },
                                                variant = GlassButtonVariant.Tonal,
                                                testTag = "ledger_empty_import_csv_action"
                                            ) {
                                                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(6.dp))
                                                Text("Import CSV")
                                            }
                                        }
                                        if (onOpenReceiptVault != null) {
                                            GlassButton(
                                                onClick = onOpenReceiptVault,
                                                variant = GlassButtonVariant.Tonal,
                                                testTag = "ledger_empty_vault_action"
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(6.dp))
                                                Text("Receipt Vault")
                                            }
                                        }
                                    }
                                }
                            } else null
                        )
                    } else {
                        val showDailyTotals = com.example.ui.theme.LocalLedgerRowPrefs.current.showDailyTotals
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = Space.l,
                                end = Space.l,
                                top = Space.s,
                                bottom = 88.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(Space.m)
                        ) {
                            groupedByDate.forEach { (dateHeader, dayItems) ->
                                item(key = "header_$dateHeader") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = Space.xs),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = dateHeader,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.inkSecondary
                                        )
                                        if (showDailyTotals) {
                                            val dayNet = remember(dayItems) {
                                                dayItems.sumOf { row ->
                                                    when (row.transaction.type) {
                                                        TransactionType.INCOME,
                                                        TransactionType.DEBT_BORROWED,
                                                        TransactionType.DEBT_REPAYMENT_IN -> row.transaction.amountPaisa
                                                        TransactionType.EXPENSE,
                                                        TransactionType.DEBT_LENT,
                                                        TransactionType.DEBT_REPAYMENT_OUT -> -row.transaction.amountPaisa
                                                        TransactionType.TRANSFER -> 0L
                                                    }
                                                }
                                            }
                                            val netLabel = when {
                                                privacyMode -> "Rs •••••"
                                                dayNet > 0L -> "+${com.example.core.money.PkrFormatter.format(dayNet)}"
                                                dayNet < 0L -> "-${com.example.core.money.PkrFormatter.format(-dayNet)}"
                                                else -> com.example.core.money.PkrFormatter.format(0L)
                                            }
                                            val netColor = when {
                                                privacyMode -> colors.inkSecondary
                                                dayNet > 0L -> colors.income
                                                dayNet < 0L -> colors.expense
                                                else -> colors.inkSecondary
                                            }
                                            Text(
                                                text = netLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = netColor
                                            )
                                        }
                                    }
                                }

                                items(dayItems, key = { it.transaction.id }) { item ->
                                    val swipeLeft = screenConfig.ledgerSwipeLeft
                                    val swipeRight = screenConfig.ledgerSwipeRight
                                    val canSwipeLeft = !state.isSelectionMode &&
                                        swipeLeft != com.example.core.preferences.SwipeActionPreset.NONE &&
                                        (swipeLeft != com.example.core.preferences.SwipeActionPreset.EDIT || onEditTransaction != null)
                                    val canSwipeRight = !state.isSelectionMode &&
                                        swipeRight != com.example.core.preferences.SwipeActionPreset.NONE &&
                                        (swipeRight != com.example.core.preferences.SwipeActionPreset.EDIT || onEditTransaction != null)
                                    val dismissState = rememberSwipeToDismissBoxState(
                                        confirmValueChange = { value ->
                                            val action = when (value) {
                                                SwipeToDismissBoxValue.EndToStart -> swipeLeft
                                                SwipeToDismissBoxValue.StartToEnd -> swipeRight
                                                SwipeToDismissBoxValue.Settled -> com.example.core.preferences.SwipeActionPreset.NONE
                                            }
                                            when (action) {
                                                com.example.core.preferences.SwipeActionPreset.DELETE -> {
                                                    onDeleteTransaction(item.transaction.id)
                                                    true
                                                }
                                                com.example.core.preferences.SwipeActionPreset.EDIT -> {
                                                    onEditTransaction?.invoke(item.transaction.id)
                                                    false
                                                }
                                                com.example.core.preferences.SwipeActionPreset.DUPLICATE -> {
                                                    if (onDuplicateTransaction != null) {
                                                        onDuplicateTransaction(item)
                                                    } else {
                                                        state.selectedTxId = item.transaction.id
                                                    }
                                                    false
                                                }
                                                com.example.core.preferences.SwipeActionPreset.NONE -> false
                                            }
                                        }
                                    )
                                    val isChecked = item.transaction.id in state.batchSelectedIds
                                    SwipeToDismissBox(
                                        state = dismissState,
                                        enableDismissFromStartToEnd = canSwipeRight,
                                        enableDismissFromEndToStart = canSwipeLeft,
                                        backgroundContent = {
                                            val activeAction = when (dismissState.targetValue) {
                                                SwipeToDismissBoxValue.EndToStart -> swipeLeft
                                                SwipeToDismissBoxValue.StartToEnd -> swipeRight
                                                SwipeToDismissBoxValue.Settled -> com.example.core.preferences.SwipeActionPreset.NONE
                                            }
                                            val isStart = dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd
                                            val bg = when (activeAction) {
                                                com.example.core.preferences.SwipeActionPreset.DELETE -> colors.error
                                                com.example.core.preferences.SwipeActionPreset.EDIT -> colors.primary
                                                com.example.core.preferences.SwipeActionPreset.DUPLICATE -> colors.accent
                                                com.example.core.preferences.SwipeActionPreset.NONE -> colors.surfaceSunken
                                            }
                                            val icon = when (activeAction) {
                                                com.example.core.preferences.SwipeActionPreset.DELETE -> Icons.Default.Delete
                                                com.example.core.preferences.SwipeActionPreset.EDIT -> Icons.Default.Edit
                                                com.example.core.preferences.SwipeActionPreset.DUPLICATE -> Icons.Default.ContentCopy
                                                com.example.core.preferences.SwipeActionPreset.NONE -> Icons.Default.Edit
                                            }
                                            val desc = when (activeAction) {
                                                com.example.core.preferences.SwipeActionPreset.DELETE -> "Delete"
                                                com.example.core.preferences.SwipeActionPreset.EDIT -> "Edit"
                                                com.example.core.preferences.SwipeActionPreset.DUPLICATE -> if (onDuplicateTransaction != null) "Duplicate transaction" else "Open transaction details"
                                                com.example.core.preferences.SwipeActionPreset.NONE -> null
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(Radius.m))
                                                    .background(bg)
                                                    .padding(horizontal = Space.l),
                                                contentAlignment = if (isStart) Alignment.CenterStart else Alignment.CenterEnd
                                            ) {
                                                if (activeAction != com.example.core.preferences.SwipeActionPreset.NONE) {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = desc,
                                                        tint = if (activeAction == com.example.core.preferences.SwipeActionPreset.DELETE) {
                                                            MaterialTheme.colorScheme.onError
                                                        } else {
                                                            colors.onPrimary
                                                        }
                                                    )
                                                }
                                            }
                                        },
                                        content = {
                                            LedgerRow(
                                                item = item,
                                                privacyMode = privacyMode,
                                                isSelected = if (state.isSelectionMode) isChecked else state.selectedTxId == item.transaction.id,
                                                isSelectionMode = state.isSelectionMode,
                                                isBatchChecked = isChecked,
                                                onClick = {
                                                    if (state.isSelectionMode) {
                                                        state.toggleBatchItem(item.transaction.id)
                                                    } else {
                                                        state.selectedTxId = item.transaction.id
                                                    }
                                                },
                                                onLongClick = {
                                                    if (supportsBatchActions && !state.isSelectionMode) {
                                                        state.isSelectionMode = true
                                                        state.selectedTxId = null
                                                        state.batchSelectedIds = setOf(item.transaction.id)
                                                    }
                                                },
                                                quickCategories = when (item.transaction.type) {
                                                    TransactionType.EXPENSE -> expenseCategories
                                                    TransactionType.INCOME -> incomeCategories
                                                    else -> emptyList()
                                                },
                                                onQuickAssignCategory = if (onBatchUpdateCategory != null) {
                                                    { cat ->
                                                        onBatchUpdateCategory(setOf(item.transaction.id), cat.id, cat.name)
                                                        if (onUndoBatchCategoryUpdate != null) {
                                                            scope.launch {
                                                                val res = snackbarHostState.showSnackbar(
                                                                    message = "Categorized as ${cat.name}",
                                                                    actionLabel = "Undo",
                                                                    duration = SnackbarDuration.Long
                                                                )
                                                                if (res == SnackbarResult.ActionPerformed) {
                                                                    onUndoBatchCategoryUpdate()
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else null,
                                                showAttachReceiptChip = state.onlyMissingReceipts && item.transaction.id !in receiptTxIds,
                                                onQuickAttachReceipt = if (onSaveReceiptImage != null && onAddReceiptPath != null) {
                                                    {
                                                        pendingAttachTxId = item.transaction.id
                                                        quickReceiptPicker.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    }
                                                } else null
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        detail = { _ ->
            val detailReceipts by produceState(
                initialValue = emptyList(),
                key1 = state.selectedTxId,
                key2 = observeReceiptsForTransaction
            ) {
                val id = state.selectedTxId
                if (id != null && observeReceiptsForTransaction != null) {
                    observeReceiptsForTransaction(id).collect { value = it }
                } else {
                    value = emptyList()
                }
            }
            TransactionDetailScreen(
                item = selectedItem,
                onNavigateBack = { state.selectedTxId = null },
                onDelete = { id ->
                    onDeleteTransaction(id)
                    state.selectedTxId = null
                },
                onUndoDelete = onUndoDelete,
                onEdit = onEditTransaction,
                onSaveAsTemplate = onSaveAsTemplate,
                onDuplicate = onDuplicateTransaction,
                onMakeRecurring = onMakeRecurring,
                onTagClick = { tag ->
                    state.selectedTag = tag.lowercase()
                    state.selectedTxId = null
                },
                onError = onError,
                receipts = detailReceipts,
                onSaveReceiptImage = onSaveReceiptImage,
                onAddReceiptPath = onAddReceiptPath,
                onRemoveReceipt = onRemoveReceipt
            )
        },
        emptyDetail = {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Select a transaction to inspect details",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
            }
        }
    )
}
