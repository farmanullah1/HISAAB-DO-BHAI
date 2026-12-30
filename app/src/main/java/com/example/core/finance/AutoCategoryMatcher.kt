package com.example.core.finance

import com.example.data.model.AutoCategoryRuleEntity
import com.example.data.model.TransactionType

data class AutoCategoryMatchResult(
    val rule: AutoCategoryRuleEntity,
    val categoryId: Long
)

/**
 * Deterministic offline matcher for unified CSV and bank SMS auto-categorization rules.
 * Evaluates enabled rules sorted by ascending priority (then id) using case-insensitive matching.
 */
object AutoCategoryMatcher {

    fun match(
        description: String,
        transactionType: TransactionType,
        rules: List<AutoCategoryRuleEntity>
    ): AutoCategoryMatchResult? {
        val normalizedDesc = description.trim().lowercase()
        if (normalizedDesc.isEmpty() || rules.isEmpty()) return null

        val targetRuleType = when (transactionType) {
            TransactionType.INCOME -> AutoCategoryRuleEntity.TYPE_INCOME
            else -> AutoCategoryRuleEntity.TYPE_EXPENSE
        }

        val sortedRules = rules
            .asSequence()
            .filter { it.isEnabled && it.categoryId > 0L && it.transactionType == targetRuleType }
            .sortedWith(compareBy<AutoCategoryRuleEntity> { it.priority }.thenBy { it.id })

        for (rule in sortedRules) {
            val pattern = rule.merchantPattern.trim().lowercase()
            if (pattern.isEmpty()) continue
            val hit = when (rule.matchMode) {
                AutoCategoryRuleEntity.MATCH_EXACT -> normalizedDesc == pattern
                AutoCategoryRuleEntity.MATCH_STARTS_WITH -> normalizedDesc.startsWith(pattern)
                else -> normalizedDesc.contains(pattern)
            }
            if (hit) {
                return AutoCategoryMatchResult(rule = rule, categoryId = rule.categoryId)
            }
        }
        return null
    }

    /**
     * Extracts a clean merchant hint from a transaction note to prefill a one-tap smart rule.
     */
    fun suggestPattern(note: String): String {
        val cleaned = note
            .replace(Regex("\\s+"), " ")
            .replace(Regex("[#*]\\d+"), "")
            .trim()
        if (cleaned.isEmpty()) return ""
        val firstSegment = cleaned.split(" - ", " | ", " • ", "(", ")").firstOrNull()?.trim().orEmpty()
        return firstSegment.ifBlank { cleaned }.take(32)
    }

    /**
     * Counts how many imported descriptions matched a rule (for import summary badges).
     */
    fun countMatches(
        items: List<Pair<String, TransactionType>>,
        rules: List<AutoCategoryRuleEntity>
    ): Int = items.count { (desc, type) -> match(desc, type, rules) != null }
}
