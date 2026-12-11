# Changelog

All notable changes to **EXECUTING** (by EVOREZ LABS) are documented here.

## [1.0.0] — Initial Native Android Release Implementation
### Added
- **Project Foundation:** Native Kotlin + Jetpack Compose project (`in.evorez.executing`, minSdk 26, targetSdk 35) with Room, DataStore, Navigation Compose, WorkManager, Glance, and BiometricPrompt.
- **Centralized Design System:** 5 base appearances (`Obsidian AMOLED`, `Evorez Dark`, `Paper Ledger`, `Porcelain White`, `System`) and 5 signature accents (`Crimson` default, `Sapphire`, `Amethyst`, `Emerald`, `Golden`) with independent semantic states.
- **Font Studio:** 5 locally bundled open-source fonts (`Inter`, `Patrick Hand`, `Source Serif 4`, `IBM Plex Mono`, `Manrope`) with SIL OFL 1.1 license files, scale multiplier, heading-only font toggle, and notebook journal typography.
- **Floating Liquid Glass Navigation:** Custom single-lens capsule navigation with 1:1 horizontal drag tracking, velocity-aware spring settling, API 33+ AGSL refraction shader, and `Minimal Floating` / `Classic` modes.
- **Habits, Daily Grid & Routines:** Boolean, Numerical, Duration, and Avoidance habits; Daily/Weekdays/Every-N-Days/Weekly/Monthly/Custom schedules & Rest Days; sticky Weekly/Monthly Daily Grid; Habit Details w/ 12-week heatmap; Routines & Sequential Runner.
- **Planner, Calendar & Goals:** Week strip, full month calendar, Top 3 Priorities with explicit user-confirmed rollover, timeline blocks with overlap detection and vertical drag rescheduling, and Goals with milestones and real calculated progress.
- **Personal Execution:** Timestamp-accurate Focus Mode (`Stopwatch`, `Countdown`, `Pomodoro`) with Foreground Service; Notebook Journal with debounced autosave and 6 writing styles; Daily Debrief; Comeback Mode; Mood & Personal Trackers; 9 built-in offline Templates.
- **Intelligence, Notifications, Widgets & Backups:** Annual 52-week heatmap, customizable Execution Score (`50/30/20`), Weekly & Monthly reviews with local PNG/PDF export, 4 Jetpack Glance widgets, quiet-hours-aware reminders, and SHA-256 validated JSON backup/restore + CSV export.
- **Test Suites & Documentation:** Unit tests (Schedule, Streaks, Execution Score, NavPhysics, Overlaps, Focus Timer, Comeback, Room + Backup/Restore), Compose UI test, `MASTER_SPEC.md`, `IMPLEMENTATION_STATUS.md`, `ARCHITECTURE.md`, `TESTING_REPORT.md`, and `README.md`.
