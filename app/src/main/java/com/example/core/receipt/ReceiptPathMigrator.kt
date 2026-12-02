package com.example.core.receipt

import android.content.Context
import androidx.room.withTransaction
import com.example.data.database.HisaabDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

object ReceiptPathMigrator {

    fun receiptsDir(context: Context): File =
        File(context.filesDir, "receipts").apply { if (!exists()) mkdirs() }

    /**
     * Resolves either a relative filename stored in `filesDir/receipts/` or a legacy absolute path
     * inside app-private storage, safely rejecting traversal or `missing:` sentinel entries.
     */
    fun resolveReceiptFile(context: Context, rawPath: String?): File? {
        if (rawPath.isNullOrBlank() || rawPath.startsWith("missing:")) return null
        val trimmed = rawPath.trim()
        val dir = receiptsDir(context)
        val fileName = File(trimmed).name
        if (fileName.isBlank() || fileName == "." || fileName == "..") return null

        val inReceiptsDir = File(dir, fileName)
        if (inReceiptsDir.exists() && inReceiptsDir.isFile) {
            return inReceiptsDir
        }

        val candidate = File(trimmed)
        if (candidate.isAbsolute && candidate.exists() && candidate.isFile) {
            val canonicalFilesRoot = runCatching { context.filesDir.canonicalPath }.getOrNull()
            val canonicalCandidate = runCatching { candidate.canonicalPath }.getOrNull()
            if (canonicalFilesRoot != null &&
                canonicalCandidate != null &&
                canonicalCandidate.startsWith(canonicalFilesRoot + File.separator)
            ) {
                return candidate
            }
        }
        return null
    }

    suspend fun runIfNeeded(
        context: Context,
        database: HisaabDatabase? = null
    ) = withContext(Dispatchers.IO) {
        val db = database ?: HisaabDatabase.getInstance(context)
        val dao = db.dao()
        val dir = receiptsDir(context)

        db.withTransaction {
            val allReceipts = dao.getAllReceiptsOnce()
            for (receipt in allReceipts) {
                val path = receipt.localRelativePath
                if (path.startsWith("/") || path.contains(File.separator)) {
                    val fileName = File(path).name
                    val targetFile = File(dir, fileName)
                    val updated = receipt.copy(
                        localRelativePath = if (targetFile.exists()) fileName else "missing:$fileName",
                        fileSizeBytes = if (targetFile.exists()) targetFile.length() else receipt.fileSizeBytes
                    )
                    dao.updateReceiptAttachment(updated)
                }
            }

            val allTxs = dao.getAllTransactionsFlow().first()
            for (tx in allTxs) {
                val rp = tx.receiptPath ?: continue
                if (rp.startsWith("/") || rp.contains(File.separator)) {
                    val fileName = File(rp).name
                    val targetFile = File(dir, fileName)
                    val normalized = if (targetFile.exists() || !File(rp).exists()) fileName else rp
                    if (normalized != rp) {
                        dao.updateTransaction(tx.copy(receiptPath = normalized))
                    }
                }
            }

            val allEvents = dao.getAllDebtEventsFlow().first()
            for (ev in allEvents) {
                val rp = ev.receiptPath ?: continue
                if (rp.startsWith("/") || rp.contains(File.separator)) {
                    val fileName = File(rp).name
                    val targetFile = File(dir, fileName)
                    val normalized = if (targetFile.exists() || !File(rp).exists()) fileName else rp
                    if (normalized != rp) {
                        dao.updateDebtEvent(ev.copy(receiptPath = normalized))
                    }
                }
            }
        }
    }
}

