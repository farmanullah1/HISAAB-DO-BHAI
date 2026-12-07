package com.example

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.finance.KametiCalculator
import com.example.core.prayer.android.SystemEventReceiver
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountType
import com.example.data.model.ContributionStatus
import com.example.data.model.DebtDirection
import com.example.data.model.DebtKind
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.KametiStatus
import com.example.data.model.PayoutStatus
import com.example.data.repository.DueRepository
import com.example.data.repository.HisaabRepository
import com.example.data.repository.KametiZakatRepository
import com.example.data.repository.KarzLedgerRepository
import com.example.ui.security.PinVerificationResult
import com.example.ui.security.SecurityManager
import com.example.ui.util.findActivity
import com.example.ui.util.showDatePickerSafely
import com.example.ui.util.showTimePickerSafely
import com.example.ui.util.startActivitySafely
import com.example.widget.WidgetData
import com.example.widget.formatShortDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CrashHardeningTest {

    private lateinit var appContext: Context

    @Before
    fun setup() {
        appContext = ApplicationProvider.getApplicationContext()
        SecurityManager.resetForTesting()
    }

    @After
    fun tearDown() {
        SecurityManager.resetForTesting()
    }

    @Test
    fun contextExtensions_unwrapWrappersAndFailGracefullyWithoutThrowing() {
        assertNull(appContext.findActivity())

        val controller = Robolectric.buildActivity(Activity::class.java).setup()
        val activity = controller.get()
        val nestedWrapper = ContextWrapper(ContextWrapper(activity))
        assertSame(activity, nestedWrapper.findActivity())

        var pickerError: Throwable? = null
        assertFalse(
            appContext.showDatePickerSafely(
                year = 2026,
                monthZeroIndexed = 4,
                dayOfMonth = 10,
                onDateSet = { _, _, _ -> },
                onFailure = { pickerError = it }
            )
        )
        assertTrue(pickerError is IllegalStateException)

        assertFalse(
            appContext.showTimePickerSafely(
                hourOfDay = 9,
                minute = 30,
                onTimeSet = { _, _ -> }
            )
        )

        activity.finish()
        assertFalse(
            nestedWrapper.showDatePickerSafely(
                year = 2026,
                monthZeroIndexed = 4,
                dayOfMonth = 10,
                onDateSet = { _, _, _ -> }
            )
        )
        assertFalse(
            nestedWrapper.showTimePickerSafely(
                hourOfDay = 9,
                minute = 30,
                onTimeSet = { _, _ -> }
            )
        )

        // ActivityNotFoundException must be caught cleanly and forwarded via onFailure
        val throwingWrapper = object : ContextWrapper(appContext) {
            override fun startActivity(intent: Intent?) {
                throw ActivityNotFoundException("No handler for $intent")
            }
        }
        var intentFailure: Throwable? = null
        val bogusIntent = Intent(Intent.ACTION_VIEW, Uri.parse("hisaab-nonexistent://open/missing"))
        val launched = throwingWrapper.startActivitySafely(bogusIntent) { intentFailure = it }
        assertFalse(launched)
        assertTrue(intentFailure is ActivityNotFoundException)
    }

    @Test
    fun securityManager_asyncPinSetupAndVerificationWorksOffMainThread() = runBlocking {
        val sm = SecurityManager(appContext, pinIterations = 10_000)
        sm.setVaultPinAsync("6482")

        assertTrue(sm.hasVaultPin())
        assertEquals(PinVerificationResult.Success, sm.attemptPinVerificationAsync("6482"))
        assertTrue(sm.attemptPinVerificationAsync("0000") is PinVerificationResult.Invalid)
    }

    @Test
    fun dateAndWidgetHelpers_guardExtremeValuesWithoutThrowing() {
        val extremeDay = DueRepository.epochMsToLocalEpochDay(Long.MAX_VALUE, ZoneId.of("UTC"))
        val minDay = DueRepository.epochMsToLocalEpochDay(Long.MIN_VALUE, ZoneId.of("UTC"))
        assertTrue(extremeDay > 0L)
        assertTrue(minDay < 0L)

        // Extreme epoch days must not throw DateTimeException
        assertEquals("", formatShortDate(Long.MAX_VALUE))
        assertEquals("", formatShortDate(Long.MIN_VALUE))
        assertNull(WidgetData.selectTopBudgetPace(emptyList(), emptyList()))
    }

    @Test
    fun kametiCalculator_handlesPartialDelayedMissedAndPayoutVariance() {
        val kameti = KametiEntity(
            id = 9L,
            name = "Household Pool",
            memberCount = 4,
            contributionPaisa = 1_000_000L,
            cadence = KametiCadence.MONTHLY,
            startDateEpochDay = 20_000L,
            totalInstallments = 4,
            myPayoutInstallment = 2,
            expectedPayoutPaisa = 4_000_000L,
            note = KametiCalculator.encodeKametiNote("Kitchen reserve", listOf("A", "You", "C", "D"), 15)
        )
        val contribs = listOf(
            KametiContributionEntity(
                id = 1L,
                kametiId = 9L,
                installmentIndex = 1,
                dueDateEpochDay = 20_000L,
                expectedPaisa = 1_000_000L,
                paidPaisa = 400_000L,
                status = ContributionStatus.PARTIAL
            ),
            KametiContributionEntity(
                id = 2L,
                kametiId = 9L,
                installmentIndex = 2,
                dueDateEpochDay = 20_015L,
                expectedPaisa = 1_000_000L,
                paidPaisa = 0L,
                status = ContributionStatus.MISSED
            ),
            KametiContributionEntity(
                id = 3L,
                kametiId = 9L,
                installmentIndex = 3,
                dueDateEpochDay = 20_030L,
                expectedPaisa = 1_000_000L,
                paidPaisa = 0L,
                status = ContributionStatus.PENDING
            )
        )
        val payout = KametiPayoutEntity(
            id = 5L,
            kametiId = 9L,
            expectedDateEpochDay = 20_015L,
            expectedPaisa = 4_000_000L,
            receivedPaisa = 3_900_000L,
            status = PayoutStatus.RECEIVED
        )

        val summary = KametiCalculator.computeAnalytics(kameti, contribs, payout, todayEpochDay = 20_020L)
        assertEquals(1, summary.delayedCount) // installment 1 is partial & past dueDate (20_000 < 20_020)
        assertEquals(1, summary.missedCount)
        assertEquals(2, summary.pendingCount) // installment 3 + missing installment 4
        assertEquals(15, summary.customIntervalDays)
        assertEquals(-100_000L, summary.payoutVariancePaisa)
        assertEquals(3_500_000L, summary.netPoolCashFlowPaisa)

        val lockCheck = KametiCalculator.validateScheduleUpdate(
            kameti = kameti,
            contributions = contribs,
            payout = payout,
            newTotalInstallments = 4,
            newMyPayoutInstallment = 3,
            newContributionPaisa = 1_000_000L,
            customIntervalDays = 15
        )
        assertFalse(lockCheck.isValid)
    }

    @Test
    fun onboardingAccountUpsert_avoidsDuplicateCashWalletAndUpdatesOpeningBalance() = runBlocking {
        appContext.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        val db = Room.inMemoryDatabaseBuilder(appContext, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = HisaabRepository(appContext, db.dao(), db)
            repo.seedInitialDataIfNeeded()
            assertEquals(1, db.dao().getAccountsCount())

            repo.upsertOnboardingAccount(
                name = "Cash Wallet",
                type = AccountType.CASH_WALLET,
                openingBalancePaisa = 250_000L,
                colorHex = "#7C9A6B"
            )
            val accounts = db.dao().getAllAccountsList()
            assertEquals(1, accounts.size)
            assertEquals("Cash Wallet", accounts.first().name)
            assertEquals(250_000L, accounts.first().openingBalancePaisa)
        } finally {
            db.close()
        }
    }

    @Test
    fun claimKametiPayout_createsPayoutRowWhenMissingInLegacyData() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(appContext, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            val accountId = dao.insertAccount(
                com.example.data.model.AccountEntity(
                    name = "Cash Wallet",
                    type = AccountType.CASH_WALLET,
                    openingBalancePaisa = 0L,
                    colorHex = "#7C9A6B"
                )
            )
            val kametiId = dao.insertKameti(
                KametiEntity(
                    name = "Legacy Committee",
                    memberCount = 5,
                    contributionPaisa = 500_000L,
                    cadence = KametiCadence.MONTHLY,
                    startDateEpochDay = 20_000L,
                    totalInstallments = 5,
                    myPayoutInstallment = 2,
                    expectedPayoutPaisa = 2_500_000L,
                    status = KametiStatus.ACTIVE,
                    note = ""
                )
            )
            assertNull(dao.getPayoutForKameti(kametiId))

            val kzRepo = KametiZakatRepository(dao) { db }
            val txId = kzRepo.claimKametiPayout(
                payoutId = 0L,
                kametiId = kametiId,
                accountId = accountId,
                receivedAmountPaisa = 2_500_000L,
                dateEpochDay = 20_030L,
                note = "Legacy payout"
            )
            assertTrue(txId > 0L)
            val createdPayout = dao.getPayoutForKameti(kametiId)
            assertNotNull(createdPayout)
            assertEquals(PayoutStatus.RECEIVED, createdPayout?.status)
            assertEquals(2_500_000L, createdPayout?.receivedPaisa)
        } finally {
            db.close()
        }
    }

    @Test
    fun systemEventReceiver_handlesBootAndTimeEventsGracefullyInRobolectric() {
        val receiver = SystemEventReceiver()
        receiver.onReceive(appContext, Intent(Intent.ACTION_BOOT_COMPLETED))
        receiver.onReceive(appContext, Intent(Intent.ACTION_TIME_CHANGED))
    }

    @Test
    fun karzInstallmentDates_rejectExtremeEpochDaysGracefully() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(appContext, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            val repo = KarzLedgerRepository(dao) { db }
            val debtId = repo.createDebt(
                personName = "Tariq",
                direction = DebtDirection.I_GAVE,
                amountPaisa = 100_000L,
                dateEpochMs = System.currentTimeMillis(),
                kind = DebtKind.MONEY
            )
            var splitError: Throwable? = null
            try {
                repo.splitDebtIntoInstallments(
                    debtId = debtId,
                    count = 2,
                    isWeekly = false,
                    firstDueDateEpochDay = Long.MAX_VALUE
                )
            } catch (t: Throwable) {
                splitError = t
            }
            assertTrue(splitError is IllegalArgumentException)
        } finally {
            db.close()
        }
    }
}
