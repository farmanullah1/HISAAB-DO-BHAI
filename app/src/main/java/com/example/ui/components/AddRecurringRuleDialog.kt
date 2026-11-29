package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionType
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import java.util.Locale

private fun formatPaisaForInput(paisa: Long): String {
    if (paisa <= 0L) return ""
    return if (paisa % 100L == 0L) {
        (paisa / 100L).toString()
    } else {
        String.format(Locale.US, "%.2f", paisa / 100.0)
    }
}

@Composable
fun AddRecurringRuleDialog(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    editingRule: RecurringRuleEntity? = null,
    onSave: (
        title: String,
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        categoryId: Long,
        frequency: RecurringFrequency,
        startDateEpochMs: Long,
        note: String
    ) -> Unit
) {
    val colors = HisaabTheme.colors
    var title by remember(editingRule?.id) { mutableStateOf(editingRule?.title.orEmpty()) }
    var selectedType by remember(editingRule?.id) {
        mutableStateOf(
            if (editingRule?.type == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        )
    }
    var amountText by remember(editingRule?.id) {
        mutableStateOf(editingRule?.let { formatPaisaForInput(it.amountPaisa) }.orEmpty())
    }
    var selectedAccountId by remember(accounts, editingRule?.id) {
        val initial = editingRule?.accountId?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id
            ?: 0L
        mutableStateOf(initial)
    }
    val matchingCategories = remember(categories, selectedType) {
        categories.filter {
            if (selectedType == TransactionType.EXPENSE) it.type == CategoryType.EXPENSE
            else it.type == CategoryType.INCOME
        }
    }
    var selectedCategoryId by remember(editingRule?.id) {
        mutableStateOf(editingRule?.categoryId ?: matchingCategories.firstOrNull()?.id ?: 0L)
    }
    LaunchedEffect(matchingCategories) {
        if (matchingCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = matchingCategories.firstOrNull()?.id ?: 0L
        }
    }
    var selectedFrequency by remember(editingRule?.id) {
        mutableStateOf(editingRule?.frequency ?: RecurringFrequency.MONTHLY)
    }
    var note by remember(editingRule?.id) { mutableStateOf(editingRule?.note.orEmpty()) }
    var submitAttempted by remember { mutableStateOf(false) }

    val amountPaisa = Money.parsePaisa(amountText) ?: 0L
    val titleError = if (submitAttempted && title.isBlank()) "Rule title is required" else null
    val amountError = if (submitAttempted && amountPaisa <= 0L) "Enter a valid amount greater than 0" else null
    val accountError = if (submitAttempted && selectedAccountId <= 0L) "Select an account first" else null
    val categoryError = if (submitAttempted && selectedCategoryId <= 0L) "Select a category first" else null

    val typeOptions = remember {
        listOf(
            FilterPillOption(TransactionType.EXPENSE, "Expense"),
            FilterPillOption(TransactionType.INCOME, "Income")
        )
    }
    val frequencyOptions = remember {
        RecurringFrequency.values().map { freq ->
            FilterPillOption(freq, freq.name.lowercase().replaceFirstChar { it.uppercase() })
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = if (editingRule != null) "Edit Recurring Rule" else "New Recurring Rule",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title * (e.g. Apartment Rent)") },
                    isError = titleError != null,
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("recurring_title_input")
                )
                InlineErrorText(titleError)

                HisaabFilterRow(
                    options = typeOptions,
                    selectedValue = selectedType,
                    onSelect = { selectedType = it },
                    contentPadding = PaddingValues(0.dp)
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            amountText = input
                        }
                    },
                    label = { Text("Amount (PKR) *") },
                    isError = amountError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("recurring_amount_input")
                )
                InlineErrorText(amountError)

                Text(
                    text = "Frequency",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )

                HisaabFilterRow(
                    options = frequencyOptions,
                    selectedValue = selectedFrequency,
                    onSelect = { selectedFrequency = it },
                    contentPadding = PaddingValues(0.dp)
                )

                if (accounts.isNotEmpty()) {
                    Text(
                        text = "Account",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    HisaabFilterRow(
                        options = accounts.map { FilterPillOption(it.id, it.name) },
                        selectedValue = selectedAccountId,
                        onSelect = { selectedAccountId = it },
                        contentPadding = PaddingValues(0.dp)
                    )
                }
                InlineErrorText(accountError)

                if (matchingCategories.isNotEmpty()) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    HisaabFilterRow(
                        options = matchingCategories.map { FilterPillOption(it.id, it.name) },
                        selectedValue = selectedCategoryId,
                        onSelect = { selectedCategoryId = it },
                        contentPadding = PaddingValues(0.dp)
                    )
                }
                InlineErrorText(categoryError)

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    submitAttempted = true
                    if (title.isBlank() || amountPaisa <= 0L || selectedAccountId <= 0L || selectedCategoryId <= 0L) {
                        return@Button
                    }
                    onSave(
                        title.trim(),
                        selectedType,
                        amountPaisa,
                        selectedAccountId,
                        selectedCategoryId,
                        selectedFrequency,
                        editingRule?.startDateEpochMs ?: System.currentTimeMillis(),
                        note.trim()
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = Sizes.minTouch)
                    .testTag("save_recurring_rule_button")
            ) {
                Text(if (editingRule != null) "Update Rule" else "Save Rule")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}
