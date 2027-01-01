package com.example.ui.screens.addtransaction

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.core.finance.TransactionTagCodec
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.TxnTemplateEntity

internal fun paisaToKeypadBuffer(paisa: Long): String {
    if (paisa <= 0L) return ""
    val whole = paisa / 100L
    val cents = (paisa % 100L).toInt()
    return if (cents == 0) whole.toString() else "$whole.${cents.toString().padStart(2, '0')}"
}

@Stable
class AddTransactionStateHolder(
    val isEditMode: Boolean,
    initialType: TransactionType,
    initialKeypadBuffer: String,
    initialFromAccountId: Long?,
    initialToAccountId: Long?,
    initialCategoryId: Long?,
    initialNote: String,
    initialTags: Set<String>,
    initialDateEpochMs: Long,
    initialReceipts: List<String>
) {
    var selectedType by mutableStateOf(initialType)
    var keypadBuffer by mutableStateOf(initialKeypadBuffer)
    var selectedFromAccountId by mutableStateOf(initialFromAccountId)
    var selectedToAccountId by mutableStateOf(initialToAccountId)
    var selectedCategoryId by mutableStateOf(initialCategoryId)
    var note by mutableStateOf(initialNote)
    var selectedTags by mutableStateOf(initialTags)
    var customTagInput by mutableStateOf("")
    var selectedDateEpochMs by mutableLongStateOf(initialDateEpochMs)
    var receiptFilePaths by mutableStateOf(initialReceipts)
    var showSaveTemplateDialog by mutableStateOf(false)
    var submitAttempted by mutableStateOf(false)
    var isSaving by mutableStateOf(false)

    val amountPaisa: Long by derivedStateOf {
        PkrFormatter.keypadBufferToPaisa(keypadBuffer)
    }

    val isValid: Boolean by derivedStateOf {
        if (amountPaisa <= 0L) return@derivedStateOf false
        when (selectedType) {
            TransactionType.EXPENSE -> selectedFromAccountId != null && selectedCategoryId != null
            TransactionType.INCOME -> selectedToAccountId != null && selectedCategoryId != null
            TransactionType.TRANSFER -> selectedFromAccountId != null &&
                selectedToAccountId != null &&
                selectedFromAccountId != selectedToAccountId
            else -> false
        }
    }

    val validationError: String? by derivedStateOf {
        when {
            amountPaisa <= 0L -> "Enter an amount greater than Rs. 0"
            selectedType == TransactionType.EXPENSE && selectedFromAccountId == null -> "Create or select a payment account first"
            selectedType == TransactionType.EXPENSE && selectedCategoryId == null -> "Select an expense category"
            selectedType == TransactionType.INCOME && selectedToAccountId == null -> "Create or select a deposit account first"
            selectedType == TransactionType.INCOME && selectedCategoryId == null -> "Select an income category"
            selectedType == TransactionType.TRANSFER && (selectedFromAccountId == null || selectedToAccountId == null) -> "Both source and destination accounts are required"
            selectedType == TransactionType.TRANSFER && selectedFromAccountId == selectedToAccountId -> "Source and destination accounts must be different"
            else -> null
        }
    }

    fun selectType(
        type: TransactionType,
        expenseCategories: List<CategoryEntity>,
        incomeCategories: List<CategoryEntity>,
        requireCategory: Boolean = false
    ) {
        selectedType = type
        if (type == TransactionType.EXPENSE) {
            selectedCategoryId = if (requireCategory) null else expenseCategories.firstOrNull()?.id
        } else if (type == TransactionType.INCOME) {
            selectedCategoryId = if (requireCategory) null else incomeCategories.firstOrNull()?.id
        }
    }

    fun applyTemplate(tpl: TxnTemplateEntity, accounts: List<AccountEntity>) {
        val tplType = runCatching { TransactionType.valueOf(tpl.type) }.getOrDefault(TransactionType.EXPENSE)
        selectedType = tplType
        tpl.amountPaisa?.let { keypadBuffer = paisaToKeypadBuffer(it) }
        tpl.accountId?.let { accId ->
            if (accounts.any { it.id == accId }) {
                if (tplType == TransactionType.INCOME) selectedToAccountId = accId
                else selectedFromAccountId = accId
            }
        }
        tpl.categoryId?.let { catId -> selectedCategoryId = catId }
        val parsedTpl = TransactionTagCodec.parse(tpl.note)
        note = parsedTpl.cleanNote.ifBlank { tpl.label }
        selectedTags = parsedTpl.tags.toSet()
    }

    fun appendDigit(digit: Char) {
        if (!digit.isDigit()) return
        if (keypadBuffer == "0") {
            keypadBuffer = digit.toString()
        } else if (keypadBuffer.contains('.')) {
            val decimals = keypadBuffer.substringAfter('.')
            if (decimals.length < 2) keypadBuffer += digit
        } else if (keypadBuffer.length < 9) {
            keypadBuffer += digit
        }
    }

    fun appendDot() {
        if (!keypadBuffer.contains('.')) {
            keypadBuffer = if (keypadBuffer.isEmpty()) "0." else "$keypadBuffer."
        }
    }

    fun backspace() {
        if (keypadBuffer.isNotEmpty()) {
            keypadBuffer = keypadBuffer.dropLast(1)
        }
    }

    fun addRupees(incrementRupees: Long) {
        keypadBuffer = PkrFormatter.addRupeesToKeypadBuffer(keypadBuffer, incrementRupees)
    }

    fun addCustomTag(raw: String): Boolean {
        val normalized = TransactionTagCodec.normalizeTag(raw)
        if (normalized.isEmpty()) return false
        selectedTags = selectedTags + normalized
        customTagInput = ""
        return true
    }

    fun addReceiptPath(savedPath: String) {
        receiptFilePaths = (receiptFilePaths + savedPath).distinct().take(5)
    }

    fun removeReceiptPath(path: String) {
        receiptFilePaths = receiptFilePaths.filterNot { it == path }
    }
}

