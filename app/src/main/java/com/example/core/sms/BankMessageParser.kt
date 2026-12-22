package com.example.core.sms

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Base64
import java.util.Locale
import java.util.regex.Pattern

sealed class RegexValidationResult {
    data object Valid : RegexValidationResult()
    data class Invalid(val reason: String) : RegexValidationResult()
}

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
    val confidence: Confidence,
    val reason: String? = null
)

data class CustomBankRule(
    val id: String,
    val label: String,
    val senderOrKeyword: String,
    val directionOverride: String? = null, // "DEBIT", "CREDIT", or null for auto
    val amountRegex: String = "",
    val merchantRegex: String = ""
)

object CustomBankRuleCodec {
    private fun enc(s: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(s.toByteArray(Charsets.UTF_8))

    private fun dec(s: String): String =
        String(Base64.getUrlDecoder().decode(s), Charsets.UTF_8)

    fun decodeList(raw: String?): List<CustomBankRule> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            raw.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapIndexedNotNull { idx, line ->
                    val parts = line.split("|")
                    if (parts.size < 6) return@mapIndexedNotNull null
                    val id = dec(parts[0]).ifBlank { "rule_$idx" }
                    val label = dec(parts[1])
                    val kw = dec(parts[2])
                    val dir = dec(parts[3]).takeIf { it.isNotBlank() }
                    val amt = dec(parts[4])
                    val merch = dec(parts[5])
                    if (label.isNotBlank() && kw.isNotBlank()) {
                        CustomBankRule(
                            id = id,
                            label = label,
                            senderOrKeyword = kw,
                            directionOverride = dir,
                            amountRegex = amt,
                            merchantRegex = merch
                        )
                    } else null
                }
                .toList()
        }.getOrDefault(emptyList())
    }

    fun encodeList(rules: List<CustomBankRule>): String =
        rules.joinToString("\n") { r ->
            listOf(
                enc(r.id),
                enc(r.label),
                enc(r.senderOrKeyword),
                enc(r.directionOverride ?: ""),
                enc(r.amountRegex),
                enc(r.merchantRegex)
            ).joinToString("|")
        }
}

data class ParsedBankMessage(
    val rawText: String,
    val amountPaisa: ParsedField<Long>,
    val direction: ParsedField<ParsedDirection>,
    val directionKeyword: String?,
    val merchantOrRecipient: ParsedField<String>,
    val last4: ParsedField<String>,
    val dateTime: ParsedField<LocalDateTime>,
    val bankGuess: String?,
    val fingerprint: String,
    val matchedRuleLabel: String? = null
) {
    val overallConfidence: Confidence
        get() = when {
            amountPaisa.confidence == Confidence.FOUND && direction.confidence == Confidence.FOUND -> Confidence.FOUND
            amountPaisa.confidence != Confidence.UNKNOWN || direction.confidence != Confidence.UNKNOWN -> Confidence.GUESSED
            else -> Confidence.UNKNOWN
        }
}

object BankMessageParser {

    private val KNOWN_BANKS = listOf(
        "Easypaisa", "JazzCash", "SadaPay", "NayaPay", "Nayapay",
        "Meezan Bank", "Meezan", "Bank Alfalah", "Alfalah",
        "HBL", "Habib Bank", "UBL", "United Bank",
        "MCB", "Allied Bank", "ABL", "Faysal Bank", "Faysal",
        "Askari Bank", "Askari", "Standard Chartered", "SCB",
        "Bank of Punjab", "BOP", "Soneri Bank", "BankIslami",
        "JS Bank", "HabibMetro", "Upaisa", "Silkbank", "Al Baraka", "Raast"
    )

    private val CREDIT_KEYWORDS = listOf(
        "credited with", "has been credited", "credited", "received from", "funds received",
        "amount received", "received", "deposited", "added to your account", "refunded",
        "reversal", "cashback", "raast credit", "incoming", "salary credited"
    )

