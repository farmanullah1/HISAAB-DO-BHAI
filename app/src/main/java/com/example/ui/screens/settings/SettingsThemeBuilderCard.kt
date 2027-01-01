package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.preferences.ContrastHelper
import com.example.core.preferences.CustomThemeOverrides
import com.example.core.preferences.HeaderStyle
import com.example.core.preferences.NavChromeConfig
import com.example.core.preferences.NavIndicatorStyle
import com.example.core.preferences.ScreenCustomizationConfig
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class ColorRole(val label: String) {
    PRIMARY("Primary"),
    ACCENT("Accent"),
    CANVAS("Canvas"),
    CARD("Card"),
    INCOME("Income"),
    EXPENSE("Expense"),
    TRANSFER("Transfer"),
    HERO_TOP("Hero Top"),
    HERO_BOTTOM("Hero Bottom")
}

@Composable
fun StudioLiveMiniPreview(
    overrides: CustomThemeOverrides,
    navChrome: NavChromeConfig,
    screenConfig: ScreenCustomizationConfig,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val angleRad = Math.toRadians(overrides.heroGradientAngleDeg.toDouble())
    val dx = cos(angleRad).toFloat()
    val dy = sin(angleRad).toFloat()
    val heroBrush = remember(colors.heroTop, colors.heroBottom, dx, dy) {
        if (dx >= 0f && dy >= 0f) {
            Brush.linearGradient(listOf(colors.heroTop, colors.heroBottom))
        } else {
            Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom))
        }
    }
    val previewTitle = screenConfig.bookName.ifBlank { "Hisaab Do Bhai" }

    Surface(
        shape = RoundedCornerShape(Radius.l),
        color = colors.canvas,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.outline, RoundedCornerShape(Radius.l))
            .testTag("studio_live_preview")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = when (screenConfig.headerStyle) {
                    HeaderStyle.CENTERED -> Arrangement.Center
                    else -> Arrangement.SpaceBetween
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = if (screenConfig.headerStyle == HeaderStyle.CENTERED) {
                        Alignment.CenterHorizontally
                    } else Alignment.Start
                ) {
                    Text(
                        text = previewTitle,
                        style = if (screenConfig.headerStyle == HeaderStyle.COMPACT) {
                            MaterialTheme.typography.labelLarge
                        } else MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    if (screenConfig.showHeaderSubtitle && screenConfig.headerStyle != HeaderStyle.COMPACT) {
                        Text(
                            text = screenConfig.bookSubtitle.ifBlank { "Live theme preview" },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.m))
                    .background(heroBrush)
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Balance · ${overrides.heroGradientAngleDeg}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onHeroSecondary
                    )
                    Text(
                        text = "Rs. 142,500",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onHero
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("+45,000", style = MaterialTheme.typography.labelSmall, color = colors.onHero)
                        Text("-12,300", style = MaterialTheme.typography.labelSmall, color = colors.onHeroSecondary)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(HisaabTheme.glass.chromeFill)
                    .border(1.dp, HisaabTheme.glass.borderEdge, RoundedCornerShape(Radius.pill))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navChrome.visibleTabs().take(5).forEachIndexed { idx, tab ->
                    val isSelected = idx == 0
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(
                                when {
                                    !isSelected -> Color.Transparent
                                    navChrome.indicatorStyle == NavIndicatorStyle.PILL -> colors.primaryContainer
                                    navChrome.indicatorStyle == NavIndicatorStyle.GLOW -> colors.primary.copy(alpha = 0.16f)
                                    else -> Color.Transparent
                                }
                            )
                            .then(
                                if (isSelected && navChrome.indicatorStyle == NavIndicatorStyle.OUTLINE) {
                                    Modifier.border(1.dp, colors.primary, RoundedCornerShape(Radius.pill))
                                } else Modifier
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        if (isSelected && navChrome.indicatorStyle == NavIndicatorStyle.DOT) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(colors.primary)
                            )
                        }
                        Text(
                            text = tab.displayLabel(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) {
                                if (navChrome.indicatorStyle == NavIndicatorStyle.PILL) colors.onPrimaryContainer else colors.primary
                            } else colors.inkSecondary
                        )
                        if (isSelected && navChrome.indicatorStyle == NavIndicatorStyle.UNDERLINE) {
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .background(colors.primary)
                            )
                        }
                    }
                }
            }
        }
    }
}

