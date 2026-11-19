# Hisaab Do Bhai — Spec v5.1 — Part 6 of 8: Finance Hardening, Permissions, Manifest and Build

**Sections in this file:** §15 and 16 · **Use it for:** Phases 1, 5, 6, 7 and 9 · **Platform:** native Android (Kotlin, Jetpack Compose, Material 3, Room, WorkManager, Glance), 100 % offline · **Primary device:** Infinix 6.78" AMOLED 1080×2436 (20:9, centred punch-hole) · **Tablet:** future, so every layout is adaptive.

**Rules digest (full text: Part 1 §0 — these never change):** one phase per response; inspect the real repo before editing and use its real package; output COMPLETE files; never invent APIs (substitute the nearest stable one and note it in `brain.md`, keep the feature); no stubs, no dead buttons, no fake data; money is `Long` paisa; multi-record writes in one `withTransaction`; no INTERNET permission, no analytics/cloud/SMS/location; never destroy user data (no destructive migration); all text in `strings.xml`; build after every file group and never claim a build/test passed unless you saw it pass. Priority when rules conflict: correct accounting → preserve data → privacy → working features → accessibility → polish → extras.

**Where things live (section numbers are kept from the single-file spec, so cross-references like "§12.6" point to the file below):**

| Part | File | Sections | Used in phase |
|---|---|---|---|
| 1 | `Part_1_Rules_Diagnosis_Decisions.md` | §0–4 rules, state, diagnosis, decisions, devices | 0 |
| 2 | `Part_2_Design_System_Components.md` | §5–6 design tokens, components, motion | 2 |
| 3 | `Part_3_Navigation_Screens_Performance.md` | §7–11 navigation, screens, icons, performance, accessibility | 2, 4, 5, 8 |
| 4 | `Part_4_Namaz_Module.md` | §12 prayer times + mosques | 3 |
| 5 | `Part_5_Widgets_and_Data_Layer.md` | §13–14 widgets, database v6 | 1, 6 |
| 6 | `Part_6_Finance_Hardening_and_Build.md` | §15–16 finance fixes, manifest, build | 1, 5, 6, 7, 9 |
| 7 | `Part_7_Improvement_Pack.md` | §21 new features | 10a, 10b |
| 8 | `Part_8_Tests_Phases_Prompts.md` | §17–20, appendices | every gate |

**Paste this into Google AI Studio for this part** (after the one-time master prompt in Part 8 §19.1):
```
Read Part_6_Finance_Hardening_and_Build.md (attached/in the project) completely. Read Part 6. Phase 1: 15.1 invariant tests. Phase 5: 15.2 dues + 15.11 shortcuts. Phase 6: 15.3 reminders. Phase 7: 15.4 to 15.9. Phase 9: section 16.4/16.5. Section 15.10 only if everything else is green. Follow the rules digest at its top. Work one phase per response, finish it fully (compiles, tests pass, brain.md updated) before stopping, and quote real command output. If you run out of room, stop at a file boundary and tell me to say "continue Phase N".
```

---

## 15. Finance Correctness and Hardening (things that "look done" but must be proven)

`Up_Until_Now.md` lists many finance features as present. This section turns each into **verify → fix → test**. Use `docs/QA_DEFECTS.md` to log findings. If a feature is already correct, say so with the test that proves it.

### 15.1 Accounting rules and invariants (carried from v4, binding)
**D-07 (reversal over deletion).** A financial record that already affected another record (a settlement, a Kameti payment, a charity payment, a transfer, a Need→Expense conversion) is **never hard-deleted**; it is voided/reversed, leaving an audit row. A plain unlinked income/expense may be "deleted" by the user, implemented as a void (`voidedAtEpochMs`) so balances and the audit log stay consistent, with an **Undo** snackbar for 10 s.

