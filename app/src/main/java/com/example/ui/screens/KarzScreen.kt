package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DebtDirection
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.data.model.KarzSummary
import com.example.domain.Money
import com.example.ui.components.ClayEmptyState
import com.example.ui.components.FilterPillOption
import com.example.ui.components.HisaabFilterRow
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.KarzSummaryCard
import com.example.ui.components.hisaabOutlinedTextFieldColors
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
    SETTLED("Settled")
}

@Composable
fun KarzScreen(
    summary: KarzSummary,
    debts: List<DebtWithDetails>,
    privacyMode: Boolean,
    onNavigateToAddGave: () -> Unit,
    onNavigateToAddTook: () -> Unit,
    onDebtSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(KarzFilterTab.OWES_YOU) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchVisible by remember { mutableStateOf(false) }

    val filteredDebts = remember(debts, selectedTab, searchQuery) {
        debts.filter { item ->
            val matchesTab = when (selectedTab) {
                KarzFilterTab.OWES_YOU -> item.debt.direction == DebtDirection.I_GAVE &&
                    (item.debt.status == DebtStatus.ACTIVE || item.debt.status == DebtStatus.PARTIALLY_PAID)
                KarzFilterTab.YOU_OWE -> item.debt.direction == DebtDirection.I_TOOK &&
                    (item.debt.status == DebtStatus.ACTIVE || item.debt.status == DebtStatus.PARTIALLY_PAID)
                KarzFilterTab.SETTLED -> item.debt.status == DebtStatus.SETTLED || item.debt.status == DebtStatus.WRITTEN_OFF
            }

            val matchesSearch = if (searchQuery.isBlank()) true else {
                val q = searchQuery.trim().lowercase()
                item.debt.personName.lowercase().contains(q) ||
                    item.debt.description.lowercase().contains(q) ||
                    item.debt.phoneNumber.contains(q)
            }

            matchesTab && matchesSearch
        }
    }

    val colors = HisaabTheme.colors
    val tabOptions = remember(debts) {
        KarzFilterTab.entries.map { tab ->
            val count = when (tab) {
                KarzFilterTab.OWES_YOU -> debts.count {
                    it.debt.direction == DebtDirection.I_GAVE &&
                        (it.debt.status == DebtStatus.ACTIVE || it.debt.status == DebtStatus.PARTIALLY_PAID)
                }
                KarzFilterTab.YOU_OWE -> debts.count {
                    it.debt.direction == DebtDirection.I_TOOK &&
                        (it.debt.status == DebtStatus.ACTIVE || it.debt.status == DebtStatus.PARTIALLY_PAID)
                }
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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HisaabTopBar(
                title = "Loans & Debts",
                subtitle = "Lend & Borrow · Double-Entry Integrity",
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
                            placeholder = { Text("Search by person name or notes...", color = colors.inkSecondary) },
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

                // Summary Card
                item {
                    Box(modifier = Modifier.padding(horizontal = horizontalGutter)) {
                        KarzSummaryCard(
                            summary = summary,
                            privacyMode = privacyMode,
                            onViewAll = { selectedTab = KarzFilterTab.OWES_YOU }
                        )
                    }
                }

                // Two Prominent Actions
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalGutter),
                        horizontalArrangement = Arrangement.spacedBy(Space.s)
                    ) {
                        Button(
                            onClick = onNavigateToAddGave,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("action_i_gave_karz"),
                            shape = RoundedCornerShape(Radius.m),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CallMade,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Money Lent",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = onNavigateToAddTook,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("action_i_took_karz"),
                            shape = RoundedCornerShape(Radius.m),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = colors.ink
                            ),
                            border = BorderStroke(1.dp, colors.outline)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CallReceived,
                                contentDescription = null,
                                tint = colors.ink,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Borrowed",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Segmented Tabs: Owes you · You owe · Settled
                item {
                    HisaabFilterRow(
                        options = tabOptions,
                        selectedValue = selectedTab,
                        onSelect = { selectedTab = it },
                        contentPadding = PaddingValues(horizontal = horizontalGutter),
                        showResetPill = searchQuery.isNotBlank(),
                        onReset = { searchQuery = "" }
                    )
                }

                // Debt Records List
                if (filteredDebts.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = horizontalGutter)) {
                            ClayEmptyState(
                                icon = Icons.Default.Handshake,
                                title = when (selectedTab) {
                                    KarzFilterTab.OWES_YOU -> "No active receivables"
                                    KarzFilterTab.YOU_OWE -> "No active payables"
                                    KarzFilterTab.SETTLED -> "No settled debts yet"
                                },
                                description = "Record money you lent or borrowed. Every repayment and advance keeps an audit trail.",
                                actionTitle = if (searchQuery.isNotBlank()) "Clear search" else "+ Record Loan",
                                onAction = {
                                    if (searchQuery.isNotBlank()) searchQuery = "" else onNavigateToAddGave()
                                },
                                illustrationRes = if (searchQuery.isEmpty()) com.example.R.drawable.img_clay_karz_art else null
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
}

@Composable
fun DebtCard(
    item: DebtWithDetails,
    privacyMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val debt = item.debt
    val isGave = debt.direction == DebtDirection.I_GAVE
    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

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

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.l))
            .border(1.dp, colors.outline, RoundedCornerShape(Radius.l))
            .testTag("debt_card_${debt.id}"),
        color = colors.surfaceRaised,
        shape = RoundedCornerShape(Radius.l)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Space.l)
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
                        if (debt.phoneNumber.isNotBlank()) {
                            Text(
                                text = debt.phoneNumber,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        } else if (debt.description.isNotBlank()) {
                            Text(
                                text = debt.description,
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

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = if (debt.kind == DebtKind.ITEM_SERVICE) "Item / Service Loan" else "Outstanding Balance",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = if (privacyMode) "Rs. ••••••" else if (debt.kind == DebtKind.ITEM_SERVICE) {
                            if (debt.itemQuantity != null) "${debt.itemQuantity} ${debt.itemUnit} ${debt.itemDescription}".trim()
                            else debt.itemDescription.ifBlank { "Item Loan" }
                        } else Money.formatPkr(item.outstandingPaisa),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isGave) colors.income else colors.expense,
                        fontWeight = FontWeight.Bold
                    )
                }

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

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = if (isGave) colors.income else colors.expense,
                    trackColor = colors.surfaceSunken
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (privacyMode) "Repaid: ••••••" else "Repaid: ${Money.formatPkr(item.totalRepaidPaisa)} (${(progress * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = colors.inkSecondary
                    )
                    Text(
                        text = if (privacyMode) "Total: ••••••" else "Total: ${Money.formatPkr(item.totalPrincipalPaisa)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = colors.inkSecondary
                    )
                }
            }
        }
    }
}
