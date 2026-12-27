package com.example.ui.screens

import android.content.Context
import androidx.core.content.edit
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.LocationCity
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.prayer.City
import com.example.core.prayer.PrayerCities
import com.example.core.money.PkrFormatter
import com.example.data.model.AccountType
import com.example.ui.components.FilterPillOption
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassFilterRow
import com.example.ui.components.GlassSurface
import com.example.ui.components.InlineErrorText
import com.example.ui.components.LocalHaptics
import com.example.ui.components.SuccessCheck
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.GlassAtmosphereBackdrop
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space
import com.example.ui.theme.ThemeMode

private enum class OnboardingAppearance(val label: String, val mode: ThemeMode, val amoled: Boolean) {
    LIGHT("Light", ThemeMode.LIGHT, false),
    DARK("Dark", ThemeMode.DARK, false),
    AMOLED("AMOLED", ThemeMode.DARK, true)
}

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onCreateAccount: (name: String, type: AccountType, openingPaisa: Long) -> Unit,
    selectedThemeMode: ThemeMode = ThemeMode.LIGHT,
    amoledMode: Boolean = true,
    onSelectAppearance: (mode: ThemeMode, amoled: Boolean) -> Unit = { _, _ -> },
    selectedCityKey: String? = null,
    onSelectCity: (City) -> Unit = {},
    selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    var currentStep by remember { mutableIntStateOf(1) }

    var accountName by remember { mutableStateOf("Cash Wallet") }
    var openingBalance by remember { mutableStateOf("0") }
    var accountStepError by remember { mutableStateOf<String?>(null) }
    var chosenCityKey by remember(selectedCityKey) { mutableStateOf(selectedCityKey) }

    fun markDoneAndFinish() {
        context.getSharedPreferences("hisaab_prefs", Context.MODE_PRIVATE).edit {
            putBoolean("onboarding_completed", true)
        }
        onFinished()
    }

    Box(modifier = modifier.fillMaxSize()) {
        GlassAtmosphereBackdrop()

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = Sizes.maxFormWidth)
                        .imePadding()
                        .padding(Space.l),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top 3-step indicator
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Space.s),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = Space.m)
                    ) {
                        for (step in 1..3) {
                            val isActive = step == currentStep
                            val isPast = step < currentStep
                            Box(
                                modifier = Modifier
                                    .size(if (isActive) 28.dp else 8.dp, 8.dp)
                                    .clip(RoundedCornerShape(Radius.pill))
                                    .background(
                                        when {
                                            isActive -> colors.primary
                                            isPast -> colors.primary.copy(alpha = 0.45f)
                                            else -> HisaabTheme.glass.subtleFill
                                        }
                                    )
                            )
                        }
                    }

                    // Step Content
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(targetState = currentStep, label = "onboarding_step") { step ->
                            when (step) {
                                1 -> StepWelcome(
                                    selectedThemeMode = selectedThemeMode,
                                    amoledMode = amoledMode,
                                    onSelectAppearance = onSelectAppearance,
                                    selectedLanguage = selectedLanguage,
                                    onSelectLanguage = onSelectLanguage
                                )
                                2 -> StepWalletAndPrayerCity(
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
                                    chosenCityKey = chosenCityKey,
                                    onCityPicked = { city ->
                                        chosenCityKey = city.key
                                        onSelectCity(city)
                                    },
                                    errorMessage = accountStepError
                                )
                                3 -> StepSecurityDone(chosenCityName = PrayerCities.byKey(chosenCityKey)?.en)
                            }
                        }
                    }

                    // Bottom Navigation Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = Space.m),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentStep in 2..3) {
                            TextButton(
                                onClick = { currentStep-- },
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .testTag("onboarding_back_button")
                            ) {
                                Text(stringResource(R.string.onboarding_back), color = colors.inkSecondary)
                            }
                        } else {
                            TextButton(
                                onClick = { markDoneAndFinish() },
                                modifier = Modifier
                                    .heightIn(min = Sizes.minTouch)
                                    .testTag("onboarding_skip_button")
                            ) {
                                Text(stringResource(R.string.onboarding_skip_all), color = colors.inkSecondary)
                            }
                        }

                        if (currentStep < 3) {
                            GlassButton(
                                onClick = {
                                    if (currentStep == 2) {
                                        if (accountName.isBlank()) {
                                            haptics?.reject()
                                            accountStepError = "Enter an account name or tap Skip All"
                                            return@GlassButton
                                        }
                                        val parsed = if (openingBalance.isBlank()) 0L else PkrFormatter.parsePaisa(openingBalance)
                                        if (parsed == null || parsed < 0L) {
                                            haptics?.reject()
                                            accountStepError = "Enter a valid non-negative opening balance"
                                            return@GlassButton
                                        }
                                        onCreateAccount(accountName.trim(), AccountType.CASH_WALLET, parsed)
                                    }
                                    haptics?.confirm()
                                    currentStep++
                                },
                                variant = GlassButtonVariant.Primary,
                                testTag = "onboarding_next_button"
                            ) {
                                Text(stringResource(R.string.onboarding_next))
                            }
                        } else {
                            GlassButton(
                                onClick = {
                                    haptics?.confirm()
                                    markDoneAndFinish()
                                },
                                variant = GlassButtonVariant.Primary,
                                testTag = "onboarding_finish_button"
                            ) {
                                Text(stringResource(R.string.onboarding_get_started))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepWelcome(
    selectedThemeMode: ThemeMode,
    amoledMode: Boolean,
    onSelectAppearance: (mode: ThemeMode, amoled: Boolean) -> Unit,
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val colors = HisaabTheme.colors
    val currentAppearance = when {
        selectedThemeMode == ThemeMode.DARK && amoledMode -> OnboardingAppearance.AMOLED
        selectedThemeMode == ThemeMode.DARK -> OnboardingAppearance.DARK
        else -> OnboardingAppearance.LIGHT
    }
    val appearanceOptions = remember {
        OnboardingAppearance.entries.map { opt ->
            FilterPillOption(opt, opt.label, testTag = "onboarding_theme_${opt.name.lowercase()}")
        }
    }
    val languageOptions = remember {
        AppLanguage.entries.map { lang ->
            FilterPillOption(lang, lang.nativeLabel, testTag = "onboarding_lang_${lang.name.lowercase()}")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            variant = GlassVariant.Card,
            contentPadding = PaddingValues(Space.xl)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val glass = HisaabTheme.glass
                Box(
                    modifier = Modifier
                        .width(184.dp)
                        .height(138.dp)
                        .clip(RoundedCornerShape(Radius.l))
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(glass.borderHighlight, glass.borderEdge, glass.borderShadow)
                            ),
                            RoundedCornerShape(Radius.l)
                        )
                        .background(colors.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_onboarding_gold),
                        contentDescription = "Hisaab Do Bhai Liquid Glass welcome illustration",
                        contentScale = ContentScale.Crop,
                        alpha = if (colors.isDark) 0.92f else 1f,
                        modifier = Modifier
                            .width(184.dp)
                            .height(138.dp)
                            .clip(RoundedCornerShape(Radius.l))
                    )
                }

                Spacer(Modifier.height(Space.l))

                Text(
                    text = stringResource(R.string.onboarding_greeting),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(Space.xs))

                Text(
                    text = stringResource(R.string.onboarding_welcome),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(Space.m))

                Text(
                    text = stringResource(R.string.onboarding_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(Space.l))

                Text(
                    text = stringResource(R.string.onboarding_choose_language),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Spacer(Modifier.height(Space.s))
                GlassFilterRow(
                    options = languageOptions,
                    selectedValue = selectedLanguage,
                    onSelect = onSelectLanguage,
                    contentPadding = PaddingValues(0.dp)
                )

                Spacer(Modifier.height(Space.l))

                Text(
                    text = stringResource(R.string.onboarding_choose_theme),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Spacer(Modifier.height(Space.s))
                GlassFilterRow(
                    options = appearanceOptions,
                    selectedValue = currentAppearance,
                    onSelect = { onSelectAppearance(it.mode, it.amoled) },
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }
    }
}

@Composable
private fun StepWalletAndPrayerCity(
    accountName: String,
    onNameChange: (String) -> Unit,
    openingBalance: String,
    onOpeningChange: (String) -> Unit,
    chosenCityKey: String?,
    onCityPicked: (City) -> Unit,
    errorMessage: String? = null
) {
    val colors = HisaabTheme.colors
    val featuredCities = remember { PrayerCities.all.take(8) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            variant = GlassVariant.Card,
            contentPadding = PaddingValues(Space.xl)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(colors.income.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = colors.income, modifier = Modifier.size(34.dp))
                }

                Spacer(Modifier.height(Space.m))

                Text(
                    text = "Wallet & Prayer City",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(Space.xs))

                Text(
                    text = "Start with your primary cash wallet and optionally pick a manual city for prayer & Qibla calculations.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(Space.l))

                val focusManager = LocalFocusManager.current
                OutlinedTextField(
                    value = accountName,
                    onValueChange = onNameChange,
                    label = { Text("Account Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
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
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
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

                Spacer(Modifier.height(Space.l))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.LocationCity, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Manual Prayer City (Zero GPS Permission)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Uses built-in city coordinates offline so location permissions are never needed.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(Space.xs))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                    contentPadding = PaddingValues(vertical = Space.xs)
                ) {
                    items(featuredCities, key = { it.key }) { city ->
                        GlassFilterChip(
                            label = city.en,
                            selected = chosenCityKey == city.key,
                            onClick = { onCityPicked(city) },
                            modifier = Modifier.testTag("onboarding_city_${city.key}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepSecurityDone(chosenCityName: String?) {
    val colors = HisaabTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            variant = GlassVariant.Card,
            contentPadding = PaddingValues(Space.xl)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SuccessCheck(
                    modifier = Modifier.size(76.dp),
                    color = colors.primary
                )

                Spacer(Modifier.height(Space.l))

                Text(
                    text = "You're All Set!",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(Space.s))

                val cityLine = if (!chosenCityName.isNullOrBlank()) {
                    "Prayer times configured for $chosenCityName using offline coordinates. "
                } else {
                    "You can choose your prayer city anytime in Prayer Settings without any GPS permission. "
                }

                Text(
                    text = "${cityLine}Biometric lock, home widgets, and local encrypted backups are ready whenever you need them in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(Space.l))

                GlassSurface(
                    variant = GlassVariant.Subtle,
                    shape = RoundedCornerShape(Radius.m),
                    contentPadding = PaddingValues(Space.m),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(Space.s)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Backup,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "100% Offline Backup Responsibility",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink
                            )
                            Text(
                                text = "Because nothing leaves your phone, export an encrypted .hisaab backup from Settings regularly — it protects your ledger if you switch devices or forget your Vault PIN.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

