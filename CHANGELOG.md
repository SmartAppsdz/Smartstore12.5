## v12.5.0 — Gradle Product Flavors (Standard & Enterprise)
- Added `flavorDimensions += "tier"` with `standard` (`com.smartstore.app`) and `enterprise` (`com.smartstore.app.enterprise`, `-enterprise` suffix) in `app/build.gradle.kts`.
- Added `app/src/enterprise/res/values/strings.xml` to brand the Enterprise APK as **SmartStore Enterprise** without resource collisions.
- Added `EditionConfig.kt` exposing `EditionConfig.isEnterprise` and `EditionConfig.displayEdition`.
- Updated `.github/workflows/build-apk.yml` to run unit tests and produce separate signed release APKs for both Standard and Enterprise editions.
- Bumped `versionName` to `12.5.0` (`versionCode` `120500`).

## v12.4.0 — 100% Legacy Color Cleanup Across All UI Screens
- Removed the last 9 leftover hardcoded legacy colors (`#005C55`, `#0F766E`, `#C5E6E1`, `#0891B2`) from `ActivityTheme.kt`, `DashboardScreen.kt`, `MoreHubSheet.kt`, and `UsersPermissionsScreen.kt`.
- Every screen in `app/src/main/java/com/smartstore/app/ui/` now uses the unified **Slate & Royal Blue Fintech** design system with zero legacy purple/teal/peach clash.
- Bumped `versionName` to `12.4.0` (`versionCode` `120400`).

## v12.3.0 — Unified MoreHubSheet UX, Stock Row Polish & Permissions Tests
- **MoreHubSheet (`MoreHubSheet.kt`):** Eliminated leftover rainbow/purple icon badges (`#7C3AED`, `#0F766E`, `#0D9488`, `#0891B2`), switched to calm Slate & Royal Blue fintech tokens with softer icon badges (`alpha = 0.09f`, `bordered = false`), and shortened Arabic labels («الجرد», «الصلاحيات», «كلمات السر», «الاستيراد», «المتجر والعملة», «الطباعة», «حول التطبيق»).
- **StockScreen (`StockScreen.kt`):** Added `weight(1f)` + single-line ellipsis on price row so amounts stay aligned with edit/delete buttons on narrow phones.
- **Tests (`PermissionsTest.kt`):** Added 3 pure JUnit tests verifying `ADMIN`, `CASHIER`, and `STOCK_MANAGER` permission boundaries (now **12 test files, 66 unit test methods**).
- **Versioning:** `versionName` 12.3.0, `versionCode` 120300.

## v12.2.0 — Complete Fintech Slate & Royal Blue Design System
- **Root Palette Overhaul (`Theme.kt` & `ActivityTheme.kt`):** Replaced clashing pinkish-beige (`#FFF8F5`) + muddy teal (`#005C55`) + purple (`#6D28D9`) palette with a single cohesive **Slate & Royal Blue Fintech** system (`#F4F6F9` canvas, pure white `#FFFFFF` cards, `#E2E8F0` hairline borders, `#0F172A → #1E3A8A` hero gradient, `#1D4ED8` primary accent, `#059669` emerald profit, `#D97706` amber warning, `#DC2626` crimson alert).
- **Dark Mode:** Crisp deep slate (`#0B1120` background, `#111827` cards, `#60A5FA` primary accent).
- **Versioning:** `versionName` 12.2.0, `versionCode` 120200.

## v12.1.1 — Premium M3 UI/UX Polish (POS & Executive Reports)
- **POS (`SalesScreen.kt`):** Added hairline border on cart card, soft-tinted total-due banner with `softWrap = false`, and single-line ellipsized held-cart chips.
- **Reports (`ReportsScreen.kt`):** Added subtle Material 3 hairline borders to executive cards, shortened hero subtitle to «صافي اليوم», and enforced `softWrap = false` on Seller Performance amounts.
- **Versioning:** `versionName` 12.1.1, `versionCode` 120101.

## v12.1.0 — Accounting-Accurate Discount Allocation
- **Discounts (`PosDiscountEngine.kt`):** Added `allocateDiscountToLines` so saved `Sale` amounts, cash inflows, revenue, profit, and customer debt reflect invoice discounts accurately without schema changes.
- **Sales UI (`SalesScreen.kt`):** Wired `allocateDiscountToLines` into checkout and shortened labels (`«تقسيم الدفع»`, `«خصم الفاتورة»`).
- **Tests (`PosDiscountEngineTest.kt`):** Added 2 unit tests (now **11 test files, 63 unit test methods**).
- **Versioning:** `versionName` 12.1.0, `versionCode` 120100.

## v12.0.1 — Mobile RTL UI/UX Polish & Compact Labels
- Shortened Arabic labels across `ReportsScreen.kt` (e.g. «تكلفة المخزون»، «قيمة البيع»، «الهامش المتوقع»، «الصندوق»، «الملخص المالي»، «الميزانية»، «المساعد الذكي»).
- Converted cramped side-by-side rows into clean 2-column `label ↔ value` rows with `softWrap = false` on amounts so currency (`د.ج`) never breaks awkwardly onto narrow vertical lines on phones.
- Adjusted Hero KPI pill font size/padding so values fit without clipping.
- Bumped `versionName` to `12.0.1` (`versionCode` `120001`).

