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

object BackupJsonValidator {
    fun validate(root: JSONObject) {
        val accounts = root.optJSONArray("accounts")
            ?: throw BackupCrypto.BackupException("Invalid backup: missing 'accounts' table")
        val categories = root.optJSONArray("categories")
            ?: throw BackupCrypto.BackupException("Invalid backup: missing 'categories' table")

        val schemaVersion = root.optInt("schemaVersion", 6)
        if (schemaVersion !in 1..6) {
            throw BackupCrypto.BackupException("Unsupported backup database schema version: v$schemaVersion")
        }

        for (i in 0 until accounts.length()) {
            val obj = accounts.optJSONObject(i)
                ?: throw BackupCrypto.BackupException("Invalid account entry at index $i")
            if (obj.optString("name").isBlank()) {
                throw BackupCrypto.BackupException("Invalid account name at index $i")
            }
        }
        for (i in 0 until categories.length()) {
            val obj = categories.optJSONObject(i)
                ?: throw BackupCrypto.BackupException("Invalid category entry at index $i")
            if (obj.optString("name").isBlank()) {
                throw BackupCrypto.BackupException("Invalid category name at index $i")
            }
        }

        val optionalArrays = listOf(
            "transactions", "needs", "reservedAmounts", "debts", "debtEvents",
            "karzInstallments", "kametis", "kametiContributions", "kametiPayouts",
            "charityRecords", "zakatCalculations", "categoryBudgets", "recurringRules",
            "recurringOccurrences", "receiptAttachments", "userReminders",
            "importFingerprints", "auditLogs", "txnTemplates", "savingsGoals",
            "goalEntries", "mosques", "mosqueJamaats", "appSettings"
        )
        for (key in optionalArrays) {
            if (root.has(key) && !root.isNull(key) && root.optJSONArray(key) == null) {
                throw BackupCrypto.BackupException("Corrupt backup table '$key': expected array")
            }
        }

        val txns = root.optJSONArray("transactions")
        if (txns != null) {
            for (i in 0 until txns.length()) {
                val obj = txns.optJSONObject(i)
                    ?: throw BackupCrypto.BackupException("Invalid transaction entry at index $i")
                if (!obj.has("amountPaisa")) {
                    throw BackupCrypto.BackupException("Transaction at index $i missing amountPaisa")
                }
                val rawType = obj.optString("type")
                if (runCatching { TransactionType.valueOf(rawType) }.isFailure) {
                    throw BackupCrypto.BackupException("Transaction at index $i has invalid type '$rawType'")
                }
            }
        }
    }
}

private fun JSONObject.optNullableLong(key: String): Long? =
    if (has(key) && !isNull(key)) getLong(key) else null

private fun JSONObject.optNullableInt(key: String): Int? =
    if (has(key) && !isNull(key)) getInt(key) else null

private fun JSONObject.optNullableDouble(key: String): Double? =
    if (has(key) && !isNull(key)) getDouble(key) else null

private fun JSONObject.optNullableString(key: String): String? =
    if (has(key) && !isNull(key)) getString(key) else null

private fun parseAccountTypeCompat(raw: String): AccountType = when (raw.uppercase()) {
    "CASH", "WALLET", "CASH_WALLET" -> AccountType.CASH_WALLET
    "BANK", "BANK_ACCOUNT" -> AccountType.BANK
    "MOBILE_WALLET", "MOBILE", "JAZZCASH", "EASYPAISA", "SADAPAY", "NAYAPAY" -> AccountType.MOBILE_WALLET
    "SAVINGS" -> AccountType.SAVINGS
    else -> runCatching { AccountType.valueOf(raw) }.getOrDefault(AccountType.CASH_WALLET)
}

