package com.example

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.finance.CategorySuggestionEngine
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountType
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.repository.HisaabRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class Phase6TransactionsImportTest {

    private lateinit var app: Application
    private lateinit var db: HisaabDatabase
    private lateinit var repo: HisaabRepository

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = HisaabRepository(app, db.dao(), db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun categorySuggestionEngine_prefersUserHistoryOverKeywordRules_andIgnoresVoided() {
        val foodCat = CategoryEntity(id = 1L, name = "Food & Dining", type = CategoryType.EXPENSE, iconKey = "restaurant", colorHex = "#E07A5F")
        val grocCat = CategoryEntity(id = 2L, name = "Groceries", type = CategoryType.EXPENSE, iconKey = "shopping_cart", colorHex = "#81B29A")
        val billsCat = CategoryEntity(id = 3L, name = "Bills & Utilities", type = CategoryType.EXPENSE, iconKey = "receipt_long", colorHex = "#3D5A80")
        val cats = listOf(foodCat, grocCat, billsCat)

        // Prior user history explicitly put "Imtiaz" under Food & Dining twice
        val prior = listOf(
            TransactionItem(
                transaction = TransactionEntity(
                    id = 10L,
                    type = TransactionType.EXPENSE,
                    amountPaisa = 250000L,
                    fromAccountId = 1L,
                    categoryId = foodCat.id,
                    note = "Imtiaz Mall #monthly",
                    dateEpochMs = 1_700_000_000_000L
                ),
                categoryName = foodCat.name,
                categoryIconKey = foodCat.iconKey,
                categoryColorHex = foodCat.colorHex,
                fromAccountName = "Cash",
                toAccountName = null
            ),
            // Voided transaction must be ignored
            TransactionItem(
                transaction = TransactionEntity(
                    id = 11L,
                    type = TransactionType.EXPENSE,
                    amountPaisa = 50000L,
                    fromAccountId = 1L,
                    categoryId = billsCat.id,
                    note = "LESCO bill",
                    voidedAtEpochMs = 1_700_000_001_000L,
                    dateEpochMs = 1_700_000_000_000L
                ),
                categoryName = billsCat.name,
                categoryIconKey = billsCat.iconKey,
                categoryColorHex = billsCat.colorHex,
                fromAccountName = "Cash",
                toAccountName = null
            )
        )

        val imtiazSuggestions = CategorySuggestionEngine.suggest(
            noteOrMerchant = "Meezan Bank: Imtiaz Mall",
            type = TransactionType.EXPENSE,
            categories = cats,
            priorTransactions = prior
        )
        assertTrue(imtiazSuggestions.isNotEmpty())
        assertEquals(foodCat.id, imtiazSuggestions.first().category.id)
        assertTrue(imtiazSuggestions.first().isFromHistory)

        // Utility keyword fallback works cleanly even when voided history wasn't used
        val lescoSuggestions = CategorySuggestionEngine.suggest(
            noteOrMerchant = "UBL: LESCO bill",
            type = TransactionType.EXPENSE,
            categories = cats,
            priorTransactions = prior
        )
        assertTrue(lescoSuggestions.isNotEmpty())
        assertEquals(billsCat.id, lescoSuggestions.first().category.id)
        assertFalse(lescoSuggestions.first().isFromHistory)
    }

    @Test
    fun multiReceiptAttachments_persistLimitAndSyncPrimaryPath() = runBlocking {
        val accId = repo.addAccount("Bank", AccountType.BANK, 1_000_000L, "#111111")
        val catId = repo.addCategory("Shopping", CategoryType.EXPENSE, "shopping_bag", "#222222")

        val txId = repo.recordExpense(
            amountPaisa = 50_000L,
            fromAccountId = accId,
            categoryId = catId,
            note = "Electronics",
            dateEpochMs = 1_700_000_000_000L,
            receiptPaths = listOf("r1.jpg", "r2.jpg", "r3.jpg", "r4.jpg", "r5.jpg", "r6_overflow.jpg")
        )

        val savedReceipts = repo.getReceiptsForTransactionOnce(txId)
        assertEquals(5, savedReceipts.size)
        assertEquals("r1.jpg", db.dao().getTransactionById(txId)?.receiptPath)

        // Adding a 6th should cleanly be rejected
        assertFalse(repo.addReceiptToTransaction(txId, "r7.jpg"))

        // Remove the primary receipt -> next receipt becomes primary TransactionEntity.receiptPath
        repo.removeReceiptFromTransaction(txId, savedReceipts.first().id)
        val afterRemove = repo.getReceiptsForTransactionOnce(txId)
        assertEquals(4, afterRemove.size)
        assertEquals("r2.jpg", db.dao().getTransactionById(txId)?.receiptPath)

        // Removing all via update clears TransactionEntity.receiptPath and receipt rows
        repo.updateTransaction(
            txId = txId,
            type = TransactionType.EXPENSE,
            amountPaisa = 50_000L,
            fromAccountId = accId,
            toAccountId = null,
            categoryId = catId,
            note = "Electronics",
            dateEpochMs = 1_700_000_000_000L,
            receiptPath = null,
            receiptPaths = emptyList()
        )
        assertTrue(repo.getReceiptsForTransactionOnce(txId).isEmpty())
        assertNull(db.dao().getTransactionById(txId)?.receiptPath)
    }

    @Test
    fun bankImportHistoryAndDuplicateOverrideWorkReliably() = runBlocking {
        val accId = repo.addAccount("SadaPay", AccountType.MOBILE_WALLET, 500_000L, "#10B981")
        val catId = repo.addCategory("Groceries", CategoryType.EXPENSE, "shopping_cart", "#81B29A")
        val fp = "fp_sha256_sample_1"

        val firstId = repo.importBankTransaction(
            type = TransactionType.EXPENSE,
            amountPaisa = 125_000L,
            accountId = accId,
            note = "SadaPay: Al-Fatah",
            dateEpochMs = 1_700_000_000_000L,
            fingerprint = fp,
            categoryId = catId
        )

        val dupDetail = repo.getDuplicateImportDetail(fp)
        assertNotNull(dupDetail)
        assertEquals(firstId, dupDetail?.transactionId)
        assertEquals(125_000L, dupDetail?.amountPaisa)

        // Default import stays idempotent
        val idempotentId = repo.importBankTransaction(
            type = TransactionType.EXPENSE,
            amountPaisa = 125_000L,
            accountId = accId,
            note = "SadaPay: Al-Fatah",
            dateEpochMs = 1_700_000_000_000L,
            fingerprint = fp,
            categoryId = catId,
            allowDuplicate = false
        )
        assertEquals(firstId, idempotentId)

        // Explicit duplicate override records second entry & appears in history
        val secondId = repo.importBankTransaction(
            type = TransactionType.EXPENSE,
            amountPaisa = 125_000L,
            accountId = accId,
            note = "SadaPay: Al-Fatah",
            dateEpochMs = 1_700_000_000_000L,
            fingerprint = fp,
            categoryId = catId,
            allowDuplicate = true
        )
        assertNotEquals(firstId, secondId)

        val history = repo.getImportHistoryFlow(10).first()
        assertEquals(2, history.size)
        assertEquals(catId, db.dao().getTransactionById(firstId)?.categoryId)
    }
}