Transaction classes (verify the app's existing type names map onto these; add a mapping table in `core/accounting/TransactionTypeRules.kt` and generate every SQL `IN (…)` list from it so Kotlin and SQL can never disagree):

| Class | Account effect | Counts as income/expense? |
|---|---|---|
| Income | + | Income |
| Expense (incl. Need purchase, charity payment) | − | Expense |
| Transfer out / in (shared `transferId`) | − / + | **Neither** |
| Karz money out (I gave) / in (I took) | − / + | **Neither** |
| Karz repayment out / collection in | − / + | **Neither** |
| Kameti contribution / payout | − / + | **Neither** (shown on a separate "Committee" line, D-12) |
| Adjustment up / down (Reconcile) | + / − | **Neither** |
| Reversal | opposite of the reversed row | same class, negated |

Invariants — each needs a JVM/Robolectric test using a real in-memory Room database (§17):
1. **I-1** Σ account balances = Σ opening balances + Σ non-voided signed effects.
2. **I-2** A transfer changes two accounts by equal and opposite amounts, changes income/expense totals by 0, and both rows are written in one transaction (inject a failure on the second insert → neither row exists).
3. **I-3** Debt outstanding = principal − Σ settlements ≥ 0; over-payment is rejected unless recorded as an explicit labelled adjustment.
4. **I-4** Creating/settling/reversing an **item or non-cash** Karz (kinds `ITEM_ON_CREDIT`, `NON_CASH_VALUE`) changes **no** account balance.
5. **I-5** A **money** Karz changes an account **once**, and only if the user confirmed "money actually moved through one of my accounts".
6. **I-6** A recurring occurrence / installment / Kameti contribution produces at most one active transaction (double tap and replay are idempotent via unique constraints + the ViewModel `isSaving` guard).
7. **I-7** Reversing a record restores every dependent total exactly.
8. **I-8** Committee flows never appear in Income/Expense totals by default.
9. **I-9** No partial write: every multi-row operation is one `withTransaction`.

**Home/summary labels (fixes the "ambiguous Remaining Balance" problem):** *Current balance* = Σ account balances in scope; *Available after reserved money* = Current balance − Σ active `reserved_amounts`; *Net cash flow (this month)* = income − expenses (neutral classes excluded). Remove any card still called "Remaining Balance" or relabel it with one of these (add a one-line "How is this calculated?" bottom sheet showing the formula and inputs).

### 15.2 Dues model and the Dues Calendar (new — the app has none yet)
All "upcoming / overdue" surfaces (Home Upcoming card, Dues Calendar, Dues widget, daily reminder) read **one** repository.

```kotlin
// core/dues/DueModels.kt
enum class DueKind { KARZ_YOU_OWE, KARZ_OWES_YOU, BILL, KAMETI_CONTRIBUTION, KAMETI_PAYOUT, REMINDER }
enum class DueStatus { PENDING, OVERDUE }

data class DueItem(
    val kind: DueKind,
    val sourceId: Long,            // id of the debt / installment / occurrence / contribution / payout / reminder
    val sourceType: String,        // "DEBT", "KARZ_INSTALLMENT", "RECURRING_OCCURRENCE", "KAMETI_CONTRIBUTION", "KAMETI_PAYOUT", "USER_REMINDER"
    val title: String,
    val subtitle: String?,         // e.g. "Installment 3 of 6"
    val dateEpochDay: Long,
    val amountPaisa: Long?,        // null for item/non-cash Karz and reminders
    val status: DueStatus
)
```
`DueRepository.observeRange(fromDay, toDay): Flow<List<DueItem>>` and `upcomingOnce(fromDay, toDay, includeOverdue, limit)` merge these sources (each query narrow, merged with `combine` in Kotlin, **not** one giant SQL union):
* Open **debts** with a due date (skip a debt that has its own installments — list the installments instead). Direction decides `KARZ_YOU_OWE`/`KARZ_OWES_YOU`; amount = outstanding for MONEY kind, `null` for item/non-cash kinds.
* **Karz installments** with `paid < scheduled` and status scheduled/partial: amount = scheduled − paid.
* **Recurring occurrences** with status pending (materialised ≤ today + 35 days; unique `(ruleId, dateEpochDay)`; catch-up capped at 36 per rule per run).
* **Kameti** contributions not fully paid, and the expected payout while not received.
* **User reminders** not done.
`status = OVERDUE` when `dateEpochDay < today` (local date). Dates are `LocalDate`/epoch-day, never UTC instants.

**Dues Calendar screen** (`Plans → Dues calendar`, route `dues`): month grid (swipe or arrows), today outlined **and** labelled; each day cell shows up to 3 **shapes** (not colours alone): ▲ you owe, ▼ owes you, ■ bill, ◆ Kameti, ● reminder — drawn with `Canvas`; cell `contentDescription` like "Tuesday 28 October, 2 items: 1 bill, 1 Kameti payment". Tapping a day opens a bottom sheet agenda; each item has visible actions: **Record payment** (opens the existing confirm sheet for that source — never records silently), **Remind via WhatsApp** (Karz receivables, share intent with editable preview), **Skip this occurrence** (confirm; affects only that occurrence), **Open**. An **Overdue** section sits above the grid. Expanded width: calendar left, agenda right.

### 15.3 Finance reminders (the missing delivery layer)
`user_reminder` and "pending recurring notice" exist but nothing can notify. Build:
* Setting **"Daily dues reminder"** (default OFF) with a time picker (default 09:00 local) in Settings → Reminders. Turning it on requests `POST_NOTIFICATIONS` (API 33+) with the same denial handling as §12.8.
* `FinanceReminderWorker` (`OneTimeWorkRequest`, enqueued for the **next** occurrence of the chosen time; on completion it enqueues the next one; also enqueued at app start, after the setting changes, and by the system-event receiver after boot/time change). It reads `DueRepository.upcomingOnce(today, today, includeOverdue = true)`.
* Notification on channel `finance_reminders`: public (lock-screen) text is generic — **"You have N items due today"**; the full text with titles/amounts is only in the *private* version (`setVisibility(VISIBILITY_PRIVATE)` + `setPublicVersion(generic)`), and only if "Show details in reminders" (default OFF) is on. No notification when N = 0.
* Tapping opens `hisaab://dues` through the lock gate. The notification **never** records or settles anything; it offers no action buttons that change money.

### 15.4 Zakat & Charity corrections
* Rename "Live Nisab Calculator" → **"Nisab & Zakat estimate"**. Remove the word "automatically" from any asset description.
* The wizard (full-screen route): **1 Method** (Silver default / Gold; weight in grams prefilled 612.36 / 87.48, editable; rate per gram typed by the user with the date entered; label "User-entered rate"), **2 Assets** (checklist: each account balance as its own line, "Karz owed to you — money only" **unchecked by default** with helper "Only include what you expect to collect", manual lines for gold/silver/stock/other; item/non-cash Karz never listed), **3 Deductions** (each money Karz you owe individually selectable, default unchecked; manual lines), **4 Result** (every included/excluded line, eligible wealth, Nisab threshold, "Nisab reached: Yes/No" in text, Zakat payable = 2.5 %, a **"I have verified hawl (one lunar year)"** checkbox that is stored but never inferred).
* Result notice (always shown): *"This is an estimate based on the method and values you selected. Please verify the calculation with a trusted qualified scholar or adviser for your circumstances."*
* Saving writes an **immutable** `zakat_calculation` row (values, rates, weights, the full list of included/excluded lines as JSON). Editing today's rate never changes saved history ("Duplicate as new" instead).
* Arithmetic: `Long` paisa only. Reference (weights in **milligrams**, rate in paisa per gram, half-up rounding):
```kotlin
object NisabCalculator {
    const val DEFAULT_GOLD_NISAB_MG = 87_480L
    const val DEFAULT_SILVER_NISAB_MG = 612_360L
    fun nisabThresholdPaisa(weightMg: Long, ratePerGramPaisa: Long): Long {
        require(weightMg > 0 && ratePerGramPaisa > 0)
        return (Math.multiplyExact(weightMg, ratePerGramPaisa) + 500L) / 1000L
    }
    fun zakatPayablePaisa(eligibleWealthPaisa: Long): Long { require(eligibleWealthPaisa >= 0); return (eligibleWealthPaisa + 20L) / 40L }   // 2.5% = 1/40, half-up
}
```
  Tests: `eligible=100 → 3`, `19 → 0`, `20 → 1`; overflow throws `ArithmeticException` and the UI shows an inline validation message (no crash).
* **Charity:** a *planned* charity entry changes no balance; **Mark paid** (confirm sheet: amount, account, date) creates one expense transaction linked to the record; a Zakat payment linked to a calculation shows "Paid ₨X of ₨Y".

### 15.5 Karz, Kameti, Needs, Recurring — verification checklist (each → test)
* Karz kinds `MONEY / ITEM_ON_CREDIT / NON_CASH_VALUE`: only MONEY can be linked to an account; the UI for the other two shows **no account picker**; estimated value is labelled "Reference only — does not change your balance".
* "Mark fully settled" shows the remaining amount, requires confirmation, and records that remaining amount as a real settlement (never a zero-amount shortcut).
* Installments: amounts sum **exactly** to the principal (distribute remainder paisa to the first N parts); monthly dates computed from the anchor (`anchor.plusMonths(i)`, so 31 Jan → 28/29 Feb → 31 Mar); preview table shown **before** saving; early settlement cancels future scheduled parts after confirmation; reschedule keeps an audit row.
```kotlin
object InstallmentSplitter {
    fun split(principalPaisa: Long, count: Int): List<Long> {
        require(principalPaisa >= 0 && count in 1..600)
        val base = principalPaisa / count; val extra = (principalPaisa % count).toInt()
        return List(count) { i -> if (i < extra) base + 1 else base }
    }
}
```
* Kameti: contribution and payout are confirm-first, linked to one transaction; payout is **not** income (D-12) and the sheet says so; "Recorded" and "Expected" are labelled separately.
* Needs: **Buy** → confirm sheet → one transaction + `fulfilled` flag in one `withTransaction`; undo path = reverse the transaction and un-fulfil the need.
* Recurring: occurrences are suggestions; **Record payment**, **Skip this occurrence**, **Remind me later** only; no auto-post anywhere (grep the workers/receivers to prove it).
* Reserved money: reduces only the "Available after reserved money" figure, never an account balance.

### 15.6 Backup, export, restore (audit, then fix to this spec)
`Up_Until_Now.md` says the backup is "encrypted/validated JSON". Verify what that really means; then make it true to the following or relabel it honestly.
* **Format `.hisaab`:** `magic "HSBK"(4) | version(1)=1 | iterations(4, big-endian, ≥ 310 000) | salt(16) | iv(12) | AES-256-GCM( zip(manifest.json, data.json, receipts/<file>…) )` with the 37 header bytes as **AAD**. `manifest.json`: formatVersion, appVersionName, dbSchemaVersion, createdAtEpochMs, per-table row counts, receipt count, SHA-256 of `data.json`. **Settings and the mosque tables are included** (they are configuration, not secrets).
```kotlin
object BackupCrypto {
    private const val MAGIC = "HSBK"; private const val VERSION: Byte = 1; private const val ITER = 310_000
    class BackupException(msg: String) : Exception(msg)

    fun encrypt(plain: ByteArray, passphrase: CharArray): ByteArray {
        val rnd = java.security.SecureRandom()
        val salt = ByteArray(16).also(rnd::nextBytes); val iv = ByteArray(12).also(rnd::nextBytes)
        val header = java.nio.ByteBuffer.allocate(37).put(MAGIC.toByteArray(Charsets.US_ASCII)).put(VERSION).putInt(ITER).put(salt).put(iv).array()
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, key(passphrase, salt, ITER), javax.crypto.spec.GCMParameterSpec(128, iv))
        cipher.updateAAD(header)
        return header + cipher.doFinal(plain)
    }

    fun decrypt(file: ByteArray, passphrase: CharArray): ByteArray {
        if (file.size < 37 + 16) throw BackupException("File too small")
        val bb = java.nio.ByteBuffer.wrap(file)
        val magic = ByteArray(4).also(bb::get)
        if (String(magic, Charsets.US_ASCII) != MAGIC) throw BackupException("Not a Hisaab backup")
        if (bb.get() != VERSION) throw BackupException("Unsupported backup version")
        val iter = bb.int; if (iter !in 100_000..5_000_000) throw BackupException("Bad header")
        val salt = ByteArray(16).also(bb::get); val iv = ByteArray(12).also(bb::get)
        val header = file.copyOfRange(0, 37)
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(javax.crypto.Cipher.DECRYPT_MODE, key(passphrase, salt, iter), javax.crypto.spec.GCMParameterSpec(128, iv))
        cipher.updateAAD(header)
        return try { cipher.doFinal(file, 37, file.size - 37) } catch (e: java.security.GeneralSecurityException) { throw BackupException("Wrong passphrase or damaged file") }
    }

    private fun key(pass: CharArray, salt: ByteArray, iter: Int): javax.crypto.SecretKey {
        val spec = javax.crypto.spec.PBEKeySpec(pass, salt, iter, 256)
        val raw = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return javax.crypto.spec.SecretKeySpec(raw, "AES")
    }
}
```
  (`PBKDF2WithHmacSHA256` needs API 26+; if `minSdk` is lower, raise it or document the fallback in `brain.md`. Never log passphrases or bytes.)
* **Manual backup:** passphrase + confirmation → `ActivityResultContracts.CreateDocument` → write on `Dispatchers.IO` → **verify** by re-reading, decrypting and checking the manifest hash → only then show "Backup verified (N records)". A plain-JSON export, if kept, is labelled **"Unencrypted"** and needs an explicit confirmation.
* **Restore:** pick file → passphrase → decrypt to a cache temp file → validate magic/version/GCM tag/manifest/hash/schema (reject newer schema) → **preview** (record counts vs current, backup date) → second confirmation listing what will be replaced → automatic pre-restore safety copy → replace inside **one Room transaction** (clear in FK-safe order, insert, restore receipts to temp names then rename, `PRAGMA foreign_key_check`) → success shown only after commit + re-counting. "Merge" is not offered unless fully implemented and tested.
* **Scheduled backups** (optional, later phase): only if time allows after everything else is green — `OpenDocumentTree` + `takePersistableUriPermission`, `WorkManager`, Keystore-wrapped derived key, retention of the last N app-named files only. If not implemented, **do not show the setting.**
* Auto Backup: `android:allowBackup="false"` (§16.2) and say so in Settings → Privacy.
* Tests (real temp DB): round trip equality of all account balances; wrong passphrase; one flipped byte (GCM fails); truncated file; newer schema; missing receipt.

### 15.7 Receipts
Store **relative file names** under `filesDir/receipts/` (UUID names), never absolute paths. One-time `ReceiptPathMigrator` (runs after the first frame, idempotent): for each `receipt_attachments` row whose stored value is an absolute path inside `filesDir/receipts`, rewrite it to the file name; if the file is missing mark the row "missing" (keep the row; UI shows "Receipt file missing"). Downscale new images to ≤ 1600 px on the long edge, JPEG ≈ 85, strip EXIF location. Delete the file only after the DB reference is removed and committed. Receipts are included in backups and excluded from system backup.

### 15.8 Database self-check & repair
Checks (read-only first): Σ balances invariant; transfers with a missing counterpart; settlements without a debt; installments whose scheduled amounts don't sum to the principal; duplicate occurrences; negative amounts where not allowed; receipts pointing to missing files; mosque/jamaat rows with out-of-range minutes. The screen shows results as a list with counts. **Repair** is only offered per finding, shows a **preview of exactly what will change**, requires confirmation, runs in one transaction, writes an `audit_log` row, and **never silently deletes money records** (it may create a labelled adjustment or mark a row for review instead).

### 15.9 CSV export safety
Verify the existing exporter: UTF-8 **with BOM** (Excel + Urdu), ISO dates `yyyy-MM-dd`, amounts as plain decimals with a separate `currency` column, correct escaping, and formula-injection protection for text cells (prefix `'` when the first character is `= + - @ \t \r`; never apply to numeric columns):
```kotlin
object CsvWriter {
    private val formulaStarts = setOf('=', '+', '-', '@', '\t', '\r')
    fun safeText(v: String): String { val s = v.replace("\u0000", ""); return if (s.isNotEmpty() && s[0] in formulaStarts) "'$s" else s }
    fun escape(f: String) = if (f.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + f.replace("\"", "\"\"") + "\"" else f
    fun amount(paisa: Long): String { val neg = paisa < 0; val a = if (neg) -paisa else paisa; return (if (neg) "-" else "") + "${a / 100}." + (a % 100).toString().padStart(2, '0') }
}
```
Success is shown only after the stream closes without exception.

### 15.10 Optional: Import bank message (paste / share only) — do **last**
Only after Phase 8 is green. Entry: "Import bank message" (paste field) and an `ACTION_SEND text/plain` filter. No SMS/notification-listener permission. A pure-Kotlin `BankMessageParser` extracts amount, direction keyword (debited/credited/paid/received), date/time, last-4 and merchant guess with per-field confidence (`FOUND/GUESSED/UNKNOWN`); the user edits and confirms; duplicate fingerprint = SHA-256 of normalised (amount, direction, last4, date-to-minute, merchant) checked against `import_fingerprint`. Tests use **synthetic** messages only. If time runs out, omit the feature entirely.

### 15.11 Quick launcher shortcuts (dynamic, no Quick-Settings tile)
At app start (after the first frame) publish up to 4 dynamic shortcuts with `ShortcutManagerCompat.setDynamicShortcuts`: **Add expense** (`hisaab://add/expense`), **Add income**, **Add Karz**, **Namaz times** (`hisaab://prayer`, icon `ic_mosque`). Each intent is `Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW).setData(uri)` — same pending-deep-link path, so the lock gate always runs first. The Quick Settings tile from v4 is **dropped** (it cannot be made lock-safe without extra platform work).


---

## 16. Permissions, Manifest, Build

### 16.1 Permission policy
| Permission | Why | When |
|---|---|---|
| `USE_BIOMETRIC` (+ `BIOMETRIC` if already declared) | App lock | existing |
| `POST_NOTIFICATIONS` | Prayer + dues reminders | requested **only** when the owner turns a reminder on (API 33+) |
| `RECEIVE_BOOT_COMPLETED` | Rebuild alarms after reboot | declared; harmless |
| `SCHEDULE_EXACT_ALARM` | Optional "Exact reminders" | declared; the owner must grant it in system settings; app works without it |
| *Added automatically by WorkManager:* `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE` | background work | normal permissions that cannot reach the internet; list them in Settings → About → Permissions |

**Forbidden (the build must fail if present):** `INTERNET`, `READ_SMS`, `RECEIVE_SMS`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `READ_CONTACTS`, `CAMERA`, `USE_EXACT_ALARM`, notification-listener access.

### 16.2 Manifest skeleton (merge into the existing manifest; keep what is already correct)
```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.USE_BIOMETRIC" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
    <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />

    <!-- android:name below = the Application class that creates the notification channels (cheap) -->
    <application
        android:name=".HisaabApp"
        android:allowBackup="false"
        android:supportsRtl="true"
        android:enableOnBackInvokedCallback="true"
        android:icon="@mipmap/ic_launcher" android:roundIcon="@mipmap/ic_launcher_round"
        android:theme="@style/Theme.Hisaab.Starting">

        <activity android:name=".MainActivity" android:exported="true" android:windowSoftInputMode="adjustResize"
                  android:launchMode="singleTask" android:configChanges="orientation|screenSize|smallestScreenSize|screenLayout|keyboardHidden|uiMode">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
            <!-- hisaab:// links are opened ONLY by our own explicit intents (widgets, notifications, shortcuts), so no BROWSABLE category: web pages cannot trigger them -->
            <intent-filter>
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <data android:scheme="hisaab" />
            </intent-filter>
        </activity>

        <receiver android:name=".core.prayer.android.PrayerAlarmReceiver" android:exported="false" />
        <receiver android:name=".core.prayer.android.SystemEventReceiver" android:exported="true">   <!-- protected system broadcasts only; it just enqueues a worker -->
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
                <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
                <action android:name="android.intent.action.TIMEZONE_CHANGED" />
                <action android:name="android.intent.action.TIME_SET" />
            </intent-filter>
        </receiver>

        <!-- five widget receivers: see §13.4 -->
    </application>
</manifest>
```
Notes: `configChanges` lets Compose handle rotation/fold/resize without recreating the Activity (state is still saved with `rememberSaveable`); keep the existing `FileProvider` entry if the Karz slip/PDF share needs it, with paths limited to `cacheDir/shared/`; if the app already has a `tools:node="remove"` or `FLAG_SECURE` setup, keep it. Add `Theme.Hisaab.Starting` (parent `Theme.SplashScreen`, §9.3).

### 16.3 Gradle additions (names only — use the project's catalog/BOM versions; for anything new pick the newest stable that matches the project's Kotlin/Compose versions and record it in `brain.md`)
`androidx.core:core-splashscreen`, `androidx.glance:glance-appwidget`, `androidx.work:work-runtime-ktx`, `androidx.room:room-ktx` (+ `room-testing` for migrations), `androidx.compose.material:material-icons-extended`, `androidx.lifecycle:lifecycle-runtime-compose`, `androidx.activity:activity-compose`, `androidx.compose.material3:material3-window-size-class` (optional, §5.5), `androidx.biometric:biometric` (existing). If `minSdk < 26`, enable core library desugaring (`coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:<2.x>")`) because `java.time` and `HijrahDate` are used — or raise `minSdk` to 26 and say so.

### 16.4 Merged-manifest check (run after **every** dependency change and in Phase 9)
Add this to `app/build.gradle.kts`; it fails the build if a forbidden permission sneaks in through a library:
```kotlin
tasks.register("verifyManifestPermissions") {
    dependsOn("processDebugMainManifest")
    doLast {
        val manifests = fileTree(layout.buildDirectory.get().asFile) { include("**/merged_manifest*/**/AndroidManifest.xml") }.files
        require(manifests.isNotEmpty()) { "No merged manifest found — check the AGP output path" }
        val forbidden = listOf("android.permission.INTERNET", "android.permission.READ_SMS", "android.permission.RECEIVE_SMS",
            "android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE", "android.permission.MANAGE_EXTERNAL_STORAGE",
            "android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION", "android.permission.CAMERA", "android.permission.USE_EXACT_ALARM")
        manifests.forEach { f ->
            val text = f.readText()
            forbidden.filter { text.contains(it) }.also { hits -> require(hits.isEmpty()) { "Forbidden permission in ${f.name}: $hits" } }
        }
    }
}
```
Run `./gradlew :app:verifyManifestPermissions` and paste the real result into `brain.md`.

### 16.5 R8 / release
`isMinifyEnabled = true`, `isShrinkResources = true`. Room, WorkManager and Glance ship their own consumer rules; if the release build crashes on a widget, worker or receiver, add a precise `-keep` rule for that class and record why. Run `:app:assembleRelease` once in Phase 9 and launch it before declaring done (if it cannot be launched in your environment, say so).


---

**End of Part 6.** Next: Part 7 — but only after this part's phase gate in Part 8 §18 is true (Phases 1, 5, 6, 7, 9).
