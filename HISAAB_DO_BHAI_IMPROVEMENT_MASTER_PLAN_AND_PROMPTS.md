# Hisaab Do Bhai — Improvement Master Plan & AI Development Prompts

**Document purpose:** A complete, implementation-ready roadmap and prompt library for improving the existing Hisaab Do Bhai Android application without rebuilding it or removing working features.

**Target coding agents:** Google AI Studio coding agent, Antigravity/Gemini, Freebuff/DeepSeek, or another repository-aware software engineering agent.

**Project:** Hisaab Do Bhai (حساب دو بھائی)

**Product direction:** A premium, offline-first Pakistani personal finance application with a refined iOS-inspired frosted-glass interface, reliable financial accounting, Karz, Kameti, Zakat and charity, savings, dues, prayer and Salah tools.

**Execution approach:** Audit first, fix critical risks, improve architecture, redesign the UI, enhance existing features, add new features, then validate release readiness. Execute one phase at a time. Do not attempt a risky all-at-once rewrite.

---

# PART I — MASTER PROJECT BRIEF

## 1. Mission

Improve the existing Hisaab Do Bhai application into a stable, secure, maintainable, polished and production-ready Android application. Preserve its existing purpose, offline-first architecture, financial data, domain logic and working functionality.

The work must cover:

- Security and privacy improvements.
- Financial and database integrity.
- Architecture and code-quality improvements.
- Complete UI/UX refinement using an iOS-inspired Apple Glass / Liquid Glass visual direction adapted to Android and Jetpack Compose.
- Improvements to existing finance, Karz, Kameti, Zakat, savings, dues, prayer, widgets, import/export and backup features.
- Carefully selected new features that fit the product.
- Testing, performance, accessibility, documentation and release preparation.

This is an **existing-project improvement task**, not a request to generate a new application. The current repository is the source of truth for implementation. The supplied architecture guide is a useful map, but it may be outdated. Verify every important statement against the actual code before making changes.

## 2. Product identity and principles

Hisaab Do Bhai is intended to help individuals and households manage money in Pakistan while keeping their financial and personal information on their device.

Core principles:

1. **Offline-first and local-only:** Core features must work without an internet connection. Do not add cloud accounts, analytics, advertising, tracking, remote AI services or network dependencies.
2. **Financial correctness:** A beautiful interface is not acceptable if balances, repayments, budgets or reports are wrong.
3. **Data preservation:** Existing financial data must not be silently discarded, reset, overwritten or corrupted.
4. **Privacy by design:** Collect the minimum permissions and keep sensitive details private.
5. **User control:** Financial entries, payment confirmations, imports, repairs and restorations must be transparent and confirmed where appropriate.
6. **Consistency:** Use one design system, one financial amount model and predictable interaction patterns.
7. **No fake functionality:** No dummy data, fake charts, placeholder buttons, simulated success, mock transactions or UI-only controls presented as working features.
8. **Incremental delivery:** Implement, test and document small coherent changes. Keep the app buildable throughout the work.

## 3. Existing project context from the supplied engineering guide

The architecture guide describes the following current project. Treat these as **reported facts to verify**, not as permission to assume the live repository has not changed.

### 3.1 Reported technology stack

- Kotlin 2.2.10.
- Android Gradle Plugin 9.1.1 and KSP 2.3.5.
- Jetpack Compose and Material 3.
- Navigation Compose 2.8.9.
- Room 2.7.0, with database schema version 6 and 26 entities reported.
- Kotlin Coroutines and Flow.
- WorkManager 2.10.0.
- Jetpack Glance 1.1.1 for six home-screen widgets.
- Moshi for JSON serialization.
- JUnit 4 and Robolectric for testing.
- Minimum SDK 24, target SDK 36 and compile SDK 36.1 are reported in the guide.
- The guide says there is no Gradle Wrapper. Verify this before running build commands.
- The guide reports no backend and no `INTERNET` permission. Preserve this unless the product owner explicitly changes the offline-only requirement.

### 3.2 Reported architecture

- Single-activity MVVM architecture.
- Jetpack Compose UI.
- Room database, DAOs and repositories.
- StateFlow-based ViewModels.
- Pure Kotlin domain engines for money, finance, Zakat, prayer, SMS parsing, export and backup.
- SharedPreferences for selected settings.
- App-private receipt and export files.
- Android alarms, WorkManager, receivers, shortcuts and widgets.

### 3.3 Reported current features

- Onboarding and initial wallet setup.
- Customizable dashboard and wallet scoping.
- Expense, income and inter-wallet transfers.
- Transaction templates and receipt attachments.
- Ledger, filtering, batch actions and manual bank/mobile-wallet SMS text import.
- PDF and CSV statements.
- Karz: money and item/service borrowing/lending, repayments, installments, settlement and slips.
- Kameti: contribution cycles and payouts.
- Zakat Nisab calculation, payment progress and charity records.
- Savings goals/jars and net worth.
- Multi-period spending insights.
- Unified dues calendar, recurring rules and reminders.
- Wishlist, bill splitter, calculators and global search.
- Offline prayer times, mosque Jamaat schedules, Qibla bearing, Hijri dates, fasting windows and Salah tracker.
- Six Glance home-screen widgets.
- App lock, biometric prompt, backup/restore and database diagnostics.

### 3.4 Reported UI direction today

The guide describes an existing “Clay Noor” system with warm ivory, emerald and gold colors; reusable Compose components; light, dark and AMOLED themes; Plus Jakarta Sans and Inter fonts; adaptive bottom navigation/rail; motion tokens; and accessibility considerations.

The improvement should evolve this identity into a refined **Frosted Emerald / Hisaab Glass** system. Do not abruptly discard the recognizable emerald identity or existing feature layouts.

## 4. Known concerns identified in the supplied guide

These are high-priority items to inspect in the actual repository:

### 4.1 Security

- The guide reports that `vault_pin` is stored as plaintext in `hisaab_security_prefs`.
- The guide reports that `verifyPin()` can accept a default `1234` when locking is enabled without a configured PIN.
- The guide reports AES-256-GCM encrypted backups using PBKDF2-HMAC-SHA256 and a 310,000-iteration configuration. Verify the exact implementation, parameters, file format and migration compatibility.
- The guide reports `android:allowBackup="false"`.
- The guide does not establish that the live Room database is encrypted at rest. Perform a threat-model review; do not claim that the database is encrypted unless verified.

### 4.2 Database and accounting integrity

- The guide reports Room schema version 6 and migrations 4→5 and 5→6.
- The guide reports `.fallbackToDestructiveMigration()`. Review its actual configuration and remove unsafe data-loss behavior only after migration paths and supported upgrade policy have been established.
- Transfers are reported as paired debit and credit rows linked by `transferId`. Every edit, void, reversal, export and repair operation must preserve the pair invariant.
- Karz repayments, Kameti contributions, recurring confirmations, savings wallet deductions and other linked financial operations need atomic, idempotent and consistent behavior.
- All financial totals must use integer `Long` paisa. Never use floating-point values for monetary totals.

### 4.3 Navigation and Android behavior

- The guide reports internal handling of `hisaab://` routes but no external VIEW intent filter. Decide whether external deep links are a supported product feature. Do not add an exported deep link entry point without validation, authentication and route guards.
- The guide reports a generic `Theme.MyApplication` style name in the manifest/theme resources.
- The guide reports deprecated biometric and Material 3 menu-anchor usage.
- The guide reports window sizing based on `LocalConfiguration.current` in `WindowClass.kt`.
- Verify onboarding reset behavior, receipt path migration, notification behavior, exact-alarm fallback and widget refresh behavior.

### 4.4 Maintainability

The guide reports oversized files including `HisaabRepository.kt`, `DebtDetailScreen.kt`, `SettingsScreen.kt`, `PrayerScreen.kt`, `HisaabViewModel.kt`, `ZakatScreen.kt`, `AddTransactionScreen.kt`, `LedgerScreen.kt` and `HisaabApp.kt`.

It also reports potentially unused repositories/components, duplicate money helpers, hardcoded strings/colors and outdated Markdown documentation. Confirm references before removing or refactoring anything.

### 4.5 Testing

The guide reports 135 JUnit/Robolectric test methods, but also states that some SDK 36 Robolectric tests may require artifacts unavailable in an offline environment. Verify the current test inventory and run the fullest practical test suite. Clearly report tests that were skipped or blocked.

---

# PART II — NON-NEGOTIABLE ENGINEERING RULES

## 5. Rules that apply to every phase

