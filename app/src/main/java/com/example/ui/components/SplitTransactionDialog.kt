package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.SplitAllocationValidator
import com.example.core.finance.SplitDraftLine
import com.example.core.money.PkrFormatter
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionSplitEntity
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

private data class EditableSplitRow(
    val id: Int,
    val categoryId: Long,
    val amountText: String,
    val note: String
)

/**
 * Dialog for splitting a single transaction/receipt across 2+ categories using integer paisa precision.
 */
@Composable
fun SplitTransactionDialog(
    parentAmountPaisa: Long,
    categories: List<CategoryEntity>,
    existingSplits: List<TransactionSplitEntity>,
    onDismiss: () -> Unit,
    onSaveSplits: (List<SplitDraftLine>) -> Unit
) {
    val colors = HisaabTheme.colors
    val haptics = LocalHaptics.current

    val initialRows = remember(existingSplits, categories, parentAmountPaisa) {
        if (existingSplits.size >= 2) {
            existingSplits.mapIndexed { idx, sp ->
                EditableSplitRow(
                    id = idx,
                    categoryId = sp.categoryId,
                    amountText = formatPaisaPlain(sp.amountPaisa),
                    note = sp.note
                )
            }
        } else {
            val firstCat = categories.getOrNull(0)?.id ?: 0L
            val secondCat = categories.getOrNull(1)?.id ?: firstCat
            val half = parentAmountPaisa / 2L
            val rest = parentAmountPaisa - half
            listOf(
                EditableSplitRow(0, firstCat, formatPaisaPlain(half), ""),
                EditableSplitRow(1, secondCat, formatPaisaPlain(rest), "")
            )
        }
    }
    var rows by remember { mutableStateOf(initialRows) }
    var nextId by remember { mutableStateOf(initialRows.size + 1) }

    val draftLines = remember(rows) {
        rows.map { r ->
            SplitDraftLine(
                categoryId = r.categoryId,
                amountPaisa = PkrFormatter.parsePaisa(r.amountText) ?: 0L,
                note = r.note
            )
        }
    }
    val validation = remember(parentAmountPaisa, draftLines) {
        SplitAllocationValidator.validate(parentAmountPaisa, draftLines)
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Split Across Categories",
        actions = {
            if (existingSplits.isNotEmpty()) {
                GlassButton(
                    onClick = {
                        haptics?.tick()
                        onSaveSplits(emptyList())
                    },
                    variant = GlassButtonVariant.Quiet,
                    testTag = "split_clear_all_button"
                ) {
                    Text("Clear", color = colors.expense)
                }
            }
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Quiet,
                testTag = "split_cancel_button"
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    if (validation.isValid) {
                        haptics?.confirm()
                        onSaveSplits(draftLines)
                    } else {
                        haptics?.reject()
                    }
                },
                enabled = validation.isValid,
                variant = GlassButtonVariant.Primary,
                testTag = "split_save_button"
            ) {
                Text("Save Split")
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = if (validation.remainingPaisa == 0L) colors.income.copy(alpha = 0.12f) else colors.warning.copy(alpha = 0.14f),
                border = BorderStroke(
                    1.dp,
                    if (validation.remainingPaisa == 0L) colors.income.copy(alpha = 0.35f) else colors.warning.copy(alpha = 0.4f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.m, vertical = Space.s),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Receipt Total: ${PkrFormatter.formatPaisa(parentAmountPaisa)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        val remainingLabel = when {
                            validation.remainingPaisa == 0L -> "Fully allocated"
                            validation.remainingPaisa > 0L -> "Remaining: ${PkrFormatter.formatPaisa(validation.remainingPaisa)}"
                            else -> "Over by: ${PkrFormatter.formatPaisa(-validation.remainingPaisa)}"
                        }
                        Text(
                            text = remainingLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (validation.remainingPaisa == 0L) colors.income else colors.warning
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CallSplit,
                        contentDescription = null,
                        tint = if (validation.remainingPaisa == 0L) colors.income else colors.warning,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                itemsIndexed(rows, key = { _, item -> item.id }) { idx, row ->
                    var menuOpen by remember { mutableStateOf(false) }
                    val catName = categories.firstOrNull { it.id == row.categoryId }?.name ?: "Category"
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = HisaabTheme.glass.subtleFill,
                        border = BorderStroke(1.dp, HisaabTheme.glass.borderEdge),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(Space.s),
                            verticalArrangement = Arrangement.spacedBy(Space.xs)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Space.xs)
                            ) {
                                Surface(
                                    onClick = { menuOpen = true },
                                    shape = RoundedCornerShape(Radius.s),
                                    color = colors.primaryContainer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = Sizes.minTouch)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = Space.s),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = catName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuOpen,
                                        onDismissRequest = { menuOpen = false }
                                    ) {
                                        categories.forEach { cat ->
                                            DropdownMenuItem(
                                                text = { Text(cat.name) },
                                                onClick = {
                                                    rows = rows.map { if (it.id == row.id) it.copy(categoryId = cat.id) else it }
                                                    menuOpen = false
                                                }
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = row.amountText,
                                    onValueChange = { txt ->
                                        val clean = txt.filter { it.isDigit() || it == '.' }
                                        rows = rows.map { if (it.id == row.id) it.copy(amountText = clean) else it }
                                    },
                                    label = { Text("Rs.") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier
                                        .width(116.dp)
                                        .testTag("split_amount_$idx")
                                )

                                if (rows.size > 2) {
                                    IconButton(
                                        onClick = {
                                            haptics?.tick()
                                            rows = rows.filterNot { it.id == row.id }
                                        },
                                        modifier = Modifier.size(Sizes.minTouch)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove line", tint = colors.expense, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Space.xs)
                            ) {
                                OutlinedTextField(
                                    value = row.note,
                                    onValueChange = { txt ->
                                        rows = rows.map { if (it.id == row.id) it.copy(note = txt.take(60)) else it }
                                    },
                                    placeholder = { Text("Optional line note") },
                                    singleLine = true,
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                                if (validation.remainingPaisa != 0L) {
                                    TextButton(
                                        onClick = {
                                            haptics?.tick()
                                            val updated = SplitAllocationValidator.assignRemainder(parentAmountPaisa, draftLines, idx)
                                            rows = rows.mapIndexed { i, r ->
                                                if (i == idx) r.copy(amountText = formatPaisaPlain(updated[i].amountPaisa)) else r
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = Sizes.minTouch)
                                    ) {
                                        Text("Fill rest", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (categories.isNotEmpty() && rows.size < 8) {
                TextButton(
                    onClick = {
                        haptics?.tick()
                        val defaultCat = categories.firstOrNull { c -> rows.none { it.categoryId == c.id } }?.id
                            ?: categories.first().id
                        rows = rows + EditableSplitRow(
                            id = nextId++,
                            categoryId = defaultCat,
                            amountText = if (validation.remainingPaisa > 0L) formatPaisaPlain(validation.remainingPaisa) else "0",
                            note = ""
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("split_add_line_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.primary)
                    Spacer(Modifier.width(4.dp))
                    Text("Add split line", color = colors.primary)
                }
            }

            InlineErrorText(error = validation.errorMessage)
        }
    }
}

private fun formatPaisaPlain(paisa: Long): String {
    val safe = paisa.coerceAtLeast(0L)
    val rupees = safe / 100L
    val rem = safe % 100L
    return if (rem == 0L) "$rupees" else "$rupees.${rem.toString().padStart(2, '0')}"
}
