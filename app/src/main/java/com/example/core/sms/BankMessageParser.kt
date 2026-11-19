package com.example.core.sms

import java.security.MessageDigest
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale
import java.util.regex.Pattern

enum class Confidence {
    FOUND,
    GUESSED,
    UNKNOWN
}

enum class ParsedDirection {
    DEBIT,
    CREDIT,
    TRANSFER
}

data class ParsedField<T>(
    val value: T?,
    val confidence: Confidence
)

data class ParsedBankMessage(
    val rawText: String,
    val amountPaisa: ParsedField<Long>,
    val direction: ParsedField<ParsedDirection>,
    val directionKeyword: String?,
    val merchantOrRecipient: ParsedField<String>,
    val last4: ParsedField<String>,
    val dateTime: ParsedField<LocalDateTime>,
    val bankGuess: String?,
    val fingerprint: String
)

object BankMessageParser {

    private val KNOWN_BANKS = listOf(
        "Easypaisa", "JazzCash", "SadaPay", "NayaPay",
        "Meezan Bank", "Meezan", "Bank Alfalah", "Alfalah",
        "HBL", "Habib Bank", "UBL", "United Bank",
        "MCB", "Allied Bank", "ABL", "Faysal Bank", "Faysal",
        "Askari Bank", "Askari", "Standard Chartered", "SCB",
        "Bank of Punjab", "BOP", "Soneri Bank", "BankIslami"
    )

    private val DEBIT_KEYWORDS = listOf(
        "debited", "sent to", "sent", "paid to", "paid",
        "transferred to", "withdrawn", "wdl", "purchase",
        "spent", "payment of", "deducted"
    )

    private val CREDIT_KEYWORDS = listOf(
        "credited", "received from", "received", "deposited",
        "added to your account", "refunded", "reversal"
    )

    // Regex to match Pakistani rupee amounts: Rs. 1,500.50, PKR 2450.00, Rs 500
    private val AMOUNT_PATTERN = Pattern.compile(
        """(?:PKR|Rs\.?|INR)\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)""",
        Pattern.CASE_INSENSITIVE
    )

    // Regex to capture last 4 digits of card/account
    private val LAST4_PATTERN = Pattern.compile(
        """(?:\b(?:ending|a/c|acct|account|card|ac|no\.?)\b\s*[:\.]?\s*|\*{1,6})([0-9]{4})\b""",
        Pattern.CASE_INSENSITIVE
    )

    fun parse(rawText: String): ParsedBankMessage {
        val trimmed = rawText.trim()

        // 1. Bank guess
        val bankGuess = KNOWN_BANKS.firstOrNull { bank ->
            trimmed.contains(bank, ignoreCase = true)
        }

        // 2. Direction detection
        var direction = ParsedField(ParsedDirection.DEBIT, Confidence.UNKNOWN)
        var directionKeyword: String? = null

        val lower = trimmed.lowercase(Locale.ROOT)
        for (kw in CREDIT_KEYWORDS) {
            if (lower.contains(kw)) {
                direction = ParsedField(ParsedDirection.CREDIT, Confidence.FOUND)
                directionKeyword = kw
                break
            }
        }
        if (direction.confidence != Confidence.FOUND) {
            for (kw in DEBIT_KEYWORDS) {
                if (lower.contains(kw)) {
                    direction = ParsedField(ParsedDirection.DEBIT, Confidence.FOUND)
                    directionKeyword = kw
                    break
                }
            }
        }

        // 3. Amount detection (avoid picking up balance or fee if primary amount exists)
        val amountPaisa = extractAmount(trimmed)

        // 4. Last 4 digits
        val last4 = extractLast4(trimmed)

        // 5. Merchant or Recipient
        val merchant = extractMerchant(trimmed, directionKeyword)

        // 6. Date & Time
        val dateTime = extractDateTime(trimmed)

        // 7. Deduplication fingerprint: SHA-256 of normalized tuple
        val fp = computeFingerprint(
            amountPaisa = amountPaisa.value ?: 0L,
            direction = direction.value?.name ?: "DEBIT",
            last4 = last4.value ?: "",
            dateTimeMinute = dateTime.value?.format(DateTimeFormatter.ofPattern("yyyyMMddHHmm")) ?: "",
            merchant = merchant.value?.trim()?.lowercase(Locale.ROOT)?.replace(Regex("[^a-z0-9]"), "") ?: ""
        )

        return ParsedBankMessage(
            rawText = trimmed,
            amountPaisa = amountPaisa,
            direction = direction,
            directionKeyword = directionKeyword,
            merchantOrRecipient = merchant,
            last4 = last4,
            dateTime = dateTime,
            bankGuess = bankGuess,
            fingerprint = fp
        )
    }

