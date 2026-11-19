# Hisaab Do Bhai — Spec v5.1 — Part 5 of 8: Widgets and Data Layer (Database v6)

**Sections in this file:** §13 and 14 · **Use it for:** Phase 1 (data) and Phase 6 (widgets) · **Platform:** native Android (Kotlin, Jetpack Compose, Material 3, Room, WorkManager, Glance), 100 % offline · **Primary device:** Infinix 6.78" AMOLED 1080×2436 (20:9, centred punch-hole) · **Tablet:** future, so every layout is adaptive.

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
Read Part_5_Widgets_and_Data_Layer.md (attached/in the project) completely. Read Part 5. Phase 1: section 14 (settings store, DB v6 with MIGRATION_5_6 including the three v5.1 tables, migration test, schemas 5.json and 6.json). Phase 6: section 13 (five Glance widgets, refresh, Settings > Widgets). Follow the rules digest at its top. Work one phase per response, finish it fully (compiles, tests pass, brain.md updated) before stopping, and quote real command output. If you run out of room, stop at a file boundary and tell me to say "continue Phase N".
```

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

**v5.1 adds a sixth widget, "Today's Budget" (§21.10), built in Phase 10b — it follows every rule below.**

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
Add all of these to `@Database(entities = [...], version = 6)` — `MosqueEntity`, `MosqueJamaatEntity`, optionally `AppSettingEntity`, **and the three v5.1 tables `TxnTemplateEntity`, `SavingsGoalEntity`, `GoalEntryEntity` (full definitions in §21.2 and §21.6)** — and expose `abstract fun prayerDao(): PrayerDao`, `abstract fun settingDao(): SettingDao`, `abstract fun templateDao(): TemplateDao` and `abstract fun goalDao(): GoalDao`. **Create all of these tables in Phase 1** (one migration, one schema export `6.json`); the *features* that use the last three arrive in Phase 10.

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
        // v5.1 tables (§21) — created now so there is ONE migration; the screens that use them arrive in Phase 10
        db.execSQL("CREATE TABLE IF NOT EXISTS `txn_template` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `label` TEXT NOT NULL, `type` TEXT NOT NULL, `amountPaisa` INTEGER, `accountId` INTEGER, `categoryId` INTEGER, `note` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `useCount` INTEGER NOT NULL, `lastUsedEpochMs` INTEGER NOT NULL, `archived` INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_txn_template_sortOrder` ON `txn_template` (`sortOrder`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `savings_goal` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `targetPaisa` INTEGER NOT NULL, `targetEpochDay` INTEGER, `createdAtEpochMs` INTEGER NOT NULL, `archived` INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `goal_entry` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `goalId` INTEGER NOT NULL, `amountPaisa` INTEGER NOT NULL, `epochDay` INTEGER NOT NULL, `note` TEXT NOT NULL, FOREIGN KEY(`goalId`) REFERENCES `savings_goal`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_entry_goalId` ON `goal_entry` (`goalId`)")
        // Performance indexes (§10.3) — ONLY those that the generated 5.json does not already contain, and each one MUST also be declared with @Index on its entity:
        // db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId_dateEpochMs` ON `transactions` (`accountId`, `dateEpochMs`)")
        // naming rule: index_<table>_<col1>_<col2>; column names are the REAL ones from the entity (read them first)
    }
}
```
Wire it with `.addMigrations(MIGRATION_5_6)` (plus any existing migrations) — never `fallbackToDestructiveMigration*`.

**Migration test (androidTest or Robolectric with `MigrationTestHelper`):** create v5 with representative rows in `accounts`, `categories`, `transactions` (income, expense, transfer), `debts` + `debt_events`, `needs`, `kameti`, `recurring_rules`; run `runMigrationsAndValidate("hisaab_database.db"-name, 6, true, MIGRATION_5_6)`; assert (a) every pre-existing table's row count is unchanged, (b) each account's computed balance is identical before and after, (c) the new tables (mosque, mosque_jamaat, txn_template, savings_goal, goal_entry, and app_setting if added) exist and are empty, (d) `PRAGMA foreign_key_check` returns no rows, (e) inserting a `mosque` + `mosque_jamaat` row works and deleting the mosque cascades the jamaat row; (f) inserting a `savings_goal` + `goal_entry` works and deleting the goal cascades its entries.

**If the migration cannot be made to validate, stop and report the exact Room error in `brain.md`; never "fix" it by deleting data.**


---

**End of Part 5.** Next: Part 6 — but only after this part's phase gate in Part 8 §18 is true (Phases 1 and 6).
