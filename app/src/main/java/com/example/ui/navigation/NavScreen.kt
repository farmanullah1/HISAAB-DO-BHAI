package com.example.ui.navigation

import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Calculate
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
        const val routePattern =
            "add?type={type}&editTxId={editTxId}&amountPaisa={amountPaisa}&note={note}&accountId={accountId}&categoryId={categoryId}"
        fun createRoute(
            type: TransactionType? = null,
            editTxId: Long? = null,
            amountPaisa: Long? = null,
            note: String = "",
            accountId: Long? = null,
            categoryId: Long? = null
        ): String {
            val typeArg = type?.name ?: TransactionType.EXPENSE.name
            val editArg = editTxId ?: -1L
            val amountArg = amountPaisa ?: -1L
            val noteArg = Uri.encode(note)
            val accountArg = accountId ?: -1L
            val categoryArg = categoryId ?: -1L
            return "add?type=$typeArg&editTxId=$editArg&amountPaisa=$amountArg&note=$noteArg&accountId=$accountArg&categoryId=$categoryArg"
        }
    }
    object Plans : NavScreen("plans", "Plans", Icons.Default.Savings)
    object Settings : NavScreen("settings", "Settings", Icons.Default.Settings) {
        const val routePattern = "settings?openBackup={openBackup}"
        fun createRoute(openBackup: Boolean = false): String =
            if (openBackup) "settings?openBackup=true" else "settings"
    }

    // Sub-screens (bottom navigation bar is hidden on these routes)
    object Kameti : NavScreen("kameti", "Committees", Icons.Default.Savings)
    object Goals : NavScreen("goals", "Savings Goals", Icons.Default.Savings)
    object NetWorth : NavScreen("net_worth", "Net Worth", Icons.Default.AccountBalance)
    object BillSplitter : NavScreen("bill_splitter", "Split Bill", Icons.AutoMirrored.Filled.CallSplit) {
        const val routePattern = "bill_splitter?totalPaisa={totalPaisa}&peopleCount={peopleCount}"
        fun createRoute(totalPaisa: Long? = null, peopleCount: Int? = null): String {
            val totalArg = totalPaisa ?: -1L
            val peopleArg = peopleCount ?: -1
            return "bill_splitter?totalPaisa=$totalArg&peopleCount=$peopleArg"
        }
    }
    object Insights : NavScreen("insights", "Spending Insights", Icons.Default.Insights)
    object Calculators : NavScreen("calculators", "Quick Calculators", Icons.Default.Calculate)
    object Search : NavScreen("search", "Search", Icons.Default.Search)
    object Zakat : NavScreen("zakat", "Zakat & Charity", Icons.Default.VolunteerActivism)
    object Needs : NavScreen("needs", "Wishlist", Icons.Default.Checklist)
    object Prayer : NavScreen("prayer", "Prayer Times", Icons.Default.Home)
    object PrayerSettings : NavScreen("prayer_settings", "Prayer Settings", Icons.Default.Settings)
    object Ledger : NavScreen("ledger", "Ledger", Icons.Default.Home) {
        const val routePattern = "ledger?category={category}&query={query}&uncategorized={uncategorized}"
        fun createRoute(
            category: String = "",
            query: String = "",
            uncategorized: Boolean = false
        ): String {
            val catArg = Uri.encode(category)
            val queryArg = Uri.encode(query)
            return "ledger?category=$catArg&query=$queryArg&uncategorized=$uncategorized"
        }
    }
    object Dues : NavScreen("dues", "Dues Calendar", Icons.Default.Home)
    object RecurringRules : NavScreen("recurring_rules", "Recurring Rules", Icons.Default.Settings) {
        const val routePattern = "recurring_rules?ruleId={ruleId}"
        fun createRoute(ruleId: Long? = null): String {
            val idArg = ruleId ?: -1L
            return "recurring_rules?ruleId=$idArg"
        }
    }
    object Diagnostics : NavScreen("diagnostics", "Diagnostics", Icons.Default.Settings)
    object Widgets : NavScreen("widgets", "Widgets", Icons.Default.Settings)
    object DesignCatalogue : NavScreen("design_catalogue", "Glass Catalogue", Icons.Default.Settings)
    object Forecast : NavScreen("forecast", "Cashflow Forecast", Icons.Default.Insights)
    object ReceiptVault : NavScreen("receipt_vault", "Receipt Vault", Icons.Default.Search)
    object Ramadan : NavScreen("ramadan", "Ramadan & Qada", Icons.Default.VolunteerActivism)

    companion object {
        val items = listOf(Home, Karz, Plans, Settings)
        const val ADD_KARZ_PATTERN = "add_karz/{direction}?amountPaisa={amountPaisa}&desc={desc}"

        fun createAddKarzRoute(
            direction: String = "I_GAVE",
            amountPaisa: Long? = null,
            description: String = ""
        ): String {
            val amountArg = amountPaisa ?: -1L
            val descArg = Uri.encode(description)
            return "add_karz/$direction?amountPaisa=$amountArg&desc=$descArg"
        }

        fun isTopLevelRoute(route: String?): Boolean {
            return route == Home.route ||
                route == Karz.route ||
                route == Plans.route ||
                route == Zakat.route ||
                route?.startsWith("ledger") == true ||
                route == Settings.route ||
                route?.startsWith("settings?") == true
        }
    }
}
