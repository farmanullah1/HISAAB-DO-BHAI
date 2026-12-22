package com.example.core.finance

import com.example.core.money.PkrFormatter
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

data class KarzQuantityBreakdown(
    val initialQuantity: Double,
    val additionalQuantity: Double,
    val totalQuantity: Double,
    val returnedQuantity: Double,
    val remainingQuantity: Double,
    val unit: String
)

data class KarzPersonSummary(
    val personKey: String,
    val displayName: String,
    val phoneNumber: String,
    val totalReceivablePaisa: Long,
    val totalPayablePaisa: Long,
    val netBalancePaisa: Long,
    val activeCount: Int,
    val settledCount: Int,
    val overdueCount: Int,
    val dueSoonCount: Int,
    val totalEventsCount: Int,
    val latestActivityEpochMs: Long,
    val debts: List<DebtWithDetails>
)

object KarzCalculator {

    private val qtyTagRegex = Regex("""\s*\[qty:(\d+(?:\.\d+)?)\]\s*$""")

    fun roundQuantity(value: Double): Double =
        (value.coerceAtLeast(0.0) * 1000.0).roundToLong() / 1000.0

    fun formatQuantity(value: Double): String {
        val rounded = roundQuantity(value)
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            BigDecimal.valueOf(rounded)
                .stripTrailingZeros()
                .toPlainString()
        }
    }

    fun formatQuantityWithUnit(value: Double?, unit: String): String {
        if (value == null) return ""
        val qtyStr = formatQuantity(value)
        val cleanUnit = unit.trim()
        return if (cleanUnit.isNotEmpty()) "$qtyStr $cleanUnit" else qtyStr
    }

    fun parseQuantityDelta(note: String): Double? {
        val match = qtyTagRegex.find(note) ?: return null
        return match.groupValues.getOrNull(1)?.toDoubleOrNull()?.takeIf { it > 0.0 }
    }

    fun resolveEventQuantity(event: DebtEventEntity): Double? =
        event.itemQuantity?.takeIf { it > 0.0 } ?: parseQuantityDelta(event.note)

    fun displayNote(note: String): String {
        return note.replace(qtyTagRegex, "").trim()
    }

    fun formatHumanQuantityNote(
        userNote: String,
        quantityDelta: Double?,
        unit: String,
        isReturn: Boolean
    ): String {
        val cleanUserNote = displayNote(userNote)
        if (quantityDelta == null || quantityDelta <= 0.0) {
            return cleanUserNote
        }
        val formattedQty = formatQuantity(quantityDelta)
        val prefix = buildString {
            append(if (isReturn) "Returned " else "Added ")
            append(formattedQty)
            if (unit.isNotBlank()) {
                append(' ')
                append(unit.trim())
            }
        }
        return if (cleanUserNote.isNotBlank()) "$prefix · $cleanUserNote" else prefix
    }

    fun encodeQuantityNote(
        userNote: String,
        quantityDelta: Double?,
        unit: String,
        isReturn: Boolean
    ): String {
        val cleanUserNote = displayNote(userNote)
        if (quantityDelta == null || quantityDelta <= 0.0) {
            return cleanUserNote
        }
        val formattedQty = formatQuantity(quantityDelta)
        val body = formatHumanQuantityNote(cleanUserNote, quantityDelta, unit, isReturn)
        return "$body [qty:$formattedQty]"
    }

    fun proportionalValuePaisa(
        outstandingPaisa: Long,
        targetQuantity: Double,
        remainingQuantity: Double
    ): Long {
        if (outstandingPaisa <= 0L || targetQuantity <= 0.0 || remainingQuantity <= 0.0) return 0L
        if (targetQuantity >= remainingQuantity - 0.0005) return outstandingPaisa
        val outBd = BigDecimal.valueOf(outstandingPaisa)
        val ratio = BigDecimal.valueOf(targetQuantity)
            .divide(BigDecimal.valueOf(remainingQuantity), 12, RoundingMode.HALF_UP)
        return outBd.multiply(ratio)
            .setScale(0, RoundingMode.HALF_UP)
            .toLong()
            .coerceIn(0L, outstandingPaisa)
    }

    fun computeQuantityBreakdown(
        debt: DebtEntity,
        events: List<DebtEventEntity>
    ): KarzQuantityBreakdown? {
        if (debt.kind != DebtKind.ITEM_SERVICE || debt.itemQuantity == null) return null

        val initialQty = roundQuantity(debt.itemQuantity)
        val addedQty = roundQuantity(
            events.filter { it.type == DebtEventType.ADDITIONAL_ADVANCE }
                .sumOf { resolveEventQuantity(it) ?: 0.0 }
        )
        val totalQty = roundQuantity(initialQty + addedQty)

        val repaymentEvents = events.filter { it.type == DebtEventType.REPAYMENT }
        val explicitReturned = roundQuantity(
            repaymentEvents.sumOf { resolveEventQuantity(it) ?: 0.0 }
        )
        val hasUnlabeledRepayment = repaymentEvents.any { resolveEventQuantity(it) == null }

        val advances = events.filter { it.type == DebtEventType.ADDITIONAL_ADVANCE }.sumOf { it.amountPaisa }
        val totalPrincipal = debt.originalPrincipalPaisa + advances
        val totalRepaid = repaymentEvents.sumOf { it.amountPaisa }

        val returnedQty = when {
            debt.status == DebtStatus.SETTLED || debt.status == DebtStatus.WRITTEN_OFF -> totalQty
            !hasUnlabeledRepayment -> explicitReturned.coerceAtMost(totalQty)
            totalPrincipal > 0L -> {
                // Fallback for legacy item repayments created before explicit quantity columns/tags
                val est = BigDecimal.valueOf(totalQty)
                    .multiply(BigDecimal.valueOf(totalRepaid))
                    .divide(BigDecimal.valueOf(totalPrincipal), 6, RoundingMode.HALF_UP)
                    .toDouble()
                roundQuantity(maxOf(explicitReturned, est).coerceAtMost(totalQty))
            }
            else -> explicitReturned.coerceAtMost(totalQty)
        }

        val remainingQty = if (debt.status == DebtStatus.SETTLED || debt.status == DebtStatus.WRITTEN_OFF) {
            0.0
        } else {
            roundQuantity((totalQty - returnedQty).coerceAtLeast(0.0))
        }

        return KarzQuantityBreakdown(
            initialQuantity = initialQty,
            additionalQuantity = addedQty,
            totalQuantity = totalQty,
            returnedQuantity = returnedQty,
            remainingQuantity = remainingQty,
            unit = debt.itemUnit.trim()
        )
    }

    /**
     * Audit invariant: Hisaab Do Bhai operates strictly as an interest-free (Qard Hasan) ledger.
     * Legacy interest fields (`isInterestEnabled`, `interestRatePercent`) never silently accrue interest.
     */
    fun isInterestAccrued(debt: DebtEntity): Boolean = false

    fun interestAuditSummary(debt: DebtEntity): String {
        return if (debt.isInterestEnabled || debt.interestRatePercent > 0.0) {
            "Inactive · Not accrued on principal (0% Qard Hasan mode)"
        } else {
            "Unused · 0% (Interest-free ledger)"
        }
    }

    fun groupByPerson(debts: List<DebtWithDetails>): List<KarzPersonSummary> {
        if (debts.isEmpty()) return emptyList()
        return debts
            .groupBy { it.debt.personName.trim().lowercase(Locale.ROOT) }
            .mapNotNull { (key, list) ->
                if (key.isBlank() || list.isEmpty()) return@mapNotNull null
                val latestDebt = list.maxByOrNull { it.debt.updatedAtEpochMs } ?: list.first()
                val phone = list
                    .sortedByDescending { it.debt.updatedAtEpochMs }
                    .firstNotNullOfOrNull { it.debt.phoneNumber.trim().takeIf { p -> p.isNotBlank() } }
                    .orEmpty()

                var receivable = 0L
                var payable = 0L
                var activeCount = 0
                var settledCount = 0
                var overdueCount = 0
                var dueSoonCount = 0
                var eventsCount = 0
                var latestActivity = 0L

                list.forEach { item ->
                    val outstanding = item.outstandingPaisa
                    if (item.debt.direction == DebtDirection.I_GAVE) {
                        receivable += outstanding
                    } else {
                        payable += outstanding
                    }
                    if (item.debt.status == DebtStatus.ACTIVE || item.debt.status == DebtStatus.PARTIALLY_PAID) {
                        activeCount++
                    } else {
                        settledCount++
                    }
                    if (item.isOverdue) overdueCount++
                    if (item.isDueSoon) dueSoonCount++
                    eventsCount += item.events.size
                    val eventMax = item.events.maxOfOrNull { it.dateEpochMs } ?: 0L
                    latestActivity = maxOf(latestActivity, item.debt.updatedAtEpochMs, eventMax)
                }

                KarzPersonSummary(
                    personKey = key,
                    displayName = latestDebt.debt.personName.trim(),
                    phoneNumber = phone,
                    totalReceivablePaisa = receivable,
                    totalPayablePaisa = payable,
                    netBalancePaisa = receivable - payable,
                    activeCount = activeCount,
                    settledCount = settledCount,
                    overdueCount = overdueCount,
                    dueSoonCount = dueSoonCount,
                    totalEventsCount = eventsCount,
                    latestActivityEpochMs = latestActivity,
                    debts = list.sortedByDescending { it.debt.updatedAtEpochMs }
                )
            }
            .sortedWith(
                compareByDescending<KarzPersonSummary> { it.activeCount > 0 }
                    .thenByDescending { it.overdueCount }
                    .thenByDescending { it.latestActivityEpochMs }
            )
    }

    fun buildDebtCsvStatement(debtDetails: DebtWithDetails): String {
        val debt = debtDetails.debt
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("Section,Person,Direction,Kind,EventType,Date,AmountPKR,ItemQtyRemaining,ItemUnit,Note,WalletLinked,InterestAudit")
        val directionLabel = if (debt.direction == DebtDirection.I_GAVE) "Receivable (I Gave)" else "Payable (I Took)"
        val kindLabel = if (debt.kind == DebtKind.ITEM_SERVICE) "Item/Service" else "Cash Loan"
        val walletLabel = debtDetails.linkedAccountName ?: "Ledger-only"
        val interestLabel = interestAuditSummary(debt)
        val breakdown = debtDetails.quantityBreakdown
        val remainingQtyStr = breakdown?.let { formatQuantity(it.remainingQuantity) }.orEmpty()

        sb.appendLine(
            listOf(
                "SUMMARY",
                debt.personName,
                directionLabel,
                kindLabel,
                debt.status.name,
                dateFmt.format(Date(debt.dateEpochMs)),
                PkrFormatter.toDecimalString(debtDetails.outstandingPaisa),
                remainingQtyStr,
                debt.itemUnit,
                debt.description.ifBlank { debt.itemDescription },
                walletLabel,
                interestLabel
            ).joinToString(",") { csvCell(it) }
        )

        debtDetails.events.forEach { ev ->
            val evQty = resolveEventQuantity(ev)?.let { formatQuantity(it) }.orEmpty()
            sb.appendLine(
                listOf(
                    "EVENT",
                    debt.personName,
                    directionLabel,
                    kindLabel,
                    ev.type.name,
                    dateFmt.format(Date(ev.dateEpochMs)),
                    PkrFormatter.toDecimalString(ev.amountPaisa),
                    evQty,
                    ev.itemUnit.ifBlank { debt.itemUnit },
                    displayNote(ev.note),
                    walletLabel,
                    interestLabel
                ).joinToString(",") { csvCell(it) }
            )
        }
        return sb.toString()
    }

    fun buildPersonStatementText(person: KarzPersonSummary): String {
        val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
        val sb = StringBuilder()
        sb.append("*HISAAB DO BHAI — PERSON LEDGER SUMMARY*\n")
        sb.append("Person: ${person.displayName}\n")
        if (person.phoneNumber.isNotBlank()) {
            sb.append("Phone: ${person.phoneNumber}\n")
        }
        sb.append("Receivable (Owes You): ${PkrFormatter.format(person.totalReceivablePaisa)}\n")
        sb.append("Payable (You Owe): ${PkrFormatter.format(person.totalPayablePaisa)}\n")
        val netLabel = when {
            person.netBalancePaisa > 0L -> "${PkrFormatter.format(person.netBalancePaisa)} owed to you"
            person.netBalancePaisa < 0L -> "${PkrFormatter.format(-person.netBalancePaisa)} owed by you"
            else -> "Balanced (₨ 0)"
        }
        sb.append("Net Position: $netLabel\n")
        sb.append("Active Records: ${person.activeCount} · Settled: ${person.settledCount}\n")
        sb.append("----------------------------------\n")
        person.debts.forEach { item ->
            val dir = if (item.debt.direction == DebtDirection.I_GAVE) "Owes You" else "You Owe"
            val status = item.calculatedStatus.name.replace('_', ' ')
            val label = item.debt.itemDescription.ifBlank { item.debt.description.ifBlank { "Loan" } }
            val qtySuffix = item.quantityBreakdown?.let {
                " (${formatQuantity(it.remainingQuantity)}/${formatQuantity(it.totalQuantity)} ${it.unit} left)".trim()
            }.orEmpty()
            sb.append("• ${dateFmt.format(Date(item.debt.dateEpochMs))} · $dir · $label$qtySuffix — Outstanding: ${PkrFormatter.format(item.outstandingPaisa)} [$status]\n")
        }
        sb.append("Generated offline via Hisaab Do Bhai (${dateFmt.format(Date())})")
        return sb.toString()
    }

    fun buildPersonCsvStatement(person: KarzPersonSummary): String {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("Person,RecordId,Direction,Kind,Status,Date,DueDate,Description,PrincipalPKR,RepaidPKR,OutstandingPKR,RemainingQty,TotalQty,Unit")
        person.debts.forEach { item ->
            val breakdown = item.quantityBreakdown
            sb.appendLine(
                listOf(
                    person.displayName,
                    item.debt.id.toString(),
                    if (item.debt.direction == DebtDirection.I_GAVE) "Owes You" else "You Owe",
                    item.debt.kind.name,
                    item.calculatedStatus.name,
                    dateFmt.format(Date(item.debt.dateEpochMs)),
                    item.debt.dueDateEpochMs?.let { dateFmt.format(Date(it)) }.orEmpty(),
                    item.debt.itemDescription.ifBlank { item.debt.description },
                    PkrFormatter.toDecimalString(item.totalPrincipalPaisa),
                    PkrFormatter.toDecimalString(item.totalRepaidPaisa),
                    PkrFormatter.toDecimalString(item.outstandingPaisa),
                    breakdown?.let { formatQuantity(it.remainingQuantity) }.orEmpty(),
                    breakdown?.let { formatQuantity(it.totalQuantity) }.orEmpty(),
                    item.debt.itemUnit
                ).joinToString(",") { csvCell(it) }
            )
        }
        return sb.toString()
    }

    private fun csvCell(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
