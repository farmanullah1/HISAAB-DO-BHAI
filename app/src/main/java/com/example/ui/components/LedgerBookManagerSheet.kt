package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.core.graphics.toColorInt
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.BudgetCycleCalculator
import com.example.core.finance.LedgerBookSummaryCalculator
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.LedgerBookEntity
import com.example.data.model.TransactionEntity
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

private val BookIconPresets: List<Pair<String, ImageVector>> = listOf(
    "wallet" to Icons.Default.AccountBalanceWallet,
    "home" to Icons.Default.Home,
    "shop" to Icons.Default.Storefront,
    "work" to Icons.Default.Work
)

private val BookColorPresets: List<String> = listOf(
    "#176B4B", "#0F766E", "#1D4ED8", "#B45309", "#9333EA", "#BE123C"
)

fun ledgerBookIcon(iconKey: String): ImageVector =
    BookIconPresets.firstOrNull { it.first == iconKey }?.second ?: Icons.Default.AccountBalanceWallet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerBookManagerSheet(
    allBooks: List<LedgerBookEntity>,
    activeLedgerId: Long,
    transactions: List<TransactionEntity>,
    budgetCycleStartDay: Int,
    privacyMode: Boolean,
    onSelectBook: (Long) -> Unit,
    onCreateBook: (name: String, iconKey: String, colorHex: String) -> Unit,
    onUpdateBook: (book: LedgerBookEntity, name: String, iconKey: String, colorHex: String) -> Unit,
    onArchiveBook: (book: LedgerBookEntity, archived: Boolean) -> Unit,
    onDismiss: () -> Unit,
    accounts: List<AccountEntity> = emptyList(),
    onMoveAccountsToLedger: ((accountIds: Set<Long>, targetLedgerId: Long, targetBookName: String) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val cycleWindow = remember(budgetCycleStartDay) {
        BudgetCycleCalculator.currentCycle(startDayOfMonth = budgetCycleStartDay)
    }
    val summaries = remember(allBooks, transactions, cycleWindow) {
        LedgerBookSummaryCalculator.summarizeByBook(
            books = allBooks,
            transactions = transactions,
            cycleStartEpochMs = cycleWindow.startEpochMs,
            cycleEndEpochMs = cycleWindow.endEpochMs
        )
    }

    var editingBook by remember { mutableStateOf<LedgerBookEntity?>(null) }
    var creatingNew by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf("") }
    var draftIcon by remember { mutableStateOf("wallet") }
    var draftColor by remember { mutableStateOf("#176B4B") }
    var showMoveWalletsDialog by remember { mutableStateOf(false) }

    val activeBooks = remember(allBooks) { allBooks.filter { !it.archived } }
    val activeBooksCount = activeBooks.size

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glass.sheetFill,
        scrimColor = colors.ink.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.l)
                .padding(bottom = Space.xxl)
                .testTag("ledger_book_manager_sheet"),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manage Books",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = "Cycle: ${cycleWindow.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
                TextButton(
                    onClick = {
                        editingBook = null
                        creatingNew = true
                        draftName = ""
                        draftIcon = "home"
                        draftColor = BookColorPresets.first()
                    },
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("book_manager_new_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }

            if (onMoveAccountsToLedger != null && accounts.isNotEmpty() && activeBooks.size >= 2) {
                GlassButton(
                    onClick = { showMoveWalletsDialog = true },
                    variant = GlassButtonVariant.Tonal,
                    testTag = "book_manager_move_wallets_button",
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Move Wallets Between Books")
                }
            }

            if (creatingNew || editingBook != null) {
                Surface(
                    shape = RoundedCornerShape(Radius.l),
                    color = glass.subtleFill,
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(Space.m),
                        verticalArrangement = Arrangement.spacedBy(Space.s)
                    ) {
                        Text(
                            text = if (editingBook != null) "Edit Book" else "Create Ledger Book",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        OutlinedTextField(
                            value = draftName,
                            onValueChange = { draftName = it.take(32) },
                            label = { Text("Book name (e.g. Shop, Household)") },
                            singleLine = true,
                            colors = hisaabOutlinedTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("book_manager_name_input")
                        )
                        Text("Icon", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                            BookIconPresets.forEach { (key, icon) ->
                                val selected = draftIcon == key
                                Surface(
                                    shape = RoundedCornerShape(Radius.m),
                                    color = if (selected) colors.primaryContainer else glass.chromeFill,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) colors.primary else glass.borderEdge
                                    ),
                                    modifier = Modifier
                                        .size(Sizes.minTouch)
                                        .clip(RoundedCornerShape(Radius.m))
                                        .clickable { draftIcon = key }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = key,
                                            tint = if (selected) colors.primary else colors.inkSecondary
                                        )
                                    }
                                }
                            }
                        }
                        Text("Color", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                            BookColorPresets.forEach { hex ->
                                val parsed = runCatching { Color(hex.toColorInt()) }
                                    .getOrDefault(colors.primary)
                                val selected = draftColor.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(Sizes.minTouch)
                                        .clip(CircleShape)
                                        .clickable { draftColor = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(parsed)
                                            .border(
                                                width = if (selected) 2.dp else 0.dp,
                                                color = if (selected) colors.ink else Color.Transparent,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = "Selected color",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    creatingNew = false
                                    editingBook = null
                                },
                                modifier = Modifier.heightIn(min = Sizes.minTouch)
                            ) { Text("Cancel") }
                            Spacer(Modifier.width(Space.s))
                            GlassButton(
                                onClick = {
                                    val clean = draftName.trim()
                                    if (clean.isEmpty()) return@GlassButton
                                    val target = editingBook
                                    if (target != null) {
                                        onUpdateBook(target, clean, draftIcon, draftColor)
                                    } else {
                                        onCreateBook(clean, draftIcon, draftColor)
                                    }
                                    creatingNew = false
                                    editingBook = null
                                },
                                enabled = draftName.trim().isNotEmpty(),
                                variant = GlassButtonVariant.Primary,
                                modifier = Modifier.testTag("book_manager_save_button")
                            ) { Text("Save") }
                        }
                    }
                }
            }

            allBooks.forEach { book ->
                val summary = summaries[book.id]
                val bookColor = runCatching { Color(book.colorHex.toColorInt()) }
                    .getOrDefault(colors.primary)
                val isSelected = book.id == activeLedgerId && !book.archived
                val canArchive = !book.isDefault && (book.archived || activeBooksCount > 1)

                Surface(
                    shape = RoundedCornerShape(Radius.l),
                    color = if (isSelected) colors.primaryContainer.copy(alpha = 0.6f) else glass.subtleFill,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) colors.primary else glass.borderEdge
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("book_manager_row_${book.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(Space.m),
                        verticalArrangement = Arrangement.spacedBy(Space.s)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.s)
                        ) {
                            GlassIconMedallion(
                                icon = ledgerBookIcon(book.iconKey),
                                tint = bookColor,
                                size = 40.dp
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .clickable(enabled = !book.archived) {
                                        onSelectBook(book.id)
                                        onDismiss()
                                    },
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = buildString {
                                        append(book.name)
                                        if (book.archived) append(" (Archived)")
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (book.archived) colors.inkSecondary else colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isSelected) "Active Book" else "${summary?.transactionCount ?: 0} txns this cycle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) colors.primary else colors.inkSecondary
                                )
                            }
                            IconButton(
                                onClick = {
                                    creatingNew = false
                                    editingBook = book
                                    draftName = book.name
                                    draftIcon = book.iconKey
                                    draftColor = book.colorHex
                                },
                                modifier = Modifier
                                    .size(Sizes.minTouch)
                                    .testTag("book_manager_edit_${book.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit ${book.name}", tint = colors.ink)
                            }
                            if (canArchive) {
                                IconButton(
                                    onClick = { onArchiveBook(book, !book.archived) },
                                    modifier = Modifier
                                        .size(Sizes.minTouch)
                                        .testTag("book_manager_archive_${book.id}")
                                ) {
                                    Icon(
                                        imageVector = if (book.archived) Icons.Default.Unarchive else Icons.Default.Archive,
                                        contentDescription = if (book.archived) "Restore ${book.name}" else "Archive ${book.name}",
                                        tint = colors.inkSecondary
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = glass.borderEdge)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            BookMiniStat("In", summary?.incomePaisa ?: 0L, colors.income, privacyMode)
                            BookMiniStat("Out", summary?.expensePaisa ?: 0L, colors.expense, privacyMode)
                            val net = summary?.netPaisa ?: 0L
                            BookMiniStat("Net", net, if (net >= 0L) colors.income else colors.expense, privacyMode)
                        }
                    }
                }
            }
        }
    }

    if (showMoveWalletsDialog && onMoveAccountsToLedger != null) {
        var selectedAccountIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
        var targetBookId by remember {
            mutableStateOf(activeBooks.firstOrNull { it.id != activeLedgerId }?.id ?: activeBooks.firstOrNull()?.id ?: 1L)
        }
        val targetBook = activeBooks.firstOrNull { it.id == targetBookId }
        GlassDialog(
            onDismissRequest = { showMoveWalletsDialog = false },
            title = "Move Wallets to Book",
            actions = {
                TextButton(
                    onClick = { showMoveWalletsDialog = false },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
                GlassButton(
                    onClick = {
                        val book = targetBook ?: return@GlassButton
                        onMoveAccountsToLedger(selectedAccountIds, book.id, book.name)
                        showMoveWalletsDialog = false
                    },
                    enabled = selectedAccountIds.isNotEmpty() && targetBook != null,
                    variant = GlassButtonVariant.Primary,
                    testTag = "book_manager_confirm_move_wallets"
                ) {
                    Text("Move (${selectedAccountIds.size})")
                }
            }
        ) {
            Text(
                text = "Select wallets to reassign:",
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                accounts.forEach { acc ->
                    val checked = acc.id in selectedAccountIds
                    val currentBookName = allBooks.firstOrNull { it.id == acc.ledgerId }?.name ?: "Personal"
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = if (checked) colors.primaryContainer.copy(alpha = 0.7f) else glass.subtleFill,
                        border = BorderStroke(1.dp, if (checked) colors.primary else glass.borderEdge),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.m))
                            .clickable {
                                selectedAccountIds = if (checked) selectedAccountIds - acc.id else selectedAccountIds + acc.id
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Space.m, vertical = Space.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.ink)
                                Text("Currently in $currentBookName", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                            }
                            if (checked) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = colors.primary)
                            }
                        }
                    }
                }
            }
            Text(
                text = "Destination book:",
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkSecondary
            )
            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                activeBooks.forEach { book ->
                    val selected = targetBookId == book.id
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = if (selected) colors.accent.copy(alpha = 0.18f) else glass.subtleFill,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.accent else glass.borderEdge),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.m))
                            .clickable { targetBookId = book.id }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Space.m, vertical = Space.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.s)
                        ) {
                            Icon(ledgerBookIcon(book.iconKey), contentDescription = null, tint = colors.ink, modifier = Modifier.size(18.dp))
                            Text(book.name, style = MaterialTheme.typography.bodyMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = colors.ink, modifier = Modifier.weight(1f))
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Target book", tint = colors.accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookMiniStat(label: String, amountPaisa: Long, tone: Color, privacyMode: Boolean) {
    val colors = HisaabTheme.colors
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
        Text(
            text = if (privacyMode) "Rs. •••" else PkrFormatter.format(amountPaisa),
            style = AmountStyle.small,
            fontWeight = FontWeight.SemiBold,
            color = tone
        )
    }
}