    private val DEBIT_KEYWORDS = listOf(
        "has been debited", "debited", "sent to", "sent", "paid to", "paid for", "paid",
        "transferred to", "withdrawn", "wdl", "pos transaction", "pos purchase", "purchase",
        "spent", "payment of", "deducted", "bill payment", "e-commerce", "ibft", "mobile load"
    )

    // Regex to match Pakistani rupee amounts: Rs. 1,500.50, PKR 2450.00, Rs 500, PKR. 2,500/-
    private val AMOUNT_PATTERN = Pattern.compile(
        """(?:PKR|Rs\.?|INR)\s*\.?\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)(?:\s*/-)?""",
        Pattern.CASE_INSENSITIVE
    )

    // Regex to capture last 4 digits of card/account
    private val LAST4_PATTERN = Pattern.compile(
        """(?:\b(?:ending|a/c|acct|account|card|ac|no\.?)\b\s*[:\.#]?\s*\*{0,6}|\*{1,6})([0-9]{4})\b""",
        Pattern.CASE_INSENSITIVE
    )

    private val NON_PRIMARY_AMOUNT_WORDS = listOf(
        "balance", "bal ", "bal:", "avail", "fee", "charges", "tax", "fed", "wht", "limit"
    )

    private class RegexTimeoutException : RuntimeException("Custom regex exceeded step/time budget")

    private class BoundedCharSequence(
        private val delegate: CharSequence,
        private val maxOps: Int = 80_000,
        private val deadlineNs: Long = System.nanoTime() + 150_000_000L
    ) : CharSequence {
        private var ops = 0
        override val length: Int get() = delegate.length

        override fun get(index: Int): Char {
            ops++
            if (ops > maxOps || (ops and 255) == 0 && System.nanoTime() > deadlineNs) {
                throw RegexTimeoutException()
            }
            return delegate[index]
        }

        override fun subSequence(startIndex: Int, endIndex: Int): CharSequence =
            BoundedCharSequence(delegate.subSequence(startIndex, endIndex), maxOps - ops, deadlineNs)

        override fun toString(): String = delegate.toString()
    }

