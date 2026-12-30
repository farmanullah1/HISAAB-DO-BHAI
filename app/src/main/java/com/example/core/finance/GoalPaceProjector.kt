package com.example.core.finance

import com.example.data.model.GoalEntryEntity
import com.example.data.model.SavingsGoalEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.ceil

enum class GoalPaceStatus {
    COMPLETED,
    AHEAD,
    ON_TRACK,
    BEHIND,
    NO_HISTORY,
    OVERDUE
}

data class GoalPaceProjection(
    val savedPaisa: Long,
    val remainingPaisa: Long,
    val monthlyPacePaisa: Long,
    val requiredMonthlyPaisa: Long?,
    val extraNeededMonthlyPaisa: Long,
    val projectedFinishEpochDay: Long?,
    val projectedFinishLabel: String?,
    val status: GoalPaceStatus
)

/**
 * Pure-Kotlin pace and target-date projection engine for Savings Goals.
 * Handles zero-history goals, completed goals, and overdue target dates safely.
 */
object GoalPaceProjector {

    private const val DAYS_PER_MONTH = 30.4375
    private val MONTH_YEAR_FMT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)

    fun project(
        goal: SavingsGoalEntity,
        entries: List<GoalEntryEntity>,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): GoalPaceProjection {
        val saved = entries.sumOf { it.amountPaisa }.coerceAtLeast(0L)
        val remaining = (goal.targetPaisa - saved).coerceAtLeast(0L)
        if (remaining == 0L && goal.targetPaisa > 0L) {
            return GoalPaceProjection(
                savedPaisa = saved,
                remainingPaisa = 0L,
                monthlyPacePaisa = 0L,
                requiredMonthlyPaisa = 0L,
                extraNeededMonthlyPaisa = 0L,
                projectedFinishEpochDay = todayEpochDay,
                projectedFinishLabel = "Completed",
                status = GoalPaceStatus.COMPLETED
            )
        }

        // Monthly contribution pace: prefer last 90 days when deposits exist, else full history span.
        val positiveEntries = entries.filter { it.amountPaisa > 0L }
        val monthlyPacePaisa = if (positiveEntries.isEmpty()) {
            0L
        } else {
            val recentWindowStart = todayEpochDay - 90L
            val recentSum = positiveEntries.filter { it.epochDay >= recentWindowStart }.sumOf { it.amountPaisa }
            if (recentSum > 0L) {
                val oldestRecent = positiveEntries
                    .filter { it.epochDay >= recentWindowStart }
                    .minOf { it.epochDay }
                val activeDays = (todayEpochDay - oldestRecent).coerceAtLeast(30L).coerceAtMost(90L)
                ((recentSum.toDouble() / activeDays.toDouble()) * DAYS_PER_MONTH).toLong().coerceAtLeast(0L)
            } else {
                val oldest = positiveEntries.minOf { it.epochDay }
                val activeDays = (todayEpochDay - oldest).coerceAtLeast(30L)
                val totalPositive = positiveEntries.sumOf { it.amountPaisa }
                ((totalPositive.toDouble() / activeDays.toDouble()) * DAYS_PER_MONTH).toLong().coerceAtLeast(0L)
            }
        }

        val projectedFinishEpochDay = if (monthlyPacePaisa > 0L && remaining > 0L) {
            val monthsNeeded = remaining.toDouble() / monthlyPacePaisa.toDouble()
            val daysNeeded = ceil(monthsNeeded * DAYS_PER_MONTH).toLong().coerceIn(1L, 36500L)
            todayEpochDay + daysNeeded
        } else {
            null
        }
        val projectedFinishLabel = projectedFinishEpochDay?.let {
            LocalDate.ofEpochDay(it).format(MONTH_YEAR_FMT)
        }

        val targetDay = goal.targetEpochDay
        if (targetDay == null) {
            return GoalPaceProjection(
                savedPaisa = saved,
                remainingPaisa = remaining,
                monthlyPacePaisa = monthlyPacePaisa,
                requiredMonthlyPaisa = null,
                extraNeededMonthlyPaisa = 0L,
                projectedFinishEpochDay = projectedFinishEpochDay,
                projectedFinishLabel = projectedFinishLabel,
                status = if (monthlyPacePaisa > 0L) GoalPaceStatus.ON_TRACK else GoalPaceStatus.NO_HISTORY
            )
        }

        val daysLeft = targetDay - todayEpochDay
        if (daysLeft <= 0L) {
            return GoalPaceProjection(
                savedPaisa = saved,
                remainingPaisa = remaining,
                monthlyPacePaisa = monthlyPacePaisa,
                requiredMonthlyPaisa = remaining,
                extraNeededMonthlyPaisa = remaining,
                projectedFinishEpochDay = projectedFinishEpochDay,
                projectedFinishLabel = projectedFinishLabel,
                status = GoalPaceStatus.OVERDUE
            )
        }

        val monthsLeft = (daysLeft.toDouble() / DAYS_PER_MONTH).coerceAtLeast(0.5)
        val requiredMonthly = ceil(remaining.toDouble() / monthsLeft).toLong().coerceAtLeast(1L)
        val extraNeeded = (requiredMonthly - monthlyPacePaisa).coerceAtLeast(0L)

        val status = when {
            monthlyPacePaisa <= 0L -> GoalPaceStatus.NO_HISTORY
            monthlyPacePaisa >= (requiredMonthly * 1.10).toLong() -> GoalPaceStatus.AHEAD
            monthlyPacePaisa >= (requiredMonthly * 0.95).toLong() -> GoalPaceStatus.ON_TRACK
            else -> GoalPaceStatus.BEHIND
        }

        return GoalPaceProjection(
            savedPaisa = saved,
            remainingPaisa = remaining,
            monthlyPacePaisa = monthlyPacePaisa,
            requiredMonthlyPaisa = requiredMonthly,
            extraNeededMonthlyPaisa = extraNeeded,
            projectedFinishEpochDay = projectedFinishEpochDay,
            projectedFinishLabel = projectedFinishLabel,
            status = status
        )
    }

    fun monthsBetweenTodayAnd(epochDay: Long, todayEpochDay: Long = LocalDate.now().toEpochDay()): Long =
        ChronoUnit.MONTHS.between(LocalDate.ofEpochDay(todayEpochDay), LocalDate.ofEpochDay(epochDay)).coerceAtLeast(0L)
}
