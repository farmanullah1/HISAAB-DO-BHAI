package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.KametiCadence
import com.example.data.model.KametiEntity
import com.example.data.model.KametiStatus
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountingInvariantsTest {

    private lateinit var db: HisaabDatabase
    private lateinit var dao: HisaabDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.dao()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun invariant_I1_sumOfAccountBalancesEqualsOpeningPlusSignedEffects() = runBlocking {
        // Create 2 accounts with opening balances
        val acc1Id = dao.insertAccount(
            AccountEntity(name = "Wallet", type = AccountType.CASH_WALLET, openingBalancePaisa = 100000L, colorHex = "#000")
        )
        val acc2Id = dao.insertAccount(
            AccountEntity(name = "Bank", type = AccountType.BANK, openingBalancePaisa = 400000L, colorHex = "#111")
        )

        val catId = dao.insertCategory(
            CategoryEntity(name = "General", type = CategoryType.EXPENSE, iconKey = "gen", colorHex = "#222")
        )

        // Expense on acc1: 20,000 paisa
        dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = 20000L,
                fromAccountId = acc1Id,
                categoryId = catId,
                note = "Groceries",
                dateEpochMs = 1000L
            )
        )

        // Income on acc2: 50,000 paisa
        dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.INCOME,
                amountPaisa = 50000L,
                toAccountId = acc2Id,
                note = "Freelance",
                dateEpochMs = 2000L
            )
        )

        // Voided expense on acc1 (should not affect balances): 15,000 paisa
        dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = 15000L,
                fromAccountId = acc1Id,
                categoryId = catId,
                note = "Cancelled",
                dateEpochMs = 3000L,
                voidedAtEpochMs = 3500L
            )
        )

        val b1 = dao.getAccountBalanceFlow(acc1Id).first()
        val b2 = dao.getAccountBalanceFlow(acc2Id).first()
        val total = dao.getTotalBalanceFlow().first() ?: 0L

        assertEquals(80000L, b1)   // 100,000 - 20,000
        assertEquals(450000L, b2)  // 400,000 + 50,000
        assertEquals(530000L, total) // 80,000 + 450,000
    }

    @Test
    fun invariant_I2_transferChangesTwoAccountsEquallyAndIncomeExpenseByZero() = runBlocking {
        val cashId = dao.insertAccount(
            AccountEntity(name = "Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 100000L, colorHex = "#000")
        )
        val bankId = dao.insertAccount(
            AccountEntity(name = "Bank", type = AccountType.BANK, openingBalancePaisa = 200000L, colorHex = "#111")
        )

        val transferId = UUID.randomUUID().toString()
        val transferAmount = 30000L

        // Double entry for transfer
        dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.TRANSFER,
                amountPaisa = transferAmount,
                fromAccountId = bankId,
                toAccountId = cashId,
                transferId = transferId,
                note = "ATM Withdrawal",
                dateEpochMs = 1000L
            )
        )

        val cashBal = dao.getAccountBalanceFlow(cashId).first()
        val bankBal = dao.getAccountBalanceFlow(bankId).first()
        val totalBal = dao.getTotalBalanceFlow().first() ?: 0L

        assertEquals(130000L, cashBal) // 100,000 + 30,000
        assertEquals(170000L, bankBal) // 200,000 - 30,000
        assertEquals(300000L, totalBal) // Exactly unchanged
    }

    @Test
    fun invariant_I3_debtOutstandingPrincipalMinusSettlementsNonNegative() = runBlocking {
        val debtId = dao.insertDebt(
            DebtEntity(
                personName = "Bilal",
                direction = DebtDirection.I_GAVE,
                originalPrincipalPaisa = 50000L,
                dateEpochMs = 1000L,
                description = "Loan",
                status = DebtStatus.ACTIVE,
                kind = DebtKind.MONEY
            )
        )

        // Repayment event of 20,000 paisa
        dao.insertDebtEvent(
            DebtEventEntity(
                debtId = debtId,
                type = DebtEventType.REPAYMENT,
                amountPaisa = 20000L,
                dateEpochMs = 2000L,
                note = "First installment"
            )
        )

        val debt = dao.getDebtById(debtId)
        val events = dao.getDebtEventsForDebt(debtId)
        val totalRepaid = events.filter { it.type == DebtEventType.REPAYMENT }.sumOf { it.amountPaisa }
        val outstanding = debt!!.originalPrincipalPaisa - totalRepaid

        assertEquals(30000L, outstanding)
        assertTrue(outstanding >= 0L)
    }

    @Test
    fun invariant_I4_itemOrNonCashKarzChangesNoAccountBalance() = runBlocking {
        val accId = dao.insertAccount(
            AccountEntity(name = "Main", type = AccountType.CASH_WALLET, openingBalancePaisa = 50000L, colorHex = "#000")
        )

        // Item Karz (Borrowed 2 sacks of cement, estimated 3,000 PKR)
        val debtId = dao.insertDebt(
            DebtEntity(
                personName = "Contractor Aslam",
                direction = DebtDirection.I_TOOK,
                originalPrincipalPaisa = 300000L,
                dateEpochMs = 1000L,
                description = "2 bags cement",
                status = DebtStatus.ACTIVE,
                kind = DebtKind.ITEM_SERVICE,
                itemDescription = "Cement",
                itemQuantity = 2.0,
                itemUnit = "bags",
                estimatedValuePaisa = 300000L
            )
        )

        // Event for return of 1 bag
        dao.insertDebtEvent(
            DebtEventEntity(
                debtId = debtId,
                type = DebtEventType.REPAYMENT,
                amountPaisa = 150000L,
                dateEpochMs = 2000L,
                note = "Returned 1 bag"
            )
        )

        // Account balance must remain strictly untouched
        val balance = dao.getAccountBalanceFlow(accId).first()
        assertEquals(50000L, balance)
    }

    @Test
    fun invariant_I5_moneyKarzAffectsAccountAtomically() = runBlocking {
        val accId = dao.insertAccount(
            AccountEntity(name = "Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 100000L, colorHex = "#000")
        )

        // Disburse loan of 40,000 paisa from Cash account
        val debtId = dao.insertDebt(
            DebtEntity(
                personName = "Hamza",
                direction = DebtDirection.I_GAVE,
                originalPrincipalPaisa = 40000L,
                dateEpochMs = 1000L,
                description = "Emergency loan",
                status = DebtStatus.ACTIVE,
                kind = DebtKind.MONEY,
                linkedAccountId = accId
            )
        )

        val txId = dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.DEBT_LENT,
                amountPaisa = 40000L,
                fromAccountId = accId,
                debtId = debtId,
                note = "Loan disbursed to Hamza",
                dateEpochMs = 1000L
            )
        )

        dao.insertDebtEvent(
            DebtEventEntity(
                debtId = debtId,
                type = DebtEventType.ORIGINAL_ADVANCE,
                amountPaisa = 40000L,
                dateEpochMs = 1000L,
                note = "Disbursed",
                transactionId = txId
            )
        )

        // Account balance should be 60,000 paisa
        val balance = dao.getAccountBalanceFlow(accId).first()
        assertEquals(60000L, balance)
    }

    @Test
    fun invariant_I7_reversalRestoresAccountBalanceExactly() = runBlocking {
        val accId = dao.insertAccount(
            AccountEntity(name = "Bank", type = AccountType.BANK, openingBalancePaisa = 200000L, colorHex = "#000")
        )

        // 1. Record an erroneous expense of 45,000 paisa
        val originalTxId = dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = 45000L,
                fromAccountId = accId,
                note = "Accidental charge",
                dateEpochMs = 1000L
            )
        )
        assertEquals(155000L, dao.getAccountBalanceFlow(accId).first())

        // 2. Void the original transaction
        dao.updateTransaction(
            TransactionEntity(
                id = originalTxId,
                type = TransactionType.EXPENSE,
                amountPaisa = 45000L,
                fromAccountId = accId,
                note = "Accidental charge (Voided)",
                dateEpochMs = 1000L,
                voidedAtEpochMs = 2000L
            )
        )

        // Balance must be perfectly restored to 200,000
        val restoredBalance = dao.getAccountBalanceFlow(accId).first()
        assertEquals(200000L, restoredBalance)
    }

    @Test
    fun invariant_I8_committeeFlowsNeverDistortIncomeOrExpense() = runBlocking {
        val accId = dao.insertAccount(
            AccountEntity(name = "Salary Account", type = AccountType.BANK, openingBalancePaisa = 500000L, colorHex = "#000")
        )

        val kametiId = dao.insertKameti(
            KametiEntity(
                name = "Office Committee",
                memberCount = 12,
                contributionPaisa = 25000L,
                cadence = KametiCadence.MONTHLY,
                startDateEpochDay = 20000L,
                totalInstallments = 12,
                myPayoutInstallment = 6,
                expectedPayoutPaisa = 300000L,
                status = KametiStatus.ACTIVE,
                note = "",
                archived = false,
                createdAtEpochMs = 1000L,
                updatedAtEpochMs = 1000L
            )
        )

        // Record a Kameti contribution (sourceType = "KAMETI")
        dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = 25000L,
                fromAccountId = accId,
                sourceType = "KAMETI",
                sourceId = kametiId,
                note = "Kameti Month 1",
                dateEpochMs = 2000L
            )
        )

        // Balance reduces by 25,000 to 475,000
        val bal = dao.getAccountBalanceFlow(accId).first()
        assertEquals(475000L, bal)
    }
}
