package com.example.core.csv

import com.example.data.model.RecurringFrequency
import com.example.data.model.TransactionType
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

data class RecurringBillSuggestion(
    val merchantKey: String,
    val displayTitle: String,
    val averageAmountPaisa: Long,
    val suggestedFrequency: RecurringFrequency,
    val occurrences: Int,
    val latestDateEpochMs: Long
)

/**
 * Pure-Kotlin detector that finds repeated expense/debit merchants inside parsed CSV
 * bank statements and suggests creating recurring bill rules.
 */
object CsvRecurringDetector {

    private val NON_ALPHA_NUM = Regex("[^a-z0-9 ]+")
    private val MULTI_SPACE = Regex("\\s+")
    private val TRAILING_DIGITS = Regex("\\b\\d{3,}\\b")

    fun detect(rows: List<ParsedCsvRow>, maxSuggestions: Int = 5): List<RecurringBillSuggestion> {
        val expenses = rows.filter { it.type == TransactionType.EXPENSE && it.amountPaisa > 0L }
        if (expenses.size < 2) return emptyList()

        val zone = ZoneId.systemDefault()
        return expenses
            .groupBy { normalizeMerchant(it.description) }
            .filter { (key, group) -> key.length >= 3 && group.size >= 2 }
            .mapNotNull { (key, group) ->
                val sorted = group.sortedBy { it.dateEpochMs }
                val avgAmount = sorted.map { it.amountPaisa }.average().toLong()
                if (avgAmount <= 0L) return@mapNotNull null

                // Check roughly similar amounts (within 35% of average) so random generic rows don't misfire
                val consistentAmount = sorted.all { abs(it.amountPaisa - avgAmount) <= (avgAmount * 0.35).coerceAtLeast(1000.0) }
                if (!consistentAmount) return@mapNotNull null

                val daySpans = sorted.zipWithNext { a, b ->
                    val d1 = Instant.ofEpochMilli(a.dateEpochMs).atZone(zone).toLocalDate().toEpochDay()
                    val d2 = Instant.ofEpochMilli(b.dateEpochMs).atZone(zone).toLocalDate().toEpochDay()
                    (d2 - d1).coerceAtLeast(0L)
                }.filter { it > 0L }

                val avgGap = if (daySpans.isNotEmpty()) daySpans.average() else 30.0
                val frequency = when {
                    avgGap <= 2.5 -> RecurringFrequency.DAILY
                    avgGap <= 11.0 -> RecurringFrequency.WEEKLY
                    avgGap >= 300.0 -> RecurringFrequency.YEARLY
                    else -> RecurringFrequency.MONTHLY
                }

                val bestTitle = sorted.last().description.trim().take(40).ifBlank {
                    key.replaceFirstChar { it.uppercase() }
                }

                RecurringBillSuggestion(
                    merchantKey = key,
                    displayTitle = bestTitle,
                    averageAmountPaisa = avgAmount,
                    suggestedFrequency = frequency,
                    occurrences = sorted.size,
                    latestDateEpochMs = sorted.last().dateEpochMs
                )
            }
            .sortedWith(
                compareByDescending<RecurringBillSuggestion> { it.occurrences }
                    .thenByDescending { it.averageAmountPaisa }
            )
            .take(maxSuggestions)
    }

    internal fun normalizeMerchant(raw: String): String {
        val cleaned = raw
            .lowercase()
            .replace(TRAILING_DIGITS, " ")
            .replace(NON_ALPHA_NUM, " ")
            .replace(MULTI_SPACE, " ")
            .trim()
        return cleaned.split(" ").take(3).joinToString(" ")
    }

    /**
     * Flags imported CSV expense rows matching an active recurring rule whose amount
     * exceeds the rule's budgeted amount by at least the category override in [categoryThresholds]
     * or the global [thresholdPercent].
     */
    fun detectDrift(
        rows: List<ParsedCsvRow>,
        activeRules: List<com.example.data.model.RecurringRuleEntity>,
        thresholdPercent: Double = 15.0,
        categoryThresholds: Map<Long, Int> = emptyMap()
    ): List<RecurringBillDriftAlert> {
        val rules = activeRules.filter { it.isActive && it.type == TransactionType.EXPENSE && it.amountPaisa > 0L }
        if (rows.isEmpty() || rules.isEmpty()) return emptyList()

        val normalizedRules = rules.mapNotNull { rule ->
            val key = normalizeMerchant(rule.title)
            if (key.length < 3) null else key to rule
        }
        if (normalizedRules.isEmpty()) return emptyList()

        val alerts = mutableListOf<RecurringBillDriftAlert>()
        val seenKeys = mutableSetOf<String>()

        rows.filter { !it.isDuplicate && it.type == TransactionType.EXPENSE && it.amountPaisa > 0L }
            .sortedByDescending { it.dateEpochMs }
            .forEach { row ->
                val rowNorm = normalizeMerchant(row.description)
                if (rowNorm.length < 3) return@forEach
                val match = normalizedRules.firstOrNull { (ruleKey, _) ->
                    rowNorm == ruleKey || rowNorm.contains(ruleKey) || ruleKey.contains(rowNorm)
                } ?: return@forEach
                val (ruleKey, rule) = match
                val effectiveThreshold = categoryThresholds[rule.categoryId]?.toDouble() ?: thresholdPercent
                val driftPct = ((row.amountPaisa - rule.amountPaisa).toDouble() / rule.amountPaisa.toDouble()) * 100.0
                if (driftPct >= effectiveThreshold && seenKeys.add(ruleKey)) {
                    alerts.add(
                        RecurringBillDriftAlert(
                            ruleId = rule.id,
                            ruleTitle = rule.title,
                            expectedAmountPaisa = rule.amountPaisa,
                            actualAmountPaisa = row.amountPaisa,
                            driftPercent = driftPct,
                            matchedDescription = row.description.trim().take(48),
                            appliedThresholdPercent = effectiveThreshold
                        )
                    )
                }
            }

        return alerts.sortedByDescending { it.driftPercent }
    }
}

data class RecurringBillDriftAlert(
    val ruleId: Long,
    val ruleTitle: String,
    val expectedAmountPaisa: Long,
    val actualAmountPaisa: Long,
    val driftPercent: Double,
    val matchedDescription: String,
    val appliedThresholdPercent: Double = 15.0
)
