package com.example.core.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class SnapshotCategoryTotal(
    val name: String,
    val spentPaisa: Long
)

data class MonthlySnapshotData(
    val period: String,
    val createdAtEpochMs: Long,
    val transactionCount: Int,
    val incomePaisa: Long,
    val expensePaisa: Long,
    val netPaisa: Long,
    val topCategories: List<SnapshotCategoryTotal>
)

data class SnapshotArchiveEntry(
    val fileName: String,
    val file: File,
    val period: String,
    val createdAtEpochMs: Long,
    val transactionCount: Int,
    val incomePaisa: Long,
    val expensePaisa: Long,
    val netPaisa: Long,
    val sizeBytes: Long
)

/**
 * Local read-only archive for monthly statement snapshots saved under
 * `filesDir/exports/snapshots/snapshot_YYYY-MM.json`.
 * Never mutates database records and requires zero network/storage permissions.
 */
object MonthlySnapshotArchive {

    private const val RELATIVE_DIR = "exports/snapshots"
    private val PERIOD_REGEX = Regex("^\\d{4}-\\d{2}$")

    fun directory(filesDir: File): File = File(filesDir, RELATIVE_DIR).apply { mkdirs() }

    fun saveSnapshot(filesDir: File, data: MonthlySnapshotData): SnapshotArchiveEntry {
        val safePeriod = data.period.trim().takeIf { PERIOD_REGEX.matches(it) }
            ?: YearMonth.now().toString()
        val target = File(directory(filesDir), "snapshot_$safePeriod.json")

        val categoriesJson = JSONArray()
        data.topCategories.forEach { cat ->
            categoriesJson.put(
                JSONObject()
                    .put("name", cat.name)
                    .put("spentPaisa", cat.spentPaisa)
            )
        }

        val json = JSONObject()
            .put("format", "hisaab_monthly_snapshot")
            .put("version", 1)
            .put("period", safePeriod)
            .put("createdAtEpochMs", data.createdAtEpochMs)
            .put("transactionCount", data.transactionCount)
            .put("incomePaisa", data.incomePaisa)
            .put("expensePaisa", data.expensePaisa)
            .put("netPaisa", data.netPaisa)
            .put("topCategories", categoriesJson)

        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(json.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(json.toString(2), Charsets.UTF_8)
            tmp.delete()
        }

        return SnapshotArchiveEntry(
            fileName = target.name,
            file = target,
            period = safePeriod,
            createdAtEpochMs = data.createdAtEpochMs,
            transactionCount = data.transactionCount,
            incomePaisa = data.incomePaisa,
            expensePaisa = data.expensePaisa,
            netPaisa = data.netPaisa,
            sizeBytes = target.length()
        )
    }

    fun listSnapshots(filesDir: File): List<SnapshotArchiveEntry> {
        val dir = File(filesDir, RELATIVE_DIR)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles { f -> f.isFile && f.name.startsWith("snapshot_") && f.name.endsWith(".json") }
            .orEmpty()
            .mapNotNull { file -> parseEntry(file) }
            .sortedByDescending { it.period }
    }

    fun deleteSnapshot(filesDir: File, fileName: String): Boolean {
        val safeName = File(fileName).name
        if (!safeName.startsWith("snapshot_") || !safeName.endsWith(".json")) return false
        val target = File(directory(filesDir), safeName)
        return target.exists() && target.delete()
    }

    fun shareSnapshot(context: Context, entry: SnapshotArchiveEntry): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            entry.file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Hisaab Monthly Snapshot ${entry.period}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Monthly Snapshot").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun formatTimestamp(epochMs: Long): String {
        val fmt = DateTimeFormatter.ofPattern("d MMM yyyy")
        return runCatching {
            Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate().format(fmt)
        }.getOrDefault("")
    }

    private fun parseEntry(file: File): SnapshotArchiveEntry? = runCatching {
        val obj = JSONObject(file.readText(Charsets.UTF_8))
        val fallbackPeriod = file.name.removePrefix("snapshot_").removeSuffix(".json")
        SnapshotArchiveEntry(
            fileName = file.name,
            file = file,
            period = obj.optString("period", fallbackPeriod),
            createdAtEpochMs = obj.optLong("createdAtEpochMs", file.lastModified()),
            transactionCount = obj.optInt("transactionCount", 0),
            incomePaisa = obj.optLong("incomePaisa", 0L),
            expensePaisa = obj.optLong("expensePaisa", 0L),
            netPaisa = obj.optLong("netPaisa", 0L),
            sizeBytes = file.length()
        )
    }.getOrNull()
}
