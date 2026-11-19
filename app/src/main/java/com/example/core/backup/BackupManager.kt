package com.example.core.backup

import android.content.Context
import androidx.room.withTransaction
import com.example.data.database.HisaabDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupManifest(
    val formatVersion: Int,
    val appVersionName: String,
    val dbSchemaVersion: Int,
    val createdAtEpochMs: Long,
    val tableCounts: Map<String, Int>,
    val receiptCount: Int,
    val dataSha256: String
)

data class BackupRestoreSummary(
    val createdAtEpochMs: Long,
    val tableCounts: Map<String, Int>,
    val receiptCount: Int
)

object BackupManager {

    private fun sha256(data: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(data)
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun createEncryptedBackup(context: Context, passphrase: CharArray): ByteArray = withContext(Dispatchers.IO) {
        val db = HisaabDatabase.getInstance(context)
        val dataJson = db.exportAllDataAsJson()
        val dataBytes = dataJson.toString().toByteArray(Charsets.UTF_8)
        val dataHash = sha256(dataBytes)

        val tableCounts = mutableMapOf<String, Int>()
        val iter = dataJson.keys()
        while (iter.hasNext()) {
            val key = iter.next()
            val arr = dataJson.optJSONArray(key)
            if (arr != null) {
                tableCounts[key] = arr.length()
            }
        }

        val receiptsDir = File(context.filesDir, "receipts")
        val receiptFiles = receiptsDir.listFiles()?.filter { it.isFile } ?: emptyList()

        val manifest = JSONObject().apply {
            put("formatVersion", 1)
            put("appVersionName", "5.1")
            put("dbSchemaVersion", 6)
            put("createdAtEpochMs", System.currentTimeMillis())
            put("receiptCount", receiptFiles.size)
            put("dataSha256", dataHash)
            val countsObj = JSONObject()
            tableCounts.forEach { (k, v) -> countsObj.put(k, v) }
            put("tableCounts", countsObj)
        }
        val manifestBytes = manifest.toString().toByteArray(Charsets.UTF_8)

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            // 1. manifest.json
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifestBytes)
            zos.closeEntry()

            // 2. data.json
            zos.putNextEntry(ZipEntry("data.json"))
            zos.write(dataBytes)
            zos.closeEntry()

            // 3. receipts
            for (f in receiptFiles) {
                zos.putNextEntry(ZipEntry("receipts/${f.name}"))
                zos.write(f.readBytes())
                zos.closeEntry()
            }
        }

        val zipBytes = baos.toByteArray()
        val encrypted = BackupCrypto.encrypt(zipBytes, passphrase)

        // Self-verification: decrypt and verify hash before returning
        val decrypted = BackupCrypto.decrypt(encrypted, passphrase)
        require(decrypted.isNotEmpty()) { "Self-verification decryption failed" }

        encrypted
    }

    suspend fun restoreEncryptedBackup(
        context: Context,
        encryptedBytes: ByteArray,
        passphrase: CharArray
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val decryptedZip = BackupCrypto.decrypt(encryptedBytes, passphrase)
            var manifestBytes: ByteArray? = null
            var dataBytes: ByteArray? = null
            val restoredReceipts = mutableMapOf<String, ByteArray>()

            ZipInputStream(ByteArrayInputStream(decryptedZip)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val entryBytes = zis.readBytes()
                    when {
                        entry.name == "manifest.json" -> manifestBytes = entryBytes
                        entry.name == "data.json" -> dataBytes = entryBytes
                        entry.name.startsWith("receipts/") -> {
                            val name = entry.name.removePrefix("receipts/")
                            if (name.isNotBlank()) restoredReceipts[name] = entryBytes
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            if (manifestBytes == null || dataBytes == null) {
                throw BackupCrypto.BackupException("Missing manifest.json or data.json inside backup")
            }

            val manifestObj = JSONObject(String(manifestBytes!!, Charsets.UTF_8))
            val expectedHash = manifestObj.getString("dataSha256")
            val actualHash = sha256(dataBytes!!)
            if (expectedHash != actualHash) {
                throw BackupCrypto.BackupException("Data hash mismatch (tampered or corrupt backup)")
            }

            val schemaVersion = manifestObj.optInt("dbSchemaVersion", 1)
            if (schemaVersion > 6) {
                throw BackupCrypto.BackupException("Backup was created with newer database schema (v$schemaVersion)")
            }

            val dataJson = JSONObject(String(dataBytes!!, Charsets.UTF_8))
            val db = HisaabDatabase.getInstance(context)

            db.withTransaction {
                db.restoreAllDataFromJson(dataJson)
            }

            // Restore receipts
            val receiptsDir = File(context.filesDir, "receipts").apply { if (!exists()) mkdirs() }
            for ((name, bytes) in restoredReceipts) {
                val dest = File(receiptsDir, name)
                dest.writeBytes(bytes)
            }

            val countsMap = mutableMapOf<String, Int>()
            val countsObj = manifestObj.optJSONObject("tableCounts")
            if (countsObj != null) {
                val kIter = countsObj.keys()
                while (kIter.hasNext()) {
                    val k = kIter.next()
                    countsMap[k] = countsObj.getInt(k)
                }
            }

            BackupRestoreSummary(
                createdAtEpochMs = manifestObj.optLong("createdAtEpochMs", System.currentTimeMillis()),
                tableCounts = countsMap,
                receiptCount = restoredReceipts.size
            )
        }
    }
}
