# Hisaab Do Bhai — Spec v5.1 — Part 7 of 8: Improvement Pack v5.1 (new features)

**Sections in this file:** §21 · **Use it for:** Phases 10a and 10b (after Phase 9) · **Platform:** native Android (Kotlin, Jetpack Compose, Material 3, Room, WorkManager, Glance), 100 % offline · **Primary device:** Infinix 6.78" AMOLED 1080×2436 (20:9, centred punch-hole) · **Tablet:** future, so every layout is adaptive.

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
Read Part_7_Improvement_Pack.md (attached/in the project) completely. Read Part 7. Phase 10a: 21.1 to 21.6, 21.11 to 21.14 (calculator amounts, templates, Safe to Spend, insights, ageing, goals, undo, search). Phase 10b: 21.7 to 21.10 (Ramadan, Islamic dates, timetable export, widget 6). Copy the tested Kotlin exactly; write the tests of Part 8 section 17.7 with the listed values. Follow the rules digest at its top. Work one phase per response, finish it fully (compiles, tests pass, brain.md updated) before stopping, and quote real command output. If you run out of room, stop at a file boundary and tell me to say "continue Phase N".
```

---

## 21. Improvement Pack (v5.1) — features that make the app faster to use and harder to misuse

**Why this section exists.** v5.0 repaired and polished what was there. v5.1 adds twelve improvements the owner asked for ("improve the app too"). Every pure-logic file below was compiled **exactly as written** and run against 45 automated checks (amount expressions, safe-to-spend, insights, ageing, goals, Islamic dates, Ramadan times, timetable CSV). The Compose/Glance/Room parts are reference code and were **not** compiled here (same rule as §0.11).

**Build order:** these ship in **Phase 10a** and **Phase 10b** (§18) — *after* Phase 9 is green. The three new tables are created in the **same** `MIGRATION_5_6` as the mosque tables (§14.2/§14.5) so there is only one migration. Do not start §21 earlier than its phase, except the table definitions in Phase 1.

### 21.0 What is new (index)
| ID | Improvement | Where it appears | Needs DB? |
|---|---|---|---|
| X-01 | **Calculator amounts** — type `1200+350*2` in any amount field and see `= ₨ 1,900` live | every amount field | no |
| X-02 | **Quick templates** — one-tap "Chai ₨40", "Auto ₨150", "Mobile load" chips on the Add sheet | Add transaction sheet, Home quick row | `txn_template` |
| X-03 | **Safe to Spend** — "₨ 1,850 per day for 5 days" with a calm status | Home card, widget 6 | no (reads existing data) |
| X-04 | **Spending insights** — top categories, this week vs last week, 14-day sparkline | Home month card, Plans → Reports | no |
| X-05 | **Dues ageing** — overdue 1–7 / 8–30 / 30+ days strip | Karz screen, Dues Calendar | no |
| X-06 | **Savings goals** — set money aside for a goal; it lowers Safe to Spend (no account balance changes) | Plans → Goals, Home | `savings_goal`, `goal_entry` |
| X-07 | **Ramadan mode** — Sehri ends / Iftar times, fast length, Ramadan day N | Home + Prayer screen, only during Ramadan | no |
| X-08 | **Islamic dates** — events (Eid, Ashura, white days, Shab-e-Barat …) with "in N days" | Prayer screen sheet, Home date line | no |
| X-09 | **Timetable export** — month prayer timetable as CSV to print for the mosque notice board | Prayer settings → Export | no |
| X-10 | **Widget 6: Today's Budget** — status word, days left, per-day amount (masked by default) | home screen | no |
| X-11 | **Undo snackbar** after add / reverse (10 s) | everywhere a money write happens | no |
| X-12 | **Global search** across ledger, Karz people, needs, mosques | Home top bar search icon | no |

### 21.1 X-01 Calculator amounts (`AmountExpression`)
**Rules:** the amount field keeps the digits-only look, but also accepts `+ − × ÷ ( )`. The result is **integer paisa** with half-up rounding; `Double` is never used. A plain number behaves exactly as before. The saved value is always the **evaluated result**; the typed expression is **not** stored (so no history is lost or leaked). Empty/invalid input disables **Save** and shows the short error text returned by the evaluator.

```kotlin
// core/money/AmountExpression.kt
package com.example.core.money

/**
 * Evaluates what the user types in the amount field: "1200+350*2", "5,000 - 750", "2500/4", "1500.50+20".
 * Supports + - * / and parentheses, digits, '.', ',' and spaces. Integer paisa only: no Double anywhere.
 * Returns Result.failure(IllegalArgumentException) with a short, user-showable message on any problem.
 * A plain number ("1500" or "1,500.5") works exactly like before.
 */
object AmountExpression {
    private const val MAX_PAISA = 99_999_999_999_00L          // 99,999,999,999.00 rupees: far above any real use
    private const val MAX_LEN = 80

    fun evaluate(input: String): Result<Long> = runCatching {
        val s = input.replace(",", "").replace(" ", "").replace('×', '*').replace('÷', '/').replace('−', '-')
        require(s.isNotEmpty()) { "Enter an amount" }
        require(s.length <= MAX_LEN) { "Expression too long" }
        val p = Parser(s)
        val v = p.parseExpr()
        require(p.atEnd()) { "Unexpected '${p.peek()}'" }
        require(v >= 0) { "Amount cannot be negative" }
        require(v <= MAX_PAISA) { "Amount too large" }
        v
    }.recoverCatching { e ->
        throw if (e is ArithmeticException) IllegalArgumentException("Amount too large") else e
    }

