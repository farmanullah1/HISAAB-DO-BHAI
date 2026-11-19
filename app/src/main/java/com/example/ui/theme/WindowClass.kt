package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

enum class WindowClass {
    Compact, Medium, Expanded;

    companion object {
        fun fromWidthDp(widthDp: Int): WindowClass = when {
            widthDp < 600 -> Compact
            widthDp < 840 -> Medium
            else -> Expanded
        }

        fun fromWidth(width: androidx.compose.ui.unit.Dp): WindowClass =
            fromWidthDp(width.value.toInt())
    }
}

@Composable
fun rememberWindowClass(): WindowClass {
    val w = LocalConfiguration.current.screenWidthDp
    return WindowClass.fromWidthDp(w)
}

@Composable
fun isShortHeight(): Boolean = LocalConfiguration.current.screenHeightDp < 480
