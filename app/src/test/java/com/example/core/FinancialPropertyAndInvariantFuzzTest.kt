package com.example.core

import com.example.core.accounting.LedgerInvariantChecker
import com.example.core.accounting.LedgerInvariantException
import com.example.core.finance.BillParticipantInput
import com.example.core.finance.BillSplitterCalculator
import com.example.core.finance.FinancialCalculators
import com.example.core.finance.SplitMode
import com.example.core.money.AmountParseResult
import com.example.core.money.Money
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FinancialPropertyAndInvariantFuzzTest {

    @Test
    fun moneyAndPkrFormatter_roundTripSignAndUrduDigitProperties_150cases() {
        val rng = Random(20261218L)
        repeat(150) { idx ->
            val paisa = when (idx) {
                0 -> 0L
                1 -> 1L
                2 -> 99L
                3 -> 100L
                4 -> 999_999_999_99L
                else -> rng.nextLong(0L, 50_000_000_00L)
            }
            val dec = PkrFormatter.toDecimalString(paisa)
            val parsed = PkrFormatter.parsePaisa(dec)
            assertEquals("Round-trip decimal failed for paisa=$paisa dec=$dec", paisa, parsed)

            val formattedPos = PkrFormatter.format(paisa)
            val formattedNeg = if (paisa > 0L) PkrFormatter.format(-paisa) else formattedPos
            if (paisa > 0L) {
                assertEquals("-$formattedPos", formattedNeg)
            }

            // Convert ASCII digits to Urdu/Eastern Arabic-Indic digits (\u06F0..\u06F9)
            val urduDec = dec.map { ch ->
                if (ch in '0'..'9') ('\u06F0'.code + (ch - '0')).toChar() else ch
            }.joinToString("")
            val parsedUrdu = PkrFormatter.parsePaisa(urduDec)
            assertEquals("Urdu digit round-trip failed for $urduDec", paisa, parsedUrdu)

            // Reject 3 decimal digits strictly
            val invalidThreeDecimals = "$dec.123".let {
                if (dec.contains('.')) "${dec}9" else "${dec}.123"
            }
            assertTrue(
                "Must reject >2 decimal places: $invalidThreeDecimals",
                Money.parse(invalidThreeDecimals, allowZero = true) is AmountParseResult.Failure
            )
        }
    }

    @Test
    fun billAndInstallmentSplitters_conserveTotalPaisaAcrossSeededInputs_120cases() {
        val rng = Random(20261219L)
        repeat(120) {
            val totalPaisa = rng.nextLong(2L, 25_000_000L)
            val peopleCount = rng.nextInt(2, 16)
            val participants = (1..peopleCount).map { idx ->
                BillParticipantInput(
                    id = idx.toLong(),
                    name = if (idx == 1) "You" else "Friend $idx",
                    isSelf = idx == 1
                )
            }
            val billResult = BillSplitterCalculator.compute(totalPaisa, SplitMode.EQUAL, participants)
            assertTrue("Valid split failed for total=$totalPaisa people=$peopleCount", billResult.isValid)
            assertEquals(0L, billResult.unallocatedPaisa)
            assertEquals(totalPaisa, billResult.shares.sumOf { it.sharePaisa })
            val minShare = billResult.shares.minOf { it.sharePaisa }
            val maxShare = billResult.shares.maxOf { it.sharePaisa }
            assertTrue("Equal split spread exceeded 1 paisa: $minShare..$maxShare", maxShare - minShare <= 1L)

            val months = rng.nextInt(1, 13)
            val downPayment = rng.nextLong(0L, totalPaisa - 1L)
            val plan = FinancialCalculators.calculateInstallmentPlan(
                totalAmountPaisa = totalPaisa,
                downPaymentPaisa = downPayment,
                months = months,
                markupPercent = 0f
            )
            assertEquals(null, plan.error)
            assertEquals(totalPaisa - downPayment, plan.schedulePreview.sumOf { it.amountPaisa })
            assertEquals(0L, plan.schedulePreview.last().remainingAfterPaisa)
            val minInst = plan.schedulePreview.minOf { it.amountPaisa }
            val maxInst = plan.schedulePreview.maxOf { it.amountPaisa }
            assertTrue("Installment spread exceeded 1 paisa: $minInst..$maxInst", maxInst - minInst <= 1L)
        }
    }

    @Test
    fun ledgerInvariantChecker_randomizedTransactionDagFuzz_120sequences() {
        val rng = Random(20261220L)
        repeat(120) { seqIdx ->
            val accounts = listOf(
                AccountEntity(id = 1L, name = "Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = rng.nextLong(10_000L, 500_000L), allowOverdraft = false, colorHex = "#176B4B"),
                AccountEntity(id = 2L, name = "Bank", type = AccountType.BANK, openingBalancePaisa = rng.nextLong(50_000L, 800_000L), allowOverdraft = false, colorHex = "#2764C7"),
                AccountEntity(id = 3L, name = "Credit", type = AccountType.OTHER, openingBalancePaisa = 0L, allowOverdraft = true, colorHex = "#9E3F2A")
            )
            val balances = accounts.associate { it.id to it.openingBalancePaisa }.toMutableMap()
            val txs = mutableListOf<TransactionEntity>()
            var nextTxId = 1L
            var xferCounter = 1

            val steps = rng.nextInt(15, 31)
            repeat(steps) { step ->
                when (rng.nextInt(5)) {
                    0 -> { // INCOME to random account
                        val toAcc = accounts[rng.nextInt(accounts.size)]
                        val amt = rng.nextLong(100L, 150_000L)
                        txs.add(
                            TransactionEntity(
                                id = nextTxId++,
                                type = TransactionType.INCOME,
                                amountPaisa = amt,
                                toAccountId = toAcc.id,
                                note = "fuzz income $seqIdx-$step",
                                dateEpochMs = 1_700_000_000_000L + step
                            )
                        )
                        balances[toAcc.id] = balances[toAcc.id]!! + amt
                    }
                    1 -> { // EXPENSE respecting allowOverdraft
                        val fromAcc = accounts[rng.nextInt(accounts.size)]
                        val cur = balances[fromAcc.id]!!
                        if (fromAcc.allowOverdraft || cur >= 100L) {
                            val maxAmt = if (fromAcc.allowOverdraft) 100_000L else cur
                            val amt = rng.nextLong(1L, maxAmt + 1L)
                            txs.add(
                                TransactionEntity(
                                    id = nextTxId++,
                                    type = TransactionType.EXPENSE,
                                    amountPaisa = amt,
                                    fromAccountId = fromAcc.id,
                                    note = "fuzz expense $seqIdx-$step",
                                    dateEpochMs = 1_700_000_000_000L + step
                                )
                            )
                            balances[fromAcc.id] = cur - amt
                        }
                    }
                    2 -> { // Paired TRANSFER between distinct accounts
                        val fromAcc = accounts[rng.nextInt(accounts.size)]
                        val toAcc = accounts.filter { it.id != fromAcc.id }[rng.nextInt(accounts.size - 1)]
                        val cur = balances[fromAcc.id]!!
                        if (fromAcc.allowOverdraft || cur >= 100L) {
                            val maxAmt = if (fromAcc.allowOverdraft) 80_000L else cur
                            val amt = rng.nextLong(1L, maxAmt + 1L)
                            val xferId = "fuzz-xfer-${xferCounter++}"
                            txs.add(
                                TransactionEntity(
                                    id = nextTxId++,
                                    type = TransactionType.TRANSFER,
                                    amountPaisa = amt,
                                    fromAccountId = fromAcc.id,
                                    note = "Transfer out",
                                    transferId = xferId,
                                    dateEpochMs = 1_700_000_000_000L + step
                                )
                            )
                            txs.add(
                                TransactionEntity(
                                    id = nextTxId++,
                                    type = TransactionType.TRANSFER,
                                    amountPaisa = amt,
                                    toAccountId = toAcc.id,
                                    note = "Transfer in",
                                    transferId = xferId,
                                    dateEpochMs = 1_700_000_000_000L + step
                                )
                            )
                            balances[fromAcc.id] = cur - amt
                            balances[toAcc.id] = balances[toAcc.id]!! + amt
                        }
                    }
                    3 -> { // Void an active paired transfer if safe
                        val transferGroups = txs.filter { it.type == TransactionType.TRANSFER && it.voidedAtEpochMs == null && it.transferId != null }
                            .groupBy { it.transferId!! }
                        val candidate = transferGroups.values.firstOrNull { legs ->
                            val creditLeg = legs.firstOrNull { it.toAccountId != null }
                            val destAcc = creditLeg?.toAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
                            creditLeg != null && destAcc != null &&
                                (destAcc.allowOverdraft || (balances[destAcc.id]!! - creditLeg.amountPaisa) >= 0L)
                        }
                        if (candidate != null) {
                            val debitLeg = candidate.first { it.fromAccountId != null }
                            val creditLeg = candidate.first { it.toAccountId != null }
                            val now = 1_700_000_999_000L
                            txs.replaceAll { tx ->
                                if (tx.transferId == debitLeg.transferId) tx.copy(voidedAtEpochMs = now) else tx
                            }
                            balances[debitLeg.fromAccountId!!] = balances[debitLeg.fromAccountId!!]!! + debitLeg.amountPaisa
                            balances[creditLeg.toAccountId!!] = balances[creditLeg.toAccountId!!]!! - creditLeg.amountPaisa
                        }
                    }
                    4 -> { // Credit wallet overdraft expense check + invariant negative-balance rejection check
                        val strictCashBal = balances[1L]!!
                        val illegalOverdraft = TransactionEntity(
                            id = 999_999L,
                            type = TransactionType.EXPENSE,
                            amountPaisa = strictCashBal + 1L,
                            fromAccountId = 1L,
                            note = "Illegal overdraft",
                            dateEpochMs = 1_700_000_000_000L
                        )
                        var rejectedOverdraft = false
                        try {
                            LedgerInvariantChecker.verifySnapshot(
                                accounts = accounts,
                                transactions = txs + illegalOverdraft,
                                enforceNonNegativeBalances = true
                            )
                        } catch (_: LedgerInvariantException) {
                            rejectedOverdraft = true
                        }
                        assertTrue("Strict wallet overdraft must throw LedgerInvariantException", rejectedOverdraft)
                    }
                }

                // Every valid sequence state MUST pass all LedgerInvariantChecker rules
                LedgerInvariantChecker.verifySnapshot(
                    accounts = accounts,
                    transactions = txs,
                    enforceNonNegativeBalances = true
                )
            }

            // Verify orphaned single-leg transfer is always rejected
            val badOrphanTransfer = TransactionEntity(
                id = 888_888L,
                type = TransactionType.TRANSFER,
                amountPaisa = 500L,
                fromAccountId = 3L,
                transferId = "broken-orphan",
                dateEpochMs = 1_700_000_000_000L
            )
            var rejectedOrphan = false
            try {
                LedgerInvariantChecker.verifySnapshot(
                    accounts = accounts,
                    transactions = txs + badOrphanTransfer,
                    enforceNonNegativeBalances = true
                )
            } catch (_: LedgerInvariantException) {
                rejectedOrphan = true
            }
            assertTrue("Orphaned transfer leg must throw LedgerInvariantException", rejectedOrphan)
        }
    }
}