## v12.0.0 — Invoice Discount UI & Multi-Warehouse Foundation
- **Sales UI (`SalesScreen.kt`):** Wired optional invoice discount (`%` or fixed) using `applyInvoiceDiscounts`, with live net total, validation guard, auto-reset on hold/confirm, and summary note logging.
- **Multi-warehouse (`WarehouseEngine.kt`):** Added pure engine for stock transfers (conservation guaranteed), warehouse valuation at cost, and min/max reorder alerts.
- **Tests (`WarehouseEngineTest.kt`):** Added 5 pure JUnit tests (now **11 test files, 61 unit test methods**).
- **Versioning:** `versionName` 12.0.0, `versionCode` 120000.

## v11.9.0 — UI Wiring for Seller Stats, Cash Reconciliation & Read-Only SmartStore Assistant
- **Shift close (`ShiftCloseDialog.kt`):** Wired `AccountingEngine.reconcileCash` to show explicit reconciliation status (`BALANCED`/`SHORTAGE`/`SURPLUS`).
- **Reports (`ReportsScreen.kt`):** Added Seller Performance card (`buildSellerStats`) and offline read-only `SmartStoreAssistant` Q&A card with quick prompt chips.
- **Assistant (`SmartStoreAssistant.kt`):** Pure read-only engine grounded strictly in `DailyInsightReport`, `UnifiedAccountingReport`, and `SellerStats` (zero write/delete capability).
- **Tests (`SmartStoreAssistantTest.kt`):** Added 5 pure JUnit tests (now **10 test files, 56 unit test methods**).
- **Versioning:** `versionName` 11.9.0, `versionCode` 110900.

## v11.8.2 — Fix Unit Test Required Parameters
- Added required `date` parameter to `Sale(...)` calls in `PosDiscountEngineTest.kt` and `AccountingEngineTest.kt`.
- Added `proformaLineYearIds = listOf(1L)` in `BackupCodecTest.encodeDecodeKeepsProformasAndLines`.
- Bumped `versionName` to `11.8.2` (`versionCode` `110802`).

## v11.8.1 — Fix SalesScreen Local Function Order
- Moved `holdCurrentCart()` and `resumeHeldCart()` below `customerId` and `paidText` declarations in `SalesScreen.kt` to fix Kotlin compilation errors.
- Bumped `versionName` to `11.8.1` (`versionCode` `110801`).

## v11.8.0 — POS Discounts/Seller Stats & Unified Accounting Engine
- **POS (`PosDiscountEngine.kt`):** Added percent/fixed line and invoice discounts with bounds validation plus `buildSellerStats` seller performance aggregation.
- **Accounting (`AccountingEngine.kt`):** Unified offline accounting engine producing Profit & Loss (with fixed vs. variable expense classification), Cash Flow, Simplified Balance Sheet (assets/liabilities/equity balance check), and Cash Reconciliation.
- **UI (`ReportsScreen.kt`):** Added unified financial statements card directly beneath the Daily Brief and Inventory Valuation cards.
- **Tests:** Added `PosDiscountEngineTest.kt` (4 tests) and `AccountingEngineTest.kt` (3 tests) — now **9 test files, 51 unit test methods**.
- **Versioning:** `versionName` 11.8.0, `versionCode` 110800.

## v11.7.0 — Offline Daily BI Engine & Executive Reports UI/UX
- **BI engine (`DailyInsightEngine.kt`):** Deterministic offline engine computing daily revenue, gross/net profit, expenses, net cash, inventory valuation (cost vs. retail & potential margin), dead stock (30 days), high-volume low-margin products, and color-coded executive highlights.
- **Premium M3 UI (`ReportsScreen.kt`):** Added Executive Daily Brief hero card using `BrandHeroBrush`, `ChampagneGold` badge, balanced translucent KPI pills, inventory valuation summary, and color-coded insight alert cards.
- **Tests (`DailyInsightEngineTest.kt`):** Added 6 pure JUnit tests (7 test files, 44 unit test methods).
- **Versioning:** `versionName` 11.7.0, `versionCode` 110700.

## v11.6.1 — SnapshotOps & ImportBatchOps Refactoring
- **Refactoring (`SnapshotOps.kt`):** Extracted `collectSnapshotOp` and crash-safe staged `restoreSplitOp` from `SplitStoreRepository.kt`.
- **Refactoring (`ImportBatchOps.kt`):** Extracted `importProductsBatchOp`, `importCustomersBatchOp`, and `importSuppliersBatchOp` from `SplitStoreRepository.kt`.
- **Result:** `SplitStoreRepository.kt` reduced from 1,091 lines to ~740 lines across clean domain modules (`SaleReversal.kt`, `ProformaOps.kt`, `SnapshotOps.kt`, `ImportBatchOps.kt`) with zero public API changes.
- **Versioning:** `versionName` 11.6.1, `versionCode` 110601.

## v11.6.0 — POS Hold/Resume Cart, Split Payment & ProformaOps Extraction
- **POS models (`PosModels.kt`):** Added `PaymentBreakdown`, `computeSplitPayment` (cash/card/transfer/debt with overpayment & negative guards), `HeldCart`, and `encodeHeldCarts`/`decodeHeldCarts`.
- **Sales UI (`SalesScreen.kt`):** Added Hold/Resume cart chips (classic + quick mode, auto-hold when switching), and optional Split Payment fields inside the classic cart card with live paid/debt preview and customer-required guard for credit balance.
- **Refactoring (`ProformaOps.kt`):** Extracted `createProforma`, `convertProforma`, and `cancelProforma` out of `SplitStoreRepository.kt` while keeping identical public signatures.
- **Tests (`PosModelsTest.kt`):** Added 6 unit tests covering split payment balancing, mixed payments, overpayment/negative rejection, and held-cart JSON round-trip (6 test files, 38 unit test methods).
- **Versioning:** `versionName` 11.6.0, `versionCode` 110600.

