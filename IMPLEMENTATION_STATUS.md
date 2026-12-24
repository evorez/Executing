# EXECUTING — Project Implementation Status

## Sprint 1 — Account Architecture, Data Safety & Free/Premium Separation (branch `arena/cf5b18be-executing`)

- **Authentication:** Google Sign-In gate implemented (`auth/`), one active account, no guest mode.
- **Isolation:** per-account SQLite workspaces + locked sandbox while signed out; legacy adoption policy with preserved snapshots.
- **Logout:** single confirmed action, ordered teardown, controlled restart, signed-out state persists.
- **Membership:** `EntitlementManager` (Free by default for everyone) + `FeatureAccessPolicy` matrix; enforcement flags intentionally off to avoid new paywalls.
- **Backup:** audited; single `BackupStatus` state machine added (UI migration pending).
- **Development build:** `in.evorez.executing.dev` / *Executing Dev*.
- **Verification:** unit tests written; not executed in this environment (no JDK/SDK) — see `docs/sprint1/08_TEST_RESULTS.md`.
- **Full detail:** `docs/sprint1/`.

---

# Project Universal Customization Implementation Status

Baseline Checkpoint: `checkpoint-pre-universal-customization` (`ca0006d`)
Authoritative Retained Themes (5): `Basic` (`CLASSIC`), `Vertex`, `Obsidian`, `Neon`, `Lumina`

---

## PHASE 1 — SUCCESS
- **Completed**:
  - Created `app/src/main/java/com/evorez/executing/ui/components/UniversalCalendar.kt` (`CalendarWeekMonthEngine`, `UniversalCalendarController`, `UniversalExpandableCalendar`, `UniversalCalendarStyle`).
  - Integrated compact-by-default weekly calendar + expandable full monthly calendar across all 5 themes:
    - Basic: `CalendarScreen.kt` & `TasksScreen.kt`
    - Vertex: `VertexScreens.kt` (`VertexCalendarTab`)
    - Obsidian: `ObsidianScreens.kt` (`ObsidianHomeTab`)
    - Neon: `NeonScreens.kt` (`NeonCalendarAndStreaksView`)
    - Lumina: `LuminaScreens.kt` (`LuminaCalendarTab`)
  - Added regression tests in `app/src/test/java/com/evorez/executing/UniversalCalendarTest.kt`.
- **Verified**: CI Run #103 (`6d9b96b`) passed (`UniversalCalendarTest`: 3/3 passed, `lintDebug`: 0 errors, `assembleDebug` & `assembleRelease` succeeded).
- **Failed**: None
- **Remaining**: Physical device/emulator interactive verification (noted explicitly).
- **Next phase**: Phase 2 — Compact Appearance & Special Edition Selector

---

## PHASE 2 — SUCCESS
- **Completed**:
  - Updated `AppearanceStudioScreen.kt`: kept **Basic Appearance** (`AppEdition.CLASSIC`) in its separate standalone card at the top, and grouped ONLY the 4 retained Special Editions (`Vertex`, `Obsidian`, `Neon`, `Lumina`) inside ONE cohesive parent card with a compact 2×2 preview grid (small visual preview thumbnail, edition name, short description, active badge/check, clear tap target, zero nested shadows/duplicate borders) plus an optional expandable larger preview toggle (`Preview` / `Hide Preview`).
  - Updated `ObsidianScreens.kt` (`ObsidianDesignEditionScreen`) to mirror the separated Basic Appearance card + unified compact Special Editions parent card.
- **Verified**: CI Run #103 (`6d9b96b`) passed (`UnifiedAppearanceTest`: 7/7, `RefinementAndMigrationTest`: 4/4, `lintDebug`: 0 errors).
- **Failed**: None
- **Remaining**: Physical device visual verification.
- **Next phase**: Phase 3 — Profile Image Picker Crash Fix

---

## PHASE 3 — SUCCESS
- **Root Cause Identified**:
  1. Unprotected `PickVisualMedia.launch(...)` without `try/catch` or `OpenDocument`/`GetContent` fallback in `ObsidianScreens.kt`, `NeonScreens.kt`, and `LuminaScreens.kt` (throws `ActivityNotFoundException` on devices without Google Play Services / system Photo Picker).
  2. Triple `ContentResolver.openInputStream(sourceUri)` calls in `AvatarImageHelper.saveDownsampledAvatar(...)` (fails with `SecurityException`/`FileNotFoundException`/null on transient single-use provider URIs), deleting previous avatar files *before* new JPEG compression succeeded, lacking a source byte cap (25 MiB) and full 8-tag EXIF orientation handling.
  3. Missing `AppLockManager.suppressNextRelockForSystemActivity()` in `VertexScreens.kt`, `ObsidianScreens.kt`, `NeonScreens.kt`, and `LuminaScreens.kt`, plus non-saveable (`remember`) dialog/sheet states lost on Activity recreation.
