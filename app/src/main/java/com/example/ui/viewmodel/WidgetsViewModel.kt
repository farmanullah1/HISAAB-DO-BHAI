package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.finance.android.FinanceReminderScheduler
import com.example.data.database.HisaabDatabase
import com.example.data.repository.RoomSettingsStore
import com.example.data.repository.SettingsStore
import com.example.widget.HisaabWidgets
import com.example.widget.WidgetThemeStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class WidgetsSettingsUiState(
    val showAmounts: Boolean = false,
    val showDueNames: Boolean = false,
    val showNeedNames: Boolean = true,
    val themeStyle: WidgetThemeStyle = WidgetThemeStyle.AUTO,
    val showHijri: Boolean = true,
    val compactMode: Boolean = false,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderTime: String = "09:00",
    val reminderShowDetails: Boolean = false
)

class WidgetsViewModel(
    application: Application,
    private val settingsStore: SettingsStore = RoomSettingsStore(
        HisaabDatabase.getInstance(application).settingDao()
    )
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        settingsStore = RoomSettingsStore(HisaabDatabase.getInstance(application).settingDao())
    )

    private val _uiState = MutableStateFlow(WidgetsSettingsUiState())
    val uiState: StateFlow<WidgetsSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val widgetSettings = settingsStore.getAll("widget.")
                val reminderSettings = settingsStore.getAll("finance.reminder.")
                _uiState.value = WidgetsSettingsUiState(
                    showAmounts = widgetSettings["widget.showAmounts"] == "true",
                    showDueNames = widgetSettings["widget.showDueNames"] == "true",
                    showNeedNames = widgetSettings["widget.showNeedNames"] != "false",
                    themeStyle = WidgetThemeStyle.fromString(widgetSettings["widget.themeStyle"]),
                    showHijri = widgetSettings["widget.showHijri"] != "false",
                    compactMode = widgetSettings["widget.compactMode"] == "true",
                    dailyReminderEnabled = reminderSettings["finance.reminder.enabled"] == "true",
                    dailyReminderTime = reminderSettings["finance.reminder.time"] ?: "09:00",
                    reminderShowDetails = reminderSettings["finance.reminder.showDetails"] == "true"
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep safe privacy-first defaults
            }
        }
    }

    fun setThemeStyle(style: WidgetThemeStyle) {
        _uiState.update { it.copy(themeStyle = style) }
        persistWidgetSetting("widget.themeStyle", style.name)
    }

    fun setShowHijri(enabled: Boolean) {
        _uiState.update { it.copy(showHijri = enabled) }
        persistWidgetSetting("widget.showHijri", enabled.toString())
    }

    fun setCompactMode(enabled: Boolean) {
        _uiState.update { it.copy(compactMode = enabled) }
        persistWidgetSetting("widget.compactMode", enabled.toString())
    }

    fun setShowAmounts(enabled: Boolean) {
        _uiState.update { it.copy(showAmounts = enabled) }
        persistWidgetSetting("widget.showAmounts", enabled.toString())
    }

    fun setShowDueNames(enabled: Boolean) {
        _uiState.update { it.copy(showDueNames = enabled) }
        persistWidgetSetting("widget.showDueNames", enabled.toString())
    }

    fun setShowNeedNames(enabled: Boolean) {
        _uiState.update { it.copy(showNeedNames = enabled) }
        persistWidgetSetting("widget.showNeedNames", enabled.toString())
    }

    fun refreshAllWidgetsNow(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            HisaabWidgets.updateAll(getApplication())
            onComplete()
        }
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        val time = _uiState.value.dailyReminderTime
        _uiState.update { it.copy(dailyReminderEnabled = enabled) }
        viewModelScope.launch {
            settingsStore.putAll(mapOf("finance.reminder.enabled" to enabled.toString()))
            val app = getApplication<Application>()
            if (enabled) {
                val (h, m) = parseTime(time)
                FinanceReminderScheduler.scheduleNext(app, h, m)
            } else {
                FinanceReminderScheduler.cancel(app)
            }
        }
    }

    fun setDailyReminderTime(hourOfDay: Int, minute: Int) {
        val formatted = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
        _uiState.update { it.copy(dailyReminderTime = formatted) }
        viewModelScope.launch {
            settingsStore.putAll(mapOf("finance.reminder.time" to formatted))
            if (_uiState.value.dailyReminderEnabled) {
                FinanceReminderScheduler.scheduleNext(getApplication(), hourOfDay, minute)
            }
        }
    }

    fun setReminderShowDetails(enabled: Boolean) {
        _uiState.update { it.copy(reminderShowDetails = enabled) }
        viewModelScope.launch {
            settingsStore.putAll(mapOf("finance.reminder.showDetails" to enabled.toString()))
        }
    }

    private fun persistWidgetSetting(key: String, value: String) {
        viewModelScope.launch {
            settingsStore.putAll(mapOf(key to value))
            HisaabWidgets.refreshSoon(getApplication())
        }
    }

    private fun parseTime(time: String): Pair<Int, Int> {
        val parts = time.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h to m
    }
}
