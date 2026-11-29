package com.example.ui.prayer

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.prayer.FastingPhase
import com.example.core.prayer.FastingWindowCalculator
import com.example.core.prayer.Prayer
import com.example.core.prayer.PrayerRow
import com.example.core.prayer.ResolvedJamaat
import com.example.core.prayer.RowState
import com.example.core.prayer.SalahTrackerEngine
import com.example.core.prayer.SalahTrackerSummary
import com.example.data.model.MosqueEntity
import com.example.data.model.MosqueJamaatEntity
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayButtonVariant
import com.example.ui.components.ClayCard
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.LocalHaptics
import com.example.ui.components.flatSurface
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime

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
        containerColor = HisaabTheme.colors.canvas,
        contentWindowInsets = WindowInsets.navigationBars,
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                        // 1. Date and City Block
                        item {
                            DateAndCityBlock(
                                gregorian = data.todayGregorian,
                                hijri = data.todayHijri,
                                cityName = data.settings.cityName.ifBlank { "Choose City" },
                                onPickCity = { showCityPicker = true }
                            )
                        }

                        // 2. Next Prayer Card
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

                        // 2b. Fasting Window (Sehri & Iftar)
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

                        // 2c. Daily Salah Tracker & 7-day Streak
                        item(key = "salah_tracker") {
                            SalahTrackerCard(
                                summary = data.salahSummary,
                                onToggleSalah = { prayer ->
                                    viewModel.toggleSalah(prayer)
                                    haptics?.confirm()
                                }
                            )
                        }

                        // 3. Today's Timetable List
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

                        // 4. Mosques Section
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

                        // 5. Qibla Card
                        if (data.settings.isConfigured) {
                            item {
                                QiblaCard(
                                    latitude = data.settings.latitude!!,
                                    longitude = data.settings.longitude!!
                                )
                            }
                        }

                        // 6. Disclaimer & Reminders Shortcut Footer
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

    // City Picker Sheet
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

    // Week Timetable Sheet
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

    // Mosque Editor Sheet (Add or Edit)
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

@Composable
private fun DateAndCityBlock(
    gregorian: String,
    hijri: String,
    cityName: String,
    onPickCity: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = gregorian,
                style = MaterialTheme.typography.titleSmall,
                color = HisaabTheme.colors.ink
            )
            Text(
                text = hijri,
                style = MaterialTheme.typography.bodySmall,
                color = HisaabTheme.colors.inkSecondary
            )
        }

        AssistChip(
            onClick = onPickCity,
            label = { Text(cityName) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = HisaabTheme.colors.prayer,
                    modifier = Modifier.size(16.dp)
                )
            },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = HisaabTheme.colors.surfaceVariant.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
private fun TodayPrayersCard(
    rows: List<PrayerRow>,
    timeFormatMode: TimeFormatMode,
    onAddMosqueTime: (Prayer) -> Unit
) {
    val colors = HisaabTheme.colors

    ClayCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp)
    ) {
        rows.forEachIndexed { index, row ->
            PrayerRowItem(
                row = row,
                timeFormatMode = timeFormatMode,
                onAddMosqueTime = { onAddMosqueTime(row.prayer) }
            )
            if (index < rows.lastIndex) {
                HorizontalDivider(
                    color = colors.outline.copy(alpha = 0.40f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = Space.m)
                )
            }
        }
    }
}

