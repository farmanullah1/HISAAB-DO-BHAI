package com.example

import com.example.core.money.AmountParseResult
import com.example.core.money.CurrencyStyle
import com.example.core.money.Money
import com.example.core.money.PkrFormatter
import com.example.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {

    @Test
    fun testFormatPkrZero() {
        assertEquals("₨ 0", PkrFormatter.format(0L))
        assertEquals("Rs 0", PkrFormatter.format(0L, CurrencyStyle.RS))
    }

    @Test
    fun testFormatPkrSimple() {
        assertEquals("₨ 1,234.56", PkrFormatter.formatPaisa(123456L))
        assertEquals("₨ 100", PkrFormatter.formatPaisa(10000L))
        assertEquals("₨ 0.50", PkrFormatter.formatPaisa(50L))
        assertEquals("₨ 0.05", PkrFormatter.formatPaisa(5L))
    }

    @Test
    fun testFormatPkrLargeLakhCrore() {
        assertEquals("₨ 10,00,000", PkrFormatter.formatPaisa(100000000L))
        assertEquals("₨ 1,23,45,678.90", PkrFormatter.formatPaisa(1234567890L))
    }

    @Test
    fun testFormatSigned() {
        assertEquals("+₨ 500", PkrFormatter.formatSigned(50000L, TransactionType.INCOME))
        assertEquals("-₨ 250", PkrFormatter.formatSigned(25000L, TransactionType.EXPENSE))
        assertEquals("₨ 300", PkrFormatter.formatSigned(30000L, TransactionType.TRANSFER))
    }

    @Test
    fun testParseValidInputs() {
        assertEquals(0L, PkrFormatter.parsePaisa("0"))
        assertEquals(0L, PkrFormatter.parsePaisa("0.00"))
        assertEquals(10000L, PkrFormatter.parsePaisa("100"))
        assertEquals(10050L, PkrFormatter.parsePaisa("100.5"))
        assertEquals(10050L, PkrFormatter.parsePaisa("100.50"))
        assertEquals(123456L, PkrFormatter.parsePaisa("1234.56"))
        assertEquals(50L, PkrFormatter.parsePaisa("0.5"))
        assertEquals(5L, PkrFormatter.parsePaisa("0.05"))
        assertTrue(Money.parse("₨ 1,250.50") is AmountParseResult.Success)
    }

    @Test
    fun testParseRejectsInvalidPatterns() {
        assertNull(PkrFormatter.parsePaisa(""))
        assertNull(PkrFormatter.parsePaisa("   "))
        assertNull(PkrFormatter.parsePaisa("-100"))
        assertNull(PkrFormatter.parsePaisa("+100"))
        assertNull(PkrFormatter.parsePaisa("12.345")) // More than 2 decimals
        assertNull(PkrFormatter.parsePaisa("12.34.56")) // Multiple dots
        assertNull(PkrFormatter.parsePaisa("abc"))
        assertNull(PkrFormatter.parsePaisa("12a"))
        assertNull(PkrFormatter.parsePaisa(".50")) // Missing whole part
    }

    @Test
    fun testKeypadBufferToPaisa() {
        assertEquals(0L, PkrFormatter.keypadBufferToPaisa(""))
        assertEquals(0L, PkrFormatter.keypadBufferToPaisa("."))
        assertEquals(150000L, PkrFormatter.keypadBufferToPaisa("1500"))
        assertEquals(150050L, PkrFormatter.keypadBufferToPaisa("1500.5"))
    }

    @Test
    fun testRoundTripParseAndFormat() {
        val originalPaisa = 459950L // ₨ 4,599.50
        val formatted = PkrFormatter.formatPaisa(originalPaisa) // "₨ 4,599.50"
        val rawNumberString = formatted.removePrefix("₨ ").replace(",", "") // "4599.50"
        val parsed = PkrFormatter.parsePaisa(rawNumberString)
        assertEquals(originalPaisa, parsed)
    }

    @Test
    fun testAddRupeesToKeypadBufferPreservesDecimalsAndClampsOverflow() {
        assertEquals("500", PkrFormatter.addRupeesToKeypadBuffer("", 500L))
        assertEquals("600.50", PkrFormatter.addRupeesToKeypadBuffer("100.5", 500L))
        assertEquals("1100.75", PkrFormatter.addRupeesToKeypadBuffer("100.75", 1000L))
        assertEquals("100.5", PkrFormatter.addRupeesToKeypadBuffer("100.5", 0L))
        assertEquals("999999999.99", PkrFormatter.addRupeesToKeypadBuffer("999999990", 5000L))
    }
}
