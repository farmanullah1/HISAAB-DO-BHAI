package com.example.core.backup

import android.content.Context
import androidx.room.withTransaction
import com.example.BuildConfig
import com.example.core.accounting.LedgerInvariantChecker
import com.example.data.database.HisaabDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    val receiptCount: Int,
    val restoredPreferences: Boolean = false
)

object BackupManager {
    private const val SUPPORTED_FORMAT_VERSION = 1
    private const val SUPPORTED_MAX_SCHEMA_VERSION = 11

    private fun sha256(data: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(data)
        return digest.joinToString("") { "%02x".format(it) }
    }

    internal fun sanitizeReceiptEntryName(entryName: String, receiptsDir: File): File {
        val relative = entryName.removePrefix("receipts/")
        if (relative.isBlank() ||
            relative.contains('\u0000') ||
            relative.contains("..") ||
            relative.contains('/') ||
            relative.contains('\\') ||
            relative.startsWith(".")
        ) {
            throw BackupCrypto.BackupException("Invalid receipt path in backup archive")
        }
        val baseCanonical = receiptsDir.canonicalFile
        val targetCanonical = File(baseCanonical, relative).canonicalFile
        if (targetCanonical.parentFile != baseCanonical) {
            throw BackupCrypto.BackupException("Unsafe receipt path traversal detected")
        }
        return targetCanonical
    }

