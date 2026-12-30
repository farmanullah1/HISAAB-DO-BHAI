package com.example.core.finance

data class BudgetRebalanceValidation(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val sourceNewLimitPaisa: Long = 0L,
    val targetNewLimitPaisa: Long = 0L
)

/**
 * Validates atomic shifts of remaining budget cap between two category envelopes
 * for the active budget month.
 */
object BudgetRebalanceValidator {

    fun validate(
        sourceCategoryId: Long,
        targetCategoryId: Long,
        sourceCurrentLimitPaisa: Long,
        sourceSpentPaisa: Long,
        targetCurrentLimitPaisa: Long,
        shiftAmountPaisa: Long
    ): BudgetRebalanceValidation {
        if (sourceCategoryId == targetCategoryId) {
            return BudgetRebalanceValidation(false, "Choose two different categories.")
        }
        if (shiftAmountPaisa <= 0L) {
            return BudgetRebalanceValidation(false, "Enter an amount greater than zero.")
        }
        val availableLeftover = (sourceCurrentLimitPaisa - sourceSpentPaisa).coerceAtLeast(0L)
        if (availableLeftover <= 0L) {
            return BudgetRebalanceValidation(false, "Source category has no leftover budget.")
        }
        if (shiftAmountPaisa > availableLeftover) {
            return BudgetRebalanceValidation(false, "Amount exceeds source leftover budget.")
        }
        return BudgetRebalanceValidation(
            isValid = true,
            sourceNewLimitPaisa = sourceCurrentLimitPaisa - shiftAmountPaisa,
            targetNewLimitPaisa = targetCurrentLimitPaisa + shiftAmountPaisa
        )
    }

    fun fractionOfLeftover(sourceCurrentLimitPaisa: Long, sourceSpentPaisa: Long, percent: Int): Long {
        val leftover = (sourceCurrentLimitPaisa - sourceSpentPaisa).coerceAtLeast(0L)
        return (leftover * percent.coerceIn(0, 100)) / 100L
    }
}
