package com.example.core.finance

import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class KarzAgingBucket(val label: String) {
    ALL("All"),
    CURRENT("Current"),
    DAYS_1_30("1–30d"),
    DAYS_31_60("31–60d"),
    DAYS_60_PLUS("60+d")
}

data class KarzAgingSummary(
    val currentCount: Int,
    val currentPaisa: Long,
    val days1To30Count: Int,
    val days1To30Paisa: Long,
    val days31To60Count: Int,
    val days31To60Paisa: Long,
    val days60PlusCount: Int,
    val days60PlusPaisa: Long
) {
    fun countFor(bucket: KarzAgingBucket): Int = when (bucket) {
        KarzAgingBucket.ALL -> currentCount + days1To30Count + days31To60Count + days60PlusCount
        KarzAgingBucket.CURRENT -> currentCount
        KarzAgingBucket.DAYS_1_30 -> days1To30Count
        KarzAgingBucket.DAYS_31_60 -> days31To60Count
        KarzAgingBucket.DAYS_60_PLUS -> days60PlusCount
    }

    fun paisaFor(bucket: KarzAgingBucket): Long = when (bucket) {
        KarzAgingBucket.ALL -> currentPaisa + days1To30Paisa + days31To60Paisa + days60PlusPaisa
        KarzAgingBucket.CURRENT -> currentPaisa
        KarzAgingBucket.DAYS_1_30 -> days1To30Paisa
        KarzAgingBucket.DAYS_31_60 -> days31To60Paisa
        KarzAgingBucket.DAYS_60_PLUS -> days60PlusPaisa
    }
}

/**
 * Classifies active/partially paid Karz entries into overdue aging buckets.
 */
object KarzAgingCalculator {

    fun bucketFor(
        item: DebtWithDetails,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): KarzAgingBucket {
        val dueMs = item.debt.dueDateEpochMs ?: return KarzAgingBucket.CURRENT
        val dueDate = Instant.ofEpochMilli(dueMs).atZone(zoneId).toLocalDate()
        val daysOverdue = today.toEpochDay() - dueDate.toEpochDay()
        return when {
            daysOverdue <= 0L -> KarzAgingBucket.CURRENT
            daysOverdue <= 30L -> KarzAgingBucket.DAYS_1_30
            daysOverdue <= 60L -> KarzAgingBucket.DAYS_31_60
            else -> KarzAgingBucket.DAYS_60_PLUS
        }
    }

    fun daysOverdue(
        item: DebtWithDetails,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val dueMs = item.debt.dueDateEpochMs ?: return 0
        val dueDate = Instant.ofEpochMilli(dueMs).atZone(zoneId).toLocalDate()
        return (today.toEpochDay() - dueDate.toEpochDay()).coerceAtLeast(0L).toInt()
    }

    fun summarize(
        debts: List<DebtWithDetails>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): KarzAgingSummary {
        var curC = 0
        var curP = 0L
        var d30C = 0
        var d30P = 0L
        var d60C = 0
        var d60P = 0L
        var dPlusC = 0
        var dPlusP = 0L

        for (item in debts) {
            if (item.debt.status != DebtStatus.ACTIVE && item.debt.status != DebtStatus.PARTIALLY_PAID) {
                continue
            }
            val amt = item.outstandingPaisa.coerceAtLeast(0L)
            when (bucketFor(item, today, zoneId)) {
                KarzAgingBucket.CURRENT -> { curC++; curP += amt }
                KarzAgingBucket.DAYS_1_30 -> { d30C++; d30P += amt }
                KarzAgingBucket.DAYS_31_60 -> { d60C++; d60P += amt }
                KarzAgingBucket.DAYS_60_PLUS -> { dPlusC++; dPlusP += amt }
                KarzAgingBucket.ALL -> Unit
            }
        }
        return KarzAgingSummary(
            currentCount = curC, currentPaisa = curP,
            days1To30Count = d30C, days1To30Paisa = d30P,
            days31To60Count = d60C, days31To60Paisa = d60P,
            days60PlusCount = dPlusC, days60PlusPaisa = dPlusP
        )
    }
}
