package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.LocalHaptics
import com.example.ui.theme.Elev
import com.example.ui.theme.GlassAtmosphereBackdrop
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.WindowClass
import com.example.ui.theme.isShortHeight
import com.example.ui.theme.rememberWindowClass

data class NavItem(
    val route: String,
    @param:StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val customLabel: String = ""
)

@Composable
fun AdaptiveScaffold(
    items: List<NavItem>,
    currentRoute: String?,
    showNavigationChrome: Boolean,
    onNavigate: (String) -> Unit,
    fab: @Composable () -> Unit = {},
    railHeader: @Composable ColumnScope.() -> Unit = {},
    content: @Composable (contentPadding: PaddingValues) -> Unit
) {
    val cls = rememberWindowClass()
    val short = isShortHeight()
    val c = HisaabTheme.colors

    CompositionLocalProvider(LocalContentColor provides c.ink) {
        if (cls == WindowClass.Compact && !short) {
            val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val barSpace = if (showNavigationChrome) {
                navInset + Sizes.navBar + Space.m
            } else {
                0.dp
            }
            Box(modifier = Modifier.fillMaxSize()) {
                GlassAtmosphereBackdrop()

                content(PaddingValues(bottom = barSpace))

                if (showNavigationChrome) {
                    val fabPosition = com.example.ui.theme.LocalNavChromeConfig.current.fabPosition
                    val fabAlignment = when (fabPosition) {
                        com.example.core.preferences.FabPosition.START -> Alignment.BottomStart
                        com.example.core.preferences.FabPosition.CENTER -> Alignment.BottomCenter
                        com.example.core.preferences.FabPosition.END -> Alignment.BottomEnd
                    }
                    Box(
                        modifier = Modifier
                            .align(fabAlignment)
                            .padding(
                                start = if (fabPosition == com.example.core.preferences.FabPosition.START) Space.l else 0.dp,
                                end = if (fabPosition == com.example.core.preferences.FabPosition.END) Space.l else 0.dp,
                                bottom = barSpace + Space.s
                            )
                    ) {
                        fab()
                    }
                }

                AnimatedVisibility(
                    visible = showNavigationChrome,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    GlassNavigationBar(
                        items = items,
                        current = currentRoute,
                        onNavigate = onNavigate
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                GlassAtmosphereBackdrop()
                Row(modifier = Modifier.fillMaxSize()) {
                    if (showNavigationChrome) {
                        GlassNavigationRail(
                            items = items,
                            currentRoute = currentRoute,
                            onNavigate = onNavigate,
                            fab = fab,
                            railHeader = railHeader,
                            expanded = cls == WindowClass.Expanded
                        )
                    }
                    val railBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        content(PaddingValues(bottom = railBottomInset))
                    }
                }
            }
        }
    }
}

@Composable
fun GlassNavigationBar(
    items: List<NavItem>,
    current: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val reduceMotion = LocalReduceMotion.current
    val haptics = LocalHaptics.current
    val navBarStyle = com.example.ui.theme.LocalNavBarStyle.current

    val rimBrush = remember(glass.borderHighlight, glass.borderEdge, glass.borderShadow) {
        Brush.linearGradient(
            listOf(glass.borderHighlight, glass.borderEdge, glass.borderShadow)
        )
    }

    Surface(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = Space.xl, vertical = Space.s)
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .heightIn(min = if (navBarStyle == com.example.core.preferences.NavBarStyle.COMPACT_ICONS) 52.dp else 60.dp)
            .testTag("glass_navigation_bar"),
        shape = RoundedCornerShape(Radius.pill),
        color = glass.chromeFill,
        border = BorderStroke(1.dp, rimBrush),
        shadowElevation = if (c.isDark && c.canvas == Color.Black) 0.dp else Elev.raised
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (navBarStyle == com.example.core.preferences.NavBarStyle.COMPACT_ICONS) 52.dp else 60.dp)
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val indicatorStyle = com.example.ui.theme.LocalNavChromeConfig.current.indicatorStyle
            items.forEach { item ->
                val selected = isRouteSelected(current, item.route)
                val resolvedLabel = item.customLabel.trim().ifBlank { stringResource(item.label) }
                val bg by animateColorAsState(
                    targetValue = when {
                        !selected -> Color.Transparent
                        indicatorStyle == com.example.core.preferences.NavIndicatorStyle.PILL ->
                            c.primaryContainer.copy(alpha = if (glass.isTranslucent) 0.90f else 1f)
                        indicatorStyle == com.example.core.preferences.NavIndicatorStyle.GLOW ->
                            c.primary.copy(alpha = 0.16f)
                        else -> Color.Transparent
                    },
                    animationSpec = tween(if (reduceMotion) 0 else Motion.FAST),
                    label = "navBg"
                )
                val tint = if (selected) {
                    if (indicatorStyle == com.example.core.preferences.NavIndicatorStyle.PILL) c.onPrimaryContainer else c.primary
                } else c.inkSecondary
                val showLabel = when (navBarStyle) {
                    com.example.core.preferences.NavBarStyle.LABELS -> true
                    com.example.core.preferences.NavBarStyle.COMPACT_ICONS -> false
                    com.example.core.preferences.NavBarStyle.ACTIVE_ONLY -> selected
                }
                val outlineModifier = if (selected && indicatorStyle == com.example.core.preferences.NavIndicatorStyle.OUTLINE) {
                    Modifier.background(c.primary.copy(alpha = 0.06f), RoundedCornerShape(Radius.pill))
                } else Modifier

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(bg)
                        .then(outlineModifier)
                        .then(
                            if (selected && indicatorStyle == com.example.core.preferences.NavIndicatorStyle.OUTLINE) {
                                Modifier.padding(1.dp)
                            } else Modifier
                        )
                        .clickable(role = Role.Tab) {
                            haptics?.tick()
                            onNavigate(item.route)
                        }
                        .semantics { this.selected = selected }
                        .testTag("nav_item_${item.route}")
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (selected && indicatorStyle == com.example.core.preferences.NavIndicatorStyle.DOT) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(c.primary)
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.icon,
                        contentDescription = if (showLabel) null else resolvedLabel,
                        tint = tint,
                        modifier = Modifier.size(if (showLabel) 20.dp else 22.dp)
                    )
                    if (showLabel) {
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = resolvedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (selected && indicatorStyle == com.example.core.preferences.NavIndicatorStyle.UNDERLINE) {
                        Spacer(Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(c.primary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlassNavigationRail(
    items: List<NavItem>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    fab: @Composable () -> Unit,
    railHeader: @Composable ColumnScope.() -> Unit,
    expanded: Boolean,
    modifier: Modifier = Modifier
) {
    val c = HisaabTheme.colors
    val glass = HisaabTheme.glass
    val railWidth = if (expanded) 104.dp else 80.dp

    Row(modifier = modifier.fillMaxHeight()) {
        NavigationRail(
            modifier = Modifier.width(railWidth),
            containerColor = glass.chromeFill,
            contentColor = c.ink,
            header = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Space.m),
                    modifier = Modifier.padding(vertical = Space.s)
                ) {
                    fab()
                    railHeader()
                }
            }
        ) {
            Spacer(Modifier.height(Space.m))
            items.forEach { item ->
                val selected = isRouteSelected(currentRoute, item.route)
                val resolvedLabel = item.customLabel.trim().ifBlank { stringResource(item.label) }
                NavigationRailItem(
                    selected = selected,
                    onClick = { onNavigate(item.route) },
                    modifier = Modifier.testTag("nav_item_${item.route}"),
                    icon = {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = resolvedLabel
                        )
                    },
                    label = {
                        Text(
                            text = resolvedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = c.onPrimaryContainer,
                        selectedTextColor = c.onPrimaryContainer,
                        indicatorColor = c.primaryContainer,
                        unselectedIconColor = c.inkSecondary,
                        unselectedTextColor = c.inkSecondary
                    )
                )
            }
        }
        VerticalDivider(
            thickness = 0.75.dp,
            color = glass.borderEdge.copy(alpha = 0.7f)
        )
    }
}

private fun isRouteSelected(currentRoute: String?, itemRoute: String): Boolean {
    if (currentRoute == null) return false
    return currentRoute == itemRoute ||
        currentRoute.startsWith("$itemRoute/") ||
        currentRoute.startsWith("$itemRoute?")
}
