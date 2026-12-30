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
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import com.example.R
import com.example.core.money.PkrFormatter
import com.example.data.model.DebtDirection
import com.example.data.model.DebtWithDetails
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class KarzReceiptCardData(
    val counterpartyName: String,
    val directionLabel: String,
    val isReceivable: Boolean,
    val principalPaisa: Long,
    val repaidPaisa: Long,
    val remainingPaisa: Long,
    val isSettled: Boolean,
    val lastPaymentDateLabel: String,
    val eventCount: Int,
    val note: String
) {
    companion object {
        private val DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

        fun fromDebt(details: DebtWithDetails): KarzReceiptCardData {
            val isReceivable = details.debt.direction == DebtDirection.I_GAVE
            val lastEpochMs = details.events.maxOfOrNull { it.dateEpochMs } ?: details.debt.dateEpochMs
            val dateLabel = Instant.ofEpochMilli(lastEpochMs)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(DATE_FMT)
            val repaid = details.totalRepaidPaisa.coerceAtLeast(0L)
            return KarzReceiptCardData(
                counterpartyName = details.debt.personName.trim().ifBlank { "Contact" },
                directionLabel = if (isReceivable) "Receivable (Lent)" else "Payable (Borrowed)",
                isReceivable = isReceivable,
                principalPaisa = details.totalPrincipalPaisa,
                repaidPaisa = repaid,
                remainingPaisa = details.outstandingPaisa,
                isSettled = details.outstandingPaisa <= 0L,
                lastPaymentDateLabel = dateLabel,
                eventCount = details.events.size,
                note = details.debt.notes.trim().ifBlank { details.debt.description.trim() }.take(120)
            )
        }
    }
}

/**
 * Renders a high-contrast Solar Gold Liquid Glass Karz Settlement / Repayment Receipt PNG card
 * into `cacheDir/statements/` and shares via FileProvider (zero storage permissions).
 */
object KarzReceiptPngRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1420

    fun render(context: Context, data: KarzReceiptCardData): Bitmap {
        val bitmap = createBitmap(WIDTH, HEIGHT)
        val canvas = Canvas(bitmap)

        val headingTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val bodyTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.inter)
        }.getOrNull() ?: Typeface.DEFAULT

        // Warm cream canvas
        canvas.drawColor(0xFFFAF9F6.toInt())

        // Solar Gold hero header
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), 320f,
                0xFF6B4A00.toInt(), 0xFFD4A017.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), 300f, headerPaint)

        // Subtle gold rim accent line
        val accentLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF5C83B.toInt()
            strokeWidth = 8f
        }
        canvas.drawLine(0f, 300f, WIDTH.toFloat(), 300f, accentLine)

        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFF0AE.toInt()
            textSize = 28f
            typeface = bodyTypeface
            letterSpacing = 0.14f
        }
        canvas.drawText("HISAAB DO BHAI • KARZ RECEIPT", 72f, 112f, eyebrowPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 58f
            typeface = headingTypeface
        }
        canvas.drawText(
            if (data.isSettled) "Settlement Proof" else "Repayment Summary",
            72f,
            188f,
            titlePaint
        )

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFF8DC.toInt()
            textSize = 30f
            typeface = bodyTypeface
        }
        canvas.drawText("${data.counterpartyName} • ${data.directionLabel}", 72f, 244f, subPaint)

        // Main card surface
        val cardRect = RectF(56f, 356f, WIDTH - 56f, 1180f)
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE6DEC5.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, cardFill)
        canvas.drawRoundRect(cardRect, 40f, 40f, cardStroke)

        // Status seal pill
        val sealColor = if (data.isSettled) 0xFF157F56.toInt() else 0xFF8A6100.toInt()
        val sealBg = if (data.isSettled) 0xFFE3F5EC.toInt() else 0xFFFFF0AE.toInt()
        val sealRect = RectF(100f, 412f, if (data.isSettled) 440f else 420f, 478f)
        canvas.drawRoundRect(sealRect, 33f, 33f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sealBg })
        canvas.drawText(
            if (data.isSettled) "✓  SETTLED IN FULL" else "ACTIVE BALANCE",
            132f,
            456f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = sealColor
                textSize = 26f
                typeface = headingTypeface
            }
        )

        // Remaining balance hero readout
        canvas.drawText(
            if (data.isSettled) "BALANCE DUE" else "REMAINING BALANCE",
            100f,
            548f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF575246.toInt()
                textSize = 25f
                typeface = bodyTypeface
                letterSpacing = 0.08f
            }
        )
        canvas.drawText(
            PkrFormatter.format(data.remainingPaisa),
            100f,
            638f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (data.isSettled) 0xFF157F56.toInt() else 0xFF151411.toInt()
                textSize = 78f
                typeface = headingTypeface
            }
        )

        // Horizontal divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFEDE7D5.toInt()
            strokeWidth = 2f
        }
        canvas.drawLine(100f, 690f, WIDTH - 100f, 690f, divPaint)

        fun drawRow(label: String, value: String, y: Float, valueColor: Int = 0xFF151411.toInt()) {
            canvas.drawText(
                label,
                100f,
                y,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF575246.toInt()
                    textSize = 31f
                    typeface = bodyTypeface
                }
            )
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = valueColor
                textSize = 33f
                typeface = headingTypeface
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(value, WIDTH - 100f, y, valPaint)
        }

        drawRow("Counterparty", data.counterpartyName, 766f)
        drawRow("Original Principal", PkrFormatter.format(data.principalPaisa), 838f)
        drawRow("Total Repaid", PkrFormatter.format(data.repaidPaisa), 910f, 0xFF157F56.toInt())
        drawRow("Recorded Entries", "${data.eventCount} entries", 982f)
        drawRow("Last Activity Date", data.lastPaymentDateLabel, 1054f)

        if (data.note.isNotBlank()) {
            canvas.drawLine(100f, 1094f, WIDTH - 100f, 1094f, divPaint)
            canvas.drawText(
                "Note: ${data.note.take(54)}",
                100f,
                1140f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF575246.toInt()
                    textSize = 26f
                    typeface = bodyTypeface
                }
            )
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF7A7363.toInt()
            textSize = 24f
            typeface = bodyTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Generated offline with Hisaab Do Bhai • ${data.lastPaymentDateLabel}",
            WIDTH / 2f,
            1272f,
            footerPaint
        )
        canvas.drawText(
            "Please keep this summary for your mutual records.",
            WIDTH / 2f,
            1316f,
            footerPaint
        )

        return bitmap
    }

    fun exportAndSharePng(context: Context, details: DebtWithDetails): Result<File> = runCatching {
        val data = KarzReceiptCardData.fromDebt(details)
        val bitmap = render(context, data)
        val outDir = File(context.cacheDir, "statements").apply { mkdirs() }
        val safeName = data.counterpartyName
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "karz" }
        val outFile = File(outDir, "karz_receipt_${safeName}_${details.debt.id}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Karz Receipt — ${data.counterpartyName}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Karz Receipt Card").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        outFile
    }
}
