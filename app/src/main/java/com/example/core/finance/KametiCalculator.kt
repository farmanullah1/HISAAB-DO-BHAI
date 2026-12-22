package com.example.core.finance

import com.example.core.money.InstallmentSplitter
import com.example.core.money.PkrFormatter
import com.example.data.model.ContributionStatus
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.PayoutStatus
import org.json.JSONArray
import java.time.LocalDate

enum class KametiEffectiveStatus(val label: String) {
    PENDING("Pending"),
    PARTIAL("Partial"),
    PAID_ON_TIME("Paid"),
    PAID_LATE("Paid Late"),
    DELAYED("Delayed"),
    MISSED("Missed"),
    SKIPPED("Skipped")
}

data class KametiMemberTurnEntry(
    val installmentIndex: Int,
    val memberName: String,
    val isUserPayoutTurn: Boolean,
    val contribution: KametiContributionEntity?,
    val effectiveStatus: KametiEffectiveStatus,
    val receiptPath: String?,
    val cleanNote: String
)

data class KametiTimelineEvent(
    val id: String,
    val installmentIndex: Int,
    val dateEpochDay: Long,
    val title: String,
    val detail: String,
    val amountPaisa: Long?,
    val isPositive: Boolean,
    val isAlert: Boolean,
    val receiptPath: String?
)

data class KametiAnalyticsSummary(
    val totalExpectedPaisa: Long,
    val totalPaidPaisa: Long,
    val remainingPendingPaisa: Long,
    val expectedPayoutPaisa: Long,
    val actualPayoutPaisa: Long?,
    val payoutVariancePaisa: Long?,
    val netPoolCashFlowPaisa: Long,
    val paidCount: Int,
    val paidLateCount: Int,
    val partialCount: Int,
    val delayedCount: Int,
    val missedCount: Int,
    val skippedCount: Int,
    val pendingCount: Int,
    val customIntervalDays: Int?,
    val members: List<KametiMemberTurnEntry>,
    val timeline: List<KametiTimelineEvent>
)

data class KametiScheduleValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

object KametiCalculator {

    private val membersTagRegex = Regex("""\s*\[members:([^\]]*)\]""")
    private val intervalTagRegex = Regex("""\s*\[interval_days:(\d+)\]""")
    private val receiptTagRegex = Regex("""\s*\[receipt:([^\]]+)\]""")
    private val delayedTagRegex = Regex("""\s*\[delayed\]""")

    fun displayNote(note: String): String {
        return note
            .replace(membersTagRegex, "")
            .replace(intervalTagRegex, "")
            .replace(receiptTagRegex, "")
            .replace(delayedTagRegex, "")
            .trim()
    }

    fun serializeMemberRosterJson(memberNames: List<String>): String? {
        val clean = memberNames.map { it.replace("|", "/").replace("[", "").replace("]", "").trim() }
        if (clean.none { it.isNotBlank() }) return null
        return JSONArray(clean).toString()
    }

    fun parseMemberRoster(kameti: KametiEntity): List<String> {
        val rawNames = parseRawMemberInputs(kameti)
        return (1..kameti.totalInstallments.coerceAtLeast(1)).map { idx ->
            val explicit = rawNames.getOrNull(idx - 1)?.takeIf { it.isNotBlank() }
            when {
                explicit != null -> explicit
                idx == kameti.myPayoutInstallment -> "You (Turn #$idx)"
                else -> "Member #$idx"
            }
        }
    }

    fun parseRawMemberInputs(kameti: KametiEntity): List<String> {
        val json = kameti.memberRosterJson?.takeIf { it.isNotBlank() }
        if (json != null) {
            runCatching {
                val arr = JSONArray(json)
                return List(arr.length()) { i -> arr.optString(i, "").trim() }
            }
        }
        return parseRawMemberInputs(kameti.note)
    }

    fun parseRawMemberInputs(note: String): List<String> {
        val match = membersTagRegex.find(note) ?: return emptyList()
        return match.groupValues.getOrNull(1)
            ?.split("|")
            ?.map { it.trim() }
            ?: emptyList()
    }

    fun parseCustomIntervalDays(kameti: KametiEntity): Int? =
        kameti.customIntervalDays?.takeIf { it in 1..365 } ?: parseCustomIntervalDays(kameti.note)

