package com.example.core.finance

import com.example.data.model.AccountWithBalance
import com.example.data.model.DebtDirection
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.data.model.KametiEntity
import com.example.data.repository.HisaabRepository
import kotlin.math.max

data class AccountNetShare(
    val accountId: Long,
    val name: String,
    val balancePaisa: Long,
    val colorHex: String
)

data class NetWorthSnapshot(
    val liquidAssetsPaisa: Long,
    val savingsGoalsPaisa: Long,
    val receivablesPaisa: Long,
    val payablesPaisa: Long,
    val activeCommitteesCommittedPaisa: Long,
    val totalAssetsPaisa: Long,
    val totalLiabilitiesPaisa: Long,
    val netWorthPaisa: Long,
    val accountShares: List<AccountNetShare>
)

object NetWorthCalculator {

    fun calculate(
        accounts: List<AccountWithBalance>,
        savingsGoals: List<HisaabRepository.SavingsGoalProgress>,
        debts: List<DebtWithDetails>,
        activeKametis: List<KametiEntity> = emptyList()
    ): NetWorthSnapshot {
        val positiveCashPaisa = accounts.sumOf { max(0L, it.balancePaisa) }
        val overdrawnPaisa = accounts.sumOf { if (it.balancePaisa < 0L) -it.balancePaisa else 0L }
        val goalsPaisa = savingsGoals.sumOf { max(0L, it.savedPaisa) }

        val receivables = debts
            .filter {
                (it.debt.status == DebtStatus.ACTIVE || it.debt.status == DebtStatus.PARTIALLY_PAID) &&
                    it.debt.direction == DebtDirection.I_GAVE
            }
            .sumOf { max(0L, it.outstandingPaisa) }

        val payables = debts
            .filter {
                (it.debt.status == DebtStatus.ACTIVE || it.debt.status == DebtStatus.PARTIALLY_PAID) &&
                    it.debt.direction == DebtDirection.I_TOOK
            }
            .sumOf { max(0L, it.outstandingPaisa) }

        val totalAssets = positiveCashPaisa + goalsPaisa + receivables
        val totalLiabilities = payables + overdrawnPaisa
        val netWorth = totalAssets - totalLiabilities

        val shares = accounts
            .map {
                AccountNetShare(
                    accountId = it.account.id,
                    name = it.account.name,
                    balancePaisa = it.balancePaisa,
                    colorHex = it.account.colorHex
                )
            }
            .sortedByDescending { it.balancePaisa }

        return NetWorthSnapshot(
            liquidAssetsPaisa = positiveCashPaisa - overdrawnPaisa,
            savingsGoalsPaisa = goalsPaisa,
            receivablesPaisa = receivables,
            payablesPaisa = payables,
            activeCommitteesCommittedPaisa = activeKametis.sumOf { it.contributionPaisa },
            totalAssetsPaisa = totalAssets,
            totalLiabilitiesPaisa = totalLiabilities,
            netWorthPaisa = netWorth,
            accountShares = shares
        )
    }
}
