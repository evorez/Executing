# EXECUTING

**Version 2.0-r8 (14) · Clean opaque redesign, local diagnostics, non-destructive storage.** A tactile, offline-first bullet-journal habit and daily execution ledger for Android, modelled on the two attached paper planner spreads. Every value is stored locally in Room or Preferences DataStore; there are no demo entries, accounts, ads, analytics, or network permissions.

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
- **Planner:** opaque week controls with completion rings and a month popover, 6-tag time blocks with a live `NOW` timeline marker, editable weekday/weekend templates, Top 3, swipeable other tasks with rollover, debounced lined notes, mood/sleep/water strip and mantra.
- **Calendar:** Monday-first month grid with activity dots, selected/today marker and computed monthly summary; opens from the Habits and Stats month bars and jumps to a Planner date.
- **Habits:** opaque month switcher with swipe/month popover, split 1–15 / 16–last or continuous horizontal sheet, sticky habit column, compact inline time/value cells, archive-safe history, streaks and starter habits.
- **Trackers:** EVOREZ month navigator, monthly stat tiles, clean 5-level or customizable raw 6-level mood dot-line canvas, 0–12h sleep bars with target line and split droplet water grids.
- **Review:** EVOREZ week navigator and section cards, Execution Score ring with grade/trend/seal, eight-week sparkline, wrapping ISO-week scorecard, custom counters, reflection fields, categorized ₹/custom-unit goals and the restyled Settings panel.
- **Wide screens:** optional two-page spread with the habit grid on the left and Today/Trackers on the right.
- **Appearance:** EVOREZ Dark is the fresh-install default; Paper Ledger and System remain available, with legacy appearance choices preserved. Cards and dialogs are clean and opaque. The permanent bottom navigation is an inset glass capsule: it frosts the page behind it (3dp blur, lifted saturation, a hairline edge), and one selection capsule follows the finger exactly during a drag and springs to the committed tab on release. Tap or drag to switch; the selection commits once, on release. Text sizing spans exactly 50%–200% and the navigation remains available on every main destination, including Settings.
- **Settings:** grouped Appearance, 50%–200% Text size, Home layout, tracker defaults, reminders, privacy, local data and a redesigned About page. About shows the real package/version and an external GitHub Releases check; Diagnostics keeps an on-device trail of the last 50 caught/fatal events with copy and clear controls.

## Fonts and licensing

Bundled SIL Open Font License fonts: Space Grotesk, Inter, JetBrains Mono, Patrick Hand and Caveat. Local Lucide (ISC, with Feather-derived icons under MIT) path data uses one 2px stroke. Complete license texts are in `app/src/main/assets/licenses/`. All application libraries are free/open-source AndroidX, Kotlin, and KSP dependencies.

The only blur/backdrop-capture renderer is the bottom navigation's glass. It is an independent Kotlin/Compose implementation of the frosted-capsule interaction (no GPL source is included) and is deliberately glass only: there is no magnifying lens, runtime-shader refraction, glass-intensity setting, navigation haptic or refresh-rate hint. API 26–30 and software rendering fall back to the hairline edge alone. Updates are never downloaded by the app: About opens the public GitHub Releases page in an external browser, so the APK itself still declares no `INTERNET` permission. Debug builds use a stable in-repo signing identity so updates preserve app data.

## Implementation status

- **EVOREZ DARK v2:** tokens/components, four-item Home/Habits/Planner/Stats navigation, monogram branding, launcher/splash resources and dark defaults.
- **Core surfaces:** Home dashboard, DailyNote mood sheet, editable mantra, Calendar, Habits Daily Grid/Overview/Manage, Planner schedule/journal, Review + Trackers and Settings are backed by the existing Room repositories and backup format.
- **Navigation:** permanent inset glass capsule with a draw-phase selection capsule (drag/tap, commit once on release) and pinned top-right Settings; Back from any non-Home destination returns Home first.
- **Habits depth:** day/habit filters and Journal entries include the selected day’s real note, mood, sleep and water context.
- **Clean-surface pass:** all former visual-effect settings, renderers and persisted options have been removed. Legacy backups containing those unknown keys still restore their supported theme/font/layout preferences. The navigation glass is the one remaining renderer and has no user-facing controls.
- **Verification:** unit/token/Robolectric smoke gates remain part of CI. Physical-device visual, IME, touch-feel and chart-rendering sign-off is still required; software rendering is not presented as visual verification.
