package com.example.core.backup

import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppSettingEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.CategoryBudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.data.model.CharityStatus
import com.example.data.model.ContributionStatus
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtEventEntity
import com.example.data.model.DebtEventType
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.GoalEntryEntity
import com.example.data.model.LedgerBookEntity
import com.example.data.model.PaydayRuleEntity
import com.example.data.model.QadaPrayerLogEntity
import com.example.data.model.RamadanPlanEntity
import com.example.data.model.RamadanDailyLogEntity
import com.example.data.model.CsvMappingProfileEntity
import com.example.data.model.FxRateSnapshotEntity
import com.example.data.model.ImportFingerprintEntity
import com.example.data.model.InstallmentStatus
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.KametiStatus
import com.example.data.model.KarzInstallmentEntity
import com.example.data.model.MosqueEntity
import com.example.data.model.MosqueJamaatEntity
import com.example.data.model.NeedEntity
import com.example.data.model.OccurrenceStatus
import com.example.data.model.PayoutStatus
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringOccurrenceEntity
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.ReservedAmountEntity
import com.example.data.model.SavingsGoalEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.TxnTemplateEntity
import com.example.data.model.UserReminderEntity
import com.example.data.model.ZakatCalculationEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject


suspend fun HisaabDatabase.restoreAllDataFromJson(root: JSONObject) {
    BackupJsonValidator.validate(root)

    val dao = dao()
    val prayerDao = prayerDao()
    val settingDao = settingDao()
    val templateDao = templateDao()
    val goalDao = goalDao()

    // 1. Clear all 33 tables in strict FK-safe child-before-parent order
    goalDao.clearAllEntries()
    goalDao.clearAllGoals()
    templateDao.clearAll()
    prayerDao.clearAllRules()
    prayerDao.clearAllMosques()
    settingDao.clearAll()
    dao.clearAllImportFingerprints()
    dao.clearAllAuditLogs()
    dao.clearAllReceipts()
    dao.clearAllTransactionSplits()
    dao.clearAllTransactions()
    dao.clearAllAutoCategoryRules()
    dao.clearAllSubscriptionPriceLogs()
    dao.clearAllRecurringOccurrences()
    dao.clearAllRecurringRules()
    dao.clearAllPhysicalAssets()
    dao.clearAllKarzInstallments()
    dao.clearAllDebtEvents()
    dao.clearAllDebts()
    dao.clearAllKametiPayouts()
    dao.clearAllKametiContributions()
    dao.clearAllKametis()
    dao.clearAllCharityRecords()
    dao.clearAllZakatCalculations()
    dao.clearAllCategoryBudgets()
    dao.clearAllReservedAmounts()
    dao.clearAllNeeds()
    dao.clearAllReminders()
    dao.clearAllCategories()
    dao.clearAllAccounts()
    dao.clearAllPaydayRules()
    dao.clearAllQadaLogs()
    dao.clearAllRamadanDailyLogs()
    dao.clearAllRamadanPlans()
    dao.clearAllCsvMappingProfiles()
    dao.clearAllFxRateSnapshots()
    dao.clearAllReceiptServiceLogs()
    dao.clearAllForecastScenarios()
    dao.clearAllLedgerBooks()

    val now = System.currentTimeMillis()

    // 2. Restore Accounts
    root.optJSONArray("accounts")?.let { accounts ->
        for (i in 0 until accounts.length()) {
            val obj = accounts.getJSONObject(i)
            dao.insertAccount(
                AccountEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    type = parseAccountTypeCompat(obj.optString("type", AccountType.CASH_WALLET.name)),
                    openingBalancePaisa = obj.optLong("openingBalancePaisa", 0L),
                    colorHex = obj.optString("colorHex", "#10B981"),
                    isArchived = obj.optBoolean("isArchived", false),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    allowOverdraft = obj.optBoolean("allowOverdraft", false),
                    ledgerId = obj.optLong("ledgerId", 1L),
                    currencyCode = obj.optString("currencyCode", "PKR"),
                    fxRateMicros = obj.optLong("fxRateMicros", 1_000_000L).takeIf { it > 0L } ?: 1_000_000L,
                    rateUpdatedEpochDay = obj.optNullableLong("rateUpdatedEpochDay")
                )
            )
        }
    }

    // 3. Restore Categories
    root.optJSONArray("categories")?.let { categories ->
        for (i in 0 until categories.length()) {
            val obj = categories.getJSONObject(i)
            dao.insertCategory(
                CategoryEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    type = runCatching { CategoryType.valueOf(obj.getString("type")) }.getOrDefault(CategoryType.EXPENSE),
                    iconKey = obj.optString("iconKey", "category"),
                    colorHex = obj.optString("colorHex", "#6366F1"),
                    monthlyLimitPaisa = obj.optNullableLong("monthlyLimitPaisa"),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
                )
            )
        }
    }

    // 4. Restore Needs, Reserved Amounts & Reminders
    root.optJSONArray("needs")?.let { needs ->
        for (i in 0 until needs.length()) {
            val obj = needs.getJSONObject(i)
            dao.insertNeed(
                NeedEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    expectedPricePaisa = obj.optNullableLong("expectedPricePaisa"),
                    whereToGet = obj.optString("whereToGet", ""),
                    externalUrl = obj.optString("externalUrl", ""),
                    note = obj.optString("note", ""),
                    isDone = obj.optBoolean("isDone", false),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    doneAtEpochMs = obj.optNullableLong("doneAtEpochMs")
                )
            )
        }
    }

    root.optJSONArray("reservedAmounts")?.let { reserved ->
        for (i in 0 until reserved.length()) {
            val obj = reserved.getJSONObject(i)
            dao.insertReservedAmount(
                ReservedAmountEntity(
                    id = obj.optLong("id", 0L),
                    title = obj.getString("title"),
                    amountPaisa = obj.getLong("amountPaisa"),
                    targetDateEpochMs = obj.optNullableLong("targetDateEpochMs"),
                    accountId = obj.optNullableLong("accountId"),
                    note = obj.optString("note", ""),
                    isActive = obj.optBoolean("isActive", true),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    ledgerId = obj.optLong("ledgerId", 1L)
                )
            )
        }
    }

    root.optJSONArray("userReminders")?.let { reminders ->
        for (i in 0 until reminders.length()) {
            val obj = reminders.getJSONObject(i)
            dao.insertReminder(
                UserReminderEntity(
                    id = obj.optLong("id", 0L),
                    title = obj.getString("title"),
                    dateEpochDay = obj.getLong("dateEpochDay"),
                    done = obj.optBoolean("done", false)
                )
            )
        }
    }

    // 5. Restore Recurring Rules & Occurrences
    root.optJSONArray("recurringRules")?.let { rules ->
        for (i in 0 until rules.length()) {
            val obj = rules.getJSONObject(i)
            val startMs = obj.optLong("startDateEpochMs", now)
            dao.insertRecurringRule(
                RecurringRuleEntity(
                    id = obj.optLong("id", 0L),
                    title = obj.getString("title"),
                    type = runCatching { TransactionType.valueOf(obj.getString("type")) }.getOrDefault(TransactionType.EXPENSE),
                    amountPaisa = obj.getLong("amountPaisa"),
                    accountId = obj.optLong("accountId", 1L),
                    categoryId = obj.optLong("categoryId", 1L),
                    frequency = runCatching { RecurringFrequency.valueOf(obj.getString("frequency")) }.getOrDefault(RecurringFrequency.MONTHLY),
                    startDateEpochMs = startMs,
                    nextDueEpochMs = obj.optLong("nextDueEpochMs", startMs),
                    isActive = obj.optBoolean("isActive", true),
                    note = obj.optString("note", ""),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    ledgerId = obj.optLong("ledgerId", 1L)
                )
            )
        }
    }

    root.optJSONArray("recurringOccurrences")?.let { occs ->
        val list = mutableListOf<RecurringOccurrenceEntity>()
        for (i in 0 until occs.length()) {
            val obj = occs.getJSONObject(i)
            list.add(
                RecurringOccurrenceEntity(
                    id = obj.optLong("id", 0L),
                    ruleId = obj.getLong("ruleId"),
                    occurrenceDateEpochMs = obj.getLong("occurrenceDateEpochMs"),
                    status = runCatching { OccurrenceStatus.valueOf(obj.getString("status")) }.getOrDefault(OccurrenceStatus.PENDING),
                    transactionId = obj.optNullableLong("transactionId"),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
                )
            )
        }
        if (list.isNotEmpty()) dao.insertOccurrencesWithReplace(list)
    }

    // 6. Restore Debts, Debt Events & Karz Installments
    root.optJSONArray("debts")?.let { debts ->
        for (i in 0 until debts.length()) {
            val obj = debts.getJSONObject(i)
            dao.insertDebt(
                DebtEntity(
                    id = obj.optLong("id", 0L),
                    personName = obj.getString("personName"),
                    direction = runCatching { DebtDirection.valueOf(obj.getString("direction")) }.getOrDefault(DebtDirection.I_GAVE),
                    originalPrincipalPaisa = obj.getLong("originalPrincipalPaisa"),
                    kind = runCatching { DebtKind.valueOf(obj.optString("kind", DebtKind.MONEY.name)) }.getOrDefault(DebtKind.MONEY),
                    itemDescription = obj.optString("itemDescription", ""),
                    itemQuantity = obj.optNullableDouble("itemQuantity"),
                    itemUnit = obj.optString("itemUnit", ""),
                    estimatedValuePaisa = obj.optNullableLong("estimatedValuePaisa"),
                    dateEpochMs = obj.optLong("dateEpochMs", now),
                    dueDateEpochMs = obj.optNullableLong("dueDateEpochMs"),
                    description = obj.optString("description", ""),
                    phoneNumber = obj.optString("phoneNumber", ""),
                    notes = obj.optString("notes", ""),
                    status = runCatching { DebtStatus.valueOf(obj.optString("status", DebtStatus.ACTIVE.name)) }.getOrDefault(DebtStatus.ACTIVE),
                    linkedAccountId = obj.optNullableLong("linkedAccountId"),
                    isInterestEnabled = obj.optBoolean("isInterestEnabled", false),
                    interestRatePercent = obj.optDouble("interestRatePercent", 0.0),
                    settledAtEpochMs = obj.optNullableLong("settledAtEpochMs"),
                    writtenOffReason = obj.optNullableString("writtenOffReason"),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    updatedAtEpochMs = obj.optLong("updatedAtEpochMs", obj.optLong("createdAtEpochMs", now)),
                    ledgerId = obj.optLong("ledgerId", 1L)
                )
            )
        }
    }

    root.optJSONArray("debtEvents")?.let { events ->
        for (i in 0 until events.length()) {
            val obj = events.getJSONObject(i)
            dao.insertDebtEvent(
                DebtEventEntity(
                    id = obj.optLong("id", 0L),
                    debtId = obj.getLong("debtId"),
                    type = runCatching { DebtEventType.valueOf(obj.getString("type")) }.getOrDefault(DebtEventType.REPAYMENT),
                    amountPaisa = obj.getLong("amountPaisa"),
                    dateEpochMs = obj.optLong("dateEpochMs", now),
                    note = obj.optString("note", ""),
                    accountId = obj.optNullableLong("accountId"),
                    transactionId = obj.optNullableLong("transactionId"),
                    receiptPath = obj.optNullableString("receiptPath"),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    itemQuantity = obj.optNullableDouble("itemQuantity"),
                    itemUnit = obj.optString("itemUnit", "")
                )
            )
        }
    }

    root.optJSONArray("karzInstallments")?.let { installments ->
        val list = mutableListOf<KarzInstallmentEntity>()
        for (i in 0 until installments.length()) {
            val obj = installments.getJSONObject(i)
            list.add(
                KarzInstallmentEntity(
                    id = obj.optLong("id", 0L),
                    debtId = obj.getLong("debtId"),
                    number = obj.getInt("number"),
                    totalCount = obj.getInt("totalCount"),
                    dueDateEpochDay = obj.getLong("dueDateEpochDay"),
                    scheduledPaisa = obj.getLong("scheduledPaisa"),
                    paidPaisa = obj.optLong("paidPaisa", 0L),
                    status = runCatching { InstallmentStatus.valueOf(obj.getString("status")) }.getOrDefault(InstallmentStatus.SCHEDULED),
                    note = obj.optString("note", "")
                )
            )
        }
        if (list.isNotEmpty()) dao.insertInstallments(list)
    }

    // 7. Restore Kameti, Contributions & Payouts
    root.optJSONArray("kametis")?.let { kametis ->
        for (i in 0 until kametis.length()) {
            val obj = kametis.getJSONObject(i)
            dao.insertKameti(
                KametiEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    memberCount = obj.getInt("memberCount"),
                    contributionPaisa = obj.getLong("contributionPaisa"),
                    cadence = runCatching { KametiCadence.valueOf(obj.getString("cadence")) }.getOrDefault(KametiCadence.MONTHLY),
                    startDateEpochDay = obj.getLong("startDateEpochDay"),
                    totalInstallments = obj.getInt("totalInstallments"),
                    myPayoutInstallment = obj.getInt("myPayoutInstallment"),
                    expectedPayoutPaisa = obj.optNullableLong("expectedPayoutPaisa"),
                    status = runCatching { KametiStatus.valueOf(obj.optString("status", KametiStatus.ACTIVE.name)) }.getOrDefault(KametiStatus.ACTIVE),
                    note = obj.optString("note", ""),
                    archived = obj.optBoolean("archived", false),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    updatedAtEpochMs = obj.optLong("updatedAtEpochMs", now),
                    memberRosterJson = obj.optNullableString("memberRosterJson"),
                    customIntervalDays = obj.optNullableInt("customIntervalDays")
                )
            )
        }
    }

    root.optJSONArray("kametiContributions")?.let { contribs ->
        val list = mutableListOf<KametiContributionEntity>()
        for (i in 0 until contribs.length()) {
            val obj = contribs.getJSONObject(i)
            list.add(
                KametiContributionEntity(
                    id = obj.optLong("id", 0L),
                    kametiId = obj.getLong("kametiId"),
                    installmentIndex = obj.getInt("installmentIndex"),
                    dueDateEpochDay = obj.getLong("dueDateEpochDay"),
                    expectedPaisa = obj.getLong("expectedPaisa"),
                    paidPaisa = obj.optLong("paidPaisa", 0L),
                    status = runCatching { ContributionStatus.valueOf(obj.getString("status")) }.getOrDefault(ContributionStatus.PENDING),
                    lastPaidDateEpochDay = obj.optNullableLong("lastPaidDateEpochDay"),
                    note = obj.optString("note", ""),
                    receiptRelativePath = obj.optNullableString("receiptRelativePath")
                )
            )
        }
        if (list.isNotEmpty()) dao.insertContributions(list)
    }

    root.optJSONArray("kametiPayouts")?.let { payouts ->
        for (i in 0 until payouts.length()) {
            val obj = payouts.getJSONObject(i)
            dao.insertPayout(
                KametiPayoutEntity(
                    id = obj.optLong("id", 0L),
                    kametiId = obj.getLong("kametiId"),
                    expectedDateEpochDay = obj.getLong("expectedDateEpochDay"),
                    expectedPaisa = obj.optNullableLong("expectedPaisa"),
                    receivedPaisa = obj.optNullableLong("receivedPaisa"),
                    receivedDateEpochDay = obj.optNullableLong("receivedDateEpochDay"),
                    status = runCatching { PayoutStatus.valueOf(obj.getString("status")) }.getOrDefault(PayoutStatus.EXPECTED),
                    transactionId = obj.optNullableLong("transactionId")
                )
            )
        }
    }

    // 8. Restore Zakat, Charity & Category Budgets
    root.optJSONArray("zakatCalculations")?.let { zakats ->
        for (i in 0 until zakats.length()) {
            val obj = zakats.getJSONObject(i)
            dao.insertZakatCalculation(
                ZakatCalculationEntity(
                    id = obj.optLong("id", 0L),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    label = obj.getString("label"),
                    standard = obj.getString("standard"),
                    weightMgUsed = obj.getLong("weightMgUsed"),
                    ratePerGramPaisa = obj.getLong("ratePerGramPaisa"),
                    rateEnteredDateEpochDay = obj.getLong("rateEnteredDateEpochDay"),
                    rateSource = obj.optString("rateSource", "USER_ENTERED"),
                    nisabThresholdPaisa = obj.getLong("nisabThresholdPaisa"),
                    eligibleWealthPaisa = obj.getLong("eligibleWealthPaisa"),
                    zakatPayablePaisa = obj.getLong("zakatPayablePaisa"),
                    nisabReached = obj.getBoolean("nisabReached"),
                    hawlConfirmedByUser = obj.getBoolean("hawlConfirmedByUser"),
                    assumptionsJson = obj.optString("assumptionsJson", "{}"),
                    note = obj.optString("note", "")
                )
            )
        }
    }

    root.optJSONArray("charityRecords")?.let { charities ->
        for (i in 0 until charities.length()) {
            val obj = charities.getJSONObject(i)
            dao.insertCharityRecord(
                CharityRecordEntity(
                    id = obj.optLong("id", 0L),
                    category = runCatching { CharityCategory.valueOf(obj.getString("category")) }.getOrDefault(CharityCategory.SADQAH),
                    customCategoryName = obj.optNullableString("customCategoryName"),
                    recipientName = obj.optString("recipientName", ""),
                    amountPaisa = obj.getLong("amountPaisa"),
                    status = runCatching { CharityStatus.valueOf(obj.optString("status")) }.getOrDefault(CharityStatus.PLANNED),
                    plannedDateEpochDay = obj.optNullableLong("plannedDateEpochDay"),
                    paidDateEpochDay = obj.optNullableLong("paidDateEpochDay"),
                    accountId = obj.optNullableLong("accountId"),
                    transactionId = obj.optNullableLong("transactionId"),
                    zakatCalculationId = obj.optNullableLong("zakatCalculationId"),
                    note = obj.optString("note", "")
                )
            )
        }
    }

    root.optJSONArray("categoryBudgets")?.let { budgets ->
        for (i in 0 until budgets.length()) {
            val obj = budgets.getJSONObject(i)
            dao.insertCategoryBudget(
                CategoryBudgetEntity(
                    id = obj.optLong("id", 0L),
                    categoryId = obj.getLong("categoryId"),
                    monthKey = obj.getString("monthKey"),
                    limitPaisa = obj.getLong("limitPaisa"),
                    rolloverEnabled = obj.optBoolean("rolloverEnabled", false),
                    carryoverPaisa = obj.optLong("carryoverPaisa", 0L),
                    ledgerId = obj.optLong("ledgerId", 1L)
                )
            )
        }
    }

    // 9. Restore Transactions, Receipts, Import Fingerprints & Audit Logs
    root.optJSONArray("transactions")?.let { transactions ->
        for (i in 0 until transactions.length()) {
            val obj = transactions.getJSONObject(i)
            dao.insertTransaction(
                TransactionEntity(
                    id = obj.optLong("id", 0L),
                    type = TransactionType.valueOf(obj.getString("type")),
                    amountPaisa = obj.getLong("amountPaisa"),
                    fromAccountId = obj.optNullableLong("fromAccountId"),
                    toAccountId = obj.optNullableLong("toAccountId"),
                    categoryId = obj.optNullableLong("categoryId"),
                    note = obj.optString("note", ""),
                    receiptPath = obj.optNullableString("receiptPath"),
                    recurringOccurrenceId = obj.optNullableLong("recurringOccurrenceId"),
                    debtId = obj.optNullableLong("debtId"),
                    sourceType = obj.optNullableString("sourceType"),
                    sourceId = obj.optNullableLong("sourceId"),
                    transferId = obj.optNullableString("transferId"),
                    reversalOfId = obj.optNullableLong("reversalOfId"),
                    voidedAtEpochMs = obj.optNullableLong("voidedAtEpochMs"),
                    dateEpochMs = obj.optLong("dateEpochMs", now),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    updatedAtEpochMs = obj.optLong("updatedAtEpochMs", obj.optLong("createdAtEpochMs", now)),
                    ledgerId = obj.optLong("ledgerId", 1L),
                    fxRateMicrosSnapshot = obj.optNullableLong("fxRateMicrosSnapshot")
                )
            )
        }
    }

    root.optJSONArray("receiptAttachments")?.let { receipts ->
        for (i in 0 until receipts.length()) {
            val obj = receipts.getJSONObject(i)
            dao.insertReceipt(
                ReceiptAttachmentEntity(
                    id = obj.optLong("id", 0L),
                    transactionId = obj.getLong("transactionId"),
                    localRelativePath = obj.getString("localRelativePath"),
                    mimeType = obj.optString("mimeType", "image/jpeg"),
                    fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    warrantyItemName = obj.optNullableString("warrantyItemName"),
                    vendorName = obj.optNullableString("vendorName"),
                    warrantyExpiryEpochDay = obj.optNullableLong("warrantyExpiryEpochDay"),
                    warrantyReminderEnabled = obj.optBoolean("warrantyReminderEnabled", false),
                    linkedReminderId = obj.optNullableLong("linkedReminderId"),
                    warrantyAlertLeadDays = obj.optInt("warrantyAlertLeadDays", 14).let { if (it in setOf(7, 14, 30)) it else 14 },
                    warrantyClaimStatus = obj.optString("warrantyClaimStatus", "ACTIVE").ifBlank { "ACTIVE" },
                    serviceLogNote = obj.optString("serviceLogNote", "")
                )
            )
        }
    }

    root.optJSONArray("importFingerprints")?.let { fps ->
        val list = mutableListOf<ImportFingerprintEntity>()
        for (i in 0 until fps.length()) {
            val obj = fps.getJSONObject(i)
            list.add(
                ImportFingerprintEntity(
                    id = obj.optLong("id", 0L),
                    fingerprint = obj.getString("fingerprint"),
                    transactionId = obj.getLong("transactionId"),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
                )
            )
        }
        if (list.isNotEmpty()) dao.insertFingerprintsWithReplace(list)
    }

    root.optJSONArray("auditLogs")?.let { logs ->
        val list = mutableListOf<AuditLogEntity>()
        for (i in 0 until logs.length()) {
            val obj = logs.getJSONObject(i)
            list.add(
                AuditLogEntity(
                    id = obj.optLong("id", 0L),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    entityType = obj.getString("entityType"),
                    entityId = obj.getLong("entityId"),
                    action = obj.getString("action"),
                    amountPaisa = obj.optNullableLong("amountPaisa")
                )
            )
        }
        if (list.isNotEmpty()) dao.insertAuditLogs(list)
    }

    // 10. Restore Templates & Savings Goals
    root.optJSONArray("txnTemplates")?.let { templates ->
        for (i in 0 until templates.length()) {
            val obj = templates.getJSONObject(i)
            templateDao.insertWithReplace(
                TxnTemplateEntity(
                    id = obj.optLong("id", 0L),
                    label = obj.getString("label"),
                    type = obj.optString("type", TransactionType.EXPENSE.name),
                    amountPaisa = obj.optNullableLong("amountPaisa"),
                    accountId = obj.optNullableLong("accountId"),
                    categoryId = obj.optNullableLong("categoryId"),
                    note = obj.optString("note", ""),
                    sortOrder = obj.optInt("sortOrder", 0),
                    useCount = obj.optInt("useCount", 0),
                    lastUsedEpochMs = obj.optLong("lastUsedEpochMs", 0L),
                    archived = obj.optBoolean("archived", false)
                )
            )
        }
    }

    root.optJSONArray("savingsGoals")?.let { goals ->
        for (i in 0 until goals.length()) {
            val obj = goals.getJSONObject(i)
            goalDao.insertGoalWithReplace(
                SavingsGoalEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    targetPaisa = obj.getLong("targetPaisa"),
                    targetEpochDay = obj.optNullableLong("targetEpochDay"),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    archived = obj.optBoolean("archived", false)
                )
            )
        }
    }

    root.optJSONArray("goalEntries")?.let { entries ->
        for (i in 0 until entries.length()) {
            val obj = entries.getJSONObject(i)
            goalDao.insertEntryWithReplace(
                GoalEntryEntity(
                    id = obj.optLong("id", 0L),
                    goalId = obj.getLong("goalId"),
                    amountPaisa = obj.getLong("amountPaisa"),
                    epochDay = obj.getLong("epochDay"),
                    note = obj.optString("note", "")
                )
            )
        }
    }

    // 11. Restore Mosques, Jamaats & Settings
    root.optJSONArray("mosques")?.let { mosques ->
        for (i in 0 until mosques.length()) {
            val obj = mosques.getJSONObject(i)
            prayerDao.insertMosqueWithReplace(
                MosqueEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    area = obj.optString("area", ""),
                    note = obj.optString("note", ""),
                    isPrimary = obj.optBoolean("isPrimary", false),
                    sortOrder = obj.optInt("sortOrder", 0),
                    archived = obj.optBoolean("archived", false),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now),
                    updatedAtEpochMs = obj.optLong("updatedAtEpochMs", now)
                )
            )
        }
    }

    root.optJSONArray("mosqueJamaats")?.let { rules ->
        for (i in 0 until rules.length()) {
            val obj = rules.getJSONObject(i)
            prayerDao.upsertRule(
                MosqueJamaatEntity(
                    id = obj.optLong("id", 0L),
                    mosqueId = obj.getLong("mosqueId"),
                    prayer = obj.getString("prayer"),
                    mode = obj.getString("mode"),
                    fixedMinute = obj.optNullableInt("fixedMinute"),
                    offsetMinutes = obj.optNullableInt("offsetMinutes"),
                    effectiveFromEpochDay = obj.getLong("effectiveFromEpochDay")
                )
            )
        }
    }

    root.optJSONArray("appSettings")?.let { settings ->
        val sList = mutableListOf<AppSettingEntity>()
        for (i in 0 until settings.length()) {
            val obj = settings.getJSONObject(i)
            sList.add(AppSettingEntity(obj.getString("key"), obj.getString("value")))
        }
        if (sList.isNotEmpty()) settingDao.putAll(sList)
    }

    // 12. Restore Ledger Books (always guarantee default Personal book #1), Payday Rules, Qada & Ramadan
    val restoredBooks = root.optJSONArray("ledgerBooks")
    if (restoredBooks != null && restoredBooks.length() > 0) {
        for (i in 0 until restoredBooks.length()) {
            val obj = restoredBooks.getJSONObject(i)
            dao.insertLedgerBook(
                LedgerBookEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    iconKey = obj.optString("iconKey", "wallet"),
                    colorHex = obj.optString("colorHex", "#176B4B"),
                    sortOrder = obj.optInt("sortOrder", i),
                    isDefault = obj.optBoolean("isDefault", false),
                    archived = obj.optBoolean("archived", false),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
                )
            )
        }
    } else {
        dao.insertLedgerBook(
            LedgerBookEntity(
                id = 1L,
                name = "Personal",
                iconKey = "wallet",
                colorHex = "#176B4B",
                sortOrder = 0,
                isDefault = true,
                archived = false,
                createdAtEpochMs = now
            )
        )
    }

    root.optJSONArray("paydayRules")?.let { rules ->
        for (i in 0 until rules.length()) {
            val obj = rules.getJSONObject(i)
            dao.insertPaydayRule(
                PaydayRuleEntity(
                    id = obj.optLong("id", 0L),
                    ledgerId = obj.optLong("ledgerId", 1L),
                    title = obj.getString("title"),
                    expectedIncomePaisa = obj.getLong("expectedIncomePaisa"),
                    paydayDayOfMonth = obj.optInt("paydayDayOfMonth", 1).coerceIn(1, 31),
                    targetAccountId = obj.optLong("targetAccountId", 1L),
                    allocationsJson = obj.optString("allocationsJson", "[]"),
                    isActive = obj.optBoolean("isActive", true),
                    lastExecutedMonthKey = obj.optNullableString("lastExecutedMonthKey"),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
                )
            )
        }
    }

    root.optJSONArray("qadaPrayerLogs")?.let { logs ->
        for (i in 0 until logs.length()) {
            val obj = logs.getJSONObject(i)
            dao.insertQadaLog(
                QadaPrayerLogEntity(
                    id = obj.optLong("id", 0L),
                    prayer = obj.getString("prayer"),
                    delta = obj.getInt("delta"),
                    epochDay = obj.getLong("epochDay"),
                    note = obj.optString("note", ""),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
                )
            )
        }
    }

    root.optJSONArray("ramadanPlans")?.let { plans ->
        for (i in 0 until plans.length()) {
            val obj = plans.getJSONObject(i)
            dao.upsertRamadanPlan(
                RamadanPlanEntity(
                    id = obj.optLong("id", 0L),
                    hijriYear = obj.getInt("hijriYear"),
                    charityGoalPaisa = obj.optLong("charityGoalPaisa", 0L),
                    fitranaHeadcount = obj.optInt("fitranaHeadcount", 1).coerceAtLeast(1),
                    fitranaRatePaisa = obj.optLong("fitranaRatePaisa", 0L),
                    fitranaCommodity = obj.optString("fitranaCommodity", "WHEAT"),
                    note = obj.optString("note", ""),
                    khatamJuzMask = obj.optInt("khatamJuzMask", 0),
                    updatedAtEpochMs = obj.optLong("updatedAtEpochMs", now)
                )
            )
        }
    }

    // 13. Restore Ramadan Daily Logs & CSV Mapping Profiles (v10)
    root.optJSONArray("ramadanDailyLogs")?.let { logs ->
        for (i in 0 until logs.length()) {
            val obj = logs.getJSONObject(i)
            dao.upsertRamadanDailyLog(
                RamadanDailyLogEntity(
                    id = obj.optLong("id", 0L),
                    hijriYear = obj.getInt("hijriYear"),
                    dayOfMonth = obj.getInt("dayOfMonth").coerceIn(1, 30),
                    fasted = obj.optBoolean("fasted", false),
                    taraweeh = obj.optBoolean("taraweeh", false),
                    charityDone = obj.optBoolean("charityDone", false),
                    note = obj.optString("note", ""),
                    updatedAtEpochMs = obj.optLong("updatedAtEpochMs", now)
                )
            )
        }
    }

    root.optJSONArray("csvMappingProfiles")?.let { profiles ->
        for (i in 0 until profiles.length()) {
            val obj = profiles.getJSONObject(i)
            dao.upsertCsvMappingProfile(
                CsvMappingProfileEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    dateColumn = obj.optInt("dateColumn", 0),
                    descriptionColumn = obj.optInt("descriptionColumn", 1),
                    amountColumn = obj.optNullableInt("amountColumn"),
                    debitColumn = obj.optNullableInt("debitColumn"),
                    creditColumn = obj.optNullableInt("creditColumn"),
                    datePattern = obj.optString("datePattern", "yyyy-MM-dd"),
                    hasHeaderRow = obj.optBoolean("hasHeaderRow", true),
                    updatedAtEpochMs = obj.optLong("updatedAtEpochMs", now),
                    defaultLedgerId = obj.optNullableLong("defaultLedgerId"),
                    defaultAccountId = obj.optNullableLong("defaultAccountId")
                )
            )
        }
    }

    // 14. Restore FX Rate Snapshots (v11)
    root.optJSONArray("fxRateSnapshots")?.let { snaps ->
        for (i in 0 until snaps.length()) {
            val obj = snaps.getJSONObject(i)
            val rate = obj.optLong("rateMicros", 0L)
            if (rate <= 0L) continue
            dao.insertFxRateSnapshot(
                FxRateSnapshotEntity(
                    id = obj.optLong("id", 0L),
                    currencyCode = obj.optString("currencyCode", "USD").uppercase(),
                    rateMicros = rate,
                    epochDay = obj.optLong("epochDay", now / 86_400_000L),
                    note = obj.optString("note", ""),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
                )
            )
        }
    }

    // 15. Restore Receipt Service Logs (v13)
    root.optJSONArray("receiptServiceLogs")?.let { logs ->
        for (i in 0 until logs.length()) {
            val obj = logs.getJSONObject(i)
            val receiptId = obj.optLong("receiptId", 0L)
            if (receiptId <= 0L) continue
            dao.insertReceiptServiceLog(
                com.example.data.model.ReceiptServiceLogEntity(
                    id = obj.optLong("id", 0L),
                    receiptId = receiptId,
                    epochDay = obj.optLong("epochDay", now / 86_400_000L),
                    status = obj.optString("status", "SERVICED"),
                    note = obj.optString("note", ""),
                    costPaisa = obj.optLong("costPaisa", 0L).coerceAtLeast(0L),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
                )
            )
        }
    }

    // 16. Restore Saved Forecast Scenarios (v13)
    root.optJSONArray("forecastScenarios")?.let { scenarios ->
        for (i in 0 until scenarios.length()) {
            val obj = scenarios.getJSONObject(i)
            val name = obj.optString("name", "").trim()
            if (name.isEmpty()) continue
            dao.insertForecastScenario(
                com.example.data.model.ForecastScenarioEntity(
                    id = obj.optLong("id", 0L),
                    name = name.take(36),
                    ledgerId = obj.optLong("ledgerId", 1L).coerceAtLeast(1L),
                    delayKametiDays = obj.optInt("delayKametiDays", 0).coerceIn(0, 90),
                    bonusIncomePaisa = obj.optLong("bonusIncomePaisa", 0L).coerceAtLeast(0L),
                    bonusDayOffset = obj.optInt("bonusDayOffset", 15).coerceIn(0, 90),
                    oneTimeExpensePaisa = obj.optLong("oneTimeExpensePaisa", 0L).coerceAtLeast(0L),
                    oneTimeExpenseDayOffset = obj.optInt("oneTimeExpenseDayOffset", 10).coerceIn(0, 90),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
                )
            )
        }
    }

    // 17. Restore Unified Auto-Categorization Rules (v14)
    root.optJSONArray("autoCategoryRules")?.let { rules ->
        for (i in 0 until rules.length()) {
            val obj = rules.getJSONObject(i)
            val pattern = obj.optString("merchantPattern", "").trim()
            val categoryId = obj.optLong("categoryId", 0L)
            if (pattern.isEmpty() || categoryId <= 0L) continue
            dao.insertAutoCategoryRule(
                com.example.data.model.AutoCategoryRuleEntity(
                    id = obj.optLong("id", 0L),
                    merchantPattern = pattern.take(80),
                    matchMode = obj.optString("matchMode", com.example.data.model.AutoCategoryRuleEntity.MATCH_CONTAINS),
                    categoryId = categoryId,
                    transactionType = obj.optString("transactionType", com.example.data.model.AutoCategoryRuleEntity.TYPE_EXPENSE),
                    priority = obj.optInt("priority", 100).coerceIn(1, 999),
                    isEnabled = obj.optBoolean("isEnabled", true),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
                )
            )
        }
    }

    // 18. Restore Multi-Category Transaction Splits (v14)
    root.optJSONArray("transactionSplits")?.let { splits ->
        for (i in 0 until splits.length()) {
            val obj = splits.getJSONObject(i)
            val txId = obj.optLong("transactionId", 0L)
            val categoryId = obj.optLong("categoryId", 0L)
            val amount = obj.optLong("amountPaisa", 0L)
            if (txId <= 0L || categoryId <= 0L || amount <= 0L) continue
            dao.insertTransactionSplit(
                com.example.data.model.TransactionSplitEntity(
                    id = obj.optLong("id", 0L),
                    transactionId = txId,
                    categoryId = categoryId,
                    amountPaisa = amount,
                    note = obj.optString("note", "").take(120)
                )
            )
        }
    }

    // 19. Restore Physical Assets (v15)
    root.optJSONArray("physicalAssets")?.let { assets ->
        for (i in 0 until assets.length()) {
            val obj = assets.getJSONObject(i)
            val name = obj.optString("name", "").trim()
            if (name.isEmpty()) continue
            dao.insertPhysicalAsset(
                com.example.data.model.PhysicalAssetEntity(
                    id = obj.optLong("id", 0L),
                    name = name.take(80),
                    category = obj.optString("category", com.example.data.model.PhysicalAssetEntity.CATEGORY_GOLD),
                    quantityMg = obj.optLong("quantityMg", 0L).coerceAtLeast(0L),
                    unit = obj.optString("unit", com.example.data.model.PhysicalAssetEntity.UNIT_GRAM),
                    purityKarat = obj.optInt("purityKarat", 24).coerceIn(1, 100),
                    ratePerGramPaisa = obj.optLong("ratePerGramPaisa", 0L).coerceAtLeast(0L),
                    estimatedTotalPaisa = obj.optLong("estimatedTotalPaisa", 0L).coerceAtLeast(0L),
                    isZakatable = obj.optBoolean("isZakatable", true),
                    note = obj.optString("note", "").take(200),
                    archived = obj.optBoolean("archived", false),
                    updatedAtEpochMs = obj.optLong("updatedAtEpochMs", now)
                )
            )
        }
    }

    // 20. Restore Subscription Price-Hike Logs (v15)
    root.optJSONArray("subscriptionPriceLogs")?.let { logs ->
        for (i in 0 until logs.length()) {
            val obj = logs.getJSONObject(i)
            val ruleId = obj.optLong("recurringRuleId", 0L)
            if (ruleId <= 0L) continue
            dao.insertSubscriptionPriceLog(
                com.example.data.model.SubscriptionPriceLogEntity(
                    id = obj.optLong("id", 0L),
                    recurringRuleId = ruleId,
                    previousAmountPaisa = obj.optLong("previousAmountPaisa", 0L).coerceAtLeast(0L),
                    newAmountPaisa = obj.optLong("newAmountPaisa", 0L).coerceAtLeast(0L),
                    effectiveEpochMs = obj.optLong("effectiveEpochMs", now),
                    source = obj.optString("source", com.example.data.model.SubscriptionPriceLogEntity.SOURCE_MANUAL),
                    note = obj.optString("note", "").take(160)
                )
            )
        }
    }
}
