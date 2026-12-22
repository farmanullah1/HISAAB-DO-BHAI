package com.example.core.money

import java.util.Locale

enum class NumberGrouping(val label: String) {
    LAKH_CRORE("Lakh (1,25,000)"),
    INTERNATIONAL("Intl (125,000)")
}

data class MoneyFormatConfig(
    val style: CurrencyStyle = CurrencyStyle.SYMBOL,
    val grouping: NumberGrouping = NumberGrouping.LAKH_CRORE,
    val showDecimals: Boolean = false
) {
    fun format(paisa: Long, signed: Boolean = false): String {
        require(paisa != Long.MIN_VALUE) { "paisa cannot be Long.MIN_VALUE" }
        val negative = paisa < 0L
        val abs = if (negative) -paisa else paisa
        val rupees = abs / 100L
        val frac = (abs % 100L).toInt()
        val grouped = when (grouping) {
            NumberGrouping.LAKH_CRORE -> PkrFormatter.group(rupees.toString())
            NumberGrouping.INTERNATIONAL -> "%,d".format(Locale.US, rupees)
        }
        val decimalSuffix = when {
            showDecimals -> ".%02d".format(Locale.ROOT, frac)
            frac != 0 -> ".%02d".format(Locale.ROOT, frac)
            else -> ""
        }
        val sign = when {
            negative -> "-"
            signed && paisa > 0L -> "+"
            else -> ""
        }
        return "$sign${style.prefix}$grouped$decimalSuffix"
    }

    fun formatNative(minorUnits: Long, currencyCode: String): String {
        if (CurrencyConverter.isBaseCurrency(currencyCode)) return format(minorUnits)
        return CurrencyConverter.formatNative(minorUnits, currencyCode)
    }

    fun sampleText(): String = format(12_34_567_00L)
}
