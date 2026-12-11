# EXECUTING — Master Product & Engineering Specification

**Product:** EXECUTING  
**Parent Brand:** EVOREZ LABS (`https://evorez.in`)  
**Product Philosophy:** *Less intention. More execution.*  
**Brand Identity:** *Evolving & Rising*  
**Platform:** Native Android (Kotlin, Jetpack Compose, Material 3 foundation + custom design system)  
**Consolidated From:** Master Specification Parts 1–3 (Sections 1–40 of 40)

---

## Environment Inspection & Build Constraints

Inspected on sandbox host (`Linux e2b.local x86_64`):
- **JDK / Java:** Not installed (`java: command not found`).
- **Android SDK / Gradle / ADB / Emulator:** Not installed in sandbox.
- **Outbound Network Allowlist:** Restricted to `github.com`, `codeload.github.com`, `api.github.com`, `registry.npmjs.org`, `pypi.org`, `files.pythonhosted.org`. Google Maven (`dl.google.com`, `maven.google.com`), Maven Central, and `services.gradle.org` are unreachable from this sandbox.
- **Impact:** Native Kotlin/Compose source code, Gradle build scripts, resources, bundled fonts & licenses, Room schemas/migrations, Glance widgets, WorkManager workers, and JUnit/Compose test suites can be authored completely and validated structurally (syntax/static checks where available via Python/regex/XML validation), while Gradle compilation, APK generation, Robolectric/instrumentation execution, emulator verification, and 120Hz device profiling require a local/CI Android SDK + JDK 17 environment.

---

## Complete Section Ledger (1–40)

### 1. Product Identity
- Name: **EXECUTING**, under **EVOREZ LABS**.
- Philosophy: **Less intention. More execution.** | Brand identity: **Evolving & Rising**.
- Unified personal execution system combining: habit tracking, daily planning, goal management, focus sessions, journaling, personal reflection, routine management, progress analytics, personal productivity, and lifestyle tracking.
- Anti-patterns avoided: manipulative engagement loops, guilt-based messages, unnecessary gamification, addictive design patterns.

### 2. Technology & Architecture
- Native Android in **Kotlin** + **Jetpack Compose** + Material 3 foundation with custom centralized design system.
- Stack: Kotlin Coroutines & Flow, Room (structured local persistence), DataStore Preferences, Navigation Compose, WorkManager, Android Notification APIs, Jetpack Glance (home screen widgets), BiometricPrompt / Device Credential for optional app lock.
- Offline-first, modular, maintainable, efficient, testable, secure, extensible.
- Strict separation of presentation, domain/business logic, and persistence; single authoritative source of truth (Room + DataStore).
- No WebView for core UI, no root required, no paid APIs/subscriptions/ads/external servers.
- Min SDK: **API 26 (Android 8.0)**, Target/Compile SDK: **API 35 (Android 15)**, with compatibility fallbacks for graphical effects (e.g., AGSL `RuntimeShader` / `RenderEffect` on API 33+/31+ vs. custom translucent Canvas/gradient glass on API 26–30).

### 3. Visual Design Philosophy
- Fusion of Apple interaction detail, Nothing OS technical minimalism, Japanese minimalism, modern editorial design, premium notebook aesthetics, and subtle futuristic elements.
- Centralized design system controlling colors, typography, spacing, corner radii, borders, elevation, glass effects, icon sizes, animation physics, and component states.
- Consistent across all themes, fonts, and accessibility settings without layout regressions.

### 4. Application Structure
- **4 Primary Navigation Destinations:**
  1. `Home`
  2. `Habits`
  3. `Planner`
  4. `Stats`
- **Settings:** Accessible via header action.
- **Secondary Screens:**
  - Habit Details
  - Goal Details (and Goals hub)
  - Routine Details (and Routines hub)
  - Focus Mode
  - Journal
  - Calendar (full view + Planner integration)
  - Appearance Studio
  - Font Studio
  - Notifications
  - Backup & Restore
  - Privacy & Security
  - About
  - (Plus Daily Debrief, Comeback Mode, Weekly Review & Execution Reports, Templates)
- Navigation preserves screen state, scroll position, and user inputs.

