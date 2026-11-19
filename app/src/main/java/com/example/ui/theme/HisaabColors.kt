package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AccentPreset(
    val displayName: String,
    val description: String,
    val swatchHex: Long
) {
    EMERALD_NOOR("Emerald Noor", "Deep Islamic emerald & warm ivory", 0xFF165B40),
    AMBER_SAFFRON("Amber Saffron", "Warm antique gold & sandstone", 0xFFB8740E),
    SLATE_INDIGO("Slate Indigo", "Crisp editorial indigo & cool ink", 0xFF33499E),
    TERRACOTTA_CLAY("Terracotta Clay", "Earthy ceramic terracotta & sand", 0xFFA6462F)
}

@Immutable
data class HisaabColors(
    val canvas: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val surfaceSunken: Color,
    val ink: Color,
    val inkSecondary: Color,
    val outline: Color,
    val outlineStrong: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val income: Color,
    val expense: Color,
    val transfer: Color,
    val debt: Color,
    val committee: Color,
    val charity: Color,
    val prayer: Color,
    val warning: Color,
    val error: Color,
    val success: Color,
    val heroTop: Color,
    val heroBottom: Color,
    val onHero: Color,
    val onHeroSecondary: Color,
    val isDark: Boolean
) {
    val background: Color get() = canvas
    val danger: Color get() = error
    val surfaceVariant: Color get() = surfaceSunken
}

val HisaabLight = HisaabColors(
    canvas = Color(0xFFF7F3EC),
    surface = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFFFFDF8),
    surfaceSunken = Color(0xFFEFE8DB),
    ink = Color(0xFF1E1A17),
    inkSecondary = Color(0xFF5E5448),
    outline = Color(0xFFE0D5C3),
    outlineStrong = Color(0xFFBFB19B),
    primary = Color(0xFF165B40),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD4EEDB),
    onPrimaryContainer = Color(0xFF093725),
    accent = Color(0xFFD99420),
    onAccent = Color(0xFF2B1C00),
    accentContainer = Color(0xFFFDF0CF),
    income = Color(0xFF1B8054),
    expense = Color(0xFFC84630),
    transfer = Color(0xFF2563EB),
    debt = Color(0xFF1E3A8A),
    committee = Color(0xFF7C3AED),
    charity = Color(0xFF059669),
    prayer = Color(0xFF0D7355),
    warning = Color(0xFFB45309),
    error = Color(0xFFDC2626),
    success = Color(0xFF1B8054),
    heroTop = Color(0xFF165B40),
    heroBottom = Color(0xFF0E3E2B),
    onHero = Color(0xFFFFFFFF),
    onHeroSecondary = Color(0xFFD4EEDB),
    isDark = false
)

val HisaabDark = HisaabColors(
    canvas = Color(0xFF14110E),
    surface = Color(0xFF1D1914),
    surfaceRaised = Color(0xFF27221B),
    surfaceSunken = Color(0xFF0E0C0A),
    ink = Color(0xFFF2EBDD),
    inkSecondary = Color(0xFFBDB1A0),
    outline = Color(0xFF3A332A),
    outlineStrong = Color(0xFF5A4F41),
    primary = Color(0xFF7FD1A8),
    onPrimary = Color(0xFF06281B),
    primaryContainer = Color(0xFF1B4A38),
    onPrimaryContainer = Color(0xFFCFEFDD),
    accent = Color(0xFFE8B84A),
    onAccent = Color(0xFF2A1E00),
    accentContainer = Color(0xFF4A3A10),
    income = Color(0xFF6FD3A0),
    expense = Color(0xFFF0907A),
    transfer = Color(0xFF8FB1E3),
    debt = Color(0xFFE3B866),
    committee = Color(0xFFC4A8EE),
    charity = Color(0xFFEE9DBA),
    prayer = Color(0xFF7CCBD6),
    warning = Color(0xFFF2B65A),
    error = Color(0xFFF2B8B5),
    success = Color(0xFF6FD3A0),
    heroTop = Color(0xFF1F5A44),
    heroBottom = Color(0xFF123B2D),
    onHero = Color(0xFFF4F1E8),
    onHeroSecondary = Color(0xFFC9D8CF),
    isDark = true
)

