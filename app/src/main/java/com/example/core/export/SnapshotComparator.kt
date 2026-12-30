package com.example.core.export

import org.json.JSONObject
import java.io.File
import kotlin.math.abs

data class SnapshotCategoryDelta(
    val categoryName: String,
    val basePaisa: Long,
    val comparePaisa: Long,
    val deltaPaisa: Long
)

data class SnapshotDiffReport(
    val basePeriod: String,
    val comparePeriod: String,
    val incomeDeltaPaisa: Long,
    val expenseDeltaPaisa: Long,
    val netDeltaPaisa: Long,
    val transactionCountDelta: Int,
    val categoryDeltas: List<SnapshotCategoryDelta>
)

/**
 * Loads full details from saved `snapshot_YYYY-MM.json` files and compares two months side by side.
 */
object SnapshotComparator {

    fun loadSnapshotData(file: File): MonthlySnapshotData? = runCatching {
        if (!file.isFile || !file.canRead()) return@runCatching null
        val obj = JSONObject(file.readText(Charsets.UTF_8))
        val cats = obj.optJSONArray("topCategories")
        val catList = buildList {
            if (cats != null) {
                for (i in 0 until cats.length()) {
                    val item = cats.optJSONObject(i) ?: continue
                    val name = item.optString("name", "").trim()
                    if (name.isEmpty()) continue
                    add(SnapshotCategoryTotal(name, item.optLong("spentPaisa", 0L)))
                }
            }
        }
        MonthlySnapshotData(
            period = obj.optString("period", file.name.removePrefix("snapshot_").removeSuffix(".json")),
            createdAtEpochMs = obj.optLong("createdAtEpochMs", file.lastModified()),
            transactionCount = obj.optInt("transactionCount", 0),
            incomePaisa = obj.optLong("incomePaisa", 0L),
            expensePaisa = obj.optLong("expensePaisa", 0L),
            netPaisa = obj.optLong("netPaisa", 0L),
            topCategories = catList
        )
    }.getOrNull()

    fun compare(
        base: MonthlySnapshotData,
        compare: MonthlySnapshotData
    ): SnapshotDiffReport {
        val baseMap = base.topCategories.associate { it.name to it.spentPaisa }
        val compareMap = compare.topCategories.associate { it.name to it.spentPaisa }
        val allNames = (baseMap.keys + compareMap.keys)

        val deltas = allNames.map { name ->
            val b = baseMap[name] ?: 0L
            val c = compareMap[name] ?: 0L
            SnapshotCategoryDelta(
                categoryName = name,
                basePaisa = b,
                comparePaisa = c,
                deltaPaisa = b - c
            )
        }.sortedByDescending { abs(it.deltaPaisa) }

        return SnapshotDiffReport(
            basePeriod = base.period,
            comparePeriod = compare.period,
            incomeDeltaPaisa = base.incomePaisa - compare.incomePaisa,
            expenseDeltaPaisa = base.expensePaisa - compare.expensePaisa,
            netDeltaPaisa = base.netPaisa - compare.netPaisa,
            transactionCountDelta = base.transactionCount - compare.transactionCount,
            categoryDeltas = deltas
        )
    }
}
