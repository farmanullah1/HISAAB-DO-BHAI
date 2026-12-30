package com.example

import com.example.core.export.MonthlySnapshotData
import com.example.core.export.SnapshotCategoryTotal
import com.example.core.export.SnapshotComparator
import com.example.core.finance.AutoCategoryMatcher
import com.example.core.finance.GoalPaceProjector
import com.example.core.finance.GoalPaceStatus
import com.example.core.finance.MonthlyTrendComparator
import com.example.core.finance.SplitAllocationValidator
import com.example.core.finance.SplitDraftLine
import com.example.data.model.AutoCategoryRuleEntity
import com.example.data.model.GoalEntryEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V19FeaturesTest {

    @Test
    fun autoCategoryMatcher_respectsPriorityMatchModeAndType() {
        val rules = listOf(
            AutoCategoryRuleEntity(
                id = 1L,
                merchantPattern = "imtiaz",
                matchMode = AutoCategoryRuleEntity.MATCH_CONTAINS,
                categoryId = 10L,
                transactionType = AutoCategoryRuleEntity.TYPE_EXPENSE,
                priority = 50
            ),
            AutoCategoryRuleEntity(
                id = 2L,
                merchantPattern = "imtiaz pharmacy",
                matchMode = AutoCategoryRuleEntity.MATCH_STARTS_WITH,
                categoryId = 20L,
                transactionType = AutoCategoryRuleEntity.TYPE_EXPENSE,
                priority = 10
            ),
            AutoCategoryRuleEntity(
                id = 3L,
                merchantPattern = "salary",
                matchMode = AutoCategoryRuleEntity.MATCH_EXACT,
                categoryId = 30L,
                transactionType = AutoCategoryRuleEntity.TYPE_INCOME,
                priority = 5
            ),
            AutoCategoryRuleEntity(
                id = 4L,
                merchantPattern = "disabled",
                matchMode = AutoCategoryRuleEntity.MATCH_CONTAINS,
                categoryId = 40L,
                transactionType = AutoCategoryRuleEntity.TYPE_EXPENSE,
                priority = 1,
                isEnabled = false
            )
        )

        val pharmacy = AutoCategoryMatcher.match("Imtiaz Pharmacy Gulshan", TransactionType.EXPENSE, rules)
        assertEquals(20L, pharmacy?.categoryId)

        val grocery = AutoCategoryMatcher.match("POS Imtiaz Super Market", TransactionType.EXPENSE, rules)
        assertEquals(10L, grocery?.categoryId)

        assertNull(AutoCategoryMatcher.match("Salary bonus", TransactionType.INCOME, rules))
        assertEquals(30L, AutoCategoryMatcher.match("SALARY", TransactionType.INCOME, rules)?.categoryId)
        assertNull(AutoCategoryMatcher.match("disabled merchant", TransactionType.EXPENSE, rules))
    }

    @Test
    fun splitAllocationValidator_enforcesExactIntegerPaisaSum() {
        val valid = SplitAllocationValidator.validate(
            parentAmountPaisa = 100_000L,
            lines = listOf(
                SplitDraftLine(categoryId = 1L, amountPaisa = 60_000L),
                SplitDraftLine(categoryId = 2L, amountPaisa = 40_000L)
            )
        )
        assertTrue(valid.isValid)
        assertEquals(0L, valid.remainingPaisa)

        val short = SplitAllocationValidator.validate(
            parentAmountPaisa = 100_000L,
            lines = listOf(
                SplitDraftLine(categoryId = 1L, amountPaisa = 50_000L),
                SplitDraftLine(categoryId = 2L, amountPaisa = 25_000L)
            )
        )
        assertFalse(short.isValid)
        assertEquals(25_000L, short.remainingPaisa)

        val filled = SplitAllocationValidator.assignRemainder(
            parentAmountPaisa = 100_000L,
            lines = listOf(
                SplitDraftLine(categoryId = 1L, amountPaisa = 65_000L),
                SplitDraftLine(categoryId = 2L, amountPaisa = 0L)
            ),
            targetIndex = 1
        )
        assertEquals(35_000L, filled[1].amountPaisa)
        assertTrue(SplitAllocationValidator.validate(100_000L, filled).isValid)
    }

    @Test
    fun goalPaceProjector_detectsCompletedAheadBehindAndNoHistory() {
        val today = LocalDate.of(2026, 6, 15).toEpochDay()
        val goal = SavingsGoalEntity(
            id = 1L,
            name = "Emergency Fund",
            targetPaisa = 1_200_000L, // Rs 12,000
            targetEpochDay = today + 120L, // ~4 months left
            createdAtEpochMs = 1_700_000_000_000L
        )

        val noHistory = GoalPaceProjector.project(goal, emptyList(), todayEpochDay = today)
        assertEquals(GoalPaceStatus.NO_HISTORY, noHistory.status)

        val behindEntries = listOf(
            GoalEntryEntity(id = 1L, goalId = 1L, amountPaisa = 100_000L, epochDay = today - 60L, note = ""),
            GoalEntryEntity(id = 2L, goalId = 1L, amountPaisa = 100_000L, epochDay = today - 30L, note = "")
        )
        val behind = GoalPaceProjector.project(goal, behindEntries, todayEpochDay = today)
        assertEquals(GoalPaceStatus.BEHIND, behind.status)
        assertTrue(behind.extraNeededMonthlyPaisa > 0L)
        assertNotNull(behind.projectedFinishLabel)

        val completedEntries = listOf(
            GoalEntryEntity(id = 1L, goalId = 1L, amountPaisa = 1_200_000L, epochDay = today - 10L, note = "")
        )
        val completed = GoalPaceProjector.project(goal, completedEntries, todayEpochDay = today)
        assertEquals(GoalPaceStatus.COMPLETED, completed.status)
        assertEquals(0L, completed.remainingPaisa)
    }

    @Test
    fun monthlyTrendComparator_isSplitAwareAndComputesTopMovers() {
        val zone = ZoneId.of("UTC")
        val anchor = YearMonth.of(2026, 6)
        val prev = anchor.minusMonths(1)
        val anchorMs = anchor.atDay(10).atStartOfDay(zone).toInstant().toEpochMilli()
        val prevMs = prev.atDay(10).atStartOfDay(zone).toInstant().toEpochMilli()

        val txns = listOf(
            TransactionEntity(id = 1L, type = TransactionType.INCOME, amountPaisa = 1_000_000L, toAccountId = 1L, dateEpochMs = anchorMs),
            TransactionEntity(id = 2L, type = TransactionType.EXPENSE, amountPaisa = 500_000L, fromAccountId = 1L, categoryId = 1L, dateEpochMs = anchorMs),
            TransactionEntity(id = 3L, type = TransactionType.EXPENSE, amountPaisa = 200_000L, fromAccountId = 1L, categoryId = 1L, dateEpochMs = prevMs)
        )
        // Tx #2 is split into Groceries (300k) and Pharmacy (200k)
        val splits = mapOf(
            2L to listOf(
                TransactionSplitEntity(id = 1L, transactionId = 2L, categoryId = 1L, amountPaisa = 300_000L),
                TransactionSplitEntity(id = 2L, transactionId = 2L, categoryId = 2L, amountPaisa = 200_000L)
            )
        )

        val summary = MonthlyTrendComparator.compute(
            transactions = txns,
            categoryNamesById = mapOf(1L to "Groceries", 2L to "Pharmacy"),
            splitsByTxId = splits,
            anchorMonth = anchor,
            monthsCount = 6,
            zoneId = zone
        )

        assertEquals(6, summary.points.size)
        val lastPt = summary.points.last()
        assertEquals(1_000_000L, lastPt.incomePaisa)
        assertEquals(500_000L, lastPt.expensePaisa)
        assertEquals(50, lastPt.savingsRatePercent)

        val pharmacyMover = summary.topMovers.firstOrNull { it.categoryName == "Pharmacy" }
        assertEquals(200_000L, pharmacyMover?.deltaPaisa)
        val groceriesMover = summary.topMovers.firstOrNull { it.categoryName == "Groceries" }
        assertEquals(100_000L, groceriesMover?.deltaPaisa)
    }

    @Test
    fun snapshotComparator_computesIncomeExpenseAndCategoryDeltas() {
        val june = MonthlySnapshotData(
            period = "2026-06",
            createdAtEpochMs = 1L,
            transactionCount = 20,
            incomePaisa = 1_500_000L,
            expensePaisa = 800_000L,
            netPaisa = 700_000L,
            topCategories = listOf(SnapshotCategoryTotal("Groceries", 500_000L))
        )
        val may = MonthlySnapshotData(
            period = "2026-05",
            createdAtEpochMs = 1L,
            transactionCount = 15,
            incomePaisa = 1_200_000L,
            expensePaisa = 900_000L,
            netPaisa = 300_000L,
            topCategories = listOf(
                SnapshotCategoryTotal("Groceries", 400_000L),
                SnapshotCategoryTotal("Travel", 200_000L)
            )
        )
        val diff = SnapshotComparator.compare(june, may)
        assertEquals(300_000L, diff.incomeDeltaPaisa)
        assertEquals(-100_000L, diff.expenseDeltaPaisa)
        assertEquals(400_000L, diff.netDeltaPaisa)
        assertEquals(5, diff.transactionCountDelta)
        assertEquals("Travel", diff.categoryDeltas.first().categoryName)
        assertEquals(-200_000L, diff.categoryDeltas.first().deltaPaisa)
    }
}
