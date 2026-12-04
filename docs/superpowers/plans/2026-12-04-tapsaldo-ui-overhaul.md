# TapSaldo UI Overhaul Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Overhaul the entire TapSaldo Android UI to match the redesigned Figma specification (`ttzphnxWXVociPVsp9C3vW`), adding Dark & Light Mode with an in-app toggle, 3 card design variants, Card Pocket Home, vertical Card Details sheet, Statements & Ringkasan Bulan, Block Color tagging & filtering, and progress-aware Scan + Card Verification.

**Architecture:** In-place layered migration (Approach A): (1) Room v1→v2 schema migration + theme preference persistence + pure Kotlin analytics/filtering helpers, (2) dynamic dual-theme `TapSaldoTheme` tokens + `CardVisual` (horizontal & vertical across Default/Pastel/Glow) + `TransactionRow` with left-edge Block Color ribbon, (3) refactored `HomeScreen` + modal sheet stack (`CardDetailsSheet`, `CardVariantPicker`, `RemoveCardConfirmSheet`, `StatementsSheet`, `StatementMonthDetailSheet`, `EditTransactionSheet`, `EditCardLabelSheet`) + `ScanNfcScreen` & `CardVerification`, wired cleanly through `TapSaldoViewModel` and `MainActivity`.

**Tech Stack:** Kotlin, Jetpack Compose (Material 3), Navigation Compose, Room (`ksp`), Coroutines / StateFlow, JUnit 4 + `kotlinx-coroutines-test`.

**Spec:** `docs/superpowers/specs/2026-12-04-tapsaldo-ui-overhaul-design.md`

## Global Constraints

- **Offline-first & Local-only:** All state persists in Room (`tapsaldo_emoney.db`) and `SharedPreferences` (`tapsaldo_prefs`); zero network calls.
- **No Destructive Room Migration:** `TapSaldoDatabase` must migrate v1 → v2 via `MIGRATION_1_2` preserving all existing cards and transactions.
- **NFC Reader Mode Safety:** `TapSaldoUiState.isModalSheetOpen` must remain `true` continuously across any modal sheet or nested sheet transition so `MainActivity` keeps NFC Reader Mode paused until all sheets close.
- **No Dead Screens:** Legacy `CardDetailsScreen` (`ROUTE_DETAILS` / `details/{uid}`) is removed from `NavHost` and replaced by `CardDetailsSheet`.
- **NFC & APDU Untouched:** `nfc/*` APDU parsers and `EmoneyReaderManager` remain functionally unchanged.
- **Unit Test Stack:** JVM unit tests use `junit` and `kotlinx.coroutines.test` (no Robolectric).

## Review Focus

1. **Empty / Zero-Transaction States:** Active card has 0 transactions (6-bar chart all baseline, `Last Top-up` shows `—`, `Today's Spend` shows `Rp 0`, `Statements` shows empty state) and 0 saved cards on Home (empty state with `Scan NFC` CTA + accessible Theme Toggle).
2. **Block Color Filter Empty Match & Reset:** Selecting a `blockColorHex` filter in Home or Ringkasan Bulan that matches 0 transactions shows a clear empty-filter message with a `Reset Filter` action rather than a blank screen.
3. **Sheet-to-Sheet Back Navigation & NFC Guard:** Pressing system Back inside `CardVariantPicker`, `RemoveCardConfirmSheet`, `StatementMonthDetailSheet`, or `EditTransactionSheet` pops one level back to its parent sheet and never lets `isModalSheetOpen` flicker to `false`.
4. **Deleting Active Card:** Confirming `Remove Card` on the active card deletes it in Room, promotes the next card (existing `deleteCardAndPromoteActive`), closes `RemoveCardConfirmSheet` + `CardDetailsSheet`, and resets Home pager index safely within bounds.
5. **Existing v1 Data Compatibility:** Legacy rows migrated with `cardVariant = 'DEFAULT'` and `blockColorHex = NULL` render cleanly in both Dark and Light Mode without crashes or ribbon artifacts.

---

### Task 1: Room Schema v2, Theme Preferences, and Analytics Helpers

