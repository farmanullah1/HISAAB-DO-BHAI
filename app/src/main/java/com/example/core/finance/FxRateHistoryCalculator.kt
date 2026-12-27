package com.example.core.finance

import com.example.data.model.AccountEntity
import com.example.data.model.FxRateSnapshotEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class FxCurrencyHistorySummary(
    val currencyCode: String,
    val latestSnapshot: FxRateSnapshotEntity,
    val previousSnapshot: FxRateSnapshotEntity?,
    val deltaPercent: Double?,
    val impliedUnrealizedDeltaPaisa: Long?,
    val entries: List<FxRateSnapshotEntity>
)

data class FxTrendPoint(
    val epochDay: Long,
    val rateMicros: Long,
    val percentChange: Double
)

data class FxCurrencyTrendSeries(
    val currencyCode: String,
    val points: List<FxTrendPoint>
)

/**
 * Pure-Kotlin helper that groups dated offline FX rate snapshots by currency,
 * computes latest vs. previous rate delta %, and estimates unrealized PKR impact
 * across current active holdings in that currency.
 */
object FxRateHistoryCalculator {

    private val SHORT_DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

    fun summarize(
        snapshots: List<FxRateSnapshotEntity>,
        accounts: List<AccountEntity> = emptyList(),
        balancesByAccountId: Map<Long, Long> = emptyMap()
    ): List<FxCurrencyHistorySummary> {
        if (snapshots.isEmpty()) return emptyList()

        val holdingsByCurrency = accounts
            .filter { !it.isArchived && !it.currencyCode.equals("PKR", ignoreCase = true) }
            .groupBy { it.currencyCode.uppercase() }
            .mapValues { (_, list) ->
                list.sumOf { balancesByAccountId[it.id] ?: it.openingBalancePaisa }
            }

        return snapshots
            .filter { !it.currencyCode.equals("PKR", ignoreCase = true) && it.rateMicros > 0L }
            .groupBy { it.currencyCode.uppercase() }
            .mapNotNull { (code, group) ->
                val sorted = group.sortedWith(
                    compareByDescending<FxRateSnapshotEntity> { it.epochDay }
                        .thenByDescending { it.id }
                )
                val latest = sorted.firstOrNull() ?: return@mapNotNull null
                val previous = sorted.getOrNull(1)
                val deltaPct = previous?.takeIf { it.rateMicros > 0L }?.let { prev ->
                    ((latest.rateMicros - prev.rateMicros).toDouble() / prev.rateMicros.toDouble()) * 100.0
                }
                val holdingMinor = holdingsByCurrency[code] ?: 0L
                val unrealizedDeltaPaisa = if (previous != null && holdingMinor != 0L) {
                    val latestPkr = ((holdingMinor.toDouble() * latest.rateMicros.toDouble()) / 1_000_000.0).toLong()
                    val prevPkr = ((holdingMinor.toDouble() * previous.rateMicros.toDouble()) / 1_000_000.0).toLong()
                    latestPkr - prevPkr
                } else {
                    null
                }
                FxCurrencyHistorySummary(
                    currencyCode = code,
                    latestSnapshot = latest,
                    previousSnapshot = previous,
                    deltaPercent = deltaPct,
                    impliedUnrealizedDeltaPaisa = unrealizedDeltaPaisa,
                    entries = sorted
                )
            }
            .sortedBy { it.currencyCode }
    }

    fun formatEpochDay(epochDay: Long): String =
        runCatching { LocalDate.ofEpochDay(epochDay).format(SHORT_DATE_FMT) }.getOrDefault("—")

    fun formatDeltaPercent(deltaPercent: Double): String {
        val sign = if (deltaPercent > 0.0) "+" else ""
        return String.format(Locale.US, "%s%.2f%%", sign, deltaPercent)
    }

    fun parseRateToMicros(rawRate: String): Long? {
        val cleaned = rawRate.trim().replace(",", "")
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (!parsed.isFinite() || parsed <= 0.0) return null
        return (parsed * 1_000_000.0).toLong().takeIf { it > 0L }
    }

    /**
     * Returns age in days since [rateUpdatedEpochDay], or null if never dated.
     */
    fun rateAgeDays(rateUpdatedEpochDay: Long?, todayEpochDay: Long = LocalDate.now().toEpochDay()): Long? =
        rateUpdatedEpochDay?.let { (todayEpochDay - it).coerceAtLeast(0L) }