1. Do not rebuild the app from scratch.
2. Do not replace the current architecture wholesale just to make the code look cleaner.
3. Do not delete existing features, data models, routes, widgets, database tables or domain engines unless a repository-wide dependency and migration review proves they are obsolete and safe to remove.
4. Do not introduce dummy data, sample financial figures, placeholder content, fake charts or non-functional controls.
5. Do not claim a feature is complete unless the actual code path has been implemented and tested.
6. Do not change the application ID, namespace, database identity, signing identity or package structure casually. Such changes can break upgrades and access to existing app data.
7. Do not add `INTERNET`, SMS-reading, broad storage, GPS or unrelated permissions. Preserve the existing privacy boundary. Any requested permission change must be justified, reviewed and explicitly approved.
8. Do not add Firebase, analytics, ads, cloud sync, login, remote AI, telemetry or third-party tracking.
9. Keep money as integer paisa in `Long` values. Use checked arithmetic and explicit rounding rules. Floating-point may be used only for non-monetary presentation/geometry where suitable, never as the source of truth for money.
10. Keep domain calculations outside Composables.
11. Keep UI screens away from direct Room/DAO access. Access data through the established repository/ViewModel boundaries; fix documented exceptions deliberately.
12. Use database transactions for multi-record financial operations.
13. Make mutations idempotent where retries, repeated taps, workers or imports could otherwise duplicate entries.
14. Use explicit loading, empty, error, success and permission states. Never suppress important errors.
15. Keep the existing working behavior unless a documented defect requires a change.
16. Use existing design tokens and reusable components. New UI must not introduce arbitrary hardcoded colors, dimensions or typography.
17. Support light, dark and AMOLED themes, RTL, accessibility, large fonts and Reduce Motion.
18. Respect Android platform behavior and permission requirements.
19. Never log PINs, passphrases, account numbers, transaction notes, backup contents or other sensitive information.
20. Do not print secrets, signing credentials or private keys in terminal output, documentation or commits.
21. Update tests and the relevant documentation for every meaningful behavior or architecture change.
22. Keep each phase small enough to build, test and review before moving forward.
23. If a task cannot safely be completed because necessary code, history, credentials, device access or test infrastructure is unavailable, document the limitation. Do not fabricate a result.
24. Before database or financial changes, make a safe backup of test data and use fixtures that do not contain real personal information.
25. Preserve compatibility with existing user data and previously generated encrypted backups wherever technically possible.

## 6. Required workflow before editing

At the beginning of each new coding-agent session:

1. Read `agent.md` and the project README.
2. Inspect `settings.gradle.kts`, root and app Gradle files, version catalog, manifest, application entry point, navigation, database, repositories, ViewModels, themes and tests relevant to the requested task.
3. Inspect Git status and recent history if available. Do not overwrite user changes.
4. Confirm the current branch and identify uncommitted work.
5. Verify current build/test commands from the actual repository. Do not assume there is or is not a Gradle Wrapper.
6. Search for callers, references, migrations and tests before changing or deleting classes.
7. Create or update a task checklist and record the baseline build/test results.
8. Make the smallest coherent change that satisfies the phase.
9. Run focused tests, relevant broader tests, lint and build checks.
10. Review the diff for accidental deletions, permission changes, data loss risks, hardcoded values and unrelated refactoring.
11. Update `agent.md` and relevant documentation.
12. Report exactly what changed, what was tested, what failed, what remains and whether the build is currently healthy.

## 7. Definition of Done

A task is complete only when all applicable conditions are met:

- The feature works end-to-end, not merely visually.
- Existing behavior remains intact or any intentional behavior change is documented.
- Correct validation and error handling exist.
- Financial mutations are atomic and consistent.
- Database migrations are tested when schema changes are involved.
- Automated tests cover normal, edge and failure cases.
- UI is responsive, accessible and theme-compatible.
- No forbidden permissions or cloud/network dependencies were introduced.
- No dummy data or placeholders remain.
- Relevant documentation is current.
- Build/test results are reported honestly.

---

# PART III — MASTER ROADMAP

## 8. Priority levels

- **P0 — Critical:** Security, privacy, data-loss prevention and financial correctness. Complete before public release.
- **P1 — High:** Architecture, reliability, broken flows, accessibility and major UX issues.
- **P2 — Medium:** Existing-feature improvements and visual redesign.
- **P3 — Later:** New features and advanced enhancements after the foundation is stable.

## 9. Phase overview

| Phase | Name | Priority | Main outcome |
|---|---|---:|---|
| 0 | Repository audit and baseline | P0 | Verified understanding and safe work plan |
| 1 | Security and privacy hardening | P0 | Secure PIN, biometrics, backup and data handling |
| 2 | Financial correctness and database integrity | P0 | Reliable ledger and safe migrations |
| 3 | Architecture and technical debt | P1 | Smaller, testable and maintainable components |
| 4 | Frosted Emerald design system | P1 | Reusable iOS-inspired glass UI for Android |
| 5 | Core UI/UX redesign | P1 | Dashboard, navigation, transaction, ledger and Karz screens |
| 6 | Existing finance feature improvements | P1/P2 | Better wallets, budgets, Karz, Kameti, Zakat and savings |
| 7 | Dues, recurring payments and reminders | P2 | Reliable obligation calendar and user controls |
| 8 | Prayer, Salah and Ramadan improvements | P2 | More complete offline Islamic companion tools |
| 9 | New offline features | P3 | Reports, insights, receipt recognition and planning |
| 10 | Performance and accessibility | P1/P2 | Smooth, inclusive and resource-conscious app |
| 11 | QA, release and documentation | P0 | Verified release candidate |

**Execution rule:** Do not start the next phase merely because the current phase's code has been written. Complete its acceptance criteria and record the test results first.

---

# PART IV — DETAILED PHASE PLANS AND COPY-READY PROMPTS

Each phase below contains a prompt that can be given directly to the coding agent. Run them one at a time in the order listed. The agent must inspect the repository before editing.

# PHASE 0 — Repository Audit, Feature Inventory and Baseline

**Priority:** P0  
**Do not make broad code changes during this phase.**

## Goals

- Understand the actual current implementation.
- Verify the uploaded architecture guide against source code.
- Identify confirmed bugs versus unverified concerns.
- Establish the build/test baseline.
- Protect current local changes and user data.
- Create a prioritized execution plan.

## Audit checklist

- Project identity, application ID, namespace, SDK levels and Gradle setup.
- Dependencies and unused plugin configuration.
- Manifest permissions, exported components, receivers, providers and intent filters.
- Application entry point and navigation graph.
- Database entities, DAOs, migrations, type converters and destructive migration behavior.
- Money parsing, formatting, calculations and rounding rules.
- Financial mutations and linked records.
- PIN, biometric, lock timeout and screenshot protection.
- Backup encryption, restore validation and file handling.
- Onboarding and reset behavior.
- Receipt storage and path migration.
- Bank text parsing and duplicate detection.
- Alarm, notification, worker and widget behavior.
- Accessibility, RTL, adaptive layouts and themes.
- Existing tests, lint warnings, build failures and documentation freshness.

## Copy-ready prompt

> You are the senior Android engineer responsible for Hisaab Do Bhai. Start with a repository-wide audit only. Do not rebuild the application and do not make broad implementation changes yet.
>
> Read the existing `agent.md`, README and relevant documentation. Inspect the actual Kotlin, Compose, Gradle, manifest, Room, repository, ViewModel, domain, security, backup, widget, worker and test code. Treat the project guide as a map, not as proof that every statement is still accurate.
>
> Verify every reported issue in the repository. Classify findings as: **Confirmed defect**, **Confirmed technical debt**, **Potential issue requiring runtime verification**, **Outdated documentation**, or **Not an issue**. Include exact file paths and relevant class/function names.
>
> Build a complete feature inventory showing each feature's entry point, UI screen, ViewModel, repository/data source, database entities, background services and tests. Identify missing links or direct database access from the UI layer.
>
> Establish the baseline: inspect Git status, identify user changes, run the available build, focused tests, full tests where possible and lint. Record exact commands and results. Do not say that a command passed if it was not run. Clearly report environment-related failures separately from code failures.
>
> Review financial data integrity, permissions, security, database migration coverage, backup compatibility, deep links, notification behavior and offline-only compliance. Do not change the app ID, namespace, package structure, schema or permissions.
>
> Create or update `docs/IMPROVEMENT_ROADMAP.md` with prioritized findings, dependencies, risk, proposed implementation order and acceptance criteria. Update `agent.md` only if factual documentation corrections are necessary. Finish with a concise audit summary and a proposed Phase 1 task list.

## Acceptance criteria

- Every major feature has been inventoried.
- Confirmed and unconfirmed issues are separated.
- Baseline build/test/lint results are recorded.
- Git working tree changes are preserved.
- A roadmap exists with file-level targets and acceptance criteria.
- No unrelated code was changed.

---

# PHASE 1 — Security, Privacy and Vault Hardening

