package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.finance.HeroDateWindow
import com.example.core.finance.NetWorthCalculator
import com.example.core.finance.NetWorthSnapshot
import com.example.core.finance.SmartAlertEngine
import com.example.core.finance.SmartAlertItem
import com.example.core.finance.WalletActivityCalculator
import com.example.data.model.AccountEntity
import com.example.data.model.AccountWithBalance
import com.example.data.model.AuditLogEntity
import com.example.data.model.BudgetProgressItem
import com.example.data.model.CategoryEntity
import com.example.data.model.CategorySpendingItem
import com.example.data.model.CategoryType
import com.example.data.model.DebtWithDetails
import com.example.data.model.KametiEntity
import com.example.data.model.MonthlySummary
import com.example.data.model.PendingRecurringItem
import com.example.data.model.ReservedAmountEntity
import com.example.data.model.TransactionItem
import com.example.data.repository.HisaabRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class HomeDashboardDelegate(
    repository: HisaabRepository,
    preferences: PreferencesDelegate,
    runner: ViewModelActionRunner,
    debts: StateFlow<List<DebtWithDetails>>,
    allKametis: StateFlow<List<KametiEntity>>,
    savingsGoals: StateFlow<List<HisaabRepository.SavingsGoalProgress>>,
    transactions: StateFlow<List<TransactionItem>>
) {
    val totalBalancePaisa: StateFlow<Long> =
        runner.stateInSafe(repository.totalBalancePaisa, 0L, "total balance")

    val remainingBalancePaisa: StateFlow<Long> =
        runner.stateInSafe(repository.remainingBalancePaisa, 0L, "available balance")

    val activeReservedTotalPaisa: StateFlow<Long> =
        runner.stateInSafe(repository.activeReservedTotalPaisa, 0L, "reserved funds")

    val reservedAmounts: StateFlow<List<ReservedAmountEntity>> =
        runner.stateInSafe(repository.reservedAmounts, emptyList(), "reserved amounts")

    val accountAuditLogs: StateFlow<List<AuditLogEntity>> = runner.stateInSafe(
        repository.recentAuditLogs.map { logs ->
            logs.filter { it.entityType == "ACCOUNT_OPENING" || it.entityType == "ACCOUNT_RECONCILIATION" }
        },
        emptyList(),
        "wallet history"
    )

    val accountsWithBalances: StateFlow<List<AccountWithBalance>> = runner.stateInSafe(
        combine(repository.accountsWithBalances, preferences.pinnedWalletIds) { accounts, pinnedIds ->
            WalletActivityCalculator.sortPinnedFirst(accounts, pinnedIds)
        },
        emptyList(),
        "wallets"
    )

    val activeAccounts: StateFlow<List<AccountEntity>> = runner.stateInSafe(
        accountsWithBalances.map { list -> list.map { it.account } },
        emptyList(),
        "active accounts"
    )

    val expenseCategories: StateFlow<List<CategoryEntity>> = runner.stateInSafe(
        repository.getCategoriesByType(CategoryType.EXPENSE),
        emptyList(),
        "expense categories"
    )

    val incomeCategories: StateFlow<List<CategoryEntity>> = runner.stateInSafe(
        repository.getCategoriesByType(CategoryType.INCOME),
        emptyList(),
        "income categories"
    )

    val monthlySummary: StateFlow<MonthlySummary> = runner.stateInSafe(
        repository.monthlySummary,
        MonthlySummary(0L, 0L),
        "monthly summary"
    )

    val budgetProgressList: StateFlow<List<BudgetProgressItem>> = runner.stateInSafe(
        repository.budgetProgressList,
        emptyList(),
        "budgets"
    )

    val categorySpendingList: StateFlow<List<CategorySpendingItem>> = runner.stateInSafe(
        repository.categorySpendingList,
        emptyList(),
        "category spending"
    )

    val pendingRecurringItems: StateFlow<List<PendingRecurringItem>> = runner.stateInSafe(
        repository.pendingRecurringItems,
        emptyList(),
        "recurring bills"
    )

    val netWorthSnapshot: StateFlow<NetWorthSnapshot> = runner.stateInSafe(
        combine(
            accountsWithBalances,
            savingsGoals,
            debts,
            allKametis,
            transactions
        ) { accounts, goals, debtList, kametis, txList ->
            NetWorthCalculator.calculate(accounts, goals, debtList, kametis, txList)
        }.flowOn(Dispatchers.Default),
        NetWorthSnapshot(0L, 0L, 0L, 0L, 0L, 0L, 0L, 0L, emptyList()),
        "net worth"
    )

    val smartAlerts: StateFlow<List<SmartAlertItem>> = runner.stateInSafe(
        combine(
            combine(debts, pendingRecurringItems, budgetProgressList, savingsGoals) { debtList, pending, budgets, goals ->
                SmartAlertCoreInputs(debtList, pending, budgets, goals)
            },
            combine(
                allKametis,
                transactions,
                repository.dismissedAlertIds,
                repository.lastBackupEpochMs,
                repository.screenCustomization
            ) { kametis, txList, dismissed, lastBackup, screenConfig ->
                SmartAlertContextInputs(kametis, txList, dismissed, lastBackup, screenConfig.budgetAlertThresholdPct)
            }
        ) { core, extra ->
            SmartAlertEngine.evaluate(
                debts = core.debts,
                pendingRecurring = core.pending,
                budgets = core.budgets,
                goals = core.goals,
                kametis = extra.kametis,
                transactions = extra.transactions,
                lastBackupEpochMs = extra.lastBackupEpochMs,
                includeBackupCheck = true,
                budgetAlertThresholdPct = extra.budgetAlertThresholdPct
            ).filterNot { it.id in extra.dismissedIds }
        }.flowOn(Dispatchers.Default),
        emptyList(),
        "smart alerts"
    )

    private data class SmartAlertCoreInputs(
        val debts: List<DebtWithDetails>,
        val pending: List<PendingRecurringItem>,
        val budgets: List<BudgetProgressItem>,
        val goals: List<HisaabRepository.SavingsGoalProgress>
    )

    private data class SmartAlertContextInputs(
        val kametis: List<KametiEntity>,
        val transactions: List<TransactionItem>,
        val dismissedIds: Set<String>,
        val lastBackupEpochMs: Long?,
        val budgetAlertThresholdPct: Int
    )
}

