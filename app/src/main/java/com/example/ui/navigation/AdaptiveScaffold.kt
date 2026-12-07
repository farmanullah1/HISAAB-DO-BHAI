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
    val selectedIcon: ImageVector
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
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = Space.l, bottom = barSpace + Space.s)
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

    val rimBrush = remember(glass.borderHighlight, glass.borderEdge, glass.borderShadow) {
        Brush.linearGradient(
            listOf(glass.borderHighlight, glass.borderEdge, glass.borderShadow)
        )
    }

    Surface(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = Space.l, vertical = Space.s)
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag("glass_navigation_bar"),
        shape = RoundedCornerShape(Radius.pill),
        color = glass.chromeFill,
        border = BorderStroke(1.dp, rimBrush),
        shadowElevation = if (c.isDark && c.canvas == Color.Black) 0.dp else Elev.raised
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = Space.s, vertical = Space.xs),
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = isRouteSelected(current, item.route)
                val bg by animateColorAsState(
                    targetValue = if (selected) {
                        c.primaryContainer.copy(alpha = if (glass.isTranslucent) 0.88f else 1f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(if (reduceMotion) 0 else Motion.FAST),
                    label = "navBg"
                )
                val tint = if (selected) c.onPrimaryContainer else c.inkSecondary

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Sizes.minTouch)
                        .clip(RoundedCornerShape(Radius.pill))
                        .background(bg)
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
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(item.label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                NavigationRailItem(
                    selected = selected,
                    onClick = { onNavigate(item.route) },
                    modifier = Modifier.testTag("nav_item_${item.route}"),
                    icon = {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = stringResource(item.label)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(item.label),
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