    fun toCsv(snapshots: List<FxRateSnapshotEntity>): String {
        val header = "date,currency,rate_pkr,note"
        val sorted = snapshots.sortedWith(
            compareByDescending<FxRateSnapshotEntity> { it.epochDay }
                .thenBy { it.currencyCode }
                .thenByDescending { it.id }
        )
        val rows = sorted.map { snap ->
            val dateStr = runCatching { LocalDate.ofEpochDay(snap.epochDay).toString() }.getOrDefault("")
            val rateStr = String.format(Locale.US, "%.6f", snap.rateMicros / 1_000_000.0)
            val safeNote = snap.note.replace("\"", "\"\"")
            val noteCell = if (safeNote.contains(',') || safeNote.contains('\n') || safeNote.contains('"')) {
                "\"$safeNote\""
            } else {
                safeNote
            }
            "$dateStr,${snap.currencyCode.uppercase()},$rateStr,$noteCell"
        }
        return (listOf(header) + rows).joinToString(separator = "\n")
    }

    fun writeAndShareCsv(context: android.content.Context, snapshots: List<FxRateSnapshotEntity>): Result<java.io.File> = runCatching {
        require(snapshots.isNotEmpty()) { "No FX rate snapshots to export" }
        val dir = java.io.File(context.cacheDir, "statements").apply { mkdirs() }
        val file = java.io.File(dir, "fx_rate_history_${System.currentTimeMillis()}.csv")
        file.writeText(toCsv(snapshots), Charsets.UTF_8)
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            putExtra(android.content.Intent.EXTRA_SUBJECT, "FX Rate History — Hisaab Do Bhai")
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = android.content.Intent.createChooser(intent, "Export FX Rate History (CSV)").apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        file
    }

    /**
     * Parses RFC-4180 CSV lines formatted as `date,currency,rate_pkr,note` (header optional).
     */
    fun parseCsv(csvText: String): List<FxRateSnapshotEntity> {
        if (csvText.isBlank()) return emptyList()
        val results = mutableListOf<FxRateSnapshotEntity>()
        csvText.lineSequence().forEachIndexed { idx, rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEachIndexed
            val cols = parseCsvLine(line)
            if (cols.size < 3) return@forEachIndexed
            if (idx == 0 && cols[0].equals("date", ignoreCase = true)) return@forEachIndexed
            val epochDay = runCatching { LocalDate.parse(cols[0].trim()).toEpochDay() }.getOrNull()
                ?: return@forEachIndexed
            val code = cols[1].trim().uppercase(Locale.US).take(8)
            if (code.isEmpty() || code == "PKR") return@forEachIndexed
            val rateMicros = parseRateToMicros(cols[2]) ?: return@forEachIndexed
            val note = cols.getOrNull(3)?.trim()?.take(120).orEmpty()
            results.add(
                FxRateSnapshotEntity(
                    currencyCode = code,
                    rateMicros = rateMicros,
                    epochDay = epochDay,
                    note = note
                )
            )
        }
        return results
    }

    /**
     * Builds normalized % change series per currency for side-by-side trend comparison.
     */
    fun buildComparisonSeries(
        summaries: List<FxCurrencyHistorySummary>,
        windowDays: Int? = null,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): List<FxCurrencyTrendSeries> {
        val minEpochDay = windowDays?.let { todayEpochDay - it.toLong() }
        return summaries.mapNotNull { summary ->
            val asc = summary.entries
                .filter { it.rateMicros > 0L && (minEpochDay == null || it.epochDay >= minEpochDay) }
                .sortedWith(compareBy<FxRateSnapshotEntity> { it.epochDay }.thenBy { it.id })
                .distinctBy { it.epochDay }
            if (asc.size < 2) return@mapNotNull null
            val baseRate = asc.first().rateMicros.toDouble()
            if (baseRate <= 0.0) return@mapNotNull null
            FxCurrencyTrendSeries(
                currencyCode = summary.currencyCode,
                points = asc.map { snap ->
                    FxTrendPoint(
                        epochDay = snap.epochDay,
                        rateMicros = snap.rateMicros,
                        percentChange = ((snap.rateMicros.toDouble() - baseRate) / baseRate) * 100.0
                    )
                }
            )
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out.add(sb.toString())
                    sb.setLength(0)
                }
                else -> sb.append(ch)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }
}


