package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HisaabTheme

@Composable
fun RestoreDataDialog(
    onDismiss: () -> Unit,
    onRestore: (String) -> Unit
) {
    val colors = HisaabTheme.colors
    var jsonText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Restore / Import Ledger",
        subtitle = "Paste a valid Hisaab JSON backup. Validating succeeds before any data changes, and restoring will replace your current local ledger. Prefer encrypted .hisaab backups for full receipt protection.",
        actions = {
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Quiet
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    if (jsonText.isBlank()) {
                        errorText = "Please enter JSON backup content"
                        return@GlassButton
                    }
                    onRestore(jsonText.trim())
                },
                variant = GlassButtonVariant.Primary,
                testTag = "confirm_restore_button"
            ) {
                Text("Validate & Restore")
            }
        }
    ) {
        OutlinedTextField(
            value = jsonText,
            onValueChange = {
                jsonText = it
                errorText = null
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

        InlineErrorText(error = errorText)
    }
}

