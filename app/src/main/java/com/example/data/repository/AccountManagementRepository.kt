package com.example.data.repository

import androidx.room.withTransaction
import com.example.core.accounting.LedgerInvariantChecker
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AuditLogEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.FxRateSnapshotEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Cohesive repository delegate handling account onboarding, CRUD, balance reconciliation,
 * FX rate snapshot capture on rate updates, and category management.
 */
class AccountManagementRepository(
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase,
    private val seedMutex: Mutex
) {

    suspend fun upsertOnboardingAccount(
        name: String,
        type: AccountType,
        openingBalancePaisa: Long,
        colorHex: String,
        allowOverdraft: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Account name cannot be blank" }
        val trimmedName = name.trim()
        seedMutex.withLock {
            dbProvider().withTransaction {
                val existingAccounts = dao.getAllAccountsList()
                val sameName = existingAccounts.firstOrNull {
                    it.name.equals(trimmedName, ignoreCase = true) && !it.isArchived
                }
                val emptyDefaultCash = existingAccounts.singleOrNull {
                    it.name.equals("Cash Wallet", ignoreCase = true) &&
                        it.type == AccountType.CASH_WALLET &&
                        it.openingBalancePaisa == 0L &&
                        !it.isArchived
                }?.takeIf { dao.getTransactionsCount() == 0 }

                val targetToUpdate = sameName ?: emptyDefaultCash
                if (targetToUpdate != null) {
                    val delta = openingBalancePaisa - targetToUpdate.openingBalancePaisa
                    dao.updateAccount(
                        targetToUpdate.copy(
                            name = trimmedName,
                            type = type,
                            openingBalancePaisa = openingBalancePaisa,
                            colorHex = colorHex,
                            allowOverdraft = allowOverdraft
                        )
                    )
                    if (delta != 0L) {
                        dao.insertAuditLog(
                            AuditLogEntity(
                                entityType = "ACCOUNT_OPENING",
                                entityId = targetToUpdate.id,
                                action = "ADJUSTED",
                                amountPaisa = delta
                            )
                        )
                    }
                    LedgerInvariantChecker.verify(dao)
                    targetToUpdate.id
                } else {
                    val account = AccountEntity(
                        name = trimmedName,
                        type = type,
                        openingBalancePaisa = openingBalancePaisa,
                        colorHex = colorHex,
                        allowOverdraft = allowOverdraft
                    )
                    val id = dao.insertAccount(account)
                    if (openingBalancePaisa != 0L) {
                        dao.insertAuditLog(
                            AuditLogEntity(
                                entityType = "ACCOUNT_OPENING",
                                entityId = id,
                                action = "CREATED",
                                amountPaisa = openingBalancePaisa
                            )
                        )
                    }
                    LedgerInvariantChecker.verify(dao)
                    id
                }
            }
        }
    }

    suspend fun addAccount(
        name: String,
        type: AccountType,
        openingBalancePaisa: Long,
        colorHex: String,
        allowOverdraft: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Account name cannot be blank" }
        dbProvider().withTransaction {
            val account = AccountEntity(
                name = name.trim(),
                type = type,
                openingBalancePaisa = openingBalancePaisa,
                colorHex = colorHex,
                allowOverdraft = allowOverdraft
            )
            val id = dao.insertAccount(account)
            if (openingBalancePaisa != 0L) {
                dao.insertAuditLog(
                    AuditLogEntity(
                        entityType = "ACCOUNT_OPENING",
                        entityId = id,
                        action = "CREATED",
                        amountPaisa = openingBalancePaisa
                    )
                )
            }
            LedgerInvariantChecker.verify(dao)
            id
        }
    }

    suspend fun updateAccount(account: AccountEntity) = withContext(Dispatchers.IO) {
        dbProvider().withTransaction {
            val previous = dao.getAccountById(account.id)
            dao.updateAccount(account)
            if (previous != null && previous.openingBalancePaisa != account.openingBalancePaisa) {
                dao.insertAuditLog(
                    AuditLogEntity(
                        entityType = "ACCOUNT_OPENING",
                        entityId = account.id,
                        action = "ADJUSTED",
                        amountPaisa = account.openingBalancePaisa - previous.openingBalancePaisa
                    )
                )
            }
            val code = account.currencyCode.trim().uppercase()
            val rateChanged = previous == null ||
                !previous.currencyCode.equals(code, ignoreCase = true) ||
                previous.fxRateMicros != account.fxRateMicros
            if (code.isNotEmpty() && code != "PKR" && account.fxRateMicros > 0L && rateChanged) {
                dao.insertFxRateSnapshot(
                    FxRateSnapshotEntity(
                        currencyCode = code,
                        rateMicros = account.fxRateMicros,
                        epochDay = account.rateUpdatedEpochDay ?: LocalDate.now().toEpochDay(),
                        note = "Updated from ${account.name}".take(120)
                    )
                )
            }
            LedgerInvariantChecker.verify(dao)
        }
    }

    suspend fun recordAccountReconciliation(
        accountId: Long,
        diffPaisa: Long,
        categoryId: Long,
        note: String
    ): Long = withContext(Dispatchers.IO) {
        require(diffPaisa != 0L) { "Reconciliation difference cannot be zero" }
        val cleanNote = note.trim().ifBlank { "Account balance reconciliation" }
        val now = System.currentTimeMillis()
        dbProvider().withTransaction {
            val tx = if (diffPaisa > 0L) {
                TransactionEntity(
                    type = TransactionType.INCOME,
                    amountPaisa = diffPaisa,
                    fromAccountId = null,
                    toAccountId = accountId,
                    categoryId = categoryId,
                    note = cleanNote,
                    dateEpochMs = now
                )
            } else {
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amountPaisa = -diffPaisa,
                    fromAccountId = accountId,
                    toAccountId = null,
                    categoryId = categoryId,
                    note = cleanNote,
                    dateEpochMs = now
                )
            }
            val txId = dao.insertTransaction(tx)
            dao.insertAuditLog(
                AuditLogEntity(
                    createdAtEpochMs = now,
                    entityType = "ACCOUNT_RECONCILIATION",
                    entityId = accountId,
                    action = "ADJUSTED",
                    amountPaisa = diffPaisa
                )
            )
            LedgerInvariantChecker.verify(dao)
            txId
        }
    }

    suspend fun addCategory(
        name: String,
        type: CategoryType,
        iconKey: String,
        colorHex: String,
        monthlyLimitPaisa: Long? = null
    ): Long = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Category name cannot be blank" }
        val category = CategoryEntity(
            name = name.trim(),
            type = type,
            iconKey = iconKey,
            colorHex = colorHex,
            monthlyLimitPaisa = monthlyLimitPaisa
        )
        dao.insertCategory(category)
    }

    suspend fun updateCategory(category: CategoryEntity) = withContext(Dispatchers.IO) {
        dao.updateCategory(category)
    }

    suspend fun deleteCategory(category: CategoryEntity) = withContext(Dispatchers.IO) {
        dao.deleteCategory(category)
    }
}
