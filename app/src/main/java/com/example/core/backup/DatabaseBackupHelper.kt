package com.example.core.backup

import com.example.data.database.HisaabDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppSettingEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryType
import com.example.data.model.DebtDirection
import com.example.data.model.DebtEntity
import com.example.data.model.DebtKind
import com.example.data.model.DebtStatus
import com.example.data.model.MosqueEntity
import com.example.data.model.MosqueJamaatEntity
import com.example.data.model.NeedEntity
import com.example.data.model.ReceiptAttachmentEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.ReservedAmountEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.UserReminderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

suspend fun HisaabDatabase.exportAllDataAsJson(): JSONObject = withContext(Dispatchers.IO) {
    val root = JSONObject()
    val dao = dao()
    val prayerDao = prayerDao()
    val settingDao = settingDao()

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

    // 3. Transactions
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
            put("dateEpochMs", tx.dateEpochMs)
            tx.debtId?.let { put("debtId", it) }
            tx.transferId?.let { put("transferId", it) }
            tx.reversalOfId?.let { put("reversalOfId", it) }
            tx.voidedAtEpochMs?.let { put("voidedAtEpochMs", it) }
            put("createdAtEpochMs", tx.createdAtEpochMs)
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
        })
    }
    root.put("needs", needsArray)

    // 5. Reserved
    val reservedArray = JSONArray()
    dao.getAllReservedAmountsFlow().first().forEach { res ->
        reservedArray.put(JSONObject().apply {
            put("id", res.id)
            put("title", res.title)
            put("amountPaisa", res.amountPaisa)
            res.targetDateEpochMs?.let { put("targetDateEpochMs", it) }
            put("note", res.note)
            put("isActive", res.isActive)
        })
    }
    root.put("reservedAmounts", reservedArray)

    // 6. Debts
    val debtsArray = JSONArray()
    dao.getAllDebtsFlow().first().forEach { debt ->
        debtsArray.put(JSONObject().apply {
            put("id", debt.id)
            put("personName", debt.personName)
            put("direction", debt.direction.name)
            put("originalPrincipalPaisa", debt.originalPrincipalPaisa)
            put("dateEpochMs", debt.dateEpochMs)
            debt.dueDateEpochMs?.let { put("dueDateEpochMs", it) }
            put("description", debt.description)
            put("phoneNumber", debt.phoneNumber)
            put("notes", debt.notes)
            put("status", debt.status.name)
            put("kind", debt.kind.name)
            put("itemDescription", debt.itemDescription)
            debt.itemQuantity?.let { put("itemQuantity", it) }
            put("itemUnit", debt.itemUnit)
            debt.estimatedValuePaisa?.let { put("estimatedValuePaisa", it) }
            put("createdAtEpochMs", debt.createdAtEpochMs)
        })
    }
    root.put("debts", debtsArray)

    // 7. Receipts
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

    // 8. Recurring
    val rulesArray = JSONArray()
    dao.getAllRecurringRulesFlow().first().forEach { rule ->
        rulesArray.put(JSONObject().apply {
            put("id", rule.id)
            put("title", rule.title)
            put("type", rule.type.name)
            put("amountPaisa", rule.amountPaisa)
            rule.accountId?.let { put("accountId", it) }
            rule.categoryId?.let { put("categoryId", it) }
            put("frequency", rule.frequency.name)
            put("startDateEpochMs", rule.startDateEpochMs)
            put("isActive", rule.isActive)
            put("note", rule.note)
        })
    }
    root.put("recurringRules", rulesArray)

    // 9. Reminders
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

    // 10. Mosques & Jamaats (Configuration)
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

    // 11. Settings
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

