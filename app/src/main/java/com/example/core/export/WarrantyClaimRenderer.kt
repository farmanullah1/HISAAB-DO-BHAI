package com.example.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.TransactionEntity
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WarrantyClaimData(
    val itemName: String,
    val vendorName: String,
    val purchaseDateLabel: String,
    val amountLabel: String,
    val expiryDateLabel: String,
    val statusLabel: String,
    val alertLeadDays: Int,
    val receiptFile: File?
) {
    companion object {
        private val DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

        fun fromEntities(
            receipt: ReceiptAttachmentEntity,
            transaction: TransactionEntity?,
            filesDir: File,
            todayEpochDay: Long = LocalDate.now().toEpochDay()
        ): WarrantyClaimData {
            val purchaseDate = transaction?.dateEpochMs?.let {
                Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().format(DATE_FMT)
            } ?: Instant.ofEpochMilli(receipt.createdAtEpochMs).atZone(ZoneId.systemDefault()).toLocalDate().format(DATE_FMT)
            val expiry = receipt.warrantyExpiryEpochDay
            val expiryLabel = expiry?.let { LocalDate.ofEpochDay(it).format(DATE_FMT) } ?: "Not recorded"
            val status = resolveStatusLabel(expiry, todayEpochDay)
            val resolvedFile = receipt.localRelativePath.takeIf { it.isNotBlank() }?.let { rel ->
                val candidate = File(filesDir, rel)
                if (candidate.isFile && candidate.canRead()) candidate else null
            }
            return WarrantyClaimData(
                itemName = receipt.warrantyItemName?.takeIf { it.isNotBlank() } ?: "Receipt #${receipt.transactionId}",
                vendorName = receipt.vendorName?.takeIf { it.isNotBlank() } ?: "Not specified",
                purchaseDateLabel = purchaseDate,
                amountLabel = transaction?.amountPaisa?.let { PkrFormatter.format(it) } ?: "—",
                expiryDateLabel = expiryLabel,
                statusLabel = status,
                alertLeadDays = receipt.warrantyAlertLeadDays,
                receiptFile = resolvedFile
            )
        }

        fun resolveStatusLabel(expiryEpochDay: Long?, todayEpochDay: Long): String = when {
            expiryEpochDay == null -> "Receipt Only"
            expiryEpochDay < todayEpochDay -> "Expired (${todayEpochDay - expiryEpochDay}d ago)"
            expiryEpochDay <= todayEpochDay + 30L -> "Expiring in ${expiryEpochDay - todayEpochDay}d"
            else -> "Active Warranty"
        }
    }
}

/**
 * Renders a shareable Emerald-and-Gold Warranty Claim Card PNG into cacheDir/statements/
 * embedding the linked receipt photo when available (gracefully falling back to text-only).
 */
object WarrantyClaimRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1480

    fun render(context: Context, data: WarrantyClaimData): Bitmap {
        val bitmap = createBitmap(WIDTH, HEIGHT)
        val canvas = Canvas(bitmap)

        val headingTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val bodyTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.inter)
        }.getOrNull() ?: Typeface.DEFAULT

        // Warm neutral paper background
        canvas.drawColor(0xFFF6F7F4.toInt())

        // Emerald Glass Header
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), 300f,
                0xFF0A3D2E.toInt(), 0xFF176B4B.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), 270f, headerPaint)

        // Antique gold divider rule
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC5A059.toInt()
            strokeWidth = 6f
        }
        canvas.drawLine(0f, 270f, WIDTH.toFloat(), 270f, goldPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 52f
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE5D4AE.toInt()
            textSize = 28f
            typeface = bodyTypeface
        }
        canvas.drawText("Warranty Claim Card", 64f, 128f, titlePaint)
        canvas.drawText("Hisaab Do Bhai  ·  Offline Verified Receipt", 64f, 184f, subPaint)

        // Status pill
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E5641.toInt() }
        val pillRect = RectF(64f, 206f, 440f, 250f)
        canvas.drawRoundRect(pillRect, 22f, 22f, pillBg)
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF4E4BF.toInt()
            textSize = 22f
            typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
        }
        canvas.drawText(data.statusLabel, 88f, 236f, pillText)

        // Metadata card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = 0xFFD9E1DC.toInt()
        }
        val cardRect = RectF(64f, 314f, WIDTH - 64f, 700f)
        canvas.drawRoundRect(cardRect, 28f, 28f, cardPaint)
        canvas.drawRoundRect(cardRect, 28f, 28f, borderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF5D6B64.toInt()
            textSize = 24f
            typeface = bodyTypeface
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF13221C.toInt()
            textSize = 30f
            typeface = Typeface.create(headingTypeface, Typeface.BOLD)
        }

        val rows = listOf(
            "Item" to data.itemName,
            "Vendor / Store" to data.vendorName,
            "Purchase Date" to data.purchaseDateLabel,
            "Amount Paid" to data.amountLabel,
            "Warranty Expiry" to "${data.expiryDateLabel} (${data.alertLeadDays}d alert)"
        )
        var y = 378f
        rows.forEachIndexed { idx, (label, value) ->
            canvas.drawText(label, 100f, y, labelPaint)
            val truncated = if (value.length > 34) value.take(33) + "…" else value
            val vx = WIDTH - 100f - valuePaint.measureText(truncated)
            canvas.drawText(truncated, vx.coerceAtLeast(360f), y, valuePaint)
            if (idx < rows.lastIndex) {
                canvas.drawLine(100f, y + 22f, WIDTH - 100f, y + 22f, borderPaint)
            }
            y += 66f
        }

        // Receipt Photo Frame (graceful fallback if missing/unreadable)
        val photoFrame = RectF(64f, 740f, WIDTH - 64f, 1360f)
        canvas.drawRoundRect(photoFrame, 28f, 28f, cardPaint)
        canvas.drawRoundRect(photoFrame, 28f, 28f, borderPaint)

        val decodedPhoto = data.receiptFile?.let { file ->
            runCatching { decodeSampledBitmap(file, 900, 560) }.getOrNull()
        }
        if (decodedPhoto != null) {
            val pad = 24f
            val availW = photoFrame.width() - pad * 2f
            val availH = photoFrame.height() - pad * 2f
            val scale = minOf(availW / decodedPhoto.width.toFloat(), availH / decodedPhoto.height.toFloat())
            val drawW = decodedPhoto.width * scale
            val drawH = decodedPhoto.height * scale
            val left = photoFrame.left + (photoFrame.width() - drawW) / 2f
            val top = photoFrame.top + (photoFrame.height() - drawH) / 2f
            canvas.drawBitmap(decodedPhoto, null, RectF(left, top, left + drawW, top + drawH), null)
            decodedPhoto.recycle()
        } else {
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF5D6B64.toInt()
                textSize = 28f
                typeface = bodyTypeface
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "No embedded receipt image attached",
                photoFrame.centerX(),
                photoFrame.centerY() - 12f,
                fallbackPaint
            )
            fallbackPaint.textSize = 22f
            canvas.drawText(
                "Text metadata verified offline inside Hisaab Do Bhai",
                photoFrame.centerX(),
                photoFrame.centerY() + 26f,
                fallbackPaint
            )
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF6B7B74.toInt()
            textSize = 22f
            typeface = bodyTypeface
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Generated offline · Zero cloud upload · ${LocalDate.now()}",
            WIDTH / 2f,
            1426f,
            footerPaint
        )

        return bitmap
    }

    private fun decodeSampledBitmap(file: File, reqWidth: Int, reqHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var inSampleSize = 1
        if (bounds.outHeight > reqHeight || bounds.outWidth > reqWidth) {
            val halfH = bounds.outHeight / 2
            val halfW = bounds.outWidth / 2
            while (halfH / inSampleSize >= reqHeight && halfW / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        val opts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    fun writeAndShare(context: Context, data: WarrantyClaimData): Result<File> = runCatching {
        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val safeName = data.itemName.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "warranty_claim" }
        val outFile = File(dir, "claim_${safeName}_${System.currentTimeMillis()}.png")
        val bmp = render(context, data)
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        bmp.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Warranty Claim: ${data.itemName}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Warranty Claim Card"))
        outFile
    }
}
