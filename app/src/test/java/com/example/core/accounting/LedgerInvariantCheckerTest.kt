package com.example.core.accounting

import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.ContributionStatus
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtStatus
import com.example.data.model.InstallmentStatus
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.KarzInstallmentEntity
import com.example.data.model.PayoutStatus
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import org.junit.Assert.assertThrows
import org.junit.Test

class LedgerInvariantCheckerTest {

    private fun wallet(
        id: Long,
        name: String = "Wallet$id",
        openingPaisa: Long = 100_000L,
        allowOverdraft: Boolean = false
    ) = AccountEntity(
        id = id,
        name = name,
        type = AccountType.CASH_WALLET,
        openingBalancePaisa = openingPaisa,
        colorHex = "#165B40",
        allowOverdraft = allowOverdraft
    )

    @Test
    fun verifySnapshot_passesForBalancedLedgerPairedTransferDebtsAndKameti() {
        val acc1 = wallet(1L, "Cash", openingPaisa = 200_000L)
        val acc2 = wallet(2L, "Bank", openingPaisa = 50_000L)

        val txs = listOf(
            TransactionEntity(
                id = 1L,
                type = TransactionType.EXPENSE,
                amountPaisa = 25_000L,
                fromAccountId = 1L,
                dateEpochMs = 1_000L
            ),
            TransactionEntity(
                id = 2L,
                type = TransactionType.INCOME,
                amountPaisa = 40_000L,
                toAccountId = 2L,
                dateEpochMs = 2_000L
            ),
            TransactionEntity(
                id = 3L,
                type = TransactionType.TRANSFER,
                amountPaisa = 30_000L,
                fromAccountId = 1L,
                toAccountId = null,
                transferId = "tr-100",
                dateEpochMs = 3_000L
            ),
            TransactionEntity(
                id = 4L,
                type = TransactionType.TRANSFER,
                amountPaisa = 30_000L,
                fromAccountId = null,
                toAccountId = 2L,
                transferId = "tr-100",
                dateEpochMs = 3_000L
            )
        )

        val debt = DebtEntity(
            id = 10L,
            personName = "Ali",
            direction = DebtDirection.I_GAVE,
            originalPrincipalPaisa = 50_000L,
            dateEpochMs = 1_000L,
            status = DebtStatus.SETTLED
        )
        val debtEvents = listOf(
            DebtEventEntity(
                id = 1L,
                debtId = 10L,
                type = DebtEventType.REPAYMENT,
                amountPaisa = 50_000L,
                dateEpochMs = 2_000L
            )
        )
        val installments = listOf(
            KarzInstallmentEntity(
                id = 1L,
                debtId = 10L,
                number = 1,
                totalCount = 1,
                dueDateEpochDay = 20_000L,
                scheduledPaisa = 50_000L,
                paidPaisa = 50_000L,
                status = InstallmentStatus.PAID
            )
        )
        val contributions = listOf(
            KametiContributionEntity(
                id = 1L,
                kametiId = 5L,
                installmentIndex = 1,
                dueDateEpochDay = 20_000L,
                expectedPaisa = 10_000L,
                paidPaisa = 10_000L,
                status = ContributionStatus.PAID
            )
        )
        val payouts = listOf(
            KametiPayoutEntity(
                id = 1L,
                kametiId = 5L,
                expectedDateEpochDay = 20_030L,
                expectedPaisa = 50_000L,
                receivedPaisa = 50_000L,
                status = PayoutStatus.RECEIVED
            )
        )

        LedgerInvariantChecker.verifySnapshot(
            accounts = listOf(acc1, acc2),
            transactions = txs,
            debts = listOf(debt),
            debtEvents = debtEvents,
            installments = installments,
            contributions = contributions,
            payouts = payouts
        )
    }

    @Test
    fun verifySnapshot_rejectsNonPositiveTransactionAmount() {
        val acc = wallet(1L)
        val tx = TransactionEntity(
            id = 1L,
            type = TransactionType.EXPENSE,
            amountPaisa = 0L,
            fromAccountId = 1L,
            dateEpochMs = 1_000L
        )
        assertThrows(LedgerInvariantException::class.java) {
            LedgerInvariantChecker.verifySnapshot(listOf(acc), listOf(tx))
        }
    }

    @Test
    fun verifySnapshot_rejectsBadSignedLegs() {
        val acc1 = wallet(1L)
        val acc2 = wallet(2L)
        val expenseWithTo = TransactionEntity(
            id = 1L,
            type = TransactionType.EXPENSE,
            amountPaisa = 1_000L,
            fromAccountId = 1L,
            toAccountId = 2L,
            dateEpochMs = 1_000L
        )
        assertThrows(LedgerInvariantException::class.java) {
            LedgerInvariantChecker.verifySnapshot(listOf(acc1, acc2), listOf(expenseWithTo))
        }

        val incomeWithFrom = TransactionEntity(
            id = 2L,
            type = TransactionType.INCOME,
            amountPaisa = 1_000L,
            fromAccountId = 1L,
            toAccountId = 2L,
            dateEpochMs = 1_000L
        )
        assertThrows(LedgerInvariantException::class.java) {
            LedgerInvariantChecker.verifySnapshot(listOf(acc1, acc2), listOf(incomeWithFrom))
        }
    }

