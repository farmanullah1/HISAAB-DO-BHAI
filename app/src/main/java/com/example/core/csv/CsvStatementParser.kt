package com.example.core.csv

import com.example.core.money.AmountParseResult
import com.example.core.money.Money
import com.example.data.model.TransactionType
import java.security.MessageDigest
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CsvColumnMapping(
    val dateColumn: Int = 0,
    val descriptionColumn: Int = 1,
    val amountColumn: Int? = 2,
    val debitColumn: Int? = null,
    val creditColumn: Int? = null,
    val datePattern: String = "yyyy-MM-dd",
    val hasHeaderRow: Boolean = true
)

data class ParsedCsvRow(
    val rowIndex: Int,
    val dateEpochMs: Long,
    val description: String,
    val type: TransactionType,
    val amountPaisa: Long,
    val fingerprint: String,
    val isDuplicate: Boolean = false
)

data class CsvParseResult(
    val headers: List<String>,
    val sampleRows: List<List<String>>,
    val parsedRows: List<ParsedCsvRow>,
    val skippedCount: Int
)

/**
 * Zero-permission, offline CSV statement parser with RFC-4180 quote handling,
 * column mapping (single signed Amount OR split Debit/Credit columns),
 * pure integer paisa conversion, and SHA-256 deduplication fingerprints.
 */
object CsvStatementParser {

    val DATE_PATTERNS: List<String> = listOf(
        "yyyy-MM-dd",
        "dd/MM/yyyy",
        "dd-MM-yyyy",
        "MM/dd/yyyy",
        "d MMM yyyy"
    )