## v11.5.3 — Data Integrity, Legacy Migration & SaleReversal Extraction
- **Backup fix (`BackupCodec.kt`):** Serialize and deserialize `Sale.cancelsSaleId` so restored cancellations remain linked and cannot be double-cancelled (old backups without the field decode as `null`).
- **Legacy migration backfill:** `MIGRATION_13_14` (`AppDatabase`) and `MIGRATION_5_6` (`SplitDatabases`) now backfill `cancelsSaleId` from legacy reversal rows whose `note` matches `إلغاء#<digits>`.
- **Refactoring:** Extracted `cancelMarkFor`, `reversalOf`, and `cancelledSaleIds` into `SaleReversal.kt` and reused them in both `StoreRepository` and `SplitStoreRepository`.
- **Tests:** Added 3 tests in `BackupCodecTest` covering `cancelsSaleId` round-trip, legacy backups without `cancelsSaleId`, and `Proforma`/`ProformaLine` round-trip (5 test files, 32 unit test methods).
- **Docs & versioning:** Fixed stale `versionCode: 100104` in `README.md`, bumped to `11.5.3` (`110503`), and added `REFACTORING_PLAN_AR.md` for safely splitting `MainViewModel.kt` and `SplitStoreRepository.kt`.

## v11.5.2 — Unified Sale Reversal Link
- Added `Sale.cancelsSaleId: Long?` column and migrations (`13→14`, `5→6`).
- Replaced deletion in legacy `StoreRepository.cancelSale` with reversal rows.
- Added `SaleReversalTest.kt` (5 pure unit tests) and double-cancel rejection test in `MoneyFlowTest.kt`.

## v11.5.0 — Enterprise Foundation: Complete Proforma Backup & Restore
- **Backup encoding:** Added Proforma headers and line items to encrypted snapshot payloads.
- **Backward compatibility:** Older backup files without Proforma arrays continue to decode as empty Proforma collections.
- **Split snapshot:** Collects Proforma records and their lines from every financial-year database.
- **Staged restore:** Restores Proforma records and lines into each staged year database before the atomic master mapping switch.
- **Integrity checks:** Validates financial-year ownership, Proforma status/identity, line-to-header references, and restored row counts.
- **Data safety:** Proforma lines are cleared before Proforma headers during controlled restore; existing Room schema and migration versions are unchanged.
- **Versioning:** versionName 11.5.0, versionCode 110500.

## v11.4.4 — Cashier Quick Mode
- **SalesScreen quickMode:** default ON for CASHIER role (and users without cancel-sale).
- Product grid (2/4 columns): tap adds +1 and merges same-price lines.
- Barcode scan in quick mode auto-adds to cart.
- Dedicated cart card with confirm sale; history hidden while quick mode is on.
- Toggle chip to switch back to classic POS + history layout.

## v11.4.3 — Advanced reports + cashier POS
- **Reports:** top customers by revenue (with current debt), lowest-margin products, existing profit-by-product kept.
- **Sales/Cashier:** quick product search (name/SKU/shop code), qty chips ×1/2/5/10, "+1 quick" add to cart.
- i18n AR/FR/EN for new labels.

## v11.4.2 — Permissions & roles
- **Role CASHIER:** template for sales-only staff (no cancel/reports/stock/backup).
- **Grouped permission switches** in EditUserPermissionsDialog (Sales / Stock / Admin).
- **Dependent toggles:** enabling cancel-sale implies sales; edit-stock implies view-stock.
- **PIN on edit:** leave blank to keep current PIN.
- **Safety:** cannot remove last account with user-management rights; audit CREATE/UPDATE_USER.
- Strings: `role_cashier` AR/FR/EN.

## v11.4.1 — Password Vault polish
- **PasswordVaultScreen:** Material 3 UI, empty state, Tr i18n (AR/FR/EN), biometric status checks.
- **SecretVault.biometricStatus:** AVAILABLE / NONE_ENROLLED / NO_HARDWARE / UNAVAILABLE.
- **Access:** More hub → «مدير كلمات السر» (admins only); still available from Activities dialog.
- Existing flow preserved: saveUser emits vault request → biometric encrypt via ActivityVault.

## v11.4 — Facture proforma (complete)
- **Data layer:** tables `proformas` + `proforma_lines` (YearDataDatabase v4 → v5, `MIGRATION_4_5`), numbering `PRO-XXXX` per financial year, ops `createProforma` / `convertProforma` / `cancelProforma`.
- **UI:** `ProformaScreen` (list + filters + create dialog + detail + convert/cancel), entry from More hub «عروض الأسعار», `Tab.PROFORMA`.
- **ViewModel:** observe proformas, create / convert / cancel / load lines.
- **PDF:** save & open proforma PDF via existing invoice engine.
- **i18n:** full AR / FR / EN strings in `Tr.kt`.
- **Note:** backup/restore of proforma tables still to be wired in Snapshot if needed.
- **Versioning:** `versionName` 11.4, `versionCode` 110400.

