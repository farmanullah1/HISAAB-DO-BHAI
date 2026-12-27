package com.example.widget

import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import com.example.ui.theme.HisaabAmoled
import com.example.ui.theme.HisaabLight

data class WidgetPalette(
    val canvas: ColorProvider,
    val surfaceSunken: ColorProvider,
    val rowHighlight: ColorProvider,
    val onPrimaryContainer: ColorProvider,
    val outline: ColorProvider,
    val ink: ColorProvider,
    val inkSecondary: ColorProvider,
    val prayer: ColorProvider,
    val primary: ColorProvider,
    val accent: ColorProvider,
    val accentContainer: ColorProvider,
    val onAccentContainer: ColorProvider,
    val warning: ColorProvider,
    val expense: ColorProvider,
    val income: ColorProvider,
    val transfer: ColorProvider,
    val debt: ColorProvider,
    val onTile: ColorProvider
)

object WidgetColors {
    val canvas = ColorProvider(day = HisaabLight.surface, night = HisaabAmoled.surfaceRaised)
    val surfaceSunken = ColorProvider(day = HisaabLight.surfaceSunken, night = HisaabAmoled.surface)
    val rowHighlight = ColorProvider(day = HisaabLight.primaryContainer, night = HisaabAmoled.primaryContainer)
    val onPrimaryContainer = ColorProvider(day = HisaabLight.onPrimaryContainer, night = HisaabAmoled.onPrimaryContainer)
    val outline = ColorProvider(day = HisaabLight.outline, night = HisaabAmoled.outline)
    val ink = ColorProvider(day = HisaabLight.ink, night = HisaabAmoled.ink)
    val inkSecondary = ColorProvider(day = HisaabLight.inkSecondary, night = HisaabAmoled.inkSecondary)
    val prayer = ColorProvider(day = HisaabLight.prayer, night = HisaabAmoled.prayer)
    val primary = ColorProvider(day = HisaabLight.primary, night = HisaabAmoled.primary)
    val accent = ColorProvider(day = HisaabLight.accent, night = HisaabAmoled.accent)
    val accentContainer = ColorProvider(day = HisaabLight.accentContainer, night = HisaabAmoled.accentContainer)
    val onAccentContainer = ColorProvider(day = HisaabLight.ink, night = HisaabAmoled.accent)
    val warning = ColorProvider(day = HisaabLight.warning, night = HisaabAmoled.warning)
    val expense = ColorProvider(day = HisaabLight.expense, night = HisaabAmoled.expense)
    val income = ColorProvider(day = HisaabLight.income, night = HisaabAmoled.income)
    val transfer = ColorProvider(day = HisaabLight.transfer, night = HisaabAmoled.transfer)
    val debt = ColorProvider(day = HisaabLight.debt, night = HisaabAmoled.debt)
    val onTile = ColorProvider(day = HisaabLight.onPrimary, night = HisaabAmoled.canvas)

    private val autoPalette = WidgetPalette(
        canvas = canvas,
        surfaceSunken = surfaceSunken,
        rowHighlight = rowHighlight,
        onPrimaryContainer = onPrimaryContainer,
        outline = outline,
        ink = ink,
        inkSecondary = inkSecondary,
        prayer = prayer,
        primary = primary,
        accent = accent,
        accentContainer = accentContainer,
        onAccentContainer = onAccentContainer,
        warning = warning,
        expense = expense,
        income = income,
        transfer = transfer,
        debt = debt,
        onTile = onTile
    )

    private val lightPalette = WidgetPalette(
        canvas = ColorProvider(day = HisaabLight.surface, night = HisaabLight.surface),
        surfaceSunken = ColorProvider(day = HisaabLight.surfaceSunken, night = HisaabLight.surfaceSunken),
        rowHighlight = ColorProvider(day = HisaabLight.primaryContainer, night = HisaabLight.primaryContainer),
        onPrimaryContainer = ColorProvider(day = HisaabLight.onPrimaryContainer, night = HisaabLight.onPrimaryContainer),
        outline = ColorProvider(day = HisaabLight.outline, night = HisaabLight.outline),
        ink = ColorProvider(day = HisaabLight.ink, night = HisaabLight.ink),
        inkSecondary = ColorProvider(day = HisaabLight.inkSecondary, night = HisaabLight.inkSecondary),
        prayer = ColorProvider(day = HisaabLight.prayer, night = HisaabLight.prayer),
        primary = ColorProvider(day = HisaabLight.primary, night = HisaabLight.primary),
        accent = ColorProvider(day = HisaabLight.accent, night = HisaabLight.accent),
        accentContainer = ColorProvider(day = HisaabLight.accentContainer, night = HisaabLight.accentContainer),
        onAccentContainer = ColorProvider(day = HisaabLight.ink, night = HisaabLight.ink),
        warning = ColorProvider(day = HisaabLight.warning, night = HisaabLight.warning),
        expense = ColorProvider(day = HisaabLight.expense, night = HisaabLight.expense),
        income = ColorProvider(day = HisaabLight.income, night = HisaabLight.income),
        transfer = ColorProvider(day = HisaabLight.transfer, night = HisaabLight.transfer),
        debt = ColorProvider(day = HisaabLight.debt, night = HisaabLight.debt),
        onTile = ColorProvider(day = HisaabLight.onPrimary, night = HisaabLight.onPrimary)
    )

    private val amoledPalette = WidgetPalette(
        canvas = ColorProvider(day = HisaabAmoled.surfaceRaised, night = HisaabAmoled.surfaceRaised),
        surfaceSunken = ColorProvider(day = HisaabAmoled.surface, night = HisaabAmoled.surface),
        rowHighlight = ColorProvider(day = HisaabAmoled.primaryContainer, night = HisaabAmoled.primaryContainer),
        onPrimaryContainer = ColorProvider(day = HisaabAmoled.onPrimaryContainer, night = HisaabAmoled.onPrimaryContainer),
        outline = ColorProvider(day = HisaabAmoled.outline, night = HisaabAmoled.outline),
        ink = ColorProvider(day = HisaabAmoled.ink, night = HisaabAmoled.ink),
        inkSecondary = ColorProvider(day = HisaabAmoled.inkSecondary, night = HisaabAmoled.inkSecondary),
        prayer = ColorProvider(day = HisaabAmoled.prayer, night = HisaabAmoled.prayer),
        primary = ColorProvider(day = HisaabAmoled.primary, night = HisaabAmoled.primary),
        accent = ColorProvider(day = HisaabAmoled.accent, night = HisaabAmoled.accent),
        accentContainer = ColorProvider(day = HisaabAmoled.accentContainer, night = HisaabAmoled.accentContainer),
        onAccentContainer = ColorProvider(day = HisaabAmoled.accent, night = HisaabAmoled.accent),
        warning = ColorProvider(day = HisaabAmoled.warning, night = HisaabAmoled.warning),
        expense = ColorProvider(day = HisaabAmoled.expense, night = HisaabAmoled.expense),
        income = ColorProvider(day = HisaabAmoled.income, night = HisaabAmoled.income),
        transfer = ColorProvider(day = HisaabAmoled.transfer, night = HisaabAmoled.transfer),
        debt = ColorProvider(day = HisaabAmoled.debt, night = HisaabAmoled.debt),
        onTile = ColorProvider(day = HisaabAmoled.canvas, night = HisaabAmoled.canvas)
    )

    fun palette(style: WidgetThemeStyle): WidgetPalette = when (style) {
        WidgetThemeStyle.AUTO -> autoPalette
        WidgetThemeStyle.LIGHT -> lightPalette
        WidgetThemeStyle.AMOLED -> amoledPalette
    }
}
