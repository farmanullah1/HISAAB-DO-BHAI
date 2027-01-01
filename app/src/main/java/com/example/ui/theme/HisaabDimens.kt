package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

object Radius {
    val s = 14.dp
    val m = 18.dp
    val l = 24.dp
    val xl = 30.dp
    val pill = 999.dp
}

object Elev {
    val card = 2.dp
    val raised = 8.dp
    val sheet = 16.dp
}

object Sizes {
    val minTouch = 48.dp
    val fab = 60.dp
    val navBar = 68.dp
    val topBar = 56.dp
    val maxFormWidth = 640.dp
    val maxContentWidth = 1200.dp
    val maxDialogWidth = 560.dp
}

val HisaabShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

fun shapesFor(preset: com.example.core.preferences.CornerRadiusPreset): Shapes = Shapes(
    extraSmall = RoundedCornerShape((preset.smallDp - 4).coerceAtLeast(2).dp),
    small = RoundedCornerShape(preset.smallDp.dp),
    medium = RoundedCornerShape(preset.mediumDp.dp),
    large = RoundedCornerShape(preset.largeDp.dp),
    extraLarge = RoundedCornerShape(preset.extraLargeDp.dp)
)

object Motion {
    const val FAST = 120
    const val NORMAL = 220
    const val SLOW = 360
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Standard = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    fun <T> pressSpring() = spring<T>(dampingRatio = 0.6f, stiffness = 900f)
    fun <T> settleSpring() = spring<T>(dampingRatio = 0.8f, stiffness = 380f)
}

val LocalReduceMotion = compositionLocalOf { false }

/** Horizontal screen padding by window class. Never less than 16.dp (rounded display corners). */
fun screenPadding(cls: WindowClass) = when (cls) {
    WindowClass.Compact -> 16.dp
    WindowClass.Medium -> 24.dp
    WindowClass.Expanded -> 32.dp
}
