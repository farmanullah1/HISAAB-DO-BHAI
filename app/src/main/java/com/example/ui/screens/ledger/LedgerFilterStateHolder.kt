package com.example.ui.screens.ledger

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.core.finance.TransactionTagCodec
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

enum class DateWindowFilter(val label: String) {
    ALL("Any Time"),
    DAYS_7("7 Days"),
    DAYS_30("30 Days"),
    THIS_MONTH("This Month"),
    CUSTOM("Custom")
}

data class LedgerComputedState(
    val filtered: List<TransactionItem> = emptyList(),
    val groupedByDate: Map<String, List<TransactionItem>> = emptyMap()
)

@Stable
class LedgerFilterStateHolder(
    initialSearch: String,
    initialCategoryFilter: String?,
    initialTag: String?,
    initialOnlyUncategorized: Boolean = false,
    initialDateWindow: DateWindowFilter = DateWindowFilter.ALL,
    initialAccountId: Long? = null,
    initialTypeFilter: TransactionType? = null
) {
    var searchQuery by mutableStateOf(initialSearch)
    var debouncedSearchQuery by mutableStateOf(initialSearch)
    var selectedTypeFilter by mutableStateOf<TransactionType?>(initialTypeFilter)
    var selectedCategoryFilter by mutableStateOf(initialCategoryFilter)
    var selectedAccountId by mutableStateOf<Long?>(initialAccountId)
    var selectedDateWindow by mutableStateOf(initialDateWindow)
    var customStartDate by mutableStateOf(java.time.LocalDate.now().minusDays(29))
    var customEndDate by mutableStateOf(java.time.LocalDate.now())
    var selectedTag by mutableStateOf(initialTag)
    var selectedTxId by mutableStateOf<Long?>(null)
    var onlyUncategorized by mutableStateOf(initialOnlyUncategorized)
    var onlyMissingReceipts by mutableStateOf(false)

    var isSelectionMode by mutableStateOf(false)
    var batchSelectedIds by mutableStateOf<Set<Long>>(emptySet())
    var showBatchTagDialog by mutableStateOf(false)
    var showBatchCategoryDialog by mutableStateOf(false)
    var showBatchDeleteConfirm by mutableStateOf(false)
    var showBatchMoveBookDialog by mutableStateOf(false)
    var showImportDialog by mutableStateOf(false)
    var showExportDialog by mutableStateOf(false)
    var showMoreFiltersSheet by mutableStateOf(false)
    var initialImportText by mutableStateOf("")

    val hasActiveFilters: Boolean by derivedStateOf {
        searchQuery.isNotBlank() ||
            selectedTypeFilter != null ||
            selectedCategoryFilter != null ||
            selectedAccountId != null ||
            selectedDateWindow != DateWindowFilter.ALL ||
            selectedTag != null ||
            onlyUncategorized ||
            onlyMissingReceipts
    }

    val advancedFilterCount: Int by derivedStateOf {
        listOfNotNull(
            selectedCategoryFilter,
            selectedAccountId,
            selectedDateWindow.takeIf { it != DateWindowFilter.ALL },
            selectedTag
        ).size + (if (onlyUncategorized) 1 else 0) + (if (onlyMissingReceipts) 1 else 0)
    }

    fun resetAllFilters() {
        searchQuery = ""
        debouncedSearchQuery = ""
        selectedTypeFilter = null
        selectedCategoryFilter = null
        selectedAccountId = null
        selectedDateWindow = DateWindowFilter.ALL
        selectedTag = null
        onlyUncategorized = false
        onlyMissingReceipts = false
    }

    fun exitSelectionMode() {
        isSelectionMode = false
        batchSelectedIds = emptySet()
    }

    fun toggleBatchItem(txId: Long) {
        batchSelectedIds = if (txId in batchSelectedIds) {
            batchSelectedIds - txId
        } else {
            batchSelectedIds + txId
        }
    }

    fun toggleSelectAll(filtered: List<TransactionItem>) {
        val allSelected = filtered.isNotEmpty() && batchSelectedIds.size == filtered.size
        batchSelectedIds = if (allSelected) {
            emptySet()
        } else {
            filtered.map { it.transaction.id }.toSet()
        }
    }
}

