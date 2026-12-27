package com.example.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import com.example.R
import com.example.core.money.MoneyFormatConfig
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin

enum class SummaryCardTemplate(val label: String) {
    EMERALD_HERO("Emerald"),
    MINIMAL_LIGHT("Minimal"),
    COMPACT_STORY("Story")
}

data class MonthlySummaryCardData(
    val bookName: String,
    val periodLabel: String,
    val incomePaisa: Long,
    val expensePaisa: Long,
    val topCategories: List<Pair<String, Long>>,
    val hideExactAmounts: Boolean = false
)

object MonthlySummaryPngRenderer {

    private fun drawStarLattice(
        canvas: Canvas,
        width: Float,
        height: Float,
        color: Int,
        goldColor: Int,
        alpha: Int
    ) {
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val step = 110f
        val outerR = 36f
        val innerR = 15f
        val path = Path()
        var row = 0
        var y = 30f
        while (y < height * 0.55f) {
            val xOff = if (row % 2 == 0) 0f else step * 0.5f
            var x = width * 0.45f + xOff
            var col = 0
            while (x < width + step) {
                val fade = ((x - width * 0.40f) / (width * 0.65f)).coerceIn(0f, 1f) *
                    (1f - (y / (height * 0.6f))).coerceIn(0f, 1f)
                val a = (alpha * fade).toInt()
                if (a > 2) {
                    path.reset()
                    for (k in 0 until 8) {
                        val oa = (k * Math.PI / 4.0) - Math.PI / 2.0
                        val ia = oa + Math.PI / 8.0
                        val ox = x + (cos(oa) * outerR).toFloat()
                        val oy = y + (sin(oa) * outerR).toFloat()
                        val ix = x + (cos(ia) * innerR).toFloat()
                        val iy = y + (sin(ia) * innerR).toFloat()
                        if (k == 0) path.moveTo(ox, oy) else path.lineTo(ox, oy)
                        path.lineTo(ix, iy)
                    }
                    path.close()
                    stroke.color = (if ((row + col) % 2 == 0) goldColor else color) and 0x00FFFFFF or (a shl 24)
                    canvas.drawPath(path, stroke)
                    dot.color = goldColor and 0x00FFFFFF or ((a * 0.85f).toInt() shl 24)
                    canvas.drawCircle(x, y, 3f, dot)
                }
                x += step
                col++
            }
            y += step
            row++
        }
    }

    fun render(
        data: MonthlySummaryCardData,
        template: SummaryCardTemplate,
        moneyFormat: MoneyFormatConfig = MoneyFormatConfig(),
        context: Context? = null
    ): Bitmap {
        val width = 1080
        val height = if (template == SummaryCardTemplate.COMPACT_STORY) 1600 else 1080
        val bmp = createBitmap(width, height)
        val canvas = Canvas(bmp)

        val displayFont = context?.let {
            runCatching { ResourcesCompat.getFont(it, R.font.plus_jakarta_sans) }.getOrNull()
        } ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val bodyFont = context?.let {
            runCatching { ResourcesCompat.getFont(it, R.font.inter) }.getOrNull()
        } ?: Typeface.DEFAULT

        val isDark = template == SummaryCardTemplate.EMERALD_HERO || template == SummaryCardTemplate.COMPACT_STORY
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (isDark) {
            bgPaint.shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF176B4B.toInt(), 0xFF0E4B35.toInt(), 0xFF07281E.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        } else {
            bgPaint.shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFFF9FAF7.toInt(), 0xFFF2F5F1.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val ink = if (isDark) 0xFFFFFFFF.toInt() else 0xFF131B16.toInt()
        val inkSub = if (isDark) 0xC4FFFFFF.toInt() else 0xFF475B4E.toInt()
        val cardColor = if (isDark) 0x1FFFFFFF.toInt() else 0xFFFFFFFF.toInt()
        val cardRim = if (isDark) 0x38D7AD55.toInt() else 0xFFD0DDD4.toInt()
        val railColor = if (isDark) 0x26FFFFFF.toInt() else 0xFFE3EBE5.toInt()
        val accentGold = if (isDark) 0xFFD7AD55.toInt() else 0xFF176B4B.toInt()
        val incomeTint = if (isDark) 0xFF6EE7B7.toInt() else 0xFF1A875F.toInt()
        val expenseTint = if (isDark) 0xFFFCA5A5.toInt() else 0xFFC9403C.toInt()

        // Subtle geometric sanctuary lattice
        drawStarLattice(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            color = if (isDark) 0xFFFFFFFF.toInt() else 0xFF176B4B.toInt(),
            goldColor = 0xFFD7AD55.toInt(),
            alpha = if (isDark) 42 else 28
        )

        // Outer hairline frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = if (isDark) 0x2FD7AD55.toInt() else 0xFFC8D6CC.toInt()
        }
        canvas.drawRoundRect(RectF(32f, 32f, width - 32f, height - 32f), 40f, 40f, framePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 52f
            typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSub
            textSize = 31f
            typeface = bodyFont
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSub
            textSize = 24f
            letterSpacing = 0.08f
            typeface = Typeface.create(bodyFont, Typeface.BOLD)
        }
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 48f
            typeface = Typeface.create(displayFont, Typeface.BOLD)
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            color = cardRim
        }

        val netPaisa = data.incomePaisa - data.expensePaisa
        fun fmt(p: Long): String = if (data.hideExactAmounts) "••••" else moneyFormat.format(p)

