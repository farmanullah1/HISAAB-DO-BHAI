package com.example.ui.viewmodel

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.diagnostics.DatabaseSelfCheck
import com.example.core.diagnostics.IntegrityFinding
import com.example.data.repository.HisaabRepository
import com.example.ui.security.BiometricStatus
import com.example.ui.security.SecurityManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiagnosticsUiState(
    val accountsCount: Int = 0,
    val debtsCount: Int = 0,
    val needsCount: Int = 0,
    val recurringCount: Int = 0,
    val loadError: String? = null,
    val lastCheckMessage: String? = null,
    val scanFindings: List<IntegrityFinding> = emptyList(),
    val hasScanned: Boolean = false,
    val isScanning: Boolean = false,
    val isRepairing: Boolean = false,
    val notificationGranted: Boolean = false,
    val exactAlarmGranted: Boolean = false,
    val vaultLockLabel: String = "Vault PIN Not Enabled",
    val versionLabel: String = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
    val snapshots: List<com.example.core.export.SnapshotArchiveEntry> = emptyList(),
    val isSavingSnapshot: Boolean = false
)

class DiagnosticsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = HisaabRepository.getInstance(application)
    private val securityManager = SecurityManager.getInstance(application)

    private val _uiState = MutableStateFlow(DiagnosticsUiState())
    val uiState: StateFlow<DiagnosticsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val ctx = getApplication<Application>()
        val notificationGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                ctx,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val exactAlarmGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val am = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                am?.canScheduleExactAlarms() ?: false
            }.getOrDefault(false)
        } else {
            true
        }
        val biometricStatus = securityManager.getBiometricStatus()
        val vaultLockLabel = when {
            !securityManager.isLockConfigured.value -> "Vault PIN Not Enabled"
            securityManager.isBiometricEnabled.value && biometricStatus == BiometricStatus.AVAILABLE ->
                "PBKDF2 PIN + Biometric Strong"
            else -> "PBKDF2 PIN Enabled"
        }

        _uiState.update {
            it.copy(
                loadError = null,
                notificationGranted = notificationGranted,
                exactAlarmGranted = exactAlarmGranted,
                vaultLockLabel = vaultLockLabel
            )
        }

        viewModelScope.launch {
            try {
                val metrics = repository.getDiagnosticsMetrics()
                val snapshots = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.core.export.MonthlySnapshotArchive.listSnapshots(ctx.filesDir)
                }
                _uiState.update {
                    it.copy(
                        accountsCount = metrics.accountsCount,
                        debtsCount = metrics.debtsCount,
                        needsCount = metrics.needsCount,
                        recurringCount = metrics.recurringCount,
                        snapshots = snapshots,
                        loadError = null
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(loadError = t.message ?: "Unable to read local database metrics.")
                }
            }
        }
    }

    fun createCurrentMonthSnapshot(onDone: (String) -> Unit, onError: (String) -> Unit) {
        if (_uiState.value.isSavingSnapshot) return
        _uiState.update { it.copy(isSavingSnapshot = true) }
        viewModelScope.launch {
            try {
                val ctx = getApplication<Application>()
                val data = repository.buildMonthlySnapshotData()
                val entry = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.core.export.MonthlySnapshotArchive.saveSnapshot(ctx.filesDir, data)
                }
                val updated = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.core.export.MonthlySnapshotArchive.listSnapshots(ctx.filesDir)
                }
                _uiState.update { it.copy(snapshots = updated, isSavingSnapshot = false) }
                onDone("Saved snapshot for ${entry.period}")
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val msg = t.message ?: "Could not save monthly snapshot."
                _uiState.update { it.copy(isSavingSnapshot = false) }
                onError(msg)
            }
        }
    }

    fun deleteSnapshot(entry: com.example.core.export.SnapshotArchiveEntry, onDone: () -> Unit) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val updated = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.example.core.export.MonthlySnapshotArchive.deleteSnapshot(ctx.filesDir, entry.fileName)
                com.example.core.export.MonthlySnapshotArchive.listSnapshots(ctx.filesDir)
            }
            _uiState.update { it.copy(snapshots = updated) }
            onDone()
        }
    }

    fun runSelfCheck(onError: (String) -> Unit) {
        if (_uiState.value.isScanning) return
        _uiState.update { it.copy(isScanning = true) }
        viewModelScope.launch {
            try {
                val findings = DatabaseSelfCheck.runCheck(getApplication())
                val statusMsg = if (findings.isEmpty()) {
                    "Database integrity verified: 0 issues found."
                } else {
                    "Found ${findings.size} issue group(s). Review below before applying any repair."
                }
                _uiState.update {
                    it.copy(
                        hasScanned = true,
                        scanFindings = findings,
                        lastCheckMessage = statusMsg,
                        isScanning = false
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val msg = t.message ?: "Database self-check failed."
                onError(msg)
                _uiState.update {
                    it.copy(
                        lastCheckMessage = msg,
                        isScanning = false
                    )
                }
            }
        }
    }

    fun repairFinding(findingId: String, onError: (String) -> Unit) {
        if (_uiState.value.isRepairing) return
        _uiState.update { it.copy(isRepairing = true) }
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            DatabaseSelfCheck.repairFinding(ctx, findingId)
                .onSuccess { resultMsg ->
                    val updatedFindings = runCatching { DatabaseSelfCheck.runCheck(ctx) }.getOrDefault(emptyList())
                    _uiState.update {
                        it.copy(
                            lastCheckMessage = resultMsg,
                            scanFindings = updatedFindings,
                            isRepairing = false
                        )
                    }
                    refresh()
                }
                .onFailure { err ->
                    val msg = err.message ?: "Database repair failed."
                    onError(msg)
                    _uiState.update {
                        it.copy(
                            lastCheckMessage = msg,
                            isRepairing = false
                        )
                    }
                }
        }
    }

    fun buildDiagnosticsReport(): String {
        val s = _uiState.value
        return buildString {
            appendLine("=== Hisaab Do Bhai Diagnostics Report ===")
            appendLine("Version: ${s.versionLabel}")
            appendLine("Room Schema: v13")
            appendLine("Local Storage: Standard Room SQLite (Unencrypted at rest)")
            appendLine("Vault Lock: ${s.vaultLockLabel}")
            appendLine("Accounts Count: ${s.accountsCount}")
            appendLine("Debts Count: ${s.debtsCount}")
            appendLine("Needs Count: ${s.needsCount}")
            appendLine("Recurring Rules Count: ${s.recurringCount}")
            appendLine("Notification Permission: ${s.notificationGranted}")
            appendLine("Exact Alarm Permission: ${s.exactAlarmGranted}")
            appendLine("Network: Offline / 0 Socket Calls")
            appendLine("Timestamp: ${System.currentTimeMillis()}")
            appendLine("=========================================")
        }
    }
}
