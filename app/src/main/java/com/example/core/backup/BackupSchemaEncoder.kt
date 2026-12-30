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


suspend fun HisaabDatabase.exportAllDataAsJson(): JSONObject = withContext(Dispatchers.IO) {
    val root = JSONObject()
    val dao = dao()
    val prayerDao = prayerDao()
    val settingDao = settingDao()
    val templateDao = templateDao()
    val goalDao = goalDao()

    root.put("app", "Hisaab Do Bhai")
    root.put("schemaVersion", 11)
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
            put("allowOverdraft", acc.allowOverdraft)
            put("ledgerId", acc.ledgerId)
            put("currencyCode", acc.currencyCode)
            put("fxRateMicros", acc.fxRateMicros)
            acc.rateUpdatedEpochDay?.let { put("rateUpdatedEpochDay", it) }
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
            put("ledgerId", tx.ledgerId)
            tx.fxRateMicrosSnapshot?.let { put("fxRateMicrosSnapshot", it) }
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
            res.accountId?.let { put("accountId", it) }
            put("note", res.note)
            put("isActive", res.isActive)
            put("createdAtEpochMs", res.createdAtEpochMs)
            put("ledgerId", res.ledgerId)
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
            put("ledgerId", debt.ledgerId)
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
            ev.itemQuantity?.let { put("itemQuantity", it) }
            put("itemUnit", ev.itemUnit)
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
            k.memberRosterJson?.let { put("memberRosterJson", it) }
            k.customIntervalDays?.let { put("customIntervalDays", it) }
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
            c.receiptRelativePath?.let { put("receiptRelativePath", it) }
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
            put("rolloverEnabled", b.rolloverEnabled)
            put("carryoverPaisa", b.carryoverPaisa)
            put("ledgerId", b.ledgerId)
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
            r.warrantyItemName?.let { put("warrantyItemName", it) }
            r.vendorName?.let { put("vendorName", it) }
            r.warrantyExpiryEpochDay?.let { put("warrantyExpiryEpochDay", it) }
            put("warrantyReminderEnabled", r.warrantyReminderEnabled)
            r.linkedReminderId?.let { put("linkedReminderId", it) }
            put("warrantyAlertLeadDays", r.warrantyAlertLeadDays)
            put("warrantyClaimStatus", r.warrantyClaimStatus)
            put("serviceLogNote", r.serviceLogNote)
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
            put("ledgerId", rule.ledgerId)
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

    // 18. Ledger Books, Payday Rules, Qada Prayer Log & Ramadan Plans (v9)
    val ledgerBooksArray = JSONArray()
    dao.getAllLedgerBooksOnce().forEach { lb ->
        ledgerBooksArray.put(JSONObject().apply {
            put("id", lb.id)
            put("name", lb.name)
            put("iconKey", lb.iconKey)
            put("colorHex", lb.colorHex)
            put("sortOrder", lb.sortOrder)
            put("isDefault", lb.isDefault)
            put("archived", lb.archived)
            put("createdAtEpochMs", lb.createdAtEpochMs)
        })
    }
    root.put("ledgerBooks", ledgerBooksArray)

    val paydayRulesArray = JSONArray()
    dao.getAllPaydayRulesOnce().forEach { pr ->
        paydayRulesArray.put(JSONObject().apply {
            put("id", pr.id)
            put("ledgerId", pr.ledgerId)
            put("title", pr.title)
            put("expectedIncomePaisa", pr.expectedIncomePaisa)
            put("paydayDayOfMonth", pr.paydayDayOfMonth)
            put("targetAccountId", pr.targetAccountId)
            put("allocationsJson", pr.allocationsJson)
            put("isActive", pr.isActive)
            pr.lastExecutedMonthKey?.let { put("lastExecutedMonthKey", it) }
            put("createdAtEpochMs", pr.createdAtEpochMs)
        })
    }
    root.put("paydayRules", paydayRulesArray)

    val qadaLogsArray = JSONArray()
    dao.getAllQadaLogsOnce().forEach { q ->
        qadaLogsArray.put(JSONObject().apply {
            put("id", q.id)
            put("prayer", q.prayer)
            put("delta", q.delta)
            put("epochDay", q.epochDay)
            put("note", q.note)
            put("createdAtEpochMs", q.createdAtEpochMs)
        })
    }
    root.put("qadaPrayerLogs", qadaLogsArray)

    val ramadanPlansArray = JSONArray()
    dao.getAllRamadanPlansOnce().forEach { rp ->
        ramadanPlansArray.put(JSONObject().apply {
            put("id", rp.id)
            put("hijriYear", rp.hijriYear)
            put("charityGoalPaisa", rp.charityGoalPaisa)
            put("fitranaHeadcount", rp.fitranaHeadcount)
            put("fitranaRatePaisa", rp.fitranaRatePaisa)
            put("fitranaCommodity", rp.fitranaCommodity)
            put("note", rp.note)
            put("khatamJuzMask", rp.khatamJuzMask)
            put("updatedAtEpochMs", rp.updatedAtEpochMs)
        })
    }
    root.put("ramadanPlans", ramadanPlansArray)

    // 19. Ramadan Daily Logs & CSV Mapping Profiles (v10)
    val ramadanDailyLogsArray = JSONArray()
    dao.getAllRamadanDailyLogsOnce().forEach { log ->
        ramadanDailyLogsArray.put(JSONObject().apply {
            put("id", log.id)
            put("hijriYear", log.hijriYear)
            put("dayOfMonth", log.dayOfMonth)
            put("fasted", log.fasted)
            put("taraweeh", log.taraweeh)
            put("charityDone", log.charityDone)
            put("note", log.note)
            put("updatedAtEpochMs", log.updatedAtEpochMs)
        })
    }
    root.put("ramadanDailyLogs", ramadanDailyLogsArray)

    val csvProfilesArray = JSONArray()
    dao.getAllCsvMappingProfilesOnce().forEach { p ->
        csvProfilesArray.put(JSONObject().apply {
            put("id", p.id)
            put("name", p.name)
            put("dateColumn", p.dateColumn)
            put("descriptionColumn", p.descriptionColumn)
            p.amountColumn?.let { put("amountColumn", it) }
            p.debitColumn?.let { put("debitColumn", it) }
            p.creditColumn?.let { put("creditColumn", it) }
            put("datePattern", p.datePattern)
            put("hasHeaderRow", p.hasHeaderRow)
            put("updatedAtEpochMs", p.updatedAtEpochMs)
            p.defaultLedgerId?.let { put("defaultLedgerId", it) }
            p.defaultAccountId?.let { put("defaultAccountId", it) }
        })
    }
    root.put("csvMappingProfiles", csvProfilesArray)

    // 20. FX Rate Snapshots (v11)
    val fxSnapshotsArray = JSONArray()
    dao.getAllFxRateSnapshotsOnce().forEach { snap ->
        fxSnapshotsArray.put(JSONObject().apply {
            put("id", snap.id)
            put("currencyCode", snap.currencyCode)
            put("rateMicros", snap.rateMicros)
            put("epochDay", snap.epochDay)
            put("note", snap.note)
            put("createdAtEpochMs", snap.createdAtEpochMs)
        })
    }
    root.put("fxRateSnapshots", fxSnapshotsArray)

    // 21. Receipt Service Logs (v13)
    val serviceLogsArray = JSONArray()
    dao.getAllReceiptServiceLogsOnce().forEach { log ->
        serviceLogsArray.put(JSONObject().apply {
            put("id", log.id)
            put("receiptId", log.receiptId)
            put("epochDay", log.epochDay)
            put("status", log.status)
            put("note", log.note)
            put("costPaisa", log.costPaisa)
            put("createdAtEpochMs", log.createdAtEpochMs)
        })
    }
    root.put("receiptServiceLogs", serviceLogsArray)

    // 22. Saved Forecast What-If Scenarios (v13)
    val forecastScenariosArray = JSONArray()
    dao.getAllForecastScenariosOnce().forEach { sc ->
        forecastScenariosArray.put(JSONObject().apply {
            put("id", sc.id)
            put("name", sc.name)
            put("ledgerId", sc.ledgerId)
            put("delayKametiDays", sc.delayKametiDays)
            put("bonusIncomePaisa", sc.bonusIncomePaisa)
            put("bonusDayOffset", sc.bonusDayOffset)
            put("oneTimeExpensePaisa", sc.oneTimeExpensePaisa)
            put("oneTimeExpenseDayOffset", sc.oneTimeExpenseDayOffset)
            put("createdAtEpochMs", sc.createdAtEpochMs)
        })
    }
    root.put("forecastScenarios", forecastScenariosArray)

    // 23. Unified Auto-Categorization Rules (v14)
    val autoRulesArray = JSONArray()
    dao.getAllAutoCategoryRulesOnce().forEach { rule ->
        autoRulesArray.put(JSONObject().apply {
            put("id", rule.id)
            put("merchantPattern", rule.merchantPattern)
            put("matchMode", rule.matchMode)
            put("categoryId", rule.categoryId)
            put("transactionType", rule.transactionType)
            put("priority", rule.priority)
            put("isEnabled", rule.isEnabled)
            put("createdAtEpochMs", rule.createdAtEpochMs)
        })
    }
    root.put("autoCategoryRules", autoRulesArray)

    // 24. Multi-Category Transaction Splits (v14)
    val txSplitsArray = JSONArray()
    dao.getAllTransactionSplitsOnce().forEach { split ->
        txSplitsArray.put(JSONObject().apply {
            put("id", split.id)
            put("transactionId", split.transactionId)
            put("categoryId", split.categoryId)
            put("amountPaisa", split.amountPaisa)
            put("note", split.note)
        })
    }
    root.put("transactionSplits", txSplitsArray)

    // 25. Physical Assets (v15)
    val physicalAssetsArray = JSONArray()
    dao.getAllPhysicalAssetsOnce().forEach { asset ->
        physicalAssetsArray.put(JSONObject().apply {
            put("id", asset.id)
            put("name", asset.name)
            put("category", asset.category)
            put("quantityMg", asset.quantityMg)
            put("unit", asset.unit)
            put("purityKarat", asset.purityKarat)
            put("ratePerGramPaisa", asset.ratePerGramPaisa)
            put("estimatedTotalPaisa", asset.estimatedTotalPaisa)
            put("isZakatable", asset.isZakatable)
            put("note", asset.note)
            put("archived", asset.archived)
            put("updatedAtEpochMs", asset.updatedAtEpochMs)
        })
    }
    root.put("physicalAssets", physicalAssetsArray)

    // 26. Subscription Price-Hike Logs (v15)
    val priceLogsArray = JSONArray()
    dao.getAllSubscriptionPriceLogsOnce().forEach { log ->
        priceLogsArray.put(JSONObject().apply {
            put("id", log.id)
            put("recurringRuleId", log.recurringRuleId)
            put("previousAmountPaisa", log.previousAmountPaisa)
            put("newAmountPaisa", log.newAmountPaisa)
            put("effectiveEpochMs", log.effectiveEpochMs)
            put("source", log.source)
            put("note", log.note)
        })
    }
    root.put("subscriptionPriceLogs", priceLogsArray)

    root
}

/**
 * Restores all 33 tables from JSON. Must be invoked inside a Room `withTransaction { ... }`
 * block after `BackupJsonValidator.validate(root)`.
 */
