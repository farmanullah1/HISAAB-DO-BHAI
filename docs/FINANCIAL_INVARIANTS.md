# Financial Invariants & Accounting Guarantees

This document specifies the accounting rules, atomic write boundaries, idempotency guards, and export/receipt invariants enforced in **Hisaab Do Bhai (حساب دو بھائی)** as of Phase 2.

---

## 1. Integer-Paisa Representation (`Long` Only)

All monetary amounts across entities, calculators, repositories, and exports are represented strictly in integer **paisa** (`1 PKR = 100 paisa`):

- **Core Parser & Checked Arithmetic (`app/src/main/java/com/example/core/money/Money.kt`):**
  - `PAISA_PER_RUPEE = 100L`, `MAX_PAISA = 99_999_999_999_999L`.
  - Normalizes Arabic-Indic and Urdu digits via `Money.normalizeDigits()` and rejects negative inputs, `> 2` fractional digits, malformed strings, and overflow.
  - Exposes `addExact` and `subtractExact` backed by `Math.addExact` / `Math.subtractExact`.
- **UI / Keypad Wrapper (`app/src/main/java/com/example/domain/Money.kt`):**
  - Delegates digit normalization, paisa scaling, addition, and multiplication to `com.example.core.money.Money` while enforcing a `999_999_999_99L` keypad entry cap and `"Rs. #,##0.00"` formatting.
- **PKR Lakh/Crore Formatting (`app/src/main/java/com/example/core/money/PkrFormatter.kt`):**
  - Formats integer paisa cleanly using South Asian `2,2,3` grouping without converting to `Float` or `Double`.
- **Remainder-Exact Splitting (`app/src/main/java/com/example/core/money/InstallmentSplitter.kt`):**
  - `split(principalPaisa, count)` assigns `base + 1` paisa to the first `(principalPaisa % count)` installments so the sum of installments equals `principalPaisa` bit-for-bit.
- **Zakat Half-Up Integer Math (`app/src/main/java/com/example/core/zakat/NisabCalculator.kt`):**
  - `nisabThresholdPaisa(weightMg, ratePerGramPaisa)` computes `(Math.multiplyExact(weightMg, ratePerGramPaisa) + 500L) / 1000L`.
  - `zakatPayablePaisa(eligibleWealthPaisa)` computes `(eligibleWealthPaisa + 20L) / 40L` (2.5% half-up).

---

## 2. Ledger Balance Equation & Double-Entry Transfers

### Account Balance Formula (`HisaabDao.kt`)
For every account `a` and non-voided transactions (`voidedAtEpochMs IS NULL`):

`balance(a) = openingBalancePaisa(a) + SUM(inflows(a)) - SUM(outflows(a))`

Where:
- **Inflows (`toAccountId = a.id`):** `INCOME`, `DEBT_BORROWED`, `DEBT_REPAYMENT_IN`, and `TRANSFER` credit legs.
- **Outflows (`fromAccountId = a.id`):** `EXPENSE`, `DEBT_LENT`, `DEBT_REPAYMENT_OUT`, and `TRANSFER` debit legs.

`HisaabDao.getTotalBalanceFlow()` evaluates the same signed sum across all accounts with `isArchived = 0`, explicitly accounting for `TRANSFER` legs crossing between active and archived accounts so active total balance conservation always equals the sum of active account balances.

### Paired Transfer Lifecycle (`HisaabRepository.kt`)
- `recordTransfer()` writes **two** paired `TransactionEntity` rows inside `db.withTransaction {}` sharing a single UUID `transferId`:
  1. Debit leg (`fromAccountId = source`, `toAccountId = null`).
  2. Credit leg (`fromAccountId = null`, `toAccountId = destination`).
- `transactionsWithDetails` coalesces active paired `TRANSFER` legs sharing a `transferId` into **one** logical `TransactionItem` containing both `fromAccountName` and `toAccountName` for ledger display, insights, and exports.
- `getTransactionById()`, `updateTransaction()`, `deleteTransactionGroup()`, `batchDeleteTransactions()`, `restoreTransactions()`, and `batchAddTagToTransactions()` operate on the entire `transferId` pair atomically. Converting a `TRANSFER` to `EXPENSE`/`INCOME` via `updateTransaction()` removes the counterpart leg inside the same database transaction.

---

## 3. Karz (Debt), Item Loans, Installments & Net Worth

