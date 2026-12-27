package com.example.core.zakat

import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.data.model.CharityStatus
import com.example.data.model.ZakatCalculationEntity
import java.time.Instant
import java.time.ZoneId

data class ZakatYearComparisonPoint(
    val year: Int,
    val calculationId: Long,
    val standard: String,
    val eligibleWealthPaisa: Long,
    val nisabThresholdPaisa: Long,
    val zakatPayablePaisa: Long,
    val zakatPaidPaisa: Long,
    val nisabReached: Boolean
)

/**
 * Pure-Kotlin aggregator producing chronological year-over-year Zakat snapshots
 * comparing eligible wealth against Nisab threshold and payable vs. paid Zakat.
 */
object ZakatHistoryComparator {

    fun compareByYear(
        calculations: List<ZakatCalculationEntity>,
        charityRecords: List<CharityRecordEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<ZakatYearComparisonPoint> {
        if (calculations.isEmpty()) return emptyList()

        val paidByCalcId = charityRecords
            .asSequence()
            .filter { it.category == CharityCategory.ZAKAT && it.status == CharityStatus.PAID && it.zakatCalculationId != null }
            .groupBy { it.zakatCalculationId!! }
            .mapValues { (_, list) -> list.sumOf { it.amountPaisa }.coerceAtLeast(0L) }

        val paidUnlinkedByYear = charityRecords
            .asSequence()
            .filter {
                it.category == CharityCategory.ZAKAT &&
                    it.status == CharityStatus.PAID &&
                    it.zakatCalculationId == null &&
                    it.paidDateEpochDay != null
            }
            .groupBy { java.time.LocalDate.ofEpochDay(it.paidDateEpochDay!!).year }
            .mapValues { (_, list) -> list.sumOf { it.amountPaisa }.coerceAtLeast(0L) }

        return calculations
            .groupBy { calc ->
                Instant.ofEpochMilli(calc.createdAtEpochMs).atZone(zoneId).year
            }
            .mapNotNull { (year, calcsInYear) ->
                val latest = calcsInYear.maxByOrNull { it.createdAtEpochMs } ?: return@mapNotNull null
                val paid = (paidByCalcId[latest.id] ?: 0L) + (paidUnlinkedByYear[year] ?: 0L)
                ZakatYearComparisonPoint(
                    year = year,
                    calculationId = latest.id,
                    standard = latest.standard,
                    eligibleWealthPaisa = latest.eligibleWealthPaisa.coerceAtLeast(0L),
                    nisabThresholdPaisa = latest.nisabThresholdPaisa.coerceAtLeast(0L),
                    zakatPayablePaisa = if (latest.nisabReached) latest.zakatPayablePaisa.coerceAtLeast(0L) else 0L,
                    zakatPaidPaisa = paid.coerceAtLeast(0L),
                    nisabReached = latest.nisabReached
                )
            }
            .sortedBy { it.year }
    }
}
