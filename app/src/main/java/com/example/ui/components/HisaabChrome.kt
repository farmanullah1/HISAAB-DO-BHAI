package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisaabTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backTestTag: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = HisaabTheme.colors
    val bannerHost = LocalHisaabBanner.current
    Column(modifier = Modifier.fillMaxWidth()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            navigationIcon = {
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
            },
            actions = actions,
            windowInsets = WindowInsets.statusBars,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = colors.canvas,
                titleContentColor = colors.ink,
                navigationIconContentColor = colors.ink,
                actionIconContentColor = colors.ink
            )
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

data class FilterPillOption<T>(
    val value: T,
    val label: String,
    val count: Int? = null,
    val icon: ImageVector? = null,
    val testTag: String? = null
)

@Composable
fun <T> HisaabFilterRow(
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
            HisaabFilterChip(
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
fun HisaabFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showCheckmarkWhenSelected: Boolean = true
) {
    val colors = HisaabTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val haptics = LocalHaptics.current

    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceRaised,
        animationSpec = tween(if (reduceMotion) 0 else 140),
        label = "filterChipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.outline,
        animationSpec = tween(if (reduceMotion) 0 else 140),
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
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        disabledTextColor = colors.inkSecondary,
        errorTextColor = colors.ink,
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
        disabledContainerColor = colors.surfaceSunken,
        errorContainerColor = colors.surface,
        cursorColor = colors.primary,
        errorCursorColor = colors.error,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.outline,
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