**Priority:** P0 — complete before public release.

## 1.1 PIN storage and setup

- Remove the default `1234` fallback completely.
- Require a user-defined PIN before enabling app lock.
- Never store plaintext PINs.
- Use a reviewed, platform-appropriate verifier design. Evaluate an Android Keystore-backed keyed verifier or a salted, deliberately expensive password-hash design with strong attempt throttling. Document why the selected design is appropriate for a short numeric PIN.
- Use per-installation random salt/secret material where relevant.
- Compare verification values safely.
- Add retry throttling and increasing lockout delays.
- Protect against process restart and device reboot edge cases.
- Define what happens if a Keystore key is invalidated or the device security configuration changes.
- Provide a secure recovery flow that does not silently bypass the lock or expose financial data.
- Migrate old plaintext PIN preferences safely and remove the plaintext value after successful migration.

## 1.2 Biometrics and app lifecycle

- Use the current supported AndroidX biometric API and explicitly define allowed authenticators.
- Handle no hardware, no enrollment, lockout, cancellation, interrupted prompt and device-credential fallback.
- Require reauthentication after the configured background grace period.
- Ensure sensitive destinations and deep links cannot bypass the lock screen.
- Make lock-state handling lifecycle-safe.

## 1.3 Privacy and storage

- Review `FLAG_SECURE` behavior and respect the user's setting.
- Ensure app switcher previews and notifications do not expose sensitive amounts or names when privacy mode is enabled.
- Audit logs, crash messages and diagnostics for personal/financial data.
- Review receipt, statement, backup and temporary file locations.
- Review the live database threat model. Do not claim at-rest database encryption unless implemented and verified.
- Keep the app local-only and preserve the permission guardrail.

## 1.4 Backup and restore security

- Review AES-GCM nonce/IV generation, key derivation, authentication, format versioning and error handling.
- Preserve compatibility with current valid backup files where possible.
- Clearly label encrypted backup and unencrypted export separately.
- Validate all backup content before modifying the live database.
- Restore into a safe staging/transactional process where practical.
- Create a pre-restore backup or a clear recovery path.
- Reject malformed, truncated, tampered, unsupported and wrong-passphrase files with clear errors.
- Avoid leaking passphrases or sensitive backup content in logs.

## Copy-ready prompt

> Implement Phase 1 security and privacy hardening for the existing Hisaab Do Bhai project. First inspect the exact current implementation and the Phase 0 audit. Do not start unrelated refactoring or UI redesign.
>
> Fix the Vault PIN issue first. Remove the insecure default `1234` acceptance path. Require the user to configure a PIN before app lock can be enabled. Never persist the raw PIN. Design and document a suitable verification mechanism for a short numeric PIN; evaluate Android Keystore-backed keyed verification versus a salted password hash, include rate limiting and lockout, and handle key invalidation and recovery explicitly. Migrate existing plaintext PIN users without losing their ability to unlock, then remove plaintext storage safely. Never silently lock users out or silently bypass authentication.
>
> Modernize biometric authentication using supported APIs and explicit authenticator policy. Handle enrollment, hardware absence, lockout, cancellation, device credentials and lifecycle transitions. Ensure navigation, widgets, notifications and deep links cannot expose protected data before authentication.
>
> Audit `FLAG_SECURE`, app switcher previews, notification content, widget privacy, logs, receipts, exported statements and temporary files. Keep sensitive information private by default where existing settings require it. Review whether the live Room database needs encryption based on a written threat model; do not claim database encryption unless it is actually implemented and tested.
>
> Audit encrypted backup/restore cryptography and the backup format. Preserve existing valid `.hisaab` compatibility where possible. Ensure fresh nonces, safe key derivation, authentication-tag verification, version validation, malformed-file handling and no secret logging. Validate a backup completely before replacing live data. Provide a recoverable restore path and clear distinction between encrypted backups and unencrypted JSON exports.
>
> Preserve offline-only behavior and the existing permission policy. Do not add cloud services, analytics, internet, SMS-reading, broad storage or unrelated permissions. Add focused tests for new PIN setup, old-PIN migration, invalid PIN, throttling, lockout, biometric states, app lifecycle, backup tampering, wrong passphrase, truncated files and failed restore. Run focused tests and build checks. Update `agent.md`, security documentation and the changelog. Report exactly what was changed and any remaining risks.

## Acceptance criteria

- No default PIN can authenticate.
- No plaintext PIN is stored after migration.
- PIN setup is mandatory before lock activation.
- Biometric and fallback flows are predictable and secure.
- Sensitive routes cannot bypass authentication.
- Backup tampering and invalid files are rejected.
- Failed restore does not damage current data.
- No forbidden permission or network dependency is introduced.
- Tests cover the security-critical edge cases.

---

# PHASE 2 — Financial Correctness, Database Integrity and Migration Safety

**Priority:** P0.

## 2.1 Accounting invariants

Define and test explicit invariants:

- Expense: decreases exactly one selected wallet by the recorded amount.
- Income: increases exactly one selected wallet by the recorded amount.
- Transfer: decreases the source and increases the destination exactly once, with paired records linked by a stable transfer identifier.
- Editing or voiding one transfer side must update the paired side atomically.
- Reversals must be traceable and must not create duplicate balance effects.
- Non-cash Karz must not affect wallet balances unless cash tracking is explicitly enabled.
- Cash-linked Karz events must update the ledger and debt balance consistently.
- Kameti contribution and payout links must not double count money.
- Savings jar entries must not double count an allocation as both new money and existing wallet money.
- Recurring occurrences must not be recorded twice after repeated confirmation or worker retry.
- Imported messages must not create duplicate transactions.

## 2.2 Money representation

- Keep `Long` paisa as the source of truth.
- Remove duplicate money helper implementations only after identifying all callers and formatting expectations.
- Standardize parsing, formatting, grouping and rounding.
- Support South Asian lakh/crore grouping consistently.
- Support configurable symbol/label such as `₨`, `Rs` or `PKR` without changing stored amounts.
- Use checked addition/subtraction and explicit overflow handling.
- Define behavior for zero, negative, very large and invalid amounts.

## 2.3 Database migration safety

- Audit every supported historical schema.
- Establish a minimum supported upgrade version based on real schema files/history.
- Add explicit migration paths for all supported upgrades.
- Remove destructive fallback only when the supported migration policy is clear and tested.
- Never use destructive migration as a generic fix.
- Add migration tests using exported schemas and representative data.
- Verify indexes, foreign keys, nullability, defaults and data transformations.

## 2.4 Reconciliation and audit history

- Improve detection of duplicate, orphaned and inconsistent linked records.
- Provide repair previews and explanations.
- Require user confirmation for repairs that alter financial records.
- Use reversible corrections where possible.
- Preserve an audit trail.
- Never automatically delete a potentially valid transaction to resolve an inconsistency.

## Copy-ready prompt

> Implement Phase 2 financial correctness and database integrity. Begin with the Phase 0 audit and inspect the actual repository, database schema, DAOs, repositories, ViewModels and existing domain tests. Do not change visual design in this phase.
>
> Write down the accounting invariants for expenses, income, transfers, Karz, repayments, item/service obligations, Kameti, savings allocations, recurring occurrences, manual imports, voids and reversals. Trace every relevant write path from UI action through ViewModel and repository into Room. Identify non-atomic or non-idempotent mutations.
>
> Ensure all linked financial operations are atomic using Room transactions or the appropriate repository-level transaction boundary. Protect transfer pairs, debt events and linked transactions, recurring confirmations and wallet-linked savings entries from partial writes and duplicate execution. Add stable idempotency checks where workers, repeated taps, imports or retries could repeat a mutation.
>
> Keep all monetary source values and totals as integer `Long` paisa. Audit parsing, formatting, installment splitting, Zakat math, totals, analytics and exports for floating-point money use, overflow, negative values and rounding errors. Consolidate duplicate money helpers only after mapping all existing callers. Preserve expected user-facing formats while making the formatter consistent.
>
> Audit Room migrations from every supported prior schema. Establish the supported upgrade policy based on actual repository history and exported schemas. Replace unsafe destructive migration behavior only after complete migration coverage and tests exist. Do not drop user data or invent a migration from an unknown schema.
>
> Improve diagnostics to detect duplicate transfer pairs, unpaired records, orphaned references, balance inconsistencies and duplicate recurring/import records. Provide a preview and confirmation before repairs. Preserve the original history and make corrections traceable.
>
> Add unit, DAO, repository and migration tests for each invariant, including failure in the middle of a multi-record operation, retries, repeated taps, void/edit/reversal flows, large values, zero, negative values, and rounding boundaries. Verify that PDF/CSV exports match the ledger. Run tests and build checks, update documentation and report any unsupported legacy schema honestly.

