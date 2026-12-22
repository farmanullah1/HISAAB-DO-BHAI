package com.example.core.money

enum class CurrencyStyle(val prefix: String) {
    SYMBOL("₨ "),
    RS("Rs "),
    PKR("PKR ")
}

object PkrFormatter {

    /**
     * Formats integer paisa with South Asian lakh/crore grouping: e.g. 123456700 -> "₨ 12,34,567"
     */
    fun format(paisa: Long, style: CurrencyStyle = CurrencyStyle.SYMBOL, signed: Boolean = false): String {
        require(paisa != Long.MIN_VALUE) { "paisa cannot be Long.MIN_VALUE" }
        val negative = paisa < 0
        val abs = if (negative) -paisa else paisa
        val rupees = abs / 100
        val frac = (abs % 100).toInt()
        val body = group(rupees.toString()) + if (frac != 0) ".%02d".format(java.util.Locale.ROOT, frac) else ""
        val sign = when {
            negative -> "-"
            signed && paisa > 0 -> "+"
            else -> ""
        }
        return "$sign${style.prefix}$body"
    }

    fun formatPaisa(paisa: Long): String = format(paisa)

    fun formatSigned(paisa: Long, type: com.example.data.model.TransactionType): String {
        val absPaisa = if (paisa == Long.MIN_VALUE) 0L else kotlin.math.abs(paisa)
        val base = format(absPaisa)
        return when (type) {
            com.example.data.model.TransactionType.INCOME,
            com.example.data.model.TransactionType.DEBT_BORROWED,
            com.example.data.model.TransactionType.DEBT_REPAYMENT_IN -> "+$base"

            com.example.data.model.TransactionType.EXPENSE,
            com.example.data.model.TransactionType.DEBT_LENT,
            com.example.data.model.TransactionType.DEBT_REPAYMENT_OUT -> "-$base"

            com.example.data.model.TransactionType.TRANSFER -> base
        }
    }

    fun toDecimalString(paisa: Long): String {
        val sign = if (paisa < 0L) "-" else ""
        val absPaisa = if (paisa < 0L) -paisa else paisa
        val rupees = absPaisa / Money.PAISA_PER_RUPEE
        val remainingPaisa = absPaisa % Money.PAISA_PER_RUPEE
        return if (remainingPaisa == 0L) {
            "$sign$rupees"
        } else {
            "$sign$rupees.${"%02d".format(java.util.Locale.US, remainingPaisa)}"
        }
    }

    fun parsePaisa(input: String): Long? {
        val sanitized = Money.normalizeDigits(input.trim()).let { s ->
            if (s.endsWith(".")) s.dropLast(1) else s
        }
        return when (val res = Money.parse(sanitized, allowZero = true)) {
            is AmountParseResult.Success -> res.paisa
            is AmountParseResult.Failure -> null
        }
    }

    fun keypadBufferToPaisa(buffer: String): Long {
        if (buffer.isEmpty() || buffer == ".") return 0L
        return parsePaisa(buffer) ?: 0L
    }

    fun addRupeesToKeypadBuffer(buffer: String, incrementRupees: Long): String {
        if (incrementRupees <= 0L) return buffer
        val currentPaisa = keypadBufferToPaisa(buffer)
        val maxPaisa = 999_999_999_99L
        val deltaPaisa = if (incrementRupees > maxPaisa / Money.PAISA_PER_RUPEE) {
            maxPaisa
        } else {
            Math.multiplyExact(incrementRupees, Money.PAISA_PER_RUPEE)
        }
        val sum = if (currentPaisa > maxPaisa - deltaPaisa) {
            maxPaisa
        } else {
            Money.addExact(currentPaisa, deltaPaisa)
        }
        return if (sum == 0L) "" else toDecimalString(sum)
    }

    /**
     * 1234567 -> 12,34,567
     * Groups last 3 digits, then chunks remaining preceding digits by 2.
     */
    internal fun group(digits: String): String {
        if (digits.length <= 3) return digits
        val last3 = digits.takeLast(3)
        val rest = digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
        return "$rest,$last3"
    }
}
