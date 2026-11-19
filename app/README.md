# Hisaab Do Bhai (حساب دو بھائی)
**The Offline Personal Finance & Namaz Companion for Pakistani Families**

[![Android](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20M3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Database](https://img.shields.io/badge/Database-Room%20v6%20SQLite-009688?style=for-the-badge&logo=sqlite&logoColor=white)](https://developer.android.com/training/data-storage/room)
[![Tests](https://img.shields.io/badge/Tests-109%2F109%20Passing-success?style=for-the-badge)](https://junit.org)
[![Security](https://img.shields.io/badge/Privacy-100%25%20Offline%20%7C%20Zero%20Network-darkgreen?style=for-the-badge)](docs/PERF_NOTES.md)

---

## 📖 Product Overview

**Hisaab Do Bhai** (حساب دو بھائی) is an uncompromising, private personal finance and prayer companion engineered specifically for Pakistani households. Built on the **Clay Noor** tactile design language, it runs 100% offline with zero cloud servers, zero trackers, and zero telemetry.

It unifies daily household expenses, Pakistani rupee cash accounts, digital wallets (Easypaisa, JazzCash, Nayapay, SadaPay), physical **Karz (قرض)** loans, **Kameti (کمیٹی)** savings circles, **What I Need** shopping wishlists, **Zakat** calculations, and an astronomical offline **Namaz (نماز)** calculation engine that displays the **Mosque Name next to the Jamaat Time** on every prayer row, card, notification, and widget.

---

## 🔒 100% Offline Privacy Guarantee & Permissions

Hisaab Do Bhai connects to **no servers**. There is no backend, no analytics SDK, no crash reporter uploading data, and no cloud synchronization.

### Permissions Declared & Audited

The app's merged manifest is audited by the Gradle task `:app:verifyManifestPermissions`.

| Permission | Category | Purpose & Justification |
|---|---|---|
| `USE_BIOMETRIC` | Normal | Optional biometric fingerprint/face unlock to guard financial records. |
| `VIBRATE` | Normal | Subtle tactile haptic clicks when entering keys or completing actions. |
| `POST_NOTIFICATIONS` | Runtime | Daily dues notifications and prayer/jamaat reminder alerts. |
| `RECEIVE_BOOT_COMPLETED`| Normal | Reschedules exact prayer alarms and dues reminders after phone reboot. |
| `SCHEDULE_EXACT_ALARM` | Normal | Guarantees timely alerts for prayer starts and mosque jamaat times. |

### Forbidden Permissions Enforced

The following permissions are **strictly prohibited and verified absent**:
- ❌ `android.permission.INTERNET` (Zero network access guaranteed)
- ❌ `android.permission.ACCESS_NETWORK_STATE`
- ❌ `android.permission.READ_SMS` / `android.permission.RECEIVE_SMS`
- ❌ `android.permission.ACCESS_FINE_LOCATION` / `android.permission.ACCESS_COARSE_LOCATION`
- ❌ `android.permission.CAMERA`
- ❌ `android.permission.READ_EXTERNAL_STORAGE` / `android.permission.WRITE_EXTERNAL_STORAGE`

---

## 🕌 Namaz Module & Mosque Jamaat Times

Built directly into the core engine (`com.example.core.prayer`):
- **Astronomical Solar Engine**: Calculates Fajr, Sunrise, Dhuhr, Asr (Hanafi & Shafi madhabs), Maghrib, and Isha offline based on astronomical formulas calibrated to Karachi, Lahore, Islamabad, and 50+ Pakistani cities.
- **Mosque Timetable with Effective Dates**: Add local mosques with custom Jamaat timings (fixed clock time or minutes after prayer start). Timetable updates record an *effective-from* date to preserve seasonal winter/summer shifts.
- **Mosque Name Everywhere**: Every prayer display—the Prayer Screen, the Home Next-Prayer card, notifications, and Glance widgets—prominently displays the specific **Mosque Name** alongside the jamaat time.
- **Qibla Direction**: Computes great-circle bearing and distance to the Kaaba in Mecca with an interactive compass visualizer and TalkBack accessibility semantics.
- **Umm al-Qura Hijri Calendar**: Native Islamic date formatting with a $-2 \dots +2$ day adjustment slider to match moon sighting in Pakistan.

> **Religious Disclaimer:** Start times are calculated astronomical estimates using standard Pakistani conventions (University of Islamic Sciences, Karachi). Individual mosques maintain their own timetables; adjust minutes in Prayer Settings or record your mosque's explicit jamaat schedule.

---

## 💼 Core Finance & Accounting Architecture

1. **Exact Paisa Arithmetic**:
   All monetary amounts are stored as 64-bit integer Paisa (`Long`, where Rs 1.00 = 100 Paisa). Float and Double types are strictly forbidden in accounting logic, eliminating IEEE-754 precision errors.
2. **Pakistani Number Formatting**:
   Values format in the traditional South Asian grouping (`12,34,567.50`) with configurable `₨` symbol placement (`₨ 1,500` vs `Rs. 1,500` vs `1,500 PKR`).
3. **Double-Entry Balance Invariants**:
   Every transfer or cash settlement runs inside atomic Room database transactions (`db.withTransaction`). Account balances equal opening balances plus inflows minus outflows.
4. **Karz (Debts & Loans) System**:
   - Distinct separation between **Cash Debts** (affecting account ledger balances) and **Reference/Item Debts** (gold, equipment, items that do NOT affect cash balances).
   - Partial repayments, scheduled installment plans, and customizable WhatsApp reminder templates.
5. **Kameti (BC / ROSCA Circles)**:
   Track monthly committee contributions, assigned payout months, and member payment statuses.
6. **What I Need (Shopping Wishlist)**:
   Priority-ranked wishlist items with target prices. One-tap "Buy" dialog atomically converts a need into an expense while recording fulfillment.
7. **Zakat Calculator**:
   Calculates Nisab thresholds based on silver (52.5 tola / 612.36g) and gold (7.5 tola / 87.48g) rates, provides optional Karz receivable/payable checklists, enforces Hawl (one full lunar year) verification, and provides clear scholar advisory disclaimers.

---

## 📲 Home Screen Widgets (Jetpack Glance)

Five responsive Glance home-screen widgets:
1. **Next Namaz Widget**: Displays the upcoming prayer, start time, and primary mosque jamaat time.
2. **Today's Namaz Widget**: Shows the complete daily timetable with current prayer highlight.
3. **What I Need Widget**: Displays top open shopping wishlist items with expected prices.
4. **Dues This Week Widget**: Lists upcoming debts, bills, and kameti installments with urgency badges.
5. **Quick Add Widget**: One-tap shortcuts to record Expense, Income, or Karz.

*Privacy controls in Settings allow masking all financial amounts (`₨ ••••`) on widgets by default.*

---

## 📥 Bank Message Parser (100% Offline Import)

Users can import alerts from Easypaisa, JazzCash, SadaPay, NayaPay, Meezan Bank, HBL, Alfalah, and other banks without granting dangerous SMS permissions:
- **Zero Permissions**: Operates via clipboard paste or standard Android system share (`ACTION_SEND text/plain`).
- **Heuristic Extraction**: Pure-Kotlin regex parser extracts amount (paisa), direction (debit vs credit), merchant/recipient guess, card/account last-4, and timestamp with per-field confidence badges (`FOUND`, `GUESSED`, `UNKNOWN`).
- **Deduplication Fingerprinting**: Generates a SHA-256 fingerprint from `(amount, direction, last4, minute, merchant)` and checks against the `import_fingerprint` table to flag duplicate imports before confirmation.

---

## 🔐 Encrypted Backup & Data Safety (`.hisaab`)

- **Container Specification**: Native encrypted container with `HSBK` magic header, schema versioning, PBKDF2 (310,000 iterations of HMAC-SHA256), and AES-256-GCM authenticated encryption.
- **ZIP Payload**: Securely packages database records (`data.json`), metadata manifest with SHA-256 checksum (`manifest.json`), and receipts directory (`receipts/`).
- **Self-Verification**: Backups automatically verify decryption and hash matching before reporting success to the user.
- **Database Self-Check & Repair**: One-tap diagnostics audit balances, orphaned records, and invalid rules, offering preview-and-confirm non-destructive repairs.
- **CSV Export Safety**: Exports with UTF-8 BOM (compatible with Urdu in Microsoft Excel) and sanitizes formula-injection characters (`=`, `+`, `-`, `@`, `\t`, `\r`).

---

## 🛠️ Building & Verification

### Prerequisites
- JDK 17 or JDK 21 (Temurin recommended)
- Android SDK 35 (`compileSdk = 35`, `minSdk = 26`)

### Commands

```bash
# Compile and assemble debug APK
gradle :app:assembleDebug

# Run all 109 local JVM unit tests (Robolectric + Accounting + Prayer Engine)
gradle :app:testDebugUnitTest

# Verify zero forbidden permissions in the merged manifest
gradle :app:verifyManifestPermissions --no-configuration-cache
```

---

## 🏛️ Application ID & Technical Identity

- **Application ID:** `com.aistudio.hisaab.mkvxtb`
- **Package Namespace:** `com.example`
- **Database Schema:** Room Version 6 (`app/schemas/com.example.data.database.HisaabDatabase/6.json`)

---

*Hisaab Do Bhai is licensed under Apache 2.0. Designed for privacy, precision, and peace of mind.*
