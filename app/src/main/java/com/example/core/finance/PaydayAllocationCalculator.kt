package com.example.core.finance

import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger

enum class PaydayAllocationMode {
    PERCENT_BPS, // 10000 = 100.00%
    FIXED_PAISA
}

data class PaydayAllocationItem(
    val label: String,
    val mode: PaydayAllocationMode,
    val value: Long,
    val targetGoalId: Long? = null,
    val createReserve: Boolean = true
)

data class ComputedPaydaySplit(
    val label: String,
    val amountPaisa: Long,
    val targetGoalId: Long?,
    val createReserve: Boolean
)

data class PaydaySplitPreview(
    val incomePaisa: Long,
    val splits: List<ComputedPaydaySplit>,
    val totalAllocatedPaisa: Long,
    val leftoverPaisa: Long,
    val exceedsIncome: Boolean
)

object PaydayAllocationCalculator {

    private val BPS_SCALE = BigInteger.valueOf(10_000L)

    fun compute(incomePaisa: Long, items: List<PaydayAllocationItem>): PaydaySplitPreview {
        val safeIncome = incomePaisa.coerceAtLeast(0L)
        val splits = items.map { item ->
            val amt = when (item.mode) {
                PaydayAllocationMode.FIXED_PAISA -> item.value.coerceAtLeast(0L)
                PaydayAllocationMode.PERCENT_BPS -> {
                    val bps = item.value.coerceIn(0L, 10_000L)
                    BigInteger.valueOf(safeIncome)
                        .multiply(BigInteger.valueOf(bps))
                        .divide(BPS_SCALE)
                        .toLong()
                }
            }
            ComputedPaydaySplit(
                label = item.label.trim().ifBlank { "Allocation" },
                amountPaisa = amt,
                targetGoalId = item.targetGoalId,
                createReserve = item.createReserve
            )
        }
        val total = splits.sumOf { it.amountPaisa }
        return PaydaySplitPreview(
            incomePaisa = safeIncome,
            splits = splits,
            totalAllocatedPaisa = total,
            leftoverPaisa = safeIncome - total,
            exceedsIncome = total > safeIncome
        )
    }

    fun encode(items: List<PaydayAllocationItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("label", item.label)
                put("mode", item.mode.name)
                put("value", item.value)
                item.targetGoalId?.let { put("targetGoalId", it) }
                put("createReserve", item.createReserve)
            })
        }
        return arr.toString()
    }

    fun decode(json: String?): List<PaydayAllocationItem> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val mode = runCatching {
                    PaydayAllocationMode.valueOf(obj.optString("mode", PaydayAllocationMode.PERCENT_BPS.name))
                }.getOrDefault(PaydayAllocationMode.PERCENT_BPS)
                PaydayAllocationItem(
                    label = obj.optString("label", "Bucket"),
                    mode = mode,
                    value = obj.optLong("value", 0L).coerceAtLeast(0L),
                    targetGoalId = if (obj.has("targetGoalId") && !obj.isNull("targetGoalId")) obj.getLong("targetGoalId") else null,
                    createReserve = obj.optBoolean("createReserve", true)
                )
            }
        }.getOrDefault(emptyList())
    }
}
