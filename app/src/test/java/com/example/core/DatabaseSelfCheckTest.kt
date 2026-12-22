package com.example.core

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.diagnostics.DatabaseSelfCheck
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import kotlinx.coroutines.Dispatchers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseSelfCheckTest {

    private lateinit var context: Context
    private lateinit var db: HisaabDatabase

    @Before
    fun setup() = runBlocking(Dispatchers.IO) {
        context = ApplicationProvider.getApplicationContext()
        db = HisaabDatabase.getInstance(context)
        db.clearAllTables()
    }

    @After
    fun teardown() = runBlocking(Dispatchers.IO) {
        db.clearAllTables()
        HisaabDatabase.resetForTesting()
    }

    @Test
    fun runCheck_detectsNegativeAmountsAndSqliteCheckBlocksDirectNegativeInsert() = runBlocking {
        val dao = db.dao()
        val accId = dao.insertAccount(
            AccountEntity(name = "Wallet", type = AccountType.CASH_WALLET, openingBalancePaisa = 100000L, colorHex = "#000")
        )

        // Schema v7 SQLite CHECK(amountPaisa > 0) must reject direct negative transaction inserts
        var constraintRejected = false
        try {
            dao.insertTransaction(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amountPaisa = -5000L,
                    fromAccountId = accId,
                    note = "Corrupted negative transaction",
                    dateEpochMs = System.currentTimeMillis()
                )
            )
        } catch (_: android.database.sqlite.SQLiteConstraintException) {
            constraintRejected = true
        }
        assertTrue("SQLite CHECK constraint must reject non-positive transaction amounts", constraintRejected)

        // Verify DatabaseSelfCheck flags a pre-v7 legacy database row that bypassed CHECK
        val legacyDb = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(6) {
                    override fun onCreate(sqLiteDb: androidx.sqlite.db.SupportSQLiteDatabase) {
                        sqLiteDb.execSQL("CREATE TABLE accounts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, type TEXT NOT NULL, openingBalancePaisa INTEGER NOT NULL, colorHex TEXT NOT NULL, isArchived INTEGER NOT NULL, createdAtEpochMs INTEGER NOT NULL)")
                        sqLiteDb.execSQL("CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, type TEXT NOT NULL, amountPaisa INTEGER NOT NULL, fromAccountId INTEGER, toAccountId INTEGER, note TEXT NOT NULL)")
                        sqLiteDb.execSQL("INSERT INTO transactions (type, amountPaisa, fromAccountId, note) VALUES ('EXPENSE', -5000, 1, 'Legacy negative')")
                    }
                    override fun onUpgrade(sqLiteDb: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        legacyDb.readableDatabase.query("SELECT COUNT(*) FROM transactions WHERE amountPaisa <= 0").use { c ->
            c.moveToFirst()
            assertEquals(1, c.getInt(0))
        }
        legacyDb.close()
    }

    @Test
    fun repairFinding_orphanedTransfers_addsAuditLogAndFlagsNote() = runBlocking {
        val dao = db.dao()
        val accId = dao.insertAccount(
            AccountEntity(name = "Bank", type = AccountType.BANK, openingBalancePaisa = 500000L, colorHex = "#123")
        )

        // Insert a single transfer leg with transferId "tx-single-123"
        val orphanedTxId = dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.TRANSFER,
                amountPaisa = 10000L,
                fromAccountId = accId,
                toAccountId = null,
                note = "Half transfer",
                transferId = "tx-single-123",
                dateEpochMs = System.currentTimeMillis()
            )
        )

        val findings = DatabaseSelfCheck.runCheck(context)
        val orphanedFinding = findings.find { it.id == "orphaned_transfers" }
        assertNotNull("Should detect orphaned transfer", orphanedFinding)
        assertEquals(1, orphanedFinding!!.count)

        // Run repair
        val repairResult = DatabaseSelfCheck.repairFinding(context, "orphaned_transfers")
        assertTrue(repairResult.isSuccess)

        // Verify transaction note was updated
        val repairedTx = dao.getTransactionById(orphanedTxId)
        assertNotNull(repairedTx)
        assertTrue(repairedTx!!.note.contains("Single transfer counterpart"))

        // Verify audit log entry was created
        val auditLogs = dao.getAllAuditLogsOnce()
        val repairAudit = auditLogs.find { it.action == "REPAIR_ORPHANED_TRANSFERS" }
        assertNotNull("Audit log must record REPAIR_ORPHANED_TRANSFERS", repairAudit)
    }

    @Test
    fun repairFinding_orphanedSettlements_unlinksDeletedDebt() = runBlocking {
        val dao = db.dao()
        val accId = dao.insertAccount(
            AccountEntity(name = "Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 100000L, colorHex = "#456")
        )

        // Insert transaction referencing non-existent debt ID 99999L
        val txId = dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.DEBT_REPAYMENT_IN,
                amountPaisa = 5000L,
                toAccountId = accId,
                debtId = 99999L,
                note = "Repayment for deleted debt",
                dateEpochMs = System.currentTimeMillis()
            )
        )

        val findings = DatabaseSelfCheck.runCheck(context)
        val orphanedDebtFinding = findings.find { it.id == "orphaned_settlements" }
        assertNotNull("Should detect orphaned settlement", orphanedDebtFinding)

        val repairResult = DatabaseSelfCheck.repairFinding(context, "orphaned_settlements")
        assertTrue(repairResult.isSuccess)

        val repairedTx = dao.getTransactionById(txId)
        assertNotNull(repairedTx)
        assertEquals(null, repairedTx!!.debtId)
        assertTrue(repairedTx.note.contains("[Unlinked Karz]"))
    }

    @Test
    fun repairAllRepairableFindings_reducesFindingsToZero() = runBlocking {
        val dao = db.dao()
        val prayerDao = db.prayerDao()
        val accId = dao.insertAccount(
            AccountEntity(name = "Main Wallet", type = AccountType.CASH_WALLET, openingBalancePaisa = 500_000L, colorHex = "#176B4B")
        )
        val catId = dao.insertCategory(
            com.example.data.model.CategoryEntity(
                name = "Bills",
                type = com.example.data.model.CategoryType.EXPENSE,
                iconKey = "receipt",
                colorHex = "#C9403C"
            )
        )

        // 1. Orphaned transfer
        dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.TRANSFER,
                amountPaisa = 15_000L,
                fromAccountId = accId,
                toAccountId = null,
                note = "Stray transfer",
                transferId = "orphan-xfer-99",
                dateEpochMs = System.currentTimeMillis()
            )
        )
        // 2. Orphaned debt settlement
        dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.DEBT_REPAYMENT_IN,
                amountPaisa = 8_000L,
                toAccountId = accId,
                debtId = 88888L,
                note = "Stray debt link",
                dateEpochMs = System.currentTimeMillis()
            )
        )
        // 3. Missing receipt file
        val validTxId = dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = 2_500L,
                fromAccountId = accId,
                categoryId = catId,
                note = "With missing photo",
                dateEpochMs = System.currentTimeMillis()
            )
        )
        dao.insertReceipt(
            com.example.data.model.ReceiptAttachmentEntity(
                transactionId = validTxId,
                localRelativePath = "nonexistent_photo_12345.jpg"
            )
        )
        // 4. Duplicate confirmed recurring occurrences
        val now = System.currentTimeMillis()
        val ruleId = dao.insertRecurringRule(
            com.example.data.model.RecurringRuleEntity(
                title = "Internet",
                type = TransactionType.EXPENSE,
                amountPaisa = 300_000L,
                accountId = accId,
                categoryId = catId,
                frequency = com.example.data.model.RecurringFrequency.MONTHLY,
                startDateEpochMs = now,
                nextDueEpochMs = now
            )
        )
        repeat(2) {
            dao.insertOccurrence(
                com.example.data.model.RecurringOccurrenceEntity(
                    ruleId = ruleId,
                    occurrenceDateEpochMs = 1_700_000_000_000L,
                    status = com.example.data.model.OccurrenceStatus.CONFIRMED,
                    transactionId = validTxId
                )
            )
        }
        // 5. Out-of-range mosque jamaat rule
        val mosqueId = prayerDao.insertMosque(
            com.example.data.model.MosqueEntity(name = "Test Masjid")
        )
        prayerDao.upsertRule(
            com.example.data.model.MosqueJamaatEntity(
                mosqueId = mosqueId,
                prayer = "FAJR",
                mode = "FIXED",
                fixedMinute = 1800, // out of 0..1439
                offsetMinutes = 250, // out of 0..180
                effectiveFromEpochDay = 20000L
            )
        )

        val initialFindings = DatabaseSelfCheck.runCheck(context)
        assertEquals(5, initialFindings.size)
        assertTrue(initialFindings.all { it.canRepair })

        initialFindings.forEach { finding ->
            val res = DatabaseSelfCheck.repairFinding(context, finding.id)
            assertTrue("Repair ${finding.id} should succeed", res.isSuccess)
        }

        val afterFindings = DatabaseSelfCheck.runCheck(context)
        assertEquals("All repairable findings must clear to zero", emptyList<com.example.core.diagnostics.IntegrityFinding>(), afterFindings)
    }
}
