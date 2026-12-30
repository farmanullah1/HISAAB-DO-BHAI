package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.produceState
import androidx.compose.ui.layout.ContentScale
import com.example.R
import com.example.data.model.ReceiptAttachmentEntity
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassEmptyState
import com.example.ui.components.ReceiptThumbnailCache
import com.example.ui.components.GlassIconMedallion
import com.example.ui.components.GlassSnackbar
import com.example.ui.components.GlassTopBar
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalDatePrefs
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import kotlinx.coroutines.launch
import java.time.LocalDate

import com.example.data.model.ReceiptServiceLogEntity
import com.example.ui.theme.LocalMoneyFormat

private enum class WarrantyFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    EXPIRING("Soon"),
    EXPIRED("Expired")
}

private val CLAIM_STATUS_OPTIONS = listOf("ACTIVE", "CLAIMED", "REPLACED", "EXPIRED")
private val SERVICE_LOG_STATUS_OPTIONS = listOf("SERVICED", "CLAIMED", "REPAIRED", "REPLACED", "INSPECTED")

@Composable
fun ReceiptVaultScreen(
    receipts: List<ReceiptAttachmentEntity>,
    onUpdateWarranty: (
        receipt: ReceiptAttachmentEntity,
        itemName: String?,
        vendorName: String?,
        expiryEpochDay: Long?,
        reminderEnabled: Boolean,
        alertLeadDays: Int,
        claimStatus: String,
        serviceLogNote: String
    ) -> Unit,
    onNavigateBack: () -> Unit,
    onShareClaimCard: ((ReceiptAttachmentEntity) -> Unit)? = null,
    onExportPdfPacket: ((List<ReceiptAttachmentEntity>) -> Unit)? = null,
    onExportCsv: ((List<ReceiptAttachmentEntity>) -> Unit)? = null,
    transactionsById: Map<Long, com.example.data.model.TransactionEntity> = emptyMap(),
    serviceLogsByReceiptId: Map<Long, List<ReceiptServiceLogEntity>> = emptyMap(),
    onAddServiceLog: ((receiptId: Long, status: String, note: String, costPaisa: Long) -> Unit)? = null,
    onDeleteServiceLog: ((ReceiptServiceLogEntity) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val datePrefs = LocalDatePrefs.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val todayDay = remember { LocalDate.now().toEpochDay() }
    var filter by remember { mutableStateOf(WarrantyFilter.ALL) }
    var search by remember { mutableStateOf("") }
    var editingReceipt by remember { mutableStateOf<ReceiptAttachmentEntity?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var previewPacketReceipts by remember { mutableStateOf<List<ReceiptAttachmentEntity>?>(null) }

    val filtered = remember(receipts, filter, search, todayDay) {
        receipts.filter { r ->
            val matchesQuery = search.isBlank() ||
                r.warrantyItemName.orEmpty().contains(search, ignoreCase = true) ||
                r.vendorName.orEmpty().contains(search, ignoreCase = true)
            val exp = r.warrantyExpiryEpochDay
            val matchesFilter = when (filter) {
                WarrantyFilter.ALL -> true
                WarrantyFilter.ACTIVE -> exp != null && exp > todayDay + 30L
                WarrantyFilter.EXPIRING -> exp != null && exp in todayDay..(todayDay + 30L)
                WarrantyFilter.EXPIRED -> exp != null && exp < todayDay
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().testTag("receipt_vault_screen"),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                GlassSnackbar(message = data.visuals.message)
            }
        },
        topBar = {
            GlassTopBar(
                title = if (selectionMode) "${selectedIds.size} Selected" else stringResource(R.string.receipt_vault_title),
                subtitle = stringResource(R.string.receipt_vault_subtitle),
                onBack = {
                    if (selectionMode) {
                        selectionMode = false
                        selectedIds = emptySet()
                    } else {
                        onNavigateBack()
                    }
                },
                actions = {
                    if (onExportCsv != null && filtered.isNotEmpty() && !selectionMode) {
                        IconButton(
                            onClick = { onExportCsv(filtered) },
                            modifier = Modifier
                                .size(Sizes.minTouch)
                                .testTag("receipt_vault_export_csv_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = "Export warranty inventory CSV",
                                tint = colors.primary
                            )
                        }
                    }
                    if (onExportPdfPacket != null && filtered.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                if (selectionMode) {
                                    selectionMode = false
                                    selectedIds = emptySet()
                                } else {
                                    selectionMode = true
                                }
                            },
                            modifier = Modifier
                                .size(Sizes.minTouch)
                                .testTag("receipt_vault_select_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Checklist,
                                contentDescription = "Select receipts for PDF packet",
                                tint = if (selectionMode) colors.primary else colors.ink
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (selectionMode && onExportPdfPacket != null) {
                val chosen = filtered.filter { it.id in selectedIds }
                Surface(
                    color = glass.chromeFill,
                    border = BorderStroke(1.dp, glass.borderEdge),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Space.l, vertical = Space.s),
                        horizontalArrangement = Arrangement.spacedBy(Space.s),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                selectedIds = if (selectedIds.size == filtered.size) emptySet()
                                else filtered.map { it.id }.toSet()
                            },
                            modifier = Modifier.heightIn(min = Sizes.minTouch)
                        ) {
                            Text(if (selectedIds.size == filtered.size) "Clear" else "Select All")
                        }
                        GlassButton(
                            onClick = { previewPacketReceipts = chosen },
                            enabled = chosen.isNotEmpty(),
                            variant = GlassButtonVariant.Primary,
                            testTag = "receipt_export_pdf_packet_button",
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Preview PDF (${chosen.size})")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text(stringResource(R.string.receipt_vault_search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WarrantyFilter.entries.forEach { wf ->
                    val selected = filter == wf
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = if (selected) colors.primaryContainer else glass.subtleFill,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else glass.borderEdge),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.m))
                            .clickable { filter = wf }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = wf.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.onPrimaryContainer else colors.ink
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                GlassEmptyState(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = stringResource(R.string.receipt_vault_empty_title),
                    description = stringResource(R.string.receipt_vault_empty_body),
                    illustrationRes = R.drawable.img_empty_liquid_gold_1798366510551,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = Space.s),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { receipt ->
                        val exp = receipt.warrantyExpiryEpochDay
                        val statusText = when {
                            exp == null -> stringResource(R.string.warranty_none)
                            exp < todayDay -> stringResource(R.string.warranty_expired)
                            exp <= todayDay + 30L -> {
                                val daysLeft = (exp - todayDay).toInt()
                                pluralStringResource(R.plurals.warranty_expiring_days, daysLeft, daysLeft)
                            }
                            else -> stringResource(R.string.warranty_until, datePrefs.formatDate(LocalDate.ofEpochDay(exp), "d MMM yyyy"))
                        }
                        val statusColor = when {
                            exp == null -> colors.inkSecondary
                            exp < todayDay -> colors.expense
                            exp <= todayDay + 30L -> colors.warning
                            else -> colors.income
                        }
                        val isChecked = receipt.id in selectedIds
                        Surface(
                            shape = RoundedCornerShape(Radius.m),
                            color = if (selectionMode && isChecked) colors.primaryContainer.copy(alpha = 0.55f) else glass.cardFill,
                            border = BorderStroke(
                                width = if (selectionMode && isChecked) 1.5.dp else 1.dp,
                                color = if (selectionMode && isChecked) colors.primary else glass.borderEdge
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Radius.m))
                                .clickable {
                                    if (selectionMode) {
                                        selectedIds = if (isChecked) selectedIds - receipt.id else selectedIds + receipt.id
                                    } else {
                                        editingReceipt = receipt
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (selectionMode) {
                                    Icon(
                                        imageVector = if (isChecked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = if (isChecked) "Selected" else "Not selected",
                                        tint = if (isChecked) colors.primary else colors.inkSecondary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    GlassIconMedallion(
                                        icon = if (exp != null) Icons.Default.VerifiedUser else Icons.AutoMirrored.Filled.ReceiptLong,
                                        tint = statusColor,
                                        size = 42.dp,
                                        iconSize = 21.dp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = receipt.warrantyItemName ?: "Receipt #${receipt.transactionId}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.ink
                                    )
                                    receipt.vendorName?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                                    }
                                    Text(statusText, style = MaterialTheme.typography.labelSmall, color = statusColor, fontWeight = FontWeight.SemiBold)
                                    val claimBadge = receipt.warrantyClaimStatus.uppercase().takeIf { it != "ACTIVE" && it.isNotBlank() }
                                    val logsForReceipt = serviceLogsByReceiptId[receipt.id].orEmpty()
                                    if (claimBadge != null || receipt.serviceLogNote.isNotBlank() || logsForReceipt.isNotEmpty()) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (claimBadge != null) {
                                                Text(
                                                    text = claimBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when (claimBadge) {
                                                        "CLAIMED" -> colors.warning
                                                        "REPLACED" -> colors.transfer
                                                        else -> colors.expense
                                                    }
                                                )
                                            }
                                            if (logsForReceipt.isNotEmpty()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(Radius.pill))
                                                        .background(colors.primaryContainer.copy(alpha = 0.7f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        .testTag("receipt_service_count_${receipt.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Build,
                                                        contentDescription = null,
                                                        tint = colors.onPrimaryContainer,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = "${logsForReceipt.size} log${if (logsForReceipt.size == 1) "" else "s"}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.onPrimaryContainer
                                                    )
                                                }
                                            }
                                            if (receipt.serviceLogNote.isNotBlank() && logsForReceipt.isEmpty()) {
                                                Text(
                                                    text = receipt.serviceLogNote.lines().first().take(36),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.inkSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                if (!selectionMode) {
                                    IconButton(
                                        onClick = {
                                            val summary = buildString {
                                                append(receipt.warrantyItemName?.takeIf { it.isNotBlank() } ?: "Receipt #${receipt.transactionId}")
                                                receipt.vendorName?.takeIf { it.isNotBlank() }?.let { append(" — $it") }
                                                exp?.let { append(" (Expiry: ${LocalDate.ofEpochDay(it)})") }
                                            }
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Warranty Info", summary))
                                            scope.launch { snackbarHostState.showSnackbar("Copied warranty details") }
                                        },
                                        modifier = Modifier
                                            .size(Sizes.minTouch)
                                            .testTag("receipt_copy_info_${receipt.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy item and vendor info",
                                            tint = colors.inkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (onShareClaimCard != null) {
                                        IconButton(
                                            onClick = { onShareClaimCard(receipt) },
                                            modifier = Modifier
                                                .size(Sizes.minTouch)
                                                .testTag("receipt_share_claim_${receipt.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VerifiedUser,
                                                contentDescription = "Share warranty claim card",
                                                tint = colors.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingReceipt?.let { receipt ->
        val logsForReceipt = serviceLogsByReceiptId[receipt.id].orEmpty()
        EditWarrantyDialog(
            receipt = receipt,
            serviceLogs = logsForReceipt,
            onAddServiceLog = onAddServiceLog?.let { addFn ->
                { status, note, costPaisa -> addFn(receipt.id, status, note, costPaisa) }
            },
            onDeleteServiceLog = onDeleteServiceLog,
            onSave = { item, vendor, expiryDay, remind, leadDays, claimStatus, serviceLog ->
                onUpdateWarranty(receipt, item, vendor, expiryDay, remind, leadDays, claimStatus, serviceLog)
                editingReceipt = null
            },
            onShareClaim = onShareClaimCard?.let { shareFn ->
                {
                    editingReceipt = null
                    shareFn(receipt)
                }
            },
            onDismiss = { editingReceipt = null }
        )
    }

    previewPacketReceipts?.let { chosen ->
        if (onExportPdfPacket != null) {
            WarrantyPacketPreviewDialog(
                receipts = chosen,
                transactionsById = transactionsById,
                onDismiss = { previewPacketReceipts = null },
                onConfirmShare = {
                    onExportPdfPacket(chosen)
                    previewPacketReceipts = null
                    selectionMode = false
                    selectedIds = emptySet()
                }
            )
        }
    }
}

@Composable
private fun WarrantyPacketPreviewDialog(
    receipts: List<ReceiptAttachmentEntity>,
    transactionsById: Map<Long, com.example.data.model.TransactionEntity>,
    onDismiss: () -> Unit,
    onConfirmShare: () -> Unit
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val moneyFmt = com.example.ui.theme.LocalMoneyFormat.current
    val items = remember(receipts, transactionsById) {
        com.example.core.export.WarrantyPacketItem.fromEntities(
            receipts = receipts,
            transactionsById = transactionsById,
            filesDir = context.filesDir
        )
    }
    val totalValue = remember(items) { items.mapNotNull { it.amountPaisa }.sum() }
    val missingPhotos = remember(items) { items.count { it.receiptFile == null } }
    val pageCount = items.size + 1

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = { Text("PDF Packet Preview ($pageCount pages)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(Radius.m),
                    color = colors.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Page 1: Cover Summary Table",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer
                        )
                        Text(
                            text = "${items.size} receipts · Total ${moneyFmt.format(totalValue)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onPrimaryContainer
                        )
                        if (missingPhotos > 0) {
                            Text(
                                text = "$missingPhotos photo(s) missing on disk — metadata preserved",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.warning
                            )
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(items, key = { _, it -> it.receiptId }) { index, item ->
                        val pageIdx = index + 2
                        val thumb by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
                            initialValue = null,
                            item.receiptFile?.absolutePath
                        ) {
                            val file = item.receiptFile ?: return@produceState
                            value = ReceiptThumbnailCache.loadThumbnail(file, targetPx = 128)
                        }
                        Surface(
                            shape = RoundedCornerShape(Radius.s),
                            color = glass.subtleFill,
                            border = BorderStroke(1.dp, glass.borderEdge),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val img = thumb
                                if (img != null) {
                                    Image(
                                        bitmap = img,
                                        contentDescription = "Thumbnail for ${item.itemName}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(colors.surfaceSunken)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                            contentDescription = null,
                                            tint = colors.inkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Page $pageIdx · ${item.itemName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "${item.vendorName} · ${item.statusLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                }
                                Text(
                                    text = item.amountPaisa?.let { moneyFmt.format(it) } ?: "—",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmShare,
                modifier = Modifier
                    .heightIn(min = Sizes.minTouch)
                    .testTag("receipt_preview_share_pdf_button")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share PDF")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun EditWarrantyDialog(
    receipt: ReceiptAttachmentEntity,
    serviceLogs: List<ReceiptServiceLogEntity>,
    onAddServiceLog: ((status: String, note: String, costPaisa: Long) -> Unit)?,
    onDeleteServiceLog: ((ReceiptServiceLogEntity) -> Unit)?,
    onSave: (String?, String?, Long?, Boolean, Int, String, String) -> Unit,
    onShareClaim: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val datePrefs = LocalDatePrefs.current
    val moneyFormat = LocalMoneyFormat.current
    var itemName by remember { mutableStateOf(receipt.warrantyItemName.orEmpty()) }
    var vendor by remember { mutableStateOf(receipt.vendorName.orEmpty()) }
    var expiryText by remember {
        mutableStateOf(
            receipt.warrantyExpiryEpochDay?.let { LocalDate.ofEpochDay(it).toString() }.orEmpty()
        )
    }
    var remind by remember { mutableStateOf(receipt.warrantyReminderEnabled) }
    var alertLeadDays by remember { mutableStateOf(receipt.warrantyAlertLeadDays.let { if (it in setOf(7, 14, 30)) it else 14 }) }
    var claimStatus by remember {
        mutableStateOf(receipt.warrantyClaimStatus.uppercase().takeIf { it in CLAIM_STATUS_OPTIONS } ?: "ACTIVE")
    }
    var serviceLogNote by remember { mutableStateOf(receipt.serviceLogNote) }
    var newLogStatus by remember { mutableStateOf("SERVICED") }
    var newLogNote by remember { mutableStateOf("") }
    var newLogCostText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = { Text(stringResource(R.string.warranty_edit_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it.take(60) },
                    label = { Text("Item name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = vendor,
                    onValueChange = { vendor = it.take(60) },
                    label = { Text("Store / Vendor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = expiryText,
                    onValueChange = { expiryText = it.take(10) },
                    label = { Text("Expiry (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Claim status", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    CLAIM_STATUS_OPTIONS.forEach { st ->
                        val selected = claimStatus == st
                        Surface(
                            shape = RoundedCornerShape(Radius.pill),
                            color = if (selected) colors.primaryContainer else glass.subtleFill,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.primary else glass.borderEdge),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.pill))
                                .clickable { claimStatus = st }
                                .testTag("warranty_claim_status_$st")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = st.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.onPrimaryContainer else colors.ink
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = serviceLogNote,
                    onValueChange = { serviceLogNote = it.take(500) },
                    label = { Text("Summary / claim notes") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("warranty_service_log_input")
                )

                // Dated Repair & Service Timeline (Room v13)
                if (onAddServiceLog != null || serviceLogs.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = glass.subtleFill,
                        border = BorderStroke(1.dp, glass.borderEdge),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("warranty_service_timeline_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Service Timeline (${serviceLogs.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                            }
                            if (serviceLogs.isNotEmpty()) {
                                serviceLogs
                                    .sortedByDescending { it.epochDay }
                                    .forEach { log ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(Radius.s))
                                                .background(colors.surface)
                                                .padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = log.status.lowercase().replaceFirstChar { it.uppercase() },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.primary
                                                    )
                                                    Text(
                                                        text = datePrefs.formatDate(LocalDate.ofEpochDay(log.epochDay), "d MMM yyyy"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.inkSecondary
                                                    )
                                                    if (log.costPaisa > 0L) {
                                                        Text(
                                                            text = moneyFormat.format(log.costPaisa),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = colors.expense
                                                        )
                                                    }
                                                }
                                                if (log.note.isNotBlank()) {
                                                    Text(
                                                        text = log.note,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.ink
                                                    )
                                                }
                                            }
                                            if (onDeleteServiceLog != null) {
                                                IconButton(
                                                    onClick = { onDeleteServiceLog(log) },
                                                    modifier = Modifier
                                                        .size(Sizes.minTouch)
                                                        .testTag("service_log_delete_${log.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.DeleteOutline,
                                                        contentDescription = "Delete service log",
                                                        tint = colors.inkSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                            }
                            if (onAddServiceLog != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SERVICE_LOG_STATUS_OPTIONS.forEach { statusOpt ->
                                        val selected = newLogStatus == statusOpt
                                        Surface(
                                            shape = RoundedCornerShape(Radius.pill),
                                            color = if (selected) colors.primaryContainer else colors.surface,
                                            border = BorderStroke(
                                                if (selected) 1.5.dp else 1.dp,
                                                if (selected) colors.primary else glass.borderEdge
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = Sizes.minTouch)
                                                .clip(RoundedCornerShape(Radius.pill))
                                                .clickable { newLogStatus = statusOpt }
                                                .testTag("service_log_status_$statusOpt")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 10.dp)
                                            ) {
                                                Text(
                                                    text = statusOpt.lowercase().replaceFirstChar { it.uppercase() },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) colors.onPrimaryContainer else colors.ink
                                                )
                                            }
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = newLogNote,
                                    onValueChange = { newLogNote = it.take(180) },
                                    label = { Text("Repair / inspection note") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("service_log_new_note_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = newLogCostText,
                                        onValueChange = { newLogCostText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10) },
                                        label = { Text("Cost (optional)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("service_log_new_cost_input")
                                    )
                                    Button(
                                        onClick = {
                                            val costPaisa = ((newLogCostText.toDoubleOrNull() ?: 0.0) * 100.0).toLong().coerceAtLeast(0L)
                                            onAddServiceLog(newLogStatus, newLogNote.trim(), costPaisa)
                                            newLogNote = ""
                                            newLogCostText = ""
                                        },
                                        enabled = newLogNote.isNotBlank() || newLogCostText.isNotBlank(),
                                        modifier = Modifier
                                            .heightIn(min = Sizes.minTouch)
                                            .testTag("service_log_add_button")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add")
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Add to Dues Calendar", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                    Switch(checked = remind, onCheckedChange = { remind = it }, colors = hisaabSwitchColors())
                }
                if (remind) {
                    Text("Alert lead time", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7, 14, 30).forEach { days ->
                            val selected = alertLeadDays == days
                            Surface(
                                shape = RoundedCornerShape(Radius.pill),
                                color = if (selected) colors.primaryContainer else glass.subtleFill,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) colors.primary else glass.borderEdge),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .clickable { alertLeadDays = days }
                                    .testTag("warranty_lead_days_$days")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${days}d",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimaryContainer else colors.ink
                                    )
                                }
                            }
                        }
                    }
                }
                if (onShareClaim != null) {
                    TextButton(
                        onClick = onShareClaim,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .testTag("warranty_share_claim_card_button")
                    ) {
                        Text("Share Claim Card (PNG)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val expiryDay = runCatching { LocalDate.parse(expiryText.trim()).toEpochDay() }.getOrNull()
                    onSave(itemName, vendor, expiryDay, remind, alertLeadDays, claimStatus, serviceLogNote)
                },
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
