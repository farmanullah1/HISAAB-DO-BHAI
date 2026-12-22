package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.finance.BudgetCycleCalculator
import com.example.core.finance.HomeQuickActionKey
import com.example.core.finance.KeypadIncrementPreset
import com.example.core.i18n.DateDisplayPrefs
import com.example.core.i18n.WeekStartDay
import com.example.core.money.CurrencyStyle
import com.example.core.money.MoneyFormatConfig
import com.example.core.money.NumberGrouping
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes

@Composable
fun SettingsFormatsCycleCard(
    moneyFormat: MoneyFormatConfig,
    datePrefs: DateDisplayPrefs,
    budgetCycleStartDay: Int,
    keypadPreset: KeypadIncrementPreset,
    homeQuickActions: List<HomeQuickActionKey>,
    onMoneyFormatChange: (MoneyFormatConfig) -> Unit,
    onDatePrefsChange: (DateDisplayPrefs) -> Unit,
    onBudgetCycleStartDayChange: (Int) -> Unit,
    onKeypadPresetChange: (KeypadIncrementPreset) -> Unit,
    onOpenQuickActionsCustomize: () -> Unit
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass

    GlassSectionCard(title = stringResource(R.string.settings_formats_section)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Live sample readout
            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = colors.canvas,
                border = BorderStroke(1.dp, glass.borderEdge),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_sample_preview),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = moneyFormat.sampleText(),
                        style = AmountStyle.small,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
            }

            // Currency symbol preset row
            PresetLabelRow(Icons.Default.Payments, stringResource(R.string.settings_currency_symbol))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CurrencyStyle.entries.forEach { style ->
                    val label = when (style) {
                        CurrencyStyle.SYMBOL -> "₨"
                        CurrencyStyle.RS -> "Rs"
                        CurrencyStyle.PKR -> "PKR"
                    }
                    PresetChip(
                        label = label,
                        selected = moneyFormat.style == style,
                        onClick = { onMoneyFormatChange(moneyFormat.copy(style = style)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("currency_style_${style.name.lowercase()}")
                    )
                }
            }

            // Digit grouping
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PresetChip(
                    label = stringResource(R.string.settings_grouping_lakh),
                    selected = moneyFormat.grouping == NumberGrouping.LAKH_CRORE,
                    onClick = { onMoneyFormatChange(moneyFormat.copy(grouping = NumberGrouping.LAKH_CRORE)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grouping_lakh_crore")
                )
                PresetChip(
                    label = stringResource(R.string.settings_grouping_intl),
                    selected = moneyFormat.grouping == NumberGrouping.INTERNATIONAL,
                    onClick = { onMoneyFormatChange(moneyFormat.copy(grouping = NumberGrouping.INTERNATIONAL)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grouping_international")
                )
            }

            // Show decimals toggle
            SettingsToggleRow(
                title = stringResource(R.string.settings_show_decimals_title),
                subtitle = stringResource(R.string.settings_show_decimals_sub),
                checked = moneyFormat.showDecimals,
                onCheckedChange = { onMoneyFormatChange(moneyFormat.copy(showDecimals = it)) },
                testTag = "show_decimals_switch"
            )

            // Hijri date everywhere toggle
            SettingsToggleRow(
                title = stringResource(R.string.settings_hijri_everywhere_title),
                subtitle = stringResource(R.string.settings_hijri_everywhere_sub),
                checked = datePrefs.showHijriEverywhere,
                onCheckedChange = { onDatePrefsChange(datePrefs.copy(showHijriEverywhere = it)) },
                testTag = "hijri_everywhere_switch"
            )

            // Week start day
            PresetLabelRow(Icons.Default.CalendarMonth, stringResource(R.string.settings_week_start))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeekStartDay.entries.forEach { day ->
                    PresetChip(
                        label = day.label,
                        selected = datePrefs.weekStartDay == day,
                        onClick = { onDatePrefsChange(datePrefs.copy(weekStartDay = day)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("week_start_${day.name.lowercase()}")
                    )
                }
            }

            // Salary-day budget cycle
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.settings_cycle_start_title, budgetCycleStartDay),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BudgetCycleCalculator.PRESET_START_DAYS.forEach { day ->
                        PresetChip(
                            label = if (day == 1) "1st" else "${day}th",
                            selected = budgetCycleStartDay == day,
                            onClick = { onBudgetCycleStartDayChange(day) },
                            modifier = Modifier.testTag("cycle_day_$day")
                        )
                    }
                }
            }

            // Keypad increment preset
            PresetLabelRow(Icons.Default.Dialpad, stringResource(R.string.settings_keypad_preset))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeypadIncrementPreset.entries.forEach { preset ->
                    PresetChip(
                        label = preset.label,
                        selected = keypadPreset == preset,
                        onClick = { onKeypadPresetChange(preset) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("keypad_preset_${preset.name.lowercase()}")
                    )
                }
            }

            // Home quick-action slots trigger
            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = glass.subtleFill,
                border = BorderStroke(1.dp, glass.borderEdge),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(Radius.m))
                    .clickable(onClick = onOpenQuickActionsCustomize)
                    .testTag("customize_home_quick_actions_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DashboardCustomize,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.settings_quick_actions_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink
                            )
                            Text(
                                text = homeQuickActions.joinToString(" · ") { it.label },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_edit_action),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
            }
        }
    }
}

@Composable
internal fun PresetLabelRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val colors = HisaabTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink
        )
    }
}

@Composable
internal fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    Surface(
        shape = RoundedCornerShape(Radius.m),
        color = if (selected) colors.primaryContainer else glass.subtleFill,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) colors.primary else glass.borderEdge
        ),
        modifier = modifier
            .heightIn(min = Sizes.minTouch)
            .clip(RoundedCornerShape(Radius.m))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) colors.onPrimaryContainer else colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    Surface(
        shape = RoundedCornerShape(Radius.m),
        color = glass.subtleFill,
        border = BorderStroke(1.dp, glass.borderEdge),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.minTouch)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = hisaabSwitchColors(),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
