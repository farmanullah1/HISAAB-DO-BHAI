package com.example.ui.karz

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withRotation
import com.example.R
import com.example.core.finance.KarzCalculator
import com.example.core.finance.KarzPersonSummary
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEventType
import com.example.data.model.DebtKind
import com.example.data.model.DebtWithDetails
import com.example.core.money.PkrFormatter
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object KarzSlipGenerator {

    enum class ReminderTone {
        POLITE_BILINGUAL,
        FORMAL_BUSINESS,
        DETAILED_BREAKDOWN
    }

    enum class SlipMode(val label: String, val badgeTitle: String) {
        REMINDER("Reminder", "PAYMENT REMINDER"),
        REPAYMENT_RECEIPT("Receipt", "REPAYMENT RECEIPT"),
        FINAL_SETTLEMENT("Final Settlement", "FINAL SETTLEMENT"),
        FULL_STATEMENT("Statement", "FULL LEDGER STATEMENT")
    }

    private fun formatItemSummary(debtDetails: DebtWithDetails): String? {
        val debt = debtDetails.debt
        if (debt.kind != DebtKind.ITEM_SERVICE) return null
        val breakdown = debtDetails.quantityBreakdown
        val baseLabel = debt.itemDescription.ifBlank { debt.description }.ifBlank { "Item / Service" }
        if (breakdown != null) {
            val remStr = KarzCalculator.formatQuantity(breakdown.remainingQuantity)
            val totStr = KarzCalculator.formatQuantity(breakdown.totalQuantity)
            val unitSuffix = if (breakdown.unit.isNotBlank()) " ${breakdown.unit}" else ""
            return "$remStr of $totStr$unitSuffix $baseLabel remaining"
        }
        val qtyStr = debt.itemQuantity?.let { KarzCalculator.formatQuantity(it) }
        return listOfNotNull(
            qtyStr,
            debt.itemUnit.takeIf { it.isNotBlank() },
            baseLabel
        ).joinToString(" ").trim()
    }

    fun generateReminderText(
        debtDetails: DebtWithDetails,
        tone: ReminderTone,
        mode: SlipMode = SlipMode.REMINDER
    ): String {
        val debt = debtDetails.debt
        val personName = debt.personName
        val outstandingPkr = PkrFormatter.formatPaisa(debtDetails.outstandingPaisa)
        val totalPkr = PkrFormatter.formatPaisa(debtDetails.totalPrincipalPaisa)
        val repaidPkr = PkrFormatter.formatPaisa(debtDetails.totalRepaidPaisa)
        val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.US)
        val dueDateStr = debt.dueDateEpochMs?.let { dateFormatter.format(Date(it)) } ?: "Open date"
        val isGave = debt.direction == DebtDirection.I_GAVE
        val itemSummary = formatItemSummary(debtDetails)
        val itemLine = if (itemSummary != null) "\nItem / Service: $itemSummary" else ""
        val latestRepayment = debtDetails.events.lastOrNull { it.type == DebtEventType.REPAYMENT }
        val latestRepaymentStr = latestRepayment?.let {
            "${PkrFormatter.formatPaisa(it.amountPaisa)} on ${dateFormatter.format(Date(it.dateEpochMs))}"
        }

        if (mode == SlipMode.FINAL_SETTLEMENT && tone == ReminderTone.POLITE_BILINGUAL) {
            return if (debtDetails.outstandingPaisa == 0L) {
                """
Hello $personName,

Thank you! Confirming that our ledger record is now FULLY SETTLED.$itemLine
Total Amount: $totalPkr
Total Settled: $repaidPkr
Remaining Balance: $outstandingPkr

Thank you for your trust and clear hisaab!
                """.trimIndent()
            } else {
                """
Hello $personName,

Sharing our current settlement summary:$itemLine
Total Amount: $totalPkr · Settled so far: $repaidPkr
Final Remaining Balance: $outstandingPkr

Please confirm once the remaining balance is cleared. Thank you!
                """.trimIndent()
            }
        }

        if (mode == SlipMode.REPAYMENT_RECEIPT && tone == ReminderTone.POLITE_BILINGUAL) {
            val receivedLine = if (latestRepaymentStr != null) {
                "Latest Payment Recorded: $latestRepaymentStr\n"
            } else {
                ""
            }
            return """
Hello $personName,

Confirming receipt on our ledger:$itemLine
${receivedLine}Total Paid to Date: $repaidPkr
Remaining Balance: $outstandingPkr
Due Date: $dueDateStr

JazakAllah / Thank you!
            """.trimIndent()
        }

        val effectiveTone = if (mode == SlipMode.FULL_STATEMENT && tone == ReminderTone.POLITE_BILINGUAL) {
            ReminderTone.DETAILED_BREAKDOWN
        } else {
            tone
        }

        return when (effectiveTone) {
            ReminderTone.POLITE_BILINGUAL -> {
                if (isGave) {
                    """
Hello $personName,

Hope you are doing well. Just a gentle reminder regarding our ledger balance:$itemLine
Outstanding Balance: $outstandingPkr
(Total: $totalPkr · Repaid: $repaidPkr)
Due Date: $dueDateStr

Please let me know at your convenience. Thank you!
                    """.trimIndent()
                } else {
                    """
Hello $personName,

Quick confirmation of our mutual ledger balance:$itemLine
Outstanding Payable: $outstandingPkr
(Total: $totalPkr · Repaid: $repaidPkr)
Due Date: $dueDateStr

I will complete the remaining repayment soon. Thank you!
                    """.trimIndent()
                }
            }

            ReminderTone.FORMAL_BUSINESS -> {
                val docTitle = when (mode) {
                    SlipMode.REMINDER -> "HISAAB DO BHAI — STATEMENT SUMMARY"
                    SlipMode.REPAYMENT_RECEIPT -> "HISAAB DO BHAI — REPAYMENT RECEIPT"
                    SlipMode.FINAL_SETTLEMENT -> "HISAAB DO BHAI — FINAL SETTLEMENT"
                    SlipMode.FULL_STATEMENT -> "HISAAB DO BHAI — FULL LEDGER STATEMENT"
                }
                val itemBlock = if (itemSummary != null) "\nItem / Service: $itemSummary (Est. Ref.)" else ""
                val latestBlock = if (mode == SlipMode.REPAYMENT_RECEIPT && latestRepaymentStr != null) {
                    "\nLatest Receipt: $latestRepaymentStr"
                } else {
                    ""
                }
                """
*$docTitle*
Client / Person: $personName
Type: ${if (isGave) "Karz Receivable (I Gave)" else "Karz Payable (I Took)"}$itemBlock
Due Date: $dueDateStr$latestBlock
----------------------------------
Total Principal: $totalPkr
Total Repaid:    $repaidPkr
NET BALANCE:     $outstandingPkr
----------------------------------
Interest/Markup: None (0% Qard Hasan)
Status: ${if (debtDetails.outstandingPaisa == 0L) "FULLY SETTLED" else "PENDING"}
Date Generated: ${dateFormatter.format(Date())}
                """.trimIndent()
            }

            ReminderTone.DETAILED_BREAKDOWN -> {
                val sb = StringBuilder()
                val header = when (mode) {
                    SlipMode.REMINDER -> "HISAAB DO BHAI — ITEMIZED LEDGER"
                    SlipMode.REPAYMENT_RECEIPT -> "HISAAB DO BHAI — PAYMENT RECEIPT"
                    SlipMode.FINAL_SETTLEMENT -> "HISAAB DO BHAI — FINAL SETTLEMENT LEDGER"
                    SlipMode.FULL_STATEMENT -> "HISAAB DO BHAI — FULL KARZ STATEMENT"
                }
                sb.append("*$header*\n")
                sb.append("Person: $personName\n")
                sb.append("Account Direction: ${if (isGave) "Receivable" else "Payable"}\n")
                if (itemSummary != null) {
                    sb.append("Item / Service: $itemSummary\n")
                }
                sb.append("Interest/Markup: None (0% Qard Hasan)\n")
                sb.append("Due Date: $dueDateStr\n\n")
                sb.append("*HISTORY & REPAYMENTS:*\n")
                sb.append("• Initial Debt (${dateFormatter.format(Date(debt.dateEpochMs))}): ${PkrFormatter.formatPaisa(debt.originalPrincipalPaisa)}\n")

                debtDetails.events.forEach { event ->
                    val date = dateFormatter.format(Date(event.dateEpochMs))
                    val amt = PkrFormatter.formatPaisa(event.amountPaisa)
                    val cleanNote = KarzCalculator.displayNote(event.note)
                    when (event.type) {
                        DebtEventType.REPAYMENT -> sb.append("• Repayment ($date): -$amt (${cleanNote.ifBlank { "Payment recorded" }})\n")
                        DebtEventType.ADDITIONAL_ADVANCE -> sb.append("• Additional Advance ($date): +$amt (${cleanNote.ifBlank { "Advance" }})\n")
                        DebtEventType.ADJUSTMENT -> sb.append("• Adjustment ($date): -$amt ($cleanNote)\n")
                        DebtEventType.ORIGINAL_ADVANCE -> sb.append("• Opening Advance ($date): +$amt (${cleanNote.ifBlank { "Opening" }})\n")
                        DebtEventType.WRITE_OFF -> sb.append("• Written Off ($date): -$amt (${cleanNote.ifBlank { "Forgiven" }})\n")
                    }
                }

                sb.append("\n----------------------------------\n")
                sb.append("*CURRENT OUTSTANDING: $outstandingPkr*\n")
                sb.append("Generated with Hisaab Do Bhai (100% Offline)")
                sb.toString()
            }
        }
    }

    /**
     * Renders a high-resolution visual Frosted Emerald styled Karz slip card as a PNG Bitmap.
     */
    fun createSlipBitmap(
        context: Context,
        debtDetails: DebtWithDetails,
        mode: SlipMode = SlipMode.REMINDER
    ): Bitmap {
        val width = 900
        val height = 1200
        val bitmap = createBitmap(width, height)
        val canvas = Canvas(bitmap)

        val debt = debtDetails.debt
        val isGave = debt.direction == DebtDirection.I_GAVE
        val isItemService = debt.kind == DebtKind.ITEM_SERVICE
        val itemSummary = formatItemSummary(debtDetails)
        val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.US)

        val displayFont = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull()
            ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val bodyFont = runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull()
            ?: Typeface.DEFAULT

        // Warm emerald-ivory canvas background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFFF3F6F2.toInt(), 0xFFE6EFE9.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Elevated White Card Container
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.FILL
            setShadowLayer(26f, 0f, 12f, 0x1F0F241D)
        }
        val cardRect = RectF(50f, 50f, width - 50f, height - 50f)
        canvas.drawRoundRect(cardRect, 34f, 34f, cardPaint)

        // Card Border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFCFE0D6.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(cardRect, 34f, 34f, borderPaint)

        // Gradient Header Top Crest
        val accentHex = if (isGave) 0xFF176B4B.toInt() else 0xFFC85B3C.toInt()
        val accentDeep = if (isGave) 0xFF0A3927.toInt() else 0xFF8C3A23.toInt()
        val goldHex = 0xFFD7AD55.toInt()
        val topBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(50f, 50f, width - 50f, 185f, accentHex, accentDeep, Shader.TileMode.CLAMP)
            style = Paint.Style.FILL
        }
        val topBarRect = RectF(50f, 50f, width - 50f, 182f)
        canvas.drawRoundRect(topBarRect, 34f, 34f, topBarPaint)
        canvas.drawRect(50f, 120f, width - 50f, 182f, topBarPaint)

        // Subtle geometric circles inside crest
        val crestPattern = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0x26D7AD55.toInt()
        }
        canvas.drawCircle(width - 110f, 118f, 68f, crestPattern)
        canvas.drawCircle(width - 110f, 118f, 44f, crestPattern)

        // Antique-gold hairline rule separating crest
        canvas.drawRect(50f, 178f, width - 50f, 184f, Paint().apply { color = goldHex })

        // Small gold emblem dot + header text
        canvas.drawCircle(104f, 116f, 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldHex })
        canvas.drawCircle(104f, 116f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentDeep })
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 29f
            letterSpacing = 0.04f
            typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        canvas.drawText("HISAAB DO BHAI  ·  ${mode.badgeTitle}", 132f, 126f, headerTextPaint)

        // Direction Badge
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isGave) 0x1A0E6A52 else 0x1AC85B3C
            style = Paint.Style.FILL
        }
        val badgeRect = RectF(90f, 210f, 560f, 270f)
        canvas.drawRoundRect(badgeRect, 16f, 16f, badgePaint)

        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentHex
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val badgeLabel = when {
            isItemService && isGave -> "ITEM / SERVICE LENT (RECEIVABLE)"
            isItemService && !isGave -> "ITEM / SERVICE TAKEN (PAYABLE)"
            isGave -> "KARZ GIVEN (RECEIVABLE)"
            else -> "KARZ TAKEN (PAYABLE)"
        }
        canvas.drawText(badgeLabel, 110f, 249f, badgeTextPaint)

        // Person Name
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF10201A.toInt()
            textSize = 50f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(debt.personName, 90f, 350f, namePaint)

        // Phone / item subinfo
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF536B61.toInt()
            textSize = 26f
        }
        val subInfo = buildString {
            if (debt.phoneNumber.isNotBlank()) append("Phone: ${debt.phoneNumber}") else append("Offline Ledger Record")
            if (itemSummary != null) append("  ·  $itemSummary")
        }
        canvas.drawText(subInfo, 90f, 395f, subPaint)

        // Divider
        val dividerPaint = Paint().apply {
            color = 0xFFE2ECE6.toInt()
            strokeWidth = 2f
        }
        canvas.drawLine(90f, 430f, width - 90f, 430f, dividerPaint)

        // Outstanding / Status Box
        val balanceBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF7FAF8.toInt()
            style = Paint.Style.FILL
        }
        val balanceBoxRect = RectF(90f, 470f, width - 90f, 650f)
        canvas.drawRoundRect(balanceBoxRect, 24f, 24f, balanceBoxPaint)
        canvas.drawRoundRect(balanceBoxRect, 24f, 24f, borderPaint)

        val balanceLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF536B61.toInt()
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boxTitle = if (debtDetails.outstandingPaisa == 0L) {
            "SETTLED BALANCE"
        } else if (isItemService) {
            "OUTSTANDING EST. REFERENCE VALUE"
        } else {
            "CURRENT OUTSTANDING BALANCE"
        }
        canvas.drawText(boxTitle, 130f, 525f, balanceLabelPaint)

        val balanceAmountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentHex
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(PkrFormatter.formatPaisa(debtDetails.outstandingPaisa), 130f, 605f, balanceAmountPaint)

        // Summary Statistics Row
        val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF536B61.toInt()
            textSize = 24f
        }
        val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF10201A.toInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        canvas.drawText("Total Principal:", 90f, 720f, statLabelPaint)
        canvas.drawText(PkrFormatter.formatPaisa(debtDetails.totalPrincipalPaisa), 90f, 760f, statValPaint)

        canvas.drawText("Total Settled:", 380f, 720f, statLabelPaint)
        canvas.drawText(PkrFormatter.formatPaisa(debtDetails.totalRepaidPaisa), 380f, 760f, statValPaint)

        canvas.drawText("Due Date:", 650f, 720f, statLabelPaint)
        val dueDateText = debt.dueDateEpochMs?.let { dateFormatter.format(Date(it)) } ?: "Open"
        canvas.drawText(dueDateText, 650f, 760f, statValPaint)

        // Repayment Progress Bar
        val progressBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2ECE6.toInt()
            style = Paint.Style.FILL
        }
        val progressRect = RectF(90f, 805f, width - 90f, 825f)
        canvas.drawRoundRect(progressRect, 10f, 10f, progressBgPaint)

        val progress = if (debtDetails.totalPrincipalPaisa > 0) {
            (debtDetails.totalRepaidPaisa.toFloat() / debtDetails.totalPrincipalPaisa.toFloat()).coerceIn(0f, 1f)
        } else 0f

        val progressFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentHex
            style = Paint.Style.FILL
        }
        val fillWidth = 90f + ((width - 180f) * progress)
        val fillRect = RectF(90f, 805f, fillWidth, 825f)
        canvas.drawRoundRect(fillRect, 10f, 10f, progressFillPaint)

        val pctText = "${(progress * 100).toInt()}% Settled"
        canvas.drawText(pctText, 90f, 865f, statLabelPaint)

        // Perforated ticket notches + dashed tear line
        val notchColor = 0xFFE9F0EB.toInt()
        val notchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = notchColor }
        canvas.drawCircle(50f, 895f, 20f, notchPaint)
        canvas.drawCircle(width - 50f, 895f, 20f, notchPaint)
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC4D6CC.toInt()
            strokeWidth = 2.5f
            pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
        }
        canvas.drawLine(82f, 895f, width - 82f, 895f, dashPaint)

        val purposeText = itemSummary ?: debt.description
        if (purposeText.isNotBlank()) {
            canvas.drawText("Item / Purpose: $purposeText", 90f, 946f, statLabelPaint.apply { typeface = bodyFont })
        }
        val genDate = "Slip issued: ${dateFormatter.format(Date())} · Hisaab Do Bhai Ledger"
        canvas.drawText(genDate, 90f, 996f, statLabelPaint.apply { typeface = bodyFont })

        // Embossed circular seal stamp on bottom-right
        val sealLabel = if (debtDetails.outstandingPaisa == 0L) "SETTLED" else "VERIFIED"
        val sealColor = if (debtDetails.outstandingPaisa == 0L) 0xFF176B4B.toInt() else goldHex
        canvas.withRotation(-12f, width - 190f, 1050f) {
            val sealRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                color = sealColor and 0x00FFFFFF or (0x99 shl 24)
            }
            drawCircle(width - 190f, 1050f, 70f, sealRing)
            sealRing.strokeWidth = 1.8f
            drawCircle(width - 190f, 1050f, 58f, sealRing)
            val sealText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = sealColor and 0x00FFFFFF or (0xB8 shl 24)
                textSize = 20f
                letterSpacing = 0.08f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(displayFont, Typeface.BOLD)
            }
            drawText(sealLabel, width - 190f, 1046f, sealText)
            sealText.textSize = 14f
            drawText("OFFLINE", width - 190f, 1068f, sealText)
        }

        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF637B70.toInt()
            textSize = 21f
            typeface = Typeface.create(bodyFont, Typeface.ITALIC)
        }
        canvas.drawText("Verified Offline Digital Slip · 100% Private Record", 90f, 1106f, stampPaint)

        return bitmap
    }

    fun saveSlipToCache(
        context: Context,
        debtDetails: DebtWithDetails,
        mode: SlipMode = SlipMode.REMINDER
    ): Uri {
        val bitmap = createSlipBitmap(context, debtDetails, mode)
        val cacheFile = File(context.cacheDir, "hisaab_slip_${debtDetails.debt.id}_${mode.name.lowercase()}.png")
        FileOutputStream(cacheFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )
    }

    fun generatePdfStatement(
        context: Context,
        debtDetails: DebtWithDetails,
        mode: SlipMode = SlipMode.REMINDER
    ): Uri {
        val debt = debtDetails.debt
        val itemSummary = formatItemSummary(debtDetails)
        val document = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        val dateFormatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        val shortDate = SimpleDateFormat("dd MMM yyyy", Locale.US)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF10201A.toInt()
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("HISAAB DO BHAI · ${mode.badgeTitle}", 40f, 50f, headerPaint)

        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF536B61.toInt()
            textSize = 10f
        }
        canvas.drawText("OFFICIAL KARZ LEDGER STATEMENT • 100% OFFLINE SECURE • INTEREST-FREE (0%)", 40f, 65f, subHeaderPaint)

        val linePaint = Paint().apply {
            color = 0xFFD0DDD6.toInt()
            strokeWidth = 1f
        }
        canvas.drawLine(40f, 75f, 555f, 75f, linePaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF333333.toInt()
            textSize = 11f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF111111.toInt()
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        canvas.drawText("Person Name:", 40f, 100f, textPaint)
        canvas.drawText(debt.personName, 130f, 100f, boldPaint)

        canvas.drawText("Account Direction:", 310f, 100f, textPaint)
        val dirStr = if (debt.direction == DebtDirection.I_GAVE) "Karz Given (Receivable)" else "Karz Taken (Payable)"
        canvas.drawText(dirStr, 420f, 100f, boldPaint)

        canvas.drawText("Contact Phone:", 40f, 120f, textPaint)
        canvas.drawText(debt.phoneNumber.ifBlank { "N/A" }, 130f, 120f, textPaint)

        canvas.drawText("Due Date:", 310f, 120f, textPaint)
        val dueStr = debt.dueDateEpochMs?.let { shortDate.format(Date(it)) } ?: "Open date"
        canvas.drawText(dueStr, 420f, 120f, textPaint)

        canvas.drawText("Statement Date:", 40f, 140f, textPaint)
        canvas.drawText(dateFormatter.format(Date()), 130f, 140f, textPaint)

        if (itemSummary != null) {
            canvas.drawText("Item / Service:", 310f, 140f, textPaint)
            canvas.drawText(itemSummary.take(28), 420f, 140f, boldPaint)
        }

        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFEEF3EF.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(40f, 160f, 555f, 220f), 8f, 8f, boxPaint)

        val statTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF536B61.toInt()
            textSize = 9f
        }
        val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF10201A.toInt()
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val balanceValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (debt.direction == DebtDirection.I_GAVE) 0xFF0E6A52.toInt() else 0xFFC85B3C.toInt()
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        canvas.drawText("TOTAL ADVANCE", 60f, 180f, statTitlePaint)
        canvas.drawText(PkrFormatter.formatPaisa(debtDetails.totalPrincipalPaisa), 60f, 202f, statValuePaint)

        canvas.drawText("TOTAL SETTLED", 220f, 180f, statTitlePaint)
        canvas.drawText(PkrFormatter.formatPaisa(debtDetails.totalRepaidPaisa), 220f, 202f, statValuePaint)

        canvas.drawText("NET OUTSTANDING", 380f, 180f, statTitlePaint)
        canvas.drawText(PkrFormatter.formatPaisa(debtDetails.outstandingPaisa), 380f, 202f, balanceValPaint)

        canvas.drawText("TRANSACTION & REPAYMENT HISTORY", 40f, 255f, boldPaint)
        val tableHeadPaint = Paint().apply {
            color = 0xFFE3ECE6.toInt()
            style = Paint.Style.FILL
        }
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF10201A.toInt()
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        fun drawTableHeader(targetCanvas: Canvas, y: Float) {
            targetCanvas.drawRect(40f, y, 555f, y + 22f, tableHeadPaint)
            targetCanvas.drawText("Date", 50f, y + 15f, thPaint)
            targetCanvas.drawText("Event Type", 140f, y + 15f, thPaint)
            targetCanvas.drawText("Note / Description", 260f, y + 15f, thPaint)
            targetCanvas.drawText("Amount", 480f, y + 15f, thPaint)
        }

        fun drawPageFooter(targetCanvas: Canvas, number: Int) {
            targetCanvas.drawLine(40f, 770f, 555f, 770f, linePaint)
            targetCanvas.drawText(
                "Generated offline from Hisaab Do Bhai · Page $number",
                40f,
                790f,
                subHeaderPaint
            )
            targetCanvas.drawText("Authorized Signature: ___________________________", 320f, 810f, subHeaderPaint)
        }

        var curY = 270f
        drawTableHeader(canvas, curY)
        curY += 38f

        canvas.drawText(shortDate.format(Date(debt.dateEpochMs)), 50f, curY, textPaint)
        canvas.drawText("Initial Entry", 140f, curY, boldPaint)
        canvas.drawText((itemSummary ?: debt.description).ifBlank { "Opening ledger balance" }.take(38), 260f, curY, textPaint)
        canvas.drawText(PkrFormatter.formatPaisa(debt.originalPrincipalPaisa), 480f, curY, boldPaint)
        curY += 22f

        debtDetails.events.forEach { event ->
            if (curY > 742f) {
                drawPageFooter(canvas, pageNum)
                document.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNum).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                canvas.drawText("HISAAB DO BHAI · ${debt.personName} (Continued)", 40f, 45f, boldPaint)
                drawTableHeader(canvas, 60f)
                curY = 98f
            }

            canvas.drawLine(40f, curY - 14f, 555f, curY - 14f, linePaint)
            canvas.drawText(shortDate.format(Date(event.dateEpochMs)), 50f, curY, textPaint)
            val typeName = when (event.type) {
                DebtEventType.REPAYMENT -> "Repayment"
                DebtEventType.ADDITIONAL_ADVANCE -> "Additional Advance"
                DebtEventType.ADJUSTMENT -> "Adjustment"
                DebtEventType.ORIGINAL_ADVANCE -> "Opening Advance"
                DebtEventType.WRITE_OFF -> "Written Off"
            }
            canvas.drawText(typeName, 140f, curY, textPaint)
            val cleanNote = KarzCalculator.displayNote(event.note).ifBlank { "—" }.take(38)
            canvas.drawText(cleanNote, 260f, curY, textPaint)
            val isMinus = event.type == DebtEventType.REPAYMENT || event.type == DebtEventType.ADJUSTMENT || event.type == DebtEventType.WRITE_OFF
            val amtStr = (if (isMinus) "- " else "+ ") + PkrFormatter.formatPaisa(event.amountPaisa)
            canvas.drawText(amtStr, 480f, curY, textPaint)
            curY += 22f
        }

        drawPageFooter(canvas, pageNum)
        document.finishPage(page)

        val pdfFile = File(context.cacheDir, "hisaab_statement_${debt.id}_${mode.name.lowercase()}.pdf")
        FileOutputStream(pdfFile).use { out ->
            document.writeTo(out)
        }
        document.close()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
    }

    fun generateCsvStatement(
        context: Context,
        debtDetails: DebtWithDetails
    ): Uri {
        val csvText = KarzCalculator.buildDebtCsvStatement(debtDetails)
        val csvFile = File(context.cacheDir, "hisaab_karz_statement_${debtDetails.debt.id}.csv")
        csvFile.writeText(csvText)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )
    }

    fun generatePersonCsvStatement(
        context: Context,
        person: KarzPersonSummary
    ): Uri {
        val csvText = KarzCalculator.buildPersonCsvStatement(person)
        val safeName = person.displayName.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "person" }
        val csvFile = File(context.cacheDir, "hisaab_person_${safeName}.csv")
        csvFile.writeText(csvText)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )
    }

    fun shareViaWhatsApp(context: Context, text: String, imageUri: Uri? = null): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (imageUri != null) "image/png" else "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (imageUri != null) {
                putExtra(Intent.EXTRA_STREAM, imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            setPackage("com.whatsapp")
        }

        if (com.example.ui.util.startActivitySafelyCompat(context, intent)) {
            return true
        }
        val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
            type = if (imageUri != null) "image/png" else "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (imageUri != null) {
                putExtra(Intent.EXTRA_STREAM, imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        return com.example.ui.util.startActivitySafelyCompat(context, fallbackIntent, "Share Karz Slip via")
    }

    fun sharePdf(context: Context, pdfUri: Uri, personName: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdfUri)
            putExtra(Intent.EXTRA_SUBJECT, "Hisaab Statement - $personName")
            putExtra(Intent.EXTRA_TEXT, "Detailed financial statement for $personName generated by Hisaab Do Bhai.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return com.example.ui.util.startActivitySafelyCompat(context, intent, "Share PDF Statement via")
    }

    fun shareCsv(context: Context, csvUri: Uri, subjectName: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, csvUri)
            putExtra(Intent.EXTRA_SUBJECT, "Hisaab CSV Statement - $subjectName")
            putExtra(Intent.EXTRA_TEXT, "Karz CSV statement for $subjectName generated offline by Hisaab Do Bhai.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return com.example.ui.util.startActivitySafelyCompat(context, intent, "Export CSV Statement via")
    }
}
