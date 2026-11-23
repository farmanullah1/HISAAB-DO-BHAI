package com.example.core.finance

enum class HomeSectionKey(
    val title: String,
    val description: String,
    val defaultVisible: Boolean = true
) {
    QUICK_ACTIONS("Quick Actions", "Fast buttons for Expense, Income, Transfer, and Debt"),
    QUICK_PRESETS("Quick Presets", "One-tap shortcut chips from your saved templates"),
    SMART_ALERTS("Smart Alerts", "Overdue dues, recurring bills, and budget warnings"),
    NEXT_PRAYER("Next Prayer", "Upcoming prayer countdown and mosque jamaat status"),
    BUDGET_PACE("Budget & Daily Pace", "Safe daily spending allowance and category alerts"),
    SAVINGS_GOALS("Savings Goals", "Progress rings for your target money jars"),
    UPCOMING_DUES("Upcoming Bills & Dues", "Recurring rules and payments due in 7 days"),
    ACCOUNTS("Accounts & Wallets", "Interactive wallet cards and instant balances"),
    MONTH_SUMMARY("Monthly Overview", "30-day income, expenses, and net cash flow"),
    NEEDS_PREVIEW("Shopping Wishlist", "Top planned purchases waiting to be bought"),
    RECENT_TRANSACTIONS("Recent Activity", "Latest recorded expenses, income, and transfers")
}

data class HomeSectionItemConfig(
    val key: HomeSectionKey,
    val visible: Boolean = true
)

object HomeDashboardConfigCodec {
    val defaultConfig: List<HomeSectionItemConfig> =
        HomeSectionKey.entries.map { HomeSectionItemConfig(it, it.defaultVisible) }

    fun encode(items: List<HomeSectionItemConfig>): String {
        return items.joinToString(";") { "${it.key.name}:${if (it.visible) 1 else 0}" }
    }

    fun decode(raw: String?): List<HomeSectionItemConfig> {
        if (raw.isNullOrBlank()) return defaultConfig
        val parsed = mutableListOf<HomeSectionItemConfig>()
        val seen = mutableSetOf<HomeSectionKey>()
        raw.split(";").forEach { token ->
            val parts = token.split(":")
            val key = runCatching { HomeSectionKey.valueOf(parts.getOrNull(0).orEmpty()) }.getOrNull()
            if (key != null && seen.add(key)) {
                val visible = parts.getOrNull(1) != "0"
                parsed.add(HomeSectionItemConfig(key, visible))
            }
        }
        HomeSectionKey.entries.forEach { key ->
            if (seen.add(key)) {
                parsed.add(HomeSectionItemConfig(key, key.defaultVisible))
            }
        }
        return parsed
    }
}
