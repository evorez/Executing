# EXECUTING 2.0 — Complete Product Evolution · Implementation Tracker

Single source of truth for the 2.0 requirement audit. One row per requirement ID from the
product spec. Statuses follow the VERIFY-01 vocabulary and may only move when the evidence
column names a commit, a test, or a CI run.

Statuses: `IMPLEMENTED AND VERIFIED` · `PARTIALLY VERIFIED` · `DEVICE TEST REQUIRED` ·
`PARTIALLY IMPLEMENTED` · `BLOCKED` · `NOT IMPLEMENTED` · `NOT APPLICABLE`

| ID | Requirement (summary) | Phase | Status | Evidence / notes |
|----|----------------------|-------|--------|------------------|
| AUDIT-01 | Audit codebase, record baseline, create checkpoint + tracker | 1 | IMPLEMENTED AND VERIFIED | `docs/EXECUTING-2.0-TRACKER.md`; tag `v2.0-baseline`; audit notes below |
| DESIGN-01 | Centralized design tokens (color, type, spacing, radii, motion) | 1 | PARTIALLY IMPLEMENTED | `EvoTokens.kt` + `ExecutingTokens.kt` exist; semantic state/elevation tokens and usage audit pending |
| NAV-01 | Liquid-glass navigation + gesture engine IDLE→PRESSED→DRAGGING→SETTLING, commit once, Settings → Navigation & Effects | 1 | NOT APPLICABLE | User decision (2026-12-11): the floating glass pill was removed for good and replaced by an opaque full-width bottom dock (`DockNavigation.kt`). The draw-phase gesture engine stays (Pressed/Dragging/Settling, commit once on release); no lens, glass, haptics or refresh-rate settings |
| PERF-01 | 60/90/120Hz targets, caching, performance settings | 1 | PARTIALLY IMPLEMENTED | Navigation motion is applied in the draw phase from one frame (no per-frame recomposition); backdrop samples are cropped and cached. No refresh-rate hint or performance settings (removed with the lens by user decision), no frame-budget tests |
| THEME-01 | Obsidian AMOLED / Evorez Dark / Paper Ledger / System + 5 accents (Crimson default) | 1 | PARTIALLY IMPLEMENTED | 6 themes + 13 legacy accents exist; Obsidian label, 5 new accents, Crimson default pending |
| FONT-01 | 5 styles (Modern/Notebook/Editorial/Terminal/Neo) + Font Studio | 1 | NOT IMPLEMENTED | Only Space Grotesk + Inter bundled; 4 new OFL families + studio pending |
| HOME-01 | Dashboard hierarchy, Next Up, Home & Layout settings | 2 | PARTIALLY IMPLEMENTED | `homeWidgetOrder`/`homeHiddenWidgets` stored but not rendered; Next Up widget pending |
| HABIT-01 | Grid states incl. skipped, manage improvements, Habit Detail (heatmap/streaks) | 2 | PARTIALLY IMPLEMENTED | Grid + manage exist; no SKIPPED status, no detail screen |
| ROUTINE-01 | Routine building & applying improvements | 2 | PARTIALLY IMPLEMENTED | Time-block templates + instantiator exist; routine UX pending |
| PLAN-01 | Timeline blocks, drag-drop, templates, journal, weekly review | 2 | PARTIALLY IMPLEMENTED | Timeline, journal, weekly review exist; block drag-drop pending |
| FOCUS-01 | Focus mode | 2 | NOT IMPLEMENTED | No focus session UI |
| STATS-01 | Score audit 50/30/20, heatmaps, streaks | 3 | PARTIALLY IMPLEMENTED | `HomeMetrics.dailyExecution` implements 50/30/20; heatmap + audit tests pending |
| DISCIPLINE-01 | Discipline features | 3 | PARTIALLY IMPLEMENTED | Discipline template seeding exists; discipline model pending |
| DEBRIEF-01 | Daily debrief | 3 | NOT IMPLEMENTED | No debrief flow |
| COMEBACK-01 | Comeback after missed days | 3 | NOT IMPLEMENTED | No comeback flow |
| TEMPLATE-01 | Template management | 3 | PARTIALLY IMPLEMENTED | Seed + instantiator exist; save/apply/manage UI pending |
| WIDGET-01 | Glance home-screen widget | 3 | NOT IMPLEMENTED | No app widget |
| NOTIFY-01 | Notification improvements | 3 | PARTIALLY IMPLEMENTED | Morning/night local reminders exist; per-type controls pending |
| REPORT-01 | Shareable report | 4 | NOT IMPLEMENTED | No share flow |
| SETTINGS-01 | Settings hub restructure | 4 | PARTIALLY IMPLEMENTED | Grouped hub exists; Font Studio + Navigation & Effects pending |
| DATA-01 | Migrations, versioned backup, app lock | 4 | PARTIALLY IMPLEMENTED | DB v1 fail-closed, backup schemaVersion 1, PIN lock exist; migration tests + backup versioning pending |
| ACCESS-01 | Accessibility | 4 | PARTIALLY IMPLEMENTED | 48dp targets, content descriptions in places; audit pending |
| ARCH-01 | Architecture boundaries | 4 | PARTIALLY IMPLEMENTED | Repository + DAO split exists; some screens read DAO directly |
| QA-01 | Test suite & QA pass | 5 | PARTIALLY IMPLEMENTED | 25 unit test classes + Robolectric smoke harness; 2.0 coverage pending |
| VERIFY-01 | Requirement-by-requirement verification + release report | 5 | NOT IMPLEMENTED | Final audit + 10 mandatory answers pending |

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
| 2026-12-11 | pending | Navigation: user decision final - floating pill deleted, opaque full-width dock added (`DockNavigation.kt`, draw-phase pill engine kept, no glass) |
