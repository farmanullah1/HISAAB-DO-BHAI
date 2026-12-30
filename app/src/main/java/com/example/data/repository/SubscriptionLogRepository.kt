package com.example.data.repository

import com.example.data.database.HisaabDao
import com.example.data.model.SubscriptionPriceLogEntity
import kotlinx.coroutines.flow.Flow

/**
 * Focused repository tracking price-hike / amount changes on recurring rules.
 */
class SubscriptionLogRepository(private val dao: HisaabDao) {
    val allLogsFlow: Flow<List<SubscriptionPriceLogEntity>> = dao.getAllSubscriptionPriceLogsFlow()

    fun logsForRuleFlow(ruleId: Long): Flow<List<SubscriptionPriceLogEntity>> =
        dao.getPriceLogsForRuleFlow(ruleId)

    suspend fun logChangeIfDifferent(
        ruleId: Long,
        previousAmountPaisa: Long,
        newAmountPaisa: Long,
        source: String = SubscriptionPriceLogEntity.SOURCE_MANUAL,
        note: String = ""
    ) {
        if (ruleId <= 0L || previousAmountPaisa == newAmountPaisa) return
        dao.insertSubscriptionPriceLog(
            SubscriptionPriceLogEntity(
                recurringRuleId = ruleId,
                previousAmountPaisa = previousAmountPaisa.coerceAtLeast(0L),
                newAmountPaisa = newAmountPaisa.coerceAtLeast(0L),
                effectiveEpochMs = System.currentTimeMillis(),
                source = source,
                note = note.trim().take(160)
            )
        )
    }
}