    /**
     * Validates user-supplied regex patterns to prevent catastrophic backtracking (ReDoS).
     * Rejects nested quantifiers like `(.*)+`, `(.+)*`, `(a+)+`, backreferences,
     * excessive nesting depth, or syntax errors.
     */
    fun validateCustomRegex(patternRaw: String): RegexValidationResult {
        val pattern = patternRaw.trim()
        if (pattern.isEmpty()) return RegexValidationResult.Valid
        if (pattern.length > 160) {
            return RegexValidationResult.Invalid("Regex pattern must be 160 characters or fewer")
        }
        if (Regex("""\\[1-9]""").containsMatchIn(pattern)) {
            return RegexValidationResult.Invalid("Backreferences (\\1..\\9) are not allowed")
        }
        if (Regex("""\.\s*[*+]\s*\.\s*[*+]""").containsMatchIn(pattern)) {
            return RegexValidationResult.Invalid("Repeated wildcard quantifiers are unsafe")
        }

        data class GroupFrame(
            var hasQuantifier: Boolean = false,
            var hasUnboundedQuantifier: Boolean = false,
            var hasAlternation: Boolean = false
        )

        val stack = ArrayDeque<GroupFrame>()
        var inCharClass = false
        var escaped = false
        var totalQuantifiers = 0
        var i = 0

        fun readQuantifierAt(pos: Int): Pair<Boolean, Int>? {
            if (pos >= pattern.length) return null
            val ch = pattern[pos]
            return when (ch) {
                '+', '*' -> {
                    var next = pos + 1
                    if (next < pattern.length && (pattern[next] == '?' || pattern[next] == '+')) next++
                    true to next
                }
                '?' -> {
                    var next = pos + 1
                    if (next < pattern.length && (pattern[next] == '?' || pattern[next] == '+')) next++
                    false to next
                }
                '{' -> {
                    val close = pattern.indexOf('}', pos + 1)
                    if (close <= pos + 1) return null
                    val body = pattern.substring(pos + 1, close)
                    if (!Regex("""^\d+(?:,\d*)?$""").matches(body)) return null
                    val isUnbounded = if (body.contains(',')) {
                        val upper = body.substringAfter(',').trim()
                        upper.isEmpty() || (upper.toIntOrNull() ?: Int.MAX_VALUE) > 16
                    } else {
                        (body.toIntOrNull() ?: Int.MAX_VALUE) > 16
                    }
                    var next = close + 1
                    if (next < pattern.length && (pattern[next] == '?' || pattern[next] == '+')) next++
                    isUnbounded to next
                }
                else -> null
            }
        }

        while (i < pattern.length) {
            val c = pattern[i]
            if (escaped) {
                escaped = false
                i++
                continue
            }
            if (c == '\\') {
                escaped = true
                i++
                continue
            }
            if (inCharClass) {
                if (c == ']') inCharClass = false
                i++
                continue
            }
            when (c) {
                '[' -> {
                    inCharClass = true
                    i++
                }
                '(' -> {
                    if (stack.size >= 4) {
                        return RegexValidationResult.Invalid("Group nesting depth cannot exceed 4")
                    }
                    stack.addLast(GroupFrame())
                    i++
                }
                '|' -> {
                    stack.lastOrNull()?.hasAlternation = true
                    i++
                }
                ')' -> {
                    val closed = if (stack.isNotEmpty()) stack.removeLast() else null
                    val qInfo = readQuantifierAt(i + 1)
                    if (qInfo != null) {
                        totalQuantifiers++
                        val outerUnbounded = qInfo.first
                        if (outerUnbounded && closed != null && (closed.hasUnboundedQuantifier || closed.hasAlternation)) {
                            return RegexValidationResult.Invalid("Nested quantifiers can cause slow backtracking (ReDoS)")
                        }
                        stack.lastOrNull()?.let { parent ->
                            parent.hasQuantifier = true
                            if (outerUnbounded || closed?.hasUnboundedQuantifier == true) {
                                parent.hasUnboundedQuantifier = true
                            }
                            if (closed?.hasAlternation == true) {
                                parent.hasAlternation = true
                            }
                        }
                        i = qInfo.second
                    } else {
                        if (closed != null) {
                            stack.lastOrNull()?.let { parent ->
                                if (closed.hasQuantifier) parent.hasQuantifier = true
                                if (closed.hasUnboundedQuantifier) parent.hasUnboundedQuantifier = true
                                if (closed.hasAlternation) parent.hasAlternation = true
                            }
                        }
                        i++
                    }
                }
                '+', '*', '?', '{' -> {
                    val qInfo = readQuantifierAt(i)
                    if (qInfo != null) {
                        totalQuantifiers++
                        if (totalQuantifiers > 10) {
                            return RegexValidationResult.Invalid("Pattern has too many quantifiers (max 10)")
                        }
                        stack.lastOrNull()?.let { parent ->
                            parent.hasQuantifier = true
                            if (qInfo.first) parent.hasUnboundedQuantifier = true
                        }
                        // Reject immediate double quantifier such as `a++` or `.*+` only when unsafe (actually Java possessive `++` is safe, but `a+*` fails compile)
                        i = qInfo.second
                    } else {
                        i++
                    }
                }
                else -> i++
            }
        }

        return runCatching {
            Pattern.compile(pattern, Pattern.CASE_INSENSITIVE)
            RegexValidationResult.Valid
        }.getOrElse { err ->
            RegexValidationResult.Invalid(err.message?.lineSequence()?.firstOrNull() ?: "Invalid regex syntax")
        }
    }

    private fun safeCustomMatch(patternRaw: String, text: String): String? {
        val pattern = patternRaw.trim()
        if (pattern.isEmpty()) return null
        if (validateCustomRegex(pattern) !is RegexValidationResult.Valid) return null
        return runCatching {
            val compiled = Pattern.compile(pattern, Pattern.CASE_INSENSITIVE)
            val bounded = BoundedCharSequence(text.take(4096))
            val matcher = compiled.matcher(bounded)
            if (matcher.find()) {
                if (matcher.groupCount() >= 1) matcher.group(1) else matcher.group(0)
            } else {
                null
            }
        }.getOrNull()
    }

