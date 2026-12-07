package com.example.ui.prayer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.prayer.EventKind
import com.example.core.prayer.HijriFormatter
import com.example.core.prayer.Prayer
import com.example.core.prayer.PrayerCalculator
import com.example.core.prayer.PrayerEngine
import com.example.core.prayer.PrayerSettings
import com.example.core.prayer.PrayerSnapshot
import com.example.core.prayer.SalahTrackerEngine
import com.example.core.prayer.SalahTrackerSummary
import com.example.data.database.HisaabDatabase
import com.example.data.model.MosqueEntity
import com.example.data.model.MosqueJamaatEntity
import com.example.data.model.toInfo
import com.example.data.model.toRule
import com.example.data.repository.PrayerRepository
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PrayerScreenData(
    val snapshot: PrayerSnapshot?,
    val settings: PrayerSettings,
    val mosques: List<MosqueEntity>,
    val rules: List<MosqueJamaatEntity>,
    val todayGregorian: String,
    val todayHijri: String,
    val timeFormatMode: TimeFormatMode,
    val nextEventUi: NextEventUi?,
    val calculatedStartsToday: Map<com.example.core.prayer.Prayer, Int>,
    val salahSummary: SalahTrackerSummary = SalahTrackerEngine.buildSummary(emptyMap())
)

class PrayerViewModel(
    application: Application,
    private val repository: PrayerRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        PrayerRepository(
            application,
            HisaabDatabase.getInstance(application)
        )
    )

    private val minuteTicker: Flow<LocalDateTime> = flow {
        while (true) {
            val now = LocalDateTime.now()
            emit(now)
            val msUntilNextMinute = ((60 - now.second) * 1000 - (now.nano / 1_000_000)).coerceAtLeast(1000)
            delay(msUntilNextMinute.toLong())
        }
    }

    val state: StateFlow<UiState<PrayerScreenData>> = combine(
        repository.observeSettings(),
        repository.observeMosques(),
        repository.observeRules(),
        repository.observeSalahLogs(),
        minuteTicker
    ) { settings, mosques, rules, salahLogs, now ->
        val zone = ZoneId.systemDefault()
        val today = now.toLocalDate()
        val config = settings.toConfig()
        val timeFormat = TimeFormatMode.fromString(settings.timeFormat)
        val context = application.applicationContext
        val salahSummary = SalahTrackerEngine.buildSummary(salahLogs, today)

        val gregFmt = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())
        val todayGreg = today.format(gregFmt)
        val todayHijri = HijriFormatter.format(today, settings.hijriOffsetDays)

        val result: UiState<PrayerScreenData> = if (config == null) {
            UiState.Content(
                PrayerScreenData(
                    snapshot = null,
                    settings = settings,
                    mosques = mosques,
                    rules = rules,
                    todayGregorian = todayGreg,
                    todayHijri = todayHijri,
                    timeFormatMode = timeFormat,
                    nextEventUi = null,
                    calculatedStartsToday = emptyMap(),
                    salahSummary = salahSummary
                )
            )
        } else {
            val mosqueInfos = mosques.map { it.toInfo() }
            val jamaatRules = rules.map { it.toRule() }
            val snapshot = PrayerEngine.build(now, zone, config, mosqueInfos, jamaatRules)

            val calculatedToday = PrayerCalculator.compute(
                today, config.latitude, config.longitude, zone, config.method, config.madhab, config.adjustments
            ).minutes

            val next = snapshot.next
            val nextUi = if (next != null) {
                val nextAt = next.at
                val diffMin = Duration.between(now, nextAt).toMinutes()
                val countdown = when {
                    diffMin <= 0 -> "now"
                    diffMin < 60 -> "in $diffMin min"
                    else -> "in ${diffMin / 60} h ${diffMin % 60} min"
                }
                val timeStr = formatMinute(nextAt.hour * 60 + nextAt.minute, timeFormat, context)

                var primaryLine: String? = null
                if (next.kind == EventKind.START) {
                    val matchingRow = snapshot.rows.firstOrNull { it.prayer == next.prayer }
                    val primaryJ = matchingRow?.jamaats?.firstOrNull { it.isPrimary }
                    if (primaryJ != null) {
                        primaryLine = "Jamaat ${formatMinute(primaryJ.minuteOfDay, timeFormat, context)} · ${primaryJ.mosqueName}"
                    }
                }

                NextEventUi(
                    prayer = next.prayer,
                    kind = next.kind,
                    timeText = timeStr,
                    mosqueName = next.mosque?.mosqueName,
                    countdown = countdown,
                    primaryJamaatLine = primaryLine
                )
            } else null

            UiState.Content(
                PrayerScreenData(
                    snapshot = snapshot,
                    settings = settings,
                    mosques = mosques,
                    rules = rules,
                    todayGregorian = todayGreg,
                    todayHijri = todayHijri,
                    timeFormatMode = timeFormat,
                    nextEventUi = nextUi,
                    calculatedStartsToday = calculatedToday,
                    salahSummary = salahSummary
                )
            )
        }
        result
    }.flowOn(kotlinx.coroutines.Dispatchers.Default).catch { e ->
        if (e is kotlinx.coroutines.CancellationException) throw e
        emit(UiState.Error(e.message ?: "Failed to load prayer data"))
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UiState.Loading
    )

    private val writeErrorHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        if (throwable is kotlinx.coroutines.CancellationException) return@CoroutineExceptionHandler
        android.util.Log.e("PrayerViewModel", "Prayer action failed", throwable)
    }

    fun updateSettings(settings: PrayerSettings) {
        viewModelScope.launch(writeErrorHandler) {
            repository.saveSettings(settings)
            runCatching { com.example.widget.HisaabWidgets.refreshSoon(getApplication()) }
        }
    }

    fun saveMosque(mosque: MosqueEntity, rules: List<MosqueJamaatEntity>) {
        viewModelScope.launch(writeErrorHandler) {
            repository.saveMosqueWithRules(mosque, rules)
        }
    }

    fun setPrimaryMosque(id: Long) {
        viewModelScope.launch(writeErrorHandler) {
            repository.setPrimaryMosque(id)
        }
    }

    fun archiveMosque(id: Long, newPrimaryId: Long? = null) {
        viewModelScope.launch(writeErrorHandler) {
            repository.archiveMosque(id, newPrimaryId)
        }
    }

    fun deleteMosque(id: Long, newPrimaryId: Long? = null) {
        viewModelScope.launch(writeErrorHandler) {
            repository.deleteMosque(id, newPrimaryId)
        }
    }

    fun toggleSalah(prayer: Prayer) {
        viewModelScope.launch(writeErrorHandler) {
            repository.toggleSalah(prayer)
        }
    }
}
