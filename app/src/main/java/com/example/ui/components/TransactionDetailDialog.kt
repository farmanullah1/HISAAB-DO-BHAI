package com.example.ui.components

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.core.finance.TransactionTagCodec
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.domain.Money
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DIALOG_FULL_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMM dd, yyyy · hh:mm a", Locale.US)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionDetailDialog(
    item: TransactionItem,
    privacyMode: Boolean,
    onDelete: () -> Unit,
    onNavigateToDebtDetail: ((Long) -> Unit)? = null,
    onTagClick: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val tx = item.transaction
    val parsedNote = remember(tx.note) { TransactionTagCodec.parse(tx.note) }
    val formattedDate = remember(tx.dateEpochMs) {
        Instant.ofEpochMilli(tx.dateEpochMs).atZone(ZoneId.systemDefault()).format(DIALOG_FULL_DATE_FMT)
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showReceiptViewer by remember { mutableStateOf(false) }

    val (badgeBg, badgeTextColor, typeTitle) = when (tx.type) {
        TransactionType.INCOME -> Triple(
            colors.income.copy(alpha = 0.14f),
            colors.income,
            "Income"
        )
        TransactionType.EXPENSE -> Triple(
            colors.expense.copy(alpha = 0.14f),
            colors.expense,
            "Expense"
        )
        TransactionType.TRANSFER -> Triple(
            colors.transfer.copy(alpha = 0.14f),
            colors.transfer,
            "Account Transfer"
        )
        TransactionType.DEBT_LENT -> Triple(
            colors.expense.copy(alpha = 0.14f),
            colors.expense,
            "Money Lent"
        )
        TransactionType.DEBT_BORROWED -> Triple(
            colors.income.copy(alpha = 0.14f),
            colors.income,
            "Money Borrowed"
        )
        TransactionType.DEBT_REPAYMENT_IN -> Triple(
            colors.income.copy(alpha = 0.14f),
            colors.income,
            "Loan Repayment Received"
        )
        TransactionType.DEBT_REPAYMENT_OUT -> Triple(
            colors.expense.copy(alpha = 0.14f),
            colors.expense,
            "Loan Repayment Paid"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, colors.outline, RoundedCornerShape(24.dp)),
            color = colors.surfaceRaised,
            contentColor = colors.ink,
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeBg)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = typeTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeTextColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val shareText = "Hisaab Do Bhai Transaction:\n" +
                                    "Type: $typeTitle\n" +
                                    "Amount: ${Money.formatPkr(tx.amountPaisa)}\n" +
                                    "Date: $formattedDate\n" +
                                    (item.categoryName?.let { "Category: $it\n" } ?: "") +
                                    (parsedNote.cleanNote.ifBlank { null }?.let { "Note: $it\n" } ?: "") +
                                    (if (parsedNote.tags.isNotEmpty()) "Tags: ${parsedNote.tags.joinToString(" ") { "#$it" }}\n" else "")
                                val receiptFile = com.example.core.receipt.ReceiptPathMigrator.resolveReceiptFile(context, tx.receiptPath)
                                val receiptUri = if (receiptFile != null && receiptFile.exists() && receiptFile.length() > 0L) {
                                    runCatching {
                                        FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            receiptFile
                                        )
                                    }.getOrNull()
                                } else {
                                    null
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                    if (receiptUri != null && receiptFile != null) {
                                        type = "image/*"
                                        putExtra(Intent.EXTRA_STREAM, receiptUri)
                                        clipData = ClipData.newRawUri(receiptFile.name, receiptUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    } else {
                                        type = "text/plain"
                                    }
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Transaction"))
                                }
                            },
                            modifier = Modifier
                                .size(Sizes.minTouch)
                                .testTag("dialog_share_transaction_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share transaction",
                                tint = colors.inkSecondary
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(Sizes.minTouch)
                                .testTag("close_transaction_detail_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = colors.inkSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (privacyMode) "••••••" else Money.formatSigned(tx.amountPaisa, tx.type),
                    style = MaterialTheme.typography.headlineLarge,
                    color = badgeTextColor,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, colors.outline, RoundedCornerShape(16.dp)),
                    color = colors.surface,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Date & Time",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                                Text(
                                    text = formattedDate,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.ink,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Wallet,
                                contentDescription = null,
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (tx.type == TransactionType.TRANSFER) "Accounts Involved" else "Account",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                                Text(
                                    text = when (tx.type) {
                                        TransactionType.TRANSFER ->
                                            "${item.fromAccountName ?: "Account"} -> ${item.toAccountName ?: "Account"}"
                                        TransactionType.EXPENSE,
                                        TransactionType.DEBT_LENT,
                                        TransactionType.DEBT_REPAYMENT_OUT ->
                                            item.fromAccountName ?: "Cash Wallet"
                                        TransactionType.INCOME,
                                        TransactionType.DEBT_BORROWED,
                                        TransactionType.DEBT_REPAYMENT_IN ->
                                            item.toAccountName ?: "Cash Wallet"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.ink,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        if (tx.type != TransactionType.TRANSFER && item.categoryName != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = CategoryIconHelper.getIcon(item.categoryIconKey),
                                    contentDescription = null,
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Category",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                    Text(
                                        text = item.categoryName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.ink,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        if (parsedNote.cleanNote.isNotBlank()) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Note / Description",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                    Text(
                                        text = parsedNote.cleanNote,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.ink
                                    )
                                }
                            }
                        }

                        if (parsedNote.tags.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Default.Tag,
                                    contentDescription = null,
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Tags",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        parsedNote.tags.forEach { tag ->
                                            Surface(
                                                shape = RoundedCornerShape(Radius.pill),
                                                color = colors.primaryContainer,
                                                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.25f)),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(Radius.pill))
                                                    .clickable(enabled = onTagClick != null) {
                                                        onDismiss()
                                                        onTagClick?.invoke(tag)
                                                    }
                                                    .semantics {
                                                        contentDescription = if (onTagClick != null) {
                                                            "Filter ledger by #$tag"
                                                        } else {
                                                            "Tag #$tag"
                                                        }
                                                    }
                                                    .testTag("dialog_tag_$tag")
                                            ) {
                                                Text(
                                                    text = "#$tag",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (tx.receiptPath != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, colors.outline, RoundedCornerShape(14.dp))
                            .clickable { showReceiptViewer = true },
                        color = colors.surface,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Receipt,
                                    contentDescription = "Receipt",
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Receipt Photo Attached",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink
                                )
                                Text(
                                    text = "Tap to view full receipt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (tx.debtId != null && onNavigateToDebtDetail != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, colors.primary, RoundedCornerShape(14.dp))
                            .clickable {
                                onDismiss()
                                onNavigateToDebtDetail(tx.debtId)
                            },
                        color = colors.primaryContainer,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Handshake,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Linked to Karz Ledger",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onPrimaryContainer
                                )
                                Text(
                                    text = "Tap to view person's full debt file",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Sizes.minTouch)
                            .testTag("dialog_delete_transaction_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = colors.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Entry")
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Sizes.minTouch)
                            .testTag("dialog_dismiss_transaction_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        )
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surfaceRaised,
            titleContentColor = colors.ink,
            textContentColor = colors.ink,
            shape = RoundedCornerShape(16.dp),
            title = { Text("Delete Transaction?", color = colors.ink) },
            text = {
                Text(
                    text = "Are you sure you want to delete this ${typeTitle.lowercase()} entry of ${Money.formatPkr(tx.amountPaisa)}? Account balances will adjust automatically.",
                    color = colors.inkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDismiss()
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            }
        )
    }

    if (showReceiptViewer && tx.receiptPath != null) {
        ReceiptViewerDialog(
            filePath = tx.receiptPath,
            onDismiss = { showReceiptViewer = false }
        )
    }
}

