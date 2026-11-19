package com.example.ui.prayer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.prayer.JamaatMode
import com.example.core.prayer.Prayer
import com.example.data.model.MosqueEntity
import com.example.data.model.MosqueJamaatEntity
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayButtonVariant
import com.example.ui.components.HisaabFilterChip
import com.example.ui.components.HisaabSheet
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.time.LocalDate

data class PrayerTimingInput(
    val prayer: Prayer,
    val mode: JamaatMode?, // null means not set
    val fixedMinute: Int? = null,
    val offsetMinutes: Int? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MosqueEditorSheet(
    mosque: MosqueEntity?,
    existingRules: List<MosqueJamaatEntity>,
    calculatedStartsToday: Map<Prayer, Int>,
    existingMosqueNames: List<String>,
    timeFormatMode: TimeFormatMode,
    initialPreselectedPrayer: Prayer? = null,
    onSave: (MosqueEntity, List<MosqueJamaatEntity>) -> Unit,
    onArchive: ((Long) -> Unit)? = null,
    onDelete: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(mosque?.name.orEmpty()) }
    var area by remember { mutableStateOf(mosque?.area.orEmpty()) }
    var isPrimary by remember { mutableStateOf(mosque?.isPrimary ?: false) }
    var effectiveDate by remember { mutableStateOf(LocalDate.now()) }

    var showDeleteConfirm by remember { mutableStateOf(false) }

    val timingPrayers = remember {
        listOf(
            Prayer.FAJR,
            Prayer.DHUHR,
            Prayer.ASR,
            Prayer.MAGHRIB,
            Prayer.ISHA,
            Prayer.JUMUAH
        )
    }

    val initialTimings = remember(existingRules, initialPreselectedPrayer) {
        val todayEpochDay = LocalDate.now().toEpochDay()
        timingPrayers.associateWith { p ->
            val rule = existingRules.filter { it.prayer == p.key && it.effectiveFromEpochDay <= todayEpochDay }
                .maxByOrNull { it.effectiveFromEpochDay }
            if (rule != null) {
                PrayerTimingInput(
                    prayer = p,
                    mode = JamaatMode.valueOf(rule.mode),
                    fixedMinute = rule.fixedMinute,
                    offsetMinutes = rule.offsetMinutes
                )
            } else if (p == initialPreselectedPrayer) {
                val start = calculatedStartsToday[p] ?: 720
                PrayerTimingInput(
                    prayer = p,
                    mode = JamaatMode.FIXED,
                    fixedMinute = (start + 15) % 1440,
                    offsetMinutes = null
                )
            } else {
                PrayerTimingInput(prayer = p, mode = null)
            }
        }.toMutableMap()
    }

    var timings by remember { mutableStateOf(initialTimings) }
    var timePickerTargetPrayer by remember { mutableStateOf<Prayer?>(null) }

    val nameTrimmed = name.trim()
    val isDuplicateName = existingMosqueNames.any {
        it.equals(nameTrimmed, ignoreCase = true) && (mosque == null || !it.equals(mosque.name, ignoreCase = true))
    }
    val isNameValid = nameTrimmed.length in 2..60 && !isDuplicateName

    val colors = HisaabTheme.colors

    HisaabSheet(
        title = if (mosque == null) stringResource(R.string.mosque_add) else stringResource(R.string.mosque_edit),
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.mosque_name)) },
            isError = name.isNotEmpty() && !isNameValid,
            supportingText = {
                if (isDuplicateName) {
                    Text("Mosque with this name already exists", color = colors.error)
                } else if (name.isNotEmpty() && nameTrimmed.length < 2) {
                    Text("Name must be at least 2 characters", color = colors.error)
                }
            },
            colors = hisaabOutlinedTextFieldColors(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = area,
            onValueChange = { area = it },
            label = { Text(stringResource(R.string.mosque_area)) },
            colors = hisaabOutlinedTextFieldColors(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .padding(vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f).padding(end = Space.m)) {
                Text(
                    text = stringResource(R.string.mosque_is_primary),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink
                )
                Text(
                    text = "Reminders follow the primary mosque",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }
            Switch(
                checked = isPrimary,
                onCheckedChange = { isPrimary = it },
                colors = hisaabSwitchColors()
            )
        }

        Text(
            text = "${stringResource(R.string.mosque_timings_apply_from)}: $effectiveDate",
            style = MaterialTheme.typography.labelLarge,
            color = colors.inkSecondary
        )

        Spacer(Modifier.height(Space.s))
        Text(
            text = "Jamaat Timings",
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink
        )

        // Timing rows for each prayer
        timingPrayers.forEach { prayer ->
            val timing = timings[prayer] ?: PrayerTimingInput(prayer, null)
            val calculatedStart = calculatedStartsToday[prayer]

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(Radius.m))
                    .padding(Space.m)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (prayer == Prayer.JUMUAH) {
                        Text(
                            text = "Jumu'ah (Friday)",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                    } else {
                        PrayerName(prayer)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                        HisaabFilterChip(
                            label = stringResource(R.string.mosque_timing_fixed),
                            selected = timing.mode == JamaatMode.FIXED,
                            onClick = {
                                timings = timings.toMutableMap().apply {
                                    put(
                                        prayer,
                                        timing.copy(
                                            mode = if (timing.mode == JamaatMode.FIXED) null else JamaatMode.FIXED,
                                            fixedMinute = timing.fixedMinute ?: ((calculatedStart ?: 720) + 15) % 1440
                                        )
                                    )
                                }
                            },
                            showCheckmarkWhenSelected = false
                        )
                        HisaabFilterChip(
                            label = stringResource(R.string.mosque_timing_after_start),
                            selected = timing.mode == JamaatMode.AFTER_START,
                            onClick = {
                                timings = timings.toMutableMap().apply {
                                    put(
                                        prayer,
                                        timing.copy(
                                            mode = if (timing.mode == JamaatMode.AFTER_START) null else JamaatMode.AFTER_START,
                                            offsetMinutes = timing.offsetMinutes ?: 15
                                        )
                                    )
                                }
                            },
                            showCheckmarkWhenSelected = false
                        )
                    }
                }

                when (timing.mode) {
                    JamaatMode.FIXED -> {
                        val minute = timing.fixedMinute ?: ((calculatedStart ?: 720) + 15) % 1440
                        val isEarlier = calculatedStart != null && minute < calculatedStart

                        Spacer(Modifier.height(Space.xs))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.m),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.s))
                                .clickable { timePickerTargetPrayer = prayer }
                                .padding(horizontal = Space.xs, vertical = Space.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = colors.prayer
                            )
                            Text(
                                text = formatMinute(minute, timeFormatMode, context),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink
                            )
                            Text(
                                text = "(tap to change)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }

                        if (isEarlier) {
                            Text(
                                text = stringResource(
                                    R.string.mosque_earlier_warning,
                                    formatMinute(calculatedStart!!, timeFormatMode, context)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = HisaabTheme.colors.accent
                            )
                        }
                    }
                    JamaatMode.AFTER_START -> {
                        val offset = timing.offsetMinutes ?: 15
                        Spacer(Modifier.height(Space.xs))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.s)
                        ) {
                            IconButton(
                                onClick = {
                                    val newOffset = (offset - 5).coerceAtLeast(0)
                                    timings = timings.toMutableMap().apply {
                                        put(prayer, timing.copy(offsetMinutes = newOffset))
                                    }
                                },
                                modifier = Modifier.size(Sizes.minTouch)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = colors.ink)
                            }
                            Text(
                                text = stringResource(R.string.mosque_minutes_after, offset),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink
                            )
                            IconButton(
                                onClick = {
                                    val newOffset = (offset + 5).coerceAtMost(180)
                                    timings = timings.toMutableMap().apply {
                                        put(prayer, timing.copy(offsetMinutes = newOffset))
                                    }
                                },
                                modifier = Modifier.size(Sizes.minTouch)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase", tint = colors.ink)
                            }
                        }
                    }
                    null -> {
                        Text(
                            text = "No jamaat time set",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }
            Spacer(Modifier.height(Space.xs))
        }

        Spacer(Modifier.height(Space.m))
        ClayButton(
            onClick = {
                val mosqueToSave = MosqueEntity(
                    id = mosque?.id ?: 0L,
                    name = nameTrimmed,
                    area = area.trim(),
                    isPrimary = isPrimary
                )
                val rules = timings.values.mapNotNull { t ->
                    val mode = t.mode ?: return@mapNotNull null
                    MosqueJamaatEntity(
                        mosqueId = mosqueToSave.id,
                        prayer = t.prayer.key,
                        mode = mode.name,
                        fixedMinute = if (mode == JamaatMode.FIXED) t.fixedMinute else null,
                        offsetMinutes = if (mode == JamaatMode.AFTER_START) t.offsetMinutes else null,
                        effectiveFromEpochDay = effectiveDate.toEpochDay()
                    )
                }
                onSave(mosqueToSave, rules)
            },
            enabled = isNameValid,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Mosque")
        }

        if (mosque != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                if (onArchive != null) {
                    ClayButton(
                        onClick = { onArchive(mosque.id) },
                        variant = ClayButtonVariant.Tonal,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.mosque_archive))
                    }
                }
                if (onDelete != null) {
                    ClayButton(
                        onClick = { showDeleteConfirm = true },
                        variant = ClayButtonVariant.Danger,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.mosque_delete))
                    }
                }
            }
        }
    }

    // TimePicker Dialog
    timePickerTargetPrayer?.let { targetPrayer ->
        val currentMinute = timings[targetPrayer]?.fixedMinute ?: ((calculatedStartsToday[targetPrayer] ?: 720) + 15) % 1440
        val is24 = timeFormatMode == TimeFormatMode.H24 ||
            (timeFormatMode == TimeFormatMode.SYSTEM && android.text.format.DateFormat.is24HourFormat(context))
        val timePickerState = rememberTimePickerState(
            initialHour = currentMinute / 60,
            initialMinute = currentMinute % 60,
            is24Hour = is24
        )

        AlertDialog(
            onDismissRequest = { timePickerTargetPrayer = null },
            containerColor = colors.surfaceRaised,
            titleContentColor = colors.ink,
            textContentColor = colors.ink,
            title = { Text("Select Jamaat Time", color = colors.ink) },
            text = {
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = colors.surface,
                        clockDialSelectedContentColor = colors.onPrimary,
                        clockDialUnselectedContentColor = colors.ink,
                        selectorColor = colors.primary,
                        containerColor = colors.surfaceRaised,
                        periodSelectorBorderColor = colors.outline,
                        periodSelectorSelectedContainerColor = colors.primaryContainer,
                        periodSelectorUnselectedContainerColor = colors.surface,
                        periodSelectorSelectedContentColor = colors.onPrimaryContainer,
                        periodSelectorUnselectedContentColor = colors.inkSecondary,
                        timeSelectorSelectedContainerColor = colors.primaryContainer,
                        timeSelectorUnselectedContainerColor = colors.surface,
                        timeSelectorSelectedContentColor = colors.onPrimaryContainer,
                        timeSelectorUnselectedContentColor = colors.ink
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newMin = timePickerState.hour * 60 + timePickerState.minute
                        val prev = timings[targetPrayer] ?: PrayerTimingInput(targetPrayer, JamaatMode.FIXED)
                        timings = timings.toMutableMap().apply {
                            put(targetPrayer, prev.copy(mode = JamaatMode.FIXED, fixedMinute = newMin))
                        }
                        timePickerTargetPrayer = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.primary),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { timePickerTargetPrayer = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.inkSecondary),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteConfirm && mosque != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surfaceRaised,
            titleContentColor = colors.ink,
            textContentColor = colors.inkSecondary,
            title = { Text(stringResource(R.string.mosque_delete), color = colors.ink) },
            text = { Text(stringResource(R.string.mosque_delete_confirm), color = colors.inkSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(mosque.id)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.inkSecondary),
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
