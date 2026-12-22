package com.example.ui.screens.debt

import com.example.ui.util.showDatePickerSafely
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.finance.KarzCalculator
import com.example.data.model.AccountEntity
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtKind
import com.example.core.money.PkrFormatter
import kotlinx.coroutines.launch
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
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
    remainingItemQuantity: Double? = null,
    onSaveReceiptImage: (suspend (Uri) -> String?)? = null,
    onDismiss: () -> Unit,
    onConfirm: (amountPaisa: Long, dateEpochMs: Long, accountId: Long?, recordCash: Boolean, note: String) -> Unit,
    onConfirmWithMeta: ((amountPaisa: Long, dateEpochMs: Long, accountId: Long?, recordCash: Boolean, note: String, returnedItemQuantity: Double?, receiptPath: String?) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locale = Locale.getDefault()
    val dateFormatter = remember(locale) { SimpleDateFormat("MMM dd, yyyy", locale) }
    val isItemService = debt.kind == DebtKind.ITEM_SERVICE
    val safeRemainingQty = remainingItemQuantity?.takeIf { it > 0.0 }
    val trackItemQty = isItemService && safeRemainingQty != null

    var amountInput by remember {
        mutableStateOf(if (initialFullAmount) PkrFormatter.toDecimalString(maxAmountPaisa) else "")
    }
    var qtyInput by remember {
        mutableStateOf(
            if (initialFullAmount && safeRemainingQty != null) KarzCalculator.formatQuantity(safeRemainingQty)
            else ""
        )
    }
    var note by remember { mutableStateOf("") }
    var dateEpochMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var recordCashMovement by remember { mutableStateOf(debt.kind == DebtKind.MONEY && accounts.isNotEmpty()) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var receiptPath by remember { mutableStateOf<String?>(null) }
    var attempted by remember { mutableStateOf(false) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && onSaveReceiptImage != null) {
            scope.launch {
                receiptPath = onSaveReceiptImage(uri)
            }
        }
    }

    val amountPaisa = PkrFormatter.parsePaisa(amountInput) ?: 0L
    val parsedQty = qtyInput.toDoubleOrNull()?.takeIf { it > 0.0 }
    val qtyError = if (attempted && safeRemainingQty != null && qtyInput.isNotBlank()) {
        when {
            parsedQty == null -> "Enter a valid quantity greater than 0"
            parsedQty > safeRemainingQty + 0.001 ->
                "Cannot exceed remaining ${KarzCalculator.formatQuantityWithUnit(safeRemainingQty, debt.itemUnit)}"
            else -> null
        }
    } else null
    val isAmountValid = amountPaisa > 0L && amountPaisa <= maxAmountPaisa
    val isValid = isAmountValid && qtyError == null
    val amountError = if (attempted && !isAmountValid) {
        if (amountPaisa <= 0L) "Enter a settlement amount greater than 0"
        else "Amount cannot exceed ${PkrFormatter.formatPaisa(maxAmountPaisa)}"
    } else null

    val dialogTitle = when {
        isItemService -> if (initialFullAmount) "Mark Item / Service Settled" else "Record Partial Item Return"
        debt.direction == DebtDirection.I_TOOK -> if (initialFullAmount) "Mark as Paid Back" else "Record Partial Repayment"
        else -> if (initialFullAmount) "Mark as Received in Full" else "Record Partial Receipt"
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = dialogTitle,
        subtitle = buildString {
            append("Outstanding: ${PkrFormatter.formatPaisa(maxAmountPaisa)}")
            if (trackItemQty) {
                append(" · ${KarzCalculator.formatQuantityWithUnit(remainingItemQuantity, debt.itemUnit)} left")
            }
        },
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
                    if (!isValid) return@GlassButton
                    val resolvedAcc = if (recordCashMovement) selectedAccountId else null
                    if (onConfirmWithMeta != null) {
                        onConfirmWithMeta(
                            amountPaisa,
                            dateEpochMs,
                            resolvedAcc,
                            recordCashMovement,
                            note.trim(),
                            if (trackItemQty) parsedQty else null,
                            receiptPath
                        )
                    } else {
                        onConfirm(
                            amountPaisa,
                            dateEpochMs,
                            resolvedAcc,
                            recordCashMovement,
                            note.trim()
                        )
                    }
                },
                variant = GlassButtonVariant.Primary,
                testTag = "confirm_repayment_button"
            ) {
                Text("Confirm")
            }
        }
    ) {
        if (safeRemainingQty != null) {
            val unitLabel = debt.itemUnit.ifBlank { "units" }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val allQty = safeRemainingQty
                Box(
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(8.dp))
                        .background(glass.subtleFill)
                        .clickable {
                            qtyInput = KarzCalculator.formatQuantity(allQty)
                            amountInput = PkrFormatter.toDecimalString(maxAmountPaisa)
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Return All (${KarzCalculator.formatQuantity(allQty)})", style = MaterialTheme.typography.labelSmall, color = colors.ink)
                }
                if (allQty >= 2.0) {
                    val halfQty = KarzCalculator.roundQuantity(allQty / 2.0)
                    Box(
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, glass.borderEdge, RoundedCornerShape(8.dp))
                            .background(glass.subtleFill)
                            .clickable {
                                qtyInput = KarzCalculator.formatQuantity(halfQty)
                                val est = KarzCalculator.proportionalValuePaisa(maxAmountPaisa, halfQty, allQty)
                                amountInput = PkrFormatter.toDecimalString(est)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("50% (${KarzCalculator.formatQuantity(halfQty)})", style = MaterialTheme.typography.labelSmall, color = colors.ink)
                    }
                }
            }

            OutlinedTextField(
                value = qtyInput,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,3}$"""))) {
                        qtyInput = input
                        val q = input.toDoubleOrNull()
                        if (q != null && q > 0.0) {
                            val est = KarzCalculator.proportionalValuePaisa(maxAmountPaisa, q, safeRemainingQty)
                            amountInput = PkrFormatter.toDecimalString(est)
                        }
                    }
                },
                label = { Text("Returned Quantity ($unitLabel)") },
                singleLine = true,
                isError = qtyError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = hisaabOutlinedTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("repayment_item_quantity_input")
            )
            InlineErrorText(qtyError)
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, if (amountPaisa == maxAmountPaisa) colors.primary else glass.borderEdge, RoundedCornerShape(8.dp))
                        .background(if (amountPaisa == maxAmountPaisa) colors.primaryContainer else glass.subtleFill)
                        .clickable { amountInput = PkrFormatter.toDecimalString(maxAmountPaisa) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Full (${PkrFormatter.formatPaisa(maxAmountPaisa)})",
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
                            .border(1.dp, if (amountPaisa == halfPaisa) colors.primary else glass.borderEdge, RoundedCornerShape(8.dp))
                            .background(if (amountPaisa == halfPaisa) colors.primaryContainer else glass.subtleFill)
                            .clickable { amountInput = PkrFormatter.toDecimalString(halfPaisa) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "50% (${PkrFormatter.formatPaisa(halfPaisa)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (amountPaisa == halfPaisa) colors.onPrimaryContainer else colors.ink
                        )
                    }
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
            label = { Text(if (isItemService) "Settled Reference Value (PKR) *" else "Payment Amount (PKR) *") },
            singleLine = true,
            isError = amountError != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = hisaabOutlinedTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        InlineErrorText(amountError)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .clip(RoundedCornerShape(8.dp))
                .background(glass.subtleFill)
                .border(1.dp, glass.borderEdge, RoundedCornerShape(8.dp))
                .clickable {
                    val cal = Calendar.getInstance().apply { timeInMillis = dateEpochMs }
                    context.showDatePickerSafely(
                        year = cal.get(Calendar.YEAR),
                        monthZeroIndexed = cal.get(Calendar.MONTH),
                        dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                        onDateSet = { y, m, d ->
                            val newCal = Calendar.getInstance().apply { set(y, m, d) }
                            dateEpochMs = newCal.timeInMillis
                        }
                    )
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkSecondary)
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Date: ${dateFormatter.format(Date(dateEpochMs))}", style = MaterialTheme.typography.bodySmall, color = colors.ink)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isItemService) "Also record cash settlement in wallet" else "Track cash in account",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.ink
                )
                if (isItemService) {
                    Text(
                        text = "Off by default for item returns",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }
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
                            .border(1.dp, if (sel) colors.primary else glass.borderEdge, RoundedCornerShape(8.dp))
                            .background(if (sel) colors.primaryContainer else glass.subtleFill)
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

@Composable
fun DebtAdvanceDialog(
    debt: DebtEntity,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onConfirm: (amountPaisa: Long, dateEpochMs: Long, accountId: Long?, recordCash: Boolean, note: String) -> Unit,
    onSaveReceiptImage: (suspend (Uri) -> String?)? = null,
    onConfirmWithMeta: ((amountPaisa: Long, dateEpochMs: Long, accountId: Long?, recordCash: Boolean, note: String, addedItemQuantity: Double?, receiptPath: String?) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locale = Locale.getDefault()
    val dateFormatter = remember(locale) { SimpleDateFormat("MMM dd, yyyy", locale) }
    val isItemService = debt.kind == DebtKind.ITEM_SERVICE

    var amountInput by remember { mutableStateOf("") }
    var addedQtyInput by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var dateEpochMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var recordCashMovement by remember { mutableStateOf(debt.kind == DebtKind.MONEY && accounts.isNotEmpty()) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var receiptPath by remember { mutableStateOf<String?>(null) }
    var attempted by remember { mutableStateOf(false) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && onSaveReceiptImage != null) {
            scope.launch {
                receiptPath = onSaveReceiptImage(uri)
            }
        }
    }

    val amountPaisa = PkrFormatter.parsePaisa(amountInput) ?: 0L
    val parsedAddedQty = addedQtyInput.toDoubleOrNull()?.takeIf { it > 0.0 }
    val isValid = amountPaisa > 0L && (!isItemService || addedQtyInput.isBlank() || parsedAddedQty != null)

    GlassDialog(
        onDismissRequest = onDismiss,
        title = when {
            isItemService -> if (debt.direction == DebtDirection.I_GAVE) "Add Additional Item / Credit" else "Receive Additional Item / Credit"
            debt.direction == DebtDirection.I_GAVE -> "Give Additional Money"
            else -> "Borrow Additional Money"
        },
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
                    if (!isValid) return@GlassButton
                    val resolvedAcc = if (recordCashMovement) selectedAccountId else null
                    if (onConfirmWithMeta != null) {
                        onConfirmWithMeta(
                            amountPaisa,
                            dateEpochMs,
                            resolvedAcc,
                            recordCashMovement,
                            note.trim(),
                            if (isItemService) parsedAddedQty else null,
                            receiptPath
                        )
                    } else {
                        onConfirm(
                            amountPaisa,
                            dateEpochMs,
                            resolvedAcc,
                            recordCashMovement,
                            note.trim()
                        )
                    }
                },
                variant = GlassButtonVariant.Primary
            ) {
                Text("Confirm Advance")
            }
        }
    ) {
        if (isItemService) {
            OutlinedTextField(
                value = addedQtyInput,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,3}$"""))) {
                        addedQtyInput = input
                    }
                },
                label = { Text("Additional Quantity (${debt.itemUnit.ifBlank { "units" }}) (Opt.)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = hisaabOutlinedTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = amountInput,
            onValueChange = { input ->
                if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                    amountInput = input
                }
            },
            label = { Text(if (isItemService) "Added Reference Value (PKR) *" else "Advance Amount (PKR) *") },
            singleLine = true,
            isError = attempted && amountPaisa <= 0L,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            colors = hisaabOutlinedTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        if (attempted && amountPaisa <= 0L) {
            InlineErrorText("Enter a valid amount greater than 0")
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .clip(RoundedCornerShape(8.dp))
                .background(glass.subtleFill)
                .border(1.dp, glass.borderEdge, RoundedCornerShape(8.dp))
                .clickable {
                    val cal = Calendar.getInstance().apply { timeInMillis = dateEpochMs }
                    context.showDatePickerSafely(
                        year = cal.get(Calendar.YEAR),
                        monthZeroIndexed = cal.get(Calendar.MONTH),
                        dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                        onDateSet = { y, m, d ->
                            val newCal = Calendar.getInstance().apply { set(y, m, d) }
                            dateEpochMs = newCal.timeInMillis
                        }
                    )
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.inkSecondary)
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Date: ${dateFormatter.format(Date(dateEpochMs))}", style = MaterialTheme.typography.bodySmall, color = colors.ink)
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
                            .border(1.dp, if (sel) colors.primary else glass.borderEdge, RoundedCornerShape(8.dp))
                            .background(if (sel) colors.primaryContainer else glass.subtleFill)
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
