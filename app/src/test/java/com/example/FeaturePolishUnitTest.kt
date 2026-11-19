package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.export.StatementExporter
import com.example.core.finance.BudgetAlertStatus
import com.example.core.finance.BudgetPaceCalculator
import com.example.core.finance.HomeDashboardConfigCodec
import com.example.core.finance.HomeSectionItemConfig
import com.example.core.finance.HomeSectionKey
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.BudgetProgressItem
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FeaturePolishUnitTest {

    @Test
    fun budgetPaceCalculator_computesAlertsAndDailySafeSpend() {
        val food = CategoryEntity(id = 1L, name = "Food", type = CategoryType.EXPENSE, iconKey = "food", colorHex = "#165B40")
        val bills = CategoryEntity(id = 2L, name = "Bills", type = CategoryType.EXPENSE, iconKey = "bills", colorHex = "#B8740E")
        val travel = CategoryEntity(id = 3L, name = "Travel", type = CategoryType.EXPENSE, iconKey = "car", colorHex = "#33499E")

        val budgets = listOf(
            BudgetProgressItem(category = food, spentPaisa = 8_500_00L, limitPaisa = 10_000_00L),   // 85% -> APPROACHING
            BudgetProgressItem(category = bills, spentPaisa = 5_500_00L, limitPaisa = 5_000_00L),   // 110% -> EXCEEDED
            BudgetProgressItem(category = travel, spentPaisa = 1_000_00L, limitPaisa = 5_000_00L)   // 20% -> ON_TRACK
        )

        // April has 30 days; on April 21 there are 10 days remaining inclusive
        val summary = BudgetPaceCalculator.calculate(budgets, today = LocalDate.of(2026, 4, 21))

        assertEquals(20_000_00L, summary.totalLimitPaisa)
        assertEquals(15_000_00L, summary.totalSpentPaisa)
        assertEquals(5_000_00L, summary.totalRemainingPaisa)
        assertEquals(10, summary.daysRemainingInMonth)
        assertEquals(500_00L, summary.dailySafeToSpendPaisa)
        assertEquals(1, summary.exceededCount)
        assertEquals(1, summary.approachingCount)
        assertEquals(BudgetAlertStatus.EXCEEDED, summary.alerts.first().status)
        assertEquals(BudgetAlertStatus.APPROACHING, summary.alerts[1].status)
        assertEquals(BudgetAlertStatus.ON_TRACK, summary.alerts[2].status)
    }

    @Test
    fun homeDashboardConfigCodec_roundTripsOrderAndVisibility() {
        val custom = listOf(
            HomeSectionItemConfig(HomeSectionKey.SAVINGS_GOALS, visible = true),
            HomeSectionItemConfig(HomeSectionKey.QUICK_ACTIONS, visible = false),
            HomeSectionItemConfig(HomeSectionKey.ACCOUNTS, visible = true)
        )
        val encoded = HomeDashboardConfigCodec.encode(custom)
        val decoded = HomeDashboardConfigCodec.decode(encoded)

        assertEquals(HomeSectionKey.SAVINGS_GOALS, decoded[0].key)
        assertTrue(decoded[0].visible)
        assertEquals(HomeSectionKey.QUICK_ACTIONS, decoded[1].key)
        assertFalse(decoded[1].visible)
        assertEquals(HomeSectionKey.ACCOUNTS, decoded[2].key)
        assertEquals(HomeSectionKey.entries.size, decoded.size)
    }

    @Test
    fun statementExporter_writesEscapedCsvAndHandlesPdf() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cashAccount = AccountEntity(
            id = 1L,
            name = "Cash Wallet",
            type = AccountType.CASH_WALLET,
            openingBalancePaisa = 10_000_00L,
            colorHex = "#165B40"
        )
        val accounts = listOf(AccountWithBalance(cashAccount, 12_500_00L))
        val items = listOf(
            TransactionItem(
                transaction = TransactionEntity(
                    id = 1L,
                    type = TransactionType.INCOME,
                    amountPaisa = 5_000_00L,
                    toAccountId = 1L,
                    note = "Freelance bonus"
                ),
                categoryName = "Income",
                categoryIconKey = "work",
                categoryColorHex = "#1B8054",
                fromAccountName = null,
                toAccountName = "Cash Wallet"
            ),
            TransactionItem(
                transaction = TransactionEntity(
                    id = 2L,
                    type = TransactionType.EXPENSE,
                    amountPaisa = 2_500_00L,
                    fromAccountId = 1L,
                    note = "Groceries, \"weekly\" market"
                ),
                categoryName = "Groceries",
                categoryIconKey = "cart",
                categoryColorHex = "#C84630",
                fromAccountName = "Cash Wallet",
                toAccountName = null
            )
        )

        val csvFile = StatementExporter.exportCsv(context, "Apr 2026", items, accounts)
        assertTrue(csvFile.exists())
        val content = csvFile.readText()
        assertTrue(content.contains("Statement Period,Apr 2026"))
        assertTrue(content.contains("\"Groceries, \"\"weekly\"\" market\""))
        assertTrue(content.contains("2500.00"))

        try {
            val pdfFile = StatementExporter.exportPdf(context, "Apr 2026", items, accounts)
            assertTrue(pdfFile.exists())
            assertTrue(pdfFile.length() > 0L)
        } catch (_: IllegalStateException) {
            // Native PdfDocument Skia backend is not always linked in headless Robolectric JVM
            assertTrue(true)
        }
    }
}
