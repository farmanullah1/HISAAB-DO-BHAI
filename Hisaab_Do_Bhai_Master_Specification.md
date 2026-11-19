# Hisaab Do Bhai (حساب دو بھائی) — Master Specification v5.0 "Clay Noor"

**Document type:** Implementation source of truth for Google AI Studio (replaces `Hisaab_Do_Bhai_Master_Specification.md` v4.0 and everything older)
**Date:** 2026-10-27
**Starting point:** the app as described in `Up_Until_Now.md` (Room DB **v5**, 20 tables, Kotlin + Jetpack Compose + Material 3, Clean Architecture/MVVM)
**Platform:** Native Android, Kotlin, Jetpack Compose, Material 3, Room, Coroutines/Flow, WorkManager, AlarmManager, Jetpack Glance (home-screen widgets)
**Privacy:** 100% offline. No `INTERNET`, no accounts, no analytics, no cloud, no location permission, no SMS permission.
**Primary test device:** Infinix, 6.78" AMOLED, 1080×2436 (20:9), centered punch-hole camera, rounded corners, XOS 14.5. **Secondary:** a tablet the owner will buy soon.
**New in v5.0:** repaired UI/UX and a new "Clay Noor" design system; AMOLED dark theme; smooth local animations; performance work; **Namaz (prayer) times with mosque names and jamaat times**; **five home-screen widgets**; true phone/tablet adaptive layout; onboarding; diagnostics screen; hardening of everything that "looks done but doesn't work".

> **How to read this file.** §0 tells you (the implementing model) how to work. §1–§3 describe what exists, what is wrong and the binding decisions. §4–§11 are design, UX, adaptive layout and performance. §12 is the Namaz (prayer) module with mosque names and jamaat times. §13 is the five home-screen widgets. §14 is the database (v6) and settings store. §15 is finance correctness and hardening. §16 is permissions/manifest/build. §17 tests. §18 the phases with gates. §19 the prompts to paste into AI Studio. Appendices list files, strings, limitations and the owner's QA script. Code blocks are **reference implementations**: reconcile names with the real repository, keep the logic. Before this document was finalised, the pure-Kotlin code in it (prayer engine, jamaat resolver, alarm planner, prayer settings, Qibla, Zakat/Nisab math, installment splitter, CSV writer, backup crypto) was compiled exactly as written and run against 94 automated checks, and the colour tokens in §5.1 were checked against all 60 contrast pairs of §17.1 in light, dark and AMOLED. Android-specific code (Compose, Glance, Room, alarms) could not be compiled in this environment — that is why §0 tells the implementing model to build after every file group and fix API differences without removing features.

> **Quick start for the owner:** (1) put this file in the project root as `Hisaab_Do_Bhai_Master_Specification.md` (replace the old one) next to `Up_Until_Now.md`; (2) paste the **master prompt** from §19.1 into Google AI Studio; (3) after each phase passes its gate, paste the matching **phase prompt** from §19.2. If something still looks wrong, send screenshots — they override the hypotheses in §2.

## Table of Contents

* 0. Rules for the Implementing Model (read twice)
* 1. Current State Snapshot (facts from `Up_Until_Now.md` — treat as the baseline to verify, not as gospel)
* 2. Why the App "Doesn't Look or Work Right" — Diagnosis and Mandatory Defect Sweep
* 3. Decisions Register (binding defaults)
* 4. Target Devices and Layout Profile
* 5. Design System v5 — "Clay Noor"
* 6. Component Library and Motion System (all local, no servers)
* 7. Adaptive Navigation and Panes
* 8. Screen-by-Screen UX Specification
* 9. Icons
* 10. Performance and Architecture Cleanup
* 11. Accessibility, Localization and Polish Checklist
* 12. Namaz (Prayer) Times Module — with Mosque Name + Jamaat Time on Every Row
* 13. Home-Screen Widgets (Jetpack Glance) — five widgets
* 14. Data Layer — Database v6 (additive only), Settings Store, Migration
* 15. Finance Correctness and Hardening (things that "look done" but must be proven)
* 16. Permissions, Manifest, Build
* 17. Test Plan (write the tests, run them, report real numbers)
* 18. Phased Plan (one phase per AI Studio response; do not start the next phase until the gate passes)
* 19. Prompts to Paste into Google AI Studio
* 20. Final Product Rule
* Appendix A — New and changed files (checklist)
* Appendix B — New string keys (add to `res/values/strings.xml`; wording may be refined, keys must exist)
* Appendix C — Deliberately not included (be honest in README and the final report)
* Appendix D — Owner's manual QA script on the Infinix phone (after Phase 3, 6 and 9)
* Appendix E — Questions the owner can answer later (the work does not wait for them)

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

## 5. Design System v5 — "Clay Noor"

**Concept:** warm sand paper, deep emerald ink, saffron-gold highlights, terracotta for spending. Surfaces feel like soft clay: gentle vertical tone, a light top-left rim, a soft bottom shadow — **not** hairline-bordered boxes. Calm, trustworthy, a little cultural (a mosque/crescent motif appears only in the prayer module and the empty-state art), never kitschy.

### 5.1 Color tokens (`app/src/main/java/com/example/ui/theme/HisaabColors.kt`)

```kotlin
package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class HisaabColors(
    val canvas: Color, val surface: Color, val surfaceRaised: Color, val surfaceSunken: Color,
    val ink: Color, val inkSecondary: Color, val outline: Color, val outlineStrong: Color,
    val primary: Color, val onPrimary: Color, val primaryContainer: Color, val onPrimaryContainer: Color,
    val accent: Color, val onAccent: Color, val accentContainer: Color,
    val income: Color, val expense: Color, val transfer: Color, val debt: Color,
    val committee: Color, val charity: Color, val prayer: Color,
    val warning: Color, val error: Color, val success: Color,
    val heroTop: Color, val heroBottom: Color, val onHero: Color, val onHeroSecondary: Color,
    val isDark: Boolean
)

val HisaabLight = HisaabColors(
    canvas = Color(0xFFF3ECDF), surface = Color(0xFFFAF6EC), surfaceRaised = Color(0xFFFFFDF7), surfaceSunken = Color(0xFFE9DFCC),
    ink = Color(0xFF26201A), inkSecondary = Color(0xFF625748), outline = Color(0xFFD9CCB6), outlineStrong = Color(0xFFB9A98C),
    primary = Color(0xFF1F6B4F), onPrimary = Color(0xFFFFFFFF), primaryContainer = Color(0xFFD3EADB), onPrimaryContainer = Color(0xFF0D3526),
    accent = Color(0xFFD9A02B), onAccent = Color(0xFF2A1E00), accentContainer = Color(0xFFF6E3B0),
    income = Color(0xFF2B7A56), expense = Color(0xFFB4492B), transfer = Color(0xFF3F5F8A), debt = Color(0xFF8A5F16),
    committee = Color(0xFF6A4C93), charity = Color(0xFFA8476B), prayer = Color(0xFF1B6A73),
    warning = Color(0xFF8F5B00), error = Color(0xFFB3261E), success = Color(0xFF2B7A56),
    heroTop = Color(0xFF1F6B4F), heroBottom = Color(0xFF134733), onHero = Color(0xFFFFFFFF), onHeroSecondary = Color(0xFFD7EBDF),
    isDark = false
)

val HisaabDark = HisaabColors(
    canvas = Color(0xFF14110E), surface = Color(0xFF1D1914), surfaceRaised = Color(0xFF27221B), surfaceSunken = Color(0xFF0E0C0A),
    ink = Color(0xFFF2EBDD), inkSecondary = Color(0xFFBDB1A0), outline = Color(0xFF3A332A), outlineStrong = Color(0xFF5A4F41),
    primary = Color(0xFF7FD1A8), onPrimary = Color(0xFF06281B), primaryContainer = Color(0xFF1B4A38), onPrimaryContainer = Color(0xFFCFEFDD),
    accent = Color(0xFFE8B84A), onAccent = Color(0xFF2A1E00), accentContainer = Color(0xFF4A3A10),
    income = Color(0xFF6FD3A0), expense = Color(0xFFF0907A), transfer = Color(0xFF8FB1E3), debt = Color(0xFFE3B866),
    committee = Color(0xFFC4A8EE), charity = Color(0xFFEE9DBA), prayer = Color(0xFF7CCBD6),
    warning = Color(0xFFF2B65A), error = Color(0xFFF2B8B5), success = Color(0xFF6FD3A0),
    heroTop = Color(0xFF1F5A44), heroBottom = Color(0xFF123B2D), onHero = Color(0xFFF4F1E8), onHeroSecondary = Color(0xFFC9D8CF),
    isDark = true
)

/** True black for AMOLED. Same semantic colors as HisaabDark; only the neutral layers change. */
val HisaabAmoled = HisaabDark.copy(
    canvas = Color(0xFF000000), surface = Color(0xFF0D0C0A), surfaceRaised = Color(0xFF171512), surfaceSunken = Color(0xFF000000),
    outline = Color(0xFF2B261F), heroTop = Color(0xFF17402F), heroBottom = Color(0xFF0A1F17)
)

val LocalHisaabColors = staticCompositionLocalOf { HisaabLight }

fun HisaabColors.toMaterial(): ColorScheme =
    if (isDark) darkColorScheme(
        primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        secondary = accent, onSecondary = onAccent, secondaryContainer = accentContainer, onSecondaryContainer = ink,
        background = canvas, onBackground = ink, surface = surface, onSurface = ink,
        surfaceVariant = surfaceSunken, onSurfaceVariant = inkSecondary,
        outline = outlineStrong, outlineVariant = outline, error = error, onError = Color(0xFF3B0A07)
    ) else lightColorScheme(
        primary = primary, onPrimary = onPrimary, primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
        secondary = accent, onSecondary = onAccent, secondaryContainer = accentContainer, onSecondaryContainer = ink,
        background = canvas, onBackground = ink, surface = surface, onSurface = ink,
        surfaceVariant = surfaceSunken, onSurfaceVariant = inkSecondary,
        outline = outlineStrong, outlineVariant = outline, error = error, onError = Color.White
    )

/** Convenience accessor: HisaabTheme.colors.income */
object HisaabTheme { val colors: HisaabColors @androidx.compose.runtime.Composable get() = LocalHisaabColors.current }
```

> **Naming note:** this file defines `object HisaabTheme` for token access. Name the theme *composable* `HisaabAppTheme` (below) so the two never collide. Update existing call sites accordingly.

**Rules:** no `Color(0x…)` outside `ui/theme/`. Never use `accent` as a text color on `canvas`/`surface` (it is a *fill* with `onAccent` text). Lime (`#EEF773`) is retired. Money colors are always paired with a sign, a label and/or an icon (never color alone).

### 5.2 Theme composable (`HisaabAppTheme.kt`)

```kotlin
package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun HisaabAppTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    amoled: Boolean = true,
    useWallpaperColors: Boolean = false,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val dark = when (mode) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.LIGHT -> false; ThemeMode.DARK -> true }
    val tokens = when { !dark -> HisaabLight; amoled -> HisaabAmoled; else -> HisaabDark }
    val context = LocalContext.current
    val scheme = if (useWallpaperColors && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else tokens.toMaterial()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as android.app.Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(
        LocalHisaabColors provides tokens,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(colorScheme = scheme, typography = HisaabTypography, shapes = HisaabShapes, content = content)
    }
}
```
`MainActivity` must call `enableEdgeToEdge()` before `setContent`, and **the status-bar band always shows the canvas color** (no gradient behind the camera cut-out).

### 5.3 Spacing, radii, elevation, motion tokens (`HisaabDimens.kt`)

```kotlin
package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

object Space { val xs = 4.dp; val s = 8.dp; val m = 12.dp; val l = 16.dp; val xl = 24.dp; val xxl = 32.dp; val xxxl = 48.dp }
object Radius { val s = 12.dp; val m = 16.dp; val l = 20.dp; val xl = 28.dp; val pill = 999.dp }
object Elev { val card = 3.dp; val raised = 6.dp; val sheet = 12.dp }
object Sizes {
    val minTouch = 48.dp; val fab = 64.dp; val navBar = 72.dp; val topBar = 56.dp
    val maxFormWidth = 640.dp; val maxContentWidth = 1200.dp; val maxDialogWidth = 560.dp
}
val HisaabShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp), extraLarge = RoundedCornerShape(28.dp)
)
object Motion {
    const val FAST = 120; const val NORMAL = 220; const val SLOW = 360
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Standard = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    fun <T> pressSpring() = spring<T>(dampingRatio = 0.6f, stiffness = 900f)
    fun <T> settleSpring() = spring<T>(dampingRatio = 0.8f, stiffness = 380f)
}
val LocalReduceMotion = compositionLocalOf { false }

/** Horizontal screen padding by window class. Never less than 16.dp (rounded display corners). */
fun screenPadding(cls: WindowClass) = when (cls) { WindowClass.Compact -> 16.dp; WindowClass.Medium -> 24.dp; WindowClass.Expanded -> 32.dp }
```

### 5.4 Typography (`HisaabType.kt`) — numbers align, titles breathe

```kotlin
package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val Base = FontFamily.Default          // system font: offline, supports Urdu fallback
private const val TNUM = "tnum"               // tabular figures so amounts align

val HisaabTypography = Typography(
    displayLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 52.sp, letterSpacing = (-0.02).em, fontFeatureSettings = TNUM),
    displayMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 42.sp, letterSpacing = (-0.01).em, fontFeatureSettings = TNUM),
    headlineMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.01.em),
    titleSmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.01.em),
    labelMedium = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.02.em),
    labelSmall = TextStyle(fontFamily = Base, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.02.em)
)

/** Amount styles — always tabular. Use these for every money figure. */
object AmountStyle {
    val hero = TextStyle(fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 48.sp, letterSpacing = (-0.02).em, fontFeatureSettings = TNUM)
    val large = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp, fontFeatureSettings = TNUM)
    val row = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, fontFeatureSettings = TNUM)
    val small = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = TNUM)
}
```
Rules: never fix text heights; every `Text` that can overflow sets `maxLines` + `overflow = Ellipsis` *or* wraps; support font scale 200%. Urdu text uses the same styles with `lineHeight` ×1.2 (Nastaliq needs room) — apply via `LocalLayoutDirection`/locale check helper `urduAdjusted()`.

### 5.5 Window class helper (`WindowClass.kt`)

```kotlin
package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

enum class WindowClass { Compact, Medium, Expanded }

@Composable
fun rememberWindowClass(): WindowClass {
    val w = LocalConfiguration.current.screenWidthDp
    return when { w < 600 -> WindowClass.Compact; w < 840 -> WindowClass.Medium; else -> WindowClass.Expanded }
}
@Composable
fun isShortHeight(): Boolean = LocalConfiguration.current.screenHeightDp < 480
```
(If the project already depends on `androidx.compose.material3:material3-window-size-class`, you may use `calculateWindowSizeClass` instead — same breakpoints.)

---

## 6. Component Library and Motion System (all local, no servers)

All files live in `app/src/main/java/com/example/ui/components/` unless noted. Build these **before** redesigning screens, then migrate screens to them. Every existing ad-hoc card/button/dialog is replaced by these.

### 6.1 Haptics (`HisaabHaptics.kt`)

```kotlin
package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

class HisaabHaptics(private val view: View, private val enabled: () -> Boolean) {
    fun tick() { if (enabled()) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    fun confirm() {
        if (!enabled()) return
        view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK)
    }
    fun reject() {
        if (!enabled()) return
        view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)
    }
}

val LocalHaptics = compositionLocalOf<HisaabHaptics?> { null }

/** Provide once in MainActivity's setContent; `enabled` reads the Settings → Haptics switch. */
@Composable
fun rememberHaptics(enabled: () -> Boolean): HisaabHaptics {
    val view = LocalView.current
    return remember(view) { HisaabHaptics(view, enabled) }
}
```
Haptic map: keypad digit = `tick`, successful save/confirm = `confirm`, validation error = `reject`. Settings has a "Haptic feedback" switch (default ON). **No sounds.**

### 6.2 Clay surface modifier and card (`ClaySurface.kt`)

```kotlin
package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.example.ui.theme.*

/** Soft clay look: tonal fill + light top-left rim + soft bottom shadow. Use on TOP-LEVEL cards only (D-16). */
@Composable
fun Modifier.clay(
    shape: Shape = RoundedCornerShape(Radius.l),
    elevation: Dp = Elev.card,
    color: Color = HisaabTheme.colors.surfaceRaised,
    rim: Boolean = true
): Modifier {
    val dark = HisaabTheme.colors.isDark
    val rimBrush = remember(dark) {
        Brush.linearGradient(listOf(
            Color.White.copy(alpha = if (dark) 0.10f else 0.85f),
            Color.Transparent,
            Color.Black.copy(alpha = if (dark) 0.35f else 0.06f)
        ))
    }
    return this
        .shadow(elevation, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.22f))
        .clip(shape)
        .background(color)
        .then(if (rim) Modifier.border(1.dp, rimBrush, shape) else Modifier)   // import androidx.compose.ui.unit.dp
}

/** Tonal flat surface for list rows (no shadow). */
@Composable
fun Modifier.flatSurface(shape: Shape = RoundedCornerShape(Radius.m), color: Color = HisaabTheme.colors.surface): Modifier =
    this.clip(shape).background(color)

@Composable
fun rememberPressScale(source: InteractionSource, pressedScale: Float = 0.97f): State<Float> {
    val pressed by source.collectIsPressedAsState()
    val reduce = LocalReduceMotion.current
    return animateFloatAsState(if (pressed && !reduce) pressedScale else 1f, Motion.pressSpring(), label = "pressScale")
}

@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = HisaabTheme.colors.surfaceRaised,
    elevation: Dp = Elev.card,
    contentPadding: PaddingValues = PaddingValues(Space.l),
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction)
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(Radius.l)
    Column(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }          // draw-phase only: no recomposition
            .clay(shape, elevation, color)
            .then(if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = LocalIndication.current) { haptics?.tick(); onClick() } else Modifier)
            .padding(contentPadding),
        content = content
    )
}
```
### 6.3 Buttons (`ClayButton.kt`)

Spec (implement with `Surface`/`Box` + `clickable` + `rememberPressScale`, min height **52.dp** primary, **48.dp** secondary):

| Variant | Container | Content | Use |
|---|---|---|---|
| `Primary` | `primary` | `onPrimary` | Save / Confirm |
| `Tonal` | `primaryContainer` | `onPrimaryContainer` | Secondary actions |
| `Quiet` | transparent + 1.dp `outline` | `ink` | Cancel / low emphasis |
| `Danger` | `error` (light) / `errorContainer` | white / dark | Delete / Reverse (always behind a confirm) |
| `Accent` | `accent` | `onAccent` | Prayer / highlights only |

