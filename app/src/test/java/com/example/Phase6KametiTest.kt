package com.example

import android.content.Context
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.dues.DueKind
import com.example.core.finance.KametiCalculator
import com.example.core.finance.KametiEffectiveStatus
import com.example.core.finance.NetWorthCalculator
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.ContributionStatus
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.PayoutStatus
import com.example.data.repository.DueRepository
import com.example.data.repository.HisaabRepository
import com.example.ui.screens.kameti.KametiContributionRow
import com.example.ui.screens.kameti.KametiMemberRosterSection
import com.example.ui.screens.kameti.KametiTimelineSection
import com.example.ui.theme.HisaabTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
class Phase6KametiTest {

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
    fun kametiCalculator_encodesMembersCustomIntervalReceiptsAndValidatesSchedule() {
        val encodedKametiNote = KametiCalculator.encodeKametiNote(
            userNote = "Trusted family pool",
            memberNames = listOf("Ali", "You", "Hamza"),
            customIntervalDays = 14
        )
        assertEquals("Trusted family pool", KametiCalculator.displayNote(encodedKametiNote))
        assertEquals(14, KametiCalculator.parseCustomIntervalDays(encodedKametiNote))

        val kameti = KametiEntity(
            id = 1L,
            name = "Biweekly BC",
            memberCount = 3,
            contributionPaisa = 500_000L,
            cadence = KametiCadence.MONTHLY,
            startDateEpochDay = 20_000L,
            totalInstallments = 3,
            myPayoutInstallment = 2,
            expectedPayoutPaisa = 1_500_000L,
            note = encodedKametiNote
        )

        val roster = KametiCalculator.parseMemberRoster(kameti)
        assertEquals(listOf("Ali", "You", "Hamza"), roster)

        val contrib1Note = KametiCalculator.encodeContributionNote("Paid late via bank", "receipts/k1.jpg", isDelayed = false)
        assertEquals("Paid late via bank", KametiCalculator.displayNote(contrib1Note))
        assertEquals("receipts/k1.jpg", KametiCalculator.parseReceiptPath(contrib1Note))

        val contribs = listOf(
            KametiContributionEntity(
                id = 11L,
                kametiId = 1L,
                installmentIndex = 1,
                dueDateEpochDay = 20_000L,
                expectedPaisa = 500_000L,
                paidPaisa = 500_000L,
                status = ContributionStatus.PAID,
                lastPaidDateEpochDay = 20_003L, // 3 days after due date -> PAID_LATE
                note = contrib1Note
            ),
            KametiContributionEntity(
                id = 12L,
                kametiId = 1L,
                installmentIndex = 2,
                dueDateEpochDay = 20_014L,
                expectedPaisa = 500_000L,
                paidPaisa = 0L,
                status = ContributionStatus.PENDING,
                note = "[delayed]"
            ),
            KametiContributionEntity(
                id = 13L,
                kametiId = 1L,
                installmentIndex = 3,
                dueDateEpochDay = 20_028L,
                expectedPaisa = 500_000L,
                paidPaisa = 0L,
                status = ContributionStatus.SKIPPED
            )
        )
        val payout = KametiPayoutEntity(
            id = 5L,
            kametiId = 1L,
            expectedDateEpochDay = 20_014L,
            expectedPaisa = 1_500_000L,
            receivedPaisa = 1_450_000L, // Organizer took 500 PKR commission
            receivedDateEpochDay = 20_015L,
            status = PayoutStatus.RECEIVED
        )

        val analytics = KametiCalculator.computeAnalytics(kameti, contribs, payout, todayEpochDay = 20_010L)
        assertEquals(1, analytics.paidCount)
        assertEquals(1, analytics.paidLateCount)
        assertEquals(1, analytics.delayedCount)
        assertEquals(1, analytics.skippedCount)
        assertEquals(1_000_000L, analytics.totalExpectedPaisa) // Skipped round excluded from expected total
        assertEquals(500_000L, analytics.totalPaidPaisa)
        assertEquals(-50_000L, analytics.payoutVariancePaisa)
        assertEquals(950_000L, analytics.netPoolCashFlowPaisa)
        assertEquals(KametiEffectiveStatus.PAID_LATE, analytics.members[0].effectiveStatus)
        assertEquals(KametiEffectiveStatus.DELAYED, analytics.members[1].effectiveStatus)
        assertEquals(KametiEffectiveStatus.SKIPPED, analytics.members[2].effectiveStatus)

        // Cannot move payout turn after payout was received
        val badTurn = KametiCalculator.validateScheduleUpdate(
            kameti = kameti,
            contributions = contribs,
            payout = payout,
            newTotalInstallments = 3,
            newMyPayoutInstallment = 3,
            newContributionPaisa = 500_000L,
            customIntervalDays = 14
        )
        assertFalse(badTurn.isValid)
    }

