# Hisaab Do Bhai — Spec v5.1 — Part 8 of 8: Tests, Phased Plan, Prompts, Appendices

**Sections in this file:** §17 to 20 and Appendices A to E · **Use it for:** Phase gates, final verification and the owner QA script · **Platform:** native Android (Kotlin, Jetpack Compose, Material 3, Room, WorkManager, Glance), 100 % offline · **Primary device:** Infinix 6.78" AMOLED 1080×2436 (20:9, centred punch-hole) · **Tablet:** future, so every layout is adaptive.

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
Read Part_8_Tests_Phases_Prompts.md (attached/in the project) completely. Read Part 8. Use section 18 as the checklist for each phase gate; section 17 lists the tests to write; run Phase 9 final verification and give the final report (Completed / Partial / Blocked / Not started). Follow the rules digest at its top. Work one phase per response, finish it fully (compiles, tests pass, brain.md updated) before stopping, and quote real command output. If you run out of room, stop at a file boundary and tell me to say "continue Phase N".
```

---

## 17. Test Plan (write the tests, run them, report real numbers)

Use the project's existing setup (JUnit + Robolectric on the JVM; add `androidTest` only if an emulator/device is available). **Report the real count of tests that ran and passed in `brain.md`; never copy numbers from older reports.**

### 17.1 Pure unit tests (JVM)
*(v5.1 adds §17.7 — the tests for the Improvement Pack.)*
* **Money:** parse/format (Pakistani grouping `12,34,567.50`; `1.505` rejected; negative rejected; overflow; zero), round trip.
* **InstallmentSplitter:** sum equals principal for counts 1…600; remainder goes to the first N parts; 31 Jan → 28 Feb (2027) → 31 Mar.
* **NisabCalculator:** values in §15.4; overflow behaviour.
* **CsvWriter:** commas, quotes, newlines, formula prefixes, negative amount not prefixed, `amount(150) == "1.50"`.
* **BackupCrypto:** round trip; wrong passphrase → `BackupException`; flip one byte anywhere → exception; truncated → exception; header tamper → exception (AAD).
* **Contrast:** compute WCAG contrast `(L1+0.05)/(L2+0.05)` with sRGB linearisation for **every** pair below in `HisaabLight`, `HisaabDark`, `HisaabAmoled`; body text ≥ 4.5, large text/icons ≥ 3.0.
  Pairs: `ink/canvas`, `ink/surface`, `ink/surfaceRaised`, `inkSecondary/canvas`, `inkSecondary/surface`, `onPrimary/primary`, `onPrimaryContainer/primaryContainer`, `onAccent/accent`, `onHero/heroTop`, `onHero/heroBottom`, `onHeroSecondary/heroBottom`, and each of `income, expense, transfer, debt, committee, charity, prayer, warning` on `surfaceRaised`. (The dark prayer card uses white on a tinted dark surface — compute the blended colour.) If a pair fails, adjust the **token**, not the threshold.
* **Window class:** 599 → Compact, 600 → Medium, 839 → Medium, 840 → Expanded.

### 17.2 Prayer tests (this is the owner's key feature — all required)
1. **Calculator vs reference table** (§12.2): for each row, every prayer within **±2 minutes**; zone `Asia/Karachi`; Karachi method, Hanafi Asr.
2. **Madhab:** Shafi Asr is earlier than Hanafi Asr by 40–80 minutes in Karachi on 2026-10-27.
3. **Adjustments:** `+3` on Maghrib moves only Maghrib by exactly 3 minutes; negative values work; wrap-around uses `floorMod`.
4. **Monotonic order** for Karachi/Lahore/Islamabad/Quetta on 12 dates across 2026: `fajr < sunrise < dhuhr < asr < maghrib < isha`.
5. **Zone:** the same coordinates with zone `UTC` produce times shifted by exactly 5 hours.
6. **Extreme latitude:** Tromsø (69.65, 18.96) on 2026-06-21 returns no Fajr/Isha (their keys are absent — in practice Sunrise and Maghrib are also absent because of the midnight sun) and **does not throw**.
7. **Qibla:** Karachi 267.7° ±0.5, Lahore 260.4° ±0.5, Islamabad 255.9° ±0.5; distances ±15 km; `cardinal(267.7) == "W"`.
8. **Hijri:** `format(2026-10-27, 0)` contains a valid month and a year in 1400..1600; offset +1 equals the format of the next day.
9. **JamaatResolver:** FIXED vs AFTER_START; latest `effectiveFrom ≤ date` wins; future-dated rule ignored today but used on its date; archived mosque excluded; primary mosque first; Friday uses JUMUAH rule else DHUHR rule; AFTER_START with a null start yields nothing.
10. **PrayerEngine:** before Fajr → `current = ISHA`, `next = Fajr START`; between sunrise and Dhuhr → `current = SUNRISE`; the *next* event between Asr start and Asr jamaat is the **jamaat** (with mosque name); Friday Dhuhr row has `displayPrayer = JUMUAH`; at exactly the event time the event counts as passed.
11. **PrayerAlarmPlanner:** disabled → empty; five fard START alarms for tomorrow; Sunrise absent unless enabled; jamaat alarm only for the **primary** mosque at `jamaat − lead`; past triggers dropped; request codes unique; at most 60.
12. **PrayerSettings:** `toMap`/`fromMap` round trip; invalid latitude/longitude ignored (not configured); decimal separator always `.`.
13. **Mosque repository (in-memory Room):** first mosque becomes primary; making another primary clears the old; saving the same `(mosque, prayer, effectiveFrom)` replaces, a different date adds history; deleting a mosque cascades its rules; archiving the primary requires a replacement choice; name uniqueness ignoring case.
14. **Migration 5→6** test (§14.5).

### 17.3 Accounting / data tests (in-memory Room)
Invariants I-1…I-9 (§15.1); money-vs-item Karz (I-4/I-5); Need→Expense atomicity; recurring materialiser idempotency and the 36-occurrence catch-up cap; DueRepository (each source, overdue flag, a debt with installments not duplicated); settings store round trip; self-check finds a deliberately corrupted orphan row in a **test** database (never in the real one).

### 17.4 Compose/UI tests (Robolectric Compose or instrumented)
* Empty first launch: no transactions, empty-state CTAs, **no invented data**.
* Create account → add expense → balance updates → survives process recreation.
* Prayer screen: unconfigured shows the setup card; after choosing Karachi shows six rows; adding a mosque with a fixed Asr jamaat shows `time · mosque name` on the Asr row and on the Next card when appropriate; a prayer without a jamaat shows **Add mosque time**.
* Widgets: Glance has no first-class UI test support — instead unit-test the **data loaders** (`WidgetData.*`) and verify the five widgets manually (Appendix D).
* Forms: Save button disabled while saving; sheet closes only after success; error shown inline.
* Font scale 2.0 smoke test on Home, Prayer, Karz detail: nothing clipped (`assertIsDisplayed` on primary actions).
* Window classes: at 411 dp the floating bottom bar exists; at 700 dp a rail exists; at 1000 dp the list–detail pane shows two panes and keeps the selection on rotation.

### 17.5 Build/regression
Discover real tasks first (`./gradlew tasks`). Typically: `./gradlew :app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleDebug`, `:app:verifyManifestPermissions`, `:app:assembleRelease`, and `connectedDebugAndroidTest` only if a device/emulator exists. Paste the exact commands and the summary lines they printed into `brain.md`. If you cannot run Gradle, say so and list the commands for the owner.

### 17.7 Improvement Pack tests (Phase 10 — all required; expected values below were produced by running the reference code)
* **AmountExpression:** `"1500"→150000`; `"1,500.5"→150050`; `"1200+350"→155000`; `"100+50*2"→20000`; `"(100+50)*2"→30000`; `"2500/4"→62500`; `"100/3"→3333`; `"500-120.50"→37950`; `"0.1+0.2"→30`; `"10×3"→3000`; `"9÷3"→300`; failures (no crash, `Result.failure`): `"100-200"`, `"5/0"`, `"1.234"`, `"1.2.3"`, `"abc"`, `""`, `"5+"`, `"(5"`, `"5)"`, `"99999999999*99999999999"`, a 100-character string.
* **SafeToSpend** (today 2026-10-27): balance 500000, dues 100000, income 2026-10-31 → `daysLeft 5`, `perDay 80000`, COMFORTABLE; balance 50000, dues 60000 → OVER with `perDay 0`; no income date → month end (5 days); an income date in the past is ignored; balance 500000 with an average daily spend of 120000 → TIGHT.
* **SpendingInsights:** top category share `750` (= 75.0 %) for 30000 of 40000; week-over-week UP `+1000` (= +100.0 %) when 40000 vs 20000; no previous week → `NO_BASELINE`; 14-day series has 14 values, last = today's total; transactions outside the window are ignored.
* **DueAgeing:** boundaries 7→`OVERDUE_1_7`, 8→`OVERDUE_8_30`, 31→`OVERDUE_30_PLUS`; zero-outstanding lines are ignored; totals and counts per bucket.
* **SavingsGoal:** 250000 of 1000000 → `250` (25.0 %); months to a target date; per-month need rounds **up** (1001 over 2 months → 501); reached → 1000 and remaining 0.
* **IslamicCalendar:** the next Ramadan start is a day with `isRamadan == true` and `ramadanDay == 1`, the day before is not Ramadan; Eid al-Fitr falls 29–30 days after it; the offset shifts the Hijri day by exactly the offset; white-days never includes 13 Dhu al-Hijjah.
* **RamadanPlanner + engine:** Karachi 2026-10-27 → Sehri 05:19, Iftar 17:55, fast 756 min; reminder minutes = Fajr − 30 and Maghrib − 10.
* **TimetableCsv:** October 2026 for Karachi has 3 header rows + 31 data rows, and the row for 2026-10-27 contains `05:19,06:36,12:16,16:19,17:55,19:12`; `hhmm(0,false)=="12:00 AM"`, `hhmm(13*60+5,false)=="1:05 PM"`.
* **DB:** `txn_template` round trip; `goal_entry` append-only sums; a negative entry that would drop a goal below zero is rejected in the repository; archiving a goal removes its set-aside from `observeTotalSetAside`.
* **UI:** `AmountField` shows the `= ₨ …` preview only when an operator is present; Save is disabled for failures; template chip opens the sheet pre-filled and does **not** create a transaction until Save.

### 17.6 Release checklist (Phase 9)
No `INTERNET` (checked by `verifyManifestPermissions`) · no seeded/demo data (`grep -rn "sample\|demo\|dummy\|fake" app/src/main`) · no `fallbackToDestructiveMigration` · no `TODO(`/`onClick = {}` · no `Color(0x` outside `ui/theme/` · no hard-coded UI strings in composables · no `Double/Float` on money paths · prayer disclaimer visible · widgets masked by default · backup round-trip proven · release build launches.


---

## 18. Phased Plan (one phase per AI Studio response; do not start the next phase until the gate passes)

| Phase | Work | Spec sections to read | Gate (must be true, with evidence in `brain.md`) |
|---|---|---|---|
| **0 Audit & defect sweep** | Inspect repo/Git/Gradle/manifest/DB/screens/tests; build baseline; run the §2.1 searches; create `docs/QA_DEFECTS.md` and the audit table (Implemented / Partial / Missing / Conflicting); record the real package, DB version, settings mechanism, test count | §0, §1, §2, §3 | Baseline build result recorded; audit complete; no code changed except `brain.md` and `docs/` |
| **1 Safety net & data** | Write invariant tests for the **existing** accounting (§15.1) and fix any failure; verify `PkrFormatter`/`Money`; settings store (§14.4); **DB v6 migration** (mosque tables, indexes) + migration test; `app_setting` or adapter; **also create the three v5.1 tables (`txn_template`, `savings_goal`, `goal_entry`) in the same migration (§14.5)** | §14, §15.1, §3 (D-01…D-03, D-17) | All new tests green; migration test proves balances/row counts unchanged; `5.json` and `6.json` committed |
| **2 Design foundation** | Tokens (§5), theme + AMOLED, typography, window class, component library (§6), icon registry + custom vectors + adaptive icon + splash (§9), `UiState` (§10.2), contrast test; **migrate the existing screens to the new theme without moving layouts yet** | §4, §5, §6, §9, §10.2, §17.1 | App builds and launches; light/dark/AMOLED work; contrast test green; no `Color(0x` outside theme; lime removed |
| **3 Namaz module** | `core/prayer` (§12.2–12.7) + tests; DB access + repository + ViewModel; Prayer screen, mosque editor, city picker, settings, week sheet, Qibla; notifications/alarms/workers/receivers (§12.8–12.9); Next-Prayer card on the **existing** Home; Plans tile | §12, §14.2–14.3, §16.1–16.2, §17.2 | All §17.2 tests green; on a device/emulator: choose Karachi → times appear; add a mosque → mosque name shows next to the jamaat time on the row **and** the Next card; reminders fire (or the exact reason they cannot is documented) |
| **4 Architecture split, adaptive navigation, Home redesign** | Split repository/DAO/ViewModels (§10.1), `AdaptiveScaffold` + rail + `ListDetailPane` (§7), deep links through the lock gate (§7.3), dialogs → sheets (§8.1), new Home (§8.2) | §7, §8.1, §8.2, §10 | Tests still green after each split step; Home order matches §8.2; layouts verified at the sizes in §4.3 (previews or screenshots) |
| **5 Remaining screens & polish** | Ledger (§8.3), Karz (§8.4), Plans hub (§8.5), What I Need (§8.6), Settings (§8.7), transaction detail (§8.8), **onboarding** (§8.9), empty states (§8.10), **Diagnostics** (§8.11), Dues model + calendar (§15.2), shortcuts (§15.11) | §8, §15.2, §15.11 | Every list has loading/empty/error/content; no dead buttons (grep); calendar shows real due items; previews at 360/411/600/800/1280 dp at font scale 1.0 and 1.3 |
| **6 Widgets & finance reminders** | Five Glance widgets (§13), refresh strategy, Settings → Widgets; daily dues reminder (§15.3) | §13, §15.3 | Widget data-loader tests green; the five widgets can be added from the launcher (or the exact blocker is documented); privacy defaults verified (amounts masked); tapping each opens the right screen after unlock |
| **7 Data hardening** | Zakat relabel + wizard rules (§15.4), checklist items (§15.5), backup/restore audit and fixes (§15.6), receipts (§15.7), self-check (§15.8), CSV safety (§15.9) | §15.4–15.9 | Backup round-trip + tamper tests green; no misleading labels remain; self-check repair is preview+confirm |
| **8 Accessibility, localization, performance, motion QA** | §11 checklist, 200 % font test, TalkBack labels, RTL/Urdu check, `StrictMode` pass, remove main-thread work, indexes verified, reduced-motion behaviour, shimmer/animations only when needed, `docs/PERF_NOTES.md`; optional bank-message import (§15.10) only if everything above is green | §10, §11, §6.7, §15.10 | Checklist items ticked with evidence; no `StrictMode` violations on the main flows |
| **9 Final verification** | Full build/test/lint, `verifyManifestPermissions`, release build, README (setup, offline/privacy model, permissions table, backup guide, prayer-time disclaimer, known limitations, applicationId note D-04), final diff review, `brain.md` final, final report (Completed / Partial / Blocked / Not started) | §16.4, §16.5, §17.6 | Release checklist true or each exception listed as a known limitation |
| **10a Improvement Pack — money** | §21.1 `AmountField` everywhere; §21.2 templates; §21.3 Safe to Spend (card + breakdown sheet); §21.4 insights; §21.5 ageing; §21.6 goals; §21.11 undo snackbar; §21.12 search; §17.7 tests for these | §21.0–21.6, §21.11–21.14, §17.7 | All §17.7 tests for these items green; amounts typed as expressions save the evaluated paisa; Safe to Spend numbers equal a hand calculation on a test database; goals never change an account balance (test); Phase 1–9 tests still green |
| **10b Improvement Pack — Ramadan, dates, export, widget 6** | §21.7 Ramadan mode; §21.8 Islamic dates sheet; §21.9 timetable CSV export; §21.10 Today's Budget widget; Ramadan reminders; update README/Diagnostics (six widgets) | §21.7–21.10 | Ramadan card appears only when the Hijri month is 9 (test with an injected date); timetable CSV opens in a spreadsheet with correct columns; widget 6 can be added and masks the amount by default; all earlier tests still green |

**Phase 10a/10b are optional extras that run after Phase 9 has passed; after them, repeat the Phase 9 checks (full test/lint/build, `verifyManifestPermissions`, README, `brain.md`) once more.**

**After every phase:** build + run tests, inspect the diff, fix regressions, update `brain.md` (what changed, commands actually run + result summaries, API substitutions, limitations, next phase), commit with a descriptive message (e.g. `feat(prayer): calculation engine, mosque jamaat times, reminders`). Do not commit secrets, backups or personal data.

**If you run out of room mid-phase:** stop at a **file boundary** (never mid-file), write the status and the list of remaining files to `brain.md`, and tell the owner exactly: *"Say 'continue Phase N' to resume."* Do not compress or skip files to "fit".


---

## 19. Prompts to Paste into Google AI Studio

### 19.1 Master prompt (paste once, at the start)
```
The specification (v5.1 "Clay Noor") is split into 8 files named Part_1_*.md to Part_8_*.md with an index in 00_START_HERE.md; section numbers (§) are global across the parts. Read 00_START_HERE.md and Part_1 now, and read each further part only when its phase starts. Together they are the single source of truth and replace every earlier version. It was written for a smaller model than the one that wrote it, so follow it literally: do not skip rules in section 0, do not invent APIs, do not leave stubs, do not claim a build or test passed unless you saw it pass.

The project already exists (see Up_Until_Now.md: Kotlin, Jetpack Compose, Material 3, Room database version 5, 20 tables, offline only). Do NOT rewrite the app from scratch and do NOT delete user data. Inspect the repository first, preserve all uncommitted work, and discover the real package name, database version, settings mechanism and Gradle task names instead of assuming them.

The owner's problems: the built app does not look or work as intended, so section 2 lists suspected defects that you must verify and fix. The owner also asked for: a refined "Clay Noor" design (light, dark and AMOLED), smooth local animations, tablet-responsive layouts, namaz (prayer) times that show the MOSQUE NAME next to the jamaat time on every row, card, notification and widget, and five home-screen widgets (Next Namaz, Today's Namaz, What I Need, Dues This Week, Quick Add); after Phase 9 the Improvement Pack of section 21 adds calculator amounts, templates, Safe to Spend, insights, ageing, goals, Ramadan mode, Islamic dates, timetable export and a sixth widget (Today's Budget). The primary phone is an Infinix with a 6.78-inch 1080x2436 AMOLED display and a centred punch-hole camera, so keep every element out of the status-bar band and keep at least 16 dp side padding.

Rules that never change: money is integer paisa (Long); every multi-record financial write is one Room transaction; no INTERNET permission, analytics, ads, cloud, SMS or location permission; no seeded or fake data; no destructive migration; every control either works, is disabled with a visible reason, or does not exist; all user-facing text lives in strings.xml.

Work in the phases of section 18, ONE phase per response, and finish each phase completely (code compiles, tests pass, brain.md updated) before the next. For each phase: (1) list the files you will create or change, (2) output COMPLETE files (never fragments, never "...rest unchanged"), (3) list the exact commands you ran and what they printed, (4) update brain.md. If you cannot run Gradle, say so and list the commands for the owner. If you run out of room, stop at a file boundary, record the remaining files in brain.md and tell the owner to say "continue Phase N".

Start now with Phase 0 only (Part 1): audit the repository, run the defect searches in section 2.1, create docs/QA_DEFECTS.md and the audit table in brain.md, and build the project to record the baseline. Do not change application code in Phase 0.
```

### 19.2 Per-phase kick-off prompts (paste one at a time after the previous phase passes its gate)
```
Phase 1 — Safety net & data. Read sections 0, 3, 14 and 15.1 of the spec. Write the accounting invariant tests against the EXISTING code and fix any failure you find; verify Money/PkrFormatter; add the settings store; add database version 6 with MIGRATION_5_6 (mosque tables and only the missing indexes) and a MigrationTestHelper test; commit schemas 5.json and 6.json. Output complete files. Update brain.md with real command results.

Phase 2 — Design foundation. Read sections 4, 5, 6, 9, 10.2 and 17.1. Create the Clay Noor tokens, theme (light/dark/AMOLED), typography, window-class helper, component library, icon registry, custom vector icons, adaptive launcher icon, splash and UiState. Re-skin the existing screens with the new theme/components WITHOUT changing their layouts yet. Add the contrast test. Output complete files.

Phase 3 — Namaz module. Read sections 12, 14.2, 14.3, 16.1, 16.2 and 17.2. Implement core/prayer (calculator, Qibla, Hijri, resolver, engine, planner, settings), repository, ViewModel, the Prayer screen with mosque name + jamaat time on every row, mosque editor, city picker, prayer settings, week sheet, Qibla card, notifications/alarms/workers/receivers, and the Next-Prayer card on the existing Home. The unit tests must match the reference table in section 12.2 within 2 minutes — do NOT edit expected values to make tests pass. Output complete files.

Phase 4 — Architecture, navigation, Home. Read sections 7, 8.1, 8.2 and 10. Split the repository/DAO/ViewModels one area at a time (Home, Ledger, Karz first) keeping tests green; add AdaptiveScaffold (floating bottom bar on compact, rail on medium/expanded), ListDetailPane, deep links through the lock gate, convert entry dialogs to bottom sheets, and rebuild Home in the order of section 8.2.

Phase 5 — Remaining screens. Read section 8 (all), 15.2 and 15.11. Rebuild Ledger, Karz, Plans hub, What I Need, Settings, transaction detail, onboarding, empty states and Diagnostics; add the Dues model and Dues Calendar; add dynamic shortcuts. Provide previews or screenshots at the sizes in section 4.3.

Phase 6 — Widgets & reminders. Read sections 13 and 15.3. Implement the five Glance widgets, the refresh strategy, Settings → Widgets with the three privacy switches (amounts masked by default), and the daily dues reminder. Unit-test the widget data loaders.

Phase 7 — Data hardening. Read sections 15.4 to 15.9. Fix Zakat labels and wizard rules, verify Karz/Kameti/Needs/Recurring behaviour, make backup/restore genuinely encrypted and verified, fix receipt paths, make self-check repair preview-and-confirm, harden CSV export.

Phase 8 — Accessibility, performance, motion QA. Read sections 10, 11 and 6.7. Run the 200% font test, TalkBack labels, RTL/Urdu check, StrictMode, remove main-thread work, confirm indexes, confirm reduced-motion behaviour. Only if everything is green, add the optional bank-message import from 15.10.

Phase 9 — Final verification. Read sections 16.4, 16.5 and 17.6. Run the full test/lint/build, verifyManifestPermissions, the release build, finish README and brain.md, and give a final report with Completed / Partial / Blocked / Not started.

Phase 10a — Improvement pack (money). Read sections 21.0 to 21.6, 21.11 to 21.14 and 17.7. Add AmountField with live expression preview to every amount field; quick templates; Safe to Spend card and breakdown sheet; insights card; dues ageing strip; savings goals (set-asides only, they never change an account balance); undo snackbar (uses the existing reversal, never delete); global search. The reference Kotlin in section 21 was tested: copy it exactly and write the section 17.7 tests with the listed expected values. Do NOT change expected values to make tests pass.

Phase 10b — Improvement pack (Ramadan, dates, export, widget 6). Read sections 21.7 to 21.10. Add Ramadan card and Sehri/Iftar reminders (only during Ramadan), the Islamic dates sheet with the moon-sighting disclaimer, the prayer timetable CSV export through the system Create-document picker (no storage permission), and the sixth widget Today's Budget (amount masked by default). Then re-run every Phase 9 check.
```


---

## 20. Final Product Rule

A beautiful screen with a wrong balance is a failed implementation. A prayer time that disagrees between the app, the notification and the widget is a failed implementation. A reminder or widget that records a payment is a failed implementation. A backup that cannot be restored is a failed implementation. When in doubt choose the behaviour that is **transparent, reversible, testable, and under the owner's control** — and tell the owner honestly what was and was not done.


---

## Appendix A — New and changed files (checklist)

**New (package paths under `app/src/main/java/com/example/`; adapt to the real package):**
`core/prayer/{PrayerModels,PrayerCalculator,Qibla,HijriDate,PrayerCities,PrayerConfig,JamaatResolver,PrayerEngine,PrayerAlarmPlanner,PrayerSettings}.kt` · `core/prayer/android/{PrayerAlarmScheduler,PrayerAlarmReceiver,SystemEventReceiver,PrayerRescheduleWorker,PrayerTopUpWorker,NotificationChannels}.kt` · `core/dues/{DueModels,DueRepository}.kt` · `core/accounting/TransactionTypeRules.kt` · `core/export/CsvWriter.kt` · `core/backup/BackupCrypto.kt` · `data/model/PrayerEntities.kt` · `data/database/{PrayerDao,SettingDao}.kt` · `data/repository/{PrayerRepository,SettingsRepository,DueRepository}.kt` · `ui/theme/{HisaabColors,HisaabAppTheme,HisaabDimens,HisaabType,WindowClass,HisaabIcons}.kt` · `ui/components/{HisaabHaptics,ClaySurface,ClayButton,AnimatedAmountText,Motion,HisaabSheet,EmptyState,EntranceTracker}.kt` · `ui/navigation/{AdaptiveScaffold,ListDetailPane,HisaabTransitions,PendingDeepLink}.kt` · `ui/prayer/{PrayerScreen,PrayerRow,NextPrayerCard,MosqueEditorSheet,MosqueCard,CityPicker,PrayerSettingsScreen,WeekSheet,QiblaCard,PrayerUi}.kt` · `ui/dues/DuesCalendarScreen.kt` · `ui/onboarding/OnboardingScreen.kt` · `ui/settings/{WidgetSettingsScreen,DiagnosticsScreen}.kt` · **v5.1 (§21):** `core/money/AmountExpression.kt` · `core/finance/{SafeToSpend,SpendingInsights,DueAgeing,SavingsGoal}.kt` · `core/prayer/{IslamicCalendar,RamadanPlanner,TimetableCsv}.kt` · `data/model/{TemplateEntities,GoalEntities}.kt` · `data/database/{TemplateDao,GoalDao}.kt` · `ui/components/AmountField.kt` · `ui/home/{SafeToSpendCard,InsightsCard,RamadanCard}.kt` · `ui/goals/GoalsScreen.kt` · `ui/search/SearchScreen.kt` · `ui/prayer/IslamicDatesSheet.kt` · `widget/BudgetWidget.kt` · `ui/viewmodel/{UiState,HomeViewModel,LedgerViewModel,KarzViewModel,PlansViewModel,NeedsViewModel,KametiViewModel,ZakatViewModel,PrayerViewModel,SettingsViewModel}.kt` · `widget/*` (§13.2) · `HisaabApp.kt` (Application) if it does not exist.
**New resources:** `drawable/{ic_mosque,ic_chai,ic_launcher_foreground,ic_launcher_monochrome}.xml`, `mipmap-anydpi-v26/{ic_launcher,ic_launcher_round}.xml`, `values/ic_launcher_background.xml`, `xml/widget_*_info.xml` (6), `layout/widget_preview_*.xml` (6), `values/strings.xml` additions (Appendix B), `values-v31/themes.xml` for the splash if needed.
**Changed:** `AndroidManifest.xml`, `build.gradle.kts` (+ `verifyManifestPermissions`), `HisaabDatabase.kt` (v6 + migration), `MainActivity.kt` (splash, edge-to-edge, lock gate, deep links, theme, reduced motion), existing screens (re-skin → relayout), existing repository/DAO/ViewModel (split), README, `brain.md`, `docs/QA_DEFECTS.md`, `docs/PERF_NOTES.md`.


---

## Appendix B — New string keys (add to `res/values/strings.xml`; wording may be refined, keys must exist)
`prayer_*` (§12.5) · `prayer_setup_cta_short` = "Set up namaz times" · `widget_jamaat_line` = "Jamaat %1$s · %2$s" · `widget_then` = "Then" · `widget_needs_title` = "What I need" · `widget_needs_empty` = "Nothing to buy" · `widget_more` = "+%1$d more" · `widget_need_hidden` = "Item" · `widget_next_prayer_name`/`_desc`, `widget_today_prayers_name`/`_desc`, `widget_needs_name`/`_desc`, `widget_dues_name`/`_desc`, `widget_quick_add_name`/`_desc` · `action_expense`, `action_income`, `action_transfer`, `action_karz` · `due_generic_bill` = "Bill due", `due_generic_karz_owe` = "Karz — you owe", `due_generic_karz_owed` = "Karz — owes you", `due_generic_kameti` = "Kameti due", `due_generic_reminder` = "Reminder" · `hijri_months` (string-array, 12 items) · `nav_home`, `nav_ledger`, `nav_karz`, `nav_plans`, `nav_settings` · reminder/permission/helper texts of §12.8–12.9 and §15.3.


---

## Appendix C — Deliberately not included (be honest in README and the final report)
* **Azan audio** (no audio asset can be generated here). Notifications use the system sound. A future version can add an owner-supplied audio file picked through the system picker.
* **Live compass for Qibla** (needs sensors; the card shows a calculated bearing only).
* **Prayer log / missed-prayer (qaza) tracker**, **timetable as PDF** (v5.1 exports CSV only), **Quick Settings tile**, **automatic SMS reading** — out of scope. (A budget widget and CSV timetable export were added in v5.1, §21.)
* **Moon-sighting Hijri dates** — Umm al-Qura calendar with a manual offset only.
* **Cloud sync / multi-device** — never (privacy model).


---

## Appendix D — Owner's manual QA script on the Infinix phone (after Phase 3, 6 and 9)
1. Fresh install (or after "Delete all data") → onboarding appears, **no sample data anywhere**.
2. Choose Karachi → compare the six times with the printed timetable of your mosque; if one differs by a few minutes, set the **minutes** adjustment in Prayer settings.
3. Add your mosque with its real jamaat times → open Prayer screen: each row shows **time · mosque name**; the Next card shows the mosque name when the next event is a jamaat.
4. Switch the phone to dark mode and to 150 % font size → nothing is clipped; the top of every screen is clear of the camera hole.
5. Turn on prayer reminders (allow notifications) → set the phone clock forward a few minutes before a prayer → a notification with the **mosque name** appears.
6. Add the five widgets from the home-screen widget picker → Next Namaz and Today's Namaz show times and the mosque name; What I Need lists your needs; Dues shows counts with masked amounts; Quick Add buttons open the right sheet after unlock.
7. Rotate the phone and (if available) open the app on the tablet → navigation becomes a side rail and list screens show two panes.
8. Make a backup, wipe, restore → balances identical.
9. Turn on airplane mode → everything above still works.
10. *(After Phase 10a)* In any amount field type `1200+350*2` → a line `= ₨ 1,900.00` appears and the saved amount is 1,900. Add a template "Chai ₨40" → the chip appears on the Add sheet; tapping it fills the sheet but saves nothing until you press Save.
11. *(After Phase 10a)* Safe to Spend: note your balance, dues this month and goals; do the sum by hand — the app's per-day figure must match. Set money aside in a goal → Safe to Spend falls, **account balances do not change**.
12. *(After Phase 10b)* Set the Hijri offset so the date is in Ramadan (or ask a developer to inject a test date) → the Ramadan card shows Sehri/Iftar equal to Fajr/Maghrib on the Prayer screen. Export the month timetable → open the CSV in a spreadsheet. Add the sixth widget "Today's Budget" → the per-day amount shows `₨ ••••` until you enable amounts in Settings → Widgets.


---

## Appendix E — Questions the owner can answer later (the work does not wait for them)
1. Screenshots or a list of exactly which screens look/work wrong — they override the hypotheses in section 2.
2. Which Asr method your mosque follows (default Hanafi) and which calculation method matches your local timetable (default Karachi).
3. The mosque name(s) and jamaat times to enter.
4. A final app name / `applicationId` before any store release (D-04).


---

**End of Part 8.** Next: final verification and the owner QA script (Appendix D) — but only after this part's phase gate in Part 8 §18 is true (Phase 9 (and every gate)).
