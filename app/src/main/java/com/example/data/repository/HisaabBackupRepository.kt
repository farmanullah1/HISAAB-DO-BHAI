package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.core.accounting.LedgerInvariantChecker
import com.example.core.backup.BackupDryRunInspector
import com.example.core.backup.BackupJsonValidator
import com.example.core.backup.BackupManager
import com.example.core.backup.BackupRestoreSummary
import com.example.core.backup.BackupVerificationReport
import com.example.core.backup.exportAllDataAsJson
import com.example.core.backup.restoreAllDataFromJson
import com.example.data.database.HisaabDao
import com.example.data.database.HisaabDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

class HisaabBackupRepository(
    context: Context,
    private val dao: HisaabDao,
    private val dbProvider: () -> HisaabDatabase,
    private val onExportPreferences: () -> JSONObject? = { null },
    private val onRestorePreferences: (JSONObject) -> Unit = {},
    private val onPreferencesReloadNeeded: () -> Unit = {},
    private val onBackupExported: () -> Unit
) : BackupRepository {

    private val appContext = context.applicationContext

    override suspend fun exportDataAsJsonFile(): File = withContext(Dispatchers.IO) {
        val root = dbProvider().exportAllDataAsJson()
        onExportPreferences()?.let { prefsObj ->
            root.put("preferences", prefsObj)
        }
        val exportDir = File(appContext.filesDir, "exports").apply { mkdirs() }
        val exportFile = File(exportDir, "hisaab_backup_${System.currentTimeMillis()}.json")
        exportFile.writeText(root.toString(2))
        onBackupExported()
        exportFile
    }

    override suspend fun restoreDataFromJson(jsonString: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonString)
            BackupJsonValidator.validate(root)
            val db = dbProvider()
            db.withTransaction {
                db.restoreAllDataFromJson(root)
                LedgerInvariantChecker.verify(dao, enforceNonNegativeBalances = false)
            }
            var prefsNote = ""
            root.optJSONObject("preferences")?.let { prefsObj ->
                runCatching {
                    onRestorePreferences(prefsObj)
                    prefsNote = " (preferences restored)"
                }
            }
            val accountsCount = root.optJSONArray("accounts")?.length() ?: 0
            val categoriesCount = root.optJSONArray("categories")?.length() ?: 0
            val txCount = root.optJSONArray("transactions")?.length() ?: 0
            val needsCount = root.optJSONArray("needs")?.length() ?: 0
            val debtsCount = root.optJSONArray("debts")?.length() ?: 0
            val kametiCount = root.optJSONArray("kametis")?.length() ?: 0
            val goalsCount = root.optJSONArray("savingsGoals")?.length() ?: 0
            "Restored $accountsCount accounts, $categoriesCount categories, $txCount transactions, $needsCount needs, $debtsCount debts, $kametiCount kametis, and $goalsCount goals.$prefsNote"
        }
    }

    override suspend fun verifyBackupJson(jsonString: String): Result<BackupVerificationReport> =
        BackupDryRunInspector.inspectJsonString(appContext, jsonString)

    override suspend fun verifyEncryptedBackup(
        bytes: ByteArray,
        passphrase: CharArray
    ): Result<BackupVerificationReport> =
        BackupManager.verifyEncryptedBackup(appContext, bytes, passphrase)

    override suspend fun createEncryptedBackup(passphrase: CharArray): ByteArray =
        BackupManager.createEncryptedBackup(appContext, passphrase).also {
            onBackupExported()
        }

    override suspend fun restoreEncryptedBackup(
        bytes: ByteArray,
        passphrase: CharArray
    ): Result<BackupRestoreSummary> =
        BackupManager.restoreEncryptedBackup(appContext, bytes, passphrase).also { result ->
            if (result.getOrNull()?.restoredPreferences == true) {
                onPreferencesReloadNeeded()
            }
        }
}
