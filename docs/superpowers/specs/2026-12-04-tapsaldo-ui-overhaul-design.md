# TapSaldo UI Overhaul — Design Spec

**Date:** 2026-12-04  
**Figma Reference:** `TapSaldo — E-Money NFC Reader UI` (`ttzphnxWXVociPVsp9C3vW`)  
**Approach:** Approach A — In-Place Layered Migration (Data & Theme → Core Components → Screens & Sheets)

---

## 1. Intent & Why

Replace the current dark-only TapSaldo UI with the complete redesigned UI from Figma. The overhaul modernizes the visual hierarchy into a "Card Pocket" experience, introduces full **Dark & Light Mode** support with an in-app toggle, adds **3 customizable card design variants** (`Default`, `Pastel`, `Glow`), enriches transaction organization with **Block Color** tags and **Parking** category, and adds **Statements (Monthly Reports)** with per-month drill-down (**Ringkasan Bulan**), a **vertical Card Details sheet**, **Remove Card confirmation**, and a **progress-aware Scan + Card Verification** flow.

---

## 2. Goals, Non-Goals, and Anti-Goals

### Goals
- **100% visual & structural parity** with the Figma screens in both Dark Mode and Light Mode.
- **Zero regression** to existing offline-first NFC APDU parsing (`Mandiri`, `BCA Flazz`, `BNI TapCash`, `BRI Brizzi`), Room persistence, and scan mutex/lifecycle safety.
- **Persistent customization**: Selected theme (Dark/Light), per-card design variant (`Default`, `Pastel`, `Glow`), and per-transaction block color survive app restarts.
- **Real data-driven metrics**: 6-day activity chart, `Last Top-up`, `Today's Spend`, `Statements` monthly list, and `Ringkasan Bulan` summary are computed directly from Room transactions.

### Non-Goals
- Modifying NFC APDU protocol logic or adding new card issuers.
- Cloud sync, user accounts, or PDF/CSV file export for statements.
- Changing the Debug Simulator (emulator) functionality on `ScanNfcScreen` (it remains available when NFC is unavailable/for debug builds).

### Anti-Goals
- Breaking existing user data during Room upgrade (no `fallbackToDestructiveMigration`).
- Leaving duplicate/unused legacy UI packages or dead screens in the codebase.

---

## 3. Constraints

- **Offline-first & Local-only**: All state is stored in Room (`tapsaldo_emoney.db`) and `SharedPreferences`.
- **Single-Activity Jetpack Compose**: Keep `MainActivity` + `NavHost` + `TapSaldoViewModel` architecture intact.
- **NFC Reader Mode Safety**: NFC reader mode must automatically pause whenever any modal bottom sheet is open (`isModalSheetOpen`), including the new sheets (`CardDetailsSheet`, `StatementsSheet`, `StatementMonthDetailSheet`, `RemoveCardConfirmSheet`, `EditTransactionSheet`, `EditCardLabelSheet`, `CardVariantPicker`).
- **Navigation Cleanup**: Replace the legacy `CardDetailsScreen` (`ROUTE_DETAILS` / `details/{uid}`) completely with `CardDetailsSheet` so there are no dead screens in `NavHost`.

---

## 4. Approaches Considered

| Approach | Description | Trade-offs | Decision |
|---|---|---|---|
| **A. In-Place Layered Migration** | Upgrade Room & theme tokens first, rebuild shared components (`CardVisual`, `TransactionRow`, charts), then replace each screen/sheet in place. | Keeps NFC & Room layers untouched; buildable at each step; no duplicate `ui_v2` cleanup needed. | **Selected** |
| **B. Parallel `ui_v2` Package** | Build all new screens in a separate package and swap root in `MainActivity` at the end. | Avoids touching old screens mid-way, but creates temporary ViewModel/navigation duplication and large cleanup risk. | Rejected |

---

## 5. Data Model & Theme Persistence

### 5.1 Room Database Migration (v1 → v2)
- **`CardVariant` enum**: `DEFAULT` ("Default"), `PASTEL` ("Pastel"), `GLOW` ("Glow").
- **`CardEntity`**: Add `val cardVariant: CardVariant = CardVariant.DEFAULT`.
- **`TransactionCategory`**: Add `PARKING("Parking")` alongside `TRANSIT`, `TOLL`, `TOPUP`, `OTHER`.
- **`TransactionEntity`**: Add `val blockColorHex: String? = null` (stores selected 7-swatch color hex or `null` for default).
- **`TapSaldoDatabase`**: Bump `version = 2` and add `MIGRATION_1_2`:
  - `ALTER TABLE cards ADD COLUMN cardVariant TEXT NOT NULL DEFAULT 'DEFAULT'`
  - `ALTER TABLE transactions ADD COLUMN blockColorHex TEXT`
