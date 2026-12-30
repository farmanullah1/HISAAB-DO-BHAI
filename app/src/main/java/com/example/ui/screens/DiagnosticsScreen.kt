package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.BuildConfig
import com.example.core.diagnostics.IntegrityFinding
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.HisaabTopBar
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.viewmodel.DiagnosticsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    onNavigateBack: () -> Unit,
    onOpenDesignCatalogue: (() -> Unit)? = null,
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: DiagnosticsViewModel = viewModel()
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingRepairFinding by remember { mutableStateOf<IntegrityFinding?>(null) }
    var selectedSnapshotForCompare by remember { mutableStateOf<com.example.core.export.SnapshotArchiveEntry?>(null) }

    selectedSnapshotForCompare?.let { entry ->
        com.example.ui.components.SnapshotCompareDialog(
            selectedEntry = entry,
            allEntries = state.snapshots,
            onDismiss = { selectedSnapshotForCompare = null }
        )
    }

    pendingRepairFinding?.let { finding ->
        GlassDialog(
            onDismissRequest = { pendingRepairFinding = null },
            title = "Confirm Database Repair",
            actions = {
                GlassButton(
                    onClick = { pendingRepairFinding = null },
                    variant = GlassButtonVariant.Quiet,
                    testTag = "cancel_repair_button"
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
                GlassButton(
                    onClick = {
                        val target = finding
                        pendingRepairFinding = null
                        viewModel.repairFinding(target.id, onError)
                    },
                    variant = GlassButtonVariant.Primary,
                    testTag = "confirm_repair_button"
                ) {
                    Text("Apply Repair")
                }
            }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(finding.title, fontWeight = FontWeight.SemiBold, color = colors.ink)
            }
            Text(finding.description, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
            finding.repairPreview?.let { preview ->
                Surface(
                    shape = RoundedCornerShape(Radius.s),
                    color = colors.primaryContainer
                ) {
                    Text(
                        text = "Action: $preview",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Space.m)
                    )
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                com.example.ui.components.GlassSnackbar(
                    message = data.visuals.message,
                    actionLabel = data.visuals.actionLabel,
                    onAction = { data.performAction() }
                )
            }
        },
        topBar = {
            HisaabTopBar(
                title = "Diagnostics & Health",
                subtitle = "Local database & permissions",
                onBack = onNavigateBack
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Space.l),
            contentPadding = PaddingValues(vertical = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l)
        ) {
            state.loadError?.let { err ->
                item {
                    Surface(
                        shape = RoundedCornerShape(Radius.m),
                        color = colors.error.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Space.m),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { viewModel.refresh() },
                                modifier = Modifier.heightIn(min = Sizes.minTouch)
                            ) {
                                Text("Retry", color = colors.error, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "System Environment",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Spacer(Modifier.height(Space.m))
                    DiagnosticRow("App Version", state.versionLabel)
                    DiagnosticRow("Room Database Version", "v14 (Active)")
                    DiagnosticRow("Local Storage", "Room SQLite (Unencrypted at rest)")
                    DiagnosticRow("Vault Lock", state.vaultLockLabel)
                    DiagnosticRow("Notifications Allowed", if (state.notificationGranted) "Granted" else "Denied")
                    DiagnosticRow("Exact Alarms Allowed", if (state.exactAlarmGranted) "Granted" else "System Managed")
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Local Database Metrics",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Spacer(Modifier.height(Space.m))
                    DiagnosticRow("accounts", "${state.accountsCount} rows")
                    DiagnosticRow("debts", "${state.debtsCount} rows")
                    DiagnosticRow("needs", "${state.needsCount} rows")
                    DiagnosticRow("recurring_rules", "${state.recurringCount} rows")
                    DiagnosticRow("smart_rules & splits", "Included in v14")
                }
            }

            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diagnostics_snapshots_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Monthly Statement Snapshots",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                            Text(
                                text = "Read-only local JSON archives kept on device",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                        Spacer(Modifier.width(Space.s))
                        GlassButton(
                            onClick = {
                                viewModel.createCurrentMonthSnapshot(
                                    onDone = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                    onError = onError
                                )
                            },
                            enabled = !state.isSavingSnapshot,
                            variant = GlassButtonVariant.Primary,
                            testTag = "diagnostics_save_snapshot_button"
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(Space.xs))
                            Text(if (state.isSavingSnapshot) "Saving…" else "Save")
                        }
                    }

                    Spacer(Modifier.height(Space.m))
                    if (state.snapshots.isEmpty()) {
                        Text(
                            text = "No snapshots saved yet. Tap Save to archive this month's summary.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                            state.snapshots.forEach { snap ->
                                val savedDate = com.example.core.export.MonthlySnapshotArchive.formatTimestamp(snap.createdAtEpochMs)
                                Surface(
                                    onClick = { selectedSnapshotForCompare = snap },
                                    shape = RoundedCornerShape(Radius.m),
                                    color = HisaabTheme.glass.subtleFill,
                                    border = BorderStroke(1.dp, HisaabTheme.glass.borderEdge),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("snapshot_row_${snap.period}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = Space.m, top = Space.s, bottom = Space.s, end = Space.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Space.xs)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${snap.period} · ${snap.transactionCount} txns",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.ink
                                            )
                                            Text(
                                                text = "Net ${com.example.core.money.PkrFormatter.formatPaisa(snap.netPaisa)} · Saved $savedDate",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.inkSecondary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                com.example.core.export.MonthlySnapshotArchive.shareSnapshot(context, snap)
                                                    .onFailure { err -> onError(err.message ?: "Unable to share snapshot.") }
                                            },
                                            modifier = Modifier
                                                .size(Sizes.minTouch)
                                                .testTag("snapshot_share_${snap.period}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Share snapshot ${snap.period}",
                                                tint = colors.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.deleteSnapshot(snap) {
                                                    scope.launch { snackbarHostState.showSnackbar("Deleted snapshot ${snap.period}") }
                                                }
                                            },
                                            modifier = Modifier
                                                .size(Sizes.minTouch)
                                                .testTag("snapshot_delete_${snap.period}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete snapshot ${snap.period}",
                                                tint = colors.inkSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Diagnostics & Integrity Scan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                    Spacer(Modifier.height(Space.s))
                    Text(
                        text = "Run a read-only integrity check or copy a non-sensitive diagnostics report. Repairs are only applied after your confirmation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )

                    state.lastCheckMessage?.let { statusMsg ->
                        Spacer(Modifier.height(Space.m))
                        Surface(
                            shape = RoundedCornerShape(Radius.s),
                            color = colors.primaryContainer,
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = statusMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Space.m)
                            )
                        }
                    }

                    Spacer(Modifier.height(Space.l))

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val stackButtons = maxWidth < 360.dp
                        if (stackButtons) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(Space.s)
                            ) {
                                GlassButton(
                                    onClick = {
                                        val report = viewModel.buildDiagnosticsReport()
                                        runCatching {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val clip = ClipData.newPlainText("Hisaab Diagnostics", report)
                                            clipboard.setPrimaryClip(clip)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Diagnostics report copied to clipboard")
                                            }
                                        }.onFailure { err ->
                                            onError(err.message ?: "Failed to copy diagnostics report.")
                                        }
                                    },
                                    variant = GlassButtonVariant.Tonal,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("copy_diagnostics_button")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                                    Spacer(Modifier.width(Space.xs))
                                    Text("Copy report")
                                }

                                GlassButton(
                                    onClick = { viewModel.runSelfCheck(onError) },
                                    variant = GlassButtonVariant.Primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("run_self_check_button")
                                ) {
                                    Icon(Icons.Default.HealthAndSafety, contentDescription = null)
                                    Spacer(Modifier.width(Space.xs))
                                    Text(if (state.isScanning) "Scanning…" else "Run self-check")
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.m)
                            ) {
                                GlassButton(
                                    onClick = {
                                        val report = viewModel.buildDiagnosticsReport()
                                        runCatching {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val clip = ClipData.newPlainText("Hisaab Diagnostics", report)
                                            clipboard.setPrimaryClip(clip)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Diagnostics report copied to clipboard")
                                            }
                                        }.onFailure { err ->
                                            onError(err.message ?: "Failed to copy diagnostics report.")
                                        }
                                    },
                                    variant = GlassButtonVariant.Tonal,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("copy_diagnostics_button")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                                    Spacer(Modifier.width(Space.xs))
                                    Text("Copy report")
                                }

                                GlassButton(
                                    onClick = { viewModel.runSelfCheck(onError) },
                                    variant = GlassButtonVariant.Primary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("run_self_check_button")
                                ) {
                                    Icon(Icons.Default.HealthAndSafety, contentDescription = null)
                                    Spacer(Modifier.width(Space.xs))
                                    Text(if (state.isScanning) "Scanning…" else "Run self-check")
                                }
                            }
                        }
                    }
                }
            }

            if (state.hasScanned && state.scanFindings.isNotEmpty()) {
                items(state.scanFindings, key = { it.id }) { finding ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${finding.title} (${finding.count})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            text = finding.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        finding.repairPreview?.let { preview ->
                            Spacer(Modifier.height(Space.s))
                            Text(
                                text = "Preview: $preview",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                        if (finding.canRepair) {
                            Spacer(Modifier.height(Space.m))
                            GlassButton(
                                onClick = { pendingRepairFinding = finding },
                                variant = GlassButtonVariant.Tonal,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("repair_${finding.id}_button")
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null)
                                Spacer(Modifier.width(Space.xs))
                                Text("Review & Repair")
                            }
                        }
                    }
                }
            }

            if (BuildConfig.DEBUG && onOpenDesignCatalogue != null) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Design System Catalogue (Debug Only)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                        Spacer(Modifier.height(Space.xs))
                        Text(
                            text = "Preview Frosted Emerald Glass components across Light, Dark, AMOLED, and opaque fallback modes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        Spacer(Modifier.height(Space.m))
                        GlassButton(
                            onClick = onOpenDesignCatalogue,
                            variant = GlassButtonVariant.Tonal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_design_catalogue_button")
                        ) {
                            Text("Open Component Catalogue")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Space.xs),
        horizontalArrangement = Arrangement.spacedBy(Space.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = HisaabTheme.colors.inkSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            color = HisaabTheme.colors.ink
        )
    }
}
