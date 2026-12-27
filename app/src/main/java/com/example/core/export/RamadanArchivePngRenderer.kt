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
import com.example.core.prayer.RamadanYearComparisonRow
import java.io.File
import java.io.FileOutputStream

data class RamadanArchiveCardDelta(
    val fastedDelta: Int,
    val taraweehDelta: Int,
    val charityDelta: Int,
    val juzDelta: Int
)

/**
 * Renders a shareable 1080×1350 Emerald-and-Gold multi-year Ramadan comparison card PNG
 * into cacheDir/statements/ and launches the Android share sheet via FileProvider.
 */
object RamadanArchivePngRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350
    private const val MAX_YEARS = 4

    fun computeLatestDelta(rows: List<RamadanYearComparisonRow>): RamadanArchiveCardDelta? {
        if (rows.size < 2) return null
        val sorted = rows.sortedByDescending { it.hijriYear }
        val latest = sorted[0]
        val previous = sorted[1]
        return RamadanArchiveCardDelta(
            fastedDelta = latest.fastedDays - previous.fastedDays,
            taraweehDelta = latest.taraweehNights - previous.taraweehNights,
            charityDelta = latest.charityDays - previous.charityDays,
            juzDelta = latest.completedJuz - previous.completedJuz
        )
    }

    fun formatSignedDelta(value: Int): String = when {
        value > 0 -> "+$value"
        else -> value.toString()
    }

    fun render(
        context: Context,
        rows: List<RamadanYearComparisonRow>,
        currentHijriYear: Int,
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

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(0xFF06291F.toInt(), 0xFF0E4A36.toInt(), 0xFF072E23.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = 0x99D7AD55.toInt()
        }
        canvas.drawRoundRect(RectF(42f, 42f, WIDTH - 42f, HEIGHT - 42f), 36f, 36f, framePaint)

        val geoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0x22D7AD55.toInt()
        }
        canvas.drawCircle(WIDTH - 120f, 140f, 180f, geoPaint)
        canvas.drawCircle(110f, HEIGHT - 120f, 170f, geoPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD7AD55.toInt()
            textSize = 26f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("YEAR-OVER-YEAR COMPARISON", 88f, 122f, goldPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 58f
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
        }
        canvas.drawText("Ramadan Archive", 88f, 196f, titlePaint)

        val displayRows = rows.take(MAX_YEARS)
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCDCE9E2.toInt()
            textSize = 26f
            typeface = bodyTypeface
        }
        val subtitle = if (displayRows.size <= 1) {
            "Snapshot for ${displayRows.firstOrNull()?.hijriYear ?: currentHijriYear} AH"
        } else {
            val minYear = displayRows.minOf { it.hijriYear }
            val maxYear = displayRows.maxOf { it.hijriYear }
            "Comparing $minYear–$maxYear AH (${displayRows.size} years)"
        }
        canvas.drawText(subtitle, 88f, 242f, subtitlePaint)

        val glassCard = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF.toInt() }
        val glassStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0x45D7AD55.toInt()
        }
        val currentStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = 0xFFD7AD55.toInt()
        }

        // Year-over-year delta strip if 2+ years exist
        var cursorY = 290f
        val delta = computeLatestDelta(displayRows)
        if (delta != null) {
            val stripRect = RectF(88f, cursorY, WIDTH - 88f, cursorY + 116f)
            canvas.drawRoundRect(stripRect, 24f, 24f, glassCard)
            canvas.drawRoundRect(stripRect, 24f, 24f, glassStroke)

            val deltaItems = listOf(
                "ROZA" to delta.fastedDelta,
                "TARAWEEH" to delta.taraweehDelta,
                "SADAQAH" to delta.charityDelta,
                "JUZ" to delta.juzDelta
            )
            val colW = (WIDTH - 176f) / 4f
            deltaItems.forEachIndexed { idx, (label, d) ->
                val cx = 88f + colW * idx + colW / 2f
                val lPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFE5D4AE.toInt()
                    textSize = 20f
                    typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = when {
                        d > 0 -> 0xFF7CE6B0.toInt()
                        d < 0 -> 0xFFFFB4A2.toInt()
                        else -> 0xFFFFFFFF.toInt()
                    }
                    textSize = 36f
                    typeface = Typeface.create(headingTypeface, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("$label Δ", cx, cursorY + 42f, lPaint)
                canvas.drawText(formatSignedDelta(d), cx, cursorY + 90f, vPaint)
            }
            cursorY += 144f
        }

        // Year cards
        val rowGap = 22f
        val availableHeight = 1190f - cursorY
        val cardHeight = if (displayRows.isEmpty()) 180f else {
            ((availableHeight - rowGap * (displayRows.size - 1)) / displayRows.size).coerceIn(160f, 240f)
        }

        val yearTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 34f
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE5D4AE.toInt()
            textSize = 22f
            typeface = bodyTypeface
            textAlign = Paint.Align.RIGHT
        }
        val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x30FFFFFF.toInt() }
        val barLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFDCE9E2.toInt()
            textSize = 20f
            typeface = bodyTypeface
        }
        val barValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 20f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val barColors = intArrayOf(
            0xFFD7AD55.toInt(),
            0xFF5FE0A8.toInt(),
            0xFF7EC8E3.toInt(),
            0xFFE9C46A.toInt()
        )

        displayRows.forEach { row ->
            val isCurrent = row.hijriYear == currentHijriYear
            val rect = RectF(88f, cursorY, WIDTH - 88f, cursorY + cardHeight)
            canvas.drawRoundRect(rect, 28f, 28f, glassCard)
            canvas.drawRoundRect(rect, 28f, 28f, if (isCurrent) currentStroke else glassStroke)

            val heading = "Ramadan ${row.hijriYear} AH${if (isCurrent) " · Current" else ""}"
            canvas.drawText(heading, 124f, cursorY + 48f, yearTitlePaint)

            val goalText = when {
                !includeAmounts -> "Amounts hidden"
                row.charityGoalPaisa > 0L -> "Goal ${PkrFormatter.format(row.charityGoalPaisa)}"
                else -> "Goal not set"
            }
            canvas.drawText(goalText, WIDTH - 124f, cursorY + 48f, metaPaint)

            val metrics = listOf(
                "Roza" to row.fastedDays,
                "Taraweeh" to row.taraweehNights,
                "Sadaqah" to row.charityDays,
                "Juz" to row.completedJuz
            )
            val cols = 2
            val innerLeft = 124f
            val innerRight = WIDTH - 124f
            val colGap = 44f
            val itemWidth = (innerRight - innerLeft - colGap) / cols
            val barsTop = cursorY + 78f
            val barRowSpacing = ((cardHeight - 96f) / 2f).coerceIn(42f, 64f)

            metrics.forEachIndexed { mIdx, (label, count) ->
                val c = mIdx % cols
                val r = mIdx / cols
                val left = innerLeft + c * (itemWidth + colGap)
                val top = barsTop + r * barRowSpacing
                val clamped = count.coerceIn(0, 30)
                val ratio = clamped / 30f

                canvas.drawText(label, left, top + 16f, barLabelPaint)
                canvas.drawText("$clamped/30", left + itemWidth, top + 16f, barValuePaint)

                val trackRect = RectF(left, top + 24f, left + itemWidth, top + 38f)
                canvas.drawRoundRect(trackRect, 7f, 7f, barTrackPaint)
                if (ratio > 0f) {
                    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barColors[mIdx] }
                    val fillRect = RectF(left, top + 24f, left + itemWidth * ratio, top + 38f)
                    canvas.drawRoundRect(fillRect, 7f, 7f, fillPaint)
                }
            }

            cursorY += cardHeight + rowGap
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xAADCE9E2.toInt()
            textSize = 24f
            typeface = bodyTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Generated offline by Hisaab Do Bhai", WIDTH / 2f, 1262f, footerPaint)

        return bitmap
    }

    fun writeAndShare(
        context: Context,
        rows: List<RamadanYearComparisonRow>,
        currentHijriYear: Int,
        includeAmounts: Boolean
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val file = File(dir, "ramadan_archive_compare_${System.currentTimeMillis()}.png")
        val bitmap = render(context, rows, currentHijriYear, includeAmounts)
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
            putExtra(Intent.EXTRA_TEXT, "Ramadan Year-over-Year Comparison — Hisaab Do Bhai")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Ramadan Comparison").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        file
    }
}
