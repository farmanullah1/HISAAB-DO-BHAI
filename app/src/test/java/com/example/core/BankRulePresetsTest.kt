package com.example.core

import com.example.core.sms.BankMessageParser
import com.example.core.sms.BankRulePresets
import com.example.core.sms.ParsedDirection
import com.example.core.sms.RegexValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankRulePresetsTest {

    @Test
    fun allPresets_passReDoSValidationAndParseSampleSms() {
        assertTrue(BankRulePresets.all.size >= 5)
        for (preset in BankRulePresets.all) {
            val amountCheck = BankMessageParser.validateCustomRegex(preset.rule.amountRegex)
            assertTrue(
                "Amount regex failed for ${preset.id}: $amountCheck",
                amountCheck is RegexValidationResult.Valid
            )
            val merchantCheck = BankMessageParser.validateCustomRegex(preset.rule.merchantRegex)
            assertTrue(
                "Merchant regex failed for ${preset.id}: $merchantCheck",
                merchantCheck is RegexValidationResult.Valid
            )

            val parsed = BankMessageParser.parse(preset.sampleSms, listOf(preset.rule))
            assertNotNull("Expected parsed amount for ${preset.id}", parsed.amountPaisa.value)
            assertTrue("Amount must be positive for ${preset.id}", (parsed.amountPaisa.value ?: 0L) > 0L)

            val expectedDirection = if (preset.rule.directionOverride == "CREDIT") {
                ParsedDirection.CREDIT
            } else {
                ParsedDirection.DEBIT
            }
            assertEquals("Direction mismatch for ${preset.id}", expectedDirection, parsed.direction.value)
        }
    }
}
