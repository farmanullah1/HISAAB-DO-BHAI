package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.example.core.money.PkrFormatter
import com.example.ui.theme.LocalMoneyFormat
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.Motion

/** Counts from the previous value to the new one. Display-only animation: the final frame is the exact Long. */
@Composable
fun AnimatedAmountText(
    paisa: Long,
    hidden: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    format: ((Long) -> String)? = null
) {
    val moneyFormat = LocalMoneyFormat.current
    val resolvedFormat = format ?: { amount -> moneyFormat.format(amount) }
    if (hidden) {
        Text(
            text = "${moneyFormat.style.prefix}••••••",
            style = style,
            color = color,
            modifier = modifier,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        return
    }
    val reduce = LocalReduceMotion.current
    var shown by remember { mutableLongStateOf(paisa) }
    LaunchedEffect(paisa) {
        if (reduce || shown == paisa) {
            shown = paisa
            return@LaunchedEffect
        }
        val start = shown
        Animatable(0f).animateTo(1f, tween(Motion.SLOW, easing = Motion.Emphasized)) {
            shown = start + ((paisa - start).toDouble() * value).toLong()
        }
        shown = paisa
    }
    Text(
        text = resolvedFormat(shown),
        style = style,
        color = color,
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
