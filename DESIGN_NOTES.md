# EXECUTING Glass — Phase 1 audit & foundation

- **Detected stack:** native Kotlin 2.0.21 + Jetpack Compose Material 3, JVM 17, AGP 8.7.3, Room 2.6.1/KSP, Preferences DataStore, AlarmManager, SAF; no PWA/web layer exists.
- **Runtime boundary:** `MainActivity`/`ExecutingApplication` → `AppContainer`; repositories and Room `executing_ledger.db` v1, PBKDF2 PIN and optional biometrics/FLAG_SECURE remain unchanged.
- **Offline contract:** no `INTERNET` permission, analytics, paid assets, remote fonts or runtime downloads; glass blur is platform-rendered and all assets ship locally.
- **Navigation:** four existing destinations (Today, Habits, Trackers, Review) plus header Customize; wide two-page spread retained; onboarding and lock remain outside the pill.
- **Today:** day/week switchers, six-tag time blocks, live NOW, weekday/weekend templates, load/save/edit, Top 3, swipe/delete/rollover tasks, lined notes, mood/sleep/water strip, editable mantra.
- **Habits:** split 1–15/16–month-end and continuous grids, sticky labels, check/cross/time/value cells, archive-safe history, streaks, monthly completion, reorder/manage/edit habits.
- **Trackers:** clean 5/raw 6 editable-label mood plot, 0–12h sleep bars/target, split water-droplet grids, day popovers, monthly averages and water-goal automation.
- **Review:** ISO week navigation, computed execution/streak/sleep/mood/Top 3 scorecard, custom counters/defaults, three reflections, monthly/yearly/life goals, settings visibility.
- **Settings:** legacy appearance plus tracker defaults, reminder times, notification permission, PIN/device credential, secure flag, JSON export/import and local-data explanation.
- **Room `habits`:** `id`, `title`, `icon`, `sortOrder`, `cellMode`, `targetHint`, `isArchived`, `createdAtEpochDay`, `archivedAtEpochDay`, `valueFirst`.
- **Room `habit_logs`:** composite `habitId`+`epochDay`; `status`, `shortValue`; foreign-key cascade and day/habit indexes.
- **Room `time_block_templates`:** `id`, `isWeekend`, `startTime`, `endTime`, `title`, `colorTag`, `sortOrder`; weekday/weekend seeded plans.
- **Room `daily_time_blocks`:** `id`, `epochDay`, `startTime`, `endTime`, `title`, `colorTag`, `isCompleted`, `sortOrder`.
- **Room `daily_tasks`:** `id`, `epochDay`, `slotType` (TOP3_1…3/OTHER), `title`, `isCompleted`, `sortOrder`; repository rollover/toggle/reorder behavior retained.
- **Room `daily_notes`:** `epochDay` key plus `notesText`, nullable `moodScore`, nullable `sleepHours`, `waterGlasses`.
- **Room `weekly_reviews`:** `isoYear`+`isoWeek`; `workedWell`, `challenges`, `nextWeekFocus`, `customMetricsJson`.
- **Room `goals`:** `id`, `scope`, `yearMonth`, `title`, nullable target/current values, `unit`, `isCompleted`, `sortOrder`.
- **Legacy DataStore `executing_settings`:** theme, font/text size, habit view, mood scale/labels, water goal, sleep target, water automation, spread, onboarding, mantra, lock/PIN/secure flag, reminders, default counters.
- **New DataStore `ui_settings`:** versioned `ui_settings_json` only (`UiSettings.schemaVersion = 1`); theme, accent, glass quality/blur/tint/rim/refraction/saturation/noise, font family/scale, ambient, Auto result.
- **Backup v1:** all Room entities plus `SettingsSnapshot`; new nullable `settings.uiSettings` is optional, so old imports retain the current visual theme and new exports round-trip it.
- **Design tokens:** radii 12/20/28/pill, 4pt spacing, 120/220/380ms, 0.96 press scale, AMOLED true black, Midnight, Graphite, Paper/light and System themes, emerald default and 12 accents.
- **Typography/icons:** bundled Space Grotesk (display), Inter (body), JetBrains Mono (numerals); legacy Android/Serif/Notebook/Script choices retained; local Lucide ISC / Feather MIT path vectors at one 2px stroke.
- **Glass budget:** L1 quiet inline, L2 fake-glass cards, L3 real API31+ backdrop blur only on floating pill/scrolled header; static radial ambient, gradient rims, fine noise and translucent fallback.
- **Auto quality:** one measured startup frame-pacing probe with persisted result/toast and manual Auto/Full/Lite/Off override; API<31 uses Lite; `Glass Off` removes translucency.
- **Phase 1 changes:** new tokens, UiSettings store/migration, ambient host, L1/L2/L3 primitives, four-tab floating pill, collapsing glass header, Customize v1, backups/settings synchronization.
- **P1 build:** versionCode 5 / versionName 1.2; clean offline `testDebugUnitTest assembleDebug` passes 34 tests; debug APK has no INTERNET permission.
- **Verification boundary:** unit/token/Robolectric launch/draw checks are code evidence only; real blur, contrast, touch feel and 200% layout still require physical-device visual sign-off.

