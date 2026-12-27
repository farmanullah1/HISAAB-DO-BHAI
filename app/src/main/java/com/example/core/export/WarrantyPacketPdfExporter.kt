package com.example.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.core.money.PkrFormatter
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.TransactionEntity
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WarrantyPacketItem(
    val receiptId: Long,
    val transactionId: Long,
    val itemName: String,
    val vendorName: String,
    val purchaseDateLabel: String,
    val amountPaisa: Long?,
    val expiryLabel: String,
    val statusLabel: String,
    val receiptFile: File?
) {
    companion object {
        private val DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

        fun fromEntities(
            receipts: List<ReceiptAttachmentEntity>,
            transactionsById: Map<Long, TransactionEntity>,
            filesDir: File,
            todayEpochDay: Long = LocalDate.now().toEpochDay()
        ): List<WarrantyPacketItem> = receipts.map { r ->
            val tx = transactionsById[r.transactionId]
            val purchaseDate = tx?.dateEpochMs?.let {
                Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().format(DATE_FMT)
            } ?: Instant.ofEpochMilli(r.createdAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate().format(DATE_FMT)
            val exp = r.warrantyExpiryEpochDay
            val expiryLabel = exp?.let { LocalDate.ofEpochDay(it).format(DATE_FMT) } ?: "Not recorded"
            val statusLabel = WarrantyClaimData.resolveStatusLabel(exp, todayEpochDay)
            val file = r.localRelativePath.takeIf { it.isNotBlank() }?.let { rel ->
                val candidate = File(filesDir, rel)
                if (candidate.isFile && candidate.canRead()) candidate else null
            }
            WarrantyPacketItem(
                receiptId = r.id,
                transactionId = r.transactionId,
                itemName = r.warrantyItemName?.takeIf { it.isNotBlank() } ?: "Receipt #${r.transactionId}",
                vendorName = r.vendorName?.takeIf { it.isNotBlank() } ?: "Not specified",
                purchaseDateLabel = purchaseDate,
                amountPaisa = tx?.amountPaisa,
                expiryLabel = expiryLabel,
                statusLabel = statusLabel,
                receiptFile = file
            )
        }
    }
}

/**
 * Generates a multi-page warranty claim PDF packet (cover summary table + one page per receipt)
 * stored in cacheDir/statements/ and shared via FileProvider.
 */
object WarrantyPacketPdfExporter {

    // A4-proportioned points at 72 dpi
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 36f
    private const val MAX_IMAGE_DIM = 1400

    fun export(items: List<WarrantyPacketItem>, outFile: File): File {
        require(items.isNotEmpty()) { "Select at least one receipt to export" }
        outFile.parentFile?.mkdirs()

        val pdf = PdfDocument()
        try {
            // Page 1: Cover summary table
            val coverInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
            val coverPage = pdf.startPage(coverInfo)
            drawCoverPage(coverPage.canvas, items)
            pdf.finishPage(coverPage)

            // Subsequent pages: One per receipt
            items.forEachIndexed { index, item ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, index + 2).create()
                val page = pdf.startPage(pageInfo)
                drawReceiptPage(page.canvas, item, index + 1, items.size)
                pdf.finishPage(page)
            }

            FileOutputStream(outFile).use { out ->
                pdf.writeTo(out)
            }
        } finally {
            pdf.close()
        }
        return outFile
    }

    fun exportAndShare(context: Context, items: List<WarrantyPacketItem>): Result<File> = runCatching {
        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val file = File(dir, "warranty_packet_${System.currentTimeMillis()}.pdf")
        export(items, file)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Warranty Claim Packet (${items.size} receipts) — Hisaab Do Bhai")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Warranty PDF Packet").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        file
    }

    private fun drawCoverPage(canvas: Canvas, items: List<WarrantyPacketItem>) {
        // Header banner
        val banner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A3D2E.toInt() }
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 112f, banner)
        val goldRule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC5A059.toInt()
            strokeWidth = 3f
        }
        canvas.drawLine(0f, 112f, PAGE_W.toFloat(), 112f, goldRule)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE5D4AE.toInt()
            textSize = 11f
        }
        canvas.drawText("Warranty Claim Packet", MARGIN, 52f, titlePaint)
        canvas.drawText(
            "Hisaab Do Bhai  ·  ${items.size} receipt(s)  ·  Generated ${LocalDate.now()}",
            MARGIN, 78f, subPaint
        )

        val totalAmountPaisa = items.mapNotNull { it.amountPaisa }.sum()
        val kpiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF13221C.toInt()
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "Total Recorded Value: ${PkrFormatter.format(totalAmountPaisa)}",
            MARGIN, 144f, kpiPaint
        )

        // Table header
        var y = 176f
        val headBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEAF1EE.toInt() }
        canvas.drawRect(MARGIN, y - 16f, PAGE_W - MARGIN, y + 10f, headBg)
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0A3D2E.toInt()
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("#", MARGIN + 6f, y, thPaint)
        canvas.drawText("ITEM", MARGIN + 26f, y, thPaint)
        canvas.drawText("VENDOR", MARGIN + 185f, y, thPaint)
        canvas.drawText("EXPIRY", MARGIN + 315f, y, thPaint)
        canvas.drawText("VALUE", MARGIN + 405f, y, thPaint)
        canvas.drawText("STATUS", MARGIN + 472f, y, thPaint)
        y += 26f

        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1F2A25.toInt()
            textSize = 9.5f
        }
        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD9E1DC.toInt()
            strokeWidth = 0.8f
        }

        items.take(26).forEachIndexed { idx, item ->
            canvas.drawText("${idx + 1}", MARGIN + 6f, y, rowPaint)
            canvas.drawText(item.itemName.take(24), MARGIN + 26f, y, rowPaint)
            canvas.drawText(item.vendorName.take(18), MARGIN + 185f, y, rowPaint)
            canvas.drawText(item.expiryLabel, MARGIN + 315f, y, rowPaint)
            canvas.drawText(item.amountPaisa?.let { PkrFormatter.format(it) } ?: "—", MARGIN + 405f, y, rowPaint)
            canvas.drawText(item.statusLabel.take(12), MARGIN + 472f, y, rowPaint)
            canvas.drawLine(MARGIN, y + 8f, PAGE_W - MARGIN, y + 8f, divider)
            y += 24f
        }

        if (items.size > 26) {
            canvas.drawText("...and ${items.size - 26} more receipt pages attached.", MARGIN, y + 10f, rowPaint)
        }
    }

    private fun drawReceiptPage(canvas: Canvas, item: WarrantyPacketItem, index: Int, total: Int) {
        val header = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A3D2E.toInt() }
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 70f, header)
        val goldRule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC5A059.toInt()
            strokeWidth = 2f
        }
        canvas.drawLine(0f, 70f, PAGE_W.toFloat(), 70f, goldRule)

        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val pageLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE5D4AE.toInt()
            textSize = 10f
        }
        canvas.drawText(item.itemName.take(40), MARGIN, 38f, title)
        canvas.drawText("Receipt $index of $total  ·  ${item.statusLabel}", MARGIN, 56f, pageLabel)

        // Metadata box
        val metaBox = RectF(MARGIN, 88f, PAGE_W - MARGIN, 168f)
        val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF4F7F5.toInt() }
        val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = 0xFFD9E1DC.toInt()
        }
        canvas.drawRoundRect(metaBox, 8f, 8f, boxBg)
        canvas.drawRoundRect(metaBox, 8f, 8f, boxStroke)

        val metaLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF5D6B64.toInt()
            textSize = 9.5f
        }
        val metaVal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF13221C.toInt()
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Vendor", MARGIN + 14f, 110f, metaLabel)
        canvas.drawText(item.vendorName.take(30), MARGIN + 14f, 126f, metaVal)
        canvas.drawText("Purchase Date", MARGIN + 220f, 110f, metaLabel)
        canvas.drawText(item.purchaseDateLabel, MARGIN + 220f, 126f, metaVal)
        canvas.drawText("Amount", MARGIN + 360f, 110f, metaLabel)
        canvas.drawText(item.amountPaisa?.let { PkrFormatter.format(it) } ?: "—", MARGIN + 360f, 126f, metaVal)
        canvas.drawText("Warranty Expiry", MARGIN + 14f, 146f, metaLabel)
        canvas.drawText(item.expiryLabel, MARGIN + 14f, 160f, metaVal)
        canvas.drawText("Linked Transaction", MARGIN + 220f, 146f, metaLabel)
        canvas.drawText("#${item.transactionId}", MARGIN + 220f, 160f, metaVal)

        // Receipt image or graceful text-only fallback
        val imgArea = RectF(MARGIN, 188f, PAGE_W - MARGIN, PAGE_H - 46f)
        val decoded = item.receiptFile?.let(::decodeSampledBitmap)
        if (decoded != null) {
            try {
                val scale = minOf(imgArea.width() / decoded.width, imgArea.height() / decoded.height)
                val drawW = decoded.width * scale
                val drawH = decoded.height * scale
                val left = imgArea.centerX() - drawW / 2f
                val top = imgArea.centerY() - drawH / 2f
                canvas.drawBitmap(decoded, null, RectF(left, top, left + drawW, top + drawH), null)
            } finally {
                decoded.recycle()
            }
        } else {
            canvas.drawRoundRect(imgArea, 10f, 10f, boxBg)
            canvas.drawRoundRect(imgArea, 10f, 10f, boxStroke)
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF5D6B64.toInt()
                textSize = 12f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "Receipt image unavailable on device (metadata preserved above)",
                imgArea.centerX(),
                imgArea.centerY(),
                fallbackPaint
            )
        }
    }

    private fun decodeSampledBitmap(file: File): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > MAX_IMAGE_DIM || bounds.outHeight / sample > MAX_IMAGE_DIM) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()
}
