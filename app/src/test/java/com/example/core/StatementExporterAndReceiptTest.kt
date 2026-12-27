package com.example.core

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.diagnostics.DatabaseSelfCheck
import com.example.core.export.StatementExporter
import com.example.core.receipt.ReceiptPathMigrator
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtStatus
import com.example.data.model.OccurrenceStatus
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringOccurrenceEntity
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.core.money.PkrFormatter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StatementExporterAndReceiptTest {

    private lateinit var context: Context
    private lateinit var db: HisaabDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        File(context.filesDir, "receipts").deleteRecursively()
        File(context.cacheDir, "statements").deleteRecursively()
    }

    @After
    fun teardown() {
        db.close()
        File(context.filesDir, "receipts").deleteRecursively()
        File(context.cacheDir, "statements").deleteRecursively()
    }

    @Test
    fun exportCsv_excludesVoidedRows_emitsBom_neutralizesFormulas_andUsesExactPaisa() = runBlocking {
        val acc = AccountEntity(id = 1L, name = "=BANK()", type = AccountType.BANK, openingBalancePaisa = 500_000L, colorHex = "#165B40")
        val accounts = listOf(AccountWithBalance(acc, 376_544L))

        val activeExpense = TransactionItem(
            transaction = TransactionEntity(
                id = 10L,
                type = TransactionType.EXPENSE,
                amountPaisa = 123_456L,
                fromAccountId = 1L,
                note = "=SUM(A1:A2)",
                dateEpochMs = 1_700_000_000_000L
            ),
            fromAccountName = "=BANK()",
            toAccountName = null,
            categoryName = "+Food",
            categoryIconKey = null,
            categoryColorHex = null
        )
        val voidedIncome = TransactionItem(
            transaction = TransactionEntity(
                id = 11L,
                type = TransactionType.INCOME,
                amountPaisa = 999_900L,
                toAccountId = 1L,
                note = "Voided entry should disappear",
                dateEpochMs = 1_700_010_000_000L,
                voidedAtEpochMs = 1_700_020_000_000L
            ),
            fromAccountName = null,
            toAccountName = "=BANK()",
            categoryName = null,
            categoryIconKey = null,
            categoryColorHex = null
        )

        val filtered = StatementExporter.filterTransactions(
            transactions = listOf(activeExpense, voidedIncome),
            startEpochMs = null,
            endEpochMs = null,
            accountId = 1L
        )
        assertEquals(1, filtered.size)

        val csvFile = StatementExporter.exportCsv(
            context = context,
            periodLabel = "-Nov 2026",
            transactions = listOf(activeExpense, voidedIncome),
            accounts = accounts
        )
        val raw = csvFile.readText(Charsets.UTF_8)
        assertTrue("CSV must start with UTF-8 BOM", raw.startsWith("\uFEFF"))
        assertTrue("Active expense must format exact integer paisa", raw.contains("1234.56"))
        assertFalse("Voided transaction amount must not appear", raw.contains("9999.00"))
        assertFalse("Voided transaction note must not appear", raw.contains("Voided entry should disappear"))
        assertTrue("Formula prefix '=' must be neutralized", raw.contains("'=SUM(A1:A2)"))
        assertTrue("Formula prefix '+' must be neutralized", raw.contains("'+Food"))
        assertTrue("Formula prefix '-' must be neutralized", raw.contains("'-Nov 2026"))
        assertTrue("Account formula '=' must be neutralized", raw.contains("'=BANK()"))
    }

    @Test
    fun receiptPathMigrator_normalizesAbsolutePaths_andBlocksTraversal() = runBlocking {
        val dao = db.dao()
        val receiptsDir = ReceiptPathMigrator.receiptsDir(context)
        val actualFile = File(receiptsDir, "bill_2026.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }

        val accId = dao.insertAccount(
            AccountEntity(name = "Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 50_000L, colorHex = "#165B40")
        )
        val txId = dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = 1_000L,
                fromAccountId = accId,
                receiptPath = actualFile.absolutePath,
                note = "Legacy absolute receipt",
                dateEpochMs = 1_700_000_000_000L
            )
        )
        dao.insertReceipt(
            ReceiptAttachmentEntity(
                transactionId = txId,
                localRelativePath = actualFile.absolutePath,
                mimeType = "image/jpeg",
                fileSizeBytes = 0L
            )
        )
        val missingId = dao.insertReceipt(
            ReceiptAttachmentEntity(
                transactionId = txId,
                localRelativePath = "/old/device/path/vanished.jpg",
                mimeType = "image/jpeg",
                fileSizeBytes = 100L
            )
        )
        val debtId = dao.insertDebt(
            DebtEntity(
                personName = "Ali",
                direction = DebtDirection.I_GAVE,
                originalPrincipalPaisa = 5_000L,
                dateEpochMs = 1_700_000_000_000L,
                status = DebtStatus.ACTIVE
            )
        )
        dao.insertDebtEvent(
            DebtEventEntity(
                debtId = debtId,
                type = DebtEventType.REPAYMENT,
                amountPaisa = 1_000L,
                dateEpochMs = 1_700_000_100_000L,
                receiptPath = actualFile.absolutePath
            )
        )

        ReceiptPathMigrator.runIfNeeded(context, db)

        val updatedTx = dao.getTransactionById(txId)!!
        assertEquals("bill_2026.jpg", updatedTx.receiptPath)
        val updatedEvents = dao.getDebtEventsForDebt(debtId)
        assertEquals("bill_2026.jpg", updatedEvents.first().receiptPath)

        val receipts = dao.getAllReceiptsOnce()
        val migratedPresent = receipts.first { it.id != missingId }
        val migratedMissing = receipts.first { it.id == missingId }
        assertEquals("bill_2026.jpg", migratedPresent.localRelativePath)
        assertEquals(4L, migratedPresent.fileSizeBytes)
        assertEquals("missing:vanished.jpg", migratedMissing.localRelativePath)

        // Safe resolution checks
        assertNotNull(ReceiptPathMigrator.resolveReceiptFile(context, "bill_2026.jpg"))
        assertNull(ReceiptPathMigrator.resolveReceiptFile(context, "missing:bill_2026.jpg"))
        assertNull(ReceiptPathMigrator.resolveReceiptFile(context, "../secret.txt"))
        assertNull(ReceiptPathMigrator.resolveReceiptFile(context, "../../etc/passwd"))
        assertNull(ReceiptPathMigrator.resolveReceiptFile(context, ""))
    }

    @Test
    fun databaseSelfCheck_detectsDuplicatesReadOnly_andRepairsOnlyOnExplicitCall() = runBlocking {
        val dao = db.dao()
        val accId = dao.insertAccount(
            AccountEntity(name = "Bank", type = AccountType.BANK, openingBalancePaisa = 100_000L, colorHex = "#2563EB")
        )
        val catId = dao.insertCategory(
            CategoryEntity(name = "Rent", type = CategoryType.EXPENSE, iconKey = "home", colorHex = "#C84630")
        )
        val ruleId = dao.insertRecurringRule(
            RecurringRuleEntity(
                title = "Rent",
                type = TransactionType.EXPENSE,
                amountPaisa = 50_000L,
                accountId = accId,
                categoryId = catId,
                frequency = RecurringFrequency.MONTHLY,
                startDateEpochMs = 1_700_000_000_000L,
                nextDueEpochMs = 1_700_000_000_000L
            )
        )
        val txId = dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = 50_000L,
                fromAccountId = accId,
                categoryId = catId,
                note = "Rent",
                dateEpochMs = 1_700_000_000_000L
            )
        )
        dao.insertOccurrencesWithReplace(
            listOf(
                RecurringOccurrenceEntity(ruleId = ruleId, occurrenceDateEpochMs = 1_700_000_000_000L, status = OccurrenceStatus.CONFIRMED, transactionId = txId),
                RecurringOccurrenceEntity(ruleId = ruleId, occurrenceDateEpochMs = 1_700_000_000_000L, status = OccurrenceStatus.CONFIRMED, transactionId = txId)
            )
        )

        // Read-only runCheck must detect without mutating
        val findingsBefore = DatabaseSelfCheck.runCheck(context, db)
        val dupFinding = findingsBefore.find { it.id == "duplicate_confirmed_occurrences" }
        assertNotNull(dupFinding)
        assertEquals(1, dupFinding!!.count)
        assertTrue(dupFinding.canRepair)
        assertEquals(2, dao.getAllRecurringOccurrencesOnce().size)
        assertEquals(0, dao.getAllAuditLogsOnce().size)

        // Explicit repair deduplicates schedule entries while retaining transaction
        val repairResult = DatabaseSelfCheck.repairFinding(context, "duplicate_confirmed_occurrences", db)
        assertTrue(repairResult.isSuccess)
        assertEquals(1, dao.getAllRecurringOccurrencesOnce().size)
        assertEquals(1, dao.getAllTransactionsFlow().first().size)
        assertTrue(dao.getAllAuditLogsOnce().any { it.action == "REPAIR_DUPLICATE_OCCURRENCES" })
    }

    @Test
    fun coreMoney_normalizesUnicodeDigitsAndRejectsOverflow() {
        assertEquals(12_550L, PkrFormatter.parsePaisa("١٢٥.٥٠"))
        assertEquals(120_000L, PkrFormatter.parsePaisa("۱۲۰۰"))
        assertNull(PkrFormatter.parsePaisa("99999999999999999999"))
    }

    @Test
    fun pruneOldStatements_deletesStaleFilesAndPreservesRecentOnes() {
        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val stale = File(dir, "old_statement.pdf").apply {
            writeText("old")
            setLastModified(System.currentTimeMillis() - 9L * 24L * 60L * 60L * 1000L)
        }
        val recent = File(dir, "fresh_statement.csv").apply {
            writeText("fresh")
            setLastModified(System.currentTimeMillis() - 2L * 24L * 60L * 60L * 1000L)
        }

        val deleted = StatementExporter.pruneOldStatements(context, maxAgeDays = 7L)
        assertEquals(1, deleted)
        assertFalse("Stale statement older than 7 days must be deleted", stale.exists())
        assertTrue("Recent statement within 7 days must be preserved", recent.exists())
    }
}

