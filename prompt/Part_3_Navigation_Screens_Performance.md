# Hisaab Do Bhai — Spec v5.1 — Part 3 of 8: Navigation, Screens, Icons, Performance and Accessibility

**Sections in this file:** §7 to 11 · **Use it for:** Phases 2 (icons), 4, 5 and 8 · **Platform:** native Android (Kotlin, Jetpack Compose, Material 3, Room, WorkManager, Glance), 100 % offline · **Primary device:** Infinix 6.78" AMOLED 1080×2436 (20:9, centred punch-hole) · **Tablet:** future, so every layout is adaptive.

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
Read Part_3_Navigation_Screens_Performance.md (attached/in the project) completely. Read Part 3. Phase 4: sections 7, 8.1, 8.2 and 10 (split architecture, AdaptiveScaffold, deep links, Home). Phase 5: rest of section 8. Phase 8: sections 10 and 11. Icons (section 9) belong to Phase 2. One phase per response. Follow the rules digest at its top. Work one phase per response, finish it fully (compiles, tests pass, brain.md updated) before stopping, and quote real command output. If you run out of room, stop at a file boundary and tell me to say "continue Phase N".
```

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

**v5.1 additions (built in Phase 10, see §21):** during Ramadan a **RamadanCard** (§21.7) is inserted *above* item 3; a **SafeToSpendCard** (§21.3) is inserted *right after* item 3 (NextPrayerCard); item 4 (QuickActionsRow) gains the **template chips** (§21.2) on the Add sheet; item 7 (MonthSummaryCard) gains the **InsightsCard** (§21.4); the top bar gains a **search** icon (§21.12). Until Phase 10 these do not exist — do not stub them.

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

**End of Part 3.** Next: Part 4 — but only after this part's phase gate in Part 8 §18 is true (Phases 2, 4, 5, 8).