    @Test
    fun repository_supportsIrregularSchedulesReceiptsStatusesValidationAndNoDoubleCount() = runBlocking {
        val accId = repository.addAccount("Meezan Bank", AccountType.BANK, 5_000_000L, "#1B7A56")
        val startDay = LocalDate.of(2026, 11, 1).toEpochDay()

        val kametiId = repository.createKameti(
            name = "Shop Pool",
            memberCount = 3,
            contributionPaisa = 1_000_000L,
            cadence = KametiCadence.MONTHLY,
            startDateEpochDay = startDay,
            totalInstallments = 3,
            myPayoutInstallment = 2,
            expectedPayoutPaisa = 3_000_000L,
            note = "15-day irregular schedule",
            customIntervalDays = 15,
            memberNames = listOf("Saeed", "You", "Farhan")
        )

        val contribs = repository.getContributionsForKametiFlow(kametiId).first()
        assertEquals(3, contribs.size)
        assertEquals(startDay + 15L, contribs[1].dueDateEpochDay)
        assertEquals(startDay + 30L, contribs[2].dueDateEpochDay)

        // Reschedule installment #2 forward by 5 days and cascade installment #3
        repository.updateKametiContributionDueDate(
            contributionId = contribs[1].id,
            newDueDateEpochDay = startDay + 20L,
            shiftFollowingPending = true
        )
        val afterReschedule = repository.getContributionsForKametiFlow(kametiId).first()
        assertEquals(startDay + 20L, afterReschedule[1].dueDateEpochDay)
        assertEquals(startDay + 35L, afterReschedule[2].dueDateEpochDay)

        // Payout expectedDate synced to Turn #2's new date!
        val syncedPayout = repository.getPayoutForKametiFlow(kametiId).first()!!
        assertEquals(startDay + 20L, syncedPayout.expectedDateEpochDay)

        // Dues calendar picks up rescheduled Kameti contribution & payout
        val dueRepo = DueRepository(dao)
        val dues = dueRepo.observeRange(startDay, startDay + 40L).first()
        assertTrue(dues.any { it.kind == DueKind.KAMETI_CONTRIBUTION && it.dateEpochDay == startDay + 20L })
        assertTrue(dues.any { it.kind == DueKind.KAMETI_PAYOUT && it.dateEpochDay == startDay + 20L })

        // Mark installment #3 as MISSED -> wallet balance remains 50,000 PKR untouched
        repository.updateKametiContributionStatus(afterReschedule[2].id, ContributionStatus.MISSED, reason = "Holiday week")
        assertEquals(5_000_000L, dao.getAccountBalanceFlow(accId).first())

        // Partial payment on installment #1 with receipt attachment deducts wallet atomically
        repository.recordKametiContribution(
            contributionId = afterReschedule[0].id,
            accountId = accId,
            amountPaisa = 400_000L,
            dateEpochDay = startDay,
            note = "Part 1",
            receiptPath = "receipts/kameti_part1.jpg"
        )
        assertEquals(4_600_000L, dao.getAccountBalanceFlow(accId).first())

        // Cannot reduce totalInstallments below 2 when #2 isn't paid? Wait: #1 has partial payment -> reducing below 1 blocked; pay #2 first and verify #2 blocks reduction to 1
        repository.recordKametiContribution(
            contributionId = afterReschedule[1].id,
            accountId = accId,
            amountPaisa = 1_000_000L,
            dateEpochDay = startDay + 20L,
            note = "Paid round 2"
        )
        var blocked = false
        try {
            repository.updateKametiSchedule(
                kametiId = kametiId,
                name = "Shop Pool",
                contributionPaisa = 1_000_000L,
                cadence = KametiCadence.MONTHLY,
                customIntervalDays = 15,
                startDateEpochDay = startDay,
                totalInstallments = 1,
                myPayoutInstallment = 1,
                expectedPayoutPaisa = 3_000_000L,
                memberNames = listOf("Saeed"),
                note = ""
            )
        } catch (_: IllegalArgumentException) {
            blocked = true
        }
        assertTrue("Reducing installments below paid installment must throw", blocked)

        // Claim payout (2,900,000 paisa vs 3,000,000 expected)
        repository.claimKametiPayout(
            payoutId = syncedPayout.id,
            kametiId = kametiId,
            accountId = accId,
            receivedAmountPaisa = 2_900_000L,
            dateEpochDay = startDay + 21L,
            note = "Organizer fee deducted"
        )
        assertEquals(6_500_000L, dao.getAccountBalanceFlow(accId).first())

        // Verify NetWorthCalculator keeps activeCommitteesCommittedPaisa separate (no asset double count)
        val updatedKameti = repository.getKametiById(kametiId)!!
        val netWorth = NetWorthCalculator.calculate(
            accounts = listOf(AccountWithBalance(dao.getAccountById(accId)!!, 6_500_000L)),
            savingsGoals = emptyList(),
            debts = emptyList(),
            activeKametis = listOf(updatedKameti)
        )
        assertEquals(6_500_000L, netWorth.totalAssetsPaisa)
        assertEquals(1_000_000L, netWorth.activeCommitteesCommittedPaisa)

        // Verify backup/restore preserves custom interval, members, and receipt in typed v7 columns without note tags
        val backupJson = repository.exportDataAsJsonFile().readText()
        val restoreResult = repository.restoreDataFromJson(backupJson)
        assertTrue(restoreResult.isSuccess)
        val restoredKameti = repository.getAllKametisFlow().first().first()
        assertEquals(15, KametiCalculator.parseCustomIntervalDays(restoredKameti))
        assertEquals(15, restoredKameti.customIntervalDays)
        assertFalse(restoredKameti.note.contains("[interval_days:"))
        assertFalse(restoredKameti.note.contains("[members:"))
        assertEquals(listOf("Saeed", "You", "Farhan"), KametiCalculator.parseMemberRoster(restoredKameti))
        val restoredContribs = repository.getContributionsForKametiFlow(restoredKameti.id).first()
        assertEquals("receipts/kameti_part1.jpg", KametiCalculator.resolveReceiptPath(restoredContribs.first()))
        assertEquals("receipts/kameti_part1.jpg", restoredContribs.first().receiptRelativePath)
        assertFalse(restoredContribs.first().note.contains("[receipt:"))
        assertEquals(ContributionStatus.MISSED, restoredContribs[2].status)
    }

