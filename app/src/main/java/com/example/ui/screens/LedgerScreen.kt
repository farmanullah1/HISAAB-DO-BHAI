package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.export.StatementFormat
import com.example.core.finance.TransactionTagCodec
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.components.EmptyState
import com.example.ui.components.FilterPillOption
import com.example.ui.components.HisaabFilterChip
import com.example.ui.components.HisaabFilterRow
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.ImportBankMessageDialog
import com.example.ui.components.StatementExportDialog
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.navigation.ListDetailPane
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

private val LEDGER_GROUP_DATE_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())

private data class LedgerComputedState(
    val filtered: List<TransactionItem> = emptyList(),
    val groupedByDate: Map<String, List<TransactionItem>> = emptyMap()
)

@OptIn(ExperimentalMaterial3Api::class)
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
    onGenerateStatement: (suspend (periodLabel: String, filtered: List<TransactionItem>, format: StatementFormat) -> File)? = null,
    accounts: List<AccountEntity> = emptyList(),
    checkDuplicateFingerprint: (suspend (String) -> Boolean)? = null,
    onImportBankTransaction: ((TransactionType, Long, Long, String, Long, String) -> Unit)? = null,
    initialCategoryFilter: String? = null,
    initialSearchQuery: String = "",
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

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
    var showImportDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var initialImportText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val shared = com.example.MainActivity.pendingSharedText.value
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
        selectedTag
    ) {
        value = withContext(Dispatchers.Default) {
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
                Instant.ofEpochMilli(item.transaction.dateEpochMs)
                    .atZone(zone)
                    .toLocalDate()
                    .format(LEDGER_GROUP_DATE_FMT)
            }
            LedgerComputedState(filtered = filtered, groupedByDate = grouped)
        }
    }

    val filteredTransactions = ledgerComputed.filtered
    val groupedByDate = ledgerComputed.groupedByDate

    val selectedItem = remember(transactions, selectedTxId) {
        transactions.find { it.transaction.id == selectedTxId }
    }

    if (showImportDialog && onImportBankTransaction != null) {
        ImportBankMessageDialog(
            accounts = accounts,
            initialText = initialImportText,
            checkDuplicateFingerprint = { checkDuplicateFingerprint?.invoke(it) ?: false },
            onDismiss = {
                showImportDialog = false
                initialImportText = ""
            },
            onConfirm = { type, amountPaisa, accountId, note, dateEpochMs, fingerprint ->
                onImportBankTransaction(type, amountPaisa, accountId, note, dateEpochMs, fingerprint)
                initialImportText = ""
            }
        )
    }

    if (showExportDialog && onGenerateStatement != null) {
        StatementExportDialog(
            allTransactions = filteredTransactions,
            onGenerateFile = onGenerateStatement,
            onDismiss = { showExportDialog = false },
            onSuccess = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onError = onError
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

    ListDetailPane(
        selectedId = selectedTxId,
        onSelect = { selectedTxId = it },
        list = {
            Scaffold(
                contentWindowInsets = WindowInsets.navigationBars,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    HisaabTopBar(
                        title = "Transaction Ledger",
                        subtitle = "${filteredTransactions.size} entries",
                        onBack = onNavigateBack,
                        actions = {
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
                            if (onImportBankTransaction != null) {
                                IconButton(onClick = { showImportDialog = true }, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalance,
                                        contentDescription = "Import bank SMS",
                                        tint = colors.ink
                                    )
                                }
                            }
                        }
                    )
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = onNavigateToAdd,
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Transaction")
                    }
                },
                containerColor = colors.canvas,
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

                    HisaabFilterRow(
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

                    HisaabFilterRow(
                        options = dateWindowOptions,
                        selectedValue = selectedDateWindow,
                        onSelect = { selectedDateWindow = it }
                    )

                    if (selectedCategoryFilter != null || accountOptions.size > 1 || availableTags.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = Space.l),
                            horizontalArrangement = Arrangement.spacedBy(Space.s)
                        ) {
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
                            if (accountOptions.size > 1) {
                                items(accountOptions, key = { "acc_${it.value}" }) { opt ->
                                    HisaabFilterChip(
                                        label = opt.label,
                                        selected = selectedAccountId == opt.value,
                                        onClick = {
                                            selectedAccountId = if (selectedAccountId == opt.value) null else opt.value
                                        }
                                    )
                                }
                            }
                            items(availableTags, key = { "tag_$it" }) { (tag, count) ->
                                HisaabFilterChip(
                                    label = "#$tag ($count)",
                                    selected = selectedTag == tag,
                                    onClick = {
                                        selectedTag = if (selectedTag == tag) null else tag
                                    }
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
                                item {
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

                                    SwipeToDismissBox(
                                        state = dismissState,
                                        enableDismissFromStartToEnd = false,
                                        enableDismissFromEndToStart = true,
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
                                                isSelected = selectedTxId == item.transaction.id,
                                                onClick = { selectedTxId = item.transaction.id }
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
                onError = onError
            )
        },
        emptyDetail = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.canvas),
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

@Composable
private fun LedgerRow(
    item: TransactionItem,
    privacyMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = HisaabTheme.colors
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.m))
            .background(if (isSelected) colors.primary.copy(alpha = 0.12f) else colors.surfaceRaised)
            .clickable(onClick = onClick)
            .padding(Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
            modifier = Modifier.weight(1f)
        ) {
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
                text = if (privacyMode) "Rs. •••••" else "$sign${PkrFormatter.formatPaisa(tx.amountPaisa)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Details",
                tint = colors.inkSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