- **`TapSaldoDao` / `CardRepository` / `TapSaldoViewModel`**:
  - Add `updateCardVariant(uid: String, variant: CardVariant)`
  - Update `updateTransaction(...)` to persist `blockColorHex`.

### 5.2 Theme Preference
- Persist `isDarkTheme: Boolean` (default `true` to match current Dark default) in `SharedPreferences` (`tapsaldo_prefs`), exposed via `TapSaldoUiState.isDarkTheme` and `viewModel.toggleTheme()`.
- `MainActivity` updates `enableEdgeToEdge` system bar styles dynamically based on `isDarkTheme`.

### 5.3 Computed UI Metrics (from Room `transactionsByCard`)
- **6-Bar Tap Activity (Home)**: Count transactions per day for the last 6 days (oldest → today), normalized to bar heights; the 6th bar (today) is highlighted in accent green.
- **Last Top-up**: Most recent transaction with `amount > 0` (or `category == TOPUP`), formatted as `+Rp ...` (or `—` if none).
- **Today's Spend**: Latest spend transaction today (`amount < 0` on current calendar day) showing amount and title/timestamp, plus daily net total in the `Today` group header.
- **Statements (Monthly Reports)**: Group all transactions of the **currently selected card in the Home pager** (`selectedCard.uid`, matching the card header shown in Figma `Statements`) by `(year, month)` descending, grouped under year headers (`2026`, `2025`, ...).
- **Statement Month Detail (Ringkasan Bulan)**: For the selected `(year, month)` (and filtered by selected `blockColorHex` if a color filter is active):
  - `Total Pengeluaran`: sum of negative amounts.
  - `Total Top-up`: sum of positive amounts (`topUpCount` transactions).
  - `Selisih Bulan Ini`: `totalTopUp + totalSpend` (signed net), with category summary subtitle.
  - `6-bar activity chart`: weekly/bucketed activity within the month (or last 6 active buckets).
  - Daily grouped transactions for that month with daily net totals.

---

## 6. UI Screens & Components Specification

### 6.1 Dual Theme System (`TapSaldoTheme`)
Provide `LocalTapColors` (dark & light palettes) used across all screens and sheets:
- **Dark**: Primary bg `#0B0B0E`, Surface `#18181D`, Elevated `#222229`, Subtle border `#262630`, Primary text `#FFFFFF`, Secondary `#9CA3AF`, Accent green `#22C55E`, Accent lavender `#9188F2`, Accent red `#F87171`.
- **Light**: Primary bg `#F3F4F6` / `#F5F5F7`, Surface `#FFFFFF`, Elevated `#F3F4F6`, Subtle border `#E5E7EB`, Primary text `#111827`, Secondary `#6B7280`, Accent green `#16A34A` / `#22C55E`, Accent lavender `#6366F1` / `#9188F2`, Accent red `#DC2626`.

### 6.2 Card Visuals (`CardVisual.kt`)
Support both **Horizontal** (for Card Verification, mini previews) and **Vertical / Pocket** (for Home top card & Card Details sheet) layouts across **3 variants**:
- **Default**: Dark graphite / issuer-tinted dark gradient, gold EMV chip, issuer wordmark/logo, last 4 digits.
- **Pastel**: Soft matte sunburst radial rays with pastel issuer tint (yellow-cream Mandiri, lavender BRIZZI, peach TapCash, cool grey e-money), silver chip, dark text.
- **Glow**: Vibrant radial gradient (amber Mandiri, cobalt BRIZZI, orange TapCash, violet e-money), translucent glass chip, white text + contactless icon.

### 6.3 Home Screen (`HomeScreen.kt`)
- **Top Pager**: Horizontal card pager with indicator pills at top (`— • •`).
- **Card Pocket Header**: Vertical/tall card tucked behind the elevated **Balance Card** (`offset`/overlap).
- **Balance Card**:
  - Saldo (`Rp ...`), `Card Balance` subtitle, `View` pill button (opens `CardDetailsSheet`), and **6-bar activity chart** on the right.
  - Divider + `Last Top-up` row.
  - Divider + `Today's Spend` row (with latest transaction title & time).
  - Two side-by-side buttons: `Edit Label` (secondary) and `Scan NFC` (high-contrast primary).
- **Statements Entry Card**: Row with green document icon, `Statements` / `Monthly reports`, chevron `>` (opens `StatementsSheet`).
- **Block Color Filter Card**: Card row below `Statements` with palette icon, `Block Color` / `Filter transaksi`, and dropdown pill (`All` / selected color) to filter the daily transaction list below.
- **Daily Grouped Transactions**: Sections (`Today`, `Yesterday`, `dd MMM`) with daily net total on the right; each item shows optional left-edge Block Color ribbon flag, category icon, title, category, amount, and `HH:mm`. Tapping opens `EditTransactionSheet`.
- **Footer Theme Toggle**: Circular button at the bottom of the Home scroll (Sun icon in Dark Mode, Moon icon in Light Mode).
- **Empty State**: Clean card-pocket empty state prompting the user to tap `Scan NFC` when no cards are saved yet, keeping the Theme Toggle accessible.

