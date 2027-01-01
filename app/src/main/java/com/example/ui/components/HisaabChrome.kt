package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.preferences.HeaderStyle
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalNavChromeConfig
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LocalScreenCustomization
import com.example.ui.theme.LocalStudioNav
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backTestTag: String? = null,
    showSettingsFallback: Boolean = true,
    customizeStudioTab: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val bannerHost = LocalHisaabBanner.current
    val screenConfig = LocalScreenCustomization.current
    val navChrome = LocalNavChromeConfig.current
    val studioNav = LocalStudioNav.current
    val showSubtitle = !subtitle.isNullOrBlank() && screenConfig.showHeaderSubtitle && screenConfig.headerStyle != HeaderStyle.COMPACT
    val effectiveActions: @Composable RowScope.() -> Unit = {
        actions()
        if (customizeStudioTab != null) {
            IconButton(
                onClick = { studioNav.onOpenStudioTab(customizeStudioTab) },
                modifier = Modifier
                    .size(Sizes.minTouch)
                    .testTag("topbar_customize_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Customize this screen",
                    tint = colors.inkSecondary
                )
            }
        }
        if (showSettingsFallback && navChrome.isSettingsHiddenFromBar) {
            IconButton(
                onClick = studioNav.onOpenSettings,
                modifier = Modifier
                    .size(Sizes.minTouch)
                    .testTag("topbar_settings_fallback_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Open Settings",
                    tint = colors.ink
                )
            }
        }
    }
    val barColors = TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        titleContentColor = colors.ink,
        navigationIconContentColor = colors.ink,
        actionIconContentColor = colors.ink
    )
    val titleSlot: @Composable () -> Unit = {
        Column(
            horizontalAlignment = if (screenConfig.headerStyle == HeaderStyle.CENTERED) {
                Alignment.CenterHorizontally
            } else {
                Alignment.Start
            }
        ) {
            Text(
                text = title,
                style = if (screenConfig.headerStyle == HeaderStyle.COMPACT) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.titleLarge
                },
                fontWeight = FontWeight.Bold,
                color = colors.ink,
                textAlign = if (screenConfig.headerStyle == HeaderStyle.CENTERED) TextAlign.Center else TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showSubtitle) {
                Text(
                    text = subtitle.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary,
                    textAlign = if (screenConfig.headerStyle == HeaderStyle.CENTERED) TextAlign.Center else TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
    val navIconSlot: @Composable () -> Unit = {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(Sizes.minTouch)
                    .then(if (backTestTag != null) Modifier.testTag(backTestTag) else Modifier)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.ink
                )
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(glass.chromeFill)
    ) {
        if (screenConfig.headerStyle == HeaderStyle.CENTERED) {
            CenterAlignedTopAppBar(
                title = titleSlot,
                navigationIcon = navIconSlot,
                actions = effectiveActions,
                windowInsets = WindowInsets.statusBars,
                colors = barColors
            )
        } else {
            TopAppBar(
                title = titleSlot,
                navigationIcon = navIconSlot,
                actions = effectiveActions,
                windowInsets = WindowInsets.statusBars,
                colors = barColors
            )
        }
        HorizontalDivider(
            thickness = 0.75.dp,
            color = glass.borderEdge.copy(alpha = 0.65f)
        )
        if (bannerHost != null) {
            GlobalErrorBanner(
                banner = bannerHost.banner,
                onRetry = bannerHost.onRetry,
                onDismiss = bannerHost.onDismiss,
                inline = true
            )
        }
    }
}

@Composable
fun HisaabTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backTestTag: String? = null,
    showSettingsFallback: Boolean = true,
    customizeStudioTab: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) = GlassTopBar(
    title = title,
    subtitle = subtitle,
    onBack = onBack,
    backTestTag = backTestTag,
    showSettingsFallback = showSettingsFallback,
    customizeStudioTab = customizeStudioTab,
    actions = actions
)

data class FilterPillOption<T>(
    val value: T,
    val label: String,
    val count: Int? = null,
    val icon: ImageVector? = null,
    val testTag: String? = null
)

