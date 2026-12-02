package com.example.ui.screens.debt

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.money.InstallmentSplitter
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.KarzInstallmentEntity
import com.example.domain.Money
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import java.time.LocalDate

@Composable
fun DebtSettleWriteOffDialog(
    outstandingPaisa: Long,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    val colors = HisaabTheme.colors
    var reason by remember { mutableStateOf("") }
    var attempted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = "Settle / Write Off Debt",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Outstanding balance: ${Money.formatPkr(outstandingPaisa)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Text(
                    text = "Enter reason for balance adjustment or write-off (e.g. debt forgiven, mutual discount, cash resolved externally):",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    placeholder = { Text("Reason (required)") },
                    isError = attempted && reason.isBlank(),
                    colors = hisaabOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                if (attempted && reason.isBlank()) {
                    InlineErrorText("Please enter a short reason for settling or writing off")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (reason.isNotBlank()) {
                        onConfirm(reason.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Confirm Settlement")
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

@Composable
fun DebtDeleteConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = HisaabTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = "Delete Debt Record?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Text(
                "This will permanently remove this debt and its activity history. Any past cash movements in accounts will remain intact.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.expense,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Delete Permanently")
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

@Composable
fun DebtSplitInstallmentsDialog(
    outstandingPaisa: Long,
    onDismiss: () -> Unit,
    onConfirm: (count: Int, isWeekly: Boolean, firstDueDateEpochDay: Long) -> Unit
) {
    val colors = HisaabTheme.colors
    var countText by remember { mutableStateOf("3") }
    var isWeekly by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }
    val count = countText.toIntOrNull()
    val countValid = count != null && count in 2..120
    val previewAmounts = remember(count, outstandingPaisa) {
        if (count != null && count in 2..120 && outstandingPaisa > 0L) {
            InstallmentSplitter.split(outstandingPaisa, count)
        } else emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = "Split into Installments",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Divide outstanding balance of ${PkrFormatter.format(outstandingPaisa)} into scheduled installments.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
                OutlinedTextField(
                    value = countText,
                    onValueChange = { input -> countText = input.filter { it.isDigit() } },
                    label = { Text("Number of Installments (2-120)") },
                    isError = attempted && !countValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (attempted && !countValid) {
                    InlineErrorText("Enter an installment count between 2 and 120")
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, colors.outline, RoundedCornerShape(10.dp))
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!isWeekly) colors.primaryContainer else Color.Transparent)
                            .clickable { isWeekly = false }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Monthly",
                            color = if (!isWeekly) colors.onPrimaryContainer else colors.inkSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (!isWeekly) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isWeekly) colors.primaryContainer else Color.Transparent)
                            .clickable { isWeekly = true }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Weekly",
                            color = if (isWeekly) colors.onPrimaryContainer else colors.inkSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isWeekly) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }

                if (previewAmounts.isNotEmpty()) {
                    Text(
                        "Preview Schedule (${previewAmounts.size} parts):",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    previewAmounts.take(3).forEachIndexed { idx, amt ->
                        Text(
                            "• Part ${idx + 1}: ${PkrFormatter.format(amt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.ink
                        )
                    }
                    if (previewAmounts.size > 3) {
                        Text("... and ${previewAmounts.size - 3} more", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (countValid && count != null) {
                        onConfirm(
                            count,
                            isWeekly,
                            LocalDate.now().plusDays(if (isWeekly) 7L else 30L).toEpochDay()
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Confirm Schedule")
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

@Composable
fun DebtPayInstallmentDialog(
    installment: KarzInstallmentEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (amountPaisa: Long, accountId: Long?, trackCash: Boolean, note: String) -> Unit
) {
    val colors = HisaabTheme.colors
    var selectedAccId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    val recordCash = true
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = "Pay Installment ${installment.number}/${installment.totalCount}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Amount due: ${PkrFormatter.format(installment.scheduledPaisa - installment.paidPaisa)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                if (accounts.isNotEmpty()) {
                    Text("Account:", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        accounts.forEach { acc ->
                            val isSelected = acc.id == selectedAccId
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        1.dp,
                                        if (isSelected) colors.primary else colors.outline,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedAccId = acc.id },
                                color = if (isSelected) colors.primaryContainer else colors.surfaceRaised
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = if (isSelected) "●" else "○",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) colors.onPrimaryContainer else colors.inkSecondary,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Payment Note (Optional)") },
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        installment.scheduledPaisa - installment.paidPaisa,
                        selectedAccId,
                        recordCash,
                        note
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Record Payment")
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
