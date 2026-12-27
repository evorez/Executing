# PHASE P1-B10.0.6 — SMART HABIT EXPERIENCE, GUIDED ROUTINES & PERSONAL INTELLIGENCE

**Branch:** `arena/bce92a81-executing`  
**Baseline Commit:** `860e9bb52d7ea56b766a8198a1e68b2af9510517`  
**Mode:** Workspace-only implementation phase (no commit push, no CI dispatch, no release build, no version bump)

---

## Batch A — Guided Routines & Individual Habit Customization
- [x] Room v5 → v6 schema & non-destructive `MIGRATION_5_6` (`HabitEntity`, `RoutineEntity`, `RoutineHabitCrossRef`)
- [x] `GuidedRoutineEngine`: monotonic elapsed-time state machine, manual/timed steps, auto-next, transition countdown, pause/resume/skip/previous/stop/+1 min extra time, process-death & reboot recovery, duplicate XP/streak/completion prevention, partial duration credit, Focus coordination
- [x] `GuidedRoutineForegroundService`: background & lockscreen notification controls (`Play/Pause`, `Skip`, `Stop`) using existing `FOREGROUND_SERVICE_SPECIAL_USE` / `FOCUS_CHANNEL_ID` (no new permissions)
- [x] `RoutinesScreen`: Guided Mode editor (per-step timed/manual & custom duration, auto-next, countdown, haptics/sounds) & upgraded Guided Routine Runner UI (step progress ring, overall progress, remaining ETA, next-step preview, completion summary)
- [x] `HabitCustomizationCatalog` & `HabitAppearancePicker`: emoji picker (search, recent, categories, native Unicode), icon selector (reusing existing drawables/vectors), color swatches (theme default + curated swatches without visible color names + custom color picker + recent colors + reset + live preview)
- [x] Apply habit emoji/icon/color consistently across `TaskIconTile`, `HomeScreen`, edition screens, `HabitDetailScreen`, `QuickLogBottomSheet`, `RoutinesScreen`, `StatsScreen`, `CalendarScreen`, `UniversalWidgetBoard`, `FocusSheetsAndDialogs`, and `TaskEditorSheet` + edition habit creators

## Batch B — Vs Past You & At-Risk Habit Predictor
- [x] `VsPastYouEngine`: private equivalent-elapsed-period comparison (`Current Week vs Previous Week`, `Current Month vs Previous Month`, `Last 7 Days vs Preceding 7 Days`, `Last 30 Days vs Preceding 30 Days`), zero-denominator safety, relative % vs percentage-point delta, scheduled/rest/pre-creation date exclusion, insufficient-data state
- [x] `AtRiskHabitEngine`: documented deterministic local scoring (`Stable`, `Watch`, `At Risk`), minimum history guard, archived/paused/completed exclusion, rest-day awareness, dismiss/snooze support, quiet-hours-aware optional alert
- [x] `StatsScreen` integration + optional compact Home/Insights widget support without Home clutter

## Batch C — Friendly Welcome Back & Persona Starter Packs
- [x] Extend `ComebackEngine` with 7+ day genuine foreground inactivity trigger (`lastForegroundVisitEpochMs` tracked in `MainActivity` foreground only), clock/timezone safety, single-prompt-per-gap guard, App Lock respect, disable option
- [x] `WelcomeBackSheet`: "Continue where I left off", "Fresh Start" (preserves all history/goals/ranks/rewards/backups/habits; allows voluntary today plan simplification), "Maybe Later"
- [x] `PersonaStarterPacks` in `BuiltInTemplates`: Student, Developer, Fitness, Creator, Minimalist, Build Your Own — integrated into `TemplatesScreen` & `OnboardingScreen` with preview, individual selection, inline editing (name/target/schedule), duplicate prevention, and transactional import

## Batch D — Per-Habit Notification Sounds, Quiet Hours & Morning Summary
- [x] Per-habit sound preference (`DEFAULT`, `SILENT`, bundled cues, system ringtone picker with `takePersistableUriPermission` where supported, fallback on unavailable/restored URI, preview, reset, optional vibration) without channel proliferation or broad storage permission
- [x] Quiet Hours extension: weekday mask, overnight interval hardening, Morning Summary toggle + delivery time, consolidated missed eligible reminders without bulk sound blasts, exclusion of completed/skipped items, reboot/timezone preservation, Focus foreground preservation

## Batch E — Shareable Execution Flex Card
- [x] `ExecutionFlexCardGenerator`: 1080×1920 Story, 1080×1080 Square, 1080×1350 Portrait; 7 categories; 6 distinct edition templates (Classic, Vertex, Neon, Lumina, Mochi, Aura); Light/Dark/AMOLED + custom accent; privacy defaults (habit names hidden by default, zero journal/notes/app-usage leaks)
- [x] `ExecutionFlexCardSheet`: live preview, customize toggles, MediaStore/SAF Save Image & FileProvider Share Sheet, bitmap recycling & temp cache cleanup

## Batch F — Daily Quotes
- [x] Compact bundled `daily_quotes.json` / catalog with >= 365 genuinely distinct original quotes across 8 categories (Discipline, Consistency, Focus, Resilience, Growth, Learning, Patience, Self-control)
- [x] `DailyQuoteEngine`: deterministic local-calendar-day selection, zero immediate repetition, favorites, copy, share, optional refresh, hide toggle
- [x] Compact 2–3 line Daily Quote footer across all 6 edition Home tabs

## Batch G — Integration, Backup/Migration, Regression Tests & Local Verification
- [x] Update `BackupManager` (preserve v1/v2 & encrypted/unencrypted compatibility, sanitize transient guided/welcome-back/missed-reminder runtime state, graceful missing custom sound URI fallback)
- [x] Comprehensive behavioral unit tests (`P1b1006SmartIntelligenceTest.kt`) & Android instrumentation tests (`P1b1006PlatformAndUiInstrumentedTest.kt`)
- [ ] Local Gradle compilation, unit tests, instrumentation test compilation, and `lintRelease` verification (sandbox has no JDK/Android SDK; deferred to CI/local Android runner)
- [x] Update checkpoint & deliver final workspace-only report
