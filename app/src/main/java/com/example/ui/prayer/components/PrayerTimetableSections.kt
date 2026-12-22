package com.example.ui.prayer.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.prayer.Prayer
import com.example.core.prayer.PrayerRow
import com.example.core.prayer.RowState
import com.example.data.model.MosqueEntity
import com.example.data.model.MosqueJamaatEntity
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.prayer.PrayerName
import com.example.ui.prayer.TimeFormatMode
import com.example.ui.prayer.enRes
import com.example.ui.prayer.formatMinute
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.time.LocalDate

@Composable
fun DateAndCityBlock(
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
fun TodayPrayersCard(
    rows: List<PrayerRow>,
    timeFormatMode: TimeFormatMode,
    onAddMosqueTime: (Prayer) -> Unit
) {
    val colors = HisaabTheme.colors

    GlassCard(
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
                                    .heightIn(min = Sizes.minTouch)
                                    .widthIn(min = Sizes.minTouch)
                                    .clip(RoundedCornerShape(Radius.s))
                                    .clickable { expandedMosques = !expandedMosques }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "+${moreJamaats.size} more",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary
                                )
                                Icon(
                                    imageVector = if (expandedMosques) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (expandedMosques) "Collapse extra mosques" else "Expand extra mosques",
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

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
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = Sizes.minTouch)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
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
fun MosquesSection(
    mosques: List<MosqueEntity>,
    rules: List<MosqueJamaatEntity>,
    timeFormatMode: TimeFormatMode,
    onAddMosque: () -> Unit,
    onEditMosque: (MosqueEntity) -> Unit,
    onMakePrimary: (Long) -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val todayEpochDay = LocalDate.now().toEpochDay()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.mosque_section_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(Space.s))
            TextButton(
                onClick = onAddMosque,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.mosque_add))
            }
        }

        if (mosques.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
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
                    GlassButton(onClick = onAddMosque, variant = GlassButtonVariant.Tonal) {
                        Text(stringResource(R.string.mosque_add))
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                mosques.forEach { mosque ->
                    GlassCard(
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
                                    IconButton(
                                        onClick = { onMakePrimary(mosque.id) },
                                        modifier = Modifier.size(Sizes.minTouch)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = "Make primary",
                                            tint = colors.inkSecondary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onEditMosque(mosque) },
                                    modifier = Modifier.size(Sizes.minTouch)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit",
                                        tint = colors.inkSecondary
                                    )
                                }
                            }
                        }

                        val mosqueRules = rules.filter {
                            it.mosqueId == mosque.id && it.effectiveFromEpochDay <= todayEpochDay
                        }
                        if (mosqueRules.isNotEmpty()) {
                            Spacer(Modifier.height(Space.s))
                            MosqueJamaatMiniRow(
                                mosqueRules = mosqueRules,
                                timeFormatMode = timeFormatMode
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FooterSection(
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
                .heightIn(min = Sizes.minTouch)
                .clip(RoundedCornerShape(Radius.m))
                .clickable(onClick = onOpenSettings)
                .background(HisaabTheme.glass.subtleFill)
                .padding(Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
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
            Spacer(Modifier.width(Space.s))
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = colors.inkSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MosqueJamaatMiniRow(
    mosqueRules: List<MosqueJamaatEntity>,
    timeFormatMode: TimeFormatMode
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.m))
            .background(HisaabTheme.glass.subtleFill)
            .padding(Space.s),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        listOf(
            Prayer.FAJR,
            Prayer.DHUHR,
            Prayer.ASR,
            Prayer.MAGHRIB,
            Prayer.ISHA
        ).forEach { p ->
            val r = mosqueRules
                .filter { it.prayer == p.key }
                .maxByOrNull { it.effectiveFromEpochDay }
            val text = if (r != null) {
                if (r.mode == "FIXED" && r.fixedMinute != null) {
                    formatMinute(r.fixedMinute, timeFormatMode, context)
                } else if (r.offsetMinutes != null) {
                    "+${r.offsetMinutes}m"
                } else "—"
            } else "—"

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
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
