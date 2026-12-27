package com.example

import com.example.core.export.ZakatSummaryPngRenderer
import com.example.core.finance.CashflowForecastEngine
import com.example.core.finance.ForecastEventKind
import com.example.core.finance.ForecastScenarioOptions
import com.example.core.zakat.ZakatYearComparisonPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class V17FeaturesTest {

    @Test
    fun zakatSummary_emptyListReturnsNull() {
        assertNull(ZakatSummaryPngRenderer.computeSummary(emptyList()))
    }

    @Test
    fun zakatSummary_computesLatestProgressRemainingAndYearsAboveNisab() {
        val points = listOf(
            ZakatYearComparisonPoint(
                year = 2024,
                calculationId = 1L,
                standard = "silver",
                eligibleWealthPaisa = 20_000_000L,
                nisabThresholdPaisa = 18_000_000L,
                zakatPayablePaisa = 500_000L,
                zakatPaidPaisa = 500_000L,
                nisabReached = true
            ),
            ZakatYearComparisonPoint(
                year = 2025,
                calculationId = 2L,
                standard = "silver",
                eligibleWealthPaisa = 10_000_000L,
                nisabThresholdPaisa = 19_000_000L,
                zakatPayablePaisa = 0L,
                zakatPaidPaisa = 0L,
                nisabReached = false
            ),
            ZakatYearComparisonPoint(
                year = 2026,
                calculationId = 3L,
                standard = "silver",
                eligibleWealthPaisa = 40_000_000L,
                nisabThresholdPaisa = 20_000_000L,
                zakatPayablePaisa = 1_000_000L,
                zakatPaidPaisa = 400_000L,
                nisabReached = true
            )
        )

        val summary = ZakatSummaryPngRenderer.computeSummary(points)
        assertNotNull(summary)
        summary!!
        assertEquals(2026, summary.latestYear)
        assertEquals(1_000_000L, summary.totalPayablePaisa)
        assertEquals(400_000L, summary.totalPaidPaisa)
        assertEquals(600_000L, summary.remainingPaisa)
        assertEquals(40, summary.progressPercent)
        assertEquals(2, summary.yearsAboveNisab)
    }

    @Test
    fun forecastScenario_oneTimeExpenseReducesEndingBalanceAndFlagsDeficit() {
        val today = LocalDate.of(2026, 12, 27)
        val baseline = CashflowForecastEngine.forecast(
            startingBalancePaisa = 2_000_000L,
            reservedPaisa = 0L,
            horizonDays = 30,
            recurringRules = emptyList(),
            today = today
        )
        assertFalse(baseline.hasDeficitRisk)
        assertEquals(2_000_000L, baseline.endingBalancePaisa)

        val scenario = ForecastScenarioOptions(
            oneTimeExpensePaisa = 2_500_000L,
            oneTimeExpenseDayOffset = 10
        )
        assertTrue(scenario.isActive)

        val simulated = CashflowForecastEngine.forecast(
            startingBalancePaisa = 2_000_000L,
            reservedPaisa = 0L,
            horizonDays = 30,
            recurringRules = emptyList(),
            today = today,
            scenario = scenario
        )
        assertTrue(simulated.hasDeficitRisk)
        assertEquals(-500_000L, simulated.endingBalancePaisa)
        assertEquals(2_500_000L, simulated.totalProjectedOutflowPaisa)
        val expenseEvent = simulated.events.firstOrNull { it.kind == ForecastEventKind.SCENARIO_EXPENSE }
        assertNotNull(expenseEvent)
        assertEquals(today.plusDays(10), expenseEvent!!.date)
    }

    @Test
    fun forecastScenario_combinesBonusAndOneTimeExpenseAccurately() {
        val today = LocalDate.of(2026, 12, 27)
        val snapshot = CashflowForecastEngine.forecast(
            startingBalancePaisa = 3_000_000L,
            reservedPaisa = 500_000L,
            horizonDays = 30,
            recurringRules = emptyList(),
            today = today,
            scenario = ForecastScenarioOptions(
                bonusIncomePaisa = 5_000_000L,
                bonusDayOffset = 15,
                oneTimeExpensePaisa = 1_000_000L,
                oneTimeExpenseDayOffset = 10
            )
        )
        // Start spendable = 2.5M, day+10 -> 1.5M, day+15 -> 6.5M
        assertEquals(6_500_000L, snapshot.endingBalancePaisa)
        assertEquals(1_500_000L, snapshot.lowestProjectedBalancePaisa)
        assertFalse(snapshot.hasDeficitRisk)
    }
}
