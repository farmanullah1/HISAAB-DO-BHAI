package com.example

import com.example.core.export.WarrantyClaimData
import com.example.core.finance.CurrencyExposureCalculator
import com.example.core.finance.LedgerBookSummaryCalculator
import com.example.core.finance.PaydayDueEvaluator
import com.example.core.finance.SpendingInsightsCalculator
import com.example.core.finance.SpendingPeriod
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.LedgerBookEntity
import com.example.data.model.PaydayRuleEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class V10FeaturesTest {

    @Test
    fun paydayDueEvaluator_filtersByActiveDayExecutedAndSnoozed() {
        val today = LocalDate.of(2026, 5, 10)
        val due = PaydayRuleEntity(
            id = 1L, ledgerId = 1L, title = "Salary", expectedIncomePaisa = 15_000_000L,
            paydayDayOfMonth = 1, targetAccountId = 1L, allocationsJson = "[]", isActive = true
        )
        val futureDay = due.copy(id = 2L, title = "Bonus", paydayDayOfMonth = 25)
        val alreadyExecuted = due.copy(id = 3L, title = "Already Paid", lastExecutedMonthKey = "2026-05")
        val snoozed = due.copy(id = 4L, title = "Snoozed")
        val inactive = due.copy(id = 5L, title = "Paused", isActive = false)
        val otherLedger = due.copy(id = 6L, ledgerId = 2L, title = "Shop Salary")

        val result = PaydayDueEvaluator.dueRules(
            rules = listOf(due, futureDay, alreadyExecuted, snoozed, inactive, otherLedger),
            snoozedKeys = setOf("4:2026-05"),
            activeLedgerId = 1L,
            today = today
        )
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun currencyExposureCalculator_groupsFxAndFlagsStaleRates() {
        val today = LocalDate.of(2026, 5, 10).toEpochDay()
        val pkr = AccountEntity(
            id = 1L, name = "Meezan", type = AccountType.BANK, openingBalancePaisa = 100_000L,
            colorHex = "#176B4B", currencyCode = "PKR", fxRateMicros = 1_000_000L
        )
        val usd = AccountEntity(
            id = 2L, name = "USD Savings", type = AccountType.BANK, openingBalancePaisa = 10_000L,
            colorHex = "#1D4ED8", currencyCode = "USD", fxRateMicros = 280_000_000L,
            rateUpdatedEpochDay = today - 45L
        )
        val aed = AccountEntity(
            id = 3L, name = "AED Wallet", type = AccountType.CASH_WALLET, openingBalancePaisa = 20_000L,
            colorHex = "#B45309", currencyCode = "AED", fxRateMicros = 76_000_000L,
            rateUpdatedEpochDay = today - 5L
        )

        assertTrue(CurrencyExposureCalculator.hasForeignCurrency(listOf(pkr, usd, aed)))
        assertFalse(CurrencyExposureCalculator.hasForeignCurrency(listOf(pkr)))

        val rows = CurrencyExposureCalculator.calculate(
            accounts = listOf(pkr, usd, aed),
            balancesByAccountId = mapOf(1L to 100_000L, 2L to 10_000L, 3L to 20_000L),
            todayEpochDay = today
        )
        assertEquals(3, rows.size)
        val usdRow = rows.first { it.currencyCode == "USD" }
        assertTrue(usdRow.isRateStale)
        assertEquals(2_800_000L, usdRow.pkrEquivalentPaisa)
        val aedRow = rows.first { it.currencyCode == "AED" }
        assertFalse(aedRow.isRateStale)
        assertEquals(1_520_000L, aedRow.pkrEquivalentPaisa)
    }

    @Test
    fun ledgerBookSummaryCalculator_computesPerBookCycleTotals() {
        val books = listOf(
            LedgerBookEntity(id = 1L, name = "Personal", iconKey = "wallet", colorHex = "#176B4B", isDefault = true),
            LedgerBookEntity(id = 2L, name = "Shop", iconKey = "shop", colorHex = "#B45309")
        )
        val txns = listOf(
            TransactionEntity(id = 1L, ledgerId = 1L, type = TransactionType.INCOME, amountPaisa = 500_000L, toAccountId = 1L, dateEpochMs = 1_000L, note = ""),
            TransactionEntity(id = 2L, ledgerId = 1L, type = TransactionType.EXPENSE, amountPaisa = 150_000L, fromAccountId = 1L, dateEpochMs = 1_500L, note = ""),
            TransactionEntity(id = 3L, ledgerId = 2L, type = TransactionType.INCOME, amountPaisa = 900_000L, toAccountId = 1L, dateEpochMs = 1_200L, note = ""),
            TransactionEntity(id = 4L, ledgerId = 2L, type = TransactionType.EXPENSE, amountPaisa = 200_000L, fromAccountId = 1L, dateEpochMs = 1_200L, voidedAtEpochMs = 2_000L, note = ""),
            TransactionEntity(id = 5L, ledgerId = 2L, type = TransactionType.EXPENSE, amountPaisa = 300_000L, fromAccountId = 1L, dateEpochMs = 9_999L, note = "")
        )
        val map = LedgerBookSummaryCalculator.summarizeByBook(books, txns, 500L, 2_000L)
        assertEquals(500_000L, map[1L]?.incomePaisa)
        assertEquals(150_000L, map[1L]?.expensePaisa)
        assertEquals(350_000L, map[1L]?.netPaisa)
        assertEquals(900_000L, map[2L]?.incomePaisa)
        assertEquals(0L, map[2L]?.expensePaisa)
    }

    @Test
    fun spendingInsights_currentCycleHonorsStartDay() {
        val zone = ZoneId.of("UTC")
        val today = LocalDate.of(2026, 5, 10)
        // Cycle starts on 25th -> current cycle is 2026-04-25..2026-05-24
        val inCycleMs = LocalDate.of(2026, 4, 28).atStartOfDay(zone).toInstant().toEpochMilli() + 1_000L
        val outCycleMs = LocalDate.of(2026, 4, 20).atStartOfDay(zone).toInstant().toEpochMilli() + 1_000L
        val items = listOf(
            TransactionItem(
                transaction = TransactionEntity(id = 1L, type = TransactionType.EXPENSE, amountPaisa = 40_000L, fromAccountId = 1L, dateEpochMs = inCycleMs, note = "Groceries"),
                categoryName = "Groceries", categoryIconKey = null, categoryColorHex = null, fromAccountName = "Cash", toAccountName = null
            ),
            TransactionItem(
                transaction = TransactionEntity(id = 2L, type = TransactionType.EXPENSE, amountPaisa = 99_000L, fromAccountId = 1L, dateEpochMs = outCycleMs, note = "Old"),
                categoryName = "Groceries", categoryIconKey = null, categoryColorHex = null, fromAccountName = "Cash", toAccountName = null
            )
        )
        val snap = SpendingInsightsCalculator.calculate(
            transactions = items,
            period = SpendingPeriod.CURRENT_CYCLE,
            zoneId = zone,
            today = today,
            cycleStartDayOfMonth = 25
        )
        assertEquals(40_000L, snap.expensePaisa)
        assertEquals(30, snap.daysInPeriod)
    }

    @Test
    fun warrantyClaimData_resolvesStatusLabelsProperly() {
        val today = 20_000L
        assertEquals("Receipt Only", WarrantyClaimData.resolveStatusLabel(null, today))
        assertEquals("Expired (5d ago)", WarrantyClaimData.resolveStatusLabel(today - 5L, today))
        assertEquals("Expiring in 12d", WarrantyClaimData.resolveStatusLabel(today + 12L, today))
        assertEquals("Active Warranty", WarrantyClaimData.resolveStatusLabel(today + 60L, today))
    }

    @Test
    fun khatamBitmask_tracksAllThirtyJuzAccurately() {
        var mask = 0
        for (juz in listOf(1, 15, 30)) {
            mask = mask or (1 shl (juz - 1))
        }
        assertEquals(3, Integer.bitCount(mask and 0x3FFFFFFF))
        // Toggle Juz 15 off
        mask = mask xor (1 shl (15 - 1))
        assertEquals(2, Integer.bitCount(mask and 0x3FFFFFFF))
        assertTrue((mask and (1 shl 0)) != 0)
        assertFalse((mask and (1 shl 14)) != 0)
        assertTrue((mask and (1 shl 29)) != 0)
    }
}
