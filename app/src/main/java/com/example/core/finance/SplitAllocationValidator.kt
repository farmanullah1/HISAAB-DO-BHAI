package com.example.core.finance

/**
 * Editable multi-category split line draft before persisting to `transaction_splits`.
 */
data class SplitDraftLine(
    val categoryId: Long,
    val amountPaisa: Long,
    val note: String = ""
)

data class SplitValidationResult(
    val isValid: Boolean,
    val allocatedPaisa: Long,
    val remainingPaisa: Long,
    val errorMessage: String? = null
)

/**
 * Integer-paisa validator for splitting a single transaction/receipt across multiple categories.
 * Passing an empty list is valid and represents removing splits (reverting to single category).
 */
object SplitAllocationValidator {

    fun validate(
        parentAmountPaisa: Long,
        lines: List<SplitDraftLine>
    ): SplitValidationResult {
        if (lines.isEmpty()) {
            return SplitValidationResult(
                isValid = true,
                allocatedPaisa = 0L,
                remainingPaisa = parentAmountPaisa.coerceAtLeast(0L),
                errorMessage = null
            )
        }
        if (parentAmountPaisa <= 0L) {
            return SplitValidationResult(
                isValid = false,
                allocatedPaisa = 0L,
                remainingPaisa = 0L,
                errorMessage = "Parent transaction amount must be greater than zero."
            )
        }
        if (lines.size < 2) {
            val sum = lines.sumOf { it.amountPaisa }
            return SplitValidationResult(
                isValid = false,
                allocatedPaisa = sum,
                remainingPaisa = parentAmountPaisa - sum,
                errorMessage = "Add at least 2 split lines or clear splits."
            )
        }
        if (lines.any { it.categoryId <= 0L }) {
            val sum = lines.sumOf { it.amountPaisa }
            return SplitValidationResult(
                isValid = false,
                allocatedPaisa = sum,
                remainingPaisa = parentAmountPaisa - sum,
                errorMessage = "Select a category for every split line."
            )
        }
        if (lines.any { it.amountPaisa <= 0L }) {
            val sum = lines.sumOf { it.amountPaisa }
            return SplitValidationResult(
                isValid = false,
                allocatedPaisa = sum,
                remainingPaisa = parentAmountPaisa - sum,
                errorMessage = "Each split amount must be greater than zero."
            )
        }
        val allocated = lines.sumOf { it.amountPaisa }
        val remaining = parentAmountPaisa - allocated
        if (remaining != 0L) {
            val msg = if (remaining > 0L) {
                "Allocated amount is short of the receipt total."
            } else {
                "Allocated amount exceeds the receipt total."
            }
            return SplitValidationResult(
                isValid = false,
                allocatedPaisa = allocated,
                remainingPaisa = remaining,
                errorMessage = msg
            )
        }
        return SplitValidationResult(
            isValid = true,
            allocatedPaisa = allocated,
            remainingPaisa = 0L,
            errorMessage = null
        )
    }

    /**
     * Assigns any unallocated positive remainder to the line at [targetIndex].
     */
    fun assignRemainder(
        parentAmountPaisa: Long,
        lines: List<SplitDraftLine>,
        targetIndex: Int
    ): List<SplitDraftLine> {
        if (targetIndex !in lines.indices) return lines
        val otherSum = lines.withIndex()
            .filter { it.index != targetIndex }
            .sumOf { it.value.amountPaisa.coerceAtLeast(0L) }
        val remainder = (parentAmountPaisa - otherSum).coerceAtLeast(0L)
        return lines.mapIndexed { idx, line ->
            if (idx == targetIndex) line.copy(amountPaisa = remainder) else line
        }
    }
}