/** True black for AMOLED with crisp 1dp border hierarchy so cards remain clearly layered. */
val HisaabAmoled = HisaabDark.copy(
    canvas = Color(0xFF000000),
    surface = Color(0xFF0E0D0B),
    surfaceRaised = Color(0xFF171512),
    surfaceSunken = Color(0xFF060504),
    outline = Color(0xFF2F2921),
    outlineStrong = Color(0xFF4C4337),
    heroTop = Color(0xFF17402F),
    heroBottom = Color(0xFF0A1F17)
)

fun tokensFor(
    dark: Boolean,
    amoled: Boolean,
    accent: AccentPreset = AccentPreset.EMERALD_NOOR
): HisaabColors {
    val base = when {
        !dark -> HisaabLight
        amoled -> HisaabAmoled
        else -> HisaabDark
    }
    return when (accent) {
        AccentPreset.EMERALD_NOOR -> base
        AccentPreset.AMBER_SAFFRON -> if (!dark) base.copy(
            primary = Color(0xFF9C5E08),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFCE9C8),
            onPrimaryContainer = Color(0xFF4A2B00),
            accent = Color(0xFF165B40),
            onAccent = Color(0xFFFFFFFF),
            accentContainer = Color(0xFFD9EFE1),
            heroTop = Color(0xFF9E610B),
            heroBottom = Color(0xFF693E04),
            onHeroSecondary = Color(0xFFFCE9C8)
        ) else base.copy(
            primary = Color(0xFFF2BE6B),
            onPrimary = Color(0xFF321E00),
            primaryContainer = Color(0xFF4D330B),
            onPrimaryContainer = Color(0xFFFCE5BE),
            accent = Color(0xFF7FD1A8),
            accentContainer = Color(0xFF173D2E),
            heroTop = if (amoled) Color(0xFF47300A) else Color(0xFF5A3C0D),
            heroBottom = if (amoled) Color(0xFF201504) else Color(0xFF332106),
            onHeroSecondary = Color(0xFFF3DEC0)
        )
        AccentPreset.SLATE_INDIGO -> if (!dark) base.copy(
            primary = Color(0xFF2D4394),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFDEE5FF),
            onPrimaryContainer = Color(0xFF102059),
            accent = Color(0xFFD99420),
            heroTop = Color(0xFF2D4394),
            heroBottom = Color(0xFF1B2B66),
            onHeroSecondary = Color(0xFFD6E0FF)
        ) else base.copy(
            primary = Color(0xFF9CB4FF),
            onPrimary = Color(0xFF0A1D54),
            primaryContainer = Color(0xFF21316E),
            onPrimaryContainer = Color(0xFFDFE7FF),
            heroTop = if (amoled) Color(0xFF1B2754) else Color(0xFF24346E),
            heroBottom = if (amoled) Color(0xFF0C1229) else Color(0xFF141D40),
            onHeroSecondary = Color(0xFFD3DDF7)
        )
        AccentPreset.TERRACOTTA_CLAY -> if (!dark) base.copy(
            primary = Color(0xFF9E3F2A),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFCE0D8),
            onPrimaryContainer = Color(0xFF4D180D),
            accent = Color(0xFF165B40),
            onAccent = Color(0xFFFFFFFF),
            accentContainer = Color(0xFFD7EEE2),
            heroTop = Color(0xFF9E3F2A),
            heroBottom = Color(0xFF692618),
            onHeroSecondary = Color(0xFFFCE0D8)
        ) else base.copy(
            primary = Color(0xFFF29F8A),
            onPrimary = Color(0xFF421208),
            primaryContainer = Color(0xFF572216),
            onPrimaryContainer = Color(0xFFFCDFD7),
            heroTop = if (amoled) Color(0xFF4B1E14) else Color(0xFF5E261A),
            heroBottom = if (amoled) Color(0xFF220D08) else Color(0xFF36140D),
            onHeroSecondary = Color(0xFFF5D7CE)
        )
    }
}

