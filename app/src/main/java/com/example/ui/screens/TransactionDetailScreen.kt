package com.example.ui.screens

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.FileProvider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ImageNotSupported
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.TransactionTagCodec
import com.example.core.money.PkrFormatter
import com.example.data.model.RecurringFrequency
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayButtonStyle
import com.example.ui.components.ClayCard
import com.example.ui.components.EmptyState
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionDetailScreen(
    item: TransactionItem?,
    onNavigateBack: () -> Unit,
    onDelete: (Long) -> Unit,
    onUndoDelete: () -> Unit,
    onEdit: ((Long) -> Unit)? = null,
    onSaveAsTemplate: ((label: String, item: TransactionItem) -> Unit)? = null,
    onDuplicate: ((TransactionItem) -> Unit)? = null,
    onMakeRecurring: ((TransactionItem, RecurringFrequency) -> Unit)? = null,
    onTagClick: ((String) -> Unit)? = null,
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var showRecurringDialog by remember { mutableStateOf(false) }

    if (item == null) {
        Scaffold(
            topBar = {
                HisaabTopBar(
                    title = "Transaction Details",
                    onBack = onNavigateBack
                )
            },
            contentWindowInsets = WindowInsets.navigationBars,
            containerColor = colors.canvas,
            modifier = modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(Space.l),
                contentAlignment = Alignment.Center
            ) {
                EmptyState(
                    icon = Icons.Default.ReceiptLong,
                    title = "Transaction not found",
                    body = "This entry may have been removed or is unavailable.",
                    actionLabel = "Go back",
                    onAction = onNavigateBack
                )
            }
        }
        return
    }

    val tx = item.transaction
    val parsedNote = remember(tx.note) { TransactionTagCodec.parse(tx.note) }
    val dateFormatter = remember { SimpleDateFormat("EEEE, d MMMM yyyy · hh:mm a", Locale.getDefault()) }
    val formattedDate = remember(tx.dateEpochMs) { dateFormatter.format(Date(tx.dateEpochMs)) }

    val canEditOrTemplate = tx.type == TransactionType.EXPENSE ||
        tx.type == TransactionType.INCOME ||
        tx.type == TransactionType.TRANSFER

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            HisaabTopBar(
                title = "Transaction Details",
                onBack = onNavigateBack,
                actions = {
                    if (onEdit != null && canEditOrTemplate) {
                        IconButton(
                            onClick = { onEdit(tx.id) },
                            modifier = Modifier.size(Sizes.minTouch).testTag("edit_transaction_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit transaction", tint = colors.primary)
                        }
                    }

                    IconButton(
                        onClick = {
                            val shareText = "Hisaab Do Bhai Transaction:\n" +
                                "Type: ${tx.type.name.replace('_', ' ')}\n" +
                                "Amount: ${PkrFormatter.formatPaisa(tx.amountPaisa)}\n" +
                                "Date: $formattedDate\n" +
                                (item.categoryName?.let { "Category: $it\n" } ?: "") +
                                (parsedNote.cleanNote.ifBlank { null }?.let { "Note: $it\n" } ?: "") +
                                (if (parsedNote.tags.isNotEmpty()) "Tags: ${parsedNote.tags.joinToString(" ") { "#$it" }}\n" else "")
                            val receiptFile = tx.receiptPath?.takeIf { it.isNotBlank() }?.let { File(it) }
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
                            }.onFailure {
                                val msg = "No sharing app found on this device."
                                onError(msg)
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        },
                        modifier = Modifier.size(Sizes.minTouch)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = colors.ink)
                    }

                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.size(Sizes.minTouch)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colors.error)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colors.canvas,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Space.l),
            contentPadding = PaddingValues(vertical = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l)
        ) {
            item {
                ClayCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val typeColor = when (tx.type) {
                            TransactionType.INCOME -> colors.income
                            TransactionType.EXPENSE -> colors.expense
                            TransactionType.TRANSFER -> colors.primary
                            else -> colors.accent
                        }

                        Text(
                            text = tx.type.name.replace("_", " "),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = typeColor
                        )

                        Spacer(Modifier.height(Space.s))

                        val sign = when (tx.type) {
                            TransactionType.INCOME -> "+"
                            TransactionType.EXPENSE -> "−"
                            else -> ""
                        }

                        Text(
                            text = "$sign${PkrFormatter.formatPaisa(tx.amountPaisa)}",
                            style = AmountStyle.hero,
                            color = colors.ink
                        )

                        Spacer(Modifier.height(Space.xs))

                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            val recurringAccountId = if (tx.type == TransactionType.INCOME) tx.toAccountId else tx.fromAccountId
            val canMakeRecurring = (tx.type == TransactionType.EXPENSE || tx.type == TransactionType.INCOME) &&
                tx.categoryId != null &&
                recurringAccountId != null
            val hasPrimaryActions = canEditOrTemplate && (onEdit != null || onSaveAsTemplate != null)
            val hasSecondaryActions = canEditOrTemplate && (onDuplicate != null || (onMakeRecurring != null && canMakeRecurring))

            if (hasPrimaryActions || hasSecondaryActions) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        if (hasPrimaryActions) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.s)
                            ) {
                                if (onEdit != null) {
                                    Button(
                                        onClick = { onEdit(tx.id) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.primary,
                                            contentColor = colors.onPrimary
                                        ),
                                        shape = RoundedCornerShape(Radius.m),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = Sizes.minTouch)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Edit Entry", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }

                                if (onSaveAsTemplate != null && (tx.type == TransactionType.EXPENSE || tx.type == TransactionType.INCOME)) {
                                    OutlinedButton(
                                        onClick = { showTemplateDialog = true },
                                        border = BorderStroke(1.dp, colors.outline),
                                        shape = RoundedCornerShape(Radius.m),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = Sizes.minTouch)
                                    ) {
                                        Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save Template", color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }

                        if (hasSecondaryActions) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.s)
                            ) {
                                if (onDuplicate != null) {
                                    OutlinedButton(
                                        onClick = { onDuplicate(item) },
                                        border = BorderStroke(1.dp, colors.outline),
                                        shape = RoundedCornerShape(Radius.m),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = Sizes.minTouch)
                                            .testTag("duplicate_transaction_button")
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Duplicate Today", color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }

                                if (onMakeRecurring != null && canMakeRecurring) {
                                    OutlinedButton(
                                        onClick = { showRecurringDialog = true },
                                        border = BorderStroke(1.dp, colors.outline),
                                        shape = RoundedCornerShape(Radius.m),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = Sizes.minTouch)
                                            .testTag("make_recurring_transaction_button")
                                    ) {
                                        Icon(Icons.Default.Repeat, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Make Recurring", color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                ClayCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
                        if (!item.categoryName.isNullOrBlank()) {
                            DetailRow(label = "Category", value = item.categoryName)
                        }

                        if (!item.fromAccountName.isNullOrBlank()) {
                            DetailRow(label = "From Account", value = item.fromAccountName)
                        }

                        if (!item.toAccountName.isNullOrBlank()) {
                            DetailRow(label = "To Account", value = item.toAccountName)
                        }

                        if (parsedNote.cleanNote.isNotBlank()) {
                            DetailRow(label = "Note", value = parsedNote.cleanNote)
                        }

                        if (parsedNote.tags.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                                Text(
                                    text = "Tags",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkSecondary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(Space.xs),
                                    verticalArrangement = Arrangement.spacedBy(Space.xs)
                                ) {
                                    parsedNote.tags.forEach { tag ->
                                        Surface(
                                            shape = RoundedCornerShape(Radius.pill),
                                            color = colors.primaryContainer,
                                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(Radius.pill))
                                                .clickable(enabled = onTagClick != null) {
                                                    onTagClick?.invoke(tag)
                                                }
                                                .semantics {
                                                    contentDescription = "Filter ledger by tag $tag"
                                                }
                                                .testTag("detail_tag_$tag")
                                        ) {
                                            Text(
                                                text = "#$tag",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                if (onTagClick != null) {
                                    Text(
                                        text = "Tap any tag to view matching entries in Ledger",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                        }

                        if (tx.recurringOccurrenceId != null) {
                            DetailRow(label = "Source", value = "Recurring Rule / Bill")
                        }

                        if (tx.voidedAtEpochMs != null) {
                            DetailRow(
                                label = "Status",
                                value = "Voided / Reversed",
                                valueColor = colors.error
                            )
                        }
                    }
                }
            }

            if (!tx.receiptPath.isNullOrBlank()) {
                item {
                    val receiptPath = tx.receiptPath
                    val receiptContext = androidx.compose.ui.platform.LocalContext.current
                    val bitmapState by produceState<ReceiptBitmapState>(
                        initialValue = ReceiptBitmapState.Loading,
                        key1 = receiptPath
                    ) {
                        value = withContext(Dispatchers.IO) {
                            loadDownsampledReceiptBitmap(receiptContext, receiptPath)
                        }
                    }

                    ClayCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Attached Receipt",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )

                        Spacer(Modifier.height(Space.s))

                        when (val state = bitmapState) {
                            ReceiptBitmapState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(Radius.m))
                                        .background(colors.surfaceSunken),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Loading receipt...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                            is ReceiptBitmapState.Ready -> {
                                Image(
                                    bitmap = state.bitmap.asImageBitmap(),
                                    contentDescription = "Receipt photo",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(260.dp)
                                        .clip(RoundedCornerShape(Radius.m)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            ReceiptBitmapState.Missing -> {
                                ReceiptMissingPlaceholder()
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTemplateDialog && onSaveAsTemplate != null) {
        var label by remember { mutableStateOf(parsedNote.cleanNote.ifBlank { item.categoryName ?: "Quick Template" }.take(24)) }
        AlertDialog(
            onDismissRequest = { showTemplateDialog = false },
            containerColor = colors.surfaceRaised,
            title = { Text("Save as Reusable Template", color = colors.ink) },
            text = {
                Column {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { if (it.length <= 24) label = it },
                        label = { Text("Template name (max 24 chars)") },
                        singleLine = true,
                        isError = label.isBlank(),
                        colors = hisaabOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (label.isBlank()) {
                        InlineErrorText("Please enter a template name.")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = label.isNotBlank(),
                    onClick = {
                        onSaveAsTemplate(label.trim(), item)
                        showTemplateDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar("Saved template \"${label.trim()}\"")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Save Template")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showTemplateDialog = false },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            }
        )
    }

    if (showRecurringDialog && onMakeRecurring != null) {
        var selectedFrequency by remember { mutableStateOf(RecurringFrequency.MONTHLY) }
        AlertDialog(
            onDismissRequest = { showRecurringDialog = false },
            containerColor = colors.surfaceRaised,
            title = { Text("Create Recurring Schedule", color = colors.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text(
                        text = "Repeat ${PkrFormatter.formatPaisa(tx.amountPaisa)} automatically for future due reminders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                    Spacer(Modifier.height(Space.xs))
                    RecurringFrequency.entries.forEach { freq ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.s))
                                .clickable { selectedFrequency = freq }
                                .padding(horizontal = Space.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedFrequency == freq,
                                onClick = { selectedFrequency = freq },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = colors.primary,
                                    unselectedColor = colors.inkSecondary
                                )
                            )
                            Spacer(Modifier.width(Space.xs))
                            Text(
                                text = freq.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.ink
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMakeRecurring(item, selectedFrequency)
                        showRecurringDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar("Recurring schedule created")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("confirm_make_recurring_button")
                ) {
                    Text("Create Rule")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRecurringDialog = false },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Transaction", color = colors.ink) },
            text = {
                Text(
                    text = "This transaction will be excluded from balances. You can undo this immediately.",
                    color = colors.inkSecondary
                )
            },
            confirmButton = {
                ClayButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(tx.id)
                        scope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = "Transaction deleted",
                                actionLabel = "Undo",
                                duration = SnackbarDuration.Short
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                onUndoDelete()
                            } else {
                                onNavigateBack()
                            }
                        }
                    },
                    style = ClayButtonStyle.Danger
                ) {
                    Text("Delete transaction")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            },
            containerColor = colors.surfaceRaised
        )
    }
}

private sealed interface ReceiptBitmapState {
    data object Loading : ReceiptBitmapState
    data class Ready(val bitmap: Bitmap) : ReceiptBitmapState
    data object Missing : ReceiptBitmapState
}

private fun loadDownsampledReceiptBitmap(
    context: android.content.Context,
    path: String,
    maxDimensionPx: Int = 1024
): ReceiptBitmapState {
    return try {
        val file = com.example.core.receipt.ReceiptPathMigrator.resolveReceiptFile(context, path)
            ?: return ReceiptBitmapState.Missing
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
        val rawWidth = boundsOptions.outWidth
        val rawHeight = boundsOptions.outHeight
        if (rawWidth <= 0 || rawHeight <= 0) return ReceiptBitmapState.Missing

        var sampleSize = 1
        while ((rawWidth / sampleSize) > maxDimensionPx || (rawHeight / sampleSize) > maxDimensionPx) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
        if (bitmap != null) ReceiptBitmapState.Ready(bitmap) else ReceiptBitmapState.Missing
    } catch (_: Exception) {
        ReceiptBitmapState.Missing
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = HisaabTheme.colors.ink
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = HisaabTheme.colors.inkSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = valueColor
        )
    }
}

@Composable
private fun ReceiptMissingPlaceholder() {
    val colors = HisaabTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.m))
            .background(colors.surfaceSunken)
            .padding(Space.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        Icon(
            imageVector = Icons.Default.ImageNotSupported,
            contentDescription = null,
            tint = colors.inkSecondary
        )
        Text(
            text = "Receipt file moved or missing from device storage.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )
    }
}
