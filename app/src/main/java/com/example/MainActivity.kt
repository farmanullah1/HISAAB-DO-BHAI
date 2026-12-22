package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.core.prayer.android.NotificationChannels
import com.example.core.prayer.android.PrayerTopUpWorker
import com.example.ui.HisaabApp
import com.example.ui.security.SecurityManager
import com.example.ui.theme.HisaabTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.viewmodel.HisaabViewModel
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        runCatching { NotificationChannels.create(applicationContext) }
        runCatching { PrayerTopUpWorker.enqueue(applicationContext) }
        runCatching { com.example.core.shortcuts.AppShortcuts.publishDynamicShortcuts(applicationContext) }
        runCatching { handleIntent(intent) }

        val securityManager = SecurityManager.getInstance(applicationContext)
        runCatching { securityManager.applyFlagSecure(this) }
        setContent {
            val viewModel: HisaabViewModel = viewModel()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val amoledMode by viewModel.amoledMode.collectAsStateWithLifecycle()
            val accentPreset by viewModel.accentPreset.collectAsStateWithLifecycle()
            val useWallpaperColors by viewModel.useWallpaperColors.collectAsStateWithLifecycle()
            val reduceMotion by viewModel.reduceMotion.collectAsStateWithLifecycle()
            val reduceTransparency by viewModel.reduceTransparency.collectAsStateWithLifecycle()
            val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
            val glassIntensity by viewModel.glassIntensity.collectAsStateWithLifecycle()
            val uiDensity by viewModel.uiDensity.collectAsStateWithLifecycle()
            val fontScalePreset by viewModel.fontScalePreset.collectAsStateWithLifecycle()
            val moneyFormat by viewModel.moneyFormatConfig.collectAsStateWithLifecycle()
            val datePrefs by viewModel.dateDisplayPrefs.collectAsStateWithLifecycle()
            val maskedWalletIds by viewModel.maskedWalletIds.collectAsStateWithLifecycle()
            val budgetCycleStartDay by viewModel.budgetCycleStartDay.collectAsStateWithLifecycle()
            HisaabTheme(
                mode = themeMode,
                amoled = amoledMode,
                accent = accentPreset,
                useWallpaperColors = useWallpaperColors,
                reduceMotion = reduceMotion,
                reduceTransparency = reduceTransparency,
                language = appLanguage,
                comfortPrefs = com.example.ui.theme.UiComfortPrefs(
                    glassIntensity = glassIntensity,
                    density = uiDensity,
                    fontScale = fontScalePreset
                ),
                moneyFormat = moneyFormat,
                datePrefs = datePrefs,
                maskedWalletIds = maskedWalletIds,
                budgetCycleStartDay = budgetCycleStartDay
            ) {
                HisaabApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let { sharedText ->
                pendingSharedText.value = sharedText
                pendingDeepLink.value = "hisaab://ledger"
            }
        } else {
            intent.data?.let { uri ->
                pendingDeepLink.value = uri.toString()
            }
        }
    }

    companion object {
        val pendingDeepLink = MutableStateFlow<String?>(null)
        val pendingSharedText = MutableStateFlow<String?>(null)
    }
}