    suspend fun parseAsync(
        rawText: String,
        customRules: List<CustomBankRule> = emptyList(),
        timeoutMs: Long = 350L
    ): ParsedBankMessage = withContext(Dispatchers.Default) {
        withTimeoutOrNull(timeoutMs) {
            parse(rawText, customRules)
        } ?: parse(rawText, emptyList())
    }

    fun parse(
        rawText: String,
        customRules: List<CustomBankRule> = emptyList()
    ): ParsedBankMessage {
        val trimmed = rawText.trim()

        // 0. Check custom user-defined rules first (matched offline by keyword/sender)
        val matchedRule = customRules.firstOrNull { rule ->
            rule.senderOrKeyword.isNotBlank() &&
                trimmed.contains(rule.senderOrKeyword.trim(), ignoreCase = true)
        }

        // 1. Bank guess
        val bankGuess = matchedRule?.label?.takeIf { it.isNotBlank() }
            ?: KNOWN_BANKS.firstOrNull { bank ->
                trimmed.contains(bank, ignoreCase = true)
            }

        // 2. Direction detection
        var direction = ParsedField(
            ParsedDirection.DEBIT,
            Confidence.UNKNOWN,
            reason = "No debit/credit keyword matched; defaulted to Expense"
        )
        var directionKeyword: String? = null

        val overrideDir = matchedRule?.directionOverride
            ?.let { raw -> runCatching { ParsedDirection.valueOf(raw) }.getOrNull() }
        if (matchedRule != null && overrideDir != null) {
            direction = ParsedField(
                value = overrideDir,
                confidence = Confidence.FOUND,
                reason = "Custom rule '${matchedRule.label}' -> ${overrideDir.name.lowercase()}"
            )
            directionKeyword = matchedRule.senderOrKeyword
        } else {
            val lower = trimmed.lowercase(Locale.ROOT)
            // Check explicit debit phrases like "transferred to" or "sent" before broad credit keywords if both appear,
            // otherwise prioritize earliest / explicit phrase matches.
            val creditHit = CREDIT_KEYWORDS.firstOrNull { lower.contains(it) }
            val debitHit = DEBIT_KEYWORDS.firstOrNull { lower.contains(it) }
            when {
                creditHit != null && debitHit == null -> {
                    direction = ParsedField(
                        ParsedDirection.CREDIT,
                        Confidence.FOUND,
                        reason = "Matched credit keyword '$creditHit'"
                    )
                    directionKeyword = creditHit
                }
                debitHit != null && creditHit == null -> {
                    direction = ParsedField(
                        ParsedDirection.DEBIT,
                        Confidence.FOUND,
                        reason = "Matched debit keyword '$debitHit'"
                    )
                    directionKeyword = debitHit
                }
                creditHit != null && debitHit != null -> {
                    val creditIdx = lower.indexOf(creditHit)
                    val debitIdx = lower.indexOf(debitHit)
                    if (creditIdx <= debitIdx) {
                        direction = ParsedField(
                            ParsedDirection.CREDIT,
                            Confidence.GUESSED,
                            reason = "Matched '$creditHit' earlier than '$debitHit'"
                        )
                        directionKeyword = creditHit
                    } else {
                        direction = ParsedField(
                            ParsedDirection.DEBIT,
                            Confidence.GUESSED,
                            reason = "Matched '$debitHit' earlier than '$creditHit'"
                        )
                        directionKeyword = debitHit
                    }
                }
            }
        }

        // 3. Amount detection (custom regex first if configured, else currency pattern avoiding balance/fee)
        val amountPaisa = extractAmount(trimmed, matchedRule)

        // 4. Last 4 digits
        val last4 = extractLast4(trimmed)

        // 5. Merchant or Recipient
        val merchant = extractMerchant(trimmed, directionKeyword, matchedRule)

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
            fingerprint = fp,
            matchedRuleLabel = matchedRule?.label
        )
    }

    private fun parseRupeeStringToPaisa(rawNumber: String): Long? {
        val cleaned = rawNumber.replace(",", "").trim()
        if (cleaned.isEmpty()) return null
        return runCatching {
            val parts = cleaned.split(".")
            val rupees = parts[0].toLong()
            val decimals = if (parts.size > 1) parts[1].padEnd(2, '0').take(2).toLong() else 0L
            (rupees * 100L) + decimals
        }.getOrNull()
    }

    private fun extractAmount(text: String, customRule: CustomBankRule?): ParsedField<Long> {
        val customRegex = customRule?.amountRegex?.trim().orEmpty()
        if (customRegex.isNotEmpty()) {
            val customMatch = safeCustomMatch(customRegex, text)?.let { parseRupeeStringToPaisa(it) }
            if (customMatch != null && customMatch > 0L) {
                return ParsedField(
                    customMatch,
                    Confidence.FOUND,
                    reason = "Matched custom rule '${customRule?.label}' amount pattern"
                )
            }
        }

        val matcher = AMOUNT_PATTERN.matcher(text)
        val candidates = mutableListOf<Triple<Long, Int, String>>() // (paisa, index, rawSnippet)

        while (matcher.find()) {
            val startIdx = matcher.start()
            val numStr = matcher.group(1) ?: continue
            val paisa = parseRupeeStringToPaisa(numStr) ?: continue
            if (paisa > 0L) {
                candidates.add(Triple(paisa, startIdx, matcher.group(0) ?: numStr))
            }
        }

        if (candidates.isEmpty()) {
            return ParsedField(null, Confidence.UNKNOWN, reason = "No PKR/Rs. amount detected")
        }

        // Filter out amounts explicitly following balance / fee / tax labels in the local clause
        val lower = text.lowercase(Locale.ROOT)
        val filtered = candidates.filter { (_, idx, _) ->
            val clauseStart = maxOf(
                0,
                idx - 28,
                lower.lastIndexOf('.', (idx - 1).coerceAtLeast(0)) + 1,
                lower.lastIndexOf('\n', (idx - 1).coerceAtLeast(0)) + 1
            )
            val precedingText = lower.substring(clauseStart, idx)
            NON_PRIMARY_AMOUNT_WORDS.none { label -> precedingText.contains(label) }
        }

        val primary = filtered.firstOrNull() ?: candidates.first()
        val conf = if (filtered.isNotEmpty()) Confidence.FOUND else Confidence.GUESSED
        val reason = if (filtered.isNotEmpty()) {
            if (candidates.size > filtered.size) {
                "Detected '${primary.third.trim()}' (skipped balance/fee)"
            } else {
                "Detected '${primary.third.trim()}'"
            }
        } else {
            "Guessed '${primary.third.trim()}' near balance/fee text"
        }
        return ParsedField(primary.first, conf, reason = reason)
    }

    private fun extractLast4(text: String): ParsedField<String> {
        val matcher = LAST4_PATTERN.matcher(text)
        if (matcher.find()) {
            val digits = matcher.group(1)
            if (digits != null && digits.length == 4) {
                return ParsedField(digits, Confidence.FOUND, reason = "Matched ending digits $digits")
            }
        }
        return ParsedField(null, Confidence.UNKNOWN, reason = "No card/account last-4 found")
    }

    private fun extractMerchant(
        text: String,
        keyword: String?,
        customRule: CustomBankRule?
    ): ParsedField<String> {
        val customRegex = customRule?.merchantRegex?.trim().orEmpty()
        if (customRegex.isNotEmpty()) {
            val customMerchant = safeCustomMatch(customRegex, text)
                ?.trim()
                ?.trimEnd('.', ',', ';', ':')
            if (!customMerchant.isNullOrBlank()) {
                return ParsedField(
                    customMerchant,
                    Confidence.FOUND,
                    reason = "Matched custom rule '${customRule?.label}' merchant pattern"
                )
            }
        }

        val patterns = listOf(
            "to" to Pattern.compile(
                """\b(?:to|paid to|sent to|transferred to)\s+([A-Za-z0-9\s\.\-_&/]{2,40}?)(?=\s+(?:on|via|using|trx|fee|ref|balance|avail|available|dated|new|from|at|for|\.|\n|$))""",
                Pattern.CASE_INSENSITIVE
            ),
            "at" to Pattern.compile(
                """\bat\s+([A-Za-z0-9\s\.\-_&/]{2,40}?)(?=\s+(?:on|via|using|trx|fee|ref|balance|avail|available|for|pkr|rs\.?|\.|\n|$))""",
                Pattern.CASE_INSENSITIVE
            ),
            "from" to Pattern.compile(
                """\bfrom\s+([A-Za-z0-9\s\.\-_&/]{2,40}?)(?=\s+(?:on|via|using|trx|fee|ref|balance|avail|available|dated|new|at|for|\.|\n|$))""",
                Pattern.CASE_INSENSITIVE
            ),
            "for" to Pattern.compile(
                """\b(?:bill payment of .*? for|paid for|for)\s+([A-Za-z0-9\s\.\-_&/]{2,35}?)(?=\s+(?:on|via|using|trx|fee|ref|balance|avail|available|dated|pkr|rs\.?|\.|\n|$))""",
                Pattern.CASE_INSENSITIVE
            )
        )

        val selfTargets = setOf(
            "your", "your account", "your wallet", "your bank", "your card",
            "my account", "my wallet", "account", "wallet"
        )
        for ((prep, p) in patterns) {
            val m = p.matcher(text)
            while (m.find()) {
                val candidate = m.group(1)?.trim()?.trimEnd('.', ',', ';', ':')
                if (!candidate.isNullOrBlank() && candidate.lowercase(Locale.ROOT) !in selfTargets) {
                    return ParsedField(
                        candidate,
                        Confidence.FOUND,
                        reason = "Extracted merchant/party after '$prep'"
                    )
                }
            }
        }

        return ParsedField(
            null,
            Confidence.UNKNOWN,
            reason = if (keyword != null) "No merchant phrase found after '$keyword'" else "No merchant phrase detected"
        )
    }

    private fun extractDateTime(text: String): ParsedField<LocalDateTime> {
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
                        return ParsedField(
                            parsed,
                            Confidence.FOUND,
                            reason = "Parsed timestamp '$str'"
                        )
                    }
                }
            }
        }

        // Date without time: 28-10-2026 or 28-Oct-2026
        val numericDateRegex = Regex("""(\d{1,2}[-/]\d{1,2}[-/]\d{4})""")
        val numericDateMatch = numericDateRegex.find(text)
        if (numericDateMatch != null) {
            val str = numericDateMatch.value.replace('/', '-')
            val parsedDate = runCatching {
                LocalDate.parse(str, DateTimeFormatter.ofPattern("d-M-yyyy"))
            }.getOrNull()
            if (parsedDate != null) {
                return ParsedField(
                    parsedDate.atTime(12, 0),
                    Confidence.GUESSED,
                    reason = "Parsed date '${numericDateMatch.value}' (time defaulted to 12:00)"
                )
            }
        }

        val monthDateRegex = Regex("""(\d{1,2}[-/][A-Za-z]{3}[-/]\d{2,4})""")
        val monthDateMatch = monthDateRegex.find(text)
        if (monthDateMatch != null) {
            val str = monthDateMatch.value.replace('/', '-')
            for (pat in listOf("d-MMM-yyyy", "d-MMM-yy")) {
                val parsedDate = runCatching {
                    val dtf = DateTimeFormatterBuilder()
                        .parseCaseInsensitive()
                        .appendPattern(pat)
                        .toFormatter(Locale.US)
                    LocalDate.parse(str, dtf)
                }.getOrNull()
                if (parsedDate != null) {
                    return ParsedField(
                        parsedDate.atTime(12, 0),
                        Confidence.GUESSED,
                        reason = "Parsed date '${monthDateMatch.value}' (time defaulted to 12:00)"
                    )
                }
            }
        }

        return ParsedField(
            LocalDateTime.now(),
            Confidence.UNKNOWN,
            reason = "No date found in text; defaulted to today"
        )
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
