package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.finance.WalletActivityCalculator
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes

@Composable
fun AddAccountDialog(
    initialAccount: AccountEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, type: AccountType, openingBalancePaisa: Long, colorHex: String) -> Unit
) {
    val colors = HisaabTheme.colors
    var name by remember { mutableStateOf(initialAccount?.name ?: "") }
    var selectedType by remember { mutableStateOf(initialAccount?.type ?: AccountType.CASH_WALLET) }
    var openingBalanceText by remember {
        mutableStateOf(
            initialAccount?.let {
                val rupees = it.openingBalancePaisa / 100
                val paisa = it.openingBalancePaisa % 100
                if (paisa == 0L) "$rupees" else "$rupees.${String.format(java.util.Locale.US, "%02d", paisa)}"
            } ?: "0"
        )
    }
    val colorPalette = listOf(
        "#7C9A6B", "#5B8A8A", "#C67B7B", "#D6A15C", "#3D5A80", "#9B5DE5"
    )
    var selectedColor by remember {
        mutableStateOf(initialAccount?.colorHex ?: colorPalette.first())
    }
    var submitAttempted by remember { mutableStateOf(false) }

    val parsedOpening = if (openingBalanceText.isBlank()) 0L else Money.parsePaisa(openingBalanceText)
    val nameError = if (submitAttempted && name.isBlank()) "Account name cannot be blank" else null
    val balanceError = if (submitAttempted && (parsedOpening == null || parsedOpening < 0L)) "Enter a valid non-negative balance" else null
    val openingChanged = initialAccount != null && parsedOpening != null && parsedOpening != initialAccount.openingBalancePaisa

    val typeOptions = remember {
        AccountType.values().map { type ->
            FilterPillOption(type, WalletActivityCalculator.accountTypeLabel(type))
        }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = if (initialAccount == null) "New Account" else "Edit Account",
        actions = {
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Quiet,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel")
            }
            GlassButton(
                onClick = {
                    submitAttempted = true
                    if (name.isBlank() || parsedOpening == null || parsedOpening < 0L) {
                        return@GlassButton
                    }
                    onSave(name.trim(), selectedType, parsedOpening, selectedColor)
                },
                variant = GlassButtonVariant.Primary,
                testTag = "account_save_button",
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Save")
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Account Name *") },
                isError = nameError != null,
                singleLine = true,
                colors = hisaabOutlinedTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_name_input")
            )
            InlineErrorText(nameError)

            Text(
                text = "Wallet Type",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )

            HisaabFilterRow(
                options = typeOptions,
                selectedValue = selectedType,
                onSelect = { selectedType = it },
                contentPadding = PaddingValues(0.dp)
            )

            OutlinedTextField(
                value = openingBalanceText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                        openingBalanceText = input
                    }
                },
                label = { Text("Opening Balance (PKR)") },
                isError = balanceError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                colors = hisaabOutlinedTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_opening_balance_input")
            )
            InlineErrorText(balanceError)

            if (openingChanged) {
                Text(
                    text = "Opening balance edits are logged in the wallet adjustment audit trail.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary
                )
            }

            Text(
                text = "Color Accent",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                colorPalette.forEach { hex ->
                    val color = Color(android.graphics.Color.parseColor(hex))
                    val isSelected = selectedColor == hex

                    Box(
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .clip(CircleShape)
                            .clickable(role = Role.RadioButton) { selectedColor = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) colors.ink else colors.outline,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }
        }
    }
}