    /** True when the text contains an operator, so the UI can show "= Rs 3,500" as a live preview. */
    fun isExpression(input: String): Boolean = input.drop(1).any { it in "+-*/×÷−()" }

    private class Parser(val s: String) {
        var i = 0
        fun atEnd() = i >= s.length
        fun peek(): Char = if (i < s.length) s[i] else '\u0000'

        // values are paisa. + and - are plain; * and / treat the right side as a plain number (paisa * factor).
        fun parseExpr(): Long {
            var v = parseTerm()
            while (peek() == '+' || peek() == '-') {
                val op = s[i++]
                val r = parseTerm()
                v = if (op == '+') Math.addExact(v, r) else Math.subtractExact(v, r)
            }
            return v
        }

        fun parseTerm(): Long {
            var v = parseFactor()
            while (peek() == '*' || peek() == '/') {
                val op = s[i++]
                val rightPaisa = parseFactor()                 // right operand parsed as paisa as well
                v = if (op == '*') mulPaisa(v, rightPaisa) else divPaisa(v, rightPaisa)
            }
            return v
        }

        fun parseFactor(): Long {
            if (peek() == '(') {
                i++
                val v = parseExpr()
                require(peek() == ')') { "Missing )" }
                i++
                return v
            }
            if (peek() == '-') { i++; return Math.negateExact(parseFactor()) }
            return parseNumber()
        }

        fun parseNumber(): Long {
            val start = i
            var dot = -1
            while (i < s.length && (s[i].isDigit() || s[i] == '.')) { if (s[i] == '.') { require(dot < 0) { "Two dots in a number" }; dot = i - start }; i++ }
            require(i > start) { "Number expected" }
            val t = s.substring(start, i)
            val whole = if (dot < 0) t else t.substring(0, dot)
            val frac = if (dot < 0) "" else t.substring(dot + 1)
            require(whole.isNotEmpty() || frac.isNotEmpty()) { "Number expected" }
            require(frac.length <= 2) { "Use at most 2 decimals" }
            val w = if (whole.isEmpty()) 0L else whole.toLong()
            val f = frac.padEnd(2, '0').toLong()
            return Math.addExact(Math.multiplyExact(w, 100L), f)
        }

        // (a paisa) * (b paisa) / 100, rounded half-up, exact in Long
        fun mulPaisa(a: Long, b: Long): Long {
            val p = Math.multiplyExact(a, b)
            return roundDiv(p, 100L)
        }
        fun divPaisa(a: Long, b: Long): Long {
            require(b != 0L) { "Cannot divide by zero" }
            return roundDiv(Math.multiplyExact(a, 100L), b)
        }
        fun roundDiv(n: Long, d: Long): Long {
            val q = n / d; val r = n % d
            return if (Math.abs(r) * 2 >= Math.abs(d)) q + (if ((n < 0) == (d < 0)) 1 else -1) else q
        }
    }
}
```

**UI — `AmountField` (replace the existing amount `TextField` on: Add/Edit Transaction, Transfer, Karz amount/repayment, Kameti contribution, Need price, Reserved amount, Budget limit, Charity payment).**
```kotlin
// ui/components/AmountField.kt  (reference — adapt names; not compiled)
@Composable
fun AmountField(
    text: String, onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier, label: String, hidden: Boolean = false
) {
    val result = remember(text) { if (text.isBlank()) null else AmountExpression.evaluate(text) }
    val isExpr = remember(text) { AmountExpression.isExpression(text) }
    Column(modifier) {
        OutlinedTextField(
            value = text,
            onValueChange = { v -> if (v.length <= 80 && v.all { it.isDigit() || it in ".,+-*/×÷−() " }) onTextChange(v) },
            label = { Text(label) },
            prefix = { Text("₨ ") },
            singleLine = true,
            textStyle = AmountStyle.large,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            isError = result?.isFailure == true,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label }
        )
        // live preview line: only when the user typed an operator
        AnimatedVisibility(visible = isExpr && result?.isSuccess == true) {
            Text("= ${PkrFormatter.format(result!!.getOrThrow())}", style = AmountStyle.small, color = HisaabTheme.colors.primary,
                modifier = Modifier.padding(top = Space.xs).semantics { liveRegion = LiveRegionMode.Polite })
        }
        result?.exceptionOrNull()?.let { Text(it.message ?: "", style = MaterialTheme.typography.bodySmall, color = HisaabTheme.colors.expense) }
        // operator row: one-tap buttons because the numeric keyboard has no × ÷ ( )
        Row(Modifier.fillMaxWidth().padding(top = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            listOf("+", "−", "×", "÷", "(", ")").forEach { op ->
                OutlinedButton(onClick = { onTextChange(text + op) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    contentPadding = PaddingValues(0.dp)) { Text(op, style = AmountStyle.row) }
            }
        }
    }
}
// Save handler rule: val paisa = AmountExpression.evaluate(text).getOrNull() ?: return   // never save on failure
```
Test cases that must pass (see §17.7): `1200+350→155000`, `100+50*2→20000`, `(100+50)*2→30000`, `100/3→3333`, `0.1+0.2→30`, `100-200→invalid`, `5/0→invalid`, `1.234→invalid`, overflow → invalid.

### 21.2 X-02 Quick templates (`txn_template`)
A template is a **shortcut to fill the Add sheet**, never a transaction. Tapping a chip opens the Add sheet pre-filled; the user still taps **Save**. If the saved account/category no longer exists or is archived, that field opens empty (no crash, no silent substitute).

```kotlin
// data/model/TemplateEntities.kt
@Entity(tableName = "txn_template", indices = [Index("sortOrder")])
data class TxnTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,                    // "Chai", "Auto", "Mobile load" (1..24 chars)
    val type: String,                     // "EXPENSE" | "INCOME"
    val amountPaisa: Long? = null,        // null = ask for amount
    val accountId: Long? = null,          // plain ids, NO foreign keys (accounts/categories may be archived later)
    val categoryId: Long? = null,
    val note: String = "",
    val sortOrder: Int = 0,
    val useCount: Int = 0,
    val lastUsedEpochMs: Long = 0,
    val archived: Boolean = false
)

