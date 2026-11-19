# Hisaab Do Bhai — Spec v5.1 — Part 1 of 8: Rules, Diagnosis, Decisions and Devices

**Sections in this file:** §0 to 4 · **Use it for:** Phase 0 (audit) and the rules for every phase · **Platform:** native Android (Kotlin, Jetpack Compose, Material 3, Room, WorkManager, Glance), 100 % offline · **Primary device:** Infinix 6.78" AMOLED 1080×2436 (20:9, centred punch-hole) · **Tablet:** future, so every layout is adaptive.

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
Read Part_1_Rules_Diagnosis_Decisions.md (attached/in the project) completely. Read Part 1 completely. Then do Phase 0 only: audit the repository, run the defect searches of section 2.1, create docs/QA_DEFECTS.md and the audit table in brain.md, build once to record the baseline. Do not change application code. Follow the rules digest at its top. Work one phase per response, finish it fully (compiles, tests pass, brain.md updated) before stopping, and quote real command output. If you run out of room, stop at a file boundary and tell me to say "continue Phase N".
```

---

## 0. Rules for the Implementing Model (read twice)

You are a capable but token-limited model. Follow these rules exactly; they exist to stop drift, hallucinated APIs, and half-finished features.

1. **Work in phases (§18). One phase per response.** Finish it fully (code compiles, tests pass) before starting the next. At the end of each phase write a short status to `brain.md`.
2. **Inspect before you edit.** Open the real files before changing them. The package is whatever `MainActivity.kt` declares; `Up_Until_Now.md` shows `com.example`. In this document paths use `app/src/main/java/com/example/...`. **If the real package differs, use the real one everywhere.**
3. **Output complete files, not fragments**, for every file you create or substantially change. Keep each file under ~400 lines; split otherwise.
4. **Do not invent APIs.** If a class/function in this spec does not resolve with the project's dependency versions, use the nearest *stable* alternative, record it in `brain.md` under "API substitutions", and **keep the feature**. Never delete a feature to fix a compile error.
5. **Never leave stubs.** No `TODO()`, no empty `onClick = {}`, no functions that return fake data, no screens that only show static text. A control either works end-to-end, is disabled with a visible reason, or does not exist.
6. **No fake data.** No seeded transactions, accounts, mosques, needs, or demo widgets content. Exceptions that are *configuration*, not data: the built-in city list (§12.3) and default settings rows.
7. **Never destroy user data.** No `fallbackToDestructiveMigration*`, no dropping tables, no renaming existing tables or columns, no `clearAllTables()` outside the confirmed "Delete all data" and "Restore" flows.
8. **Money is `Long` paisa. Never `Float/Double` for stored or aggregated money.** `Double` is allowed only for (a) prayer-time astronomy, (b) animation progress fractions, (c) chart geometry. A money value shown during a count-up animation must be exact on the final frame.
9. **Every multi-record financial write is one Room transaction** (`withTransaction`). The UI never touches two DAOs for one business action.
10. **Offline guarantee.** No `INTERNET` permission, no network libraries, no remote fonts/images/Lottie, no analytics/crash-upload SDKs. After any dependency change run the merged-manifest check (§16.4).
11. **Build after every file group.** Run the real Gradle tasks (discover with `./gradlew tasks`; usually `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug`). Quote real output summaries in `brain.md`. If you cannot run Gradle, say so and give the owner the exact commands. **Never claim a build/test passed unless you saw it pass.**
12. **Git:** inspect `git status` first; never overwrite uncommitted work; commit after each green phase with a descriptive message. Never commit keystores, backups, or personal data.
13. **Strings:** all user-facing text goes in `res/values/strings.xml`. Prayer names show **English + Urdu together** (§12.5) via string resources.
14. **If two instructions conflict,** priority is: correct accounting → preserve user data → privacy/security → working features → accessibility → visual polish → optional extras.
15. **Common compile pitfalls (check before you ask for help):** `collectAsStateWithLifecycle` needs `androidx.lifecycle:lifecycle-runtime-compose`; Glance uses `GlanceModifier`, `androidx.glance.*` composables (not Compose UI ones); Room `@Query` returning `Flow` must not be `suspend`; enum columns need `TypeConverter`s or store `String`; KSP vs kapt — use whichever the project already uses; `@OptIn(ExperimentalMaterial3Api::class)` for sheets/time pickers; `Modifier.animateItem()` exists in newer LazyColumn, older versions use `animateItemPlacement()` — pick what compiles.


---

## 1. Current State Snapshot (facts from `Up_Until_Now.md` — treat as the baseline to verify, not as gospel)

| Area | What the report says exists |
|---|---|
| DB | Room **v5**, `hisaab_database.db`, `MIGRATION_4_5`, 20 tables: `accounts, categories, transactions, category_budget, needs, receipt_attachments, recurring_rules, recurring_occurrences, reserved_amounts, debts, debt_events, karz_installment, kameti, kameti_contribution, kameti_payout, charity_record, zakat_calculation, audit_log, user_reminder, import_fingerprint` |
| Layers | `core/{accounting,export,money,zakat}`, `data/{database,model,repository}`, `domain/`, `ui/{charts,components,karz,navigation,screens,security,theme,viewmodel}` — **one** `HisaabDao`, **one** `HisaabRepository`, **one** `HisaabViewModel` |
| Screens | 10 top-level screens: Home, transactions/ledger, Karz, Kameti, Zakat & Charity, "What I Need", Settings, plus others |
| UI | "Clay" theme: canvas `#FEFDFB`, hairline borders `#D1CDC7`, ink `#1B1A18`, lime accent `#EEF773`/`#CBD810`; root content capped with `.widthIn(max = 840.dp)`; 15+ dialogs |
| Security | `BiometricPrompt` + PIN, KeyStore; manifest declares only `BIOMETRIC`/`USE_BIOMETRIC` |
| Money | Integer paisa, `Money` class, `PkrFormatter` |
| Karz | Directions GAVE/TOOK; kinds Money / Items on credit / Non-cash value; installments 2–120; repayments/advances/write-offs through `debt_events`; bilingual slip generator |
| Kameti, Zakat, Charity, Needs, Reserved money, Budgets, Reconcile, CSV + JSON backup, self-check | All reported present |
| Health | Build + unit tests reported green; Robolectric JVM tests |

