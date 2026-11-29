package com.example.core.zakat

import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.data.model.CharityStatus
import com.example.data.model.ZakatCalculationEntity
import java.time.Instant
import java.time.ZoneId

data class ZakatProgressSnapshot(
    val latestCalculation: ZakatCalculationEntity?,
    val obligationPaisa: Long,
    val paidPaisa: Long,
    val remainingPaisa: Long,
    val progressFraction: Float,
    val isFulfilled: Boolean
)

object ZakatProgressCalculator {

    fun calculate(
        calculations: List<ZakatCalculationEntity>,
        charityRecords: List<CharityRecordEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ZakatProgressSnapshot {
        val latest = calculations.maxByOrNull { it.createdAtEpochMs }
        if (latest == null || !latest.nisabReached || latest.zakatPayablePaisa <= 0L) {
            return ZakatProgressSnapshot(
                latestCalculation = latest,
                obligationPaisa = 0L,
                paidPaisa = 0L,
                remainingPaisa = 0L,
                progressFraction = if (latest != null) 1f else 0f,
                isFulfilled = latest != null
            )
        }

        val calcEpochDay = Instant.ofEpochMilli(latest.createdAtEpochMs)
            .atZone(zoneId)
            .toLocalDate()
            .toEpochDay()

        val paidPaisa = charityRecords
            .asSequence()
            .filter { record ->
                record.category == CharityCategory.ZAKAT &&
                    record.status == CharityStatus.PAID &&
                    (
                        record.zakatCalculationId == latest.id ||
                            (record.zakatCalculationId == null && (record.paidDateEpochDay ?: Long.MIN_VALUE) >= calcEpochDay)
                        )
            }
            .sumOf { it.amountPaisa }
            .coerceAtLeast(0L)

        val obligation = latest.zakatPayablePaisa
        val remaining = (obligation - paidPaisa).coerceAtLeast(0L)
        val fraction = (paidPaisa.toFloat() / obligation.toFloat()).coerceIn(0f, 1f)

        return ZakatProgressSnapshot(
            latestCalculation = latest,
            obligationPaisa = obligation,
            paidPaisa = paidPaisa,
            remainingPaisa = remaining,
            progressFraction = fraction,
            isFulfilled = remaining == 0L
        )
    }
}
