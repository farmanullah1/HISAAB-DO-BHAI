package com.example.core.finance

import com.example.data.model.AccountEntity
import java.time.LocalDate

/**
 * Aggregated offline foreign-currency exposure row for Net Worth breakdown.
 */
data class CurrencyExposureRow(
    val currencyCode: String,
    val walletCount: Int,
    val nativeTotalMinor: Long,
    val fxRateMicros: Long,
    val pkrEquivalentPaisa: Long,
    val latestRateEpochDay: Long?,
    val isRateStale: Boolean,
    val primaryAccountId: Long
)

object CurrencyExposureCalculator {

    const val STALE_THRESHOLD_DAYS: Long = 30L

    fun calculate(
        accounts: List<AccountEntity>,
        balancesByAccountId: Map<Long, Long>,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): List<CurrencyExposureRow> {
        val active = accounts.filter { !it.isArchived }
        if (active.isEmpty()) return emptyList()

        return active
            .groupBy { it.currencyCode.uppercase().ifBlank { "PKR" } }
            .map { (code, group) ->
                val nativeSum = group.sumOf { balancesByAccountId[it.id] ?: it.openingBalancePaisa }
                val latestRateDay = group.mapNotNull { it.rateUpdatedEpochDay }.maxOrNull()
                val representativeRate = if (code == "PKR") {
                    1_000_000L
                } else {
                    group.maxByOrNull { it.rateUpdatedEpochDay ?: Long.MIN_VALUE }?.fxRateMicros
                        ?.takeIf { it > 0L } ?: 1_000_000L
                }
                val pkrSum = group.sumOf { acc ->
                    val bal = balancesByAccountId[acc.id] ?: acc.openingBalancePaisa
                    if (code == "PKR") {
                        bal
                    } else {
                        val rate = acc.fxRateMicros.takeIf { it > 0L } ?: 1_000_000L
                        ((bal.toDouble() * rate.toDouble()) / 1_000_000.0).toLong()
                    }
                }
                val isStale = code != "PKR" && (
                    latestRateDay == null || (todayEpochDay - latestRateDay) > STALE_THRESHOLD_DAYS
                )
                CurrencyExposureRow(
                    currencyCode = code,
                    walletCount = group.size,
                    nativeTotalMinor = nativeSum,
                    fxRateMicros = representativeRate,
                    pkrEquivalentPaisa = pkrSum,
                    latestRateEpochDay = latestRateDay,
                    isRateStale = isStale,
                    primaryAccountId = group.first().id
                )
            }
            .sortedWith(compareByDescending<CurrencyExposureRow> { it.currencyCode == "PKR" }
                .thenByDescending { kotlin.math.abs(it.pkrEquivalentPaisa) })
    }

    fun hasForeignCurrency(accounts: List<AccountEntity>): Boolean =
        accounts.any { !it.isArchived && !it.currencyCode.equals("PKR", ignoreCase = true) }

    fun formatRatePerUnit(fxRateMicros: Long): String {
        val rate = fxRateMicros.coerceAtLeast(1L) / 1_000_000.0
        return String.format(java.util.Locale.US, "Rs %.2f", rate)
    }
}
