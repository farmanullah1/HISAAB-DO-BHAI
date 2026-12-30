package com.example.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import com.example.R
import com.example.core.finance.KarzAgingCalculator
import com.example.core.money.PkrFormatter
import com.example.data.model.DebtDirection
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.DebtWithDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class PartyStatementLine(
    val dateLabel: String,
    val title: String,
    val directionLabel: String,
    val outstandingPaisa: Long,
    val overdueDays: Int,
    val isReceivable: Boolean,
    val statusLabel: String
)

data class PartyStatementData(
    val personName: String,
    val phoneNumber: String,
    val generatedDateLabel: String,
    val totalReceivablePaisa: Long,
    val totalPayablePaisa: Long,
    val netBalancePaisa: Long,
    val activeCount: Int,
    val settledCount: Int,
    val lines: List<PartyStatementLine>
) {
    companion object {
        private val DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

        fun build(
            personName: String,
            debts: List<DebtWithDetails>,
            hidePrivateDetails: Boolean = false,
            today: LocalDate = LocalDate.now(),
            zoneId: ZoneId = ZoneId.systemDefault()
        ): PartyStatementData {
            var receivable = 0L
            var payable = 0L
            var active = 0
            var settled = 0
            val phone = if (hidePrivateDetails) {
                ""
            } else {
                debts.firstNotNullOfOrNull { it.debt.phoneNumber.trim().takeIf(String::isNotEmpty) }.orEmpty()
            }
            val lines = debts.sortedByDescending { it.debt.dateEpochMs }.map { item ->
                val isRec = item.debt.direction == DebtDirection.I_GAVE
                val isOpen = item.debt.status == DebtStatus.ACTIVE || item.debt.status == DebtStatus.PARTIALLY_PAID
                if (isOpen) {
                    active++
                    if (isRec) receivable += item.outstandingPaisa else payable += item.outstandingPaisa
                } else {
                    settled++
                }
                val dateLabel = Instant.ofEpochMilli(item.debt.dateEpochMs)
                    .atZone(zoneId)
                    .toLocalDate()
                    .format(DATE_FMT)
                val title = when {
                    hidePrivateDetails -> if (item.debt.kind == DebtKind.ITEM_SERVICE) "Item/Service Entry" else "Cash Entry"
                    item.debt.kind == DebtKind.ITEM_SERVICE && item.debt.itemDescription.isNotBlank() ->
                        item.debt.itemDescription.take(40)
                    item.debt.description.isNotBlank() -> item.debt.description.take(40)
                    else -> if (isRec) "Amount Lent" else "Amount Borrowed"
                }
                PartyStatementLine(
                    dateLabel = dateLabel,
                    title = title,
                    directionLabel = if (isRec) "Owes you" else "You owe",
                    outstandingPaisa = item.outstandingPaisa.coerceAtLeast(0L),
                    overdueDays = if (isOpen) KarzAgingCalculator.daysOverdue(item, today, zoneId) else 0,
                    isReceivable = isRec,
                    statusLabel = when (item.debt.status) {
                        DebtStatus.SETTLED -> "Settled"
                        DebtStatus.WRITTEN_OFF -> "Written off"
                        DebtStatus.PARTIALLY_PAID -> "Partial"
                        DebtStatus.ACTIVE -> "Open"
                    }
                )
            }
            return PartyStatementData(
                personName = personName.trim().ifBlank { "Contact" },
                phoneNumber = phone,
                generatedDateLabel = today.format(DATE_FMT),
                totalReceivablePaisa = receivable,
                totalPayablePaisa = payable,
                netBalancePaisa = receivable - payable,
                activeCount = active,
                settledCount = settled,
                lines = lines
            )
        }
    }
}

/**
 * Renders shareable Solar Gold Liquid Glass Karz Party Statements (PNG card + multi-page PDF)
 * into `cacheDir/statements/` and shares via FileProvider with zero storage permissions.
 */
