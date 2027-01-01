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
import androidx.compose.ui.graphics.lerp
import kotlin.math.pow

enum class AccentPreset(
    val displayName: String,
    val description: String,
    val swatchHex: Long
) {
    SOLAR_GOLD("Solar Gold", "Liquid yellow-gold on white or obsidian", 0xFFE5B420),
    EMERALD_NOOR("Emerald Noor", "Frosted emerald glass & warm ivory", 0xFF176B4B),
    AMBER_SAFFRON("Amber Saffron", "Warm antique gold & sandstone", 0xFFB8740E),
    SLATE_INDIGO("Slate Indigo", "Crisp editorial indigo & cool ink", 0xFF33499E),
    TERRACOTTA_CLAY("Terracotta Clay", "Earthy ceramic terracotta & sand", 0xFFA6462F),
    MIDNIGHT_SAPPHIRE("Sapphire", "Deep ocean blue & silver frost", 0xFF1E5F8C),
    ROSE_QUARTZ("Rose Quartz", "Muted rose plum & warm blush", 0xFF9E3B5C),
    FOREST_PINE("Forest Pine", "Botanical pine & sage mist", 0xFF286144),
    COPPER_BRONZE("Copper", "Brushed bronze & soft cream", 0xFF8C5328)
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

/** Light Liquid Glass — pure white canvas (#FFFFFF) paired with luminous golden-yellow accents. */
val HisaabLight = HisaabColors(
    canvas = Color(0xFFFFFFFF),
    surface = Color(0xFFFAF9F6),
    surfaceRaised = Color(0xFFFFFFFF),
    surfaceSunken = Color(0xFFF3F0E6),
    ink = Color(0xFF151411),
    inkSecondary = Color(0xFF575246),
    outline = Color(0xFFEAE4D5),
    outlineStrong = Color(0xFFD2C8B0),
    primary = Color(0xFF8A6100),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFF0AE),
    onPrimaryContainer = Color(0xFF332400),
    accent = Color(0xFFF5C83B),
    onAccent = Color(0xFF1E1600),
    accentContainer = Color(0xFFFFF5CC),
    income = Color(0xFF157F56),
    expense = Color(0xFFC63B37),
    transfer = Color(0xFF235FC4),
    debt = Color(0xFF1E3A8A),
    committee = Color(0xFF6D28D9),
    charity = Color(0xFF047857),
    prayer = Color(0xFF8A6100),
    warning = Color(0xFF9C5A00),
    error = Color(0xFFC62828),
    success = Color(0xFF157F56),
    heroTop = Color(0xFF855E00),
    heroBottom = Color(0xFF4D3600),
    onHero = Color(0xFFFFFFFF),
    onHeroSecondary = Color(0xFFFFECAB),
    isDark = false
)

/** Dark Liquid Glass — deep obsidian canvas (#0B0B0D) with smoked glass & luminous solar yellow (#F6CA44). */
val HisaabDark = HisaabColors(
    canvas = Color(0xFF0B0B0D),
    surface = Color(0xFF151518),
    surfaceRaised = Color(0xFF1E1E24),
    surfaceSunken = Color(0xFF070709),
    ink = Color(0xFFF7F5EE),
    inkSecondary = Color(0xFFBEB9AC),
    outline = Color(0xFF2D2C28),
    outlineStrong = Color(0xFF4A473E),
    primary = Color(0xFFF6CA44),
    onPrimary = Color(0xFF1C1400),
    primaryContainer = Color(0xFF3F3108),
    onPrimaryContainer = Color(0xFFFFEDA8),
    accent = Color(0xFFFAD868),
    onAccent = Color(0xFF1C1400),
    accentContainer = Color(0xFF33280A),
    income = Color(0xFF32B583),
    expense = Color(0xFFEA726E),
    transfer = Color(0xFF6B9FF0),
    debt = Color(0xFFE8C16A),
    committee = Color(0xFFC8AEF2),
    charity = Color(0xFF7CD4B2),
    prayer = Color(0xFFF6CA44),
    warning = Color(0xFFF2B649),
    error = Color(0xFFF2B8B5),
    success = Color(0xFF32B583),
    heroTop = Color(0xFF523C08),
    heroBottom = Color(0xFF261B03),
    onHero = Color(0xFFFFFDF5),
    onHeroSecondary = Color(0xFFFFE594),
    isDark = true
)

