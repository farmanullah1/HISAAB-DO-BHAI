package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.database.HisaabDatabase
import com.example.data.repository.HisaabRepository
import com.example.data.repository.RoomSettingsStore

class HisaabViewModelFactory(
    private val application: Application
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val repository = HisaabRepository.getInstance(application)
        return when {
            modelClass.isAssignableFrom(HisaabViewModel::class.java) -> HisaabViewModel(application) as T
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(application, repository) as T
            modelClass.isAssignableFrom(TransactionsViewModel::class.java) -> TransactionsViewModel(application, repository) as T
            modelClass.isAssignableFrom(KarzViewModel::class.java) -> KarzViewModel(application, repository) as T
            modelClass.isAssignableFrom(KametiViewModel::class.java) -> KametiViewModel(application, repository) as T
            modelClass.isAssignableFrom(ZakatViewModel::class.java) -> ZakatViewModel(application, repository) as T
            modelClass.isAssignableFrom(GoalsViewModel::class.java) -> GoalsViewModel(application, repository) as T
            modelClass.isAssignableFrom(PreferencesViewModel::class.java) -> PreferencesViewModel(application, repository) as T
            modelClass.isAssignableFrom(WidgetsViewModel::class.java) -> WidgetsViewModel(
                application = application,
                settingsStore = RoomSettingsStore(HisaabDatabase.getInstance(application).settingDao())
            ) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
