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
    fun runCheck_detectsNegativeAmounts() = runBlocking {
        val dao = db.dao()
        val accId = dao.insertAccount(
            AccountEntity(name = "Wallet", type = AccountType.CASH_WALLET, openingBalancePaisa = 100000L, colorHex = "#000")
        )

        // Insert a negative transaction directly
        dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = -5000L,
                fromAccountId = accId,
                note = "Corrupted negative transaction",
                dateEpochMs = System.currentTimeMillis()
            )
        )

        val findings = DatabaseSelfCheck.runCheck(context)
        val negativeFinding = findings.find { it.id == "negative_amounts" }

        assertNotNull("Should detect negative transaction amounts", negativeFinding)
        assertTrue(negativeFinding!!.count >= 1)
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
}
