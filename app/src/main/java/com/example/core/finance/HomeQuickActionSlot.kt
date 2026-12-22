package com.example.core.finance

enum class HomeQuickActionKey(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer"),
    KARZ("Karz"),
    IMPORT("Import"),
    SPLIT_BILL("Split"),
    RECEIPTS("Receipts"),
    FORECAST("Forecast");

    companion object {
        val DEFAULT_SLOTS: List<HomeQuickActionKey> = listOf(EXPENSE, INCOME, TRANSFER, KARZ)

        fun decode(raw: String?): List<HomeQuickActionKey> {
            if (raw.isNullOrBlank()) return DEFAULT_SLOTS
            val parsed = raw.split(",")
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .distinct()
            return if (parsed.size == 4) parsed else (parsed + DEFAULT_SLOTS).distinct().take(4)
        }

        fun encode(keys: List<HomeQuickActionKey>): String =
            keys.distinct().take(4).joinToString(",") { it.name }
    }
}

enum class KeypadIncrementPreset(
    val label: String,
    val increments: List<Long>
) {
    EVERYDAY("Everyday", listOf(50L, 100L, 500L, 1000L)),
    BALANCED("Balanced", listOf(100L, 500L, 1000L, 5000L)),
    LARGE("Large", listOf(500L, 1000L, 5000L, 10000L));

    companion object {
        fun fromNameOrDefault(raw: String?): KeypadIncrementPreset =
            entries.firstOrNull { it.name == raw } ?: BALANCED
    }
}