### 5. Premium Floating Liquid Glass Navigation
- Behavioral reference: MeeTube liquid glass navigation (`yashoncode/meetube`, GPL-3.0 — studied conceptually; 100% original license-clean Kotlin/Compose implementation).
- Resting: Floating capsule container, real backdrop blur where supported (API 31+/33+), reflective edges, adaptive translucent material, theme-aware glass tint, single authoritative active lens, crisp icons & readable labels.
- Touch interaction:
  - Touching selected pill subtly expands the lens.
  - Horizontal drag tracks finger continuously and immediately.
  - During movement: subtle expansion, optical refraction (API 33+ AGSL shader / layered optical highlight fallback), subtle underlying magnification, physical/natural feel, icons & labels remain visible.
  - Release settles smoothly to nearest tab via velocity-aware spring physics.
  - Tap animates same single lens; supports interrupted animations, rapid direction changes, canceled gestures.
  - Committed navigation destination is strictly decoupled from continuous drag position (commit once on gesture end).
  - Kept mounted independently of screen transitions.
- Prohibited defects: duplicate selection backgrounds, grey slabs under glass, two overlapping capsules, ghost indicators, disappearing icons, delayed finger tracking, abrupt teleportation, laggy transitions, competing animation systems, unnecessary screen recomposition.
- Customization: Navigation Style (`Liquid Glass`, `Minimal Floating`, `Classic`), Glass Intensity, Animation Intensity, Adaptive Graphics Quality, Optional Tab Labels, Haptic Feedback, Reduced Motion. Works across Light, Dark, and AMOLED themes.

### 6. Performance & Animations
- Target 60Hz, 90Hz, and 120Hz devices (8.33ms budget at 120Hz) using native Compose frame scheduling (never hardcoded 60FPS loops).
- Minimize recompositions (immutable UI models, derivedStateOf, stable keys), cache expensive drawing resources (Brush/Path/Shader), avoid repeated full-screen bitmap captures, avoid CPU-heavy main-thread blurs, GPU-accelerated rendering where supported.
- Reduced-motion accessibility preference honored globally.
- Adaptive visual quality toggle/auto-tiering for lower-end devices.

### 7. Appearance Studio
- Base Appearances (independent of accent):
  1. `Obsidian AMOLED` (pure `#000000` background, refined borders)
  2. `Evorez Dark` (premium charcoal)
  3. `Paper Ledger` (warm, notebook-inspired light theme)
  4. `Porcelain White` (clean, minimal white)
  5. `System` (follows Android dark/light setting)
- Signature Accent Palettes (with full tonal variants for dark/light/AMOLED):
  1. `Crimson` (`#F34C55`) — **Default for fresh install**
  2. `Sapphire` (`#659BFF`)
  3. `Amethyst` (`#B292FF`)
  4. `Emerald` (`#42D6A0`)
  5. `Golden` (`#E8C16D`)
- Semantic states (success, failure, warning, skipped) remain distinguishable regardless of accent.
- Controls: Interactive live preview, theme preview cards, accent swatches, immediate application, persistent preferences, card density, optional glass effects, optional background illustrations, optional accent intensity, reset appearance.

### 8. Font Studio
- Locally bundled, offline open-source fonts + license files:
  1. `Default` — **Inter**
  2. `Notebook` — **Patrick Hand**
  3. `Editorial` — **Source Serif 4**
  4. `Terminal` — **IBM Plex Mono**
  5. `Neo` — **Manrope**
- Controls: Font family selection, font size adjustment, heading style selection, heading-only custom typography, notebook-style journal typography, live previews, reset font settings.
- Preserves tabular numerical alignment in charts/timers/grids and respects Android system font scaling.

### 9. Onboarding
- Short, calm first-launch experience; no account or personal info required; no premature notification permission prompts.
- Allows: Start with empty workspace, choose starter discipline template, create first habit, select appearance, or skip entirely.
- Starter templates remain accessible later.

### 10. Home — Daily Execution Dashboard
- Answers: What do I need to do today? How much have I completed? What should I do next?
- Elements: Current date, contextual greeting, daily progress ring/summary, remaining habits, current streak, monthly consistency, active goals, Top 3 priorities, next scheduled task/habit, quick actions (add habit, complete habit, add task, start Focus Mode, write journal entry, log mood, record water intake, review progress).
- Minimal Japanese-inspired mountain/sunrise custom Canvas illustration (theme-adaptive, optional). Signature copy: *"Execute the day."*, *"A fresh page. Make today count."*, *"Progress over perfection."*
- Customization: Reorder dashboard sections, hide sections, compact/comfortable density, toggle greetings, toggle illustrations, customize quick actions, restore defaults.

### 11. Complete Habit Tracking System
- Habit types: `BOOLEAN`, `NUMERICAL`, `DURATION`, `AVOIDANCE`.
- Schedules: `DAILY`, `SELECTED_WEEKDAYS`, `WEEKLY_FREQUENCY`, `MONTHLY_FREQUENCY`, `EVERY_N_DAYS`, `CUSTOM`, optional start/end dates, rest days.
- States: `PENDING`, `COMPLETED`, `MISSED`, `PARTIALLY_COMPLETED`, `INTENTIONALLY_SKIPPED`, `NOT_SCHEDULED`.
- Unscheduled days & rest days never count as failures.
- Historical entry editing, undo check-in snackbar/action, habit duplication, archiving (preserves history), restoring, reordering, deletion with confirmation, optional linked goal.