    @Test
    fun verifySnapshot_rejectsOrphanedMismatchedOrSameAccountTransferLegs() {
        val acc1 = wallet(1L)
        val acc2 = wallet(2L)

        // Orphaned debit-only transfer leg
        assertThrows(LedgerInvariantException::class.java) {
            LedgerInvariantChecker.verifySnapshot(
                listOf(acc1, acc2),
                listOf(
                    TransactionEntity(
                        id = 1L,
                        type = TransactionType.TRANSFER,
                        amountPaisa = 5_000L,
                        fromAccountId = 1L,
                        toAccountId = null,
                        transferId = "tr-orphan",
                        dateEpochMs = 1_000L
                    )
                )
            )
        }

        // Mismatched pair amounts
        assertThrows(LedgerInvariantException::class.java) {
            LedgerInvariantChecker.verifySnapshot(
                listOf(acc1, acc2),
                listOf(
                    TransactionEntity(
                        id = 1L,
                        type = TransactionType.TRANSFER,
                        amountPaisa = 5_000L,
                        fromAccountId = 1L,
                        transferId = "tr-mismatch",
                        dateEpochMs = 1_000L
                    ),
                    TransactionEntity(
                        id = 2L,
                        type = TransactionType.TRANSFER,
                        amountPaisa = 4_000L,
                        toAccountId = 2L,
                        transferId = "tr-mismatch",
                        dateEpochMs = 1_000L
                    )
                )
            )
        }

        // Self-transfer across paired legs
        assertThrows(LedgerInvariantException::class.java) {
            LedgerInvariantChecker.verifySnapshot(
                listOf(acc1, acc2),
                listOf(
                    TransactionEntity(
                        id = 1L,
                        type = TransactionType.TRANSFER,
                        amountPaisa = 5_000L,
                        fromAccountId = 1L,
                        transferId = "tr-self",
                        dateEpochMs = 1_000L
                    ),
                    TransactionEntity(
                        id = 2L,
                        type = TransactionType.TRANSFER,
                        amountPaisa = 5_000L,
                        toAccountId = 1L,
                        transferId = "tr-self",
                        dateEpochMs = 1_000L
                    )
                )
            )
        }
    }

    @Test
    fun verifySnapshot_enforcesOverdraftPolicyPerWallet() {
        val restricted = wallet(1L, openingPaisa = 5_000L, allowOverdraft = false)
        val expense = TransactionEntity(
            id = 1L,
            type = TransactionType.EXPENSE,
            amountPaisa = 10_000L,
            fromAccountId = 1L,
            dateEpochMs = 1_000L
        )
        assertThrows(LedgerInvariantException::class.java) {
            LedgerInvariantChecker.verifySnapshot(listOf(restricted), listOf(expense))
        }

        val overdraftAllowed = wallet(1L, openingPaisa = 5_000L, allowOverdraft = true)
        LedgerInvariantChecker.verifySnapshot(listOf(overdraftAllowed), listOf(expense))
    }

    @Test
    fun verifySnapshot_rejectsSettledDebtWithOutstandingAndBoundedInstallmentOrKameti() {
        val acc = wallet(1L)
        val unsettledMarkedSettled = DebtEntity(
            id = 1L,
            personName = "Sara",
            direction = DebtDirection.I_GAVE,
            originalPrincipalPaisa = 20_000L,
            dateEpochMs = 1_000L,
            status = DebtStatus.SETTLED
        )
        assertThrows(LedgerInvariantException::class.java) {
            LedgerInvariantChecker.verifySnapshot(
                accounts = listOf(acc),
                transactions = emptyList(),
                debts = listOf(unsettledMarkedSettled)
            )
        }

        val overpaidInstallment = KarzInstallmentEntity(
            id = 1L,
            debtId = 1L,
            number = 1,
            totalCount = 1,
            dueDateEpochDay = 20_000L,
            scheduledPaisa = 10_000L,
            paidPaisa = 12_000L,
            status = InstallmentStatus.PAID
        )
        assertThrows(LedgerInvariantException::class.java) {
            LedgerInvariantChecker.verifySnapshot(
                accounts = listOf(acc),
                transactions = emptyList(),
                installments = listOf(overpaidInstallment)
            )
        }

        val overpaidContribution = KametiContributionEntity(
            id = 1L,
            kametiId = 1L,
            installmentIndex = 1,
            dueDateEpochDay = 20_000L,
            expectedPaisa = 10_000L,
            paidPaisa = 15_000L,
            status = ContributionStatus.PAID
        )
        assertThrows(LedgerInvariantException::class.java) {
            LedgerInvariantChecker.verifySnapshot(
                accounts = listOf(acc),
                transactions = emptyList(),
                contributions = listOf(overpaidContribution)
            )
        }
    }
}
