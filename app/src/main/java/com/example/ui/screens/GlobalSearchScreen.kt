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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.finance.TransactionTagCodec
import com.example.core.money.PkrFormatter
import com.example.data.model.DebtDirection
import com.example.data.model.DebtWithDetails
import com.example.data.model.KametiEntity
import com.example.data.model.NeedEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.components.GlassCard
import com.example.ui.components.EmptyState
import com.example.ui.components.FilterPillOption
import com.example.ui.components.HisaabFilterChip
import com.example.ui.components.HisaabFilterRow
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabIcons
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

private enum class SearchScope(val label: String) {
    ALL("All"),
    TRANSACTIONS("Transactions"),
    DEBTS("Debts & Loans"),
    COMMITTEES("Committees"),
    WISHLIST("Wishlist")
}

private enum class QuickAmountFilter(val label: String) {
    ANY("Any Amount"),
    THIS_MONTH("This Month"),
    OVER_1000("Rs. 1,000+")
}

private val SEARCH_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)

private data class GlobalSearchResults(
    val transactions: List<TransactionItem> = emptyList(),
    val debts: List<DebtWithDetails> = emptyList(),
    val kametis: List<KametiEntity> = emptyList(),
    val needs: List<NeedEntity> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(
    transactions: List<TransactionItem>,
    debts: List<DebtWithDetails>,
    kametis: List<KametiEntity>,
    needs: List<NeedEntity>,
    privacyMode: Boolean,
    onNavigateBack: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onDebtClick: (Long) -> Unit,
    onKametiClick: () -> Unit,
    onNeedClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    LaunchedEffect(query) {
        if (query.isBlank()) {
            debouncedQuery = ""
        } else {
            delay(120)
            debouncedQuery = query
        }
    }

    var selectedScope by remember { mutableStateOf(SearchScope.ALL) }
    var txnTypeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var quickFilter by remember { mutableStateOf(QuickAmountFilter.ANY) }
    var selectedTag by remember { mutableStateOf<String?>(null) }

    val availableTags by produceState<List<Pair<String, Int>>>(
        initialValue = emptyList(),
        key1 = transactions
    ) {
        value = withContext(Dispatchers.Default) {
            TransactionTagCodec.extractAllTags(transactions)
        }
    }

    val startOfMonthMs = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val searchResults by produceState(
        initialValue = GlobalSearchResults(),
        transactions,
        debts,
        kametis,
        needs,
        debouncedQuery,
        selectedScope,
        txnTypeFilter,
        quickFilter,
        selectedTag
    ) {
        value = withContext(Dispatchers.Default) {
            val q = debouncedQuery.trim()
            val hasQuery = q.isNotEmpty()
            val queryHasDigits = hasQuery && q.any { it.isDigit() }

            val matchedTx = if (selectedScope == SearchScope.ALL || selectedScope == SearchScope.TRANSACTIONS) {
                transactions.filter { item ->
                    val tx = item.transaction
                    val parsed = TransactionTagCodec.parse(tx.note)
                    val matchesQuery = !hasQuery ||
                        tx.note.contains(q, ignoreCase = true) ||
                        parsed.cleanNote.contains(q, ignoreCase = true) ||
                        parsed.tags.any { it.contains(q, ignoreCase = true) } ||
                        (item.categoryName?.contains(q, ignoreCase = true) == true) ||
                        (item.fromAccountName?.contains(q, ignoreCase = true) == true) ||
                        (item.toAccountName?.contains(q, ignoreCase = true) == true) ||
                        (queryHasDigits && (
                            (tx.amountPaisa / 100L).toString().contains(q) ||
                                PkrFormatter.format(tx.amountPaisa).contains(q, ignoreCase = true)
                            ))
                    val matchesType = txnTypeFilter == null || tx.type == txnTypeFilter
                    val matchesQuick = when (quickFilter) {
                        QuickAmountFilter.ANY -> true
                        QuickAmountFilter.THIS_MONTH -> tx.dateEpochMs >= startOfMonthMs
                        QuickAmountFilter.OVER_1000 -> tx.amountPaisa >= 100_000L
                    }
                    val matchesTag = selectedTag == null || selectedTag in parsed.tags
                    matchesQuery && matchesType && matchesQuick && matchesTag
                }
            } else {
                emptyList()
            }

            val matchedDebts = if (selectedScope == SearchScope.ALL || selectedScope == SearchScope.DEBTS) {
                debts.filter { details ->
                    !hasQuery ||
                        details.debt.personName.contains(q, ignoreCase = true) ||
                        details.debt.description.contains(q, ignoreCase = true) ||
                        details.debt.notes.contains(q, ignoreCase = true)
                }
            } else {
                emptyList()
            }

            val matchedKametis = if (selectedScope == SearchScope.ALL || selectedScope == SearchScope.COMMITTEES) {
                kametis.filter { k ->
                    !hasQuery ||
                        k.name.contains(q, ignoreCase = true) ||
                        k.note.contains(q, ignoreCase = true)
                }
            } else {
                emptyList()
            }

            val matchedNeeds = if (selectedScope == SearchScope.ALL || selectedScope == SearchScope.WISHLIST) {
                needs.filter { n ->
                    !hasQuery ||
                        n.name.contains(q, ignoreCase = true) ||
                        n.whereToGet.contains(q, ignoreCase = true) ||
                        n.note.contains(q, ignoreCase = true)
                }
            } else {
                emptyList()
            }

            GlobalSearchResults(
                transactions = matchedTx,
                debts = matchedDebts,
                kametis = matchedKametis,
                needs = matchedNeeds
            )
        }
    }

    val matchedTransactions = searchResults.transactions
    val matchedDebts = searchResults.debts
    val matchedKametis = searchResults.kametis
    val matchedNeeds = searchResults.needs
    val totalMatches = matchedTransactions.size + matchedDebts.size + matchedKametis.size + matchedNeeds.size

    val hasActiveFilters = query.isNotBlank() ||
        selectedScope != SearchScope.ALL ||
        txnTypeFilter != null ||
        quickFilter != QuickAmountFilter.ANY ||
        selectedTag != null

    val scopeOptions = remember {
        SearchScope.entries.map { FilterPillOption(it, it.label) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            HisaabTopBar(
                title = "Global Search",
                subtitle = "$totalMatches matching records across your ledger",
                onBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search expenses, #tags, people, pools, or notes...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.size(Sizes.minTouch)
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { focusManager.clearFocus() }
                ),
                singleLine = true,
                shape = RoundedCornerShape(Radius.m),
                colors = hisaabOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.l, vertical = Space.xs)
                    .testTag("global_search_input")
            )

            // Primary Scope Chips
            HisaabFilterRow(
                options = scopeOptions,
                selectedValue = selectedScope,
                onSelect = { selectedScope = it },
                showResetPill = hasActiveFilters,
                onReset = {
                    query = ""
                    selectedScope = SearchScope.ALL
                    txnTypeFilter = null
                    quickFilter = QuickAmountFilter.ANY
                    selectedTag = null
                }
            )

            // Secondary Smart Filter Chips when viewing Transactions or All
            if (selectedScope == SearchScope.ALL || selectedScope == SearchScope.TRANSACTIONS) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Space.l),
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    item {
                        HisaabFilterChip(
                            label = "Expense",
                            selected = txnTypeFilter == TransactionType.EXPENSE,
                            onClick = {
                                txnTypeFilter = if (txnTypeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                            }
                        )
                    }
                    item {
                        HisaabFilterChip(
                            label = "Income",
                            selected = txnTypeFilter == TransactionType.INCOME,
                            onClick = {
                                txnTypeFilter = if (txnTypeFilter == TransactionType.INCOME) null else TransactionType.INCOME
                            }
                        )
                    }
                    item {
                        HisaabFilterChip(
                            label = "Transfer",
                            selected = txnTypeFilter == TransactionType.TRANSFER,
                            onClick = {
                                txnTypeFilter = if (txnTypeFilter == TransactionType.TRANSFER) null else TransactionType.TRANSFER
                            }
                        )
                    }
                    item {
                        HisaabFilterChip(
                            label = QuickAmountFilter.THIS_MONTH.label,
                            selected = quickFilter == QuickAmountFilter.THIS_MONTH,
                            onClick = {
                                quickFilter = if (quickFilter == QuickAmountFilter.THIS_MONTH) QuickAmountFilter.ANY else QuickAmountFilter.THIS_MONTH
                            }
                        )
                    }
                    item {
                        HisaabFilterChip(
                            label = QuickAmountFilter.OVER_1000.label,
                            selected = quickFilter == QuickAmountFilter.OVER_1000,
                            onClick = {
                                quickFilter = if (quickFilter == QuickAmountFilter.OVER_1000) QuickAmountFilter.ANY else QuickAmountFilter.OVER_1000
                            }
                        )
                    }
                    items(availableTags, key = { "search_tag_${it.first}" }) { (tag, count) ->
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

            if (totalMatches == 0) {
                EmptyState(
                    icon = Icons.Default.Search,
                    title = "No matching records",
                    body = "Try another keyword or reset your active filters.",
                    actionLabel = if (hasActiveFilters) "Reset filters" else null,
                    illustrationRes = if (!hasActiveFilters) R.drawable.img_empty_liquid_gold_1798366510551 else null,
                    actionTestTag = "search_reset_filters_button",
                    onAction = if (hasActiveFilters) {
                        {
                            query = ""
                            selectedScope = SearchScope.ALL
                            txnTypeFilter = null
                            quickFilter = QuickAmountFilter.ANY
                            selectedTag = null
                        }
                    } else null
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.s),
                    verticalArrangement = Arrangement.spacedBy(Space.m)
                ) {
                    if (matchedTransactions.isNotEmpty()) {
                        item {
                            SectionCountHeader("Transactions", matchedTransactions.size)
                        }
                        items(matchedTransactions.take(25), key = { "tx_${it.transaction.id}" }) { item ->
                            val tx = item.transaction
                            val sign = when (tx.type) {
                                TransactionType.INCOME, TransactionType.DEBT_REPAYMENT_IN -> "+"
                                TransactionType.EXPENSE, TransactionType.DEBT_REPAYMENT_OUT -> "−"
                                else -> ""
                            }
                            val amtColor = when (tx.type) {
                                TransactionType.INCOME, TransactionType.DEBT_REPAYMENT_IN -> colors.income
                                TransactionType.EXPENSE, TransactionType.DEBT_REPAYMENT_OUT -> colors.expense
                                else -> colors.ink
                            }
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onTransactionClick(tx.id) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val parsed = remember(tx.note) { TransactionTagCodec.parse(tx.note) }
                                        val dateStr = remember(tx.dateEpochMs) {
                                            runCatching {
                                                Instant.ofEpochMilli(tx.dateEpochMs)
                                                    .atZone(ZoneId.systemDefault())
                                                    .toLocalDate()
                                                    .format(SEARCH_DATE_FMT)
                                            }.getOrDefault("--")
                                        }
                                        Text(
                                            text = parsed.cleanNote.ifBlank { item.categoryName ?: tx.type.name.replace('_', ' ') },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                item.categoryName,
                                                item.fromAccountName ?: item.toAccountName,
                                                dateStr
                                            ).joinToString(" · "),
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
                                    Spacer(Modifier.width(Space.s))
                                    Text(
                                        text = if (privacyMode) "Rs. ••••" else "$sign${PkrFormatter.format(tx.amountPaisa)}",
                                        style = AmountStyle.row,
                                        color = amtColor
                                    )
                                }
                            }
                        }
                    }

                    if (matchedDebts.isNotEmpty()) {
                        item {
                            SectionCountHeader("Debts & Loans", matchedDebts.size)
                        }
                        items(matchedDebts, key = { "debt_${it.debt.id}" }) { details ->
                            val isReceivable = details.debt.direction == DebtDirection.I_GAVE
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDebtClick(details.debt.id) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Space.s),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(colors.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Handshake, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                        }
                                        Column {
                                            Text(details.debt.personName, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                            Text(
                                                text = (if (isReceivable) "Receivable" else "Payable") + " · ${details.debt.status.name.lowercase().replace('_', ' ')}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.inkSecondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (privacyMode) "Rs. ••••" else PkrFormatter.format(details.outstandingPaisa),
                                        style = AmountStyle.row,
                                        color = if (isReceivable) colors.income else colors.expense
                                    )
                                }
                            }
                        }
                    }

                    if (matchedKametis.isNotEmpty()) {
                        item {
                            SectionCountHeader("Committee Pools", matchedKametis.size)
                        }
                        items(matchedKametis, key = { "kameti_${it.id}" }) { k ->
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onKametiClick)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Space.s)
                                    ) {
                                        Icon(Icons.Default.Savings, contentDescription = null, tint = colors.committee)
                                        Column {
                                            Text(k.name, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                            Text("${k.memberCount} members · ${k.cadence.name.lowercase()}", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                                        }
                                    }
                                    Text(
                                        text = if (privacyMode) "Rs. ••••" else PkrFormatter.format(k.contributionPaisa),
                                        style = AmountStyle.row,
                                        color = colors.ink
                                    )
                                }
                            }
                        }
                    }

                    if (matchedNeeds.isNotEmpty()) {
                        item {
                            SectionCountHeader("Wishlist Items", matchedNeeds.size)
                        }
                        items(matchedNeeds, key = { "need_${it.id}" }) { n ->
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onNeedClick)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Space.s),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Checklist, contentDescription = null, tint = colors.primary)
                                        Column {
                                            Text(n.name, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                            if (n.whereToGet.isNotBlank()) {
                                                Text(n.whereToGet, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                                            }
                                        }
                                    }
                                    n.expectedPricePaisa?.let { price ->
                                        Text(
                                            text = if (privacyMode) "Rs. ••••" else PkrFormatter.format(price),
                                            style = AmountStyle.small,
                                            color = colors.ink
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
private fun SectionCountHeader(title: String, count: Int) {
    val colors = HisaabTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Space.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = colors.ink
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary
        )
    }
}
