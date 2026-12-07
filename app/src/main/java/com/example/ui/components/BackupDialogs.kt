package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.backup.BackupRestoreSummary
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CreateEncryptedBackupDialog(
    onDismiss: () -> Unit,
    onConfirm: (passphrase: CharArray) -> Unit
) {
    val colors = HisaabTheme.colors
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Encrypted Backup (.hisaab)",
        subtitle = "Protect your financial ledger and receipt photos with AES-256-GCM authenticated encryption (PBKDF2 310,000 rounds).",
        modifier = Modifier.testTag("create_encrypted_backup_dialog"),
        actions = {
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Quiet
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    if (passphrase.length < 6) {
                        errorMessage = "Passphrase must be at least 6 characters"
                        return@GlassButton
                    }
                    if (passphrase != confirmPassphrase) {
                        errorMessage = "Passphrases do not match"
                        return@GlassButton
                    }
                    onConfirm(passphrase.toCharArray())
                },
                variant = GlassButtonVariant.Primary,
                testTag = "confirm_create_encrypted_backup_button"
            ) {
                Text("Encrypt & Save")
            }
        }
    ) {
        OutlinedTextField(
            value = passphrase,
            onValueChange = {
                passphrase = it
                errorMessage = ""
            },
            label = { Text("Backup Passphrase") },
            singleLine = true,
            isError = errorMessage.isNotEmpty() && passphrase.length < 6,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (showPassword) "Hide password" else "Show password",
                        tint = colors.inkSecondary
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("backup_passphrase_input"),
            shape = RoundedCornerShape(12.dp),
            colors = hisaabOutlinedTextFieldColors()
        )

        OutlinedTextField(
            value = confirmPassphrase,
            onValueChange = {
                confirmPassphrase = it
                errorMessage = ""
            },
            label = { Text("Confirm Passphrase") },
            singleLine = true,
            isError = errorMessage.isNotEmpty() && passphrase != confirmPassphrase,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("backup_confirm_passphrase_input"),
            shape = RoundedCornerShape(12.dp),
            colors = hisaabOutlinedTextFieldColors()
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface)
                .border(1.dp, colors.outline, RoundedCornerShape(10.dp))
                .padding(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Important: Hisaab Do Bhai never stores your passphrase and has no server access. If you lose it, the backup cannot be decrypted.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }
        }

        InlineErrorText(error = errorMessage.ifEmpty { null })
    }
}

@Composable
fun RestoreEncryptedBackupDialog(
    onDismiss: () -> Unit,
    onRestore: (bytes: ByteArray, passphrase: CharArray) -> Unit
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var fileBytes by remember { mutableStateOf<ByteArray?>(null) }
    var passphrase by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedFileUri = uri
            try {
                val input = context.contentResolver.openInputStream(uri)
                val bytes = input?.readBytes()
                input?.close()
                if (bytes != null && bytes.isNotEmpty()) {
                    fileBytes = bytes
                    selectedFileName = uri.lastPathSegment ?: "backup.hisaab"
                    errorMessage = ""
                } else {
                    errorMessage = "Selected file is empty"
                }
            } catch (e: Exception) {
                errorMessage = "Failed to read file: ${e.message ?: "Unknown error"}"
            }
        }
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Restore Encrypted Backup (.hisaab)",
        subtitle = "Select a .hisaab file from your device and enter the passphrase used to encrypt it.",
        modifier = Modifier.testTag("restore_encrypted_backup_dialog"),
        actions = {
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Quiet
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = {
                    val bytes = fileBytes
                    if (bytes == null || bytes.isEmpty()) {
                        errorMessage = "Please select a .hisaab backup file first"
                        return@GlassButton
                    }
                    if (passphrase.isEmpty()) {
                        errorMessage = "Please enter your backup passphrase"
                        return@GlassButton
                    }
                    onRestore(bytes, passphrase.toCharArray())
                },
                variant = GlassButtonVariant.Primary,
                testTag = "confirm_restore_encrypted_backup_button"
            ) {
                Text("Decrypt & Restore")
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                .clickable {
                    runCatching { filePicker.launch("*/*") }.onFailure {
                        errorMessage = "File picker is unavailable on this device."
                    }
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.AttachFile,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = selectedFileName ?: "Choose .hisaab file...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selectedFileName != null) colors.ink else colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = {
                    runCatching { filePicker.launch("*/*") }.onFailure {
                        errorMessage = "File picker is unavailable on this device."
                    }
                },
                border = BorderStroke(1.dp, colors.outline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink),
                modifier = Modifier
                    .heightIn(min = Sizes.minTouch)
                    .testTag("pick_backup_file_button")
            ) {
                Text("Browse", style = MaterialTheme.typography.labelSmall, color = colors.ink)
            }
        }

        OutlinedTextField(
            value = passphrase,
            onValueChange = {
                passphrase = it
                errorMessage = ""
            },
            label = { Text("Backup Passphrase") },
            singleLine = true,
            isError = errorMessage.isNotEmpty() && passphrase.isEmpty(),
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (showPassword) "Hide password" else "Show password",
                        tint = colors.inkSecondary
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("restore_passphrase_input"),
            shape = RoundedCornerShape(12.dp),
            colors = hisaabOutlinedTextFieldColors()
        )

        InlineErrorText(error = errorMessage.ifEmpty { null })
    }
}

@Composable
fun UnencryptedJsonWarningDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = HisaabTheme.colors
    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Unencrypted Plain JSON Warning",
        modifier = Modifier.testTag("unencrypted_json_warning_dialog"),
        actions = {
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Quiet
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
            GlassButton(
                onClick = onConfirm,
                variant = GlassButtonVariant.Danger,
                testTag = "confirm_plain_json_export_button",
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Text("Export Plain JSON Anyway", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = null,
                tint = colors.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "This export produces an unencrypted plaintext JSON file containing your complete ledger: accounts, balances, transactions, and debt records.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink
            )
        }
        Text(
            text = "Anyone who opens or receives this file can read your financial records without a password.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkSecondary
        )
        Text(
            text = "Recommendation: Use the password-protected .hisaab encrypted backup for sharing or external storage.",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colors.primary
        )
    }
}

@Composable
fun BackupRestoreSummaryDialog(
    summary: BackupRestoreSummary,
    onDismiss: () -> Unit
) {
    val colors = HisaabTheme.colors
    val dateStr = remember(summary.createdAtEpochMs) {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(summary.createdAtEpochMs))
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Backup Restored Successfully",
        subtitle = "Backup created: $dateStr",
        modifier = Modifier.testTag("backup_restore_summary_dialog"),
        actions = {
            GlassButton(
                onClick = onDismiss,
                variant = GlassButtonVariant.Primary
            ) {
                Text("Done")
            }
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = colors.success,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Verified & Restored Tables",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                summary.tableCounts.forEach { (table, count) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = table.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = "$count records",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                    }
                }
                if (summary.receiptCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Receipt Photos",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = "${summary.receiptCount} photos",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                    }
                }
            }
        }
    }
}

