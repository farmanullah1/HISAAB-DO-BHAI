package com.example.ui.theme

import androidx.compose.runtime.Composable

@Composable
fun HisaabTheme(
    mode: ThemeMode = ThemeMode.LIGHT,
    amoled: Boolean = true,
    accent: AccentPreset = AccentPreset.EMERALD_NOOR,
    useWallpaperColors: Boolean = false,
    reduceMotion: Boolean = false,
    reduceTransparency: Boolean = false,
    content: @Composable () -> Unit
) {
    HisaabAppTheme(
        mode = mode,
        amoled = amoled,
        accent = accent,
        useWallpaperColors = useWallpaperColors,
        reduceMotion = reduceMotion,
        reduceTransparency = reduceTransparency,
        content = content
    )
}

@Composable
fun HisaabTheme(
    darkTheme: Boolean,
    amoled: Boolean = true,
    accent: AccentPreset = AccentPreset.EMERALD_NOOR,
    useWallpaperColors: Boolean = false,
    reduceMotion: Boolean = false,
    reduceTransparency: Boolean = false,
    content: @Composable () -> Unit
) {
    HisaabAppTheme(
        mode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
        amoled = amoled,
        accent = accent,
        useWallpaperColors = useWallpaperColors,
        reduceMotion = reduceMotion,
        reduceTransparency = reduceTransparency,
        content = content
    )
}
