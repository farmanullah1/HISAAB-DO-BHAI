package com.example.core.backup

import android.content.Context
import com.example.data.database.HisaabDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class BackupVerificationReport(
    val isEncrypted: Boolean,
    val schemaVersion: Int,
    val tableCounts: Map<String, Int>,
    val receiptCount: Int,
    val missingOptionalTables: List<String>,
    val unexpectedTopLevelKeys: List<String>,
    val existingAccountsCount: Int,
    val existingTransactionsCount: Int,
    val createdAtEpochMs: Long? = null,
    val warnings: List<String> = emptyList()
) {
    val totalIncomingRows: Int
        get() = tableCounts.values.sum()
}

object BackupDryRunInspector {

    suspend fun inspectJsonString(
        context: Context,
        jsonString: String
    ): Result<BackupVerificationReport> = withContext(Dispatchers.IO) {
        runCatching {
            val root = runCatching { JSONObject(jsonString) }.getOrElse {
                throw BackupCrypto.BackupException("Malformed JSON backup content")
            }
            inspectValidatedJson(
                context = context,
                root = root,
                isEncrypted = false,
                receiptCount = root.optJSONArray("receiptAttachments")?.length() ?: 0,
                createdAtEpochMs = root.optLong("exportedAtEpochMs").takeIf { root.has("exportedAtEpochMs") && it > 0L }
            )
        }
    }

    suspend fun inspectValidatedJson(
        context: Context,
        root: JSONObject,
        isEncrypted: Boolean,
        receiptCount: Int,
        createdAtEpochMs: Long?
    ): BackupVerificationReport = withContext(Dispatchers.IO) {
        BackupJsonValidator.validate(root)
        val schemaVersion = root.optInt("schemaVersion", 11)

        val tableCounts = linkedMapOf<String, Int>()
        val missingOptionalTables = mutableListOf<String>()
        val allAllowlistedTables = listOf("accounts", "categories") + BackupJsonValidator.OPTIONAL_TABLES
        for (tableKey in allAllowlistedTables) {
            val arr = root.optJSONArray(tableKey)
            if (arr != null) {
                tableCounts[tableKey] = arr.length()
            } else if (tableKey in BackupJsonValidator.OPTIONAL_TABLES) {
                missingOptionalTables += tableKey
            }
        }

        val unexpectedTopLevelKeys = mutableListOf<String>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key !in BackupJsonValidator.ALLOWED_TOP_LEVEL_KEYS) {
                unexpectedTopLevelKeys += key
            }
        }

        val dao = HisaabDatabase.getInstance(context).dao()
        val existingAccountsCount = dao.getAccountsCount()
        val existingTransactionsCount = dao.getTransactionsCount()

        val warnings = mutableListOf<String>()
        if (existingAccountsCount > 0 || existingTransactionsCount > 0) {
            warnings += "Restoring will replace $existingAccountsCount local account(s) and $existingTransactionsCount transaction(s)."
        }
        if (schemaVersion < 11) {
            warnings += "Backup uses schema v$schemaVersion and will be upgraded cleanly to v11 defaults on restore."
        }
        if (unexpectedTopLevelKeys.isNotEmpty()) {
            warnings += "Unexpected backup key(s) will be ignored: ${unexpectedTopLevelKeys.joinToString(", ")}."
        }
        if (!isEncrypted) {
            val receiptRecords = tableCounts["receiptAttachments"] ?: 0
            if (receiptRecords > 0) {
                warnings += "Plain JSON restore preserves metadata only; $receiptRecords receipt photo file(s) require an encrypted .hisaab archive."
            }
        }

        BackupVerificationReport(
            isEncrypted = isEncrypted,
            schemaVersion = schemaVersion,
            tableCounts = tableCounts,
            receiptCount = receiptCount,
            missingOptionalTables = missingOptionalTables,
            unexpectedTopLevelKeys = unexpectedTopLevelKeys,
            existingAccountsCount = existingAccountsCount,
            existingTransactionsCount = existingTransactionsCount,
            createdAtEpochMs = createdAtEpochMs,
            warnings = warnings
        )
    }
}