@Composable
fun animateHisaabColors(
    target: HisaabColors,
    reduceMotion: Boolean
): HisaabColors {
    if (reduceMotion) return target
    val spec = tween<Color>(durationMillis = 240)
    return HisaabColors(
        canvas = animateColorAsState(target.canvas, spec, label = "canvas").value,
        surface = animateColorAsState(target.surface, spec, label = "surface").value,
        surfaceRaised = animateColorAsState(target.surfaceRaised, spec, label = "surfaceRaised").value,
        surfaceSunken = animateColorAsState(target.surfaceSunken, spec, label = "surfaceSunken").value,
        ink = animateColorAsState(target.ink, spec, label = "ink").value,
        inkSecondary = animateColorAsState(target.inkSecondary, spec, label = "inkSecondary").value,
        outline = animateColorAsState(target.outline, spec, label = "outline").value,
        outlineStrong = animateColorAsState(target.outlineStrong, spec, label = "outlineStrong").value,
        primary = animateColorAsState(target.primary, spec, label = "primary").value,
        onPrimary = animateColorAsState(target.onPrimary, spec, label = "onPrimary").value,
        primaryContainer = animateColorAsState(target.primaryContainer, spec, label = "primaryContainer").value,
        onPrimaryContainer = animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryContainer").value,
        accent = animateColorAsState(target.accent, spec, label = "accent").value,
        onAccent = animateColorAsState(target.onAccent, spec, label = "onAccent").value,
        accentContainer = animateColorAsState(target.accentContainer, spec, label = "accentContainer").value,
        income = animateColorAsState(target.income, spec, label = "income").value,
        expense = animateColorAsState(target.expense, spec, label = "expense").value,
        transfer = animateColorAsState(target.transfer, spec, label = "transfer").value,
        debt = animateColorAsState(target.debt, spec, label = "debt").value,
        committee = animateColorAsState(target.committee, spec, label = "committee").value,
        charity = animateColorAsState(target.charity, spec, label = "charity").value,
        prayer = animateColorAsState(target.prayer, spec, label = "prayer").value,
        warning = animateColorAsState(target.warning, spec, label = "warning").value,
        error = animateColorAsState(target.error, spec, label = "error").value,
        success = animateColorAsState(target.success, spec, label = "success").value,
        heroTop = animateColorAsState(target.heroTop, spec, label = "heroTop").value,
        heroBottom = animateColorAsState(target.heroBottom, spec, label = "heroBottom").value,
        onHero = animateColorAsState(target.onHero, spec, label = "onHero").value,
        onHeroSecondary = animateColorAsState(target.onHeroSecondary, spec, label = "onHeroSecondary").value,
        isDark = target.isDark
    )
}

val LocalHisaabColors = staticCompositionLocalOf { HisaabLight }

fun HisaabColors.toMaterial(): ColorScheme =
    if (isDark) darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = accentContainer,
        onSecondaryContainer = ink,
        tertiary = prayer,
        onTertiary = onPrimary,
        background = canvas,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surfaceSunken,
        onSurfaceVariant = inkSecondary,
        surfaceContainerLowest = surfaceSunken,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceRaised,
        surfaceContainerHighest = surfaceRaised,
        inverseSurface = ink,
        inverseOnSurface = canvas,
        outline = outlineStrong,
        outlineVariant = outline,
        scrim = Color.Black.copy(alpha = 0.65f),
        error = error,
        onError = Color(0xFF3B0A07),
        errorContainer = Color(0xFF531D1A),
        onErrorContainer = Color(0xFFFCE8E6)
    ) else lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = accentContainer,
        onSecondaryContainer = ink,
        tertiary = prayer,
        onTertiary = onPrimary,
        background = canvas,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surfaceSunken,
        onSurfaceVariant = inkSecondary,
        surfaceContainerLowest = surfaceRaised,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceSunken,
        surfaceContainerHighest = surfaceSunken,
        inverseSurface = ink,
        inverseOnSurface = canvas,
        outline = outlineStrong,
        outlineVariant = outline,
        scrim = Color.Black.copy(alpha = 0.45f),
        error = error,
        onError = Color.White,
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF7F1D1D)
    )

/** Convenience accessor: HisaabTheme.colors.income */
object HisaabTheme {
    val colors: HisaabColors
        @Composable
        @ReadOnlyComposable
        get() = LocalHisaabColors.current
}
