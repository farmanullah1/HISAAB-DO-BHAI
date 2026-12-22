package com.example.core

import com.example.core.finance.BudgetEnvelopeCalculator
import com.example.data.model.CategoryBudgetEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class BudgetEnvelopeCalculatorTest {

    @Test
    fun monthKey_and_previousMonthKey_handleYearBoundary() {
        assertEquals("2026-01", BudgetEnvelopeCalculator.monthKey(YearMonth.of(2026, 1)))
        assertEquals("2025-12", BudgetEnvelopeCalculator.previousMonthKey("2026-01"))
        assertNull(BudgetEnvelopeCalculator.previousMonthKey("invalid"))
    }

    @Test
    fun resolveEnvelope_prefersMonthOverrideOverDefaultAndAppliesRollover() {
        val budgets = listOf(
            CategoryBudgetEntity(id = 1L, categoryId = 10L, monthKey = "*", limitPaisa = 100_000L, rolloverEnabled = false),
            CategoryBudgetEntity(
                id = 2L,
                categoryId = 10L,
                monthKey = "2026-12",
                limitPaisa = 120_000L,
                rolloverEnabled = true,
                carryoverPaisa = 35_000L
            )
        )
        val resolved = BudgetEnvelopeCalculator.resolveEnvelope(
            categoryId = 10L,
            fallbackCategoryLimitPaisa = 80_000L,
            budgets = budgets,
            targetMonthKey = "2026-12"
        )
        assertNotNull(resolved)
        assertTrue(resolved!!.isMonthOverride)
        assertTrue(resolved.rolloverEnabled)
        assertEquals(120_000L, resolved.baseLimitPaisa)
        assertEquals(35_000L, resolved.carryoverPaisa)
        assertEquals(155_000L, resolved.effectiveLimitPaisa)
    }

    @Test
    fun resolveEnvelope_fallsBackToCategoryLimitWhenNoRows() {
        val resolved = BudgetEnvelopeCalculator.resolveEnvelope(
            categoryId = 5L,
            fallbackCategoryLimitPaisa = 50_000L,
            budgets = emptyList(),
            targetMonthKey = "2026-12"
        )
        assertNotNull(resolved)
        assertFalse(resolved!!.isMonthOverride)
        assertEquals(50_000L, resolved.effectiveLimitPaisa)
    }

    @Test
    fun resolveEnvelope_ignoresCarryoverWhenRolloverDisabled() {
        val budgets = listOf(
            CategoryBudgetEntity(
                id = 1L,
                categoryId = 7L,
                monthKey = "2026-12",
                limitPaisa = 100_000L,
                rolloverEnabled = false,
                carryoverPaisa = 40_000L
            )
        )
        val resolved = BudgetEnvelopeCalculator.resolveEnvelope(7L, null, budgets, "2026-12")
        assertEquals(0L, resolved?.carryoverPaisa)
        assertEquals(100_000L, resolved?.effectiveLimitPaisa)
    }

    @Test
    fun computeRolloverCarryover_clampsOverspendByDefault() {
        assertEquals(25_000L, BudgetEnvelopeCalculator.computeRolloverCarryover(100_000L, 75_000L, true))
        assertEquals(0L, BudgetEnvelopeCalculator.computeRolloverCarryover(100_000L, 125_000L, true))
        assertEquals(-25_000L, BudgetEnvelopeCalculator.computeRolloverCarryover(100_000L, 125_000L, true, allowNegativeCarryover = true))
        assertEquals(0L, BudgetEnvelopeCalculator.computeRolloverCarryover(100_000L, 50_000L, false))
    }
}
