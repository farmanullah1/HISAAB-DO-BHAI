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
import com.example.core.money.MoneyFormatConfig
import java.io.File
import java.io.FileOutputStream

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

    fun render(
        data: MonthlySummaryCardData,
        template: SummaryCardTemplate,
        moneyFormat: MoneyFormatConfig = MoneyFormatConfig()
    ): Bitmap {
        val width = 1080
        val height = if (template == SummaryCardTemplate.COMPACT_STORY) 1600 else 1080
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val isDark = template == SummaryCardTemplate.EMERALD_HERO || template == SummaryCardTemplate.COMPACT_STORY
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (isDark) {
            bgPaint.shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF0A3D2E.toInt(), 0xFF176B4B.toInt(), 0xFF06251C.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        } else {
            bgPaint.color = 0xFFF7F9F7.toInt()
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val ink = if (isDark) 0xFFFFFFFF.toInt() else 0xFF102A22.toInt()
        val inkSub = if (isDark) 0xB3FFFFFF.toInt() else 0xFF4A635A.toInt()
        val cardColor = if (isDark) 0x26FFFFFF.toInt() else 0xFFFFFFFF.toInt()
        val accentGold = if (isDark) 0xFFF2C94C.toInt() else 0xFF176B4B.toInt()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSub
            textSize = 34f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSub
            textSize = 28f
        }
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 50f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }

        val netPaisa = data.incomePaisa - data.expensePaisa
        fun fmt(p: Long): String = if (data.hideExactAmounts) "••••" else moneyFormat.format(p)

        canvas.drawText("Hisaab Do Bhai", 72f, 118f, titlePaint)
        canvas.drawText("${data.bookName} · ${data.periodLabel}", 72f, 174f, subPaint)

        // KPI Cards
        val topY = 230f
        val boxW = (width - 72f * 2 - 24f) / 2f
        val incRect = RectF(72f, topY, 72f + boxW, topY + 190f)
        val expRect = RectF(72f + boxW + 24f, topY, 72f + boxW * 2 + 24f, topY + 190f)
        canvas.drawRoundRect(incRect, 32f, 32f, cardPaint)
        canvas.drawRoundRect(expRect, 32f, 32f, cardPaint)

        canvas.drawText("INCOME", incRect.left + 32f, incRect.top + 64f, labelPaint)
        amountPaint.color = if (isDark) 0xFF6EE7B7.toInt() else 0xFF0E7A5F.toInt()
        canvas.drawText(fmt(data.incomePaisa), incRect.left + 32f, incRect.top + 132f, amountPaint)

        canvas.drawText("SPENDING", expRect.left + 32f, expRect.top + 64f, labelPaint)
        amountPaint.color = if (isDark) 0xFFFCA5A5.toInt() else 0xFFB91C1C.toInt()
        canvas.drawText(fmt(data.expensePaisa), expRect.left + 32f, expRect.top + 132f, amountPaint)

        // Net Card
        val netRect = RectF(72f, topY + 216f, width - 72f, topY + 370f)
        canvas.drawRoundRect(netRect, 32f, 32f, cardPaint)
        canvas.drawText("NET SAVINGS", netRect.left + 32f, netRect.top + 60f, labelPaint)
        amountPaint.color = accentGold
        amountPaint.textSize = 58f
        canvas.drawText(fmt(netPaisa), netRect.left + 32f, netRect.top + 128f, amountPaint)

        // Top categories
        var catY = netRect.bottom + 84f
        canvas.drawText("Top Categories", 72f, catY, titlePaint.apply { textSize = 38f })
        catY += 36f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentGold }
        val maxCat = data.topCategories.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
        data.topCategories.take(5).forEach { (name, amt) ->
            catY += 66f
            canvas.drawText(name, 72f, catY, subPaint.apply { color = ink; textSize = 32f })
            val amtLabel = fmt(amt)
            val tw = subPaint.measureText(amtLabel)
            canvas.drawText(amtLabel, width - 72f - tw, catY, subPaint)
            val barWidth = ((width - 144f) * (amt.toFloat() / maxCat.toFloat())).coerceAtLeast(16f)
            canvas.drawRoundRect(RectF(72f, catY + 14f, 72f + barWidth, catY + 28f), 8f, 8f, barPaint)
        }

        // Footer
        canvas.drawText(
            "100% offline personal summary",
            72f,
            height - 64f,
            labelPaint.apply { color = inkSub; textSize = 26f }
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
