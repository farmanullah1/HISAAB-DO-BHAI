package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.finance.KarzCalculator
import com.example.core.finance.KarzPersonSummary
import com.example.data.model.DebtDirection
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.core.money.PkrFormatter
import com.example.data.model.KarzSummary
import com.example.ui.components.GlassEmptyState
import com.example.ui.components.FilterPillOption
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassFilterRow
import com.example.ui.components.GlassProgress
import com.example.ui.components.GlassTopBar
import com.example.ui.components.KarzSummaryCard
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.screens.debt.KarzPersonHistoryDialog
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class KarzFilterTab(val label: String) {
    OWES_YOU("Owes you"),
    YOU_OWE("You owe"),
    BY_PERSON("By Person"),
    SETTLED("Settled")
}

enum class KarzKindFilter(val label: String) {
    ALL("All"),
    MONEY("Cash"),
    ITEM_SERVICE("Item & Service")
}

@Composable
fun KarzScreen(
    summary: KarzSummary,
    debts: List<DebtWithDetails>,
    privacyMode: Boolean,
    onNavigateToAddGave: () -> Unit,
    onNavigateToAddTook: () -> Unit,
    onDebtSelected: (Long) -> Unit,
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val screenConfig = com.example.ui.theme.LocalScreenCustomization.current
    val initialTab = remember(screenConfig.karzDefaultView, screenConfig.karzDefaultDirection) {
        when {
            screenConfig.karzDefaultView == com.example.core.preferences.KarzViewPreset.BY_PERSON -> KarzFilterTab.BY_PERSON
            screenConfig.karzDefaultDirection == "I_TOOK" || screenConfig.karzDefaultDirection == "YOU_OWE" -> KarzFilterTab.YOU_OWE
            else -> KarzFilterTab.OWES_YOU
        }
    }
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var selectedKindFilter by remember { mutableStateOf(KarzKindFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchVisible by remember { mutableStateOf(false) }
    var selectedPersonKey by remember { mutableStateOf<String?>(null) }
    var selectedAgingBucket by remember { mutableStateOf(com.example.core.finance.KarzAgingBucket.ALL) }

    val agingSummary = remember(debts) {
        com.example.core.finance.KarzAgingCalculator.summarize(debts)
    }

    val filteredDebts = remember(debts, selectedTab, selectedKindFilter, searchQuery, selectedAgingBucket) {
        debts.filter { item ->
            val matchesTab = when (selectedTab) {
                KarzFilterTab.OWES_YOU -> item.debt.direction == DebtDirection.I_GAVE &&
                    (item.debt.status == DebtStatus.ACTIVE || item.debt.status == DebtStatus.PARTIALLY_PAID)
                KarzFilterTab.YOU_OWE -> item.debt.direction == DebtDirection.I_TOOK &&
                    (item.debt.status == DebtStatus.ACTIVE || item.debt.status == DebtStatus.PARTIALLY_PAID)
                KarzFilterTab.BY_PERSON -> true
                KarzFilterTab.SETTLED -> item.debt.status == DebtStatus.SETTLED || item.debt.status == DebtStatus.WRITTEN_OFF
            }

            val matchesKind = when (selectedKindFilter) {
                KarzKindFilter.ALL -> true
                KarzKindFilter.MONEY -> item.debt.kind == DebtKind.MONEY
                KarzKindFilter.ITEM_SERVICE -> item.debt.kind == DebtKind.ITEM_SERVICE
            }

            val matchesAging = if (selectedTab == KarzFilterTab.SETTLED || selectedAgingBucket == com.example.core.finance.KarzAgingBucket.ALL) {
                true
            } else {
                com.example.core.finance.KarzAgingCalculator.bucketFor(item) == selectedAgingBucket
            }

            val matchesSearch = if (searchQuery.isBlank()) true else {
                val q = searchQuery.trim().lowercase()
                item.debt.personName.lowercase().contains(q) ||
                    item.debt.description.lowercase().contains(q) ||
                    item.debt.itemDescription.lowercase().contains(q) ||
                    item.debt.phoneNumber.contains(q)
            }

            matchesTab && matchesKind && matchesAging && matchesSearch
        }
    }

    val allPeople = remember(debts) { KarzCalculator.groupByPerson(debts) }
    val filteredPeople = remember(allPeople, searchQuery, selectedKindFilter) {
        val kindFiltered = if (selectedKindFilter == KarzKindFilter.ALL) {
            debts
        } else {
            debts.filter {
                if (selectedKindFilter == KarzKindFilter.MONEY) it.debt.kind == DebtKind.MONEY
                else it.debt.kind == DebtKind.ITEM_SERVICE
            }
        }
        val grouped = KarzCalculator.groupByPerson(kindFiltered)
        if (searchQuery.isBlank()) grouped
        else {
            val q = searchQuery.trim().lowercase()
            grouped.filter { p ->
                p.displayName.lowercase().contains(q) || p.phoneNumber.contains(q)
            }
        }
    }
    val selectedPerson = remember(allPeople, selectedPersonKey) {
        selectedPersonKey?.let { key -> allPeople.find { it.personKey == key } }
    }
    val urgentDebt = remember(debts) {
        debts.firstOrNull { it.isOverdue } ?: debts.firstOrNull { it.isDueSoon }
    }

    val colors = HisaabTheme.colors
    if (!screenConfig.karzShowSettledSection && selectedTab == KarzFilterTab.SETTLED) {
        selectedTab = KarzFilterTab.OWES_YOU
    }
    val tabOptions = remember(debts, allPeople, screenConfig.karzShowSettledSection) {
        KarzFilterTab.entries
            .filter { screenConfig.karzShowSettledSection || it != KarzFilterTab.SETTLED }
            .map { tab ->
            val count = when (tab) {
                KarzFilterTab.OWES_YOU -> debts.count {
                    it.debt.direction == DebtDirection.I_GAVE &&
                        (it.debt.status == DebtStatus.ACTIVE || it.debt.status == DebtStatus.PARTIALLY_PAID)
                }
                KarzFilterTab.YOU_OWE -> debts.count {
                    it.debt.direction == DebtDirection.I_TOOK &&
                        (it.debt.status == DebtStatus.ACTIVE || it.debt.status == DebtStatus.PARTIALLY_PAID)
                }
                KarzFilterTab.BY_PERSON -> allPeople.size
                KarzFilterTab.SETTLED -> debts.count { it.debt.status == DebtStatus.SETTLED || it.debt.status == DebtStatus.WRITTEN_OFF }
            }
            FilterPillOption(
                value = tab,
                label = tab.label,
                count = count,
                testTag = "tab_${tab.name.lowercase()}"
            )
        }
    }

    val kindOptions = remember {
        KarzKindFilter.entries.map { kind ->
            FilterPillOption(
                value = kind,
                label = kind.label,
                testTag = "kind_filter_${kind.name.lowercase()}"
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GlassTopBar(
                title = "Loans & Debts",
                subtitle = "Cash loans & item/service credit",
                customizeStudioTab = "Screens",
                actions = {
                    IconButton(
                        onClick = { isSearchVisible = !isSearchVisible },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("karz_search_button")
                    ) {
                        Icon(
                            imageVector = if (isSearchVisible) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Search loans and debts",
                            tint = colors.ink
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth >= 600.dp
            val horizontalGutter = if (isWideScreen) 24.dp else Space.l
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("karz_screen_list"),
                contentPadding = PaddingValues(top = Space.s, bottom = Space.xxl),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                if (isSearchVisible) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search by person, item, or notes...", color = colors.inkSecondary) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = colors.inkSecondary)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(Sizes.minTouch)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = colors.inkSecondary)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(Radius.m),
                            colors = hisaabOutlinedTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalGutter)
                                .testTag("karz_search_input")
                        )
                    }
                }

                item {
                    Box(modifier = Modifier.padding(horizontal = horizontalGutter)) {
                        KarzSummaryCard(
                            summary = summary,
                            privacyMode = privacyMode,
                            onViewAll = { selectedTab = KarzFilterTab.OWES_YOU }
                        )
                    }
                }

                if (urgentDebt != null && (summary.overdueCount > 0 || summary.dueSoonCount > 0)) {
                    item {
                        val isOverdue = summary.overdueCount > 0
                        val bannerColor = if (isOverdue) colors.error else colors.warning
                        GlassCard(
                            onClick = { onDebtSelected(urgentDebt.debt.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalGutter)
                                .testTag("karz_urgent_reminder_banner"),
                            variant = GlassVariant.Card,
                            shape = RoundedCornerShape(Radius.l),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(bannerColor.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = bannerColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = buildString {
                                                if (summary.overdueCount > 0) append("${summary.overdueCount} overdue")
                                                if (summary.overdueCount > 0 && summary.dueSoonCount > 0) append(" · ")
                                                if (summary.dueSoonCount > 0) append("${summary.dueSoonCount} due within 7 days")
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = bannerColor
                                        )
                                        Text(
                                            text = "Tap to open ${urgentDebt.debt.personName} (${if (privacyMode) "••••" else PkrFormatter.formatPaisa(urgentDebt.outstandingPaisa)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalGutter),
                        horizontalArrangement = Arrangement.spacedBy(Space.s)
                    ) {
                        GlassButton(
                            onClick = onNavigateToAddGave,
                            modifier = Modifier.weight(1f),
                            variant = GlassButtonVariant.Primary,
                            testTag = "action_i_gave_karz",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.CallMade,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        ) {
                            Text(
                                text = "Money Lent",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        GlassButton(
                            onClick = onNavigateToAddTook,
                            modifier = Modifier.weight(1f),
                            variant = GlassButtonVariant.Quiet,
                            testTag = "action_i_took_karz",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.CallReceived,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        ) {
                            Text(
                                text = "Borrowed",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                item {
                    GlassFilterRow(
                        options = tabOptions,
                        selectedValue = selectedTab,
                        onSelect = { selectedTab = it },
                        contentPadding = PaddingValues(horizontal = horizontalGutter),
                        showResetPill = searchQuery.isNotBlank() || selectedKindFilter != KarzKindFilter.ALL,
                        onReset = {
                            searchQuery = ""
                            selectedKindFilter = KarzKindFilter.ALL
                        }
                    )
                }

                item {
                    GlassFilterRow(
                        options = kindOptions,
                        selectedValue = selectedKindFilter,
                        onSelect = { selectedKindFilter = it },
                        contentPadding = PaddingValues(horizontal = horizontalGutter)
                    )
                }

                if (selectedTab == KarzFilterTab.OWES_YOU || selectedTab == KarzFilterTab.YOU_OWE) {
                    item(key = "karz_aging_strip_item") {
                        com.example.ui.screens.debt.KarzAgingStrip(
                            summary = agingSummary,
                            selectedBucket = selectedAgingBucket,
                            onSelectBucket = { selectedAgingBucket = it },
                            horizontalGutter = PaddingValues(horizontal = horizontalGutter)
                        )
                    }
                }

                if (selectedTab == KarzFilterTab.BY_PERSON) {
                    if (filteredPeople.isEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(horizontal = horizontalGutter)) {
                                GlassEmptyState(
                                    icon = Icons.Default.Handshake,
                                    title = "No person records yet",
                                    description = "Grouped balances across loans and items appear here once you add your first Karz entry.",
                                    actionTitle = if (searchQuery.isNotBlank() || selectedKindFilter != KarzKindFilter.ALL) "Clear filters" else "+ Record Loan",
                                    onAction = {
                                        if (searchQuery.isNotBlank() || selectedKindFilter != KarzKindFilter.ALL) {
                                            searchQuery = ""
                                            selectedKindFilter = KarzKindFilter.ALL
                                        } else {
                                            onNavigateToAddGave()
                                        }
                                    },
                                    illustrationRes = if (searchQuery.isEmpty() && selectedKindFilter == KarzKindFilter.ALL) {
                                        com.example.R.drawable.img_empty_karz_gold
                                    } else {
                                        null
                                    }
                                )
                            }
                        }
                    } else {
                        items(
                            items = filteredPeople,
                            key = { "person_${it.personKey}" }
                        ) { person ->
                            KarzPersonCard(
                                person = person,
                                privacyMode = privacyMode,
                                onClick = { selectedPersonKey = person.personKey },
                                modifier = Modifier.padding(horizontal = horizontalGutter)
                            )
                        }
                    }
                } else if (filteredDebts.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = horizontalGutter)) {
                            GlassEmptyState(
                                icon = Icons.Default.Handshake,
                                title = when (selectedTab) {
                                    KarzFilterTab.OWES_YOU -> "No active receivables"
                                    KarzFilterTab.YOU_OWE -> "No active payables"
                                    KarzFilterTab.BY_PERSON -> "No person records yet"
                                    KarzFilterTab.SETTLED -> "No settled debts yet"
                                },
                                description = "Record money or items you lent or borrowed. Cash loans can sync to a wallet, while item loans stay reference-only.",
                                actionTitle = if (searchQuery.isNotBlank() || selectedKindFilter != KarzKindFilter.ALL) "Clear filters" else "+ Record Loan",
                                onAction = {
                                    if (searchQuery.isNotBlank() || selectedKindFilter != KarzKindFilter.ALL) {
                                        searchQuery = ""
                                        selectedKindFilter = KarzKindFilter.ALL
                                    } else {
                                        onNavigateToAddGave()
                                    }
                                },
                                illustrationRes = if (searchQuery.isEmpty() && selectedKindFilter == KarzKindFilter.ALL) {
                                    com.example.R.drawable.img_empty_karz_gold
                                } else {
                                    null
                                }
                            )
                        }
                    }
                } else {
                    items(
                        items = filteredDebts,
                        key = { it.debt.id }
                    ) { item ->
                        DebtCard(
                            item = item,
                            privacyMode = privacyMode,
                            onClick = { onDebtSelected(item.debt.id) },
                            modifier = Modifier.padding(horizontal = horizontalGutter)
                        )
                    }
                }
            }
        }
    }

    selectedPerson?.let { person ->
        KarzPersonHistoryDialog(
            person = person,
            privacyMode = privacyMode,
            onDismiss = { selectedPersonKey = null },
            onOpenDebt = { debtId -> onDebtSelected(debtId) },
            onAddNewRecord = { dir ->
                if (dir == DebtDirection.I_GAVE) onNavigateToAddGave() else onNavigateToAddTook()
            },
            onError = onError
        )
    }
}

@Composable
private fun KarzPersonCard(
    person: KarzPersonSummary,
    privacyMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val netColor = when {
        person.netBalancePaisa > 0L -> colors.income
        person.netBalancePaisa < 0L -> colors.expense
        else -> colors.inkSecondary
    }
    GlassCard(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("person_card_${person.personKey}"),
        variant = GlassVariant.Card,
        shape = RoundedCornerShape(Radius.l),
        contentPadding = PaddingValues(Space.l)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(netColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = person.displayName.firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = netColor
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = person.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${person.activeCount} active · ${person.settledCount} settled · ${person.totalEventsCount} events",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }

            if (person.overdueCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.error.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${person.overdueCount} Overdue",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.m))
                .background(glass.subtleFill)
                .border(0.75.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Net Position", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                Text(
                    text = when {
                        privacyMode -> "Rs. ••••••"
                        person.netBalancePaisa > 0L -> "+${PkrFormatter.formatPaisa(person.netBalancePaisa)} owed to you"
                        person.netBalancePaisa < 0L -> "-${PkrFormatter.formatPaisa(-person.netBalancePaisa)} you owe"
                        else -> "Settled (Rs. 0)"
                    },
                    style = AmountStyle.row,
                    color = netColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Receivable / Payable", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                Text(
                    text = if (privacyMode) "•••• / ••••" else "${PkrFormatter.formatPaisa(person.totalReceivablePaisa)} / ${PkrFormatter.formatPaisa(person.totalPayablePaisa)}",
                    style = AmountStyle.small,
                    color = colors.inkSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebtCard(
    item: DebtWithDetails,
    privacyMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val debt = item.debt
    val isGave = debt.direction == DebtDirection.I_GAVE
    val isItemService = debt.kind == DebtKind.ITEM_SERVICE
    val locale = Locale.getDefault()
    val dateFormatter = remember(locale) { SimpleDateFormat("MMM dd, yyyy", locale) }

    val statusBadgeColor = when {
        debt.status == DebtStatus.SETTLED -> colors.income
        debt.status == DebtStatus.WRITTEN_OFF -> colors.inkSecondary
        item.isOverdue -> colors.error
        item.isDueSoon -> colors.warning
        else -> colors.inkSecondary
    }

    val statusBadgeText = when {
        debt.status == DebtStatus.SETTLED -> "Settled"
        debt.status == DebtStatus.WRITTEN_OFF -> "Written Off"
        item.isOverdue -> "Overdue"
        item.isDueSoon -> "Due Soon"
        item.totalRepaidPaisa > 0 -> "Partially Paid"
        else -> "Active"
    }

    val progress = if (item.totalPrincipalPaisa > 0) {
        (item.totalRepaidPaisa.toFloat() / item.totalPrincipalPaisa.toFloat()).coerceIn(0f, 1f)
    } else 0f

    GlassCard(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("debt_card_${debt.id}"),
        variant = GlassVariant.Card,
        shape = RoundedCornerShape(Radius.l),
        contentPadding = PaddingValues(Space.l)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (isGave) colors.income.copy(alpha = 0.14f)
                            else colors.expense.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = debt.personName.firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isGave) colors.income else colors.expense
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = debt.personName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val secondaryText = when {
                        debt.phoneNumber.isNotBlank() -> debt.phoneNumber
                        debt.description.isNotBlank() -> debt.description
                        isItemService && debt.itemDescription.isNotBlank() -> debt.itemDescription
                        else -> ""
                    }
                    if (secondaryText.isNotBlank()) {
                        Text(
                            text = secondaryText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(
                        if (isGave) colors.income.copy(alpha = 0.14f)
                        else colors.expense.copy(alpha = 0.14f)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isGave) Icons.AutoMirrored.Filled.CallMade else Icons.AutoMirrored.Filled.CallReceived,
                        contentDescription = null,
                        tint = if (isGave) colors.income else colors.expense,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isGave) "Owes You" else "You Owe",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGave) colors.income else colors.expense,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Kind & Wallet-link clarity badges
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.s))
                    .background(if (isItemService) colors.accentContainer else colors.primaryContainer.copy(alpha = 0.7f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isItemService) Icons.Default.Inventory2 else Icons.Default.Payments,
                    contentDescription = null,
                    tint = if (isItemService) colors.ink else colors.onPrimaryContainer,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isItemService) "Item / Service" else "Cash Loan",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = if (isItemService) colors.ink else colors.onPrimaryContainer
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(Radius.s))
                    .background(glass.subtleFill)
                    .border(0.75.dp, glass.borderEdge, RoundedCornerShape(Radius.s))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = colors.inkSecondary,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = when {
                        isItemService -> "Ledger-only · No cash impact"
                        item.linkedAccountName != null -> "Wallet: ${item.linkedAccountName}"
                        else -> "Ledger-only"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isItemService) "Item / Service Loan" else "Outstanding Balance",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Text(
                    text = if (privacyMode) {
                        "Rs. ••••••"
                    } else if (isItemService) {
                        val breakdown = item.quantityBreakdown
                        val baseDesc = debt.itemDescription.ifBlank { debt.description.ifBlank { "Item / Service" } }
                        if (breakdown != null) {
                            val remStr = KarzCalculator.formatQuantity(breakdown.remainingQuantity)
                            val totStr = KarzCalculator.formatQuantity(breakdown.totalQuantity)
                            val unitPart = if (breakdown.unit.isNotBlank()) " ${breakdown.unit}" else ""
                            "$remStr of $totStr$unitPart $baseDesc left"
                        } else {
                            baseDesc
                        }
                    } else {
                        PkrFormatter.formatPaisa(item.outstandingPaisa)
                    },
                    style = if (isItemService) MaterialTheme.typography.titleMedium else AmountStyle.large,
                    color = if (isGave) colors.income else colors.expense,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (isItemService && !privacyMode) {
                    val estPaisa = debt.estimatedValuePaisa ?: item.totalPrincipalPaisa
                    Text(
                        text = "Est. value ${PkrFormatter.formatPaisa(estPaisa)} · Remaining ${PkrFormatter.formatPaisa(item.outstandingPaisa)}",
                        style = AmountStyle.small.copy(fontSize = 11.sp),
                        color = colors.inkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusBadgeColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = statusBadgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusBadgeColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (debt.dueDateEpochMs != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Due: ${dateFormatter.format(Date(debt.dueDateEpochMs))}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = colors.inkSecondary
                    )
                }
            }
        }

        if (debt.kind == DebtKind.MONEY) {
            Spacer(modifier = Modifier.height(12.dp))
            GlassProgress(
                progress = progress,
                indicatorColor = if (isGave) colors.income else colors.expense,
                height = 6.dp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (privacyMode) "Repaid: ••••••" else "Repaid: ${PkrFormatter.formatPaisa(item.totalRepaidPaisa)} (${(progress * 100).toInt()}%)",
                    style = AmountStyle.small.copy(fontSize = 11.sp),
                    color = colors.inkSecondary
                )
                Text(
                    text = if (privacyMode) "Total: ••••••" else "Total: ${PkrFormatter.formatPaisa(item.totalPrincipalPaisa)}",
                    style = AmountStyle.small.copy(fontSize = 11.sp),
                    color = colors.inkSecondary
                )
            }
        }
    }
}