## Phase 2 — screens, Home and Quick Add

- **Navigation:** five destinations now include Home as the fifth tab; Today remains the launch destination. The detached round Quick Add FAB opens a real sheet for tasks, time blocks, habits and mood/sleep/water check-ins; keyboard/IME and gesture insets are respected.
- **Home widgets:** greeting, explained Execution Score (50% habits + 30% Top 3 + 20% logs), weekly focus, Top 3, Now/Next, quick logs, streak, 12-week heatmap, seven day rings, observation-only local insights, and daily intention. A layout sheet reorders/hides widgets.
- **Home storage:** widget order/visibility are new defaulted fields in versioned `ui_settings` (`homeWidgetOrder`, `homeHiddenWidgets`); no Room schema change. Daily intention uses two new `executing_settings` keys (`daily_intention_day`, `daily_intention_text`) and optional `SettingsSnapshot` fields so JSON backup/restore preserves it. Insights stay locked until 14 recorded days and describe observations only.
- **Today:** glass week strip with per-day completion rings and year/month popover; sticky controls; timeline now-line through the active block; real empty state; swipe-to-delete plus explicit reorder controls for other tasks. Existing templates, Top 3, notes, check-ins, mantra and rollover behavior remain.
- **Habits:** glass month switcher with swipe and month popover, sticky controls, animated cell state colours, starter-habit chips and a real empty state. Split/continuous sheets, sticky habit labels, value keypad, archive-safe history and management are unchanged.
- **Trackers:** glass month controls, rounded/gradient sleep bars, accent mood path/points, brighter water droplets and a real empty state. Mood/sleep/water editing, scales, labels, targets and automation are unchanged.
- **Review:** hero Execution Score ring with grade/trend/seal, eight-week execution sparkline, existing computed scorecard/counters/reflections/goals/settings; week scoring averages the same transparent daily formula.
- **P2 tests:** `HomeMetricsTest` covers weights, archive/future filtering, weekly averaging, widget order/visibility normalization, 14-day insight gating, and backup round-trip of Home layout + intention. `GlassHomeUiSmokeTest` composes/draws the fifth-tab dashboard through Robolectric.
- **P2 build:** versionCode 6 / versionName 1.3. CI `testDebugUnitTest assembleDebug` passes 41 tests and publishes the debug APK. Robolectric uses an isolated component activity so duplicate activity chrome cannot affect smoke frames. New UI is code/Robolectric evidence only; physical-device visual, touch, blur and 200% font validation remains a P5/device task.

## Redesign R1 — EVOREZ design system, navigation and brand