**Not present (must be built in this version):** prayer times / mosques, home-screen widgets, onboarding, diagnostics screen, real notification scheduling, true adaptive navigation (rail / two-pane), dark & AMOLED themes, motion system, performance work.


---

## 2. Why the App "Doesn't Look or Work Right" — Diagnosis and Mandatory Defect Sweep

The owner reports the built app does not look or work as intended. The exact broken screens are not listed, so treat the table below as **evidence-based hypotheses**. For each, the implementing model must verify in code, fix it, and note the result in `docs/QA_DEFECTS.md`. **If the owner later provides screenshots or specific complaints, they override this table.**

| # | Hypothesis | Evidence in the report | Required fix |
|---|---|---|---|
| H1 | The look is flat/clinical, not "clay": near-white canvas, hairline borders on everything, lime accent that is unreadable as text on white | `#FEFDFB` canvas, `1.dp` hairlines "on every card, chip, dialog, input", lime `#EEF773` | Replace with the **Clay Noor** palette and layered surfaces (§5). Lime is retired. |
| H2 | Not truly responsive: a phone layout centered with `.widthIn(max=840.dp)` leaves a narrow strip on a tablet; per-screen `BoxWithConstraints` gives inconsistent spacing | Root scaffold description | Real adaptive navigation + panes + one spacing system (§7). |
| H3 | Everything funnels through one ViewModel/Repository/DAO → any table change recomputes every card, causing jank, stale/glitchy state, hard-to-reason bugs | Architecture section | Split into per-screen ViewModels and focused repositories/DAOs with narrow flows (§10). |
| H4 | Forms live in 15+ **dialogs**; on a tall 20:9 phone this is poor reach, keyboard overlap, clipped content at large font | "15+ interactive dialogs" | Convert entry forms to **bottom sheets/full-screen routes** with `imePadding()` (§8.1). |
| H5 | **Reminders cannot fire**: `user_reminder` table and a "pending recurring notice" exist, but the manifest has no `POST_NOTIFICATIONS`, no receiver, no scheduler | "Strictly least-privilege manifest (BIOMETRIC…)" | Build a real notification + scheduling layer (§12.8, §16). Verify before claiming. |
| H6 | Misleading labels: "Live Nisab Calculator", "Automatically pools" assets | Zakat section | Rename and make every line user-selectable (§15.4). |
| H7 | Backup says "encrypted/validated JSON" and "duplicate-detection fingerprints"; encryption/restore semantics unverified | Settings section | Audit; implement the real spec (§15.6) or relabel honestly. |
| H8 | Receipts stored as "local image file paths" — absolute paths break after restore/reinstall | `receipt_attachments` | Store relative file names under `filesDir/receipts/` (§15.7). |
| H9 | "Database Self-Check & **Repair**" may silently alter data | Settings section | Repair must be preview + confirm + audit-logged; never silent deletes (§15.8). |
| H10 | No dark theme, so on an AMOLED screen the app is a bright white slab | Only one light palette described | Light + Dark + **AMOLED black** (§5). |
| H11 | Home screen is a long stack of 8+ equal-weight cards → no hierarchy | Home section | Redesign hierarchy (§8.2). |
| H12 | No motion system mentioned → feels static | Not mentioned | Motion layer (§6) with reduced-motion support. |
| H13 | `com.example` is a placeholder `applicationId` | Source tree | Decision D-04 (keep for data safety now; change before any store release). |
| H14 | Test count claims are meaningless ("23 up-to-date"); coverage of accounting rules unknown | Health section | Write the invariant tests in §17 and report real numbers. |

