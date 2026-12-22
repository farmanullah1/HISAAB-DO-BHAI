package com.example.ui.prayer

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.prayer.AsrMadhab
import com.example.core.prayer.CalcMethod
import com.example.core.prayer.EventKind
import com.example.core.prayer.Prayer
import com.example.core.prayer.PrayerAdjustments
import com.example.core.prayer.PrayerAlarmPlanner
import com.example.core.prayer.PrayerSettings
import com.example.core.prayer.ReminderSettings
import com.example.data.model.toInfo
import com.example.data.model.toRule
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.FilterPillOption
import com.example.ui.components.HisaabFilterRow
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.util.startActivitySafelyCompat
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerSettingsScreen(
    viewModel: PrayerViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onError: (String) -> Unit = {}
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val colors = HisaabTheme.colors
    val state by viewModel.state.collectAsStateWithLifecycle()
    val data = (state as? UiState.Content)?.data
    val settings = data?.settings ?: PrayerSettings()

    var showCityPicker by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.updateSettings(settings.copy(remindersEnabled = true))
        } else {
            viewModel.updateSettings(settings.copy(remindersEnabled = false))
            onError("Notification permission is required for prayer reminders.")
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            HisaabTopBar(
                title = stringResource(R.string.prayer_settings_title),
                subtitle = "Method, madhab & alerts",
                onBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = Space.m),
                contentPadding = PaddingValues(vertical = Space.m),
                verticalArrangement = Arrangement.spacedBy(Space.l)
            ) {
                // 1. Location
                item {
                    SectionHeader(stringResource(R.string.prayer_location_title))
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clickable { showCityPicker = true }
                                .padding(vertical = Space.xs),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = settings.cityName.ifBlank { "Select your city" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink
                                )
                                if (settings.latitude != null && settings.longitude != null) {
                                    Text(
                                        text = "${settings.latitude}, ${settings.longitude}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Choose city",
                                tint = colors.inkSecondary
                            )
                        }
                    }
                }

                // 2. Calculation
                item {
                    SectionHeader(stringResource(R.string.prayer_calc_title))
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Calculation Method",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkSecondary
                        )
                        Spacer(Modifier.height(Space.s))

                        var methodExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = methodExpanded,
                            onExpandedChange = { methodExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = settings.method.label,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = methodExpanded,
                                onDismissRequest = { methodExpanded = false },
                                containerColor = colors.surfaceRaised
                            ) {
                                CalcMethod.entries.forEach { method ->
                                    DropdownMenuItem(
                                        text = { Text(method.label, color = colors.ink) },
                                        colors = MenuDefaults.itemColors(textColor = colors.ink),
                                        onClick = {
                                            viewModel.updateSettings(settings.copy(method = method))
                                            methodExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(Space.m))
                        Text(
                            text = "Asr Madhab",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkSecondary
                        )

                        AsrMadhab.entries.forEach { madhab ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Sizes.minTouch)
                                    .clickable { viewModel.updateSettings(settings.copy(madhab = madhab)) }
                                    .padding(vertical = Space.xs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.madhab == madhab,
                                    onClick = { viewModel.updateSettings(settings.copy(madhab = madhab)) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = colors.primary,
                                        unselectedColor = colors.inkSecondary
                                    )
                                )
                                Spacer(Modifier.width(Space.s))
                                Text(
                                    text = madhab.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.ink
                                )
                            }
                        }
                    }
                }

                // 3. Fine-Tune Minutes
                item {
                    SectionHeader(stringResource(R.string.prayer_adjustments_title))
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Adjust start times (±30 min)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                            TextButton(
                                onClick = {
                                    viewModel.updateSettings(settings.copy(adjustments = PrayerAdjustments.NONE))
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = colors.primary),
                                modifier = Modifier.heightIn(min = Sizes.minTouch)
                            ) {
                                Text("Reset all")
                            }
                        }

                        val adj = settings.adjustments
                        AdjustmentRow("Fajr", adj.fajr) {
                            viewModel.updateSettings(settings.copy(adjustments = adj.copy(fajr = it)))
                        }
                        AdjustmentRow("Sunrise", adj.sunrise) {
                            viewModel.updateSettings(settings.copy(adjustments = adj.copy(sunrise = it)))
                        }
                        AdjustmentRow("Dhuhr", adj.dhuhr) {
                            viewModel.updateSettings(settings.copy(adjustments = adj.copy(dhuhr = it)))
                        }
                        AdjustmentRow("Asr", adj.asr) {
                            viewModel.updateSettings(settings.copy(adjustments = adj.copy(asr = it)))
                        }
                        AdjustmentRow("Maghrib", adj.maghrib) {
                            viewModel.updateSettings(settings.copy(adjustments = adj.copy(maghrib = it)))
                        }
                        AdjustmentRow("Isha", adj.isha) {
                            viewModel.updateSettings(settings.copy(adjustments = adj.copy(isha = it)))
                        }
                    }
                }

                // 4. Display
                item {
                    SectionHeader(stringResource(R.string.prayer_display_title))
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Time Format",
                            style = MaterialTheme.typography.titleSmall,
                            color = HisaabTheme.colors.inkSecondary
                        )
                        Spacer(Modifier.height(Space.xs))
                        val timeFormatOptions = remember {
                            listOf(
                                FilterPillOption("SYSTEM", "System"),
                                FilterPillOption("H12", "12-Hour"),
                                FilterPillOption("H24", "24-Hour")
                            )
                        }
                        HisaabFilterRow(
                            options = timeFormatOptions,
                            selectedValue = settings.timeFormat,
                            onSelect = { viewModel.updateSettings(settings.copy(timeFormat = it)) },
                            contentPadding = PaddingValues(0.dp)
                        )

                        Spacer(Modifier.height(Space.m))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = Space.s)) {
                                Text(
                                    text = "Hijri Date Offset",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink
                                )
                                Text(
                                    text = "Align with moon sighting in Pakistan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val newOff = (settings.hijriOffsetDays - 1).coerceAtLeast(-2)
                                        viewModel.updateSettings(settings.copy(hijriOffsetDays = newOff))
                                    },
                                    modifier = Modifier.size(Sizes.minTouch)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = colors.ink)
                                }
                                Text(
                                    text = "${if (settings.hijriOffsetDays > 0) "+" else ""}${settings.hijriOffsetDays} d",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                                IconButton(
                                    onClick = {
                                        val newOff = (settings.hijriOffsetDays + 1).coerceAtMost(2)
                                        viewModel.updateSettings(settings.copy(hijriOffsetDays = newOff))
                                    },
                                    modifier = Modifier.size(Sizes.minTouch)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase", tint = colors.ink)
                                }
                            }
                        }
                    }
                }

                // 5. Reminders
                item {
                    SectionHeader(stringResource(R.string.prayer_reminders_title))
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = Space.s)) {
                                Text(
                                    text = stringResource(R.string.prayer_reminders_master),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink
                                )
                                Text(
                                    text = "Receive notifications on your phone",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Switch(
                                checked = settings.remindersEnabled,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            runCatching {
                                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }.onFailure {
                                                onError("Notification permission prompt is unavailable on this device.")
                                            }
                                        } else {
                                            viewModel.updateSettings(settings.copy(remindersEnabled = true))
                                        }
                                    } else {
                                        viewModel.updateSettings(settings.copy(remindersEnabled = false))
                                    }
                                },
                                colors = hisaabSwitchColors()
                            )
                        }

                        if (settings.remindersEnabled) {
                            HorizontalDivider(
                                color = colors.outline.copy(alpha = 0.35f),
                                modifier = Modifier.padding(vertical = Space.m)
                            )

                            // Start reminders
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Sizes.minTouch),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.prayer_remind_at_start),
                                    color = colors.ink,
                                    modifier = Modifier.weight(1f).padding(end = Space.s)
                                )
                                Switch(
                                    checked = settings.remindAtStart,
                                    onCheckedChange = { viewModel.updateSettings(settings.copy(remindAtStart = it)) },
                                    colors = hisaabSwitchColors()
                                )
                            }

                            if (settings.remindAtStart) {
                                Spacer(Modifier.height(Space.xs))
                                Text(
                                    text = "Start alert timing",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                                val startLeadOptions = remember {
                                    listOf(0, 5, 10, 15).map { mins ->
                                        FilterPillOption(mins, if (mins == 0) "At start" else "$mins min before")
                                    }
                                }
                                HisaabFilterRow(
                                    options = startLeadOptions,
                                    selectedValue = settings.startLeadMinutes,
                                    onSelect = { viewModel.updateSettings(settings.copy(startLeadMinutes = it)) },
                                    contentPadding = PaddingValues(top = 4.dp)
                                )
                            }

                            // Jamaat reminders
                            Spacer(Modifier.height(Space.s))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Sizes.minTouch),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = Space.s)) {
                                    Text(
                                        text = stringResource(R.string.prayer_remind_jamaat),
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Primary mosque only",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                                Switch(
                                    checked = settings.remindJamaat,
                                    onCheckedChange = { viewModel.updateSettings(settings.copy(remindJamaat = it)) },
                                    colors = hisaabSwitchColors()
                                )
                            }

                            if (settings.remindJamaat) {
                                Spacer(Modifier.height(Space.xs))
                                Text(
                                    text = stringResource(R.string.prayer_remind_jamaat_lead),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                                val leadOptions = remember {
                                    listOf(0, 5, 10, 15, 30).map { mins ->
                                        FilterPillOption(mins, if (mins == 0) "At jamaat" else "$mins min")
                                    }
                                }
                                HisaabFilterRow(
                                    options = leadOptions,
                                    selectedValue = settings.jamaatLeadMinutes,
                                    onSelect = { viewModel.updateSettings(settings.copy(jamaatLeadMinutes = it)) },
                                    contentPadding = PaddingValues(top = 4.dp)
                                )
                            }

                            // Friday Jumuah reminder
                            Spacer(Modifier.height(Space.s))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Sizes.minTouch),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = Space.s)) {
                                    Text(
                                        text = "Friday Jumuah Reminder",
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Extra early notice for Friday congregation",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkSecondary
                                    )
                                }
                                Switch(
                                    checked = settings.remindJumuah,
                                    onCheckedChange = { viewModel.updateSettings(settings.copy(remindJumuah = it)) },
                                    colors = hisaabSwitchColors()
                                )
                            }

                            if (settings.remindJumuah) {
                                Spacer(Modifier.height(Space.xs))
                                Text(
                                    text = "Notify before Jumuah",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                                val jumuahLeadOptions = remember {
                                    listOf(15, 30, 45, 60).map { mins ->
                                        FilterPillOption(mins, "$mins min")
                                    }
                                }
                                HisaabFilterRow(
                                    options = jumuahLeadOptions,
                                    selectedValue = settings.jumuahLeadMinutes,
                                    onSelect = { viewModel.updateSettings(settings.copy(jumuahLeadMinutes = it)) },
                                    contentPadding = PaddingValues(top = 4.dp)
                                )
                            }

                            // Per prayer switches
                            Spacer(Modifier.height(Space.m))
                            Text(
                                text = "Active Prayers for Reminders",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkSecondary
                            )
                            listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA, Prayer.SUNRISE).forEach { p ->
                                val active = p in settings.remindPrayers
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = Sizes.minTouch)
                                        .clickable {
                                            val updated = if (active) settings.remindPrayers - p else settings.remindPrayers + p
                                            viewModel.updateSettings(settings.copy(remindPrayers = updated))
                                        }
                                        .padding(vertical = Space.xs),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PrayerName(p)
                                    Switch(
                                        checked = active,
                                        onCheckedChange = { chk ->
                                            val updated = if (chk) settings.remindPrayers + p else settings.remindPrayers - p
                                            viewModel.updateSettings(settings.copy(remindPrayers = updated))
                                        },
                                        colors = hisaabSwitchColors()
                                    )
                                }
                            }

                            // Exact alarms switch
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                HorizontalDivider(
                                    color = colors.outline.copy(alpha = 0.35f),
                                    modifier = Modifier.padding(vertical = Space.m)
                                )
                                val am = context.getSystemService(AlarmManager::class.java)
                                val canExact = am?.canScheduleExactAlarms() == true

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = Sizes.minTouch),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = Space.s)) {
                                        Text(
                                            text = stringResource(R.string.prayer_remind_exact),
                                            color = colors.ink
                                        )
                                        Text(
                                            text = stringResource(R.string.prayer_remind_exact_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.inkSecondary
                                        )
                                    }
                                    Switch(
                                        checked = settings.exactAlarms && canExact,
                                        onCheckedChange = { checked ->
                                            if (checked && !canExact) {
                                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                    setData(Uri.parse("package:${context.packageName}"))
                                                }
                                                startActivitySafelyCompat(context, intent) {
                                                    onError("Unable to open Exact Alarm settings.")
                                                }
                                            } else {
                                                viewModel.updateSettings(settings.copy(exactAlarms = checked))
                                            }
                                        },
                                        colors = hisaabSwitchColors()
                                    )
                                }
                            }
                        }
                    }
                }

                // 5b. Upcoming Scheduled Alerts preview
                item {
                    SectionHeader("Upcoming Scheduled Alerts")
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        val config = settings.toConfig()
                        val upcomingAlarms = remember(data) {
                            if (data == null || !settings.remindersEnabled || config == null) {
                                emptyList()
                            } else {
                                PrayerAlarmPlanner.plan(
                                    now = LocalDateTime.now(),
                                    zone = ZoneId.systemDefault(),
                                    config = config,
                                    mosques = data.mosques.map { it.toInfo() },
                                    rules = data.rules.map { it.toRule() },
                                    s = ReminderSettings(
                                        enabled = settings.remindersEnabled,
                                        atStart = settings.remindAtStart,
                                        startLeadMin = settings.startLeadMinutes,
                                        beforeJamaat = settings.remindJamaat,
                                        jamaatLeadMin = settings.jamaatLeadMinutes,
                                        prayers = settings.remindPrayers,
                                        remindJumuah = settings.remindJumuah,
                                        jumuahLeadMin = settings.jumuahLeadMinutes
                                    )
                                ).take(5)
                            }
                        }

                        if (!settings.remindersEnabled) {
                            Text(
                                text = "Turn on prayer reminders above to schedule upcoming alerts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        } else if (config == null) {
                            Text(
                                text = "Select a city above to calculate and preview prayer alert times.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        } else if (upcomingAlarms.isEmpty()) {
                            Text(
                                text = "No upcoming alerts scheduled with the current toggles.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        } else {
                            val today = LocalDate.now()
                            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                                upcomingAlarms.forEachIndexed { idx, alarm ->
                                    val dayLabel = when (alarm.triggerAt.toLocalDate()) {
                                        today -> "Today"
                                        today.plusDays(1) -> "Tomorrow"
                                        else -> alarm.triggerAt.dayOfWeek.name.lowercase()
                                            .replaceFirstChar { it.uppercase() }
                                    }
                                    val typeLabel = if (alarm.kind == EventKind.JAMAAT) "Jamaat" else "Start"
                                    val leadLabel = if (alarm.leadMinutes > 0) " (${alarm.leadMinutes}m early)" else ""
                                    val mosqueSuffix = alarm.mosqueName?.let { " · $it" } ?: ""
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = Space.s)) {
                                            Text(
                                                text = "${stringResource(alarm.displayPrayer.enRes())} $typeLabel$leadLabel",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.ink
                                            )
                                            Text(
                                                text = "$dayLabel$mosqueSuffix",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.inkSecondary
                                            )
                                        }
                                        Text(
                                            text = formatMinute(
                                                alarm.triggerAt.hour * 60 + alarm.triggerAt.minute,
                                                data?.timeFormatMode ?: TimeFormatMode.SYSTEM,
                                                context
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.prayer
                                        )
                                    }
                                    if (idx < upcomingAlarms.lastIndex) {
                                        HorizontalDivider(color = colors.outline.copy(alpha = 0.25f))
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. "Reminders not arriving?" Helper
                item {
                    SectionHeader(stringResource(R.string.prayer_not_arriving_title))
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.prayer_not_arriving_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.ink
                        )

                        Spacer(Modifier.height(Space.m))
                        val nm = NotificationManagerCompat.from(context)
                        val notifsEnabled = nm.areNotificationsEnabled()

                        Text(
                            text = "Live Status: Notifications ${if (notifsEnabled) "Enabled" else "Blocked"}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (notifsEnabled) colors.primary else colors.error
                        )

                        Spacer(Modifier.height(Space.m))
                        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                            GlassButton(
                                onClick = {
                                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                    } else {
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            setData(Uri.parse("package:${context.packageName}"))
                                        }
                                    }
                                    startActivitySafelyCompat(context, intent) {
                                        onError("Unable to open Notification settings.")
                                    }
                                },
                                variant = GlassButtonVariant.Tonal,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.btn_notification_settings))
                            }

                            GlassButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    startActivitySafelyCompat(context, intent) {
                                        onError("Unable to open Battery Optimization settings.")
                                    }
                                },
                                variant = GlassButtonVariant.Tonal,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.btn_battery_settings))
                            }

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                GlassButton(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            setData(Uri.parse("package:${context.packageName}"))
                                        }
                                        startActivitySafelyCompat(context, intent) {
                                            onError("Unable to open Exact Alarm settings.")
                                        }
                                    },
                                    variant = GlassButtonVariant.Tonal,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.btn_exact_alarms))
                                }
                            }

                            GlassButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        setData(Uri.parse("package:${context.packageName}"))
                                    }
                                    startActivitySafelyCompat(context, intent) {
                                        onError("Unable to open App Details settings.")
                                    }
                                },
                                variant = GlassButtonVariant.Tonal,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.btn_app_info))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        CityPicker(
            currentCityKey = settings.cityKey,
            onCitySelected = { city ->
                showCityPicker = false
                viewModel.updateSettings(
                    settings.copy(
                        cityKey = city.key,
                        cityName = city.en,
                        latitude = city.lat,
                        longitude = city.lng
                    )
                )
            },
            onManualCoordsSelected = { lat, lng ->
                showCityPicker = false
                viewModel.updateSettings(
                    settings.copy(
                        cityKey = null,
                        cityName = "Manual ($lat, $lng)",
                        latitude = lat,
                        longitude = lng
                    )
                )
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = HisaabTheme.colors.ink,
        modifier = Modifier.padding(bottom = Space.xs)
    )
}

@Composable
private fun AdjustmentRow(name: String, value: Int, onChange: (Int) -> Unit) {
    val colors = HisaabTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.minTouch)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.ink
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onChange((value - 1).coerceAtLeast(-30)) },
                modifier = Modifier.size(Sizes.minTouch)
            ) {
                Icon(
                    Icons.Default.Remove,
                    contentDescription = "Decrease $name offset",
                    tint = colors.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "${if (value > 0) "+" else ""}$value m",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
                modifier = Modifier.width(48.dp)
            )
            IconButton(
                onClick = { onChange((value + 1).coerceAtMost(30)) },
                modifier = Modifier.size(Sizes.minTouch)
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Increase $name offset",
                    tint = colors.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
