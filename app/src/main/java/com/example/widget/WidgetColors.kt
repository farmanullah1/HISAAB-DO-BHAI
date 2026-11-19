package com.example.widget

import androidx.glance.color.ColorProvider
import com.example.ui.theme.HisaabAmoled
import com.example.ui.theme.HisaabLight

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
    val onTile = ColorProvider(day = androidx.compose.ui.graphics.Color.White, night = HisaabAmoled.canvas)
}