    fun parseRawLines(csvText: String): List<List<String>> {
        val clean = csvText.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < clean.length) {
            val ch = clean[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < clean.length && clean[i + 1] == '"') {
                            field.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow += field.toString().trim()
                    field.setLength(0)
                }
                ch == '\n' -> {
                    currentRow += field.toString().trim()
                    field.setLength(0)
                    if (currentRow.any { it.isNotBlank() }) rows += currentRow.toList()
                    currentRow.clear()
                }
                ch == '\r' -> Unit
                else -> field.append(ch)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += field.toString().trim()
            if (currentRow.any { it.isNotBlank() }) rows += currentRow.toList()
        }
        return rows
    }

    fun autoDetectMapping(headers: List<String>): CsvColumnMapping {
        val lower = headers.map { it.lowercase(Locale.ROOT) }
        val dateIdx = lower.indexOfFirst { "date" in it }.takeIf { it >= 0 } ?: 0
        val descIdx = lower.indexOfFirst { "desc" in it || "narr" in it || "detail" in it || "note" in it || "memo" in it }
            .takeIf { it >= 0 } ?: if (headers.size > 1) 1 else 0
        val debitIdx = lower.indexOfFirst { "debit" in it || "withdraw" in it || "out" == it }.takeIf { it >= 0 }
        val creditIdx = lower.indexOfFirst { "credit" in it || "deposit" in it || "in" == it }.takeIf { it >= 0 }
        val amtIdx = if (debitIdx != null || creditIdx != null) {
            null
        } else {
            lower.indexOfFirst { "amount" in it || "pkr" in it || "rs" in it }.takeIf { it >= 0 }
                ?: if (headers.size > 2) 2 else null
        }
        return CsvColumnMapping(
            dateColumn = dateIdx,
            descriptionColumn = descIdx,
            amountColumn = amtIdx,
            debitColumn = debitIdx,
            creditColumn = creditIdx
        )
    }

    fun parse(
        csvText: String,
        mapping: CsvColumnMapping,
        existingFingerprints: Set<String> = emptySet(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): CsvParseResult {
        val rawRows = parseRawLines(csvText)
        if (rawRows.isEmpty()) {
            return CsvParseResult(emptyList(), emptyList(), emptyList(), 0)
        }
        val headers = if (mapping.hasHeaderRow) rawRows.first() else (rawRows.first().indices).map { "Column ${it + 1}" }
        val dataRows = if (mapping.hasHeaderRow) rawRows.drop(1) else rawRows
        val seenInBatch = HashSet<String>()
        val parsed = mutableListOf<ParsedCsvRow>()
        var skipped = 0

        dataRows.forEachIndexed { idx, cols ->
            val dateRaw = cols.getOrNull(mapping.dateColumn).orEmpty()
            val date = parseFlexibleDate(dateRaw, mapping.datePattern)
            val desc = cols.getOrNull(mapping.descriptionColumn).orEmpty().trim().ifBlank { "CSV Import" }

            val resolved: Pair<TransactionType, Long>? = when {
                mapping.debitColumn != null || mapping.creditColumn != null -> {
                    val debitAmt = mapping.debitColumn?.let { parseUnsignedPaisa(cols.getOrNull(it)) } ?: 0L
                    val creditAmt = mapping.creditColumn?.let { parseUnsignedPaisa(cols.getOrNull(it)) } ?: 0L
                    when {
                        debitAmt > 0L -> TransactionType.EXPENSE to debitAmt
                        creditAmt > 0L -> TransactionType.INCOME to creditAmt
                        else -> null
                    }
                }
                mapping.amountColumn != null -> parseSignedPaisa(cols.getOrNull(mapping.amountColumn))
                else -> null
            }

            if (date == null || resolved == null || resolved.second <= 0L) {
                skipped++
            } else {
                val (type, amountPaisa) = resolved
                val epochMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli() + 12L * 3600_000L
                val fp = fingerprint(date.toString(), desc, type.name, amountPaisa)
                val isDup = fp in existingFingerprints || !seenInBatch.add(fp)
                parsed += ParsedCsvRow(
                    rowIndex = idx + if (mapping.hasHeaderRow) 2 else 1,
                    dateEpochMs = epochMs,
                    description = desc,
                    type = type,
                    amountPaisa = amountPaisa,
                    fingerprint = fp,
                    isDuplicate = isDup
                )
            }
        }

        return CsvParseResult(
            headers = headers,
            sampleRows = dataRows.take(3),
            parsedRows = parsed,
            skippedCount = skipped
        )
    }

    private fun parseFlexibleDate(raw: String, preferredPattern: String): LocalDate? {
        val text = raw.trim().substringBefore("T").substringBefore(" ")
        val candidates = (listOf(preferredPattern) + DATE_PATTERNS).distinct()
        for (pat in candidates) {
            val res = runCatching { LocalDate.parse(text, DateTimeFormatter.ofPattern(pat, Locale.US)) }.getOrNull()
            if (res != null) return res
        }
        return runCatching { LocalDate.parse(raw.trim(), DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)) }.getOrNull()
    }

    private fun parseUnsignedPaisa(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val clean = raw.trim()
            .replace(Regex("[₨$,]|(?i)(pkr|rs\\.?)"), "")
            .trim()
            .removePrefix("-")
            .removePrefix("+")
        return when (val r = Money.parse(clean, allowZero = true)) {
            is AmountParseResult.Success -> r.paisa
            is AmountParseResult.Failure -> 0L
        }
    }

    private fun parseSignedPaisa(raw: String?): Pair<TransactionType, Long>? {
        if (raw.isNullOrBlank()) return null
        var clean = raw.trim().replace(Regex("[₨$,]|(?i)(pkr|rs\\.?)"), "").trim()
        val isParenthesizedNeg = clean.startsWith("(") && clean.endsWith(")")
        if (isParenthesizedNeg) clean = clean.removeSurrounding("(", ")").trim()
        val isNegative = isParenthesizedNeg || clean.startsWith("-")
        val absText = clean.removePrefix("-").removePrefix("+").trim()
        val paisa = when (val r = Money.parse(absText, allowZero = false)) {
            is AmountParseResult.Success -> r.paisa
            is AmountParseResult.Failure -> return null
        }
        return (if (isNegative) TransactionType.EXPENSE else TransactionType.INCOME) to paisa
    }

    fun fingerprint(isoDate: String, desc: String, type: String, amountPaisa: Long): String {
        val raw = "csv|$isoDate|${desc.lowercase(Locale.ROOT).trim()}|$type|$amountPaisa"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
