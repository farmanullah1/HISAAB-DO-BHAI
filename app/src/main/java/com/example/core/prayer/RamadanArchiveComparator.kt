package com.example.core.prayer

import com.example.data.model.RamadanDailyLogEntity
import com.example.data.model.RamadanPlanEntity

data class RamadanYearComparisonRow(
    val hijriYear: Int,
    val fastedDays: Int,
    val taraweehNights: Int,
    val charityDays: Int,
    val completedJuz: Int,
    val charityGoalPaisa: Long,
    val totalFitranaPaisa: Long
)

/**
 * Pure-Kotlin aggregator comparing saved Ramadan progress side-by-side across Hijri years.
 */
object RamadanArchiveComparator {

    fun summarize(
        plans: List<RamadanPlanEntity>,
        dailyLogs: List<RamadanDailyLogEntity>,
        currentHijriYear: Int
    ): List<RamadanYearComparisonRow> {
        val years = buildSet {
            plans.forEach { add(it.hijriYear) }
            dailyLogs.forEach { add(it.hijriYear) }
        }.sortedDescending()

        if (years.isEmpty()) return emptyList()

        val plansByYear = plans.associateBy { it.hijriYear }
        val logsByYear = dailyLogs.groupBy { it.hijriYear }

        return years.map { year ->
            val plan = plansByYear[year]
            val logs = logsByYear[year].orEmpty()
            val mask = plan?.khatamJuzMask ?: 0
            RamadanYearComparisonRow(
                hijriYear = year,
                fastedDays = logs.count { it.fasted },
                taraweehNights = logs.count { it.taraweeh },
                charityDays = logs.count { it.charityDone },
                completedJuz = Integer.bitCount(mask and 0x3FFFFFFF),
                charityGoalPaisa = plan?.charityGoalPaisa ?: 0L,
                totalFitranaPaisa = if (plan != null) {
                    FitranaCalculator.totalFitranaPaisa(plan.fitranaHeadcount, plan.fitranaRatePaisa)
                } else {
                    0L
                }
            )
        }.sortedWith(compareByDescending<RamadanYearComparisonRow> { it.hijriYear == currentHijriYear }.thenByDescending { it.hijriYear })
    }
}