class HomeViewModel(
    application: Application,
    repository: HisaabRepository = HisaabRepository.getInstance(application)
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, HisaabRepository.getInstance(application))

    private val runner = ViewModelActionRunner(application, viewModelScope)
    private val preferences = PreferencesDelegate(repository, runner)
    private val goals = GoalsNeedsDelegate(repository, runner)
    private val karz = KarzDelegate(viewModelScope, repository.debtRepository, repository.transactionRepository, runner)
    private val kameti = KametiDelegate(repository.kametiRepository, runner)
    private val transactions: StateFlow<List<TransactionItem>> =
        runner.stateInSafe(repository.transactionsWithDetails, emptyList(), "transactions")

    val delegate = HomeDashboardDelegate(
        repository = repository,
        preferences = preferences,
        runner = runner,
        debts = karz.debts,
        allKametis = kameti.allKametis,
        savingsGoals = goals.savingsGoals,
        transactions = transactions
    )

    val totalBalancePaisa: StateFlow<Long> = delegate.totalBalancePaisa
    val remainingBalancePaisa: StateFlow<Long> = delegate.remainingBalancePaisa
    val accountsWithBalances: StateFlow<List<AccountWithBalance>> = delegate.accountsWithBalances
    val monthlySummary: StateFlow<MonthlySummary> = delegate.monthlySummary
    val heroDateWindow: StateFlow<HeroDateWindow> = preferences.heroDateWindow
    val netWorthSnapshot: StateFlow<NetWorthSnapshot> = delegate.netWorthSnapshot
    val smartAlerts: StateFlow<List<SmartAlertItem>> = delegate.smartAlerts
    val pendingRecurringItems: StateFlow<List<PendingRecurringItem>> = delegate.pendingRecurringItems
    val budgetProgressList: StateFlow<List<BudgetProgressItem>> = delegate.budgetProgressList
    val categorySpendingList: StateFlow<List<CategorySpendingItem>> = delegate.categorySpendingList
    val bannerMessage = runner.bannerMessage
}
