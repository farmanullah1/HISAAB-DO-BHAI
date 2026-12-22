package com.example.ui.screens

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccountEntity
import com.example.data.model.DebtDirection
import com.example.core.money.PkrFormatter
import com.example.data.model.DebtKind
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassTopBar
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class KarzConsiderationType(val label: String, val subtitle: String) {
    MONEY("Money (Cash)", "Cash or bank funds"),
    ITEM_ON_CREDIT("Item / Bill on Credit", "Groceries, food, or paid bill"),
    NON_CASH_VALUE("Other Value", "Agreed goods or services")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddKarzScreen(
    initialDirection: DebtDirection,
    accounts: List<AccountEntity>,
    initialAmountPaisa: Long? = null,
    initialDescription: String = "",
    onSaveDebt: (
        personName: String,
        direction: DebtDirection,
        amountPaisa: Long,
        dateEpochMs: Long,
        dueDateEpochMs: Long?,
        description: String,
        phoneNumber: String,
        notes: String,
        accountId: Long?,
        recordCashMovement: Boolean,
        kind: DebtKind,
        itemDescription: String,
        itemQuantity: Double?,
        itemUnit: String,
        estimatedValuePaisa: Long?
    ) -> Unit,
    onNavigateBack: () -> Unit,
    onSaveReceiptImage: (suspend (Uri) -> String?)? = null,
    onSaveDebtWithReceipt: ((
        personName: String,
        direction: DebtDirection,
        amountPaisa: Long,
        dateEpochMs: Long,
        dueDateEpochMs: Long?,
        description: String,
        phoneNumber: String,
        notes: String,
        accountId: Long?,
        recordCashMovement: Boolean,
        kind: DebtKind,
        itemDescription: String,
        itemQuantity: Double?,
        itemUnit: String,
        estimatedValuePaisa: Long?,
        receiptPath: String?
    ) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locale = Locale.getDefault()
    val dateFormatter = remember(locale) { SimpleDateFormat("MMM dd, yyyy", locale) }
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

    var direction by remember { mutableStateOf(initialDirection) }
    var considerationType by remember { mutableStateOf(KarzConsiderationType.MONEY) }
    var personName by remember { mutableStateOf("") }
    var amountInput by remember(initialAmountPaisa) {
        val text = initialAmountPaisa?.takeIf { it > 0L }?.let { p ->
            val whole = p / 100L
            val cents = (p % 100L).toInt()
            if (cents == 0) whole.toString() else "$whole.${cents.toString().padStart(2, '0')}"
        } ?: ""
        mutableStateOf(text)
    }
    var itemDescription by remember { mutableStateOf("") }
    var itemQuantityInput by remember { mutableStateOf("") }
    var itemUnit by remember { mutableStateOf("") }

    var dateEpochMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var hasDueDate by remember { mutableStateOf(false) }
    var dueDateEpochMs by remember { mutableStateOf<Long?>(null) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    var phoneNumber by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var recordCashMovement by remember { mutableStateOf(true) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }

    var showReviewDialog by remember { mutableStateOf(false) }
    var submitAttempted by remember { mutableStateOf(false) }

    val isCash = considerationType == KarzConsiderationType.MONEY
    val amountPaisa = PkrFormatter.parsePaisa(amountInput) ?: 0L
    val personError = if (submitAttempted && personName.isBlank()) "Person name is required" else null
    val amountError = if (submitAttempted && amountPaisa <= 0L) {
        if (isCash) "Enter a valid amount greater than 0" else "Enter an estimated PKR reference value greater than 0"
    } else null
    val itemDescError = if (submitAttempted && !isCash && itemDescription.isBlank() && description.isBlank()) {
        "Describe the item, bill, or service"
    } else null
    val needsAccount = recordCashMovement && isCash
    val accountError = if (submitAttempted && needsAccount && selectedAccountId == null) {
        "Select or create an account to track cash"
    } else null
    val isFormValid = personName.isNotBlank() &&
        amountPaisa > 0L &&
        (isCash || itemDescription.isNotBlank() || description.isNotBlank()) &&
        (!needsAccount || selectedAccountId != null)

    val isGave = direction == DebtDirection.I_GAVE
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            GlassTopBar(
                title = if (isGave) "Record Debt Given" else "Record Debt Taken",
                subtitle = if (isGave) "Track money or credit lent to someone" else "Track money or credit borrowed",
                onBack = onNavigateBack,
                backTestTag = "add_karz_back_button"
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.l, vertical = Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.l)
        ) {
            GlassCard(
                variant = GlassVariant.Card,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isGave) colors.primaryContainer else Color.Transparent)
                            .then(if (isGave) Modifier.border(1.dp, colors.primary, RoundedCornerShape(12.dp)) else Modifier)
                            .clickable { direction = DebtDirection.I_GAVE }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CallMade,
                                contentDescription = null,
                                tint = if (isGave) colors.primary else colors.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "I Gave (Lent)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isGave) colors.onPrimaryContainer else colors.inkSecondary,
                                fontWeight = if (isGave) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (!isGave) colors.primaryContainer else Color.Transparent)
                            .then(if (!isGave) Modifier.border(1.dp, colors.primary, RoundedCornerShape(12.dp)) else Modifier)
                            .clickable { direction = DebtDirection.I_TOOK }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CallReceived,
                                contentDescription = null,
                                tint = if (!isGave) colors.primary else colors.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "I Took (Borrowed)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (!isGave) colors.onPrimaryContainer else colors.inkSecondary,
                                fontWeight = if (!isGave) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isGave) "What are you providing to this person? *" else "What did you receive from this person? *",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.ink,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KarzConsiderationType.entries.forEach { type ->
                        val isSelected = considerationType == type
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) colors.primaryContainer else glass.cardFill)
                                .border(
                                    1.dp,
                                    if (isSelected) colors.primary else glass.borderEdge,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    considerationType = type
                                    recordCashMovement = (type == KarzConsiderationType.MONEY)
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp)
                                .testTag("consideration_${type.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = type.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (isSelected) colors.primary else colors.inkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (!isCash) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accentContainer)
                            .border(0.75.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Non-cash obligation: Tracks item/service in Karz without altering your wallet or bank balance.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.ink
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = personName,
                    onValueChange = { personName = it },
                    label = { Text("Person's Name *") },
                    placeholder = { Text("e.g. Ahmed, Tariq, Uncle Aslam") },
                    singleLine = true,
                    isError = personError != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_person_name_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = hisaabOutlinedTextFieldColors()
                )
                InlineErrorText(personError)
            }

            if (!isCash) {
                GlassCard(
                    variant = GlassVariant.Subtle,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Item or Service Details",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                        OutlinedTextField(
                            value = itemDescription,
                            onValueChange = { itemDescription = it },
                            label = { Text("Item / Service Name *") },
                            placeholder = { Text("e.g. Wheat sacks, Lunch bill, Laptop repair") },
                            singleLine = true,
                            isError = itemDescError != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("debt_item_description_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = hisaabOutlinedTextFieldColors()
                        )
                        InlineErrorText(itemDescError)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = itemQuantityInput,
                                onValueChange = { input ->
                                    if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                        itemQuantityInput = input
                                    }
                                },
                                label = { Text("Quantity (Opt.)") },
                                placeholder = { Text("e.g. 2") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("debt_item_quantity_input"),
                                shape = RoundedCornerShape(12.dp),
                                colors = hisaabOutlinedTextFieldColors()
                            )
                            OutlinedTextField(
                                value = itemUnit,
                                onValueChange = { itemUnit = it },
                                label = { Text("Unit (Opt.)") },
                                placeholder = { Text("e.g. sacks, kg, hrs") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("debt_item_unit_input"),
                                shape = RoundedCornerShape(12.dp),
                                colors = hisaabOutlinedTextFieldColors()
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            amountInput = input
                        }
                    },
                    label = {
                        Text(if (isCash) "Amount (PKR) *" else "Estimated Reference Value (PKR) *")
                    },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    isError = amountError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    leadingIcon = {
                        Text(
                            text = "Rs.",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_amount_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = hisaabOutlinedTextFieldColors()
                )
                InlineErrorText(amountError)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(12.dp))
                        .background(glass.cardFill)
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(12.dp))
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
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isGave) "Given Date" else "Received Date",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = dateFormatter.format(Date(dateEpochMs)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.ink
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(12.dp))
                        .background(glass.cardFill)
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(12.dp))
                        .clickable {
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = dueDateEpochMs ?: (System.currentTimeMillis() + 14 * 86400000L)
                            }
                            context.showDatePickerSafely(
                                year = cal.get(Calendar.YEAR),
                                monthZeroIndexed = cal.get(Calendar.MONTH),
                                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                                onDateSet = { y, m, d ->
                                    val newCal = Calendar.getInstance().apply { set(y, m, d) }
                                    dueDateEpochMs = newCal.timeInMillis
                                    hasDueDate = true
                                }
                            )
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = if (hasDueDate) colors.primary else colors.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Due Date",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        val selectedDueMs = dueDateEpochMs
                        Text(
                            text = if (hasDueDate && selectedDueMs != null) {
                                dateFormatter.format(Date(selectedDueMs))
                            } else {
                                "Optional (None)"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (hasDueDate) colors.ink else colors.inkSecondary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Reason or Purpose (Optional)") },
                placeholder = { Text("e.g. Emergency medical, rent help, business loan") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("debt_description_input"),
                shape = RoundedCornerShape(12.dp),
                colors = hisaabOutlinedTextFieldColors()
            )

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it },
                label = { Text("Contact Phone (Optional)") },
                placeholder = { Text("e.g. 0300-1234567") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("debt_phone_input"),
                shape = RoundedCornerShape(12.dp),
                colors = hisaabOutlinedTextFieldColors()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Additional Notes (Optional)") },
                placeholder = { Text("e.g. Promissory agreement, installments agreed") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("debt_notes_input"),
                shape = RoundedCornerShape(12.dp),
                colors = hisaabOutlinedTextFieldColors()
            )

            if (onSaveReceiptImage != null) {
                GlassCard(
                    variant = GlassVariant.Subtle,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AttachFile,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (receiptPath != null) "Receipt / proof attached" else "Attach Receipt or Proof (Opt.)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.ink
                            )
                        }
                        if (receiptPath != null) {
                            IconButton(
                                onClick = { receiptPath = null },
                                modifier = Modifier.size(Sizes.minTouch)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove receipt", tint = colors.inkSecondary)
                            }
                        } else {
                            GlassButton(
                                onClick = {
                                    runCatching {
                                        receiptPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                },
                                variant = GlassButtonVariant.Tonal,
                                testTag = "add_karz_attach_receipt_button"
                            ) {
                                Text("Attach", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            if (isCash) {
                GlassCard(
                    variant = GlassVariant.Card,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Track Cash Movement in Account",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink
                            )
                            Text(
                                text = if (recordCashMovement) {
                                    if (isGave) "Deducts money from selected account as a loan asset"
                                    else "Adds borrowed money to selected account as a liability"
                                } else {
                                    "Historical debt: tracks balance without altering cash ledger"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }

                        Switch(
                            checked = recordCashMovement,
                            onCheckedChange = { recordCashMovement = it },
                            colors = hisaabSwitchColors(),
                            modifier = Modifier.testTag("debt_record_cash_toggle")
                        )
                    }

                    if (recordCashMovement) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isGave) "Paid from account:" else "Deposited into account:",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            accounts.forEach { acc ->
                                val isSelected = selectedAccountId == acc.id
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) colors.primaryContainer else glass.subtleFill)
                                        .border(
                                            1.dp,
                                            if (isSelected) colors.primary else glass.borderEdge,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedAccountId = acc.id }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                        InlineErrorText(accountError, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            } else {
                GlassCard(
                    variant = GlassVariant.Subtle,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = "Reference only — does not change your balance",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Non-cash obligations (items or services) track liability in Karz without debiting or crediting any bank or cash account.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            GlassButton(
                onClick = {
                    submitAttempted = true
                    if (isFormValid) {
                        showReviewDialog = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                variant = if (isFormValid) GlassButtonVariant.Primary else GlassButtonVariant.Quiet,
                testTag = "debt_review_and_save_button",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            ) {
                Text(
                    text = "Review & Save Karz",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showReviewDialog) {
        val selectedAccName = accounts.find { it.id == selectedAccountId }?.name ?: "None"
        val resolvedItemDesc = itemDescription.trim().ifBlank { description.trim() }.ifBlank {
            if (considerationType == KarzConsiderationType.ITEM_ON_CREDIT) "Item/Expense on credit"
            else "Non-cash value on credit"
        }
        val parsedQty = itemQuantityInput.toDoubleOrNull()
        val finalDesc = description.trim().ifBlank {
            if (!isCash) resolvedItemDesc else ""
        }
        val effectiveCashMovement = recordCashMovement && isCash
        val resolvedKind = if (isCash) DebtKind.MONEY else DebtKind.ITEM_SERVICE

        GlassDialog(
            onDismissRequest = { showReviewDialog = false },
            title = "Confirm Karz Record",
            subtitle = if (isCash) "Cash loan entry" else "Non-cash item / service obligation",
            actions = {
                TextButton(
                    onClick = { showReviewDialog = false },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
                GlassButton(
                    onClick = {
                        showReviewDialog = false
                        val resolvedDue = if (hasDueDate) dueDateEpochMs else null
                        val resolvedAcc = if (effectiveCashMovement) selectedAccountId else null
                        val resolvedItemDescVal = if (resolvedKind == DebtKind.ITEM_SERVICE) resolvedItemDesc else ""
                        val resolvedQtyVal = if (resolvedKind == DebtKind.ITEM_SERVICE) parsedQty else null
                        val resolvedUnitVal = if (resolvedKind == DebtKind.ITEM_SERVICE) itemUnit.trim() else ""
                        val resolvedEstVal = if (resolvedKind == DebtKind.ITEM_SERVICE) amountPaisa else null
                        if (onSaveDebtWithReceipt != null) {
                            onSaveDebtWithReceipt(
                                personName.trim(),
                                direction,
                                amountPaisa,
                                dateEpochMs,
                                resolvedDue,
                                finalDesc,
                                phoneNumber.trim(),
                                notes.trim(),
                                resolvedAcc,
                                effectiveCashMovement,
                                resolvedKind,
                                resolvedItemDescVal,
                                resolvedQtyVal,
                                resolvedUnitVal,
                                resolvedEstVal,
                                receiptPath
                            )
                        } else {
                            onSaveDebt(
                                personName.trim(),
                                direction,
                                amountPaisa,
                                dateEpochMs,
                                resolvedDue,
                                finalDesc,
                                phoneNumber.trim(),
                                notes.trim(),
                                resolvedAcc,
                                effectiveCashMovement,
                                resolvedKind,
                                resolvedItemDescVal,
                                resolvedQtyVal,
                                resolvedUnitVal,
                                resolvedEstVal
                            )
                        }
                    },
                    variant = GlassButtonVariant.Primary,
                    testTag = "confirm_save_debt_button"
                ) {
                    Text("Confirm & Save")
                }
            }
        ) {
            Text(
                text = if (isGave) {
                    if (isCash) {
                        "You are recording that you gave ${PkrFormatter.formatPaisa(amountPaisa)} to $personName."
                    } else {
                        "You are recording $resolvedItemDesc (est. ${PkrFormatter.formatPaisa(amountPaisa)}) provided on credit to $personName."
                    }
                } else {
                    if (isCash) {
                        "You are recording that you borrowed ${PkrFormatter.formatPaisa(amountPaisa)} from $personName."
                    } else {
                        "You are recording $resolvedItemDesc (est. ${PkrFormatter.formatPaisa(amountPaisa)}) received on credit from $personName."
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .background(glass.subtleFill)
                    .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Accounting Summary:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                if (effectiveCashMovement) {
                    Text(
                        text = if (isGave) {
                            "• $selectedAccName balance will decrease by ${PkrFormatter.formatPaisa(amountPaisa)}.\n• Receivable asset of ${PkrFormatter.formatPaisa(amountPaisa)} will be created."
                        } else {
                            "• $selectedAccName balance will increase by ${PkrFormatter.formatPaisa(amountPaisa)}.\n• Payable liability of ${PkrFormatter.formatPaisa(amountPaisa)} will be created."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                } else {
                    Text(
                        text = if (!isCash) {
                            "• Non-cash credit item ($resolvedItemDesc): Cash wallet balance will NOT change.\n• Pure liability/receivable reference entry of ${PkrFormatter.formatPaisa(amountPaisa)}."
                        } else {
                            "• Historical debt: Account balances will NOT change.\n• Only the debt tracking ledger will be updated."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }
            }
        }
    }
}
