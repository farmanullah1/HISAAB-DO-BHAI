package com.example.core

import com.example.core.sms.BankMessageParser
import com.example.core.sms.Confidence
import com.example.core.sms.CustomBankRule
import com.example.core.sms.CustomBankRuleCodec
import com.example.core.sms.ParsedDirection
import com.example.core.sms.RegexValidationResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankMessageParserTest {

    @Test
    fun parse_easypaisaDebitMessage() {
        val syntheticSms = "Easypaisa: Trx ID 2490123456. You have sent Rs. 1,500.00 to MUHAMMAD ALI on 28-10-2026 14:32:10. Fee Rs. 0.00. Balance: Rs. 14,250.00"
        val result = BankMessageParser.parse(syntheticSms)

        assertEquals("Easypaisa", result.bankGuess)
        assertEquals(ParsedDirection.DEBIT, result.direction.value)
        assertEquals(Confidence.FOUND, result.direction.confidence)
        assertEquals(150000L, result.amountPaisa.value) // Rs. 1,500.00 = 150,000 paisa
        assertEquals(Confidence.FOUND, result.amountPaisa.confidence)
        assertEquals("MUHAMMAD ALI", result.merchantOrRecipient.value)
        assertEquals(Confidence.FOUND, result.merchantOrRecipient.confidence)
        assertNotNull(result.dateTime.value)
        assertEquals(2026, result.dateTime.value?.year)
        assertEquals(10, result.dateTime.value?.monthValue)
        assertEquals(28, result.dateTime.value?.dayOfMonth)
        assertEquals(14, result.dateTime.value?.hour)
        assertEquals(32, result.dateTime.value?.minute)
        assertTrue(result.fingerprint.isNotEmpty())
        assertTrue(!result.amountPaisa.reason.isNullOrBlank())
        assertTrue(!result.direction.reason.isNullOrBlank())
    }

    @Test
    fun parse_jazzcashCreditMessage() {
        val syntheticSms = "You have received Rs. 5,000 from FATIMA on JazzCash. Trx ID 129381283, 24-10-2026 12:00. New Balance: Rs. 25,000"
        val result = BankMessageParser.parse(syntheticSms)

        assertEquals("JazzCash", result.bankGuess)
        assertEquals(ParsedDirection.CREDIT, result.direction.value)
        assertEquals(Confidence.FOUND, result.direction.confidence)
        assertEquals(500000L, result.amountPaisa.value) // Rs. 5,000 = 500,000 paisa
        assertEquals("FATIMA", result.merchantOrRecipient.value)
        assertEquals(Confidence.FOUND, result.merchantOrRecipient.confidence)
        assertEquals(24, result.dateTime.value?.dayOfMonth)
        assertEquals(12, result.dateTime.value?.hour)
    }

    @Test
    fun parse_meezanCardDebitWithLast4() {
        val syntheticSms = "Meezan Bank: Your A/C ending 4567 has been debited by PKR 3,450.00 on 26-Oct-2026 19:45 at IMTIAZ SUPER MARKET. Available Balance PKR 82,100.00"
        val result = BankMessageParser.parse(syntheticSms)

        assertEquals("Meezan Bank", result.bankGuess)
        assertEquals(ParsedDirection.DEBIT, result.direction.value)
        assertEquals(345000L, result.amountPaisa.value)
        assertEquals("4567", result.last4.value)
        assertEquals(Confidence.FOUND, result.last4.confidence)
        assertEquals("IMTIAZ SUPER MARKET", result.merchantOrRecipient.value)
        assertEquals(2026, result.dateTime.value?.year)
        assertEquals(10, result.dateTime.value?.monthValue)
        assertEquals(26, result.dateTime.value?.dayOfMonth)
        assertEquals(19, result.dateTime.value?.hour)
        assertEquals(45, result.dateTime.value?.minute)
    }

    @Test
    fun parse_sadapayAndNayapayAndHblAlerts() {
        val sadapay = BankMessageParser.parse(
            "SadaPay: You spent PKR 1,250/- at SHELL FUEL STATION on 03-11-2026 09:15. Ref 8812"
        )
        assertEquals("SadaPay", sadapay.bankGuess)
        assertEquals(ParsedDirection.DEBIT, sadapay.direction.value)
        assertEquals(125000L, sadapay.amountPaisa.value)
        assertEquals("SHELL FUEL STATION", sadapay.merchantOrRecipient.value)
        assertEquals(Confidence.FOUND, sadapay.overallConfidence)

        val nayapay = BankMessageParser.parse(
            "NayaPay: Rs. 12,000.00 credited to your wallet from AHMED KHAN via Raast on 05-11-2026 18:10"
        )
        assertEquals("NayaPay", nayapay.bankGuess)
        assertEquals(ParsedDirection.CREDIT, nayapay.direction.value)
        assertEquals(1200000L, nayapay.amountPaisa.value)
        assertEquals("AHMED KHAN", nayapay.merchantOrRecipient.value)

        val ublBill = BankMessageParser.parse(
            "UBL: Bill payment of Rs. 4,200 for LESCO on 10-Nov-2026. Card *9981"
        )
        assertEquals("UBL", ublBill.bankGuess)
        assertEquals(ParsedDirection.DEBIT, ublBill.direction.value)
        assertEquals(420000L, ublBill.amountPaisa.value)
        assertEquals("9981", ublBill.last4.value)
        assertEquals("LESCO", ublBill.merchantOrRecipient.value)
        assertEquals(Confidence.GUESSED, ublBill.dateTime.confidence)
    }

    @Test
    fun parse_customRuleAndInvalidRegexFallback() {
        val rule = CustomBankRule(
            id = "r1",
            label = "Bank of Khyber",
            senderOrKeyword = "BOK-ALERT",
            directionOverride = "CREDIT",
            amountRegex = """Amt:\s*([0-9,]+(?:\.[0-9]{1,2})?)""",
            merchantRegex = """From:\s*([A-Za-z0-9 ]+?)(?=\s+On|$)"""
        )
        val parsed = BankMessageParser.parse(
            "BOK-ALERT Amt: 7,500 From: ZAID TRADERS On 12-11-2026 10:05",
            customRules = listOf(rule)
        )
        assertEquals("Bank of Khyber", parsed.bankGuess)
        assertEquals("Bank of Khyber", parsed.matchedRuleLabel)
        assertEquals(ParsedDirection.CREDIT, parsed.direction.value)
        assertEquals(750000L, parsed.amountPaisa.value)
        assertEquals("ZAID TRADERS", parsed.merchantOrRecipient.value)

        // Broken regex inside custom rule must not throw
        val badRule = rule.copy(id = "r2", amountRegex = "[unclosed", merchantRegex = "(broken")
        val fallback = BankMessageParser.parse("BOK-ALERT PKR 900 paid to KIRYANA", listOf(badRule))
        assertEquals(90000L, fallback.amountPaisa.value)

        val roundTrip = CustomBankRuleCodec.decodeList(CustomBankRuleCodec.encodeList(listOf(rule)))
        assertEquals(1, roundTrip.size)
        assertEquals("Bank of Khyber", roundTrip.first().label)
    }

    @Test
    fun parse_fingerprintIsConsistentAndUnique() {
        val fp1 = BankMessageParser.computeFingerprint(150000L, "DEBIT", "4567", "202610281430", "imtiaz")
        val fp2 = BankMessageParser.computeFingerprint(150000L, "DEBIT", "4567", "202610281430", "imtiaz")
        val fpDifferent = BankMessageParser.computeFingerprint(150000L, "DEBIT", "4567", "202610281431", "imtiaz")

        assertEquals(fp1, fp2)
        org.junit.Assert.assertNotEquals(fp1, fpDifferent)
        assertEquals(64, fp1.length) // SHA-256 hex string is 64 chars
    }

    @Test
    fun validateCustomRegex_rejectsReDoSNestedQuantifiersAndWildcards_acceptsSafePatterns() {
        val redos1 = BankMessageParser.validateCustomRegex("""(.*)+""")
        assertTrue(redos1 is RegexValidationResult.Invalid)

        val redos2 = BankMessageParser.validateCustomRegex("""([a-z]+)+$""")
        assertTrue(redos2 is RegexValidationResult.Invalid)

        val redos3 = BankMessageParser.validateCustomRegex("""(a|aa)+""")
        assertTrue(redos3 is RegexValidationResult.Invalid)

        val redos4 = BankMessageParser.validateCustomRegex("""\d+.*\d+.*\d+.*\d+""") // ok unless .*.*
        val repeatedWildcards = BankMessageParser.validateCustomRegex("""Amt:\s*.*.*([0-9]+)""")
        assertTrue(repeatedWildcards is RegexValidationResult.Invalid)

        val backref = BankMessageParser.validateCustomRegex("""(\d+)\1""")
        assertTrue(backref is RegexValidationResult.Invalid)

        val tooLong = BankMessageParser.validateCustomRegex("a".repeat(161))
        assertTrue(tooLong is RegexValidationResult.Invalid)

        val validAmt = BankMessageParser.validateCustomRegex("""Amt:\s*([0-9,]+(?:\.[0-9]{1,2})?)""")
        assertEquals(RegexValidationResult.Valid, validAmt)
    }

    @Test
    fun parseAsync_skipsUnsafeCustomRegexAndReturnsQuickly() = runBlocking {
        val evilRule = CustomBankRule(
            id = "evil",
            label = "EvilBank",
            senderOrKeyword = "EVIL",
            amountRegex = """(a+)+b""",
            merchantRegex = """(.*)+"""
        )
        val input = "EVIL: " + "a".repeat(40) + "! Rs. 2,500 paid to CAFE on 01-11-2026"
        val startMs = System.currentTimeMillis()
        val parsed = BankMessageParser.parseAsync(input, customRules = listOf(evilRule))
        val elapsedMs = System.currentTimeMillis() - startMs

        assertTrue("ReDoS custom rule must not stall parser (took ${elapsedMs}ms)", elapsedMs < 1_000L)
        assertEquals(250_000L, parsed.amountPaisa.value)
        assertEquals("CAFE", parsed.merchantOrRecipient.value)
    }
}