Rules: full-pill shape (`Radius.pill`); `loading: Boolean` shows a 20.dp `CircularProgressIndicator(strokeWidth=2.dp)` **and disables the button** (prevents double submit); `enabled=false` shows 38% alpha and, where the reason is not obvious, a helper text under the button; label always visible (no icon-only primary buttons); `haptics.confirm()` on success path is called by the ViewModel result handler, not on tap.

### 6.4 Animated amount (`AnimatedAmountText.kt`)

```kotlin
package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.example.ui.theme.*

/** Counts from the previous value to the new one. Display-only animation: the final frame is the exact Long. */
@Composable
fun AnimatedAmountText(
    paisa: Long,
    hidden: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    format: (Long) -> String                       // pass { PkrFormatter.format(it) } (adapt to the real signature)
) {
    if (hidden) { Text("₨ ••••••", style = style, color = color, modifier = modifier); return }
    val reduce = LocalReduceMotion.current
    var shown by remember { mutableLongStateOf(paisa) }
    LaunchedEffect(paisa) {
        if (reduce || shown == paisa) { shown = paisa; return@LaunchedEffect }
        val start = shown
        Animatable(0f).animateTo(1f, tween(Motion.SLOW, easing = Motion.Emphasized)) {
            shown = start + ((paisa - start).toDouble() * value).toLong()
        }
        shown = paisa
    }
    Text(format(shown), style = style, color = color, modifier = modifier, maxLines = 1)
}
```
Use `AnimatedAmountText` for: Home hero balance, month income/expense, account balances, Karz outstanding, Kameti recorded total. Plain `Text` for list rows.

### 6.5 Shimmer, stagger, success check (`Motion.kt` in `ui/components/`)

```kotlin
package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/** Loading placeholder. Only call while actually loading (an idle infinite animation wastes battery). */
@Composable
fun Modifier.shimmer(): Modifier {
    val c = HisaabTheme.colors
    if (LocalReduceMotion.current) return this.background(c.surfaceSunken, RoundedCornerShape(Radius.s))
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "x")
    val base = c.surfaceSunken; val hi = c.surface
    return this.drawBehind {
        val w = size.width
        val startX = -w + 2f * w * x
        drawRect(Brush.linearGradient(listOf(base, hi, base), Offset(startX, 0f), Offset(startX + w, 0f)))
    }
}

class EntranceTracker { val played = mutableSetOf<Int>() }

/** Fade + rise on first appearance. Pass one EntranceTracker per screen (remember{}) so scrolling doesn't replay it. */
@Composable
fun Modifier.staggeredEntrance(index: Int, tracker: EntranceTracker): Modifier {
    if (LocalReduceMotion.current || tracker.played.contains(index)) return this
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceAtMost(8) * 40L)
        p.animateTo(1f, tween(Motion.NORMAL, easing = Motion.Emphasized))
        tracker.played.add(index)
    }
    return this.graphicsLayer { alpha = p.value; translationY = (1f - p.value) * 24.dp.toPx() }
}

@Composable
fun SuccessCheck(modifier: Modifier = Modifier.size(64.dp), color: Color = HisaabTheme.colors.success) {
    val p = remember { Animatable(0f) }
    val reduce = LocalReduceMotion.current
    LaunchedEffect(Unit) { if (reduce) p.snapTo(1f) else p.animateTo(1f, tween(450, easing = Motion.Emphasized)) }
    Canvas(modifier) {
        drawCircle(color.copy(alpha = 0.15f * p.value))
        val path = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.52f)
            lineTo(size.width * 0.44f, size.height * 0.67f)
            lineTo(size.width * 0.74f, size.height * 0.36f)
        }
        val measure = PathMeasure().apply { setPath(path, false) }
        val seg = Path()
        measure.getSegment(0f, measure.length * p.value, seg, true)
        drawPath(seg, color, style = Stroke(width = size.minDimension * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
```

### 6.6 Reduced motion (`ReducedMotion.kt`)
`MainActivity` computes `reduceMotion = (Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) || settings.reduceMotion` and passes it to `HisaabAppTheme`. Every animation in §6 and §7 already checks `LocalReduceMotion`.

### 6.7 Transition catalogue (all must be implemented, all local)

| Where | Animation | Spec |
|---|---|---|
| App start | Android 12 SplashScreen → fade into Home | `androidx.core:core-splashscreen`; icon = launcher foreground; background = canvas color; hold only until first DB read |
| Bottom-tab ↔ tab | Fade-through | outgoing `fadeOut(90ms)`, incoming `fadeIn(210ms, delay 90ms)` + 2% scale-up |
| Push (list → detail/form screen) | Shared-axis X | `slideInHorizontally(tween(260, Emphasized)) { it / 12 } + fadeIn`; pop reverses; predictive-back enabled (`android:enableOnBackInvokedCallback="true"`) |
| Bottom sheets | System drag + scrim | `ModalBottomSheet` default; content fades in 80 ms after expand |
| Cards on Home | Staggered entrance | §6.5, first composition only |
| Balance & totals | Count-up | §6.4 |
| Press feedback | Scale 0.97 spring | §6.2 |
| Toggle / chip / tab selection | `animateColorAsState` 160 ms + indicator slide | |
| List insert/remove/reorder | `Modifier.animateItem()` (or `animateItemPlacement()`), `fadeIn/Out` | |
| Save success | `SuccessCheck` + snackbar text + `haptics.confirm()` | animation is never the only signal |
| Prayer "current" highlight | Indicator pill slides between rows (`animateDpAsState` offset) | §12.5 |
| Next-prayer countdown | Text updates once per minute with `AnimatedContent` slide-up digit change | |
| Progress bars/rings | `animateFloatAsState(tween(600))` from 0 on first show | |
| Empty states | Gentle 3 s float of the icon (translationY ±4 dp) — stops when screen not resumed | |

```kotlin
// ui/navigation/HisaabTransitions.kt
object HisaabTransitions {
    val tabEnter = fadeIn(tween(210, delayMillis = 90)) + scaleIn(tween(210, delayMillis = 90), initialScale = 0.98f)
    val tabExit = fadeOut(tween(90))
    val pushEnter = slideInHorizontally(tween(260, easing = Motion.Emphasized)) { it / 12 } + fadeIn(tween(220))
    val pushExit = fadeOut(tween(120))
    val popEnter = fadeIn(tween(220))
    val popExit = slideOutHorizontally(tween(220, easing = Motion.Emphasized)) { it / 12 } + fadeOut(tween(160))
}
```
(Wire into `NavHost(enterTransition=…, exitTransition=…, popEnterTransition=…, popExitTransition=…)`; for top-level tab routes use `tabEnter/tabExit`. When `LocalReduceMotion` is true use `EnterTransition.None/ExitTransition.None`.)

### 6.8 Bottom-sheet form wrapper (`HisaabSheet.kt`)

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisaabSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = HisaabTheme.colors.surfaceRaised,
        shape = RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Space.l)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding().imePadding()
                .padding(bottom = Space.xl),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}
```
**Form rules (every sheet/screen with inputs):** first field auto-focused when it is the amount; numeric fields use `KeyboardType.Decimal` or the app keypad; inline error text under the field (not a toast); the primary button sits at the bottom, is disabled with a visible reason until valid, shows `loading` while saving, and the sheet closes **only after** the repository returns Success; on Rejected show the reason inline and `haptics.reject()`.

---

## 7. Adaptive Navigation and Panes

### 7.1 Scaffold (`ui/navigation/AdaptiveScaffold.kt`)

```kotlin
package com.example.ui.navigation

data class NavItem(val route: String, @StringRes val label: Int, val icon: ImageVector, val selectedIcon: ImageVector)

@Composable
fun AdaptiveScaffold(
    items: List<NavItem>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    fab: @Composable () -> Unit = {},
    railHeader: @Composable ColumnScope.() -> Unit = {},   // Expanded: next-prayer strip
    content: @Composable (contentPadding: PaddingValues) -> Unit
) {
    val cls = rememberWindowClass()
    val short = isShortHeight()
    val c = HisaabTheme.colors
    if (cls == WindowClass.Compact && !short) {
        val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val barSpace = navInset + maxOf(navInset, 12.dp) + Sizes.navBar        // bar + margin + its own height
        Box(Modifier.fillMaxSize().background(c.canvas)) {
            content(PaddingValues(bottom = barSpace + Space.l))               // screens use this as LazyColumn contentPadding(bottom)
            Box(Modifier.align(Alignment.BottomEnd).padding(end = Space.l, bottom = barSpace + Space.m)) { fab() }
            FloatingNavBar(items, currentRoute, onNavigate, Modifier.align(Alignment.BottomCenter))
        }
    } else {
        Row(Modifier.fillMaxSize().background(c.canvas)) {
            HisaabRail(items, currentRoute, onNavigate, fab, railHeader, expanded = cls == WindowClass.Expanded)
            Box(Modifier.weight(1f).fillMaxHeight()) { content(PaddingValues(0.dp)) }
        }
    }
}

@Composable
private fun FloatingNavBar(items: List<NavItem>, current: String?, onNavigate: (String) -> Unit, modifier: Modifier) {
    val c = HisaabTheme.colors
    val haptics = LocalHaptics.current
    Row(
        modifier.navigationBarsPadding().padding(horizontal = Space.l, vertical = Space.m)
            .fillMaxWidth().widthIn(max = 560.dp).height(Sizes.navBar - 8.dp)
            .clay(RoundedCornerShape(Radius.pill), Elev.raised, c.surfaceRaised)
            .padding(horizontal = Space.s),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val selected = current?.startsWith(item.route) == true
            val bg by animateColorAsState(if (selected) c.primaryContainer else Color.Transparent, tween(160), label = "navBg")
            Column(
                Modifier.weight(1f).heightIn(min = Sizes.minTouch).padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(Radius.pill)).background(bg)
                    .clickable(role = Role.Tab) { haptics?.tick(); onNavigate(item.route) }
                    .semantics { this.selected = selected }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(if (selected) item.selectedIcon else item.icon, contentDescription = null,
                    tint = if (selected) c.onPrimaryContainer else c.inkSecondary)
                Text(stringResource(item.label), style = MaterialTheme.typography.labelSmall,
                    color = if (selected) c.onPrimaryContainer else c.inkSecondary, maxLines = 1)
            }
        }
    }
}
```
`HisaabRail`: Material3 `NavigationRail` (`containerColor = c.surface`) with header slot (app mark + `railHeader()`), items with icon + label **always shown**, FAB at top (`fab()`), width 80 dp (Medium) / 104 dp (Expanded). On Expanded the header shows a compact **Next prayer** pill (§12.7) so the owner always sees it.

Every screen's root must be: `Column/LazyColumn` with `Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))` (top inset) and `contentPadding(bottom = padding.calculateBottomPadding())`; and horizontally `padding(horizontal = screenPadding(cls))` + `widthIn(max = Sizes.maxContentWidth)` centered on Expanded.

### 7.2 List–detail pane (`ListDetailPane.kt`)

```kotlin
@Composable
fun ListDetailPane(
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    list: @Composable () -> Unit,
    detail: @Composable (Long) -> Unit,
    emptyDetail: @Composable () -> Unit
) {
    val cls = rememberWindowClass()
    if (cls == WindowClass.Expanded) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(0.42f).fillMaxHeight()) { list() }
            Box(Modifier.width(1.dp).fillMaxHeight().background(HisaabTheme.colors.outline))
            Box(Modifier.weight(0.58f).fillMaxHeight()) {
                AnimatedContent(selectedId, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) }, label = "detail") { id ->
                    if (id == null) emptyDetail() else detail(id)
                }
            }
        }
    } else {
        if (selectedId == null) list() else { BackHandler { onSelect(null) }; detail(selectedId) }
    }
}
```
`selectedId` is stored with `rememberSaveable` (rotation / fold safe). Use for **Ledger, Karz, Needs, Mosques (Prayer settings), Kameti**. On Expanded, selecting a list row never navigates; on Compact it opens the detail in place.

### 7.3 Deep links through the lock gate
`MainActivity` parses `intent.data` (`hisaab://add/expense`, `hisaab://add/income`, `hisaab://add/transfer`, `hisaab://add/karz`, `hisaab://needs`, `hisaab://prayer`, `hisaab://dues`, `hisaab://home`) into a `PendingDeepLink` stored in a `MutableStateFlow`. The lock gate composable shows the lock screen first; **after unlock** the nav host consumes and clears the pending link. Handle `onNewIntent`. Widgets, shortcuts and notifications all use this single path.

---

## 8. Screen-by-Screen UX Specification

General: every screen has **loading** (shimmer placeholders shaped like the content), **empty** (illustration + one clear action), **error** (message + Retry), and **content** states, driven by one `UiState<T>` (§10.2). All forms are sheets/routes per §6.8. All strings in resources.

### 8.1 Replace dialogs with sheets (inventory)
Convert these to `HisaabSheet` (or full-screen routes on Compact if they exceed ~60% height): Add/Edit Transaction (keeps the custom keypad), Transfer, Add/Edit Account, Add/Edit Category, Add Karz, Karz Repayment/Advance/Write-off, Installment Split, Add Kameti, Record Kameti Contribution, Claim Payout, Add Recurring Rule, Record Recurring Occurrence, Reserved Amount, Add Need, Convert Need→Expense, Charity Payment, Reconcile, Budget limit, Zakat wizard (full-screen), Mosque editor (§12.6). **Confirmation prompts** (Delete, Reverse, Mark fully settled, Restore, Delete all data) stay as small centered `AlertDialog`s (max width 360 dp) with the consequence stated in plain words and the primary button labelled with the action ("Delete transaction"), never "OK".

### 8.2 Home (the most important screen — hierarchy fixed)
Compact order, top to bottom:
1. **HomeTopBar** — start-aligned: greeting line ("Assalam-o-Alaikum" if a name is set, else "Hisaab Do Bhai"), date line in the format `<weekday>, <day> <Gregorian month> · <day> <Hijri month> <Hijri year>` (the Hijri part is computed per §12.4; never hard-code a date); trailing: privacy eye (48 dp), mosque icon → Prayer screen.
2. **BalanceHeroCard** — vertical gradient `heroTop→heroBottom`, label "Current balance", `AnimatedAmountText` (`AmountStyle.hero`, `onHero`), sub-line "Available after reserved money ₨X" (the old "Remaining Available" renamed), two small chips: `▲ Income this month` / `▼ Spent this month` (values from real data; hidden when privacy mode on). Decorative: a very faint large crescent/arc motif at 6% alpha in the corner (Canvas). Corner radius 28 dp.
3. **NextPrayerCard** (§12.7). If prayer is not set up: card says "See namaz times — choose your city" with a **Set up** button (no fake times).
4. **QuickActionsRow** — 4 equal tiles (Expense, Income, Transfer, Karz): 72 dp tall, icon in tinted circle + label; semantic colors expense/income/transfer/debt. 
5. **UpcomingCard** — next 7 days of due items (Karz installments/due dates, Kameti contributions, recurring occurrences, user reminders) each with a visible **Record** / **Open** button; "See calendar" link. Empty: "Nothing due this week".
6. **AccountsRow** — horizontal snap carousel; first chip "All accounts"; each account: color dot, name, type icon, `AnimatedAmountText`. Tapping filters Home's "Recent" list only (as today).
7. **MonthSummaryCard** — Income, Expenses, **Net cash flow** (transfers and committee flows excluded; a footnote shows committee flows separately); a tiny 6-bar sparkline of the last 6 months from real data. Donut appears only when ≥ 1 expense exists, with a text legend (accessibility).
8. **NeedsPreviewCard** — top 3 unbought needs (name + expected price, store), "View all".
9. **BudgetsCard** — only if budgets exist: progress bars with text ("₨3,200 left"/"₨500 over") + icon (never colour alone).
10. **RecentTransactions** — last 5, "View all".
Entrance: cards 2–10 use `staggeredEntrance`. Pull no data from anywhere but Room.

**Expanded:** `LazyVerticalGrid(GridCells.Adaptive(360.dp))`; hero spans the full row; left column: accounts, month, budgets; right column: prayer, upcoming, needs, recent. **Short landscape:** replace hero by a one-line balance bar.

### 8.3 Ledger
Pinned search field (local, debounced 250 ms) + horizontally scrollable filter chips (Date, Account, Type, Category, Amount, Linked-to). Rows are flat: category icon in tinted circle, title, `Category · Account`, right-aligned signed amount (`+`/`−` plus semantic color) and a small type label for non-income/expense types (Transfer, Karz, Committee, Charity, Adjustment). Day headers (`stickyHeader`) show the date and that day's income/expense total. Paged or bounded (`LIMIT 50` + load more). A visible **Details** chevron on every row; on Expanded the detail pane shows the transaction detail (§8.8). FAB: add transaction.

### 8.4 Karz
Top segmented control: **Owes you · You owe · Settled**. Summary strip (net receivable, net payable, overdue count) with count-up. Rows: initial-letter avatar, person, kind badge (Money / Items / Non-cash), outstanding, due-state chip (text + icon), thin settled-progress bar. Detail: header card, timeline of `debt_events` (repayments/advances/write-offs), installment table, linked transactions, actions (Record payment, Mark fully settled, Share reminder, Edit, Archive). Settlement and write-off always confirm.

### 8.5 Plans hub
Grid of tiles (2 columns Compact, 3 Medium, 4 Expanded). Each tile: icon, title, one **live** status line from real data:
Prayer times ("Next: Asr 4:41 PM"), Kameti ("2 active"), Zakat & Charity ("Last saved: <date>" or "Not calculated yet"), What I Need ("5 items"), Budgets, Recurring bills ("1 due"), Dues calendar, Reserved money, Installments, Reports/Export. Tapping navigates; no tile may lead to an unfinished screen.

### 8.6 What I Need
List of unbought needs (name, expected price, shop, optional link) with sort (newest / price). Add/Edit sheet. **Buy** → confirm sheet preloaded as an expense (account + category + final price) → on Confirm: one transaction + mark fulfilled. Link opens with `ACTION_VIEW` chooser (the app itself never uses the network). This screen feeds the **Needs widget** (§13).

### 8.7 Settings (grouped, searchable list)
Appearance (theme mode, AMOLED black, wallpaper colors, reduce motion, haptics) · Security (lock, PIN, auto-lock time, hide in recents) · **Prayer & Mosques** · **Widgets** · Reminders & Notifications · Accounts & Categories · Backup & Export · Language · About (version, privacy explanation, permissions list, **Diagnostics**, licenses). Each toggle describes its real effect in one line and is disabled with a reason if unavailable.

