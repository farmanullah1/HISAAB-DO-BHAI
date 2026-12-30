package com.example.core.finance

import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToLong

enum class SpendingPeriod(val label: String) {
    CURRENT_CYCLE("Current Cycle"),
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    THREE_MONTHS("3 Months"),
    SIX_MONTHS("6 Months"),
    THIS_YEAR("This Year"),
    CUSTOM("Custom")
}

data class CategoryInsightShare(
    val categoryName: String,
    val colorHex: String?,
    val spentPaisa: Long,
    val sharePercent: Float
)

data class WeeklyFlowBucket(
    val label: String,
    val incomePaisa: Long,
    val expensePaisa: Long
)

data class TagSpendItem(
    val tag: String,
    val spentPaisa: Long,
    val count: Int
)

data class AccountInsightShare(
    val accountName: String,
    val spentPaisa: Long,
    val sharePercent: Float,
    val transactionCount: Int
)

data class WeekdaySpendStat(
    val dayName: String,
    val spentPaisa: Long,
    val count: Int
)

data class LargestExpenseItem(
    val title: String,
    val categoryName: String,
    val amountPaisa: Long
)

data class SpendingInsightsSnapshot(
    val period: SpendingPeriod,
    val incomePaisa: Long,
    val expensePaisa: Long,
    val netPaisa: Long,
    val savingsRatePercent: Float,
    val prevExpensePaisa: Long,
    val expenseDeltaPercent: Float?,
    val dailyBurnRatePaisa: Long,
    val projectedMonthEndExpensePaisa: Long,
    val daysElapsed: Int,
    val daysInPeriod: Int,
    val topCategory: CategoryInsightShare?,
    val categoryShares: List<CategoryInsightShare>,
    val weeklyBuckets: List<WeeklyFlowBucket>,
    val topTags: List<TagSpendItem>,
    val transactionCount: Int,
    val accountShares: List<AccountInsightShare> = emptyList(),
    val busiestDayOfWeek: WeekdaySpendStat? = null,
    val largestExpense: LargestExpenseItem? = null
)

object SpendingInsightsCalculator {

