package com.example.ui.prayer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.prayer.Prayer
import com.example.data.model.MosqueEntity
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.LocalHaptics
import com.example.ui.prayer.components.DateAndCityBlock
import com.example.ui.prayer.components.FastingWindowCard
import com.example.ui.prayer.components.FooterSection
import com.example.ui.prayer.components.MosquesSection
import com.example.ui.prayer.components.SalahTrackerCard
import com.example.ui.prayer.components.TodayPrayersCard
import com.example.ui.prayer.components.shareDailyTimetable
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Space
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerScreen(
    viewModel: PrayerViewModel,
    onNavigateBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val state by viewModel.state.collectAsStateWithLifecycle()

    var showCityPicker by remember { mutableStateOf(false) }
    var showWeekSheet by remember { mutableStateOf(false) }
    var editingMosque by remember { mutableStateOf<MosqueEntity?>(null) }
    var showAddMosqueSheet by remember { mutableStateOf(false) }
    var preselectedPrayerForMosque by remember { mutableStateOf<Prayer?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                com.example.ui.components.GlassSnackbar(
                    message = data.visuals.message,
                    actionLabel = data.visuals.actionLabel,
                    onAction = { data.performAction() }
                )
            }
        },
        topBar = {
            HisaabTopBar(
                title = stringResource(R.string.prayer_screen_title),
                subtitle = "Daily timings & nearby mosques",
                onBack = onNavigateBack,
                actions = {
                    val shareContent = (state as? UiState.Content)?.data
                    val shareSnapshot = shareContent?.snapshot
                    if (shareContent != null && shareSnapshot != null) {
                        IconButton(
                            onClick = {
                                shareDailyTimetable(
                                    context = context,
                                    data = shareContent,
                                    rows = shareSnapshot.rows,
                                    onFailure = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                )
                            },
                            modifier = Modifier.testTag("prayer_share_timetable_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share daily prayer timetable",
                                tint = HisaabTheme.colors.ink
                            )
                        }
                    }
                    IconButton(onClick = { showWeekSheet = true }) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = stringResource(R.string.week_timetable_title),
                            tint = HisaabTheme.colors.ink
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.prayer_settings_title),
                            tint = HisaabTheme.colors.ink
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val s = state) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = HisaabTheme.colors.primary)
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = s.reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = HisaabTheme.colors.danger
                        )
                    }
                }
                is UiState.Empty, is UiState.Content -> {
                    val data = (s as? UiState.Content)?.data
                    if (data == null) return@Box

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp)
                            .padding(horizontal = Space.m),
                        contentPadding = PaddingValues(vertical = Space.m),
                        verticalArrangement = Arrangement.spacedBy(Space.m)
                    ) {
                        item {
                            DateAndCityBlock(
                                gregorian = data.todayGregorian,
                                hijri = data.todayHijri,
                                cityName = data.settings.cityName.ifBlank { "Choose City" },
                                onPickCity = { showCityPicker = true }
                            )
                        }

                        item {
                            NextPrayerCard(
                                ui = data.nextEventUi,
                                onSetup = { showCityPicker = true },
                                onOpen = { /* Already on prayer screen */ },
                                onAddMosqueTime = { prayer ->
                                    preselectedPrayerForMosque = prayer
                                    showAddMosqueSheet = true
                                }
                            )
                        }

                        if (data.snapshot != null) {
                            item {
                                FastingWindowCard(
                                    rows = data.snapshot.rows,
                                    timeFormatMode = data.timeFormatMode,
                                    onShareTimetable = {
                                        shareDailyTimetable(
                                            context = context,
                                            data = data,
                                            rows = data.snapshot.rows,
                                            onFailure = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                                        )
                                    }
                                )
                            }
                        }

                        item(key = "salah_tracker") {
                            SalahTrackerCard(
                                summary = data.salahSummary,
                                onToggleSalah = { prayer ->
                                    viewModel.toggleSalah(prayer)
                                    haptics?.confirm()
                                }
                            )
                        }

                        if (data.snapshot != null) {
                            item {
                                TodayPrayersCard(
                                    rows = data.snapshot.rows,
                                    timeFormatMode = data.timeFormatMode,
                                    onAddMosqueTime = { prayer ->
                                        preselectedPrayerForMosque = prayer
                                        showAddMosqueSheet = true
                                    }
                                )
                            }
                        }

                        item {
                            MosquesSection(
                                mosques = data.mosques,
                                rules = data.rules,
                                timeFormatMode = data.timeFormatMode,
                                onAddMosque = {
                                    preselectedPrayerForMosque = null
                                    showAddMosqueSheet = true
                                },
                                onEditMosque = { mosque ->
                                    editingMosque = mosque
                                },
                                onMakePrimary = { id ->
                                    viewModel.setPrimaryMosque(id)
                                    haptics?.confirm()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Primary mosque updated")
                                    }
                                }
                            )
                        }

                        val qiblaLat = data.settings.latitude
                        val qiblaLng = data.settings.longitude
                        if (qiblaLat != null && qiblaLng != null) {
                            item {
                                QiblaCard(
                                    latitude = qiblaLat,
                                    longitude = qiblaLng
                                )
                            }
                        }

                        item {
                            FooterSection(
                                cityName = data.settings.cityName,
                                methodName = data.settings.method.label,
                                onOpenSettings = onOpenSettings
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        val currentSettings = (state as? UiState.Content)?.data?.settings
        CityPicker(
            currentCityKey = currentSettings?.cityKey,
            onCitySelected = { city ->
                showCityPicker = false
                if (currentSettings != null) {
                    val updated = currentSettings.copy(
                        cityKey = city.key,
                        cityName = city.en,
                        latitude = city.lat,
                        longitude = city.lng
                    )
                    viewModel.updateSettings(updated)
                    haptics?.confirm()
                }
            },
            onManualCoordsSelected = { lat, lng ->
                showCityPicker = false
                if (currentSettings != null) {
                    val updated = currentSettings.copy(
                        cityKey = null,
                        cityName = "Manual ($lat, $lng)",
                        latitude = lat,
                        longitude = lng
                    )
                    viewModel.updateSettings(updated)
                    haptics?.confirm()
                }
            },
            onDismiss = { showCityPicker = false }
        )
    }

    if (showWeekSheet) {
        val currentData = (state as? UiState.Content)?.data
        val config = currentData?.settings?.toConfig()
        if (config != null) {
            WeekSheet(
                config = config,
                timeFormatMode = currentData.timeFormatMode,
                onDismiss = { showWeekSheet = false }
            )
        }
    }

    if (showAddMosqueSheet || editingMosque != null) {
        val currentData = (state as? UiState.Content)?.data
        val mosqueToEdit = editingMosque
        val existingNames = currentData?.mosques?.map { it.name }.orEmpty()

        MosqueEditorSheet(
            mosque = mosqueToEdit,
            existingRules = if (mosqueToEdit != null) {
                currentData?.rules?.filter { it.mosqueId == mosqueToEdit.id }.orEmpty()
            } else emptyList(),
            calculatedStartsToday = currentData?.calculatedStartsToday.orEmpty(),
            existingMosqueNames = existingNames,
            timeFormatMode = currentData?.timeFormatMode ?: TimeFormatMode.SYSTEM,
            initialPreselectedPrayer = preselectedPrayerForMosque,
            onSave = { mosque, rules ->
                viewModel.saveMosque(mosque, rules)
                showAddMosqueSheet = false
                editingMosque = null
                preselectedPrayerForMosque = null
                haptics?.confirm()
                scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.mosque_saved_snackbar))
                }
            },
            onArchive = if (mosqueToEdit != null) {
                { id ->
                    viewModel.archiveMosque(id)
                    editingMosque = null
                    haptics?.confirm()
                    scope.launch { snackbarHostState.showSnackbar("Mosque archived") }
                }
            } else null,
            onDelete = if (mosqueToEdit != null) {
                { id ->
                    viewModel.deleteMosque(id)
                    editingMosque = null
                    haptics?.confirm()
                    scope.launch { snackbarHostState.showSnackbar("Mosque deleted") }
                }
            } else null,
            onDismiss = {
                showAddMosqueSheet = false
                editingMosque = null
                preselectedPrayerForMosque = null
            }
        )
    }
}