    @Test
    fun kametiUiSections_renderContributionStatusReceiptMemberRosterAndTimeline() {
        val kameti = KametiEntity(
            id = 5L,
            name = "Friends BC",
            memberCount = 2,
            contributionPaisa = 500_000L,
            cadence = KametiCadence.MONTHLY,
            startDateEpochDay = 20_000L,
            totalInstallments = 2,
            myPayoutInstallment = 2,
            expectedPayoutPaisa = 1_000_000L,
            note = KametiCalculator.encodeKametiNote("Pool notes", listOf("Ahmed", "You"), 20)
        )
        val contrib = KametiContributionEntity(
            id = 42L,
            kametiId = 5L,
            installmentIndex = 1,
            dueDateEpochDay = 20_000L,
            expectedPaisa = 500_000L,
            paidPaisa = 250_000L,
            status = ContributionStatus.PARTIAL,
            lastPaidDateEpochDay = 20_001L,
            note = KametiCalculator.encodeContributionNote("Half paid", "receipts/r42.jpg", isDelayed = true)
        )
        val analytics = KametiCalculator.computeAnalytics(kameti, listOf(contrib), null, todayEpochDay = 20_002L)

        composeRule.setContent {
            HisaabTheme(reduceMotion = true) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    KametiContributionRow(
                        entry = analytics.members.first(),
                        privacyMode = false,
                        todayEpochDay = 20_002L,
                        onPayClick = {},
                        onRescheduleClick = {},
                        onStatusAction = { _, _, _ -> },
                        onViewReceipt = {}
                    )
                    KametiMemberRosterSection(summary = analytics, privacyMode = false)
                    KametiTimelineSection(summary = analytics, privacyMode = false, onViewReceipt = {})
                }
            }
        }

        composeRule.onNodeWithTag("kameti_contrib_row_42").assertIsDisplayed()
        composeRule.onNodeWithTag("kameti_contrib_status_42").assertIsDisplayed()
        composeRule.onNodeWithTag("view_kameti_receipt_42").assertIsDisplayed()
        composeRule.onNodeWithText("You ★ Your Payout Turn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("View attached receipt").performScrollTo().assertIsDisplayed()
    }
}
