package com.example.core

import com.example.core.sms.BankMessageParser
import com.example.core.sms.Confidence
import com.example.core.sms.ParsedDirection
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
    fun parse_fingerprintIsConsistentAndUnique() {
        val fp1 = BankMessageParser.computeFingerprint(150000L, "DEBIT", "4567", "202610281430", "imtiaz")
        val fp2 = BankMessageParser.computeFingerprint(150000L, "DEBIT", "4567", "202610281430", "imtiaz")
        val fpDifferent = BankMessageParser.computeFingerprint(150000L, "DEBIT", "4567", "202610281431", "imtiaz")

        assertEquals(fp1, fp2)
        org.junit.Assert.assertNotEquals(fp1, fpDifferent)
        assertEquals(64, fp1.length) // SHA-256 hex string is 64 chars
    }
}