### 6.4 Modal Bottom Sheets & Sheet Stack Behavior
*(Builder Calls)*:
- **Sheet Stacking & `isModalSheetOpen`**: Sheets use a unified modal stack in UI/ViewModel state so transitioning between parent and child sheets (e.g., `CardDetailsSheet` → `CardVariantPicker` / `RemoveCardConfirmSheet` / `EditCardLabelSheet`, or `StatementsSheet` → `StatementMonthDetailSheet`, or `StatementMonthDetailSheet` → `EditTransactionSheet`) keeps `isModalSheetOpen == true` continuously with zero gap, and pressing Back pops back to the parent sheet rather than dismissing all the way to Home.
- **Block Color Rendering**: The 7 `blockColorHex` swatches (extracted from Figma `Edit Transaction` `26:9485`) are stored as hex strings and rendered as a **left-edge bookmark/ribbon flag** on `TransactionRow` (when `blockColorHex != null`), keeping the circular category icon and Top-up `+Rp` green text clean in both Dark & Light Mode.

1. **`CardDetailsSheet`**: Vertical card preview at top; `Custom` (opens `CardVariantPicker`) & `Delete` (opens `RemoveCardConfirmSheet`) circular buttons; `Set as Active Card` primary button (or disabled/active indicator if already active); info card with `Card Label` (edit icon), `Card Number` (copy-to-clipboard icon with feedback), `Offline Stored Value` (`Saved` badge), and `Issuer Network` (`<Issuer> · 13.56 MHz`).
2. **`CardVariantPicker` (Dropdown / Sheet)**: `CARD DESIGN VARIANT` header + theme badge; expandable/selectable list of `Default` (*Classic dark graphite*), `Pastel` (*Soft matte sunburst*), and `Glow` (*Vibrant radial gradient*) with mini card thumbnails and checkmark.
3. **`RemoveCardConfirmSheet`**: Red trash badge, `Remove Card?`, explanation that physical card balance is unaffected, mini card preview + balance, `Remove Card` destructive red button, and `Cancel`.
4. **`StatementsSheet`**: `Statements` header + calendar badge, list of months with transactions for `selectedCard` grouped by year (`2026`, `2025`, ...). Tapping a month opens `StatementMonthDetailSheet`.
5. **`StatementMonthDetailSheet` ("Ringkasan Bulan")**: Back button + `Ringkasan Bulan` title, month selector dropdown pill (`December 2026` / `Dec 01 – Dec 31, 2026`) allowing switching months in-place, summary card (`Total Pengeluaran`, tx count badge, 6-bar chart, `Total Top-up`, `Selisih Bulan Ini`), the same **Block Color Filter Card** (`Block Color` / `Filter transaksi` + dropdown pill `All` / selected color), and daily grouped transaction rows (with left-edge Block Color ribbon flag, tappable to open `EditTransactionSheet`).
6. **`EditTransactionSheet` & `EditCardLabelSheet`**: `Edit Transaction` includes `Transaction Name`, `Category` (Toll, Transit, Top-up, Parking, Other), **7-swatch Block Color picker**, `Save Changes`, and `Discard Changes`.

### 6.5 Scan NFC & Card Verification (`ScanNfcScreen.kt`)
- **Scanning State (`Scan NFC Card`)**: Radial green-tinted NFC icon, `Hold card against phone back`, supported issuers subtitle, status card with `Antenna Active · 13.56 MHz`, percentage/step progress bar (animated indeterminate/staged feedback while waiting & reading), and `Cancel` button. Preserves NFC disabled/unsupported warning and Debug Simulator chips.
- **Verification State (`Card Detected`)**: Checkmark circle with gradient ring, `Read successfully`, `<Label> balance verified`, green pill `<MaskedNumber> · Rp <Balance>`, horizontal card preview, `Confirm & Set as Active` primary button, and `Done (Keep Current Active)` secondary button.

---

## 7. Verification Plan

- **Unit Tests**:
  - Room `MIGRATION_1_2` test verifying existing `cards` and `transactions` rows are preserved with `cardVariant = DEFAULT` and `blockColorHex = null`.
  - ViewModel / helper unit tests for 6-bar activity counts, `Last Top-up`, `Today's Spend`, and monthly statement aggregation.
  - Existing parser & repository unit tests continue to pass (`./gradlew testDebugUnitTest`).
- **Build Check**: `./gradlew assembleDebug` succeeds with zero errors.
- **Visual Verification**: Capture/compare Dark & Light Mode screenshots on emulator/device against Figma frames.