/** True black for AMOLED with crisp 1dp border hierarchy so liquid glass cards remain clearly layered. */
val HisaabAmoled = HisaabDark.copy(
    canvas = Color(0xFF000000),
    surface = Color(0xFF0E0E11),
    surfaceRaised = Color(0xFF18181D),
    surfaceSunken = Color(0xFF050507),
    outline = Color(0xFF262521),
    outlineStrong = Color(0xFF403D35),
    heroTop = Color(0xFF423006),
    heroBottom = Color(0xFF1D1502)
)

fun tokensFor(
    dark: Boolean,
    amoled: Boolean,
    accent: AccentPreset = AccentPreset.SOLAR_GOLD
): HisaabColors {
    val base = when {
        !dark -> HisaabLight
        amoled -> HisaabAmoled
        else -> HisaabDark
    }
    return when (accent) {
        AccentPreset.SOLAR_GOLD -> base
        AccentPreset.EMERALD_NOOR -> if (!dark) base.copy(
            canvas = Color(0xFFF5F6F3),
            surface = Color(0xFFFFFFFF),
            surfaceRaised = Color(0xFFFCFDFA),
            surfaceSunken = Color(0xFFE7EDE8),
            ink = Color(0xFF131B16),
            inkSecondary = Color(0xFF3B4D43),
            outline = Color(0xFFC8D6CC),
            outlineStrong = Color(0xFF9EB3A5),
            primary = Color(0xFF176B4B),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD1ECE0),
            onPrimaryContainer = Color(0xFF073623),
            accent = Color(0xFFD7AD55),
            onAccent = Color(0xFF211700),
            accentContainer = Color(0xFFF9EED2),
            prayer = Color(0xFF0F6B51),
            heroTop = Color(0xFF176B4B),
            heroBottom = Color(0xFF0C422D),
            onHeroSecondary = Color(0xFFA4D7BE)
        ) else base.copy(
            canvas = if (amoled) Color(0xFF000000) else Color(0xFF101512),
            surface = if (amoled) Color(0xFF0A0F0C) else Color(0xFF171E1A),
            surfaceRaised = if (amoled) Color(0xFF131B16) else Color(0xFF202923),
            surfaceSunken = if (amoled) Color(0xFF050806) else Color(0xFF0A0E0B),
            ink = Color(0xFFEEF3EF),
            inkSecondary = Color(0xFFC0CEC4),
            outline = if (amoled) Color(0xFF222E27) else Color(0xFF2D3A32),
            outlineStrong = if (amoled) Color(0xFF394D41) else Color(0xFF475B4E),
            primary = Color(0xFFA4D7BE),
            onPrimary = Color(0xFF072E1E),
            primaryContainer = Color(0xFF164734),
            onPrimaryContainer = Color(0xFFD6F3E4),
            accent = Color(0xFFD7AD55),
            onAccent = Color(0xFF231800),
            accentContainer = Color(0xFF3E3012),
            prayer = Color(0xFF7CCBD6),
            heroTop = if (amoled) Color(0xFF144633) else Color(0xFF195840),
            heroBottom = if (amoled) Color(0xFF081F16) else Color(0xFF0D3022),
            onHeroSecondary = Color(0xFFA4D7BE)
        )
        AccentPreset.AMBER_SAFFRON -> if (!dark) base.copy(
            primary = Color(0xFF9C5E08),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFCE9C8),
            onPrimaryContainer = Color(0xFF4A2B00),
            accent = Color(0xFF176B4B),
            onAccent = Color(0xFFFFFFFF),
            accentContainer = Color(0xFFD1ECE0),
            heroTop = Color(0xFF9E610B),
            heroBottom = Color(0xFF693E04),
            onHeroSecondary = Color(0xFFFCE9C8)
        ) else base.copy(
            primary = Color(0xFFF2BE6B),
            onPrimary = Color(0xFF321E00),
            primaryContainer = Color(0xFF4D330B),
            onPrimaryContainer = Color(0xFFFCE5BE),
            accent = Color(0xFFA4D7BE),
            onAccent = Color(0xFF072E1E),
            accentContainer = Color(0xFF164734),
            heroTop = if (amoled) Color(0xFF47300A) else Color(0xFF5A3C0D),
            heroBottom = if (amoled) Color(0xFF201504) else Color(0xFF332106),
            onHeroSecondary = Color(0xFFF3DEC0)
        )
        AccentPreset.SLATE_INDIGO -> if (!dark) base.copy(
            primary = Color(0xFF2D4394),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFDEE5FF),
            onPrimaryContainer = Color(0xFF102059),
            accent = Color(0xFFD7AD55),
            onAccent = Color(0xFF211700),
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
            accent = Color(0xFF176B4B),
            onAccent = Color(0xFFFFFFFF),
            accentContainer = Color(0xFFD1ECE0),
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
        AccentPreset.MIDNIGHT_SAPPHIRE -> if (!dark) base.copy(
            primary = Color(0xFF195885),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD6EAFB),
            onPrimaryContainer = Color(0xFF0A2B45),
            accent = Color(0xFF3A7CA5),
            onAccent = Color(0xFFFFFFFF),
            accentContainer = Color(0xFFE0F0FC),
            heroTop = Color(0xFF195885),
            heroBottom = Color(0xFF0D304A),
            onHeroSecondary = Color(0xFFCDE6FA)
        ) else base.copy(
            primary = Color(0xFF84C5F5),
            onPrimary = Color(0xFF06263D),
            primaryContainer = Color(0xFF163C59),
            onPrimaryContainer = Color(0xFFD6ECFC),
            accent = Color(0xFF68B0E8),
            onAccent = Color(0xFF052136),
            accentContainer = Color(0xFF132E45),
            heroTop = if (amoled) Color(0xFF12334C) else Color(0xFF194261),
            heroBottom = if (amoled) Color(0xFF071624) else Color(0xFF0C2233),
            onHeroSecondary = Color(0xFFCDE6FA)
        )
        AccentPreset.ROSE_QUARTZ -> if (!dark) base.copy(
            primary = Color(0xFF963455),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFCE0E9),
            onPrimaryContainer = Color(0xFF471124),
            accent = Color(0xFFC45B7E),
            onAccent = Color(0xFFFFFFFF),
            accentContainer = Color(0xFFFBE7EE),
            heroTop = Color(0xFF963455),
            heroBottom = Color(0xFF5A1C32),
            onHeroSecondary = Color(0xFFFCD9E5)
        ) else base.copy(
            primary = Color(0xFFF29BB8),
            onPrimary = Color(0xFF450E22),
            primaryContainer = Color(0xFF591F34),
            onPrimaryContainer = Color(0xFFFCE0E9),
            accent = Color(0xFFEC84A7),
            onAccent = Color(0xFF3E0C1E),
            accentContainer = Color(0xFF471B2A),
            heroTop = if (amoled) Color(0xFF471A2A) else Color(0xFF5C2237),
            heroBottom = if (amoled) Color(0xFF1E0A11) else Color(0xFF30111D),
            onHeroSecondary = Color(0xFFFADAE5)
        )
        AccentPreset.FOREST_PINE -> if (!dark) base.copy(
            primary = Color(0xFF23593D),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD6EDE0),
            onPrimaryContainer = Color(0xFF0C2E1C),
            accent = Color(0xFF498566),
            onAccent = Color(0xFFFFFFFF),
            accentContainer = Color(0xFFE1F2E8),
            heroTop = Color(0xFF23593D),
            heroBottom = Color(0xFF123322),
            onHeroSecondary = Color(0xFFCDE8D8)
        ) else base.copy(
            primary = Color(0xFF8CD1AA),
            onPrimary = Color(0xFF092B19),
            primaryContainer = Color(0xFF1A422D),
            onPrimaryContainer = Color(0xFFD9F2E4),
            accent = Color(0xFF72C296),
            onAccent = Color(0xFF072615),
            accentContainer = Color(0xFF143624),
            heroTop = if (amoled) Color(0xFF153825) else Color(0xFF1E4A32),
            heroBottom = if (amoled) Color(0xFF081A10) else Color(0xFF0E291B),
            onHeroSecondary = Color(0xFFCDE8D8)
        )
        AccentPreset.COPPER_BRONZE -> if (!dark) base.copy(
            primary = Color(0xFF854D23),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFF9E5D5),
            onPrimaryContainer = Color(0xFF402009),
            accent = Color(0xFFB5723D),
            onAccent = Color(0xFFFFFFFF),
            accentContainer = Color(0xFFFAF0E6),
            heroTop = Color(0xFF854D23),
            heroBottom = Color(0xFF4F2B11),
            onHeroSecondary = Color(0xFFF7DEC8)
        ) else base.copy(
            primary = Color(0xFFEAB080),
            onPrimary = Color(0xFF3A1E08),
            primaryContainer = Color(0xFF523017),
            onPrimaryContainer = Color(0xFFFAE5D4),
            accent = Color(0xFFE09F6A),
            onAccent = Color(0xFF331A06),
            accentContainer = Color(0xFF422713),
            heroTop = if (amoled) Color(0xFF452813) else Color(0xFF593419),
            heroBottom = if (amoled) Color(0xFF1D1007) else Color(0xFF2E1A0C),
            onHeroSecondary = Color(0xFFF7DEC8)
        )
    }
}