### 12. Daily Grid
- Spreadsheet-inspired signature habit grid: Weekly & Monthly views, date navigation, calendar jump, Today shortcut, current-day indicator, sticky date headers, sticky habit-name column, smooth horizontal scrolling, compact/comfortable density, inline boolean toggle & numeric/duration editor, symbols + colors for accessibility, historical comparison without resetting data.

### 13. Habit Details & Routines
- Habit Detail: Current progress, schedule, completion history, current streak, longest streak, completion %, calendar heatmap, historical trends, personal notes, edit/archive/delete controls.
- Routines: Group existing habits (e.g., Morning Routine, Evening Routine, Deep Work, Study, Fitness) without duplicating habit records; custom names, habit ordering, routine schedules, completion progress, optional sequential execution runner.

### 14. Goal Management
- Categories: Short-term, Monthly, Long-term, Custom measurable goals.
- Fields: Title, description, target date, milestones, target value/progress, linked habits, linked tasks, notes, completion status.
- Real calculated progress from milestones, measurable targets, and/or linked habits/tasks (never fabricated).

### 15. Planner & Calendar
- Calendar: Month navigation, week strip, selected date, Today shortcut, direct date selection, scheduled activity indicators.
- Timeline Planner: Time blocks with start/end times, custom titles, categories, notes, optional reminders, recurring schedules, drag/time-shift rescheduling, editing, deletion, overlap detection, load/save/customize planner templates.
- Daily Priorities: Dedicated Top 3 section (completion, reordering, optional deadlines, linked habit/goal, explicit user-confirmed rollover of unfinished tasks — never auto-moved silently) + lightweight general task list.

### 16. Focus Mode
- Modes: Stopwatch, Countdown timer, Pomodoro intervals, custom session durations, short & long breaks, pause/resume, cancellation, focus history.
- Linkable to habits, tasks, goals, or planner blocks.
- Minimal distraction-free UI, optional completion notification & sound/haptic toggles.
- Timestamp-based elapsed calculation (survives minimize, screen lock, rotation, process death via persisted start/paused timestamps + Foreground Service/Notification when active).
- Optional linked habit progress update upon completion.

### 17. Journal & Notebook
- Date-based entries, distraction-free editor, optional handwritten typography (`Patrick Hand`), reliable debounced + lifecycle-safe autosave, entry history, search, tags, optional mood association, optional daily prompts.
- Writing styles: Free Writing, Gratitude, Daily Reflection, Learning Notes, Personal Thoughts, Weekly Review.
- Local-only storage; never placed in notifications or sent externally.

### 18. Mood & Personal Trackers
- Optional trackers: Mood, Sleep duration, Water intake, Energy level, Screen-time self-reporting, Custom numerical trackers (custom units & targets).
- Enable/disable individually, quick logging, historical trends, neutral non-medical framing.

### 19. Insights & Analytics
- Metrics: Daily completion rate, weekly consistency, monthly consistency, current & longest streaks, habit-specific stats, goal progress, focus time, priority completion, routine consistency, mood/sleep/water trends.
- Annual GitHub-style activity heatmap with date inspection.
- Weekly & monthly comparisons, custom Compose Canvas line/bar/ring/heatmap charts adapting to active theme with accessibility labels.
- **Execution Score:** Transparent weighted local score (default: 50% Habit Completion, 30% Priority Completion, 20% Reflection/Logs), customizable weights, breakdown dialog, properly handles unscheduled habits, rest days, empty categories, missing logs, partial completion, archived habits, and future dates; displays unavailable/empty state if no meaningful data exists.

### 20. Discipline Mode
- Distraction-free productivity overlay/mode showing only today's habits, Top 3 priorities, next action, focus timer, and daily progress; hides decorative content; easy toggle in/out; no surveillance or invasive app blocking.

### 21. Daily Debrief
- Evening reflection showing actual daily progress + optional prompts (*What went well today?*, *What did I struggle with?*, *What did I learn?*, *What will I improve tomorrow?*).
- Saves directly into Journal (updating/preventing duplicates for same date), optional daily reminder, historical review.

### 22. Comeback Mode
- Non-punitive local rule-based recovery assistant triggered optionally when user misses multiple days/routines: suggests restarting with fewer habits, simplifying a routine, lowering daily targets temporarily, focusing on consistency.
- Preserves all historical records; never fakes/restores streaks; user decides whether to accept suggestions.

