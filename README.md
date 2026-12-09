# EXECUTING

A tactile, offline-first bullet-journal habit and daily execution ledger for Android, modelled on the two attached paper planner spreads. Every value is stored locally in Room or Preferences DataStore; there are no demo entries, accounts, ads, analytics, or network permissions.

## Build

```bash
./gradlew testDebugUnitTest assembleDebug
```

The signed debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

`.github/workflows/build-apk.yml` runs the same unit-test/assemble gate on every push and uploads `EXECUTING-debug-apk` as a downloadable artifact.

## Stack

- Kotlin 2, Jetpack Compose, Material 3, custom `Canvas` hairlines / mood line / sleep bars
- Room + KSP + Flow, Preferences DataStore
- AlarmManager local morning/night notifications
- SAF JSON export/import, optional PBKDF2 PIN / device-credential lock and `FLAG_SECURE`
- `minSdk 26`, `targetSdk 34`, `compileSdk 34`, JVM 17

## Ledger structure

- **Today:** weekday selector, 6-tag time blocks with live `NOW`, editable weekday/weekend templates, Top 3, swipeable other tasks with rollover, debounced lined notes, 10-second mood/sleep/water strip, mantra.
- **Habits:** split 1–15 / 16–last or continuous horizontal sheet, sticky habit column, compact inline time/value cells, archive-safe history, streaks and completion.
- **Trackers:** clean 5-level or customizable raw 6-level mood dot-line canvas, 0–12h sleep bars with target line, split droplet water grids.
- **Review:** ISO-week scorecard, custom counters, reflection fields, categorized ₹/custom-unit goals, settings and data ownership.
- **Wide screens:** optional two-page spread with the habit grid on the left and Today/Trackers on the right.
- **Appearance:** Paper, Midnight or system theme; Modern, Android default, Serif, Notebook or Script fonts; compact/default/large reading sizes; and a floating bottom navigation pill. Preferences persist locally and in JSON backups.

## Fonts and licensing

Bundled SIL Open Font License fonts: Patrick Hand, Caveat, Inter, and JetBrains Mono. Their complete OFL texts are in `app/src/main/assets/licenses/`. All application libraries are free/open-source AndroidX, Kotlin, and KSP dependencies.
