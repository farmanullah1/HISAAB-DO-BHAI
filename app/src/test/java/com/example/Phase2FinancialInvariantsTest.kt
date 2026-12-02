package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.dues.DueKind
import com.example.core.finance.NetWorthCalculator
import com.example.data.database.HisaabDao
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
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.data.model.KametiCadence
import com.example.data.model.OccurrenceStatus
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringOccurrenceEntity
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionType
import com.example.data.repository.DueRepository
import com.example.data.repository.HisaabRepository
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
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase2FinancialInvariantsTest {

    private lateinit var context: Context
    private lateinit var db: HisaabDatabase
    private lateinit var dao: HisaabDao
    private lateinit var repo: HisaabRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.dao()
        repo = HisaabRepository(context, dao, db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun recordTransfer_createsPairedRows_coalescesForUi_andConservesBalances() = runBlocking {
        val cashId = dao.insertAccount(
            AccountEntity(name = "Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 100_000L, colorHex = "#165B40")
        )
        val bankId = dao.insertAccount(
            AccountEntity(name = "Meezan", type = AccountType.BANK, openingBalancePaisa = 300_000L, colorHex = "#2563EB")
        )

        val debitId = repo.recordTransfer(
            amountPaisa = 45_000L,
            fromAccountId = bankId,
            toAccountId = cashId,
            note = "ATM withdrawal",
            dateEpochMs = 1_700_000_000_000L
        )

        val rawTransfers = dao.getAllTransactionsFlow().first().filter { it.type == TransactionType.TRANSFER }
        assertEquals(2, rawTransfers.size)
        val transferGroupId = rawTransfers.first().transferId
        assertNotNull(transferGroupId)
        assertTrue(rawTransfers.all { it.transferId == transferGroupId })
        assertEquals(1, rawTransfers.count { it.fromAccountId == bankId && it.toAccountId == null })
        assertEquals(1, rawTransfers.count { it.fromAccountId == null && it.toAccountId == cashId })

        val uiItems = repo.transactionsWithDetails.first()
        assertEquals(1, uiItems.size)
        assertEquals("Meezan", uiItems.first().fromAccountName)
        assertEquals("Cash", uiItems.first().toAccountName)
        assertEquals(45_000L, uiItems.first().transaction.amountPaisa)

        assertEquals(145_000L, dao.getAccountBalanceFlow(cashId).first())
        assertEquals(255_000L, dao.getAccountBalanceFlow(bankId).first())
        assertEquals(400_000L, dao.getTotalBalanceFlow().first())

        // Delete & restore paired transfer atomically
        val deleted = repo.deleteTransactionGroup(debitId)
        assertEquals(2, deleted.size)
        assertEquals(0, dao.getAllTransactionsFlow().first().size)
        assertEquals(100_000L, dao.getAccountBalanceFlow(cashId).first())
        assertEquals(300_000L, dao.getAccountBalanceFlow(bankId).first())

        repo.restoreTransactions(deleted)
        assertEquals(2, dao.getAllTransactionsFlow().first().size)
        assertEquals(145_000L, dao.getAccountBalanceFlow(cashId).first())
        assertEquals(255_000L, dao.getAccountBalanceFlow(bankId).first())
    }

    @Test
    fun getTotalBalanceFlow_remainsConsistentWithTransfersTouchingArchivedAccount() = runBlocking {
        val activeId = dao.insertAccount(
            AccountEntity(name = "Active Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 100_000L, colorHex = "#165B40")
        )
        val archivedBankId = dao.insertAccount(
            AccountEntity(name = "Old Bank", type = AccountType.BANK, openingBalancePaisa = 50_000L, isArchived = false, colorHex = "#2563EB")
        )

        repo.recordTransfer(
            amountPaisa = 20_000L,
            fromAccountId = archivedBankId,
            toAccountId = activeId,
            note = "Move out before archive",
            dateEpochMs = 1_700_000_000_000L
        )
        dao.updateAccount(
            AccountEntity(
                id = archivedBankId,
                name = "Old Bank",
                type = AccountType.BANK,
                openingBalancePaisa = 50_000L,
                isArchived = true,
                colorHex = "#2563EB"
            )
        )

        // Active Cash has 100,000 + 20,000 = 120,000. Total balance of active accounts MUST equal 120,000.
        assertEquals(120_000L, dao.getAccountBalanceFlow(activeId).first())
        assertEquals(120_000L, dao.getTotalBalanceFlow().first())
    }

    @Test
    fun updateTransaction_convertsTransferToExpenseWithoutOrphanLeg() = runBlocking {
        val cashId = dao.insertAccount(
            AccountEntity(name = "Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 100_000L, colorHex = "#165B40")
        )
        val bankId = dao.insertAccount(
            AccountEntity(name = "Bank", type = AccountType.BANK, openingBalancePaisa = 200_000L, colorHex = "#2563EB")
        )
        val catId = dao.insertCategory(
            CategoryEntity(name = "Bills", type = CategoryType.EXPENSE, iconKey = "bolt", colorHex = "#C84630")
        )

        val txId = repo.recordTransfer(50_000L, bankId, cashId, "Wrong type", 1_700_000_000_000L)
        repo.updateTransaction(
            txId = txId,
            type = TransactionType.EXPENSE,
            amountPaisa = 25_000L,
            fromAccountId = bankId,
            toAccountId = null,
            categoryId = catId,
            note = "Corrected bill",
            dateEpochMs = 1_700_000_100_000L,
            receiptPath = null
        )

        val allTxs = dao.getAllTransactionsFlow().first()
        assertEquals(1, allTxs.size)
        assertEquals(TransactionType.EXPENSE, allTxs.first().type)
        assertNull(allTxs.first().transferId)
        assertEquals(100_000L, dao.getAccountBalanceFlow(cashId).first())
        assertEquals(175_000L, dao.getAccountBalanceFlow(bankId).first())
    }

    @Test
    fun confirmRecurringPayment_isIdempotentOnRepeatedCalls() = runBlocking {
        val accId = dao.insertAccount(
            AccountEntity(name = "Bank", type = AccountType.BANK, openingBalancePaisa = 100_000L, colorHex = "#2563EB")
        )
        val catId = dao.insertCategory(
            CategoryEntity(name = "Internet", type = CategoryType.EXPENSE, iconKey = "wifi", colorHex = "#C84630")
        )
        val ruleId = dao.insertRecurringRule(
            RecurringRuleEntity(
                title = "StormFiber",
                type = TransactionType.EXPENSE,
                amountPaisa = 5_000L,
                accountId = accId,
                categoryId = catId,
                frequency = RecurringFrequency.MONTHLY,
                startDateEpochMs = 1_700_000_000_000L,
                nextDueEpochMs = 1_700_000_000_000L
            )
        )
        val occId = dao.insertOccurrence(
            RecurringOccurrenceEntity(
                ruleId = ruleId,
                occurrenceDateEpochMs = 1_700_000_000_000L,
                status = OccurrenceStatus.PENDING
            )
        )

        val firstTxId = repo.confirmRecurringPayment(occId)
        val secondTxId = repo.confirmRecurringPayment(occId)

        assertEquals(firstTxId, secondTxId)
        assertEquals(1, dao.getAllTransactionsFlow().first().size)
        assertEquals(95_000L, dao.getAccountBalanceFlow(accId).first())
    }

    @Test
    fun kametiAndImportAndInstallments_enforceIdempotencyAndDeleteConstraints() = runBlocking {
        val accId = dao.insertAccount(
            AccountEntity(name = "Main", type = AccountType.CASH_WALLET, openingBalancePaisa = 200_000L, colorHex = "#165B40")
        )

        // 1. Bank SMS import fingerprint idempotency
        val tx1 = repo.importBankTransaction(TransactionType.EXPENSE, 10_000L, accId, "POS", 1_700_000_000_000L, "fp-unique-1")
        val tx2 = repo.importBankTransaction(TransactionType.EXPENSE, 10_000L, accId, "POS", 1_700_000_000_000L, "fp-unique-1")
        assertEquals(tx1, tx2)
        assertEquals(1, dao.getAllTransactionsFlow().first().size)

        // 2. Kameti overpay & double payout guards
        val kametiId = repo.createKameti(
            name = "Home Kameti",
            memberCount = 3,
            contributionPaisa = 20_000L,
            cadence = KametiCadence.MONTHLY,
            startDateEpochDay = 20_000L,
            totalInstallments = 3,
            myPayoutInstallment = 2,
            expectedPayoutPaisa = 60_000L,
            note = ""
        )
        val contrib = dao.getContributionsForKametiFlow(kametiId).first().first()
        val overpayResult = runCatching { repo.recordKametiContribution(contrib.id, accId, 25_000L, 20_000L, "") }
        assertTrue(overpayResult.isFailure)

        repo.recordKametiContribution(contrib.id, accId, 20_000L, 20_000L, "")
        val doublePayContrib = runCatching { repo.recordKametiContribution(contrib.id, accId, 20_000L, 20_000L, "") }
        assertTrue(doublePayContrib.isFailure)

        val payout = dao.getPayoutForKametiFlow(kametiId).first()!!
        repo.claimKametiPayout(payout.id, kametiId, accId, 60_000L, 20_030L, "")
        val doubleClaim = runCatching { repo.claimKametiPayout(payout.id, kametiId, accId, 60_000L, 20_030L, "") }
        assertTrue(doubleClaim.isFailure)

        // 3. Debt installment duplicate split rejection + safe deleteDebt (despite ON DELETE RESTRICT)
        val debtId = repo.createDebt(
            personName = "Usman",
            direction = DebtDirection.I_GAVE,
            amountPaisa = 30_000L,
            dateEpochMs = 1_700_000_000_000L,
            accountId = accId,
            recordCashMovement = true,
            kind = DebtKind.MONEY
        )
        repo.splitDebtIntoInstallments(debtId, 3, isWeekly = false, firstDueDateEpochDay = 20_100L)
        val duplicateSplit = runCatching {
            repo.splitDebtIntoInstallments(debtId, 2, isWeekly = false, firstDueDateEpochDay = 20_100L)
        }
        assertTrue(duplicateSplit.isFailure)

        // Delete debt cleanly without FK RESTRICT exception and unlink cash transactions
        repo.deleteDebt(debtId)
        assertNull(dao.getDebtById(debtId))
        assertEquals(0, dao.getInstallmentsCountForDebt(debtId))
        assertTrue(dao.getAllTransactionsFlow().first().none { it.debtId == debtId })
    }

    @Test
    fun dueRepositoryAndNetWorth_includePartiallyPaidDebtsWithExactOutstandingPaisa() = runBlocking {
        val accId = dao.insertAccount(
            AccountEntity(name = "Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 100_000L, colorHex = "#165B40")
        )
        val today = LocalDate.now(ZoneId.systemDefault())
        val dueDay = today.plusDays(2)
        val dueEpochMs = dueDay.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val debtId = repo.createDebt(
            personName = "Sana",
            direction = DebtDirection.I_GAVE,
            amountPaisa = 100_000L,
            dateEpochMs = dueEpochMs - 86_400_000L,
            dueDateEpochMs = dueEpochMs,
            description = "Laptop advance",
            accountId = accId,
            recordCashMovement = false
        )
        repo.recordDebtRepayment(
            debtId = debtId,
            amountPaisa = 40_000L,
            dateEpochMs = dueEpochMs,
            recordCashMovement = false,
            note = "Part 1"
        )

        val debt = dao.getDebtById(debtId)!!
        assertEquals(DebtStatus.PARTIALLY_PAID, debt.status)

        val dueRepo = DueRepository(dao)
        val dues = dueRepo.observeRange(today.toEpochDay(), today.plusDays(5).toEpochDay()).first()
        val matching = dues.firstOrNull { it.sourceType == "DEBT" && it.sourceId == debtId }
        assertNotNull("PARTIALLY_PAID debt must appear in DueRepository", matching)
        assertEquals(DueKind.KARZ_OWES_YOU, matching!!.kind)
        assertEquals(60_000L, matching.amountPaisa)

        val events = dao.getDebtEventsForDebt(debtId)
        val snapshot = NetWorthCalculator.calculate(
            accounts = listOf(AccountWithBalance(AccountEntity(id = accId, name = "Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 100_000L, colorHex = "#165B40"), 100_000L)),
            savingsGoals = emptyList(),
            debts = listOf(DebtWithDetails(debt = debt, events = events))
        )
        assertEquals(60_000L, snapshot.receivablesPaisa)
        assertEquals(160_000L, snapshot.netWorthPaisa)
    }
}