@Composable
private fun PrayerRowItem(
    row: PrayerRow,
    timeFormatMode: TimeFormatMode,
    onAddMosqueTime: () -> Unit
) {
    val context = LocalContext.current
    val colors = HisaabTheme.colors
    var expandedMosques by remember { mutableStateOf(false) }

    val stateBarColor by animateColorAsState(
        targetValue = when (row.state) {
            RowState.CURRENT -> colors.prayer
            RowState.NEXT -> colors.accent
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 250),
        label = "stateBar"
    )

    val rowBg = if (row.state == RowState.CURRENT) {
        colors.prayer.copy(alpha = if (colors.isDark) 0.12f else 0.08f)
    } else Color.Transparent

    val primaryJamaat = row.jamaats.firstOrNull()
    val moreJamaats = if (row.jamaats.size > 1) row.jamaats.drop(1) else emptyList()

    val desc = buildString {
        append("${stringResource(row.displayPrayer.enRes())}, ")
        if (row.startMinute != null) {
            append("starts ${formatMinute(row.startMinute, timeFormatMode, context)}, ")
        }
        if (primaryJamaat != null) {
            append("jamaat ${formatMinute(primaryJamaat.minuteOfDay, timeFormatMode, context)} at ${primaryJamaat.mosqueName}, ")
        }
        append(row.state.name.lowercase())
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .semantics { contentDescription = desc }
            .padding(vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // State indicator bar (4dp)
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
                .background(stateBarColor)
        )

        Spacer(Modifier.width(Space.m))

        // Main info
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrayerName(row.displayPrayer)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    // Start time or undefined
                    if (row.startMinute != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatMinute(row.startMinute, timeFormatMode, context),
                                style = AmountStyle.row,
                                color = colors.ink
                            )
                            Text(
                                text = stringResource(R.string.prayer_starts),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary
                            )
                        }
                    } else {
                        Text(
                            text = "—",
                            style = AmountStyle.row,
                            color = colors.inkSecondary
                        )
                    }

                    // Row state label
                    val stateLabel = when (row.state) {
                        RowState.CURRENT -> stringResource(R.string.prayer_now)
                        RowState.NEXT -> stringResource(R.string.prayer_next)
                        RowState.PAST -> stringResource(R.string.prayer_passed)
                        RowState.UPCOMING -> ""
                    }
                    if (stateLabel.isNotBlank()) {
                        Text(
                            text = stateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when (row.state) {
                                RowState.CURRENT -> colors.prayer
                                RowState.NEXT -> colors.accent
                                else -> colors.inkSecondary
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(Radius.s))
                                .background(
                                    when (row.state) {
                                        RowState.CURRENT -> colors.prayer.copy(alpha = 0.12f)
                                        RowState.NEXT -> colors.accent.copy(alpha = 0.12f)
                                        else -> Color.Transparent
                                    }
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Line 2: Jamaat row or Sunrise info
            if (row.prayer == Prayer.SUNRISE) {
                if (row.state == RowState.CURRENT) {
                    Text(
                        text = stringResource(R.string.prayer_no_prayer_now),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            } else {
                Spacer(Modifier.height(2.dp))
                if (primaryJamaat != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.xs),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_mosque),
                            contentDescription = null,
                            tint = colors.prayer,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${formatMinute(primaryJamaat.minuteOfDay, timeFormatMode, context)} · ${primaryJamaat.mosqueName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.prayer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (moreJamaats.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(Radius.s))
                                    .clickable { expandedMosques = !expandedMosques }
                                    .padding(2.dp)
                            ) {
                                Text(
                                    text = "+${moreJamaats.size} more",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                                Icon(
                                    imageVector = if (expandedMosques) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    // Expanded other mosques
                    AnimatedVisibility(visible = expandedMosques) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, start = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            moreJamaats.forEach { other ->
                                Text(
                                    text = "${formatMinute(other.minuteOfDay, timeFormatMode, context)} · ${other.mosqueName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        TextButton(
                            onClick = onAddMosqueTime,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.prayer_add_mosque_time),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.width(Space.m))
    }
}

@Composable
private fun MosquesSection(
    mosques: List<MosqueEntity>,
    rules: List<MosqueJamaatEntity>,
    timeFormatMode: TimeFormatMode,
    onAddMosque: () -> Unit,
    onEditMosque: (MosqueEntity) -> Unit,
    onMakePrimary: (Long) -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val todayEpochDay = remember { java.time.LocalDate.now().toEpochDay() }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.mosque_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink
        )
        TextButton(onClick = onAddMosque) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.mosque_add))
        }
    }

    if (mosques.isEmpty()) {
        ClayCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Space.m),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_mosque),
                    contentDescription = null,
                    tint = colors.prayer,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = stringResource(R.string.mosque_no_mosques_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink
                )
                Text(
                    text = stringResource(R.string.mosque_no_mosques_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                Spacer(Modifier.height(Space.xs))
                ClayButton(onClick = onAddMosque, variant = ClayButtonVariant.Tonal) {
                    Text(stringResource(R.string.mosque_add))
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            mosques.forEach { mosque ->
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onEditMosque(mosque) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Space.s)
                            ) {
                                Text(
                                    text = mosque.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink
                                )
                                if (mosque.isPrimary) {
                                    Text(
                                        text = stringResource(R.string.mosque_primary_chip),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.primary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(Radius.s))
                                            .background(colors.primary.copy(alpha = 0.12f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (mosque.area.isNotBlank()) {
                                Text(
                                    text = mosque.area,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                        }

                        Row {
                            if (!mosque.isPrimary) {
                                IconButton(onClick = { onMakePrimary(mosque.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "Make primary",
                                        tint = colors.inkSecondary
                                    )
                                }
                            }
                            IconButton(onClick = { onEditMosque(mosque) }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit",
                                    tint = colors.inkSecondary
                                )
                            }
                        }
                    }

                    // Compact summary of jamaat timings for this mosque
                    val mosqueRules = rules.filter { it.mosqueId == mosque.id && it.effectiveFromEpochDay <= todayEpochDay }
                    if (mosqueRules.isNotEmpty()) {
                        Spacer(Modifier.height(Space.s))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Radius.m))
                                .background(colors.surface)
                                .padding(Space.s),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA).forEach { p ->
                                val r = mosqueRules.filter { it.prayer == p.key }.maxByOrNull { it.effectiveFromEpochDay }
                                val text = if (r != null) {
                                    if (r.mode == "FIXED" && r.fixedMinute != null) {
                                        formatMinute(r.fixedMinute, timeFormatMode, context)
                                    } else if (r.offsetMinutes != null) {
                                        "+${r.offsetMinutes}m"
                                    } else "—"
                                } else "—"

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = stringResource(p.enRes()).take(3),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary
                                    )
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.ink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FooterSection(
    cityName: String,
    methodName: String,
    onOpenSettings: () -> Unit
) {
    val colors = HisaabTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Space.m),
        verticalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        val disclaimer = stringResource(
            R.string.prayer_disclaimer,
            cityName.ifBlank { "your location" },
            methodName
        )
        Text(
            text = disclaimer,
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.m))
                .clickable(onClick = onOpenSettings)
                .background(colors.surface)
                .padding(Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = colors.prayer
                )
                Text(
                    text = "Configure prayer reminders & alarm options",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink
                )
            }
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = colors.inkSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun FastingWindowCard(
    rows: List<PrayerRow>,
    timeFormatMode: TimeFormatMode,
    onShareTimetable: () -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    var nowTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowTime = LocalTime.now()
        }
    }
    val fasting = remember(rows, nowTime.hour, nowTime.minute) {
        FastingWindowCalculator.calculate(rows, nowTime)
    } ?: return

    val statusText = when (fasting.phase) {
        FastingPhase.BEFORE_SEHRI ->
            "Sehri ends in ${FastingWindowCalculator.formatDuration(fasting.remainingMinutes)}"
        FastingPhase.FASTING_ACTIVE ->
            "Iftar in ${FastingWindowCalculator.formatDuration(fasting.remainingMinutes)}"
        FastingPhase.AFTER_IFTAR ->
            "Fasting window completed today"
    }

    ClayCard(modifier = Modifier.fillMaxWidth().testTag("fasting_window_card")) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.xs)
                ) {
                    Icon(
                        imageVector = Icons.Default.WbTwilight,
                        contentDescription = null,
                        tint = colors.prayer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Fasting Window",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                }

                Surface(
                    shape = RoundedCornerShape(Radius.pill),
                    color = colors.prayer.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.prayer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (fasting.phase == FastingPhase.FASTING_ACTIVE) {
                LinearProgressIndicator(
                    progress = { fasting.progressFraction },
                    color = colors.prayer,
                    trackColor = colors.surfaceSunken,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(Radius.pill))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                FastingTimeTile(
                    label = "Sehri Ends (Fajr)",
                    timeText = formatMinute(fasting.sehriEndsMinute, timeFormatMode, context),
                    highlighted = fasting.phase == FastingPhase.BEFORE_SEHRI,
                    modifier = Modifier.weight(1f)
                )
                FastingTimeTile(
                    label = "Iftar (Maghrib)",
                    timeText = formatMinute(fasting.iftarMinute, timeFormatMode, context),
                    highlighted = fasting.phase == FastingPhase.FASTING_ACTIVE,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onShareTimetable,
                    modifier = Modifier.height(Sizes.minTouch)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Share Daily Timetable",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun FastingTimeTile(
    label: String,
    timeText: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.m))
            .background(if (highlighted) colors.primaryContainer.copy(alpha = 0.45f) else colors.surface)
            .border(
                width = 1.dp,
                color = if (highlighted) colors.prayer.copy(alpha = 0.45f) else colors.outline,
                shape = RoundedCornerShape(Radius.m)
            )
            .padding(horizontal = Space.m, vertical = Space.s)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = timeText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.ink
        )
    }
}

