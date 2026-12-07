package com.example.core.finance

import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.AuditLogEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import java.time.LocalDate
import java.time.ZoneId

data class DashboardBalanceBreakdown(
    val totalWalletBalancePaisa: Long,
    val reservedPaisa: Long,
    val availableBalancePaisa: Long,
    val virtualSavingsPaisa: Long,
    val unallocatedSpendablePaisa: Long,
    val netWorthPaisa: Long
)

data class WalletActivitySummary(
    val accountWithBalance: AccountWithBalance,
    val isPinned: Boolean,
    val monthIncomePaisa: Long,
    val monthExpensePaisa: Long,
    val monthTransferInPaisa: Long,
    val monthTransferOutPaisa: Long,
    val netMonthFlowPaisa: Long,
    val allTimeIncomePaisa: Long,
    val allTimeExpensePaisa: Long,
    val recentTransactions: List<TransactionItem>,
    val openingAdjustments: List<AuditLogEntity>
)

object WalletActivityCalculator {

    fun accountTypeLabel(type: AccountType): String = when (type) {
        AccountType.CASH_WALLET -> "Cash Wallet"
        AccountType.BANK -> "Bank Account"
        AccountType.MOBILE_WALLET -> "Mobile Wallet"
        AccountType.SAVINGS -> "Savings"
        AccountType.OTHER -> "Custom"
    }

    fun sortPinnedFirst(
        accounts: List<AccountWithBalance>,
        pinnedWalletIds: Set<Long>
    ): List<AccountWithBalance> {
        if (pinnedWalletIds.isEmpty()) return accounts
        val pinned = accounts.filter { it.account.id in pinnedWalletIds }
        val others = accounts.filterNot { it.account.id in pinnedWalletIds }
        return pinned + others
    }

    fun computeDashboardBreakdown(
        totalWalletBalancePaisa: Long,
        reservedPaisa: Long,
        virtualSavingsPaisa: Long,
        netWorthPaisa: Long
    ): DashboardBalanceBreakdown {
        val positiveReserved = reservedPaisa.coerceAtLeast(0L)
        val positiveVirtual = virtualSavingsPaisa.coerceAtLeast(0L)
        val available = totalWalletBalancePaisa - positiveReserved
        val unallocated = available - positiveVirtual
        return DashboardBalanceBreakdown(
            totalWalletBalancePaisa = totalWalletBalancePaisa,
            reservedPaisa = positiveReserved,
            availableBalancePaisa = available,
            virtualSavingsPaisa = positiveVirtual,
            unallocatedSpendablePaisa = unallocated,
            netWorthPaisa = netWorthPaisa
        )
    }

    fun summarizeWallet(
        accountWithBalance: AccountWithBalance,
        isPinned: Boolean,
        transactions: List<TransactionItem>,
        auditLogs: List<AuditLogEntity>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        recentLimit: Int = 20
    ): WalletActivitySummary {
        val accId = accountWithBalance.account.id
        val thirtyDaysAgoMs = today.minusDays(30)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()

        var monthIncome = 0L
        var monthExpense = 0L
        var monthTransferIn = 0L
        var monthTransferOut = 0L
        var allIncome = 0L
        var allExpense = 0L

        val touching = ArrayList<TransactionItem>()

        for (item in transactions) {
            val tx = item.transaction
            if (tx.voidedAtEpochMs != null) continue
            val isFrom = tx.fromAccountId == accId
            val isTo = tx.toAccountId == accId
            if (!isFrom && !isTo) continue

            touching += item
            val inLast30 = tx.dateEpochMs >= thirtyDaysAgoMs

            when (tx.type) {
                TransactionType.INCOME,
                TransactionType.DEBT_BORROWED,
                TransactionType.DEBT_REPAYMENT_IN -> {
                    if (isTo) {
                        allIncome += tx.amountPaisa
                        if (inLast30) monthIncome += tx.amountPaisa
                    }
                }
                TransactionType.EXPENSE,
                TransactionType.DEBT_LENT,
                TransactionType.DEBT_REPAYMENT_OUT -> {
                    if (isFrom) {
                        allExpense += tx.amountPaisa
                        if (inLast30) monthExpense += tx.amountPaisa
                    }
                }
                TransactionType.TRANSFER -> {
                    if (inLast30) {
                        if (isTo) monthTransferIn += tx.amountPaisa
                        if (isFrom) monthTransferOut += tx.amountPaisa
                    }
                }
            }
        }

        val openingLogs = auditLogs.filter {
            (it.entityType == "ACCOUNT_OPENING" || it.entityType == "ACCOUNT_RECONCILIATION") &&
                it.entityId == accId
        }

        return WalletActivitySummary(
            accountWithBalance = accountWithBalance,
            isPinned = isPinned,
            monthIncomePaisa = monthIncome,
            monthExpensePaisa = monthExpense,
            monthTransferInPaisa = monthTransferIn,
            monthTransferOutPaisa = monthTransferOut,
            netMonthFlowPaisa = (monthIncome + monthTransferIn) - (monthExpense + monthTransferOut),
            allTimeIncomePaisa = allIncome,
            allTimeExpensePaisa = allExpense,
            recentTransactions = touching.take(recentLimit),
            openingAdjustments = openingLogs
        )
    }
}