@Dao interface TemplateDao {
    @Query("SELECT * FROM txn_template WHERE archived = 0 ORDER BY useCount DESC, lastUsedEpochMs DESC, sortOrder LIMIT 12")
    fun observeTop(): Flow<List<TxnTemplateEntity>>
    @Insert suspend fun insert(t: TxnTemplateEntity): Long
    @Update suspend fun update(t: TxnTemplateEntity)
    @Query("UPDATE txn_template SET useCount = useCount + 1, lastUsedEpochMs = :now WHERE id = :id") suspend fun markUsed(id: Long, now: Long)
    @Query("UPDATE txn_template SET archived = 1 WHERE id = :id") suspend fun archive(id: Long)
}
```
**UI:** a horizontally scrolling `LazyRow` of `AssistChip`s (height 40 dp, min touch 48 dp) above the keypad on the Add sheet: label + amount (`Chai · ₨40`). **Long-press** a chip → sheet with Edit / Archive. At the end of the row a "+ Save as template" chip appears after the user fills a valid expense (saves label, type, amount, account, category). `markUsed` is called when the transaction is **successfully saved** from a template. Empty row = row hidden (no empty state needed). Max 12 shown.

### 21.3 X-03 Safe to Spend
**Meaning (put this exact sentence under the card's info icon):** *"A calm estimate, not a promise: what is left after your bills, instalments, Kameti and set-aside goals, spread over the days until your next income (or month end)."*

```kotlin
// core/finance/SafeToSpend.kt
package com.example.core.finance

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * "Aaj kitna kharch kar sakta hoon?" — a calm daily allowance, never a promise.
 * Inputs are integer paisa. The horizon is the next expected income date, or the end of the month if none.
 */
data class SafeToSpend(
    val spendablePaisa: Long,       // balance minus reserved money; can be <= 0
    val daysLeft: Int,              // >= 1
    val perDayPaisa: Long,          // 0 when spendable <= 0
    val status: Status
) {
    enum class Status { COMFORTABLE, TIGHT, OVER }

    companion object {
        /**
         * @param availableBalancePaisa money the user really has (cash + bank accounts that count as spendable)
         * @param dueBeforeHorizonPaisa dues/installments/kameti/recurring that fall before the horizon
         * @param reservedPaisa goal money and anything the user marked "do not touch"
         * @param averageDailySpendPaisa the user's own recent average (from SpendingInsights); used for the status only
         */
        fun compute(
            today: LocalDate,
            nextIncomeDate: LocalDate?,
            availableBalancePaisa: Long,
            dueBeforeHorizonPaisa: Long,
            reservedPaisa: Long = 0,
            averageDailySpendPaisa: Long = 0
        ): SafeToSpend {
            require(dueBeforeHorizonPaisa >= 0 && reservedPaisa >= 0 && averageDailySpendPaisa >= 0)
            val horizon = nextIncomeDate?.takeIf { it.isAfter(today) } ?: today.withDayOfMonth(today.lengthOfMonth())
            val days = (ChronoUnit.DAYS.between(today, horizon).toInt() + 1).coerceAtLeast(1)
            val spendable = availableBalancePaisa - dueBeforeHorizonPaisa - reservedPaisa
            if (spendable <= 0) return SafeToSpend(spendable, days, 0, Status.OVER)
            val perDay = spendable / days
            val status = when {
                averageDailySpendPaisa == 0L -> Status.COMFORTABLE
                perDay >= averageDailySpendPaisa -> Status.COMFORTABLE
                perDay * 100 >= averageDailySpendPaisa * 70 -> Status.TIGHT
                else -> Status.OVER
            }
            return SafeToSpend(spendable, days, perDay, status)
        }
    }
}
```
**Inputs (build them in `HomeViewModel` from existing repositories; show "—" and the reason if any input cannot be read):**
* `availableBalancePaisa` = sum of balances of accounts whose type counts as spendable (cash, bank, wallet). **Exclude** accounts the owner has marked as "savings/do not count" if the project has such a flag; otherwise include all.
* `dueBeforeHorizonPaisa` = sum of `DueItem.amountPaisa` (§15.2) where `kind ∈ {KARZ_YOU_OWE, BILL, KAMETI_CONTRIBUTION}` and `dateEpochDay ≤ horizon` (**overdue items included**). **Never** count `KARZ_OWES_YOU` or `KAMETI_PAYOUT` (money not yet received).
* `reservedPaisa` = the existing "Reserved amount" total + Σ `goal_entry.amountPaisa` over all active goals (X-06).
* `nextIncomeDate` = the next occurrence of an active recurring **income** rule, else `null` (→ month end).
* `averageDailySpendPaisa` = `SpendingInsights.averageDaily(rows, today − 29 days, today)`.

**Home card (`SafeToSpendCard`, placed right after `NextPrayerCard` — see §8.2 note):**
```kotlin
@Composable
fun SafeToSpendCard(s: SafeToSpend?, hidden: Boolean, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    ClayCard(modifier.fillMaxWidth(), onClick = onOpen) {
        Text(stringResource(R.string.sts_title), style = MaterialTheme.typography.labelLarge)            // "Safe to spend today"
        if (s == null) { Text(stringResource(R.string.sts_unavailable), style = MaterialTheme.typography.bodyMedium); return@ClayCard }
        Spacer(Modifier.height(Space.s))
        AnimatedAmountText(s.perDayPaisa, hidden, AmountStyle.large, HisaabTheme.colors.ink) { PkrFormatter.format(it) }
        Text(stringResource(R.string.sts_per_day_for_days, s.daysLeft), style = MaterialTheme.typography.bodyMedium)   // "per day for %d days"
        Spacer(Modifier.height(Space.s))
        val (icon, text) = when (s.status) {                         // icon + word + colour: never colour alone
            SafeToSpend.Status.COMFORTABLE -> HisaabIcons.CheckCircle to stringResource(R.string.sts_comfortable)
            SafeToSpend.Status.TIGHT -> HisaabIcons.Warning to stringResource(R.string.sts_tight)
            SafeToSpend.Status.OVER -> HisaabIcons.Error to stringResource(R.string.sts_over)
        }
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(icon, null); Spacer(Modifier.width(Space.xs)); Text(text, style = MaterialTheme.typography.labelLarge) }
    }
}
```
Tap opens a **breakdown sheet**: Balance, − Dues before <date> (with a "see list" link), − Set aside for goals, − Reserved, = Spendable, ÷ days = per day. Every line shows its real number. When `status == OVER` the card says "Spending is ahead of your plan" and shows **no per-day number** (`perDayPaisa == 0`). Privacy mode hides the amounts but not the status word.

### 21.4 X-04 Spending insights
```kotlin
// core/finance/SpendingInsights.kt
package com.example.core.finance