**Files:**
- Modify: `app/src/main/java/com/example/e_money_reader/data/local/CardModels.kt`
- Modify: `app/src/main/java/com/example/e_money_reader/data/local/TapSaldoDao.kt`
- Modify: `app/src/main/java/com/example/e_money_reader/data/local/TapSaldoDatabase.kt`
- Modify: `app/src/main/java/com/example/e_money_reader/data/repository/CardRepository.kt`
- Create: `app/src/main/java/com/example/e_money_reader/data/local/ThemePreferences.kt`
- Create: `app/src/main/java/com/example/e_money_reader/ui/model/TapSaldoAnalytics.kt`
- Test: `app/src/test/java/com/example/e_money_reader/ui/model/TapSaldoAnalyticsTest.kt`

**Interfaces:**
- Produces:
  - `enum class CardVariant(val displayName: String, val subtitle: String) { DEFAULT(...), PASTEL(...), GLOW(...) }`
  - `TransactionCategory.PARKING`
  - `CardEntity.cardVariant: CardVariant`, `TransactionEntity.blockColorHex: String?`
  - `TapSaldoDatabase.MIGRATION_1_2`
  - `CardRepository.updateCardVariant(uid: String, variant: CardVariant)`
  - `CardRepository.updateTransactionDetails(id: Long, customTitle: String?, category: TransactionCategory, blockColorHex: String?)`
  - `ThemePreferences(context: Context)` with `fun isDarkTheme(): Boolean`, `fun setDarkTheme(isDark: Boolean)`
  - `TapSaldoAnalytics`:
    - `fun computeSixDayActivity(transactions: List<TransactionEntity>, nowMillis: Long): List<Float>` (returns 6 normalized `0f..1f` values, oldest → today)
    - `fun findLastTopUp(transactions: List<TransactionEntity>): TransactionEntity?`
    - `fun computeTodaySpend(transactions: List<TransactionEntity>, nowMillis: Long): TodaySpendSummary`
    - `fun groupTransactionsByMonth(transactions: List<TransactionEntity>): List<StatementMonthSummary>`
    - `fun computeMonthDetail(transactions: List<TransactionEntity>, year: Int, month: Int, selectedBlockColorHex: String?): MonthDetailSummary`
    - `fun filterTransactionsByColor(transactions: List<TransactionEntity>, blockColorHex: String?): List<TransactionEntity>`

- [ ] **Step 1: Write the failing unit tests in `TapSaldoAnalyticsTest.kt`**

Test `computeSixDayActivity` (empty list returns 6 zeros; transactions across days normalize relative to max), `findLastTopUp`, `computeTodaySpend`, `groupTransactionsByMonth` (descending by year & month), `computeMonthDetail` (totalSpend, totalTopUp, netDifference, topUpCount, filtered by `blockColorHex`), and `CardEntity` / `TransactionEntity` defaults (`CardVariant.DEFAULT`, `blockColorHex = null`).

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.example.e_money_reader.ui.model.TapSaldoAnalyticsTest"`
Expected: FAIL (unresolved references for `TapSaldoAnalytics`, `CardVariant`, etc.)

- [ ] **Step 3: Update `CardModels.kt`, `TapSaldoDao.kt`, `TapSaldoDatabase.kt`, `CardRepository.kt`, and create `ThemePreferences.kt` & `TapSaldoAnalytics.kt`**

