package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CharityCategory
import com.example.data.model.CharityRecordEntity
import com.example.data.model.ContributionStatus
import com.example.data.model.GoalEntryEntity
import com.example.data.model.KametiCadence
import com.example.data.model.KametiContributionEntity
import com.example.data.model.KametiEntity
import com.example.data.model.KametiPayoutEntity
import com.example.data.model.NeedEntity
import com.example.data.model.ReservedAmountEntity
import com.example.data.model.TransactionType
import com.example.data.model.TxnTemplateEntity
import com.example.data.model.ZakatCalculationEntity
import com.example.data.repository.HisaabRepository
import com.example.data.repository.KametiRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class KametiDelegate(
    private val kametiRepository: KametiRepository,
    private val runner: ViewModelActionRunner
) {
    val allKametis: StateFlow<List<KametiEntity>> =
        runner.stateInSafe(kametiRepository.getAllKametisFlow(), emptyList(), "kameti committees")

    fun getContributionsForKameti(kametiId: Long): Flow<List<KametiContributionEntity>> =
        runner.catchSafe(kametiRepository.getContributionsForKametiFlow(kametiId), emptyList(), "kameti contributions")

    fun getPayoutForKameti(kametiId: Long): Flow<KametiPayoutEntity?> =
        runner.catchSafe(kametiRepository.getPayoutForKametiFlow(kametiId), null, "kameti payout")

    fun createKameti(
        name: String,
        memberCount: Int,
        contributionPaisa: Long,
        cadence: KametiCadence,
        startDateEpochDay: Long,
        totalInstallments: Int,
        myPayoutInstallment: Int,
        expectedPayoutPaisa: Long?,
        note: String,
        customIntervalDays: Int? = null,
        memberNames: List<String> = emptyList(),
        onComplete: (Long) -> Unit = {}
    ) {
        runner.launchSafe("Could not create committee pool", successMessage = "Committee \"$name\" created") {
            val id = kametiRepository.createKameti(
                name = name.trim(),
                memberCount = memberCount,
                contributionPaisa = contributionPaisa,
                cadence = cadence,
                startDateEpochDay = startDateEpochDay,
                totalInstallments = totalInstallments,
                myPayoutInstallment = myPayoutInstallment,
                expectedPayoutPaisa = expectedPayoutPaisa,
                note = note,
                customIntervalDays = customIntervalDays,
                memberNames = memberNames
            )
            onComplete(id)
        }
    }

    fun recordKametiContribution(
        contributionId: Long,
        accountId: Long,
        amountPaisa: Long,
        dateEpochDay: Long,
        note: String,
        receiptPath: String? = null,
        onComplete: () -> Unit = {}
    ) {
        runner.launchSafe("Could not record committee contribution", successMessage = "Contribution recorded") {
            kametiRepository.recordKametiContribution(contributionId, accountId, amountPaisa, dateEpochDay, note, receiptPath)
            onComplete()
        }
    }

    fun updateKametiContributionDueDate(contributionId: Long, newDueDateEpochDay: Long, shiftFollowingPending: Boolean = false) {
        runner.launchSafe("Could not reschedule contribution", successMessage = "Contribution due date updated") {
            kametiRepository.updateContributionDueDate(contributionId, newDueDateEpochDay, shiftFollowingPending)
        }
    }

    fun updateKametiContributionStatus(contributionId: Long, targetStatus: ContributionStatus, isDelayed: Boolean = false, reason: String = "") {
        runner.launchSafe("Could not update contribution status") {
            kametiRepository.updateContributionStatus(contributionId, targetStatus, isDelayed, reason)
        }
    }

    fun attachReceiptToKametiContribution(contributionId: Long, receiptPath: String?) {
        runner.launchSafe("Could not update contribution receipt", successMessage = "Contribution receipt saved") {
            kametiRepository.attachReceiptToContribution(contributionId, receiptPath)
        }
    }

    fun updateKametiSchedule(
        kametiId: Long,
        name: String,
        contributionPaisa: Long,
        cadence: KametiCadence,
        customIntervalDays: Int?,
        startDateEpochDay: Long,
        totalInstallments: Int,
        myPayoutInstallment: Int,
        expectedPayoutPaisa: Long?,
        memberNames: List<String>,
        note: String,
        onComplete: () -> Unit = {}
    ) {
        runner.launchSafe("Could not update committee schedule", successMessage = "Committee schedule updated") {
            kametiRepository.updateKametiSchedule(
                kametiId = kametiId,
                name = name,
                contributionPaisa = contributionPaisa,
                cadence = cadence,
                customIntervalDays = customIntervalDays,
                startDateEpochDay = startDateEpochDay,
                totalInstallments = totalInstallments,
                myPayoutInstallment = myPayoutInstallment,
                expectedPayoutPaisa = expectedPayoutPaisa,
                memberNames = memberNames,
                note = note
            )
            onComplete()
        }
    }

    fun claimKametiPayout(
        payoutId: Long,
        kametiId: Long,
        accountId: Long,
        receivedAmountPaisa: Long,
        dateEpochDay: Long,
        note: String,
        onComplete: () -> Unit = {}
    ) {
        runner.launchSafe("Could not claim committee payout", successMessage = "Payout credited to wallet") {
            kametiRepository.claimKametiPayout(payoutId, kametiId, accountId, receivedAmountPaisa, dateEpochDay, note)
            onComplete()
        }
    }

    fun archiveKameti(kametiId: Long, onComplete: () -> Unit = {}) {
        runner.launchSafe("Could not archive committee", successMessage = "Committee archived") {
            kametiRepository.archiveKameti(kametiId)
            onComplete()
        }
    }
}

