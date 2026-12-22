package com.example.domain

import com.example.data.model.TransactionType
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Pure domain functions for Pakistani Rupee (PKR) money representation.
 * All amounts are stored as Long paisa (1 PKR = 100 paisa).
 * Floating-point numbers are strictly forbidden for monetary calculations.
 */
@Deprecated(
    message = "Use com.example.core.money.Money and com.example.core.money.PkrFormatter instead",
    replaceWith = ReplaceWith("PkrFormatter", "com.example.core.money.PkrFormatter")
)
object Money {

    private val pkrFormat: DecimalFormat = run {
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
        DecimalFormat("#,##0.00", symbols)
    }

    /**
     * Formats paisa as standard PKR string: e.g. 123456L -> "Rs. 1,234.56"
     */
    fun formatPkr(paisa: Long): String {
        val isNegative = paisa < 0
        val absPaisa = kotlin.math.abs(paisa)
        val rupees = absPaisa / 100
        val remainingPaisa = absPaisa % 100
        val formatted = "${pkrFormat.format(rupees).substringBefore('.')}.${String.format(Locale.US, "%02d", remainingPaisa)}"
        return if (isNegative) "-Rs. $formatted" else "Rs. $formatted"
    }

    /**
     * Formats paisa with transaction type sign:
     * INCOME -> "+Rs. 500.00"
     * EXPENSE -> "-Rs. 250.00"
     * TRANSFER -> "Rs. 300.00"
     */
    fun formatSigned(paisa: Long, type: TransactionType): String {
        val absPaisa = kotlin.math.abs(paisa)
        val base = formatPkr(absPaisa)
        return when (type) {
            TransactionType.INCOME,
            TransactionType.DEBT_BORROWED,
            TransactionType.DEBT_REPAYMENT_IN -> "+$base"

            TransactionType.EXPENSE,
            TransactionType.DEBT_LENT,
            TransactionType.DEBT_REPAYMENT_OUT -> "-$base"

            TransactionType.TRANSFER -> base
        }
    }

    /**
     * Parses a user input string into paisa (Long).
     * Accept: "0", "100", "100.5", "1234.56" (including Unicode digits via core Money.normalizeDigits).
     * Reject: negative, >2 decimals, blank, non-numeric, multiple dots, overflow.
     * Returns null on invalid (never throws).
     */
    fun parsePaisa(input: String): Long? {
        val trimmed = com.example.core.money.Money.normalizeDigits(input.trim())
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("-") || trimmed.startsWith("+")) return null

        val parts = trimmed.split('.')
        if (parts.size > 2) return null

        val wholePartStr = parts[0]
        if (wholePartStr.isEmpty()) return null
        if (!wholePartStr.all { it in '0'..'9' }) return null

        val wholeRupees = wholePartStr.toLongOrNull() ?: return null

        val fractionPaisa = if (parts.size == 2) {
            val fractionStr = parts[1]
            if (!fractionStr.all { it in '0'..'9' }) return null
            when (fractionStr.length) {
                0 -> 0L
                1 -> (fractionStr + "0").toLong()
                2 -> fractionStr.toLong()
                else -> return null
            }
        } else {
            0L
        }

        return runCatching {
            val wholePaisa = Math.multiplyExact(wholeRupees, com.example.core.money.Money.PAISA_PER_RUPEE)
            com.example.core.money.Money.addExact(wholePaisa, fractionPaisa)
        }.getOrNull()
    }

    /**
     * Converts raw keypad string buffer (e.g. "1250", "45.5") into paisa if valid.
     */
    fun keypadBufferToPaisa(buffer: String): Long {
        if (buffer.isEmpty() || buffer == ".") return 0L
        return parsePaisa(buffer) ?: 0L
    }

    /**
     * Converts raw paisa (Long) into a standard decimal string (e.g. 10000L -> "100", 12345L -> "123.45").
     */
    fun toDecimalString(paisa: Long): String {
        val rupees = paisa / com.example.core.money.Money.PAISA_PER_RUPEE
        val remainingPaisa = paisa % com.example.core.money.Money.PAISA_PER_RUPEE
        return if (remainingPaisa == 0L) "$rupees" else "$rupees.${String.format(Locale.US, "%02d", remainingPaisa)}"
    }

    /**
     * Safely increments a keypad string buffer by whole PKR without dropping fractional paisa
     * or overflowing Int.
     */
    fun addRupeesToKeypadBuffer(buffer: String, incrementRupees: Long): String {
        if (incrementRupees <= 0L) return buffer
        val currentPaisa = keypadBufferToPaisa(buffer)
        val maxPaisa = 999_999_999_99L
        val deltaPaisa = if (incrementRupees > maxPaisa / com.example.core.money.Money.PAISA_PER_RUPEE) {
            maxPaisa
        } else {
            Math.multiplyExact(incrementRupees, com.example.core.money.Money.PAISA_PER_RUPEE)
        }
        val sum = if (currentPaisa > maxPaisa - deltaPaisa) maxPaisa else com.example.core.money.Money.addExact(currentPaisa, deltaPaisa)
        return if (sum == 0L) "" else toDecimalString(sum)
    }
}
