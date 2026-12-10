# EXECUTING

**Version 2.0-r8 (14) · Fix Pass 2 / P1: native backdrop repair, honest Glass lab, non-destructive storage.** A tactile, offline-first bullet-journal habit and daily execution ledger for Android, modelled on the two attached paper planner spreads. Every value is stored locally in Room or Preferences DataStore; there are no demo entries, accounts, ads, analytics, or network permissions.

## Build

```bash
./gradlew testDebugUnitTest assembleDebug
```

The signed debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

`.github/workflows/build-apk.yml` runs the same unit-test/assemble gate on every push and publishes `EXECUTING-debug.apk` to the `debug-latest` prerelease.

## Stack

- Kotlin 2, Jetpack Compose, Material 3, custom `Canvas` hairlines / mood line / sleep bars
- Room + KSP + Flow, Preferences DataStore
- AlarmManager local morning/night notifications
- SAF JSON export/import, optional PBKDF2 PIN / device-credential lock and `FLAG_SECURE`
- `minSdk 26`, `targetSdk 34`, `compileSdk 34`, JVM 17

## Ledger structure

- **Home:** EVOREZ dashboard with hour-based greeting, original Canvas mountain/red-sun hero, today's habit ring and yesterday delta, streak/month/goal tiles, tap/long-press habit check-ins, quick actions, DailyNote mood sheet and editable mantra.
- **Planner:** glass week strip with completion rings and month popover, 6-tag time blocks with live `NOW` timeline marker, editable weekday/weekend templates, Top 3, swipeable other tasks with rollover, debounced lined notes, mood/sleep/water strip and mantra.
- **Calendar:** Monday-first month grid with green activity dots, red selected/today marker and computed monthly summary; opens from the Habits and Stats month bars and jumps to a Planner date.
- **Habits:** glass month switcher with swipe/month popover, split 1–15 / 16–last or continuous horizontal sheet, sticky habit column, compact inline time/value cells, archive-safe history, streaks and starter habits.
- **Trackers:** EVOREZ month navigator, monthly stat tiles, clean 5-level or customizable raw 6-level mood dot-line canvas, 0–12h sleep bars with target line and split droplet water grids.
- **Review:** EVOREZ week navigator and section cards, Execution Score ring with grade/trend/seal, eight-week sparkline, wrapping ISO-week scorecard, custom counters, reflection fields, categorized ₹/custom-unit goals and the restyled legacy Settings panel.
- **Wide screens:** optional two-page spread with the habit grid on the left and Today/Trackers on the right.
- **Appearance:** EVOREZ Dark is the fresh-install default; Paper Ledger and System remain available, with legacy appearance choices preserved; emerald and 11 other accents; Auto/Full/Lite/Off glass; Space Grotesk, Inter, Android default, Serif, Notebook, Script and Tech Mono choices; compact/default/large reading sizes. A collapsing glass header and static ambient glow use local design tokens. The floating bottom pill has a transparent surround, a drag-to-select neutral thumb with springy bend, plus a top-right Settings control that stays pinned while content scrolls and in Calendar.
- **Customize v1:** live preview, theme, accent, glass quality and typography controls. Visual preferences and Home layout live in the versioned `ui_settings` DataStore, migrate legacy appearance once and travel in JSON backups without changing Room.

## Fonts and licensing

Bundled SIL Open Font License fonts: Space Grotesk, Inter, JetBrains Mono, Patrick Hand and Caveat. Local Lucide (ISC, with Feather-derived icons under MIT) path data uses one 2px stroke. Complete license texts are in `app/src/main/assets/licenses/`. All application libraries are free/open-source AndroidX, Kotlin, and KSP dependencies.

Glass uses Android `RenderEffect` on API 31+ and a RuntimeShader lens on API 33+, with an honest fallback on older/software/slower modes. The backdrop host records the real content node; the previous host recorded an empty sibling, which is why sharp content remained visible through the pill. Real backdrop blur is limited to at most four floating layers; cards use inexpensive fake glass. The Glass lab under Appearance → Glass reports native mode, capabilities, frame percentiles and read-only ledger counts. Debug builds use a stable in-repo signing identity so updates no longer look like a different publisher. No asset is fetched at runtime.

## EXECUTING Glass phase status

- **P1/P2 complete:** glass foundation, appearance persistence, redesigned ledger screens and local Home widgets remain implemented and tested.
- **R1 complete:** EVOREZ tokens/components, four-item Home/Habits/Planner/Stats navigation, E/slash branding, launcher/splash resources and dark defaults.
- **R2 complete:** Home dashboard, DailyNote mood sheet, editable mantra, Calendar screen and Habits/Stats calendar entry points. Room schema, backup format and repositories are unchanged.
- **R3 complete:** Habits Daily Grid, Overview and Manage views with week/month navigation, split/full month modes and real Room-backed progress.
- **R4 complete:** Planner date/week navigation, Mood, schedule and Journal surfaces with Room-backed mood/notes and existing block/task behavior.
- **Navigation polish complete:** floating-pill bottom dock with a drag/tap slider, zero-alpha slider fill, jelly-like bend motion and pinned top-right Settings.
- **R5 Review + Trackers complete:** EVOREZ section cards, week/month navigators, stat tiles, chart accents, accessible goal/settings controls and the restyled Review → Settings panel. Existing Room data, backup and notification behavior are unchanged.
- **R6 code-level QA complete:** all primary surfaces render in the 360dp/1.3× smoke harness, contrast ratios are checked, chart canvases expose keyboard/accessibility actions, and segment/checkbox controls expose 48dp targets and state. Physical-device visual, IME, touch-feel and chart-rendering sign-off remains outstanding.
- **Fix Pass 1 complete:** the Lucide helper now copies each parsed path instead of sharing `PathParser`'s mutable buffer, so every multi-part icon renders; a hidden 24dp icon diagnostics page opens by tapping the Customize version seven times. EVOREZ Dark now uses the translucent/real-backdrop-glass pipeline for floating layers, cards use translucent fake-glass gradients, scroll content travels beneath the floating header/pill with a bottom fade, and the active tab is a glowing filled bubble. Split month cells are 34dp with 48dp rows and a narrower sticky habit column. Review → Settings → Appearance now exposes Auto/Full/Lite/Off glass with the active mode; the mood chart opens centered on today and uses accent-tinted today columns.