class ZakatDelegate(
    private val kametiRepository: KametiRepository,
    private val runner: ViewModelActionRunner
) {
    val charityRecords: StateFlow<List<CharityRecordEntity>> =
        runner.stateInSafe(kametiRepository.getAllCharityRecordsFlow(), emptyList(), "charity records")

    val zakatCalculations: StateFlow<List<ZakatCalculationEntity>> =
        runner.stateInSafe(kametiRepository.getAllZakatCalculationsFlow(), emptyList(), "zakat snapshots")

    fun saveZakatCalculation(calculation: ZakatCalculationEntity, onComplete: (Long) -> Unit = {}) {
        runner.launchSafe("Could not save Zakat snapshot", successMessage = "Zakat snapshot saved", refreshWidgets = false) {
            val id = kametiRepository.saveZakatCalculation(calculation)
            onComplete(id)
        }
    }

    fun recordCharityPayment(
        category: CharityCategory,
        recipientName: String,
        amountPaisa: Long,
        dateEpochDay: Long,
        accountId: Long?,
        recordCashMovement: Boolean,
        note: String,
        zakatCalculationId: Long? = null,
        onComplete: () -> Unit = {}
    ) {
        runner.launchSafe("Could not record charity payment", successMessage = "Charity payment logged") {
            kametiRepository.recordCharityPayment(category, recipientName, amountPaisa, dateEpochDay, accountId, recordCashMovement, note, zakatCalculationId)
            onComplete()
        }
    }
}