## Acceptance criteria

- Financial invariants are documented and tested.
- Linked writes cannot partially apply.
- Repeated confirmation/import cannot duplicate entries.
- All money totals use integer paisa.
- Migration coverage is explicit for supported versions.
- No destructive user-data loss path remains for supported upgrades.
- Diagnostics repairs are explained, previewed and traceable.
- Exported totals agree with stored ledger calculations.

---

# PHASE 3 — Architecture Cleanup and Technical Debt Reduction

**Priority:** P1.

## Goals

- Make code easier to understand, test and extend.
- Reduce oversized files and broad recomposition scopes.
- Remove verified dead code without deleting hidden dependencies.
- Keep architecture changes incremental.

## Work areas

### 3.1 Repository boundaries

Evaluate splitting the central repository into cohesive feature repositories such as:

- AccountRepository.
- TransactionRepository.
- KarzRepository.
- KametiRepository.
- ZakatRepository.
- SavingsRepository.
- BudgetRepository.
- DueRepository.
- PrayerRepository.
- BackupRepository.

Do not create empty abstractions or split code simply to increase file count. Use clear ownership and dependency direction.

### 3.2 ViewModels and state

- Introduce or strengthen feature-specific ViewModels.
- Keep screen-specific state close to the screen/feature.
- Reduce unrelated StateFlows collected at the root NavHost.
- Use `collectAsStateWithLifecycle()` consistently.
- Use typed UI state models.
- Handle one-off events without losing important messages during lifecycle changes.
- Ensure expensive calculations are not repeated on every recomposition.

### 3.3 Screen decomposition

Break large screen files into smaller focused composables and state holders. Candidate areas from the guide include Debt Detail, Settings, Prayer, Zakat, Add Transaction, Ledger and HisaabApp. Maintain the existing feature behavior and test tags.

### 3.4 Dead code and documentation

- Search for all references and reflection/navigation/resource use before deleting any class.
- Verify potentially unused receipt migration logic.
- Remove superseded components only after proving they are not referenced.
- Consolidate theme and money tokens.
- Migrate hardcoded user-facing strings into string resources.
- Update the README and old architecture docs.

### 3.5 Tooling

- Evaluate ktlint, detekt or another formatter/linter suitable for the current Kotlin/AGP toolchain.
- Add `.editorconfig` if absent.
- Add reproducible build instructions.
- Evaluate adding a pinned Gradle Wrapper if compatible with the current build environment.
- Remove unused Gradle plugins/dependencies only after checking build logic and metadata requirements.

## Copy-ready prompt

> Implement Phase 3 architecture cleanup in small, reviewable steps. Inspect the real repository and current tests first. Do not perform a wholesale rewrite and do not change business behavior unless a confirmed defect requires it.
>
> Map dependencies before changing repositories, ViewModels or screens. Decompose oversized files into cohesive feature components. Split the central repository only along genuine domain boundaries. Reuse existing repositories where they are active; reconnect or remove apparently unused repositories only after repository-wide reference checks and tests. Keep Room access out of Compose screens.
>
> Reduce root-level state collection and move feature-specific state into appropriate ViewModels. Avoid unnecessary recomposition and repeated expensive calculations. Preserve navigation, saved state, test tags, accessibility semantics and current screen behavior.
>
> Identify dead code, duplicate money helpers, hardcoded colors/strings and outdated components. Prove each candidate is unused before removal. Preserve receipt migration and database compatibility behavior unless its safety has been verified. Centralize formatting and design tokens.
>
> Add or improve code formatting/lint tooling only if compatible with the actual Kotlin and Android Gradle Plugin versions. Verify the build after each coherent extraction. Do not perform broad formatting changes that obscure functional diffs. Update architecture diagrams, `agent.md`, README and changelog.
>
> Finish with a dependency map, a list of files split/removed/retained and why, test results, build results and any remaining technical debt.

## Acceptance criteria

- No feature behavior regresses.
- Large files are decomposed where it improves responsibility boundaries.
- Repositories and ViewModels have clear ownership.
- UI screens do not make unapproved direct database calls.
- Duplicate money formatting is resolved consistently.
- Removed code is proven unused.
- Build and tests remain healthy after each extraction.
- Documentation matches actual architecture.

---

# PHASE 4 — Frosted Emerald / Hisaab Glass Design System

**Priority:** P1.

## Design vision

Create a premium, minimal, iOS-inspired glass interface while keeping Hisaab recognizable as Hisaab Do Bhai. This is an Android implementation using Jetpack Compose, not an attempt to reproduce Apple's proprietary components or copy iOS exactly.

The visual direction combines:

- Frosted and translucent surfaces.
- Restrained background blur.
- Soft gradient highlights and subtle borders.
- Emerald as the primary identity color.
- Warm ivory in light mode.
- Deep charcoal in dark mode.
- True black in AMOLED mode.
- Gold as a restrained secondary accent.
- Clear financial typography and high contrast.
- Smooth, purposeful motion.

## 4.1 Palette direction

Suggested starting values; define them as tokens and verify contrast:

| Token | Suggested value |
|---|---|
| Primary emerald | `#176B4B` |
| Secondary emerald | `#A4D7BE` |
| Light canvas | `#F5F6F3` |
| Light glass base | `#FFFFFF` with controlled translucency |
| Dark canvas | `#101512` |
| Dark glass base | `#202923` with controlled translucency |
| Gold accent | `#D7AD55` |
| Income | `#28A879` |
| Expense | `#E46D69` |
| Transfer | `#6497E8` |
| Warning | `#E5A845` |

Keep existing accent presets and allow users to choose them unless the audit shows a real problem. Do not use translucent colors that make text unreadable.

## 4.2 Reusable components

Build a coherent library, adapting names to existing project conventions:

- `GlassSurface` / `GlassCard`.
- `GlassNavigationBar`.
- `GlassNavigationRail`.
- `GlassTopBar`.
- `GlassBottomSheet`.
- `GlassDialog`.
- `GlassButton`.
- `GlassIconButton`.
- `GlassInput`.
- `GlassFilterChip`.
- `GlassProgress`.
- `GlassChartContainer`.
- `GlassEmptyState`.
- `GlassSnackbar` or a consistent banner surface.

Components must expose intentional variants and use the central theme. Avoid duplicate components that do the same thing.

## 4.3 Blur and performance rules

- Use blur selectively behind a small number of high-value surfaces.
- Avoid stacking multiple full-screen blur layers.
- Use a toned/opaque fallback when blur is unsupported or too expensive.
- Respect API level and device GPU performance.
- Do not blur text or charts themselves.
- Measure scroll performance on a low/mid-range Android device.
- Respect Reduce Motion and animation settings.

## 4.4 Typography, dimensions and motion

- Retain Plus Jakarta Sans and Inter unless audit/testing identifies a real issue.
- Preserve tabular numerals for money amounts.
- Define standard sizes, weights, line heights and number styles.
- Use consistent spacing, radius and elevation tokens.
- Keep touch targets at least 48dp.
- Define fast/normal/slow motion tokens.
- Prefer subtle spring/opacity/scale transitions over decorative motion.
- Ensure reduced motion disables or simplifies nonessential animation.

## 4.5 Themes and accessibility

- Support Light Glass, Dark Glass and AMOLED Glass.
- Preserve dynamic color support only where it does not damage Hisaab identity or contrast.
- Test text contrast on every translucent surface.
- Provide a fallback for users who disable transparency/blur.
- Support high font scale, screen readers, RTL and color-blind users.

## Copy-ready prompt

> Implement Phase 4: the reusable Frosted Emerald / Hisaab Glass design system for the existing Jetpack Compose application. Do not redesign every screen yet. First inspect the current Clay Noor tokens, components and theme architecture, then evolve them incrementally.
>
> The target is an elegant, minimal, premium, iOS-inspired frosted-glass appearance adapted to Android. Retain Hisaab's emerald identity, financial clarity and existing Light/Dark/AMOLED modes. Use the suggested palette as a starting direction, not as permission to hardcode colors in screens. Centralize all colors, translucent surface values, gradients, radii, spacing, typography, elevations and motion tokens.
>
> Build reusable glass surfaces, cards, top bars, navigation bar/rail, buttons, icon buttons, inputs, filter chips, bottom sheets, dialogs, progress indicators, chart containers, empty states and feedback banners. Use Compose-native approaches and existing project dependencies where possible. Avoid unnecessary new libraries.
>
> Use blur selectively. Create a visually consistent opaque/tonal fallback for devices where blur is unsupported or costly. Avoid multiple full-screen blur layers and test performance on lower-end devices. Financial figures, text and charts must remain crisp and legible.
>
> Preserve tabular currency numerals, minimum 48dp touch targets, accessibility semantics, screen-reader labels, RTL, high font scale and Reduce Motion. Test all components in light, dark and AMOLED themes. Verify contrast on translucent surfaces and provide reduced-transparency behavior where needed.
>
> Create a component catalogue or preview screen available only in debug/development builds if appropriate. Add Compose UI tests or screenshot/preview checks for reusable states. Do not use fake financial data in production screens. Update theme documentation and `agent.md`.

