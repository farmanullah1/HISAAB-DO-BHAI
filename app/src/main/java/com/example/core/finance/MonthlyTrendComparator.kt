package com.example.core.finance

import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionSplitEntity
import com.example.data.model.TransactionType
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class MonthlyTrendPoint(
    val yearMonth: YearMonth,
    val label: String,
    val incomePaisa: Long,
    val expensePaisa: Long,
    val netPaisa: Long,
    val savingsRatePercent: Int
)

data class CategoryMoverItem(
    val categoryId: Long?,
    val categoryName: String,
    val currentPaisa: Long,
    val previousPaisa: Long,
    val deltaPaisa: Long,
    val deltaPercent: Int?
)

data class MonthlyComparisonSummary(
    val points: List<MonthlyTrendPoint>,
    val topMovers: List<CategoryMoverItem>,
    val averageSavingsRatePercent: Int
)

/**
 * Pure-Kotlin multi-month Income/Expense/Savings-Rate trend and MoM category movers engine.
 * Split-aware: when a parent transaction has child [TransactionSplitEntity] lines, category
 * spending totals read the split allocations instead of double-counting the parent category.
 */
object MonthlyTrendComparator {

    private val MONTH_LABEL_FMT = DateTimeFormatter.ofPattern("MMM", Locale.US)

    fun compute(
        transactions: List<TransactionEntity>,
        categoryNamesById: Map<Long, String>,
        splitsByTxId: Map<Long, List<TransactionSplitEntity>> = emptyMap(),
        anchorMonth: YearMonth = YearMonth.now(),
        monthsCount: Int = 6,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): MonthlyComparisonSummary {
        val safeMonths = monthsCount.coerceIn(2, 12)
        val months = ((safeMonths - 1) downTo 0).map { anchorMonth.minusMonths(it.toLong()) }
        val activeTxns = transactions.filter { it.voidedAtEpochMs == null }

        val incomeByMonth = mutableMapOf<YearMonth, Long>()
        val expenseByMonth = mutableMapOf<YearMonth, Long>()
        val currentMonthCatTotals = mutableMapOf<Long?, Long>()
        val previousMonthCatTotals = mutableMapOf<Long?, Long>()
        val previousMonth = anchorMonth.minusMonths(1)

        activeTxns.forEach { tx ->
            val ym = YearMonth.from(Instant.ofEpochMilli(tx.dateEpochMs).atZone(zoneId).toLocalDate())
            when (tx.type) {
                TransactionType.INCOME -> {
                    if (ym in months) {
                        incomeByMonth[ym] = (incomeByMonth[ym] ?: 0L) + tx.amountPaisa
                    }
                }
                TransactionType.EXPENSE -> {
                    if (ym in months) {
                        expenseByMonth[ym] = (expenseByMonth[ym] ?: 0L) + tx.amountPaisa
                    }
                    if (ym == anchorMonth || ym == previousMonth) {
                        val targetMap = if (ym == anchorMonth) currentMonthCatTotals else previousMonthCatTotals
                        val childSplits = splitsByTxId[tx.id].orEmpty()
                        if (childSplits.isNotEmpty()) {
                            childSplits.forEach { sp ->
                                targetMap[sp.categoryId] = (targetMap[sp.categoryId] ?: 0L) + sp.amountPaisa
                            }
                        } else {
                            targetMap[tx.categoryId] = (targetMap[tx.categoryId] ?: 0L) + tx.amountPaisa
                        }
                    }
                }
                else -> Unit
            }
        }

        val points = months.map { ym ->
            val inc = incomeByMonth[ym] ?: 0L
            val exp = expenseByMonth[ym] ?: 0L
            val net = inc - exp
            val rate = if (inc > 0L) {
                (((inc - exp).toDouble() / inc.toDouble()) * 100.0).toInt().coerceIn(-100, 100)
            } else {
                0
            }
            MonthlyTrendPoint(
                yearMonth = ym,
                label = ym.format(MONTH_LABEL_FMT),
                incomePaisa = inc,
                expensePaisa = exp,
                netPaisa = net,
                savingsRatePercent = rate
            )
        }

        val allCatIds = currentMonthCatTotals.keys + previousMonthCatTotals.keys
        val movers = allCatIds.map { catId ->
            val curr = currentMonthCatTotals[catId] ?: 0L
            val prev = previousMonthCatTotals[catId] ?: 0L
            val delta = curr - prev
            val pct = if (prev > 0L) {
                (((curr - prev).toDouble() / prev.toDouble()) * 100.0).toInt().coerceIn(-999, 999)
            } else {
                null
            }
            val label = catId?.let { categoryNamesById[it] } ?: "Uncategorized"
            CategoryMoverItem(
                categoryId = catId,
                categoryName = label,
                currentPaisa = curr,
                previousPaisa = prev,
                deltaPaisa = delta,
                deltaPercent = pct
            )
        }
            .filter { it.deltaPaisa != 0L }
            .sortedByDescending { abs(it.deltaPaisa) }
            .take(5)

        val pointsWithIncome = points.filter { it.incomePaisa > 0L }
        val avgRate = if (pointsWithIncome.isNotEmpty()) {
            pointsWithIncome.map { it.savingsRatePercent }.average().toInt()
        } else {
            0
        }

        return MonthlyComparisonSummary(
            points = points,
            topMovers = movers,
            averageSavingsRatePercent = avgRate
        )
    }
}