- Add `CardVariant` enum and `TransactionCategory.PARKING` in `CardModels.kt`; add `cardVariant` to `CardEntity` and `blockColorHex` to `TransactionEntity` with `TapSaldoConverters` methods.
- Bump `TapSaldoDatabase` to `version = 2`, define `MIGRATION_1_2` (`ALTER TABLE cards ADD COLUMN cardVariant TEXT NOT NULL DEFAULT 'DEFAULT'` and `ALTER TABLE transactions ADD COLUMN blockColorHex TEXT`), and register `.addMigrations(MIGRATION_1_2)`.
- Add `updateCardVariant` and `blockColorHex` parameter on `updateTransactionDetails` in `TapSaldoDao` & `CardRepository`.
- Implement `ThemePreferences` backed by `SharedPreferences("tapsaldo_prefs", Context.MODE_PRIVATE)`.
- Implement pure Kotlin functions in `TapSaldoAnalytics.kt`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `.\gradlew.bat testDebugUnitTest`
Expected: PASS (all new and existing unit tests pass).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/e_money_reader/data/ app/src/main/java/com/example/e_money_reader/ui/model/ app/src/test/java/com/example/e_money_reader/ui/model/
git commit -m "feat(data): add CardVariant, blockColorHex, PARKING category, Room v2 migration, and analytics helpers"
```

---

### Task 2: TapSaldoViewModel Modal Sheet Stack, Theme Toggle, and Block Color Filter State

**Files:**
- Modify: `app/src/main/java/com/example/e_money_reader/ui/TapSaldoViewModel.kt`
- Test: `app/src/test/java/com/example/e_money_reader/ui/TapSaldoViewModelTest.kt`

**Interfaces:**
- Consumes: `CardVariant`, `ThemePreferences`, `CardRepository` methods from Task 1.
- Produces:
  - `sealed interface ActiveModalSheet` (`CardDetails(uid)`, `CardVariantPicker(uid)`, `RemoveCardConfirm(uid)`, `EditCardLabel(uid)`, `Statements(uid)`, `StatementMonthDetail(uid, year, month)`, `EditTransaction(transaction, returnToSheet)`)
  - `TapSaldoUiState.isDarkTheme: Boolean`
  - `TapSaldoUiState.sheetStack: List<ActiveModalSheet>` (and `isModalSheetOpen` computed as `sheetStack.isNotEmpty()`)
  - `TapSaldoUiState.homeBlockColorFilter: String?`
  - `TapSaldoUiState.monthBlockColorFilter: String?`
  - ViewModel methods: `toggleTheme()`, `pushSheet(sheet)`, `popSheet()`, `clearSheets()`, `updateCardVariant(uid, variant)`, `updateTransaction(id, customTitle, category, blockColorHex)`, `setHomeBlockColorFilter(hex?)`, `setMonthBlockColorFilter(hex?)`

- [ ] **Step 1: Write failing tests in `TapSaldoViewModelTest.kt`**

Assert:
- `pushSheet(CardDetails)` -> `pushSheet(CardVariantPicker)` -> `popSheet()` keeps `isModalSheetOpen == true` continuously and returns to `CardDetails`.
- `toggleTheme()` flips `isDarkTheme` and persists via `ThemePreferences` (or fake theme store).
- `setHomeBlockColorFilter("#9188F2")` updates `homeBlockColorFilter`; passing `null` resets it.

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat testDebugUnitTest --tests "com.example.e_money_reader.ui.TapSaldoViewModelTest"`
Expected: FAIL

- [ ] **Step 3: Implement `ActiveModalSheet` stack, theme toggle, variant & block color mutations in `TapSaldoViewModel.kt`**

Keep `TapSaldoViewModel.Factory(context)` backward-compatible while injecting `ThemePreferences(context)` (and optional constructor defaults for unit testing).

- [ ] **Step 4: Run tests to verify they pass**

Run: `.\gradlew.bat testDebugUnitTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/e_money_reader/ui/TapSaldoViewModel.kt app/src/test/java/com/example/e_money_reader/ui/TapSaldoViewModelTest.kt
git commit -m "feat(vm): add modal sheet stack, theme toggle, card variant, and color filter state"
```

---

### Task 3: Dual Theme Tokens (`TapSaldoTheme`), `CardVisual` (3 Variants, Horizontal & Vertical), and `TransactionRow`

**Files:**
- Modify: `app/src/main/java/com/example/e_money_reader/ui/theme/TapSaldoTheme.kt`
- Modify: `app/src/main/java/com/example/e_money_reader/ui/components/CardVisual.kt`
- Modify: `app/src/main/java/com/example/e_money_reader/ui/components/TransactionRow.kt`
- Create: `app/src/main/java/com/example/e_money_reader/ui/components/ActivityBarChart.kt`
- Create: `app/src/main/java/com/example/e_money_reader/ui/components/BlockColorFilterCard.kt`

