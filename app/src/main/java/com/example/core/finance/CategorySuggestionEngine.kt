package com.example.core.finance

import com.example.data.model.CategoryEntity
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import java.util.Locale

data class CategorySuggestion(
    val category: CategoryEntity,
    val reason: String,
    val isFromHistory: Boolean,
    val score: Int
)

object CategorySuggestionEngine {

    private val BANK_PREFIXES = listOf(
        "easypaisa:", "jazzcash:", "sadapay:", "nayapay:", "meezan bank:", "meezan:",
        "bank alfalah:", "alfalah:", "hbl:", "habib bank:", "ubl:", "united bank:",
        "mcb:", "allied bank:", "abl:", "faysal bank:", "faysal:", "askari:",
        "standard chartered:", "scb:", "bop:", "upaisa:", "raast:"
    )

    private val STOP_WORDS = setOf(
        "the", "and", "for", "from", "with", "via", "using", "paid", "sent", "received",
        "payment", "transaction", "trx", "ref", "account", "wallet", "bank", "pkr", "rs",
        "cash", "amount", "daily", "monthly", "other", "misc"
    )

    private data class KeywordBucket(
        val keywords: Set<String>,
        val categoryTokens: List<String>,
        val label: String,
        val forIncome: Boolean = false
    )

    private val KEYWORD_BUCKETS = listOf(
        KeywordBucket(
            keywords = setOf(
                "chai", "tea", "coffee", "cafe", "restaurant", "biryani", "burger", "pizza",
                "kfc", "mcdonald", "cheezious", "foodpanda", "lunch", "dinner", "breakfast",
                "snacks", "karahi", "tikka", "roti", "naan", "hotel", "bakery", "sweets"
            ),
            categoryTokens = listOf("food", "dining"),
            label = "Dining & food keyword"
        ),
        KeywordBucket(
            keywords = setOf(
                "imtiaz", "alfatah", "al-fatah", "metro", "carrefour", "naheed", "chase",
                "mart", "grocery", "groceries", "kiryana", "milk", "doodh", "bread",
                "sabzi", "vegetable", "fruit", "meat", "chicken", "mutton", "atta", "rice", "ration"
            ),
            categoryTokens = listOf("grocer"),
            label = "Grocery store / staple keyword"
        ),
        KeywordBucket(
            keywords = setOf(
                "pso", "shell", "total", "caltex", "attock", "hascol", "petrol", "fuel",
                "diesel", "cng", "careem", "indrive", "yango", "uber", "rickshaw", "taxi",
                "daewoo", "faisal movers", "bus", "train", "toll", "m-tag", "mtag", "parking", "commute"
            ),
            categoryTokens = listOf("fuel", "transport"),
            label = "Fuel & transport keyword"
        ),
        KeywordBucket(
            keywords = setOf(
                "lesco", "kelectric", "k-electric", "ke", "iesco", "mepco", "fesco", "gepco",
                "ssgc", "sngpl", "sui", "ptcl", "nayatel", "stormfiber", "jazz", "zong",
                "telenor", "ufone", "load", "easyload", "supercard", "bundle", "electricity",
                "wapda", "gas", "water", "wasa", "internet", "wifi", "utility", "bill"
            ),
            categoryTokens = listOf("bill", "utilit"),
            label = "Utility / telecom bill keyword"
        ),
        KeywordBucket(
            keywords = setOf(
                "rent", "kiraya", "maintenance", "society", "dha", "bahria", "housing",
                "plumber", "electrician", "repair", "home", "flat", "apartment"
            ),
            categoryTokens = listOf("rent", "housing"),
            label = "Housing & rent keyword"
        ),
        KeywordBucket(
            keywords = setOf(
                "pharmacy", "dwatson", "d.watson", "serene", "clinic", "hospital", "doctor",
                "medicine", "medical", "lab", "chughtai", "shaukat khanum", "aga khan",
                "dentist", "tablet", "health", "checkup"
            ),
            categoryTokens = listOf("health", "medical"),
            label = "Healthcare & pharmacy keyword"
        ),
        KeywordBucket(
            keywords = setOf(
                "daraz", "khaadi", "junaid", "gul ahmed", "sapphire", "outfitters",
                "limelight", "alkaram", "mall", "shopping", "clothes", "shoes", "bata",
                "service", "stylo", "amazon", "electronics"
            ),
            categoryTokens = listOf("shopping"),
            label = "Retail & shopping keyword"
        ),
        KeywordBucket(
            keywords = setOf(
                "school", "college", "university", "tuition", "academy", "books",
                "stationery", "stationary", "exam", "admission", "course", "bookseller"
            ),
            categoryTokens = listOf("education"),
            label = "Education keyword"
        ),
        KeywordBucket(
            keywords = setOf(
                "sadqah", "sadaqah", "zakat", "edhi", "chhipa", "saylani", "alkhidmat",
                "donate", "donation", "charity", "masjid", "mosque"
            ),
            categoryTokens = listOf("charity", "other"),
            label = "Charity / giving keyword"
        ),
        KeywordBucket(
            keywords = setOf("salary", "payroll", "stipend", "paycheck", "wage"),
            categoryTokens = listOf("salary"),
            label = "Salary keyword",
            forIncome = true
        ),
        KeywordBucket(
            keywords = setOf("fiverr", "upwork", "freelance", "client", "project", "remittance", "payoneer", "wise"),
            categoryTokens = listOf("freelance"),
            label = "Freelance / client income keyword",
            forIncome = true
        ),
        KeywordBucket(
            keywords = setOf("gift", "eidi", "salami", "bonus", "eid"),
            categoryTokens = listOf("gift"),
            label = "Gift keyword",
            forIncome = true
        ),
        KeywordBucket(
            keywords = setOf("refund", "cashback", "reversal", "returned"),
            categoryTokens = listOf("refund", "other"),
            label = "Refund / cashback keyword",
            forIncome = true
        )
    )