import java.time.LocalDate

/** Minimal input row so the maths is testable without Room. Only EXPENSE rows that are not reversed/transfers belong here. */
data class SpendRow(val date: LocalDate, val categoryId: Long, val amountPaisa: Long)

data class CategoryShare(val categoryId: Long, val totalPaisa: Long, val percentTimes10: Int)   // 123 = 12.3 %

data class PeriodComparison(val thisPeriodPaisa: Long, val previousPaisa: Long, val changePercentTimes10: Int?, val direction: Dir) {
    enum class Dir { UP, DOWN, SAME, NO_BASELINE }
}

object SpendingInsights {
    fun total(rows: List<SpendRow>, from: LocalDate, toInclusive: LocalDate): Long =
        rows.asSequence().filter { !it.date.isBefore(from) && !it.date.isAfter(toInclusive) }.sumOf { it.amountPaisa }

    /** Top categories in the window, largest first. Percent is integer tenths of a percent; shares of the shown list always cover ALL spend. */
    fun topCategories(rows: List<SpendRow>, from: LocalDate, toInclusive: LocalDate, limit: Int = 5): List<CategoryShare> {
        val inWindow = rows.filter { !it.date.isBefore(from) && !it.date.isAfter(toInclusive) }
        val sum = inWindow.sumOf { it.amountPaisa }
        if (sum <= 0) return emptyList()
        return inWindow.groupBy { it.categoryId }
            .map { (id, list) -> val t = list.sumOf { it.amountPaisa }; CategoryShare(id, t, ((t * 1000) / sum).toInt()) }
            .sortedWith(compareByDescending<CategoryShare> { it.totalPaisa }.thenBy { it.categoryId })
            .take(limit)
    }

    /** Average per day over [from, today]; counts days with no spending too. Zero if the window is empty. */
    fun averageDaily(rows: List<SpendRow>, from: LocalDate, today: LocalDate): Long {
        if (today.isBefore(from)) return 0
        val days = java.time.temporal.ChronoUnit.DAYS.between(from, today) + 1
        return total(rows, from, today) / days
    }

    /** This 7 days vs the 7 days before. */
    fun weekOverWeek(rows: List<SpendRow>, today: LocalDate): PeriodComparison {
        val cur = total(rows, today.minusDays(6), today)
        val prev = total(rows, today.minusDays(13), today.minusDays(7))
        return compare(cur, prev)
    }

    fun compare(cur: Long, prev: Long): PeriodComparison {
        if (prev <= 0) return PeriodComparison(cur, prev, null, PeriodComparison.Dir.NO_BASELINE)
        val pct = (((cur - prev) * 1000) / prev).toInt()
        val dir = when { cur > prev -> PeriodComparison.Dir.UP; cur < prev -> PeriodComparison.Dir.DOWN; else -> PeriodComparison.Dir.SAME }
        return PeriodComparison(cur, prev, pct, dir)
    }

    /** Last [days] daily totals, oldest first, for the sparkline. */
    fun dailySeries(rows: List<SpendRow>, today: LocalDate, days: Int = 14): List<Long> {
        val byDay = rows.groupBy { it.date }.mapValues { e -> e.value.sumOf { it.amountPaisa } }
        return (days - 1 downTo 0).map { byDay[today.minusDays(it.toLong())] ?: 0L }
    }
}
```
`SpendRow` is built from transactions where `type == EXPENSE` and not voided/reversed and **not** a transfer, Karz repayment, Kameti flow, or charity if the owner excluded those (same filter as the existing "Spent this month" figure — **reuse it so the two numbers always agree**).
**UI (`InsightsCard`, inside the Month summary area and at Plans → Reports):**
1. **Top 5 categories** — rows of: category icon, name, thin horizontal bar (`primary` at 100 % width = largest), amount, `%` (`percentTimes10 / 10.0` formatted with one decimal).
2. **This week vs last week** — one line with an icon: `▲ 12 % more than last week` / `▼ 8 % less` / `Same as last week` / `No earlier week to compare`.
3. **14-day sparkline** — `Canvas` polyline from `dailySeries`, 48 dp high, drawn with `drawPath` (animate progress 0→1 on first appearance unless reduced motion). Has a text equivalent: "Highest day: <date> ₨X".
Zero expenses → the card says "No spending recorded in this period" (not an empty chart).

### 21.5 X-05 Dues ageing
```kotlin
// core/finance/DueAgeing.kt
package com.example.core.finance

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class AgeBucket { NOT_DUE, DUE_TODAY, OVERDUE_1_7, OVERDUE_8_30, OVERDUE_30_PLUS }