- **Completed**:
  - Rebuilt `AvatarImageHelper.kt` with single-pass bounded stream copy (`MAX_SOURCE_BYTES = 25 MiB`), safe `computeInSampleSize`, full 8-tag EXIF orientation transform, atomic write/verify before removing prior avatars, and structured `AvatarSaveResult`.
  - Created `UniversalProfileAvatarPicker.kt` (`rememberUniversalProfilePhotoController`) providing a unified Profile Photo action menu (Choose/Replace, View, Remove), `PickVisualMedia` -> `OpenDocument` -> `GetContent` compatibility fallback chain, `rememberSaveable` state across Activity recreation, `AppLockManager` suppression, and clear error feedback.
  - Integrated across all 5 themes (`HomeScreen.kt`, `VertexScreens.kt`, `ObsidianScreens.kt`, `NeonScreens.kt`, `LuminaScreens.kt`).
  - Added `AvatarImageHelperTest.kt` unit tests.
- **Verified**: CI Run #103 (`6d9b96b`) passed (`AvatarImageHelperTest`: 3/3 passed, `lintDebug`: 0 errors).
- **Failed**: None
- **Remaining**: Physical device gallery/Activity recreation verification.
- **Next phase**: Phase 4 — Universal Theme-Aware In-App Widget System

---

## PHASE 4 — SUCCESS
- **Completed**:
  - **4.1 Universal Widget Engine**: Added `WidgetModels.kt` and `UniversalWidgetLayoutEngine.kt` with an authoritative 35-widget `WidgetType` registry, responsive 2-col/4-col `packIntoRows` grid validator, size validation, explicit distinction between uninitialized vs intentionally cleared dashboards, and DataStore persistence (`universalWidgetWorkspaceJson` in `PreferencesDataStore.kt`, automatically included in `BackupManager`).
  - **4.2 Theme-Aware Widget Styling**: Built `UniversalWidgetTheme.kt` deriving native tokens for all 5 retained editions (`Basic`, `Vertex`, `Obsidian`, `Neon`, `Lumina`), respecting Dark/Light mode, Lite Mode, and Reduced Motion.
  - **4.3 Universal Widget Library (35 Types)**: Built `UniversalWidgetRenderer.kt` backed by real Room/DataStore records and live interactive actions (`DAILY_PROGRESS`, `TODAYS_HABITS`, `TODAYS_TASKS`, `EXECUTION_SCORE`, `CURRENT_STREAK`, `BEST_STREAK`, `WEEKLY_PROGRESS`, `MONTHLY_PROGRESS`, `ANNUAL_PROGRESS`, `MINI_CALENDAR`, `DAILY_GRID`, `HEATMAP`, `FOCUS_TIMER`, `FOCUS_SUMMARY`, `GOALS`, `ROUTINES`, `UPCOMING_PLANS`, `TOP_THREE_PRIORITIES`, `QUICK_ACTIONS`, `DAILY_QUOTE`, `JOURNAL_SHORTCUT`, `DAILY_DEBRIEF`, `MOOD_TRACKER`, `SLEEP_TRACKER`, `WATER_TRACKER`, `ENERGY_TRACKER`, `SCREEN_TIME_TRACKER`, `CUSTOM_TRACKER`, `HABIT_CONSISTENCY`, `WEEKLY_REVIEW`, `DATE_AND_TIME`, `PERSONALIZED_GREETING`, `CUSTOM_TEXT`, `DECORATIVE_SPACER`, `CUSTOM_IMAGE`).
  - **4.4–4.11 iOS-Inspired Edit Mode, Drag-and-Drop, Resize Handle, Undo/Redo, Gallery, Advanced Customization & Multi-Tab Integration**: Built `UniversalWidgetGridHost.kt`, `UniversalWidgetGallerySheet.kt`, and `UniversalWidgetCustomizationSheet.kt`, provided real data/actions via `ExecutingAppShell.kt`, and wired `UniversalWidgetSectionSlot` across all 5 themes (`Basic`, `Vertex`, `Obsidian`, `Neon`, `Lumina`) and all 4 major scopes (`HOME`, `TASKS`, `PLAN`, `INSIGHTS`).
  - **Unit Tests**: Added `UniversalWidgetLayoutEngineTest.kt`.
  - **Protected Navbar**: Verified `LiquidGlassNavBar.kt`, `LiquidGlassView.kt`, and `EditionFloatingPillShell.kt` remain untouched.
- **Verified**: CI Run #103 (`6d9b96b`, prerelease `preview-103`) passed 56/56 unit tests (`UniversalWidgetLayoutEngineTest`: 5/5), `lintDebug` (0 errors), `assembleDebug`, and `assembleRelease`.
- **Failed**: None
- **Remaining**: On-device interactive UI testing.