## v11.3.2 — SmartStore Executive M3 Color Scheme Merge (2026-12-31)
- **Safe Theme Merge (`Theme.kt`):** Applied the exact Material 3 Light/Dark palette from `smartstore_jetpack_compose_theme.kt.md` (`#005C55` / `#0F766E` / `#80D5CB` Teal, `#755B00` / `#CEA72C` / `#ECC246` Champagne Gold, `#FFF8F5` warm stone light background, `#17130F` warm obsidian dark background, `#006C49` / `#4EDEA3` success, `#904D00` / `#FFB77D` warning, `#BA1A1A` / `#FFB4AB` error) **while preserving** all 18 existing `SmartStoreSemanticColors` fields used across 15 screens, all reusable brushes (`BrandHeroBrush`, `BrandButtonBrush`, `BrandEmblemBrush`), `LocalActivityIdentity`, and `LatinTypography`.
- **Activity Identity Alignment (`ActivityTheme.kt`):** Updated `GENERAL` and `retail` primary/container tokens to match the new Material 3 Executive scheme (`#005C55` light, `#80D5CB` dark).
- **Versioning:** Bumped `versionName` to `11.3.2` and `versionCode` to `110302`.
- **Preservation:** Zero changes to business logic, Room schemas/migrations, financial calculations, authentication, translations, package name, or signing configuration.

## v11.3.1 — Aether Elite Visual Identity (2026-12-31)
- **Aether Elite Palette (`Theme.kt`):** Adopted `Deep Teal (#0F766E)`, `Bright Teal (#2DD4BF)`, `Champagne Gold (#C9A227)`, `Obsidian (#0B0F14)`, `Graphite (#141A22)`, and `Warm Off-White (#F7F6F3)` with crisp neutral hairline borders (`#E4E2DC` light / `#24303E` dark) and tighter executive radii (`12dp`–`24dp`).
- **Activity Identity Alignment (`ActivityTheme.kt`):** Updated `GENERAL` and `retail` visual identities to match `Deep Teal / Bright Teal / Obsidian` with `Champagne Gold` accents.
- **Bento Radii (`UiCommon.kt`):** Refined `BentoDefaults.TileRadius` to `18dp` and `HeroRadius` to `20dp`.
- **Dashboard Hero Card (`DashboardScreen.kt`):** Upgraded Hero card to `Deep Teal → Obsidian` gradient with a single restrained `Champagne Gold` top hairline accent, gold ops-count pill, emerald margin pill, and `Bright Teal` 7-day sales sparkline.
- **Matched App Icon (`res/`):** Recolored `ic_launcher_background.xml` and all legacy `mipmap-*` launcher PNGs to `Deep Teal → Obsidian` so the app icon matches the interior identity seamlessly.
- **Versioning:** Bumped `versionName` to `11.3.1` and `versionCode` to `110301`.
- **Preservation:** Zero changes to business logic, Room schemas/migrations, financial calculations, authentication, translations, package name, or signing configuration.

## v11.3.0 — Bento Grids & Minimal Visual Identity (2026-12-31)
- **Design System (`Theme.kt`):** Refined Light/Dark minimal Bento surfaces (`#F6F7FB` / `#0A0E17` canvas, `#FFFFFF` / `#111726` elevated cards, crisp `1dp` hairline borders `#E6EAF2` / `#1E2A3F`), aligned `BluePrimary` to `#1D57E0` (matching the new launcher icon), and harmonized `BrandHeroBrush` / `BrandButtonBrush`.
- **Reusable Bento Primitives (`UiCommon.kt`):** Added `BentoDefaults` and `BentoTile` (flat `0dp` elevation, `22dp`/`24dp` rounded corners, hairline border), flattened `SmartGradientButton` elevation for a clean minimal look.
- **Dashboard Bento Grid (`DashboardScreen.kt`):** Transformed Dashboard into a true Bento Grid hierarchy: wide Hero sales tile with theme-aware royal-blue sparkline and semantic margin/ops pills, 1×1 Net Profit & Stock Alerts pair, symmetrical 2×2 Quick Actions Bento grid (replacing the scrolling carousel), and flat `BentoTile` secondary KPIs.
- **More Hub (`MoreHubSheet.kt`):** Updated section containers to flat `BentoTile`-style cards (`22dp`, `1dp` hairline border, `0dp` elevation).
- **Versioning:** Bumped `versionName` to `11.3.0` and `versionCode` to `110300`.
- **Preservation:** Zero changes to business logic, Room schemas/migrations, financial calculations, authentication, translations, package name, or signing configuration.

## v11.2.6 — New SmartStore App Launcher Icon (2026-12-31)
- **App Icon Redesign:** Replaced the legacy awning/coin launcher icon with a minimalist geometric white shopping bag + negative-space **S** emblem on a smooth deep indigo-to-royal-blue gradient (`#0C2159` → `#1D57E0`).
- **Adaptive & Monochrome Support:** Added gradient `drawable/ic_launcher_background.xml`, high-resolution transparent `drawable-nodpi/ic_launcher_foreground.png` (`432×432`, sized inside the 66dp safe zone), and Android 13+ `<monochrome>` layer in `mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml`.
- **All Legacy Densities Updated:** Regenerated crisp anti-aliased `ic_launcher.png` (rounded square) and `ic_launcher_round.png` (circle) across `mipmap-mdpi`, `hdpi`, `xhdpi`, `xxhdpi`, and `xxxhdpi` (`48px`–`192px`).
- **Versioning:** Bumped `versionName` to `11.2.6` and `versionCode` to `110206`.
- **Preservation:** Zero changes to business logic, Room schemas/migrations, UI screens, translations, package name, or signing configuration.

