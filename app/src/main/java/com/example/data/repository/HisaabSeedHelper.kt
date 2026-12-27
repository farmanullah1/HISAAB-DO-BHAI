package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.core.accounting.LedgerInvariantChecker
import com.example.core.receipt.ReceiptPathMigrator
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Handles idempotent initial seed data creation and the legacy Cash/Wallet merge migration.
 */
internal class HisaabSeedHelper(
    private val context: Context,
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase,
    private val preferencesStore: AppPreferencesStore,
    private val seedMutex: Mutex,
    private val onCheckRecurring: suspend () -> Unit
) {
    private val db: HisaabDatabase get() = dbProvider()

    suspend fun seedInitialDataIfNeeded() = withContext(Dispatchers.IO) {
        seedMutex.withLock {
            if (preferencesStore.isSeededV2()) {
                ReceiptPathMigrator.runIfNeeded(context, db)
                onCheckRecurring()
                return@withLock
            }

            migrateCashAndWalletIfNeeded()

            if (dao.getAccountsCount() == 0) {
                dao.insertAccount(
                    AccountEntity(
                        name = "Cash Wallet",
                        type = AccountType.CASH_WALLET,
                        openingBalancePaisa = 0L,
                        colorHex = "#7C9A6B"
                    )
                )
            }

            if (dao.getCategoriesCount() == 0) {
                val defaultCategories = listOf(
                    CategoryEntity(name = "Food & Dining", type = CategoryType.EXPENSE, iconKey = "restaurant", colorHex = "#E07A5F"),
                    CategoryEntity(name = "Groceries", type = CategoryType.EXPENSE, iconKey = "shopping_cart", colorHex = "#81B29A"),
                    CategoryEntity(name = "Fuel & Transport", type = CategoryType.EXPENSE, iconKey = "directions_car", colorHex = "#F2CC8F"),
                    CategoryEntity(name = "Bills & Utilities", type = CategoryType.EXPENSE, iconKey = "receipt_long", colorHex = "#3D5A80"),
                    CategoryEntity(name = "Rent & Housing", type = CategoryType.EXPENSE, iconKey = "home", colorHex = "#9B5DE5"),
                    CategoryEntity(name = "Healthcare", type = CategoryType.EXPENSE, iconKey = "medical_services", colorHex = "#E76F51"),
                    CategoryEntity(name = "Shopping", type = CategoryType.EXPENSE, iconKey = "shopping_bag", colorHex = "#F4A261"),
                    CategoryEntity(name = "Education", type = CategoryType.EXPENSE, iconKey = "school", colorHex = "#2A9D8F"),
                    CategoryEntity(name = "Other Expense", type = CategoryType.EXPENSE, iconKey = "more_horiz", colorHex = "#8A8F99"),
                    CategoryEntity(name = "Salary", type = CategoryType.INCOME, iconKey = "payments", colorHex = "#6BA88A"),
                    CategoryEntity(name = "Freelance", type = CategoryType.INCOME, iconKey = "laptop", colorHex = "#457B9D"),
                    CategoryEntity(name = "Gift", type = CategoryType.INCOME, iconKey = "redeem", colorHex = "#E9C46A"),
                    CategoryEntity(name = "Refund", type = CategoryType.INCOME, iconKey = "replay", colorHex = "#A8DADC"),
                    CategoryEntity(name = "Other Income", type = CategoryType.INCOME, iconKey = "more_horiz", colorHex = "#8A8F99")
                )
                dao.insertCategories(defaultCategories)
            }

            preferencesStore.markSeededV2()
            ReceiptPathMigrator.runIfNeeded(context, db)
            onCheckRecurring()
        }
    }

    /**
     * Idempotent migration to safely merge separate "Cash" and "Wallet" into "Cash Wallet".
     */
    suspend fun migrateCashAndWalletIfNeeded() = withContext(Dispatchers.IO) {
        db.withTransaction {
            val accounts = dao.getAllAccountsList()
            val cashAcc = accounts.firstOrNull { it.name.equals("Cash", ignoreCase = true) }
            val walletAcc = accounts.firstOrNull { it.name.equals("Wallet", ignoreCase = true) }

            if (cashAcc != null && walletAcc != null) {
                val mergedOpeningPaisa = cashAcc.openingBalancePaisa + walletAcc.openingBalancePaisa
                val unifiedCashWallet = cashAcc.copy(
                    name = "Cash Wallet",
                    type = AccountType.CASH_WALLET,
                    openingBalancePaisa = mergedOpeningPaisa,
                    allowOverdraft = cashAcc.allowOverdraft || walletAcc.allowOverdraft
                )
                dao.updateAccount(unifiedCashWallet)

                dao.repointTransactionsFromAccount(walletAcc.id, unifiedCashWallet.id)
                dao.repointTransactionsToAccount(walletAcc.id, unifiedCashWallet.id)
                dao.removeSelfTransfers(unifiedCashWallet.id)
                dao.repointRecurringRulesAccount(walletAcc.id, unifiedCashWallet.id)

                dao.deleteAccountById(walletAcc.id)
                LedgerInvariantChecker.verify(dao)
            } else if (cashAcc != null && !cashAcc.name.equals("Cash Wallet", ignoreCase = true)) {
                dao.updateAccount(cashAcc.copy(name = "Cash Wallet", type = AccountType.CASH_WALLET))
                LedgerInvariantChecker.verify(dao)
            } else if (walletAcc != null && !walletAcc.name.equals("Cash Wallet", ignoreCase = true)) {
                dao.updateAccount(walletAcc.copy(name = "Cash Wallet", type = AccountType.CASH_WALLET))
                LedgerInvariantChecker.verify(dao)
            }
        }
    }
}
