package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.TransactionType

sealed class NavScreen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Home : NavScreen("home", "Home", Icons.Default.Home)
    object Karz : NavScreen("karz", "Debts", Icons.Default.Handshake)
    object Add : NavScreen("add", "Add", Icons.Default.AddCircle) {
        const val routePattern = "add?type={type}&editTxId={editTxId}"
        fun createRoute(type: TransactionType? = null, editTxId: Long? = null): String {
            val typeArg = type?.name ?: TransactionType.EXPENSE.name
            val editArg = editTxId ?: -1L
            return "add?type=$typeArg&editTxId=$editArg"
        }
    }
    object Plans : NavScreen("plans", "Plans", Icons.Default.Savings)
    object Settings : NavScreen("settings", "Settings", Icons.Default.Settings)

    // Sub-screens (bottom navigation bar is hidden on these routes)
    object Kameti : NavScreen("kameti", "Committees", Icons.Default.Savings)
    object Goals : NavScreen("goals", "Savings Goals", Icons.Default.Savings)
    object NetWorth : NavScreen("net_worth", "Net Worth", Icons.Default.AccountBalance)
    object BillSplitter : NavScreen("bill_splitter", "Split Bill", Icons.Default.CallSplit)
    object Insights : NavScreen("insights", "Spending Insights", Icons.Default.Insights)
    object Calculators : NavScreen("calculators", "Quick Calculators", Icons.Default.Calculate)
    object Search : NavScreen("search", "Search", Icons.Default.Search)
    object Zakat : NavScreen("zakat", "Zakat & Charity", Icons.Default.VolunteerActivism)
    object Needs : NavScreen("needs", "Wishlist", Icons.Default.Checklist)
    object Prayer : NavScreen("prayer", "Prayer Times", Icons.Default.Home)
    object PrayerSettings : NavScreen("prayer_settings", "Prayer Settings", Icons.Default.Settings)
    object Ledger : NavScreen("ledger", "Ledger", Icons.Default.Home)
    object Dues : NavScreen("dues", "Dues Calendar", Icons.Default.Home)
    object Diagnostics : NavScreen("diagnostics", "Diagnostics", Icons.Default.Settings)
    object Widgets : NavScreen("widgets", "Widgets", Icons.Default.Settings)

    companion object {
        val items = listOf(Home, Karz, Plans, Settings)

        fun isTopLevelRoute(route: String?): Boolean {
            return route == Home.route ||
                route == Karz.route ||
                route == Plans.route ||
                route == Settings.route
        }
    }
}