- **Item/Service Isolation (`DebtKind.ITEM_SERVICE`):** Item or service Karz entries NEVER mutate wallet balances (`effectiveRecordCash = recordCashMovement && kind == DebtKind.MONEY` in `createDebt`).
- **Outstanding Principal Formula:**
  `outstandingPaisa = max(0L, originalPrincipalPaisa + ADDITIONAL_ADVANCE - REPAYMENT + ADJUSTMENT)`
- **`PARTIALLY_PAID` Inclusion:** All downstream engines — `DueRepository`, `NetWorthCalculator`, `SmartAlertEngine`, and `KarzScreen` — treat both `DebtStatus.ACTIVE` and `DebtStatus.PARTIALLY_PAID` as open obligations and evaluate exact `outstandingPaisa` rather than `originalPrincipalPaisa`.
- **Safe Debt Deletion (`HisaabRepository.deleteDebt`):** Because `karz_installment.debtId` carries `ON DELETE RESTRICT`, deletion atomically unlinks `transactions.debtId` (`unlinkTransactionsFromDebt`), clears installments (`clearInstallmentsForDebt`), removes `debt_events`, and deletes the `DebtEntity` inside `db.withTransaction {}`.

---

## 4. Transactional Atomicity & Idempotency Guards

All multi-table financial mutations in `HisaabRepository` execute inside Room's `db.withTransaction {}` with in-transaction preconditions and replay guards:

| Flow | Transactional Writes | Idempotency / Guardrail |
|---|---|---|
| `confirmRecurringPayment` | `TransactionEntity` + `RecurringOccurrenceEntity` + `RecurringRuleEntity` | Returns existing `transactionId` if already `CONFIRMED`; rejects `SKIPPED` |
| `skipRecurringPayment` | `RecurringOccurrenceEntity` + `RecurringRuleEntity` | No-ops unless status is `PENDING` |
| `importBankTransaction` | `TransactionEntity` + `ImportFingerprintEntity` | Returns existing `txId` if `fingerprint` already exists inside transaction |
| `splitDebtIntoInstallments` | `KarzInstallmentEntity` batch + `AuditLogEntity` | Rejects if `getInstallmentsCountForDebt(debtId) > 0` or `outstandingPaisa <= 0` |
| `recordKarzInstallmentPayment` | `KarzInstallmentEntity` + `recordDebtRepayment` + `AuditLogEntity` | Rejects `PAID` status and payments `> remaining` |
| `claimKametiPayout` | `TransactionEntity` + `KametiPayoutEntity` + `AuditLogEntity` | Rejects if payout status is already `RECEIVED` |
| `recordKametiContribution` | `TransactionEntity` + `KametiContributionEntity` + `AuditLogEntity` | Rejects `PAID` status and amounts `> expectedPaisa - paidPaisa` |
| `recordCharityPayment` | `TransactionEntity` + `CharityRecordEntity` | Atomic insert of both cash movement and charity record |
| `addGoalContribution` / `buyNeed` | `GoalEntryEntity`/`NeedEntity` + optional `TransactionEntity` | Atomic insert/update across jar/need and cash ledger |

---

## 5. Exports & Receipt Path Safety

- **Void Exclusion (`StatementExporter.kt`):** `filterTransactions()`, `exportCsv()`, and `exportPdf()` exclude all rows with `voidedAtEpochMs != null` from both summary KPIs and itemized rows.
- **CSV Injection & Encoding Safety (`CsvWriter.kt`):** `exportCsv()` writes a UTF-8 BOM (`\uFEFF`), formats all numeric columns via integer-paisa `CsvWriter.amount(Long)` (no floating-point division), and prefixes formula-triggering text characters (`=`, `+`, `-`, `@`, `\t`, `\r`) via `CsvWriter.safeText()`.
- **Relative Receipt Storage (`ReceiptPathMigrator.kt`):** Receipts are saved as unique relative filenames inside `filesDir/receipts/` (`HisaabRepository.saveReceiptImage`). `ReceiptPathMigrator.resolveReceiptFile()` rejects `"missing:"` sentinels and path-traversal segments (`..`).

---

## 6. Automated Verification

- `app/src/test/java/com/example/AccountingInvariantsTest.kt`
- `app/src/test/java/com/example/Phase2FinancialInvariantsTest.kt`
- `app/src/test/java/com/example/core/StatementExporterAndReceiptTest.kt`
- `app/src/test/java/com/example/MoneyTest.kt`, `core/MoneyCoreTest.kt`, `core/PkrFormatterTest.kt`, `core/InstallmentSplitterTest.kt`, `core/NisabCalculatorTest.kt`, `core/CsvWriterTest.kt`