@Composable
fun rememberAddTransactionState(
    accounts: List<AccountEntity>,
    expenseCategories: List<CategoryEntity>,
    incomeCategories: List<CategoryEntity>,
    initialType: TransactionType,
    editingTransaction: TransactionEntity?,
    initialAmountPaisa: Long?,
    initialNote: String,
    initialAccountId: Long?,
    initialCategoryId: Long?,
    initialReceiptPaths: List<String>,
    requireCategory: Boolean = false
): AddTransactionStateHolder {
    val isEditMode = editingTransaction != null
    val startingType = editingTransaction?.type?.takeIf {
        it == TransactionType.EXPENSE || it == TransactionType.INCOME || it == TransactionType.TRANSFER
    } ?: initialType

    val validPrefillAccountId = remember(accounts, initialAccountId) {
        initialAccountId?.takeIf { id -> accounts.any { it.id == id } }
    }

    val holder = remember(
        editingTransaction?.id,
        initialType,
        initialAmountPaisa,
        initialNote,
        validPrefillAccountId,
        initialCategoryId,
        initialReceiptPaths,
        accounts,
        expenseCategories,
        incomeCategories
    ) {
        val prefillPaisa = editingTransaction?.amountPaisa ?: initialAmountPaisa?.takeIf { it > 0L }
        val initialFrom = editingTransaction?.fromAccountId
            ?: (if (startingType != TransactionType.INCOME) validPrefillAccountId else null)
            ?: accounts.firstOrNull()?.id
        val initialTo = editingTransaction?.toAccountId
            ?: if (startingType == TransactionType.INCOME && validPrefillAccountId != null) {
                validPrefillAccountId
            } else {
                val fromId = editingTransaction?.fromAccountId ?: validPrefillAccountId ?: accounts.firstOrNull()?.id
                accounts.firstOrNull { it.id != fromId }?.id ?: accounts.firstOrNull()?.id
            }
        val initialCat = if (editingTransaction != null && editingTransaction.type == startingType) {
            editingTransaction.categoryId
        } else if (startingType == TransactionType.EXPENSE) {
            initialCategoryId?.takeIf { id -> expenseCategories.any { it.id == id } }
                ?: if (requireCategory) null else expenseCategories.firstOrNull()?.id
        } else if (startingType == TransactionType.INCOME) {
            initialCategoryId?.takeIf { id -> incomeCategories.any { it.id == id } }
                ?: if (requireCategory) null else incomeCategories.firstOrNull()?.id
        } else {
            null
        }
        val parsedNote = TransactionTagCodec.parse(editingTransaction?.note ?: initialNote)
        val receipts = initialReceiptPaths.ifEmpty { listOfNotNull(editingTransaction?.receiptPath) }.distinct().take(5)

        AddTransactionStateHolder(
            isEditMode = isEditMode,
            initialType = startingType,
            initialKeypadBuffer = prefillPaisa?.let { paisaToKeypadBuffer(it) } ?: "",
            initialFromAccountId = initialFrom,
            initialToAccountId = initialTo,
            initialCategoryId = initialCat,
            initialNote = parsedNote.cleanNote,
            initialTags = parsedNote.tags.toSet(),
            initialDateEpochMs = editingTransaction?.dateEpochMs ?: System.currentTimeMillis(),
            initialReceipts = receipts
        )
    }

    return holder
}