fun harmonizeWithDynamicScheme(
    dynamicScheme: ColorScheme,
    dark: Boolean,
    amoled: Boolean
): HisaabColors {
    val base = when {
        !dark -> HisaabLight
        amoled -> HisaabAmoled
        else -> HisaabDark
    }

    val canvasColor = if (dark && amoled) base.canvas else lerp(base.canvas, dynamicScheme.background, 0.72f)
    val surfaceColor = if (dark && amoled) base.surface else lerp(base.surface, dynamicScheme.surface, 0.75f)
    val raisedColor = if (dark && amoled) base.surfaceRaised else lerp(base.surfaceRaised, dynamicScheme.surfaceContainerHigh, 0.72f)
    val sunkenColor = if (dark && amoled) base.surfaceSunken else lerp(base.surfaceSunken, dynamicScheme.surfaceContainerHighest, 0.72f)
    val inkColor = if (dark && amoled) {
        base.ink
    } else {
        ensureContrastRatioMulti(
            fg = dynamicScheme.onBackground,
            bgs = listOf(canvasColor, surfaceColor, raisedColor),
            minRatio = 4.5,
            fallback = base.ink
        )
    }
    val inkSecColor = if (dark && amoled) {
        base.inkSecondary
    } else {
        ensureContrastRatioMulti(
            fg = dynamicScheme.onSurfaceVariant,
            bgs = listOf(canvasColor, surfaceColor, raisedColor),
            minRatio = 4.5,
            fallback = inkColor
        )
    }

    val blendedPrimary = lerp(base.primary, dynamicScheme.primary, 0.65f)
    val rawPrimaryColor = ensureContrastRatio(
        fg = blendedPrimary,
        bg = surfaceColor,
        minRatio = 3.0,
        fallback = base.primary
    )
    val primaryColor = nudgeOutOfContrastDeadZone(rawPrimaryColor, preferLighter = dark)
    val onPrimaryColor = ensureContrastRatio(
        fg = dynamicScheme.onPrimary,
        bg = primaryColor,
        minRatio = 4.5,
        fallback = bestInkFor(primaryColor)
    )
    val rawAccentColor = ensureContrastRatio(
        fg = lerp(base.accent, dynamicScheme.secondary, 0.55f),
        bg = surfaceColor,
        minRatio = 3.0,
        fallback = base.accent
    )
    val accentColor = nudgeOutOfContrastDeadZone(rawAccentColor, preferLighter = dark)
    val onAccentColor = ensureContrastRatio(
        fg = dynamicScheme.onSecondary,
        bg = accentColor,
        minRatio = 4.5,
        fallback = bestInkFor(accentColor)
    )

    val rawHeroTop = if (!dark) {
        lerp(primaryColor, Color(0xFF091E15), 0.28f)
    } else {
        lerp(dynamicScheme.primaryContainer, Color(0xFF06120D), if (amoled) 0.42f else 0.18f)
    }
    val heroTopColor = if (relativeLum(rawHeroTop) > 0.16) {
        lerp(rawHeroTop, Color(0xFF07100C), 0.45f)
    } else {
        rawHeroTop
    }
    val heroBottomColor = if (!dark) {
        lerp(heroTopColor, Color(0xFF04110B), 0.36f)
    } else {
        lerp(dynamicScheme.primaryContainer, Color(0xFF020705), if (amoled) 0.70f else 0.48f)
    }
    val onHeroColor = ensureContrastRatioMulti(
        fg = Color.White,
        bgs = listOf(heroTopColor, heroBottomColor),
        minRatio = 4.5,
        fallback = Color.White
    )
    val onHeroSecColor = ensureContrastRatio(
        fg = if (!dark) dynamicScheme.primaryContainer else dynamicScheme.onPrimaryContainer,
        bg = heroTopColor,
        minRatio = 3.0,
        fallback = onHeroColor.copy(alpha = 0.85f)
    )

    return base.copy(
        canvas = canvasColor,
        surface = surfaceColor,
        surfaceRaised = raisedColor,
        surfaceSunken = sunkenColor,
        ink = inkColor,
        inkSecondary = inkSecColor,
        outline = if (dark && amoled) base.outline else lerp(base.outline, dynamicScheme.outlineVariant, 0.65f),
        outlineStrong = if (dark && amoled) base.outlineStrong else lerp(base.outlineStrong, dynamicScheme.outline, 0.65f),
        primary = primaryColor,
        onPrimary = onPrimaryColor,
        primaryContainer = dynamicScheme.primaryContainer,
        onPrimaryContainer = ensureContrastRatio(
            fg = dynamicScheme.onPrimaryContainer,
            bg = dynamicScheme.primaryContainer,
            minRatio = 4.5,
            fallback = bestInkFor(dynamicScheme.primaryContainer)
        ),
        accent = accentColor,
        onAccent = onAccentColor,
        accentContainer = dynamicScheme.secondaryContainer,
        heroTop = heroTopColor,
        heroBottom = heroBottomColor,
        onHero = onHeroColor,
        onHeroSecondary = onHeroSecColor
    )
}

