package com.example.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsAppearanceSectionCard(
    themeMode: ThemeMode,
    amoledMode: Boolean,
    accentPreset: AccentPreset,
    useWallpaperColors: Boolean,
    reduceMotion: Boolean,
    reduceTransparency: Boolean = false,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAmoledModeChange: (Boolean) -> Unit,
    onAccentPresetChange: (AccentPreset) -> Unit,
    onUseWallpaperColorsChange: (Boolean) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onReduceTransparencyChange: (Boolean) -> Unit = {}
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    ClaySectionCard(title = "APPEARANCE & THEME") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Choose Light, Dark, or System mode, switch Pure Black AMOLED for OLED battery savings, and customize your accent palette.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )

            Surface(
                shape = RoundedCornerShape(Radius.m),
                color = colors.canvas,
                border = BorderStroke(1.dp, glass.borderEdge),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isWallpaperActive = useWallpaperColors && Build.VERSION.SDK_INT >= 31
                        Text(
                            text = if (isWallpaperActive) {
                                "LIVE PREVIEW · WALLPAPER"
                            } else {
                                "LIVE PREVIEW · ${accentPreset.displayName.uppercase()}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(9999.dp),
                            color = colors.primaryContainer
                        ) {
                            Text(
                                text = buildString {
                                    append(if (colors.isDark) (if (amoledMode) "AMOLED" else "Dark") else "Light")
                                    append(if (reduceTransparency) " · Solid" else " · Glass")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HisaabTheme.glass.cardFill,
                        border = BorderStroke(1.dp, HisaabTheme.glass.borderEdge),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Cash Wallet",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink
                                )
                                Text(
                                    text = "Sample card contrast check",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "+Rs. 12,500",
                                    style = AmountStyle.small,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.income
                                )
                                Text(
                                    text = "−Rs. 1,450",
                                    style = AmountStyle.small,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.expense
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeChoiceTile(
                    title = "Light",
                    subtitle = "Default",
                    icon = Icons.Default.LightMode,
                    isSelected = themeMode == ThemeMode.LIGHT,
                    onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_light_button")
                )

                ThemeChoiceTile(
                    title = "Dark",
                    subtitle = "Low light",
                    icon = Icons.Default.DarkMode,
                    isSelected = themeMode == ThemeMode.DARK,
                    onClick = { onThemeModeChange(ThemeMode.DARK) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_dark_button")
                )

                ThemeChoiceTile(
                    title = "System",
                    subtitle = "Auto sync",
                    icon = Icons.Default.BrightnessAuto,
                    isSelected = themeMode == ThemeMode.SYSTEM,
                    onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_system_button")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Accent Palette",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val rows = if (maxWidth < 340.dp) {
                        AccentPreset.entries.chunked(2)
                    } else {
                        listOf(AccentPreset.entries)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowPresets.forEach { preset ->
                                    val isSelected = accentPreset == preset
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = Sizes.minTouch)
                                            .clip(RoundedCornerShape(Radius.m))
                                            .background(
                                                if (isSelected) {
                                                    colors.primaryContainer.copy(alpha = if (glass.isTranslucent) 0.9f else 1f)
                                                } else {
                                                    glass.subtleFill
                                                }
                                            )
                                            .border(
                                                if (isSelected) 2.dp else 1.dp,
                                                if (isSelected) colors.primary else glass.borderEdge,
                                                RoundedCornerShape(Radius.m)
                                            )
                                            .clickable { onAccentPresetChange(preset) }
                                            .padding(vertical = 10.dp, horizontal = 6.dp)
                                            .testTag("accent_preset_${preset.name.lowercase()}"),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color(preset.swatchHex))
                                                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = preset.displayName.substringBefore(' '),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(Radius.m))
                    .background(glass.subtleFill)
                    .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Contrast,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Pure Black AMOLED Theme",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                        Text(
                            text = "Pitch black background for OLED battery savings",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
                Switch(
                    checked = amoledMode,
                    onCheckedChange = { onAmoledModeChange(it) },
                    colors = hisaabSwitchColors(),
                    modifier = Modifier.testTag("amoled_mode_switch")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(Radius.m))
                    .background(glass.subtleFill)
                    .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.SlowMotionVideo,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Reduce Motion",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                        Text(
                            text = "Instant theme & progress transitions without animation",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
                Switch(
                    checked = reduceMotion,
                    onCheckedChange = { onReduceMotionChange(it) },
                    colors = hisaabSwitchColors(),
                    modifier = Modifier.testTag("reduce_motion_switch")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.minTouch)
                    .clip(RoundedCornerShape(Radius.m))
                    .background(glass.subtleFill)
                    .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.LayersClear,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Solid Surfaces (Reduce Transparency)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                        Text(
                            text = "Use crisp opaque cards instead of frosted glass translucency",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                }
                Switch(
                    checked = reduceTransparency,
                    onCheckedChange = { onReduceTransparencyChange(it) },
                    colors = hisaabSwitchColors(),
                    modifier = Modifier.testTag("reduce_transparency_switch")
                )
            }

            if (Build.VERSION.SDK_INT >= 31) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.m))
                        .background(glass.subtleFill)
                        .border(1.dp, glass.borderEdge, RoundedCornerShape(Radius.m))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wallpaper Dynamic Colors",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                        Text(
                            text = "Harmonize primary surfaces and accents with your device wallpaper",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                    Switch(
                        checked = useWallpaperColors,
                        onCheckedChange = { onUseWallpaperColorsChange(it) },
                        colors = hisaabSwitchColors()
                    )
                }
            }
        }
    }
}