**Interfaces:**
- Consumes: `CardVariant`, `CardIssuer`, `TransactionCategory`, `TransactionEntity`
- Produces:
  - `TapColors` (`bgPrimary`, `bgSurface`, `bgElevated`, `borderSubtle`, `textPrimary`, `textSecondary`, `textMuted`, `accentGreen`, `accentGreenBg`, `accentLavender`, `accentLavenderBg`, `accentRed`, `accentRedBg`, `primaryButtonBg`, `primaryButtonText`, `isDark`) via `LocalTapColors` and `TapSaldoTheme(darkTheme: Boolean, content: @Composable () -> Unit)`
  - `BlockColorSwatches: List<Pair<String, String>>` (7 exact hex colors from Figma + display names)
  - `CardVisual(card: CardEntity, orientation: CardOrientation, modifier: Modifier)` (`HORIZONTAL`, `VERTICAL`, `MINI`) supporting `DEFAULT`, `PASTEL`, `GLOW`
  - `TransactionRow(transaction: TransactionEntity, showDivider: Boolean, onClick: () -> Unit)` with left-edge bookmark ribbon flag when `transaction.blockColorHex != null` and `PARKING` (`P`) icon support
  - `ActivityBarChart(bars: List<Float>, modifier: Modifier)` (6 vertical rounded bars, last bar green)
  - `BlockColorFilterCard(selectedColorHex: String?, onSelectColor: (String?) -> Unit, modifier: Modifier)` (`Block Color` / `Filter transaksi` + `All ⌄` dropdown pill)

- [ ] **Step 1: Update `TapSaldoTheme.kt` with `TapColors` Dark & Light palettes and `BlockColorSwatches`**
- [ ] **Step 2: Rebuild `CardVisual.kt` with `CardOrientation` (`HORIZONTAL`, `VERTICAL`, `MINI`) and 3 variants (`DEFAULT`, `PASTEL`, `GLOW`) matching Figma**
- [ ] **Step 3: Update `TransactionRow.kt` with left-edge bookmark ribbon flag (`Canvas`/`Path`) and `PARKING` icon**
- [ ] **Step 4: Create `ActivityBarChart.kt` and `BlockColorFilterCard.kt`**
- [ ] **Step 5: Verify compilation**

Run: `.\gradlew.bat assembleDebug`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/e_money_reader/ui/theme/ app/src/main/java/com/example/e_money_reader/ui/components/
git commit -m "feat(ui): implement dual Dark/Light theme, 3 card variants, ribbon TransactionRow, chart, and color filter"
```

---

### Task 4: Card Pocket `HomeScreen` with Theme Toggle & Empty State

**Files:**
- Modify: `app/src/main/java/com/example/e_money_reader/ui/screens/HomeScreen.kt`

**Interfaces:**
- Consumes: `TapSaldoUiState`, `LocalTapColors`, `CardVisual(VERTICAL)`, `ActivityBarChart`, `BlockColorFilterCard`, `TransactionRow`, `TapSaldoAnalytics`
- Produces:
  - `HomeScreen(uiState: TapSaldoUiState, onOpenCardDetails: (CardEntity) -> Unit, onOpenStatements: (CardEntity) -> Unit, onEditLabel: (CardEntity) -> Unit, onScanNfc: () -> Unit, onEditTransaction: (TransactionEntity) -> Unit, onSelectBlockColorFilter: (String?) -> Unit, onToggleTheme: () -> Unit)`

- [ ] **Step 1: Rebuild `HomeScreen.kt` matching Figma `Home (Card Pocket)` & `Home (Light)`**
  - Top pager indicator pills + `HorizontalPager` of vertical cards tucked into the elevated Balance Card.
  - Balance Card: `Rp ...`, `Card Balance`, `View` pill, `ActivityBarChart`, `Last Top-up`, `Today's Spend`, side-by-side `Edit Label` and `Scan NFC` buttons.
  - `Statements` entry card (`Monthly reports >`).
  - `BlockColorFilterCard` (`All ⌄`).
  - Daily grouped transactions (`Today`, `Yesterday`, `dd MMM`) with daily net total and empty-filter state (`Reset Filter` button if filtered list is empty).
  - Footer circular Theme Toggle button (Sun in Dark Mode, Moon in Light Mode).
  - Empty state when `cards.isEmpty()` with `Scan NFC` CTA + Theme Toggle.

- [ ] **Step 2: Verify compilation**