### 8.8 Transaction detail
Amount (hero style) + type label, date/time, account, category, notes, receipt thumbnail (graceful "file missing"), linked record (Karz/Kameti/Recurring/Need/Charity), audit lines, actions Edit / Share / Void-or-Reverse (per D-07 of §15). Void shows an **Undo** snackbar for 10 s.

### 8.9 Onboarding (first launch only; fully skippable; creates nothing without confirmation)
1. Welcome (what the app is, "your data never leaves this phone"). 2. Create first account (name, type, opening balance) — optional. 3. **Prayer setup** (city, method, Asr, optional first mosque + jamaat times) — optional. 4. Security (biometric / PIN) — optional. 5. Done → Home. Each step has **Skip** and **Back**. No sample data is ever added.

### 8.10 Empty-state component
`EmptyState(icon, title, body, actionLabel?, onAction?)`: 96 dp circular tonal medallion (concentric circles drawn on `Canvas`) with the icon, title (`titleLarge`), body (`bodyMedium`, secondary), optional primary button. Gentle float animation (§6.7). Every list/screen has a specific message (e.g. Ledger: "No transactions yet — add your first one").

### 8.11 Diagnostics (Settings → About)
Shows: app version/build, Room schema version, per-table row counts, notification permission/exact-alarm status, last backup result, widget count, scheduled-alarm count, last 50 log lines (**no PII**: exception class + top frames only), and buttons **Copy report** (to clipboard on tap only) and **Run self-check** (§15.8). This is how the owner can show problems to the AI model without exposing finances.

---

## 9. Icons

### 9.1 Library
Use `androidx.compose.material:material-icons-extended` (R8 strips unused icons in release). Create one registry `ui/theme/HisaabIcons.kt` mapping semantic names to `ImageVector`s so screens never import raw `Icons.*`. If a symbol does not resolve, pick the nearest equivalent and log it in `brain.md`.

| Semantic | Icon | Semantic | Icon |
|---|---|---|---|
| Home | `Home` | Ledger | `ReceiptLong` |
| Karz | `Handshake` | Plans | `Dashboard` |
| Settings | `Settings` | Add | `Add` |
| Expense | `ArrowUpward` (tint expense) | Income | `ArrowDownward` (tint income) |
| Transfer | `SwapHoriz` | Cash | `Payments` |
| Bank | `AccountBalance` | Savings | `Savings` |
| Wallet | `AccountBalanceWallet` | Kameti | `Groups` |
| Zakat/Charity | `VolunteerActivism` | Needs | `ShoppingBag` |
| Budget | `PieChart` | Recurring | `Repeat` |
| Calendar | `CalendarMonth` | Reserved | `Shield` |
| Reminder | `NotificationsActive` | Bell off | `NotificationsOff` |
| Backup | `Backup` | Restore | `Restore` |
| Export | `FileDownload` | Eye / hidden | `Visibility` / `VisibilityOff` |
| Fingerprint | `Fingerprint` | Search | `Search` |
| Filter | `FilterList` | Undo | `Undo` |
| Share | `Share` | Edit / Delete | `Edit` / `Delete` |
| Qibla | `Explore` | Location | `LocationCity` |
| Widgets | `Widgets` | Theme | `Palette` |
| Dark | `DarkMode` | Language | `Language` |
| Info / Warning | `Info` / `WarningAmber` | Receipt photo | `PhotoLibrary` |

**Category icons (offer in the category picker):** Food `Restaurant`, Groceries `ShoppingBasket`, Fuel `LocalGasStation`, Mobile load `PhoneAndroid`, Electricity `Bolt`, Gas `LocalFireDepartment`, Water `WaterDrop`, Internet `Wifi`, Rent `HomeWork`, Transport `DirectionsBus`, Medical `MedicalServices`, Education `School`, Clothes `Checkroom`, Gift `CardGiftcard`, Salary `Work`, Sadqah `Inventory2`, plus custom **Chai** and **Mosque** below. Never use brand logos.

### 9.2 Custom vector drawables (`res/drawable/`)

`ic_mosque.xml` (used for prayer/mosque everywhere):
```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="#FF000000" android:fillType="evenOdd"
        android:pathData="M12,2.5 C9.6,4.4 8,6.2 8,8.2 L8,10.5 L16,10.5 L16,8.2 C16,6.2 14.4,4.4 12,2.5 Z M5,10.5 L19,10.5 L19,20.5 L5,20.5 Z M10.2,20.5 L10.2,16.2 C10.2,14.9 11,14.2 12,14.2 C13,14.2 13.8,14.9 13.8,16.2 L13.8,20.5 Z M2.5,20.5 L2.5,8.5 L3.75,6 L5,8.5 L5,20.5 Z M19,20.5 L19,8.5 L20.25,6 L21.5,8.5 L21.5,20.5 Z"/>
</vector>
```
`ic_chai.xml`:
```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="#FF000000"
        android:pathData="M4,10 H17 V15 C17,17.8 14.8,20 12,20 H9 C6.2,20 4,17.8 4,15 Z"/>
    <path android:strokeColor="#FF000000" android:strokeWidth="1.6" android:strokeLineCap="round"
        android:pathData="M17,12 H18.5 A2,2 0 0 1 18.5,16 H17"/>
    <path android:strokeColor="#FF000000" android:strokeWidth="1.5" android:strokeLineCap="round"
        android:pathData="M8,3.5 C7,5 9,6 8,7.5 M12,3.5 C11,5 13,6 12,7.5"/>
</vector>
```
Use with `painterResource(R.drawable.ic_mosque)` + `tint`. After creating them, **render each in an `@Preview` at 24/48/96 dp and fix any path that looks wrong** (record in `brain.md`).

### 9.3 App icon and splash
* **Adaptive icon** (`res/mipmap-anydpi-v26/ic_launcher.xml` + `ic_launcher_round.xml`):
```xml
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background"/>
    <foreground android:drawable="@drawable/ic_launcher_foreground"/>
    <monochrome android:drawable="@drawable/ic_launcher_monochrome"/>
</adaptive-icon>
```
`res/values/ic_launcher_background.xml`: `<color name="ic_launcher_background">#F3ECDF</color>`.
`res/drawable/ic_launcher_foreground.xml` (108×108 viewport, artwork inside the 66 dp safe zone): an emerald ledger booklet with a gold coin and two ledger lines (no rupee glyph — it cannot be drawn reliably as a path):
```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#1F6B4F" android:pathData="M38,30 H70 A4,4 0 0 1 74,34 V76 A4,4 0 0 1 70,80 H38 A4,4 0 0 1 34,76 V34 A4,4 0 0 1 38,30 Z"/>
    <path android:fillColor="#134733" android:pathData="M38,30 H43 V80 H38 A4,4 0 0 1 34,76 V34 A4,4 0 0 1 38,30 Z"/>
    <path android:fillColor="#D9A02B" android:pathData="M57,41 A11,11 0 1 1 56.99,41 Z"/>
    <path android:strokeColor="#2A1E00" android:strokeWidth="2" android:strokeLineCap="round" android:pathData="M52,50 H62 M52,55 H62"/>
    <path android:strokeColor="#F3ECDF" android:strokeWidth="2.2" android:strokeLineCap="round" android:pathData="M48,68 H66 M48,73 H62"/>
</vector>
```
`ic_launcher_monochrome.xml`: same geometry, every `fillColor`/`strokeColor` = `#FF000000`, no second tone. Verify at 48 dp and with a circle/squircle mask.
* **Splash:** `Theme.SplashScreen` with `windowSplashScreenBackground = @color/ic_launcher_background`, `windowSplashScreenAnimatedIcon = @drawable/ic_launcher_foreground`, `postSplashScreenTheme = @style/Theme.Hisaab`; `installSplashScreen()` before `super.onCreate`; keep the splash until the first settings/lock state is read (`setKeepOnScreenCondition`) but never longer than 700 ms.

---

## 10. Performance and Architecture Cleanup

### 10.1 Split the God-classes (incremental — keep the app working at every step)
1. Create per-area repositories next to `HisaabRepository`: `AccountRepository, TransactionRepository, KarzRepository, KametiRepository, ZakatCharityRepository, NeedsRepository, RecurringRepository, PrayerRepository, SettingsRepository, BackupRepository`. Move code **without changing behaviour**; `HisaabRepository` temporarily delegates, then is deleted when empty.
2. Split `HisaabDao` into `AccountDao, TransactionDao, DebtDao, KametiDao, CharityZakatDao, NeedDao, RecurringDao, PrayerDao, AuditDao` (all registered in the same `@Database`; **no schema change** from this split).
3. Create one ViewModel per screen (`HomeViewModel, LedgerViewModel, KarzViewModel, PlansViewModel, NeedsViewModel, KametiViewModel, ZakatViewModel, PrayerViewModel, SettingsViewModel, ...`). Each exposes **one** `StateFlow<UiState<ScreenData>>` built from **narrow** flows. `HisaabViewModel` shrinks to cross-cutting state (lock, theme, privacy mode) and is removed if it becomes empty.
4. Do it in this order: Home, Ledger, Karz, then the rest. Run tests after each.

### 10.2 UiState pattern (`ui/viewmodel/UiState.kt`)

```kotlin
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Content<T>(val data: T) : UiState<T>
    data class Error(val reason: String) : UiState<Nothing>
}

fun <T> Flow<T>.toUiState(scope: CoroutineScope, isEmpty: (T) -> Boolean = { false }): StateFlow<UiState<T>> =
    map<T, UiState<T>> { if (isEmpty(it)) UiState.Empty else UiState.Content(it) }
        .catch { emit(UiState.Error(it.javaClass.simpleName)) }          // never put exception messages (may contain data) in UI/logs
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
```

### 10.3 Database and query performance
* Index the hot paths (add via migration if missing, never duplicate): `transactions(accountId, dateEpochMs)`, `transactions(categoryId)`, `transactions(type)`, `transactions(voidedAtEpochMs)`, `debt_events(debtId)`, `kameti_contribution(dueDateEpochDay)`, `recurring_occurrences(dateEpochDay)`.
* Totals/balances are computed in SQL (`SUM … GROUP BY`) — not by loading all rows and looping in Kotlin.
* Ledger: bounded queries (`LIMIT/OFFSET` or Paging 3 if already a dependency); search debounced 250 ms; filters combined into **one** SQL query with optional parameters.
* After every `.map {}` that builds UI models use `distinctUntilChanged()`; heavy mapping uses `flowOn(Dispatchers.Default)`.
* All Room work off the main thread (suspend DAOs / Flow). No `runBlocking`.

### 10.4 Compose performance
* `collectAsStateWithLifecycle()` everywhere; hoist state; pass stable immutable UI models (`@Immutable`), `key = { it.id }` in lazy lists, `contentType` for mixed lists.
* Animate with `graphicsLayer {}` / `drawBehind {}` lambdas (draw phase), not by recomposing.
* Shadows only on top-level cards (D-16); no `Modifier.blur`; infinite animations only while loading or visible (shimmer, empty-state float).
* Cache chart paths with `drawWithCache`; charts take pre-aggregated data.
* Receipt thumbnails: decode with `BitmapFactory.Options.inSampleSize` on `Dispatchers.IO` (`produceState`), no image library, no network.
* Check the Kotlin compiler version; with Kotlin ≥ 2.0.20 *strong skipping* is on by default. Otherwise annotate UI models `@Immutable`/`@Stable`.

### 10.5 Startup and build
* `installSplashScreen()`; open the database lazily on `Dispatchers.IO`; defer WorkManager/alarm scheduling until after the first frame (`LaunchedEffect` in the root composable); no synchronous preference reads in `Application.onCreate` beyond the lock/theme flags.
* Debug builds enable `StrictMode` (thread + VM policy, `penaltyLog`).
* Release: `isMinifyEnabled = true`, `isShrinkResources = true`; keep Room/Glance/biometric consumer rules; run `:app:assembleRelease` and fix any shrinker crash before declaring done.
* Optional (Phase 9, only if the tooling is available): Baseline Profile. Do not add benchmark libraries otherwise.
* Write `docs/PERF_NOTES.md` listing **how to measure** (cold start: `adb shell am start -W <package>/.MainActivity`; Layout Inspector; Profile GPU rendering). **Do not invent measurements.**

---

## 11. Accessibility, Localization and Polish Checklist

* Touch targets ≥ 48 dp; every icon-only control has `contentDescription`; toggles/tabs set semantics roles; charts have a text summary.
* Font scale to 200% without clipping (no fixed heights on text containers); verify Home, Prayer, Karz detail, sheets.
* Income/expense/debt are never conveyed by color alone (sign + label + icon).
* Contrast unit test (§17) for all text/background token pairs: body ≥ 4.5:1, large ≥ 3:1.
* RTL: `android:supportsRtl="true"`, `start/end` paddings; amounts and times isolated LTR (`\u2066…\u2069`) inside RTL text; Urdu line-height ×1.2.
* Snackbars (not toasts) for results; snackbars float above the bottom bar (use the `barSpace` from §7.1).
* Predictive back enabled; `BackHandler` closes sheets before navigating.
* Keyboard: `imePadding()` on all forms; `ImeAction.Next/Done`; focus order logical on tablet/hardware keyboard.
* Copy tone: short, plain, no jargon; amounts always with the `₨` style chosen in Settings.

---

## 12. Namaz (Prayer) Times Module — with Mosque Name + Jamaat Time on Every Row

**What the owner asked for:** "namaz times so that when I forget which prayer time is when it will be helpful. I also need to add the time and the mosque name every time, so that I know which mosque the time is being played for."

**How this spec answers it (non-negotiable behaviours):**
1. The app **calculates** the five daily prayer start times (plus sunrise) on the phone, offline, for the owner's city.
2. The owner can add **one or more mosques**, each with its own **jamaat time** per prayer (fixed clock time, or "N minutes after the prayer starts"), with an *effective-from* date so winter/summer timetable changes are kept.
3. **Every place that shows a prayer time also shows the mosque name next to the jamaat time**: Prayer screen rows, the Next-Prayer card on Home, notifications, and all prayer widgets. If no mosque time exists the UI shows a tappable **"Add mosque time"**, never a blank (D-07).
4. A single engine (`PrayerEngine`, §12.7) produces every number the UI, notifications and widgets show, so they can never disagree.

### 12.1 Scope and honesty rules
* Calculated times are **estimates** from astronomy + the chosen method. Mosques publish their own timetables; the app never claims its calculated start time is the mosque's time. The screen footer always says: *"Calculated estimate for <city> using <method>. Your mosque's timetable may differ — adjust minutes in Prayer settings or set your mosque's jamaat time."*
* **No location permission**, no GPS, no network. The owner picks a city from a built-in list or types coordinates (§12.3).
* **No azan audio is bundled** (the model cannot create audio files). Notifications use the normal system notification sound/vibration which the owner controls per channel. Do not add an "Azan sound" setting. (Listed in Appendix C as a possible future addition.)
* **No compass/sensor Qibla.** §12.11 shows a calculated bearing only.
* **Hijri date** uses the Umm al-Qura calendar from `java.time`; Pakistan often differs by 1–2 days, so there is a −2…+2 day offset setting.
* Prayer data is **not financial**, so prayer widgets and notifications show full details even when finance widgets are masked (D-09).
* Reminders for jamaat follow the **primary mosque only** (to avoid several notifications for one prayer).

### 12.2 Calculation engine (pure Kotlin, no Android imports) — `core/prayer/`

Files: `PrayerModels.kt`, `PrayerCalculator.kt`, `Qibla.kt`. These must compile and be unit-tested on the JVM.

```kotlin
// core/prayer/PrayerModels.kt
package com.example.core.prayer

import java.time.LocalDate

enum class Prayer(val key: String, val canHaveJamaat: Boolean = true, val hasStart: Boolean = true) {
    FAJR("FAJR"),
    SUNRISE("SUNRISE", canHaveJamaat = false),
    DHUHR("DHUHR"),
    ASR("ASR"),
    MAGHRIB("MAGHRIB"),
    ISHA("ISHA"),
    JUMUAH("JUMUAH", hasStart = false);          // jamaat-only slot used on Fridays in place of Dhuhr

    companion object {
        val daily: List<Prayer> = listOf(FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA)
        val fard: List<Prayer> = listOf(FAJR, DHUHR, ASR, MAGHRIB, ISHA)
        private val byKey = entries.associateBy { it.key }
        fun fromKey(key: String): Prayer? = byKey[key]
    }
}

enum class CalcMethod(val key: String, val label: String, val fajrAngle: Double, val ishaAngle: Double?, val ishaAfterMaghribMin: Int? = null) {
    KARACHI("karachi", "University of Islamic Sciences, Karachi", 18.0, 18.0),
    MWL("mwl", "Muslim World League", 18.0, 17.0),
    ISNA("isna", "ISNA (North America)", 15.0, 15.0),
    EGYPT("egypt", "Egyptian General Authority of Survey", 19.5, 17.5),
    MAKKAH("makkah", "Umm al-Qura, Makkah", 18.5, null, 90);

    companion object { fun fromKey(k: String?) = entries.firstOrNull { it.key == k } ?: KARACHI }
}

enum class AsrMadhab(val key: String, val factor: Int, val label: String) {
    HANAFI("hanafi", 2, "Hanafi (shadow = 2× object)"),
    SHAFI("shafi", 1, "Shafi / Maliki / Hanbali (shadow = 1× object)");

    companion object { fun fromKey(k: String?) = entries.firstOrNull { it.key == k } ?: HANAFI }
}

/** Minutes added to the calculated start time of each prayer (can be negative). */
data class PrayerAdjustments(
    val fajr: Int = 0, val sunrise: Int = 0, val dhuhr: Int = 0,
    val asr: Int = 0, val maghrib: Int = 0, val isha: Int = 0
) {
    fun forPrayer(p: Prayer): Int = when (p) {
        Prayer.FAJR -> fajr; Prayer.SUNRISE -> sunrise; Prayer.DHUHR, Prayer.JUMUAH -> dhuhr
        Prayer.ASR -> asr; Prayer.MAGHRIB -> maghrib; Prayer.ISHA -> isha
    }
    companion object { val NONE = PrayerAdjustments(); const val MAX_ABS = 60 }
}

/** minutes = minute-of-day (0..1439) of each START time. A prayer is absent if it cannot be computed (extreme latitudes). */
data class PrayerDay(val date: LocalDate, val minutes: Map<Prayer, Int>)
```

