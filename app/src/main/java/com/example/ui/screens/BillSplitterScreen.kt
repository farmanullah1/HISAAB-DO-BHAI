package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.BillParticipantInput
import com.example.core.finance.BillSplitterCalculator
import com.example.core.finance.ComputedParticipantShare
import com.example.core.finance.SplitMode
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.domain.Money
import com.example.ui.components.ClayCard
import com.example.ui.components.FilterPillOption
import com.example.ui.components.HisaabFilterChip
import com.example.ui.components.HisaabFilterRow
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@Composable
fun BillSplitterScreen(
    accounts: List<AccountEntity>,
    expenseCategories: List<CategoryEntity>,
    initialTotalPaisa: Long? = null,
    initialPeopleCount: Int? = null,
    onSaveSplit: (
        title: String,
        shares: List<ComputedParticipantShare>,
        logMyShareAsExpense: Boolean,
        accountId: Long?,
        categoryId: Long?
    ) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors

    val prefillCount = (initialPeopleCount ?: 2).coerceIn(2, 12)
    var title by remember { mutableStateOf("") }
    var totalText by remember(initialTotalPaisa) {
        val text = initialTotalPaisa?.takeIf { it > 0L }?.let { p ->
            val whole = p / 100L
            val cents = (p % 100L).toInt()
            if (cents == 0) whole.toString() else "$whole.${cents.toString().padStart(2, '0')}"
        } ?: ""
        mutableStateOf(text)
    }
    var splitMode by remember { mutableStateOf(SplitMode.EQUAL) }
    var nextParticipantId by remember(prefillCount) { mutableLongStateOf((prefillCount + 1).toLong()) }
    var participants by remember(prefillCount) {
        mutableStateOf(
            buildList {
                add(BillParticipantInput(id = 1L, name = "You", isSelf = true))
                for (i in 2..prefillCount) {
                    add(BillParticipantInput(id = i.toLong(), name = "", isSelf = false))
                }
            }
        )
    }
    var customAmountTexts by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    var logMyShareAsExpense by remember { mutableStateOf(true) }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id) }
    var selectedCategoryId by remember(expenseCategories) {
        mutableStateOf(
            expenseCategories.firstOrNull { it.name.contains("Food", ignoreCase = true) }?.id
                ?: expenseCategories.firstOrNull()?.id
        )
    }
    var submitAttempted by remember { mutableStateOf(false) }

    val totalPaisa = Money.parsePaisa(totalText) ?: 0L
    val normalizedParticipants = remember(participants, customAmountTexts) {
        participants.map { p ->
            val customPaisa = Money.parsePaisa(customAmountTexts[p.id].orEmpty()) ?: 0L
            p.copy(customAmountPaisa = customPaisa)
        }
    }
    val validation = remember(totalPaisa, splitMode, normalizedParticipants) {
        BillSplitterCalculator.compute(totalPaisa, splitMode, normalizedParticipants)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            HisaabTopBar(
                title = "Bill Splitter",
                subtitle = "Split expenses & sync shares with Debts",
                onBack = onNavigateBack,
                backTestTag = "bill_splitter_back_button"
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = Sizes.maxFormWidth)
                    .imePadding()
                    .padding(horizontal = Space.l),
                contentPadding = PaddingValues(top = Space.m, bottom = Space.xxl),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                item {
                    ClayCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "BILL DETAILS",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        Spacer(Modifier.height(Space.s))

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Bill description (e.g. Dinner or Utility)") },
                            singleLine = true,
                            shape = RoundedCornerShape(Radius.m),
                            colors = hisaabOutlinedTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("split_bill_title_input")
                        )

                        Spacer(Modifier.height(Space.m))

                        OutlinedTextField(
                            value = totalText,
                            onValueChange = { input ->
                                if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                    totalText = input
                                }
                            },
                            label = { Text("Total Bill Amount (PKR) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = submitAttempted && validation.totalError != null,
                            singleLine = true,
                            shape = RoundedCornerShape(Radius.m),
                            colors = hisaabOutlinedTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("split_bill_total_input")
                        )
                        if (submitAttempted) {
                            InlineErrorText(validation.totalError)
                        }

                        Spacer(Modifier.height(Space.m))

                        HisaabFilterRow(
                            options = listOf(
                                FilterPillOption(SplitMode.EQUAL, "Equal Split", testTag = "split_mode_equal"),
                                FilterPillOption(SplitMode.CUSTOM, "Custom Shares", testTag = "split_mode_custom")
                            ),
                            selectedValue = splitMode,
                            onSelect = { splitMode = it },
                            contentPadding = PaddingValues(0.dp)
                        )
                    }
                }

                item {
                    ClayCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PARTICIPANTS (${participants.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(Space.s))
                            OutlinedButton(
                                onClick = {
                                    val id = nextParticipantId++
                                    participants = participants + BillParticipantInput(id = id, name = "")
                                },
                                shape = RoundedCornerShape(Radius.pill),
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .testTag("add_participant_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Person", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        if (submitAttempted || (splitMode == SplitMode.CUSTOM && totalPaisa > 0L)) {
                            InlineErrorText(validation.participantsError)
                        }

                        if (splitMode == SplitMode.CUSTOM && totalPaisa > 0L) {
                            Spacer(Modifier.height(Space.xs))
                            val diff = validation.unallocatedPaisa
                            val statusText = when {
                                diff == 0L -> "All ${PkrFormatter.format(totalPaisa)} allocated"
                                diff > 0L -> "Remaining to assign: ${PkrFormatter.format(diff)}"
                                else -> "Over-allocated by ${PkrFormatter.format(-diff)}"
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (diff == 0L) colors.income else colors.warning
                            )
                        }

                        Spacer(Modifier.height(Space.m))

                        Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
                            participants.forEachIndexed { idx, p ->
                                val computedShare = validation.shares.find { it.id == p.id }?.sharePaisa ?: 0L
                                Surface(
                                    shape = RoundedCornerShape(Radius.m),
                                    color = HisaabTheme.glass.subtleFill,
                                    border = BorderStroke(1.dp, HisaabTheme.glass.borderEdge),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(Space.m)) {
                                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                            val stackCustomShare = splitMode == SplitMode.CUSTOM && maxWidth < 300.dp
                                            if (stackCustomShare) {
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalArrangement = Arrangement.spacedBy(Space.s)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(Space.s)
                                                    ) {
                                                        OutlinedTextField(
                                                            value = p.name,
                                                            onValueChange = { updated ->
                                                                participants = participants.map {
                                                                    if (it.id == p.id) it.copy(name = updated) else it
                                                                }
                                                            },
                                                            label = { Text(if (p.isSelf) "You" else "Friend $idx") },
                                                            singleLine = true,
                                                            shape = RoundedCornerShape(Radius.s),
                                                            colors = hisaabOutlinedTextFieldColors(),
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (!p.isSelf && participants.size > 2) {
                                                            IconButton(
                                                                onClick = {
                                                                    participants = participants.filterNot { it.id == p.id }
                                                                    customAmountTexts = customAmountTexts - p.id
                                                                },
                                                                modifier = Modifier.size(Sizes.minTouch)
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.DeleteOutline,
                                                                    contentDescription = "Remove participant",
                                                                    tint = colors.inkSecondary
                                                                )
                                                            }
                                                        }
                                                    }
                                                    OutlinedTextField(
                                                        value = customAmountTexts[p.id] ?: "",
                                                        onValueChange = { input ->
                                                            if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                                                customAmountTexts = customAmountTexts + (p.id to input)
                                                            }
                                                        },
                                                        label = { Text("Custom Share (PKR)") },
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                        singleLine = true,
                                                        shape = RoundedCornerShape(Radius.s),
                                                        colors = hisaabOutlinedTextFieldColors(),
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            } else {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                                                ) {
                                                    OutlinedTextField(
                                                        value = p.name,
                                                        onValueChange = { updated ->
                                                            participants = participants.map {
                                                                if (it.id == p.id) it.copy(name = updated) else it
                                                            }
                                                        },
                                                        label = { Text(if (p.isSelf) "You" else "Friend $idx") },
                                                        singleLine = true,
                                                        shape = RoundedCornerShape(Radius.s),
                                                        colors = hisaabOutlinedTextFieldColors(),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (splitMode == SplitMode.CUSTOM) {
                                                        OutlinedTextField(
                                                            value = customAmountTexts[p.id] ?: "",
                                                            onValueChange = { input ->
                                                                if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                                                    customAmountTexts = customAmountTexts + (p.id to input)
                                                                }
                                                            },
                                                            label = { Text("Share") },
                                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                            singleLine = true,
                                                            shape = RoundedCornerShape(Radius.s),
                                                            colors = hisaabOutlinedTextFieldColors(),
                                                            modifier = Modifier.weight(0.7f)
                                                        )
                                                    } else {
                                                        Text(
                                                            text = PkrFormatter.format(computedShare),
                                                            style = AmountStyle.small,
                                                            color = colors.primary
                                                        )
                                                    }
                                                    if (!p.isSelf && participants.size > 2) {
                                                        IconButton(
                                                            onClick = {
                                                                participants = participants.filterNot { it.id == p.id }
                                                                customAmountTexts = customAmountTexts - p.id
                                                            },
                                                            modifier = Modifier.size(Sizes.minTouch)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.DeleteOutline,
                                                                contentDescription = "Remove participant",
                                                                tint = colors.inkSecondary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (!p.isSelf) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = !p.markPaidAlready,
                                                    onCheckedChange = { createDebt ->
                                                        participants = participants.map {
                                                            if (it.id == p.id) it.copy(markPaidAlready = !createDebt) else it
                                                        }
                                                    },
                                                    colors = CheckboxDefaults.colors(
                                                        checkedColor = colors.primary,
                                                        uncheckedColor = colors.inkSecondary,
                                                        checkmarkColor = colors.onPrimary
                                                    )
                                                )
                                                Text(
                                                    text = if (p.markPaidAlready) "Already settled (no debt)" else "Add to Debts (owes you)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.inkSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    ClayCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Log my share as Expense",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink
                                )
                                Text(
                                    text = "Deducts your portion from selected wallet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Switch(
                                checked = logMyShareAsExpense,
                                onCheckedChange = { logMyShareAsExpense = it },
                                colors = hisaabSwitchColors()
                            )
                        }

                        if (logMyShareAsExpense && accounts.isNotEmpty()) {
                            Spacer(Modifier.height(Space.m))
                            Text("Pay From Account", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                            Spacer(Modifier.height(Space.xs))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                                items(accounts, key = { it.id }) { acc ->
                                    HisaabFilterChip(
                                        label = acc.name,
                                        selected = selectedAccountId == acc.id,
                                        onClick = { selectedAccountId = acc.id }
                                    )
                                }
                            }
                        }

                        if (logMyShareAsExpense && expenseCategories.isNotEmpty()) {
                            Spacer(Modifier.height(Space.s))
                            Text("Expense Category", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                            Spacer(Modifier.height(Space.xs))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                                items(expenseCategories.take(6), key = { it.id }) { cat ->
                                    HisaabFilterChip(
                                        label = cat.name,
                                        selected = selectedCategoryId == cat.id,
                                        onClick = { selectedCategoryId = cat.id }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            submitAttempted = true
                            if (validation.isValid) {
                                onSaveSplit(
                                    title,
                                    validation.shares,
                                    logMyShareAsExpense,
                                    selectedAccountId,
                                    selectedCategoryId
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        shape = RoundedCornerShape(Radius.m),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("confirm_bill_split_button")
                    ) {
                        Text(
                            text = "Confirm & Sync Split",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
