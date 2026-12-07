package com.example.core.finance

import com.example.core.export.StatementExporter
import com.example.core.zakat.ZakatProgressCalculator
import com.example.data.database.CategorySpentRecord
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.BudgetProgressItem
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.data.model.CharityStatus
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
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.model.ZakatCalculationEntity
import com.example.data.repository.HisaabRepository
import com.example.widget.WidgetData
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

        // 1. Virtual goal allocation (no #savings-jar deduction transaction): must NOT be double-counted on top of wallet cash
        val virtualSnapshot = NetWorthCalculator.calculate(
            accounts = accounts,
            savingsGoals = goals,
            debts = listOf(receivableDebt, payableDebt, settledDebt),
            activeKametis = listOf(activeKameti)
        )

        assertEquals(740_000L, virtualSnapshot.liquidAssetsPaisa) // 250k + 500k - 10k
        assertEquals(100_000L, virtualSnapshot.savingsGoalsPaisa)
        assertEquals(100_000L, virtualSnapshot.virtualSavingsGoalsPaisa)
        assertEquals(0L, virtualSnapshot.deductedSavingsGoalsPaisa)
        assertEquals(100_000L, virtualSnapshot.receivablesPaisa) // 150k - 50k repaid
        assertEquals(80_000L, virtualSnapshot.payablesPaisa)
        assertEquals(50_000L, virtualSnapshot.activeCommitteesCommittedPaisa)
        assertEquals(850_000L, virtualSnapshot.totalAssetsPaisa) // 750k positive cash + 100k receivables (virtual goal inside cash)
        assertEquals(90_000L, virtualSnapshot.totalLiabilitiesPaisa) // 80k payable + 10k overdraft
        assertEquals(760_000L, virtualSnapshot.netWorthPaisa)
        assertEquals(listOf(2L, 1L, 3L), virtualSnapshot.accountShares.map { it.accountId })

        // 2. Wallet-deducted goal (#savings-jar): already subtracted from wallets, so included once in totalAssetsPaisa
        val deductedSnapshot = NetWorthCalculator.calculate(
            accounts = accounts,
            savingsGoals = goals,
            debts = listOf(receivableDebt, payableDebt, settledDebt),
            activeKametis = listOf(activeKameti),
            deductedGoalsPaisa = 100_000L
        )
        assertEquals(0L, deductedSnapshot.virtualSavingsGoalsPaisa)
        assertEquals(100_000L, deductedSnapshot.deductedSavingsGoalsPaisa)
        assertEquals(950_000L, deductedSnapshot.totalAssetsPaisa)
        assertEquals(860_000L, deductedSnapshot.netWorthPaisa)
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

    @Test
    fun statementExporter_filtersByCustomRangeAndWalletScope() {
        val cash = AccountWithBalance(
            AccountEntity(id = 1L, name = "Cash Wallet", type = AccountType.CASH_WALLET, colorHex = "#4D7C5D"),
            10_000L
        )
        val bank = AccountWithBalance(
            AccountEntity(id = 2L, name = "Meezan Bank", type = AccountType.BANK, colorHex = "#3A5A8C"),
            50_000L
        )

        val items = listOf(
            TransactionItem(
                transaction = TransactionEntity(
                    id = 1L,
                    type = TransactionType.EXPENSE,
                    amountPaisa = 5_000L,
                    fromAccountId = 1L,
                    dateEpochMs = 1_000L
                ),
                categoryName = "Groceries",
                categoryIconKey = "cart",
                categoryColorHex = "#165B40",
                fromAccountName = "Cash Wallet",
                toAccountName = null
            ),
            TransactionItem(
                transaction = TransactionEntity(
                    id = 2L,
                    type = TransactionType.TRANSFER,
                    amountPaisa = 20_000L,
                    fromAccountId = 1L,
                    toAccountId = 2L,
                    dateEpochMs = 2_500L
                ),
                categoryName = null,
                categoryIconKey = null,
                categoryColorHex = null,
                fromAccountName = "Cash Wallet",
                toAccountName = "Meezan Bank"
            ),
            TransactionItem(
                transaction = TransactionEntity(
                    id = 3L,
                    type = TransactionType.INCOME,
                    amountPaisa = 80_000L,
                    toAccountId = 2L,
                    dateEpochMs = 5_000L
                ),
                categoryName = "Salary",
                categoryIconKey = "wallet",
                categoryColorHex = "#1B8054",
                fromAccountName = null,
                toAccountName = "Meezan Bank"
            )
        )

        val bankInRange = StatementExporter.filterTransactions(
            transactions = items,
            startEpochMs = 2_000L,
            endEpochMs = 4_000L,
            accountId = 2L
        )
        assertEquals(listOf(2L), bankInRange.map { it.transaction.id })

        val scoped = StatementExporter.scopeAccounts(listOf(cash, bank), accountId = 2L)
        assertEquals(listOf(2L), scoped.map { it.account.id })
        assertEquals("This Month · Meezan Bank", StatementExporter.buildPeriodLabel("This Month", "Meezan Bank"))
        assertEquals("This Month", StatementExporter.buildPeriodLabel("This Month", null))
    }

    @Test
    fun widgetData_selectTopBudgetPace_picksHighestUtilizationAndOverLimit() {
        val categories = listOf(
            CategoryEntity(id = 1L, name = "Food", type = CategoryType.EXPENSE, iconKey = "food", colorHex = "#111111", monthlyLimitPaisa = null),
            CategoryEntity(id = 2L, name = "Groceries", type = CategoryType.EXPENSE, iconKey = "cart", colorHex = "#222222", monthlyLimitPaisa = 100_000L),
            CategoryEntity(id = 3L, name = "Fuel", type = CategoryType.EXPENSE, iconKey = "car", colorHex = "#333333", monthlyLimitPaisa = 50_000L)
        )
        val spendings = listOf(
            CategorySpentRecord(categoryId = 1L, spentPaisa = 900_000L),
            CategorySpentRecord(categoryId = 2L, spentPaisa = 64_000L),
            CategorySpentRecord(categoryId = 3L, spentPaisa = 55_000L)
        )

        val pace = WidgetData.selectTopBudgetPace(categories, spendings)
        assertNotNull(pace)
        assertEquals("Fuel", pace!!.categoryName)
        assertEquals(110, pace.percent)
        assertTrue(pace.isOverLimit)
    }

    @Test
    fun zakatProgressCalculator_tracksObligationPaidRemainingAndLinks() {
        val zone = ZoneOffset.UTC
        val calcDate = LocalDate.of(2026, 3, 1)
        val calcEpochMs = calcDate.atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000L

        val oldCalc = ZakatCalculationEntity(
            id = 1L,
            createdAtEpochMs = calcEpochMs - 86_400_000L * 365L,
            label = "Zakat 2025",
            standard = "SILVER",
            weightMgUsed = 612_360L,
            ratePerGramPaisa = 25_000L,
            rateEnteredDateEpochDay = calcDate.minusYears(1).toEpochDay(),
            nisabThresholdPaisa = 15_309_000L,
            eligibleWealthPaisa = 20_000_000L,
            zakatPayablePaisa = 500_000L,
            nisabReached = true,
            hawlConfirmedByUser = true,
            assumptionsJson = "{}"
        )
        val latestCalc = oldCalc.copy(
            id = 2L,
            createdAtEpochMs = calcEpochMs,
            label = "Zakat 2026",
            zakatPayablePaisa = 1_000_000L // Rs. 10,000
        )

        val records = listOf(
            // Unlinked Zakat paid before latest calc should not count toward latest obligation
            CharityRecordEntity(
                id = 1L,
                category = CharityCategory.ZAKAT,
                amountPaisa = 500_000L,
                status = CharityStatus.PAID,
                paidDateEpochDay = calcDate.minusDays(10).toEpochDay()
            ),
            // Unlinked Zakat paid on/after latest calc counts
            CharityRecordEntity(
                id = 2L,
                category = CharityCategory.ZAKAT,
                amountPaisa = 400_000L,
                status = CharityStatus.PAID,
                paidDateEpochDay = calcDate.plusDays(2).toEpochDay()
            ),
            // Explicitly linked Zakat payment counts even if date precedes snapshot
            CharityRecordEntity(
                id = 3L,
                category = CharityCategory.ZAKAT,
                amountPaisa = 250_000L,
                status = CharityStatus.PAID,
                paidDateEpochDay = calcDate.minusDays(1).toEpochDay(),
                zakatCalculationId = 2L
            ),
            // Sadqah and Planned Zakat should NOT reduce Zakat obligation
            CharityRecordEntity(
                id = 4L,
                category = CharityCategory.SADQAH,
                amountPaisa = 300_000L,
                status = CharityStatus.PAID,
                paidDateEpochDay = calcDate.plusDays(3).toEpochDay()
            ),
            CharityRecordEntity(
                id = 5L,
                category = CharityCategory.ZAKAT,
                amountPaisa = 350_000L,
                status = CharityStatus.PLANNED,
                plannedDateEpochDay = calcDate.plusDays(5).toEpochDay(),
                zakatCalculationId = 2L
            )
        )

        val progress = ZakatProgressCalculator.calculate(listOf(oldCalc, latestCalc), records, zone)
        assertEquals(2L, progress.latestCalculation?.id)
        assertEquals(1_000_000L, progress.obligationPaisa)
        assertEquals(650_000L, progress.paidPaisa)
        assertEquals(350_000L, progress.remainingPaisa)
        assertEquals(0.65f, progress.progressFraction, 0.001f)
        assertFalse(progress.isFulfilled)

        val fulfilled = ZakatProgressCalculator.calculate(
            listOf(latestCalc),
            records + CharityRecordEntity(
                id = 6L,
                category = CharityCategory.ZAKAT,
                amountPaisa = 500_000L,
                status = CharityStatus.PAID,
                zakatCalculationId = 2L
            ),
            zone
        )
        assertEquals(0L, fulfilled.remainingPaisa)
        assertEquals(1f, fulfilled.progressFraction, 0.001f)
        assertTrue(fulfilled.isFulfilled)
    }

    @Test
    fun spendingInsightsCalculator_supportsSixMonthsThisYearAndWalletFilter() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 8, 15)

        fun tx(
            id: Long,
            type: TransactionType,
            amountPaisa: Long,
            date: LocalDate,
            fromAccId: Long? = null,
            toAccId: Long? = null,
            fromName: String? = null,
            toName: String? = null
        ) = TransactionItem(
            transaction = TransactionEntity(
                id = id,
                type = type,
                amountPaisa = amountPaisa,
                fromAccountId = fromAccId,
                toAccountId = toAccId,
                note = "Tx $id",
                dateEpochMs = date.atStartOfDay(zone).toInstant().toEpochMilli() + 3_600_000L
            ),
            categoryName = if (type == TransactionType.INCOME) "Salary" else "Groceries",
            categoryIconKey = "cart",
            categoryColorHex = "#165B40",
            fromAccountName = fromName,
            toAccountName = toName
        )

        val items = listOf(
            tx(1L, TransactionType.INCOME, 100_000L, LocalDate.of(2026, 2, 10), toAccId = 1L, toName = "Bank"),
            tx(2L, TransactionType.EXPENSE, 20_000L, LocalDate.of(2026, 3, 12), fromAccId = 1L, fromName = "Bank"),
            tx(3L, TransactionType.EXPENSE, 15_000L, LocalDate.of(2026, 5, 14), fromAccId = 2L, fromName = "Cash"),
            tx(4L, TransactionType.EXPENSE, 30_000L, LocalDate.of(2026, 8, 5), fromAccId = 1L, fromName = "Bank"),
            tx(5L, TransactionType.TRANSFER, 50_000L, LocalDate.of(2026, 8, 6), fromAccId = 1L, toAccId = 2L, fromName = "Bank", toName = "Cash")
        )

        val sixMonthsAll = SpendingInsightsCalculator.calculate(items, SpendingPeriod.SIX_MONTHS, zone, today)
        assertEquals(6, sixMonthsAll.weeklyBuckets.size)
        assertEquals(listOf("Mar", "Apr", "May", "Jun", "Jul", "Aug"), sixMonthsAll.weeklyBuckets.map { it.label })
        assertEquals(65_000L, sixMonthsAll.expensePaisa)

        val ytdBankOnly = SpendingInsightsCalculator.calculate(items, SpendingPeriod.THIS_YEAR, zone, today, accountId = 1L)
        assertEquals(100_000L, ytdBankOnly.incomePaisa)
        assertEquals(50_000L, ytdBankOnly.expensePaisa) // Excludes Cash expense and Transfer
        assertEquals(listOf("J-F", "M-A", "M-J", "J-A"), ytdBankOnly.weeklyBuckets.map { it.label })
        assertEquals(100_000L, ytdBankOnly.weeklyBuckets[0].incomePaisa)
        assertEquals(20_000L, ytdBankOnly.weeklyBuckets[1].expensePaisa)
        assertEquals(30_000L, ytdBankOnly.weeklyBuckets[3].expensePaisa)
    }

    @Test
    fun transactionTagCodec_appendsBatchTagWithoutDuplication() {
        val parsed = TransactionTagCodec.parse("Bought fruits #groceries")
        val appended = TransactionTagCodec.encode(parsed.cleanNote, parsed.tags + "#Ramadan ")
        assertEquals("Bought fruits #groceries #ramadan", appended)

        val parsedExisting = TransactionTagCodec.parse("Bought fruits #ramadan")
        val deduplicated = TransactionTagCodec.encode(parsedExisting.cleanNote, parsedExisting.tags + "RAMADAN")
        assertEquals("Bought fruits #ramadan", deduplicated)
    }
}