## v11.2.2 — Unified Enterprise Iconography System (2026-12-31)
- **Centralized Icon System (`AppIcons.kt`):** Introduced `SmartIcons` (92 semantic Material Symbols Rounded tokens), `SmartIconSize` (`16dp`–`56dp` + `48dp` minimum touch target), and accessible `SmartIconButton` with subtle press scale feedback and disabled state opacity. Zero new dependencies added.
- **Full Migration (28 UI files):** Replaced every direct `Icons.*` reference across 27 files with `SmartIcons.*` and removed all redundant `material.icons.*` imports.
- **RTL & LTR Mirroring:** Standardized all directional icons (`Back`, `Forward`, `ChevronEnd`, `ListView`, `Logout`, `Send`, `CancelTransaction`) on `Icons.AutoMirrored.Rounded`, while keeping universal symbols (search, settings, delete, cart, print, scanner, lock, check) non-mirrored.
- **Semantic & Unicode Fixes:** Removed the `⚠` emoji in `InventoryScreen.kt` (replaced with tinted `SmartIcons.Warning` vector) and `✓` checkmarks in `TopBarMenus.kt` (replaced with `SmartIcons.Check` trailing/inline icons). Fixed `BackupScreen.kt` share/restore actions (previously using `Download`) to use `SmartIcons.Share` and `SmartIcons.Restore`, standardized `Export` vs `Import`, and replaced `Login` with `SmartIcons.SwitchUser`.
- **Sizing, Dark Mode & Touch Targets:** Standardized bottom navigation icons to `24dp` with a subtle `1.08f` selected scale transition (`Screens.kt`), raised the top-bar `MoreHub` and `MoreHubSheet` theme-toggle touch targets to `48dp`, added leading/action icons in `InventoryScreen.kt`, and used theme-aware warning tinting in Dark Mode.
- **Preservation:** Zero changes to business logic, Room schemas/migrations, financial calculations, authentication, translations, package name, or signing configuration.

## v11.2.1 — UI/UX Visual Identity & Menu Upgrade (2026-12-31)
- **Accessibility & Contrast (`Theme.kt`):** Upgraded Light Mode `successFg` (`#065F46`, 7.68:1 AAA), `warnFg` (`#92400E`, 7.09:1 AAA), `dangerFg` (`#B91C1C`, 6.47:1 AA+), and Dark Mode `dangerFg` (`#FCA5A5`, 9.61:1 AAA).
- **Tabular Numerals (`Theme.kt`):** Enforced `fontFeatureSettings = "tnum"` on `bodyLarge`, `bodyMedium`, and `bodySmall`; raised `bodySmall` and `labelMedium` to a `12sp` floor.
- **Grouped Overflow Menu (`TopBarMenus.kt`):** Added `DisplayDensity` (`COMFORTABLE` / `COMPACT`) and role-aware `SmartStoreOverflowMenu` (3 groups with dividers, 1dp Dark Mode hairline border, destructive styling for Void/Archive).
- **Stock Audit (`StockCountScreen.kt`):** Added `AuditReason` quick chips (`DAMAGED`, `LOSS`, `ENTRY_ERROR`, `RETURN`), semantic variance pills with LTR bidi isolation, optional barcode scan button, and sticky variance summary bar.

# SmartStore — Journal des modifications

Fichier unique regroupant toutes les versions (les plus récentes en premier).

## 11.0.4

- versionName: 11.0.4 / versionCode: 110004
- مدير كلمات السر يشمل الحسابات التي تُضاف أو تُغيَّر كلمتها من إدارة المستخدمين: تُشفَّر كلمة السر بعد تأكيد البصمة وتُحفظ للنشاط الحالي.
- الطلب يمر عبر MainViewModel.vaultRequests وينفَّذ في SmartStoreApp.
- ملاحظات: الحسابات الافتراضية (أدمين، بائع 1، مسؤول المخزون) لم تُحفظ كلمات سرها بعد؛ تُحفظ عند إعادة حفظها من إدارة المستخدمين. تغيير اسم حساب يترك المدخل القديم دون تحديث.

## 11.0.3 (correctif)

- versionName: 11.0.3 / versionCode: 110003
- إصلاح: لوحة المفاتيح كانت تغطي الحقول والأزرار السفلية في شاشات الإعداد (المتجر، حساب المدير، رموز الحذف). صار الإطار يرتفع فوق لوحة المفاتيح عبر imePadding.

## 11.0.2 (correctif)

- versionName: 11.0.2 / versionCode: 110002
- إصلاح: اسم المستخدم وكلمة السر المختارين في شاشة إنشاء حساب المدير لم يكونا يُحفظان. كان الحفظ يعمل قبل اكتمال تهيئة التخزين (والترحيل) فيُكتب على بيانات قديمة أو يُعاد الحساب الافتراضي (أدمين / 000000) بعده. الآن ينتظر الحفظ اكتمال التخزين، ويقرأ الحسابات من المصدر الحالي، ثم يحدّث حساب المدير ويحدّث القائمة.

## 11.0.1 (correctif)

- versionName: 11.0.1 / versionCode: 110001
- إصلاح أخطاء التجميع: تعارض اسم closeAll في YearDatabaseRegistry (أُعيدت التسمية إلى closeOpenDatabases)، واستيراد fillMaxSize في SetupGate، وتحديد نوع دوال الإنهاء في شاشتي الإعداد.

## 11.0.0

- versionName: 11.0.0 / versionCode: 110000 (الصيغة: الرقم الرئيسي×10000 + الفرعي×100 + التصحيح)
- إكمال الأنشطة المتعددة:
  - إنشاء نشاط جديد في 3 خطوات: المتجر ونوع النشاط، ثم حساب المدير، ثم رمزا الحذف (رمز لإظهار زر الحذف، ورمز للتأكيد، ويجب أن يختلفا).
  - حذف نشاط غير نشط: زر الحذف يظهر بعد رمز الإظهار، والحذف النهائي يتطلب رمز التأكيد. يحذف قواعد النشاط وتفضيلاته ورموزه وكلمات سره. النشاط الحالي والنشاط الأول لا يُحذفان.
  - مدير كلمات السر: قائمة الحسابات مع أنشطتها، وعرض كلمة السر بعد البصمة، مع نسخ. تُشفّر كلمات السر بمفتاح Android Keystore.
  - حفظ كلمة السر المشفّرة عند إنشاء حساب المدير (النشاط الأول والنشاط الجديد)، بعد تأكيد البصمة.