data class AgeingLine(val dueDate: LocalDate, val outstandingPaisa: Long)
data class AgeingSummary(val totals: Map<AgeBucket, Long>, val counts: Map<AgeBucket, Int>, val overdueTotalPaisa: Long)

object DueAgeing {
    fun bucket(due: LocalDate, today: LocalDate): AgeBucket {
        val late = ChronoUnit.DAYS.between(due, today)
        return when {
            late < 0 -> AgeBucket.NOT_DUE
            late == 0L -> AgeBucket.DUE_TODAY
            late <= 7 -> AgeBucket.OVERDUE_1_7
            late <= 30 -> AgeBucket.OVERDUE_8_30
            else -> AgeBucket.OVERDUE_30_PLUS
        }
    }

    fun summarize(lines: List<AgeingLine>, today: LocalDate): AgeingSummary {
        val t = AgeBucket.entries.associateWith { 0L }.toMutableMap()
        val c = AgeBucket.entries.associateWith { 0 }.toMutableMap()
        for (l in lines) {
            if (l.outstandingPaisa <= 0) continue
            val b = bucket(l.dueDate, today)
            t[b] = t.getValue(b) + l.outstandingPaisa
            c[b] = c.getValue(b) + 1
        }
        val overdue = t.getValue(AgeBucket.OVERDUE_1_7) + t.getValue(AgeBucket.OVERDUE_8_30) + t.getValue(AgeBucket.OVERDUE_30_PLUS)
        return AgeingSummary(t, c, overdue)
    }
}
```
Feed `AgeingLine(dueDate, outstandingPaisa)` from `DueItem`s of kinds `KARZ_YOU_OWE`, `KARZ_OWES_YOU`, `BILL` (two strips: **Owed to you** and **You owe**, never mixed). UI: a segmented strip of five chips — `Not due · Today · 1–7 d · 8–30 d · 30+ d` — each with count and amount; tapping a chip filters the list below. Overdue chips use text + icon, never colour only. `30+ d` chip has the `warning` token and the words "Needs attention".

### 21.6 X-06 Savings goals (a set-aside, not a transfer)
**Binding rule (D-20):** a goal **does not move money and creates no transaction**. It is a labelled set-aside that lowers *Safe to Spend* only. The screen says so in one line: *"Setting money aside here does not change any account balance."* Goal entries are **append-only**; correcting one is done with an opposite entry (a negative amount), never by editing or deleting a row (same philosophy as I-1…I-9).

```kotlin
// data/model/GoalEntities.kt
@Entity(tableName = "savings_goal")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                    // 1..40 chars
    val targetPaisa: Long,               // > 0
    val targetEpochDay: Long? = null,
    val createdAtEpochMs: Long,
    val archived: Boolean = false
)

