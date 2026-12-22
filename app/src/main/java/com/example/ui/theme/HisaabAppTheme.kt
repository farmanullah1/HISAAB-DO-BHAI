package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.DateDisplayPrefs
import com.example.core.i18n.LocaleHelper
import com.example.core.money.MoneyFormatConfig

enum class ThemeMode { SYSTEM, LIGHT, DARK }

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

@Composable
fun HisaabAppTheme(
    mode: ThemeMode = ThemeMode.LIGHT,
    amoled: Boolean = true,
    accent: AccentPreset = AccentPreset.EMERALD_NOOR,
    useWallpaperColors: Boolean = false,
    reduceMotion: Boolean = false,
    reduceTransparency: Boolean = false,
    language: AppLanguage = AppLanguage.ENGLISH,
    comfortPrefs: UiComfortPrefs = UiComfortPrefs(),
    moneyFormat: MoneyFormatConfig = MoneyFormatConfig(),
    datePrefs: DateDisplayPrefs = DateDisplayPrefs(),
    maskedWalletIds: Set<Long> = emptySet(),
    budgetCycleStartDay: Int = 1,
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val baseContext = LocalContext.current
    val baseDensity = LocalDensity.current
    val localizedContext = remember(baseContext, language) {
        LocaleHelper.wrapContext(baseContext, language)
    }
    val effectiveDensity = remember(baseDensity, comfortPrefs.fontScale) {
        Density(
            density = baseDensity.density,
            fontScale = (baseDensity.fontScale * comfortPrefs.fontScale.multiplier).coerceIn(0.82f, 2.0f)
        )
    }
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val typography = remember(language) { typographyFor(language) }
    val rawTokens = if (useWallpaperColors && Build.VERSION.SDK_INT >= 31) {
        val dynamicScheme = if (dark) dynamicDarkColorScheme(baseContext) else dynamicLightColorScheme(baseContext)
        harmonizeWithDynamicScheme(dynamicScheme = dynamicScheme, dark = dark, amoled = amoled)
    } else {
        tokensFor(dark = dark, amoled = amoled, accent = accent)
    }
    val effectiveReduceTransparency = reduceTransparency || comfortPrefs.glassIntensity == GlassIntensityPreset.SOLID
    val tokens = animateHisaabColors(target = rawTokens, reduceMotion = reduceMotion)
    val glassTokens = remember(tokens, amoled, effectiveReduceTransparency, reduceMotion, comfortPrefs.glassIntensity) {
        computeGlassTokens(
            colors = tokens,
            amoled = amoled,
            reduceTransparency = effectiveReduceTransparency,
            reduceMotion = reduceMotion,
            glassIntensity = comfortPrefs.glassIntensity
        )
    }
    val scheme = tokens.toMaterial()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = com.example.ui.util.findActivity(view.context)
            activity?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalDensity provides effectiveDensity,
        LocalLayoutDirection provides layoutDirection,
        LocalAppLanguage provides language,
        LocalHisaabColors provides tokens,
        LocalHisaabGlass provides glassTokens,
        LocalReduceMotion provides reduceMotion,
        LocalReduceTransparency provides effectiveReduceTransparency,
        LocalUiComfort provides comfortPrefs,
        LocalMoneyFormat provides moneyFormat,
        LocalDatePrefs provides datePrefs,
        LocalMaskedWalletIds provides maskedWalletIds,
        LocalBudgetCycleStartDay provides budgetCycleStartDay.coerceIn(1, 28),
        LocalContentColor provides tokens.ink
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            shapes = HisaabShapes,
            content = content
        )
    }
}