### 23. Templates
- Built-in offline starter templates: Student, Deep Work, Morning Routine, Evening Routine, Fitness, Minimal Discipline, Learning to Code, Digital Detox, Personal Growth.
- Preview before importing, individual item selection, duplicate prevention, create/edit/save/export/reuse custom templates.

### 24. Home Screen Widgets
- Jetpack Glance native widgets: Today's Habit Checklist (with interactive check-in), Daily Progress Ring + Streak, Top Three Priorities + Next Task, Quick Focus Timer entry.
- Resizable, shares Room single source of truth, respects privacy preferences (no sensitive journal content), efficient updates.

### 25. Reminders & Notifications
- Channels & schedulers for: Habit reminders, Planner reminders, Focus completion, Daily Debrief, Weekly Review, Optional Morning Planning.
- Custom times, selected weekdays, toggles, quiet hours, snooze & quick-complete notification actions.
- Proper Android 13+ `POST_NOTIFICATIONS` permission flow (only requested when user enables notifications), `WorkManager` / `AlarmManager` (non-exact / user-friendly scheduling without unnecessary `USE_EXACT_ALARM` privileges), `BOOT_COMPLETED` & `TIMEZONE_CHANGED` receiver rescheduling.

### 26. Weekly Review & Execution Reports
- Weekly Review summarizing completion, missed habits, focus time, priority completion, goal progress, strongest/weakest areas, reflection & next-week priority planning.
- Monthly report summary + local exportable visual report (PDF via Android `PdfDocument` and shareable PNG summary card) with preview, section inclusion toggles, and journal/sensitive data excluded by default.

### 27. Settings
- Organized Personalization Hub: Appearance, Home & Layout, Navigation & Effects, Productivity, Notifications, Privacy & Security, Data Management, Performance, About (version, build info, changelog, open-source licenses, EVOREZ LABS, `https://evorez.in`). Every setting controls real behavior.

### 28. Privacy & Security
- Zero accounts, zero ads, zero telemetry/tracking SDKs, zero `INTERNET` permission required.
- Optional App Lock using Android `BiometricPrompt` (biometric + device credential), with clear disclosure that OS app lock protects UI access and is distinct from SQLCipher database encryption.
- `android:allowBackup="false"` / controlled backup rules, private `FileProvider` for exports/reports, no sensitive journal logging.

### 29. Database & Data Integrity
- Versioned Room database (`ExecutingDatabase`) with explicit schema export & non-destructive migration path (`Migration` definitions, never `fallbackToDestructiveMigration` in production).
- Entities for Habits, HabitLogs, Routines, RoutineHabitCrossRef, Goals, Milestones, Tasks, PlannerBlocks, JournalEntries, MoodRecords, CustomTrackers, TrackerLogs, FocusSessions, Templates, ReviewRecords.
- Indices, foreign keys, transactions, `LocalDate` / ISO-8601 / epoch-millis semantics safe across midnight, timezones, archiving, and process death.

### 30. Backup, Restore & Export
- Versioned JSON backup (`schemaVersion = 1`) covering full Room database + DataStore preferences, checksum/structure validation, restore preview showing counts & metadata, safe transactional replacement with confirmation, preserves existing data on any failure.
- CSV export for habit records, logs, focus sessions, and tracker logs via Storage Access Framework (`ActivityResultContracts.CreateDocument` / `OpenDocument`) — zero broad storage permissions.

### 31. Accessibility & Responsiveness
- Font scaling, TalkBack semantics & contentDescriptions, >=48dp touch targets, WCAG-aligned contrast across all themes, reduced motion, color-independent icons/symbols, compact & tablet/landscape responsive layouts, IME/keyboard handling, edge-to-edge & system bar/gesture insets.

### 32. Empty States & Error Handling
- Thoughtful, single-CTA empty states on every screen; clear loading/saving/success/error states; non-destructive input preservation on error.

### 33. Creative Freedom
- Documented thoughtful enhancements (e.g., interactive Routine Execution Runner, Quick Command / Today Snapshot sheet, Habit Streak Shield *display* transparency vs real data, Audio-free subtle visual breathing cue in Focus Mode) without bloating UI or compromising privacy/performance.

### 34–40. Workflow, Testing, Review, Deliverables, Report, Final Questions
- Phased implementation, comprehensive JUnit + Compose UI + Room Migration + Backup/Restore tests, `IMPLEMENTATION_STATUS.md`, `README.md`, `ARCHITECTURE.md`, `CHANGELOG.md`, `TESTING_REPORT.md`, honest release report and answers to all 18 mandatory questions.
