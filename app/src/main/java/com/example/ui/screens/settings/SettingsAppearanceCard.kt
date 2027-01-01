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
import androidx.compose.material.icons.filled.Translate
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.ui.components.hisaabSwitchColors
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.AmountStyle
import com.example.ui.theme.FontScalePreset
import com.example.ui.theme.GlassIntensityPreset
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.UiDensityPreset

@Composable
fun SettingsAppearanceSectionCard(
    themeMode: ThemeMode,
    amoledMode: Boolean,
    accentPreset: AccentPreset,
    useWallpaperColors: Boolean,
    reduceMotion: Boolean,
    reduceTransparency: Boolean = false,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    glassIntensity: GlassIntensityPreset = if (reduceTransparency) GlassIntensityPreset.SOLID else GlassIntensityPreset.RICH,
    uiDensity: UiDensityPreset = UiDensityPreset.DEFAULT,
    fontScalePreset: FontScalePreset = FontScalePreset.DEFAULT,
    cornerRadius: com.example.core.preferences.CornerRadiusPreset = com.example.core.preferences.CornerRadiusPreset.BALANCED,
    cardSurfaceStyle: com.example.core.preferences.CardSurfaceStyle = com.example.core.preferences.CardSurfaceStyle.HAIRLINE_GLASS,
    backdropStyle: com.example.core.preferences.BackdropStyle = com.example.core.preferences.BackdropStyle.AMBIENT_GLOW,
    fontPreset: com.example.core.preferences.AppFontPreset = com.example.core.preferences.AppFontPreset.JAKARTA_INTER,
    monoNumerals: Boolean = false,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAmoledModeChange: (Boolean) -> Unit,
    onAccentPresetChange: (AccentPreset) -> Unit,
    onUseWallpaperColorsChange: (Boolean) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onReduceTransparencyChange: (Boolean) -> Unit = {},
    onAppLanguageChange: (AppLanguage) -> Unit = {},
    onGlassIntensityChange: (GlassIntensityPreset) -> Unit = {
        onReduceTransparencyChange(it == GlassIntensityPreset.SOLID)
    },
    onUiDensityChange: (UiDensityPreset) -> Unit = {},
    onFontScalePresetChange: (FontScalePreset) -> Unit = {},
    onCornerRadiusChange: (com.example.core.preferences.CornerRadiusPreset) -> Unit = {},
    onCardSurfaceStyleChange: (com.example.core.preferences.CardSurfaceStyle) -> Unit = {},
    onBackdropStyleChange: (com.example.core.preferences.BackdropStyle) -> Unit = {},
    onFontPresetChange: (com.example.core.preferences.AppFontPreset) -> Unit = {},
    onMonoNumeralsChange: (Boolean) -> Unit = {}
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    GlassSectionCard(title = stringResource(R.string.settings_appearance_section)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Translate, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                }
                Text(
                    text = stringResource(R.string.settings_language_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val isSelected = lang == appLanguage
                        Surface(
                            shape = RoundedCornerShape(Radius.m),
                            color = if (isSelected) colors.primaryContainer else glass.subtleFill,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) colors.primary else glass.borderEdge
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Sizes.minTouch)
                                .clip(RoundedCornerShape(Radius.m))
                                .clickable { onAppLanguageChange(lang) }
                                .testTag("language_option_${lang.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = lang.nativeLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (lang.isRtl) "RTL" else "LTR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) colors.primary else colors.inkSecondary
                                )
                            }
                        }
                    }
                }
            }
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
                                    append(" · ")
                                    append(cardSurfaceStyle.label)
                                    append(" · ")
                                    append(fontPreset.label)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    val previewShape = RoundedCornerShape(cornerRadius.mediumDp.dp)
                    val previewBorderWidth = if (cardSurfaceStyle == com.example.core.preferences.CardSurfaceStyle.HIGH_CONTRAST) 1.5.dp else 1.dp
                    val previewBorderColor = if (cardSurfaceStyle == com.example.core.preferences.CardSurfaceStyle.HIGH_CONTRAST) colors.outlineStrong else HisaabTheme.glass.borderEdge
                    val previewFill = when (cardSurfaceStyle) {
                        com.example.core.preferences.CardSurfaceStyle.FLAT_MINIMAL,
                        com.example.core.preferences.CardSurfaceStyle.HIGH_CONTRAST -> colors.surfaceRaised
                        else -> HisaabTheme.glass.cardFill
                    }
                    val previewNumFont = if (monoNumerals) {
                        com.example.ui.theme.JetBrainsMonoFontFamily
                    } else {
                        com.example.ui.theme.fontPairingFor(fontPreset).display
                    }
                    Surface(
                        shape = previewShape,
                        color = previewFill,
                        border = BorderStroke(previewBorderWidth, previewBorderColor),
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
                                    text = "${cornerRadius.label} · ${backdropStyle.label} · ${if (monoNumerals) "Mono" else "Tabular"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "+Rs. 12,500",
                                    style = AmountStyle.small.copy(fontFamily = previewNumFont),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.income
                                )
                                Text(
                                    text = "−Rs. 1,450",
                                    style = AmountStyle.small.copy(fontFamily = previewNumFont),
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
                    val rows = if (maxWidth < 300.dp) {
                        AccentPreset.entries.chunked(2)
                    } else {
                        AccentPreset.entries.chunked(3)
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

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.settings_glass_intensity),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassIntensityPreset.entries.forEach { preset ->
                        PresetChip(
                            label = preset.label,
                            selected = glassIntensity == preset,
                            onClick = { onGlassIntensityChange(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("glass_intensity_${preset.name.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.settings_layout_density),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UiDensityPreset.entries.forEach { preset ->
                        PresetChip(
                            label = preset.label,
                            selected = uiDensity == preset,
                            onClick = { onUiDensityChange(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ui_density_${preset.name.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.settings_text_size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontScalePreset.entries.forEach { preset ->
                        PresetChip(
                            label = preset.label,
                            selected = fontScalePreset == preset,
                            onClick = { onFontScalePresetChange(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("font_scale_${preset.name.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Corner Radius",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.core.preferences.CornerRadiusPreset.entries.forEach { preset ->
                        PresetChip(
                            label = preset.label,
                            selected = cornerRadius == preset,
                            onClick = { onCornerRadiusChange(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("corner_radius_${preset.name.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Card Surface Style",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.core.preferences.CardSurfaceStyle.entries.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { style ->
                                PresetChip(
                                    label = style.label,
                                    selected = cardSurfaceStyle == style,
                                    onClick = { onCardSurfaceStyleChange(style) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("card_style_${style.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Backdrop Atmosphere",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.core.preferences.BackdropStyle.entries.forEach { style ->
                        PresetChip(
                            label = style.label,
                            selected = backdropStyle == style,
                            onClick = { onBackdropStyleChange(style) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("backdrop_style_${style.name.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Typography Pairing",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.core.preferences.AppFontPreset.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { preset ->
                                val isSelected = fontPreset == preset
                                val pairing = com.example.ui.theme.fontPairingFor(preset)
                                Surface(
                                    shape = RoundedCornerShape(Radius.m),
                                    color = if (isSelected) colors.primaryContainer else glass.subtleFill,
                                    border = BorderStroke(
                                        if (isSelected) 2.dp else 1.dp,
                                        if (isSelected) colors.primary else glass.borderEdge
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = Sizes.minTouch)
                                        .clip(RoundedCornerShape(Radius.m))
                                        .clickable { onFontPresetChange(preset) }
                                        .testTag("font_preset_${preset.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = pairing.display),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) colors.onPrimaryContainer else colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = preset.subtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = pairing.body),
                                            color = if (isSelected) colors.onPrimaryContainer else colors.inkSecondary,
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Monospace Numerals",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                    Text(
                        text = "Use JetBrains Mono for hero balances and amounts",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                }
                Switch(
                    checked = monoNumerals,
                    onCheckedChange = onMonoNumeralsChange,
                    colors = hisaabSwitchColors(),
                    modifier = Modifier.testTag("mono_numerals_switch")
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