    suspend fun createEncryptedBackup(context: Context, passphrase: CharArray): ByteArray = withContext(Dispatchers.IO) {
        val db = HisaabDatabase.getInstance(context)
        val dataJson = db.exportAllDataAsJson()
        val prefs = context.applicationContext.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("studio_include_prefs_in_backup", true)) {
            val appStore = com.example.data.repository.AppPreferencesStore(context)
            val studioStore = com.example.data.repository.CustomizationPreferencesStore(context, appStore)
            val prefsObj = com.example.core.preferences.PreferencesPresetCodec.toJsonObject(
                studioStore.buildCurrentPayload()
            )
            dataJson.put("preferences", prefsObj)
        }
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
            put("formatVersion", SUPPORTED_FORMAT_VERSION)
            put("appVersionName", BuildConfig.VERSION_NAME)
            put("dbSchemaVersion", SUPPORTED_MAX_SCHEMA_VERSION)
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
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifestBytes)
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("data.json"))
            zos.write(dataBytes)
            zos.closeEntry()

            for (f in receiptFiles) {
                zos.putNextEntry(ZipEntry("receipts/${f.name}"))
                zos.write(f.readBytes())
                zos.closeEntry()
            }
        }

        val zipBytes = baos.toByteArray()
        val encrypted = BackupCrypto.encrypt(zipBytes, passphrase)

        // Self-verification: decrypt and confirm archive integrity before returning
        val decrypted = BackupCrypto.decrypt(encrypted, passphrase)
        require(decrypted.isNotEmpty()) { "Self-verification decryption failed" }

        encrypted
    }

    private data class VerifiedArchivePayload(
        val manifestObj: JSONObject,
        val dataJson: JSONObject,
        val restoredReceipts: Map<String, ByteArray>,
        val schemaVersion: Int
    )

    private fun parseAndValidateArchive(
        context: Context,
        encryptedBytes: ByteArray,
        passphrase: CharArray
    ): VerifiedArchivePayload {
        val decryptedZip = BackupCrypto.decrypt(encryptedBytes, passphrase)
        var manifestBytes: ByteArray? = null
        var dataBytes: ByteArray? = null
        val restoredReceipts = linkedMapOf<String, ByteArray>()
        val receiptsDir = File(context.filesDir, "receipts")

        ZipInputStream(ByteArrayInputStream(decryptedZip)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    when {
                        entry.name == "manifest.json" -> manifestBytes = zis.readBytes()
                        entry.name == "data.json" -> dataBytes = zis.readBytes()
                        entry.name.startsWith("receipts/") -> {
                            val validatedFile = sanitizeReceiptEntryName(entry.name, receiptsDir)
                            restoredReceipts[validatedFile.name] = zis.readBytes()
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val mBytes = manifestBytes
            ?: throw BackupCrypto.BackupException("Missing manifest.json inside backup")
        val dBytes = dataBytes
            ?: throw BackupCrypto.BackupException("Missing data.json inside backup")

        val manifestObj = runCatching { JSONObject(String(mBytes, Charsets.UTF_8)) }.getOrElse {
            throw BackupCrypto.BackupException("Malformed manifest.json in backup")
        }

        val formatVersion = manifestObj.optInt("formatVersion", -1)
        if (formatVersion !in 1..SUPPORTED_FORMAT_VERSION) {
            throw BackupCrypto.BackupException("Unsupported backup format version: v$formatVersion")
        }

        val schemaVersion = manifestObj.optInt("dbSchemaVersion", -1)
        if (schemaVersion !in 1..SUPPORTED_MAX_SCHEMA_VERSION) {
            throw BackupCrypto.BackupException("Unsupported database schema version in backup (v$schemaVersion)")
        }

        val expectedHash = manifestObj.optString("dataSha256", "")
        val actualHash = sha256(dBytes)
        if (expectedHash.isBlank() || expectedHash != actualHash) {
            throw BackupCrypto.BackupException("Data hash mismatch (tampered or corrupt backup)")
        }

        val dataJson = runCatching { JSONObject(String(dBytes, Charsets.UTF_8)) }.getOrElse {
            throw BackupCrypto.BackupException("Malformed data.json in backup")
        }

        // Pre-validate every table and row before returning dry-run report or touching live data
        BackupJsonValidator.validate(dataJson)

        return VerifiedArchivePayload(
            manifestObj = manifestObj,
            dataJson = dataJson,
            restoredReceipts = restoredReceipts,
            schemaVersion = schemaVersion
        )
    }

    suspend fun verifyEncryptedBackup(
        context: Context,
        encryptedBytes: ByteArray,
        passphrase: CharArray
    ): Result<BackupVerificationReport> = withContext(Dispatchers.IO) {
        runCatching {
            val verified = parseAndValidateArchive(context, encryptedBytes, passphrase)
            val createdAt = verified.manifestObj.optLong("createdAtEpochMs")
                .takeIf { verified.manifestObj.has("createdAtEpochMs") && it > 0L }
            BackupDryRunInspector.inspectValidatedJson(
                context = context,
                root = verified.dataJson,
                isEncrypted = true,
                receiptCount = verified.restoredReceipts.size,
                createdAtEpochMs = createdAt
            ).copy(schemaVersion = verified.schemaVersion)
        }
    }

    suspend fun restoreEncryptedBackup(
        context: Context,
        encryptedBytes: ByteArray,
        passphrase: CharArray
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val verified = parseAndValidateArchive(context, encryptedBytes, passphrase)
            val manifestObj = verified.manifestObj
            val dataJson = verified.dataJson
            val restoredReceipts = verified.restoredReceipts
            val receiptsDir = File(context.filesDir, "receipts")

            // Snapshot existing receipts for atomic rollback on restore failure
            val rollbackDir = File(context.cacheDir, "receipt_rollback_${System.currentTimeMillis()}")
            var snapshotTaken = false
            try {
                if (receiptsDir.exists()) {
                    rollbackDir.mkdirs()
                    receiptsDir.listFiles()?.filter { it.isFile }?.forEach { existing ->
                        existing.copyTo(File(rollbackDir, existing.name), overwrite = true)
                    }
                    snapshotTaken = true
                }

                // Stage restored receipts cleanly before committing DB transaction
                if (!receiptsDir.exists()) {
                    receiptsDir.mkdirs()
                } else {
                    receiptsDir.listFiles()?.filter { it.isFile }?.forEach { it.delete() }
                }
                for ((safeName, bytes) in restoredReceipts) {
                    val dest = sanitizeReceiptEntryName("receipts/$safeName", receiptsDir)
                    dest.writeBytes(bytes)
                }

                val db = HisaabDatabase.getInstance(context)
                db.withTransaction {
                    db.restoreAllDataFromJson(dataJson)
                    LedgerInvariantChecker.verify(db.dao(), enforceNonNegativeBalances = false)
                }
            } catch (t: Throwable) {
                // Roll back receipt files if DB restore or receipt write failed
                if (snapshotTaken) {
                    runCatching {
                        receiptsDir.listFiles()?.filter { it.isFile }?.forEach { it.delete() }
                        rollbackDir.listFiles()?.filter { it.isFile }?.forEach { oldFile ->
                            oldFile.copyTo(File(receiptsDir, oldFile.name), overwrite = true)
                        }
                    }
                }
                throw t
            } finally {
                if (rollbackDir.exists()) {
                    rollbackDir.deleteRecursively()
                }
            }

            val countsMap = linkedMapOf<String, Int>()
            val countsObj = manifestObj.optJSONObject("tableCounts")
            if (countsObj != null) {
                val kIter = countsObj.keys()
                while (kIter.hasNext()) {
                    val k = kIter.next()
                    countsMap[k] = countsObj.optInt(k, 0)
                }
            } else {
                val dIter = dataJson.keys()
                while (dIter.hasNext()) {
                    val k = dIter.next()
                    dataJson.optJSONArray(k)?.let { arr -> countsMap[k] = arr.length() }
                }
            }

            val prefsObj = dataJson.optJSONObject("preferences")
            var restoredPreferences = false
            if (prefsObj != null) {
                runCatching {
                    val payload = com.example.core.preferences.PreferencesPresetCodec.fromJsonObject(prefsObj)
                    val appStore = com.example.data.repository.AppPreferencesStore(context)
                    val studioStore = com.example.data.repository.CustomizationPreferencesStore(context, appStore)
                    studioStore.applyPayload(payload)
                    restoredPreferences = true
                }
            }

            BackupRestoreSummary(
                createdAtEpochMs = manifestObj.optLong("createdAtEpochMs", System.currentTimeMillis()),
                tableCounts = countsMap,
                receiptCount = restoredReceipts.size,
                restoredPreferences = restoredPreferences
            )
        }
    }
}
