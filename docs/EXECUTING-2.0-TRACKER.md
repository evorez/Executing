# EXECUTING 2.0 — Complete Product Evolution · Implementation Tracker

Single source of truth for the 2.0 requirement audit. One row per requirement ID from the
product spec. Statuses follow the VERIFY-01 vocabulary and may only move when the evidence
column names a commit, a test, or a CI run.

Statuses: `IMPLEMENTED AND VERIFIED` · `PARTIALLY VERIFIED` · `DEVICE TEST REQUIRED` ·
`PARTIALLY IMPLEMENTED` · `BLOCKED` · `NOT IMPLEMENTED` · `NOT APPLICABLE`

| ID | Requirement (summary) | Phase | Status | Evidence / notes |
|----|----------------------|-------|--------|------------------|
| AUDIT-01 | Audit codebase, record baseline, create checkpoint + tracker | 1 | IMPLEMENTED AND VERIFIED | This tracker; tag `v2.0-baseline` at `e9f666e`; audit notes below |
| DESIGN-01 | Centralized design tokens (color, type, spacing, radii, motion) | 1 | PARTIALLY VERIFIED | `EvoTokens.kt` + `ExecutingTokens.kt` hold colour/type/spacing/radii/motion/elevation tokens; contrast and type-scale tests run in CI. A screen-by-screen audit that no raw colours bypass the tokens was not done |
| NAV-01 | Liquid-glass navigation + gesture engine IDLE→PRESSED→DRAGGING→SETTLING, commit once, Settings → Navigation & Glass | 1 | IMPLEMENTED | Restored by user decision (2026-12-09): `GlassNavigation.kt` renders one floating capsule with a single selection lens, `GlassBackdropHost` supplies the page sample, and `NavController` keeps `committedIndex` separate from the drag position so a drag never navigates. Settings → Navigation & Glass exposes material, glass intensity, animation intensity, graphics quality, labels, haptics and reduced motion. Geometry, lens rest position, drag tracking and commit-on-release are covered by `EvoLayoutGeometryTest`; on-device optical fidelity is not |
| PERF-01 | 60/90/120Hz targets, caching, performance settings | 1 | PARTIALLY IMPLEMENTED | Navigation motion is applied in the draw phase from one frame (no per-frame recomposition; no loop while dragging). No frame-budget tests and no performance settings (removed by user decision) |
| THEME-01 | Themes and accents | 1 | IMPLEMENTED AND VERIFIED | User decision (2026-12-12): exactly three themes (AMOLED, Paper, System) and five accents (bright red, green, blue, golden, purple). Removed themes and accents still decode: a removed dark theme resolves to AMOLED, a removed accent snaps to the nearest of the five, and nothing is written back until the user saves (`UiSettingsRepository.decode`, `EvorezThemeTest.removedThemesDecodeOntoTheRemainingChoices`, `UiSettingsTest.everyThemeAndAccentKeepsAccessibleTokenContrast`). Visual check on a device is still pending |
| FONT-01 | Fonts + Font Studio | 1 | IMPLEMENTED AND VERIFIED | User decision (2026-12-12): three styles only (Default, Notebook, Serif) with Space Grotesk, Inter, Patrick Hand and Source Serif 4 bundled; IBM Plex Mono and Manrope assets and licences removed. Old keys (Terminal, Neo, Tech Mono, System, Serif, Script) still resolve to a shipped family (`AppearanceTest`, `AppFontStyle.normalize`). Rendering on a device is still pending |
| HOME-01 | Dashboard hierarchy, Next Up, Home & Layout settings | 2 | PARTIALLY VERIFIED | `homeWidgetOrder`/`homeHiddenWidgets` stored (schema v2) and rendered as reorderable/hideable widgets; `HomeMetricsTest`, `UiSettingsTest`. The reorder drag and hide controls were not exercised on a device |
| HABIT-01 | Grid states incl. skipped, manage improvements, Habit Detail (heatmap/streaks) | 2 | PARTIALLY VERIFIED | SKIPPED state (neutral for completion and streaks), Habit Detail screen with heatmap/streaks, manage list; `HabitStatsTest`, `Phase4LogicTest`. Detail-screen flows on a device are pending |
| ROUTINE-01 | Routine building & applying improvements | 2 | PARTIALLY IMPLEMENTED | Weekday/weekend time-block templates can be saved, applied and deleted (`saveTemplateRows`, `instantiate`), `RoutineProgressCard` shows the day against them. No dedicated routine-building flow and no routine-specific test |
| PLAN-01 | Timeline blocks, drag-drop, templates, journal, weekly review | 2 | PARTIALLY VERIFIED | Timeline drag-drop through `moveTimeBlock` (DAO `timeBlocksOnce`), templates, journal, weekly review; `Phase4LogicTest`. Block dragging on a device is pending |
| FOCUS-01 | Focus mode | 2 | PARTIALLY VERIFIED | `FocusSheet` (15/25/45 min), day-scoped `addFocusMinutes`, completing a session completes the focused block; focus-clock test. The sheet on a device is pending |
| STATS-01 | Score audit 50/30/20, heatmaps, streaks | 3 | IMPLEMENTED AND VERIFIED | `HomeMetrics.weekBreakdown` is an exact 50/30/20 split over seven days; `Phase4LogicTest.weekBreakdownAppliesFiftyThirtyTwenty`; 12-week heatmap |
| DISCIPLINE-01 | Discipline features | 3 | IMPLEMENTED AND VERIFIED | A discipline day needs 80% of active, non-skipped habits; today joins the streak only when qualified; `Phase4LogicTest` day/streak tests |
| DEBRIEF-01 | Daily debrief | 3 | DEVICE TEST REQUIRED | `DebriefSheet` with append-only saves; the night reminder deep-links to it (`EXTRA_OPEN_DEBRIEF`). No automated test |
| COMEBACK-01 | Comeback after missed days | 3 | DEVICE TEST REQUIRED | `ComebackCard` appears after 3 or more days without data. No automated test |
| TEMPLATE-01 | Template management | 3 | PARTIALLY VERIFIED | Discipline template seeding, save/apply/delete of time-block templates and template management in Settings exist. Flows on a device are pending |
| WIDGET-01 | Glance home-screen widget | 3 | DEVICE TEST REQUIRED | Glance home-screen widget (`ExecutingWidget.kt`) builds and is covered by the manifest; launcher rendering was not tested |
| NOTIFY-01 | Notification improvements | 3 | DEVICE TEST REQUIRED | Morning and night reminders with per-type enable/hour/minute; the night reminder opens the debrief. Delivery on a device was not tested |
| REPORT-01 | Shareable report | 4 | PARTIALLY VERIFIED | `ReportBuilder.weekReport` (score, 50/30/20, habits, Top 3, sleep/mood, streaks, discipline days) is unit-tested; the `ACTION_SEND` chooser was not exercised on a device |
| SETTINGS-01 | Settings hub restructure | 4 | PARTIALLY VERIFIED | Grouped hub with 12 pages: Appearance & Themes, Navigation & Glass, Font Studio, Text size, Home & Layout, Tracker defaults, Local reminders, Privacy & Security, Your data, Advanced, About. The global Motion page stays removed by user decision; reduced motion now follows the system animator setting (`MotionPreferences.rememberReducedMotion`) and can additionally be forced for the navigation bar only. Navigation between pages is not covered by an automated test |
| DATA-01 | Migrations, versioned backup, app lock | 4 | PARTIALLY VERIFIED | Backup format version 1 and UI-settings schema v2 decode older blobs (`ignoreUnknownKeys`; `UiSettingsTest` v1-blob and backup tests). Room stays at v1 because no table changed in 2.0, so no Room migration was needed and no migration test harness exists. App lock re-locks on `ON_STOP`; not device-tested |
| ACCESS-01 | Accessibility | 4 | PARTIALLY VERIFIED | Every theme x accent is held to 4.5:1 in tests, nav targets are at least 48dp in the geometry test, heatmap canvases carry content descriptions. A full TalkBack pass was not done |
| ARCH-01 | Architecture boundaries | 4 | PARTIALLY VERIFIED | `docs/ARCHITECTURE.md` records the layers and five rules; nothing enforces them in CI |
| QA-01 | Test suite & QA pass | 5 | IMPLEMENTED AND VERIFIED | 29 test files, 94 tests, run on every push; green on run 48853341599 (`03c90b6`) |
| VERIFY-01 | Requirement-by-requirement verification + release report | 5 | IMPLEMENTED AND VERIFIED | Every row above was re-checked against the code and CI on 2026-12-11; release report in `docs/EXECUTING-2.0-REPORT.md`. Rows marked DEVICE TEST REQUIRED are the open verification work |

