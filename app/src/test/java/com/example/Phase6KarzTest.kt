package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.finance.KarzCalculator
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import com.example.data.model.KarzSummary
import com.example.data.repository.HisaabRepository
import com.example.ui.screens.DebtDetailScreen
import com.example.ui.screens.KarzScreen
import com.example.ui.theme.HisaabTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase6KarzTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: HisaabDatabase
    private lateinit var dao: HisaabDao
    private lateinit var repository: HisaabRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.dao()
        repository = HisaabRepository(context, dao)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun karzCalculator_tracksPartialItemQuantitiesAdvancesAndProportionalPaisa() {
        val now = 1_700_000_000_000L
        val debt = DebtEntity(
            id = 1L,
            personName = "Bilal",
            direction = DebtDirection.I_GAVE,
            kind = DebtKind.ITEM_SERVICE,
            originalPrincipalPaisa = 1_000_000L, // Rs. 10,000
            dateEpochMs = now,
            itemDescription = "Flour bags",
            itemQuantity = 10.0,
            itemUnit = "bags",
            estimatedValuePaisa = 1_000_000L
        )
        val advanceNote = KarzCalculator.encodeQuantityNote(
            userNote = "Extra sacks",
            quantityDelta = 2.0,
            unit = "bags",
            isReturn = false
        )
        val returnNote = KarzCalculator.encodeQuantityNote(
            userNote = "Partial drop",
            quantityDelta = 3.5,
            unit = "bags",
            isReturn = true
        )
        assertFalse(KarzCalculator.displayNote(returnNote).contains("[qty:"))
        assertEquals(3.5, KarzCalculator.parseQuantityDelta(returnNote)!!, 0.0001)

        val events = listOf(
            DebtEventEntity(id = 1L, debtId = 1L, type = DebtEventType.ORIGINAL_ADVANCE, amountPaisa = 1_000_000L, dateEpochMs = now),
            DebtEventEntity(id = 2L, debtId = 1L, type = DebtEventType.ADDITIONAL_ADVANCE, amountPaisa = 200_000L, dateEpochMs = now + 1000L, note = advanceNote),
            DebtEventEntity(id = 3L, debtId = 1L, type = DebtEventType.REPAYMENT, amountPaisa = 350_000L, dateEpochMs = now + 2000L, note = returnNote)
        )

        val breakdown = KarzCalculator.computeQuantityBreakdown(debt, events)
        assertNotNull(breakdown)
        assertEquals(10.0, breakdown!!.initialQuantity, 0.001)
        assertEquals(2.0, breakdown.additionalQuantity, 0.001)
        assertEquals(12.0, breakdown.totalQuantity, 0.001)
        assertEquals(3.5, breakdown.returnedQuantity, 0.001)
        assertEquals(8.5, breakdown.remainingQuantity, 0.001)
        assertEquals("bags", breakdown.unit)

        // Integer-safe BigDecimal proportional calculation
        val oneThirdOfThousandAndOne = KarzCalculator.proportionalValuePaisa(100_001L, 1.0, 3.0)
        assertEquals(33_334L, oneThirdOfThousandAndOne)
    }

    @Test
    fun karzCalculator_interestFieldsRemainInactiveAndZeroPercent() {
        val debt = DebtEntity(
            id = 2L,
            personName = "Hamza",
            direction = DebtDirection.I_GAVE,
            kind = DebtKind.MONEY,
            originalPrincipalPaisa = 500_000L,
            dateEpochMs = 1_700_000_000_000L,
            isInterestEnabled = true,
            interestRatePercent = 12.5
        )
        assertFalse(KarzCalculator.isInterestAccrued(debt))
        assertTrue(KarzCalculator.interestAuditSummary(debt).contains("0%"))
    }

    @Test
    fun karzCalculator_groupsByPersonAndBuildsCleanCsvStatements() {
        val now = System.currentTimeMillis()
        val gave = DebtWithDetails(
            debt = DebtEntity(
                id = 1L,
                personName = "  Usman Tariq ",
                direction = DebtDirection.I_GAVE,
                originalPrincipalPaisa = 500_000L,
                dateEpochMs = now - 86_400_000L * 5,
                dueDateEpochMs = now - 86_400_000L, // Overdue
                phoneNumber = "0300-1112223",
                updatedAtEpochMs = now + 500L
            ),
            events = listOf(
                DebtEventEntity(id = 1L, debtId = 1L, type = DebtEventType.ORIGINAL_ADVANCE, amountPaisa = 500_000L, dateEpochMs = now)
            )
        )
        val took = DebtWithDetails(
            debt = DebtEntity(
                id = 2L,
                personName = "usman tariq",
                direction = DebtDirection.I_TOOK,
                kind = DebtKind.ITEM_SERVICE,
                originalPrincipalPaisa = 200_000L,
                dateEpochMs = now,
                dueDateEpochMs = now + 86_400_000L * 2, // Due soon
                itemDescription = "Olive Oil",
                itemQuantity = 2.0,
                itemUnit = "liters",
                status = DebtStatus.PARTIALLY_PAID,
                updatedAtEpochMs = now + 1000L
            ),
            events = listOf(
                DebtEventEntity(
                    id = 10L,
                    debtId = 2L,
                    type = DebtEventType.ORIGINAL_ADVANCE,
                    amountPaisa = 200_000L,
                    dateEpochMs = now
                ),
                DebtEventEntity(
                    id = 2L,
                    debtId = 2L,
                    type = DebtEventType.REPAYMENT,
                    amountPaisa = 100_000L,
                    dateEpochMs = now + 2000L,
                    note = "Returned 1 liters [qty:1]"
                )
            )
        )

        val people = KarzCalculator.groupByPerson(listOf(gave, took))
        assertEquals(1, people.size)
        val person = people.first()
        assertEquals(500_000L, person.totalReceivablePaisa)
        assertEquals(100_000L, person.totalPayablePaisa)
        assertEquals(400_000L, person.netBalancePaisa)
        assertEquals(2, person.activeCount)
        assertEquals(1, person.overdueCount)
        assertEquals(1, person.dueSoonCount)
        assertEquals("0300-1112223", person.phoneNumber)

        val debtCsv = KarzCalculator.buildDebtCsvStatement(took)
        assertTrue(debtCsv.contains("Section,Person,Direction,Kind"))
        assertFalse(debtCsv.contains("[qty:"))

        val personText = KarzCalculator.buildPersonStatementText(person)
        assertTrue(personText.contains("usman tariq"))
        assertTrue(personText.contains("Rs. 4,000.00 owed to you"))

        val personCsv = KarzCalculator.buildPersonCsvStatement(person)
        assertTrue(personCsv.contains("Olive Oil"))
    }

    @Test
    fun repository_partialItemReturnKeepsWalletUntouchedUnlessCashSelectedAndValidatesOverReturn() = runBlocking {
        val cashId = dao.insertAccount(
            AccountEntity(
                name = "Cash",
                type = AccountType.CASH_WALLET,
                openingBalancePaisa = 1_000_000L,
                colorHex = "#1B7A56"
            )
        )

        val debtId = repository.createDebt(
            personName = "Imran",
            direction = DebtDirection.I_GAVE,
            amountPaisa = 500_000L,
            dateEpochMs = System.currentTimeMillis(),
            kind = DebtKind.ITEM_SERVICE,
            itemDescription = "Cement Bags",
            itemQuantity = 10.0,
            itemUnit = "bags",
            estimatedValuePaisa = 500_000L,
            accountId = cashId,
            recordCashMovement = true, // ITEM_SERVICE must remain non-cash on creation
            receiptPath = "receipts/initial_slip.jpg"
        )

        assertEquals(1_000_000L, dao.getAccountBalanceFlow(cashId).first())

        // Over-return must fail
        var failed = false
        try {
            repository.recordDebtRepayment(
                debtId = debtId,
                amountPaisa = 100_000L,
                dateEpochMs = System.currentTimeMillis(),
                returnedItemQuantity = 15.0
            )
        } catch (_: IllegalArgumentException) {
            failed = true
        }
        assertTrue("Over-returning item quantity must be rejected", failed)

        // Partial item return without cash movement keeps wallet unchanged
        repository.recordDebtRepayment(
            debtId = debtId,
            amountPaisa = 200_000L,
            dateEpochMs = System.currentTimeMillis(),
            accountId = cashId,
            recordCashMovement = false,
            note = "Delivered to site",
            returnedItemQuantity = 4.0,
            receiptPath = "receipts/partial_return.jpg"
        )
        assertEquals(1_000_000L, dao.getAccountBalanceFlow(cashId).first())

        val afterPartial = repository.getDebtDetailsFlow(debtId).first()!!
        assertEquals(6.0, afterPartial.remainingItemQuantity!!, 0.001)
        assertEquals(300_000L, afterPartial.outstandingPaisa)
        assertEquals("receipts/initial_slip.jpg", afterPartial.events.first().receiptPath)
        assertEquals("receipts/partial_return.jpg", afterPartial.events.last().receiptPath)

        // Cash settlement of remaining value updates wallet explicitly
        repository.recordDebtRepayment(
            debtId = debtId,
            amountPaisa = 300_000L,
            dateEpochMs = System.currentTimeMillis(),
            accountId = cashId,
            recordCashMovement = true,
            note = "Paid cash for remaining 6 bags",
            returnedItemQuantity = 6.0
        )
        assertEquals(1_300_000L, dao.getAccountBalanceFlow(cashId).first())
        val settled = repository.getDebtDetailsFlow(debtId).first()!!
        assertEquals(DebtStatus.SETTLED, settled.debt.status)
        assertEquals(0.0, settled.remainingItemQuantity!!, 0.001)
    }

    @Test
    fun repository_attachEventReceiptPreservesInBackupAndScheduleKarzReminderSurfacesInDues() = runBlocking {
        val debtId = repository.createDebt(
            personName = "Sajid",
            direction = DebtDirection.I_GAVE,
            amountPaisa = 250_000L,
            dateEpochMs = System.currentTimeMillis(),
            description = "Workshop advance"
        )
        val initialEvent = repository.getDebtDetailsFlow(debtId).first()!!.events.first()
        assertNull(initialEvent.receiptPath)

        repository.attachReceiptToDebtEvent(initialEvent.id, "receipts/karz_ev_99.jpg")
        val updatedEvent = repository.getDebtDetailsFlow(debtId).first()!!.events.first()
        assertEquals("receipts/karz_ev_99.jpg", updatedEvent.receiptPath)

        val targetDay = LocalDate.now().plusDays(2L).toEpochDay()
        repository.scheduleKarzReminder(
            debtId = debtId,
            title = "Follow up Sajid",
            dateEpochDay = targetDay
        )
        val dues = repository.observeDuesRange(targetDay - 1L, targetDay + 1L).first()
        assertTrue(dues.any { it.title == "Follow up Sajid" && it.dateEpochDay == targetDay })

        // Verify JSON backup/restore preserves event receiptPath
        val json = repository.exportDataAsJsonFile().readText()
        val restoreResult = repository.restoreDataFromJson(json)
        assertTrue(restoreResult.isSuccess)
        val restoredDebt = repository.allDebtsWithDetails.first().first { it.debt.personName == "Sajid" }
        assertEquals("receipts/karz_ev_99.jpg", restoredDebt.events.first().receiptPath)
    }

    @Test
    fun karzScreen_byPersonTabGroupsPeopleAndOpensPersonHistoryDialog() {
        val now = 1_700_000_000_000L
        val debts = listOf(
            DebtWithDetails(
                debt = DebtEntity(
                    id = 1L,
                    personName = "Tariq",
                    direction = DebtDirection.I_GAVE,
                    originalPrincipalPaisa = 400_000L,
                    dateEpochMs = now,
                    description = "Cash loan",
                    updatedAtEpochMs = now
                ),
                events = listOf(
                    DebtEventEntity(
                        id = 1L,
                        debtId = 1L,
                        type = DebtEventType.ORIGINAL_ADVANCE,
                        amountPaisa = 400_000L,
                        dateEpochMs = now
                    )
                )
            )
        )
        val summary = KarzSummary(
            totalGavePaisa = 400_000L,
            totalTookPaisa = 0L,
            dueSoonCount = 0,
            dueSoonPaisa = 0L,
            overdueCount = 0,
            overduePaisa = 0L
        )

        composeRule.setContent {
            HisaabTheme(reduceMotion = true) {
                KarzScreen(
                    summary = summary,
                    debts = debts,
                    privacyMode = false,
                    onNavigateToAddGave = {},
                    onNavigateToAddTook = {},
                    onDebtSelected = {}
                )
            }
        }

        composeRule.onNodeWithTag("tab_by_person").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("karz_screen_list")
            .performScrollToNode(hasTestTag("person_card_tariq"))
        composeRule.onNodeWithTag("person_card_tariq").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("karz_person_history_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Net Position: Rs. 4,000.00 owed to you").assertIsDisplayed()
        composeRule.onNodeWithTag("share_person_summary_button").assertIsDisplayed()
        composeRule.onNodeWithTag("export_person_csv_button").assertIsDisplayed()
    }

    @Test
    fun debtDetailScreen_displaysItemQuantityBreakdownInterestAuditAndReminderAction() {
        val now = 1_700_000_000_000L
        val debtDetails = DebtWithDetails(
            debt = DebtEntity(
                id = 7L,
                personName = "Zain",
                direction = DebtDirection.I_GAVE,
                kind = DebtKind.ITEM_SERVICE,
                originalPrincipalPaisa = 600_000L,
                dateEpochMs = now,
                itemDescription = "Rice Sacks",
                itemQuantity = 6.0,
                itemUnit = "sacks",
                estimatedValuePaisa = 600_000L,
                isInterestEnabled = false,
                interestRatePercent = 0.0
            ),
            events = listOf(
                DebtEventEntity(
                    id = 10L,
                    debtId = 7L,
                    type = DebtEventType.ORIGINAL_ADVANCE,
                    amountPaisa = 600_000L,
                    dateEpochMs = now
                ),
                DebtEventEntity(
                    id = 11L,
                    debtId = 7L,
                    type = DebtEventType.REPAYMENT,
                    amountPaisa = 200_000L,
                    dateEpochMs = now + 1000L,
                    note = "Returned 2 sacks [qty:2]",
                    receiptPath = "receipts/sample.jpg"
                )
            )
        )

        composeRule.setContent {
            HisaabTheme(reduceMotion = true) {
                DebtDetailScreen(
                    debtDetails = debtDetails,
                    accounts = emptyList(),
                    privacyMode = false,
                    onRecordRepayment = { _, _, _, _, _, _ -> },
                    onRecordAdvance = { _, _, _, _, _, _ -> },
                    onSettleWithAdjustment = { _, _ -> },
                    onChangeDueDate = { _, _ -> },
                    onDeleteDebt = {},
                    onNavigateBack = {},
                    onScheduleReminder = { _, _, _ -> }
                )
            }
        }

        composeRule.onAllNodesWithText("4 sacks Rice Sacks remaining").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("debt_detail_content")
            .performScrollToNode(hasTestTag("schedule_karz_reminder_button"))
        composeRule.onNodeWithTag("schedule_karz_reminder_button").assertIsDisplayed()
        composeRule.onNodeWithTag("debt_detail_content")
            .performScrollToNode(hasText("Unused · 0% (Interest-free ledger)"))
        composeRule.onNodeWithText("Unused · 0% (Interest-free ledger)").assertIsDisplayed()
        composeRule.onNodeWithTag("debt_detail_content")
            .performScrollToNode(hasTestTag("view_event_receipt_11"))
        composeRule.onNodeWithTag("view_event_receipt_11").assertIsDisplayed()
    }
}