suspend fun HisaabDatabase.restoreAllDataFromJson(root: JSONObject) = withContext(Dispatchers.IO) {
    val dao = dao()
    val prayerDao = prayerDao()
    val settingDao = settingDao()

    // 1. Clear tables in FK-safe order
    dao.clearAllTransactions()
    dao.clearAllReceipts()
    dao.clearAllDebtEvents()
    dao.clearAllDebts()
    dao.clearAllAccounts()
    dao.clearAllCategories()
    dao.clearAllNeeds()
    dao.clearAllReservedAmounts()
    dao.clearAllRecurringRules()
    dao.clearAllReminders()

    // 2. Restore Accounts
    val accounts = root.optJSONArray("accounts")
    if (accounts != null) {
        for (i in 0 until accounts.length()) {
            val obj = accounts.getJSONObject(i)
            dao.insertAccount(
                AccountEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    type = runCatching { AccountType.valueOf(obj.getString("type")) }.getOrDefault(AccountType.CASH_WALLET),
                    openingBalancePaisa = obj.optLong("openingBalancePaisa", 0L),
                    colorHex = obj.optString("colorHex", "#10B981"),
                    isArchived = obj.optBoolean("isArchived", false),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
                )
            )
        }
    }

    // 3. Restore Categories
    val categories = root.optJSONArray("categories")
    if (categories != null) {
        for (i in 0 until categories.length()) {
            val obj = categories.getJSONObject(i)
            dao.insertCategory(
                CategoryEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    type = runCatching { CategoryType.valueOf(obj.getString("type")) }.getOrDefault(CategoryType.EXPENSE),
                    iconKey = obj.optString("iconKey", "category"),
                    colorHex = obj.optString("colorHex", "#6366F1"),
                    monthlyLimitPaisa = if (obj.has("monthlyLimitPaisa")) obj.getLong("monthlyLimitPaisa") else null,
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
                )
            )
        }
    }

    // 4. Restore Transactions
    val transactions = root.optJSONArray("transactions")
    if (transactions != null) {
        for (i in 0 until transactions.length()) {
            val obj = transactions.getJSONObject(i)
            dao.insertTransaction(
                TransactionEntity(
                    id = obj.optLong("id", 0L),
                    type = runCatching { TransactionType.valueOf(obj.getString("type")) }.getOrDefault(TransactionType.EXPENSE),
                    amountPaisa = obj.getLong("amountPaisa"),
                    fromAccountId = if (obj.has("fromAccountId")) obj.getLong("fromAccountId") else null,
                    toAccountId = if (obj.has("toAccountId")) obj.getLong("toAccountId") else null,
                    categoryId = if (obj.has("categoryId")) obj.getLong("categoryId") else null,
                    note = obj.optString("note", ""),
                    dateEpochMs = obj.getLong("dateEpochMs"),
                    debtId = if (obj.has("debtId")) obj.getLong("debtId") else null,
                    transferId = if (obj.has("transferId")) obj.getString("transferId") else null,
                    reversalOfId = if (obj.has("reversalOfId")) obj.getLong("reversalOfId") else null,
                    voidedAtEpochMs = if (obj.has("voidedAtEpochMs")) obj.getLong("voidedAtEpochMs") else null,
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
                )
            )
        }
    }

    // 5. Restore Needs
    val needs = root.optJSONArray("needs")
    if (needs != null) {
        for (i in 0 until needs.length()) {
            val obj = needs.getJSONObject(i)
            dao.insertNeed(
                NeedEntity(
                    id = obj.optLong("id", 0L),
                    name = obj.getString("name"),
                    expectedPricePaisa = if (obj.has("expectedPricePaisa")) obj.getLong("expectedPricePaisa") else null,
                    whereToGet = obj.optString("whereToGet", ""),
                    externalUrl = obj.optString("externalUrl", ""),
                    note = obj.optString("note", ""),
                    isDone = obj.optBoolean("isDone", false),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
                )
            )
        }
    }

    // 6. Restore Debts
    val debts = root.optJSONArray("debts")
    if (debts != null) {
        for (i in 0 until debts.length()) {
            val obj = debts.getJSONObject(i)
            dao.insertDebt(
                DebtEntity(
                    id = obj.optLong("id", 0L),
                    personName = obj.getString("personName"),
                    direction = runCatching { DebtDirection.valueOf(obj.getString("direction")) }.getOrDefault(DebtDirection.I_GAVE),
                    originalPrincipalPaisa = obj.getLong("originalPrincipalPaisa"),
                    dateEpochMs = obj.getLong("dateEpochMs"),
                    dueDateEpochMs = if (obj.has("dueDateEpochMs")) obj.getLong("dueDateEpochMs") else null,
                    description = obj.optString("description", ""),
                    phoneNumber = obj.optString("phoneNumber", ""),
                    notes = obj.optString("notes", ""),
                    status = runCatching { DebtStatus.valueOf(obj.getString("status")) }.getOrDefault(DebtStatus.ACTIVE),
                    kind = runCatching { DebtKind.valueOf(obj.getString("kind")) }.getOrDefault(DebtKind.MONEY),
                    itemDescription = obj.optString("itemDescription", ""),
                    itemQuantity = if (obj.has("itemQuantity")) obj.getDouble("itemQuantity") else null,
                    itemUnit = obj.optString("itemUnit", ""),
                    estimatedValuePaisa = if (obj.has("estimatedValuePaisa")) obj.getLong("estimatedValuePaisa") else null,
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
                )
            )
        }
    }

    // 7. Restore Receipts
    val receipts = root.optJSONArray("receiptAttachments")
    if (receipts != null) {
        for (i in 0 until receipts.length()) {
            val obj = receipts.getJSONObject(i)
            dao.insertReceipt(
                ReceiptAttachmentEntity(
                    id = obj.optLong("id", 0L),
                    transactionId = obj.getLong("transactionId"),
                    localRelativePath = obj.getString("localRelativePath"),
                    mimeType = obj.optString("mimeType", "image/jpeg"),
                    fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
                    createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis())
                )
            )
        }
    }

    // 8. Restore Settings
    val settings = root.optJSONArray("appSettings")
    if (settings != null) {
        val sList = mutableListOf<AppSettingEntity>()
        for (i in 0 until settings.length()) {
            val obj = settings.getJSONObject(i)
            sList.add(AppSettingEntity(obj.getString("key"), obj.getString("value")))
        }
        settingDao.putAll(sList)
    }
}