class GoalsNeedsDelegate(
    private val repository: HisaabRepository,
    private val runner: ViewModelActionRunner
) {
    private var lastDeletedNeed: NeedEntity? = null

    val activeNeeds: StateFlow<List<NeedEntity>> =
        runner.stateInSafe(repository.activeNeeds, emptyList(), "active needs")

    val doneNeeds: StateFlow<List<NeedEntity>> =
        runner.stateInSafe(repository.doneNeeds, emptyList(), "completed needs")

    val topTemplates: StateFlow<List<TxnTemplateEntity>> =
        runner.stateInSafe(repository.topTemplates, emptyList(), "templates")

    val savingsGoals: StateFlow<List<HisaabRepository.SavingsGoalProgress>> =
        runner.stateInSafe(repository.savingsGoalsWithProgress, emptyList(), "savings jars")

    val totalGoalsSavedPaisa: StateFlow<Long> =
        runner.stateInSafe(repository.totalGoalsSavedPaisa, 0L, "savings totals")

    fun clearUndoCaches() {
        lastDeletedNeed = null
    }

    fun getGoalEntries(goalId: Long): Flow<List<GoalEntryEntity>> =
        runner.catchSafe(repository.getGoalEntriesFlow(goalId), emptyList(), "goal entries")

    fun saveTemplate(
        label: String,
        type: TransactionType,
        amountPaisa: Long?,
        accountId: Long?,
        categoryId: Long?,
        note: String,
        onComplete: () -> Unit = {}
    ) {
        if (label.isBlank()) {
            runner.reportError("Template name cannot be blank")
            return
        }
        runner.launchSafe("Could not save template", successMessage = "Saved \"$label\" template", refreshWidgets = false) {
            repository.saveTemplate(label.trim(), type, amountPaisa, accountId, categoryId, note)
            onComplete()
        }
    }

    fun markTemplateUsed(templateId: Long) {
        runner.launchSafe("Could not update template usage", refreshWidgets = false) {
            repository.markTemplateUsed(templateId)
        }
    }

    fun archiveTemplate(templateId: Long) {
        runner.launchSafe("Could not remove template", refreshWidgets = false) {
            repository.archiveTemplate(templateId)
        }
    }

    fun createSavingsGoal(name: String, targetPaisa: Long, targetEpochDay: Long? = null, initialSavedPaisa: Long = 0L, onComplete: () -> Unit = {}) {
        if (name.isBlank() || targetPaisa <= 0L) {
            runner.reportError("Enter a valid goal name and target amount")
            return
        }
        runner.launchSafe("Could not create savings goal", successMessage = "Created savings jar \"$name\"") {
            repository.createSavingsGoal(name.trim(), targetPaisa, targetEpochDay, initialSavedPaisa)
            onComplete()
        }
    }

    fun updateSavingsGoal(goalId: Long, name: String, targetPaisa: Long, targetEpochDay: Long? = null, onComplete: () -> Unit = {}) {
        if (name.isBlank() || targetPaisa <= 0L) {
            runner.reportError("Enter a valid goal name and target amount")
            return
        }
        runner.launchSafe("Could not update savings goal", successMessage = "Updated \"$name\"") {
            repository.updateSavingsGoal(goalId, name.trim(), targetPaisa, targetEpochDay)
            onComplete()
        }
    }

    fun addGoalContribution(goalId: Long, amountPaisa: Long, note: String = "", deductAccountId: Long? = null, onComplete: () -> Unit = {}) {
        if (amountPaisa == 0L) {
            runner.reportError("Enter a deposit or withdrawal amount")
            return
        }
        runner.launchSafe("Could not update savings jar") {
            repository.addGoalContribution(goalId, amountPaisa, note, deductAccountId)
            onComplete()
        }
    }

    fun archiveSavingsGoal(goalId: Long) {
        runner.launchSafe("Could not archive savings goal", successMessage = "Savings jar archived") {
            repository.archiveSavingsGoal(goalId)
        }
    }

    fun addNeed(name: String, pricePaisa: Long?, where: String, externalUrl: String, note: String) {
        if (name.isBlank()) {
            runner.reportError("Item name is required")
            return
        }
        runner.launchSafe("Could not save wishlist item") {
            repository.addNeed(name.trim(), pricePaisa, where, externalUrl, note)
        }
    }

    fun updateNeed(need: NeedEntity) = runner.launchSafe("Could not update wishlist item") { repository.updateNeed(need) }
    fun toggleNeedDone(need: NeedEntity) = runner.launchSafe("Could not update wishlist status") { repository.toggleNeedDone(need) }

    fun deleteNeed(needId: Long) {
        runner.launchSafe("Could not remove wishlist item") {
            lastDeletedNeed = repository.deleteNeed(needId)
        }
    }

    fun undoDeleteNeed() {
        val need = lastDeletedNeed ?: return
        runner.launchSafe("Could not restore wishlist item") {
            repository.restoreNeed(need)
            lastDeletedNeed = null
        }
    }

    fun clearAllDoneNeeds() {
        runner.launchSafe("Could not clear completed items", successMessage = "Completed wishlist items cleared") {
            repository.clearAllDoneNeeds()
        }
    }

    fun buyNeed(need: NeedEntity, accountId: Long, actualAmountPaisa: Long, categoryId: Long? = null, onComplete: (Long) -> Unit = {}) {
        if (actualAmountPaisa <= 0L) {
            runner.reportError("Enter a valid purchase amount")
            return
        }
        runner.launchSafe("Could not record purchase", successMessage = "Logged purchase for ${need.name}") {
            val txId = repository.buyNeed(need, accountId, actualAmountPaisa, categoryId)
            onComplete(txId)
        }
    }

    fun addReservedAmount(
        title: String,
        amountPaisa: Long,
        targetDateEpochMs: Long?,
        note: String,
        accountId: Long? = null
    ) = runner.launchSafe("Could not add reserved amount") {
        repository.addReservedAmount(title, amountPaisa, targetDateEpochMs, note, accountId)
    }

    fun updateReservedAmount(reserved: ReservedAmountEntity) =
        runner.launchSafe("Could not update reserved amount") { repository.updateReservedAmount(reserved) }

    fun toggleReservedAmountActive(reserved: ReservedAmountEntity) =
        runner.launchSafe("Could not update reserved amount") { repository.toggleReservedAmountActive(reserved) }

    fun deleteReservedAmount(reserved: ReservedAmountEntity) =
        runner.launchSafe("Could not delete reserved amount") { repository.deleteReservedAmount(reserved) }

    fun addUserReminder(title: String, dateEpochDay: Long, onComplete: () -> Unit = {}) {
        if (title.isBlank()) {
            runner.reportError("Reminder title cannot be blank")
            return
        }
        runner.launchSafe("Could not save reminder", successMessage = "Reminder saved") {
            repository.addUserReminder(title, dateEpochDay)
            onComplete()
        }
    }

    fun toggleUserReminderDone(reminderId: Long) =
        runner.launchSafe("Could not update reminder", successMessage = "Reminder completed") {
            repository.toggleUserReminderDone(reminderId)
        }

    fun deleteUserReminder(reminderId: Long) =
        runner.launchSafe("Could not delete reminder", successMessage = "Reminder removed") {
            repository.deleteUserReminder(reminderId)
        }
}

