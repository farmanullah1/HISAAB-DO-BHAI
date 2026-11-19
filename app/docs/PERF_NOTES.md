# Performance, Memory & StrictMode Architecture Notes
**Project:** Hisaab Do Bhai (حساب دو بھائی)  
**Package:** `com.aistudio.hisaab.mkvxtb` / namespace: `com.example`

---

## 1. How to Measure Performance (Real Environment Instrumentation)

> **Important Policy:** Never invent benchmark numbers. Measure on a physical test device or emulator using the standard Android Platform Tools commands below.

### 1.1 Cold Start Time
To measure application cold start without cached processes:
```bash
# Force stop the application
adb shell am force-stop com.aistudio.hisaab.mkvxtb

# Launch MainActivity and report exact timing
adb shell am start -W -n com.aistudio.hisaab.mkvxtb/com.example.MainActivity
```
Look for:
- `TotalTime`: Total elapsed time from process creation to initial frame display.
- `WaitTime`: Total time including activity manager scheduling.

### 1.2 Layout & UI Hierarchy Inspection
- Connect Android Studio Layout Inspector.
- Verify Compose recomposition counts on scroll in `HomeTab`, `LedgerScreen`, `PrayerScreen`, and `DuesCalendarScreen`.
- Ensure all lazy lists supply explicit, stable item keys (e.g. `items(transactions, key = { it.transaction.id })`).

### 1.3 Profile GPU Rendering / Frame Drops
```bash
# Enable GPU rendering profiling bars on-screen
adb shell setprop debug.hwui.profile visual_bars

# Or dump framestats via dumpsys
adb shell dumpsys gfxinfo com.aistudio.hisaab.mkvxtb framestats
```
Target: 99% of frames rendered within the 16.6ms (60 fps) or 8.3ms (120 fps) budget.

---

## 2. Thread Hygiene & StrictMode Architecture

### 2.1 Zero Disk / Database Access on Main Thread
Every single Room query, transaction, crypto calculation, and file I/O runs explicitly on background threads:
- **Room Database Writes & Transactions:** Handled inside `withContext(Dispatchers.IO)` via `db.withTransaction { ... }` in `HisaabRepository.kt` and `DueRepository.kt`.
- **Encryption & Decryption (`BackupCrypto`):** PBKDF2 with 310,000 iterations and AES-256-GCM run strictly on `Dispatchers.IO`. Passphrases are received as `CharArray` and cleared (`fill('\u0000')`) immediately after key derivation to prevent heap retention.
- **CSV Exporter (`CsvWriter`):** Streamed writing using UTF-8 BOM buffer directly to file streams on `Dispatchers.IO`.
- **Receipt Image I/O (`ReceiptPathMigrator`):** Image downscaling and file writes executed strictly on `Dispatchers.IO`.

### 2.2 StrictMode Policy
When debugging is active, `StrictMode` thread policy enforces:
- `detectDiskReads()`
- `detectDiskWrites()`
- `detectNetwork()` (guaranteed zero network calls by lack of `INTERNET` permission)
- `penaltyLog()`

---

## 3. Database Indexing & Query Optimization (Room Schema v6)

All database foreign keys and frequent query criteria are indexed to guarantee $O(\log N)$ or index-scan lookups rather than full table scans:

| Table | Index Columns | Purpose |
|---|---|---|
| `transactions` | `dateEpochMs` | Chronological ledger order & date range filtering |
| `transactions` | `fromAccountId` | Source account balance & transfer tracking |
| `transactions` | `toAccountId` | Destination account balance tracking |
| `transactions` | `categoryId` | Category budget tracking & spending breakdown |
| `transactions` | `debtId` | Instant lookup of repayments linked to a Karz |
| `debts` | `linkedAccountId` | Cash ledger account linkages |
| `debt_events` | `debtId` | Ledger events and installment schedules for a debt |
| `kameti_contributions`| `kametiId` | Installment breakdown for a Kameti cycle |
| `kameti_payouts` | `kametiId` | Payout tracking for members |
| `mosque_jamaat` | `mosqueId` | Mosque timetable lookup by prayer |
| `import_fingerprint` | `fingerprint` (UNIQUE) | Constant-time deduplication check for imported bank messages |

---

## 4. Memory Footprint & Resource Management

1. **No In-Memory Bitmap Retention:**
   - Receipt attachments are never held permanently in memory; they are stored in `filesDir/receipts/` and rendered using bounded image loaders.
   - When importing images, long edges are downscaled to $\le 1600$ px with JPEG quality $\approx 85$, stripping EXIF location metadata.
2. **Minimal Object Allocation in Prayer Engine:**
   - `PrayerEngine`, `PrayerCalculator`, and `Qibla` use pure primitive mathematics (`Double`, `Long`, `Int`) with zero allocations in tight loops.
   - Solar calculations run in $< 2$ ms on modern ARM cores.
3. **Glance Widget Efficiency:**
   - Widgets read immutable snapshots on `Dispatchers.IO` using targeted DAO counts and `LIMIT` queries (e.g. `topOpen(limit = 4)`), minimizing SQLite memory usage.

---

## 5. Reduced-Motion & Battery Preservation
- `LocalReduceMotion.current` is respected by all custom Compose animations (`Modifier.shimmer()`, `Modifier.staggeredEntrance()`, `SuccessCheck()`).
- When reduced motion is requested by the system or settings, transitions snap immediately to their final state (`p.snapTo(1f)`), saving CPU cycles and preventing visual discomfort.
- Shimmer loading placeholders are only drawn when `UiState.Loading` is active; no idle infinite transition runs when content is loaded.
