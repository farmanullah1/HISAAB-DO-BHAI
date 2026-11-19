package com.example.data.repository

import com.example.data.database.HisaabDao
import com.example.data.model.AccountEntity
import com.example.data.model.AccountWithBalance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class AccountRepository(
    private val dao: HisaabDao
) {
    fun observeAccounts(): Flow<List<AccountEntity>> =
        dao.getAllAccountsFlow().distinctUntilChanged()

    fun observeActiveAccounts(): Flow<List<AccountEntity>> =
        dao.getActiveAccountsFlow().distinctUntilChanged()

    fun observeAccountsWithBalances(): Flow<List<AccountWithBalance>> =
        combine(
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
        }.distinctUntilChanged()

    fun observeTotalBalancePaisa(): Flow<Long> =
        dao.getTotalBalanceFlow().map { it ?: 0L }.distinctUntilChanged()

    suspend fun getAccountsCount(): Int = dao.getAccountsCount()

    suspend fun insertAccount(account: AccountEntity): Long = dao.insertAccount(account)

    suspend fun updateAccount(account: AccountEntity) = dao.updateAccount(account)

    suspend fun deleteAccount(account: AccountEntity) = dao.deleteAccount(account)
}
