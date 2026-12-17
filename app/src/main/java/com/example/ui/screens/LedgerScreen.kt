package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.export.StatementFormat
import com.example.core.finance.TransactionTagCodec
import com.example.core.money.PkrFormatter
import com.example.core.sms.CustomBankRule
import com.example.data.database.ImportHistoryRecord
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.components.EmptyState
import com.example.ui.components.FilterPillOption
import com.example.ui.components.GlassBottomSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassFilterRow
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.GlassTopBar
import com.example.ui.components.HisaabFilterChip
import com.example.ui.components.ImportBankMessageDialog
import com.example.ui.components.StatementExportDialog
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.navigation.ListDetailPane
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabIcons
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

private enum class DateWindowFilter(val label: String) {
    ALL("Any Time"),
    DAYS_7("7 Days"),
    DAYS_30("30 Days"),
    THIS_MONTH("This Month")
}

private data class LedgerComputedState(
    val filtered: List<TransactionItem> = emptyList(),
    val groupedByDate: Map<String, List<TransactionItem>> = emptyMap()
)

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
    observeReceiptsForTransaction: ((Long) -> kotlinx.coroutines.flow.Flow<List<ReceiptAttachmentEntity>>)? = null,
    onSaveReceiptImage: (suspend (android.net.Uri) -> String?)? = null,
    onAddReceiptPath: ((Long, String) -> Unit)? = null,
    onRemoveReceipt: ((Long, Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val locale = Locale.getDefault()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val supportsBatchActions = onBatchAddTag != null || onBatchDeleteTransactions != null

    val cleanInitialTag = remember(initialSearchQuery) {
        if (initialSearchQuery.startsWith("#") && initialSearchQuery.length > 1) {
            initialSearchQuery.removePrefix("#").trim().lowercase()
        } else {
            null
        }
    }
    var searchQuery by remember(initialSearchQuery, cleanInitialTag) {
        mutableStateOf(if (cleanInitialTag == null) initialSearchQuery else "")
    }
    var debouncedSearchQuery by remember(initialSearchQuery, cleanInitialTag) {
        mutableStateOf(if (cleanInitialTag == null) initialSearchQuery else "")
    }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedSearchQuery = ""
        } else {
            delay(120)
            debouncedSearchQuery = searchQuery
        }
    }

    var selectedTypeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var selectedCategoryFilter by remember(initialCategoryFilter) {
        mutableStateOf(initialCategoryFilter?.takeIf { it.isNotBlank() })
    }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }
    var selectedDateWindow by remember { mutableStateOf(DateWindowFilter.ALL) }
    var selectedTag by remember(cleanInitialTag) { mutableStateOf(cleanInitialTag) }
    var selectedTxId by remember { mutableStateOf<Long?>(null) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var batchSelectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showBatchTagDialog by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showMoreFiltersSheet by remember { mutableStateOf(false) }
    var initialImportText by remember { mutableStateOf("") }

    val sharedText by com.example.MainActivity.pendingSharedText.collectAsStateWithLifecycle()
    LaunchedEffect(sharedText) {
        val shared = sharedText
        if (!shared.isNullOrBlank()) {
            initialImportText = shared
            showImportDialog = true
            com.example.MainActivity.pendingSharedText.value = null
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

    val cutoffStartMs = remember(selectedDateWindow) {
        val cal = Calendar.getInstance()
        when (selectedDateWindow) {
            DateWindowFilter.ALL -> null
            DateWindowFilter.DAYS_7 -> {
                cal.add(Calendar.DAY_OF_YEAR, -7)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            DateWindowFilter.DAYS_30 -> {
                cal.add(Calendar.DAY_OF_YEAR, -30)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            DateWindowFilter.THIS_MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
        }
    }

    val ledgerComputed by produceState(
        initialValue = LedgerComputedState(),
        transactions,
        debouncedSearchQuery,
        selectedTypeFilter,
        selectedCategoryFilter,
        selectedAccountId,
        cutoffStartMs,
        selectedTag,
        locale
    ) {
        value = withContext(Dispatchers.Default) {
            val dateFmt = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)
            val q = debouncedSearchQuery.trim()
            val zone = ZoneId.systemDefault()
            val filtered = transactions.filter { item ->
                val tx = item.transaction
                val parsed = TransactionTagCodec.parse(tx.note)
                val matchesQuery = q.isEmpty() ||
                    tx.note.contains(q, ignoreCase = true) ||
                    parsed.cleanNote.contains(q, ignoreCase = true) ||
                    parsed.tags.any { it.contains(q, ignoreCase = true) } ||
                    (item.categoryName?.contains(q, ignoreCase = true) == true) ||
                    (item.fromAccountName?.contains(q, ignoreCase = true) == true) ||
                    (item.toAccountName?.contains(q, ignoreCase = true) == true)

                val matchesType = selectedTypeFilter == null || tx.type == selectedTypeFilter
                val matchesCategory = selectedCategoryFilter == null ||
                    item.categoryName.equals(selectedCategoryFilter, ignoreCase = true)
                val matchesAccount = selectedAccountId == null ||
                    tx.fromAccountId == selectedAccountId ||
                    tx.toAccountId == selectedAccountId
                val matchesDate = cutoffStartMs == null || tx.dateEpochMs >= cutoffStartMs
                val matchesTag = selectedTag == null || selectedTag in parsed.tags
                matchesQuery && matchesType && matchesCategory && matchesAccount && matchesDate && matchesTag
            }
            val grouped = filtered.groupBy { item ->
                runCatching {
                    Instant.ofEpochMilli(item.transaction.dateEpochMs)
                        .atZone(zone)
                        .toLocalDate()
                        .format(dateFmt)
                }.getOrDefault("Unknown Date")
            }
            LedgerComputedState(filtered = filtered, groupedByDate = grouped)
        }
    }

    val filteredTransactions = ledgerComputed.filtered
    val groupedByDate = ledgerComputed.groupedByDate

    LaunchedEffect(filteredTransactions, isSelectionMode) {
        if (!isSelectionMode) {
            if (batchSelectedIds.isNotEmpty()) batchSelectedIds = emptySet()
        } else {
            val validIds = filteredTransactions.asSequence().map { it.transaction.id }.toSet()
            val pruned = batchSelectedIds.intersect(validIds)
            if (pruned.size != batchSelectedIds.size) {
                batchSelectedIds = pruned
            }
        }
    }

    androidx.activity.compose.BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        batchSelectedIds = emptySet()
    }

    val selectedItem = remember(transactions, selectedTxId) {
        transactions.find { it.transaction.id == selectedTxId }
    }

    if (showImportDialog && (onImportBankTransaction != null || onImportBankTransactionEnhanced != null)) {
        ImportBankMessageDialog(
            accounts = accounts,
            initialText = initialImportText,
            checkDuplicateFingerprint = { checkDuplicateFingerprint?.invoke(it) ?: false },
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            priorTransactions = transactions,
            importHistory = importHistory,
            customRules = customBankRules,
            getDuplicateDetail = getDuplicateImportDetail,
            onSaveCustomRule = onSaveCustomBankRule,
            onDeleteCustomRule = onDeleteCustomBankRule,
            onOpenTransaction = { txId -> selectedTxId = txId },
            onDismiss = {
                showImportDialog = false
                initialImportText = ""
            },
            onConfirm = { type, amountPaisa, accountId, note, dateEpochMs, fingerprint ->
                onImportBankTransaction?.invoke(type, amountPaisa, accountId, note, dateEpochMs, fingerprint)
                initialImportText = ""
            },
            onConfirmEnhanced = if (onImportBankTransactionEnhanced != null) {
                { type, amountPaisa, accountId, categoryId, note, dateEpochMs, fingerprint, allowDuplicate ->
                    onImportBankTransactionEnhanced(
                        type,
                        amountPaisa,
                        accountId,
                        categoryId,
                        note,
                        dateEpochMs,
                        fingerprint,
                        allowDuplicate
                    )
                    initialImportText = ""
                }
            } else null
        )
    }

    if (showExportDialog && onGenerateStatement != null) {
        StatementExportDialog(
            allTransactions = filteredTransactions,
            accounts = accounts,
            onGenerateFile = onGenerateStatement,
            onDismiss = { showExportDialog = false },
            onSuccess = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onError = onError
        )
    }

    if (showBatchTagDialog && onBatchAddTag != null) {
        BatchAddTagDialog(
            selectedCount = batchSelectedIds.size,
            existingTags = availableTags.map { it.first },
            onDismiss = { showBatchTagDialog = false },
            onConfirm = { normalizedTag ->
                val count = batchSelectedIds.size
                onBatchAddTag(batchSelectedIds, normalizedTag)
                showBatchTagDialog = false
                isSelectionMode = false
                batchSelectedIds = emptySet()
                scope.launch {
                    snackbarHostState.showSnackbar("Tagged $count entries with #$normalizedTag")
                }
            }
        )
    }

    if (showBatchDeleteConfirm && onBatchDeleteTransactions != null) {
        val countToDelete = batchSelectedIds.size
        BatchDeleteConfirmDialog(
            selectedCount = countToDelete,
            onDismiss = { showBatchDeleteConfirm = false },
            onConfirm = {
                val ids = batchSelectedIds
                onBatchDeleteTransactions(ids)
                showBatchDeleteConfirm = false
                isSelectionMode = false
                batchSelectedIds = emptySet()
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

    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedTypeFilter != null ||
        selectedCategoryFilter != null ||
        selectedAccountId != null ||
        selectedDateWindow != DateWindowFilter.ALL ||
        selectedTag != null

    val typeOptions = remember {
        listOf<FilterPillOption<TransactionType?>>(
            FilterPillOption(null, "All Types"),
            FilterPillOption(TransactionType.EXPENSE, "Expense"),
            FilterPillOption(TransactionType.INCOME, "Income"),
            FilterPillOption(TransactionType.TRANSFER, "Transfer")
        )
    }
    val dateWindowOptions = remember {
        DateWindowFilter.entries.map { FilterPillOption(it, it.label) }
    }
    val accountOptions = remember(accounts) {
        accounts.map { FilterPillOption<Long?>(it.id, it.name) }
    }

    val advancedFilterCount = listOfNotNull(
        selectedCategoryFilter,
        selectedAccountId,
        selectedDateWindow.takeIf { it != DateWindowFilter.ALL },
        selectedTag
    ).size

    if (showMoreFiltersSheet) {
        GlassBottomSheet(
            title = "Filter Ledger",
            subtitle = "Refine by timeframe, category, wallet, or tag",
            onDismiss = { showMoreFiltersSheet = false }
        ) {
            Text(
                text = "Timeframe",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkSecondary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                items(dateWindowOptions, key = { it.value.name }) { opt ->
                    GlassFilterChip(
                        label = opt.label,
                        selected = selectedDateWindow == opt.value,
                        onClick = { selectedDateWindow = opt.value }
                    )
                }
            }

            if (accountOptions.size > 1) {
                Text(
                    text = "Wallet",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    items(accountOptions, key = { "sheet_acc_${it.value}" }) { opt ->
                        GlassFilterChip(
                            label = opt.label,
                            selected = selectedAccountId == opt.value,
                            onClick = {
                                selectedAccountId = if (selectedAccountId == opt.value) null else opt.value
                            }
                        )
                    }
                }
            }

            if (availableCategories.isNotEmpty()) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    items(availableCategories, key = { "sheet_cat_$it" }) { cat ->
                        GlassFilterChip(
                            label = cat,
                            selected = selectedCategoryFilter.equals(cat, ignoreCase = true),
                            onClick = {
                                selectedCategoryFilter = if (selectedCategoryFilter.equals(cat, ignoreCase = true)) null else cat
                            }
                        )
                    }
                }
            }

            if (availableTags.isNotEmpty()) {
                Text(
                    text = "Tags",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.inkSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    items(availableTags, key = { "sheet_tag_${it.first}" }) { (tag, count) ->
                        GlassFilterChip(
                            label = "#$tag ($count)",
                            selected = selectedTag == tag,
                            onClick = {
                                selectedTag = if (selectedTag == tag) null else tag
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                GlassButton(
                    onClick = {
                        selectedTypeFilter = null
                        selectedCategoryFilter = null
                        selectedAccountId = null
                        selectedDateWindow = DateWindowFilter.ALL
                        selectedTag = null
                        showMoreFiltersSheet = false
                    },
                    variant = GlassButtonVariant.Quiet,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reset all")
                }
                GlassButton(
                    onClick = { showMoreFiltersSheet = false },
                    variant = GlassButtonVariant.Primary,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Apply (${filteredTransactions.size})")
                }
            }
        }
    }

    ListDetailPane(
        selectedId = selectedTxId,
        onSelect = { selectedTxId = it },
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
                    GlassTopBar(
                        title = if (isSelectionMode) "${batchSelectedIds.size} Selected" else "Transaction Ledger",
                        subtitle = if (isSelectionMode) "Tap entries to toggle" else "${filteredTransactions.size} entries",
                        onBack = {
                            if (isSelectionMode) {
                                isSelectionMode = false
                                batchSelectedIds = emptySet()
                            } else {
                                onNavigateBack()
                            }
                        },
                        actions = {
                            if (isSelectionMode) {
                                val allSelected = filteredTransactions.isNotEmpty() &&
                                    batchSelectedIds.size == filteredTransactions.size
                                IconButton(
                                    onClick = {
                                        batchSelectedIds = if (allSelected) {
                                            emptySet()
                                        } else {
                                            filteredTransactions.map { it.transaction.id }.toSet()
                                        }
                                    },
                                    modifier = Modifier
                                        .size(Sizes.minTouch)
                                        .testTag("ledger_batch_select_all")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SelectAll,
                                        contentDescription = if (allSelected) "Deselect all" else "Select all filtered",
                                        tint = colors.primary
                                    )
                                }
                            } else {
                                if (supportsBatchActions && filteredTransactions.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            isSelectionMode = true
                                            selectedTxId = null
                                        },
                                        modifier = Modifier
                                            .size(Sizes.minTouch)
                                            .testTag("ledger_batch_select_toggle")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Checklist,
                                            contentDescription = "Select multiple transactions",
                                            tint = colors.ink
                                        )
                                    }
                                }
                                if (onGenerateStatement != null) {
                                    IconButton(
                                        onClick = { showExportDialog = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("export_statement_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FileDownload,
                                            contentDescription = "Export PDF or CSV statement",
                                            tint = colors.primary
                                        )
                                    }
                                }
                                if (onImportBankTransaction != null || onImportBankTransactionEnhanced != null) {
                                    IconButton(onClick = { showImportDialog = true }, modifier = Modifier.size(48.dp)) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalance,
                                            contentDescription = "Import bank SMS",
                                            tint = colors.ink
                                        )
                                    }
                                }
                            }
                        }
                    )
                },
                floatingActionButton = {
                    if (!isSelectionMode) {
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
                    AnimatedVisibility(visible = isSelectionMode) {
                        BatchSelectionActionBar(
                            selectedCount = batchSelectedIds.size,
                            onAddTag = if (onBatchAddTag != null) {
                                { showBatchTagDialog = true }
                            } else null,
                            onDelete = if (onBatchDeleteTransactions != null) {
                                { showBatchDeleteConfirm = true }
                            } else null,
                            onCancel = {
                                isSelectionMode = false
                                batchSelectedIds = emptySet()
                            }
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
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Space.l, vertical = Space.xs),
                        placeholder = { Text("Search notes, #tags, categories, or wallets...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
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
                        selectedValue = selectedTypeFilter,
                        onSelect = { selectedTypeFilter = it },
                        showResetPill = hasActiveFilters,
                        onReset = {
                            searchQuery = ""
                            selectedTypeFilter = null
                            selectedCategoryFilter = null
                            selectedAccountId = null
                            selectedDateWindow = DateWindowFilter.ALL
                            selectedTag = null
                        }
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = Space.l),
                        horizontalArrangement = Arrangement.spacedBy(Space.s)
                    ) {
                        item(key = "more_filters_chip") {
                            GlassFilterChip(
                                label = if (advancedFilterCount > 0) "Filters ($advancedFilterCount)" else "More Filters",
                                selected = advancedFilterCount > 0,
                                leadingIcon = Icons.Default.Tune,
                                onClick = { showMoreFiltersSheet = true },
                                modifier = Modifier.testTag("ledger_more_filters_button")
                            )
                        }
                        selectedCategoryFilter?.let { cat ->
                            item(key = "active_cat_filter") {
                                HisaabFilterChip(
                                    label = "Category: $cat ×",
                                    selected = true,
                                    onClick = { selectedCategoryFilter = null },
                                    modifier = Modifier.testTag("ledger_clear_category_filter")
                                )
                            }
                        }
                        if (selectedDateWindow != DateWindowFilter.ALL) {
                            item(key = "active_date_filter") {
                                HisaabFilterChip(
                                    label = "${selectedDateWindow.label} ×",
                                    selected = true,
                                    onClick = { selectedDateWindow = DateWindowFilter.ALL }
                                )
                            }
                        }
                        selectedAccountId?.let { accId ->
                            val accLabel = accountOptions.firstOrNull { it.value == accId }?.label ?: "Wallet"
                            item(key = "active_acc_filter") {
                                HisaabFilterChip(
                                    label = "$accLabel ×",
                                    selected = true,
                                    onClick = { selectedAccountId = null }
                                )
                            }
                        }
                        selectedTag?.let { tag ->
                            item(key = "active_tag_filter") {
                                HisaabFilterChip(
                                    label = "#$tag ×",
                                    selected = true,
                                    onClick = { selectedTag = null }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(Space.xs))

                    if (filteredTransactions.isEmpty()) {
                        EmptyState(
                            icon = HisaabIcons.Ledger,
                            title = "No transactions found",
                            body = if (hasActiveFilters) {
                                "Adjust or reset your active filters to view entries."
                            } else {
                                "Add an expense or income entry to start your ledger."
                            },
                            actionLabel = if (hasActiveFilters) "Reset filters" else "Add transaction",
                            illustrationRes = if (!hasActiveFilters) R.drawable.img_empty_ledger_1797418231367 else null,
                            actionTestTag = if (hasActiveFilters) "ledger_reset_filters_action" else "ledger_empty_add_action",
                            onAction = {
                                if (hasActiveFilters) {
                                    searchQuery = ""
                                    selectedTypeFilter = null
                                    selectedCategoryFilter = null
                                    selectedAccountId = null
                                    selectedDateWindow = DateWindowFilter.ALL
                                    selectedTag = null
                                } else {
                                    onNavigateToAdd()
                                }
                            }
                        )
                    } else {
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
                                    Text(
                                        text = dateHeader,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.inkSecondary,
                                        modifier = Modifier.padding(vertical = Space.xs)
                                    )
                                }

                                items(dayItems, key = { it.transaction.id }) { item ->
                                    val dismissState = rememberSwipeToDismissBoxState(
                                        confirmValueChange = { value ->
                                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                                onDeleteTransaction(item.transaction.id)
                                                true
                                            } else false
                                        }
                                    )

                                    val isChecked = item.transaction.id in batchSelectedIds
                                    SwipeToDismissBox(
                                        state = dismissState,
                                        enableDismissFromStartToEnd = false,
                                        enableDismissFromEndToStart = !isSelectionMode,
                                        backgroundContent = {
                                            val color = when (dismissState.targetValue) {
                                                SwipeToDismissBoxValue.EndToStart -> colors.error
                                                else -> colors.surfaceSunken
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(Radius.m))
                                                    .background(color)
                                                    .padding(horizontal = Space.l),
                                                contentAlignment = Alignment.CenterEnd
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = MaterialTheme.colorScheme.onError
                                                )
                                            }
                                        },
                                        content = {
                                            LedgerRow(
                                                item = item,
                                                privacyMode = privacyMode,
                                                isSelected = if (isSelectionMode) isChecked else selectedTxId == item.transaction.id,
                                                isSelectionMode = isSelectionMode,
                                                isBatchChecked = isChecked,
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        batchSelectedIds = if (isChecked) {
                                                            batchSelectedIds - item.transaction.id
                                                        } else {
                                                            batchSelectedIds + item.transaction.id
                                                        }
                                                    } else {
                                                        selectedTxId = item.transaction.id
                                                    }
                                                },
                                                onLongClick = {
                                                    if (supportsBatchActions && !isSelectionMode) {
                                                        isSelectionMode = true
                                                        selectedTxId = null
                                                        batchSelectedIds = setOf(item.transaction.id)
                                                    }
                                                }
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
                key1 = selectedTxId,
                key2 = observeReceiptsForTransaction
            ) {
                val id = selectedTxId
                if (id != null && observeReceiptsForTransaction != null) {
                    observeReceiptsForTransaction(id).collect { value = it }
                } else {
                    value = emptyList()
                }
            }
            TransactionDetailScreen(
                item = selectedItem,
                onNavigateBack = { selectedTxId = null },
                onDelete = { id ->
                    onDeleteTransaction(id)
                    selectedTxId = null
                },
                onUndoDelete = onUndoDelete,
                onEdit = onEditTransaction,
                onSaveAsTemplate = onSaveAsTemplate,
                onDuplicate = onDuplicateTransaction,
                onMakeRecurring = onMakeRecurring,
                onTagClick = { tag ->
                    selectedTag = tag.lowercase()
                    selectedTxId = null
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LedgerRow(
    item: TransactionItem,
    privacyMode: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean = false,
    isBatchChecked: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val tx = item.transaction

    val isExpense = tx.type == TransactionType.EXPENSE
    val isIncome = tx.type == TransactionType.INCOME

    val sign = when {
        isExpense -> "−"
        isIncome -> "+"
        else -> ""
    }

    val amountColor = when {
        isExpense -> colors.expense
        isIncome -> colors.income
        else -> colors.ink
    }

    val formattedAmount = if (privacyMode) "Rs. •••••" else "$sign${PkrFormatter.formatPaisa(tx.amountPaisa)}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.minTouch)
            .clip(RoundedCornerShape(Radius.m))
            .background(if (isSelected) colors.primary.copy(alpha = 0.14f) else glass.cardFill)
            .border(
                width = 1.dp,
                color = if ((isBatchChecked && isSelectionMode) || isSelected) colors.primary else glass.borderEdge,
                shape = RoundedCornerShape(Radius.m)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
            modifier = Modifier.weight(1f)
        ) {
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isBatchChecked) colors.primary else colors.surfaceSunken)
                        .border(
                            width = 1.5.dp,
                            color = if (isBatchChecked) colors.primary else colors.outline,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isBatchChecked) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = colors.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(amountColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isExpense -> HisaabIcons.Expense
                            isIncome -> HisaabIcons.Income
                            else -> HisaabIcons.Transfer
                        },
                        contentDescription = null,
                        tint = amountColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column {
                val parsed = remember(tx.note) { TransactionTagCodec.parse(tx.note) }
                Text(
                    text = parsed.cleanNote.ifBlank { item.categoryName ?: tx.type.name.replace('_', ' ') },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.categoryName ?: "General"} · ${item.fromAccountName ?: item.toAccountName ?: "Cash Wallet"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                if (parsed.tags.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        parsed.tags.take(3).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(Radius.pill),
                                color = colors.primaryContainer,
                                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.25f))
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            Text(
                text = formattedAmount,
                style = AmountStyle.row,
                color = amountColor,
                modifier = Modifier.semantics {
                    contentDescription = "${tx.type.name.lowercase()} amount $formattedAmount"
                }
            )

            if (!isSelectionMode) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Details",
                    tint = colors.inkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun BatchSelectionActionBar(
    selectedCount: Int,
    onAddTag: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onCancel: () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    Surface(
        color = glass.chromeFill,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, glass.borderEdge),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Space.m, vertical = Space.s),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, colors.outline),
                shape = RoundedCornerShape(Radius.m),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }

            if (onAddTag != null) {
                Button(
                    onClick = onAddTag,
                    enabled = selectedCount > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer
                    ),
                    shape = RoundedCornerShape(Radius.m),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("ledger_batch_tag_button")
                ) {
                    Icon(Icons.Default.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Add #Tag", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (onDelete != null) {
                Button(
                    onClick = onDelete,
                    enabled = selectedCount > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(Radius.m),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("ledger_batch_delete_button")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Delete ($selectedCount)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun BatchAddTagDialog(
    selectedCount: Int,
    existingTags: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (normalizedTag: String) -> Unit
) {
    val colors = HisaabTheme.colors
    var rawTag by remember { mutableStateOf("") }
    val normalized = remember(rawTag) {
        TransactionTagCodec.normalizeTag(rawTag).takeIf { it.isNotEmpty() }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Tag $selectedCount Selected",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = { normalized?.let(onConfirm) },
                enabled = normalized != null,
                variant = GlassButtonVariant.Primary
            ) {
                Text("Apply #${normalized ?: "tag"}")
            }
        }
    ) {
        OutlinedTextField(
            value = rawTag,
            onValueChange = { if (it.length <= 28) rawTag = it },
            label = { Text("Tag name (e.g. groceries, ramadan)") },
            prefix = { Text("#") },
            singleLine = true,
            shape = RoundedCornerShape(Radius.m),
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ledger_batch_tag_input")
        )
        if (existingTags.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(existingTags.take(8), key = { it }) { tag ->
                    HisaabFilterChip(
                        label = "#$tag",
                        selected = normalized == tag,
                        onClick = { rawTag = tag }
                    )
                }
            }
        }
    }
}

@Composable
private fun BatchDeleteConfirmDialog(
    selectedCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = HisaabTheme.colors
    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Delete $selectedCount Transactions?",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = onConfirm,
                variant = GlassButtonVariant.Danger
            ) {
                Text("Delete ($selectedCount)")
            }
        }
    ) {
        Text(
            text = "Selected entries will be removed from your ledger and wallet balances. You can tap Undo right after deleting.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary
        )
    }
}
