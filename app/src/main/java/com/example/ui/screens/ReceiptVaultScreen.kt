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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ReceiptAttachmentEntity
import com.example.ui.components.EmptyState
import com.example.ui.components.GlassTopBar
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalDatePrefs
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.time.LocalDate

private enum class WarrantyFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    EXPIRING("Soon"),
    EXPIRED("Expired")
}

@Composable
fun ReceiptVaultScreen(
    receipts: List<ReceiptAttachmentEntity>,
    onUpdateWarranty: (
        receipt: ReceiptAttachmentEntity,
        itemName: String?,
        vendorName: String?,
        expiryEpochDay: Long?,
        reminderEnabled: Boolean
    ) -> Unit,
    onNavigateBack: () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val datePrefs = LocalDatePrefs.current
    val todayDay = remember { LocalDate.now().toEpochDay() }
    var filter by remember { mutableStateOf(WarrantyFilter.ALL) }
    var search by remember { mutableStateOf("") }
    var editingReceipt by remember { mutableStateOf<ReceiptAttachmentEntity?>(null) }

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
        topBar = {
            GlassTopBar(
                title = stringResource(R.string.receipt_vault_title),
                subtitle = stringResource(R.string.receipt_vault_subtitle),
                onBack = onNavigateBack
            )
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
                EmptyState(
                    icon = Icons.Default.ReceiptLong,
                    title = stringResource(R.string.receipt_vault_empty_title),
                    body = stringResource(R.string.receipt_vault_empty_body),
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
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
                            exp <= todayDay + 30L -> stringResource(R.string.warranty_expiring_days, (exp - todayDay).toInt())
                            else -> stringResource(R.string.warranty_until, datePrefs.formatDate(LocalDate.ofEpochDay(exp), "d MMM yyyy"))
                        }
                        val statusColor = when {
                            exp == null -> colors.inkSecondary
                            exp < todayDay -> colors.expense
                            exp <= todayDay + 30L -> colors.warning
                            else -> colors.income
                        }
                        Surface(
                            shape = RoundedCornerShape(Radius.m),
                            color = glass.cardFill,
                            border = BorderStroke(1.dp, glass.borderEdge),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Radius.m))
                                .clickable { editingReceipt = receipt }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (exp != null) Icons.Default.VerifiedUser else Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(24.dp)
                                )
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
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingReceipt?.let { receipt ->
        EditWarrantyDialog(
            receipt = receipt,
            onSave = { item, vendor, expiryDay, remind ->
                onUpdateWarranty(receipt, item, vendor, expiryDay, remind)
                editingReceipt = null
            },
            onDismiss = { editingReceipt = null }
        )
    }
}

@Composable
private fun EditWarrantyDialog(
    receipt: ReceiptAttachmentEntity,
    onSave: (String?, String?, Long?, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    var itemName by remember { mutableStateOf(receipt.warrantyItemName.orEmpty()) }
    var vendor by remember { mutableStateOf(receipt.vendorName.orEmpty()) }
    var expiryText by remember {
        mutableStateOf(
            receipt.warrantyExpiryEpochDay?.let { LocalDate.ofEpochDay(it).toString() }.orEmpty()
        )
    }
    var remind by remember { mutableStateOf(receipt.warrantyReminderEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = { Text(stringResource(R.string.warranty_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Add to Dues Calendar", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                    Switch(checked = remind, onCheckedChange = { remind = it }, colors = hisaabSwitchColors())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val expiryDay = runCatching { LocalDate.parse(expiryText.trim()).toEpochDay() }.getOrNull()
                    onSave(itemName, vendor, expiryDay, remind)
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