## Acceptance criteria

- One coherent token system exists.
- Existing themes continue working.
- Reusable glass components are documented and used consistently.
- Blur has a performant fallback.
- Contrast/accessibility checks pass.
- No screen-level hardcoded palette is introduced.
- No unnecessary external dependency or internet permission is added.

---

# PHASE 5 — Core UI/UX Redesign

**Priority:** P1.

Redesign the main user journeys using the Phase 4 component system. Preserve all existing business logic and data flows.

## 5.1 Dashboard

- Clear welcome/header area.
- Main balance card as the primary visual focus.
- Total, available and reserved amounts clearly distinguished.
- Privacy toggle with smooth masking.
- Quick actions: Expense, Income, Transfer and Karz.
- Wallet carousel/row with balances.
- Monthly income and expense summary.
- Budget progress.
- Savings goals.
- Upcoming dues.
- Next prayer and Jamaat information where enabled.
- Recent transaction list.
- Smart alerts based on actual data.
- Customizable section visibility and order.
- Favourite Plans shortcuts.
- Small-screen compact layout.

Do not show all possible metrics at once. Prioritize important information and allow optional dashboard sections.

## 5.2 Navigation and Plans

Retain the existing four top-level destinations initially: Home, Karz, Plans and Settings.

- Use a floating translucent navigation pill on compact phones.
- Use a navigation rail on larger layouts.
- Add visible selected states and subtle transitions.
- Preserve screen state and correct back behavior.
- Group Plans into Financial Overview, Planning, Payments, Community Finance, Islamic Finance, Prayer and Utilities.
- Add Plans search, favorites and recently used destinations.
- Keep Diagnostics in an appropriate settings/advanced area rather than crowding the primary navigation.

## 5.3 Add Transaction

- Large amount display.
- Expense/Income/Transfer selector.
- Modern numeric keypad.
- Wallet selector.
- Category grid or list.
- Date control.
- Optional notes and tags.
- Receipt attachment.
- Recent templates.
- Clear validation and fixed save action.
- Guard against double taps and duplicate save operations.
- Confirm success only after storage succeeds.

## 5.4 Ledger

- Search and filter controls.
- Date grouping.
- Income/expense/transfer visual distinction.
- Wallet, category, date and amount information.
- Filter bottom sheet.
- Saved filters if supported cleanly.
- Bulk selection and batch actions.
- Empty, loading and error states.
- Accessible amount and transaction semantics.

## 5.5 Karz

- Clear I Gave / I Took split.
- Separate money and item/service obligations.
- Money outstanding and non-cash quantity outstanding must not be conflated.
- Repayment progress and timeline.
- Installment schedule and due status.
- Partial return quantities for item Karz.
- Separate slip previews for cash, item, service, repayment and settlement.
- Clear cash-impact setting.

## 5.6 Settings and onboarding

- Group settings by Appearance, Wallets, Categories, Security, Backup, Notifications, Prayer, Widgets, Data and About.
- Use plain, understandable descriptions for security and permission settings.
- Make onboarding short and clear.
- Explain offline storage and backup responsibility.
- Avoid claiming GPS/automatic location functionality if the app uses manual city/coordinates only.
- Ensure resetting onboarding does not accidentally erase records.

## Copy-ready prompt

> Implement Phase 5: redesign the core Hisaab Do Bhai UI/UX using the Phase 4 Frosted Emerald component system. Preserve the existing ViewModels, repositories, domain logic, database and feature capabilities. Before changing a screen, trace its current behavior and create a checklist of every action that must remain functional.
>
> Redesign Home, top-level navigation, Plans, Add Transaction, Ledger, Karz, Settings and onboarding. Use clean hierarchy, restrained translucent cards, clear typography, consistent iconography, purposeful spacing and accessible controls. Keep the dashboard useful rather than overloaded. Use actual data from the current state streams; never add mock balances, fake chart values or sample transactions.
>
> Preserve the four main destinations unless Phase 0 found a strong reason to change them. Group Plan features logically and add search/favorites/recent shortcuts where appropriate. Ensure back navigation, process recreation and selected state remain correct.
>
> For transaction entry, preserve Expense/Income/Transfer behavior, wallet/category validation, date, tags, templates, receipts and save semantics. Show success only after the transaction has been persisted. Prevent duplicate submissions.
>
> For Karz, visually separate cash debts from item/service obligations and clearly show whether an entry affects a wallet. Never imply an item debt is a cash balance. Retain repayment, installment, settlement, write-off and slip behavior.
>
> Ensure screens support Light, Dark and AMOLED themes, screen sizes, tablets, RTL, large fonts, screen readers and Reduce Motion. Use loading, empty and error states. Add or update Compose UI tests for important journeys. Compare before/after functionality and document any intentional UX changes.

## Acceptance criteria

- All core workflows remain functional.
- No dummy content is introduced.
- Transaction save and Karz operations persist correctly.
- Navigation and back behavior are correct.
- Four themes/layout settings remain supported.
- UI is accessible, responsive and consistent.

---

# PHASE 6 — Existing Finance Feature Enhancements

**Priority:** P1/P2.

## 6.1 Wallets and dashboard balances

- Distinguish total wallet balance, available balance, reserved amount, virtual savings allocations and net worth.
- Avoid double counting goals or reserved funds.
- Support wallet types such as Cash, Bank, Mobile Wallet and Custom.
- Add favorite/pinned wallets and wallet activity history.
- Provide wallet-specific income/expense summaries.
- Keep opening balance adjustments traceable.

## 6.2 Transactions and manual bank import

- Improve category suggestions based on prior user choices, using local rules only.
- Expand supported Pakistani bank and wallet SMS templates only when real examples/tests are available.
- Show parser confidence/reason and parsed field preview.
- Allow correction before saving.
- Add custom parser mapping for unknown message patterns if feasible.
- Keep SMS input manual through paste/share intents.
- Add import history and duplicate warnings.
- Add multi-receipt attachments if storage and UX are handled reliably.

## 6.3 Karz

- Add remaining item quantity and unit tracking.
- Support partial returns and partial repayments.
- Add event-level receipts.
- Improve people-wise history.
- Add overdue/installment reminders.
- Add exportable statements and slip variants.
- Audit interest fields. Either implement explicitly with transparent rules and tests or keep them inactive and clearly label them as unused. Never silently accrue interest.

## 6.4 Kameti

- Member-wise contribution ledger.
- Irregular schedules and due-date changes.
- Missed/skipped/delayed contribution status.
- Contribution receipts and historical timeline.
- Expected versus actual payout.
- Clear impact on wallet and net-worth calculations.
- Validate cadence and installment count changes.

## 6.5 Zakat and charity

- Interactive asset/liability breakdown.
- Tap saved calculations to inspect historical assumptions.
- Clone a prior year's calculation as a template.
- Track payment allocations against a specific calculation.
- Prevent double counting.
- Display gold/silver rate source and entered date.
- Show Nisab standard, weights, Hawl confirmation and assumptions.
- Provide planned/paid charity records and export.
- Clearly state that calculation choices may vary and keep assumptions user-visible.

## 6.6 Savings and budgets

- Savings milestones and reminder options.
- Emergency fund and sinking fund categories.
- Budget warning levels.
- Monthly budget history and comparisons.
- Month-specific budgets and optional carryover.
- Seasonal templates such as Ramadan/Eid without hardcoded financial assumptions.
- Projected goal completion based on actual contribution history.
- Distinguish virtual allocations from actual money movement.

## 6.7 Insights and net worth

- Month-over-month comparison.
- Category and wallet trends.
- Savings rate and burn rate using documented formulas.
- Large/unusual spending indicators based on local records.
- Net-worth history snapshots if a valid persistence strategy is established.
- Drill-down from chart segments to filtered ledger results.
- Explain all calculations and avoid unsupported financial advice.

## Copy-ready prompt

