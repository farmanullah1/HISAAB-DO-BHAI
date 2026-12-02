package com.example.ui.security

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Sizes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
fun BiometricLockScreen(
    securityManager: SecurityManager,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val targetPinLength by securityManager.pinLength.collectAsStateWithLifecycle()
    val lockoutUntilEpochMs by securityManager.lockoutUntilEpochMs.collectAsStateWithLifecycle()
    val isBiometricEnabled by securityManager.isBiometricEnabled.collectAsStateWithLifecycle()
    val biometricStatus = remember(isBiometricEnabled) { securityManager.getBiometricStatus() }
    val canUseBiometric = isBiometricEnabled && biometricStatus == BiometricStatus.AVAILABLE
    val hasConfiguredPin = remember(targetPinLength) { securityManager.hasVaultPin() }

    // Prevent device back button from escaping lock screen
    BackHandler(enabled = true) {
        activity?.moveTaskToBack(true)
    }

    DisposableEffect(Unit) {
        onDispose {
            securityManager.cancelBiometricPrompt()
        }
    }

    var enteredPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var remainingLockoutMs by remember { mutableLongStateOf(securityManager.getRemainingLockoutMs()) }
    var statusMessage by remember(targetPinLength, canUseBiometric, hasConfiguredPin) {
        mutableStateOf(
            when {
                !hasConfiguredPin -> "No Vault PIN configured. Use Forgot PIN below to recover or reset."
                canUseBiometric -> "Touch sensor or enter $targetPinLength-digit Vault PIN"
                else -> "Enter your $targetPinLength-digit Vault PIN"
            }
        )
    }
    val shakeOffset = remember { Animatable(0f) }

    var showRecoveryDialog by remember { mutableStateOf(false) }
    var showEraseConfirmationDialog by remember { mutableStateOf(false) }
    var recoveryError by remember { mutableStateOf<String?>(null) }
    var eraseConfirmInput by remember { mutableStateOf("") }
    var isResettingVault by remember { mutableStateOf(false) }

    // Live countdown ticker whenever persistent lockout is active
    LaunchedEffect(lockoutUntilEpochMs) {
        while (true) {
            val remaining = securityManager.getRemainingLockoutMs()
            remainingLockoutMs = remaining
            if (remaining <= 0L) {
                if (isError && statusMessage.startsWith("Too many attempts")) {
                    isError = false
                    statusMessage = if (canUseBiometric) {
                        "Touch sensor or enter $targetPinLength-digit Vault PIN"
                    } else {
                        "Enter your $targetPinLength-digit Vault PIN"
                    }
                }
                break
            }
            val seconds = ceil(remaining / 1000.0).toLong().coerceAtLeast(1L)
            isError = true
            statusMessage = "Too many attempts. Try again in ${seconds}s."
            delay(500L)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    fun triggerBiometricPrompt(isRecovery: Boolean = false) {
        if (activity != null && canUseBiometric) {
            statusMessage = "Waiting for biometric verification..."
            securityManager.promptBiometric(
                activity = activity,
                isRecovery = isRecovery,
                onSuccess = {
                    showRecoveryDialog = false
                    onUnlocked()
                },
                onError = { err ->
                    if (isRecovery) {
                        recoveryError = err
                    } else {
                        statusMessage = err
                    }
                }
            )
        }
    }

    LaunchedEffect(canUseBiometric) {
        if (canUseBiometric) {
            delay(250)
            triggerBiometricPrompt(isRecovery = false)
        }
    }

    fun triggerShakeAndClear() {
        coroutineScope.launch {
            shakeOffset.animateTo(targetValue = 20f, animationSpec = tween(55))
            shakeOffset.animateTo(-20f, tween(55))
            shakeOffset.animateTo(12f, tween(55))
            shakeOffset.animateTo(-12f, tween(55))
            shakeOffset.animateTo(0f, tween(55))
            delay(500)
            enteredPin = ""
            if (remainingLockoutMs <= 0L) {
                isError = false
            }
        }
    }

    fun handleDigit(d: Char) {
        if (remainingLockoutMs > 0L || isResettingVault) return
        if (enteredPin.length < targetPinLength) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val newPin = enteredPin + d
            enteredPin = newPin
            if (newPin.length == targetPinLength) {
                when (val result = securityManager.attemptPinVerification(newPin)) {
                    PinVerificationResult.Success -> {
                        securityManager.unlock()
                        onUnlocked()
                    }
                    is PinVerificationResult.Invalid -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isError = true
                        statusMessage =
                            "Incorrect PIN. ${result.remainingBeforeLockout} attempt(s) before temporary lockout."
                        triggerShakeAndClear()
                    }
                    is PinVerificationResult.LockedOut -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isError = true
                        val sec = ceil(result.remainingMs / 1000.0).toLong().coerceAtLeast(1L)
                        remainingLockoutMs = result.remainingMs
                        statusMessage = "Too many attempts. Try again in ${sec}s."
                        triggerShakeAndClear()
                    }
                    PinVerificationResult.NotConfigured -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isError = true
                        statusMessage = "Vault PIN not set. Use Forgot PIN below to unlock or reset."
                        triggerShakeAndClear()
                    }
                }
            }
        }
    }

    fun handleBackspace() {
        if (remainingLockoutMs > 0L || isResettingVault) return
        if (enteredPin.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            enteredPin = enteredPin.dropLast(1)
            isError = false
        }
    }

    val colors = HisaabTheme.colors
    val isLockedOut = remainingLockoutMs > 0L

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("biometric_lock_screen"),
        color = colors.canvas,
        contentColor = colors.ink
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .heightIn(min = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header Section
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(colors.surfaceRaised)
                            .border(1.5.dp, colors.outline, RoundedCornerShape(24.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Vault Locked",
                            tint = if (isLockedOut) colors.error else colors.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Hisaab Do Bhai",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )

                    Text(
                        text = "Private Financial Vault",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // PIN Dots with shake animation
                    Row(
                        modifier = Modifier
                            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        for (i in 0 until targetPinLength) {
                            val isFilled = i < enteredPin.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isError -> colors.error
                                            isFilled -> colors.primary
                                            else -> colors.surfaceRaised
                                        }
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isError) colors.error else if (isFilled) colors.primary else colors.outline,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }

                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isError || isLockedOut) colors.error else colors.inkSecondary,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .testTag("lock_status_message"),
                        textAlign = TextAlign.Center
                    )

                    if (isBiometricEnabled && biometricStatus != BiometricStatus.AVAILABLE) {
                        Text(
                            text = biometricStatus.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(top = 4.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Keypad & Biometric Scanner Button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (canUseBiometric) {
                        Box(
                            modifier = Modifier
                                .scale(pulseScale)
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.surfaceRaised)
                                .border(1.5.dp, colors.outline, RoundedCornerShape(20.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        triggerBiometricPrompt(isRecovery = false)
                                    }
                                )
                                .padding(horizontal = 22.dp, vertical = 10.dp)
                                .testTag("biometric_quick_prompt_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "Scan Biometric",
                                    tint = colors.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Unlock with Biometrics",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                    }

                    val rows = listOf(
                        listOf('1', '2', '3'),
                        listOf('4', '5', '6'),
                        listOf('7', '8', '9'),
                        listOf(' ', '0', 'B')
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(0.85f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                row.forEach { char ->
                                    if (char == ' ') {
                                        Spacer(modifier = Modifier.weight(1f))
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(58.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    if (isLockedOut) colors.surface else colors.surfaceRaised
                                                )
                                                .border(1.dp, colors.outline, RoundedCornerShape(16.dp))
                                                .clickable(
                                                    enabled = !isLockedOut && !isResettingVault,
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = ripple(),
                                                    onClick = {
                                                        if (char == 'B') handleBackspace() else handleDigit(char)
                                                    }
                                                )
                                                .testTag(if (char == 'B') "vault_key_backspace" else "vault_key_$char"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (char == 'B') {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                    contentDescription = "Backspace",
                                                    tint = if (isLockedOut) colors.inkSecondary else colors.ink,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            } else {
                                                Text(
                                                    text = char.toString(),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isLockedOut) colors.inkSecondary else colors.ink
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TextButton(
                        onClick = {
                            recoveryError = null
                            showRecoveryDialog = true
                        },
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .testTag("forgot_pin_button")
                    ) {
                        Text(
                            text = "Forgot PIN?",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary
                        )
                    }
                }
            }
        }
    }

    if (showRecoveryDialog) {
        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            modifier = Modifier.widthIn(max = 460.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = colors.surfaceRaised,
            title = {
                Text(
                    text = "Recover or Reset Vault",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Hisaab Do Bhai works 100% offline with no server password recovery.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                    if (canUseBiometric) {
                        Button(
                            onClick = {
                                recoveryError = null
                                triggerBiometricPrompt(isRecovery = true)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Sizes.minTouch)
                                .testTag("recovery_biometric_button")
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Unlock with Biometrics & Reset PIN")
                        }
                    } else {
                        Text(
                            text = "Biometric recovery unavailable (${biometricStatus.description}).",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }

                    InlineErrorText(error = recoveryError)

                    OutlinedButton(
                        onClick = {
                            showRecoveryDialog = false
                            eraseConfirmInput = ""
                            showEraseConfirmationDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .testTag("recovery_open_erase_button")
                    ) {
                        Text("Erase & Reset Vault")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showRecoveryDialog = false },
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Close", color = colors.inkSecondary)
                }
            }
        )
    }

    if (showEraseConfirmationDialog) {
        val canErase = eraseConfirmInput.trim().equals("RESET", ignoreCase = false) && !isResettingVault
        AlertDialog(
            onDismissRequest = { if (!isResettingVault) showEraseConfirmationDialog = false },
            modifier = Modifier.widthIn(max = 460.dp),
            shape = RoundedCornerShape(20.dp),
            containerColor = colors.surfaceRaised,
            title = {
                Text(
                    text = "Erase Local Vault?",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.error
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "This permanently deletes all accounts, transactions, Karz & Kameti records, receipts, reminders, and Vault PIN on this device. Only proceed if you exported an encrypted .hisaab backup or accept losing local data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                    OutlinedTextField(
                        value = eraseConfirmInput,
                        onValueChange = { eraseConfirmInput = it },
                        label = { Text("Type RESET to confirm") },
                        singleLine = true,
                        colors = hisaabOutlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_vault_reset_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isResettingVault = true
                        coroutineScope.launch {
                            val result = securityManager.eraseVaultAndReset()
                            isResettingVault = false
                            if (result.isSuccess) {
                                showEraseConfirmationDialog = false
                                onUnlocked()
                            } else {
                                recoveryError = result.exceptionOrNull()?.message ?: "Unable to erase vault"
                                showEraseConfirmationDialog = false
                                showRecoveryDialog = true
                            }
                        }
                    },
                    enabled = canErase,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = Sizes.minTouch)
                        .testTag("confirm_vault_reset_button")
                ) {
                    Text(if (isResettingVault) "Erasing..." else "Erase Everything")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEraseConfirmationDialog = false },
                    enabled = !isResettingVault,
                    modifier = Modifier.heightIn(min = Sizes.minTouch)
                ) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            }
        )
    }
}