@Entity(
    tableName = "goal_entry",
    foreignKeys = [ForeignKey(entity = SavingsGoalEntity::class, parentColumns = ["id"], childColumns = ["goalId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("goalId")]
)
data class GoalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val amountPaisa: Long,               // signed, never 0; + = set aside, − = take back
    val epochDay: Long,
    val note: String = ""
)

@Dao interface GoalDao {
    @Query("SELECT * FROM savings_goal WHERE archived = 0 ORDER BY createdAtEpochMs") fun observeGoals(): Flow<List<SavingsGoalEntity>>
    @Query("SELECT goalId, COALESCE(SUM(amountPaisa),0) AS saved FROM goal_entry GROUP BY goalId") fun observeSaved(): Flow<List<GoalSaved>>
    @Query("SELECT COALESCE(SUM(e.amountPaisa),0) FROM goal_entry e JOIN savings_goal g ON g.id = e.goalId WHERE g.archived = 0") fun observeTotalSetAside(): Flow<Long>
    @Insert suspend fun insertGoal(g: SavingsGoalEntity): Long
    @Update suspend fun updateGoal(g: SavingsGoalEntity)
    @Insert suspend fun insertEntry(e: GoalEntryEntity): Long
    @Query("SELECT COALESCE(SUM(amountPaisa),0) FROM goal_entry WHERE goalId = :goalId") suspend fun savedFor(goalId: Long): Long
}
data class GoalSaved(val goalId: Long, val saved: Long)
```
**Validation inside one `withTransaction`:** a negative entry is rejected if it would make `savedFor(goalId) + amount < 0`. A set-aside larger than the current *Spendable* is allowed but shows a warning sheet ("This is more than you can spare right now — set aside anyway?").
```kotlin
// core/finance/SavingsGoal.kt
package com.example.core.finance

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class GoalProgress(
    val percentTimes10: Int,            // 0..1000, 1000 = reached
    val remainingPaisa: Long,
    val monthsLeft: Int?,               // whole months to the target date, null when no date
    val perMonthNeededPaisa: Long?,     // null when no date or already reached
    val reached: Boolean
)

object SavingsGoal {
    fun progress(targetPaisa: Long, savedPaisa: Long, targetDate: LocalDate?, today: LocalDate): GoalProgress {
        require(targetPaisa > 0 && savedPaisa >= 0)
        val remaining = (targetPaisa - savedPaisa).coerceAtLeast(0)
        val pct = ((savedPaisa.coerceAtMost(targetPaisa) * 1000) / targetPaisa).toInt()
        val reached = savedPaisa >= targetPaisa
        if (targetDate == null) return GoalProgress(pct, remaining, null, null, reached)
        val months = ChronoUnit.MONTHS.between(today.withDayOfMonth(1), targetDate.withDayOfMonth(1)).toInt().coerceAtLeast(1)
        val perMonth = if (reached) null else (remaining + months - 1) / months       // round UP so the goal is really met
        return GoalProgress(pct, remaining, months, perMonth, reached)
    }
}
```
**UI (Plans → Goals):** list of `GoalCard`s: name, circular progress ring (`Canvas`, animated), `₨ saved of ₨ target`, "₨X per month for N months" (from `perMonthNeededPaisa`, rounded **up**), actions **Set aside** / **Take back** (sheet with `AmountField`), **Edit**, **Archive**. Reaching 100 % plays `SuccessCheck` (§6) once and the card shows "Goal reached". Archiving a goal **releases** its set-aside back to Safe to Spend (it is excluded by the `archived = 0` join) after a confirm that says so.

### 21.7 X-07 Ramadan mode
Shown **only** while `IslamicCalendar.isRamadan(today, offset)`; it uses the same `PrayerEngine` day as everything else (so Sehri/Iftar always equal Fajr/Maghrib shown elsewhere).
```kotlin
// core/prayer/RamadanPlanner.kt
package com.example.core.prayer

import java.time.LocalDate

/** Sehri ends when Fajr starts; Iftar is at Maghrib. These are the calculated START times (§12.2), shown with the city's method. */
data class RamadanDay(val date: LocalDate, val ramadanDay: Int?, val sehriEndMinute: Int, val iftarMinute: Int, val fastMinutes: Int)

object RamadanPlanner {
    fun day(prayers: PrayerDay, ramadanDay: Int?): RamadanDay? {
        val fajr = prayers.minutes[Prayer.FAJR] ?: return null
        val maghrib = prayers.minutes[Prayer.MAGHRIB] ?: return null
        if (maghrib <= fajr) return null
        return RamadanDay(prayers.date, ramadanDay, fajr, maghrib, maghrib - fajr)
    }

    /** Minute-of-day at which to post the "Sehri ends soon" reminder, never before 00:00. */
    fun sehriReminderMinute(day: RamadanDay, leadMinutes: Int = 30): Int = (day.sehriEndMinute - leadMinutes.coerceIn(5, 120)).coerceAtLeast(0)
    fun iftarReminderMinute(day: RamadanDay, leadMinutes: Int = 10): Int = (day.iftarMinute - leadMinutes.coerceIn(0, 60)).coerceAtLeast(0)
}
```
* **RamadanCard** (Home, above `NextPrayerCard`; also at the top of the Prayer screen): title "Ramadan · Day N"; two big time blocks **Sehri ends** (Fajr start) and **Iftar** (Maghrib) in the user's time format; the line "Fast length: 12 h 36 min" (`fastMinutes`); a countdown to the next of the two (`Iftar in 2 h 14 min`, updates every minute only while visible); footer "Times are calculated; follow your mosque's Sehri/Iftar timetable if it differs". The mosque name is shown next to Iftar if the primary mosque has a Maghrib jamaat rule (same resolver, §12.6).
* **Reminders (Settings → Prayer & Mosques → Ramadan):** switches "Sehri reminder" (default OFF, lead 30 min, options 15/30/45/60) and "Iftar reminder" (default OFF, lead 10 min, options 0/5/10/15). They use the existing alarm planner/channels of §12.8 (`PrayerAlarmPlanner` gets two extra event kinds `SEHRI_REMINDER`, `IFTAR_REMINDER`, planned only for days where `isRamadan` is true, never beyond the 48-hour horizon already used). Notification text: "Sehri ends at 05:19 (Karachi)" / "Iftar at 17:55 · <mosque if any>".
* **Today's Namaz widget (§13):** during Ramadan the header shows "Sehri 05:19 · Iftar 17:55" instead of the Hijri date.
* Ramadan boundaries use the owner's Hijri offset (−2…+2) from §12.12, because moon sighting decides the real start.

### 21.8 X-08 Islamic dates and events
```kotlin
// core/prayer/IslamicCalendar.kt
package com.example.core.prayer

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

enum class IslamicEvent(val key: String, val en: String, val ur: String) {
    ISLAMIC_NEW_YEAR("new_year", "Islamic New Year", "اسلامی نیا سال"),
    ASHURA("ashura", "Day of Ashura (10 Muharram)", "یومِ عاشورہ"),
    RAMADAN_START("ramadan_start", "Ramadan begins", "رمضان کا آغاز"),
    LAYLAT_AL_QADR("qadr", "Odd night (27th) — Laylat al-Qadr is sought in the last ten", "شبِ قدر کی تلاش"),
    EID_AL_FITR("eid_fitr", "Eid al-Fitr", "عیدالفطر"),
    ARAFAH("arafah", "Day of Arafah", "یومِ عرفہ"),
    EID_AL_ADHA("eid_adha", "Eid al-Adha", "عیدالاضحیٰ"),
    WHITE_DAYS("white_days", "White days (13-15) — voluntary fast", "ایامِ بیض"),
    SHAB_E_BARAT("shab_e_barat", "15 Sha'ban (Shab-e-Barat)", "شبِ برات")
}

data class HijriParts(val year: Int, val month: Int, val day: Int)

/**
 * Dates come from java.time's Umm al-Qura calendar, which can differ by a day from local moon sighting.
 * The UI MUST show "Dates may differ by a day with local moon sighting" and honour the user's -2..+2 day offset (§12.6).
 */
object IslamicCalendar {
    fun hijri(date: LocalDate, offsetDays: Int = 0): HijriParts {
        val h = HijrahDate.from(date.plusDays(offsetDays.coerceIn(-2, 2).toLong()))
        return HijriParts(h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.DAY_OF_MONTH))
    }

    fun eventsOn(date: LocalDate, offsetDays: Int = 0): List<IslamicEvent> {
        val (_, m, d) = hijri(date, offsetDays)
        return buildList {
            if (m == 1 && d == 1) add(IslamicEvent.ISLAMIC_NEW_YEAR)
            if (m == 1 && d == 10) add(IslamicEvent.ASHURA)
            if (m == 8 && d == 15) add(IslamicEvent.SHAB_E_BARAT)
            if (m == 9 && d == 1) add(IslamicEvent.RAMADAN_START)
            if (m == 9 && d == 27) add(IslamicEvent.LAYLAT_AL_QADR)
            if (m == 10 && d == 1) add(IslamicEvent.EID_AL_FITR)
            if (m == 12 && d == 9) add(IslamicEvent.ARAFAH)
            if (m == 12 && d == 10) add(IslamicEvent.EID_AL_ADHA)
            // 13 Dhu al-Hijjah is a day of Tashreeq: voluntary fasting is not recommended, so it is excluded
            if (d in 13..15 && !(m == 12 && d == 13)) add(IslamicEvent.WHITE_DAYS)
        }
    }

    fun isRamadan(date: LocalDate, offsetDays: Int = 0) = hijri(date, offsetDays).month == 9

    /** Ramadan day number 1..30, or null when it is not Ramadan. */
    fun ramadanDay(date: LocalDate, offsetDays: Int = 0): Int? = hijri(date, offsetDays).takeIf { it.month == 9 }?.day

    /** Next date (today included) on which [event] falls, searching up to 400 days; null if none. */
    fun nextOccurrence(event: IslamicEvent, from: LocalDate, offsetDays: Int = 0): LocalDate? {
        for (i in 0..400) { val d = from.plusDays(i.toLong()); if (event in eventsOn(d, offsetDays)) return d }
        return null
    }
}
```
**UI:** Prayer screen → app-bar calendar icon → `IslamicDatesSheet`: today's Hijri date (format string from `HijriFormatter`, §12.4), then a list of the next 8 events with `nextOccurrence` and a human distance ("in 12 days", "today", "tomorrow"). Footer, always visible: *"Dates follow the Umm al-Qura calendar and can differ by a day from local moon sighting. Use the Hijri offset in Prayer settings to match your mosque."* On **Home**, if an event is today the date line gets a small badge ("Eid al-Fitr"). **Rules:** event names come from the enum (`en`/`ur`), never hard-coded dates; "White days" (13–15) is a *voluntary-fast reminder*, not a ruling; 13 Dhu al-Hijjah is excluded (days of Tashreeq). Optional switch "Remind me the day before Eid / Ashura / white days" (default OFF) uses the daily-reminder worker of §15.3 and posts a generic notification.

### 21.9 X-09 Prayer timetable export
```kotlin
// core/prayer/TimetableCsv.kt
package com.example.core.prayer

import com.example.core.export.CsvWriter
import java.time.LocalDate
import java.time.ZoneId

/** Month timetable for printing or sharing (mosque notice board). Same engine as the screen, so numbers always agree. */
object TimetableCsv {
    fun hhmm(minute: Int, use24h: Boolean = true): String {
        val m = Math.floorMod(minute, 1440); val h = m / 60; val mm = m % 60
        return if (use24h) "%02d:%02d".format(h, mm) else { val h12 = if (h % 12 == 0) 12 else h % 12; "%d:%02d %s".format(h12, mm, if (h < 12) "AM" else "PM") }
    }

    fun build(
        year: Int, month: Int, cityName: String, lat: Double, lng: Double, zone: ZoneId,
        method: CalcMethod, madhab: AsrMadhab, adjustments: PrayerAdjustments, use24h: Boolean = true, hijriOffset: Int = 0
    ): String {
        val first = LocalDate.of(year, month, 1)
        val sb = StringBuilder()
        sb.append(CsvWriter.escape(CsvWriter.safeText("Prayer timetable - $cityName - ${first.month} $year"))).append("\r\n")
        sb.append(CsvWriter.escape("Method: ${method.label}; Asr: ${madhab.label}. Calculated times - confirm with your mosque.")).append("\r\n")
        sb.append("Date,Day,Hijri,Fajr,Sunrise,Dhuhr,Asr,Maghrib,Isha\r\n")
        for (d in 1..first.lengthOfMonth()) {
            val date = first.withDayOfMonth(d)
            val day = PrayerCalculator.compute(date, lat, lng, zone, method, madhab, adjustments)
            fun t(p: Prayer) = day.minutes[p]?.let { hhmm(it, use24h) } ?: "--"
            val h = IslamicCalendar.hijri(date, hijriOffset)
            sb.append("$date,${date.dayOfWeek.name.take(3)},${h.day}/${h.month}/${h.year},")
              .append(listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA).joinToString(",") { t(it) })
              .append("\r\n")
        }
        return sb.toString()
    }
}
```
**UI:** Prayer settings → "Export month timetable" → month picker (default: current month) → system **Create document** (`ActivityResultContracts.CreateDocument("text/csv")`, suggested name `prayer-timetable-<city>-<yyyy-MM>.csv`) — **no storage permission needed**. Write with `Charsets.UTF_8` and a UTF-8 BOM so Excel shows Urdu city names correctly. Result snackbar: "Saved — N days". The file carries the method/Asr line and the "confirm with your mosque" disclaimer in its header rows. It uses `PrayerCalculator` directly with the owner's saved city/method/Asr/adjustments, so it can never disagree with the screen.

### 21.10 X-10 Widget 6 — Today's Budget
| Field | Spec |
|---|---|
| Picker name | **Today's Budget** |
| Size | 3×2 cells (resizable 2×1 … 4×2) |
| Shows | Status word + icon (Comfortable / Tight / Over plan), "N days left", and the per-day amount |
| Privacy | The per-day amount follows **Show amounts on widgets** (default OFF → `₨ ••••`); the status word and days left are always shown |
| Tap | `hisaab://home` (through the lock gate) |
| Empty | "Open Hisaab to see today's budget" when inputs cannot be read |

