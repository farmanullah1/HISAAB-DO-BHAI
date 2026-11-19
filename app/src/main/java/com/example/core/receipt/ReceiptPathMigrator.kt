package com.example.core.receipt

import android.content.Context
import com.example.data.database.HisaabDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

object ReceiptPathMigrator {

    suspend fun runIfNeeded(context: Context) = withContext(Dispatchers.IO) {
        val db = HisaabDatabase.getInstance(context)
        val dao = db.dao()
        val receiptsDir = File(context.filesDir, "receipts").apply { if (!exists()) mkdirs() }

        val allReceipts = dao.getAllReceiptsOnce()
        for (receipt in allReceipts) {
            val path = receipt.localRelativePath
            if (path.startsWith("/") || path.contains(File.separator)) {
                val fileName = File(path).name
                val targetFile = File(receiptsDir, fileName)
                val updated = receipt.copy(
                    localRelativePath = if (targetFile.exists()) fileName else "missing:$fileName",
                    fileSizeBytes = if (targetFile.exists()) targetFile.length() else receipt.fileSizeBytes
                )
                dao.updateReceiptAttachment(updated)
            }
        }
    }
}
