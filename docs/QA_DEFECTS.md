# Hisaab Do Bhai (حساب دو بھائی) — QA Defect Sweep & Audit (Phase 0)

**Date:** 2026-10-27  
**Master Specification:** v5.0 "Clay Noor"  
**Audit Baseline:** Room Database v5 (20 tables), Commit/Baseline Build: `BUILD SUCCESSFUL` (33 actionable tasks, 69 unit tests passed, 0 failures, 100% pass rate).

---

## 1. Section 2.1 Mandatory Defect Sweep Findings

The following table records the comprehensive static search results across the entire codebase (`app/src/main`) executed during Phase 0.

| File & Line | Identified Defect | Required Master Spec Fix | Status |
|---|---|---|---|
| `app/src/main/res/xml/data_extraction_rules.xml:8` | Template `<!-- TODO: Use <include> and <exclude> -->` comment | Clean up backup include/exclude rules to exclude receipts and temp files | Pending (Phase 7) |
| `PlansHubScreen.kt:176, 177, 273, 274` | Hardcoded colors `Color(0xFFB45309)` and `Color(0xFFFDE68A)` | Replace with Clay Noor semantic tokens (`HisaabColors`) | Pending (Phase 2) |
| `ClayEmptyState.kt:94, 102` | Hardcoded colors `Color(0x33000000)` and `Color(0xFF9EA810)` | Replace with themed layered clay shadow and accent tokens | Pending (Phase 2) |
| `ExpressSpeedDialFAB.kt:110, 119, 128, 137, 146, 155` | Hardcoded category colors `Color(0xFFD4A373)`, `Color(0xFFE07A5F)`, etc. | Centralize preset category accents in `HisaabColors` | Pending (Phase 2) |
| `ClayAnalyticsSection.kt:92-94` | Hardcoded palette array `listOf(Color(0xFFE07A5F), ...)` | Move palette definition to design system tokens | Pending (Phase 2) |
| `ClayBarChart.kt:137, 150` | Hardcoded grid/axis colors `Color(0xFFECEAE4)`, `Color(0xFFD4D0C7)` | Migrate to `HisaabColors.border` and `HisaabColors.inkSecondary` | Pending (Phase 2) |
| `ClayDonutChart.kt:138` | Hardcoded bevel `Color(0xFFEBE8E1)` | Use `ClaySurface` / theme token | Pending (Phase 2) |
| `KarzLiabilityGauge.kt:144` | Hardcoded bevel `Color(0xFFEBE8E1)` | Use `ClaySurface` / theme token | Pending (Phase 2) |
| `Color.kt:14, 15` | Lime accent tokens `ClayAccentLime (#EEF773)` and `ClayAccentLimeDeep (#CBD810)` | Retire lime accent; replace with Clay Noor warm terracotta & slate tokens | Pending (Phase 2) |
| `Color.kt:17, 34` | Hairline border `1.dp` on every card (`#D1CDC7`) creating flat/clinical look | Implement soft layered elevation, tonal boundaries, and retired hairlines | Pending (Phase 2) |
| `Color.kt` | Missing AMOLED black theme (`#000000` canvas) and dark color tokens | Implement `HisaabColors.Light`, `HisaabColors.Dark`, and `HisaabColors.Amoled` | Pending (Phase 2) |
| `HisaabApp.kt:70-89` | 20+ StateFlows collected simultaneously at root level | Split into focused ViewModels per screen with narrow flows | Pending (Phase 4) |
| `HisaabApp.kt:114` | Fixed width cap `widthIn(max = 840.dp)` on NavigationBar with no adaptive rail/panes | Implement `AdaptiveScaffold` (compact bottom bar, medium/expanded rail & 2-pane) | Pending (Phase 4) |
| Entire codebase | Zero occurrences of `imePadding()` on input forms | Add `Modifier.imePadding()` to all sheets, full-screen forms, and scrolling columns | Pending (Phase 4/5) |
| `AndroidManifest.xml` | Missing `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM` | Add required notification permissions and broadcast receivers | Pending (Phase 3/6) |
| `app/src/main/java` | No `AlarmManager`, `WorkManager` workers, or notification channels | Build `PrayerAlarmScheduler`, `SystemEventReceiver`, and notification managers | Pending (Phase 3/6) |
| `HisaabRepository.kt:620` | `saveReceiptImage` returns `targetFile.absolutePath` instead of relative file name | Store relative filename under `filesDir/receipts/` and add migrator | Pending (Phase 7) |
| `HisaabRepository.kt` | Multi-record database modifications executed sequentially without `withTransaction` | Wrap all multi-record mutations in `db.withTransaction { ... }` | Pending (Phase 4/7) |
| `HisaabRepository.kt:1380` | `exportDataAsJsonFile` exports plain unencrypted JSON; label claims encrypted | Implement AES-256-GCM / PBKDF2 authenticated `.hisaab` backup & restore | Pending (Phase 7) |
| `ZakatScreen.kt` | Misleading label "Live Nisab Calculator" and implied automatic asset pooling | Relabel to "Nisab & Zakat estimate" and make all lines user-selectable | Pending (Phase 7) |
| Form Dialogs (15+ locations) | Critical financial inputs inside modal `AlertDialog`/`Dialog`: `AddAccountDialog`, `ReservedMoneyDialog`, `DebtRepaymentDialog`, `DebtAdvanceDialog`, `RecordContributionDialog`, `ClaimPayoutDialog`, `AddNeedDialog`, `AddCharityPaymentDialog`, `AddRecurringRuleDialog`, `AddCategoryDialog`, `ReconciliationDialog`, `RestoreDataDialog` | Convert all entry forms to accessible modal bottom sheets or full-screen routes | Pending (Phase 4/5) |
| `KarzScreen.kt:303` | `items(KarzFilterTab.values())` missing explicit item key | Add `key = { it.name }` for consistent list diffing | Pending (Phase 5) |
| `HisaabDatabase.kt` | Database version is 5; missing tables for mosques, jamaat times, and settings | Create additive migration `MIGRATION_5_6` adding `mosques`, `jamaat_rules`, `app_settings` | Pending (Phase 1) |
| App Launcher & Info | Missing home screen widgets (Glance) | Implement 5 Jetpack Glance widgets with masked privacy by default | Pending (Phase 6) |
| Onboarding & Diagnostics | Missing first-run onboarding and diagnostics screen | Add Onboarding flow and Diagnostics screen in Settings → About | Pending (Phase 5) |

---

## 2. Invariant & Accounting Baseline Verification

- **Current Database Version:** Room v5 (`hisaab_database.db`)
- **Number of Existing Entities/Tables:** 20
- **Existing Tests:** 69 unit tests running on JUnit 4 + Robolectric (`:app:testDebugUnitTest`)
- **Baseline Test Result:** 69 passed, 0 failed, 0 skipped.
- **Money Invariant:** All money values stored and computed as integer `Long` paisa. No `Float` or `Double` on financial accounting paths.
