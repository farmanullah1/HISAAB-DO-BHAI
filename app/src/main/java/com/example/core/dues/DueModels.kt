package com.example.core.dues

enum class DueKind {
    KARZ_YOU_OWE,
    KARZ_OWES_YOU,
    BILL,
    KAMETI_CONTRIBUTION,
    KAMETI_PAYOUT,
    REMINDER
}

enum class DueStatus {
    PENDING,
    OVERDUE
}

data class DueItem(
    val kind: DueKind,
    val sourceId: Long,
    val sourceType: String, // "DEBT", "KARZ_INSTALLMENT", "RECURRING_OCCURRENCE", "KAMETI_CONTRIBUTION", "KAMETI_PAYOUT", "USER_REMINDER"
    val title: String,
    val subtitle: String?,
    val dateEpochDay: Long,
    val amountPaisa: Long?,
    val status: DueStatus
)
