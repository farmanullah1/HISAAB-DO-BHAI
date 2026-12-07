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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun HisaabAppTheme(
    mode: ThemeMode = ThemeMode.LIGHT,
    amoled: Boolean = true,
    accent: AccentPreset = AccentPreset.EMERALD_NOOR,
    useWallpaperColors: Boolean = false,
    reduceMotion: Boolean = false,
    reduceTransparency: Boolean = false,
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val rawTokens = if (useWallpaperColors && Build.VERSION.SDK_INT >= 31) {
        val dynamicScheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        harmonizeWithDynamicScheme(dynamicScheme = dynamicScheme, dark = dark, amoled = amoled)
    } else {
        tokensFor(dark = dark, amoled = amoled, accent = accent)
    }
    val tokens = animateHisaabColors(target = rawTokens, reduceMotion = reduceMotion)
    val glassTokens = remember(tokens, amoled, reduceTransparency, reduceMotion) {
        computeGlassTokens(
            colors = tokens,
            amoled = amoled,
            reduceTransparency = reduceTransparency,
            reduceMotion = reduceMotion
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
        LocalHisaabColors provides tokens,
        LocalHisaabGlass provides glassTokens,
        LocalReduceMotion provides reduceMotion,
        LocalReduceTransparency provides reduceTransparency,
        LocalContentColor provides tokens.ink
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = HisaabTypography,
            shapes = HisaabShapes,
            content = content
        )
    }
}
