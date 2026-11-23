package com.example.core.finance

import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.BudgetProgressItem
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.data.model.KametiCadence
import com.example.data.model.KametiEntity
import com.example.data.model.KametiStatus
import com.example.data.model.PendingRecurringItem
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringOccurrenceEntity
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionType
import com.example.data.repository.HisaabRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class FinancePolishEnginesTest {

    @Test
    fun netWorthCalculator_computesAssetsLiabilitiesOverdraftAndShares() {
        val cash = AccountEntity(id = 1L, name = "Cash Wallet", type = AccountType.CASH_WALLET, colorHex = "#4D7C5D")
        val bank = AccountEntity(id = 2L, name = "Bank", type = AccountType.BANK, colorHex = "#3A5A8C")
        val overdrawn = AccountEntity(id = 3L, name = "Card", type = AccountType.OTHER, colorHex = "#C24E3B")

        val accounts = listOf(
            AccountWithBalance(cash, 250_000L),
            AccountWithBalance(bank, 500_000L),
            AccountWithBalance(overdrawn, -10_000L)
        )

        val goals = listOf(
            HisaabRepository.SavingsGoalProgress(
                goal = SavingsGoalEntity(
                    id = 10L,
                    name = "Emergency",
                    targetPaisa = 200_000L,
                    createdAtEpochMs = 1_000L
                ),
                savedPaisa = 100_000L
            )
        )

        val receivableDebt = DebtWithDetails(
            debt = DebtEntity(
                id = 1L,
                personName = "Hamza",
                direction = DebtDirection.I_GAVE,
                originalPrincipalPaisa = 150_000L,
                status = DebtStatus.ACTIVE
            ),
            events = listOf(
                DebtEventEntity(
                    debtId = 1L,
                    type = DebtEventType.REPAYMENT,
                    amountPaisa = 50_000L
                )
            )
        )
        val payableDebt = DebtWithDetails(
            debt = DebtEntity(
                id = 2L,
                personName = "Zaid",
                direction = DebtDirection.I_TOOK,
                originalPrincipalPaisa = 80_000L,
                status = DebtStatus.ACTIVE
            )
        )
        val settledDebt = DebtWithDetails(
            debt = DebtEntity(
                id = 3L,
                personName = "Bilal",
                direction = DebtDirection.I_TOOK,
                originalPrincipalPaisa = 999_000L,
                status = DebtStatus.SETTLED
            )
        )

        val activeKameti = KametiEntity(
            id = 5L,
            name = "Office Pool",
            memberCount = 10,
            contributionPaisa = 50_000L,
            cadence = KametiCadence.MONTHLY,
            startDateEpochDay = 19_000L,
            totalInstallments = 10,
            myPayoutInstallment = 4,
            status = KametiStatus.ACTIVE
        )

        val snapshot = NetWorthCalculator.calculate(
            accounts = accounts,
            savingsGoals = goals,
            debts = listOf(receivableDebt, payableDebt, settledDebt),
            activeKametis = listOf(activeKameti)
        )

        assertEquals(740_000L, snapshot.liquidAssetsPaisa) // 250k + 500k - 10k
        assertEquals(100_000L, snapshot.savingsGoalsPaisa)
        assertEquals(100_000L, snapshot.receivablesPaisa) // 150k - 50k repaid
        assertEquals(80_000L, snapshot.payablesPaisa)
        assertEquals(50_000L, snapshot.activeCommitteesCommittedPaisa)
        assertEquals(950_000L, snapshot.totalAssetsPaisa) // 750k positive cash + 100k goals + 100k receivables
        assertEquals(90_000L, snapshot.totalLiabilitiesPaisa) // 80k payable + 10k overdraft
        assertEquals(860_000L, snapshot.netWorthPaisa)
        assertEquals(listOf(2L, 1L, 3L), snapshot.accountShares.map { it.accountId })
    }

    @Test
    fun billSplitter_equalSplitDistributesRemainderPaisaCleanly() {
        val participants = listOf(
            BillParticipantInput(id = 1L, name = "You", isSelf = true),
            BillParticipantInput(id = 2L, name = "Ali"),
            BillParticipantInput(id = 3L, name = "Sara")
        )

        val result = BillSplitterCalculator.compute(
            totalPaisa = 1_000L, // Rs 10.00 / 3 = 334, 333, 333
            mode = SplitMode.EQUAL,
            participants = participants
        )

        assertTrue(result.isValid)
        assertEquals(0L, result.unallocatedPaisa)
        assertEquals(listOf(334L, 333L, 333L), result.shares.map { it.sharePaisa })
        assertEquals(1_000L, result.shares.sumOf { it.sharePaisa })
        assertTrue(result.shares.first().markPaidAlready)
        assertFalse(result.shares[1].markPaidAlready)
    }

    @Test
    fun billSplitter_customAndValidationRejectInvalidInputs() {
        val zeroTotal = BillSplitterCalculator.compute(
            totalPaisa = 0L,
            mode = SplitMode.EQUAL,
            participants = listOf(
                BillParticipantInput(1L, "You", isSelf = true),
                BillParticipantInput(2L, "Ali")
            )
        )
        assertFalse(zeroTotal.isValid)
        assertNotNull(zeroTotal.totalError)

        val duplicateNames = BillSplitterCalculator.compute(
            totalPaisa = 10_000L,
            mode = SplitMode.EQUAL,
            participants = listOf(
                BillParticipantInput(1L, "Ali", isSelf = true),
                BillParticipantInput(2L, " ali ")
            )
        )
        assertFalse(duplicateNames.isValid)
        assertNotNull(duplicateNames.participantsError)

        val customMismatch = BillSplitterCalculator.compute(
            totalPaisa = 10_000L,
            mode = SplitMode.CUSTOM,
            participants = listOf(
                BillParticipantInput(1L, "You", isSelf = true, customAmountPaisa = 6_000L),
                BillParticipantInput(2L, "Ali", customAmountPaisa = 3_000L)
            )
        )
        assertFalse(customMismatch.isValid)
        assertEquals(1_000L, customMismatch.unallocatedPaisa)

        val customValid = BillSplitterCalculator.compute(
            totalPaisa = 10_000L,
            mode = SplitMode.CUSTOM,
            participants = listOf(
                BillParticipantInput(1L, "You", isSelf = true, customAmountPaisa = 6_000L),
                BillParticipantInput(2L, "Ali", customAmountPaisa = 4_000L, markPaidAlready = true)
            )
        )
        assertTrue(customValid.isValid)
        assertEquals(0L, customValid.unallocatedPaisa)
        assertTrue(customValid.shares[1].markPaidAlready)
    }

    @Test
    fun smartAlertEngine_prioritizesUrgentOverWarningAndInfo() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 5, 10)
        val overdueEpoch = today.minusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
        val dueSoonEpoch = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val debts = listOf(
            DebtWithDetails(
                debt = DebtEntity(
                    id = 1L,
                    personName = "Tariq",
                    direction = DebtDirection.I_GAVE,
                    originalPrincipalPaisa = 100_000L,
                    dueDateEpochMs = dueSoonEpoch,
                    status = DebtStatus.ACTIVE
                )
            ),
            DebtWithDetails(
                debt = DebtEntity(
                    id = 2L,
                    personName = "Sana",
                    direction = DebtDirection.I_TOOK,
                    originalPrincipalPaisa = 50_000L,
                    dueDateEpochMs = overdueEpoch,
                    status = DebtStatus.ACTIVE
                )
            )
        )

        val pendingRecurring = listOf(
            PendingRecurringItem(
                occurrence = RecurringOccurrenceEntity(
                    id = 1L,
                    ruleId = 1L,
                    occurrenceDateEpochMs = today.atStartOfDay(zone).toInstant().toEpochMilli()
                ),
                rule = RecurringRuleEntity(
                    id = 1L,
                    title = "Internet",
                    type = TransactionType.EXPENSE,
                    amountPaisa = 350_000L,
                    accountId = 1L,
                    categoryId = 1L,
                    frequency = RecurringFrequency.MONTHLY,
                    startDateEpochMs = 1_000L,
                    nextDueEpochMs = 1_000L
                ),
                categoryName = "Bills",
                categoryIconKey = "receipt",
                accountName = "Bank"
            )
        )

        val budgets = listOf(
            BudgetProgressItem(
                category = CategoryEntity(
                    id = 1L,
                    name = "Dining",
                    type = CategoryType.EXPENSE,
                    iconKey = "restaurant",
                    colorHex = "#E07A5F",
                    monthlyLimitPaisa = 100_000L
                ),
                spentPaisa = 120_000L,
                limitPaisa = 100_000L
            )
        )

        val goals = listOf(
            HisaabRepository.SavingsGoalProgress(
                goal = SavingsGoalEntity(
                    id = 4L,
                    name = "Laptop",
                    targetPaisa = 500_000L,
                    createdAtEpochMs = 1_000L
                ),
                savedPaisa = 500_000L
            )
        )

        val alerts = SmartAlertEngine.evaluate(
            debts = debts,
            pendingRecurring = pendingRecurring,
            budgets = budgets,
            goals = goals,
            today = today,
            zoneId = zone
        )

        assertEquals(5, alerts.size)
        assertEquals(SmartAlertSeverity.URGENT, alerts[0].severity)
        assertEquals(SmartAlertSeverity.URGENT, alerts[1].severity)
        assertEquals(SmartAlertSeverity.WARNING, alerts[2].severity)
        assertEquals(SmartAlertSeverity.WARNING, alerts[3].severity)
        assertEquals(SmartAlertSeverity.INFO, alerts[4].severity)
        assertTrue(alerts.any { it.id == "debt_overdue_2" && it.target == SmartAlertTarget.DEBT_DETAIL && it.targetId == 2L })
        assertTrue(alerts.any { it.id == "goal_done_4" && it.target == SmartAlertTarget.GOALS })
    }

    @Test
    fun smartAlertEngine_emitsCommitteeAndSpendingSurgeAlerts() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 5, 15)

        val activePool = KametiEntity(
            id = 7L,
            name = "Family Committee",
            memberCount = 10,
            contributionPaisa = 20_000_00L,
            cadence = KametiCadence.MONTHLY,
            startDateEpochDay = 20_000L,
            totalInstallments = 10,
            myPayoutInstallment = 3,
            status = KametiStatus.ACTIVE,
            archived = false
        )
        val archivedPool = activePool.copy(id = 8L, name = "Old Pool", archived = true)

        val txs = listOf(
            com.example.data.model.TransactionItem(
                transaction = com.example.data.model.TransactionEntity(
                    id = 1L,
                    type = TransactionType.EXPENSE,
                    amountPaisa = 10_000_00L,
                    note = "Last month groceries",
                    dateEpochMs = LocalDate.of(2026, 4, 10).atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000L
                ),
                categoryName = "Groceries",
                categoryIconKey = "cart",
                categoryColorHex = "#165B40",
                fromAccountName = "Cash",
                toAccountName = null
            ),
            com.example.data.model.TransactionItem(
                transaction = com.example.data.model.TransactionEntity(
                    id = 2L,
                    type = TransactionType.EXPENSE,
                    amountPaisa = 15_000_00L,
                    note = "May groceries (+50%)",
                    dateEpochMs = LocalDate.of(2026, 5, 10).atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000L
                ),
                categoryName = "Groceries",
                categoryIconKey = "cart",
                categoryColorHex = "#165B40",
                fromAccountName = "Cash",
                toAccountName = null
            )
        )

        val alerts = SmartAlertEngine.evaluate(
            debts = emptyList(),
            pendingRecurring = emptyList(),
            budgets = emptyList(),
            goals = emptyList(),
            today = today,
            zoneId = zone,
            kametis = listOf(activePool, archivedPool),
            transactions = txs
        )

        val surgeAlert = alerts.firstOrNull { it.target == SmartAlertTarget.INSIGHTS }
        assertNotNull(surgeAlert)
        assertEquals(SmartAlertSeverity.WARNING, surgeAlert!!.severity)
        assertTrue(surgeAlert.title.contains("50%"))

        val kametiAlert = alerts.firstOrNull { it.target == SmartAlertTarget.KAMETI }
        assertNotNull(kametiAlert)
        assertTrue(kametiAlert!!.title.contains("1 active committee pool"))
        assertTrue(kametiAlert.subtitle.contains("Family Committee"))
    }

    @Test
    fun smartAlertEngine_emitsBackupFreshnessAlertsOnlyWhenEligible() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 6, 15)
        val todayEpoch = today.atStartOfDay(zone).toInstant().toEpochMilli()

        fun sampleTx(id: Long, voided: Boolean = false) = com.example.data.model.TransactionItem(
            transaction = com.example.data.model.TransactionEntity(
                id = id,
                type = TransactionType.EXPENSE,
                amountPaisa = 50_000L,
                note = "Entry $id",
                dateEpochMs = todayEpoch,
                voidedAtEpochMs = if (voided) todayEpoch else null
            ),
            categoryName = "Groceries",
            categoryIconKey = "cart",
            categoryColorHex = "#165B40",
            fromAccountName = "Cash",
            toAccountName = null
        )

        val nineActivePlusTwoVoided = (1L..9L).map { sampleTx(it) } + (10L..11L).map { sampleTx(it, voided = true) }
        val belowThreshold = SmartAlertEngine.evaluate(
            debts = emptyList(),
            pendingRecurring = emptyList(),
            budgets = emptyList(),
            goals = emptyList(),
            today = today,
            zoneId = zone,
            transactions = nineActivePlusTwoVoided,
            lastBackupEpochMs = null,
            includeBackupCheck = true
        )
        assertFalse(belowThreshold.any { it.target == SmartAlertTarget.SETTINGS })

        val tenActive = (1L..10L).map { sampleTx(it) }
        val missingBackupAlerts = SmartAlertEngine.evaluate(
            debts = emptyList(),
            pendingRecurring = emptyList(),
            budgets = emptyList(),
            goals = emptyList(),
            today = today,
            zoneId = zone,
            transactions = tenActive,
            lastBackupEpochMs = null,
            includeBackupCheck = true
        )
        val missingAlert = missingBackupAlerts.firstOrNull { it.target == SmartAlertTarget.SETTINGS }
        assertNotNull(missingAlert)
        assertEquals("backup_missing", missingAlert!!.id)

        val staleEpoch = today.minusDays(35).atStartOfDay(zone).toInstant().toEpochMilli()
        val staleBackupAlerts = SmartAlertEngine.evaluate(
            debts = emptyList(),
            pendingRecurring = emptyList(),
            budgets = emptyList(),
            goals = emptyList(),
            today = today,
            zoneId = zone,
            transactions = tenActive,
            lastBackupEpochMs = staleEpoch,
            includeBackupCheck = true
        )
        val staleAlert = staleBackupAlerts.firstOrNull { it.target == SmartAlertTarget.SETTINGS }
        assertNotNull(staleAlert)
        assertEquals("backup_stale_1", staleAlert!!.id)

        val freshEpoch = today.minusDays(5).atStartOfDay(zone).toInstant().toEpochMilli()
        val freshBackupAlerts = SmartAlertEngine.evaluate(
            debts = emptyList(),
            pendingRecurring = emptyList(),
            budgets = emptyList(),
            goals = emptyList(),
            today = today,
            zoneId = zone,
            transactions = tenActive,
            lastBackupEpochMs = freshEpoch,
            includeBackupCheck = true
        )
        assertFalse(freshBackupAlerts.any { it.target == SmartAlertTarget.SETTINGS })
    }
}