```kotlin
// core/prayer/PrayerCalculator.kt
package com.example.core.prayer

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Standard solar-position prayer-time algorithm (same family as the widely used PrayTimes.org method).
 * Double is allowed here ONLY because this is astronomy, never money (§0 rule 8).
 */
object PrayerCalculator {

    fun compute(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zone: ZoneId,
        method: CalcMethod = CalcMethod.KARACHI,
        madhab: AsrMadhab = AsrMadhab.HANAFI,
        adjustments: PrayerAdjustments = PrayerAdjustments.NONE
    ): PrayerDay {
        require(latitude in -90.0..90.0) { "latitude out of range" }
        require(longitude in -180.0..180.0) { "longitude out of range" }

        val tzHours = zone.rules.getOffset(date.atTime(12, 0)).totalSeconds / 3600.0
        val jd = julian(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)

        // initial guesses (hours); two refinement passes are enough (error < 1 second)
        var fajr = 5.0; var sunrise = 6.0; var dhuhr = 12.0; var asr = 13.0; var maghrib = 18.0; var isha = 18.0
        repeat(2) {
            val nFajr = sunAngleTime(jd, latitude, method.fajrAngle, fajr / 24.0, ccw = true)
            val nSunrise = sunAngleTime(jd, latitude, 0.833, sunrise / 24.0, ccw = true)
            val nDhuhr = midDay(jd, dhuhr / 24.0)
            val nAsr = asrTime(jd, latitude, madhab.factor, asr / 24.0)
            val nMaghrib = sunAngleTime(jd, latitude, 0.833, maghrib / 24.0, ccw = false)
            val nIsha = method.ishaAngle?.let { sunAngleTime(jd, latitude, it, isha / 24.0, ccw = false) } ?: Double.NaN
            fajr = nFajr; sunrise = nSunrise; dhuhr = nDhuhr; asr = nAsr; maghrib = nMaghrib; isha = nIsha
        }
        method.ishaAfterMaghribMin?.let { isha = maghrib + it / 60.0 }

        val out = LinkedHashMap<Prayer, Int>()
        fun put(p: Prayer, h: Double) {
            if (h.isNaN()) return
            val local = fix(h + tzHours - longitude / 15.0, 24.0)
            val minute = floor(local * 60.0 + 0.5).toInt() + adjustments.forPrayer(p)
            out[p] = Math.floorMod(minute, 1440)
        }
        put(Prayer.FAJR, fajr); put(Prayer.SUNRISE, sunrise); put(Prayer.DHUHR, dhuhr)
        put(Prayer.ASR, asr); put(Prayer.MAGHRIB, maghrib); put(Prayer.ISHA, isha)
        return PrayerDay(date, out)
    }

    // ---- astronomy helpers -------------------------------------------------------------

    private fun julian(year: Int, month: Int, day: Int): Double {
        var y = year; var m = month
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun fix(a: Double, b: Double): Double {
        val r = a - b * floor(a / b)
        return if (r < 0) r + b else r
    }

    private fun dsin(d: Double) = sin(Math.toRadians(d))
    private fun dcos(d: Double) = cos(Math.toRadians(d))
    private fun dtan(d: Double) = tan(Math.toRadians(d))
    private fun darcsin(x: Double) = Math.toDegrees(asin(x))
    private fun darccos(x: Double) = Math.toDegrees(acos(x))
    private fun darctan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
    private fun darccot(x: Double) = Math.toDegrees(atan(1.0 / x))

    /** returns Pair(declination in degrees, equation of time in hours) */
    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fix(357.529 + 0.98560028 * d, 360.0)
        val q = fix(280.459 + 0.98564736 * d, 360.0)
        val l = fix(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g), 360.0)
        val e = 23.439 - 0.00000036 * d
        val ra = fix(darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0, 24.0)
        val eqt = q / 15.0 - ra
        val decl = darcsin(dsin(e) * dsin(l))
        return decl to eqt
    }

    private fun midDay(jd: Double, t: Double): Double = fix(12.0 - sunPosition(jd + t).second, 24.0)

    /** time (hours, before timezone/longitude correction) when the sun is `angle` degrees below the horizon; NaN if it never is */
    private fun sunAngleTime(jd: Double, lat: Double, angle: Double, t: Double, ccw: Boolean): Double {
        if (t.isNaN()) return Double.NaN
        val decl = sunPosition(jd + t).first
        val arg = (-dsin(angle) - dsin(lat) * dsin(decl)) / (dcos(lat) * dcos(decl))
        if (arg < -1.0 || arg > 1.0) return Double.NaN
        val v = darccos(arg) / 15.0
        return midDay(jd, t) + if (ccw) -v else v
    }

    private fun asrTime(jd: Double, lat: Double, factor: Int, t: Double): Double {
        if (t.isNaN()) return Double.NaN
        val decl = sunPosition(jd + t).first
        val angle = -darccot(factor + dtan(abs(lat - decl)))
        return sunAngleTime(jd, lat, angle, t, ccw = false)
    }
}
```

```kotlin
// core/prayer/Qibla.kt
package com.example.core.prayer

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object Qibla {
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LNG = 39.8262

    /** Initial great-circle bearing in degrees clockwise from true north, 0..360. */
    fun bearingDegrees(lat: Double, lng: Double): Double {
        val p = Math.toRadians(lat)
        val kLat = Math.toRadians(KAABA_LAT)
        val dl = Math.toRadians(KAABA_LNG - lng)
        val y = sin(dl)
        val x = cos(p) * tan(kLat) - sin(p) * cos(dl)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    /** 8-point compass key: "N","NE","E","SE","S","SW","W","NW" */
    fun cardinal(deg: Double): String {
        val names = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        return names[(((deg + 22.5) % 360.0) / 45.0).toInt()]
    }

    fun distanceKm(lat: Double, lng: Double): Int {
        val r = 6371.0
        val p1 = Math.toRadians(lat); val p2 = Math.toRadians(KAABA_LAT)
        val dp = p2 - p1; val dl = Math.toRadians(KAABA_LNG - lng)
        val a = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
        return (2 * r * asin(sqrt(a))).toInt()
    }
}
```

**Reference values (computed with an independent Python port of this algorithm; use them as unit-test expectations with ±2 minute tolerance — they are for the Karachi method, Hanafi Asr, zone `Asia/Karachi`, no adjustments):**

| City (lat, lng) | Date | Fajr | Sunrise | Dhuhr | Asr | Maghrib | Isha |
|---|---|---|---|---|---|---|---|
| Karachi (24.8607, 67.0011) | 2026-10-27 | 05:19 | 06:36 | 12:16 | 16:19 | 17:55 | 19:12 |
| Karachi | 2026-06-21 | 04:14 | 05:43 | 12:34 | 17:16 | 19:24 | 20:53 |
| Karachi | 2026-12-21 | 05:51 | 07:12 | 12:30 | 16:12 | 17:48 | 19:09 |
| Lahore (31.5204, 74.3587) | 2026-10-27 | 04:53 | 06:14 | 11:46 | 15:40 | 17:18 | 18:40 |
| Lahore | 2026-06-21 | 03:19 | 04:58 | 12:04 | 17:01 | 19:11 | 20:50 |
| Islamabad (33.6844, 73.0479) | 2026-10-27 | 04:58 | 06:22 | 11:52 | 15:42 | 17:21 | 18:44 |
| Quetta (30.1798, 66.9750) | 2026-10-27 | 05:22 | 06:42 | 12:16 | 16:12 | 17:49 | 19:10 |

Qibla bearing (° from true north) and distance: Karachi **267.7°, ≈2,800 km**; Lahore **260.4°, ≈3,598 km**; Islamabad **255.9°, ≈3,528 km** (tolerance ±0.5° and ±15 km).

> **Instruction to the implementing model:** if your Kotlin output differs from this table by more than 2 minutes, the bug is in your code (typical causes: radians/degrees mix-up, longitude sign, timezone offset not applied, `fix()` implemented as plain `%`). **Do not edit the expected values to make the test pass.** Do not "improve" the algorithm.

### 12.3 City list and manual coordinates — `core/prayer/PrayerCities.kt`

This is *configuration data* (allowed by §0 rule 6). Coordinates are approximate city centres; neighbouring areas differ by roughly ≤1–2 minutes. The picker also offers **"Enter coordinates manually"** (latitude −90…90, longitude −180…180, decimal point, both required) and a visible note "Times for areas far from the city centre can differ by a few minutes".

```kotlin
// core/prayer/PrayerCities.kt
package com.example.core.prayer

data class City(val key: String, val en: String, val ur: String, val lat: Double, val lng: Double)

object PrayerCities {
    val all: List<City> = listOf(
        City("karachi", "Karachi", "کراچی", 24.8607, 67.0011),
        City("lahore", "Lahore", "لاہور", 31.5204, 74.3587),
        City("islamabad", "Islamabad", "اسلام آباد", 33.6844, 73.0479),
        City("rawalpindi", "Rawalpindi", "راولپنڈی", 33.5651, 73.0169),
        City("faisalabad", "Faisalabad", "فیصل آباد", 31.4504, 73.1350),
        City("multan", "Multan", "ملتان", 30.1575, 71.5249),
        City("hyderabad", "Hyderabad", "حیدرآباد", 25.3960, 68.3578),
        City("peshawar", "Peshawar", "پشاور", 34.0151, 71.5249),
        City("quetta", "Quetta", "کوئٹہ", 30.1798, 66.9750),
        City("gujranwala", "Gujranwala", "گوجرانوالہ", 32.1877, 74.1945),
        City("sialkot", "Sialkot", "سیالکوٹ", 32.4945, 74.5229),
        City("bahawalpur", "Bahawalpur", "بہاولپور", 29.3544, 71.6911),
        City("sargodha", "Sargodha", "سرگودھا", 32.0740, 72.6861),
        City("sukkur", "Sukkur", "سکھر", 27.7052, 68.8574),
        City("larkana", "Larkana", "لاڑکانہ", 27.5590, 68.2123),
        City("nawabshah", "Nawabshah (Shaheed Benazirabad)", "نواب شاہ", 26.2442, 68.4100),
        City("mirpurkhas", "Mirpur Khas", "میرپور خاص", 25.5276, 69.0159),
        City("abbottabad", "Abbottabad", "ایبٹ آباد", 34.1558, 73.2194),
        City("mardan", "Mardan", "مردان", 34.1989, 72.0231),
        City("mingora", "Mingora (Swat)", "مینگورہ", 34.7717, 72.3600),
        City("kohat", "Kohat", "کوہاٹ", 33.5869, 71.4414),
        City("bannu", "Bannu", "بنوں", 32.9889, 70.6056),
        City("gilgit", "Gilgit", "گلگت", 35.9208, 74.3080),
        City("muzaffarabad", "Muzaffarabad", "مظفرآباد", 34.3700, 73.4711),
        City("jhelum", "Jhelum", "جہلم", 32.9405, 73.7276),
        City("gujrat", "Gujrat", "گجرات", 32.5742, 74.0754),
        City("sheikhupura", "Sheikhupura", "شیخوپورہ", 31.7167, 73.9850),
        City("kasur", "Kasur", "قصور", 31.1187, 74.4500),
        City("sahiwal", "Sahiwal", "ساہیوال", 30.6682, 73.1114),
        City("okara", "Okara", "اوکاڑہ", 30.8138, 73.4534),
        City("rahimyarkhan", "Rahim Yar Khan", "رحیم یار خان", 28.4202, 70.2952),
        City("dgkhan", "Dera Ghazi Khan", "ڈیرہ غازی خان", 30.0489, 70.6455),
        City("khuzdar", "Khuzdar", "خضدار", 27.8000, 66.6167),
        City("turbat", "Turbat", "تربت", 26.0012, 63.0544),
        City("gwadar", "Gwadar", "گوادر", 25.1216, 62.3254),
        // outside Pakistan (for travel / family abroad)
        City("makkah", "Makkah", "مکہ مکرمہ", 21.3891, 39.8579),
        City("madinah", "Madinah", "مدینہ منورہ", 24.5247, 39.5692),
        City("dubai", "Dubai", "دبئی", 25.2048, 55.2708),
        City("riyadh", "Riyadh", "ریاض", 24.7136, 46.6753)
    )
    fun byKey(key: String?) = all.firstOrNull { it.key == key }
}
```
The time zone is **always the phone's current zone** (`ZoneId.systemDefault()`), never stored per city, so travelling or a system time-zone change just works (alarms are rebuilt on `ACTION_TIMEZONE_CHANGED`, §12.8).

### 12.4 Hijri date helper — `core/prayer/HijriDate.kt`