### 2.1 Mandatory defect sweep (run these searches first and fix every hit)

Create `docs/QA_DEFECTS.md` with a table `file:line — defect — fix — status`. Search the code for:

* `onClick = {}` / `onClick = { }` / `TODO` / `FIXME` / `"Coming soon"` — dead controls.
* `Color(0x` outside `ui/theme/` — hard-coded colors.
* `.height(` or `.size(` on containers that hold text — clipping at large font scale.
* `AlertDialog(` / `Dialog(` used for data-entry forms — convert (§8.1).
* `collectAsState()` (non-lifecycle) on Flows — change to `collectAsStateWithLifecycle()`.
* `fallbackToDestructiveMigration` — must not exist.
* `Double`/`Float`/`toDouble()`/`toFloat()` on any money path — replace with `Long` math.
* `Dispatchers.Main` DB/file/crypto work; `runBlocking` anywhere.
* `LazyColumn`/`LazyRow` items without `key = { it.id }`.
* `Log.` calls that print amounts, names, notes, PINs, paths.
* Screens with no empty state, no error state, or no loading state.
* Operations that insert/update two tables without `withTransaction`.
* Buttons that stay enabled while a save is running (double-tap duplicates).
* State not preserved across rotation / process death (`rememberSaveable` / `SavedStateHandle`).
* Text fields not wrapped with `imePadding()` / not scrolled into view.
* Screens that ignore `WindowInsets` (content under status bar, camera cut-out, gesture bar).

### 2.2 Gap analysis — what the previous spec (v4) and the built app were still missing, and where v5 fixes it

