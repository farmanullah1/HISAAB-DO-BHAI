package com.example.ui.viewmodel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Content<T>(val data: T) : UiState<T>
    data class Error(val reason: String) : UiState<Nothing>
}

fun <T> Flow<T>.toUiState(
    scope: CoroutineScope,
    isEmpty: (T) -> Boolean = { false }
): StateFlow<UiState<T>> =
    map<T, UiState<T>> { if (isEmpty(it)) UiState.Empty else UiState.Content(it) }
        .catch { emit(UiState.Error(it.javaClass.simpleName)) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