- MainActivity يرث من FragmentActivity (مطلوب لـ BiometricPrompt).
- إصلاح: أزرار التبديل والإنشاء داخل النوافذ (Dialog) تستعمل الآن findActivity للوصول إلى النشاط الحقيقي.
- ترقيم الخطوات في شاشات الإعداد صار صحيحاً داخل تدفق النشاط الجديد (1 من 3 ... 3 من 3).

### معروف ولم يُنفَّذ بعد (يُضاف في 11.0.x)
- حساب يُنشأ لاحقاً من إدارة المستخدمين لا تُحفظ كلمته المشفّرة في المدير بعد.
- النسخ الاحتياطي لكل نشاط على حدة (ما زال يعمل على النشاط الحالي).
- تغيير كلمة سر حساب من المدير يحدّث المخزن المشفّر.

## 10.9

- versionName: 10.9 / versionCode: 100900
- المرحلة 2 من الأنشطة المتعددة:
  - زر «النشاط» في الشريط العلوي يفتح قائمة الأنشطة، والتبديل يطلب تأكيداً ثم يعيد إنشاء الواجهة.
  - «نشاط جديد» يستعمل شاشتي الإعداد نفسيهما (المتجر ثم حساب المدير)، ونوع النشاط يُقفل بعد الإنشاء.
  - حساب المدير للنشاط الجديد يُنفَّذ على قاعدته الخاصة عند أول فتح.
- التفضيلات (بيانات المتجر، اللغة، حالة الإعداد) صارت لكل نشاط عبر لاحقة مخصصة.
- لم يُنفَّذ بعد: الحذف بالرموز، ومدير كلمات السر المربوط بالتشفير، والنسخ الاحتياطي لكل نشاط.

## 10.8

- versionName: 10.8 / versionCode: 100800
- المرحلة 1 من الأنشطة المتعددة: إضافة data/ActivityRegistry.kt (قائمة الأنشطة، إنشاء نشاط، التبديل بينها).
- كل نشاط له بادئة لأسماء ملفات قواعد البيانات (act<id>_). النشاط الأول (id=1) يبقى بالأسماء القديمة دون تغيير، فلا تُفقد البيانات الحالية.
- إعادة الضبط عند التبديل: AppDatabase.reset و MasterDatabase.reset و AppRuntime.reset و YearDatabaseRegistry.closeAll.
- MainActivity يهيئ السجل قبل أي وصول للقاعدة.
- لم تُنفَّذ بعد: واجهة قائمة الأنشطة وزر التبديل، وشاشة إنشاء نشاط جديد، والحذف بالرموز. تهيئة قاعدة نشاط جديد تحتاج اختباراً على جهاز.

## 10.7

- versionName: 10.7 / versionCode: 100700
- إضافة وحدة تشفير كلمات السر (security/SecretVault.kt): AES-GCM بمفتاح في Android Keystore يتطلب البصمة.
- إضافة شاشة مدير كلمات السر (security/PasswordVaultScreen.kt): قائمة الحسابات مع أنشطتها، والعرض بعد البصمة.
- إضافة تبعيات androidx.biometric و androidx.fragment-ktx.
- لم تُربط الوحدات بالتطبيق بعد: تحتاج أن يرث MainActivity من FragmentActivity، وحقل مشفّر في جدول المستخدمين مع ترحيل Room.

## 10.6.1 (correctif)

- versionName: 10.6.1 / versionCode: 100601
- إصلاح ظهور الأزرار السفلية (متابعة / التالي / رجوع / إنهاء الإعداد) خلف شريط التنقل في الهاتف، عبر navigationBarsPadding في شاشتي الإعداد.

## 10.6

- versionName: 10.6 / versionCode: 100600
- ربط بيانات المتجر (الاسم، الهاتف، العنوان) بالفواتير: تظهر في ترويسة فاتورة PDF والطباعة والمعاينة.
- مصدر واحد لبيانات المتجر والعملة (StoreProfilePrefs) مع نسخة في الذاكرة تُحمَّل عند تشغيل التطبيق.
- اللغة المختارة في الإعداد الأولي تُطبَّق على كامل التطبيق (AppLanguage) مع إعادة إنشاء النشاط.
- العملة المختارة تُطبَّق على كل الأسعار عبر money() (الرمز قبل المبلغ للدولار واليورو، وبعده للدينار).
- نص تذكير الديون لم يعد يكرر «دج» ويستعمل رمز العملة المختار.
- لم يُنفَّذ بعد: نوع النشاط (مؤجل حسب الطلب).

## 10.5

- versionName: 10.5 / versionCode: 100500
- إعادة تصميم شاشة معلومات المتجر (الخطوة 1 من 2): مؤشر تقدم، بطاقات مجمّعة (الهوية، الإعدادات، التواصل)، أيقونات، وزر موقع واضح.
- شاشة جديدة (الخطوة 2 من 2): إنشاء حساب المدير مرة واحدة (اسم المستخدم وكلمة السر مع التأكيد وإظهار/إخفاء).
- MainViewModel.completeFirstSetup: تحديث حساب المدير الافتراضي (أو إنشاؤه) بالبيانات المدخلة دون الحاجة لتسجيل دخول سابق.
- SetupGate يعرض الخطوتين عند أول تشغيل فقط.
- ملاحظة: كلمة السر تُخزَّن كرمز الدخول (PIN) بحد أدنى 6 أحرف، كما في بقية نظام المستخدمين.