    private fun extractAmount(text: String): ParsedField<Long> {
        val matcher = AMOUNT_PATTERN.matcher(text)
        val candidates = mutableListOf<Pair<Long, Int>>() // Pair(paisa, index)

        while (matcher.find()) {
            val startIdx = matcher.start()
            val numStr = matcher.group(1)?.replace(",", "") ?: continue
            val paisa = runCatching {
                val parts = numStr.split(".")
                val rupees = parts[0].toLong()
                val decimals = if (parts.size > 1) parts[1].padEnd(2, '0').take(2).toLong() else 0L
                (rupees * 100L) + decimals
            }.getOrNull() ?: continue

            candidates.add(paisa to startIdx)
        }

        if (candidates.isEmpty()) {
            return ParsedField(null, Confidence.UNKNOWN)
        }

        // Filter out amounts explicitly following "balance" or "fee"
        val lower = text.lowercase(Locale.ROOT)
        val filtered = candidates.filter { (_, idx) ->
            val precedingText = lower.substring((idx - 25).coerceAtLeast(0), idx)
            !precedingText.contains("balance") && !precedingText.contains("fee") && !precedingText.contains("charges")
        }

        val primary = filtered.firstOrNull() ?: candidates.first()
        val conf = if (filtered.isNotEmpty()) Confidence.FOUND else Confidence.GUESSED
        return ParsedField(primary.first, conf)
    }

    private fun extractLast4(text: String): ParsedField<String> {
        val matcher = LAST4_PATTERN.matcher(text)
        if (matcher.find()) {
            val digits = matcher.group(1)
            if (digits != null && digits.length == 4) {
                return ParsedField(digits, Confidence.FOUND)
            }
        }
        return ParsedField(null, Confidence.UNKNOWN)
    }

    private fun extractMerchant(text: String, keyword: String?): ParsedField<String> {
        // Look for patterns like "to <MERCHANT> on/via", "at <MERCHANT> on/via", "from <RECIPIENT> on/via"
        val patterns = listOf(
            Pattern.compile("""\b(?:to|paid to|sent to)\s+([A-Za-z0-9\s\.\-_&]{2,35}?)(?=\s+(?:on|via|using|trx|fee|ref|balance|dated|new|\.|\n|$))""", Pattern.CASE_INSENSITIVE),
            Pattern.compile("""\bat\s+([A-Za-z0-9\s\.\-_&]{2,35}?)(?=\s+(?:on|via|using|trx|fee|ref|balance|available|\.|\n|$))""", Pattern.CASE_INSENSITIVE),
            Pattern.compile("""\bfrom\s+([A-Za-z0-9\s\.\-_&]{2,35}?)(?=\s+(?:on|via|using|trx|fee|ref|balance|dated|new|\.|\n|$))""", Pattern.CASE_INSENSITIVE)
        )

        for (p in patterns) {
            val m = p.matcher(text)
            if (m.find()) {
                val candidate = m.group(1)?.trim()?.trimEnd('.', ',', ';', ':')
                if (!candidate.isNullOrBlank() && !candidate.equals("your", ignoreCase = true)) {
                    return ParsedField(candidate, Confidence.FOUND)
                }
            }
        }

        return ParsedField(null, Confidence.UNKNOWN)
    }

    private fun extractDateTime(text: String): ParsedField<LocalDateTime> {
        // Try common formats:
        // 28-10-2026 14:32:10 or 28-10-2026 14:32
        // 26-Oct-2026 19:45
        // 28/10/2026 16:20
        val regexes = listOf(
            Regex("""(\d{1,2}[-/]\d{1,2}[-/]\d{4}\s+\d{1,2}:\d{2}(?::\d{2})?)"""),
            Regex("""(\d{1,2}[-/][A-Za-z]{3}[-/]\d{4}\s+\d{1,2}:\d{2}(?::\d{2})?)"""),
            Regex("""(\d{1,2}[-/][A-Za-z]{3}[-/]\d{2}\s+\d{1,2}:\d{2})""")
        )

        val patterns = listOf(
            "dd-MM-yyyy HH:mm:ss", "dd-MM-yyyy HH:mm",
            "dd/MM/yyyy HH:mm:ss", "dd/MM/yyyy HH:mm",
            "d-M-yyyy HH:mm:ss", "d-M-yyyy HH:mm",
            "dd-MMM-yyyy HH:mm:ss", "dd-MMM-yyyy HH:mm",
            "dd-MMM-yy HH:mm"
        )

        for (re in regexes) {
            val match = re.find(text)
            if (match != null) {
                val str = match.value.trim()
                for (pat in patterns) {
                    val parsed = runCatching {
                        val dtf = DateTimeFormatterBuilder()
                            .parseCaseInsensitive()
                            .appendPattern(pat)
                            .toFormatter(Locale.US)
                        LocalDateTime.parse(str, dtf)
                    }.getOrNull()
                    if (parsed != null) {
                        return ParsedField(parsed, Confidence.FOUND)
                    }
                }
            }
        }

        // If only date found:
        val dateRegex = Regex("""(\d{1,2}[-/]\d{1,2}[-/]\d{4})""")
        val dateMatch = dateRegex.find(text)
        if (dateMatch != null) {
            val parsedDate = runCatching {
                LocalDate.parse(dateMatch.value.replace('/', '-'), DateTimeFormatter.ofPattern("dd-MM-yyyy"))
            }.getOrNull()
            if (parsedDate != null) {
                return ParsedField(parsedDate.atTime(12, 0), Confidence.GUESSED)
            }
        }

        return ParsedField(LocalDateTime.now(), Confidence.UNKNOWN)
    }

    fun computeFingerprint(
        amountPaisa: Long,
        direction: String,
        last4: String,
        dateTimeMinute: String,
        merchant: String
    ): String {
        val payload = "${amountPaisa}_${direction.uppercase(Locale.ROOT)}_${last4}_${dateTimeMinute}_${merchant.lowercase(Locale.ROOT)}"
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(payload.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