```kotlin
// core/prayer/HijriDate.kt
package com.example.core.prayer

object HijriFormatter {
    private val months = listOf("Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Awwal",
        "Jumada al-Thani", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah")

    /** e.g. "<day> <month name> <year> AH"; offsetDays clamps to -2..2. Requires API 26+ (or core library desugaring). */
    fun format(date: java.time.LocalDate, offsetDays: Int): String {
        val h = java.time.chrono.HijrahDate.from(date.plusDays(offsetDays.coerceIn(-2, 2).toLong()))
        val day = h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
        val month = h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
        val year = h.get(java.time.temporal.ChronoField.YEAR)
        return "$day ${months[month - 1]} $year AH"
    }
}
```
(Month names live in `strings.xml` as a `string-array` `hijri_months` in the real app; the list above shows the order. A unit test checks that `format()` returns a month from the list and a year between 1400 and 1600 for 2026-10-27, and that offset +1 gives the next day's value.)

### 12.5 Bilingual names (string resources) and UI helpers

`res/values/strings.xml` (apostrophes must be escaped as `\'`):
```xml
<string name="prayer_fajr_en">Fajr</string>            <string name="prayer_fajr_ur">فجر</string>
<string name="prayer_sunrise_en">Sunrise</string>      <string name="prayer_sunrise_ur">طلوعِ آفتاب</string>
<string name="prayer_dhuhr_en">Dhuhr</string>          <string name="prayer_dhuhr_ur">ظہر</string>
<string name="prayer_asr_en">Asr</string>              <string name="prayer_asr_ur">عصر</string>
<string name="prayer_maghrib_en">Maghrib</string>      <string name="prayer_maghrib_ur">مغرب</string>
<string name="prayer_isha_en">Isha</string>            <string name="prayer_isha_ur">عشاء</string>
<string name="prayer_jumuah_en">Jumu\'ah</string>      <string name="prayer_jumuah_ur">جمعہ</string>
<string name="prayer_screen_title">Namaz Times</string>
<string name="prayer_screen_title_ur">نماز کے اوقات</string>
<string name="prayer_starts">Starts</string>
<string name="prayer_jamaat">Jamaat</string>
<string name="prayer_add_mosque_time">Add mosque time</string>
<string name="prayer_now">Now</string>
<string name="prayer_next">Next</string>
<string name="prayer_passed">Passed</string>
<string name="prayer_no_prayer_now">No prayer now (after sunrise)</string>
<string name="prayer_setup_cta">See namaz times — choose your city</string>
<string name="prayer_disclaimer">Calculated estimate for %1$s using %2$s. Your mosque\'s timetable may differ — adjust minutes in Prayer settings or set your mosque\'s jamaat time.</string>
<string name="prayer_event_starts">%1$s starts</string>
<string name="prayer_event_jamaat">%1$s jamaat</string>
<string name="countdown_h_m">in %1$d h %2$d min</string>
<string name="countdown_m">in %1$d min</string>
<string name="countdown_now">now</string>
```
UI mapper (`ui/prayer/PrayerUi.kt`):
```kotlin
@StringRes fun Prayer.enRes() = when (this) { Prayer.FAJR -> R.string.prayer_fajr_en; Prayer.SUNRISE -> R.string.prayer_sunrise_en; Prayer.DHUHR -> R.string.prayer_dhuhr_en; Prayer.ASR -> R.string.prayer_asr_en; Prayer.MAGHRIB -> R.string.prayer_maghrib_en; Prayer.ISHA -> R.string.prayer_isha_en; Prayer.JUMUAH -> R.string.prayer_jumuah_en }
@StringRes fun Prayer.urRes() = when (this) { /* same mapping with _ur */ }

@Composable
fun PrayerName(prayer: Prayer, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        Text(stringResource(prayer.enRes()), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(prayer.urRes()), style = MaterialTheme.typography.titleSmall.copy(lineHeight = 26.sp),
            color = HisaabTheme.colors.inkSecondary)
    }
}

/** Formats minute-of-day using the owner's choice (system / 12h / 24h). */
fun formatMinute(minuteOfDay: Int, mode: TimeFormatMode, context: Context): String {
    val t = java.time.LocalTime.of(Math.floorMod(minuteOfDay, 1440) / 60, Math.floorMod(minuteOfDay, 1440) % 60)
    val use24 = when (mode) { TimeFormatMode.H24 -> true; TimeFormatMode.H12 -> false; TimeFormatMode.SYSTEM -> android.text.format.DateFormat.is24HourFormat(context) }
    return t.format(java.time.format.DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm a", java.util.Locale.getDefault()))
}
enum class TimeFormatMode { SYSTEM, H12, H24 }
```

### 12.6 Mosques and jamaat times — data, rules, editor

**Tables (added in DB v6, §14.2):** `mosque`, `mosque_jamaat`. Jamaat timings are *rules with an effective-from date*: the rule in force for a date is the one with the **latest `effectiveFromEpochDay ≤ that date`** for that `(mosque, prayer)`. This lets the owner enter "winter timings from 1 Nov" while old dates keep old timings.

```kotlin
// core/prayer/PrayerConfig.kt
package com.example.core.prayer

enum class JamaatMode { FIXED, AFTER_START }

data class MosqueInfo(val id: Long, val name: String, val isPrimary: Boolean, val archived: Boolean)
data class JamaatRule(
    val mosqueId: Long, val prayer: Prayer, val mode: JamaatMode,
    val fixedMinute: Int?, val offsetMinutes: Int?, val effectiveFromEpochDay: Long
)
data class ResolvedJamaat(val mosqueId: Long, val mosqueName: String, val minuteOfDay: Int, val isPrimary: Boolean)

data class PrayerConfig(
    val latitude: Double, val longitude: Double,
    val method: CalcMethod, val madhab: AsrMadhab, val adjustments: PrayerAdjustments
)
```

```kotlin
// core/prayer/JamaatResolver.kt
package com.example.core.prayer

import java.time.LocalDate

object JamaatResolver {
    /**
     * Returns the jamaat time of every non-archived mosque for `prayer` on `date`, primary first.
     * On Fridays the DHUHR slot uses the mosque's JUMUAH rule when it has one, otherwise its DHUHR rule.
     * AFTER_START rules need the calculated start minute; if it is missing the rule yields nothing.
     */
    fun resolve(date: LocalDate, prayer: Prayer, startMinute: Int?, mosques: List<MosqueInfo>, rules: List<JamaatRule>): List<ResolvedJamaat> {
        if (!prayer.canHaveJamaat) return emptyList()
        val friday = date.dayOfWeek == java.time.DayOfWeek.FRIDAY
        val day = date.toEpochDay()
        val slots = if (prayer == Prayer.DHUHR && friday) listOf(Prayer.JUMUAH, Prayer.DHUHR) else listOf(prayer)
        return mosques.filter { !it.archived }.mapNotNull { m ->
            var rule: JamaatRule? = null
            for (slot in slots) {
                rule = rules.filter { it.mosqueId == m.id && it.prayer == slot && it.effectiveFromEpochDay <= day }
                    .maxByOrNull { it.effectiveFromEpochDay }
                if (rule != null) break
            }
            val r = rule ?: return@mapNotNull null
            val minute = when (r.mode) {
                JamaatMode.FIXED -> r.fixedMinute
                JamaatMode.AFTER_START -> if (startMinute != null && r.offsetMinutes != null) startMinute + r.offsetMinutes else null
            } ?: return@mapNotNull null
            ResolvedJamaat(m.id, m.name, Math.floorMod(minute, 1440), m.isPrimary)
        }.sortedWith(compareByDescending<ResolvedJamaat> { it.isPrimary }.thenBy { it.minuteOfDay }.thenBy { it.mosqueName.lowercase() })
    }
}
```

**Mosque editor sheet (`MosqueEditorSheet`, a `HisaabSheet`):**
* Fields: **Mosque name** (required, 2–60 characters, trimmed, unique ignoring case among non-archived mosques; Urdu or English), **Area / locality** (optional, ≤ 60), **Primary mosque** switch (exactly one primary; turning one on turns the others off; the first mosque created is primary automatically).
* **Timings block** — one row per **Fajr, Dhuhr, Asr, Maghrib, Isha, Jumu'ah**, each with a mode switch **Fixed time / After start** and a value: fixed → Material3 `TimePicker` in a dialog (respecting 12/24 h setting); after-start → number stepper 0–180 minutes ("Maghrib jamaat 5 min after sunset"). Empty row = no jamaat time set for that prayer. Jumu'ah row label "Jumu'ah (Friday, replaces Dhuhr)".
* **"These timings apply from"** date (default today; can be a future date). Saving writes one `mosque_jamaat` row per filled prayer with that effective date, **replacing** any existing row with the same `(mosqueId, prayer, effectiveFromEpochDay)`; rows with other dates are kept (history).
* Validation (inline messages): name required/unique; fixed minute 0–1439; offset 0–180. **Warning, not an error:** a fixed jamaat earlier than the calculated start of that prayer today ("earlier than the calculated start 5:19 AM — check your mosque's time").
* Buttons: **Save mosque**, **Cancel**; for an existing mosque also **Archive mosque** (hides it everywhere, keeps data) and **Delete permanently** (confirm dialog; cascades its jamaat rows). Archiving/deleting the primary mosque asks which mosque becomes primary (or none).
* After saving: snackbar "Mosque timings saved" + `haptics.confirm()`, prayer alarms are re-planned (§12.8) and widgets refreshed (§13.5).

**Mosque list** (on the Prayer screen and in Settings → Prayer & Mosques): card per mosque — name, area, "Primary" chip, and a compact table of its current jamaat times (Fajr … Isha, Jumu'ah) for today's date. Actions: Edit, Make primary. On Expanded width this is a list–detail pane (§7.2).

### 12.7 Timeline, "next event", and the single engine

```kotlin
// core/prayer/PrayerEngine.kt
package com.example.core.prayer

import java.time.*

enum class EventKind { START, JAMAAT }
enum class RowState { PAST, CURRENT, NEXT, UPCOMING }

data class PrayerEvent(val prayer: Prayer, val kind: EventKind, val at: LocalDateTime, val mosque: ResolvedJamaat?)

data class PrayerRow(
    val prayer: Prayer,              // FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA
    val displayPrayer: Prayer,       // JUMUAH instead of DHUHR on Fridays (label only)
    val startMinute: Int?,           // null = could not be computed
    val jamaats: List<ResolvedJamaat>,   // primary first; may be empty
    val state: RowState
)

data class PrayerSnapshot(
    val date: LocalDate,
    val now: LocalDateTime,
    val rows: List<PrayerRow>,
    val current: Prayer?,            // the prayer whose time we are in (ISHA until Fajr; SUNRISE between sunrise and Dhuhr)
    val next: PrayerEvent?,          // earliest START or JAMAAT event strictly after `now` (today or tomorrow)
    val following: PrayerEvent?      // the one after `next`
)

object PrayerEngine {

    fun build(now: LocalDateTime, zone: ZoneId, config: PrayerConfig, mosques: List<MosqueInfo>, rules: List<JamaatRule>): PrayerSnapshot {
        val today = now.toLocalDate()
        val days = listOf(today, today.plusDays(1)).map { d ->
            PrayerCalculator.compute(d, config.latitude, config.longitude, zone, config.method, config.madhab, config.adjustments)
        }
        val events = (days.flatMap { eventsFor(it, mosques, rules) }).sortedBy { it.at }
        val future = events.filter { it.at.isAfter(now) }
        val next = future.firstOrNull()
        val following = future.getOrNull(1)

        val todayDay = days[0]
        val starts = Prayer.daily.mapNotNull { p -> todayDay.minutes[p]?.let { p to startDateTime(todayDay, p, it) } }
        val lastStart = starts.filter { !it.second.isAfter(now) }.maxByOrNull { it.second }?.first
        val current = lastStart ?: if (starts.isNotEmpty()) Prayer.ISHA else null   // before today's Fajr → last night's Isha

        val nextStartPrayer = future.firstOrNull { it.kind == EventKind.START }?.prayer
        val friday = today.dayOfWeek == DayOfWeek.FRIDAY
        val rows = Prayer.daily.map { p ->
            val start = todayDay.minutes[p]
            val state = when {
                p == current -> RowState.CURRENT
                p == nextStartPrayer && todayDay.minutes[p] != null -> RowState.NEXT
                start != null && !startDateTime(todayDay, p, start).isAfter(now) -> RowState.PAST
                else -> RowState.UPCOMING
            }
            PrayerRow(
                prayer = p,
                displayPrayer = if (p == Prayer.DHUHR && friday) Prayer.JUMUAH else p,
                startMinute = start,
                jamaats = JamaatResolver.resolve(today, p, start, mosques, rules),
                state = state
            )
        }
        return PrayerSnapshot(today, now, rows, current, next, following)
    }

    /** Isha earlier than Maghrib in minute-of-day means it falls after midnight (extreme latitudes only). */
    internal fun startDateTime(day: PrayerDay, p: Prayer, minute: Int): LocalDateTime {
        var dt = day.date.atStartOfDay().plusMinutes(minute.toLong())
        if (p == Prayer.ISHA) {
            val maghrib = day.minutes[Prayer.MAGHRIB]
            if (maghrib != null && minute < maghrib) dt = dt.plusDays(1)
        }
        return dt
    }

    internal fun eventsFor(day: PrayerDay, mosques: List<MosqueInfo>, rules: List<JamaatRule>): List<PrayerEvent> {
        val out = ArrayList<PrayerEvent>()
        for (p in Prayer.daily) {
            val start = day.minutes[p] ?: continue
            out += PrayerEvent(p, EventKind.START, startDateTime(day, p, start), null)
            if (p.canHaveJamaat) {
                for (j in JamaatResolver.resolve(day.date, p, start, mosques, rules)) {
                    var at = day.date.atStartOfDay().plusMinutes(j.minuteOfDay.toLong())
                    if (p == Prayer.ISHA && j.minuteOfDay < (day.minutes[Prayer.MAGHRIB] ?: 0)) at = at.plusDays(1)
                    out += PrayerEvent(p, EventKind.JAMAAT, at, j)
                }
            }
        }
        return out
    }
}
```
Tests that **must** exist for the engine (§17): before Fajr → current = ISHA and next = Fajr START; between sunrise and Dhuhr → current = SUNRISE; Friday DHUHR row has `displayPrayer = JUMUAH`; a jamaat 15 minutes after Asr start is returned as the *next* event when `now` is between Asr start and that jamaat; with two mosques the primary is first in `jamaats`; an `AFTER_START` rule follows the adjusted start time; a rule with a future `effectiveFromEpochDay` is ignored today and used on that date.

**NextPrayerCard (Home §8.2 item 3, Prayer screen top, Expanded rail header)** — what it shows:
* Label line: `"<Prayer> jamaat"` or `"<Prayer> starts"` (kind of the next event) + countdown (`in 1 h 12 min`, recomputed every minute with `produceState` + `delay` aligned to the next minute boundary; the countdown pauses when the screen is not resumed).
* Big time (`AmountStyle.hero`-like, tabular).
* **Mosque chip** (mosque icon + name, `maxLines = 1`, ellipsis) when the next event is a jamaat. When the next event is a START and a primary-mosque jamaat exists for that prayer, a second line shows `Jamaat 5:15 PM · <Mosque name>`; if none: a tappable **Add mosque time** chip (opens `MosqueEditorSheet` prefilled for that prayer).
* Background: vertical gradient from `prayer` colour to a darker shade of itself (tokens exist in §5.1; derive the darker shade with `lerp(color, Color.Black, 0.35f)` inside `ui/theme`), faint crescent motif at 6 % alpha (Canvas), corner radius 28 dp; on AMOLED use `HisaabAmoled.prayer` tinted at 22 % over black so it is not a bright slab.
* If prayer is not configured: the call to action "See namaz times — choose your city" with a **Set up** button that opens the city picker.

```kotlin
// ui/prayer/NextPrayerCard.kt  (reference)
data class NextEventUi(
    val prayer: Prayer, val kind: EventKind, val timeText: String,
    val mosqueName: String?, val countdown: String,
    val primaryJamaatLine: String?           // "Jamaat 5:15 PM · Masjid Bilal" when kind == START
)

@Composable
fun NextPrayerCard(ui: NextEventUi?, onSetup: () -> Unit, onOpen: () -> Unit, onAddMosqueTime: (Prayer) -> Unit, modifier: Modifier = Modifier) {
    val c = HisaabTheme.colors
    val shape = RoundedCornerShape(Radius.xl)
    ClayCard(modifier.fillMaxWidth(), onClick = if (ui == null) onSetup else onOpen, color = c.prayer.copy(alpha = if (c.isDark) 0.22f else 1f), contentPadding = PaddingValues(Space.l)) {
        if (ui == null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                Icon(painterResource(R.drawable.ic_mosque), null, tint = Color.White, modifier = Modifier.size(32.dp))
                Text(stringResource(R.string.prayer_setup_cta), style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
            }
        } else {
            val label = stringResource(if (ui.kind == EventKind.JAMAAT) R.string.prayer_event_jamaat else R.string.prayer_event_starts, stringResource(ui.prayer.enRes()))
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
            Text(ui.timeText, style = AmountStyle.hero, color = Color.White, maxLines = 1)
            Text(ui.countdown, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(Space.s))
            when {
                ui.mosqueName != null -> MosqueChip(ui.mosqueName)
                ui.primaryJamaatLine != null -> Text(ui.primaryJamaatLine, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                else -> AssistChip(onClick = { onAddMosqueTime(ui.prayer) }, label = { Text(stringResource(R.string.prayer_add_mosque_time)) })
            }
        }
    }
}
```
(`Color.White` is allowed on the prayer card only because it sits on the saturated prayer colour; verify contrast in the contrast test with the actual blended colours.)

### 12.8 Reminders: alarms, notifications, reboot recovery

**Settings (all stored via the settings store, §14.5):** `Prayer reminders` master switch (default OFF), `Remind at start` (default ON when enabled), `Minutes before start` (0, 5, 10, 15; default 0), `Remind before jamaat` (default ON), `Minutes before jamaat` (0, 5, 10, 15, 30; default 15), per-prayer switches (Fajr, Dhuhr/Jumu'ah, Asr, Maghrib, Isha ON; Sunrise OFF), `Exact reminders` (default OFF).

**Turning reminders ON:** on API 33+ request `POST_NOTIFICATIONS` first via `rememberLauncherForActivityResult(RequestPermission())`. If denied: switch returns to OFF and an inline message explains + a button **Open notification settings** (`Settings.ACTION_APP_NOTIFICATION_SETTINGS`). **Exact reminders** switch: only visible on API 31+; when turned on and `AlarmManager.canScheduleExactAlarms()` is false, open `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM` and keep the switch OFF until the user returns with permission. The app **must work fully without exact alarms**; the screen says "Without exact reminders, Android may delay a notification by a few minutes when battery saver is on."

**Planner (pure Kotlin, unit-tested)** — `core/prayer/PrayerAlarmPlanner.kt`:
```kotlin
// core/prayer/PrayerAlarmPlanner.kt
package com.example.core.prayer

import java.time.*

data class PlannedAlarm(
    val requestCode: Int, val triggerAt: LocalDateTime,
    val prayer: Prayer, val displayPrayer: Prayer, val kind: EventKind,
    val eventAt: LocalDateTime, val mosqueName: String?, val leadMinutes: Int
)

data class ReminderSettings(
    val enabled: Boolean, val atStart: Boolean, val startLeadMin: Int,
    val beforeJamaat: Boolean, val jamaatLeadMin: Int, val prayers: Set<Prayer>
)

object PrayerAlarmPlanner {
    /** Plans alarms for events in the next ~48 hours (today + tomorrow + day after), earliest first, max 60. */
    fun plan(now: LocalDateTime, zone: ZoneId, config: PrayerConfig, mosques: List<MosqueInfo>, rules: List<JamaatRule>, s: ReminderSettings): List<PlannedAlarm> {
        if (!s.enabled) return emptyList()
        val today = now.toLocalDate()
        val out = ArrayList<PlannedAlarm>()
        for (offset in 0L..2L) {
            val date = today.plusDays(offset)
            val day = PrayerCalculator.compute(date, config.latitude, config.longitude, zone, config.method, config.madhab, config.adjustments)
            val friday = date.dayOfWeek == DayOfWeek.FRIDAY
            for (ev in PrayerEngine.eventsFor(day, mosques, rules)) {
                if (ev.prayer !in s.prayers) continue
                val display = if (ev.prayer == Prayer.DHUHR && friday) Prayer.JUMUAH else ev.prayer
                when (ev.kind) {
                    EventKind.START -> if (s.atStart) addIfFuture(out, now, ev, display, s.startLeadMin, date)
                    EventKind.JAMAAT -> if (s.beforeJamaat && ev.mosque?.isPrimary == true) addIfFuture(out, now, ev, display, s.jamaatLeadMin, date)
                }
            }
        }
        return out.sortedBy { it.triggerAt }.take(60)
    }

    private fun addIfFuture(out: MutableList<PlannedAlarm>, now: LocalDateTime, ev: PrayerEvent, display: Prayer, lead: Int, date: LocalDate) {
        val trigger = ev.at.minusMinutes(lead.toLong())
        if (!trigger.isAfter(now.plusSeconds(5))) return
        val code = (date.toEpochDay().toInt() % 20000) * 100 + ev.prayer.ordinal * 10 + (if (ev.kind == EventKind.START) 0 else 1)
        out += PlannedAlarm(code, trigger, ev.prayer, display, ev.kind, ev.at, ev.mosque?.mosqueName, lead)
    }
}
```
`PrayerEngine.eventsFor` is `internal` (same module as the planner); make it public only if the planner moves to another module. Tests: reminders off → empty; Fajr/Dhuhr/Asr/Maghrib/Isha START alarms exist for tomorrow; Sunrise absent unless enabled; jamaat alarm only for the **primary** mosque and at `jamaat − lead`; past triggers are dropped; request codes are unique within a plan.

**Scheduler (Android) — `core/prayer/android/PrayerAlarmScheduler.kt`:**
```kotlin
class PrayerAlarmScheduler(private val context: Context) {
    private val am = context.getSystemService(AlarmManager::class.java)
    private val prefs = context.getSharedPreferences("prayer_alarm_codes", Context.MODE_PRIVATE)   // internal bookkeeping only, no user data

    fun apply(plan: List<PlannedAlarm>, zone: ZoneId, exact: Boolean) {
        cancelAll()
        val canExact = exact && Build.VERSION.SDK_INT >= 31 && am.canScheduleExactAlarms() || (exact && Build.VERSION.SDK_INT < 31)
        val codes = HashSet<String>()
        for (a in plan) {
            val pi = pendingIntent(a.requestCode, a)
            val at = a.triggerAt.atZone(zone).toInstant().toEpochMilli()
            try {
                if (canExact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } catch (se: SecurityException) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) }
            codes += a.requestCode.toString()
        }
        prefs.edit().putStringSet("codes", codes).apply()
    }

    fun cancelAll() {
        prefs.getStringSet("codes", emptySet())?.forEach { c ->
            am.cancel(pendingIntent(c.toInt(), null))
        }
        prefs.edit().remove("codes").apply()
    }

    private fun pendingIntent(code: Int, a: PlannedAlarm?): PendingIntent {
        val i = Intent(context, PrayerAlarmReceiver::class.java).setAction(PrayerAlarmReceiver.ACTION)
        a?.let {
            i.putExtra("prayer", it.displayPrayer.key).putExtra("kind", it.kind.name)
                .putExtra("eventAtMillis", it.eventAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                .putExtra("mosque", it.mosqueName).putExtra("lead", it.leadMinutes)
        }
        return PendingIntent.getBroadcast(context, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}
```
**Receivers/workers** (all in `core/prayer/android/`):
* `PrayerAlarmReceiver` (`exported="false"`): reads extras, builds a notification on channel `prayer_reminders` (importance HIGH), **title** = `"<Prayer English> · <Urdu>"`, **text** = for START: `"<Prayer> time has started — 5:19 AM"` (+ `" · Jamaat 5:45 AM — <Mosque>"` is **not** added here; the START text stays simple), for JAMAAT: `"<Prayer> jamaat at 5:45 AM — <Mosque name>"` (and `"in 15 min"` when `lead > 0`). Tapping opens `MainActivity` with `hisaab://prayer`. Notification id = request code. Posts only if `NotificationManagerCompat.areNotificationsEnabled()`. Then enqueues the reschedule worker (unique name `prayer-reschedule`, `ExistingWorkPolicy.REPLACE`).
* `PrayerRescheduleWorker : CoroutineWorker` — loads prayer settings + mosques + jamaat rules from Room (off the main thread), runs `PrayerAlarmPlanner.plan`, calls `PrayerAlarmScheduler.apply`, then asks `HisaabWidgets.refreshAll(context)` (§13.5).
* `PrayerTopUpWorker` — `PeriodicWorkRequest` every **12 hours** (unique name `prayer-topup`, `ExistingPeriodicWorkPolicy.KEEP`) that enqueues the same reschedule (keeps the 48 h window filled even if the phone was never rebooted).
* `SystemEventReceiver` (`exported="true"` because it listens to protected system broadcasts; it only enqueues the reschedule worker): actions `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIMEZONE_CHANGED`, `TIME_SET`.
* **When to enqueue a reschedule:** app start (after first frame), any prayer/mosque setting change, mosque saved/archived/deleted, system event above, alarm fired.
* `NotificationChannels.create(context)` (called from `Application.onCreate` — cheap): channels `prayer_reminders` ("Namaz reminders", HIGH) and `finance_reminders` ("Bills & dues", DEFAULT, lock-screen visibility PRIVATE). Prayer notifications are not secret, so their lock-screen visibility is PUBLIC.

### 12.9 "Reminders not arriving?" helper (Settings → Prayer & Mosques → Reminders)
A card with a short explanation and four buttons — each opens a **system** screen, none needs a restricted permission:
1. **Notification settings** — `Settings.ACTION_APP_NOTIFICATION_SETTINGS` with `Settings.EXTRA_APP_PACKAGE`.
2. **Battery settings** — `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` (opens the list; the owner picks the app). Do **not** use `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (needs a restricted permission).
3. **Exact alarms** (API 31+) — `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM` with the package URI.
4. **App info** — `Settings.ACTION_APPLICATION_DETAILS_SETTINGS`.
Body text (generic, because XOS menu names vary): *"Some phones stop apps in the background to save battery. If namaz reminders are late or missing, open Battery settings and allow Hisaab to run without restrictions, and allow auto-start if your phone has that option."* Also shows a live status list: notifications allowed ✓/✗, exact reminders allowed ✓/✗/n.a., number of reminders currently scheduled, time of the next scheduled reminder.

### 12.10 Prayer screen layout (route `prayer`, reachable from Home card, Plans hub, mosque icon in Home top bar, widgets, shortcut)
Top to bottom (Compact):
1. **Top bar** (start-aligned under the status bar): title "Namaz Times" with Urdu subtitle; trailing icons: *Week* (opens week sheet), *Settings* (prayer settings route).
2. **Date block:** Gregorian date, Hijri date (with offset), city chip (tap → city picker). If not configured: only the setup card (§12.7) and a short explanation — no fake times.
3. **NextPrayerCard.**
4. **Today list** — six `PrayerRow`s in a `Column` inside one `ClayCard` (separators = 1 dp `outline` at 40 % alpha, not borders on every row).
5. **Mosques section** — header "Mosques" + **Add mosque** button; mosque cards (§12.6). Empty: `EmptyState(icon = mosque, title = "No mosque added yet", body = "Add your mosque to see its jamaat time next to every prayer.", action "Add mosque")`.
6. **Qibla card** (§12.11).
7. **Footer disclaimer** (`prayer_disclaimer`, `bodySmall`, secondary colour) and **Reminders** shortcut row.

**`PrayerRow` anatomy** (min height 64 dp, no fixed height; supports 200 % font):
* Leading: 4 dp wide state bar (animated colour: `prayer` for CURRENT, `accent` for NEXT, transparent otherwise) + a sliding highlight pill behind the whole row for CURRENT (`animateDpAsState` offset between rows, §6.7).
* Line 1: `PrayerName(displayPrayer)` · trailing **start time** (`AmountStyle.row`) with caption "Starts".
* Line 2 (only for Fajr, Dhuhr/Jumu'ah, Asr, Maghrib, Isha): **jamaat line** — mosque icon + `"<time> · <Mosque name>"` for the first (primary) entry; if there are more mosques a chevron/"+N more" toggles an inline expanded list of all mosques' jamaat times for that prayer; if there are none: an outlined small button **Add mosque time** (opens the editor on that prayer).
* Trailing state label as **text** ("Now", "Next", "Passed") — never colour-only.
* Sunrise row: no jamaat line; when it is CURRENT the row shows "No prayer now (after sunrise)".
* A start time that could not be computed shows "—" with the row's caption "Not defined at this latitude on this date".
* `semantics { contentDescription = "Asr, starts 4:19 PM, jamaat 4:45 PM at Masjid Bilal, next" }` per row.

**Week sheet:** 7-day table (date, weekday, five start times) from the calculator; Friday column cell for Dhuhr labelled "Jumu'ah". Today highlighted by outline + the word "Today".

### 12.11 Qibla card
Shows: "Qibla direction", `bearing°` and the 8-point cardinal (e.g. "267.7° W"), distance "≈ 2,800 km to the Kaaba", and a **static** dial drawn on a `Canvas` (north at the top, an arrow rotated by the bearing, labelled N/E/S/W). Caption: *"Direction measured clockwise from true north. This app does not use the compass sensor — align using your phone's compass."* No sensor or permission code.

### 12.12 Prayer settings screen (`prayer_settings` route; also reachable from Settings → Prayer & Mosques)
Sections: **Location** (city picker with search by English/Urdu, "Enter coordinates manually", the selected city and coordinates shown), **Calculation** (method dropdown with the five methods; Asr radio Hanafi/Shafi; defaults Karachi + Hanafi), **Fine-tune minutes** (−30…+30 stepper per prayer with live preview of the resulting time; "Reset all"), **Display** (time format System/12 h/24 h, Hijri offset −2…+2), **Reminders** (§12.8), **Mosques** (manage list), **Reminders not arriving?** (§12.9). Each change is applied immediately and the Next-Prayer card updates (observe settings as a `Flow`).

```kotlin
// core/prayer/PrayerSettings.kt   (stored through SettingsStore, §14.4; keys prefixed "prayer.")
package com.example.core.prayer

data class PrayerSettings(
    val cityKey: String? = null, val cityName: String = "",
    val latitude: Double? = null, val longitude: Double? = null,
    val method: CalcMethod = CalcMethod.KARACHI, val madhab: AsrMadhab = AsrMadhab.HANAFI,
    val adjustments: PrayerAdjustments = PrayerAdjustments.NONE,
    val timeFormat: String = "SYSTEM", val hijriOffsetDays: Int = 0,
    val remindersEnabled: Boolean = false, val remindAtStart: Boolean = true, val startLeadMinutes: Int = 0,
    val remindJamaat: Boolean = true, val jamaatLeadMinutes: Int = 15,
    val remindPrayers: Set<Prayer> = setOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA),
    val exactAlarms: Boolean = false
) {
    val isConfigured: Boolean get() = latitude != null && longitude != null
    fun toConfig(): PrayerConfig? = if (isConfigured) PrayerConfig(latitude!!, longitude!!, method, madhab, adjustments) else null

    fun toMap(): Map<String, String> = buildMap {
        cityKey?.let { put("prayer.cityKey", it) }; put("prayer.cityName", cityName)
        latitude?.let { put("prayer.lat", it.toString()) }; longitude?.let { put("prayer.lng", it.toString()) }
        put("prayer.method", method.key); put("prayer.madhab", madhab.key)
        put("prayer.adj", listOf(adjustments.fajr, adjustments.sunrise, adjustments.dhuhr, adjustments.asr, adjustments.maghrib, adjustments.isha).joinToString(","))
        put("prayer.timeFormat", timeFormat); put("prayer.hijriOffset", hijriOffsetDays.toString())
        put("prayer.remind.enabled", remindersEnabled.toString()); put("prayer.remind.atStart", remindAtStart.toString())
        put("prayer.remind.startLead", startLeadMinutes.toString()); put("prayer.remind.jamaat", remindJamaat.toString())
        put("prayer.remind.jamaatLead", jamaatLeadMinutes.toString())
        put("prayer.remind.prayers", remindPrayers.joinToString(",") { it.key }); put("prayer.remind.exact", exactAlarms.toString())
    }

    companion object {
        fun fromMap(m: Map<String, String>): PrayerSettings {
            val adj = m["prayer.adj"]?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 6 }
            return PrayerSettings(
                cityKey = m["prayer.cityKey"], cityName = m["prayer.cityName"].orEmpty(),
                latitude = m["prayer.lat"]?.toDoubleOrNull()?.takeIf { it in -90.0..90.0 },
                longitude = m["prayer.lng"]?.toDoubleOrNull()?.takeIf { it in -180.0..180.0 },
                method = CalcMethod.fromKey(m["prayer.method"]), madhab = AsrMadhab.fromKey(m["prayer.madhab"]),
                adjustments = adj?.let { PrayerAdjustments(it[0], it[1], it[2], it[3], it[4], it[5]) } ?: PrayerAdjustments.NONE,
                timeFormat = m["prayer.timeFormat"] ?: "SYSTEM", hijriOffsetDays = (m["prayer.hijriOffset"]?.toIntOrNull() ?: 0).coerceIn(-2, 2),
                remindersEnabled = m["prayer.remind.enabled"] == "true", remindAtStart = m["prayer.remind.atStart"] != "false",
                startLeadMinutes = m["prayer.remind.startLead"]?.toIntOrNull() ?: 0, remindJamaat = m["prayer.remind.jamaat"] != "false",
                jamaatLeadMinutes = m["prayer.remind.jamaatLead"]?.toIntOrNull() ?: 15,
                remindPrayers = m["prayer.remind.prayers"]?.split(",")?.mapNotNull { Prayer.fromKey(it) }?.toSet()
                    ?: setOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA),
                exactAlarms = m["prayer.remind.exact"] == "true"
            )
        }
    }
}
```
(`Double.toString()`/`toDoubleOrNull()` use `.` as decimal separator regardless of locale — correct for storage. Never use `String.format` for storage.)

**Prayer ViewModel:** `PrayerViewModel` exposes one `StateFlow<UiState<PrayerScreenData>>` built from `combine(settingsFlow, mosqueFlow, jamaatRuleFlow, minuteTicker)`; `minuteTicker` emits `LocalDateTime.now()` at every minute boundary (`flow { while (true) { emit(now()); delay(msUntilNextMinute()) } }`) and is collected only while the screen is visible (`WhileSubscribed(5_000)`). `PrayerScreenData` wraps `PrayerSnapshot` + formatted strings. The ViewModel never touches Android alarms; saving settings/mosques calls `PrayerRepository`, which then enqueues the reschedule worker.


---

## 13. Home-Screen Widgets (Jetpack Glance) — five widgets

**Owner request:** "create widgets for the home screens that show things like what I need or something similar, and add multiple widgets."

### 13.1 The five widgets
| # | Widget (picker name) | Default size | Shows | Private data? |
|---|---|---|---|---|
| 1 | **Next Namaz** | 3×2 cells (resizable to 2×1 … 4×2) | Next event ("Asr jamaat"), its time, **mosque name**, and the one after it | No (prayer is not financial) |
| 2 | **Today's Namaz** | 4×3 | Fajr, Dhuhr/Jumu'ah, Asr, Maghrib, Isha: start time + **jamaat time · mosque name**; current prayer highlighted | No |
| 3 | **What I Need** | 3×3 (resizable 2×2 … 4×4) | Count of unbought needs + the first 4 items (name, optional expected price) | Prices follow "Show amounts" (default OFF); item names follow "Show shopping-list names" (default ON) |
| 4 | **Dues This Week** | 4×2 | Number due in the next 7 days, number overdue, the next 3 items (kind, date, title, amount) | Titles follow "Show names of dues" (default OFF → generic words like "Bill due"); amounts follow "Show amounts" (default OFF → `₨ ••••`) |
| 5 | **Quick Add** | 4×1 | Four buttons: Expense, Income, Transfer, Karz — each opens the add sheet (through the lock gate) | None |

Rules that apply to **all** widgets (D-09):
* **Read-only snapshots.** A widget never writes to the database and never records a payment.
* **Tapping a widget** opens `MainActivity` with an **explicit** intent carrying a `hisaab://…` URI (§7.3). The lock gate runs before anything private is shown. Prayer widgets open `hisaab://prayer`, Needs → `hisaab://needs`, Dues → `hisaab://dues`, Quick Add buttons → `hisaab://add/expense|income|transfer|karz`.
* **Empty / unconfigured states are honest:** Next Namaz & Today's Namaz → "Set up namaz times" (opens prayer settings); Needs → "Nothing to buy"; Dues → "Nothing due this week". No fake rows, ever.
* **Settings → Widgets** (new screen, §13.6) has the three privacy switches above and "Add to home screen" buttons.
* **Theme:** widgets follow the system day/night setting using colours **taken from the app tokens** (`HisaabLight` for day, `HisaabAmoled` for night). No hex values in widget code.
* **Accessibility:** every clickable region has a `contentDescription` (Glance: `GlanceModifier.semantics { contentDescription = "…" }` where supported, otherwise set it on the `Image`/`Text`), font sizes ≥ 12 sp, no text truncated mid-word (use `maxLines` + ellipsis).
* **Honest freshness:** widgets refresh when data changes (debounced), at every prayer boundary, and at least every 30 minutes. Under battery saver they may be a few minutes late — the Widgets settings screen says so.