> Implement Phase 6 existing finance enhancements incrementally. Do not begin every sub-feature at once. Choose one feature group, inspect its entities/DAOs/repository/ViewModel/UI/tests, write its acceptance criteria, implement it, test it and document it before proceeding.
>
> Improve wallet balances and wallet activity while clearly distinguishing real wallet funds from reserved amounts, virtual savings allocations, receivables, payables and net worth. Prevent double counting.
>
> Improve manual bank/mobile-wallet message import using only verified sample message patterns and tests. Provide a parsed preview with editable fields and duplicate detection. Do not request SMS-reading permissions or introduce network access.
>
> Improve Karz with item quantity/unit remaining, partial returns, payment receipts, repayment history, reminders and slip types. Ensure non-cash debts do not affect cash balances unless the user's cash-tracking option explicitly requires it. Audit interest-related fields and do not silently apply interest.
>
> Improve Kameti with member-wise contribution history, irregular schedule handling, skipped/delayed states, receipts and expected-versus-actual payout. Keep every wallet-linked operation atomic.
>
> Improve Zakat with inspectable historical assumptions, asset/liability breakdowns, calculation cloning and payment allocation. Preserve calculation snapshots. Make methodology and user-entered rates explicit. Do not silently change old results.
>
> Improve savings and budgets with history, milestones, optional carryover, thresholds and clear separation between virtual allocation and actual wallet movement. Improve insights with explainable calculations and drill-down to the underlying ledger. All money arithmetic must remain integer paisa.
>
> Add tests for every calculation and mutation, including repeated actions, edge dates, rounding, missing linked records and historical snapshots. Update UI, documentation and `agent.md` only for the completed sub-feature. Report which sub-feature is complete and which remains.

## Acceptance criteria

- No double counting across wallets, goals, reserves, Karz, Kameti and net worth.
- New calculations are explained and tested.
- User-entered assumptions remain visible.
- Manual import stays permission-minimal and local.
- Existing historical data remains valid.

---

# PHASE 7 — Dues, Recurring Payments, Calendar and Reminders

**Priority:** P2.

## Improvements

- Dedicated recurring-rule editor from a calendar occurrence.
- Edit amount, wallet, category, cadence and next due date.
- Skip one occurrence without deleting the rule.
- Snooze by a chosen number of days.
- Pause/resume recurring rules.
- Show skipped, snoozed, paid and overdue history.
- Calendar and chronological list views.
- Weekly obligations summary.
- Configurable reminder intervals.
- Notification privacy controls.
- Ensure recurring confirmations are idempotent.
- Handle timezone/date changes consistently.
- Provide a notification diagnostics screen and exact-alarm explanation.

## Copy-ready prompt

> Implement Phase 7 improvements to the Dues Calendar, recurring rules and reminders. First trace how DueRepository combines debts, installments, recurring occurrences and user reminders. Preserve the current sources and data model unless a migration is genuinely required.
>
> Fix the current UX gap where tapping a recurring occurrence navigates to general Settings. Open a dedicated rule/occurrence detail or editor. Let the user edit the rule, skip only one occurrence, snooze it, pause/resume the rule and inspect its history. Make the difference between editing a rule and editing one occurrence clear.
>
> Provide calendar and list views, overdue/upcoming sections and a concise weekly obligations summary. Add configurable reminder timing and privacy options for notification content. Explain exact-alarm permission limitations and provide a diagnostics path for notifications that did not arrive.
>
> Ensure confirmation of a recurring payment creates exactly one financial transaction and advances the rule once, even after repeated taps, process recreation or worker retry. Preserve history for skipped, snoozed and paid occurrences. Handle timezone and date changes. Add tests for month boundaries, leap years, cadence changes, paused rules, skipped occurrences, retries and duplicate confirmation.

## Acceptance criteria

- Recurring items open the correct editor.
- One occurrence can be skipped/snoozed without corrupting its rule.
- Payment confirmation is idempotent.
- Reminder privacy and permission states are clear.
- Calendar/list data stays consistent.

---

# PHASE 8 — Prayer, Salah, Hijri Calendar and Ramadan

**Priority:** P2.

## Improvements

- Clear next-prayer card and countdown.
- Daily and monthly prayer timetable.
- Mosque and Jamaat schedule management.
- Multiple saved mosques and active mosque selection.
- Prayer start and Jamaat reminders.
- Weekly/monthly Salah tracking.
- Optional Qada tracking if designed carefully and explicitly.
- Hijri date browsing and user-configurable reminders.
- 30-day Ramadan Sehri/Iftar timetable.
- Fasting tracker and shareable local timetable.
- Optional sensor-driven Qibla compass only on supported devices; retain current true-north/manual fallback.
- Clearly identify manual location/city configuration. Do not imply GPS is used if it is not.
- Recalculate after timezone, date, location or calculation setting changes.
- Verify reboot and exact-alarm scheduling.

## Copy-ready prompt

> Implement Phase 8 prayer and Islamic calendar improvements while preserving the offline prayer engine. Audit the existing calculation algorithms, city/coordinate settings, method, madhab, offsets, mosque schedules, Jamaat resolver, Hijri date conversion, fasting windows, Salah tracker, alarms and notification receivers before editing.
>
> Improve the prayer UI with a clear next-prayer countdown, daily timetable, weekly/monthly view and mosque-specific Jamaat times. Make the active mosque and calculation settings visible. Add a Ramadan 30-day Sehri/Iftar timetable and optional fasting tracker using the existing offline calculation engine. Add weekly/monthly Salah progress and consider optional Qada tracking only with clear user-controlled semantics.
>
> Improve Qibla presentation. Preserve the existing true-north bearing/manual alignment behavior. Add a sensor-driven compass only if supported hardware and reliable calibration can be implemented, with a fallback for devices without a compass sensor. Do not add GPS permission unless explicitly approved; current design is manual city/coordinate based.
>
> Audit exact/inexact alarms, notification permission, reboot rescheduling, timezone/date changes and OEM battery restrictions. Show the selected calculation method, madhab, city and offsets. Never claim a prayer time or Jamaat schedule is authoritative for all mosques; allow the user's configured values to take precedence.
>
> Add tests for calculation boundaries, local date/time, timezone changes, mosque effective dates, Jamaat offsets, fasting windows, Hijri dates and Salah streak transitions. Test on physical Android devices where possible. Preserve local-only behavior and update documentation.

## Acceptance criteria

- Existing offline prayer calculations still work.
- Timetable and Jamaat schedules are clearly distinguished.
- Ramadan and Salah tools use real calculated/user data.
- No GPS or network permission is introduced without approval.
- Reboot/timezone/alarm behavior is tested and explained.

---

# PHASE 9 — New Offline Features

**Priority:** P3. Only begin after P0 and key P1 work is stable.

## 9.1 Local financial insights assistant

- Rule-based, explainable insight engine.
- Unusual spending detection based on the user's own history.
- Budget threshold warnings.
- Recurring expense identification.
- Category trend changes.
- Weekly and monthly summaries.
- Projected month-end cash flow only when sufficient data exists.
- Explain which records and formula produced each insight.
- Allow dismissing, snoozing and disabling insights.
- No cloud AI, remote model or invented advice.

## 9.2 Advanced reporting

- Monthly/annual income and expense reports.
- Wallet/category/person/Karz/Kameti/Zakat/savings reports.
- Net worth and cash-flow history.
- Shareable summary cards.
- PDF/CSV/JSON exports.
- Filters and print-friendly formatting.
- Exact reconciliation with ledger totals.

## 9.3 Receipt intelligence

- Optional on-device OCR, only after dependency and device performance review.
- Extract merchant/date/total/line items where reliable.
- Show editable preview and confidence/unknown fields.
- Never create a transaction without explicit user confirmation.
- Detect duplicate receipts.
- Keep image processing local.
- Provide manual fallback.

## 9.4 Financial calendar and planning

- Planned expenses/income.
- Salary-day reminders.
- Utility, school fee and household expense schedules.
- Subscription tracking.
- Cash-flow calendar.
- Projected upcoming obligations.
- Avoid duplicate records when planned items are converted to actual transactions.

## Copy-ready prompt

> Implement Phase 9 only after the core application is stable. Build one new feature at a time and confirm that the feature is genuinely useful within Hisaab's offline-first product direction.
>
> First implement an explainable local financial insights engine using deterministic rules and actual stored records. Every insight must identify the data range and calculation or rule behind it. Do not invent values, make unsupported financial promises or send any data to a remote service. Allow the user to dismiss, snooze or disable insights.
>
> Next improve reporting with monthly/annual summaries and wallet, category, person, Karz, Kameti, Zakat and savings reports. Ensure exported totals match the same domain calculations used by the ledger. Keep PDF, CSV and JSON output local and user-controlled.
>
> Evaluate on-device receipt OCR only after checking maintained libraries, licensing, Android compatibility, APK size, offline operation and performance. OCR results must be presented as an editable draft. Never record a transaction automatically. Keep manual entry available.
>
> Add a financial calendar for planned income/expenses, salary days, subscriptions and household obligations. Prevent planned items from being counted as actual cash movements until confirmed. Keep recurring and calendar data linked without double counting.
>
> Add tests for data sufficiency, empty history, unusual values, rounding, duplicate conversion, OCR uncertainty, user cancellation, export totals and offline operation. Document privacy and limitations.

