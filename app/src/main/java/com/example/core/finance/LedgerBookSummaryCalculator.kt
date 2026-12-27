package com.example.core.finance

import com.example.data.model.LedgerBookEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType

/**
 * Per-book current-cycle P&L summary shown inside the Ledger Book Manager.
 */
data class LedgerBookCycleSummary(
    val bookId: Long,
    val incomePaisa: Long,
    val expensePaisa: Long,
    val netPaisa: Long,
    val transactionCount: Int
)

object LedgerBookSummaryCalculator {

    fun summarizeByBook(
        books: List<LedgerBookEntity>,
        transactions: List<TransactionEntity>,
        cycleStartEpochMs: Long,
        cycleEndEpochMs: Long
    ): Map<Long, LedgerBookCycleSummary> {
        val grouped = transactions
            .filter { tx ->
                tx.voidedAtEpochMs == null &&
                    tx.dateEpochMs in cycleStartEpochMs..cycleEndEpochMs &&
                    (tx.type == TransactionType.INCOME || tx.type == TransactionType.EXPENSE)
            }
            .groupBy { it.ledgerId }

        return books.associate { book ->
            val list = grouped[book.id].orEmpty()
            val income = list.filter { it.type == TransactionType.INCOME }.sumOf { it.amountPaisa }
            val expense = list.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaisa }
            book.id to LedgerBookCycleSummary(
                bookId = book.id,
                incomePaisa = income,
                expensePaisa = expense,
                netPaisa = income - expense,
                transactionCount = list.size
            )
        }
    }
}