| Gap found | Why it matters | Fixed in |
|---|---|---|
| No dark / AMOLED theme; one flat, hairline-bordered light look | Bright slab on an AMOLED phone; "doesn't look right" | §5, §6 |
| Forms in dialogs; no adaptive navigation or panes; width capped at 840 dp | Poor reach on a tall phone; narrow strip on a tablet | §7, §8.1 |
| Single ViewModel/Repository/DAO | Everything recomputes; jank and fragile state | §10.1 |
| Reminder tables exist but **nothing can notify** (no permission, receiver or scheduler) | Reminders silently never fire | §12.8, §15.3 |
| Dues calendar / "upcoming" model did not exist | Home "Upcoming", calendar and widget have no data source | §15.2 |
| No onboarding, no diagnostics screen | New install is empty and unexplained; problems can't be reported without exposing data | §8.9, §8.11 |
| Deep links, shortcuts and notifications could bypass the lock | Privacy hole | §7.3, §15.11 |
| Misleading labels ("Live Nisab", "automatically pools", "Remaining Balance") | Wrong expectations about money/religion | §15.1, §15.4 |
| Backup said "encrypted/validated" without a defined format; absolute receipt paths; silent "repair" | Data loss / false confidence | §15.6–§15.8 |
| No home-screen widgets | Owner request | §13 |
| No prayer times or mosque names | Owner request | §12 |
| Prayer data model had no history of seasonal jamaat changes | Mosque timings change twice a year | §12.6 (effective-from rules) |
| SMS scanner, Quick Settings tile (v4) | Privacy/lock-safety problems | dropped; paste-import optional §15.10 |
| Azan audio, live compass, prayer log | Cannot be built/verified here | Appendix C (stated honestly) |


---

## 3. Decisions Register (binding defaults)

| ID | Decision |
|---|---|
| D-01 | Money = `Long` paisa. `Double` only per rule 8 of §0. Max supported money: `99_999_999_999_999` paisa. Display uses Pakistani grouping (`12,34,567.50`) via the existing `PkrFormatter` (verify it; fix if it uses Western grouping). |
| D-02 | Date-only values stored as `LocalDate.toEpochDay()` (`Long`); instants as epoch milliseconds. Never store a date-only value as a UTC-midnight instant. Prayer minutes-of-day stored as `Int` (0–1439). |
| D-03 | **Do not rename or drop** any existing table/column. v6 only **adds** tables/columns (§14). |
| D-04 | Keep the current `applicationId` in this version so the owner's installed data is not orphaned. README must say: *"Before publishing, change `applicationId` and restore from a backup."* |
| D-05 | Primary navigation (5): **Home, Ledger, Karz, Plans, Settings.** Prayer times are one tap from Home (prayer card / top-bar mosque icon) and live inside Plans too. Existing screens map as: Transactions→Ledger; Kameti, Zakat & Charity, What I Need, Budgets, Recurring, Calendar, Reserved Money, Prayer → **Plans hub**. |
| D-06 | Prayer times are **calculated on-device** (astronomical formulas, §12.2) from a city or manual coordinates. No network, no location permission. Always labelled *"Calculated estimate — your mosque's timetable may differ"* with per-prayer minute adjustments. |
| D-07 | **Mosque + jamaat time shown together, always.** Every prayer row shows the jamaat time and the mosque name beside it; if none is set it shows a tappable "Add mosque time" (never blank). |
| D-08 | Notifications: `POST_NOTIFICATIONS` (API 33+, asked only when the user enables reminders), `RECEIVE_BOOT_COMPLETED`. Scheduling via `AlarmManager.setAndAllowWhileIdle` by default; **optional** exact alarms via `SCHEDULE_EXACT_ALARM` only if the owner turns on "Exact prayer reminders" and the system allows it; the app must work fully if it is denied. |
| D-09 | Widgets use **Jetpack Glance**, read-only snapshots. Amounts on widgets are **masked by default** (`₨ ••••`) because widgets are visible without unlocking; owner can enable amounts in Settings → Widgets. Tapping a widget opens the app **through the lock gate**. |
| D-10 | Themes: System / Light / Dark, plus an **AMOLED pure-black** switch (default ON when dark). Optional "Use wallpaper colors" (Android 12+) default OFF; semantic finance colors never come from wallpaper. |
| D-11 | Animation = Compose only (local). No Lottie, no remote assets. Respect system animation scale 0 (reduced motion) and an in-app "Reduce motion" switch. |
| D-12 | Committee (Kameti) flows are classed COMMITTEE (not income/expense) in reports (carry-over from v4 D-04). |
| D-13 | Karz kinds: `MONEY`, `ITEM_ON_CREDIT`, `NON_CASH_VALUE`. **Only MONEY touches account balances**, and only through an explicit, user-confirmed linked transaction. |
| D-14 | Time format follows the system (12h/24h) with an override in Prayer settings. |
| D-15 | Hijri date via `java.time.chrono.HijrahDate` with a user offset (−2…+2 days) because moon-sighting differs by region. |
| D-16 | Shadows only on top-level cards/sheets (max ~12 shadowed nodes on screen). List rows use flat tonal surfaces (performance on long ledgers). |
| D-17 | Settings storage: use the project's existing mechanism (discover it: DataStore/SharedPreferences/Room). If none exists, add one DataStore-free table `app_setting(key TEXT PRIMARY KEY, value TEXT NOT NULL)` in the v6 migration. Widgets read the same store. |
| D-18 | Urdu is exposed in Settings only when 100% of strings are translated; prayer names always display bilingual. |
| D-19 | A **Diagnostics** screen (Settings → About → Diagnostics) shows DB version, table row counts, app version, permission status, last 50 non-PII log lines. No amounts, names, notes. |