class KametiViewModel(
    application: Application,
    repository: HisaabRepository = HisaabRepository.getInstance(application)
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, HisaabRepository.getInstance(application))
    private val runner = ViewModelActionRunner(application, viewModelScope)
    val delegate = KametiDelegate(repository.kametiRepository, runner)
    val allKametis = delegate.allKametis
    val bannerMessage = runner.bannerMessage
}

class ZakatViewModel(
    application: Application,
    repository: HisaabRepository = HisaabRepository.getInstance(application)
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, HisaabRepository.getInstance(application))
    private val runner = ViewModelActionRunner(application, viewModelScope)
    val delegate = ZakatDelegate(repository.kametiRepository, runner)
    val charityRecords = delegate.charityRecords
    val zakatCalculations = delegate.zakatCalculations
    val bannerMessage = runner.bannerMessage
}

class GoalsViewModel(
    application: Application,
    repository: HisaabRepository = HisaabRepository.getInstance(application)
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, HisaabRepository.getInstance(application))
    private val runner = ViewModelActionRunner(application, viewModelScope)
    val delegate = GoalsNeedsDelegate(repository, runner)
    val activeNeeds = delegate.activeNeeds
    val doneNeeds = delegate.doneNeeds
    val savingsGoals = delegate.savingsGoals
    val totalGoalsSavedPaisa = delegate.totalGoalsSavedPaisa
    val bannerMessage = runner.bannerMessage
}