### 13.2 Dependencies and files
`app/build.gradle.kts` additions (use the newest stable versions compatible with the project's Kotlin/Compose; Glance 1.1.x is the target line):
```kotlin
implementation("androidx.glance:glance-appwidget:<1.1.x>")
implementation("androidx.work:work-runtime-ktx:<2.9.x or newer stable>")
```
New files (package `com.example.widget`, folder `app/src/main/java/com/example/widget/`):
`WidgetColors.kt`, `WidgetData.kt`, `WidgetActions.kt`, `NextPrayerWidget.kt`, `TodayPrayersWidget.kt`, `NeedsWidget.kt`, `DuesWidget.kt`, `QuickAddWidget.kt`, `HisaabWidgets.kt` (refresh helpers), `WidgetRefreshWorker.kt`, plus one `*Receiver` class per widget (can live in the same file as the widget). Resources: `res/xml/widget_*_info.xml` (5), `res/layout/widget_preview_*.xml` (5), strings, `res/values/colors.xml` entries for previews only.

### 13.3 Shared code

```kotlin
// widget/WidgetColors.kt — colours come from the app tokens; no hex here
package com.example.widget

import androidx.glance.color.ColorProvider
import com.example.ui.theme.HisaabAmoled
import com.example.ui.theme.HisaabLight

object WidgetColors {
    val canvas = ColorProvider(day = HisaabLight.surface, night = HisaabAmoled.surfaceRaised)
    val rowHighlight = ColorProvider(day = HisaabLight.primaryContainer, night = HisaabAmoled.primaryContainer)
    val ink = ColorProvider(day = HisaabLight.ink, night = HisaabAmoled.ink)
    val inkSecondary = ColorProvider(day = HisaabLight.inkSecondary, night = HisaabAmoled.inkSecondary)
    val prayer = ColorProvider(day = HisaabLight.prayer, night = HisaabAmoled.prayer)
    val primary = ColorProvider(day = HisaabLight.primary, night = HisaabAmoled.primary)
    val warning = ColorProvider(day = HisaabLight.warning, night = HisaabAmoled.warning)
    val expense = ColorProvider(day = HisaabLight.expense, night = HisaabAmoled.expense)
    val income = ColorProvider(day = HisaabLight.income, night = HisaabAmoled.income)
    val transfer = ColorProvider(day = HisaabLight.transfer, night = HisaabAmoled.transfer)
    val debt = ColorProvider(day = HisaabLight.debt, night = HisaabAmoled.debt)
    val onTile = ColorProvider(day = androidx.compose.ui.graphics.Color.White, night = HisaabAmoled.canvas)
}
```
(If the compiler reports an ambiguous `ColorProvider`, use the fully-qualified `androidx.glance.color.ColorProvider`.)

```kotlin
// widget/WidgetActions.kt
package com.example.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.glance.action.Action
import androidx.glance.appwidget.action.actionStartActivity
import com.example.MainActivity          // adapt to the real package

/** Explicit intent (never exported to other apps); the lock gate consumes the URI after unlock (§7.3). */
fun openApp(context: Context, uri: String): Action = actionStartActivity(
    Intent(Intent.ACTION_VIEW, Uri.parse(uri))
        .setClass(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
)
```

```kotlin
// widget/WidgetData.kt — one loader per widget; all run on Dispatchers.IO and return immutable snapshots
package com.example.widget

data class WidgetPrivacy(val showAmounts: Boolean, val showDueNames: Boolean, val showNeedNames: Boolean)

data class PrayerWidgetData(val snapshot: PrayerSnapshot, val timeFormat: TimeFormatMode, val cityName: String)

data class NeedLine(val name: String, val priceText: String?)           // priceText == null when amounts are hidden or unknown
data class NeedsWidgetData(val totalOpen: Int, val lines: List<NeedLine>)

data class DueLine(val kind: DueKind, val dateLabel: String, val title: String, val amountText: String?)
data class DuesWidgetData(val dueCount: Int, val overdueCount: Int, val lines: List<DueLine>)

object WidgetData {
    suspend fun privacy(context: Context): WidgetPrivacy = withContext(Dispatchers.IO) {
        val m = settingsStore(context).getAll("widget.")
        WidgetPrivacy(
            showAmounts = m["widget.showAmounts"] == "true",
            showDueNames = m["widget.showDueNames"] == "true",
            showNeedNames = m["widget.showNeedNames"] != "false"
        )
    }

    suspend fun prayer(context: Context): PrayerWidgetData? = withContext(Dispatchers.IO) {
        val store = settingsStore(context)
        val settings = PrayerSettings.fromMap(store.getAll("prayer."))
        val config = settings.toConfig() ?: return@withContext null
        val dao = database(context).prayerDao()                       // adapt: the project's real DB accessor
        val mosques = dao.allMosquesOnce().map { MosqueInfo(it.id, it.name, it.isPrimary, it.archived) }
        val rules = dao.rulesOnce().map { it.toRule() }
        val snap = PrayerEngine.build(LocalDateTime.now(), ZoneId.systemDefault(), config, mosques, rules)
        PrayerWidgetData(snap, runCatching { TimeFormatMode.valueOf(settings.timeFormat) }.getOrDefault(TimeFormatMode.SYSTEM), settings.cityName)
    }

    suspend fun needs(context: Context, privacy: WidgetPrivacy): NeedsWidgetData = withContext(Dispatchers.IO) {
        val dao = database(context).needDao()
        val total = dao.countOpen()
        val lines = dao.topOpen(limit = 4).map {
            NeedLine(
                name = if (privacy.showNeedNames) it.name else context.getString(R.string.widget_need_hidden),
                priceText = if (privacy.showAmounts && it.expectedPricePaisa != null) PkrFormatter.format(it.expectedPricePaisa) else null
            )
        }
        NeedsWidgetData(total, lines)
    }

    suspend fun dues(context: Context, privacy: WidgetPrivacy): DuesWidgetData = withContext(Dispatchers.IO) {
        val today = LocalDate.now().toEpochDay()
        val items = DueRepository(database(context)).upcomingOnce(fromDay = today, toDay = today + 7, includeOverdue = true, limit = 50)
        val overdue = items.count { it.status == DueStatus.OVERDUE }
        val lines = items.take(3).map {
            DueLine(
                kind = it.kind,
                dateLabel = formatShortDate(it.dateEpochDay),
                title = if (privacy.showDueNames) it.title else context.getString(genericTitleRes(it.kind)),
                amountText = it.amountPaisa?.let { p -> if (privacy.showAmounts) PkrFormatter.format(p) else "₨ ••••" }
            )
        }
        DuesWidgetData(items.size, overdue, lines)
    }
}
```
Adapt the names `settingsStore`, `database`, `needDao()`, `countOpen()`, `topOpen()`, `toRule()`, `genericTitleRes()`, `formatShortDate()` to the real project (they are small helpers the implementing model must write; none may return fake data). `NeedDao.topOpen`/`countOpen` use the **real** column names of the `needs` table (bought/fulfilled flag, created timestamp, expected price) — read the entity first.

#### Widget 1 — Next Namaz (complete reference)
```kotlin
// widget/NextPrayerWidget.kt
package com.example.widget

class NextPrayerWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(110.dp, 60.dp), DpSize(180.dp, 110.dp), DpSize(250.dp, 110.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = WidgetData.prayer(context)
        provideContent { NextPrayerContent(context, data) }
    }
}

class NextPrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextPrayerWidget()
}

@Composable
private fun NextPrayerContent(context: Context, data: PrayerWidgetData?) {
    val size = LocalSize.current
    val wide = size.width >= 250.dp
    val base = GlanceModifier.fillMaxSize().background(WidgetColors.canvas).cornerRadius(20.dp).padding(12.dp)

    val next = data?.snapshot?.next
    if (data == null || next == null) {
        Column(base.clickable(openApp(context, "hisaab://prayer")), verticalAlignment = Alignment.CenterVertically) {
            Text(context.getString(R.string.prayer_setup_cta_short),
                style = TextStyle(color = WidgetColors.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium), maxLines = 2)
        }
        return
    }
    val label = context.getString(
        if (next.kind == EventKind.JAMAAT) R.string.prayer_event_jamaat else R.string.prayer_event_starts,
        context.getString(next.prayer.enRes()))
    val time = formatMinute(next.at.hour * 60 + next.at.minute, data.timeFormat, context)

    Row(base.clickable(openApp(context, "hisaab://prayer")), verticalAlignment = Alignment.CenterVertically) {
        Column(GlanceModifier.defaultWeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(ImageProvider(R.drawable.ic_mosque), contentDescription = null, colorFilter = ColorFilter.tint(WidgetColors.prayer), modifier = GlanceModifier.size(16.dp))
                Spacer(GlanceModifier.width(6.dp))
                Text(label, style = TextStyle(color = WidgetColors.inkSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium), maxLines = 1)
            }
            Text(time, style = TextStyle(color = WidgetColors.ink, fontSize = 28.sp, fontWeight = FontWeight.Bold), maxLines = 1)
            // MOSQUE NAME ALWAYS SHOWN WITH A JAMAAT TIME (D-07)
            val mosque = next.mosque?.mosqueName
            if (mosque != null) {
                Text(mosque, style = TextStyle(color = WidgetColors.prayer, fontSize = 13.sp, fontWeight = FontWeight.Medium), maxLines = 1)
            } else if (next.kind == EventKind.START) {
                val row = data.snapshot.rows.firstOrNull { it.prayer == next.prayer }
                val j = row?.jamaats?.firstOrNull()
                Text(
                    if (j != null) context.getString(R.string.widget_jamaat_line, formatMinute(j.minuteOfDay, data.timeFormat, context), j.mosqueName)
                    else context.getString(R.string.prayer_add_mosque_time),
                    style = TextStyle(color = WidgetColors.prayer, fontSize = 12.sp), maxLines = 1)
            }
        }
        if (wide) {
            data.snapshot.following?.let { f ->
                Column(GlanceModifier.padding(start = 12.dp)) {
                    Text(context.getString(R.string.widget_then), style = TextStyle(color = WidgetColors.inkSecondary, fontSize = 11.sp))
                    Text(context.getString(if (f.kind == EventKind.JAMAAT) R.string.prayer_event_jamaat else R.string.prayer_event_starts, context.getString(f.prayer.enRes())),
                        style = TextStyle(color = WidgetColors.ink, fontSize = 12.sp), maxLines = 1)
                    Text(formatMinute(f.at.hour * 60 + f.at.minute, data.timeFormat, context),
                        style = TextStyle(color = WidgetColors.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium), maxLines = 1)
                    f.mosque?.let { Text(it.mosqueName, style = TextStyle(color = WidgetColors.prayer, fontSize = 11.sp), maxLines = 1) }
                }
            }
        }
    }
}
```
Required imports (Glance, not Compose UI): `androidx.glance.*` (`GlanceId`, `GlanceModifier`, `Image`, `ImageProvider`, `ColorFilter`, `LocalSize`, `background`), `androidx.glance.action.clickable`, `androidx.glance.appwidget.{GlanceAppWidget, GlanceAppWidgetReceiver, SizeMode, cornerRadius, provideContent}`, `androidx.glance.layout.{Alignment, Column, Row, Spacer, fillMaxSize, padding, size, width}`, `androidx.glance.text.{FontWeight, Text, TextStyle}`, `androidx.compose.ui.unit.{dp, sp, DpSize}`. `cornerRadius` has full effect on Android 12+ only (older versions show square corners — acceptable).

#### Widget 2 — Today's Namaz (same pattern)
`GlanceAppWidget` with `SizeMode.Single`. Header row: `ic_mosque` + city name + Hijri date (small). Then five rows (Fajr, Dhuhr/Jumu'ah, Asr, Maghrib, Isha — **omit Sunrise**) each as a `Row`: prayer English name (weight 1, 13 sp), **start time** (13 sp medium), then **`jamaat time · mosque name`** (12 sp, `WidgetColors.prayer`, `maxLines = 1`) or the text "Add mosque time" if no jamaat rule exists. The row whose `state == RowState.CURRENT` has `.background(WidgetColors.rowHighlight).cornerRadius(10.dp)` and the NEXT row shows a leading "▶" glyph in text (so state is not colour-only). If the first jamaat belongs to a non-primary mosque show only the primary; if more than one mosque has a time append `+N`. Whole widget `clickable(openApp(context, "hisaab://prayer"))`. Minimum size 250×180 dp; if the widget is shorter than 150 dp show only CURRENT and NEXT rows.

#### Widget 3 — What I Need (complete reference)
```kotlin
// widget/NeedsWidget.kt
class NeedsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(110.dp, 110.dp), DpSize(180.dp, 180.dp), DpSize(250.dp, 250.dp)))
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val privacy = WidgetData.privacy(context)
        val data = WidgetData.needs(context, privacy)
        provideContent { NeedsContent(context, data) }
    }
}
class NeedsWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = NeedsWidget() }

@Composable
private fun NeedsContent(context: Context, data: NeedsWidgetData) {
    val height = LocalSize.current.height
    val maxLines = when { height >= 240.dp -> 4; height >= 170.dp -> 3; else -> 1 }
    Column(GlanceModifier.fillMaxSize().background(WidgetColors.canvas).cornerRadius(20.dp).padding(12.dp)
        .clickable(openApp(context, "hisaab://needs"))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(context.getString(R.string.widget_needs_title), style = TextStyle(color = WidgetColors.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold), modifier = GlanceModifier.defaultWeight())
            Text(data.totalOpen.toString(), style = TextStyle(color = WidgetColors.primary, fontSize = 14.sp, fontWeight = FontWeight.Bold))
        }
        Spacer(GlanceModifier.height(6.dp))
        if (data.totalOpen == 0) {
            Text(context.getString(R.string.widget_needs_empty), style = TextStyle(color = WidgetColors.inkSecondary, fontSize = 13.sp))
        } else {
            data.lines.take(maxLines).forEach { line ->
                Row(GlanceModifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("•  " + line.name, style = TextStyle(color = WidgetColors.ink, fontSize = 13.sp), maxLines = 1, modifier = GlanceModifier.defaultWeight())
                    line.priceText?.let { Text(it, style = TextStyle(color = WidgetColors.inkSecondary, fontSize = 12.sp), maxLines = 1) }
                }
            }
            val more = data.totalOpen - data.lines.take(maxLines).size
            if (more > 0) Text(context.getString(R.string.widget_more, more), style = TextStyle(color = WidgetColors.primary, fontSize = 12.sp))
        }
    }
}
```

#### Widget 4 — Dues This Week
`SizeMode.Responsive` (wide 250×110 and tall). Header: "Due this week" + count badge; second line "N overdue" in `WidgetColors.warning` **only when N > 0** (text, plus the word "overdue" so it is not colour-only). Up to 3 `DueLine` rows: kind label text ("Karz · you owe", "Karz · owes you", "Bill", "Kameti", "Reminder"), `dateLabel`, `title` (generic text when names hidden), `amountText` right-aligned. Click → `hisaab://dues`. Empty → "Nothing due this week".

#### Widget 5 — Quick Add (complete reference)
```kotlin
class QuickAddWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single
    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { QuickAddContent(context) }
}
class QuickAddWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = QuickAddWidget() }

@Composable
private fun QuickAddContent(context: Context) {
    Row(GlanceModifier.fillMaxSize().background(WidgetColors.canvas).cornerRadius(20.dp).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        QuickTile(context, R.string.action_expense, "hisaab://add/expense", WidgetColors.expense)
        Spacer(GlanceModifier.width(6.dp))
        QuickTile(context, R.string.action_income, "hisaab://add/income", WidgetColors.income)
        Spacer(GlanceModifier.width(6.dp))
        QuickTile(context, R.string.action_transfer, "hisaab://add/transfer", WidgetColors.transfer)
        Spacer(GlanceModifier.width(6.dp))
        QuickTile(context, R.string.action_karz, "hisaab://add/karz", WidgetColors.debt)
    }
}

@Composable
private fun RowScope.QuickTile(context: Context, @StringRes label: Int, uri: String, color: ColorProvider) {
    Box(GlanceModifier.defaultWeight().fillMaxHeight().background(color).cornerRadius(14.dp).clickable(openApp(context, uri)),
        contentAlignment = Alignment.Center) {
        Text(context.getString(label), style = TextStyle(color = WidgetColors.onTile, fontSize = 12.sp, fontWeight = FontWeight.Bold), maxLines = 1)
    }
}
```
(Quick Add shows **text labels**, not icons only. Contrast of white text on each tile colour is checked in the contrast test.)

### 13.4 Declarations

`res/xml/widget_next_prayer_info.xml` (the other four are identical in structure; only sizes, description and preview differ — Today's Namaz: `minWidth=250dp, minHeight=180dp, targetCellWidth=4, targetCellHeight=3`; Needs: `180×180, 3×3`; Dues: `250×110, 4×2`; Quick Add: `250×60, 4×1, resizeMode=horizontal`):
```xml
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:minWidth="180dp" android:minHeight="110dp"
    android:targetCellWidth="3" android:targetCellHeight="2"
    android:minResizeWidth="110dp" android:minResizeHeight="60dp"
    android:resizeMode="horizontal|vertical"
    android:updatePeriodMillis="0"
    android:widgetCategory="home_screen"
    android:initialLayout="@layout/glance_default_loading_layout"
    android:previewLayout="@layout/widget_preview_next_prayer"
    android:description="@string/widget_next_prayer_desc" />
```
`res/layout/widget_preview_next_prayer.xml` — a static picture shown only in the launcher's widget picker (a `LinearLayout` with `TextView`s using generic wording such as "Next namaz" / "Time · Mosque name"). It is not app data and not stored anywhere; keep it clearly generic (no invented amounts or names).

Manifest receivers (inside `<application>`):
```xml
<receiver android:name=".widget.NextPrayerWidgetReceiver" android:exported="true" android:label="@string/widget_next_prayer_name">
    <intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE" /></intent-filter>
    <meta-data android:name="android.appwidget.provider" android:resource="@xml/widget_next_prayer_info" />
</receiver>
<!-- repeat for TodayPrayersWidgetReceiver, NeedsWidgetReceiver, DuesWidgetReceiver, QuickAddWidgetReceiver -->
```

### 13.5 Keeping widgets fresh (no servers, no polling loops)
```kotlin
// widget/HisaabWidgets.kt
object HisaabWidgets {
    suspend fun updateAll(context: Context) {
        NextPrayerWidget().updateAll(context)
        TodayPrayersWidget().updateAll(context)
        NeedsWidget().updateAll(context)
        DuesWidget().updateAll(context)
        QuickAddWidget().updateAll(context)
    }

    /** Debounced: many writes in a row cause one refresh ~3 s later. Call after any committed change to needs, debts, installments, recurring, kameti, reminders, mosques or prayer/widget settings. */
    fun refreshSoon(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            "widget-refresh", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<WidgetRefreshWorker>().setInitialDelay(3, TimeUnit.SECONDS).build()
        )
    }

    /** Schedules the next refresh just after the next prayer event so the widget never shows a passed prayer as "next". */
    fun scheduleBoundary(context: Context, nextEventAt: LocalDateTime?) {
        val delayMin = nextEventAt?.let { Duration.between(LocalDateTime.now(), it).toMinutes() + 1 }?.coerceIn(1, 360) ?: 360
        WorkManager.getInstance(context).enqueueUniqueWork(
            "widget-boundary", ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<WidgetRefreshWorker>().setInitialDelay(delayMin, TimeUnit.MINUTES).build()
        )
    }

    fun ensurePeriodic(context: Context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "widget-periodic", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WidgetRefreshWorker>(30, TimeUnit.MINUTES).build()
        )
    }
}

class WidgetRefreshWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        HisaabWidgets.updateAll(applicationContext)
        // find the next prayer event (if prayer is configured) and schedule the next boundary refresh
        WidgetData.prayer(applicationContext)?.snapshot?.next?.at.let { HisaabWidgets.scheduleBoundary(applicationContext, it) }
        return Result.success()
    }
}
```
Call `HisaabWidgets.ensurePeriodic(context)` once after the first frame (root composable `LaunchedEffect`). Repositories call `refreshSoon` **after** a successful transaction (never inside it). Pinning from the app: Settings → Widgets has an "Add to home screen" button per widget using `AppWidgetManager.requestPinAppWidget(ComponentName(context, XReceiver::class.java), null, null)` when `isRequestPinAppWidgetSupported`; otherwise the button is replaced by the instruction "Long-press the home screen → Widgets → Hisaab".

### 13.6 Settings → Widgets screen
Three switches with one-line effects:
* **Show amounts on widgets** (default OFF) — "When off, prices and amounts appear as ₨ ••••."
* **Show names of dues on widgets** (default OFF) — "When off, dues show words like 'Bill due' instead of the person or bill name."
* **Show shopping-list names on widgets** (default ON).
Plus: the five "Add to home screen" rows (name, size hint, button), and the note *"Anyone who can see your home screen can see widget contents. Prayer widgets always show full details."* Changing a switch writes the setting then calls `HisaabWidgets.refreshSoon`.

---

## 14. Data Layer — Database v6 (additive only), Settings Store, Migration

### 14.1 Principles
* The current database is **version 5** (verify in the `@Database` annotation — do not assume). v6 only **adds** tables and indexes (D-03). No existing table or column is renamed, dropped or retyped.
* Schema export must be on (`exportSchema = true`, KSP/kapt `room.schemaLocation` set to `$projectDir/schemas`); commit `schemas/<db class>/5.json` (generate it **before** changing anything by building the unchanged project once) and `6.json`.
* Each migration is unit-tested with `MigrationTestHelper` using real rows (§17).

### 14.2 New entities
```kotlin
// data/model/PrayerEntities.kt
@Entity(tableName = "mosque", indices = [Index("archived")])
data class MosqueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val area: String = "",
    val note: String = "",
    val isPrimary: Boolean = false,
    val sortOrder: Int = 0,
    val archived: Boolean = false,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "mosque_jamaat",
    foreignKeys = [ForeignKey(entity = MosqueEntity::class, parentColumns = ["id"], childColumns = ["mosqueId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("mosqueId"), Index(value = ["mosqueId", "prayer", "effectiveFromEpochDay"], unique = true)]
)
data class MosqueJamaatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mosqueId: Long,
    val prayer: String,                  // Prayer.key: FAJR, DHUHR, ASR, MAGHRIB, ISHA, JUMUAH
    val mode: String,                    // "FIXED" | "AFTER_START"
    val fixedMinute: Int? = null,        // 0..1439 when FIXED
    val offsetMinutes: Int? = null,      // 0..180 when AFTER_START
    val effectiveFromEpochDay: Long
)

// Only if the project has NO settings store already (D-17). Otherwise reuse the existing one behind the SettingsStore interface.
@Entity(tableName = "app_setting")
data class AppSettingEntity(@PrimaryKey val key: String, val value: String)

fun MosqueJamaatEntity.toRule() = JamaatRule(
    mosqueId, Prayer.fromKey(prayer) ?: Prayer.DHUHR, JamaatMode.valueOf(mode), fixedMinute, offsetMinutes, effectiveFromEpochDay
)
```
Add all three to `@Database(entities = [...], version = 6)` and expose `abstract fun prayerDao(): PrayerDao` and `abstract fun settingDao(): SettingDao`.

### 14.3 DAOs
```kotlin
@Dao
interface PrayerDao {
    @Query("SELECT * FROM mosque WHERE archived = 0 ORDER BY isPrimary DESC, sortOrder, name COLLATE NOCASE")
    fun observeMosques(): Flow<List<MosqueEntity>>

    @Query("SELECT * FROM mosque ORDER BY isPrimary DESC, sortOrder, name COLLATE NOCASE")
    suspend fun allMosquesOnce(): List<MosqueEntity>

    @Query("SELECT * FROM mosque_jamaat")
    fun observeRules(): Flow<List<MosqueJamaatEntity>>

    @Query("SELECT * FROM mosque_jamaat")
    suspend fun rulesOnce(): List<MosqueJamaatEntity>

    @Insert suspend fun insertMosque(m: MosqueEntity): Long
    @Update suspend fun updateMosque(m: MosqueEntity)
    @Query("UPDATE mosque SET isPrimary = 0") suspend fun clearPrimary()
    @Query("SELECT COUNT(*) FROM mosque WHERE archived = 0") suspend fun activeMosqueCount(): Int
    @Query("DELETE FROM mosque WHERE id = :id") suspend fun deleteMosque(id: Long)   // cascades jamaat rows

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertRule(r: MosqueJamaatEntity): Long
    @Query("DELETE FROM mosque_jamaat WHERE mosqueId = :mosqueId AND prayer = :prayer AND effectiveFromEpochDay = :day")
    suspend fun deleteRule(mosqueId: Long, prayer: String, day: Long)
}

@Dao
interface SettingDao {
    @Query("SELECT * FROM app_setting WHERE substr(`key`, 1, length(:prefix)) = :prefix")
    fun observe(prefix: String): Flow<List<AppSettingEntity>>
    @Query("SELECT * FROM app_setting WHERE substr(`key`, 1, length(:prefix)) = :prefix")
    suspend fun getAll(prefix: String): List<AppSettingEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putAll(values: List<AppSettingEntity>)
    @Query("DELETE FROM app_setting WHERE `key` IN (:keys)") suspend fun remove(keys: List<String>)
}
```
`PrayerRepository.saveMosque(...)` (all in one `db.withTransaction`): validate → if `makePrimary` or it is the first mosque → `clearPrimary()` → insert/update mosque → for each filled prayer `upsertRule(...)`; for each *cleared* prayer on that effective date `deleteRule(...)`; return `Result`. After commit → `PrayerReschedule.enqueue(context)` and `HisaabWidgets.refreshSoon(context)`. Deleting/archiving the primary mosque promotes the chosen replacement in the same transaction.

### 14.4 Settings store
```kotlin
interface SettingsStore {
    fun observe(prefix: String): Flow<Map<String, String>>
    suspend fun getAll(prefix: String): Map<String, String>
    suspend fun putAll(values: Map<String, String>)
    suspend fun remove(keys: Collection<String>)
}
class RoomSettingsStore(private val dao: SettingDao) : SettingsStore {
    override fun observe(prefix: String) = dao.observe(prefix).map { rows -> rows.associate { it.key to it.value } }.distinctUntilChanged()
    override suspend fun getAll(prefix: String) = dao.getAll(prefix).associate { it.key to it.value }
    override suspend fun putAll(values: Map<String, String>) = dao.putAll(values.map { AppSettingEntity(it.key, it.value) })
    override suspend fun remove(keys: Collection<String>) = dao.remove(keys.toList())
}
```
If the project already stores settings (DataStore/SharedPreferences/Room), keep that and implement `SettingsStore` on top of it instead of adding `app_setting` — then v6 adds only the two mosque tables. Whatever is chosen, **widgets, workers and receivers must be able to read it without an Activity**.

### 14.5 Migration 5 → 6
Reference SQL (replace with the SQL in the generated `schemas/…/6.json` `createSql` fields if they differ even by whitespace — Room validates the result against the schema):
```kotlin
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `mosque` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `area` TEXT NOT NULL, `note` TEXT NOT NULL, `isPrimary` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `archived` INTEGER NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_mosque_archived` ON `mosque` (`archived`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `mosque_jamaat` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `mosqueId` INTEGER NOT NULL, `prayer` TEXT NOT NULL, `mode` TEXT NOT NULL, `fixedMinute` INTEGER, `offsetMinutes` INTEGER, `effectiveFromEpochDay` INTEGER NOT NULL, FOREIGN KEY(`mosqueId`) REFERENCES `mosque`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_mosque_jamaat_mosqueId` ON `mosque_jamaat` (`mosqueId`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_mosque_jamaat_mosqueId_prayer_effectiveFromEpochDay` ON `mosque_jamaat` (`mosqueId`, `prayer`, `effectiveFromEpochDay`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `app_setting` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))")   // omit if the project already has a settings store
        // Performance indexes (§10.3) — ONLY those that the generated 5.json does not already contain, and each one MUST also be declared with @Index on its entity:
        // db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId_dateEpochMs` ON `transactions` (`accountId`, `dateEpochMs`)")
        // naming rule: index_<table>_<col1>_<col2>; column names are the REAL ones from the entity (read them first)
    }
}
```
Wire it with `.addMigrations(MIGRATION_5_6)` (plus any existing migrations) — never `fallbackToDestructiveMigration*`.

**Migration test (androidTest or Robolectric with `MigrationTestHelper`):** create v5 with representative rows in `accounts`, `categories`, `transactions` (income, expense, transfer), `debts` + `debt_events`, `needs`, `kameti`, `recurring_rules`; run `runMigrationsAndValidate("hisaab_database.db"-name, 6, true, MIGRATION_5_6)`; assert (a) every pre-existing table's row count is unchanged, (b) each account's computed balance is identical before and after, (c) the new tables exist and are empty, (d) `PRAGMA foreign_key_check` returns no rows, (e) inserting a `mosque` + `mosque_jamaat` row works and deleting the mosque cascades the jamaat row.

**If the migration cannot be made to validate, stop and report the exact Room error in `brain.md`; never "fix" it by deleting data.**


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

## 17. Test Plan (write the tests, run them, report real numbers)

Use the project's existing setup (JUnit + Robolectric on the JVM; add `androidTest` only if an emulator/device is available). **Report the real count of tests that ran and passed in `brain.md`; never copy numbers from older reports.**

### 17.1 Pure unit tests (JVM)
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

### 17.6 Release checklist (Phase 9)
No `INTERNET` (checked by `verifyManifestPermissions`) · no seeded/demo data (`grep -rn "sample\|demo\|dummy\|fake" app/src/main`) · no `fallbackToDestructiveMigration` · no `TODO(`/`onClick = {}` · no `Color(0x` outside `ui/theme/` · no hard-coded UI strings in composables · no `Double/Float` on money paths · prayer disclaimer visible · widgets masked by default · backup round-trip proven · release build launches.

---

## 18. Phased Plan (one phase per AI Studio response; do not start the next phase until the gate passes)

| Phase | Work | Spec sections to read | Gate (must be true, with evidence in `brain.md`) |
|---|---|---|---|
| **0 Audit & defect sweep** | Inspect repo/Git/Gradle/manifest/DB/screens/tests; build baseline; run the §2.1 searches; create `docs/QA_DEFECTS.md` and the audit table (Implemented / Partial / Missing / Conflicting); record the real package, DB version, settings mechanism, test count | §0, §1, §2, §3 | Baseline build result recorded; audit complete; no code changed except `brain.md` and `docs/` |
| **1 Safety net & data** | Write invariant tests for the **existing** accounting (§15.1) and fix any failure; verify `PkrFormatter`/`Money`; settings store (§14.4); **DB v6 migration** (mosque tables, indexes) + migration test; `app_setting` or adapter | §14, §15.1, §3 (D-01…D-03, D-17) | All new tests green; migration test proves balances/row counts unchanged; `5.json` and `6.json` committed |
| **2 Design foundation** | Tokens (§5), theme + AMOLED, typography, window class, component library (§6), icon registry + custom vectors + adaptive icon + splash (§9), `UiState` (§10.2), contrast test; **migrate the existing screens to the new theme without moving layouts yet** | §4, §5, §6, §9, §10.2, §17.1 | App builds and launches; light/dark/AMOLED work; contrast test green; no `Color(0x` outside theme; lime removed |
| **3 Namaz module** | `core/prayer` (§12.2–12.7) + tests; DB access + repository + ViewModel; Prayer screen, mosque editor, city picker, settings, week sheet, Qibla; notifications/alarms/workers/receivers (§12.8–12.9); Next-Prayer card on the **existing** Home; Plans tile | §12, §14.2–14.3, §16.1–16.2, §17.2 | All §17.2 tests green; on a device/emulator: choose Karachi → times appear; add a mosque → mosque name shows next to the jamaat time on the row **and** the Next card; reminders fire (or the exact reason they cannot is documented) |
| **4 Architecture split, adaptive navigation, Home redesign** | Split repository/DAO/ViewModels (§10.1), `AdaptiveScaffold` + rail + `ListDetailPane` (§7), deep links through the lock gate (§7.3), dialogs → sheets (§8.1), new Home (§8.2) | §7, §8.1, §8.2, §10 | Tests still green after each split step; Home order matches §8.2; layouts verified at the sizes in §4.3 (previews or screenshots) |
| **5 Remaining screens & polish** | Ledger (§8.3), Karz (§8.4), Plans hub (§8.5), What I Need (§8.6), Settings (§8.7), transaction detail (§8.8), **onboarding** (§8.9), empty states (§8.10), **Diagnostics** (§8.11), Dues model + calendar (§15.2), shortcuts (§15.11) | §8, §15.2, §15.11 | Every list has loading/empty/error/content; no dead buttons (grep); calendar shows real due items; previews at 360/411/600/800/1280 dp at font scale 1.0 and 1.3 |
| **6 Widgets & finance reminders** | Five Glance widgets (§13), refresh strategy, Settings → Widgets; daily dues reminder (§15.3) | §13, §15.3 | Widget data-loader tests green; the five widgets can be added from the launcher (or the exact blocker is documented); privacy defaults verified (amounts masked); tapping each opens the right screen after unlock |
| **7 Data hardening** | Zakat relabel + wizard rules (§15.4), checklist items (§15.5), backup/restore audit and fixes (§15.6), receipts (§15.7), self-check (§15.8), CSV safety (§15.9) | §15.4–15.9 | Backup round-trip + tamper tests green; no misleading labels remain; self-check repair is preview+confirm |
| **8 Accessibility, localization, performance, motion QA** | §11 checklist, 200 % font test, TalkBack labels, RTL/Urdu check, `StrictMode` pass, remove main-thread work, indexes verified, reduced-motion behaviour, shimmer/animations only when needed, `docs/PERF_NOTES.md`; optional bank-message import (§15.10) only if everything above is green | §10, §11, §6.7, §15.10 | Checklist items ticked with evidence; no `StrictMode` violations on the main flows |
| **9 Final verification** | Full build/test/lint, `verifyManifestPermissions`, release build, README (setup, offline/privacy model, permissions table, backup guide, prayer-time disclaimer, known limitations, applicationId note D-04), final diff review, `brain.md` final, final report (Completed / Partial / Blocked / Not started) | §16.4, §16.5, §17.6 | Release checklist true or each exception listed as a known limitation |

**After every phase:** build + run tests, inspect the diff, fix regressions, update `brain.md` (what changed, commands actually run + result summaries, API substitutions, limitations, next phase), commit with a descriptive message (e.g. `feat(prayer): calculation engine, mosque jamaat times, reminders`). Do not commit secrets, backups or personal data.

**If you run out of room mid-phase:** stop at a **file boundary** (never mid-file), write the status and the list of remaining files to `brain.md`, and tell the owner exactly: *"Say 'continue Phase N' to resume."* Do not compress or skip files to "fit".

---

## 19. Prompts to Paste into Google AI Studio

### 19.1 Master prompt (paste once, at the start)
```
Read Hisaab_Do_Bhai_Master_Specification.md (v5.0 "Clay Noor") completely before doing anything. It is the single source of truth and replaces every earlier version. It was written for a smaller model than the one that wrote it, so follow it literally: do not skip rules in section 0, do not invent APIs, do not leave stubs, do not claim a build or test passed unless you saw it pass.

The project already exists (see Up_Until_Now.md: Kotlin, Jetpack Compose, Material 3, Room database version 5, 20 tables, offline only). Do NOT rewrite the app from scratch and do NOT delete user data. Inspect the repository first, preserve all uncommitted work, and discover the real package name, database version, settings mechanism and Gradle task names instead of assuming them.

The owner's problems: the built app does not look or work as intended, so section 2 lists suspected defects that you must verify and fix. The owner also asked for: a refined "Clay Noor" design (light, dark and AMOLED), smooth local animations, tablet-responsive layouts, namaz (prayer) times that show the MOSQUE NAME next to the jamaat time on every row, card, notification and widget, and five home-screen widgets (Next Namaz, Today's Namaz, What I Need, Dues This Week, Quick Add). The primary phone is an Infinix with a 6.78-inch 1080x2436 AMOLED display and a centred punch-hole camera, so keep every element out of the status-bar band and keep at least 16 dp side padding.

Rules that never change: money is integer paisa (Long); every multi-record financial write is one Room transaction; no INTERNET permission, analytics, ads, cloud, SMS or location permission; no seeded or fake data; no destructive migration; every control either works, is disabled with a visible reason, or does not exist; all user-facing text lives in strings.xml.

Work in the phases of section 18, ONE phase per response, and finish each phase completely (code compiles, tests pass, brain.md updated) before the next. For each phase: (1) list the files you will create or change, (2) output COMPLETE files (never fragments, never "...rest unchanged"), (3) list the exact commands you ran and what they printed, (4) update brain.md. If you cannot run Gradle, say so and list the commands for the owner. If you run out of room, stop at a file boundary, record the remaining files in brain.md and tell the owner to say "continue Phase N".

Start now with Phase 0 only: audit the repository, run the defect searches in section 2.1, create docs/QA_DEFECTS.md and the audit table in brain.md, and build the project to record the baseline. Do not change application code in Phase 0.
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
```

---

## 20. Final Product Rule

A beautiful screen with a wrong balance is a failed implementation. A prayer time that disagrees between the app, the notification and the widget is a failed implementation. A reminder or widget that records a payment is a failed implementation. A backup that cannot be restored is a failed implementation. When in doubt choose the behaviour that is **transparent, reversible, testable, and under the owner's control** — and tell the owner honestly what was and was not done.

---

## Appendix A — New and changed files (checklist)

**New (package paths under `app/src/main/java/com/example/`; adapt to the real package):**
`core/prayer/{PrayerModels,PrayerCalculator,Qibla,HijriDate,PrayerCities,PrayerConfig,JamaatResolver,PrayerEngine,PrayerAlarmPlanner,PrayerSettings}.kt` · `core/prayer/android/{PrayerAlarmScheduler,PrayerAlarmReceiver,SystemEventReceiver,PrayerRescheduleWorker,PrayerTopUpWorker,NotificationChannels}.kt` · `core/dues/{DueModels,DueRepository}.kt` · `core/accounting/TransactionTypeRules.kt` · `core/export/CsvWriter.kt` · `core/backup/BackupCrypto.kt` · `data/model/PrayerEntities.kt` · `data/database/{PrayerDao,SettingDao}.kt` · `data/repository/{PrayerRepository,SettingsRepository,DueRepository}.kt` · `ui/theme/{HisaabColors,HisaabAppTheme,HisaabDimens,HisaabType,WindowClass,HisaabIcons}.kt` · `ui/components/{HisaabHaptics,ClaySurface,ClayButton,AnimatedAmountText,Motion,HisaabSheet,EmptyState,EntranceTracker}.kt` · `ui/navigation/{AdaptiveScaffold,ListDetailPane,HisaabTransitions,PendingDeepLink}.kt` · `ui/prayer/{PrayerScreen,PrayerRow,NextPrayerCard,MosqueEditorSheet,MosqueCard,CityPicker,PrayerSettingsScreen,WeekSheet,QiblaCard,PrayerUi}.kt` · `ui/dues/DuesCalendarScreen.kt` · `ui/onboarding/OnboardingScreen.kt` · `ui/settings/{WidgetSettingsScreen,DiagnosticsScreen}.kt` · `ui/viewmodel/{UiState,HomeViewModel,LedgerViewModel,KarzViewModel,PlansViewModel,NeedsViewModel,KametiViewModel,ZakatViewModel,PrayerViewModel,SettingsViewModel}.kt` · `widget/*` (§13.2) · `HisaabApp.kt` (Application) if it does not exist.
**New resources:** `drawable/{ic_mosque,ic_chai,ic_launcher_foreground,ic_launcher_monochrome}.xml`, `mipmap-anydpi-v26/{ic_launcher,ic_launcher_round}.xml`, `values/ic_launcher_background.xml`, `xml/widget_*_info.xml` (5), `layout/widget_preview_*.xml` (5), `values/strings.xml` additions (Appendix B), `values-v31/themes.xml` for the splash if needed.
**Changed:** `AndroidManifest.xml`, `build.gradle.kts` (+ `verifyManifestPermissions`), `HisaabDatabase.kt` (v6 + migration), `MainActivity.kt` (splash, edge-to-edge, lock gate, deep links, theme, reduced motion), existing screens (re-skin → relayout), existing repository/DAO/ViewModel (split), README, `brain.md`, `docs/QA_DEFECTS.md`, `docs/PERF_NOTES.md`.

## Appendix B — New string keys (add to `res/values/strings.xml`; wording may be refined, keys must exist)
`prayer_*` (§12.5) · `prayer_setup_cta_short` = "Set up namaz times" · `widget_jamaat_line` = "Jamaat %1$s · %2$s" · `widget_then` = "Then" · `widget_needs_title` = "What I need" · `widget_needs_empty` = "Nothing to buy" · `widget_more` = "+%1$d more" · `widget_need_hidden` = "Item" · `widget_next_prayer_name`/`_desc`, `widget_today_prayers_name`/`_desc`, `widget_needs_name`/`_desc`, `widget_dues_name`/`_desc`, `widget_quick_add_name`/`_desc` · `action_expense`, `action_income`, `action_transfer`, `action_karz` · `due_generic_bill` = "Bill due", `due_generic_karz_owe` = "Karz — you owe", `due_generic_karz_owed` = "Karz — owes you", `due_generic_kameti` = "Kameti due", `due_generic_reminder` = "Reminder" · `hijri_months` (string-array, 12 items) · `nav_home`, `nav_ledger`, `nav_karz`, `nav_plans`, `nav_settings` · reminder/permission/helper texts of §12.8–12.9 and §15.3.

## Appendix C — Deliberately not included (be honest in README and the final report)
* **Azan audio** (no audio asset can be generated here). Notifications use the system sound. A future version can add an owner-supplied audio file picked through the system picker.
* **Live compass for Qibla** (needs sensors; the card shows a calculated bearing only).
* **Prayer log / missed-prayer (qaza) tracker**, **monthly timetable PDF**, **balance widget**, **Quick Settings tile**, **automatic SMS reading** — out of scope for v5.0.
* **Moon-sighting Hijri dates** — Umm al-Qura calendar with a manual offset only.
* **Cloud sync / multi-device** — never (privacy model).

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

## Appendix E — Questions the owner can answer later (the work does not wait for them)
1. Screenshots or a list of exactly which screens look/work wrong — they override the hypotheses in section 2.
2. Which Asr method your mosque follows (default Hanafi) and which calculation method matches your local timetable (default Karachi).
3. The mosque name(s) and jamaat times to enter.
4. A final app name / `applicationId` before any store release (D-04).
