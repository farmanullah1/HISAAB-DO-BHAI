package com.example.data.repository

import com.example.core.finance.HomeHeroMetricsCalculator
import com.example.data.database.HisaabDao
import com.example.data.model.AccountWithBalance
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

/**
 * Pure flow-projection builders shared by [HisaabRepository] for accounts,
 * paired-transfer-deduplicated ledger items, and hero monthly summary.
 */
internal fun buildAccountsWithBalancesFlow(dao: HisaabDao): Flow<List<AccountWithBalance>> = combine(
    dao.getActiveAccountsFlow(),
    dao.getAllAccountBalancesFlow()
) { accounts, balances ->
    val balanceMap = balances.associate { it.accountId to it.balancePaisa }
    accounts.map { account ->
        AccountWithBalance(
            account = account,
            balancePaisa = balanceMap[account.id] ?: account.openingBalancePaisa
        )
    }
}.flowOn(Dispatchers.IO)

internal fun buildTransactionsWithDetailsFlow(dao: HisaabDao): Flow<List<TransactionItem>> = combine(
    dao.getAllTransactionsFlow(),
    dao.getAllCategoriesFlow(),
    dao.getAllAccountsFlow()
) { transactions, categories, accounts ->
    val catMap = categories.associateBy { it.id }
    val accMap = accounts.associateBy { it.id }

    val pairedTransferGroups = transactions
        .filter { it.type == TransactionType.TRANSFER && !it.transferId.isNullOrBlank() && it.voidedAtEpochMs == null }
        .groupBy { it.transferId ?: "" }
        .filterKeys { it.isNotBlank() }
        .filterValues { it.size >= 2 }
    val emittedTransferGroups = HashSet<String>()

    transactions.mapNotNull { tx ->
        val groupId = tx.transferId
        val displayTx = if (
            tx.type == TransactionType.TRANSFER &&
            !groupId.isNullOrBlank() &&
            tx.voidedAtEpochMs == null &&
            pairedTransferGroups.containsKey(groupId)
        ) {
            if (!emittedTransferGroups.add(groupId)) {
                return@mapNotNull null
            }
            val legs = pairedTransferGroups[groupId] ?: return@mapNotNull null
            val primary = legs.firstOrNull { it.fromAccountId != null } ?: legs.first()
            primary.copy(
                fromAccountId = legs.firstNotNullOfOrNull { it.fromAccountId } ?: primary.fromAccountId,
                toAccountId = legs.firstNotNullOfOrNull { it.toAccountId } ?: primary.toAccountId
            )
        } else {
            tx
        }

        val cat = displayTx.categoryId?.let { catMap[it] }
        val fromAcc = displayTx.fromAccountId?.let { accMap[it] }
        val toAcc = displayTx.toAccountId?.let { accMap[it] }

        val primaryAcc = fromAcc ?: toAcc
        val currencyCode = primaryAcc?.currencyCode?.uppercase()?.ifBlank { "PKR" } ?: "PKR"
        val snapRate = displayTx.fxRateMicrosSnapshot
        val effectiveFxRateMicros = when {
            currencyCode == "PKR" -> 1_000_000L
            snapRate != null && snapRate > 0L && snapRate != 1_000_000L -> snapRate
            primaryAcc != null && primaryAcc.fxRateMicros > 0L -> primaryAcc.fxRateMicros
            else -> 1_000_000L
        }

        TransactionItem(
            transaction = displayTx,
            categoryName = cat?.name,
            categoryIconKey = cat?.iconKey,
            categoryColorHex = cat?.colorHex,
            fromAccountName = fromAcc?.name,
            toAccountName = toAcc?.name,
            currencyCode = currencyCode,
            effectiveFxRateMicros = effectiveFxRateMicros
        )
    }
}.flowOn(Dispatchers.IO)

internal fun buildMonthlySummaryFlow(
    transactionsWithDetails: Flow<List<TransactionItem>>,
    heroDateWindow: Flow<com.example.core.finance.HeroDateWindow>
) = combine(
    transactionsWithDetails,
    heroDateWindow
) { transactions, window ->
    HomeHeroMetricsCalculator.computeFlowSummary(
        transactions = transactions,
        window = window,
        accountId = null
    )
}.flowOn(Dispatchers.Default)