Run: `.\gradlew.bat assembleDebug`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/example/e_money_reader/ui/screens/HomeScreen.kt
git commit -m "feat(ui): redesign HomeScreen to Card Pocket layout with dual theme toggle and color filter"
```

---

### Task 5: Modal Bottom Sheets (`CardDetailsSheet`, `CardVariantPicker`, `RemoveCardConfirmSheet`, `StatementsSheet`, `StatementMonthDetailSheet`, `EditSheets`)

**Files:**
- Create: `app/src/main/java/com/example/e_money_reader/ui/components/CardDetailsSheet.kt`
- Create: `app/src/main/java/com/example/e_money_reader/ui/components/StatementsSheets.kt`
- Modify: `app/src/main/java/com/example/e_money_reader/ui/components/EditSheets.kt`
- Delete: `app/src/main/java/com/example/e_money_reader/ui/screens/CardDetailsScreen.kt`

**Interfaces:**
- Consumes: `ActiveModalSheet`, `LocalTapColors`, `CardVisual`, `ActivityBarChart`, `BlockColorFilterCard`, `TransactionRow`, `TapSaldoAnalytics`
- Produces:
  - `CardDetailsSheet(...)`, `CardVariantPickerSheet(...)`, `RemoveCardConfirmSheet(...)`
  - `StatementsSheet(...)`, `StatementMonthDetailSheet(...)` ("Ringkasan Bulan" with month switcher dropdown, summary card, `BlockColorFilterCard`, daily grouped transactions)
  - Updated `EditCardLabelSheet(...)` and `EditTransactionSheet(...)` (with `?` help dialog, `Parking` category chip, 7-swatch `Block Color` picker, `Save Changes` & `Discard Changes` buttons)

- [ ] **Step 1: Create `CardDetailsSheet.kt` (CardDetails + VariantPicker + RemoveCardConfirm)**
  - Vertical card, `Custom` & `Delete` circular buttons, `Set as Active Card` button, `Card Label` (edit), `Card Number` (copy to clipboard with toast/feedback), `Offline Stored Value` (`Saved` badge), `Issuer Network` (`13.56 MHz`).
- [ ] **Step 2: Create `StatementsSheets.kt` (`StatementsSheet` + `StatementMonthDetailSheet`)**
  - Year-grouped month list; tapping a month pushes `StatementMonthDetail`; in `Ringkasan Bulan`, month dropdown pill switches month, summary card shows `Total Pengeluaran`, tx count badge, 6-bar chart, `Total Top-up`, `Selisih Bulan Ini`, `BlockColorFilterCard`, and clickable daily transaction rows.
- [ ] **Step 3: Update `EditSheets.kt` for Light/Dark `LocalTapColors`, `?` help dialog, `PARKING` chip, and 7-swatch `Block Color` picker**
- [ ] **Step 4: Delete legacy `CardDetailsScreen.kt`**
- [ ] **Step 5: Verify compilation (note: `MainActivity.kt` references to `CardDetailsScreen` will be updated in Task 6)**

---

### Task 6: `ScanNfcScreen` + `CardVerification` and `MainActivity` Wiring

**Files:**
- Modify: `app/src/main/java/com/example/e_money_reader/ui/screens/ScanNfcScreen.kt`
- Modify: `app/src/main/java/com/example/e_money_reader/MainActivity.kt`

**Interfaces:**
- Consumes: `TapSaldoViewModel`, `ActiveModalSheet`, `TapSaldoTheme(darkTheme = uiState.isDarkTheme)`, `HomeScreen`, all sheets from Task 5.
- Produces:
  - Redesigned `ScanNfcScreen` (Waiting/Scanning state with radial glow, `Antenna Active · 13.56 MHz` progress card, `Cancel`, NFC status warning, Debug Simulator; Verification `Card Detected` state with checkmark gradient ring, `Read successfully`, masked number + balance pill, horizontal `CardVisual`, `Confirm & Set as Active` & `Done (Keep Current Active)`, plus Error state).
  - Updated `MainActivity` with dynamic `enableEdgeToEdge` dark/light system bar styling, `NavHost` with only `ROUTE_HOME` and `ROUTE_SCAN`, and unified `ActiveModalSheet` host rendering the top of `uiState.sheetStack` with `BackHandler` popping one sheet level.

- [ ] **Step 1: Update `ScanNfcScreen.kt` to match Figma `Scan NFC Card` & `Card Verification` (Dark & Light)**
- [ ] **Step 2: Update `MainActivity.kt` to wire `TapSaldoTheme(uiState.isDarkTheme)`, dynamic system bars, `sheetStack` modal host, and remove `ROUTE_DETAILS`**
- [ ] **Step 3: Run full unit test suite and debug build**

Run: `.\gradlew.bat testDebugUnitTest assembleDebug`
Expected: `BUILD SUCCESSFUL` with all unit tests passing.

- [ ] **Step 4: Commit**

```bash
git add -A
git commit -m "feat(ui): complete TapSaldo Figma UI overhaul across Scan, Verification, Home, Details, and Statements"
```
