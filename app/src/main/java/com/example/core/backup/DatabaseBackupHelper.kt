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
    val OPTIONAL_TABLES: List<String> = listOf(
        "transactions", "needs", "reservedAmounts", "debts", "debtEvents",
        "karzInstallments", "kametis", "kametiContributions", "kametiPayouts",
        "charityRecords", "zakatCalculations", "categoryBudgets", "recurringRules",
        "recurringOccurrences", "receiptAttachments", "userReminders",
        "importFingerprints", "auditLogs", "txnTemplates", "savingsGoals",
        "goalEntries", "mosques", "mosqueJamaats", "appSettings",
        "ledgerBooks", "paydayRules", "qadaPrayerLogs", "ramadanPlans",
        "ramadanDailyLogs", "csvMappingProfiles", "fxRateSnapshots",
        "receiptServiceLogs", "forecastScenarios",
        "autoCategoryRules", "transactionSplits",
        "physicalAssets", "subscriptionPriceLogs"
    )

    val ALLOWED_TOP_LEVEL_KEYS: Set<String> = setOf(
        "app", "schemaVersion", "exportedAtEpochMs", "accounts", "categories", "preferences"
    ) + OPTIONAL_TABLES

    fun validate(root: JSONObject) {
        val accounts = root.optJSONArray("accounts")
            ?: throw BackupCrypto.BackupException("Invalid backup: missing 'accounts' table")
        val categories = root.optJSONArray("categories")
            ?: throw BackupCrypto.BackupException("Invalid backup: missing 'categories' table")

        val schemaVersion = root.optInt("schemaVersion", 11)
        if (schemaVersion !in 1..11) {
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

        for (key in OPTIONAL_TABLES) {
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

internal fun JSONObject.optNullableLong(key: String): Long? =
    if (has(key) && !isNull(key)) getLong(key) else null

internal fun JSONObject.optNullableInt(key: String): Int? =
    if (has(key) && !isNull(key)) getInt(key) else null

internal fun JSONObject.optNullableDouble(key: String): Double? =
    if (has(key) && !isNull(key)) getDouble(key) else null

internal fun JSONObject.optNullableString(key: String): String? =
    if (has(key) && !isNull(key)) getString(key) else null

internal fun parseAccountTypeCompat(raw: String): AccountType = when (raw.uppercase()) {
    "CASH", "WALLET", "CASH_WALLET" -> AccountType.CASH_WALLET
    "BANK", "BANK_ACCOUNT" -> AccountType.BANK
    "MOBILE_WALLET", "MOBILE", "JAZZCASH", "EASYPAISA", "SADAPAY", "NAYAPAY" -> AccountType.MOBILE_WALLET
    "SAVINGS" -> AccountType.SAVINGS
    else -> runCatching { AccountType.valueOf(raw) }.getOrDefault(AccountType.CASH_WALLET)
}

