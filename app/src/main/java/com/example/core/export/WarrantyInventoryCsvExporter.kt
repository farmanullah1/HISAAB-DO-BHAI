package com.example.core.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.TransactionEntity
import java.io.File
import java.io.StringWriter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Exports warranty claim inventory rows as a UTF-8 BOM, formula-safe CSV
 * via [CsvWriter] into cacheDir/statements/ and shares via [FileProvider].
 */
object WarrantyInventoryCsvExporter {

    private val HEADER = listOf(
        "item_name",
        "vendor",
        "claim_status",
        "expiry_date",
        "alert_lead_days",
        "amount_pkr",
        "transaction_date",
        "service_log_note"
    )

    fun buildCsv(
        receipts: List<ReceiptAttachmentEntity>,
        transactionsById: Map<Long, TransactionEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sw = StringWriter()
        CsvWriter.writeBom(sw)
        CsvWriter.writeRow(sw, HEADER)
        receipts.forEach { r ->
            val tx = transactionsById[r.transactionId]
            val itemName = CsvWriter.safeText(
                r.warrantyItemName?.takeIf { it.isNotBlank() } ?: "Receipt #${r.transactionId}"
            )
            val vendor = CsvWriter.safeText(r.vendorName.orEmpty())
            val claimStatus = CsvWriter.safeText(r.warrantyClaimStatus.ifBlank { "ACTIVE" })
            val expiryDate = r.warrantyExpiryEpochDay?.let { LocalDate.ofEpochDay(it).toString() }.orEmpty()
            val leadDays = r.warrantyAlertLeadDays.toString()
            val amountPkr = tx?.amountPaisa?.let { CsvWriter.amount(it) }.orEmpty()
            val txDate = tx?.dateEpochMs?.let {
                Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate().toString()
            }.orEmpty()
            val note = CsvWriter.safeText(r.serviceLogNote.replace('\r', ' ').replace('\n', ' ').trim())

            CsvWriter.writeRow(
                sw,
                listOf(itemName, vendor, claimStatus, expiryDate, leadDays, amountPkr, txDate, note)
            )
        }
        return sw.toString()
    }

    fun exportToFile(
        receipts: List<ReceiptAttachmentEntity>,
        transactionsById: Map<Long, TransactionEntity>,
        outFile: File,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): File {
        require(receipts.isNotEmpty()) { "No receipts available to export" }
        outFile.parentFile?.mkdirs()
        outFile.writeText(buildCsv(receipts, transactionsById, zoneId), Charsets.UTF_8)
        return outFile
    }

    fun exportAndShare(
        context: Context,
        receipts: List<ReceiptAttachmentEntity>,
        transactionsById: Map<Long, TransactionEntity>
    ): Result<File> = runCatching {
        val dir = File(context.cacheDir, "statements").apply { mkdirs() }
        val file = File(dir, "warranty_inventory_${System.currentTimeMillis()}.csv")
        exportToFile(receipts, transactionsById, file)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Warranty Claim Inventory (${receipts.size} items) — Hisaab Do Bhai")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Warranty Inventory CSV").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        file
    }
}