@Composable
fun <T> GlassFilterRow(
    options: List<FilterPillOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = Space.l),
    showResetPill: Boolean = false,
    onReset: (() -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(options, key = { index, item -> "${index}_${item.label}" }) { _, opt ->
            GlassFilterChip(
                label = if (opt.count != null) "${opt.label} (${opt.count})" else opt.label,
                selected = selectedValue == opt.value,
                leadingIcon = opt.icon,
                onClick = { onSelect(opt.value) },
                modifier = if (opt.testTag != null) Modifier.testTag(opt.testTag) else Modifier
            )
        }
        if (showResetPill && onReset != null) {
            item(key = "filter_reset_pill") {
                Box(
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(Radius.pill),
                        color = colors.error.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(Radius.pill))
                            .clickable(onClick = onReset)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Space.m, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun <T> HisaabFilterRow(
    options: List<FilterPillOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = Space.l),
    showResetPill: Boolean = false,
    onReset: (() -> Unit)? = null
) = GlassFilterRow(
    options = options,
    selectedValue = selectedValue,
    onSelect = onSelect,
    modifier = modifier,
    contentPadding = contentPadding,
    showResetPill = showResetPill,
    onReset = onReset
)

@Composable
fun GlassFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showCheckmarkWhenSelected: Boolean = true
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val reduceMotion = LocalReduceMotion.current
    val haptics = LocalHaptics.current

    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else glass.subtleFill,
        animationSpec = tween(if (reduceMotion) 0 else Motion.FAST),
        label = "filterChipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else glass.borderEdge,
        animationSpec = tween(if (reduceMotion) 0 else Motion.FAST),
        label = "filterChipBorder"
    )
    val contentColor = if (selected) colors.onPrimaryContainer else colors.inkSecondary

    Box(
        modifier = modifier
            .heightIn(min = Sizes.minTouch)
            .clip(RoundedCornerShape(Radius.pill))
            .clickable(role = Role.Tab) {
                haptics?.tick()
                onClick()
            }
            .semantics { this.selected = selected }
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(Radius.pill),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selected && showCheckmarkWhenSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(14.dp)
                    )
                } else if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun HisaabFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showCheckmarkWhenSelected: Boolean = true
) = GlassFilterChip(
    label = label,
    selected = selected,
    onClick = onClick,
    modifier = modifier,
    leadingIcon = leadingIcon,
    showCheckmarkWhenSelected = showCheckmarkWhenSelected
)

/**
 * Reusable Frosted Emerald Glass text input using central [hisaabOutlinedTextFieldColors]
 * and consistent inline validation display.
 */
@Composable
fun GlassInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorText: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            isError = !errorText.isNullOrBlank(),
            singleLine = singleLine,
            maxLines = maxLines,
            enabled = enabled,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            shape = RoundedCornerShape(Radius.m),
            colors = hisaabOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        InlineErrorText(error = errorText)
    }
}

/**
 * Frosted glass snackbar surface matching [GlobalErrorBanner] visual tokens.
 */
@Composable
fun GlassSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val accent = if (isError) colors.error else colors.primary
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.l, vertical = Space.s),
        shape = RoundedCornerShape(Radius.m),
        color = glass.chromeFill,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.m, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = colors.ink,
                modifier = Modifier.weight(1f)
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                TextButton(onClick = onAction) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
        }
    }
}

@Composable
fun InlineErrorText(
    error: String?,
    modifier: Modifier = Modifier
) {
    if (error.isNullOrBlank()) return
    Text(
        text = error,
        style = MaterialTheme.typography.bodySmall,
        color = HisaabTheme.colors.error,
        modifier = modifier.padding(top = 4.dp, start = 4.dp)
    )
}

@Composable
fun hisaabOutlinedTextFieldColors(): TextFieldColors {
    val colors = HisaabTheme.colors
    val glass = HisaabTheme.glass
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        disabledTextColor = colors.inkSecondary,
        errorTextColor = colors.ink,
        focusedContainerColor = glass.inputFill,
        unfocusedContainerColor = glass.inputFill,
        disabledContainerColor = colors.surfaceSunken,
        errorContainerColor = glass.inputFill,
        cursorColor = colors.primary,
        errorCursorColor = colors.error,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = glass.borderEdge,
        disabledBorderColor = colors.outline.copy(alpha = 0.5f),
        errorBorderColor = colors.error,
        focusedLabelColor = colors.primary,
        unfocusedLabelColor = colors.inkSecondary,
        disabledLabelColor = colors.inkSecondary,
        errorLabelColor = colors.error,
        focusedPlaceholderColor = colors.inkSecondary,
        unfocusedPlaceholderColor = colors.inkSecondary,
        focusedLeadingIconColor = colors.primary,
        unfocusedLeadingIconColor = colors.inkSecondary,
        focusedTrailingIconColor = colors.primary,
        unfocusedTrailingIconColor = colors.inkSecondary,
        focusedSupportingTextColor = colors.inkSecondary,
        unfocusedSupportingTextColor = colors.inkSecondary,
        errorSupportingTextColor = colors.error
    )
}

@Composable
fun hisaabSwitchColors(): SwitchColors {
    val colors = HisaabTheme.colors
    return SwitchDefaults.colors(
        checkedThumbColor = colors.onPrimary,
        checkedTrackColor = colors.primary,
        checkedBorderColor = colors.primary,
        uncheckedThumbColor = colors.inkSecondary,
        uncheckedTrackColor = colors.surfaceSunken,
        uncheckedBorderColor = colors.outlineStrong
    )
}