suspend fun HisaabDatabase.exportAllDataAsJson(): JSONObject = withContext(Dispatchers.IO) {
    val root = JSONObject()
    val dao = dao()
    val prayerDao = prayerDao()
    val settingDao = settingDao()
    val templateDao = templateDao()
    val goalDao = goalDao()

    root.put("app", "Hisaab Do Bhai")
    root.put("schemaVersion", 6)
    root.put("exportedAtEpochMs", System.currentTimeMillis())

    // 1. Accounts
    val accountsArray = JSONArray()
    dao.getAllAccountsFlow().first().forEach { acc ->
        accountsArray.put(JSONObject().apply {
            put("id", acc.id)
            put("name", acc.name)
            put("type", acc.type.name)
            put("openingBalancePaisa", acc.openingBalancePaisa)
            put("colorHex", acc.colorHex)
            put("isArchived", acc.isArchived)
            put("createdAtEpochMs", acc.createdAtEpochMs)
        })
    }
    root.put("accounts", accountsArray)

    // 2. Categories
    val categoriesArray = JSONArray()
    dao.getAllCategoriesFlow().first().forEach { cat ->
        categoriesArray.put(JSONObject().apply {
            put("id", cat.id)
            put("name", cat.name)
            put("type", cat.type.name)
            put("iconKey", cat.iconKey)
            put("colorHex", cat.colorHex)
            cat.monthlyLimitPaisa?.let { put("monthlyLimitPaisa", it) }
            put("createdAtEpochMs", cat.createdAtEpochMs)
        })
    }
    root.put("categories", categoriesArray)

    // 3. Transactions (all 18 fields)
    val txArray = JSONArray()
    dao.getAllTransactionsFlow().first().forEach { tx ->
        txArray.put(JSONObject().apply {
            put("id", tx.id)
            put("type", tx.type.name)
            put("amountPaisa", tx.amountPaisa)
            tx.fromAccountId?.let { put("fromAccountId", it) }
            tx.toAccountId?.let { put("toAccountId", it) }
            tx.categoryId?.let { put("categoryId", it) }
            put("note", tx.note)
            tx.receiptPath?.let { put("receiptPath", it) }
            tx.recurringOccurrenceId?.let { put("recurringOccurrenceId", it) }
            tx.debtId?.let { put("debtId", it) }
            tx.sourceType?.let { put("sourceType", it) }
            tx.sourceId?.let { put("sourceId", it) }
            tx.transferId?.let { put("transferId", it) }
            tx.reversalOfId?.let { put("reversalOfId", it) }
            tx.voidedAtEpochMs?.let { put("voidedAtEpochMs", it) }
            put("dateEpochMs", tx.dateEpochMs)
            put("createdAtEpochMs", tx.createdAtEpochMs)
            put("updatedAtEpochMs", tx.updatedAtEpochMs)
        })
    }
    root.put("transactions", txArray)

    // 4. Needs
    val needsArray = JSONArray()
    dao.getAllNeedsFlow().first().forEach { need ->
        needsArray.put(JSONObject().apply {
            put("id", need.id)
            put("name", need.name)
            need.expectedPricePaisa?.let { put("expectedPricePaisa", it) }
            put("whereToGet", need.whereToGet)
            put("externalUrl", need.externalUrl)
            put("note", need.note)
            put("isDone", need.isDone)
            put("createdAtEpochMs", need.createdAtEpochMs)
            need.doneAtEpochMs?.let { put("doneAtEpochMs", it) }
        })
    }
    root.put("needs", needsArray)

    // 5. Reserved Amounts
    val reservedArray = JSONArray()
    dao.getAllReservedAmountsFlow().first().forEach { res ->
        reservedArray.put(JSONObject().apply {
            put("id", res.id)
            put("title", res.title)
            put("amountPaisa", res.amountPaisa)
            res.targetDateEpochMs?.let { put("targetDateEpochMs", it) }
            put("note", res.note)
            put("isActive", res.isActive)
            put("createdAtEpochMs", res.createdAtEpochMs)
        })
    }
    root.put("reservedAmounts", reservedArray)

    // 6. Debts (all 22 fields)
    val debtsArray = JSONArray()
    dao.getAllDebtsFlow().first().forEach { debt ->
        debtsArray.put(JSONObject().apply {
            put("id", debt.id)
            put("personName", debt.personName)
            put("direction", debt.direction.name)
            put("originalPrincipalPaisa", debt.originalPrincipalPaisa)
            put("kind", debt.kind.name)
            put("itemDescription", debt.itemDescription)
            debt.itemQuantity?.let { put("itemQuantity", it) }
            put("itemUnit", debt.itemUnit)
            debt.estimatedValuePaisa?.let { put("estimatedValuePaisa", it) }
            put("dateEpochMs", debt.dateEpochMs)
            debt.dueDateEpochMs?.let { put("dueDateEpochMs", it) }
            put("description", debt.description)
            put("phoneNumber", debt.phoneNumber)
            put("notes", debt.notes)
            put("status", debt.status.name)
            debt.linkedAccountId?.let { put("linkedAccountId", it) }
            put("isInterestEnabled", debt.isInterestEnabled)
            put("interestRatePercent", debt.interestRatePercent)
            debt.settledAtEpochMs?.let { put("settledAtEpochMs", it) }
            debt.writtenOffReason?.let { put("writtenOffReason", it) }
            put("createdAtEpochMs", debt.createdAtEpochMs)
            put("updatedAtEpochMs", debt.updatedAtEpochMs)
        })
    }
    root.put("debts", debtsArray)

    // 7. Debt Events
    val debtEventsArray = JSONArray()
    dao.getAllDebtEventsFlow().first().forEach { ev ->
        debtEventsArray.put(JSONObject().apply {
            put("id", ev.id)
            put("debtId", ev.debtId)
            put("type", ev.type.name)
            put("amountPaisa", ev.amountPaisa)
            put("dateEpochMs", ev.dateEpochMs)
            put("note", ev.note)
            ev.accountId?.let { put("accountId", it) }
            ev.transactionId?.let { put("transactionId", it) }
            ev.receiptPath?.let { put("receiptPath", it) }
            put("createdAtEpochMs", ev.createdAtEpochMs)
        })
    }
    root.put("debtEvents", debtEventsArray)

    // 8. Karz Installments
    val installmentsArray = JSONArray()
    dao.getAllInstallmentsFlow().first().forEach { inst ->
        installmentsArray.put(JSONObject().apply {
            put("id", inst.id)
            put("debtId", inst.debtId)
            put("number", inst.number)
            put("totalCount", inst.totalCount)
            put("dueDateEpochDay", inst.dueDateEpochDay)
            put("scheduledPaisa", inst.scheduledPaisa)
            put("paidPaisa", inst.paidPaisa)
            put("status", inst.status.name)
            put("note", inst.note)
        })
    }
    root.put("karzInstallments", installmentsArray)

    // 9. Kameti Committees, Contributions & Payouts
    val kametisArray = JSONArray()
    dao.getAllKametisFlow().first().forEach { k ->
        kametisArray.put(JSONObject().apply {
            put("id", k.id)
            put("name", k.name)
            put("memberCount", k.memberCount)
            put("contributionPaisa", k.contributionPaisa)
            put("cadence", k.cadence.name)
            put("startDateEpochDay", k.startDateEpochDay)
            put("totalInstallments", k.totalInstallments)
            put("myPayoutInstallment", k.myPayoutInstallment)
            k.expectedPayoutPaisa?.let { put("expectedPayoutPaisa", it) }
            put("status", k.status.name)
            put("note", k.note)
            put("archived", k.archived)
            put("createdAtEpochMs", k.createdAtEpochMs)
            put("updatedAtEpochMs", k.updatedAtEpochMs)
        })
    }
    root.put("kametis", kametisArray)

    val kametiContribArray = JSONArray()
    dao.getAllKametiContributionsOnce().forEach { c ->
        kametiContribArray.put(JSONObject().apply {
            put("id", c.id)
            put("kametiId", c.kametiId)
            put("installmentIndex", c.installmentIndex)
            put("dueDateEpochDay", c.dueDateEpochDay)
            put("expectedPaisa", c.expectedPaisa)
            put("paidPaisa", c.paidPaisa)
            put("status", c.status.name)
            c.lastPaidDateEpochDay?.let { put("lastPaidDateEpochDay", it) }
            put("note", c.note)
        })
    }
    root.put("kametiContributions", kametiContribArray)

    val kametiPayoutArray = JSONArray()
    dao.getAllKametiPayoutsOnce().forEach { p ->
        kametiPayoutArray.put(JSONObject().apply {
            put("id", p.id)
            put("kametiId", p.kametiId)
            put("expectedDateEpochDay", p.expectedDateEpochDay)
            p.expectedPaisa?.let { put("expectedPaisa", it) }
            p.receivedPaisa?.let { put("receivedPaisa", it) }
            p.receivedDateEpochDay?.let { put("receivedDateEpochDay", it) }
            put("status", p.status.name)
            p.transactionId?.let { put("transactionId", it) }
        })
    }
    root.put("kametiPayouts", kametiPayoutArray)

    // 10. Charity & Zakat
    val charityArray = JSONArray()
    dao.getAllCharityRecordsFlow().first().forEach { ch ->
        charityArray.put(JSONObject().apply {
            put("id", ch.id)
            put("category", ch.category.name)
            ch.customCategoryName?.let { put("customCategoryName", it) }
            put("recipientName", ch.recipientName)
            put("amountPaisa", ch.amountPaisa)
            put("status", ch.status.name)
            ch.plannedDateEpochDay?.let { put("plannedDateEpochDay", it) }
            ch.paidDateEpochDay?.let { put("paidDateEpochDay", it) }
            ch.accountId?.let { put("accountId", it) }
            ch.transactionId?.let { put("transactionId", it) }
            ch.zakatCalculationId?.let { put("zakatCalculationId", it) }
            put("note", ch.note)
        })
    }
    root.put("charityRecords", charityArray)

    val zakatArray = JSONArray()
    dao.getAllZakatCalculationsFlow().first().forEach { z ->
        zakatArray.put(JSONObject().apply {
            put("id", z.id)
            put("createdAtEpochMs", z.createdAtEpochMs)
            put("label", z.label)
            put("standard", z.standard)
            put("weightMgUsed", z.weightMgUsed)
            put("ratePerGramPaisa", z.ratePerGramPaisa)
            put("rateEnteredDateEpochDay", z.rateEnteredDateEpochDay)
            put("rateSource", z.rateSource)
            put("nisabThresholdPaisa", z.nisabThresholdPaisa)
            put("eligibleWealthPaisa", z.eligibleWealthPaisa)
            put("zakatPayablePaisa", z.zakatPayablePaisa)
            put("nisabReached", z.nisabReached)
            put("hawlConfirmedByUser", z.hawlConfirmedByUser)
            put("assumptionsJson", z.assumptionsJson)
            put("note", z.note)
        })
    }
    root.put("zakatCalculations", zakatArray)

    // 11. Category Budgets
    val budgetsArray = JSONArray()
    dao.getAllCategoryBudgetsFlow().first().forEach { b ->
        budgetsArray.put(JSONObject().apply {
            put("id", b.id)
            put("categoryId", b.categoryId)
            put("monthKey", b.monthKey)
            put("limitPaisa", b.limitPaisa)
        })
    }
    root.put("categoryBudgets", budgetsArray)

    // 12. Receipts
    val receiptsArray = JSONArray()
    dao.getAllReceiptsOnce().forEach { r ->
        receiptsArray.put(JSONObject().apply {
            put("id", r.id)
            put("transactionId", r.transactionId)
            put("localRelativePath", r.localRelativePath)
            put("mimeType", r.mimeType)
            put("fileSizeBytes", r.fileSizeBytes)
            put("createdAtEpochMs", r.createdAtEpochMs)
        })
    }
    root.put("receiptAttachments", receiptsArray)

    // 13. Recurring Rules & Occurrences
    val rulesArray = JSONArray()
    dao.getAllRecurringRulesFlow().first().forEach { rule ->
        rulesArray.put(JSONObject().apply {
            put("id", rule.id)
            put("title", rule.title)
            put("type", rule.type.name)
            put("amountPaisa", rule.amountPaisa)
            put("accountId", rule.accountId)
            put("categoryId", rule.categoryId)
            put("frequency", rule.frequency.name)
            put("startDateEpochMs", rule.startDateEpochMs)
            put("nextDueEpochMs", rule.nextDueEpochMs)
            put("isActive", rule.isActive)
            put("note", rule.note)
            put("createdAtEpochMs", rule.createdAtEpochMs)
        })
    }
    root.put("recurringRules", rulesArray)

    val occArray = JSONArray()
    dao.getAllRecurringOccurrencesOnce().forEach { occ ->
        occArray.put(JSONObject().apply {
            put("id", occ.id)
            put("ruleId", occ.ruleId)
            put("occurrenceDateEpochMs", occ.occurrenceDateEpochMs)
            put("status", occ.status.name)
            occ.transactionId?.let { put("transactionId", it) }
            put("createdAtEpochMs", occ.createdAtEpochMs)
        })
    }
    root.put("recurringOccurrences", occArray)

    // 14. Reminders, Import Fingerprints & Audit Logs
    val remindersArray = JSONArray()
    dao.getAllRemindersOnce().forEach { rem ->
        remindersArray.put(JSONObject().apply {
            put("id", rem.id)
            put("title", rem.title)
            put("dateEpochDay", rem.dateEpochDay)
            put("done", rem.done)
        })
    }
    root.put("userReminders", remindersArray)

    val fpArray = JSONArray()
    dao.getAllImportFingerprintsOnce().forEach { fp ->
        fpArray.put(JSONObject().apply {
            put("id", fp.id)
            put("fingerprint", fp.fingerprint)
            put("transactionId", fp.transactionId)
            put("createdAtEpochMs", fp.createdAtEpochMs)
        })
    }
    root.put("importFingerprints", fpArray)

    val auditArray = JSONArray()
    dao.getAllAuditLogsOnce().forEach { log ->
        auditArray.put(JSONObject().apply {
            put("id", log.id)
            put("createdAtEpochMs", log.createdAtEpochMs)
            put("entityType", log.entityType)
            put("entityId", log.entityId)
            put("action", log.action)
            log.amountPaisa?.let { put("amountPaisa", it) }
        })
    }
    root.put("auditLogs", auditArray)

    // 15. Templates & Savings Goals
    val templatesArray = JSONArray()
    templateDao.allOnce().forEach { t ->
        templatesArray.put(JSONObject().apply {
            put("id", t.id)
            put("label", t.label)
            put("type", t.type)
            t.amountPaisa?.let { put("amountPaisa", it) }
            t.accountId?.let { put("accountId", it) }
            t.categoryId?.let { put("categoryId", it) }
            put("note", t.note)
            put("sortOrder", t.sortOrder)
            put("useCount", t.useCount)
            put("lastUsedEpochMs", t.lastUsedEpochMs)
            put("archived", t.archived)
        })
    }
    root.put("txnTemplates", templatesArray)

    val goalsArray = JSONArray()
    goalDao.allGoalsOnce().forEach { g ->
        goalsArray.put(JSONObject().apply {
            put("id", g.id)
            put("name", g.name)
            put("targetPaisa", g.targetPaisa)
            g.targetEpochDay?.let { put("targetEpochDay", it) }
            put("createdAtEpochMs", g.createdAtEpochMs)
            put("archived", g.archived)
        })
    }
    root.put("savingsGoals", goalsArray)

    val goalEntriesArray = JSONArray()
    goalDao.allEntriesOnce().forEach { e ->
        goalEntriesArray.put(JSONObject().apply {
            put("id", e.id)
            put("goalId", e.goalId)
            put("amountPaisa", e.amountPaisa)
            put("epochDay", e.epochDay)
            put("note", e.note)
        })
    }
    root.put("goalEntries", goalEntriesArray)

    // 16. Mosques & Jamaats
    val mosquesArray = JSONArray()
    prayerDao.allMosquesOnce().forEach { m ->
        mosquesArray.put(JSONObject().apply {
            put("id", m.id)
            put("name", m.name)
            put("area", m.area)
            put("note", m.note)
            put("isPrimary", m.isPrimary)
            put("sortOrder", m.sortOrder)
            put("archived", m.archived)
            put("createdAtEpochMs", m.createdAtEpochMs)
            put("updatedAtEpochMs", m.updatedAtEpochMs)
        })
    }
    root.put("mosques", mosquesArray)

    val rulesJamaatArray = JSONArray()
    prayerDao.rulesOnce().forEach { r ->
        rulesJamaatArray.put(JSONObject().apply {
            put("id", r.id)
            put("mosqueId", r.mosqueId)
            put("prayer", r.prayer)
            put("mode", r.mode)
            r.fixedMinute?.let { put("fixedMinute", it) }
            r.offsetMinutes?.let { put("offsetMinutes", it) }
            put("effectiveFromEpochDay", r.effectiveFromEpochDay)
        })
    }
    root.put("mosqueJamaats", rulesJamaatArray)

    // 17. App Settings
    val settingsArray = JSONArray()
    settingDao.getAll("").forEach { s ->
        settingsArray.put(JSONObject().apply {
            put("key", s.key)
            put("value", s.value)
        })
    }
    root.put("appSettings", settingsArray)

    root
}