        // Brand crest dot + header
        val crestFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD7AD55.toInt() }
        canvas.drawCircle(92f, 102f, 18f, crestFill)
        val crestInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0C422D.toInt() }
        canvas.drawCircle(92f, 102f, 9f, crestInner)
        canvas.drawText("Hisaab Do Bhai", 126f, 118f, titlePaint)
        canvas.drawText("${data.bookName}  ·  ${data.periodLabel}", 74f, 168f, subPaint)

        // Gold hairline divider under header
        val goldLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD7AD55.toInt()
            strokeWidth = 3f
        }
        canvas.drawLine(74f, 196f, 220f, 196f, goldLine)

        // KPI Cards
        val topY = 230f
        val boxW = (width - 74f * 2 - 24f) / 2f
        val incRect = RectF(74f, topY, 74f + boxW, topY + 186f)
        val expRect = RectF(74f + boxW + 24f, topY, 74f + boxW * 2 + 24f, topY + 186f)
        canvas.drawRoundRect(incRect, 30f, 30f, cardPaint)
        canvas.drawRoundRect(incRect, 30f, 30f, rimPaint)
        canvas.drawRoundRect(expRect, 30f, 30f, cardPaint)
        canvas.drawRoundRect(expRect, 30f, 30f, rimPaint)

        canvas.drawText("INCOME", incRect.left + 32f, incRect.top + 62f, labelPaint)
        amountPaint.color = incomeTint
        canvas.drawText(fmt(data.incomePaisa), incRect.left + 32f, incRect.top + 128f, amountPaint)

        canvas.drawText("SPENDING", expRect.left + 32f, expRect.top + 62f, labelPaint)
        amountPaint.color = expenseTint
        canvas.drawText(fmt(data.expensePaisa), expRect.left + 32f, expRect.top + 128f, amountPaint)

        // Net Card with mini income/expense ratio ring
        val netRect = RectF(74f, topY + 210f, width - 74f, topY + 378f)
        canvas.drawRoundRect(netRect, 30f, 30f, cardPaint)
        canvas.drawRoundRect(netRect, 30f, 30f, rimPaint)
        canvas.drawText("NET SAVINGS", netRect.left + 32f, netRect.top + 58f, labelPaint)
        amountPaint.color = accentGold
        amountPaint.textSize = 56f
        canvas.drawText(fmt(netPaisa), netRect.left + 32f, netRect.top + 128f, amountPaint)

        val ringCx = netRect.right - 96f
        val ringCy = netRect.centerY()
        val ringR = 52f
        val ringOval = RectF(ringCx - ringR, ringCy - ringR, ringCx + ringR, ringCy + ringR)
        val ringTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 14f
            color = railColor
        }
        canvas.drawArc(ringOval, 0f, 360f, false, ringTrack)
        val totalFlow = (data.incomePaisa + data.expensePaisa).coerceAtLeast(1L)
        val incSweep = (data.incomePaisa.toFloat() / totalFlow.toFloat()) * 360f
        val ringInc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
            color = incomeTint
        }
        val ringExp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
            color = expenseTint
        }
        if (incSweep > 1f) canvas.drawArc(ringOval, -90f, incSweep, false, ringInc)
        val expSweep = 360f - incSweep
        if (expSweep > 1f && data.expensePaisa > 0L) canvas.drawArc(ringOval, -90f + incSweep, expSweep, false, ringExp)

        // Top categories with muted rail tracks
        var catY = netRect.bottom + 78f
        canvas.drawText(
            "Top Categories",
            74f,
            catY,
            titlePaint.apply { textSize = 36f }
        )
        catY += 28f
        val railPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = railColor }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentGold }
        val maxCat = data.topCategories.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
        val rowLimit = if (template == SummaryCardTemplate.COMPACT_STORY) 7 else 5
        data.topCategories.take(rowLimit).forEach { (name, amt) ->
            catY += 68f
            canvas.drawText(name, 74f, catY, subPaint.apply { color = ink; textSize = 30f; typeface = bodyFont })
            val amtLabel = fmt(amt)
            val tw = subPaint.measureText(amtLabel)
            canvas.drawText(amtLabel, width - 74f - tw, catY, subPaint)
            val trackRect = RectF(74f, catY + 14f, width - 74f, catY + 28f)
            canvas.drawRoundRect(trackRect, 7f, 7f, railPaint)
            val barWidth = ((width - 148f) * (amt.toFloat() / maxCat.toFloat())).coerceAtLeast(18f)
            canvas.drawRoundRect(RectF(74f, catY + 14f, 74f + barWidth, catY + 28f), 7f, 7f, barPaint)
        }

        // Footer seal line
        canvas.drawLine(74f, height - 108f, width - 74f, height - 108f, Paint().apply {
            color = if (isDark) 0x26FFFFFF.toInt() else 0xFFD0DDD4.toInt()
            strokeWidth = 1.5f
        })
        canvas.drawText(
            "100% OFFLINE PERSONAL SUMMARY  ·  HISAAB DO BHAI",
            74f,
            height - 64f,
            labelPaint.apply { color = inkSub; textSize = 21f }
        )
        return bmp
    }

    fun writeAndShare(context: Context, bitmap: Bitmap): File {
        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val file = File(dir, "hisaab_summary_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Monthly Summary"))
        return file
    }
}
