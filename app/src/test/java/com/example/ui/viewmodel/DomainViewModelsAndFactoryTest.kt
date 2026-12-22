package com.example.ui.viewmodel

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.SettingsStore
import com.example.widget.WidgetThemeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DomainViewModelsAndFactoryTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeSettingsStore(
        initial: Map<String, String> = emptyMap()
    ) : SettingsStore {
        private val backing = MutableStateFlow(initial)

        override fun observe(prefix: String): Flow<Map<String, String>> =
            backing.map { map -> map.filterKeys { it.startsWith(prefix) } }

        override suspend fun getAll(prefix: String): Map<String, String> =
            backing.value.filterKeys { it.startsWith(prefix) }

        override suspend fun putAll(values: Map<String, String>) {
            backing.value = backing.value + values
        }

        override suspend fun remove(keys: Collection<String>) {
            backing.value = backing.value - keys.toSet()
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun widgetsViewModel_loadsAndPersistsSettingsThroughStore() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeStore = FakeSettingsStore(
            mapOf(
                "widget.showAmounts" to "true",
                "widget.themeStyle" to WidgetThemeStyle.AMOLED.name,
                "finance.reminder.time" to "08:30"
            )
        )
        val vm = WidgetsViewModel(app, fakeStore)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.showAmounts)
        assertEquals(WidgetThemeStyle.AMOLED, vm.uiState.value.themeStyle)
        assertEquals("08:30", vm.uiState.value.dailyReminderTime)

        vm.setShowAmounts(false)
        vm.setCompactMode(true)
        vm.setDailyReminderTime(19, 45)
        advanceUntilIdle()

        val persistedWidget = fakeStore.getAll("widget.")
        val persistedReminder = fakeStore.getAll("finance.reminder.")
        assertEquals("false", persistedWidget["widget.showAmounts"])
        assertEquals("true", persistedWidget["widget.compactMode"])
        assertEquals("19:45", persistedReminder["finance.reminder.time"])
    }

    @Test
    fun hisaabViewModelFactory_createsAllDomainViewModels() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val factory = HisaabViewModelFactory(app)

        assertNotNull(factory.create(HisaabViewModel::class.java))
        assertNotNull(factory.create(HomeViewModel::class.java))
        assertNotNull(factory.create(TransactionsViewModel::class.java))
        assertNotNull(factory.create(KarzViewModel::class.java))
        assertNotNull(factory.create(KametiViewModel::class.java))
        assertNotNull(factory.create(ZakatViewModel::class.java))
        assertNotNull(factory.create(GoalsViewModel::class.java))
        assertNotNull(factory.create(PreferencesViewModel::class.java))
        assertNotNull(factory.create(WidgetsViewModel::class.java))
    }
}
