package com.example.core

import com.example.core.csv.CsvColumnMapping
import com.example.core.csv.CsvStatementParser
import com.example.core.finance.BudgetCycleCalculator
import com.example.core.finance.CashflowForecastEngine
import com.example.core.finance.HomeQuickActionKey
import com.example.core.finance.PaydayAllocationCalculator
import com.example.core.finance.PaydayAllocationItem
import com.example.core.finance.PaydayAllocationMode
import com.example.core.finance.QuietHoursPolicy
import com.example.core.finance.QuietHoursPreset
import com.example.core.i18n.DateDisplayPrefs
import com.example.core.i18n.WeekStartDay
import com.example.core.money.CurrencyConverter
import com.example.core.money.CurrencyStyle
import com.example.core.money.MoneyFormatConfig
import com.example.core.money.NumberGrouping
import com.example.core.prayer.FitranaCalculator
import com.example.data.model.QadaPrayerLogEntity
import com.example.data.model.QadaPrayerType
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V9CoreEnginesTest {

    @Test
    fun currencyConverter_usesExactMicrosMath() {
        val usdToPkr = CurrencyConverter.parseRateToMicros("278.50")!!
        assertEquals(278_500_000L, usdToPkr)
        assertEquals(27_850_000L, CurrencyConverter.toPkrPaisa(100_000L, "USD", usdToPkr))
        assertEquals(100_000L, CurrencyConverter.toPkrPaisa(100_000L, "PKR", CurrencyConverter.RATE_SCALE))
    }

    @Test
    fun moneyFormatConfig_formatsGroupingAndDecimals() {
        val lakh = MoneyFormatConfig(style = CurrencyStyle.SYMBOL, grouping = NumberGrouping.LAKH_CRORE, showDecimals = false)
        assertTrue(lakh.sampleText().contains("12,34,567"))
        val intl = MoneyFormatConfig(style = CurrencyStyle.PKR, grouping = NumberGrouping.INTERNATIONAL, showDecimals = true)
        assertTrue(intl.sampleText().contains("1,234,567.00"))
        assertTrue(intl.sampleText().contains("PKR"))
    }

    @Test
    fun budgetCycleCalculator_respectsSalaryDay() {
        val range = BudgetCycleCalculator.currentCycle(LocalDate.of(2026, 3, 10), startDayOfMonth = 25)
        assertEquals(LocalDate.of(2026, 2, 25), range.startDate)
        assertEquals(LocalDate.of(2026, 3, 24), range.endDate)
    }

    @Test
    fun dateDisplayPrefs_handlesWeekStartAndHijri() {
        val prefs = DateDisplayPrefs(showHijriEverywhere = true, weekStartDay = WeekStartDay.SATURDAY)
        assertEquals(DayOfWeek.SATURDAY, prefs.orderedDaysOfWeek().first())
        val formatted = prefs.formatDate(LocalDate.of(2026, 3, 1))
        assertTrue(formatted.contains("AH"))
    }

    @Test
    fun quietHoursPolicy_handlesOvernightAndDaytimeWindows() {
        assertTrue(QuietHoursPolicy.isQuietNow(QuietHoursPreset.NIGHT, LocalTime.of(23, 0)))
        assertTrue(QuietHoursPolicy.isQuietNow(QuietHoursPreset.NIGHT, LocalTime.of(6, 30)))
        assertFalse(QuietHoursPolicy.isQuietNow(QuietHoursPreset.NIGHT, LocalTime.of(12, 0)))
        assertTrue(QuietHoursPolicy.isQuietNow(QuietHoursPreset.WORK, LocalTime.of(10, 0)))
        assertFalse(QuietHoursPolicy.isQuietNow(QuietHoursPreset.OFF, LocalTime.of(23, 0)))
    }

    @Test
    fun paydayAllocationCalculator_computesIntegerSplitsAndRoundTripsJson() {
        val allocations = listOf(
            PaydayAllocationItem("Savings", PaydayAllocationMode.PERCENT_BPS, 2_000L, targetGoalId = 2L),
            PaydayAllocationItem("Rent", PaydayAllocationMode.FIXED_PAISA, 500_000L)
        )
        val preview = PaydayAllocationCalculator.compute(10_000_000L, allocations)
        assertEquals(2_000_000L, preview.splits[0].amountPaisa)
        assertEquals(500_000L, preview.splits[1].amountPaisa)
        assertEquals(7_500_000L, preview.leftoverPaisa)

        val decoded = PaydayAllocationCalculator.decode(PaydayAllocationCalculator.encode(allocations))
        assertEquals(2, decoded.size)
        assertEquals("Savings", decoded[0].label)
    }

    @Test
    fun csvStatementParser_parsesQuotedRowsAndDeduplicatesFingerprints() {
        val csv = """
            Date,Description,Debit,Credit
            2026-03-01,"Metro Cash & Carry, Lahore",4500.50,
            2026-03-02,"Salary Deposit",,150000
        """.trimIndent()
        val mapping = CsvColumnMapping(
            dateColumn = 0,
            descriptionColumn = 1,
            amountColumn = null,
            debitColumn = 2,
            creditColumn = 3
        )
        val parsed = CsvStatementParser.parse(csv, mapping)
        assertEquals(2, parsed.parsedRows.size)
        val existingFp = setOf(parsed.parsedRows.first().fingerprint)
        val deduped = CsvStatementParser.parse(csv, mapping, existingFingerprints = existingFp)
        assertTrue(deduped.parsedRows.first().isDuplicate)
        assertFalse(deduped.parsedRows.last().isDuplicate)
        assertEquals(TransactionType.EXPENSE, deduped.parsedRows.first().type)
        assertEquals(TransactionType.INCOME, deduped.parsedRows.last().type)
    }

    @Test
    fun cashflowForecastEngine_projectsDailyRecurringRule() {
        val today = LocalDate.of(2026, 3, 1)
        val startMs = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val rule = RecurringRuleEntity(
            id = 1L,
            title = "Lunch",
            type = TransactionType.EXPENSE,
            amountPaisa = 50_000L,
            accountId = 1L,
            categoryId = 1L,
            frequency = RecurringFrequency.DAILY,
            startDateEpochMs = startMs,
            nextDueEpochMs = startMs,
            isActive = true,
            note = "",
            createdAtEpochMs = 0L
        )
        val result = CashflowForecastEngine.forecast(
            startingBalancePaisa = 2_000_000L,
            reservedPaisa = 0L,
            horizonDays = 30,
            recurringRules = listOf(rule),
            today = today,
            zoneId = ZoneOffset.UTC
        )
        assertTrue(result.totalProjectedOutflowPaisa >= 1_500_000L)
        assertTrue(result.endingBalancePaisa < result.startingBalancePaisa)
    }

    @Test
    fun fitranaAndQadaCalculator_aggregatesCorrectly() {
        assertEquals(140_000L, FitranaCalculator.totalFitranaPaisa(4, 35_000L))
        val counts = FitranaCalculator.aggregateQadaCounts(
            listOf(
                QadaPrayerLogEntity(prayer = "FAJR", delta = 3, epochDay = 1L),
                QadaPrayerLogEntity(prayer = "FAJR", delta = -1, epochDay = 2L),
                QadaPrayerLogEntity(prayer = "ASR", delta = -5, epochDay = 2L)
            )
        )
        assertEquals(2, counts[QadaPrayerType.FAJR])
        assertEquals(0, counts[QadaPrayerType.ASR])
        assertTrue(HomeQuickActionKey.DEFAULT_SLOTS.size == 4)
    }
}
