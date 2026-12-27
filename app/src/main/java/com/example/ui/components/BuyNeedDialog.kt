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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.example.data.model.AccountEntity
import com.example.data.model.NeedEntity
import com.example.core.money.PkrFormatter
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
            PkrFormatter.toDecimalString(need.expectedPricePaisa)
        } else {
            ""
        }
    }
    var amountInput by remember { mutableStateOf(initialAmount) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Purchase Item · Record Expense",
        subtitle = need.name,
        modifier = Modifier.testTag("buy_need_dialog"),
        actions = {
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Quiet
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    val paisa = PkrFormatter.parsePaisa(amountInput) ?: 0L
                    if (paisa <= 0L) {
                        errorMessage = "Please enter a valid amount greater than 0"
                        return@GlassButton
                    }
                    if (selectedAccountId == 0L) {
                        errorMessage = "Please select an account"
                        return@GlassButton
                    }
                    onConfirm(selectedAccountId, paisa)
                },
                variant = GlassButtonVariant.Primary,
                testTag = "confirm_buy_need_button"
            ) {
                Text("Confirm Purchase")
            }
        }
    ) {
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
                    text = PkrFormatter.formatPaisa(need.expectedPricePaisa),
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
                            .heightIn(min = Sizes.minTouch)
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
                            Color(acc.colorHex.toColorInt())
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
}

