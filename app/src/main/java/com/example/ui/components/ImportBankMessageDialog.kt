package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.sms.BankMessageParser
import com.example.core.sms.Confidence
import com.example.core.sms.ParsedDirection
import com.example.data.model.AccountEntity
import com.example.data.model.TransactionType
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Space

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ImportBankMessageDialog(
    accounts: List<AccountEntity>,
    checkDuplicateFingerprint: suspend (String) -> Boolean,
    onDismiss: () -> Unit,
    initialText: String = "",
    onConfirm: (
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        note: String,
        dateEpochMs: Long,
        fingerprint: String
    ) -> Unit
) {
    val colors = HisaabTheme.colors
    val clipboardManager = LocalClipboardManager.current

    var rawText by remember(initialText) { mutableStateOf(initialText) }
    var editableAmountRupees by remember { mutableStateOf("") }
    var editableNote by remember { mutableStateOf("") }
    var selectedDirection by remember { mutableStateOf(TransactionType.EXPENSE) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var accountDropdownExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var isDuplicate by remember { mutableStateOf(false) }
    var currentFingerprint by remember { mutableStateOf("") }
    var bankGuess by remember { mutableStateOf<String?>(null) }
    var amountConfidence by remember { mutableStateOf(Confidence.UNKNOWN) }

    LaunchedEffect(rawText) {
        validationError = null
        if (rawText.isNotBlank()) {
            val parsed = BankMessageParser.parse(rawText)
            currentFingerprint = parsed.fingerprint
            bankGuess = parsed.bankGuess
            amountConfidence = parsed.amountPaisa.confidence

            if (parsed.amountPaisa.value != null && parsed.amountPaisa.value > 0) {
                editableAmountRupees = (parsed.amountPaisa.value / 100.0).toString().removeSuffix(".0")
            }

            selectedDirection = if (parsed.direction.value == ParsedDirection.CREDIT) {
                TransactionType.INCOME
            } else {
                TransactionType.EXPENSE
            }

            val titleGuess = parsed.merchantOrRecipient.value
            val bankPrefix = parsed.bankGuess?.let { "$it: " } ?: ""
            editableNote = if (!titleGuess.isNullOrBlank()) {
                bankPrefix + titleGuess
            } else if (parsed.bankGuess != null) {
                parsed.bankGuess
            } else {
                "Bank transaction"
            }

            isDuplicate = checkDuplicateFingerprint(parsed.fingerprint)
        } else {
            currentFingerprint = ""
            isDuplicate = false
            bankGuess = null
            amountConfidence = Confidence.UNKNOWN
        }
    }

    val parsedPaisa = remember(editableAmountRupees) {
        Money.parsePaisa(editableAmountRupees.replace(",", "").trim()) ?: 0L
    }

    val isValid = parsedPaisa > 0L && selectedAccountId != null

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 520.dp),
        shape = RoundedCornerShape(Radius.l),
        containerColor = colors.surfaceRaised,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint = colors.primary
                )
                Text(
                    text = "Import Bank Message",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Paste an SMS or transaction alert from your bank or wallet (Easypaisa, JazzCash, Meezan, SadaPay, etc.). Processed 100% offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )

                Spacer(Modifier.height(Space.m))

                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Paste bank message here") },
                    placeholder = { Text("e.g. Sent Rs. 1,500 to...") },
                    trailingIcon = {
                        ClayButton(
                            onClick = {
                                val clip = clipboardManager.getText()?.text
                                if (!clip.isNullOrBlank()) rawText = clip
                            },
                            style = ClayButtonStyle.Tonal,
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "Paste", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Paste", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4,
                    shape = RoundedCornerShape(Radius.m),
                    colors = hisaabOutlinedTextFieldColors()
                )

                if (rawText.isNotBlank()) {
                    Spacer(Modifier.height(Space.m))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Space.s),
                        verticalArrangement = Arrangement.spacedBy(Space.xs),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (bankGuess != null) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .background(colors.primaryContainer)
                                    .padding(horizontal = Space.s, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = bankGuess ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onPrimaryContainer,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        if (amountConfidence == Confidence.FOUND) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .background(colors.income.copy(alpha = 0.15f))
                                    .padding(horizontal = Space.s, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.income,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Amount detected",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.income,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    if (isDuplicate) {
                        Spacer(Modifier.height(Space.s))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Radius.m))
                                .background(colors.warning.copy(alpha = 0.15f))
                                .padding(Space.s),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(Space.s))
                            Text(
                                text = "Duplicate alert: This message appears to be already imported.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.warning,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(Modifier.height(Space.m))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Space.s)
                    ) {
                        HisaabFilterChip(
                            label = "Expense",
                            selected = selectedDirection == TransactionType.EXPENSE,
                            onClick = { selectedDirection = TransactionType.EXPENSE },
                            modifier = Modifier.weight(1f)
                        )
                        HisaabFilterChip(
                            label = "Income",
                            selected = selectedDirection == TransactionType.INCOME,
                            onClick = { selectedDirection = TransactionType.INCOME },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(Space.s))

                    OutlinedTextField(
                        value = editableAmountRupees,
                        onValueChange = { input ->
                            editableAmountRupees = input
                            validationError = null
                        },
                        label = { Text("Amount (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = editableAmountRupees.isNotBlank() && parsedPaisa <= 0L,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Radius.m),
                        colors = hisaabOutlinedTextFieldColors()
                    )

                    Spacer(Modifier.height(Space.s))

                    OutlinedTextField(
                        value = editableNote,
                        onValueChange = { editableNote = it },
                        label = { Text("Merchant / Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Radius.m),
                        colors = hisaabOutlinedTextFieldColors()
                    )

                    Spacer(Modifier.height(Space.s))

                    if (accounts.isEmpty()) {
                        InlineErrorText("No accounts available. Create an account first.")
                    } else {
                        ExposedDropdownMenuBox(
                            expanded = accountDropdownExpanded,
                            onExpandedChange = { accountDropdownExpanded = it },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val selectedAcc = accounts.firstOrNull { it.id == selectedAccountId }
                            OutlinedTextField(
                                value = selectedAcc?.name ?: "Select Account",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Account") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountDropdownExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                shape = RoundedCornerShape(Radius.m),
                                colors = hisaabOutlinedTextFieldColors()
                            )

                            ExposedDropdownMenu(
                                expanded = accountDropdownExpanded,
                                onDismissRequest = { accountDropdownExpanded = false },
                                modifier = Modifier.background(colors.surfaceRaised)
                            ) {
                                accounts.forEach { acc ->
                                    DropdownMenuItem(
                                        text = { Text(acc.name, color = colors.ink) },
                                        onClick = {
                                            selectedAccountId = acc.id
                                            accountDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    InlineErrorText(error = validationError)
                }
            }
        },
        confirmButton = {
            ClayButton(
                onClick = {
                    val accId = selectedAccountId
                    if (accId == null) {
                        validationError = "Please create or select an account first"
                        return@ClayButton
                    }
                    if (parsedPaisa <= 0L) {
                        validationError = "Enter a valid amount greater than 0"
                        return@ClayButton
                    }
                    onConfirm(
                        selectedDirection,
                        parsedPaisa,
                        accId,
                        editableNote.trim(),
                        System.currentTimeMillis(),
                        currentFingerprint
                    )
                    onDismiss()
                },
                enabled = isValid,
                style = ClayButtonStyle.Primary
            ) {
                Text(if (isDuplicate) "Import Anyway" else "Record Transaction")
            }
        },
        dismissButton = {
            ClayButton(
                onClick = onDismiss,
                style = ClayButtonStyle.Quiet
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}

