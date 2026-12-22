package com.example.core.accounting

import com.example.data.database.HisaabDao
import com.example.data.model.AccountEntity
import com.example.data.model.DebtEntity
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtStatus
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.KarzInstallmentEntity
import com.example.data.model.PayoutStatus
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType

class LedgerInvariantException(message: String) : IllegalStateException(message)

/**
 * Atomic double-entry & entity-consistency verifier invoked inside Room `withTransaction` blocks
 * before committing any ledger, Karz, Kameti, or restore mutation.
 */
object LedgerInvariantChecker {

    suspend fun verify(
        dao: HisaabDao,
        enforceNonNegativeBalances: Boolean = true
    ) {
        val accounts = dao.getAllAccountsList()
        val transactions = dao.getAllTransactionsOnce()
        val debts = dao.getAllDebtsOnce()
        val debtEvents = dao.getAllDebtEventsOnce()
        val installments = dao.getAllInstallmentsOnce()
        val contributions = dao.getAllKametiContributionsOnce()
        val payouts = dao.getAllKametiPayoutsOnce()

        verifySnapshot(
            accounts = accounts,
            transactions = transactions,
            debts = debts,
            debtEvents = debtEvents,
            installments = installments,
            contributions = contributions,
            payouts = payouts,
            enforceNonNegativeBalances = enforceNonNegativeBalances
        )
    }