@Composable
fun rememberLedgerFilterState(
    initialCategoryFilter: String?,
    initialSearchQuery: String,
    initialOnlyUncategorized: Boolean = false,
    initialDateWindow: DateWindowFilter = DateWindowFilter.ALL,
    initialAccountId: Long? = null,
    initialTypeFilter: TransactionType? = null
): LedgerFilterStateHolder {
    val cleanInitialTag = remember(initialSearchQuery) {
        if (initialSearchQuery.startsWith("#") && initialSearchQuery.length > 1) {
            initialSearchQuery.removePrefix("#").trim().lowercase()
        } else {
            null
        }
    }
    val initialSearch = if (cleanInitialTag == null) initialSearchQuery else ""

    val holder = remember(initialCategoryFilter, initialSearchQuery, cleanInitialTag, initialOnlyUncategorized, initialTypeFilter) {
        LedgerFilterStateHolder(
            initialSearch = initialSearch,
            initialCategoryFilter = initialCategoryFilter?.takeIf { it.isNotBlank() },
            initialTag = cleanInitialTag,
            initialOnlyUncategorized = initialOnlyUncategorized,
            initialDateWindow = initialDateWindow,
            initialAccountId = initialAccountId,
            initialTypeFilter = initialTypeFilter
        )
    }

    LaunchedEffect(holder.searchQuery) {
        if (holder.searchQuery.isBlank()) {
            holder.debouncedSearchQuery = ""
        } else {
            delay(120)
            holder.debouncedSearchQuery = holder.searchQuery
        }
    }

    return holder
}

internal fun computeDateWindowCutoffMs(window: DateWindowFilter): Long? {
    val cal = Calendar.getInstance()
    return when (window) {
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
        DateWindowFilter.CUSTOM -> null
    }
}

internal fun computeCustomBoundsMs(
    startDate: java.time.LocalDate,
    endDate: java.time.LocalDate
): Pair<Long, Long> {
    val zone = ZoneId.systemDefault()
    val safeStart = if (startDate.isAfter(endDate)) endDate else startDate
    val safeEnd = if (endDate.isBefore(startDate)) startDate else endDate
    val startMs = safeStart.atStartOfDay(zone).toInstant().toEpochMilli()
    val endMs = safeEnd.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
    return startMs to endMs
}

internal fun filterAndGroupTransactions(
    transactions: List<TransactionItem>,
    query: String,
    typeFilter: TransactionType?,
    categoryFilter: String?,
    accountId: Long?,
    cutoffStartMs: Long?,
    cutoffEndMs: Long? = null,
    tag: String?,
    locale: Locale,
    onlyUncategorized: Boolean = false,
    onlyMissingReceipts: Boolean = false,
    receiptTxIds: Set<Long> = emptySet()
): LedgerComputedState {
    val dateFmt = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)
    val q = query.trim()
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

        val matchesType = typeFilter == null || tx.type == typeFilter
        val matchesCategory = categoryFilter == null ||
            item.categoryName.equals(categoryFilter, ignoreCase = true)
        val matchesAccount = accountId == null ||
            tx.fromAccountId == accountId ||
            tx.toAccountId == accountId
        val matchesDate = (cutoffStartMs == null || tx.dateEpochMs >= cutoffStartMs) &&
            (cutoffEndMs == null || tx.dateEpochMs <= cutoffEndMs)
        val matchesTag = tag == null || tag in parsed.tags
        val matchesUncategorized = !onlyUncategorized ||
            (tx.type != TransactionType.TRANSFER && tx.categoryId == null && item.categoryName.isNullOrBlank())
        val matchesMissingReceipt = !onlyMissingReceipts ||
            (tx.type == TransactionType.EXPENSE && tx.id !in receiptTxIds && tx.receiptPath.isNullOrBlank())
        matchesQuery && matchesType && matchesCategory && matchesAccount &&
            matchesDate && matchesTag && matchesUncategorized && matchesMissingReceipt
    }
    val grouped = filtered.groupBy { item ->
        runCatching {
            Instant.ofEpochMilli(item.transaction.dateEpochMs)
                .atZone(zone)
                .toLocalDate()
                .format(dateFmt)
        }.getOrDefault("Unknown Date")
    }
    return LedgerComputedState(filtered = filtered, groupedByDate = grouped)
}
