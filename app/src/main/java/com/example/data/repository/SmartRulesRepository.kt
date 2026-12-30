package com.example.data.repository

import com.example.data.database.HisaabDao
import com.example.data.model.AutoCategoryRuleEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Focused repository managing unified offline CSV/SMS auto-categorization rules (Room v14).
 */
class SmartRulesRepository(
    private val dao: HisaabDao
) {
    val rules: Flow<List<AutoCategoryRuleEntity>> = dao.getAllAutoCategoryRulesFlow()

    suspend fun getRulesOnce(): List<AutoCategoryRuleEntity> = withContext(Dispatchers.IO) {
        dao.getAllAutoCategoryRulesOnce()
    }

    suspend fun saveRule(
        merchantPattern: String,
        matchMode: String = AutoCategoryRuleEntity.MATCH_CONTAINS,
        categoryId: Long,
        transactionType: String = AutoCategoryRuleEntity.TYPE_EXPENSE,
        priority: Int = 100,
        isEnabled: Boolean = true,
        existingId: Long = 0L
    ): Long = withContext(Dispatchers.IO) {
        val cleanPattern = merchantPattern.trim().take(80)
        require(cleanPattern.isNotEmpty()) { "Merchant pattern cannot be empty" }
        require(categoryId > 0L) { "Please select a valid category" }
        val normalizedMode = if (matchMode in AutoCategoryRuleEntity.ALL_MATCH_MODES) {
            matchMode
        } else {
            AutoCategoryRuleEntity.MATCH_CONTAINS
        }
        val normalizedType = if (transactionType == AutoCategoryRuleEntity.TYPE_INCOME) {
            AutoCategoryRuleEntity.TYPE_INCOME
        } else {
            AutoCategoryRuleEntity.TYPE_EXPENSE
        }
        dao.insertAutoCategoryRule(
            AutoCategoryRuleEntity(
                id = existingId,
                merchantPattern = cleanPattern,
                matchMode = normalizedMode,
                categoryId = categoryId,
                transactionType = normalizedType,
                priority = priority.coerceIn(1, 999),
                isEnabled = isEnabled
            )
        )
    }

    suspend fun setRuleEnabled(rule: AutoCategoryRuleEntity, enabled: Boolean) = withContext(Dispatchers.IO) {
        dao.updateAutoCategoryRule(rule.copy(isEnabled = enabled))
    }

    suspend fun setRulePriority(rule: AutoCategoryRuleEntity, priority: Int) = withContext(Dispatchers.IO) {
        dao.updateAutoCategoryRule(rule.copy(priority = priority.coerceIn(1, 999)))
    }

    suspend fun deleteRule(rule: AutoCategoryRuleEntity) = withContext(Dispatchers.IO) {
        dao.deleteAutoCategoryRule(rule)
    }
}