object PartyStatementRenderer {

    private const val PNG_WIDTH = 1080
    private const val PNG_HEIGHT = 1520
    private const val PDF_WIDTH = 595
    private const val PDF_HEIGHT = 842

    fun renderPng(context: Context, data: PartyStatementData): Bitmap {
        val bitmap = createBitmap(PNG_WIDTH, PNG_HEIGHT)
        val canvas = Canvas(bitmap)

        val heading = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }
            .getOrNull() ?: Typeface.DEFAULT_BOLD
        val body = runCatching { ResourcesCompat.getFont(context, R.font.inter) }
            .getOrNull() ?: Typeface.DEFAULT

        canvas.drawColor(0xFFFAF9F6.toInt())

        // Solar Gold header band
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, PNG_WIDTH.toFloat(), 360f,
                intArrayOf(0xFF855E00.toInt(), 0xFF4D3600.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, PNG_WIDTH.toFloat(), 360f, headerPaint)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = 0xFFFFEDA8.toInt()
        paint.typeface = body
        paint.textSize = 28f
        canvas.drawText("HISAAB DO BHAI  ·  KARZ PARTY STATEMENT", 72f, 92f, paint)

        paint.color = 0xFFFFFFFF.toInt()
        paint.typeface = heading
        paint.textSize = 58f
        canvas.drawText(data.personName.take(26), 72f, 178f, paint)

        paint.color = 0xFFF7E7B8.toInt()
        paint.typeface = body
        paint.textSize = 28f
        val sub = buildString {
            append("Generated ${data.generatedDateLabel}")
            if (data.phoneNumber.isNotBlank()) append("  ·  ${data.phoneNumber}")
        }
        canvas.drawText(sub, 72f, 232f, paint)

        val netLabel = when {
            data.netBalancePaisa > 0L -> "Net owes you: ${PkrFormatter.format(data.netBalancePaisa)}"
            data.netBalancePaisa < 0L -> "Net you owe: ${PkrFormatter.format(abs(data.netBalancePaisa))}"
            else -> "Net balance settled"
        }
        paint.color = 0xFFF6CA44.toInt()
        paint.typeface = heading
        paint.textSize = 40f
        canvas.drawText(netLabel, 72f, 308f, paint)

        // Summary KPI boxes
        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFEAE4D5.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val boxTop = 400f
        val leftRect = RectF(72f, boxTop, 520f, boxTop + 152f)
        val rightRect = RectF(560f, boxTop, 1008f, boxTop + 152f)
        canvas.drawRoundRect(leftRect, 28f, 28f, cardBg)
        canvas.drawRoundRect(leftRect, 28f, 28f, cardStroke)
        canvas.drawRoundRect(rightRect, 28f, 28f, cardBg)
        canvas.drawRoundRect(rightRect, 28f, 28f, cardStroke)

        paint.typeface = body
        paint.textSize = 25f
        paint.color = 0xFF575246.toInt()
        canvas.drawText("TOTAL OWES YOU", 104f, boxTop + 52f, paint)
        canvas.drawText("TOTAL YOU OWE", 592f, boxTop + 52f, paint)

        paint.typeface = heading
        paint.textSize = 40f
        paint.color = 0xFF1A875F.toInt()
        canvas.drawText(PkrFormatter.format(data.totalReceivablePaisa), 104f, boxTop + 114f, paint)
        paint.color = 0xFFC9403C.toInt()
        canvas.drawText(PkrFormatter.format(data.totalPayablePaisa), 592f, boxTop + 114f, paint)

        // Ledger entries card
        val listTop = 594f
        val listRect = RectF(72f, listTop, 1008f, 1380f)
        canvas.drawRoundRect(listRect, 28f, 28f, cardBg)
        canvas.drawRoundRect(listRect, 28f, 28f, cardStroke)

