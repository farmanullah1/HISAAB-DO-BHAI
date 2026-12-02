package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.security.PinVerificationResult
import com.example.ui.security.SecurityManager
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes

@Composable
fun SettingsSetVaultPinDialog(
    securityManager: SecurityManager,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val colors = HisaabTheme.colors
    val requiresCurrentPin = remember { securityManager.hasVaultPin() }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 500.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = colors.surface,
        title = {
            Text(
                text = if (requiresCurrentPin) "Change Vault PIN" else "Set Vault PIN",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Choose a 4 to 6 digit numeric PIN. Store backups safely — this offline app cannot recover a forgotten PIN without biometrics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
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
                        shape = RoundedCornerShape(12.dp),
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
                    shape = RoundedCornerShape(12.dp),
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
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("confirm_vault_pin_input"),
                    colors = hisaabOutlinedTextFieldColors()
                )
                InlineErrorText(error = pinError.ifEmpty { null })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (requiresCurrentPin) {
                        when (val auth = securityManager.attemptPinVerification(currentPin)) {
                            PinVerificationResult.Success -> Unit
                            is PinVerificationResult.Invalid -> {
                                pinError = "Current PIN is incorrect (${auth.remainingBeforeLockout} attempt(s) left)"
                                return@Button
                            }
                            is PinVerificationResult.LockedOut -> {
                                val sec = ((auth.remainingMs + 999L) / 1000L).coerceAtLeast(1L)
                                pinError = "Too many failed attempts. Wait ${sec}s."
                                return@Button
                            }
                            PinVerificationResult.NotConfigured -> Unit
                        }
                    }
                    if (newPin.length !in 4..6 || !newPin.all { it.isDigit() }) {
                        pinError = "New PIN must be 4 to 6 digits"
                        return@Button
                    }
                    if (newPin != confirmPin) {
                        pinError = "PIN entries do not match"
                        return@Button
                    }
                    securityManager.setVaultPin(newPin)
                    securityManager.setLockConfigured(true)
                    onSaved()
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = Sizes.minTouch).testTag("save_pin_button")
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Sizes.minTouch)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    )
}