Add to §13 files: `BudgetWidget.kt` (+ `BudgetWidgetReceiver`), `res/xml/widget_budget_info.xml` (`minWidth=180dp`, `minHeight=110dp`, `targetCellWidth=3`, `targetCellHeight=2`, `resizeMode=horizontal|vertical`, `updatePeriodMillis=0`), `res/layout/widget_preview_budget.xml` (generic labels, no invented amounts), strings `widget_budget_name`/`widget_budget_desc`, and a `<receiver>` entry like §13.4. Data loader (add to `WidgetData`):
```kotlin
data class BudgetWidgetData(val status: SafeToSpend.Status?, val daysLeft: Int, val perDayText: String?)   // perDayText == null when hidden/unavailable

suspend fun WidgetData.budget(context: Context, privacy: WidgetPrivacy): BudgetWidgetData = withContext(Dispatchers.IO) {
    val s = SafeToSpendLoader.load(context)                       // the SAME function HomeViewModel uses (put it in core/finance; no duplicate maths)
        ?: return@withContext BudgetWidgetData(null, 0, null)
    BudgetWidgetData(s.status, s.daysLeft, if (privacy.showAmounts) PkrFormatter.format(s.perDayPaisa) else null)
}
```
`@Composable private fun BudgetContent(context, data)` follows `NeedsContent` (§13.3): `Column(GlanceModifier.fillMaxSize().background(WidgetColors.canvas).cornerRadius(20.dp).padding(12.dp).clickable(openApp(context, "hisaab://home")))`, title row, then status text (`WidgetColors.primary` / `warning` / `expense`) **with a text glyph** (`✓`, `!`, `✕`) so colour is never the only signal, then `N days left` and the per-day text or `₨ ••••`. `HisaabWidgets.updateAll` must also call `BudgetWidget().updateAll(context)`. The widget count in Settings → Widgets, the Diagnostics screen and README becomes **six**.

