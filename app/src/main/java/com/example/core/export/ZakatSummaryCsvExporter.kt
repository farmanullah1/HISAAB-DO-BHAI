package com.example.core.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.core.zakat.ZakatYearComparisonPoint
import java.io.File
import java.io.StringWriter

/**
 * Exports annual Zakat & Nisab comparison snapshots as a UTF-8 BOM, formula-safe CSV
 * via [CsvWriter] into cacheDir/statements/ and shares via [FileProvider].
 */
object ZakatSummaryCsvExporter {

    private val HEADER = listOf(
        "year",
        "standard",
        "nisab_reached",
        "eligible_wealth_pkr",
        "nisab_threshold_pkr",
        "zakat_payable_pkr",
        "zakat_paid_pkr",
        "remaining_pkr"
    )

    fun buildCsv(
        points: List<ZakatYearComparisonPoint>,
        includeAmounts: Boolean = true
    ): String {
        val sw = StringWriter()
        CsvWriter.writeBom(sw)
        CsvWriter.writeRow(sw, HEADER)
        points.sortedByDescending { it.year }.forEach { pt ->
            val remaining = (pt.zakatPayablePaisa - pt.zakatPaidPaisa).coerceAtLeast(0L)
            val eligible = if (includeAmounts) CsvWriter.amount(pt.eligibleWealthPaisa) else "HIDDEN"
            val nisab = if (includeAmounts) CsvWriter.amount(pt.nisabThresholdPaisa) else "HIDDEN"
            val payable = if (includeAmounts) CsvWriter.amount(pt.zakatPayablePaisa) else "HIDDEN"
            val paid = if (includeAmounts) CsvWriter.amount(pt.zakatPaidPaisa) else "HIDDEN"
            val rem = if (includeAmounts) CsvWriter.amount(remaining) else "HIDDEN"

            CsvWriter.writeRow(
                sw,
                listOf(
                    pt.year.toString(),
                    CsvWriter.safeText(pt.standard),
                    if (pt.nisabReached) "YES" else "NO",
                    eligible,
                    nisab,
                    payable,
                    paid,
                    rem
                )
            )
        }
        return sw.toString()
    }

    fun exportToFile(
        points: List<ZakatYearComparisonPoint>,
        outFile: File,
        includeAmounts: Boolean = true
    ): File {
        require(points.isNotEmpty()) { "No Zakat history available to export" }
        outFile.parentFile?.mkdirs()
        outFile.writeText(buildCsv(points, includeAmounts), Charsets.UTF_8)
        return outFile
    }

    fun exportAndShare(
        context: Context,
        points: List<ZakatYearComparisonPoint>,
        includeAmounts: Boolean = true
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val file = File(dir, "zakat_summary_${System.currentTimeMillis()}.csv")
        exportToFile(points, file, includeAmounts)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Annual Zakat Summary (${points.size} years) — Hisaab Do Bhai")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Zakat Summary CSV").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        file
    }
}
