package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountWithBalance
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReconciliationDialog(
    accounts: List<AccountWithBalance>,
    onDismiss: () -> Unit,
    onRecordAdjustment: ((accountId: Long, diffPaisa: Long, note: String) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    var selectedAccountIndex by remember { mutableStateOf(0) }
    var expandedDropdown by remember { mutableStateOf(false) }
    var enteredActualText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val currentAccount = accounts.getOrNull(selectedAccountIndex)
    val actualPaisa = Money.parsePaisa(enteredActualText)
    val difference = if (currentAccount != null && actualPaisa != null) {
        actualPaisa - currentAccount.balancePaisa
    } else {
        null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surfaceRaised,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        title = {
            Text(
                text = "Account Reconciliation",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Compare Hisaab's calculated balance with your actual cash count or bank statement.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )

                if (accounts.isEmpty()) {
                    InlineErrorText("No accounts available to reconcile.")
                } else {
                    ExposedDropdownMenuBox(
                        expanded = expandedDropdown,
                        onExpandedChange = { expandedDropdown = !expandedDropdown }
                    ) {
                        OutlinedTextField(
                            value = currentAccount?.account?.name ?: "Select Account",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Account") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDropdown) },
                            colors = hisaabOutlinedTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expandedDropdown,
                            onDismissRequest = { expandedDropdown = false },
                            modifier = Modifier.background(colors.surfaceRaised)
                        ) {
                            accounts.forEachIndexed { index, item ->
                                DropMenuItemAccount(
                                    name = item.account.name,
                                    balanceText = Money.formatPkr(item.balancePaisa),
                                    onClick = {
                                        selectedAccountIndex = index
                                        expandedDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                currentAccount?.let { acc ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, colors.outline, RoundedCornerShape(10.dp))
                            .background(colors.surface)
                            .padding(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "Hisaab Calculated Balance",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                            Text(
                                text = Money.formatPkr(acc.balancePaisa),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                        }
                    }

                    OutlinedTextField(
                        value = enteredActualText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                enteredActualText = input
                                validationError = null
                            }
                        },
                        label = { Text("Actual Statement / Cash (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = validationError != null || (enteredActualText.isNotBlank() && actualPaisa == null),
                        colors = hisaabOutlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reconciliation_actual_input")
                    )

                    if (enteredActualText.isNotBlank() && actualPaisa == null) {
                        InlineErrorText("Enter a valid numeric amount")
                    }
                    InlineErrorText(validationError)

                    if (difference != null) {
                        val diffColor: Color = when {
                            difference == 0L -> colors.income
                            difference > 0L -> colors.warning
                            else -> colors.expense
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, diffColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .background(diffColor.copy(alpha = 0.1f))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = if (difference == 0L) "Perfect Match" else "Discrepancy (Actual - Hisaab)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = diffColor
                                )
                                Text(
                                    text = (if (difference > 0) "+" else "") + Money.formatPkr(difference),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = diffColor
                                )
                                if (difference != 0L) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (onRecordAdjustment != null) {
                                            "Post an adjustment entry to sync Hisaab with your real balance."
                                        } else {
                                            "Review recent receipts or add a manual adjustment entry."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Reconciliation Note (optional)") },
                        maxLines = 2,
                        colors = hisaabOutlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reconciliation_note_input")
                    )
                }
            }
        },
        confirmButton = {
            if (currentAccount != null && difference != null && difference != 0L && onRecordAdjustment != null) {
                Button(
                    onClick = {
                        onRecordAdjustment(currentAccount.account.id, difference, note.trim())
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("reconcile_post_adjustment_button")
                ) {
                    Text("Post Adjustment")
                }
            } else {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Done")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Close", color = colors.inkSecondary)
            }
        }
    )
}

@Composable
private fun DropMenuItemAccount(
    name: String,
    balanceText: String,
    onClick: () -> Unit
) {
    val colors = HisaabTheme.colors
    DropdownMenuItem(
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = name, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                Text(text = balanceText, style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
            }
        },
        onClick = onClick
    )
}