- **Prerequisites checked:** `MoodScale` is the shared mood source; month charts are horizontally scrollable; habit rows use fixed 52dp geometry; loading states wait for the first Room emission; the five scorecard tiles wrap 3+2; Full Discipline onboarding instantiates the current day’s template.
- **Themes:** fresh installs default to Evorez Dark; Paper Ledger and System remain available. Saved legacy themes remain renderable. System resolves dark to Evorez and light to Paper Ledger.
- **Tokens/components:** `EvoTokens` is the redesign source. Added opaque `EvoCard`, `ProgressRing`, `StatTile`, `EvoCheckbox`, `TimeChip`, `Chip`, `DeltaPill`, segmented control, red-bar section title, wordmark and original E/slash vector mark.
- **Shell:** four destinations (Home, Habits, Planner, Stats), solid hairline navigation, no pill or centre FAB. Habit taps emit haptics; ring/tab motion respects the system animator scale.
- **Brand/system chrome:** adaptive icon with monochrome layer, Android 12 splash, dark edge-to-edge system bars, Settings footer with live version.
- **Quality:** EVOREZ contrast table is generated by `scripts/evorez_contrast.py`; all required pairs pass 4.5:1 (white on `#E5252A` is 4.54:1). CI passes 45 tests and assembles the debug APK. Version 2.0-r1 / versionCode 7.

## Redesign R2 — Home and Calendar

- **Home:** replaces the old widget dashboard with the EVOREZ Today dashboard: hour-based greeting/subtitle, fixed-height procedural Canvas mountain/red-sun hero, today's habit ProgressRing and `done / active`, conditional percentage-point DeltaPill, Day Streak/This Month %/Goals tiles, real tap/long-press habit rows, View All, three Quick Actions, DailyNote mood sheet and editable mantra with a red “future you.” phrase.
- **Calendar:** opened from the Habits and Stats month bars. Monday-first 42-cell grid supports month/year navigation, green DONE-activity dots, red selected/today rounded square and a day tap that opens Planner on that date. Monthly Summary computes completion, best streak and active-this-month total from Room.
- **Data boundary:** no Room/entity/DAO/backup/schema changes. Calendar and Home use existing habit/log/goal/note flows; mood writes continue through `ExecutingRepository.setMood` to `DailyNoteEntity`.
- **R2 tests:** `EvorezHomeCalendarTest` covers greeting boundaries, delta/no-yesterday behavior, Monday-first leap/year grids, activity dots and monthly summary. Local `testDebugUnitTest assembleDebug` passes 50 tests; version 2.0-r2 / versionCode 8.

## Redesign R5 — Review + Trackers (Stats) and legacy Settings

- **Review:** EVOREZ week navigator with a Today shortcut; Execution Score hero ring with grade, week delta and seal; eight-week sparkline with an accessibility summary; wrapping scorecard tiles; counters, debounced Sunday reflections, Monthly/Yearly/Life goals and the existing Review → Settings panel.
- **Trackers:** shared EVOREZ month navigator, monthly mood/sleep/water tiles, Clean/Raw scale chips, tokenized mood path/points and sleep bars, taller touch-safe day labels/water rows, and the existing mood/sleep/water editors and automation.
- **Legacy Settings:** restyled into the same opaque card/section system with 48dp controls, EVOREZ Dark/Paper/System theme choices, font/size controls, tracker defaults, reminders, privacy and JSON data ownership.
- **Accessibility/data:** 48dp segment targets, checkbox state descriptions, accessible chart summaries and labelled goal actions. No Room, repository, backup or notification changes; the root exposes `initialStatsSection` for deterministic UI coverage.
- **R5 tests:** `StatsMetricsTest` covers empty averages, month-filtered mood points, water-goal days, trend labels and goal formatting. `EvorezStatsUiSmokeTest` renders Review, Trackers and Settings at 360dp with 1.3× text and checks real text/accent pixels on EVOREZ DARK.

## Redesign R6 — cross-screen accessibility and 360dp / 1.3× checks

- **Coverage:** `EvorezCrossScreenUiSmokeTest` renders Home, Habits, Planner, Review, Trackers, Calendar and Customize through the real root at 360dp with 1.3× text, asserting both EVOREZ DARK pixels and non-loading text/accent content.
- **Accessibility:** `EvorezContrastTest` checks primary/secondary text on all opaque surfaces plus accent/status pairs at WCAG AA (≥4.5:1; white on `#E5252A` is 4.54:1). Segment controls expose 48dp targets, goal checkboxes expose checked state, and mood/sleep charts expose content descriptions plus Enter/Space and accessibility-action activation.
- **Remaining HYPOTHESIS:** physical-device visual quality, exact pixel-level clipping/overflow, chart rendering, IME/keyboard feel, swipe/reorder and drag/touch feel still need device sign-off; Robolectric proves composition and draw, not hardware presentation.