### 21.11 X-11 Undo snackbar
After a successful **Save** of an income/expense/transfer, and after **Reverse/Void**, show a `Snackbar` for 10 s: "Saved · **Undo**". **Undo performs the app's existing reversal operation** (the same function the Reverse button calls, with an audit line) — it never issues a SQL delete. Undo is available only while that snackbar is visible and only for the single last action; if another write happens first, the snackbar is dismissed. A reduced-motion setting does not change the duration. TalkBack: the snackbar is announced and the action is reachable.

### 21.12 X-12 Global search
Search icon in the Home top bar → full-screen route `search` with one field (autofocus, debounce 250 ms, min 2 characters). Results grouped with headers: **Transactions** (note, category, account — max 20, "see all in Ledger"), **People (Karz)**, **Needs**, **Mosques**, **Goals**. All queries are local Room `LIKE` with the user text bound as a parameter (`'%' || :q || '%'`, escape `%`/`_`), run on `Dispatchers.IO`, bounded by `LIMIT`. Each result opens its own detail. Privacy mode hides amounts in results. Empty state: "Type at least 2 letters"; no results: "Nothing found for '<q>'".

### 21.13 Strings (add to Appendix B)
`sts_title` "Safe to spend today" · `sts_unavailable` "Not enough information yet" · `sts_per_day_for_days` "per day for %1$d days" · `sts_comfortable` "On track" · `sts_tight` "Getting tight" · `sts_over` "Spending is ahead of your plan" · `sts_info` (the sentence in §21.3) · `goal_note_no_balance_change` "Setting money aside here does not change any account balance." · `goal_reached` "Goal reached" · `ramadan_day_n` "Ramadan · Day %1$d" · `ramadan_sehri_ends` "Sehri ends" · `ramadan_iftar` "Iftar" · `ramadan_fast_length` "Fast length: %1$s" · `ramadan_times_disclaimer` · `islamic_dates_disclaimer` (the footer of §21.8) · `template_save_as` "Save as template" · `undo_saved` "Saved" · `undo_action` "Undo" · `search_hint` "Search everything" · `widget_budget_name` "Today's Budget" · `widget_budget_desc` · `widget_budget_hidden_amount` "₨ ••••" · `ageing_*` (5 chip labels) · `insights_*` (week-over-week sentences).

### 21.14 Decisions added by this section
| ID | Decision |
|---|---|
| D-20 | Savings goals are set-asides (append-only entries), never transfers; they only reduce Safe to Spend. |
| D-21 | Safe to Spend never counts money not yet received, and never shows a per-day number when spendable ≤ 0. |
| D-22 | Calculator expressions are evaluated to integer paisa and **not** stored. |
| D-23 | Templates store plain ids without foreign keys and never create transactions by themselves. |
| D-24 | Undo = the existing reversal operation, never a delete. |


---

**End of Part 7.** Next: Part 8 — but only after this part's phase gate in Part 8 §18 is true (Phases 10a, 10b).