## Acceptance criteria

- New insights are deterministic and explainable.
- No remote AI or internet dependency is added.
- OCR never auto-posts a financial transaction.
- Planned entries do not alter balances until confirmed.
- Reports reconcile exactly with domain calculations.

---

# PHASE 10 — Performance, Accessibility and Device Compatibility

**Priority:** P1/P2 and required before release.

## Performance

- Measure cold start and warm start.
- Profile dashboard recomposition and large ledger scrolling.
- Avoid loading all historical data when a paginated query is sufficient.
- Index frequently filtered Room columns after query-plan review.
- Avoid decoding full-resolution receipt images in scrolling lists.
- Cache only safe derived data and invalidate it correctly.
- Avoid expensive calculations on the main thread.
- Review WorkManager scheduling and widget refresh frequency.
- Avoid unnecessary polling/tickers.
- Test on lower-end devices.

## Accessibility and usability

- Screen reader semantics for icons, amounts, charts and controls.
- Large font support without clipping.
- Contrast on translucent surfaces.
- RTL and Urdu layout.
- Color is never the only indicator for income/expense/status.
- Reduce Motion behavior.
- Keyboard focus and navigation.
- Touch target sizes.
- Error summaries that are understandable.

## Copy-ready prompt

> Implement Phase 10 performance, accessibility and compatibility improvements. Establish measurable baseline observations before optimizing. Profile startup, dashboard rendering, long ledger lists, search, image loading, database queries, memory, background workers and widget refreshes. Avoid speculative optimization.
>
> Review Compose recomposition, lifecycle collection, derived state, expensive formatting, list keys, Room query size, indexes and pagination. Keep disk/network-independent work off the main thread. Do not add network calls. Avoid loading full-resolution receipts into list rows. Ensure caches cannot show stale balances.
>
> Test on a range of Android API levels supported by the app, including a lower-end physical device where possible. Test small/large screens, tablets, system font scaling, RTL, TalkBack, color contrast, Reduce Motion and keyboard interaction. Verify that glass blur fallbacks remain performant.
>
> Add or update automated tests for semantics and responsive behavior where practical. Document actual measurements and remaining limitations. Do not invent performance numbers.

## Acceptance criteria

- No obvious main-thread blocking in critical flows.
- Large lists remain usable.
- Image loading does not cause avoidable memory pressure.
- Accessibility and RTL issues are addressed.
- Lower-end devices receive reasonable glass fallbacks.
- Measurements are reported honestly.

---

# PHASE 11 — Final QA, Release Preparation and Documentation

**Priority:** P0.

## Release checklist

### Security and privacy

- [ ] No default PIN bypass.
- [ ] No plaintext PIN stored.
- [ ] Biometric behavior verified.
- [ ] Lock screen protects deep links and all private routes.
- [ ] No sensitive information in logs.
- [ ] Manifest permission audit passes.
- [ ] No unauthorized network/cloud SDKs or permissions.
- [ ] Backup encryption and restore tested.
- [ ] Signing credentials remain outside source control.

### Financial correctness

- [ ] Expense, income and transfer invariants pass.
- [ ] Transfer pair editing/reversal works.
- [ ] Karz repayment/settlement works.
- [ ] Item/service Karz remains separate from cash.
- [ ] Kameti contribution/payout works.
- [ ] Savings/reserved balance logic has no double counting.
- [ ] Zakat historical snapshots remain unchanged.
- [ ] Recurring confirmation is idempotent.
- [ ] Imports detect duplicates.
- [ ] CSV/PDF totals match the ledger.

### Database and backups

- [ ] Fresh install tested.
- [ ] Supported historical migrations tested.
- [ ] No destructive fallback for supported upgrade paths.
- [ ] Failed restore preserves existing data.
- [ ] Corrupt/wrong-password backup is rejected.
- [ ] Receipt files and paths survive upgrade/restore as designed.

### Product and UI

- [ ] All existing features inventoried and regression tested.
- [ ] Light, Dark and AMOLED tested.
- [ ] Small phone and tablet layouts tested.
- [ ] RTL/Urdu and accessibility tested.
- [ ] Reduce Motion respected.
- [ ] No placeholder screens or nonfunctional buttons.
- [ ] Empty, loading, error and success states verified.
- [ ] Widgets and notifications tested.

### Build and release

- [ ] Clean debug build.
- [ ] Release build.
- [ ] Lint report reviewed.
- [ ] Unit tests.
- [ ] DAO/repository/integration tests.
- [ ] UI tests for critical journeys.
- [ ] R8/minification configuration verified.
- [ ] Release signing verified without exposing credentials.
- [ ] App version and changelog updated.
- [ ] README and `agent.md` match the shipped implementation.

## Copy-ready prompt

> Execute Phase 11 final QA and release preparation. Do not add new features during this phase. Use the full project checklist and actual repository state.
>
> Run all available unit, domain, DAO, repository, migration, UI and Robolectric tests. Run lint, manifest permission verification, debug build and release build where signing configuration is safely available. Record exact commands and complete output summaries. Separate code failures from environment/tooling limitations.
>
> Verify all critical financial operations and security flows manually or through automated tests. Test fresh install and supported upgrades. Test encrypted backup/restore, corrupted backup, wrong passphrase, repeated payments, transaction reversals, widgets, notifications, reboot, timezone changes, deep links, accessibility, RTL and low-end device behavior where device access permits.
>
> Review the final manifest and dependency graph. Confirm that the app remains offline-first and no unapproved permission, cloud SDK, analytics, tracking or remote AI service has been introduced. Verify R8 rules and release signing without printing secrets.
>
> Update README, `agent.md`, architecture documentation, known issues, release notes and version information. Do not claim Play Store or production readiness if required tests or signing checks were not completed. Produce a final release-readiness report with Pass, Fail, Not Tested and Blocked statuses, evidence and remaining risks.

## Acceptance criteria

- Critical P0 security and financial tests pass.
- Supported migrations and backup/restore are verified.
- No unapproved permissions or network dependencies exist.
- Release build succeeds where signing configuration is available.
- Known limitations are documented.
- Documentation matches the actual code.
- Release readiness is reported honestly.

---

# PART V — FEATURE-SPECIFIC PROMPT LIBRARY

Use these prompts when you want to work on one feature independently instead of executing a full phase. Always run Phase 0 first and obey the global engineering rules.

## Prompt A — Premium Dashboard

> Improve only the Hisaab Do Bhai Home dashboard. Inspect the current Home screen, its ViewModel state, dashboard configuration, wallet balances, smart alerts and navigation actions. Preserve every current dashboard capability. Redesign it using the Frosted Emerald glass components. Prioritize the main balance, available/reserved distinction, quick actions, wallets, monthly cash flow, budgets, savings, dues, next prayer and recent transactions. Keep optional sections customizable and remember the user's layout. Never add sample balances or fake charts. Validate wallet scoping, privacy masking, reorder/hide/restore behavior, navigation, responsive layouts and all themes. Add Compose tests and update documentation.

## Prompt B — Transaction and Ledger Experience

> Improve Add Transaction and Ledger only. Preserve expense, income, transfer, edit, duplicate, template, tag, receipt, filter, batch action, manual bank-message import and PDF/CSV export behavior. Build an elegant amount-first transaction form and readable date-grouped ledger with accessible filters. Ensure transfer pairs are atomic and duplicate submissions are prevented. Show parsed bank text as an editable preview; never read SMS automatically. Verify totals against the repository/domain calculation and test all flows.

## Prompt C — Karz Experience

> Improve Karz only. Trace the full data flow for I Gave, I Took, money, item/service, trackCash, installments, repayments, advances, rescheduling, write-offs and slips. Redesign the list and detail screens using Hisaab Glass. Separate cash principal from physical quantity and non-cash obligations. Add remaining quantity/unit, partial returns, repayment timeline, reminders and appropriate slip layouts where data model support is safe. Do not silently apply interest. Preserve historical events and wallet links. Add repository and UI tests for all transitions.

## Prompt D — Kameti Experience

> Improve Kameti only. Preserve existing committee records and contribution/payout behavior. Add clearer progress, installment schedule, member-wise records if the data model supports them, receipt history, overdue/skipped/delayed states and expected-versus-received payout. Handle schedule changes without rewriting historical payments. Keep linked wallet operations atomic and test cadence boundaries, contribution retries, payout and archive/complete flows.

## Prompt E — Zakat Experience

> Improve Zakat and charity only. Preserve calculation snapshots. Present Nisab standard, gold/silver weights/rates, entered rate date/source, eligible assets, liabilities, Hawl confirmation, amount due, allocated payments and remaining obligation. Make every assumption inspectable. Allow cloning a prior calculation without modifying its historical record. Prevent a charity record from being counted twice or allocated to the wrong year. Add calculation boundary tests and explain that users control the methodology assumptions.

