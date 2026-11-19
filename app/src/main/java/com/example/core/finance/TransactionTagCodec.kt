package com.example.core.finance

import com.example.data.model.TransactionItem

data class ParsedTaggedNote(
    val cleanNote: String,
    val tags: List<String>
)

object TransactionTagCodec {

    val PRESET_TAGS: List<String> = listOf(
        "essential",
        "family",
        "work",
        "cashback",
        "urgent",
        "sadaqah"
    )

    private val TAG_REGEX = Regex("""(?:^|\s)#([A-Za-z0-9_-]{1,24})(?=\s|$)""")

    fun normalizeTag(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("#")
            .lowercase()
            .replace(Regex("""\s+"""), "-")
            .replace(Regex("""[^a-z0-9_-]"""), "")
            .take(24)
        return cleaned
    }

    fun parse(rawNote: String?): ParsedTaggedNote {
        if (rawNote.isNullOrBlank()) return ParsedTaggedNote(cleanNote = "", tags = emptyList())
        val extracted = LinkedHashSet<String>()
        val clean = TAG_REGEX.replace(rawNote) { match ->
            val tag = normalizeTag(match.groupValues[1])
            if (tag.isNotEmpty()) extracted.add(tag)
            " "
        }
            .replace(Regex("""[ \t]{2,}"""), " ")
            .trim()
        return ParsedTaggedNote(
            cleanNote = clean,
            tags = extracted.toList()
        )
    }

    fun encode(cleanNote: String, tags: Collection<String>): String {
        val normalizedTags = tags
            .map(::normalizeTag)
            .filter { it.isNotEmpty() }
            .distinct()
        val trimmedNote = parse(cleanNote).cleanNote
        if (normalizedTags.isEmpty()) return trimmedNote
        val suffix = normalizedTags.joinToString(" ") { "#$it" }
        return if (trimmedNote.isEmpty()) suffix else "$trimmedNote $suffix"
    }

    fun extractAllTags(transactions: List<TransactionItem>): List<Pair<String, Int>> {
        val counts = linkedMapOf<String, Int>()
        for (item in transactions) {
            if (item.transaction.voidedAtEpochMs != null) continue
            for (tag in parse(item.transaction.note).tags) {
                counts[tag] = (counts[tag] ?: 0) + 1
            }
        }
        return counts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key to it.value }
    }
}
