package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.core.prayer.Prayer
import com.example.core.prayer.PrayerSettings
import com.example.core.prayer.SalahTrackerEngine
import com.example.core.prayer.android.PrayerAlarmReceiver
import com.example.core.prayer.android.PrayerRescheduleWorker
import com.example.data.database.HisaabDatabase
import com.example.data.model.MosqueEntity
import com.example.data.model.MosqueJamaatEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class PrayerRepository(
    private val context: Context,
    private val db: HisaabDatabase,
    private val settingsStore: SettingsStore = RoomSettingsStore(db.settingDao())
) {
    private val prayerDao = db.prayerDao()

    fun observeSettings(): Flow<PrayerSettings> =
        settingsStore.observe("prayer.").map { PrayerSettings.fromMap(it) }

    suspend fun getSettings(): PrayerSettings =
        PrayerSettings.fromMap(settingsStore.getAll("prayer."))

    suspend fun saveSettings(settings: PrayerSettings) {
        settingsStore.putAll(settings.toMap())
        enqueueReschedule()
    }

    fun observeSalahLogs(): Flow<Map<String, String>> =
        settingsStore.observe(SalahTrackerEngine.KEY_PREFIX)

    suspend fun toggleSalah(prayer: Prayer, date: LocalDate = LocalDate.now()) {
        val key = SalahTrackerEngine.keyForDate(date)
        val current = settingsStore.getAll(key)[key]
        val updated = SalahTrackerEngine.toggle(current, prayer)
        settingsStore.putAll(mapOf(key to updated))
    }

    fun observeMosques(): Flow<List<MosqueEntity>> = prayerDao.observeMosques()

    fun observeRules(): Flow<List<MosqueJamaatEntity>> = prayerDao.observeRules()

    suspend fun saveMosqueWithRules(
        mosque: MosqueEntity,
        rules: List<MosqueJamaatEntity>
    ): Long = db.withTransaction {
        val count = prayerDao.activeMosqueCount()
        val shouldBePrimary = mosque.isPrimary || count == 0

        if (shouldBePrimary) {
            prayerDao.clearPrimary()
        }

        val mosqueToSave = mosque.copy(
            isPrimary = shouldBePrimary,
            updatedAtEpochMs = System.currentTimeMillis()
        )

        val mosqueId = if (mosqueToSave.id == 0L) {
            prayerDao.insertMosque(mosqueToSave)
        } else {
            prayerDao.updateMosque(mosqueToSave)
            mosqueToSave.id
        }

        for (rule in rules) {
            val r = rule.copy(mosqueId = mosqueId)
            prayerDao.upsertRule(r)
        }

        enqueueReschedule()
        mosqueId
    }

    suspend fun setPrimaryMosque(id: Long) = db.withTransaction {
        prayerDao.clearPrimary()
        val all = prayerDao.allMosquesOnce()
        val target = all.firstOrNull { it.id == id }
        if (target != null) {
            prayerDao.updateMosque(target.copy(isPrimary = true, updatedAtEpochMs = System.currentTimeMillis()))
        }
        enqueueReschedule()
    }

    suspend fun archiveMosque(id: Long, newPrimaryId: Long? = null) = db.withTransaction {
        val all = prayerDao.allMosquesOnce()
        val target = all.firstOrNull { it.id == id } ?: return@withTransaction
        val wasPrimary = target.isPrimary
        prayerDao.updateMosque(target.copy(archived = true, isPrimary = false, updatedAtEpochMs = System.currentTimeMillis()))

        if (wasPrimary && newPrimaryId != null) {
            val newP = all.firstOrNull { it.id == newPrimaryId && !it.archived }
            if (newP != null) {
                prayerDao.updateMosque(newP.copy(isPrimary = true, updatedAtEpochMs = System.currentTimeMillis()))
            }
        }
        enqueueReschedule()
    }

    suspend fun deleteMosque(id: Long, newPrimaryId: Long? = null) = db.withTransaction {
        val all = prayerDao.allMosquesOnce()
        val target = all.firstOrNull { it.id == id } ?: return@withTransaction
        val wasPrimary = target.isPrimary
        prayerDao.deleteMosque(id)

        if (wasPrimary && newPrimaryId != null) {
            val newP = all.firstOrNull { it.id == newPrimaryId && !it.archived }
            if (newP != null) {
                prayerDao.updateMosque(newP.copy(isPrimary = true, updatedAtEpochMs = System.currentTimeMillis()))
            }
        }
        enqueueReschedule()
    }

    private fun enqueueReschedule() {
        runCatching {
            val req = OneTimeWorkRequestBuilder<PrayerRescheduleWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                PrayerAlarmReceiver.WORK_NAME_RESCHEDULE,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }
}
