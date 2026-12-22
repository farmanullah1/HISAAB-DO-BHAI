package com.example.core.money

import java.math.BigInteger
import java.util.Locale

/**
 * Pure-integer multi-currency helpers using scaled `fxRateMicros`
 * (`1_000_000L` = 1.000000 PKR per 1.00 native currency unit).
 *
 * Example: Rs 278.50 per 1 USD -> `fxRateMicros = 278_500_000L`.
 * No Double or Float arithmetic is used anywhere.
 */
object CurrencyConverter {
    const val BASE_CURRENCY = "PKR"
    const val RATE_SCALE = 1_000_000L

    data class CurrencyPreset(
        val code: String,
        val symbol: String,
        val label: String
    )

    val PRESETS: List<CurrencyPreset> = listOf(
        CurrencyPreset("PKR", "₨", "Pakistani Rupee"),
        CurrencyPreset("USD", "$", "US Dollar"),
        CurrencyPreset("GBP", "£", "British Pound"),
        CurrencyPreset("EUR", "€", "Euro"),
        CurrencyPreset("SAR", "SAR", "Saudi Riyal"),
        CurrencyPreset("AED", "AED", "UAE Dirham"),
        CurrencyPreset("CAD", "C$", "Canadian Dollar")
    )

    fun normalizeCode(raw: String?): String {
        val clean = raw.orEmpty().trim().uppercase(Locale.ROOT).filter { it in 'A'..'Z' }
        return if (clean.length == 3) clean else BASE_CURRENCY
    }

    fun symbolFor(code: String): String {
        val norm = normalizeCode(code)
        return PRESETS.firstOrNull { it.code == norm }?.symbol ?: norm
    }

    fun isBaseCurrency(code: String): Boolean = normalizeCode(code) == BASE_CURRENCY

    /**
     * Converts native minor units (e.g. cents) into PKR paisa using pure BigInteger
     * half-up rounding so zero precision is lost and Long overflow is impossible.
     */
    fun toPkrPaisa(nativeMinorUnits: Long, currencyCode: String, fxRateMicros: Long): Long {
        if (isBaseCurrency(currencyCode)) return nativeMinorUnits
        require(fxRateMicros > 0L) { "FX rate must be positive" }
        if (nativeMinorUnits == 0L) return 0L
        val negative = nativeMinorUnits < 0L
        val absNative = if (negative) BigInteger.valueOf(nativeMinorUnits).negate() else BigInteger.valueOf(nativeMinorUnits)
        val scale = BigInteger.valueOf(RATE_SCALE)
        val halfScale = scale.divide(BigInteger.valueOf(2L))
        val result = absNative.multiply(BigInteger.valueOf(fxRateMicros)).add(halfScale).divide(scale)
        val clamped = result.min(BigInteger.valueOf(Long.MAX_VALUE)).toLong()
        return if (negative) -clamped else clamped
    }

    /**
     * Parses a user-entered decimal rate (e.g. "278.50" or "74.25") into exact `fxRateMicros`.
     * Accepts up to 6 fractional digits; rejects zero, negative, or non-numeric strings.
     */
    fun parseRateToMicros(input: String): Long? {
        val normalized = Money.normalizeDigits(input.trim()).replace(",", "")
        if (normalized.isEmpty()) return null
        val parts = normalized.split(".")
        if (parts.size > 2) return null
        val intPart = parts[0].ifEmpty { "0" }
        val fracPart = if (parts.size == 2) parts[1] else ""
        if (!intPart.all { it.isDigit() } || !fracPart.all { it.isDigit() }) return null
        if (fracPart.length > 6) return null
        val whole = intPart.toLongOrNull() ?: return null
        val fracPadded = fracPart.padEnd(6, '0').toLongOrNull() ?: return null
        val micros = runCatching {
            Math.addExact(Math.multiplyExact(whole, RATE_SCALE), fracPadded)
        }.getOrNull() ?: return null
        return micros.takeIf { it > 0L }
    }

    fun formatRate(fxRateMicros: Long): String {
        if (fxRateMicros <= 0L) return "0"
        val whole = fxRateMicros / RATE_SCALE
        val frac = (fxRateMicros % RATE_SCALE).toString().padStart(6, '0').trimEnd('0')
        return if (frac.isEmpty()) whole.toString() else "$whole.$frac"
    }

    fun formatNative(minorUnits: Long, currencyCode: String): String {
        val code = normalizeCode(currencyCode)
        if (code == BASE_CURRENCY) return PkrFormatter.format(minorUnits)
        require(minorUnits != Long.MIN_VALUE) { "amount cannot be Long.MIN_VALUE" }
        val negative = minorUnits < 0L
        val abs = if (negative) -minorUnits else minorUnits
        val whole = abs / 100L
        val frac = (abs % 100L).toInt()
        val sym = symbolFor(code)
        val sign = if (negative) "-" else ""
        val formattedWhole = "%,d".format(Locale.US, whole)
        return "$sign$sym $formattedWhole.%02d".format(Locale.US, frac)
    }
}
