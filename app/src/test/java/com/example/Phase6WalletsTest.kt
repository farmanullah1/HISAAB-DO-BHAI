package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.finance.NetWorthCalculator
import com.example.core.finance.WalletActivityCalculator
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.repository.HisaabRepository
import com.example.ui.screens.home.AccountsRow
import com.example.ui.screens.home.BalanceHeroCard
import com.example.ui.theme.HisaabTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase6WalletsTest {

    @get:Rule
    val composeRule = createComposeRule()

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
    fun repository_tracksOpeningBalanceAdjustmentsAndMobileWalletType() = runBlocking {
        val id = repo.addAccount(
            name = "JazzCash",
            type = AccountType.MOBILE_WALLET,
            openingBalancePaisa = 50_000L,
            colorHex = "#D6A15C"
        )
        val createdAcc = dao.getAccountById(id)!!
        assertEquals(AccountType.MOBILE_WALLET, createdAcc.type)

        repo.updateAccount(createdAcc.copy(openingBalancePaisa = 75_000L))

        val expCatId = dao.insertCategory(
            CategoryEntity(name = "Other Expense", type = CategoryType.EXPENSE, iconKey = "more", colorHex = "#8A8F99")
        )
        repo.recordAccountReconciliation(
            accountId = id,
            diffPaisa = -5_000L,
            categoryId = expCatId,
            note = "Wallet count sync"
        )

        val logs = dao.getAllAuditLogsOnce().filter { it.entityId == id }
        assertTrue(logs.any { it.entityType == "ACCOUNT_OPENING" && it.action == "CREATED" && it.amountPaisa == 50_000L })
        assertTrue(logs.any { it.entityType == "ACCOUNT_OPENING" && it.action == "ADJUSTED" && it.amountPaisa == 25_000L })
        assertTrue(logs.any { it.entityType == "ACCOUNT_RECONCILIATION" && it.action == "ADJUSTED" && it.amountPaisa == -5_000L })
        assertEquals(70_000L, dao.getAccountBalanceFlow(id).first())
    }

    @Test
    fun netWorthCalculator_detectsDeductedGoalsFromTaggedTransactions() {
        val acc = AccountWithBalance(
            account = AccountEntity(id = 1L, name = "Bank", type = AccountType.BANK, colorHex = "#165B40"),
            balancePaisa = 400_000L
        )
        val goal = HisaabRepository.SavingsGoalProgress(
            goal = SavingsGoalEntity(id = 10L, name = "Hajj", targetPaisa = 500_000L, createdAtEpochMs = 1000L),
            savedPaisa = 150_000L
        )
        val deductedTx = TransactionItem(
            transaction = TransactionEntity(
                id = 1L,
                type = TransactionType.EXPENSE,
                amountPaisa = 50_000L,
                fromAccountId = 1L,
                note = "Savings jar: Hajj #savings-jar",
                dateEpochMs = 2000L
            ),
            categoryName = "Other Expense",
            categoryIconKey = "more",
            categoryColorHex = "#8A8F99",
            fromAccountName = "Bank",
            toAccountName = null
        )

        val snapshot = NetWorthCalculator.calculate(
            accounts = listOf(acc),
            savingsGoals = listOf(goal),
            debts = emptyList(),
            transactions = listOf(deductedTx)
        )
        assertEquals(50_000L, snapshot.deductedSavingsGoalsPaisa)
        assertEquals(100_000L, snapshot.virtualSavingsGoalsPaisa)
        assertEquals(450_000L, snapshot.totalAssetsPaisa)
    }

    @Test
    fun walletActivityCalculator_sortsPinnedAndSummarizesWallet() {
        val cash = AccountWithBalance(AccountEntity(1L, "Cash", AccountType.CASH_WALLET, 10_000L, "#165B40"), 15_000L)
        val jazz = AccountWithBalance(AccountEntity(2L, "SadaPay", AccountType.MOBILE_WALLET, 20_000L, "#5B8A8A"), 45_000L)
        val custom = AccountWithBalance(AccountEntity(3L, "Locker", AccountType.OTHER, 50_000L, "#3D5A80"), 50_000L)

        val sorted = WalletActivityCalculator.sortPinnedFirst(listOf(cash, jazz, custom), setOf(2L))
        assertEquals(listOf(2L, 1L, 3L), sorted.map { it.account.id })
        assertEquals("Mobile Wallet", WalletActivityCalculator.accountTypeLabel(AccountType.MOBILE_WALLET))
        assertEquals("Custom", WalletActivityCalculator.accountTypeLabel(AccountType.OTHER))

        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 9, 10)
        val recentMs = today.minusDays(3).atStartOfDay(zone).toInstant().toEpochMilli() + 3600_000L
        val summary = WalletActivityCalculator.summarizeWallet(
            accountWithBalance = jazz,
            isPinned = true,
            transactions = listOf(
                TransactionItem(
                    TransactionEntity(id = 1L, type = TransactionType.INCOME, amountPaisa = 30_000L, toAccountId = 2L, dateEpochMs = recentMs),
                    "Salary", "payments", "#165B40", null, "SadaPay"
                ),
                TransactionItem(
                    TransactionEntity(id = 2L, type = TransactionType.EXPENSE, amountPaisa = 5_000L, fromAccountId = 2L, dateEpochMs = recentMs),
                    "Food", "restaurant", "#E07A5F", "SadaPay", null
                )
            ),
            auditLogs = emptyList(),
            today = today,
            zoneId = zone
        )
        assertTrue(summary.isPinned)
        assertEquals(30_000L, summary.monthIncomePaisa)
        assertEquals(5_000L, summary.monthExpensePaisa)
        assertEquals(25_000L, summary.netMonthFlowPaisa)
    }

    @Test
    fun balanceHeroAndAccountsRow_renderVirtualJarsAndInspectTrigger() {
        var inspectedId: Long? = null
        composeRule.setContent {
            HisaabTheme {
                androidx.compose.foundation.layout.Column {
                    BalanceHeroCard(
                        totalBalancePaisa = 100_000L,
                        remainingBalancePaisa = 80_000L,
                        incomeMonthPaisa = 50_000L,
                        spentMonthPaisa = 20_000L,
                        privacyMode = false,
                        virtualSavingsPaisa = 30_000L,
                        netWorthPaisa = 120_000L
                    )
                    AccountsRow(
                        accounts = listOf(
                            AccountWithBalance(
                                AccountEntity(9L, "Easypaisa", AccountType.MOBILE_WALLET, 100_000L, "#165B40"),
                                100_000L
                            )
                        ),
                        selectedAccountId = null,
                        onAccountSelected = {},
                        privacyMode = false,
                        pinnedWalletIds = setOf(9L),
                        onInspectWallet = { inspectedId = it }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("hero_reserved_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("hero_virtual_jars_badge").assertIsDisplayed()
        composeRule.onNodeWithText("Mobile Wallet", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("accounts_row_inspect_button").performClick()
        assertEquals(9L, inspectedId)
    }
}