    fun calculate(
        transactions: List<TransactionItem>,
        period: SpendingPeriod,
        zoneId: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zoneId),
        accountId: Long? = null,
        customStartDate: LocalDate? = null,
        customEndDate: LocalDate? = null,
        cycleStartDayOfMonth: Int = 1,
        splitsByTxId: Map<Long, List<com.example.data.model.TransactionSplitEntity>> = emptyMap(),
        categoryNamesById: Map<Long, String> = emptyMap()
    ): SpendingInsightsSnapshot {
        val currentYm = YearMonth.from(today)
        val currentCycleWindow = BudgetCycleCalculator.currentCycle(
            today = today,
            startDayOfMonth = cycleStartDayOfMonth,
            zoneId = zoneId
        )
        val (startDate, endDateInclusive, prevStartDate, prevEndDateInclusive) = when (period) {
            SpendingPeriod.CURRENT_CYCLE -> {
                val prevWindow = BudgetCycleCalculator.currentCycle(
                    today = currentCycleWindow.startDate.minusDays(1),
                    startDayOfMonth = cycleStartDayOfMonth,
                    zoneId = zoneId
                )
                val elapsed = java.time.temporal.ChronoUnit.DAYS.between(currentCycleWindow.startDate, today).coerceAtLeast(0L)
                val prevEnd = prevWindow.startDate.plusDays(elapsed).let {
                    if (it.isAfter(prevWindow.endDate)) prevWindow.endDate else it
                }
                DateBounds(
                    start = currentCycleWindow.startDate,
                    end = today,
                    prevStart = prevWindow.startDate,
                    prevEnd = prevEnd
                )
            }
            SpendingPeriod.THIS_MONTH -> {
                val prevYm = currentYm.minusMonths(1)
                DateBounds(
                    start = currentYm.atDay(1),
                    end = today,
                    prevStart = prevYm.atDay(1),
                    prevEnd = prevYm.atDay(minOf(today.dayOfMonth, prevYm.lengthOfMonth()))
                )
            }
            SpendingPeriod.LAST_MONTH -> {
                val lastYm = currentYm.minusMonths(1)
                val prevYm = currentYm.minusMonths(2)
                DateBounds(
                    start = lastYm.atDay(1),
                    end = lastYm.atEndOfMonth(),
                    prevStart = prevYm.atDay(1),
                    prevEnd = prevYm.atEndOfMonth()
                )
            }
            SpendingPeriod.THREE_MONTHS -> {
                val startYm = currentYm.minusMonths(2)
                val prevEndYm = currentYm.minusMonths(3)
                val prevStartYm = currentYm.minusMonths(5)
                DateBounds(
                    start = startYm.atDay(1),
                    end = today,
                    prevStart = prevStartYm.atDay(1),
                    prevEnd = prevEndYm.atEndOfMonth()
                )
            }
            SpendingPeriod.SIX_MONTHS -> {
                val startYm = currentYm.minusMonths(5)
                val prevEndYm = currentYm.minusMonths(6)
                val prevStartYm = currentYm.minusMonths(11)
                DateBounds(
                    start = startYm.atDay(1),
                    end = today,
                    prevStart = prevStartYm.atDay(1),
                    prevEnd = prevEndYm.atEndOfMonth()
                )
            }
            SpendingPeriod.THIS_YEAR -> {
                val startOfYear = LocalDate.of(today.year, 1, 1)
                val prevStartOfYear = startOfYear.minusYears(1)
                val prevSameDay = today.minusYears(1)
                DateBounds(
                    start = startOfYear,
                    end = today,
                    prevStart = prevStartOfYear,
                    prevEnd = prevSameDay
                )
            }
            SpendingPeriod.CUSTOM -> {
                val safeEnd = customEndDate ?: today
                val safeStart = (customStartDate ?: safeEnd.minusDays(29)).let {
                    if (it.isAfter(safeEnd)) safeEnd else it
                }
                val spanDays = java.time.temporal.ChronoUnit.DAYS.between(safeStart, safeEnd).coerceAtLeast(0L) + 1L
                val prevEnd = safeStart.minusDays(1)
                val prevStart = prevEnd.minusDays(spanDays - 1L)
                DateBounds(
                    start = safeStart,
                    end = safeEnd,
                    prevStart = prevStart,
                    prevEnd = prevEnd
                )
            }
        }

        val activeTx = transactions.filter { item ->
            val tx = item.transaction
            if (tx.voidedAtEpochMs != null) return@filter false
            if (accountId == null) return@filter true
            when (tx.type) {
                TransactionType.INCOME -> tx.toAccountId == accountId
                TransactionType.EXPENSE -> tx.fromAccountId == accountId
                else -> false
            }
        }

        fun toDate(epochMs: Long): LocalDate =
            Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate()

        val currentPeriodItems = mutableListOf<Pair<TransactionItem, LocalDate>>()
        var prevExpensePaisa = 0L

        for (item in activeTx) {
            val d = toDate(item.transaction.dateEpochMs)
            if (!d.isBefore(startDate) && !d.isAfter(endDateInclusive)) {
                currentPeriodItems += item to d
            } else if (
                item.transaction.type == TransactionType.EXPENSE &&
                !d.isBefore(prevStartDate) &&
                !d.isAfter(prevEndDateInclusive)
            ) {
                prevExpensePaisa += item.transaction.amountPaisa
            }
        }

        var incomePaisa = 0L
        var expensePaisa = 0L
        val categoryTotals = linkedMapOf<String, Pair<String?, Long>>()
        val tagTotals = linkedMapOf<String, Pair<Long, Int>>()
        val accountTotals = linkedMapOf<String, Pair<Long, Int>>()
        val weekdayTotals = linkedMapOf<String, Pair<Long, Int>>()
        var maxExpenseItem: LargestExpenseItem? = null

        for ((item, date) in currentPeriodItems) {
            val tx = item.transaction
            when (tx.type) {
                TransactionType.INCOME -> incomePaisa += tx.amountPaisa
                TransactionType.EXPENSE -> {
                    expensePaisa += tx.amountPaisa
                    val catName = item.categoryName?.takeIf { it.isNotBlank() } ?: "Uncategorized"
                    val childSplits = splitsByTxId[tx.id].orEmpty()
                    if (childSplits.isNotEmpty()) {
                        childSplits.forEach { split ->
                            val splitCatName = categoryNamesById[split.categoryId]?.takeIf { it.isNotBlank() } ?: catName
                            val prevSplit = categoryTotals[splitCatName]
                            categoryTotals[splitCatName] = prevSplit?.first to ((prevSplit?.second ?: 0L) + split.amountPaisa)
                        }
                    } else {
                        val prev = categoryTotals[catName]
                        categoryTotals[catName] = (item.categoryColorHex ?: prev?.first) to ((prev?.second ?: 0L) + tx.amountPaisa)
                    }

                    val accName = item.fromAccountName?.takeIf { it.isNotBlank() } ?: "Cash / Wallet"
                    val currAcc = accountTotals[accName]
                    accountTotals[accName] = ((currAcc?.first ?: 0L) + tx.amountPaisa) to ((currAcc?.second ?: 0) + 1)

                    val dayLabel = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
                    val currDay = weekdayTotals[dayLabel]
                    weekdayTotals[dayLabel] = ((currDay?.first ?: 0L) + tx.amountPaisa) to ((currDay?.second ?: 0) + 1)

                    val parsedNote = TransactionTagCodec.parse(tx.note)
                    val title = parsedNote.cleanNote.ifBlank { catName }
                    if (maxExpenseItem == null || tx.amountPaisa > maxExpenseItem.amountPaisa) {
                        maxExpenseItem = LargestExpenseItem(
                            title = title,
                            categoryName = catName,
                            amountPaisa = tx.amountPaisa
                        )
                    }

                    for (tag in parsedNote.tags) {
                        val currTag = tagTotals[tag]
                        tagTotals[tag] = ((currTag?.first ?: 0L) + tx.amountPaisa) to ((currTag?.second ?: 0) + 1)
                    }
                }
                else -> Unit
            }
        }

        val netPaisa = incomePaisa - expensePaisa
        val savingsRate = if (incomePaisa > 0L) {
            ((netPaisa.toFloat() / incomePaisa.toFloat()) * 100f).coerceIn(-999f, 100f)
        } else {
            0f
        }

        val expenseDeltaPercent = if (prevExpensePaisa > 0L) {
            ((expensePaisa - prevExpensePaisa).toFloat() / prevExpensePaisa.toFloat()) * 100f
        } else {
            null
        }

        val daysElapsed = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDateInclusive).toInt().coerceAtLeast(0) + 1
        val daysInPeriod = when (period) {
            SpendingPeriod.CURRENT_CYCLE ->
                (java.time.temporal.ChronoUnit.DAYS.between(currentCycleWindow.startDate, currentCycleWindow.endDate).toInt() + 1).coerceAtLeast(1)
            SpendingPeriod.THIS_MONTH -> currentYm.lengthOfMonth()
            SpendingPeriod.LAST_MONTH -> currentYm.minusMonths(1).lengthOfMonth()
            SpendingPeriod.THREE_MONTHS,
            SpendingPeriod.SIX_MONTHS,
            SpendingPeriod.THIS_YEAR,
            SpendingPeriod.CUSTOM -> daysElapsed
        }
        val dailyBurnRatePaisa = (expensePaisa.toDouble() / daysElapsed.coerceAtLeast(1)).roundToLong()
        val projectedMonthEnd = if (period == SpendingPeriod.THIS_MONTH || period == SpendingPeriod.CURRENT_CYCLE) {
            dailyBurnRatePaisa * daysInPeriod
        } else {
            expensePaisa
        }

        val categoryShares = categoryTotals.entries
            .sortedByDescending { it.value.second }
            .map { (name, pair) ->
                val share = if (expensePaisa > 0L) (pair.second.toFloat() / expensePaisa.toFloat()) * 100f else 0f
                CategoryInsightShare(
                    categoryName = name,
                    colorHex = pair.first,
                    spentPaisa = pair.second,
                    sharePercent = share
                )
            }

        val weeklyBuckets = buildBuckets(period, startDate, endDateInclusive, currentPeriodItems)

        val topTags = tagTotals.entries
            .sortedByDescending { it.value.first }
            .take(6)
            .map { (tag, pair) -> TagSpendItem(tag = tag, spentPaisa = pair.first, count = pair.second) }

        val accountShares = accountTotals.entries
            .sortedByDescending { it.value.first }
            .map { (name, pair) ->
                val share = if (expensePaisa > 0L) (pair.first.toFloat() / expensePaisa.toFloat()) * 100f else 0f
                AccountInsightShare(
                    accountName = name,
                    spentPaisa = pair.first,
                    sharePercent = share,
                    transactionCount = pair.second
                )
            }

        val busiestDay = weekdayTotals.entries
            .maxByOrNull { it.value.first }
            ?.let { (day, pair) ->
                WeekdaySpendStat(dayName = day, spentPaisa = pair.first, count = pair.second)
            }

        return SpendingInsightsSnapshot(
            period = period,
            incomePaisa = incomePaisa,
            expensePaisa = expensePaisa,
            netPaisa = netPaisa,
            savingsRatePercent = savingsRate,
            prevExpensePaisa = prevExpensePaisa,
            expenseDeltaPercent = expenseDeltaPercent,
            dailyBurnRatePaisa = dailyBurnRatePaisa,
            projectedMonthEndExpensePaisa = projectedMonthEnd,
            daysElapsed = daysElapsed,
            daysInPeriod = daysInPeriod,
            topCategory = categoryShares.firstOrNull(),
            categoryShares = categoryShares,
            weeklyBuckets = weeklyBuckets,
            topTags = topTags,
            transactionCount = currentPeriodItems.size,
            accountShares = accountShares,
            busiestDayOfWeek = busiestDay,
            largestExpense = maxExpenseItem
        )
    }

    private fun buildBuckets(
        period: SpendingPeriod,
        startDate: LocalDate,
        endDate: LocalDate,
        items: List<Pair<TransactionItem, LocalDate>>
    ): List<WeeklyFlowBucket> {
        if (period == SpendingPeriod.THREE_MONTHS || period == SpendingPeriod.SIX_MONTHS) {
            val count = if (period == SpendingPeriod.THREE_MONTHS) 3 else 6
            val monthOrder = (0 until count).map { offset -> YearMonth.from(startDate).plusMonths(offset.toLong()) }
            val incomeMap = LongArray(count)
            val expenseMap = LongArray(count)
            for ((item, date) in items) {
                val ym = YearMonth.from(date)
                val idx = monthOrder.indexOf(ym)
                if (idx >= 0) {
                    when (item.transaction.type) {
                        TransactionType.INCOME -> incomeMap[idx] += item.transaction.amountPaisa
                        TransactionType.EXPENSE -> expenseMap[idx] += item.transaction.amountPaisa
                        else -> Unit
                    }
                }
            }
            return monthOrder.mapIndexed { idx, ym ->
                WeeklyFlowBucket(
                    label = ym.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                    incomePaisa = incomeMap[idx],
                    expensePaisa = expenseMap[idx]
                )
            }
        }

        if (period == SpendingPeriod.THIS_YEAR) {
            val endMonth = endDate.monthValue
            if (endMonth <= 6) {
                val monthOrder = (1..endMonth).map { m -> YearMonth.of(endDate.year, m) }
                val incomeMap = LongArray(monthOrder.size)
                val expenseMap = LongArray(monthOrder.size)
                for ((item, date) in items) {
                    val idx = date.monthValue - 1
                    if (idx in incomeMap.indices) {
                        when (item.transaction.type) {
                            TransactionType.INCOME -> incomeMap[idx] += item.transaction.amountPaisa
                            TransactionType.EXPENSE -> expenseMap[idx] += item.transaction.amountPaisa
                            else -> Unit
                        }
                    }
                }
                return monthOrder.mapIndexed { idx, ym ->
                    WeeklyFlowBucket(
                        label = ym.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                        incomePaisa = incomeMap[idx],
                        expensePaisa = expenseMap[idx]
                    )
                }
            } else {
                val biMonthLabels = listOf("J-F", "M-A", "M-J", "J-A", "S-O", "N-D")
                val bucketCount = ((endMonth - 1) / 2) + 1
                val incomeMap = LongArray(bucketCount)
                val expenseMap = LongArray(bucketCount)
                for ((item, date) in items) {
                    val idx = ((date.monthValue - 1) / 2).coerceIn(0, bucketCount - 1)
                    when (item.transaction.type) {
                        TransactionType.INCOME -> incomeMap[idx] += item.transaction.amountPaisa
                        TransactionType.EXPENSE -> expenseMap[idx] += item.transaction.amountPaisa
                        else -> Unit
                    }
                }
                return (0 until bucketCount).map { idx ->
                    WeeklyFlowBucket(
                        label = biMonthLabels[idx],
                        incomePaisa = incomeMap[idx],
                        expensePaisa = expenseMap[idx]
                    )
                }
            }
        }

        val incomeBuckets = LongArray(4)
        val expenseBuckets = LongArray(4)
        for ((item, date) in items) {
            val bucketIdx = when (date.dayOfMonth) {
                in 1..7 -> 0
                in 8..14 -> 1
                in 15..21 -> 2
                else -> 3
            }
            when (item.transaction.type) {
                TransactionType.INCOME -> incomeBuckets[bucketIdx] += item.transaction.amountPaisa
                TransactionType.EXPENSE -> expenseBuckets[bucketIdx] += item.transaction.amountPaisa
                else -> Unit
            }
        }
        val labels = listOf("W1", "W2", "W3", "W4")
        return labels.mapIndexed { idx, label ->
            WeeklyFlowBucket(
                label = label,
                incomePaisa = incomeBuckets[idx],
                expensePaisa = expenseBuckets[idx]
            )
        }
    }

    private data class DateBounds(
        val start: LocalDate,
        val end: LocalDate,
        val prevStart: LocalDate,
        val prevEnd: LocalDate
    )
}
