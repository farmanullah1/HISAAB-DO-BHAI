package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.csv.CsvRecurringDetector
import com.example.core.csv.ParsedCsvRow
import com.example.core.finance.FxRateHistoryCalculator
import com.example.core.prayer.RamadanArchiveComparator
import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.FxRateSnapshotEntity
import com.example.data.model.RamadanDailyLogEntity
import com.example.data.model.RamadanPlanEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.HisaabRepository
import com.example.ui.navigation.NavScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V12FeaturesTest {

    private lateinit var database: HisaabDatabase
    private lateinit var repository: HisaabRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        database = Room.inMemoryDatabaseBuilder(context, HisaabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HisaabRepository(context, database.dao(), database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun fxRateHistoryToCsvEscapesAndOrdersRows() {
        val day1 = LocalDate.of(2026, 1, 10).toEpochDay()
        val day2 = LocalDate.of(2026, 2, 15).toEpochDay()
        val csv = FxRateHistoryCalculator.toCsv(
            listOf(
                FxRateSnapshotEntity(id = 1, currencyCode = "usd", rateMicros = 278_500_000L, epochDay = day1, note = "Interbank, SBP"),
                FxRateSnapshotEntity(id = 2, currencyCode = "USD", rateMicros = 280_250_000L, epochDay = day2, note = "Quoted \"open\" rate")
            )
        )
        val lines = csv.lines()
        assertEquals("date,currency,rate_pkr,note", lines[0])
        assertEquals("2026-02-15,USD,280.250000,\"Quoted \"\"open\"\" rate\"", lines[1])
        assertEquals("2026-01-10,USD,278.500000,\"Interbank, SBP\"", lines[2])
    }

    @Test
    fun fxRateAgeDaysHandlesFreshStaleAndNull() {
        val today = LocalDate.of(2026, 5, 10).toEpochDay()
        assertNull(FxRateHistoryCalculator.rateAgeDays(null, today))
        assertEquals(0L, FxRateHistoryCalculator.rateAgeDays(today, today))
        assertEquals(0L, FxRateHistoryCalculator.rateAgeDays(today + 3, today))
        assertEquals(45L, FxRateHistoryCalculator.rateAgeDays(today - 45, today))
    }

    @Test
    fun updateFxRateSnapshotPersistsAndValidates() = runBlocking {
        val day1 = LocalDate.of(2026, 3, 1).toEpochDay()
        val day2 = LocalDate.of(2026, 3, 5).toEpochDay()
        val id = repository.v9Features.logFxRateSnapshot("EUR", 301_000_000L, day1, "Initial")
        val initial = repository.v9Features.fxRateSnapshots.first().first { it.id == id }

        repository.updateFxRateSnapshot(initial, 305_500_000L, day2, "  Revised rate  ")
        val updated = repository.v9Features.fxRateSnapshots.first().first { it.id == id }
        assertEquals(305_500_000L, updated.rateMicros)
        assertEquals(day2, updated.epochDay)
        assertEquals("Revised rate", updated.note)

        var threw = false
        try {
            repository.updateFxRateSnapshot(updated, 0L, day2, "Invalid")
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun batchUpdateTransactionCategoryMatchesTypeSkipsTransfersAndAudits() = runBlocking {
        val dao = database.dao()
        val accountId = dao.insertAccount(
            AccountEntity(name = "Main Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 500_000L, colorHex = "#10B981")
        )
        val foodCat = dao.insertCategory(CategoryEntity(name = "Food", type = CategoryType.EXPENSE, iconKey = "food", colorHex = "#EF4444"))
        val billsCat = dao.insertCategory(CategoryEntity(name = "Bills", type = CategoryType.EXPENSE, iconKey = "bolt", colorHex = "#F59E0B"))
        val salaryCat = dao.insertCategory(CategoryEntity(name = "Salary", type = CategoryType.INCOME, iconKey = "wallet", colorHex = "#10B981"))

        val expenseId = dao.insertTransaction(
            TransactionEntity(type = TransactionType.EXPENSE, amountPaisa = 15_000L, fromAccountId = accountId, categoryId = foodCat, note = "KE")
        )
        val incomeId = dao.insertTransaction(
            TransactionEntity(type = TransactionType.INCOME, amountPaisa = 100_000L, toAccountId = accountId, categoryId = salaryCat, note = "Bonus")
        )
        val transferId = dao.insertTransaction(
            TransactionEntity(type = TransactionType.TRANSFER, amountPaisa = 20_000L, fromAccountId = accountId, transferId = "t-1", note = "Move")
        )
        val voidedId = dao.insertTransaction(
            TransactionEntity(type = TransactionType.EXPENSE, amountPaisa = 5_000L, fromAccountId = accountId, categoryId = foodCat, voidedAtEpochMs = System.currentTimeMillis(), note = "Void")
        )

        val updatedCount = repository.batchUpdateTransactionCategory(setOf(expenseId, incomeId, transferId, voidedId), billsCat)
        assertEquals(1, updatedCount)

        assertEquals(billsCat, dao.getTransactionById(expenseId)?.categoryId)
        assertEquals(salaryCat, dao.getTransactionById(incomeId)?.categoryId)
        assertNull(dao.getTransactionById(transferId)?.categoryId)
        assertEquals(foodCat, dao.getTransactionById(voidedId)?.categoryId)

        val audits = dao.getRecentAuditLogsFlow(10).first()
        assertTrue(audits.any { it.entityType == "TXN_BATCH" && it.action == "REASSIGN_CATEGORY" && it.entityId == billsCat && it.amountPaisa == 1L })
    }

    @Test
    fun csvRecurringDetectorFindsMonthlyAndWeeklyAndRejectsWildVariance() {
        val zone = ZoneId.systemDefault()
        fun ms(year: Int, month: Int, day: Int) = LocalDate.of(year, month, day).atStartOfDay(zone).toInstant().toEpochMilli()

        val rows = listOf(
            ParsedCsvRow(0, ms(2026, 1, 1), "Netflix 99123", TransactionType.EXPENSE, 110_000L, "f1"),
            ParsedCsvRow(1, ms(2026, 2, 1), "NETFLIX 99888", TransactionType.EXPENSE, 115_000L, "f2"),
            ParsedCsvRow(2, ms(2026, 3, 1), "Netflix 100456", TransactionType.EXPENSE, 112_000L, "f3"),
            ParsedCsvRow(3, ms(2026, 3, 1), "Grocery Mart", TransactionType.EXPENSE, 100_000L, "f4"),
            ParsedCsvRow(4, ms(2026, 3, 8), "Grocery Mart", TransactionType.EXPENSE, 105_000L, "f5"),
            ParsedCsvRow(5, ms(2026, 3, 1), "Wild Store", TransactionType.EXPENSE, 10_000L, "f6"),
            ParsedCsvRow(6, ms(2026, 3, 15), "Wild Store", TransactionType.EXPENSE, 200_000L, "f7"),
            ParsedCsvRow(7, ms(2026, 1, 5), "Employer Salary", TransactionType.INCOME, 5_000_000L, "f8"),
            ParsedCsvRow(8, ms(2026, 2, 5), "Employer Salary", TransactionType.INCOME, 5_000_000L, "f9")
        )

        val suggestions = CsvRecurringDetector.detect(rows)
        assertEquals(2, suggestions.size)

        val netflix = suggestions[0]
        assertEquals("netflix", netflix.merchantKey)
        assertEquals(3, netflix.occurrences)
        assertEquals(RecurringFrequency.MONTHLY, netflix.suggestedFrequency)

        val grocery = suggestions[1]
        assertEquals("grocery mart", grocery.merchantKey)
        assertEquals(2, grocery.occurrences)
        assertEquals(RecurringFrequency.WEEKLY, grocery.suggestedFrequency)
    }

    @Test
    fun ramadanArchiveComparatorOrdersCurrentYearFirstAndAggregatesTotals() {
        val plans = listOf(
            RamadanPlanEntity(hijriYear = 1446, khatamJuzMask = 0b11111, fitranaHeadcount = 4, fitranaRatePaisa = 35_000L, charityGoalPaisa = 1_000_000L),
            RamadanPlanEntity(hijriYear = 1448, khatamJuzMask = 0b11, fitranaHeadcount = 3, fitranaRatePaisa = 40_000L, charityGoalPaisa = 1_500_000L),
            RamadanPlanEntity(hijriYear = 1447, khatamJuzMask = 0x3FFFFFFF, fitranaHeadcount = 5, fitranaRatePaisa = 38_000L, charityGoalPaisa = 2_000_000L)
        )
        val logs = listOf(
            RamadanDailyLogEntity(hijriYear = 1447, dayOfMonth = 1, fasted = true, taraweeh = true, charityDone = true),
            RamadanDailyLogEntity(hijriYear = 1447, dayOfMonth = 2, fasted = true, taraweeh = false, charityDone = false),
            RamadanDailyLogEntity(hijriYear = 1446, dayOfMonth = 1, fasted = true, taraweeh = true, charityDone = false)
        )

        val summary = RamadanArchiveComparator.summarize(plans, logs, currentHijriYear = 1447)
        assertEquals(listOf(1447, 1448, 1446), summary.map { it.hijriYear })

        val current = summary[0]
        assertEquals(30, current.completedJuz)
        assertEquals(2, current.fastedDays)
        assertEquals(1, current.taraweehNights)
        assertEquals(1, current.charityDays)
        assertEquals(190_000L, current.totalFitranaPaisa)

        assertEquals(5, summary[2].completedJuz)
        assertEquals(140_000L, summary[2].totalFitranaPaisa)
    }

    @Test
    fun settingsRouteSupportsBackupShortcutAndTopLevelDetection() {
        assertEquals("settings", NavScreen.Settings.createRoute())
        assertEquals("settings?openBackup=true", NavScreen.Settings.createRoute(openBackup = true))
        assertTrue(NavScreen.isTopLevelRoute("settings?openBackup=true"))
        assertTrue(NavScreen.isTopLevelRoute("settings?openBackup=false"))
    }
}
