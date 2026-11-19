# Hisaab Do Bhai — Spec v5.1: START HERE

The single 260 KB master spec is split into **8 parts** so a smaller model can read one part at a time. Section numbers (§) are unchanged, so every cross-reference still works.

## How to use (owner)
1. Put all 8 `Part_*.md` files in the project folder (next to `Up_Until_Now.md`). Keep the old spec out of the project.
2. In Google AI Studio paste the **master prompt** (Part 8, §19.1) **once**.
3. Then, in this order, give it one part and the prompt printed near the top of that part:

| Step | Part to give | Phase | Done when (gate in Part 8 §18) |
|---|---|---|---|
| 1 | Part 1 | 0 Audit | audit table + baseline build recorded |
| 2 | Part 5 (§14) + Part 6 (§15.1) | 1 Safety net & data | invariant + migration tests green |
| 3 | Part 2 (+ §9 of Part 3) | 2 Design foundation | app launches in light/dark/AMOLED; contrast test green |
| 4 | Part 4 | 3 Namaz | mosque name + jamaat time on every row; tests match reference table |
| 5 | Part 3 (§7, 8.1, 8.2, 10) | 4 Architecture + Home | tests green; Home order correct |
| 6 | Part 3 (rest of §8) + Part 6 (§15.2, 15.11) | 5 Screens | no dead buttons; previews at 360/411/600/800/1280 dp |
| 7 | Part 5 (§13) + Part 6 (§15.3) | 6 Widgets & reminders | five widgets work; amounts masked by default |
| 8 | Part 6 (§15.4–15.9) | 7 Data hardening | backup round-trip + tamper tests green |
| 9 | Part 3 (§10, 11) | 8 Accessibility & performance | checklist ticked |
| 10 | Part 6 (§16) + Part 8 | 9 Final verification | release checklist true |
| 11 | Part 7 (§21.1–21.6, 21.11–21.14) | 10a Improvement pack: money | §17.7 tests green |
| 12 | Part 7 (§21.7–21.10) | 10b Improvement pack: Ramadan, export, widget 6 | all earlier tests still green |

If AI Studio runs out of room, reply **"continue Phase N"**. If something still looks wrong on your phone, send screenshots — they override the guesses in Part 1 §2.

## What v5.1 adds beyond v5.0 (Part 7)
Calculator amounts (`1200+350*2`), quick templates, **Safe to Spend**, spending insights, dues ageing, savings goals, **Ramadan mode** (Sehri/Iftar), Islamic dates, month prayer-timetable export, a sixth widget (**Today's Budget**), undo snackbar, global search.

## Honest status
Pure-Kotlin logic (prayer engine, jamaat rules, Zakat, installments, CSV, backup crypto, amount expressions, Safe to Spend, insights, ageing, goals, Islamic calendar, Ramadan, timetable) was compiled as written and passed 139 automated checks, and the colour tokens passed all 60 contrast pairs. Compose, Glance, Room and alarm code is reference code that could not be compiled here — the parts tell the model to build after every file group and fix API differences without removing features.

## Files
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
