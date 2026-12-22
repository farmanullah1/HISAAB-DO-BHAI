package com.example.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.CategorySuggestionEngine
import com.example.core.money.PkrFormatter
import com.example.core.sms.BankMessageParser
import com.example.core.sms.Confidence
import com.example.core.sms.CustomBankRule
import com.example.core.sms.ParsedBankMessage
import com.example.core.sms.ParsedDirection
import com.example.core.sms.RegexValidationResult
import com.example.data.database.ImportHistoryRecord
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.util.showDatePickerSafely
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class BankImportTab(val label: String) {
    PARSE("Parse"),
    HISTORY("History"),
    RULES("Rules")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ImportBankMessageDialog(
    accounts: List<AccountEntity>,
    checkDuplicateFingerprint: suspend (String) -> Boolean,
    onDismiss: () -> Unit,
    initialText: String = "",
    expenseCategories: List<CategoryEntity> = emptyList(),
    incomeCategories: List<CategoryEntity> = emptyList(),
    priorTransactions: List<TransactionItem> = emptyList(),
    importHistory: List<ImportHistoryRecord> = emptyList(),
    customRules: List<CustomBankRule> = emptyList(),
    getDuplicateDetail: (suspend (String) -> ImportHistoryRecord?)? = null,
    onSaveCustomRule: ((CustomBankRule) -> Unit)? = null,
    onDeleteCustomRule: ((String) -> Unit)? = null,
    onOpenTransaction: ((Long) -> Unit)? = null,
    onConfirm: (
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        note: String,
        dateEpochMs: Long,
        fingerprint: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    onConfirmEnhanced: ((
        type: TransactionType,
        amountPaisa: Long,
        accountId: Long,
        categoryId: Long?,
        note: String,
        dateEpochMs: Long,
        fingerprint: String,
        allowDuplicate: Boolean
    ) -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var activeTab by remember { mutableStateOf(BankImportTab.PARSE) }
    var rawText by remember(initialText) { mutableStateOf(initialText) }
    var editableAmountRupees by remember { mutableStateOf("") }
    var editableNote by remember { mutableStateOf("") }
    var selectedDirection by remember { mutableStateOf(TransactionType.EXPENSE) }
    var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedDateEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var accountDropdownExpanded by remember { mutableStateOf(false) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var parsedResult by remember { mutableStateOf<ParsedBankMessage?>(null) }
    var isDuplicate by remember { mutableStateOf(false) }
    var duplicateDetail by remember { mutableStateOf<ImportHistoryRecord?>(null) }

    // Custom rule editor state
    var newRuleLabel by remember { mutableStateOf("") }
    var newRuleKeyword by remember { mutableStateOf("") }
    var newRuleDirection by remember { mutableStateOf<String?>(null) }
    var newRuleAmountRegex by remember { mutableStateOf("") }
    var newRuleMerchantRegex by remember { mutableStateOf("") }
    var ruleError by remember { mutableStateOf<String?>(null) }

    val availableCategories = remember(selectedDirection, expenseCategories, incomeCategories) {
        if (selectedDirection == TransactionType.INCOME) incomeCategories else expenseCategories
    }

    val suggestions = remember(editableNote, selectedDirection, availableCategories, priorTransactions) {
        CategorySuggestionEngine.suggest(
            noteOrMerchant = editableNote,
            type = selectedDirection,
            categories = availableCategories,
            priorTransactions = priorTransactions,
            maxSuggestions = 3
        )
    }

    LaunchedEffect(rawText, customRules) {
        validationError = null
        if (rawText.isNotBlank()) {
            val parsed = BankMessageParser.parseAsync(rawText, customRules)
            parsedResult = parsed

            val parsedAmount = parsed.amountPaisa.value
            if (parsedAmount != null && parsedAmount > 0L) {
                editableAmountRupees = PkrFormatter.toDecimalString(parsedAmount)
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

            // Smartly select matching account if account name matches bankGuess
            val bank = parsed.bankGuess
            if (!bank.isNullOrBlank()) {
                val bankToken = bank.substringBefore(" ")
                accounts.firstOrNull {
                    it.name.contains(bank, ignoreCase = true) ||
                        (bankToken.length >= 3 && it.name.contains(bankToken, ignoreCase = true))
                }?.let { matchedAcc ->
                    selectedAccountId = matchedAcc.id
                }
            }

            // Use parsed date if found or guessed
            if (parsed.dateTime.confidence != Confidence.UNKNOWN && parsed.dateTime.value != null) {
                selectedDateEpochMs = parsed.dateTime.value
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            }

            // Suggest initial category automatically from local rules / history
            val targetCats = if (selectedDirection == TransactionType.INCOME) incomeCategories else expenseCategories
            val topSuggestion = CategorySuggestionEngine.suggest(
                noteOrMerchant = editableNote,
                type = selectedDirection,
                categories = targetCats,
                priorTransactions = priorTransactions,
                maxSuggestions = 1
            ).firstOrNull()
            selectedCategoryId = topSuggestion?.category?.id
                ?: targetCats.firstOrNull { it.id == selectedCategoryId }?.id
                ?: targetCats.firstOrNull()?.id

            val detail = getDuplicateDetail?.invoke(parsed.fingerprint)
            duplicateDetail = detail
            isDuplicate = detail != null || checkDuplicateFingerprint(parsed.fingerprint)
        } else {
            parsedResult = null
            duplicateDetail = null
            isDuplicate = false
        }
    }

    val parsedPaisa = remember(editableAmountRupees) {
        PkrFormatter.parsePaisa(editableAmountRupees.replace(",", "").trim()) ?: 0L
    }
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy · hh:mm a", Locale.US) }
    val shortDateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    val isValid = parsedPaisa > 0L && selectedAccountId != null && rawText.isNotBlank()

    fun showDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedDateEpochMs }
        context.showDatePickerSafely(
            year = cal.get(Calendar.YEAR),
            monthZeroIndexed = cal.get(Calendar.MONTH),
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
            onDateSet = { year, month, dayOfMonth ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = selectedDateEpochMs
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                selectedDateEpochMs = updated.timeInMillis
            }
        )
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Import Bank Message",
        subtitle = "100% offline manual paste or share-sheet parser. Zero SMS permissions.",
        actions = {
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Quiet
            ) {
                Text("Close", color = colors.inkSecondary)
            }
            if (activeTab == BankImportTab.PARSE) {
                GlassButton(
                    onClick = {
                        val accId = selectedAccountId
                        if (accId == null) {
                            validationError = "Please create or select an account first"
                            return@GlassButton
                        }
                        if (parsedPaisa <= 0L) {
                            validationError = "Enter a valid amount greater than 0"
                            return@GlassButton
                        }
                        val fp = parsedResult?.fingerprint ?: BankMessageParser.computeFingerprint(
                            amountPaisa = parsedPaisa,
                            direction = if (selectedDirection == TransactionType.INCOME) "CREDIT" else "DEBIT",
                            last4 = parsedResult?.last4?.value ?: "",
                            dateTimeMinute = "",
                            merchant = editableNote.trim()
                        )
                        if (onConfirmEnhanced != null) {
                            onConfirmEnhanced(
                                selectedDirection,
                                parsedPaisa,
                                accId,
                                selectedCategoryId,
                                editableNote.trim(),
                                selectedDateEpochMs,
                                fp,
                                isDuplicate
                            )
                        } else {
                            onConfirm(
                                selectedDirection,
                                parsedPaisa,
                                accId,
                                editableNote.trim(),
                                selectedDateEpochMs,
                                fp
                            )
                        }
                        onDismiss()
                    },
                    enabled = isValid,
                    variant = GlassButtonVariant.Primary,
                    testTag = "import_bank_confirm_button"
                ) {
                    Text(if (isDuplicate) "Import Anyway" else "Record Entry")
                }
            }
        }
    ) {
        // Tab switcher: Parse | History | Rules
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            BankImportTab.entries.forEach { tab ->
                val countSuffix = when (tab) {
                    BankImportTab.HISTORY -> if (importHistory.isNotEmpty()) " (${importHistory.size})" else ""
                    BankImportTab.RULES -> if (customRules.isNotEmpty()) " (${customRules.size})" else ""
                    BankImportTab.PARSE -> ""
                }
                GlassFilterChip(
                    label = tab.label + countSuffix,
                    selected = activeTab == tab,
                    leadingIcon = when (tab) {
                        BankImportTab.PARSE -> Icons.Default.AccountBalance
                        BankImportTab.HISTORY -> Icons.Default.History
                        BankImportTab.RULES -> Icons.AutoMirrored.Filled.Rule
                    },
                    onClick = { activeTab = tab },
                    modifier = Modifier.testTag("bank_import_tab_${tab.name.lowercase()}")
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            when (activeTab) {
                BankImportTab.PARSE -> {
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        label = { Text("Paste bank or wallet SMS alert") },
                        placeholder = { Text("e.g. Easypaisa: Sent Rs. 1,500 to...") },
                        trailingIcon = {
                            GlassButton(
                                onClick = {
                                    val clip = clipboardManager.getText()?.text
                                    if (!clip.isNullOrBlank()) rawText = clip
                                },
                                variant = GlassButtonVariant.Tonal,
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = "Paste", modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Paste", style = MaterialTheme.typography.labelSmall)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bank_import_raw_input"),
                        maxLines = 4,
                        shape = RoundedCornerShape(Radius.m),
                        colors = hisaabOutlinedTextFieldColors()
                    )

                    val parsed = parsedResult
                    if (rawText.isNotBlank() && parsed != null) {
                        // Confidence & Parser Reason Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Radius.m))
                                .background(glass.subtleFill)
                                .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                                .padding(Space.s),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(Space.xs),
                                verticalArrangement = Arrangement.spacedBy(Space.xs)
                            ) {
                                parsed.bankGuess?.let { bank ->
                                    ParserBadge(
                                        text = if (parsed.matchedRuleLabel != null) "Rule: $bank" else bank,
                                        bg = colors.primaryContainer,
                                        fg = colors.onPrimaryContainer
                                    )
                                }
                                ParserBadge(
                                    text = when (parsed.overallConfidence) {
                                        Confidence.FOUND -> "High confidence"
                                        Confidence.GUESSED -> "Partial match"
                                        Confidence.UNKNOWN -> "Manual check needed"
                                    },
                                    bg = when (parsed.overallConfidence) {
                                        Confidence.FOUND -> colors.income.copy(alpha = 0.16f)
                                        Confidence.GUESSED -> colors.warning.copy(alpha = 0.16f)
                                        Confidence.UNKNOWN -> colors.error.copy(alpha = 0.14f)
                                    },
                                    fg = when (parsed.overallConfidence) {
                                        Confidence.FOUND -> colors.income
                                        Confidence.GUESSED -> colors.warning
                                        Confidence.UNKNOWN -> colors.error
                                    }
                                )
                                parsed.last4.value?.let { digits ->
                                    ParserBadge(
                                        text = "••$digits",
                                        bg = glass.subtleFill,
                                        fg = colors.inkSecondary
                                    )
                                }
                            }
                            val reasons = listOfNotNull(
                                parsed.direction.reason,
                                parsed.amountPaisa.reason,
                                parsed.merchantOrRecipient.reason?.takeIf { parsed.merchantOrRecipient.confidence == Confidence.FOUND },
                                parsed.dateTime.reason?.takeIf { parsed.dateTime.confidence != Confidence.UNKNOWN }
                            )
                            reasons.forEach { r ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = colors.inkSecondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = r,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                        }

                        if (isDuplicate) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(Radius.m))
                                    .background(colors.warning.copy(alpha = 0.14f))
                                    .border(1.dp, colors.warning.copy(alpha = 0.35f), RoundedCornerShape(Radius.m))
                                    .padding(Space.s),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Space.xs)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Duplicate alert detected",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.warning,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                val detail = duplicateDetail
                                val detailText = if (detail != null && detail.amountPaisa != null) {
                                    val whenStr = shortDateFmt.format(Date(detail.importedAtEpochMs))
                                    val statusNote = if (detail.voidedAtEpochMs != null) " (previously deleted)" else ""
                                    "Already imported on $whenStr · ${PkrFormatter.formatPaisa(detail.amountPaisa)} · ${detail.note.orEmpty()}$statusNote"
                                } else {
                                    "A message with the same fingerprint was previously imported."
                                }
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.ink
                                )
                                if (detail != null && detail.voidedAtEpochMs == null && onOpenTransaction != null) {
                                    GlassButton(
                                        onClick = {
                                            onOpenTransaction(detail.transactionId)
                                            onDismiss()
                                        },
                                        variant = GlassButtonVariant.Tonal
                                    ) {
                                        Text("Open Existing Entry", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Space.s)
                        ) {
                            HisaabFilterChip(
                                label = "Expense",
                                selected = selectedDirection == TransactionType.EXPENSE,
                                onClick = {
                                    selectedDirection = TransactionType.EXPENSE
                                    selectedCategoryId = expenseCategories.firstOrNull()?.id
                                },
                                modifier = Modifier.weight(1f)
                            )
                            HisaabFilterChip(
                                label = "Income",
                                selected = selectedDirection == TransactionType.INCOME,
                                onClick = {
                                    selectedDirection = TransactionType.INCOME
                                    selectedCategoryId = incomeCategories.firstOrNull()?.id
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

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
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bank_import_amount_input"),
                            shape = RoundedCornerShape(Radius.m),
                            colors = hisaabOutlinedTextFieldColors()
                        )

                        OutlinedTextField(
                            value = editableNote,
                            onValueChange = { editableNote = it },
                            label = { Text("Merchant / Note") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bank_import_note_input"),
                            shape = RoundedCornerShape(Radius.m),
                            colors = hisaabOutlinedTextFieldColors()
                        )

                        // Local Category Suggestions
                        if (suggestions.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colors.primary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Suggested categories (local rules)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(Space.xs),
                                    verticalArrangement = Arrangement.spacedBy(Space.xs)
                                ) {
                                    suggestions.forEach { sug ->
                                        GlassFilterChip(
                                            label = "${sug.category.name} · ${if (sug.isFromHistory) "History" else "Rule"}",
                                            selected = selectedCategoryId == sug.category.id,
                                            onClick = { selectedCategoryId = sug.category.id }
                                        )
                                    }
                                }
                            }
                        }

                        // Category dropdown
                        if (availableCategories.isNotEmpty()) {
                            ExposedDropdownMenuBox(
                                expanded = categoryDropdownExpanded,
                                onExpandedChange = { categoryDropdownExpanded = it },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val selectedCat = availableCategories.firstOrNull { it.id == selectedCategoryId }
                                OutlinedTextField(
                                    value = selectedCat?.name ?: "Uncategorized",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Category") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                    shape = RoundedCornerShape(Radius.m),
                                    colors = hisaabOutlinedTextFieldColors()
                                )
                                ExposedDropdownMenu(
                                    expanded = categoryDropdownExpanded,
                                    onDismissRequest = { categoryDropdownExpanded = false },
                                    modifier = Modifier.background(colors.surfaceRaised)
                                ) {
                                    availableCategories.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat.name, color = colors.ink) },
                                            onClick = {
                                                selectedCategoryId = cat.id
                                                categoryDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Account dropdown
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
                                    label = { Text("Wallet / Account") },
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

                        // Editable Date Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.m))
                                .background(glass.subtleFill)
                                .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                                .clickable { showDatePicker() }
                                .padding(horizontal = Space.m, vertical = Space.s),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Space.xs)
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = dateFormatter.format(Date(selectedDateEpochMs)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.ink
                                )
                            }
                            Text(
                                text = "Change",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        InlineErrorText(error = validationError)
                    }
                }

                BankImportTab.HISTORY -> {
                    if (importHistory.isEmpty()) {
                        Text(
                            text = "No imported bank messages yet. Paste a bank or mobile-wallet SMS on the Parse tab to record one.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(vertical = Space.l)
                        )
                    } else {
                        importHistory.forEach { rec ->
                            val canOpen = rec.voidedAtEpochMs == null && rec.amountPaisa != null && onOpenTransaction != null
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.m))
                                    .background(glass.subtleFill)
                                    .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                                    .clickable(enabled = canOpen) {
                                        onOpenTransaction?.invoke(rec.transactionId)
                                        onDismiss()
                                    }
                                    .padding(Space.s),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rec.note?.ifBlank { "Imported transaction" } ?: "Transaction #${rec.transactionId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Imported ${shortDateFmt.format(Date(rec.importedAtEpochMs))}" +
                                            if (rec.voidedAtEpochMs != null) " · Deleted" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rec.voidedAtEpochMs != null) colors.error else colors.inkSecondary
                                    )
                                }
                                if (rec.amountPaisa != null) {
                                    val isIncome = rec.txType == TransactionType.INCOME
                                    Text(
                                        text = (if (isIncome) "+" else "−") + PkrFormatter.formatPaisa(rec.amountPaisa),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isIncome) colors.income else colors.expense
                                    )
                                }
                            }
                        }
                    }
                }

                BankImportTab.RULES -> {
                    Text(
                        text = "Add custom offline rules for regional banks or wallet formats not covered by built-in templates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )

                    Text(
                        text = "Starter Templates",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                        com.example.core.sms.BankRulePresets.all.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.xs)
                            ) {
                                pair.forEach { preset ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(Radius.m))
                                            .background(glass.subtleFill)
                                            .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                                            .clickable {
                                                newRuleLabel = preset.rule.label
                                                newRuleKeyword = preset.rule.senderOrKeyword
                                                newRuleDirection = preset.rule.directionOverride
                                                newRuleAmountRegex = preset.rule.amountRegex
                                                newRuleMerchantRegex = preset.rule.merchantRegex
                                                ruleError = null
                                            }
                                            .padding(horizontal = Space.s, vertical = Space.xs)
                                            .testTag("bank_preset_${preset.id}")
                                    ) {
                                        Text(
                                            text = preset.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = preset.category + " · Tap to load",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.primary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    if (onSaveCustomRule != null) {
                        var testSmsText by remember { mutableStateOf("") }
                        OutlinedTextField(
                            value = newRuleLabel,
                            onValueChange = { newRuleLabel = it; ruleError = null },
                            label = { Text("Bank / Wallet Name") },
                            placeholder = { Text("e.g. Bank of Khyber") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.m),
                            colors = hisaabOutlinedTextFieldColors()
                        )
                        OutlinedTextField(
                            value = newRuleKeyword,
                            onValueChange = { newRuleKeyword = it; ruleError = null },
                            label = { Text("Trigger Keyword in SMS") },
                            placeholder = { Text("e.g. BoK Alert or BOK-IBFT") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.m),
                            colors = hisaabOutlinedTextFieldColors()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Space.xs)
                        ) {
                            listOf(null to "Auto", "DEBIT" to "Expense", "CREDIT" to "Income").forEach { (dirVal, label) ->
                                HisaabFilterChip(
                                    label = label,
                                    selected = newRuleDirection == dirVal,
                                    onClick = { newRuleDirection = dirVal },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = newRuleAmountRegex,
                            onValueChange = { newRuleAmountRegex = it; ruleError = null },
                            label = { Text("Amount Regex (optional, group 1)") },
                            placeholder = { Text("e.g. Amt:\\s*([0-9,]+)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.m),
                            colors = hisaabOutlinedTextFieldColors()
                        )
                        OutlinedTextField(
                            value = newRuleMerchantRegex,
                            onValueChange = { newRuleMerchantRegex = it; ruleError = null },
                            label = { Text("Merchant Regex (optional, group 1)") },
                            placeholder = { Text("e.g. Benef:\\s*([A-Za-z0-9 ]+)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(Radius.m),
                            colors = hisaabOutlinedTextFieldColors()
                        )

                        // Interactive Test Rule Sandbox
                        OutlinedTextField(
                            value = testSmsText,
                            onValueChange = { testSmsText = it },
                            label = { Text("Test Rule with Sample SMS (optional)") },
                            placeholder = { Text("Paste a sample alert to preview extraction") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bank_rule_test_sms_input"),
                            shape = RoundedCornerShape(Radius.m),
                            colors = hisaabOutlinedTextFieldColors()
                        )
                        if (testSmsText.isNotBlank() && newRuleKeyword.isNotBlank()) {
                            val testAmountValid = BankMessageParser.validateCustomRegex(newRuleAmountRegex)
                            val testMerchantValid = BankMessageParser.validateCustomRegex(newRuleMerchantRegex)
                            val draftRule = CustomBankRule(
                                id = "draft_preview",
                                label = newRuleLabel.ifBlank { "Draft Rule" },
                                senderOrKeyword = newRuleKeyword.trim(),
                                directionOverride = newRuleDirection,
                                amountRegex = if (testAmountValid is RegexValidationResult.Valid) newRuleAmountRegex.trim() else "",
                                merchantRegex = if (testMerchantValid is RegexValidationResult.Valid) newRuleMerchantRegex.trim() else ""
                            )
                            val previewParsed = remember(testSmsText, draftRule) {
                                BankMessageParser.parse(testSmsText, listOf(draftRule))
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(Space.xs),
                                verticalArrangement = Arrangement.spacedBy(Space.xs)
                            ) {
                                val previewAmount = previewParsed.amountPaisa.value
                                val previewDirection = previewParsed.direction.value
                                ParserBadge(
                                    text = previewAmount?.let { PkrFormatter.formatPaisa(it) } ?: "No amount",
                                    bg = if (previewAmount != null) colors.income.copy(alpha = 0.16f) else colors.warning.copy(alpha = 0.16f),
                                    fg = if (previewAmount != null) colors.income else colors.warning
                                )
                                ParserBadge(
                                    text = previewDirection?.name ?: "UNKNOWN",
                                    bg = colors.primaryContainer,
                                    fg = colors.onPrimaryContainer
                                )
                                previewParsed.merchantOrRecipient.value?.let { merchant ->
                                    ParserBadge(
                                        text = merchant,
                                        bg = glass.subtleFill,
                                        fg = colors.ink
                                    )
                                }
                            }
                        }

                        InlineErrorText(error = ruleError)
                        GlassButton(
                            onClick = {
                                if (newRuleLabel.isBlank() || newRuleKeyword.isBlank()) {
                                    ruleError = "Enter both a name and trigger keyword"
                                    return@GlassButton
                                }
                                val amountValidation = BankMessageParser.validateCustomRegex(newRuleAmountRegex)
                                if (amountValidation is RegexValidationResult.Invalid) {
                                    ruleError = "Amount regex: ${amountValidation.reason}"
                                    return@GlassButton
                                }
                                val merchantValidation = BankMessageParser.validateCustomRegex(newRuleMerchantRegex)
                                if (merchantValidation is RegexValidationResult.Invalid) {
                                    ruleError = "Merchant regex: ${merchantValidation.reason}"
                                    return@GlassButton
                                }
                                onSaveCustomRule(
                                    CustomBankRule(
                                        id = java.util.UUID.randomUUID().toString(),
                                        label = newRuleLabel.trim(),
                                        senderOrKeyword = newRuleKeyword.trim(),
                                        directionOverride = newRuleDirection,
                                        amountRegex = newRuleAmountRegex.trim(),
                                        merchantRegex = newRuleMerchantRegex.trim()
                                    )
                                )
                                newRuleLabel = ""
                                newRuleKeyword = ""
                                newRuleDirection = null
                                newRuleAmountRegex = ""
                                newRuleMerchantRegex = ""
                                testSmsText = ""
                            },
                            variant = GlassButtonVariant.Tonal,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save Custom Parser Rule")
                        }
                    }

                    if (customRules.isNotEmpty()) {
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            text = "Saved Custom Rules",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        customRules.forEach { rule ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(Radius.m))
                                    .background(glass.subtleFill)
                                    .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                                    .padding(horizontal = Space.m, vertical = Space.xs),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Keyword: '${rule.senderOrKeyword}'" +
                                            (rule.directionOverride?.let { " · $it" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                }
                                if (onDeleteCustomRule != null) {
                                    IconButton(
                                        onClick = { onDeleteCustomRule(rule.id) },
                                        modifier = Modifier.size(Sizes.minTouch)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete rule", tint = colors.error, modifier = Modifier.size(18.dp))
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

@Composable
private fun ParserBadge(
    text: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(Radius.pill))
            .background(bg)
            .padding(horizontal = Space.s, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Medium
        )
    }
}