internal fun relativeLum(color: Color): Double {
    fun linear(v: Float): Double {
        val d = v.toDouble()
        return if (d <= 0.04045) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
}

internal fun contrastRatioBetween(c1: Color, c2: Color): Double {
    val l1 = relativeLum(c1)
    val l2 = relativeLum(c2)
    return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
}

private fun bestInkFor(bg: Color): Color {
    val darkInk = Color(0xFF121212)
    return if (contrastRatioBetween(Color.White, bg) >= contrastRatioBetween(darkInk, bg)) {
        Color.White
    } else {
        darkInk
    }
}

private fun nudgeOutOfContrastDeadZone(color: Color, preferLighter: Boolean): Color {
    val lum = relativeLum(color)
    if (lum <= 0.170 || lum >= 0.215) return color
    val target = if (preferLighter) Color.White else Color(0xFF121212)
    for (step in 1..20) {
        val candidate = lerp(color, target, step * 0.04f)
        val cLum = relativeLum(candidate)
        if (cLum <= 0.170 || cLum >= 0.215) return candidate
    }
    return color
}

private fun ensureContrastRatio(
    fg: Color,
    bg: Color,
    minRatio: Double,
    fallback: Color
): Color = ensureContrastRatioMulti(fg, listOf(bg), minRatio, fallback)

private fun ensureContrastRatioMulti(
    fg: Color,
    bgs: List<Color>,
    minRatio: Double,
    fallback: Color
): Color {
    fun passesAll(candidate: Color): Boolean = bgs.all { contrastRatioBetween(candidate, it) >= minRatio }
    if (passesAll(fg)) return fg
    val anchorBg = bgs.firstOrNull() ?: Color.White
    val target = bestInkFor(anchorBg)
    for (step in 1..30) {
        val candidate = lerp(fg, target, step / 30f)
        if (passesAll(candidate)) return candidate
    }
    if (passesAll(fallback)) return fallback
    return if (passesAll(Color.White)) Color.White else Color(0xFF121212)
}

@Composable
fun animateHisaabColors(
    target: HisaabColors,
    reduceMotion: Boolean
): HisaabColors {
    if (reduceMotion) return target
    val spec = tween<Color>(durationMillis = Motion.NORMAL)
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

/**
 * Layers user-configured hex/RGB color overrides on top of the active base palette.
 * Automatically derives accessible on-colors and tinted containers.
 */
fun applyCustomThemeOverrides(
    base: HisaabColors,
    overrides: com.example.core.preferences.CustomThemeOverrides
): HisaabColors {
    if (!overrides.enabled) return base
    fun c(argb: Int?, fallback: Color): Color = if (argb != null) Color(argb) else fallback

    val primaryArgb = overrides.effectivePrimaryArgb(base.isDark)
    val accentArgb = overrides.effectiveAccentArgb(base.isDark)
    val canvasArgb = overrides.effectiveCanvasArgb(base.isDark)
    val surfaceRaisedArgb = overrides.effectiveSurfaceRaisedArgb(base.isDark)
    val incomeArgb = overrides.effectiveIncomeArgb(base.isDark)
    val expenseArgb = overrides.effectiveExpenseArgb(base.isDark)
    val transferArgb = overrides.effectiveTransferArgb(base.isDark)
    val heroTopArgb = overrides.effectiveHeroTopArgb(base.isDark)
    val heroBottomArgb = overrides.effectiveHeroBottomArgb(base.isDark)

    val canvas = c(canvasArgb, base.canvas)
    val surfaceRaised = c(surfaceRaisedArgb, base.surfaceRaised)
    val surface = if (surfaceRaisedArgb != null) lerp(canvas, surfaceRaised, 0.72f) else base.surface
    val surfaceSunken = if (canvasArgb != null) {
        lerp(canvas, if (base.isDark) Color.Black else Color(0xFF151411), if (base.isDark) 0.30f else 0.06f)
    } else base.surfaceSunken

    val ink = if (canvasArgb != null) {
        Color(com.example.core.preferences.ContrastHelper.autoFixForContrast(
            fgArgb = if (base.isDark) 0xFFF7F5EE.toInt() else 0xFF151411.toInt(),
            bgArgb = canvasArgb,
            minRatio = 7.0
        ))
    } else base.ink

    val primary = c(primaryArgb, base.primary)
    val onPrimary = if (primaryArgb != null) {
        Color(com.example.core.preferences.ContrastHelper.bestOnColorArgb(primaryArgb))
    } else base.onPrimary
    val primaryContainer = if (primaryArgb != null) {
        lerp(primary, canvas, if (base.isDark) 0.68f else 0.84f)
    } else base.primaryContainer
    val onPrimaryContainer = if (primaryArgb != null) {
        Color(com.example.core.preferences.ContrastHelper.autoFixForContrast(
            fgArgb = if (base.isDark) 0xFFFFFFFF.toInt() else primaryArgb,
            bgArgb = (0xFF000000.toInt() or ((primaryContainer.red * 255).toInt() shl 16) or ((primaryContainer.green * 255).toInt() shl 8) or (primaryContainer.blue * 255).toInt()),
            minRatio = 4.5
        ))
    } else base.onPrimaryContainer

    val accent = c(accentArgb, base.accent)
    val onAccent = if (accentArgb != null) {
        Color(com.example.core.preferences.ContrastHelper.bestOnColorArgb(accentArgb))
    } else base.onAccent
    val accentContainer = if (accentArgb != null) {
        lerp(accent, canvas, if (base.isDark) 0.72f else 0.86f)
    } else base.accentContainer

    val heroTop = c(heroTopArgb, if (primaryArgb != null) lerp(primary, Color.Black, 0.25f) else base.heroTop)
    val heroBottom = c(heroBottomArgb, if (heroTopArgb != null) lerp(heroTop, Color.Black, 0.42f) else base.heroBottom)
    val heroBgArgb = (0xFF000000.toInt() or ((heroTop.red * 255).toInt() shl 16) or ((heroTop.green * 255).toInt() shl 8) or (heroTop.blue * 255).toInt())
    val onHero = if (heroTopArgb != null || heroBottomArgb != null) {
        Color(com.example.core.preferences.ContrastHelper.bestOnColorArgb(heroBgArgb))
    } else base.onHero
    val onHeroSecondary = if (heroTopArgb != null || heroBottomArgb != null) {
        onHero.copy(alpha = 0.84f)
    } else base.onHeroSecondary

    val income = c(incomeArgb, base.income)
    val expense = c(expenseArgb, base.expense)
    val transfer = c(transferArgb, base.transfer)

    return base.copy(
        canvas = canvas,
        surface = surface,
        surfaceRaised = surfaceRaised,
        surfaceSunken = surfaceSunken,
        ink = ink,
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        accent = accent,
        onAccent = onAccent,
        accentContainer = accentContainer,
        income = income,
        expense = expense,
        transfer = transfer,
        success = if (incomeArgb != null) income else base.success,
        heroTop = heroTop,
        heroBottom = heroBottom,
        onHero = onHero,
        onHeroSecondary = onHeroSecondary
    )
}

fun resolveCategoryColor(
    categoryName: String?,
    defaultColor: Color,
    overrides: com.example.core.preferences.CustomThemeOverrides
): Color {
    val overrideArgb = if (overrides.enabled) overrides.resolveCategoryColorArgb(categoryName) else null
    return if (overrideArgb != null) Color(overrideArgb) else defaultColor
}

/** Convenience accessor: HisaabTheme.colors.income, HisaabTheme.glass.cardFill */
object HisaabTheme {
    val colors: HisaabColors
        @Composable
        @ReadOnlyComposable
        get() = LocalHisaabColors.current

    val glass: HisaabGlassTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalHisaabGlass.current
}
