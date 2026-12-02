package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes

@Composable
fun RestoreDataDialog(
    onDismiss: () -> Unit,
    onRestore: (String) -> Unit
) {
    val colors = HisaabTheme.colors
    var jsonText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surfaceRaised,
        titleContentColor = colors.ink,
        textContentColor = colors.ink,
        title = {
            Text(
                text = "Restore / Import Ledger",
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Paste a valid Hisaab JSON backup. Validating succeeds before any data changes, and restoring will replace your current local ledger. Prefer encrypted .hisaab backups for full receipt protection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )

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
        },
        confirmButton = {
            Button(
                onClick = {
                    if (jsonText.isBlank()) {
                        errorText = "Please enter JSON backup content"
                        return@Button
                    }
                    onRestore(jsonText.trim())
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = Sizes.minTouch)
                    .testTag("confirm_restore_button")
            ) {
                Text("Validate & Restore")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}

