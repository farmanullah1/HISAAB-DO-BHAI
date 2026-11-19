package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountType
import com.example.domain.Money
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayButtonStyle
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onCreateAccount: (name: String, type: AccountType, openingPaisa: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    var currentStep by remember { mutableIntStateOf(1) }

    var accountName by remember { mutableStateOf("Cash Wallet") }
    var openingBalance by remember { mutableStateOf("0") }
    var accountStepError by remember { mutableStateOf<String?>(null) }

    fun markDoneAndFinish() {
        context.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("onboarding_completed", true)
            .apply()
        onFinished()
    }

    Scaffold(
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Space.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Stepper dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.s),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = Space.m)
            ) {
                for (step in 1..4) {
                    val isActive = step == currentStep
                    val isPast = step < currentStep
                    Box(
                        modifier = Modifier
                            .size(if (isActive) 24.dp else 8.dp, 8.dp)
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(
                                when {
                                    isActive -> colors.primary
                                    isPast -> colors.primary.copy(alpha = 0.4f)
                                    else -> colors.surfaceRaised
                                }
                            )
                    )
                }
            }

            // Step Content
            AnimatedContent(targetState = currentStep, label = "onboarding_step") { step ->
                when (step) {
                    1 -> StepWelcome()
                    2 -> StepAccount(
                        accountName = accountName,
                        onNameChange = {
                            accountName = it
                            accountStepError = null
                        },
                        openingBalance = openingBalance,
                        onOpeningChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                openingBalance = input
                                accountStepError = null
                            }
                        },
                        errorMessage = accountStepError
                    )
                    3 -> StepPrayerSetup()
                    4 -> StepSecurityDone()
                }
            }

            // Bottom Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Space.m),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStep > 1 && currentStep < 4) {
                    TextButton(
                        onClick = { currentStep-- },
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .testTag("onboarding_back_button")
                    ) {
                        Text("Back", color = colors.inkSecondary)
                    }
                } else if (currentStep < 4) {
                    TextButton(
                        onClick = { markDoneAndFinish() },
                        modifier = Modifier
                            .heightIn(min = Sizes.minTouch)
                            .testTag("onboarding_skip_button")
                    ) {
                        Text("Skip All", color = colors.inkSecondary)
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }

                if (currentStep < 4) {
                    ClayButton(
                        onClick = {
                            if (currentStep == 2) {
                                if (accountName.isBlank()) {
                                    accountStepError = "Enter an account name or tap Skip All"
                                    return@ClayButton
                                }
                                val parsed = if (openingBalance.isBlank()) 0L else Money.parsePaisa(openingBalance)
                                if (parsed == null || parsed < 0L) {
                                    accountStepError = "Enter a valid non-negative opening balance"
                                    return@ClayButton
                                }
                                onCreateAccount(accountName.trim(), AccountType.CASH_WALLET, parsed)
                            }
                            currentStep++
                        },
                        style = ClayButtonStyle.Filled
                    ) {
                        Text("Next")
                    }
                } else {
                    ClayButton(
                        onClick = { markDoneAndFinish() },
                        style = ClayButtonStyle.Filled
                    ) {
                        Text("Get Started")
                    }
                }
            }
        }
    }
}

@Composable
private fun StepWelcome() {
    val colors = HisaabTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = colors.primary, modifier = Modifier.size(40.dp))
        }

        Spacer(Modifier.height(Space.l))

        Text(
            text = "Assalam-o-Alaikum",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = colors.ink,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(Space.s))

        Text(
            text = "Welcome to Hisaab Do Bhai",
            style = MaterialTheme.typography.titleMedium,
            color = colors.primary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(Space.m))

        Text(
            text = "A quiet, offline-first personal ledger built for Pakistan. Your financial data is stored 100% locally on this phone and never leaves your device.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StepAccount(
    accountName: String,
    onNameChange: (String) -> Unit,
    openingBalance: String,
    onOpeningChange: (String) -> Unit,
    errorMessage: String? = null
) {
    val colors = HisaabTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(colors.income.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = colors.income, modifier = Modifier.size(40.dp))
        }

        Spacer(Modifier.height(Space.l))

        Text(
            text = "Set Up Cash Wallet",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colors.ink,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(Space.s))

        Text(
            text = "Optionally give your primary cash wallet a name and starting balance in Rupees.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(Space.l))

        OutlinedTextField(
            value = accountName,
            onValueChange = onNameChange,
            label = { Text("Account Name") },
            singleLine = true,
            shape = RoundedCornerShape(Radius.m),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_account_name_input"),
            colors = hisaabOutlinedTextFieldColors()
        )

        Spacer(Modifier.height(Space.m))

        OutlinedTextField(
            value = openingBalance,
            onValueChange = onOpeningChange,
            label = { Text("Opening Balance (Rs.)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(Radius.m),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_opening_balance_input"),
            colors = hisaabOutlinedTextFieldColors()
        )

        if (errorMessage != null) {
            Spacer(Modifier.height(Space.s))
            InlineErrorText(error = errorMessage, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun StepPrayerSetup() {
    val colors = HisaabTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Mosque, contentDescription = null, tint = colors.primary, modifier = Modifier.size(40.dp))
        }

        Spacer(Modifier.height(Space.l))

        Text(
            text = "Prayer Times & Mosques",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colors.ink,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(Space.s))

        Text(
            text = "The app includes astronomical prayer calculations with your local mosque's jamaat timetable. You can customize your city and add your local masjid anytime from Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StepSecurityDone() {
    val colors = HisaabTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(40.dp))
        }

        Spacer(Modifier.height(Space.l))

        Text(
            text = "You're All Set!",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colors.ink,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(Space.s))

        Text(
            text = "Biometric lock and privacy shields are available in Settings. Tap below to begin using your ledger.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary,
            textAlign = TextAlign.Center
        )
    }
}
