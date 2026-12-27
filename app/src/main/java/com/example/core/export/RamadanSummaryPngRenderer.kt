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
import com.example.data.model.RamadanDailyLogEntity
import com.example.data.model.RamadanPlanEntity
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class RamadanSummaryCardData(
    val hijriYear: Int,
    val fastedDays: Int,
    val taraweehNights: Int,
    val charityDays: Int,
    val completedJuz: Int,
    val totalFitranaPaisa: Long,
    val charityGoalPaisa: Long,
    val headcount: Int,
    val includeAmounts: Boolean = true
) {
    val khatamProgress: Float get() = (completedJuz.coerceIn(0, 30)) / 30f

    companion object {
        fun fromEntities(
            hijriYear: Int,
            plan: RamadanPlanEntity?,
            dailyLogs: List<RamadanDailyLogEntity>,
            totalFitranaPaisa: Long,
            headcount: Int,
            includeAmounts: Boolean
        ): RamadanSummaryCardData {
            val yearLogs = dailyLogs.filter { it.hijriYear == hijriYear }
            val mask = plan?.khatamJuzMask ?: 0
            return RamadanSummaryCardData(
                hijriYear = hijriYear,
                fastedDays = yearLogs.count { it.fasted }.coerceIn(0, 30),
                taraweehNights = yearLogs.count { it.taraweeh }.coerceIn(0, 30),
                charityDays = yearLogs.count { it.charityDone }.coerceIn(0, 30),
                completedJuz = Integer.bitCount(mask and 0x3FFFFFFF).coerceIn(0, 30),
                totalFitranaPaisa = totalFitranaPaisa.coerceAtLeast(0L),
                charityGoalPaisa = (plan?.charityGoalPaisa ?: 0L).coerceAtLeast(0L),
                headcount = headcount.coerceAtLeast(1),
                includeAmounts = includeAmounts
            )
        }
    }
}

/**
 * Renders a shareable 1080×1350 Emerald-and-Gold Ramadan progress summary card PNG
 * into cacheDir/statements/ using FileProvider.
 */
object RamadanSummaryPngRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350

    fun render(context: Context, data: RamadanSummaryCardData): Bitmap {
        val bitmap = createBitmap(WIDTH, HEIGHT)
        val canvas = Canvas(bitmap)

        val headingTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val bodyTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.inter)
        }.getOrNull() ?: Typeface.DEFAULT

        // Deep emerald gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(0xFF06291F.toInt(), 0xFF0E4A36.toInt(), 0xFF072E23.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Subtle gold ornamental frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = 0x99D7AD55.toInt()
        }
        canvas.drawRoundRect(RectF(42f, 42f, WIDTH - 42f, HEIGHT - 42f), 36f, 36f, framePaint)

        // Subtle geometric corner rings
        val geoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0x22D7AD55.toInt()
        }
        canvas.drawCircle(WIDTH - 120f, 140f, 180f, geoPaint)
        canvas.drawCircle(WIDTH - 120f, 140f, 130f, geoPaint)
        canvas.drawCircle(110f, HEIGHT - 120f, 170f, geoPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD7AD55.toInt()
            textSize = 26f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("RAMADAN ${data.hijriYear} AH", 92f, 128f, goldPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 64f
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
        }
        canvas.drawText("Progress Summary", 92f, 206f, titlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCDCE9E2.toInt()
            textSize = 28f
            typeface = bodyTypeface
        }
        canvas.drawText("Hisaab Do Bhai  ·  Offline Spiritual & Charity Tracker", 92f, 254f, subtitlePaint)

        // Khatam Progress Ring Card
        val glassCard = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x24FFFFFF.toInt() }
        val glassStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0x45D7AD55.toInt()
        }
        val ringCard = RectF(88f, 308f, WIDTH - 88f, 648f)
        canvas.drawRoundRect(ringCard, 32f, 32f, glassCard)
        canvas.drawRoundRect(ringCard, 32f, 32f, glassStroke)

        val ringCenterX = 278f
        val ringCenterY = 478f
        val ringRadius = 112f
        val ringBounds = RectF(
            ringCenterX - ringRadius,
            ringCenterY - ringRadius,
            ringCenterX + ringRadius,
            ringCenterY + ringRadius
        )
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 24f
            color = 0x33FFFFFF.toInt()
            strokeCap = Paint.Cap.ROUND
        }
        val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 24f
            color = 0xFFD7AD55.toInt()
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawOval(ringBounds, trackPaint)
        canvas.drawArc(ringBounds, -90f, 360f * data.khatamProgress, false, progressPaint)

        val ringValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 54f
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val ringLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE5D4AE.toInt()
            textSize = 24f
            typeface = bodyTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${data.completedJuz}/30", ringCenterX, ringCenterY + 14f, ringValuePaint)
        canvas.drawText("JUZ", ringCenterX, ringCenterY + 50f, ringLabelPaint)

        val rightTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 40f
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
        }
        val rightBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD7E6DF.toInt()
            textSize = 28f
            typeface = bodyTypeface
        }
        val pct = (data.khatamProgress * 100f).toInt()
        canvas.drawText("Quran Khatam", 456f, 430f, rightTitle)
        canvas.drawText(String.format(Locale.US, "%d%% completed", pct), 456f, 478f, rightBody)
        canvas.drawText("${30 - data.completedJuz} Juz remaining", 456f, 524f, rightBody)

        // Three daily checklist metric tiles
        val tileTop = 696f
        val tileBottom = 934f
        val tileGap = 24f
        val tileWidth = (WIDTH - 176f - tileGap * 2) / 3f
        val metrics = listOf(
            Triple("FASTED", "${data.fastedDays}/30", "Roza days"),
            Triple("TARAWEEH", "${data.taraweehNights}/30", "Nights prayed"),
            Triple("SADAQAH", "${data.charityDays}/30", "Days given")
        )
        metrics.forEachIndexed { idx, (label, value, hint) ->
            val left = 88f + idx * (tileWidth + tileGap)
            val rect = RectF(left, tileTop, left + tileWidth, tileBottom)
            canvas.drawRoundRect(rect, 28f, 28f, glassCard)
            canvas.drawRoundRect(rect, 28f, 28f, glassStroke)

            val mLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFE5D4AE.toInt()
                textSize = 22f
                typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val mValue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                textSize = 52f
                typeface = Typeface.create(headingTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val mHint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xBBDCE9E2.toInt()
                textSize = 22f
                typeface = bodyTypeface
                textAlign = Paint.Align.CENTER
            }
            val cx = rect.centerX()
            canvas.drawText(label, cx, tileTop + 62f, mLabel)
            canvas.drawText(value, cx, tileTop + 146f, mValue)
            canvas.drawText(hint, cx, tileTop + 196f, mHint)
        }

        // Fitrana & Charity card
        val bottomCard = RectF(88f, 982f, WIDTH - 88f, 1180f)
        canvas.drawRoundRect(bottomCard, 28f, 28f, glassCard)
        canvas.drawRoundRect(bottomCard, 28f, 28f, glassStroke)

        val statLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xBBDCE9E2.toInt()
            textSize = 24f
            typeface = bodyTypeface
        }
        val statValue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 40f
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
        }
        canvas.drawText("Fitrana (${data.headcount} members)", 132f, 1052f, statLabel)
        canvas.drawText(
            if (data.includeAmounts) PkrFormatter.format(data.totalFitranaPaisa) else "Hidden (Privacy)",
            132f, 1116f, statValue
        )

        val charityText = if (!data.includeAmounts) {
            "Hidden (Privacy)"
        } else if (data.charityGoalPaisa > 0L) {
            PkrFormatter.format(data.charityGoalPaisa)
        } else {
            "Not set"
        }
        canvas.drawText("Charity Goal", 600f, 1052f, statLabel)
        canvas.drawText(charityText, 600f, 1116f, statValue)

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xAADCE9E2.toInt()
            textSize = 24f
            typeface = bodyTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Generated offline by Hisaab Do Bhai", WIDTH / 2f, 1262f, footerPaint)

        return bitmap
    }

    fun writeAndShare(context: Context, data: RamadanSummaryCardData): Result<File> = runCatching {
        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val file = File(dir, "ramadan_summary_${data.hijriYear}_${System.currentTimeMillis()}.png")
        val bitmap = render(context, data)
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
            putExtra(Intent.EXTRA_TEXT, "Ramadan ${data.hijriYear} AH Progress Summary — Hisaab Do Bhai")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Ramadan Summary").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        file
    }
}
