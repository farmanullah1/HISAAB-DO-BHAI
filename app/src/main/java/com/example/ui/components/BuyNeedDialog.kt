package com.example.ui.components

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountEntity
import com.example.data.model.NeedEntity
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes

@Composable
fun BuyNeedDialog(
    need: NeedEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (accountId: Long, actualAmountPaisa: Long) -> Unit
) {
    val colors = HisaabTheme.colors
    val defaultAccount = remember(accounts) {
        accounts.firstOrNull { it.name.contains("Cash", ignoreCase = true) }
            ?: accounts.firstOrNull()
    }
    var selectedAccountId by remember { mutableStateOf(defaultAccount?.id ?: 0L) }

    val initialAmount = remember(need.expectedPricePaisa) {
        if (need.expectedPricePaisa != null && need.expectedPricePaisa > 0) {
            Money.toDecimalString(need.expectedPricePaisa)
        } else {
            ""
        }
    }
    var amountInput by remember { mutableStateOf(initialAmount) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(max = 500.dp)
            .testTag("buy_need_dialog"),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Column {
                Text(
                    text = "Purchase Item · Record Expense",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                Text(
                    text = need.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (need.expectedPricePaisa != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceRaised)
                            .border(1.dp, colors.outline, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estimated Price",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = Money.formatPkr(need.expectedPricePaisa),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                    }
                }

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            amountInput = input
                            errorMessage = null
                        }
                    },
                    label = { Text("Actual Amount Paid (PKR)") },
                    placeholder = { Text("0") },
                    isError = errorMessage != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("buy_need_amount_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = hisaabOutlinedTextFieldColors()
                )

                Text(
                    text = "Paid From Account:",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )

                if (accounts.isEmpty()) {
                    InlineErrorText("No accounts available. Create an account in Settings first.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        accounts.forEach { acc ->
                            val isSelected = acc.id == selectedAccountId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) colors.primaryContainer else colors.surfaceRaised)
                                    .border(
                                        1.dp,
                                        if (isSelected) colors.primary else colors.outline,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedAccountId = acc.id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedAccountId = acc.id },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = colors.primary,
                                        unselectedColor = colors.inkSecondary
                                    )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val accColor = runCatching {
                                    Color(android.graphics.Color.parseColor(acc.colorHex))
                                }.getOrDefault(colors.primary)
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(accColor)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = acc.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) colors.onPrimaryContainer else colors.ink
                                )
                            }
                        }
                    }
                }

                InlineErrorText(errorMessage)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val paisa = Money.parsePaisa(amountInput) ?: 0L
                    if (paisa <= 0L) {
                        errorMessage = "Please enter a valid amount greater than 0"
                        return@Button
                    }
                    if (selectedAccountId == 0L) {
                        errorMessage = "Please select an account"
                        return@Button
                    }
                    onConfirm(selectedAccountId, paisa)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = Sizes.minTouch)
                    .testTag("confirm_buy_need_button")
            ) {
                Text("Confirm Purchase")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}

