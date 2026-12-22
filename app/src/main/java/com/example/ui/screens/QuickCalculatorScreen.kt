package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.finance.FinancialCalculators
import com.example.core.money.PkrFormatter
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonVariant
import com.example.ui.components.GlassCard
import com.example.ui.components.FilterPillOption
import com.example.ui.components.HisaabFilterRow
import com.example.ui.components.HisaabTopBar
import com.example.ui.components.InlineErrorText
import com.example.ui.components.hisaabOutlinedTextFieldColors
import com.example.ui.theme.HisaabTheme
import com.example.ui.theme.Radius
import com.example.ui.theme.Sizes
import com.example.ui.theme.Space

enum class CalculatorMode(val label: String) {
    INSTALLMENT("Installments"),
    SAVINGS_GOAL("Savings Target"),
    DISCOUNT_SPLIT("Discount & Split")
}

@Composable
fun QuickCalculatorScreen(
    onNavigateBack: () -> Unit,
    onSaveInstallmentAsDebt: (amountPaisa: Long, description: String) -> Unit = { _, _ -> },
    onLogDownPayment: (amountPaisa: Long, note: String) -> Unit = { _, _ -> },
    onCreateSavingsGoal: (name: String, targetPaisa: Long) -> Unit = { _, _ -> },
    onSendToBillSplitter: (totalPaisa: Long, peopleCount: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val colors = HisaabTheme.colors
    var mode by remember { mutableStateOf(CalculatorMode.INSTALLMENT) }

    // Installment state
    var instTitleInput by remember { mutableStateOf("Installment Purchase") }
    var instTotalInput by remember { mutableStateOf("60000") }
    var instDownInput by remember { mutableStateOf("12000") }
    var instMonthsInput by remember { mutableStateOf("6") }
    var instMarkupInput by remember { mutableStateOf("0") }

    // Savings target state
    var goalNameInput by remember { mutableStateOf("Savings Plan") }
    var goalTargetInput by remember { mutableStateOf("100000") }
    var goalSavedInput by remember { mutableStateOf("25000") }
    var goalMonthsInput by remember { mutableStateOf("6") }

    // Discount & Split state
    var billBaseInput by remember { mutableStateOf("4500") }
    var billDiscountInput by remember { mutableStateOf("10") }
    var billTaxInput by remember { mutableStateOf("16") }
    var billPeopleInput by remember { mutableStateOf("3") }

    val modeOptions = remember {
        CalculatorMode.entries.map { m ->
            FilterPillOption(
                value = m,
                label = m.label,
                testTag = "calc_mode_${m.name.lowercase()}"
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            HisaabTopBar(
                title = "Quick Calculators",
                subtitle = "Offline EMI, savings & bill tools",
                onBack = onNavigateBack,
                backTestTag = "calculator_back_button",
                actions = {
                    IconButton(
                        onClick = {
                            when (mode) {
                                CalculatorMode.INSTALLMENT -> {
                                    instTotalInput = ""
                                    instDownInput = "0"
                                    instMonthsInput = "6"
                                    instMarkupInput = "0"
                                }
                                CalculatorMode.SAVINGS_GOAL -> {
                                    goalTargetInput = ""
                                    goalSavedInput = "0"
                                    goalMonthsInput = "6"
                                }
                                CalculatorMode.DISCOUNT_SPLIT -> {
                                    billBaseInput = ""
                                    billDiscountInput = "0"
                                    billTaxInput = "0"
                                    billPeopleInput = "2"
                                }
                            }
                        },
                        modifier = Modifier
                            .size(Sizes.minTouch)
                            .testTag("calculator_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset current calculator",
                            tint = colors.ink
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HisaabFilterRow(
                options = modeOptions,
                selectedValue = mode,
                onSelect = { mode = it },
                modifier = Modifier
                    .widthIn(max = Sizes.maxFormWidth)
                    .padding(vertical = Space.xs)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = Sizes.maxFormWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.l, vertical = Space.m),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                when (mode) {
                    CalculatorMode.INSTALLMENT -> {
                        val totalPaisa = if (instTotalInput.isBlank()) 0L else PkrFormatter.parsePaisa(instTotalInput)
                        val downPaisa = if (instDownInput.isBlank()) 0L else PkrFormatter.parsePaisa(instDownInput)
                        val monthsVal = instMonthsInput.trim().toIntOrNull()
                        val markupVal = if (instMarkupInput.isBlank()) 0f else instMarkupInput.trim().toFloatOrNull()

                        val formatError = when {
                            instTotalInput.isNotBlank() && totalPaisa == null -> "Enter a valid total price"
                            instDownInput.isNotBlank() && downPaisa == null -> "Enter a valid down payment"
                            monthsVal == null -> "Enter a valid month count"
                            markupVal == null -> "Enter a valid markup percentage"
                            else -> null
                        }

                        val result = if (formatError == null && totalPaisa != null && downPaisa != null && monthsVal != null && markupVal != null) {
                            FinancialCalculators.calculateInstallmentPlan(
                                totalAmountPaisa = totalPaisa,
                                downPaymentPaisa = downPaisa,
                                months = monthsVal,
                                markupPercent = markupVal
                            )
                        } else null

                        val displayError = formatError ?: result?.error

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Installment Plan Inputs",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                            Spacer(Modifier.height(Space.m))

                            OutlinedTextField(
                                value = instTitleInput,
                                onValueChange = { instTitleInput = it },
                                label = { Text("Item / Plan Label") },
                                singleLine = true,
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_inst_title_input")
                            )
                            Spacer(Modifier.height(Space.s))

                            OutlinedTextField(
                                value = instTotalInput,
                                onValueChange = { instTotalInput = it },
                                label = { Text("Total Price (PKR)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_inst_total_input")
                            )
                            Spacer(Modifier.height(Space.s))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.s)
                            ) {
                                OutlinedTextField(
                                    value = instDownInput,
                                    onValueChange = { instDownInput = it },
                                    label = { Text("Down Payment (PKR)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("calc_inst_down_input")
                                )
                                OutlinedTextField(
                                    value = instMonthsInput,
                                    onValueChange = { instMonthsInput = it },
                                    label = { Text("Months") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier
                                        .weight(0.75f)
                                        .testTag("calc_inst_months_input")
                                )
                            }
                            Spacer(Modifier.height(Space.s))

                            OutlinedTextField(
                                value = instMarkupInput,
                                onValueChange = { instMarkupInput = it },
                                label = { Text("Markup (%)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_inst_markup_input")
                            )

                            InlineErrorText(displayError)
                        }

                        if (result != null && result.error == null) {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Monthly Installment",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkSecondary
                                )
                                Spacer(Modifier.height(Space.xs))
                                Text(
                                    text = PkrFormatter.formatPaisa(result.monthlyInstallmentPaisa),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primary
                                )
                                Spacer(Modifier.height(Space.m))
                                CalculatorSummaryRow("Financed Principal", PkrFormatter.formatPaisa(result.financedPaisa))
                                CalculatorSummaryRow("Down Payment", PkrFormatter.formatPaisa(result.downPaymentPaisa))
                                CalculatorSummaryRow("Total Payable", PkrFormatter.formatPaisa(result.totalPayableWithMarkupPaisa), bold = true)

                                if (result.schedulePreview.isNotEmpty()) {
                                    Spacer(Modifier.height(Space.m))
                                    HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                                    Spacer(Modifier.height(Space.s))
                                    Text(
                                        text = if (result.months > 12) "Schedule Preview (First 12 Months)" else "Payment Schedule",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.inkSecondary
                                    )
                                    Spacer(Modifier.height(Space.s))
                                    result.schedulePreview.forEach { row ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Month #${row.installmentNumber}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.inkSecondary,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.width(Space.s))
                                            Text(
                                                text = "${PkrFormatter.formatPaisa(row.amountPaisa)} · Bal ${PkrFormatter.formatPaisa(row.remainingAfterPaisa)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.ink
                                            )
                                        }
                                    }
                                }

                                val planLabel = instTitleInput.trim().ifBlank { "Installment Plan" }
                                Spacer(Modifier.height(Space.m))
                                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                                    GlassButton(
                                        onClick = {
                                            val financedWithMarkup = (result.totalPayableWithMarkupPaisa - result.downPaymentPaisa).coerceAtLeast(result.financedPaisa)
                                            onSaveInstallmentAsDebt(
                                                financedWithMarkup,
                                                "$planLabel (${result.months}m EMI)"
                                            )
                                        },
                                        variant = GlassButtonVariant.Primary,
                                        testTag = "calc_inst_save_debt_button",
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Save Financed Balance as Debt")
                                    }
                                    if (result.downPaymentPaisa > 0L) {
                                        GlassButton(
                                            onClick = {
                                                onLogDownPayment(
                                                    result.downPaymentPaisa,
                                                    "$planLabel down payment"
                                                )
                                            },
                                            variant = GlassButtonVariant.Tonal,
                                            testTag = "calc_inst_log_down_button",
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Log Down Payment Expense")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    CalculatorMode.SAVINGS_GOAL -> {
                        val goalPaisa = if (goalTargetInput.isBlank()) 0L else PkrFormatter.parsePaisa(goalTargetInput)
                        val savedPaisa = if (goalSavedInput.isBlank()) 0L else PkrFormatter.parsePaisa(goalSavedInput)
                        val monthsVal = goalMonthsInput.trim().toIntOrNull()

                        val formatError = when {
                            goalTargetInput.isNotBlank() && goalPaisa == null -> "Enter a valid goal amount"
                            goalSavedInput.isNotBlank() && savedPaisa == null -> "Enter a valid saved amount"
                            monthsVal == null -> "Enter a valid timeline in months"
                            else -> null
                        }

                        val result = if (formatError == null && goalPaisa != null && savedPaisa != null && monthsVal != null) {
                            FinancialCalculators.calculateSavingsTarget(
                                goalPaisa = goalPaisa,
                                alreadySavedPaisa = savedPaisa,
                                months = monthsVal
                            )
                        } else null

                        val displayError = formatError ?: result?.error

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Savings Target Inputs",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                            Spacer(Modifier.height(Space.m))

                            OutlinedTextField(
                                value = goalNameInput,
                                onValueChange = { goalNameInput = it },
                                label = { Text("Savings Jar Name") },
                                singleLine = true,
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_goal_name_input")
                            )
                            Spacer(Modifier.height(Space.s))

                            OutlinedTextField(
                                value = goalTargetInput,
                                onValueChange = { goalTargetInput = it },
                                label = { Text("Goal Amount (PKR)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_goal_target_input")
                            )
                            Spacer(Modifier.height(Space.s))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.s)
                            ) {
                                OutlinedTextField(
                                    value = goalSavedInput,
                                    onValueChange = { goalSavedInput = it },
                                    label = { Text("Already Saved (PKR)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("calc_goal_saved_input")
                                )
                                OutlinedTextField(
                                    value = goalMonthsInput,
                                    onValueChange = { goalMonthsInput = it },
                                    label = { Text("Months") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier
                                        .weight(0.75f)
                                        .testTag("calc_goal_months_input")
                                )
                            }

                            InlineErrorText(displayError)
                        }

                        if (result != null && result.error == null) {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Remaining to Save",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkSecondary
                                )
                                Spacer(Modifier.height(Space.xs))
                                Text(
                                    text = PkrFormatter.formatPaisa(result.remainingPaisa),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (result.remainingPaisa == 0L) colors.income else colors.primary
                                )
                                Spacer(Modifier.height(Space.m))

                                if (result.remainingPaisa == 0L) {
                                    Surface(
                                        shape = RoundedCornerShape(Radius.m),
                                        color = colors.income.copy(alpha = 0.14f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Target reached! You already have enough saved.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.income,
                                            modifier = Modifier.padding(Space.m)
                                        )
                                    }
                                } else {
                                    CalculatorSummaryRow("Monthly Contribution", PkrFormatter.formatPaisa(result.monthlyContributionPaisa), bold = true)
                                    CalculatorSummaryRow("Weekly Contribution", PkrFormatter.formatPaisa(result.weeklyContributionPaisa))
                                    CalculatorSummaryRow("Daily Pace", PkrFormatter.formatPaisa(result.dailyContributionPaisa))
                                    Spacer(Modifier.height(Space.m))
                                    GlassButton(
                                        onClick = {
                                            onCreateSavingsGoal(
                                                goalNameInput.trim().ifBlank { "Savings Plan" },
                                                result.goalPaisa
                                            )
                                        },
                                        variant = GlassButtonVariant.Primary,
                                        testTag = "calc_create_goal_button",
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Create Savings Jar")
                                    }
                                }
                            }
                        }
                    }

                    CalculatorMode.DISCOUNT_SPLIT -> {
                        val basePaisa = if (billBaseInput.isBlank()) 0L else PkrFormatter.parsePaisa(billBaseInput)
                        val discountVal = if (billDiscountInput.isBlank()) 0f else billDiscountInput.trim().toFloatOrNull()
                        val taxVal = if (billTaxInput.isBlank()) 0f else billTaxInput.trim().toFloatOrNull()
                        val peopleVal = billPeopleInput.trim().toIntOrNull()

                        val formatError = when {
                            billBaseInput.isNotBlank() && basePaisa == null -> "Enter a valid bill amount"
                            discountVal == null -> "Enter a valid discount percentage"
                            taxVal == null -> "Enter a valid tax / service percentage"
                            peopleVal == null -> "Enter a valid people count"
                            else -> null
                        }

                        val result = if (formatError == null && basePaisa != null && discountVal != null && taxVal != null && peopleVal != null) {
                            FinancialCalculators.calculateDiscountSplit(
                                basePaisa = basePaisa,
                                discountPercent = discountVal,
                                taxPercent = taxVal,
                                peopleCount = peopleVal
                            )
                        } else null

                        val displayError = formatError ?: result?.error

                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Discount & Split Inputs",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                            Spacer(Modifier.height(Space.m))

                            OutlinedTextField(
                                value = billBaseInput,
                                onValueChange = { billBaseInput = it },
                                label = { Text("Base Bill Amount (PKR)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_bill_base_input")
                            )
                            Spacer(Modifier.height(Space.s))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.s)
                            ) {
                                OutlinedTextField(
                                    value = billDiscountInput,
                                    onValueChange = { billDiscountInput = it },
                                    label = { Text("Discount (%)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("calc_bill_discount_input")
                                )
                                OutlinedTextField(
                                    value = billTaxInput,
                                    onValueChange = { billTaxInput = it },
                                    label = { Text("Tax / Service (%)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = hisaabOutlinedTextFieldColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("calc_bill_tax_input")
                                )
                            }
                            Spacer(Modifier.height(Space.s))

                            OutlinedTextField(
                                value = billPeopleInput,
                                onValueChange = { billPeopleInput = it },
                                label = { Text("Split Between (People)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = hisaabOutlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_bill_people_input")
                            )

                            InlineErrorText(displayError)
                        }

                        if (result != null && result.error == null) {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Per-Person Share (${result.peopleCount} ${if (result.peopleCount == 1) "person" else "people"})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkSecondary
                                )
                                Spacer(Modifier.height(Space.xs))
                                Text(
                                    text = PkrFormatter.formatPaisa(result.perPersonPaisa),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primary
                                )
                                Spacer(Modifier.height(Space.m))
                                CalculatorSummaryRow("Original Bill", PkrFormatter.formatPaisa(result.basePaisa))
                                CalculatorSummaryRow("Discount Saved", "-${PkrFormatter.formatPaisa(result.discountPaisa)}")
                                CalculatorSummaryRow("Tax / Service Added", "+${PkrFormatter.formatPaisa(result.taxPaisa)}")
                                CalculatorSummaryRow("Final Total", PkrFormatter.formatPaisa(result.finalTotalPaisa), bold = true)
                                Spacer(Modifier.height(Space.m))
                                GlassButton(
                                    onClick = {
                                        onSendToBillSplitter(result.finalTotalPaisa, result.peopleCount)
                                    },
                                    variant = GlassButtonVariant.Primary,
                                    testTag = "calc_send_splitter_button",
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Split & Sync Shares in Bill Splitter")
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(Space.xxl))
            }
        }
    }
}

@Composable
private fun CalculatorSummaryRow(
    label: String,
    value: String,
    bold: Boolean = false
) {
    val colors = HisaabTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (bold) colors.ink else colors.inkSecondary,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(Space.s))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = colors.ink
        )
    }
}
