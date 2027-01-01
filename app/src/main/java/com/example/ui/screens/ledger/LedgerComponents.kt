package com.example.ui.screens.ledger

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.TransactionTagCodec
import com.example.core.money.PkrFormatter
import com.example.data.model.LedgerBookEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.components.FilterPillOption
import com.example.ui.components.GlassBottomSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassTopBar
import com.example.ui.components.HisaabFilterChip
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabIcons
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.util.showDatePickerSafely

@Composable
internal fun LedgerTopBar(
    state: LedgerFilterStateHolder,
    filteredTransactions: List<TransactionItem>,
    supportsBatchActions: Boolean,
    hasExport: Boolean,
    hasBankImport: Boolean,
    onNavigateBack: () -> Unit
) {
    val colors = HisaabTheme.colors
    GlassTopBar(
        title = if (state.isSelectionMode) "${state.batchSelectedIds.size} Selected" else "Transaction Ledger",
        subtitle = if (state.isSelectionMode) "Tap entries to toggle" else "${filteredTransactions.size} entries",
        customizeStudioTab = if (state.isSelectionMode) null else "Screens",
        onBack = {
            if (state.isSelectionMode) state.exitSelectionMode() else onNavigateBack()
        },
        actions = {
            if (state.isSelectionMode) {
                val allSelected = filteredTransactions.isNotEmpty() &&
                    state.batchSelectedIds.size == filteredTransactions.size
                IconButton(
                    onClick = { state.toggleSelectAll(filteredTransactions) },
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
                            state.isSelectionMode = true
                            state.selectedTxId = null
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
                if (hasExport) {
                    IconButton(
                        onClick = { state.showExportDialog = true },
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
                if (hasBankImport) {
                    IconButton(
                        onClick = { state.showImportDialog = true },
                        modifier = Modifier.size(48.dp)
                    ) {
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
}

@Composable
internal fun ActiveFilterChipsRow(
    state: LedgerFilterStateHolder,
    accountOptions: List<FilterPillOption<Long?>>,
    reviewQueueCount: Int = 0
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Space.l),
        horizontalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        item(key = "more_filters_chip") {
            val label = when {
                state.advancedFilterCount > 0 && reviewQueueCount > 0 ->
                    "Filters (${state.advancedFilterCount}) · $reviewQueueCount"
                state.advancedFilterCount > 0 ->
                    "Filters (${state.advancedFilterCount})"
                reviewQueueCount > 0 ->
                    "More Filters ($reviewQueueCount)"
                else ->
                    "More Filters"
            }
            GlassFilterChip(
                label = label,
                selected = state.advancedFilterCount > 0 || reviewQueueCount > 0,
                leadingIcon = Icons.Default.Tune,
                onClick = { state.showMoreFiltersSheet = true },
                modifier = Modifier.testTag("ledger_more_filters_button")
            )
        }
        state.selectedCategoryFilter?.let { cat ->
            item(key = "active_cat_filter") {
                HisaabFilterChip(
                    label = "Category: $cat ×",
                    selected = true,
                    onClick = { state.selectedCategoryFilter = null },
                    modifier = Modifier.testTag("ledger_clear_category_filter")
                )
            }
        }
        if (state.selectedDateWindow != DateWindowFilter.ALL) {
            item(key = "active_date_filter") {
                HisaabFilterChip(
                    label = "${state.selectedDateWindow.label} ×",
                    selected = true,
                    onClick = { state.selectedDateWindow = DateWindowFilter.ALL }
                )
            }
        }
        state.selectedAccountId?.let { accId ->
            val accLabel = accountOptions.firstOrNull { it.value == accId }?.label ?: "Wallet"
            item(key = "active_acc_filter") {
                HisaabFilterChip(
                    label = "$accLabel ×",
                    selected = true,
                    onClick = { state.selectedAccountId = null }
                )
            }
        }
        state.selectedTag?.let { tag ->
            item(key = "active_tag_filter") {
                HisaabFilterChip(
                    label = "#$tag ×",
                    selected = true,
                    onClick = { state.selectedTag = null }
                )
            }
        }
        if (state.onlyUncategorized) {
            item(key = "active_uncategorized_filter") {
                HisaabFilterChip(
                    label = "Uncategorized ×",
                    selected = true,
                    onClick = { state.onlyUncategorized = false },
                    modifier = Modifier.testTag("ledger_clear_uncategorized_filter")
                )
            }
        }
        if (state.onlyMissingReceipts) {
            item(key = "active_missing_receipt_filter") {
                HisaabFilterChip(
                    label = "Missing Receipt ×",
                    selected = true,
                    onClick = { state.onlyMissingReceipts = false },
                    modifier = Modifier.testTag("ledger_clear_missing_receipt_filter")
                )
            }
        }
    }
}

@Composable
internal fun LedgerFilterSheet(
    state: LedgerFilterStateHolder,
    dateWindowOptions: List<FilterPillOption<DateWindowFilter>>,
    accountOptions: List<FilterPillOption<Long?>>,
    availableCategories: List<String>,
    availableTags: List<Pair<String, Int>>,
    filteredCount: Int,
    rememberFilters: Boolean = false,
    onToggleRememberFilters: ((Boolean) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    GlassBottomSheet(
        title = "Filter Ledger",
        subtitle = "Refine by timeframe, category, wallet, or tag",
        onDismiss = { state.showMoreFiltersSheet = false }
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
                    selected = state.selectedDateWindow == opt.value,
                    onClick = { state.selectedDateWindow = opt.value }
                )
            }
        }
        if (state.selectedDateWindow == DateWindowFilter.CUSTOM) {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val fmt = remember { java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy") }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                GlassButton(
                    onClick = {
                        ctx.showDatePickerSafely(
                            year = state.customStartDate.year,
                            monthZeroIndexed = state.customStartDate.monthValue - 1,
                            dayOfMonth = state.customStartDate.dayOfMonth,
                            onDateSet = { y, m, d ->
                                val picked = java.time.LocalDate.of(y, m + 1, d)
                                state.customStartDate = if (picked.isAfter(state.customEndDate)) state.customEndDate else picked
                            }
                        )
                    },
                    variant = GlassButtonVariant.Tonal,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("From: ${state.customStartDate.format(fmt)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                GlassButton(
                    onClick = {
                        ctx.showDatePickerSafely(
                            year = state.customEndDate.year,
                            monthZeroIndexed = state.customEndDate.monthValue - 1,
                            dayOfMonth = state.customEndDate.dayOfMonth,
                            onDateSet = { y, m, d ->
                                val picked = java.time.LocalDate.of(y, m + 1, d)
                                state.customEndDate = if (picked.isBefore(state.customStartDate)) state.customStartDate else picked
                            }
                        )
                    },
                    variant = GlassButtonVariant.Tonal,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("To: ${state.customEndDate.format(fmt)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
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
                        selected = state.selectedAccountId == opt.value,
                        onClick = {
                            state.selectedAccountId = if (state.selectedAccountId == opt.value) null else opt.value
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
                        selected = state.selectedCategoryFilter.equals(cat, ignoreCase = true),
                        onClick = {
                            state.selectedCategoryFilter =
                                if (state.selectedCategoryFilter.equals(cat, ignoreCase = true)) null else cat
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
                        selected = state.selectedTag == tag,
                        onClick = {
                            state.selectedTag = if (state.selectedTag == tag) null else tag
                        }
                    )
                }
            }
        }

        Text(
            text = "Review Queue",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.inkSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            GlassFilterChip(
                label = "Uncategorized",
                selected = state.onlyUncategorized,
                onClick = { state.onlyUncategorized = !state.onlyUncategorized },
                modifier = Modifier.testTag("ledger_filter_uncategorized")
            )
            GlassFilterChip(
                label = "Missing Receipt",
                selected = state.onlyMissingReceipts,
                onClick = { state.onlyMissingReceipts = !state.onlyMissingReceipts },
                modifier = Modifier.testTag("ledger_filter_missing_receipt")
            )
        }

        if (onToggleRememberFilters != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Remember last-used filters",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.ink
                    )
                    Text(
                        text = "Keep timeframe & wallet selection across visits",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
                Switch(
                    checked = rememberFilters,
                    onCheckedChange = onToggleRememberFilters,
                    colors = com.example.ui.components.hisaabSwitchColors(),
                    modifier = Modifier.testTag("ledger_remember_filters_switch")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            GlassButton(
                onClick = {
                    state.resetAllFilters()
                    state.showMoreFiltersSheet = false
                },
                variant = GlassButtonVariant.Quiet,
                modifier = Modifier.weight(1f)
            ) {
                Text("Reset all")
            }
            GlassButton(
                onClick = { state.showMoreFiltersSheet = false },
                variant = GlassButtonVariant.Primary,
                modifier = Modifier.weight(1f)
            ) {
                Text("Apply ($filteredCount)")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LedgerRow(
    item: TransactionItem,
    privacyMode: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean = false,
    isBatchChecked: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    quickCategories: List<com.example.data.model.CategoryEntity> = emptyList(),
    onQuickAssignCategory: ((com.example.data.model.CategoryEntity) -> Unit)? = null,
    showAttachReceiptChip: Boolean = false,
    onQuickAttachReceipt: (() -> Unit)? = null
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
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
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
                val isUncategorizedRow = (tx.type == TransactionType.EXPENSE || tx.type == TransactionType.INCOME) &&
                    tx.categoryId == null &&
                    item.categoryName.isNullOrBlank()
                if (!isSelectionMode && isUncategorizedRow && onQuickAssignCategory != null && quickCategories.isNotEmpty()) {
                    var menuExpanded by remember { mutableStateOf(false) }
                    Spacer(Modifier.height(4.dp))
                    Box {
                        Surface(
                            shape = RoundedCornerShape(Radius.pill),
                            color = colors.warning.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(Radius.pill))
                                .clickable { menuExpanded = true }
                                .testTag("ledger_quick_cat_${tx.id}")
                        ) {
                            Text(
                                text = "Assign category ▾",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.warning,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            quickCategories.take(12).forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        menuExpanded = false
                                        onQuickAssignCategory(cat)
                                    }
                                )
                            }
                        }
                    }
                }
                if (!isSelectionMode && showAttachReceiptChip && isExpense && tx.receiptPath.isNullOrBlank() && onQuickAttachReceipt != null) {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(Radius.pill),
                        color = colors.primaryContainer,
                        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(Radius.pill))
                            .clickable(onClick = onQuickAttachReceipt)
                            .testTag("ledger_quick_attach_receipt_${tx.id}")
                    ) {
                        Text(
                            text = "Attach receipt +",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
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
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedAmount,
                    style = AmountStyle.row,
                    color = amountColor,
                    modifier = Modifier.semantics {
                        contentDescription = "${tx.type.name.lowercase()} amount $formattedAmount"
                    }
                )
                if (!privacyMode && item.currencyCode != "PKR" && item.effectiveFxRateMicros > 0L) {
                    val pkrEq = ((tx.amountPaisa.toDouble() * item.effectiveFxRateMicros.toDouble()) / 1_000_000.0).toLong()
                    Text(
                        text = "${item.currencyCode} · ≈ ${PkrFormatter.formatPaisa(pkrEq)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary,
                        maxLines = 1
                    )
                }
            }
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
internal fun BatchSelectionActionBar(
    selectedCount: Int,
    onAddTag: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onCancel: () -> Unit,
    onMoveBook: (() -> Unit)? = null,
    onSetCategory: (() -> Unit)? = null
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
                .padding(horizontal = Space.s, vertical = Space.s),
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, colors.outline),
                shape = RoundedCornerShape(Radius.m),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary, maxLines = 1)
            }

            if (onSetCategory != null) {
                Button(
                    onClick = onSetCategory,
                    enabled = selectedCount > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceSunken,
                        contentColor = colors.ink
                    ),
                    shape = RoundedCornerShape(Radius.m),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("ledger_batch_category_button")
                ) {
                    Text("Cat.", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (onMoveBook != null) {
                Button(
                    onClick = onMoveBook,
                    enabled = selectedCount > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent.copy(alpha = 0.22f),
                        contentColor = colors.ink
                    ),
                    shape = RoundedCornerShape(Radius.m),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("ledger_batch_move_book_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Book", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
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
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("ledger_batch_tag_button")
                ) {
                    Icon(Icons.Default.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("#Tag", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .testTag("ledger_batch_delete_button")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Del ($selectedCount)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
internal fun BatchAddTagDialog(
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
internal fun BatchDeleteConfirmDialog(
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

@Composable
internal fun BatchMoveBookDialog(
    selectedCount: Int,
    books: List<LedgerBookEntity>,
    activeLedgerId: Long,
    onDismiss: () -> Unit,
    onConfirm: (targetBook: LedgerBookEntity) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    var targetId by remember(books, activeLedgerId) {
        mutableStateOf(books.firstOrNull { it.id != activeLedgerId }?.id ?: books.firstOrNull()?.id ?: 1L)
    }
    val chosen = books.firstOrNull { it.id == targetId }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Move $selectedCount Entries to Book",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = { chosen?.let(onConfirm) },
                enabled = chosen != null,
                variant = GlassButtonVariant.Primary,
                testTag = "ledger_batch_move_confirm"
            ) {
                Text("Move")
            }
        }
    ) {
        Text(
            text = "Paired transfer legs are moved together automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )
        books.forEach { book ->
            val selected = book.id == targetId
            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = if (selected) colors.primaryContainer.copy(alpha = 0.7f) else glass.subtleFill,
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.primary else glass.borderEdge),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(Radius.m))
                    .clickable { targetId = book.id }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Space.m, vertical = Space.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = book.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = colors.ink
                    )
                    if (selected) {
                        Icon(Icons.Default.Check, contentDescription = "Selected book", tint = colors.primary)
                    }
                }
            }
        }
    }
}

@Composable
internal fun BatchCategoryDialog(
    selectedCount: Int,
    expenseCategories: List<com.example.data.model.CategoryEntity>,
    incomeCategories: List<com.example.data.model.CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirm: (category: com.example.data.model.CategoryEntity) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    var showIncome by remember { mutableStateOf(expenseCategories.isEmpty() && incomeCategories.isNotEmpty()) }
    val activeList = if (showIncome) incomeCategories else expenseCategories
    var selectedCategoryId by remember(showIncome, activeList) {
        mutableStateOf(activeList.firstOrNull()?.id)
    }
    val chosen = activeList.firstOrNull { it.id == selectedCategoryId }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Set Category ($selectedCount Selected)",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = { chosen?.let(onConfirm) },
                enabled = chosen != null,
                variant = GlassButtonVariant.Primary,
                testTag = "ledger_batch_category_confirm"
            ) {
                Text("Apply")
            }
        }
    ) {
        Text(
            text = "Only matching income/expense entries are updated; transfers are skipped safely.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )
        if (expenseCategories.isNotEmpty() && incomeCategories.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                GlassFilterChip(
                    label = "Expense",
                    selected = !showIncome,
                    onClick = { showIncome = false }
                )
                GlassFilterChip(
                    label = "Income",
                    selected = showIncome,
                    onClick = { showIncome = true }
                )
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(activeList, key = { it.id }) { cat ->
                val selected = cat.id == selectedCategoryId
                Surface(
                    shape = RoundedCornerShape(Radius.m),
                    color = if (selected) colors.primaryContainer.copy(alpha = 0.7f) else glass.subtleFill,
                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.primary else glass.borderEdge),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.m))
                        .clickable { selectedCategoryId = cat.id }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Space.m, vertical = Space.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = colors.ink
                        )
                        if (selected) {
                            Icon(Icons.Default.Check, contentDescription = "Selected category", tint = colors.primary)
                        }
                    }
                }
            }
        }
    }
}

