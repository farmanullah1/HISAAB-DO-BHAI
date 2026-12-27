package com.example.core

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.backup.BackupCrypto
import com.example.core.backup.BackupDryRunInspector
import com.example.core.backup.BackupManager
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
import com.example.data.repository.HisaabRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupManagerTest {

    private lateinit var context: Context
    private lateinit var db: HisaabDatabase

    @Before
    fun setup() {
        runBlocking(Dispatchers.IO) {
            context = ApplicationProvider.getApplicationContext()
            HisaabDatabase.resetForTesting()
            db = HisaabDatabase.getInstance(context)
            db.clearAllTables()
            File(context.filesDir, "receipts").deleteRecursively()
            File(context.filesDir, "exports").deleteRecursively()
        }
    }

    @After
    fun teardown() {
        runBlocking(Dispatchers.IO) {
            db.clearAllTables()
            HisaabDatabase.resetForTesting()
            File(context.filesDir, "receipts").deleteRecursively()
            File(context.filesDir, "exports").deleteRecursively()
        }
    }

    @Test
    fun encryptedBackupRoundTrip_preservesAll26TablesAndReceipts() = runBlocking(Dispatchers.IO) {
        val dao = db.dao()
        val accId = dao.insertAccount(
            AccountEntity(name = "Meezan", type = AccountType.BANK, openingBalancePaisa = 250_000L, colorHex = "#1B7A57")
        )
        val catId = dao.insertCategory(
            CategoryEntity(name = "Utilities", type = CategoryType.EXPENSE, iconKey = "bolt", colorHex = "#3D5A80", monthlyLimitPaisa = 50_000L)
        )
        val txId = dao.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaisa = 12_500L,
                fromAccountId = accId,
                categoryId = catId,
                note = "KE Electric",
                dateEpochMs = 1_700_000_000_000L,
                receiptPath = "receipt_ke.jpg",
                sourceType = "MANUAL",
                sourceId = 99L,
                transferId = "tr-test-1"
            )
        )
        dao.insertNeed(
            NeedEntity(
                name = "UPS Battery",
                expectedPricePaisa = 40_000L,
                whereToGet = "Hall Road",
                note = "Urgent",
                isDone = true,
                doneAtEpochMs = 1_700_000_100_000L
            )
        )
        dao.insertReservedAmount(
            ReservedAmountEntity(
                title = "Eid Reserve",
                amountPaisa = 75_000L,
                targetDateEpochMs = 1_710_000_000_000L,
                note = "Family"
            )
        )
        val debtId = dao.insertDebt(
            DebtEntity(
                personName = "Bilal",
                direction = DebtDirection.I_GAVE,
                originalPrincipalPaisa = 100_000L,
                dateEpochMs = 1_700_000_000_000L,
                linkedAccountId = accId,
                status = DebtStatus.ACTIVE
            )
        )
        dao.insertDebtEvent(
            DebtEventEntity(
                debtId = debtId,
                type = DebtEventType.REPAYMENT,
                amountPaisa = 20_000L,
                dateEpochMs = 1_700_050_000_000L,
                accountId = accId,
                transactionId = txId
            )
        )
        dao.insertInstallments(
            listOf(
                KarzInstallmentEntity(
                    debtId = debtId,
                    number = 1,
                    totalCount = 2,
                    dueDateEpochDay = 19700L,
                    scheduledPaisa = 50_000L,
                    paidPaisa = 20_000L,
                    status = InstallmentStatus.PARTIAL
                )
            )
        )
        val kametiId = dao.insertKameti(
            KametiEntity(
                name = "Office Kameti",
                memberCount = 10,
                contributionPaisa = 10_000L,
                cadence = KametiCadence.MONTHLY,
                startDateEpochDay = 19600L,
                totalInstallments = 10,
                myPayoutInstallment = 4,
                status = KametiStatus.ACTIVE
            )
        )
        dao.insertContributions(
            listOf(
                KametiContributionEntity(
                    kametiId = kametiId,
                    installmentIndex = 1,
                    dueDateEpochDay = 19600L,
                    expectedPaisa = 10_000L,
                    paidPaisa = 10_000L,
                    status = ContributionStatus.PAID,
                    lastPaidDateEpochDay = 19600L
                )
            )
        )
        dao.insertPayout(
            KametiPayoutEntity(
                kametiId = kametiId,
                expectedDateEpochDay = 19690L,
                expectedPaisa = 100_000L,
                status = PayoutStatus.EXPECTED
            )
        )
        dao.insertCharityRecord(
            CharityRecordEntity(
                category = CharityCategory.SADQAH,
                recipientName = "Edhi",
                amountPaisa = 5_000L,
                status = CharityStatus.PAID,
                paidDateEpochDay = 19650L,
                accountId = accId,
                transactionId = txId
            )
        )
        dao.insertZakatCalculation(
            ZakatCalculationEntity(
                createdAtEpochMs = 1_700_000_000_000L,
                label = "Ramazan 1447",
                standard = "SILVER",
                weightMgUsed = 612_360L,
                ratePerGramPaisa = 30_000L,
                rateEnteredDateEpochDay = 19650L,
                rateSource = "USER_ENTERED",
                nisabThresholdPaisa = 18_370_800L,
                eligibleWealthPaisa = 50_000_000L,
                zakatPayablePaisa = 1_250_000L,
                nisabReached = true,
                hawlConfirmedByUser = true,
                assumptionsJson = "{}",
                note = "Verified"
            )
        )
        dao.insertCategoryBudget(
            CategoryBudgetEntity(categoryId = catId, monthKey = "2026-11", limitPaisa = 45_000L)
        )
        val ruleId = dao.insertRecurringRule(
            RecurringRuleEntity(
                title = "Internet",
                type = TransactionType.EXPENSE,
                amountPaisa = 4_500L,
                accountId = accId,
                categoryId = catId,
                frequency = RecurringFrequency.MONTHLY,
                startDateEpochMs = 1_700_000_000_000L,
                nextDueEpochMs = 1_702_592_000_000L
            )
        )
        dao.insertOccurrencesWithReplace(
            listOf(
                RecurringOccurrenceEntity(
                    ruleId = ruleId,
                    occurrenceDateEpochMs = 1_700_000_000_000L,
                    status = OccurrenceStatus.CONFIRMED,
                    transactionId = txId
                )
            )
        )
        val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
        val receiptFile = File(receiptsDir, "receipt_ke.jpg")
        val receiptBytes = byteArrayOf(0x11, 0x22, 0x33, 0x44, 0x55)
        receiptFile.writeBytes(receiptBytes)
        dao.insertReceipt(
            ReceiptAttachmentEntity(
                transactionId = txId,
                localRelativePath = receiptFile.name,
                mimeType = "image/jpeg",
                fileSizeBytes = receiptBytes.size.toLong()
            )
        )
        dao.insertReminder(UserReminderEntity(title = "Pay gas bill", dateEpochDay = 19720L, done = false))
        dao.insertFingerprint(ImportFingerprintEntity(fingerprint = "fp-hash-1", transactionId = txId))
        dao.insertAuditLog(AuditLogEntity(entityType = "TRANSACTION", entityId = txId, action = "CREATE", amountPaisa = 12_500L))

        db.templateDao().insert(
            TxnTemplateEntity(
                label = "Chai",
                type = "EXPENSE",
                amountPaisa = 15_000L,
                accountId = accId,
                categoryId = catId,
                note = "Quetta hotel"
            )
        )
        val goalId = db.goalDao().insertGoal(
            SavingsGoalEntity(
                name = "Emergency",
                targetPaisa = 500_000L,
                targetEpochDay = 19900L,
                createdAtEpochMs = 1_700_000_000_000L
            )
        )
        db.goalDao().insertEntry(
            GoalEntryEntity(goalId = goalId, amountPaisa = 50_000L, epochDay = 19660L, note = "Initial")
        )
        val mosqueId = db.prayerDao().insertMosque(
            MosqueEntity(name = "Masjid Noor", area = "Gulshan", isPrimary = true)
        )
        db.prayerDao().upsertRule(
            MosqueJamaatEntity(mosqueId = mosqueId, prayer = "FAJR", mode = "FIXED", fixedMinute = 345, effectiveFromEpochDay = 19600L)
        )
        db.settingDao().putAll(listOf(AppSettingEntity("prayer.city", "karachi")))

        val pass = "StrongPass#2026".toCharArray()
        val archive = BackupManager.createEncryptedBackup(context, pass)

        // Wipe everything completely before restore
        db.clearAllTables()
        receiptsDir.deleteRecursively()
        assertEquals(0, dao.getAccountsCount())
        assertFalse(receiptFile.exists())

        val result = BackupManager.restoreEncryptedBackup(context, archive, pass)
        assertTrue("Restore must succeed: ${result.exceptionOrNull()}", result.isSuccess)
        val summary = result.getOrThrow()
        assertEquals(1, summary.receiptCount)

        // Verify all 26 tables + receipt file bytes restored faithfully
        assertEquals(1, dao.getAllAccountsFlow().first().size)
        assertEquals(1, dao.getAllCategoriesFlow().first().size)
        val restoredTx = dao.getTransactionById(txId)!!
        assertEquals("receipt_ke.jpg", restoredTx.receiptPath)
        assertEquals("tr-test-1", restoredTx.transferId)
        assertEquals(1, dao.getAllNeedsFlow().first().size)
        assertEquals(1, dao.getAllReservedAmountsFlow().first().size)
        assertEquals(1, dao.getAllDebtsFlow().first().size)
        assertEquals(1, dao.getAllDebtEventsFlow().first().size)
        assertEquals(1, dao.getAllInstallmentsFlow().first().size)
        assertEquals(1, dao.getAllKametisFlow().first().size)
        assertEquals(1, dao.getAllKametiContributionsOnce().size)
        assertEquals(1, dao.getAllKametiPayoutsOnce().size)
        assertEquals(1, dao.getAllCharityRecordsFlow().first().size)
        assertEquals(1, dao.getAllZakatCalculationsFlow().first().size)
        assertEquals(1, dao.getAllCategoryBudgetsFlow().first().size)
        assertEquals(1, dao.getAllRecurringRulesFlow().first().size)
        assertEquals(1, dao.getAllRecurringOccurrencesOnce().size)
        assertEquals(1, dao.getAllReceiptsOnce().size)
        assertEquals(1, dao.getAllRemindersOnce().size)
        assertEquals(1, dao.getAllImportFingerprintsOnce().size)
        assertEquals(1, dao.getAllAuditLogsOnce().size)
        assertEquals(1, db.templateDao().allOnce().size)
        assertEquals(1, db.goalDao().allGoalsOnce().size)
        assertEquals(1, db.goalDao().allEntriesOnce().size)
        assertEquals(1, db.prayerDao().allMosquesOnce().size)
        assertEquals(1, db.prayerDao().rulesOnce().size)
        assertEquals("karachi", db.settingDao().getAll("prayer.city").firstOrNull()?.value)
        assertTrue(receiptFile.exists())
        assertArrayEquals(receiptBytes, receiptFile.readBytes())
    }

    @Test
    fun restoreEncryptedBackup_tamperedZipOrWrongPassphrase_doesNotWipeExistingData() = runBlocking(Dispatchers.IO) {
        val dao = db.dao()
        dao.insertAccount(AccountEntity(name = "Existing Cash", type = AccountType.CASH_WALLET, openingBalancePaisa = 90_000L, colorHex = "#000"))

        val pass = "CorrectPass".toCharArray()
        val archive = BackupManager.createEncryptedBackup(context, pass)

        val wrongResult = BackupManager.restoreEncryptedBackup(context, archive, "WrongPass".toCharArray())
        assertTrue(wrongResult.isFailure)
        assertEquals(1, dao.getAccountsCount())

        val decryptedZip = BackupCrypto.decrypt(archive, pass)
        val tamperedZip = rewriteZipManifestHash(decryptedZip, "0000000000000000000000000000000000000000000000000000000000000000")
        val tamperedArchive = BackupCrypto.encrypt(tamperedZip, pass)
        val tamperedResult = BackupManager.restoreEncryptedBackup(context, tamperedArchive, pass)
        assertTrue(tamperedResult.isFailure)
        assertEquals(1, dao.getAccountsCount())

        val truncatedResult = BackupManager.restoreEncryptedBackup(context, archive.copyOf(25), pass)
        assertTrue(truncatedResult.isFailure)
        assertEquals(1, dao.getAccountsCount())
    }

    @Test
    fun restoreEncryptedBackup_rejectsZipSlipTraversalEntry() = runBlocking(Dispatchers.IO) {
        val pass = "ZipSlipPass".toCharArray()
        val dataJson = JSONObject().apply {
            put("app", "Hisaab Do Bhai")
            put("schemaVersion", 6)
            put("accounts", JSONArray())
            put("categories", JSONArray())
        }.toString().toByteArray(Charsets.UTF_8)
        val sha = MessageDigest.getInstance("SHA-256").digest(dataJson).joinToString("") { "%02x".format(it) }
        val manifest = JSONObject().apply {
            put("formatVersion", 1)
            put("appVersionName", "6.0.0")
            put("dbSchemaVersion", 6)
            put("createdAtEpochMs", 1L)
            put("receiptCount", 1)
            put("dataSha256", sha)
        }.toString().toByteArray(Charsets.UTF_8)

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifest)
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("data.json"))
            zos.write(dataJson)
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("receipts/../../evil.txt"))
            zos.write("malicious".toByteArray())
            zos.closeEntry()
        }
        val archive = BackupCrypto.encrypt(baos.toByteArray(), pass)
        val result = BackupManager.restoreEncryptedBackup(context, archive, pass)
        assertTrue("Zip-slip archive must be rejected", result.isFailure)
        assertFalse(File(context.filesDir.parentFile, "evil.txt").exists())
    }

    @Test
    fun restoreEncryptedBackup_failedDbWriteRollsBackReceiptsAndExistingRows() = runBlocking(Dispatchers.IO) {
        val dao = db.dao()
        dao.insertAccount(AccountEntity(name = "Original Wallet", type = AccountType.CASH_WALLET, openingBalancePaisa = 50_000L, colorHex = "#123"))
        val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
        val originalReceipt = File(receiptsDir, "original_receipt.jpg")
        val originalBytes = byteArrayOf(9, 8, 7, 6)
        originalReceipt.writeBytes(originalBytes)

        val pass = "RollbackPass".toCharArray()
        val badDataBytes = JSONObject().apply {
            put("app", "Hisaab Do Bhai")
            put("schemaVersion", 6)
            put("accounts", JSONArray().put(JSONObject().put("id", 5).put("name", "Temp").put("type", "CASH_WALLET")))
            put("categories", JSONArray())
            put("transactions", JSONArray().put(JSONObject().put("id", 10).put("type", "INVALID_ENUM_CRASH").put("amountPaisa", 100L)))
        }.toString().toByteArray(Charsets.UTF_8)
        val sha = MessageDigest.getInstance("SHA-256").digest(badDataBytes).joinToString("") { "%02x".format(it) }
        val manifestBytes = JSONObject().apply {
            put("formatVersion", 1)
            put("appVersionName", "6.0.0")
            put("dbSchemaVersion", 6)
            put("createdAtEpochMs", 1L)
            put("receiptCount", 1)
            put("dataSha256", sha)
        }.toString().toByteArray(Charsets.UTF_8)

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifestBytes)
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("data.json"))
            zos.write(badDataBytes)
            zos.closeEntry()
            zos.putNextEntry(ZipEntry("receipts/new_receipt.jpg"))
            zos.write(byteArrayOf(1, 2, 3))
            zos.closeEntry()
        }
        val archive = BackupCrypto.encrypt(baos.toByteArray(), pass)
        val result = BackupManager.restoreEncryptedBackup(context, archive, pass)

        assertTrue("Bad enum restore must fail cleanly", result.isFailure)
        val accounts = dao.getAllAccountsFlow().first()
        assertEquals(1, accounts.size)
        assertEquals("Original Wallet", accounts.first().name)
        assertTrue("Original receipt must be rolled back", originalReceipt.exists())
        assertArrayEquals(originalBytes, originalReceipt.readBytes())
        assertFalse(File(receiptsDir, "new_receipt.jpg").exists())
    }

    @Test
    fun repositoryJsonRestore_rejectsInvalidJsonWithoutWipingLiveDatabase() = runBlocking(Dispatchers.IO) {
        val dao = db.dao()
        dao.insertAccount(AccountEntity(name = "Untouched Wallet", type = AccountType.CASH_WALLET, openingBalancePaisa = 25_000L, colorHex = "#333"))
        val repo = HisaabRepository(context, dao)

        val invalidResult = repo.restoreDataFromJson("{\"accounts\":[]}")
        assertTrue(invalidResult.isFailure)
        assertEquals(1, dao.getAccountsCount())

        val validJson = repo.exportDataAsJsonFile().readText()
        dao.clearAllAccounts()
        assertEquals(0, dao.getAccountsCount())

        val restoreResult = repo.restoreDataFromJson(validJson)
        assertTrue(restoreResult.isSuccess)
        assertEquals(1, dao.getAccountsCount())
    }

    @Test
    fun verifyEncryptedBackup_andVerifyJson_produceAccurateDryRunReportWithoutMutatingDb() = runBlocking(Dispatchers.IO) {
        val dao = db.dao()
        dao.insertAccount(AccountEntity(name = "Live Wallet", type = AccountType.CASH_WALLET, openingBalancePaisa = 75_000L, colorHex = "#165B40"))
        val pass = "DryRunPass#26".toCharArray()
        val archive = BackupManager.createEncryptedBackup(context, pass)
        val rawJson = repoExportJson()

        // Mutate live DB to have 2 accounts before running dry-run verification
        dao.insertAccount(AccountEntity(name = "Second Live", type = AccountType.BANK, openingBalancePaisa = 10_000L, colorHex = "#2563EB"))
        assertEquals(2, dao.getAccountsCount())

        val encReportResult = BackupManager.verifyEncryptedBackup(context, archive, pass)
        assertTrue("Encrypted dry-run must succeed", encReportResult.isSuccess)
        val encReport = encReportResult.getOrThrow()
        assertTrue(encReport.isEncrypted)
        assertEquals(11, encReport.schemaVersion)
        assertEquals(1, encReport.tableCounts["accounts"])
        assertEquals(2, encReport.existingAccountsCount)
        assertTrue("Live DB must remain completely untouched after dry-run", dao.getAccountsCount() == 2)

        val jsonWithExtra = JSONObject(rawJson).apply {
            put("extraFutureField", "ignored")
            remove("mosques")
        }.toString()
        val jsonReportResult = BackupDryRunInspector.inspectJsonString(context, jsonWithExtra)
        assertTrue("JSON dry-run must succeed", jsonReportResult.isSuccess)
        val jsonReport = jsonReportResult.getOrThrow()
        assertFalse(jsonReport.isEncrypted)
        assertTrue("mosques" in jsonReport.missingOptionalTables)
        assertTrue("extraFutureField" in jsonReport.unexpectedTopLevelKeys)
        assertEquals(2, jsonReport.existingAccountsCount)
        assertEquals(2, dao.getAccountsCount())
    }

    @Test
    fun backupCrypto_emitsV2With600kRounds_andDecryptsLegacyV1Archives() {
        val pass = "CryptoCompat#2026".toCharArray()
        val payload = "{\"app\":\"Hisaab Do Bhai\",\"ok\":true}".toByteArray(Charsets.UTF_8)

        val v2Bytes = BackupCrypto.encrypt(payload, pass)
        val bb = java.nio.ByteBuffer.wrap(v2Bytes)
        val magic = ByteArray(4).also(bb::get)
        assertEquals("HSBK", String(magic, Charsets.US_ASCII))
        assertEquals(2.toByte(), bb.get())
        assertEquals(600_000, bb.int)
        assertArrayEquals(payload, BackupCrypto.decrypt(v2Bytes, pass))

        // Build a synthetic v1 (310,000 iterations) archive to verify backward compatibility
        val salt = ByteArray(16) { (it + 1).toByte() }
        val iv = ByteArray(12) { (it + 17).toByte() }
        val v1Header = java.nio.ByteBuffer.allocate(37)
            .put("HSBK".toByteArray(Charsets.US_ASCII))
            .put(1.toByte())
            .putInt(310_000)
            .put(salt)
            .put(iv)
            .array()
        val spec = javax.crypto.spec.PBEKeySpec(pass, salt, 310_000, 256)
        val rawKey = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            javax.crypto.Cipher.ENCRYPT_MODE,
            javax.crypto.spec.SecretKeySpec(rawKey, "AES"),
            javax.crypto.spec.GCMParameterSpec(128, iv)
        )
        cipher.updateAAD(v1Header)
        val v1Archive = v1Header + cipher.doFinal(payload)

        assertArrayEquals(payload, BackupCrypto.decrypt(v1Archive, pass))
    }

    private suspend fun repoExportJson(): String {
        return HisaabRepository(context, db.dao()).exportDataAsJsonFile().readText()
    }

    private fun rewriteZipManifestHash(zipBytes: ByteArray, fakeSha: String): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val content = zis.readBytes()
                    zos.putNextEntry(ZipEntry(entry.name))
                    if (entry.name == "manifest.json") {
                        val obj = JSONObject(String(content, Charsets.UTF_8))
                        obj.put("dataSha256", fakeSha)
                        zos.write(obj.toString().toByteArray(Charsets.UTF_8))
                    } else {
                        zos.write(content)
                    }
                    zos.closeEntry()
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return baos.toByteArray()
    }
}
