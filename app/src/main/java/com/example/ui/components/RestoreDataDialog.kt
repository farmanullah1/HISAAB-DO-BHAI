package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.backup.BackupDryRunInspector
import com.example.core.backup.BackupVerificationReport
import com.example.ui.theme.HisaabTheme
import kotlinx.coroutines.launch

@Composable
fun RestoreDataDialog(
    onDismiss: () -> Unit,
    onVerify: (suspend (String) -> Result<BackupVerificationReport>)? = null,
    onRestore: (String) -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var jsonText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }
    var verificationReport by remember { mutableStateOf<BackupVerificationReport?>(null) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Restore / Import Ledger",
        subtitle = "Paste a valid Hisaab JSON backup, verify its contents in a dry-run report, and confirm before replacing local records.",
        actions = {
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Quiet
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            if (verificationReport == null) {
                GlassButton(
                    onClick = {
                        if (jsonText.isBlank()) {
                            errorText = "Please enter JSON backup content"
                            return@GlassButton
                        }
                        if (isVerifying) return@GlassButton
                        isVerifying = true
                        errorText = null
                        val trimmed = jsonText.trim()
                        scope.launch {
                            val result = if (onVerify != null) {
                                onVerify(trimmed)
                            } else {
                                BackupDryRunInspector.inspectJsonString(context, trimmed)
                            }
                            isVerifying = false
                            result.onSuccess { report ->
                                verificationReport = report
                            }.onFailure { err ->
                                verificationReport = null
                                errorText = err.message ?: "Invalid backup JSON"
                            }
                        }
                    },
                    enabled = !isVerifying,
                    variant = GlassButtonVariant.Primary,
                    testTag = "verify_restore_json_button"
                ) {
                    Text(if (isVerifying) "Verifying..." else "Verify JSON")
                }
            } else {
                GlassButton(
                    onClick = { onRestore(jsonText.trim()) },
                    variant = GlassButtonVariant.Danger,
                    testTag = "confirm_restore_button"
                ) {
                    Text("Confirm Replace & Restore")
                }
            }
        }
    ) {
        OutlinedTextField(
            value = jsonText,
            onValueChange = {
                jsonText = it
                errorText = null
                verificationReport = null
            },
            label = { Text("Backup JSON Content") },
            placeholder = { Text("{\n  \"app\": \"Hisaab Do Bhai\"...\n}") },
            maxLines = 8,
            isError = errorText != null,
            colors = hisaabOutlinedTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("restore_json_input")
        )

        verificationReport?.let { report ->
            BackupVerificationReportCard(report = report)
        }

        InlineErrorText(error = errorText)
    }
}