## Baseline audit (2026-12-09, commit `1640608`)

- App: 88 Kotlin files, ~17.4k lines. Room DB v1 (`exportSchema = false`, no migrations,
  fail-closed builder). DataStore settings split between `Settings` (behaviour) and `UiSettings`
  (visual, schemaVersion 1). Backup payload schemaVersion 1.
- Navigation: floating liquid-glass capsule with backdrop sampling, lens spring, and a
  single frame loop; `LensPhase` already models Idle/Pressed/Dragging/Settling and only writes
  `committedIndex` on release/tap.
- Home: greeting, hero, progress ring, 3 stat tiles, habit list, quick actions, mood, mantra.
  Widget order/hidden preferences exist in `UiSettings` but the screen renders a fixed order.
- Habits: week/month grid, overview, manage list. Statuses are DONE/MISSED only (no SKIPPED).
- Plan: date navigator, mood chart, sleep/water, time blocks, top-3, other tasks, journal,
  weekly review.
- Insights: week/month/year period selector, week hero + sparkline, goals, trackers,
  weekly review; score = habits 50% + top-3 30% + mood/sleep/water 20%.
- Data safety: no INTERNET permission, no analytics/ads/account, backups are local files,
  app lock is a 4-digit PIN (PBKDF2) with optional secure flag.