private val CategoryQuickSwatches = listOf(
    0xFF157F56.toInt(),
    0xFF176B4B.toInt(),
    0xFF235FC4.toInt(),
    0xFF6D28D9.toInt(),
    0xFFC63B37.toInt(),
    0xFFD97706.toInt(),
    0xFF0E7490.toInt(),
    0xFFBE185D.toInt()
)

@Composable
fun SettingsCustomColorBuilderCard(
    overrides: CustomThemeOverrides,
    onOverridesChange: (CustomThemeOverrides) -> Unit,
    onFeedback: (String) -> Unit,
    categoryNames: List<String> = emptyList()
) {
    val colors = HisaabTheme.colors
    var selectedRole by remember { mutableStateOf(ColorRole.PRIMARY) }
    var editingDarkMode by remember(colors.isDark) { mutableStateOf(colors.isDark) }
    val editDark = overrides.useSeparateDarkOverrides && editingDarkMode

    fun currentArgbFor(role: ColorRole): Int = if (editDark) {
        when (role) {
            ColorRole.PRIMARY -> overrides.darkPrimaryArgb ?: overrides.primaryArgb ?: colors.primary.toArgb()
            ColorRole.ACCENT -> overrides.darkAccentArgb ?: overrides.accentArgb ?: colors.accent.toArgb()
            ColorRole.CANVAS -> overrides.darkCanvasArgb ?: overrides.canvasArgb ?: colors.canvas.toArgb()
            ColorRole.CARD -> overrides.darkSurfaceRaisedArgb ?: overrides.surfaceRaisedArgb ?: colors.surfaceRaised.toArgb()
            ColorRole.INCOME -> overrides.darkIncomeArgb ?: overrides.incomeArgb ?: colors.income.toArgb()
            ColorRole.EXPENSE -> overrides.darkExpenseArgb ?: overrides.expenseArgb ?: colors.expense.toArgb()
            ColorRole.TRANSFER -> overrides.darkTransferArgb ?: overrides.transferArgb ?: colors.transfer.toArgb()
            ColorRole.HERO_TOP -> overrides.darkHeroTopArgb ?: overrides.heroTopArgb ?: colors.heroTop.toArgb()
            ColorRole.HERO_BOTTOM -> overrides.darkHeroBottomArgb ?: overrides.heroBottomArgb ?: colors.heroBottom.toArgb()
        }
    } else {
        when (role) {
            ColorRole.PRIMARY -> overrides.primaryArgb ?: colors.primary.toArgb()
            ColorRole.ACCENT -> overrides.accentArgb ?: colors.accent.toArgb()
            ColorRole.CANVAS -> overrides.canvasArgb ?: colors.canvas.toArgb()
            ColorRole.CARD -> overrides.surfaceRaisedArgb ?: colors.surfaceRaised.toArgb()
            ColorRole.INCOME -> overrides.incomeArgb ?: colors.income.toArgb()
            ColorRole.EXPENSE -> overrides.expenseArgb ?: colors.expense.toArgb()
            ColorRole.TRANSFER -> overrides.transferArgb ?: colors.transfer.toArgb()
            ColorRole.HERO_TOP -> overrides.heroTopArgb ?: colors.heroTop.toArgb()
            ColorRole.HERO_BOTTOM -> overrides.heroBottomArgb ?: colors.heroBottom.toArgb()
        }
    }

    fun applyArgbFor(role: ColorRole, argb: Int?): CustomThemeOverrides = if (editDark) {
        when (role) {
            ColorRole.PRIMARY -> overrides.copy(enabled = true, useSeparateDarkOverrides = true, darkPrimaryArgb = argb)
            ColorRole.ACCENT -> overrides.copy(enabled = true, useSeparateDarkOverrides = true, darkAccentArgb = argb)
            ColorRole.CANVAS -> overrides.copy(enabled = true, useSeparateDarkOverrides = true, darkCanvasArgb = argb)
            ColorRole.CARD -> overrides.copy(enabled = true, useSeparateDarkOverrides = true, darkSurfaceRaisedArgb = argb)
            ColorRole.INCOME -> overrides.copy(enabled = true, useSeparateDarkOverrides = true, darkIncomeArgb = argb)
            ColorRole.EXPENSE -> overrides.copy(enabled = true, useSeparateDarkOverrides = true, darkExpenseArgb = argb)
            ColorRole.TRANSFER -> overrides.copy(enabled = true, useSeparateDarkOverrides = true, darkTransferArgb = argb)
            ColorRole.HERO_TOP -> overrides.copy(enabled = true, useSeparateDarkOverrides = true, darkHeroTopArgb = argb)
            ColorRole.HERO_BOTTOM -> overrides.copy(enabled = true, useSeparateDarkOverrides = true, darkHeroBottomArgb = argb)
        }
    } else {
        when (role) {
            ColorRole.PRIMARY -> overrides.copy(enabled = true, primaryArgb = argb)
            ColorRole.ACCENT -> overrides.copy(enabled = true, accentArgb = argb)
            ColorRole.CANVAS -> overrides.copy(enabled = true, canvasArgb = argb)
            ColorRole.CARD -> overrides.copy(enabled = true, surfaceRaisedArgb = argb)
            ColorRole.INCOME -> overrides.copy(enabled = true, incomeArgb = argb)
            ColorRole.EXPENSE -> overrides.copy(enabled = true, expenseArgb = argb)
            ColorRole.TRANSFER -> overrides.copy(enabled = true, transferArgb = argb)
            ColorRole.HERO_TOP -> overrides.copy(enabled = true, heroTopArgb = argb)
            ColorRole.HERO_BOTTOM -> overrides.copy(enabled = true, heroBottomArgb = argb)
        }
    }

    val activeArgb = currentArgbFor(selectedRole)
    var red by remember(selectedRole, activeArgb) { mutableFloatStateOf(((activeArgb shr 16) and 0xFF).toFloat()) }
    var green by remember(selectedRole, activeArgb) { mutableFloatStateOf(((activeArgb shr 8) and 0xFF).toFloat()) }
    var blue by remember(selectedRole, activeArgb) { mutableFloatStateOf((activeArgb and 0xFF).toFloat()) }
    var hexInput by remember(selectedRole, activeArgb) { mutableStateOf(ContrastHelper.formatHexRgb(activeArgb)) }
    var hexError by remember(selectedRole) { mutableStateOf<String?>(null) }

    val draftArgb = (0xFF shl 24) or (red.roundToInt() shl 16) or (green.roundToInt() shl 8) or blue.roundToInt()
    val pairedBgArgb = when (selectedRole) {
        ColorRole.CANVAS, ColorRole.CARD -> colors.ink.toArgb()
        ColorRole.HERO_TOP, ColorRole.HERO_BOTTOM -> colors.onHero.toArgb()
        else -> colors.canvas.toArgb()
    }
    val ratio = ContrastHelper.contrastRatio(draftArgb, pairedBgArgb)
    val passesAa = ratio >= 4.5

    var glassOpacity by remember(overrides.glassOpacity) { mutableFloatStateOf(overrides.glassOpacity) }
    var borderOpacity by remember(overrides.glassBorderOpacity) { mutableFloatStateOf(overrides.glassBorderOpacity) }
    var elevationScale by remember(overrides.cardElevationScale) { mutableFloatStateOf(overrides.cardElevationScale) }
    var heroAngle by remember(overrides.heroGradientAngleDeg) { mutableFloatStateOf(overrides.heroGradientAngleDeg.toFloat()) }

    GlassSectionCard(
        title = "Custom Hex & Glass Studio"
    ) {
        StudioSwitchRow(
            title = "Enable custom color overrides",
            subtitle = "Layer custom hex/RGB colors on top of your base preset",
            checked = overrides.enabled,
            onCheckedChange = { onOverridesChange(overrides.copy(enabled = it)) },
            testTag = "custom_theme_enabled_switch"
        )

        StudioSwitchRow(
            title = "Separate Light & Dark themes",
            subtitle = "Customize distinct hex palettes for Light and Dark mode",
            checked = overrides.useSeparateDarkOverrides,
            onCheckedChange = { enabled ->
                onOverridesChange(overrides.copy(useSeparateDarkOverrides = enabled))
            },
            testTag = "custom_theme_separate_dark_switch"
        )

        if (overrides.useSeparateDarkOverrides) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = !editingDarkMode,
                    onClick = { editingDarkMode = false },
                    label = { Text("Light palette") },
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("custom_theme_edit_light_chip")
                )
                FilterChip(
                    selected = editingDarkMode,
                    onClick = { editingDarkMode = true },
                    label = { Text("Dark palette") },
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("custom_theme_edit_dark_chip")
                )
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))

        Text("Color role", style = MaterialTheme.typography.labelLarge, color = colors.ink)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ColorRole.entries.forEach { role ->
                FilterChip(
                    selected = selectedRole == role,
                    onClick = { selectedRole = role },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(currentArgbFor(role)))
                                .border(1.dp, colors.outlineStrong, CircleShape)
                        )
                    },
                    label = { Text(role.label) },
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("color_role_${role.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(Radius.s))
                    .background(Color(draftArgb))
                    .border(1.dp, colors.outlineStrong, RoundedCornerShape(Radius.s))
            )
            OutlinedTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val trimmed = raw.take(7)
                    hexInput = trimmed
                    val parsed = ContrastHelper.parseHexRgb(trimmed)
                    if (parsed != null) {
                        hexError = null
                        red = ((parsed shr 16) and 0xFF).toFloat()
                        green = ((parsed shr 8) and 0xFF).toFloat()
                        blue = (parsed and 0xFF).toFloat()
                        onOverridesChange(applyArgbFor(selectedRole, parsed))
                    } else if (trimmed.length >= 6) {
                        hexError = "Use 6-digit hex (e.g. #176B4B)"
                    }
                },
                label = { Text("${selectedRole.label} Hex") },
                singleLine = true,
                isError = hexError != null,
                supportingText = hexError?.let { { Text(it) } },
                modifier = Modifier
                    .weight(1f)
                    .testTag("custom_hex_input")
            )
            TextButton(
                onClick = {
                    onOverridesChange(applyArgbFor(selectedRole, null))
                    onFeedback("${selectedRole.label} reset to preset")
                },
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Reset")
            }
        }

        RgbChannelSlider("Red", red, { red = it; hexInput = ContrastHelper.formatHexRgb((0xFF shl 24) or (it.roundToInt() shl 16) or (green.roundToInt() shl 8) or blue.roundToInt()) }) {
            onOverridesChange(applyArgbFor(selectedRole, draftArgb))
        }
        RgbChannelSlider("Green", green, { green = it; hexInput = ContrastHelper.formatHexRgb((0xFF shl 24) or (red.roundToInt() shl 16) or (it.roundToInt() shl 8) or blue.roundToInt()) }) {
            onOverridesChange(applyArgbFor(selectedRole, draftArgb))
        }
        RgbChannelSlider("Blue", blue, { blue = it; hexInput = ContrastHelper.formatHexRgb((0xFF shl 24) or (red.roundToInt() shl 16) or (green.roundToInt() shl 8) or it.roundToInt()) }) {
            onOverridesChange(applyArgbFor(selectedRole, draftArgb))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.s))
                .background(if (passesAa) colors.success.copy(alpha = 0.12f) else colors.warning.copy(alpha = 0.14f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format(
                    Locale.US,
                    "Contrast %.1f:1 · %s",
                    ratio,
                    if (passesAa) "AA Pass" else "Low Contrast"
                ),
                style = MaterialTheme.typography.labelMedium,
                color = if (passesAa) colors.success else colors.warning,
                fontWeight = FontWeight.SemiBold
            )
            if (!passesAa) {
                TextButton(
                    onClick = {
                        val fixed = ContrastHelper.autoFixForContrast(draftArgb, pairedBgArgb, 4.5)
                        onOverridesChange(applyArgbFor(selectedRole, fixed))
                        onFeedback("Adjusted ${selectedRole.label} for AA contrast")
                    },
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("auto_fix_contrast_button")
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Auto-fix")
                }
            }
        }

        HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Tune, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            Text("Hero Gradient & Glass Depth", style = MaterialTheme.typography.labelLarge, color = colors.ink)
        }

        Text("Hero angle: ${heroAngle.roundToInt()}°", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        Slider(
            value = heroAngle,
            onValueChange = { heroAngle = it },
            valueRange = 0f..360f,
            onValueChangeFinished = {
                onOverridesChange(overrides.copy(heroGradientAngleDeg = heroAngle.roundToInt()))
            }
        )

        StudioSwitchRow(
            title = "Hero gold sheen overlay",
            subtitle = "Subtle luminous sheen across balance hero card",
            checked = overrides.heroSheenEnabled,
            onCheckedChange = { onOverridesChange(overrides.copy(heroSheenEnabled = it)) },
            testTag = "hero_sheen_switch"
        )
        StudioSwitchRow(
            title = "Geometric lattice pattern",
            subtitle = "Islamic star lattice texture inside hero card",
            checked = overrides.heroLatticeEnabled,
            onCheckedChange = { onOverridesChange(overrides.copy(heroLatticeEnabled = it)) },
            testTag = "hero_lattice_switch"
        )

        Text("Glass opacity: ${(glassOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        Slider(
            value = glassOpacity,
            onValueChange = { glassOpacity = it },
            valueRange = 0.25f..1.0f,
            onValueChangeFinished = {
                onOverridesChange(overrides.copy(glassOpacity = glassOpacity))
            }
        )

        Text("Border rim opacity: ${(borderOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        Slider(
            value = borderOpacity,
            onValueChange = { borderOpacity = it },
            valueRange = 0.0f..1.0f,
            onValueChangeFinished = {
                onOverridesChange(overrides.copy(glassBorderOpacity = borderOpacity))
            }
        )

        Text("Card elevation depth: ${String.format(Locale.US, "%.1fx", elevationScale)}", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        Slider(
            value = elevationScale,
            onValueChange = { elevationScale = it },
            valueRange = 0.0f..2.0f,
            onValueChangeFinished = {
                onOverridesChange(overrides.copy(cardElevationScale = elevationScale))
            }
        )

        if (categoryNames.isNotEmpty()) {
            HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
            var selectedCatName by remember(categoryNames) { mutableStateOf(categoryNames.first()) }
            val currentCatKey = selectedCatName.trim().lowercase()
            val currentCatArgb = overrides.resolveCategoryColorArgb(selectedCatName)
            var catHexInput by remember(selectedCatName, currentCatArgb) {
                mutableStateOf(
                    currentCatArgb?.let { ContrastHelper.formatHexRgb(it) }
                        ?: ContrastHelper.formatHexRgb(colors.primary.toArgb())
                )
            }
            var catHexError by remember(selectedCatName) { mutableStateOf<String?>(null) }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.ColorLens, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                Text("Per-Category Colors", style = MaterialTheme.typography.labelLarge, color = colors.ink)
            }
            Text(
                text = "Override chart and budget badge colors for specific categories.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categoryNames.forEach { catName ->
                    val overrideArgb = overrides.resolveCategoryColorArgb(catName)
                    FilterChip(
                        selected = selectedCatName == catName,
                        onClick = { selectedCatName = catName },
                        leadingIcon = if (overrideArgb != null) {
                            {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(overrideArgb))
                                        .border(1.dp, colors.outlineStrong, CircleShape)
                                )
                            }
                        } else null,
                        label = { Text(catName) },
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .testTag("cat_color_chip_${catName.trim().lowercase().replace(' ', '_')}")
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryQuickSwatches.forEach { swatchArgb ->
                    val isSelected = currentCatArgb == swatchArgb
                    Box(
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .clip(CircleShape)
                            .clickable {
                                val nextMap = overrides.categoryColorOverrides.toMutableMap()
                                nextMap[currentCatKey] = swatchArgb
                                onOverridesChange(
                                    overrides.copy(
                                        enabled = true,
                                        categoryColorOverrides = nextMap
                                    ).normalized()
                                )
                                catHexInput = ContrastHelper.formatHexRgb(swatchArgb)
                                catHexError = null
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 30.dp else 26.dp)
                                .clip(CircleShape)
                                .background(Color(swatchArgb))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) colors.ink else colors.outlineStrong,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = catHexInput,
                    onValueChange = { raw ->
                        val trimmed = raw.take(7)
                        catHexInput = trimmed
                        val parsed = ContrastHelper.parseHexRgb(trimmed)
                        if (parsed != null) {
                            catHexError = null
                            val nextMap = overrides.categoryColorOverrides.toMutableMap()
                            nextMap[currentCatKey] = parsed
                            onOverridesChange(
                                overrides.copy(
                                    enabled = true,
                                    categoryColorOverrides = nextMap
                                ).normalized()
                            )
                        } else if (trimmed.length >= 6) {
                            catHexError = "Use 6-digit hex"
                        }
                    },
                    label = { Text("$selectedCatName Hex") },
                    singleLine = true,
                    isError = catHexError != null,
                    supportingText = catHexError?.let { { Text(it) } },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cat_color_hex_input")
                )
                TextButton(
                    onClick = {
                        val nextMap = overrides.categoryColorOverrides.toMutableMap()
                        nextMap.remove(currentCatKey)
                        onOverridesChange(overrides.copy(categoryColorOverrides = nextMap))
                        onFeedback("$selectedCatName color reset")
                    },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Clear")
                }
            }
        }

        OutlinedButton(
            onClick = {
                onOverridesChange(CustomThemeOverrides())
                onFeedback("Custom colors and glass sliders reset")
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .testTag("reset_custom_theme_button")
        ) {
            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Reset Custom Colors & Glass")
        }
    }
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit
) {
    val colors = HisaabTheme.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
            Text("${value.roundToInt()}", style = MaterialTheme.typography.labelSmall, color = colors.ink, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..255f,
            onValueChangeFinished = onFinished
        )
    }
}
