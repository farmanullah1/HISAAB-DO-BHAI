package com.example.ui.screens.debt

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.money.InstallmentSplitter
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.KarzInstallmentEntity
import com.example.domain.Money
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import kotlinx.coroutines.launch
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

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Settle / Write Off Debt",
        subtitle = "Outstanding balance: ${Money.formatPkr(outstandingPaisa)}",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    attempted = true
                    if (reason.isNotBlank()) {
                        onConfirm(reason.trim())
                    }
                },
                variant = GlassButtonVariant.Primary
            ) {
                Text("Confirm Settlement")
            }
        }
    ) {
        Text(
            text = "Enter reason for balance adjustment or write-off (e.g. debt forgiven, mutual discount, item returned externally):",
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
}

@Composable
fun DebtDeleteConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = HisaabTheme.colors
    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Delete Debt Record?",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = onConfirm,
                variant = GlassButtonVariant.Danger
            ) {
                Text("Delete Permanently")
            }
        }
    ) {
        Text(
            "This will permanently remove this debt and its activity history. Any past cash movements in accounts will remain intact.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary
        )
    }
}

@Composable
fun DebtSplitInstallmentsDialog(
    outstandingPaisa: Long,
    onDismiss: () -> Unit,
    onConfirm: (count: Int, isWeekly: Boolean, firstDueDateEpochDay: Long) -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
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

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Split into Installments",
        subtitle = "Divide ${PkrFormatter.format(outstandingPaisa)} into scheduled parts",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    attempted = true
                    if (count != null && count in 2..120) {
                        onConfirm(
                            count,
                            isWeekly,
                            LocalDate.now().plusDays(if (isWeekly) 7L else 30L).toEpochDay()
                        )
                    }
                },
                variant = GlassButtonVariant.Primary
            ) {
                Text("Confirm Schedule")
            }
        }
    ) {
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
                .border(1.dp, glass.borderEdge, RoundedCornerShape(10.dp))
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
}

@Composable
fun DebtPayInstallmentDialog(
    installment: KarzInstallmentEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (amountPaisa: Long, accountId: Long?, trackCash: Boolean, note: String) -> Unit,
    onSaveReceiptImage: (suspend (Uri) -> String?)? = null,
    onConfirmWithReceipt: ((amountPaisa: Long, accountId: Long?, trackCash: Boolean, note: String, receiptPath: String?) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val scope = rememberCoroutineScope()
    var selectedAccId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    val recordCash = true
    var note by remember { mutableStateOf("") }
    var receiptPath by remember { mutableStateOf<String?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && onSaveReceiptImage != null) {
            scope.launch {
                receiptPath = onSaveReceiptImage(uri)
            }
        }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Pay Installment ${installment.number}/${installment.totalCount}",
        subtitle = "Amount due: ${PkrFormatter.format(installment.scheduledPaisa - installment.paidPaisa)}",
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    val amt = installment.scheduledPaisa - installment.paidPaisa
                    if (onConfirmWithReceipt != null) {
                        onConfirmWithReceipt(amt, selectedAccId, recordCash, note, receiptPath)
                    } else {
                        onConfirm(amt, selectedAccId, recordCash, note)
                    }
                },
                variant = GlassButtonVariant.Primary
            ) {
                Text("Record Payment")
            }
        }
    ) {
        if (accounts.isNotEmpty()) {
            Text("Account:", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                accounts.forEach { acc ->
                    val isSelected = acc.id == selectedAccId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) colors.primaryContainer else glass.subtleFill)
                            .border(
                                1.dp,
                                if (isSelected) colors.primary else glass.borderEdge,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedAccId = acc.id }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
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
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Payment Note (Optional)") },
            colors = hisaabOutlinedTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (onSaveReceiptImage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(10.dp))
                    .background(glass.subtleFill)
                    .border(1.dp, glass.borderEdge, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (receiptPath != null) "Receipt attached" else "Attach Receipt (Opt.)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ink
                    )
                }
                if (receiptPath != null) {
                    IconButton(onClick = { receiptPath = null }, modifier = Modifier.size(Sizes.minTouch)) {
                        Icon(Icons.Default.Close, contentDescription = "Remove receipt", tint = colors.inkSecondary)
                    }
                } else {
                    TextButton(
                        onClick = {
                            runCatching {
                                receiptPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        modifier = Modifier.heightIn(min = Sizes.minTouch)
                    ) {
                        Text("Pick Photo", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
