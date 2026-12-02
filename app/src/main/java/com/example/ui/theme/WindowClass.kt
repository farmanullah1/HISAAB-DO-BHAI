package com.example.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp

@Immutable
data class WindowDimensionsDp(
    val widthDp: Int,
    val heightDp: Int
)

val LocalWindowDimensionsDp = compositionLocalOf<WindowDimensionsDp?> { null }

enum class WindowClass {
    Compact, Medium, Expanded;

    companion object {
        fun fromWidthDp(widthDp: Int): WindowClass = when {
            widthDp < 600 -> Compact
            widthDp < 840 -> Medium
            else -> Expanded
        }

        fun fromWidth(width: Dp): WindowClass =
            fromWidthDp(width.value.toInt())
    }
}

@Composable
fun ProvideContainerWindowDimensions(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val dims = WindowDimensionsDp(
            widthDp = maxWidth.value.toInt(),
            heightDp = maxHeight.value.toInt()
        )
        CompositionLocalProvider(LocalWindowDimensionsDp provides dims) {
            content()
        }
    }
}

@Composable
fun rememberWindowClass(): WindowClass {
    val widthDp = LocalWindowDimensionsDp.current?.widthDp
        ?: LocalConfiguration.current.screenWidthDp
    return WindowClass.fromWidthDp(widthDp)
}

@Composable
fun isShortHeight(): Boolean {
    val heightDp = LocalWindowDimensionsDp.current?.heightDp
        ?: LocalConfiguration.current.screenHeightDp
    return heightDp < 480
}
