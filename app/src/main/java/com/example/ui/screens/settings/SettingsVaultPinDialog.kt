package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassDialog
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.security.PinVerificationResult
import com.example.ui.security.SecurityManager
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import kotlinx.coroutines.launch

@Composable
fun SettingsSetVaultPinDialog(
    securityManager: SecurityManager,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val colors = HisaabTheme.colors
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val requiresCurrentPin = remember { securityManager.hasVaultPin() }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    GlassDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = if (requiresCurrentPin) "Change Vault PIN" else "Set Vault PIN",
        subtitle = "Choose a 4 to 6 digit numeric PIN. Store encrypted backups safely — offline privacy cannot recover a forgotten PIN without biometrics.",
        actions = {
            GlassButton(
                onClick = onDismiss,
                enabled = !isSaving,
                variant = GlassButtonVariant.Quiet,
                testTag = "cancel_pin_button"
            ) {
                Text("Cancel")
            }
            GlassButton(
                onClick = {
                    if (isSaving) return@GlassButton
                    if (newPin.length !in 4..6 || !newPin.all { it.isDigit() }) {
                        pinError = "New PIN must be 4 to 6 digits"
                        return@GlassButton
                    }
                    if (newPin != confirmPin) {
                        pinError = "PIN entries do not match"
                        return@GlassButton
                    }
                    isSaving = true
                    scope.launch {
                        if (requiresCurrentPin) {
                            when (val auth = securityManager.attemptPinVerificationAsync(currentPin)) {
                                PinVerificationResult.Success -> Unit
                                is PinVerificationResult.Invalid -> {
                                    isSaving = false
                                    pinError = "Current PIN is incorrect (${auth.remainingBeforeLockout} attempt(s) left)"
                                    return@launch
                                }
                                is PinVerificationResult.LockedOut -> {
                                    isSaving = false
                                    val sec = ((auth.remainingMs + 999L) / 1000L).coerceAtLeast(1L)
                                    pinError = "Too many failed attempts. Wait ${sec}s."
                                    return@launch
                                }
                                PinVerificationResult.NotConfigured -> Unit
                            }
                        }
                        securityManager.setVaultPinAsync(newPin)
                        securityManager.setLockConfigured(true)
                        isSaving = false
                        onSaved()
                    }
                },
                enabled = !isSaving,
                variant = GlassButtonVariant.Primary,
                testTag = "save_pin_button"
            ) {
                Text(if (isSaving) "Saving..." else "Save PIN")
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (requiresCurrentPin) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = {
                        if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                            currentPin = it
                            pinError = ""
                        }
                    },
                    label = { Text("Current Vault PIN") },
                    singleLine = true,
                    isError = pinError.isNotEmpty(),
                    shape = RoundedCornerShape(Radius.m),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("current_vault_pin_input"),
                    colors = hisaabOutlinedTextFieldColors()
                )
            }
            OutlinedTextField(
                value = newPin,
                onValueChange = {
                    if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                        newPin = it
                        pinError = ""
                    }
                },
                label = { Text("New PIN (4–6 digits)") },
                singleLine = true,
                isError = pinError.isNotEmpty(),
                shape = RoundedCornerShape(Radius.m),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth().testTag("vault_pin_input"),
                colors = hisaabOutlinedTextFieldColors()
            )
            OutlinedTextField(
                value = confirmPin,
                onValueChange = {
                    if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                        confirmPin = it
                        pinError = ""
                    }
                },
                label = { Text("Confirm New PIN") },
                singleLine = true,
                isError = pinError.isNotEmpty(),
                shape = RoundedCornerShape(Radius.m),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth().testTag("confirm_vault_pin_input"),
                colors = hisaabOutlinedTextFieldColors()
            )
            if (pinError.isEmpty()) {
                Text(
                    text = "Tip: Enable biometrics in Settings after saving your PIN.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
            }
            InlineErrorText(error = pinError.ifEmpty { null })
        }
    }
}
