package com.example.ui.screens.debt

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountEntity
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.domain.Money
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DebtRepaymentDialog(
    debt: DebtEntity,
    maxAmountPaisa: Long,
    accounts: List<AccountEntity>,
    initialFullAmount: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (amountPaisa: Long, dateEpochMs: Long, accountId: Long?, recordCash: Boolean, note: String) -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

    var amountInput by remember {
        mutableStateOf(if (initialFullAmount) Money.toDecimalString(maxAmountPaisa) else "")
    }
    var note by remember { mutableStateOf("") }
    var dateEpochMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var recordCashMovement by remember { mutableStateOf(true) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var attempted by remember { mutableStateOf(false) }

    val amountPaisa = Money.parsePaisa(amountInput) ?: 0L
    val isValid = amountPaisa > 0L && amountPaisa <= maxAmountPaisa
    val amountError = if (attempted && !isValid) {
        if (amountPaisa <= 0L) "Enter a payment amount greater than 0"
        else "Amount cannot exceed ${Money.formatPkr(maxAmountPaisa)}"
    } else null

    val dialogTitle = if (debt.direction == DebtDirection.I_TOOK) {
        if (initialFullAmount) "Mark as Paid Back" else "Record Partial Repayment"
    } else {
        if (initialFullAmount) "Mark as Received in Full" else "Record Partial Receipt"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Outstanding remaining: ${Money.formatPkr(maxAmountPaisa)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, if (amountPaisa == maxAmountPaisa) colors.primary else colors.outline, RoundedCornerShape(8.dp))
                            .background(if (amountPaisa == maxAmountPaisa) colors.primaryContainer else colors.surfaceRaised)
                            .clickable { amountInput = Money.toDecimalString(maxAmountPaisa) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Full (${Money.formatPkr(maxAmountPaisa)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (amountPaisa == maxAmountPaisa) colors.onPrimaryContainer else colors.ink,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (maxAmountPaisa > 10000L) {
                        val halfPaisa = maxAmountPaisa / 2
                        Box(
                            modifier = Modifier
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, if (amountPaisa == halfPaisa) colors.primary else colors.outline, RoundedCornerShape(8.dp))
                                .background(if (amountPaisa == halfPaisa) colors.primaryContainer else colors.surfaceRaised)
                                .clickable { amountInput = Money.toDecimalString(halfPaisa) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "50% (${Money.formatPkr(halfPaisa)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (amountPaisa == halfPaisa) colors.onPrimaryContainer else colors.ink
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            amountInput = input
                        }
                    },
                    label = { Text("Payment Amount (PKR) *") },
                    singleLine = true,
                    isError = amountError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                InlineErrorText(amountError)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, colors.outline, RoundedCornerShape(8.dp))
                        .clickable {
                            runCatching {
                                val cal = Calendar.getInstance().apply { timeInMillis = dateEpochMs }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val newCal = Calendar.getInstance().apply { set(y, m, d) }
                                        dateEpochMs = newCal.timeInMillis
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                        },
                    color = colors.surfaceRaised
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkSecondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Date: ${dateFormatter.format(Date(dateEpochMs))}", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Track cash in account", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    Switch(
                        checked = recordCashMovement,
                        onCheckedChange = { recordCashMovement = it },
                        colors = hisaabSwitchColors()
                    )
                }

                if (recordCashMovement) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accounts.forEach { acc ->
                            val sel = selectedAccountId == acc.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, if (sel) colors.primary else colors.outline, RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.primaryContainer else colors.surfaceRaised)
                                    .clickable { selectedAccountId = acc.id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = acc.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) colors.onPrimaryContainer else colors.ink
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (!isValid) return@Button
                    onConfirm(
                        amountPaisa,
                        dateEpochMs,
                        if (recordCashMovement) selectedAccountId else null,
                        recordCashMovement,
                        note.trim()
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Confirm Repayment")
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
fun DebtAdvanceDialog(
    debt: DebtEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (amountPaisa: Long, dateEpochMs: Long, accountId: Long?, recordCash: Boolean, note: String) -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

    var amountInput by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var dateEpochMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var recordCashMovement by remember { mutableStateOf(true) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var attempted by remember { mutableStateOf(false) }

    val amountPaisa = Money.parsePaisa(amountInput) ?: 0L
    val isValid = amountPaisa > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = if (debt.direction == DebtDirection.I_GAVE) "Give Additional Money" else "Borrow Additional Money",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            amountInput = input
                        }
                    },
                    label = { Text("Advance Amount (PKR) *") },
                    singleLine = true,
                    isError = attempted && !isValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (attempted && !isValid) {
                    InlineErrorText("Enter a valid amount greater than 0")
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, colors.outline, RoundedCornerShape(8.dp))
                        .clickable {
                            runCatching {
                                val cal = Calendar.getInstance().apply { timeInMillis = dateEpochMs }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val newCal = Calendar.getInstance().apply { set(y, m, d) }
                                        dateEpochMs = newCal.timeInMillis
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                        },
                    color = colors.surfaceRaised
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkSecondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Date: ${dateFormatter.format(Date(dateEpochMs))}", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Track cash in account", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    Switch(
                        checked = recordCashMovement,
                        onCheckedChange = { recordCashMovement = it },
                        colors = hisaabSwitchColors()
                    )
                }

                if (recordCashMovement) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accounts.forEach { acc ->
                            val sel = selectedAccountId == acc.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, if (sel) colors.primary else colors.outline, RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.primaryContainer else colors.surfaceRaised)
                                    .clickable { selectedAccountId = acc.id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = acc.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) colors.onPrimaryContainer else colors.ink
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    colors = hisaabOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (!isValid) return@Button
                    onConfirm(
                        amountPaisa,
                        dateEpochMs,
                        if (recordCashMovement) selectedAccountId else null,
                        recordCashMovement,
                        note.trim()
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Confirm Advance")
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