    fun verifySnapshot(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        debts: List<DebtEntity> = emptyList(),
        debtEvents: List<DebtEventEntity> = emptyList(),
        installments: List<KarzInstallmentEntity> = emptyList(),
        contributions: List<KametiContributionEntity> = emptyList(),
        payouts: List<KametiPayoutEntity> = emptyList(),
        enforceNonNegativeBalances: Boolean = true
    ) {
        val accountMap = accounts.associateBy { it.id }

        // 1. Transaction amount and signed-leg invariants
        for (tx in transactions) {
            if (tx.amountPaisa <= 0L) {
                throw LedgerInvariantException(
                    "Transaction #${tx.id} has non-positive amount ${tx.amountPaisa} paisa"
                )
            }
            when (tx.type) {
                TransactionType.EXPENSE,
                TransactionType.DEBT_LENT,
                TransactionType.DEBT_REPAYMENT_OUT -> {
                    val fromId = tx.fromAccountId
                    if (fromId == null || tx.toAccountId != null) {
                        throw LedgerInvariantException(
                            "Outflow transaction #${tx.id} (${tx.type}) must specify fromAccountId only"
                        )
                    }
                    if (!accountMap.containsKey(fromId)) {
                        throw LedgerInvariantException(
                            "Outflow transaction #${tx.id} references missing account #$fromId"
                        )
                    }
                }
                TransactionType.INCOME,
                TransactionType.DEBT_BORROWED,
                TransactionType.DEBT_REPAYMENT_IN -> {
                    val toId = tx.toAccountId
                    if (toId == null || tx.fromAccountId != null) {
                        throw LedgerInvariantException(
                            "Inflow transaction #${tx.id} (${tx.type}) must specify toAccountId only"
                        )
                    }
                    if (!accountMap.containsKey(toId)) {
                        throw LedgerInvariantException(
                            "Inflow transaction #${tx.id} references missing account #$toId"
                        )
                    }
                }
                TransactionType.TRANSFER -> {
                    val fromId = tx.fromAccountId
                    val toId = tx.toAccountId
                    if (fromId != null && !accountMap.containsKey(fromId)) {
                        throw LedgerInvariantException(
                            "Transfer #${tx.id} references missing source account #$fromId"
                        )
                    }
                    if (toId != null && !accountMap.containsKey(toId)) {
                        throw LedgerInvariantException(
                            "Transfer #${tx.id} references missing destination account #$toId"
                        )
                    }
                    if (fromId == null && toId == null) {
                        throw LedgerInvariantException("Transfer #${tx.id} has neither source nor destination account")
                    }
                    if (fromId != null && toId != null && fromId == toId) {
                        throw LedgerInvariantException("Self-transfer on account #$fromId is prohibited")
                    }
                }
            }
        }

        // 2. Paired transfer consistency for active transfers
        val activeTransfers = transactions.filter {
            it.type == TransactionType.TRANSFER && it.voidedAtEpochMs == null
        }
        val groupedTransfers = activeTransfers.groupBy { it.transferId }
        for ((transferId, legs) in groupedTransfers) {
            if (transferId.isNullOrBlank()) {
                for (leg in legs) {
                    if (leg.fromAccountId == null || leg.toAccountId == null || leg.fromAccountId == leg.toAccountId) {
                        throw LedgerInvariantException(
                            "Legacy transfer #${leg.id} without transferId must have distinct from/to accounts"
                        )
                    }
                }
                continue
            }
            if (legs.size == 1) {
                val single = legs.first()
                if (single.fromAccountId != null && single.toAccountId != null && single.fromAccountId != single.toAccountId) {
                    continue
                }
                throw LedgerInvariantException(
                    "Transfer '$transferId' is orphaned (only 1 leg found)"
                )
            }
            if (legs.size != 2) {
                throw LedgerInvariantException(
                    "Transfer '$transferId' must have exactly 2 legs, found ${legs.size}"
                )
            }
            val debitLeg = legs.firstOrNull { it.fromAccountId != null && it.toAccountId == null }
                ?: throw LedgerInvariantException("Transfer '$transferId' is missing its debit leg")
            val creditLeg = legs.firstOrNull { it.toAccountId != null && it.fromAccountId == null }
                ?: throw LedgerInvariantException("Transfer '$transferId' is missing its credit leg")

            if (debitLeg.amountPaisa != creditLeg.amountPaisa) {
                throw LedgerInvariantException(
                    "Transfer '$transferId' leg amounts differ (${debitLeg.amountPaisa} vs ${creditLeg.amountPaisa})"
                )
            }
            if (debitLeg.fromAccountId == creditLeg.toAccountId) {
                throw LedgerInvariantException(
                    "Transfer '$transferId' cannot target the same account (#${debitLeg.fromAccountId})"
                )
            }
        }

        // 3. Per-account balances, overdraft guard, and ledger conservation invariant
        val balances = HashMap<Long, Long>(accounts.size)
        var totalOpening = 0L
        for (acc in accounts) {
            balances[acc.id] = acc.openingBalancePaisa
            totalOpening = Math.addExact(totalOpening, acc.openingBalancePaisa)
        }

        var netExternalFlows = 0L
        for (tx in transactions) {
            if (tx.voidedAtEpochMs != null) continue
            when (tx.type) {
                TransactionType.INCOME,
                TransactionType.DEBT_BORROWED,
                TransactionType.DEBT_REPAYMENT_IN -> {
                    val toId = tx.toAccountId!!
                    balances[toId] = Math.addExact(balances[toId]!!, tx.amountPaisa)
                    netExternalFlows = Math.addExact(netExternalFlows, tx.amountPaisa)
                }
                TransactionType.EXPENSE,
                TransactionType.DEBT_LENT,
                TransactionType.DEBT_REPAYMENT_OUT -> {
                    val fromId = tx.fromAccountId!!
                    balances[fromId] = Math.subtractExact(balances[fromId]!!, tx.amountPaisa)
                    netExternalFlows = Math.subtractExact(netExternalFlows, tx.amountPaisa)
                }
                TransactionType.TRANSFER -> {
                    tx.fromAccountId?.let { fromId ->
                        balances[fromId] = Math.subtractExact(balances[fromId]!!, tx.amountPaisa)
                    }
                    tx.toAccountId?.let { toId ->
                        balances[toId] = Math.addExact(balances[toId]!!, tx.amountPaisa)
                    }
                }
            }
        }

        if (enforceNonNegativeBalances) {
            for (acc in accounts) {
                if (!acc.allowOverdraft) {
                    val bal = balances[acc.id] ?: 0L
                    if (bal < 0L) {
                        throw LedgerInvariantException(
                            "Account '${acc.name}' cannot have negative balance (${bal} paisa) unless overdraft is enabled"
                        )
                    }
                }
            }
        }

        val totalComputedBalances = balances.values.fold(0L) { acc, v -> Math.addExact(acc, v) }
        val expectedConservation = Math.addExact(totalOpening, netExternalFlows)
        if (totalComputedBalances != expectedConservation) {
            throw LedgerInvariantException(
                "Account balance conservation violated: computed $totalComputedBalances != expected $expectedConservation"
            )
        }

        // 4. Debt and installment invariants
        val eventsByDebt = debtEvents.groupBy { it.debtId }
        for (debt in debts) {
            if (debt.originalPrincipalPaisa <= 0L) {
                throw LedgerInvariantException("Debt #${debt.id} has non-positive principal")
            }
            val events = eventsByDebt[debt.id].orEmpty()
            for (ev in events) {
                if (ev.type != DebtEventType.ADJUSTMENT && ev.amountPaisa <= 0L) {
                    throw LedgerInvariantException("Debt event #${ev.id} has non-positive amount")
                }
            }
            val principal = debt.originalPrincipalPaisa +
                events.filter { it.type == DebtEventType.ADDITIONAL_ADVANCE }.sumOf { it.amountPaisa }
            val repaid = events.filter { it.type == DebtEventType.REPAYMENT }.sumOf { it.amountPaisa }
            val adjustments = events.filter { it.type == DebtEventType.ADJUSTMENT }.sumOf { it.amountPaisa }
            val rawOutstanding = principal - repaid + adjustments
            if (rawOutstanding < 0L) {
                throw LedgerInvariantException(
                    "Debt #${debt.id} repaid exceeds principal + adjustments (outstanding=$rawOutstanding)"
                )
            }
            if (debt.status == DebtStatus.SETTLED && rawOutstanding != 0L && events.none { it.type == DebtEventType.WRITE_OFF }) {
                throw LedgerInvariantException(
                    "Debt #${debt.id} is marked SETTLED with non-zero outstanding balance ($rawOutstanding)"
                )
            }
        }

        for (inst in installments) {
            if (inst.scheduledPaisa <= 0L) {
                throw LedgerInvariantException("Installment #${inst.id} has non-positive scheduled amount")
            }
            if (inst.paidPaisa < 0L || inst.paidPaisa > inst.scheduledPaisa) {
                throw LedgerInvariantException(
                    "Installment #${inst.id} paid amount ${inst.paidPaisa} outside 0..${inst.scheduledPaisa}"
                )
            }
        }

        // 5. Kameti invariants
        for (c in contributions) {
            if (c.expectedPaisa <= 0L) {
                throw LedgerInvariantException("Kameti contribution #${c.id} has non-positive expected amount")
            }
            if (c.paidPaisa < 0L || c.paidPaisa > c.expectedPaisa) {
                throw LedgerInvariantException(
                    "Kameti contribution #${c.id} paid amount ${c.paidPaisa} outside 0..${c.expectedPaisa}"
                )
            }
        }
        for (p in payouts) {
            val rec = p.receivedPaisa
            if (p.status == PayoutStatus.RECEIVED && (rec == null || rec <= 0L)) {
                throw LedgerInvariantException("Kameti payout #${p.id} marked RECEIVED without positive amount")
            }
            if (rec != null && rec <= 0L) {
                throw LedgerInvariantException("Kameti payout #${p.id} has non-positive received amount $rec")
            }
        }
    }
}