    fun parseCustomIntervalDays(note: String): Int? {
        val match = intervalTagRegex.find(note) ?: return null
        return match.groupValues.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..365 }
    }

    fun encodeKametiNote(
        userNote: String,
        memberNames: List<String> = emptyList(),
        customIntervalDays: Int? = null
    ): String {
        val cleanNote = displayNote(userNote)
        val cleanMembers = memberNames
            .map { it.replace("|", "/").replace("[", "").replace("]", "").trim() }
        val hasMembers = cleanMembers.any { it.isNotBlank() }
        val parts = mutableListOf<String>()
        if (cleanNote.isNotBlank()) parts += cleanNote
        if (hasMembers) parts += "[members:${cleanMembers.joinToString("|")}]"
        if (customIntervalDays != null && customIntervalDays in 1..365) {
            parts += "[interval_days:$customIntervalDays]"
        }
        return parts.joinToString(" ").trim()
    }

    fun resolveReceiptPath(contribution: KametiContributionEntity): String? =
        contribution.receiptRelativePath?.takeIf { it.isNotBlank() } ?: parseReceiptPath(contribution.note)

    fun parseReceiptPath(note: String): String? {
        val match = receiptTagRegex.find(note) ?: return null
        return match.groupValues.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    fun isExplicitlyDelayed(note: String): Boolean = delayedTagRegex.containsMatchIn(note)

    fun encodeContributionNote(
        userNote: String,
        receiptPath: String? = null,
        isDelayed: Boolean = false
    ): String {
        val cleanNote = displayNote(userNote)
        val cleanReceipt = receiptPath?.replace("[", "")?.replace("]", "")?.trim()?.takeIf { it.isNotBlank() }
        val parts = mutableListOf<String>()
        if (cleanNote.isNotBlank()) parts += cleanNote
        if (isDelayed) parts += "[delayed]"
        if (cleanReceipt != null) parts += "[receipt:$cleanReceipt]"
        return parts.joinToString(" ").trim()
    }

    fun effectiveStatus(
        contribution: KametiContributionEntity,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): KametiEffectiveStatus {
        return when (contribution.status) {
            ContributionStatus.PAID -> {
                val paidDay = contribution.lastPaidDateEpochDay
                if (paidDay != null && paidDay > contribution.dueDateEpochDay) {
                    KametiEffectiveStatus.PAID_LATE
                } else {
                    KametiEffectiveStatus.PAID_ON_TIME
                }
            }
            ContributionStatus.PARTIAL -> {
                if (isExplicitlyDelayed(contribution.note) || contribution.dueDateEpochDay < todayEpochDay) {
                    KametiEffectiveStatus.DELAYED
                } else {
                    KametiEffectiveStatus.PARTIAL
                }
            }
            ContributionStatus.MISSED -> KametiEffectiveStatus.MISSED
            ContributionStatus.SKIPPED -> KametiEffectiveStatus.SKIPPED
            ContributionStatus.PENDING -> {
                if (isExplicitlyDelayed(contribution.note) || contribution.dueDateEpochDay < todayEpochDay) {
                    KametiEffectiveStatus.DELAYED
                } else {
                    KametiEffectiveStatus.PENDING
                }
            }
        }
    }

    fun generateScheduleDates(
        startDateEpochDay: Long,
        totalInstallments: Int,
        cadence: KametiCadence,
        customIntervalDays: Int? = null
    ): List<LocalDate> {
        val anchor = runCatching { LocalDate.ofEpochDay(startDateEpochDay) }.getOrDefault(LocalDate.now())
        if (totalInstallments <= 0) return emptyList()
        return when {
            customIntervalDays != null && customIntervalDays in 1..365 -> {
                (0 until totalInstallments).map { idx ->
                    anchor.plusDays(idx.toLong() * customIntervalDays.toLong())
                }
            }
            cadence == KametiCadence.WEEKLY -> InstallmentSplitter.weeklyDates(anchor, totalInstallments)
            else -> InstallmentSplitter.monthlyDates(anchor, totalInstallments)
        }
    }

    fun validateScheduleUpdate(
        kameti: KametiEntity,
        contributions: List<KametiContributionEntity>,
        payout: KametiPayoutEntity?,
        newTotalInstallments: Int,
        newMyPayoutInstallment: Int,
        newContributionPaisa: Long,
        customIntervalDays: Int?
    ): KametiScheduleValidationResult {
        if (newContributionPaisa <= 0L) {
            return KametiScheduleValidationResult(false, "Contribution amount must be greater than zero")
        }
        if (newTotalInstallments !in 2..120) {
            return KametiScheduleValidationResult(false, "Installment count must be between 2 and 120")
        }
        val highestLockedIndex = contributions
            .filter {
                it.paidPaisa > 0L ||
                    it.status == ContributionStatus.PAID ||
                    it.status == ContributionStatus.PARTIAL
            }
            .maxOfOrNull { it.installmentIndex } ?: 0
        if (newTotalInstallments < highestLockedIndex) {
            return KametiScheduleValidationResult(
                false,
                "Cannot reduce installments below #$highestLockedIndex because payments are already recorded"
            )
        }
        if (newMyPayoutInstallment !in 1..newTotalInstallments) {
            return KametiScheduleValidationResult(
                false,
                "Your payout turn must be between 1 and $newTotalInstallments"
            )
        }
        if (payout?.status == PayoutStatus.RECEIVED && newMyPayoutInstallment != kameti.myPayoutInstallment) {
            return KametiScheduleValidationResult(
                false,
                "Cannot change payout turn after payout has already been received"
            )
        }
        if (customIntervalDays != null && customIntervalDays !in 1..365) {
            return KametiScheduleValidationResult(
                false,
                "Custom cadence interval must be between 1 and 365 days"
            )
        }
        return KametiScheduleValidationResult(true)
    }

    fun computeAnalytics(
        kameti: KametiEntity,
        contributions: List<KametiContributionEntity>,
        payout: KametiPayoutEntity?,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): KametiAnalyticsSummary {
        val sorted = contributions.sortedBy { it.installmentIndex }
        val roster = parseMemberRoster(kameti)
        val customDays = parseCustomIntervalDays(kameti)

        var paidCount = 0
        var paidLateCount = 0
        var partialCount = 0
        var delayedCount = 0
        var missedCount = 0
        var skippedCount = 0
        var pendingCount = 0

        val memberEntries = (1..kameti.totalInstallments.coerceAtLeast(sorted.size)).map { idx ->
            val contrib = sorted.firstOrNull { it.installmentIndex == idx }
            val eff = if (contrib != null) effectiveStatus(contrib, todayEpochDay) else KametiEffectiveStatus.PENDING
            when (eff) {
                KametiEffectiveStatus.PAID_ON_TIME -> paidCount++
                KametiEffectiveStatus.PAID_LATE -> {
                    paidCount++
                    paidLateCount++
                }
                KametiEffectiveStatus.PARTIAL -> partialCount++
                KametiEffectiveStatus.DELAYED -> delayedCount++
                KametiEffectiveStatus.MISSED -> missedCount++
                KametiEffectiveStatus.SKIPPED -> skippedCount++
                KametiEffectiveStatus.PENDING -> pendingCount++
            }
            KametiMemberTurnEntry(
                installmentIndex = idx,
                memberName = roster.getOrNull(idx - 1) ?: "Member #$idx",
                isUserPayoutTurn = idx == kameti.myPayoutInstallment,
                contribution = contrib,
                effectiveStatus = eff,
                receiptPath = contrib?.let { resolveReceiptPath(it) },
                cleanNote = contrib?.let { displayNote(it.note) }.orEmpty()
            )
        }

        val totalExpected = if (sorted.isNotEmpty()) {
            sorted.filter { it.status != ContributionStatus.SKIPPED }.sumOf { it.expectedPaisa }
        } else {
            kameti.contributionPaisa * kameti.totalInstallments
        }
        val totalPaid = sorted.sumOf { it.paidPaisa }
        val remaining = sorted
            .filter { it.status != ContributionStatus.PAID && it.status != ContributionStatus.SKIPPED }
            .sumOf { (it.expectedPaisa - it.paidPaisa).coerceAtLeast(0L) }

        val expectedPayout = payout?.expectedPaisa
            ?: kameti.expectedPayoutPaisa
            ?: (kameti.contributionPaisa * kameti.memberCount)
        val actualPayout = if (payout?.status == PayoutStatus.RECEIVED) payout.receivedPaisa else null
        val payoutVariance = actualPayout?.let { it - expectedPayout }
        val netCashFlow = (actualPayout ?: 0L) - totalPaid

        val timeline = mutableListOf<KametiTimelineEvent>()
        sorted.forEach { c ->
            val eff = effectiveStatus(c, todayEpochDay)
            val cleanNote = displayNote(c.note)
            val receipt = resolveReceiptPath(c)
            val memberLabel = roster.getOrNull(c.installmentIndex - 1) ?: "Turn #${c.installmentIndex}"

            if (c.paidPaisa > 0L) {
                val paidDay = c.lastPaidDateEpochDay ?: c.dueDateEpochDay
                val lateSuffix = if (eff == KametiEffectiveStatus.PAID_LATE) " (Late)" else ""
                timeline += KametiTimelineEvent(
                    id = "contrib_${c.id}",
                    installmentIndex = c.installmentIndex,
                    dateEpochDay = paidDay,
                    title = "Installment #${c.installmentIndex} · ${eff.label}$lateSuffix",
                    detail = buildString {
                        append(memberLabel)
                        if (cleanNote.isNotBlank()) append(" · $cleanNote")
                    },
                    amountPaisa = c.paidPaisa,
                    isPositive = false,
                    isAlert = eff == KametiEffectiveStatus.PAID_LATE,
                    receiptPath = receipt
                )
            } else if (eff == KametiEffectiveStatus.MISSED || eff == KametiEffectiveStatus.SKIPPED || eff == KametiEffectiveStatus.DELAYED) {
                timeline += KametiTimelineEvent(
                    id = "status_${c.id}",
                    installmentIndex = c.installmentIndex,
                    dateEpochDay = c.dueDateEpochDay,
                    title = "Installment #${c.installmentIndex} · ${eff.label}",
                    detail = buildString {
                        append(memberLabel)
                        if (cleanNote.isNotBlank()) append(" · $cleanNote")
                    },
                    amountPaisa = c.expectedPaisa,
                    isPositive = false,
                    isAlert = eff != KametiEffectiveStatus.SKIPPED,
                    receiptPath = receipt
                )
            }
        }
        if (payout != null && payout.status == PayoutStatus.RECEIVED && payout.receivedPaisa != null) {
            timeline += KametiTimelineEvent(
                id = "payout_${payout.id}",
                installmentIndex = kameti.myPayoutInstallment,
                dateEpochDay = payout.receivedDateEpochDay ?: payout.expectedDateEpochDay,
                title = "Committee Payout Received (Turn #${kameti.myPayoutInstallment})",
                detail = if (payoutVariance != null && payoutVariance != 0L) {
                    "Expected ${PkrFormatter.format(expectedPayout)} · Variance ${if (payoutVariance > 0) "+" else ""}${PkrFormatter.format(payoutVariance)}"
                } else {
                    "Matched expected payout"
                },
                amountPaisa = payout.receivedPaisa,
                isPositive = true,
                isAlert = (payoutVariance ?: 0L) < 0L,
                receiptPath = null
            )
        }

        return KametiAnalyticsSummary(
            totalExpectedPaisa = totalExpected,
            totalPaidPaisa = totalPaid,
            remainingPendingPaisa = remaining,
            expectedPayoutPaisa = expectedPayout,
            actualPayoutPaisa = actualPayout,
            payoutVariancePaisa = payoutVariance,
            netPoolCashFlowPaisa = netCashFlow,
            paidCount = paidCount,
            paidLateCount = paidLateCount,
            partialCount = partialCount,
            delayedCount = delayedCount,
            missedCount = missedCount,
            skippedCount = skippedCount,
            pendingCount = pendingCount,
            customIntervalDays = customDays,
            members = memberEntries,
            timeline = timeline.sortedWith(compareByDescending<KametiTimelineEvent> { it.dateEpochDay }.thenByDescending { it.installmentIndex })
        )
    }
}
