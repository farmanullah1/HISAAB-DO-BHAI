package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// Clay Design System - Dynamic Theme Tokens (Adapts to Light / Dark / AMOLED)
val ClayBackground: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.canvas

val ClaySurface: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.surface

val ClaySurfaceElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.surfaceRaised

val ClayTextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.ink

val ClayTextSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.inkSecondary

val ClayTextTertiary: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.inkSecondary.copy(alpha = 0.8f)

// Accents & Borders
val ClayAccentLime: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.accentContainer

val ClayAccentLimeDeep: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.accent

val ClayInkDeep: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.ink

val ClayBorderHairline: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.outline

val ClayPanelBlue: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.primaryContainer.copy(alpha = if (HisaabTheme.colors.isDark) 0.45f else 0.55f)

val ClayPanelCoral: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.expense.copy(alpha = if (HisaabTheme.colors.isDark) 0.16f else 0.10f)

// Financial Semantic Accents (Clay Noor tokens)
val SemanticIncome: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.income

val SemanticExpense: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.expense

val SemanticTransfer: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.transfer

val SemanticWarning: Color
    @Composable
    @ReadOnlyComposable
    get() = HisaabTheme.colors.warning

// Dark Palette Equivalents (Preserved for backwards compatibility)
val DarkClayBackground = HisaabDark.canvas
val DarkClaySurface = HisaabDark.surface
val DarkClaySurfaceElevated = HisaabDark.surfaceRaised
val DarkClayTextPrimary = HisaabDark.ink
val DarkClayTextSecondary = HisaabDark.inkSecondary
val DarkClayTextTertiary = HisaabDark.inkSecondary.copy(alpha = 0.8f)
val DarkClayBorderHairline = HisaabDark.outline
val DarkClayPanelBlue = HisaabDark.primaryContainer
val DarkClayPanelCoral = HisaabDark.expense.copy(alpha = 0.16f)