        paint.typeface = heading
        paint.textSize = 30f
        paint.color = 0xFF151411.toInt()
        canvas.drawText("Statement Entries (${data.activeCount} open · ${data.settledCount} closed)", 104f, listTop + 60f, paint)

        val dividerPaint = Paint().apply {
            color = 0xFFEAE4D5.toInt()
            strokeWidth = 2f
        }
        var y = listTop + 106f
        val maxRows = 8
        data.lines.take(maxRows).forEach { line ->
            canvas.drawLine(104f, y - 24f, 976f, y - 24f, dividerPaint)
            paint.typeface = heading
            paint.textSize = 27f
            paint.color = 0xFF151411.toInt()
            canvas.drawText(line.title.take(30), 104f, y + 12f, paint)

            val meta = buildString {
                append("${line.dateLabel} · ${line.directionLabel} · ${line.statusLabel}")
                if (line.overdueDays > 0) append(" · ${line.overdueDays}d overdue")
            }
            paint.typeface = body
            paint.textSize = 22f
            paint.color = if (line.overdueDays > 0) 0xFFC62828.toInt() else 0xFF575246.toInt()
            canvas.drawText(meta, 104f, y + 46f, paint)

            paint.typeface = heading
            paint.textSize = 28f
            paint.color = if (line.outstandingPaisa == 0L) 0xFF575246.toInt()
            else if (line.isReceivable) 0xFF1A875F.toInt() else 0xFFC9403C.toInt()
            val amtText = PkrFormatter.format(line.outstandingPaisa)
            val amtWidth = paint.measureText(amtText)
            canvas.drawText(amtText, 976f - amtWidth, y + 24f, paint)
            y += 82f
        }

        if (data.lines.size > maxRows) {
            paint.typeface = body
            paint.textSize = 24f
            paint.color = 0xFF8A6100.toInt()
            canvas.drawText("+ ${data.lines.size - maxRows} more entries in PDF export", 104f, y + 16f, paint)
        }

        // Offline footer seal
        paint.typeface = body
        paint.textSize = 23f
        paint.color = 0xFF575246.toInt()
        canvas.drawText("100% Offline Statement · Generated locally in Hisaab Do Bhai", 72f, 1456f, paint)

