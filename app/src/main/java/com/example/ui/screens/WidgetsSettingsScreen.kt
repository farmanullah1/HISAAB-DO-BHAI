package com.example.ui.screens

import android.appwidget.AppWidgetManager
import com.example.ui.components.GlassSnackbar
import com.example.ui.util.showTimePickerSafely
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.finance.android.FinanceReminderScheduler
import com.example.data.database.HisaabDatabase
import com.example.data.repository.RoomSettingsStore
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayButtonVariant
import com.example.ui.components.FilterPillOption
import com.example.ui.components.HisaabFilterRow
import com.example.ui.components.HisaabTopBar
import com.example.ui.screens.settings.ClaySectionCard
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.HisaabAmoled
import com.example.ui.theme.HisaabLight
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Space
import com.example.widget.BalanceBudgetWidgetReceiver
import com.example.widget.DuesWidgetReceiver
import com.example.widget.HisaabWidgets
import com.example.widget.NeedsWidgetReceiver
import com.example.widget.NextPrayerWidgetReceiver
import com.example.widget.QuickAddWidgetReceiver
import com.example.widget.TodayPrayersWidgetReceiver
import com.example.widget.WidgetThemeStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetsSettingsScreen(
    onNavigateBack: () -> Unit,
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val db = remember { HisaabDatabase.getInstance(context) }
    val store = remember { RoomSettingsStore(db.settingDao()) }

    var showAmounts by remember { mutableStateOf(false) }
    var showDueNames by remember { mutableStateOf(false) }
    var showNeedNames by remember { mutableStateOf(true) }
    var themeStyle by remember { mutableStateOf(WidgetThemeStyle.AUTO) }
    var showHijri by remember { mutableStateOf(true) }
    var compactMode by remember { mutableStateOf(false) }

    // Finance reminder state
    var dailyReminderEnabled by remember { mutableStateOf(false) }
    var dailyReminderTime by remember { mutableStateOf("09:00") }
    var reminderShowDetails by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            dailyReminderEnabled = true
            scope.launch {
                store.putAll(mapOf("finance.reminder.enabled" to "true"))
                val parts = dailyReminderTime.split(":")
                val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
                val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                FinanceReminderScheduler.scheduleNext(context, h, m)
            }
        } else {
            dailyReminderEnabled = false
            scope.launch {
                snackbarHostState.showSnackbar("Notification permission is required for daily reminders.")
            }
        }
    }

    LaunchedEffect(Unit) {
        val widgetSettings = store.getAll("widget.")
        showAmounts = widgetSettings["widget.showAmounts"] == "true"
        showDueNames = widgetSettings["widget.showDueNames"] == "true"
        showNeedNames = widgetSettings["widget.showNeedNames"] != "false"
        themeStyle = WidgetThemeStyle.fromString(widgetSettings["widget.themeStyle"])
        showHijri = widgetSettings["widget.showHijri"] != "false"
        compactMode = widgetSettings["widget.compactMode"] == "true"

        val reminderSettings = store.getAll("finance.reminder.")
        dailyReminderEnabled = reminderSettings["finance.reminder.enabled"] == "true"
        dailyReminderTime = reminderSettings["finance.reminder.time"] ?: "09:00"
        reminderShowDetails = reminderSettings["finance.reminder.showDetails"] == "true"
    }

    val colors = HisaabTheme.colors

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                GlassSnackbar(
                    message = data.visuals.message,
                    actionLabel = data.visuals.actionLabel,
                    onAction = { data.performAction() }
                )
            }
        },
        topBar = {
            HisaabTopBar(
                title = stringResource(R.string.widget_settings_title),
                subtitle = "Appearance, privacy & reminders",
                onBack = onNavigateBack
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Space.l),
            contentPadding = PaddingValues(top = Space.s, bottom = Space.xxl),
            verticalArrangement = Arrangement.spacedBy(Space.l)
        ) {
            // Live Widget Preview & Appearance Card
            item {
                ClaySectionCard(title = "APPEARANCE & LIVE PREVIEW") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        WidgetLivePreviewCard(
                            themeStyle = themeStyle,
                            showHijri = showHijri,
                            compactMode = compactMode,
                            showAmounts = showAmounts
                        )

                        Text(
                            text = "Widget Surface Style",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                        val styleOptions = remember {
                            listOf(
                                FilterPillOption(WidgetThemeStyle.AUTO, "Match System"),
                                FilterPillOption(WidgetThemeStyle.LIGHT, "Light Card"),
                                FilterPillOption(WidgetThemeStyle.AMOLED, "AMOLED Dark")
                            )
                        }
                        HisaabFilterRow(
                            options = styleOptions,
                            selectedValue = themeStyle,
                            onSelect = { selected ->
                                themeStyle = selected
                                scope.launch {
                                    store.putAll(mapOf("widget.themeStyle" to selected.name))
                                    HisaabWidgets.refreshSoon(context)
                                }
                            },
                            contentPadding = PaddingValues(0.dp)
                        )

                        PrivacySwitchRow(
                            title = "Show Hijri Date on Prayer Widgets",
                            subtitle = "Display lunar Islamic date alongside city header",
                            checked = showHijri,
                            onCheckedChange = { checked ->
                                showHijri = checked
                                scope.launch {
                                    store.putAll(mapOf("widget.showHijri" to checked.toString()))
                                    HisaabWidgets.refreshSoon(context)
                                }
                            }
                        )

                        PrivacySwitchRow(
                            title = "Compact Widget Layout",
                            subtitle = "Tighter padding to show more rows on small cells",
                            checked = compactMode,
                            onCheckedChange = { checked ->
                                compactMode = checked
                                scope.launch {
                                    store.putAll(mapOf("widget.compactMode" to checked.toString()))
                                    HisaabWidgets.refreshSoon(context)
                                }
                            }
                        )

                        ClayButton(
                            onClick = {
                                scope.launch {
                                    HisaabWidgets.updateAll(context)
                                    snackbarHostState.showSnackbar("All home screen widgets refreshed")
                                }
                            },
                            variant = ClayButtonVariant.Tonal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("refresh_widgets_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Refresh All Widgets Now")
                        }
                    }
                }
            }

            // Privacy Card
            item {
                ClaySectionCard(title = stringResource(R.string.widget_privacy_section).uppercase()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PrivacySwitchRow(
                            title = stringResource(R.string.widget_privacy_amounts),
                            subtitle = stringResource(R.string.widget_privacy_amounts_sub),
                            checked = showAmounts,
                            onCheckedChange = { checked ->
                                showAmounts = checked
                                scope.launch {
                                    store.putAll(mapOf("widget.showAmounts" to checked.toString()))
                                    HisaabWidgets.refreshSoon(context)
                                }
                            }
                        )

                        PrivacySwitchRow(
                            title = stringResource(R.string.widget_privacy_dues),
                            subtitle = stringResource(R.string.widget_privacy_dues_sub),
                            checked = showDueNames,
                            onCheckedChange = { checked ->
                                showDueNames = checked
                                scope.launch {
                                    store.putAll(mapOf("widget.showDueNames" to checked.toString()))
                                    HisaabWidgets.refreshSoon(context)
                                }
                            }
                        )

                        PrivacySwitchRow(
                            title = stringResource(R.string.widget_privacy_needs),
                            subtitle = stringResource(R.string.widget_privacy_needs_sub),
                            checked = showNeedNames,
                            onCheckedChange = { checked ->
                                showNeedNames = checked
                                scope.launch {
                                    store.putAll(mapOf("widget.showNeedNames" to checked.toString()))
                                    HisaabWidgets.refreshSoon(context)
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.widget_privacy_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = stringResource(R.string.widget_battery_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Daily Dues Reminder Card
            item {
                ClaySectionCard(title = "FINANCE REMINDERS") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PrivacySwitchRow(
                            title = stringResource(R.string.finance_reminder_setting_title),
                            subtitle = stringResource(R.string.finance_reminder_setting_sub),
                            checked = dailyReminderEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        runCatching {
                                            notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                        }.onFailure {
                                            onError("Notification permission prompt is unavailable on this device.")
                                        }
                                    } else {
                                        dailyReminderEnabled = true
                                        scope.launch {
                                            store.putAll(mapOf("finance.reminder.enabled" to "true"))
                                            val parts = dailyReminderTime.split(":")
                                            val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
                                            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                            FinanceReminderScheduler.scheduleNext(context, h, m)
                                        }
                                    }
                                } else {
                                    dailyReminderEnabled = false
                                    scope.launch {
                                        store.putAll(mapOf("finance.reminder.enabled" to "false"))
                                        FinanceReminderScheduler.cancel(context)
                                    }
                                }
                            }
                        )

                        if (dailyReminderEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceRaised)
                                    .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = colors.ink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.finance_reminder_time_label),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.ink
                                    )
                                }
                                ClayButton(
                                    onClick = {
                                        val parts = dailyReminderTime.split(":")
                                        val curH = parts.getOrNull(0)?.toIntOrNull() ?: 9
                                        val curM = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                        context.showTimePickerSafely(
                                            hourOfDay = curH,
                                            minute = curM,
                                            is24HourView = false,
                                            onTimeSet = { hourOfDay, minute ->
                                                val formatted = String.format(java.util.Locale.US, "%02d:%02d", hourOfDay, minute)
                                                dailyReminderTime = formatted
                                                scope.launch {
                                                    store.putAll(mapOf("finance.reminder.time" to formatted))
                                                    FinanceReminderScheduler.scheduleNext(context, hourOfDay, minute)
                                                }
                                            },
                                            onFailure = { err ->
                                                val msg = err.message ?: "Unable to open time picker"
                                                onError(msg)
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )
                                    },
                                    variant = ClayButtonVariant.Tonal
                                ) {
                                    Text(dailyReminderTime)
                                }
                            }

                            PrivacySwitchRow(
                                title = stringResource(R.string.finance_reminder_show_details),
                                subtitle = stringResource(R.string.finance_reminder_show_details_sub),
                                checked = reminderShowDetails,
                                onCheckedChange = { checked ->
                                    reminderShowDetails = checked
                                    scope.launch {
                                        store.putAll(mapOf("finance.reminder.showDetails" to checked.toString()))
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Pin to Home Screen Card
            item {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val pinSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager.isRequestPinAppWidgetSupported

                ClaySectionCard(title = stringResource(R.string.widget_pin_section).uppercase()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WidgetPinRow(
                            name = stringResource(R.string.widget_next_prayer_name),
                            size = "3 × 2 cells",
                            pinSupported = pinSupported,
                            onPin = {
                                requestPin(context, appWidgetManager, NextPrayerWidgetReceiver::class.java, onError) {
                                    scope.launch { snackbarHostState.showSnackbar(it) }
                                }
                            }
                        )

                        WidgetPinRow(
                            name = stringResource(R.string.widget_today_prayers_name),
                            size = "4 × 3 cells",
                            pinSupported = pinSupported,
                            onPin = {
                                requestPin(context, appWidgetManager, TodayPrayersWidgetReceiver::class.java, onError) {
                                    scope.launch { snackbarHostState.showSnackbar(it) }
                                }
                            }
                        )

                        WidgetPinRow(
                            name = stringResource(R.string.widget_needs_name),
                            size = "3 × 3 cells",
                            pinSupported = pinSupported,
                            onPin = {
                                requestPin(context, appWidgetManager, NeedsWidgetReceiver::class.java, onError) {
                                    scope.launch { snackbarHostState.showSnackbar(it) }
                                }
                            }
                        )

                        WidgetPinRow(
                            name = stringResource(R.string.widget_dues_name),
                            size = "4 × 2 cells",
                            pinSupported = pinSupported,
                            onPin = {
                                requestPin(context, appWidgetManager, DuesWidgetReceiver::class.java, onError) {
                                    scope.launch { snackbarHostState.showSnackbar(it) }
                                }
                            }
                        )

                        WidgetPinRow(
                            name = stringResource(R.string.widget_quick_add_name),
                            size = "4 × 1 cells",
                            pinSupported = pinSupported,
                            onPin = {
                                requestPin(context, appWidgetManager, QuickAddWidgetReceiver::class.java, onError) {
                                    scope.launch { snackbarHostState.showSnackbar(it) }
                                }
                            }
                        )

                        WidgetPinRow(
                            name = stringResource(R.string.widget_balance_budget_name),
                            size = "3 × 2 cells",
                            pinSupported = pinSupported,
                            onPin = {
                                requestPin(context, appWidgetManager, BalanceBudgetWidgetReceiver::class.java, onError) {
                                    scope.launch { snackbarHostState.showSnackbar(it) }
                                }
                            }
                        )

                        if (!pinSupported) {
                            Text(
                                text = stringResource(R.string.widget_pin_instructions),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

private fun requestPin(
    context: Context,
    manager: AppWidgetManager,
    receiverClass: Class<*>,
    onError: (String) -> Unit,
    onFeedback: (String) -> Unit
) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            val component = ComponentName(context, receiverClass)
            val requested = manager.requestPinAppWidget(component, null, null)
            if (!requested) {
                onFeedback("Your launcher does not allow pinning widgets from inside apps.")
            }
        } else {
            onFeedback("Pinning widgets from apps requires Android 8.0 or higher.")
        }
    }.onFailure { err ->
        val msg = err.message ?: "Unable to pin widget"
        onError(msg)
        onFeedback(msg)
    }
}

@Composable
private fun PrivacySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = HisaabTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceRaised)
            .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = hisaabSwitchColors()
        )
    }
}

@Composable
private fun WidgetPinRow(
    name: String,
    size: String,
    pinSupported: Boolean,
    onPin: () -> Unit
) {
    val colors = HisaabTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceRaised)
            .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Widgets,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.ink
                )
                Text(
                    text = size,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }
        }

        if (pinSupported) {
            ClayButton(
                onClick = onPin,
                variant = ClayButtonVariant.Tonal
            ) {
                Text(stringResource(R.string.widget_pin_button))
            }
        }
    }
}