---

## 4. Target Devices and Layout Profile

### 4.1 Infinix phone (primary)
* **Screen:** 6.78", 1080×2436 px, 20:9, ~393 ppi. Android will usually report **≈ 411 × 928 dp at density 2.625** (some XOS "Display size" settings change this). **Never hard-code these numbers** — always use window size classes and `Modifier.weight/fillMaxWidth`. Use them only as the main preview size.
* **Camera punch-hole at top center:** the app draws edge-to-edge, but **no UI element may be placed in the status-bar band**. All screens start below `WindowInsets.statusBars` (and `displayCutout`). Do not center-align a title in the top 40 dp band; titles are start-aligned under the status bar.
* **Rounded display corners:** keep horizontal screen padding ≥ **16 dp** (compact) and put no tappable element within 12 dp of the bottom corners. Floating bottom bar sits above the gesture inset with ≥ 12 dp margin.
* **Tall 20:9 screen:** more content above the fold — but reachability matters. Primary actions (Add, Save, Confirm, Quick actions, bottom bar) live in the **lower 45%** of the screen; the top 55% is for reading. Use **bottom sheets** for forms.
* **AMOLED:** the dark theme uses true black (`#000000`) canvas with raised surfaces `#0D0C0A…`; avoid large pure-white areas in dark mode; avoid large bright animated regions.
* **XOS (Infinix) behaviour:** aggressive background-app killing may delay reminders/widgets. §12.9 adds an in-app "Reminders not arriving?" helper that opens the system battery/app-info pages (no restricted permission).

### 4.2 Window size classes (use these exact breakpoints everywhere)
| Class | Width | Navigation | Content |
|---|---|---|---|
| **Compact** | < 600 dp | Floating bottom bar | Single column, 16 dp side padding |
| **Medium** | 600–839 dp | Navigation rail (icons + labels) | Single column up to 720 dp or 2-column grid for cards, 24 dp padding |
| **Expanded** | ≥ 840 dp | Wide rail with labels (+ optional pinned prayer strip) | **List + detail panes** for Ledger, Karz, Needs, Mosques; Home becomes 2–3 column dashboard; 32 dp padding, max content width 1200 dp |

Also adapt to **height**: landscape phone (< 480 dp tall) uses the rail and hides the large hero (shows a compact balance bar).

### 4.3 Sizes to test (screenshots/previews required in Phase 5)
411×928 (main), 360×800 (small phone), 600×960 (small tablet portrait), 800×1280 (tablet portrait), 1280×800 (tablet landscape), each at **font scale 1.0 and 1.3**, light + dark + AMOLED.


---

**End of Part 1.** Next: Part 2 — but only after this part's phase gate in Part 8 §18 is true (Phase 0).