        return bitmap
    }

    suspend fun exportAndSharePng(context: Context, data: PartyStatementData): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = renderPng(context, data)
                val outFile = try {
                    val outDir = File(context.cacheDir, "statements").apply { mkdirs() }
                    val safeName = data.personName.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "party" }
                    File(outDir, "karz_statement_${safeName}_${System.currentTimeMillis()}.png").also { file ->
                        FileOutputStream(file).use { stream ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
                        }
                    }
                } finally {
                    bitmap.recycle()
                }
                withContext(Dispatchers.Main) {
                    shareFile(context, outFile, "image/png", "Karz statement for ${data.personName}")
                }
            }
        }

    suspend fun exportAndSharePdf(context: Context, data: PartyStatementData): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val pdf = PdfDocument()
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.DEFAULT_BOLD
                    textSize = 18f
                    color = 0xFF4D3600.toInt()
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.DEFAULT
                    textSize = 10f
                    color = 0xFF151411.toInt()
                }
                val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.DEFAULT
                    textSize = 8.5f
                    color = 0xFF575246.toInt()
                }
                val linePaint = Paint().apply {
                    color = 0xFFEAE4D5.toInt()
                    strokeWidth = 1f
                }

                val outFile = try {
                    val rowsPerPage = 16
                    val chunks = data.lines.ifEmpty { emptyList() }.chunked(rowsPerPage).ifEmpty { listOf(emptyList()) }
                    chunks.forEachIndexed { pageIdx, rows ->
                        val pageInfo = PdfDocument.PageInfo.Builder(PDF_WIDTH, PDF_HEIGHT, pageIdx + 1).create()
                        val page = pdf.startPage(pageInfo)
                        val c = page.canvas

                        // Header bar
                        val barPaint = Paint().apply { color = 0xFF855E00.toInt() }
                        c.drawRect(0f, 0f, PDF_WIDTH.toFloat(), 72f, barPaint)
                        val headerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = 0xFFFFFFFF.toInt()
                            typeface = Typeface.DEFAULT_BOLD
                            textSize = 16f
                        }
                        c.drawText("Hisaab Do Bhai — Party Statement", 36f, 34f, headerText)
                        headerText.textSize = 11f
                        headerText.typeface = Typeface.DEFAULT
                        headerText.color = 0xFFFFEDA8.toInt()
                        c.drawText("${data.personName} · Page ${pageIdx + 1} of ${chunks.size} · ${data.generatedDateLabel}", 36f, 54f, headerText)

                        var y = 104f
                        if (pageIdx == 0) {
                            c.drawText(data.personName, 36f, y, titlePaint)
                            y += 18f
                            if (data.phoneNumber.isNotBlank()) {
                                c.drawText("Phone: ${data.phoneNumber}", 36f, y, mutedPaint)
                                y += 14f
                            }
                            val netSummary = when {
                                data.netBalancePaisa > 0L -> "Net owes you: ${PkrFormatter.format(data.netBalancePaisa)}"
                                data.netBalancePaisa < 0L -> "Net you owe: ${PkrFormatter.format(abs(data.netBalancePaisa))}"
                                else -> "Net balance settled"
                            }
                            c.drawText(
                                "Owes you: ${PkrFormatter.format(data.totalReceivablePaisa)}    |    You owe: ${PkrFormatter.format(data.totalPayablePaisa)}    |    $netSummary",
                                36f,
                                y,
                                bodyPaint
                            )
                            y += 22f
                        }

                        c.drawLine(36f, y, PDF_WIDTH - 36f, y, linePaint)
                        y += 16f
                        rows.forEach { row ->
                            bodyPaint.color = 0xFF151411.toInt()
                            bodyPaint.typeface = Typeface.DEFAULT_BOLD
                            c.drawText(row.title.take(42), 36f, y, bodyPaint)

                            val amt = PkrFormatter.format(row.outstandingPaisa)
                            bodyPaint.color = if (row.outstandingPaisa == 0L) 0xFF575246.toInt()
                            else if (row.isReceivable) 0xFF1A875F.toInt() else 0xFFC9403C.toInt()
                            c.drawText(amt, PDF_WIDTH - 36f - bodyPaint.measureText(amt), y, bodyPaint)
                            y += 13f

                            bodyPaint.typeface = Typeface.DEFAULT
                            val sub = buildString {
                                append("${row.dateLabel} · ${row.directionLabel} · ${row.statusLabel}")
                                if (row.overdueDays > 0) append(" · ${row.overdueDays}d overdue")
                            }
                            mutedPaint.color = if (row.overdueDays > 0) 0xFFC62828.toInt() else 0xFF575246.toInt()
                            c.drawText(sub, 36f, y, mutedPaint)
                            mutedPaint.color = 0xFF575246.toInt()
                            y += 12f
                            c.drawLine(36f, y, PDF_WIDTH - 36f, y, linePaint)
                            y += 14f
                        }

                        c.drawText("100% Offline Statement · Generated locally by Hisaab Do Bhai", 36f, PDF_HEIGHT - 28f, mutedPaint)
                        pdf.finishPage(page)
                    }

                    val outDir = File(context.cacheDir, "statements").apply { mkdirs() }
                    val safeName = data.personName.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "party" }
                    File(outDir, "karz_statement_${safeName}_${System.currentTimeMillis()}.pdf").also { file ->
                        FileOutputStream(file).use { stream -> pdf.writeTo(stream) }
                    }
                } finally {
                    pdf.close()
                }
                withContext(Dispatchers.Main) {
                    shareFile(context, outFile, "application/pdf", "Karz PDF statement for ${data.personName}")
                }
            }
        }

    private fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, subject).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