## 10.4.2 (correctif)

- versionName: 10.4.2 / versionCode: 100402
- ربط شاشة إعداد المتجر بـ MainActivity عبر SetupGate: تظهر عند أول تشغيل فقط، وتُحفظ الإعدادات في SharedPreferences (smartstore_setup).
- لم تُربط بعد الإعدادات بالبيانات الداخلية للتطبيق (StoreProfile) ولا باللغة المختارة (AppLanguage)، ولم تُنقل النصوص إلى strings.xml.

## 10.4.1 (correctif)

- versionName: 10.4.1 / versionCode: 100401
- إصلاح أخطاء الترجمة (Compilation) في SetupStoreScreen.kt: إضافة استيراد rememberSaveable.
- إضافة شاشة إعداد المتجر عند أول تشغيل (ui/setup/SetupStoreScreen.kt): اسم المتجر، نوع النشاط، العملة، اللغة، هاتف المتجر، العنوان مع تحديد الموقع.
- إضافة play-services-location وصلاحيات الموقع في AndroidManifest.xml.
- لم يُربط بعد بـ MainActivity ولم تُنقل النصوص إلى strings.xml.


## SmartStore 10.3.2

- Refined bottom navigation container, elevation, borders and item sizing.
- Improved More hub grouping, spacing, icon badges and section hierarchy.
- Tuned shared theme corner radii and light-surface palette.
- No business logic, database schema, or translation catalog changes.
- Build verification remains pending in the signing-enabled GitHub Actions environment.


## SmartStore 10.3.1 — UI/UX & localization refinement

### Changes
- Kept the 10.3 visual identity and refined typography for multilingual use: Arabic uses the bundled Noto Kufi Arabic family; French and English use the native Latin sans-serif family for clearer, more natural text rendering.
- Expanded the central Arabic/French/English translation dictionary for legacy UI labels, operational screens, reports, imports, printing, stock, customers, suppliers, cash, and onboarding.
- Routed static Arabic labels in Compose `Text` elements through the shared translation helper so they follow the selected app language.
- Preserved the existing three supported locales (Arabic, French, English), RTL/LTR locale direction handling, database schema, data model, and permanent-signing configuration.
- Incremented Android version to `10.3.1` (`versionCode 100301`).

### Validation notes
- Source-level checks are performed on the edited Kotlin/XML project. A signed APK build still requires the user's existing permanent keystore and credentials; those secrets are intentionally not included in this source archive.


## SmartStore 10.3.0

- `versionName`: `10.3.0`
- `versionCode`: `100300`

### التحديثات
- ترقية شاملة لنظام الألوان والواجهات (`Theme.kt`, `UiCommon.kt`, `DashboardScreen.kt`, `LoginScreen.kt`, `MoreHubSheet.kt`, `Screens.kt`, `StockScreen.kt`, `SalesScreen.kt`).
- منحنى مبيعات ناعم Cubic Bézier لآخر 7 أيام مع خطوط إرشادية وأسماء الأيام ونقطة نهاية مضيئة.
- أيقونة تطبيق جديدة كلياً بجميع المقاسات (`mdpi` حتى `xxxhdpi`) وأيقونة تكيفية (`ic_launcher_foreground.png` + `ic_launcher_background.xml`).
- ترقية جميع الأيقونات الداخلية (157 أيقونة في 22 ملفاً) إلى نمط `Icons.Rounded` / `Icons.AutoMirrored.Rounded`.
- تحديث شارات الإصدار في `build.gradle.kts` و`LicenseManager.kt` و`LoginScreen.kt` و`MoreHubSheet.kt` إلى `10.3.0`.


## SmartStore 10.2.0

### الإصدار
- `versionName`: `10.2.0`
- `versionCode`: `100200`

### التغييرات

### ترقية UI/UX احترافية
- نظام ألوان وطبقات أعمق (`Theme.kt`): مستويات `surfaceContainer` كاملة، رموز دلالية جديدة (`elevatedSurface`, `dividerSoft`, `heroOverlay`)، زوايا وطباعة مضبوطة.
- شاشة تسجيل الدخول: خلفية متدرجة متعددة الطبقات، إضاءات محيطية، بطاقة دخول مرتفعة، حقول أوضح، شارة أمان.
- لوحة التحكم: بطاقة هيرو أعمق، بطاقات إحصائيات بأيقونات داخل دوائر، إجراءات سريعة وحالات فراغ محسّنة.
- شريط التنقل العلوي والسفلي: فواصل أنعم، مؤشر تبويب أوضح، تباين أفضل للعناصر غير النشطة.
- تحديث شارات الإصدار في شاشة الدخول وقائمة «المزيد» وUser-Agent الترخيص إلى `10.2.0`.

### ملاحظات
- لا تغيير في منطق العمل أو الصلاحيات أو قاعدة البيانات.
- اللاحقة `-trial` تبقى في بناء التجربة (`versionNameSuffix`).
- يُنصح باختبار الوضعين الفاتح والداكن بعد البناء.

### مرجع التوثيق
- `UI_UX_UPGRADE_10.2_AR.md`


## SmartStore 10.1.7

### الإصدار
- `versionName`: `10.1.7`
- `versionCode`: `100107`

