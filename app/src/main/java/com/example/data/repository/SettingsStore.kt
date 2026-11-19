package com.example.data.repository

import com.example.data.database.SettingDao
import com.example.data.model.AppSettingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

interface SettingsStore {
    fun observe(prefix: String): Flow<Map<String, String>>
    suspend fun getAll(prefix: String): Map<String, String>
    suspend fun putAll(values: Map<String, String>)
    suspend fun remove(keys: Collection<String>)
}

class RoomSettingsStore(private val dao: SettingDao) : SettingsStore {
    override fun observe(prefix: String): Flow<Map<String, String>> =
        dao.observe(prefix)
            .map { rows -> rows.associate { it.key to it.value } }
            .distinctUntilChanged()

    override suspend fun getAll(prefix: String): Map<String, String> =
        dao.getAll(prefix).associate { it.key to it.value }

    override suspend fun putAll(values: Map<String, String>) =
        dao.putAll(values.map { AppSettingEntity(it.key, it.value) })

    override suspend fun remove(keys: Collection<String>) =
        dao.remove(keys.toList())
}
