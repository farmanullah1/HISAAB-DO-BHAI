package com.example.ui.screens.addtransaction

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.core.graphics.toColorInt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.finance.CategorySuggestionEngine
import com.example.core.finance.TransactionTagCodec
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.model.TxnTemplateEntity
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.HisaabFilterChip
import com.example.ui.components.InlineErrorText
import com.example.ui.components.LocalHaptics
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.text.SimpleDateFormat
import java.util.Date

@Composable
internal fun TransactionTypeSegmentedBar(
    selectedType: TransactionType,
    onSelectType: (TransactionType) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.pill))
            .background(glass.subtleFill)
            .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.pill))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER).forEach { type ->
            val isSelected = selectedType == type
            val label = when (type) {
                TransactionType.EXPENSE -> "Expense"
                TransactionType.INCOME -> "Income"
                TransactionType.TRANSFER -> "Transfer"
                else -> ""
            }
            val activeBg = when (type) {
                TransactionType.EXPENSE -> colors.expense.copy(alpha = 0.16f)
                TransactionType.INCOME -> colors.income.copy(alpha = 0.16f)
                else -> colors.primaryContainer
            }
            val activeColor = when (type) {
                TransactionType.EXPENSE -> colors.expense
                TransactionType.INCOME -> colors.income
                else -> colors.primary
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(if (isSelected) activeBg else Color.Transparent)
                    .then(if (isSelected) Modifier.border(1.dp, activeColor.copy(alpha = 0.5f), RoundedCornerShape(Radius.pill)) else Modifier)
                    .clickable { onSelectType(type) }
                    .padding(vertical = 10.dp)
                    .testTag("tab_${type.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isSelected) activeColor else colors.inkSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SavedTemplatesStrip(
    templates: List<TxnTemplateEntity>,
    onApplyTemplate: (TxnTemplateEntity) -> Unit,
    onArchiveTemplate: (TxnTemplateEntity) -> Unit
) {
    val colors = HisaabTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "SAVED TEMPLATES (LONG-PRESS TO ARCHIVE)",
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            templates.forEach { tpl ->
                Surface(
                    shape = RoundedCornerShape(Radius.pill),
                    color = colors.primaryContainer,
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .combinedClickable(
                            onClick = { onApplyTemplate(tpl) },
                            onLongClick = { onArchiveTemplate(tpl) }
                        )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = tpl.label + (tpl.amountPaisa?.let { " · Rs. ${it / 100}" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onPrimaryContainer
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
internal fun AmountHeroAndQuickActions(
    state: AddTransactionStateHolder,
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    showSaveTemplateAction: Boolean,
    onOpenSaveTemplate: () -> Unit
) {
    val colors = HisaabTheme.colors
    GlassCard(
        variant = GlassVariant.Card,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = when (state.selectedType) {
                    TransactionType.EXPENSE -> "EXPENSE AMOUNT"
                    TransactionType.INCOME -> "INCOME AMOUNT"
                    TransactionType.TRANSFER -> "TRANSFER AMOUNT"
                    else -> "AMOUNT (PKR)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            val displayAmountText = if (state.keypadBuffer.isEmpty()) "0.00" else state.keypadBuffer
            Text(
                text = "Rs. $displayAmountText",
                style = AmountStyle.hero,
                color = when (state.selectedType) {
                    TransactionType.EXPENSE -> colors.expense
                    TransactionType.INCOME -> colors.income
                    TransactionType.TRANSFER -> colors.transfer
                    else -> colors.ink
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("live_amount_display")
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    if (!state.isEditMode && state.selectedType == TransactionType.EXPENSE) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickPresetChip(label = "Coffee / Tea · Rs 150") {
                state.keypadBuffer = "150"
                state.note = "Tea & Snacks"
                expenseCategories.firstOrNull { it.name.contains("Food", ignoreCase = true) }?.id?.let {
                    state.selectedCategoryId = it
                }
            }
            QuickPresetChip(label = "Fuel · Rs 1,000") {
                state.keypadBuffer = "1000"
                state.note = "Fuel / Commute"
                expenseCategories.firstOrNull { it.name.contains("Fuel", ignoreCase = true) || it.name.contains("Transport", ignoreCase = true) }?.id?.let {
                    state.selectedCategoryId = it
                }
            }
            QuickPresetChip(label = "Groceries · Rs 2,500") {
                state.keypadBuffer = "2500"
                state.note = "Daily Groceries"
                expenseCategories.firstOrNull { it.name.contains("Groceries", ignoreCase = true) }?.id?.let {
                    state.selectedCategoryId = it
                }
            }
            QuickPresetChip(label = "Charity · Rs 200") {
                state.keypadBuffer = "200"
                state.note = "Charity / Sadqah"
                expenseCategories.firstOrNull { it.name.contains("Other", ignoreCase = true) || it.name.contains("Charity", ignoreCase = true) }?.id?.let {
                    state.selectedCategoryId = it
                }
            }
        }
    } else if (!state.isEditMode && state.selectedType == TransactionType.INCOME) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickPresetChip(label = "Salary · Rs 100K") {
                state.keypadBuffer = "100000"
                state.note = "Monthly Salary"
                incomeCategories.firstOrNull { it.name.contains("Salary", ignoreCase = true) }?.id?.let {
                    state.selectedCategoryId = it
                }
            }
            QuickPresetChip(label = "Freelance · Rs 25K") {
                state.keypadBuffer = "25000"
                state.note = "Freelance Project"
                incomeCategories.firstOrNull { it.name.contains("Freelance", ignoreCase = true) }?.id?.let {
                    state.selectedCategoryId = it
                }
            }
            QuickPresetChip(label = "Gift · Rs 5,000") {
                state.keypadBuffer = "5000"
                state.note = "Gift Received"
                incomeCategories.firstOrNull { it.name.contains("Gift", ignoreCase = true) }?.id?.let {
                    state.selectedCategoryId = it
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(100, 500, 1000, 5000).forEach { bump ->
            Box(
                modifier = Modifier
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(colors.surfaceRaised)
                    .border(1.dp, colors.outline, RoundedCornerShape(Radius.pill))
                    .clickable {
                        val current = state.keypadBuffer.toLongOrNull() ?: 0L
                        state.keypadBuffer = (current + bump).toString()
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+$bump",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.ink
                )
            }
        }
        Box(
            modifier = Modifier
                .heightIn(min = Sizes.minTouch)
                .clip(RoundedCornerShape(Radius.pill))
                .background(colors.surfaceRaised)
                .border(1.dp, colors.outline, RoundedCornerShape(Radius.pill))
                .clickable { state.keypadBuffer = "" }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Clear",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = colors.inkSecondary
            )
        }
        if (showSaveTemplateAction) {
            Box(
                modifier = Modifier
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(colors.primaryContainer)
                    .border(1.dp, colors.primary.copy(alpha = 0.4f), RoundedCornerShape(Radius.pill))
                    .clickable(onClick = onOpenSaveTemplate)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+ Save Template",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onPrimaryContainer
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccountAndCategorySection(
    state: AddTransactionStateHolder,
    accounts: List<AccountEntity>,
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    priorTransactions: List<TransactionItem>
) {
    val colors = HisaabTheme.colors

    when (state.selectedType) {
        TransactionType.EXPENSE -> AccountChipGroup(
            title = "Pay From Account",
            accounts = accounts,
            selectedAccountId = state.selectedFromAccountId,
            onAccountSelected = { state.selectedFromAccountId = it }
        )
        TransactionType.INCOME -> AccountChipGroup(
            title = "Deposit To Account",
            accounts = accounts,
            selectedAccountId = state.selectedToAccountId,
            onAccountSelected = { state.selectedToAccountId = it }
        )
        TransactionType.TRANSFER -> {
            AccountChipGroup(
                title = "From Account",
                accounts = accounts,
                selectedAccountId = state.selectedFromAccountId,
                onAccountSelected = { state.selectedFromAccountId = it }
            )
            Spacer(modifier = Modifier.height(12.dp))
            AccountChipGroup(
                title = "To Account (Must be different)",
                accounts = accounts,
                selectedAccountId = state.selectedToAccountId,
                onAccountSelected = { state.selectedToAccountId = it }
            )
        }
        else -> {}
    }

    if (state.selectedType != TransactionType.TRANSFER) {
        Spacer(modifier = Modifier.height(16.dp))
        val categories = if (state.selectedType == TransactionType.EXPENSE) expenseCategories else incomeCategories
        val suggestions = remember(state.note, state.selectedType, categories, priorTransactions) {
            CategorySuggestionEngine.suggest(
                noteOrMerchant = state.note,
                type = state.selectedType,
                categories = categories,
                priorTransactions = priorTransactions,
                maxSuggestions = 3
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            if (suggestions.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Suggested (local rules)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    suggestions.forEach { suggestion ->
                        GlassFilterChip(
                            label = "${suggestion.category.name} · ${if (suggestion.isFromHistory) "History" else "Rule"}",
                            selected = state.selectedCategoryId == suggestion.category.id,
                            onClick = { state.selectedCategoryId = suggestion.category.id },
                            modifier = Modifier.testTag("suggested_category_chip_${suggestion.category.id}")
                        )
                    }
                }
            }

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = state.selectedCategoryId == cat.id
                    val catColor = remember(cat.colorHex, colors.ink) {
                        runCatching { Color(cat.colorHex.toColorInt()) }
                            .getOrDefault(colors.ink)
                    }

                    Row(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(if (isSelected) colors.primaryContainer else colors.surface)
                            .border(
                                1.dp,
                                if (isSelected) colors.primary else colors.outline,
                                RoundedCornerShape(Radius.pill)
                            )
                            .clickable { state.selectedCategoryId = cat.id }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("category_chip_${cat.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = CategoryIconHelper.getIcon(cat.iconKey),
                            contentDescription = cat.name,
                            tint = if (isSelected) colors.primary else catColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) colors.onPrimaryContainer else colors.ink
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DateReceiptNoteTagsSection(
    state: AddTransactionStateHolder,
    dateFormatter: SimpleDateFormat,
    onPickDate: () -> Unit,
    onPickReceiptPhoto: () -> Unit,
    autoFocusNote: Boolean = false,
    showReceiptsSection: Boolean = true,
    showTagsSection: Boolean = true
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val focusManager = LocalFocusManager.current
    val haptics = LocalHaptics.current
    val noteFocusRequester = remember { FocusRequester() }
    LaunchedEffect(autoFocusNote) {
        if (autoFocusNote) {
            runCatching { noteFocusRequester.requestFocus() }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.minTouch)
            .clip(RoundedCornerShape(12.dp))
            .background(glass.subtleFill)
            .border(1.dp, glass.borderEdge, RoundedCornerShape(12.dp))
            .clickable(onClick = onPickDate)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("date_picker_row"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.CalendarToday,
                contentDescription = "Calendar icon",
                tint = colors.inkSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = dateFormatter.format(Date(state.selectedDateEpochMs)),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink
            )
        }
        Text(
            text = "Change",
            style = MaterialTheme.typography.labelSmall,
            color = colors.primary
        )
    }

    if (showReceiptsSection) {
        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(12.dp))
                    .background(glass.subtleFill)
                    .border(1.dp, glass.borderEdge, RoundedCornerShape(12.dp))
                    .clickable(enabled = state.receiptFilePaths.size < 5, onClick = onPickReceiptPhoto)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("attach_receipt_button"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "Attach receipt",
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (state.receiptFilePaths.isEmpty()) {
                            "Attach Receipt Photos (Local)"
                        } else {
                            "${state.receiptFilePaths.size}/5 Receipt${if (state.receiptFilePaths.size > 1) "s" else ""} Attached"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink
                    )
                }
                Text(
                    text = if (state.receiptFilePaths.size < 5) "+ Photo" else "Max 5",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.receiptFilePaths.size < 5) colors.primary else colors.inkSecondary
                )
            }

            if (state.receiptFilePaths.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.receiptFilePaths.forEachIndexed { idx, path ->
                        Row(
                            modifier = Modifier
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(colors.primaryContainer)
                                .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(Radius.pill))
                                .padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Receipt ${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPrimaryContainer,
                                fontWeight = FontWeight.Medium
                            )
                            IconButton(
                                onClick = { state.removeReceiptPath(path) },
                                modifier = Modifier
                                    .size(Sizes.minTouch)
                                    .testTag("remove_receipt_$idx")
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove receipt ${idx + 1}",
                                    tint = colors.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    OutlinedTextField(
        value = state.note,
        onValueChange = { state.note = it },
        label = { Text("Note (optional)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = { focusManager.clearFocus() }
        ),
        shape = RoundedCornerShape(12.dp),
        colors = hisaabOutlinedTextFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(noteFocusRequester)
            .testTag("transaction_note_input")
    )

    if (showTagsSection) {
        Spacer(modifier = Modifier.height(12.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Tags (optional)",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            val tagOptions = remember(state.selectedTags) {
                (TransactionTagCodec.PRESET_TAGS + state.selectedTags).distinct()
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tagOptions.forEach { tag ->
                    val isSelected = tag in state.selectedTags
                    HisaabFilterChip(
                        label = "#$tag",
                        selected = isSelected,
                        onClick = {
                            state.selectedTags = if (isSelected) state.selectedTags - tag else state.selectedTags + tag
                        },
                        modifier = Modifier.testTag("tx_tag_chip_$tag")
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.customTagInput,
                    onValueChange = { if (it.length <= 25) state.customTagInput = it },
                    label = { Text("Add custom tag") },
                    placeholder = { Text("e.g. groceries") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (state.addCustomTag(state.customTagInput)) {
                                haptics?.tick()
                            }
                            focusManager.clearFocus()
                        }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_tag_input")
                )
                OutlinedButton(
                    onClick = {
                        if (state.addCustomTag(state.customTagInput)) {
                            haptics?.tick()
                        }
                    },
                    enabled = TransactionTagCodec.normalizeTag(state.customTagInput).isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("add_custom_tag_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", color = colors.ink)
                }
            }
        }
    }
}

@Composable
internal fun SaveTemplateDialog(
    initialLabel: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = HisaabTheme.colors
    var tplLabel by remember { mutableStateOf(initialLabel) }
    var tplAttempted by remember { mutableStateOf(false) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Save Reusable Template",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    tplAttempted = true
                    if (tplLabel.isNotBlank()) onSave(tplLabel.trim())
                },
                variant = GlassButtonVariant.Primary
            ) {
                Text("Save Template")
            }
        }
    ) {
        OutlinedTextField(
            value = tplLabel,
            onValueChange = { if (it.length <= 24) tplLabel = it },
            label = { Text("Template label (max 24 chars)") },
            singleLine = true,
            isError = tplAttempted && tplLabel.isBlank(),
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        if (tplAttempted && tplLabel.isBlank()) {
            InlineErrorText("Enter a short template label")
        }
    }
}

@Composable
private fun AccountChipGroup(
    title: String,
    accounts: List<AccountEntity>,
    selectedAccountId: Long?,
    onAccountSelected: (Long) -> Unit
) {
    val colors = HisaabTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            accounts.forEach { account ->
                val isSelected = selectedAccountId == account.id
                val accountColor = remember(account.colorHex, colors.ink) {
                    runCatching { Color(account.colorHex.toColorInt()) }
                        .getOrDefault(colors.ink)
                }

                Row(
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(if (isSelected) colors.primaryContainer else colors.surface)
                        .border(
                            1.dp,
                            if (isSelected) colors.primary else colors.outline,
                            RoundedCornerShape(Radius.pill)
                        )
                        .clickable { onAccountSelected(account.id) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("account_chip_${account.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accountColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) colors.onPrimaryContainer else colors.ink
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickPresetChip(
    label: String,
    onClick: () -> Unit
) {
    val colors = HisaabTheme.colors
    Box(
        modifier = Modifier
            .heightIn(min = Sizes.minTouch)
            .clip(RoundedCornerShape(Radius.pill))
            .background(colors.accentContainer)
            .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(Radius.pill))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink
        )
    }
}