    fun suggest(
        noteOrMerchant: String,
        type: TransactionType,
        categories: List<CategoryEntity>,
        priorTransactions: List<TransactionItem>,
        maxSuggestions: Int = 3
    ): List<CategorySuggestion> {
        if (categories.isEmpty()) return emptyList()
        if (type != TransactionType.EXPENSE && type != TransactionType.INCOME) return emptyList()

        val cleanedInput = stripKnownPrefixes(TransactionTagCodec.parse(noteOrMerchant).cleanNote)
        val normalizedInput = cleanedInput.lowercase(Locale.ROOT).trim()
        val inputTokens = tokenize(normalizedInput)
        if (normalizedInput.length < 2 && inputTokens.isEmpty()) {
            return emptyList()
        }

        val categoryById = categories.associateBy { it.id }
        val scoresByCatId = LinkedHashMap<Long, CategorySuggestion>()

        // 1. User history matching (highest priority)
        val historyAgg = HashMap<Long, Pair<Int, String>>() // catId -> (bestWeightedScore, sampleNote)
        val historyCounts = HashMap<Long, Int>()
        for (item in priorTransactions) {
            val tx = item.transaction
            if (tx.voidedAtEpochMs != null || tx.type != type) continue
            val catId = tx.categoryId ?: continue
            if (catId !in categoryById) continue
            val priorClean = stripKnownPrefixes(TransactionTagCodec.parse(tx.note).cleanNote)
            val priorNorm = priorClean.lowercase(Locale.ROOT).trim()
            if (priorNorm.length < 2) continue

            val matchScore = computeHistoryMatchScore(normalizedInput, inputTokens, priorNorm)
            if (matchScore <= 0) continue

            val newCount = (historyCounts[catId] ?: 0) + 1
            historyCounts[catId] = newCount
            val existing = historyAgg[catId]
            val bonus = ((newCount - 1).coerceAtMost(4)) * 15
            val candidateScore = matchScore + bonus
            if (existing == null || candidateScore > existing.first) {
                historyAgg[catId] = candidateScore to priorClean
            }
        }

        for ((catId, scoreAndSample) in historyAgg) {
            val cat = categoryById[catId] ?: continue
            val count = historyCounts[catId] ?: 1
            val countLabel = if (count > 1) " ($count×)" else ""
            scoresByCatId[catId] = CategorySuggestion(
                category = cat,
                reason = "Past choice for \"${scoreAndSample.second.take(22)}\"$countLabel",
                isFromHistory = true,
                score = scoreAndSample.first + 100
            )
        }

        // 2. Local Pakistani merchant / keyword rules (secondary fallback / complement)
        val isIncome = type == TransactionType.INCOME
        for (bucket in KEYWORD_BUCKETS) {
            if (bucket.forIncome != isIncome) continue
            val matchedKw = bucket.keywords.firstOrNull { kw ->
                kw in inputTokens || (kw.length >= 4 && normalizedInput.contains(kw))
            } ?: continue
            val matchedCategory = categories.firstOrNull { cat ->
                val catLower = cat.name.lowercase(Locale.ROOT)
                bucket.categoryTokens.any { token -> catLower.contains(token) }
            } ?: continue

            val ruleScore = 70 + matchedKw.length
            val existing = scoresByCatId[matchedCategory.id]
            if (existing == null || (!existing.isFromHistory && ruleScore > existing.score)) {
                scoresByCatId[matchedCategory.id] = CategorySuggestion(
                    category = matchedCategory,
                    reason = "${bucket.label} · '$matchedKw'",
                    isFromHistory = false,
                    score = ruleScore
                )
            }
        }

        return scoresByCatId.values
            .sortedByDescending { it.score }
            .take(maxSuggestions.coerceAtLeast(1))
    }

    private fun stripKnownPrefixes(text: String): String {
        var current = text.trim()
        val lower = current.lowercase(Locale.ROOT)
        for (prefix in BANK_PREFIXES) {
            if (lower.startsWith(prefix)) {
                current = current.substring(prefix.length).trim()
                break
            }
        }
        return current
    }

    private fun tokenize(text: String): Set<String> {
        return text.split(Regex("[^a-z0-9\\-]+"))
            .map { it.trim() }
            .filter { it.length >= 2 && it !in STOP_WORDS }
            .toSet()
    }

    private fun computeHistoryMatchScore(
        inputNorm: String,
        inputTokens: Set<String>,
        priorNorm: String
    ): Int {
        if (inputNorm == priorNorm) return 120
        if (inputNorm.length >= 3 && (priorNorm.contains(inputNorm) || inputNorm.contains(priorNorm))) {
            return 85
        }
        val priorTokens = tokenize(priorNorm)
        if (inputTokens.isEmpty() || priorTokens.isEmpty()) return 0
        val overlap = inputTokens.intersect(priorTokens)
        if (overlap.isEmpty()) return 0
        val longestOverlap = overlap.maxOf { it.length }
        return (overlap.size * 35) + longestOverlap.coerceAtMost(15)
    }
}
