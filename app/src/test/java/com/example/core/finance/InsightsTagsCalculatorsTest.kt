package com.example.core.finance

import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class InsightsTagsCalculatorsTest {

    private val zone = ZoneId.of("UTC")

    private fun makeTx(
        id: Long,
        type: TransactionType,
        amountPaisa: Long,
        note: String = "",
        categoryName: String = "Food",
        date: LocalDate = LocalDate.of(2026, 5, 10),
        voided: Boolean = false
    ): TransactionItem {
        val epochMs = date.atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000L
        return TransactionItem(
            transaction = TransactionEntity(
                id = id,
                type = type,
                amountPaisa = amountPaisa,
                note = note,
                dateEpochMs = epochMs,
                voidedAtEpochMs = if (voided) epochMs + 1000L else null
            ),
            categoryName = categoryName,
            categoryIconKey = "restaurant",
            categoryColorHex = "#4CAF50",
            fromAccountName = "Cash",
            toAccountName = null
        )
    }

    @Test
    fun tagCodec_normalizesEncodesParsesAndCounts() {
        assertEquals("my-tag_1", TransactionTagCodec.normalizeTag(" #My  Tag_1!! "))
        assertEquals("", TransactionTagCodec.normalizeTag("   ###   "))

        val encoded = TransactionTagCodec.encode(
            cleanNote = "Lunch with team #old",
            tags = listOf("#Work", "essential", "WORK", "!!!")
        )
        assertEquals("Lunch with team #work #essential", encoded)

        val parsed = TransactionTagCodec.parse(encoded)
        assertEquals("Lunch with team", parsed.cleanNote)
        assertEquals(listOf("work", "essential"), parsed.tags)

        val txs = listOf(
            makeTx(1L, TransactionType.EXPENSE, 5000L, note = "Tea #work #essential"),
            makeTx(2L, TransactionType.EXPENSE, 7000L, note = "Fuel #work"),
            makeTx(3L, TransactionType.EXPENSE, 9000L, note = "Voided #work", voided = true)
        )
        val tagCounts = TransactionTagCodec.extractAllTags(txs)
        assertEquals(listOf("work" to 2, "essential" to 1), tagCounts)
    }

    @Test
    fun spendingInsights_handlesEmptyAndCalculatesMomAndCategories() {
        val today = LocalDate.of(2026, 5, 15)
        val emptySnapshot = SpendingInsightsCalculator.calculate(emptyList(), SpendingPeriod.THIS_MONTH, zone, today)
        assertEquals(0, emptySnapshot.transactionCount)
        assertEquals(0L, emptySnapshot.expensePaisa)
        assertNull(emptySnapshot.topCategory)

        val txs = listOf(
            // Current month income & expenses (May 1..15)
            makeTx(1L, TransactionType.INCOME, 100_000_00L, note = "Salary", categoryName = "Salary", date = LocalDate.of(2026, 5, 1)),
            makeTx(2L, TransactionType.EXPENSE, 20_000_00L, note = "Groceries #essential", categoryName = "Groceries", date = LocalDate.of(2026, 5, 3)),
            makeTx(3L, TransactionType.EXPENSE, 10_000_00L, note = "Dinner #family", categoryName = "Food", date = LocalDate.of(2026, 5, 10)),
            makeTx(4L, TransactionType.EXPENSE, 50_000_00L, note = "Voided", categoryName = "Other", date = LocalDate.of(2026, 5, 11), voided = true),
            // Prior month comparable days (April 1..15) -> 20,000 PKR
            makeTx(5L, TransactionType.EXPENSE, 20_000_00L, note = "April spend", categoryName = "Groceries", date = LocalDate.of(2026, 4, 8))
        )

        val snapshot = SpendingInsightsCalculator.calculate(txs, SpendingPeriod.THIS_MONTH, zone, today)
        assertEquals(100_000_00L, snapshot.incomePaisa)
        assertEquals(30_000_00L, snapshot.expensePaisa)
        assertEquals(70_000_00L, snapshot.netPaisa)
        assertEquals(20_000_00L, snapshot.prevExpensePaisa)
        assertNotNull(snapshot.expenseDeltaPercent)
        assertEquals(50f, snapshot.expenseDeltaPercent!!, 0.5f)
        assertEquals("Groceries", snapshot.topCategory?.categoryName)
        assertEquals(2, snapshot.topTags.size)
        assertEquals("essential", snapshot.topTags.first().tag)
        assertEquals(20_000_00L, snapshot.topTags.first().spentPaisa)

        val threeMonthSnapshot = SpendingInsightsCalculator.calculate(txs, SpendingPeriod.THREE_MONTHS, zone, today)
        assertEquals(3, threeMonthSnapshot.weeklyBuckets.size)
        assertEquals(50_000_00L, threeMonthSnapshot.expensePaisa)
    }

    @Test
    fun financialCalculators_validateAndComputeExactSchedules() {
        val emi = FinancialCalculators.calculateInstallmentPlan(
            totalAmountPaisa = 100_000L,
            downPaymentPaisa = 0L,
            months = 3,
            markupPercent = 0f
        )
        assertNull(emi.error)
        assertEquals(33_334L, emi.monthlyInstallmentPaisa)
        assertEquals(3, emi.schedulePreview.size)
        assertEquals(100_000L, emi.schedulePreview.sumOf { it.amountPaisa })
        assertEquals(0L, emi.schedulePreview.last().remainingAfterPaisa)

        val badEmi = FinancialCalculators.calculateInstallmentPlan(
            totalAmountPaisa = 10_000L,
            downPaymentPaisa = 10_000L,
            months = 3
        )
        assertNotNull(badEmi.error)

        val goalReached = FinancialCalculators.calculateSavingsTarget(
            goalPaisa = 50_000L,
            alreadySavedPaisa = 60_000L,
            months = 4
        )
        assertNull(goalReached.error)
        assertEquals(0L, goalReached.remainingPaisa)
        assertEquals(0L, goalReached.monthlyContributionPaisa)

        val goalPending = FinancialCalculators.calculateSavingsTarget(
            goalPaisa = 120_000L,
            alreadySavedPaisa = 0L,
            months = 4
        )
        assertNull(goalPending.error)
        assertEquals(30_000L, goalPending.monthlyContributionPaisa)
        assertTrue(goalPending.dailyContributionPaisa > 0L)

        val split = FinancialCalculators.calculateDiscountSplit(
            basePaisa = 100_00L,
            discountPercent = 10f,
            taxPercent = 10f,
            peopleCount = 3
        )
        assertNull(split.error)
        // 100 - 10% = 90; + 10% tax = 99 PKR = 9900 paisa; / 3 = 3300 paisa
        assertEquals(1_000L, split.discountPaisa)
        assertEquals(900L, split.taxPaisa)
        assertEquals(9_900L, split.finalTotalPaisa)
        assertEquals(3_300L, split.perPersonPaisa)
    }
    @Test
    fun spendingInsights_computesWalletSharesBusiestDayAndLargestExpense() {
        val today = LocalDate.of(2026, 5, 15) // Friday
        val txs = listOf(
            TransactionItem(
                transaction = TransactionEntity(
                    id = 10L,
                    type = TransactionType.EXPENSE,
                    amountPaisa = 25_000_00L,
                    note = "Laptop Repair #work",
                    dateEpochMs = LocalDate.of(2026, 5, 8).atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000L // Friday
                ),
                categoryName = "Tech",
                categoryIconKey = "devices",
                categoryColorHex = "#33499E",
                fromAccountName = "Meezan Bank",
                toAccountName = null
            ),
            TransactionItem(
                transaction = TransactionEntity(
                    id = 11L,
                    type = TransactionType.EXPENSE,
                    amountPaisa = 15_000_00L,
                    note = "Weekend Grocery",
                    dateEpochMs = LocalDate.of(2026, 5, 15).atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000L // Friday
                ),
                categoryName = "Groceries",
                categoryIconKey = "cart",
                categoryColorHex = "#165B40",
                fromAccountName = "Meezan Bank",
                toAccountName = null
            ),
            TransactionItem(
                transaction = TransactionEntity(
                    id = 12L,
                    type = TransactionType.EXPENSE,
                    amountPaisa = 10_000_00L,
                    note = "Fuel",
                    dateEpochMs = LocalDate.of(2026, 5, 11).atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000L // Monday
                ),
                categoryName = "Transport",
                categoryIconKey = "car",
                categoryColorHex = "#B8740E",
                fromAccountName = "Cash Wallet",
                toAccountName = null
            )
        )

        val snapshot = SpendingInsightsCalculator.calculate(txs, SpendingPeriod.THIS_MONTH, zone, today)

        assertEquals(2, snapshot.accountShares.size)
        assertEquals("Meezan Bank", snapshot.accountShares.first().accountName)
        assertEquals(40_000_00L, snapshot.accountShares.first().spentPaisa)
        assertEquals(2, snapshot.accountShares.first().transactionCount)
        assertEquals(80f, snapshot.accountShares.first().sharePercent, 0.1f)
        assertEquals("Cash Wallet", snapshot.accountShares[1].accountName)

        assertNotNull(snapshot.busiestDayOfWeek)
        assertEquals(40_000_00L, snapshot.busiestDayOfWeek!!.spentPaisa)
        assertEquals(2, snapshot.busiestDayOfWeek!!.count)

        assertNotNull(snapshot.largestExpense)
        assertEquals("Laptop Repair", snapshot.largestExpense!!.title)
        assertEquals("Tech", snapshot.largestExpense!!.categoryName)
        assertEquals(25_000_00L, snapshot.largestExpense!!.amountPaisa)
    }
}
