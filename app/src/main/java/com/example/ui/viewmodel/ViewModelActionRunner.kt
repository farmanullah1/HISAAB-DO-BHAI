package com.example.ui.viewmodel

import android.app.Application
import com.example.widget.HisaabWidgets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

class ViewModelActionRunner(
    private val application: Application,
    private val scope: CoroutineScope
) {
    private val bannerCounter = AtomicLong(0L)
    private val _bannerMessage = MutableStateFlow<UiBannerMessage?>(null)
    val bannerMessage: StateFlow<UiBannerMessage?> = _bannerMessage.asStateFlow()

    val errorHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable is CancellationException) return@CoroutineExceptionHandler
        val detail = throwable.message?.takeIf { it.isNotBlank() }
        reportError(if (detail != null) "Unexpected error: $detail" else "Unexpected error occurred")
    }

    fun <T> catchSafe(flow: Flow<T>, fallback: T, label: String): Flow<T> =
        flow.catch { cause ->
            if (cause is CancellationException) throw cause
            reportError("Unable to load $label")
            emit(fallback)
        }

    fun <T> stateInSafe(flow: Flow<T>, initialValue: T, label: String): StateFlow<T> =
        catchSafe(flow, initialValue, label)
            .stateIn(scope, SharingStarted.WhileSubscribed(5000), initialValue)

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun retryBannerAction() {
        val action = _bannerMessage.value?.retryAction
        _bannerMessage.value = null
        action?.invoke()
    }

    fun reportError(message: String, retryAction: (() -> Unit)? = null) {
        _bannerMessage.value = UiBannerMessage(
            id = bannerCounter.incrementAndGet(),
            message = message,
            isError = true,
            retryAction = retryAction
        )
    }

    fun reportSuccess(message: String) {
        _bannerMessage.value = UiBannerMessage(
            id = bannerCounter.incrementAndGet(),
            message = message,
            isError = false,
            retryAction = null
        )
    }

    fun refreshWidgetsSoon() {
        runCatching { HisaabWidgets.refreshSoon(application) }
    }

    fun launchSafe(
        errorPrefix: String,
        retryAction: (() -> Unit)? = null,
        successMessage: String? = null,
        refreshWidgets: Boolean = true,
        onFailure: (() -> Unit)? = null,
        block: suspend () -> Unit
    ) {
        scope.launch(errorHandler) {
            try {
                block()
                if (refreshWidgets) {
                    refreshWidgetsSoon()
                }
                if (!successMessage.isNullOrBlank()) {
                    reportSuccess(successMessage)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val detail = t.message?.takeIf { it.isNotBlank() }
                val text = if (detail != null) "$errorPrefix: $detail" else errorPrefix
                reportError(text, retryAction)
                onFailure?.invoke()
            }
        }
    }
}