@Composable
private fun WidgetLivePreviewCard(
    themeStyle: WidgetThemeStyle,
    showHijri: Boolean,
    compactMode: Boolean,
    showAmounts: Boolean
) {
    val activeColors = HisaabTheme.colors
    val previewColors = when (themeStyle) {
        WidgetThemeStyle.AUTO -> if (activeColors.isDark) HisaabAmoled else HisaabLight
        WidgetThemeStyle.LIGHT -> HisaabLight
        WidgetThemeStyle.AMOLED -> HisaabAmoled
    }
    val onTile = if (previewColors.isDark) previewColors.canvas else Color.White
    val pad = if (compactMode) 10.dp else 14.dp

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Mini Next Prayer Preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(previewColors.surfaceRaised)
                .border(1.dp, previewColors.outline, RoundedCornerShape(18.dp))
                .padding(pad),
            verticalArrangement = Arrangement.spacedBy(if (compactMode) 3.dp else 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Asr Starts",
                    style = MaterialTheme.typography.labelMedium,
                    color = previewColors.inkSecondary
                )
                if (showHijri) {
                    Text(
                        text = "14 Ramadan",
                        style = MaterialTheme.typography.labelSmall,
                        color = previewColors.prayer,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Text(
                text = "4:42 PM",
                style = if (compactMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = previewColors.ink
            )
            Text(
                text = "Jamaat 5:15 PM · Central Masjid",
                style = MaterialTheme.typography.labelMedium,
                color = previewColors.prayer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Mini Quick Add + Privacy Amount Preview
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(previewColors.surfaceRaised)
                .border(1.dp, previewColors.outline, RoundedCornerShape(18.dp))
                .padding(if (compactMode) 8.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val previewTiles: List<Pair<String, Color>> = listOf(
                "Expense" to previewColors.expense,
                "Income" to previewColors.income,
                "Transfer" to previewColors.transfer,
                (if (showAmounts) "₨ 1,250" else "Debt") to previewColors.debt
            )
            previewTiles.forEach { (label, bg) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .padding(vertical = if (compactMode) 7.dp else 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = onTile,
                        maxLines = 1
                    )
                }
            }
        }

        // Mini Balance & Budget Pace Preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(previewColors.surfaceRaised)
                .border(1.dp, previewColors.outline, RoundedCornerShape(18.dp))
                .padding(pad),
            verticalArrangement = Arrangement.spacedBy(if (compactMode) 3.dp else 5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Available balance",
                    style = MaterialTheme.typography.labelSmall,
                    color = previewColors.inkSecondary
                )
                Text(
                    text = "Groceries · 64%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = previewColors.primary
                )
            }
            Text(
                text = if (showAmounts) "₨ 48,500" else "₨ ••••",
                style = if (compactMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = previewColors.ink
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (showAmounts) "In ₨ 85,000" else "In ₨ ••••",
                    style = MaterialTheme.typography.labelSmall,
                    color = previewColors.income
                )
                Text(
                    text = if (showAmounts) "Out ₨ 36,500" else "Out ₨ ••••",
                    style = MaterialTheme.typography.labelSmall,
                    color = previewColors.expense
                )
            }
        }
    }
}

