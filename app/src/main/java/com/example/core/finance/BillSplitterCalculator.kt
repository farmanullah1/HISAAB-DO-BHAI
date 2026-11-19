package com.example.core.finance

enum class SplitMode {
    EQUAL,
    CUSTOM
}

data class BillParticipantInput(
    val id: Long,
    val name: String,
    val isSelf: Boolean = false,
    val customAmountPaisa: Long = 0L,
    val markPaidAlready: Boolean = false
)

data class ComputedParticipantShare(
    val id: Long,
    val name: String,
    val isSelf: Boolean,
    val sharePaisa: Long,
    val markPaidAlready: Boolean
)

data class BillSplitValidation(
    val isValid: Boolean,
    val totalError: String? = null,
    val participantsError: String? = null,
    val unallocatedPaisa: Long = 0L,
    val shares: List<ComputedParticipantShare> = emptyList()
)

object BillSplitterCalculator {

    fun compute(
        totalPaisa: Long,
        mode: SplitMode,
        participants: List<BillParticipantInput>
    ): BillSplitValidation {
        if (totalPaisa <= 0L) {
            return BillSplitValidation(
                isValid = false,
                totalError = "Enter a total bill amount greater than Rs. 0"
            )
        }
        val named = participants.filter { it.name.isNotBlank() || it.isSelf }
        if (named.size < 2) {
            return BillSplitValidation(
                isValid = false,
                participantsError = "Add at least 2 participants to split the bill"
            )
        }

        val duplicateNames = named
            .map { it.name.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .any { it.value > 1 }

        if (duplicateNames) {
            return BillSplitValidation(
                isValid = false,
                participantsError = "Each participant needs a distinct name"
            )
        }

        return when (mode) {
            SplitMode.EQUAL -> {
                val count = named.size.toLong()
                val baseShare = totalPaisa / count
                val remainder = (totalPaisa % count).toInt()
                val shares = named.mapIndexed { idx, p ->
                    val extra = if (idx < remainder) 1L else 0L
                    ComputedParticipantShare(
                        id = p.id,
                        name = if (p.isSelf && p.name.isBlank()) "You" else p.name.trim(),
                        isSelf = p.isSelf,
                        sharePaisa = baseShare + extra,
                        markPaidAlready = p.isSelf || p.markPaidAlready
                    )
                }
                BillSplitValidation(isValid = true, unallocatedPaisa = 0L, shares = shares)
            }
            SplitMode.CUSTOM -> {
                val allocated = named.sumOf { it.customAmountPaisa.coerceAtLeast(0L) }
                val diff = totalPaisa - allocated
                val shares = named.map { p ->
                    ComputedParticipantShare(
                        id = p.id,
                        name = if (p.isSelf && p.name.isBlank()) "You" else p.name.trim(),
                        isSelf = p.isSelf,
                        sharePaisa = p.customAmountPaisa.coerceAtLeast(0L),
                        markPaidAlready = p.isSelf || p.markPaidAlready
                    )
                }
                val err = when {
                    named.any { it.customAmountPaisa < 0L } -> "Shares cannot be negative"
                    diff != 0L -> "Assigned shares must equal total bill amount"
                    else -> null
                }
                BillSplitValidation(
                    isValid = err == null,
                    participantsError = err,
                    unallocatedPaisa = diff,
                    shares = shares
                )
            }
        }
    }
}