- Gaps: no widget, no share report, no focus/debrief/comeback, no habit detail screen,
  no SKIPPED status, no drag-drop blocks, fonts limited to two families, no migration tests.

## Change log

| Date | Commit | Summary |
|------|--------|---------|
| 2026-12-09 | `e9f666e` | Baseline checkpoint + tracker created (tag `v2.0-baseline`) |
| 2026-12-09 | `4996e88` → `2bba823` | Phases 1–4 implemented and fixed against CI; green run 48834616526 on `2bba823` |
| 2026-12-11 | `dd62541` | Navigation: dock-style capsule restored by user decision; floating glass pill, its settings and tests removed. CI run 48841995882 green |
| 2026-12-11 | `2432773` | Navigation: glass-only capsule brought back by user decision (the dock capsule lagged on heavy tabs); `GlassNavigation.kt` replaces the dock. CI run 48844671232 green |
| 2026-12-11 | `23c12e2` | Navigation: user decision final - floating pill deleted, opaque full-width dock added (`DockNavigation.kt`, draw-phase pill engine kept, no glass). CI run 48847390103 green |
| 2026-12-11 | `23c12e2` | VERIFY-01: every row re-audited against code and CI; release report written |
| 2026-12-09 | this change | NAV-01 reopened by user decision: the floating liquid-glass capsule is back as `GlassNavigation.kt` with one real selection lens (magnified backdrop sample on API 31+), draw-phase tracking, commit-on-release, and Settings → Navigation & Glass (material, glass intensity, animation intensity, graphics quality, labels, haptics, reduced motion). `UiSettings` schema v3 adds the nav fields with defaults, so v1/v2 payloads still decode. This row supersedes the three deletion rows above |
