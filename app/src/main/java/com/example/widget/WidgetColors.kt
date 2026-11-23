package com.example.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import com.example.ui.theme.HisaabAmoled
import com.example.ui.theme.HisaabLight

data class WidgetPalette(
    val canvas: ColorProvider,
    val rowHighlight: ColorProvider,
    val ink: ColorProvider,
    val inkSecondary: ColorProvider,
    val prayer: ColorProvider,
    val primary: ColorProvider,
    val warning: ColorProvider,
    val expense: ColorProvider,
    val income: ColorProvider,
    val transfer: ColorProvider,
    val debt: ColorProvider,
    val onTile: ColorProvider
)

object WidgetColors {
    val canvas = ColorProvider(day = HisaabLight.surface, night = HisaabAmoled.surfaceRaised)
    val rowHighlight = ColorProvider(day = HisaabLight.primaryContainer, night = HisaabAmoled.primaryContainer)
    val ink = ColorProvider(day = HisaabLight.ink, night = HisaabAmoled.ink)
    val inkSecondary = ColorProvider(day = HisaabLight.inkSecondary, night = HisaabAmoled.inkSecondary)
    val prayer = ColorProvider(day = HisaabLight.prayer, night = HisaabAmoled.prayer)
    val primary = ColorProvider(day = HisaabLight.primary, night = HisaabAmoled.primary)
    val warning = ColorProvider(day = HisaabLight.warning, night = HisaabAmoled.warning)
    val expense = ColorProvider(day = HisaabLight.expense, night = HisaabAmoled.expense)
    val income = ColorProvider(day = HisaabLight.income, night = HisaabAmoled.income)
    val transfer = ColorProvider(day = HisaabLight.transfer, night = HisaabAmoled.transfer)
    val debt = ColorProvider(day = HisaabLight.debt, night = HisaabAmoled.debt)
    val onTile = ColorProvider(day = Color.White, night = HisaabAmoled.canvas)

    private val autoPalette = WidgetPalette(
        canvas = canvas,
        rowHighlight = rowHighlight,
        ink = ink,
        inkSecondary = inkSecondary,
        prayer = prayer,
        primary = primary,
        warning = warning,
        expense = expense,
        income = income,
        transfer = transfer,
        debt = debt,
        onTile = onTile
    )

    private val lightPalette = WidgetPalette(
        canvas = ColorProvider(day = HisaabLight.surface, night = HisaabLight.surface),
        rowHighlight = ColorProvider(day = HisaabLight.primaryContainer, night = HisaabLight.primaryContainer),
        ink = ColorProvider(day = HisaabLight.ink, night = HisaabLight.ink),
        inkSecondary = ColorProvider(day = HisaabLight.inkSecondary, night = HisaabLight.inkSecondary),
        prayer = ColorProvider(day = HisaabLight.prayer, night = HisaabLight.prayer),
        primary = ColorProvider(day = HisaabLight.primary, night = HisaabLight.primary),
        warning = ColorProvider(day = HisaabLight.warning, night = HisaabLight.warning),
        expense = ColorProvider(day = HisaabLight.expense, night = HisaabLight.expense),
        income = ColorProvider(day = HisaabLight.income, night = HisaabLight.income),
        transfer = ColorProvider(day = HisaabLight.transfer, night = HisaabLight.transfer),
        debt = ColorProvider(day = HisaabLight.debt, night = HisaabAmoled.debt.let { HisaabLight.debt }),
        onTile = ColorProvider(day = Color.White, night = Color.White)
    )

    private val amoledPalette = WidgetPalette(
        canvas = ColorProvider(day = HisaabAmoled.surfaceRaised, night = HisaabAmoled.surfaceRaised),
        rowHighlight = ColorProvider(day = HisaabAmoled.primaryContainer, night = HisaabAmoled.primaryContainer),
        ink = ColorProvider(day = HisaabAmoled.ink, night = HisaabAmoled.ink),
        inkSecondary = ColorProvider(day = HisaabAmoled.inkSecondary, night = HisaabAmoled.inkSecondary),
        prayer = ColorProvider(day = HisaabAmoled.prayer, night = HisaabAmoled.prayer),
        primary = ColorProvider(day = HisaabAmoled.primary, night = HisaabAmoled.primary),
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