/**
 * Restores all 26 tables from JSON. Must be invoked inside a Room `withTransaction { ... }`
 * block after `BackupJsonValidator.validate(root)`.
 */
suspend fun HisaabDatabase.restoreAllDataFromJson(root: JSONObject) {
    BackupJsonValidator.validate(root)

    val dao = dao()
    val prayerDao = prayerDao()
    val settingDao = settingDao()
    val templateDao = templateDao()
    val goalDao = goalDao()

    // 1. Clear all 26 tables in strict FK-safe child-before-parent order
    goalDao.clearAllEntries()
    goalDao.clearAllGoals()
    templateDao.clearAll()
    prayerDao.clearAllRules()
    prayerDao.clearAllMosques()
    settingDao.clearAll()
    dao.clearAllImportFingerprints()
    dao.clearAllAuditLogs()
    dao.clearAllReceipts()
    dao.clearAllTransactions()
    dao.clearAllRecurringOccurrences()
    dao.clearAllRecurringRules()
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
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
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
                    note = obj.optString("note", ""),
                    isActive = obj.optBoolean("isActive", true),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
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
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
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
                    updatedAtEpochMs = obj.optLong("updatedAtEpochMs", obj.optLong("createdAtEpochMs", now))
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
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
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
                    updatedAtEpochMs = obj.optLong("updatedAtEpochMs", now)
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
                    note = obj.optString("note", "")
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
                    limitPaisa = obj.getLong("limitPaisa")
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
                    updatedAtEpochMs = obj.optLong("updatedAtEpochMs", obj.optLong("createdAtEpochMs", now))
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
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", now)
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
}
