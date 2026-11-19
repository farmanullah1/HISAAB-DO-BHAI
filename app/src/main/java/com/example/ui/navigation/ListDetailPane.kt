package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.WindowClass
import com.example.ui.theme.rememberWindowClass

@Composable
fun ListDetailPane(
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    list: @Composable () -> Unit,
    detail: @Composable (Long) -> Unit,
    emptyDetail: @Composable () -> Unit
) {
    val cls = rememberWindowClass()
    if (cls == WindowClass.Expanded) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(0.42f).fillMaxHeight()) { list() }
            Box(Modifier.width(1.dp).fillMaxHeight().background(HisaabTheme.colors.outline))
            Box(Modifier.weight(0.58f).fillMaxHeight()) {
                AnimatedContent(
                    targetState = selectedId,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                    label = "detail"
                ) { id ->
                    if (id == null) emptyDetail() else detail(id)
                }
            }
        }
    } else {
        if (selectedId == null) {
            list()
        } else {
            BackHandler { onSelect(null) }
            detail(selectedId)
        }
    }
}
