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
import com.example.core.zakat.ZakatYearComparisonPoint
import java.io.File
import java.io.FileOutputStream

data class ZakatAnnualCardSummary(
    val latestYear: Int,
    val totalPayablePaisa: Long,
    val totalPaidPaisa: Long,
    val remainingPaisa: Long,
    val progressPercent: Int,
    val yearsAboveNisab: Int
)

/**
 * Renders a shareable 1080x1350 Solar Gold Liquid Glass annual Zakat & Nisab summary PNG
 * into cacheDir/statements/ and opens the system share sheet via FileProvider.
 */
object ZakatSummaryPngRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350
    private const val MAX_YEARS = 5

    fun computeSummary(points: List<ZakatYearComparisonPoint>): ZakatAnnualCardSummary? {
        if (points.isEmpty()) return null
        val sorted = points.sortedByDescending { it.year }
        val latest = sorted.first()
        val payable = latest.zakatPayablePaisa.coerceAtLeast(0L)
        val paid = latest.zakatPaidPaisa.coerceAtLeast(0L)
        val remaining = (payable - paid).coerceAtLeast(0L)
        val pct = if (payable > 0L) {
            ((paid.toDouble() / payable.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else if (paid > 0L) {
            100
        } else {
            0
        }
        return ZakatAnnualCardSummary(
            latestYear = latest.year,
            totalPayablePaisa = payable,
            totalPaidPaisa = paid,
            remainingPaisa = remaining,
            progressPercent = pct,
            yearsAboveNisab = points.count { it.nisabReached }
        )
    }

    fun render(
        context: Context,
        points: List<ZakatYearComparisonPoint>,
        includeAmounts: Boolean = true
    ): Bitmap {
        val bitmap = createBitmap(WIDTH, HEIGHT)
        val canvas = Canvas(bitmap)

        val headingTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val bodyTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.inter)
        }.getOrNull() ?: Typeface.DEFAULT

        // Warm obsidian-bronze to sunlit honey backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(0xFF1A1405.toInt(), 0xFF4A3608.toInt(), 0xFF211805.toInt()),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Subtle luminous Liquid Glass orbs
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x1AF6CA44.toInt()
        }
        canvas.drawCircle(WIDTH - 140f, 170f, 250f, orbPaint)
        canvas.drawCircle(120f, HEIGHT - 150f, 210f, orbPaint)

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = 0x99F6CA44.toInt()
        }
        canvas.drawRoundRect(RectF(42f, 42f, WIDTH - 42f, HEIGHT - 42f), 38f, 38f, framePaint)

        val geoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0x2AFAD868.toInt()
        }
        canvas.drawCircle(WIDTH - 130f, 150f, 160f, geoPaint)
        canvas.drawCircle(130f, HEIGHT - 130f, 150f, geoPaint)

        val goldLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFAD868.toInt()
            textSize = 25f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("ZAKAT & NISAB REPORT", 88f, 122f, goldLabelPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 58f
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
        }
        canvas.drawText("Annual Zakat Summary", 88f, 196f, titlePaint)

        val displayPoints = points.sortedByDescending { it.year }.take(MAX_YEARS)
        val summary = computeSummary(points)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCFFECAB.toInt()
            textSize = 26f
            typeface = bodyTypeface
        }
        val subtitle = when {
            displayPoints.isEmpty() -> "No saved calculations yet"
            displayPoints.size == 1 -> "Snapshot for ${displayPoints.first().year} (${displayPoints.first().standard.uppercase()})"
            else -> "${displayPoints.minOf { it.year }}–${displayPoints.maxOf { it.year }} · ${displayPoints.size} annual snapshots"
        }
        canvas.drawText(subtitle, 88f, 242f, subtitlePaint)

        val glassCard = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x24FFFFFF.toInt() }
        val glassStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0x55FAD868.toInt()
        }

        var cursorY = 286f
        if (summary != null) {
            val heroRect = RectF(88f, cursorY, WIDTH - 88f, cursorY + 210f)
            canvas.drawRoundRect(heroRect, 30f, 30f, glassCard)
            canvas.drawRoundRect(heroRect, 30f, 30f, glassStroke)

            // Progress Ring on right side
            val ringCx = WIDTH - 204f
            val ringCy = cursorY + 105f
            val ringR = 66f
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 14f
                color = 0x33FFFFFF.toInt()
            }
            val progPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 14f
                strokeCap = Paint.Cap.ROUND
                color = if (summary.progressPercent >= 100) 0xFF5FE0A8.toInt() else 0xFFF6CA44.toInt()
            }
            canvas.drawCircle(ringCx, ringCy, ringR, trackPaint)
            val sweep = 360f * (summary.progressPercent / 100f)
            if (sweep > 0f) {
                canvas.drawArc(
                    RectF(ringCx - ringR, ringCy - ringR, ringCx + ringR, ringCy + ringR),
                    -90f, sweep, false, progPaint
                )
            }
            val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                textSize = 30f
                typeface = Typeface.create(headingTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("${summary.progressPercent}%", ringCx, ringCy + 10f, pctPaint)

            val metaLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCCFFECAB.toInt()
                textSize = 22f
                typeface = bodyTypeface
            }
            val bigVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                textSize = 42f
                typeface = Typeface.create(headingTypeface, Typeface.BOLD)
            }
            val subVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFF6CA44.toInt()
                textSize = 24f
                typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            }

            canvas.drawText("${summary.latestYear} ZAKAT PAYABLE", 126f, cursorY + 56f, metaLabel)
            canvas.drawText(
                if (includeAmounts) PkrFormatter.format(summary.totalPayablePaisa) else "Rs •••••",
                126f, cursorY + 112f, bigVal
            )
            val paidLine = if (includeAmounts) {
                "Paid ${PkrFormatter.format(summary.totalPaidPaisa)}  ·  Due ${PkrFormatter.format(summary.remainingPaisa)}"
            } else {
                "Amounts hidden for privacy"
            }
            canvas.drawText(paidLine, 126f, cursorY + 162f, subVal)

            cursorY += 242f
        }

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFAD868.toInt()
            textSize = 22f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        canvas.drawText("YEAR-OVER-YEAR NISAB VS ELIGIBLE WEALTH", 88f, cursorY + 26f, sectionPaint)
        cursorY += 46f

        val maxWealth = displayPoints.maxOfOrNull { maxOf(it.eligibleWealthPaisa, it.nisabThresholdPaisa) }
            ?.coerceAtLeast(1L) ?: 1L
        val rowGap = 18f
        val availableH = 1190f - cursorY
        val cardH = if (displayPoints.isEmpty()) 140f else {
            ((availableH - rowGap * (displayPoints.size - 1)) / displayPoints.size).coerceIn(106f, 152f)
        }

        val yrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 30f
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
        }
        val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 20f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val rowLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCFFECAB.toInt()
            textSize = 20f
            typeface = bodyTypeface
        }
        val trackBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x2BFFFFFF.toInt() }
        val wealthBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF6CA44.toInt() }
        val nisabMarkerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            strokeWidth = 4f
        }

        displayPoints.forEach { pt ->
            val rect = RectF(88f, cursorY, WIDTH - 88f, cursorY + cardH)
            canvas.drawRoundRect(rect, 24f, 24f, glassCard)
            canvas.drawRoundRect(rect, 24f, 24f, glassStroke)

            canvas.drawText("${pt.year}  ·  ${pt.standard.uppercase()}", 124f, cursorY + 42f, yrPaint)
            statusPaint.color = if (pt.nisabReached) 0xFF7CE6B0.toInt() else 0xCCFFECAB.toInt()
            canvas.drawText(
                if (pt.nisabReached) "ABOVE NISAB" else "BELOW NISAB",
                WIDTH - 124f, cursorY + 40f, statusPaint
            )

            val barLeft = 124f
            val barRight = WIDTH - 124f
            val barW = barRight - barLeft
            val barTop = cursorY + 58f
            canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barTop + 16f), 8f, 8f, trackBarPaint)
            val wealthRatio = (pt.eligibleWealthPaisa.toFloat() / maxWealth.toFloat()).coerceIn(0f, 1f)
            if (wealthRatio > 0f) {
                canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barW * wealthRatio, barTop + 16f), 8f, 8f, wealthBarPaint)
            }
            val nisabRatio = (pt.nisabThresholdPaisa.toFloat() / maxWealth.toFloat()).coerceIn(0f, 1f)
            val markerX = barLeft + barW * nisabRatio
            canvas.drawLine(markerX, barTop - 5f, markerX, barTop + 21f, nisabMarkerPaint)

            val bottomText = if (includeAmounts) {
                "Wealth ${PkrFormatter.format(pt.eligibleWealthPaisa)}  ·  Nisab ${PkrFormatter.format(pt.nisabThresholdPaisa)}  ·  Zakat ${PkrFormatter.format(pt.zakatPayablePaisa)}"
            } else {
                "Amounts hidden  ·  Paid ratio reflected"
            }
            canvas.drawText(bottomText, barLeft, cursorY + cardH - 18f, rowLabelPaint)

            cursorY += cardH + rowGap
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xAAFFECAB.toInt()
            textSize = 24f
            typeface = bodyTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Generated offline by Hisaab Do Bhai", WIDTH / 2f, 1262f, footerPaint)

        return bitmap
    }

    fun writeAndShare(
        context: Context,
        points: List<ZakatYearComparisonPoint>,
        includeAmounts: Boolean
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val file = File(dir, "zakat_summary_${System.currentTimeMillis()}.png")
        val bitmap = render(context, points, includeAmounts)
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        } finally {
            bitmap.recycle()
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Annual Zakat Summary — Hisaab Do Bhai")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Zakat Summary").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        file
    }
}