@Composable
private fun SalahTrackerCard(
    summary: SalahTrackerSummary,
    onToggleSalah: (Prayer) -> Unit
) {
    val colors = HisaabTheme.colors
    val today = remember { java.time.LocalDate.now() }

    ClayCard(modifier = Modifier.fillMaxWidth().testTag("salah_tracker_card")) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Today's Salah",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Text(
                        text = if (summary.todayCount == summary.totalDailyPrayers) {
                            "All 5 prayers completed today"
                        } else {
                            "Tap each prayer after offering"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (summary.currentStreakDays > 0) {
                        Surface(
                            shape = RoundedCornerShape(Radius.pill),
                            color = colors.accentContainer
                        ) {
                            Text(
                                text = "${summary.currentStreakDays}d streak",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink,
                                modifier = Modifier
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                                    .testTag("salah_streak_badge")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(Radius.pill),
                        color = if (summary.todayCount == summary.totalDailyPrayers) {
                            colors.income.copy(alpha = 0.16f)
                        } else {
                            colors.prayer.copy(alpha = 0.14f)
                        }
                    ) {
                        Text(
                            text = "${summary.todayCount}/${summary.totalDailyPrayers}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.todayCount == summary.totalDailyPrayers) colors.income else colors.prayer,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("salah_count_badge")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SalahTrackerEngine.DAILY_PRAYERS.forEach { prayer ->
                    val completed = prayer in summary.todayCompleted
                    val label = SalahTrackerEngine.displayLabel(prayer, today)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Sizes.minTouch)
                            .clip(RoundedCornerShape(Radius.m))
                            .background(if (completed) colors.prayer.copy(alpha = 0.14f) else colors.surface)
                            .border(
                                width = 1.dp,
                                color = if (completed) colors.prayer else colors.outline,
                                shape = RoundedCornerShape(Radius.m)
                            )
                            .clickable { onToggleSalah(prayer) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .testTag("salah_toggle_${prayer.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (completed) colors.prayer else colors.surfaceSunken),
                            contentAlignment = Alignment.Center
                        ) {
                            if (completed) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "$label completed",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (completed) FontWeight.Bold else FontWeight.Medium,
                            color = if (completed) colors.prayer else colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .background(colors.surface)
                    .padding(horizontal = Space.m, vertical = Space.s),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Last 7 days",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    summary.last7Days.forEach { day ->
                        val dayLetter = day.date.dayOfWeek.name.first().toString()
                        val dotColor = when {
                            day.isComplete -> colors.income
                            day.completedCount > 0 -> colors.prayer.copy(alpha = 0.45f)
                            else -> colors.surfaceSunken
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(dotColor)
                                    .then(
                                        if (day.isToday) {
                                            Modifier.border(
                                                1.5.dp,
                                                colors.primary,
                                                androidx.compose.foundation.shape.CircleShape
                                            )
                                        } else Modifier
                                    )
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = dayLetter,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (day.isToday) colors.ink else colors.inkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun shareDailyTimetable(
    context: Context,
    data: PrayerScreenData,
    rows: List<PrayerRow>,
    onFailure: (String) -> Unit
) {
    val text = FastingWindowCalculator.formatTimetableShareText(
        cityName = data.settings.cityName,
        gregorianDate = data.todayGregorian,
        hijriDate = data.todayHijri,
        rows = rows,
        prayerLabelProvider = { prayer -> context.getString(prayer.enRes()) },
        timeFormatter = { minute -> formatMinute(minute, data.timeFormatMode, context) }
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Prayer Timetable · ${data.settings.cityName.ifBlank { "Hisaab" }}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share Prayer Timetable"))
    }.onFailure {
        onFailure("No sharing app found on this device.")
    }
}