### التغييرات
- نقل إدارة السنوات المالية من شاشة النسخ الاحتياطي إلى نافذة منفصلة (زر «إدارة السنوات المالية»).
- زر «انتقال إلى سنة جديدة» يطلب كلمة مرور المدير والبيانات الجديدة، ثم يتحقق من كلمة المرور قبل الانتقال إلى الجرد.
- شاشة الجرد السنوي: إدخال الكمية الفعلية لكل منتوج، وتصبح هذه الكميات الرصيد المعتمد في السنة الجديدة.
- لا يتم الإغلاق إلا بعد إدخال كمية لكل منتوج.
- يحفظ الجرد في سجل عملية الإغلاق المؤجلة، فلا تضيع الكميات إذا توقفت العملية ثم استؤنفت.

### ملاحظات التحقق
- لم يُنفذ بناء APK في بيئة إعداد هذه الحزمة. يلزم تشغيل GitHub Actions.
- يلزم اختبار الانتقال على نسخة بيانات تجريبية قبل الاستخدام الفعلي.

### كلمة التذكر لاسترجاع كلمة المرور
- عند تهيئة كلمة مرور المدير يطلب التطبيق كلمة للتذكر (8 أحرف على الأقل)، وتُحفظ بصيغة مشفرة.
- زر «حفظ كلمة التذكر» يتيح تعيينها لمن لديه كلمة مرور بدونها، بعد التحقق من كلمة المرور الحالية.
- زر «نسيت كلمة المرور؟» يطلب كلمة التذكر وكلمة مرور جديدة، ثم يعيد تعيين كلمة مرور المدير.
- تُسجَّل إعادة التعيين في سجل التدقيق.


## SmartStore 10.1.4

### الإصدار
- `versionName`: `10.1.4`
- `versionCode`: `100104`
- `applicationId`: `com.smartstore.app` (دون تغيير)
- إعدادات مفتاح التوقيع الدائم وأسماء GitHub Secrets محفوظة دون تغيير.

### إصلاحات وتدقيق
- توحيد رقم الإصدار في Gradle وواجهة الدخول والقائمة الرئيسية المصغرة وUser-Agent الخاص بخدمة الترخيص.
- ربط المرتجعات الجديدة بمعرّف سطر البيع الأصلي داخل قاعدة السنة المنفصلة.
- منع تجاوز مجموع المرتجعات لكمية سطر البيع الأصلية في المستودع القديم والمستودع المنفصل.
- منع إلغاء سطر بيع سبق أن سُجل له مرتجع، لتفادي عكس المخزون أو الدين أو النقد مرتين.
- منع إلغاء فاتورة تحتوي على مرتجع سابق؛ هذا قيد احترازي لأن بعض سجلات المرتجعات القديمة لا تحتوي على مرجع دقيق لسطر البيع الأصلي.
- تحديث توثيق الإصدار وحالة التحقق.

### ملاحظات التحقق
- لم يتم تنفيذ Gradle tests أو بناء APK في بيئة إعداد هذه الحزمة لعدم توفر Android SDK وGradle/Wrapper JAR.
- يلزم تشغيل GitHub Actions والتحقق من شهادة التوقيع ومقارنة بصمتها مع النسخة المثبتة قبل التوزيع.
- يلزم اختبار الترقية والنسخ الاحتياطي والاستعادة ومسارات المال على جهاز Android باستخدام نسخة بيانات تجريبية.


## SmartStore 10.1.3 (correctif)

### 10.1.2
(إزالة cancelDiscovery، إضافة BLUETOOTH_SCAN، مسار بديل للطباعة)

### 10.1.3
- تحديث الترقيم فقط بعد اختبار 10.1.2 على الهاتف.

### 10.1.1
(الإلغاء بسطر عكسي، والإصلاحات الأولى للترجمة)

### 10.1.2

- إلغاء البيع (cancelSale) والإلغاء الكامل للفاتورة (voidInvoice) لم يعودا يحذفان سطر البيع الأصلي.
  يُضاف سطر عكسي بكمية ومبلغ سالبين، ملاحظته "إلغاء#<id البيع>"، فيبقى السجل كاملاً والمجاميع تتعادل.
- منع إلغاء البيع نفسه مرتين (رسالة: هذا البيع ملغى مسبقاً).
- الفاتورة الملغاة تتجاهل البنود الملغاة سابقاً فلا يُعاد المخزون أو الصندوق مرتين.
- لم يتغير مخطط قاعدة البيانات (لا ترحيل جديد).

### يحتاج مراجعة لاحقاً
- شاشات التقارير وعدد العمليات وأكثر المنتجات مبيعاً تعرض السطور العكسية؛ يجب التحقق منها.
- المرتجع الجزئي (returnSaleLine) يتعامل مع الفاتورة الأصلية كما كان؛ إلغاء الفاتورة بعد مرتجع جزئي قد يعيد كامل الكمية الأصلية. يحتاج اختباراً منفصلاً.

- طباعة البلوتوث: أُزيل استدعاء cancelDiscovery الذي كان يسبب خطأ "Need BLUETOOTH_SCAN".
- شاشة الطباعة تطلب صلاحية BLUETOOTH_CONNECT أثناء التشغيل بدل الاكتفاء برسالة توجيه للإعدادات.
- إضافة BLUETOOTH_SCAN (neverForLocation) في الـ Manifest لأن النظام يطلبه لبعض مسارات الاتصال على أندرويد 12+، وتطلبه شاشة الطباعة مع BLUETOOTH_CONNECT.
- الطباعة: المسار الأساسي (SPP) محفوظ كما هو، وأُضيف مسار بديل (قناة RFCOMM 1) يُجرَّب فقط إذا فشل الأساسي. التحقق على أكثر من هاتف مطلوب قبل اعتماد الحل.