## Prompt F — Savings and Budgeting

> Improve savings goals, reserved funds, category budgets and related net-worth calculations. Clearly separate actual wallet movement from virtual allocation. Add milestone progress, reminder options, budget thresholds, history, month-specific budgets and optional carryover. Do not double count allocated savings as new wealth. Test deposits, withdrawals, wallet-linked entries, archive/restore, month boundaries and net-worth calculations.

## Prompt G — Dues and Recurring Editor

> Improve Dues Calendar and recurring rules. Tapping a recurring occurrence must open a dedicated occurrence/rule detail instead of general Settings. Support editing the rule, skipping one occurrence, snoozing, pausing/resuming and history. Ensure one payment confirmation creates one transaction only. Keep debt installments and custom reminders correctly distinguished. Test retry, date, timezone, cadence and notification edge cases.

## Prompt H — Prayer and Ramadan

> Improve the offline Prayer section. Preserve prayer calculation logic and manual location settings. Add a clear daily timetable, weekly/monthly view, mosque Jamaat schedules, Ramadan Sehri/Iftar calendar, fasting tracker and improved Salah progress. Keep sensor-based Qibla optional with manual true-north fallback. Do not claim GPS or network functionality unless actually implemented and approved. Test timezone, reboot, exact alarm, mosque effective dates and date boundaries.

## Prompt I — Offline Insights and Reports

> Add a deterministic, local-only financial insights and reporting layer. Use real ledger, wallet, budget and goal data. Every insight must show its date range and explanation. Add monthly/annual, wallet/category/person/Karz/Kameti/Zakat/savings reports and PDF/CSV export. No cloud AI, analytics or remote calls. Ensure all totals exactly match the domain and ledger calculations. Include data-insufficient and empty states.

## Prompt J — Glass UI Consistency Audit

> Audit the entire app against the Frosted Emerald design system. Identify inconsistent colors, radii, spacing, typography, buttons, sheets, dialogs, icons, charts and navigation. Replace them with reusable tokens/components without changing business logic. Verify Light/Dark/AMOLED, contrast, blur fallback, Reduce Motion, RTL, screen reader semantics and small-screen layout. Do not add decorative glass to every surface; maintain hierarchy and readability.

---

# PART VI — REQUIRED DOCUMENTATION AND HANDOFF

## 10. Documentation files to maintain

Create/update these documents as the project evolves:

- `agent.md` — current architecture, entry points, conventions, build/test commands and feature map.
- `README.md` — product overview, privacy model, installation/build instructions and screenshots if current assets exist.
- `docs/IMPROVEMENT_ROADMAP.md` — phases, status, priorities and dependencies.
- `docs/SECURITY_AND_PRIVACY.md` — PIN, biometrics, lock lifecycle, backup cryptography, data storage, permissions and threat model.
- `docs/FINANCIAL_INVARIANTS.md` — money model, transfer invariants, Karz, Kameti, savings, recurring behavior and rounding rules.
- `docs/DATABASE_AND_MIGRATIONS.md` — schema versions, migration policy and backup compatibility.
- `docs/DESIGN_SYSTEM.md` — Frosted Emerald tokens, reusable Compose components, themes, accessibility and motion.
- `docs/QA_AND_RELEASE_CHECKLIST.md` — test inventory, results, known issues and release gates.
- `CHANGELOG.md` — user-visible and engineering changes.

Do not create documents filled with generic boilerplate. Every document must reflect real implementation details.

## 11. Required end-of-phase report

At the end of every phase, the coding agent must provide:

1. **Phase status:** Complete, Partially Complete, Blocked or Not Started.
2. **Files changed:** Exact file paths with a short description.
3. **Behavior changed:** What the user can now do differently.
4. **Features preserved:** Explicit confirmation of key existing flows that were checked.
5. **Database impact:** Schema changes, migration path and backup compatibility, or “none”.
6. **Permissions/network impact:** Exact changes, or “none”.
7. **Tests run:** Exact commands and pass/fail/skip results.
8. **Build/lint result:** Exact status.
9. **Known issues:** Anything incomplete, uncertain or blocked.
10. **Next phase:** Recommended next task, but do not start it without the user's instruction if they are reviewing phases individually.

## 12. Suggested development status board

Maintain a table in `docs/IMPROVEMENT_ROADMAP.md`:

| Phase | Status | Build | Tests | Notes |
|---|---|---|---|---|
| 0 — Audit | Not started | — | — | |
| 1 — Security | Not started | — | — | |
| 2 — Financial integrity | Not started | — | — | |
| 3 — Architecture | Not started | — | — | |
| 4 — Glass design system | Not started | — | — | |
| 5 — Core UI/UX | Not started | — | — | |
| 6 — Finance enhancements | Not started | — | — | |
| 7 — Dues/recurring | Not started | — | — | |
| 8 — Prayer/Ramadan | Not started | — | — | |
| 9 — New offline features | Not started | — | — | |
| 10 — Performance/accessibility | Not started | — | — | |
| 11 — QA/release | Not started | — | — | |

Only mark a phase complete when its acceptance criteria have been met and evidence is recorded.

---

# PART VII — MASTER INSTRUCTION TO START THE PROJECT

Copy the following as the first instruction to your coding agent after placing this document in the repository.

## MASTER EXECUTION PROMPT

> You are the lead Android engineer, software architect, security reviewer, QA engineer and UI/UX implementation agent for the existing **Hisaab Do Bhai** project.
>
> Read this entire `HISAAB_DO_BHAI_IMPROVEMENT_MASTER_PLAN_AND_PROMPTS.md` and the current repository's `agent.md` before doing any work. The goal is to improve the existing app into a secure, reliable, premium, offline-first Pakistani personal finance application with an iOS-inspired Frosted Emerald / Apple Glass interface.
>
> **This is not a rebuild.** Preserve the existing application identity, package/application ID, database, user data, working business logic, all functional screens, widgets, prayer tools, financial modules and offline-first behavior. Do not remove features simply because a class looks old or unused. Verify dependencies and migration implications first.
>
> Follow the phases in the exact order in this document. Start with **Phase 0 only**. Inspect the actual source code, verify reported issues, map features and dependencies, review Git status, establish build/test/lint baselines and create/update `docs/IMPROVEMENT_ROADMAP.md`. Do not implement unrelated features during the audit.
>
> After Phase 0, report the verified findings and proposed Phase 1 scope. Continue to Phase 1 only when instructed. Thereafter execute one phase at a time, meeting its acceptance criteria and producing the required end-of-phase report before moving forward.
>
> Highest priorities are protecting PIN authentication, backups and private data; preventing financial data corruption; preserving transfer/debt/committee/recurring invariants; and making database migrations safe. UI redesign comes after these safety foundations. New features come after existing features are stable.
>
> The design must evolve the existing emerald/ivory/gold identity into a refined translucent glass system. Use reusable Compose components and tokens. Glass blur must be restrained and performant, with opaque fallbacks. Preserve light, dark and AMOLED modes, accessibility, RTL, large fonts and Reduce Motion.
>
> Keep all money values as integer `Long` paisa. Keep business logic in the domain layer, database access in repositories and state in appropriate ViewModels. Use atomic database transactions and idempotency for linked or retryable financial operations.
>
> Preserve the local-only privacy boundary. Do not add internet access, cloud sync, login, Firebase, analytics, advertisements, trackers, remote AI, SMS-reading permissions, broad storage permissions or GPS permissions. Existing manual SMS text import and manual prayer location selection must remain permission-minimal.
>
> Never introduce dummy data, placeholder screens, fake financial insights or nonfunctional buttons. Never claim tests, builds, security checks or device behavior passed unless they were actually executed and observed. When device access or environment dependencies are missing, state that clearly and provide the best available automated verification.
>
> Make small, focused changes. Inspect the diff. Run relevant tests after each change. Keep the app buildable. Add tests for behavior and edge cases. Update `agent.md`, the roadmap, technical documentation and changelog as appropriate.
>
> **Begin now with Phase 0 — Repository Audit and Baseline. Do not skip ahead.**

---

# FINAL PRODUCT STANDARD

Hisaab Do Bhai should feel like a polished, trustworthy daily finance companion—not a collection of disconnected utilities. Its dashboard should make money understandable at a glance. Its accounting should be dependable. Karz and Kameti should reflect real Pakistani financial workflows. Zakat and prayer functions should be transparent about their assumptions. Its glass UI should feel premium without harming readability or performance. Its privacy model should remain a core product advantage.

**Success means better reliability, usability and maintainability while preserving the application users already depend on.**