## Fix Pass 1 — icons, real glass, habit-grid density

- **Icon root cause:** `PathParser.toNodes()` returns mutable parser-owned storage. Passing it straight to `addPath` made every child share the final parsed path, so multi-part icons rendered only their last stroke. The helper now clears the parser and copies each path. `LucideIcons.All` backs the hidden 24dp diagnostics page (Customize → tap Version seven times).
- **Glass:** EVOREZ DARK no longer forces opaque surfaces. FULL captures the scrolling backdrop for real Android 12+ blur, LITE uses translucent fallbacks and OFF stays opaque. Cards use lighter-top-left translucent gradients with an accent trace and no blur. Scrollable content has in-scroll top/bottom insets so it passes beneath the floating header and pill; a bottom fade and scroll-reactive glass header avoid hard cuts. Active navigation is a filled translucent accent bubble with a soft glow.
- **Appearance control:** Review → Settings → Appearance and top-right Customize expose Auto/Full/Lite/Off and the active mode, including Auto's Lite fallback. Actual hardware blur remains a device check because software tests use the fallback path.
- **Habit grid:** split ranges use 34dp day cells, 48dp rows, an 84dp sticky habit column (76dp compact) and 36dp summary column; full-month mode keeps wider 44dp cells. Cards clip their contents to the 16dp radius.
- **Small fixes:** singular "1 habit contributes" grammar; mood/sleep charts center today on open and use a wider 96dp axis; today tints follow the selected accent rather than the legacy green palette token.

## Fix Pass 2 · Step 0 + P1 — native backdrop repair

- **Blur root cause:** `GlassBackdropHost` recorded an empty sibling while the actual screens were composed outside the recorder. Every floating pill therefore sampled an empty/transparent layer and the sharp screen remained visible through the tint. The recorder now wraps the real content; floating siblings receive that source, in-content glass cannot recursively sample the host, and nested lab surfaces use host-relative crop coordinates.
- **P1 glass:** real blur + saturation remains capped at four backdrop layers, with neutral graphite cards/background (no red card wash), a softer dark tint, 3% grain, top inner highlight, thin bright rim and soft outer shadow. The bottom fade now lives in the captured content instead of covering the backdrop after the fact. The active thumb is neutral until its P2 lens pass; red remains on the active icon/label.
- **Layout:** content reserves the full status-bar + 72dp header band before the greeting, then continues beneath the floating header and pill. The bottom pill stays above the gesture area with a soft captured fade; scroll content retains bottom clearance to avoid nav/gesture text collisions.
- **Glass lab:** Appearance → Glass → tap the heading seven times. It shows FULL/BLUR/SOLID with reason, engine/Android/API data, native capability probes, plain blur over stripes, optional saturation, an AGSL displacement specimen, and five-second active-pill scroll p50/p95. The specimens isolate the native path; FULL/lens claims remain gated until the production phase enables them. The lab also reads existing Room counts and the reported missing rows without writing.
- **Data diagnosis/safety:** package `com.executing.app`, Room file `executing_ledger.db`, DataStore `executing_settings` and Room schema version 1 are unchanged in P1; no habit/entity/DAO/backup schema changed. `fallbackToDestructiveMigration()` is removed and covered by a test proving an unknown schema fails closed while the existing table survives. The CI signing diagnostic proved the published r7 APK and a fresh debug build of the same r7 source had different signers; the runner's throwaway debug key explains update-incompatible installs and forced uninstall/data loss. Debug builds now use the stable `keystore/executing-debug.p12` identity. The first stable-signed build still requires one final uninstall of an old ephemerally signed APK; export the current ledger first if it contains anything to keep.
- **Verification:** local `testDebugUnitTest assembleDebug` passes 80 tests. Physical-phone blur, AGSL refraction, frame pacing and screenshot appearance remain unverified until the device test; no on-device result is claimed here.
