# EXECUTING

**Version 1.2 (5) · Phase 1 glass foundation.** A tactile, offline-first bullet-journal habit and daily execution ledger for Android, modelled on the two attached paper planner spreads. Every value is stored locally in Room or Preferences DataStore; there are no demo entries, accounts, ads, analytics, or network permissions.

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

- **Today:** weekday selector, 6-tag time blocks with live `NOW`, editable weekday/weekend templates, Top 3, swipeable other tasks with rollover, debounced lined notes, 10-second mood/sleep/water strip, mantra.
- **Habits:** split 1–15 / 16–last or continuous horizontal sheet, sticky habit column, compact inline time/value cells, archive-safe history, streaks and completion.
- **Trackers:** clean 5-level or customizable raw 6-level mood dot-line canvas, 0–12h sleep bars with target line, split droplet water grids.
- **Review:** ISO-week scorecard, custom counters, reflection fields, categorized ₹/custom-unit goals, settings and data ownership.
- **Wide screens:** optional two-page spread with the habit grid on the left and Today/Trackers on the right.
- **Appearance:** AMOLED, Midnight, Graphite, Paper or System themes; emerald and 11 other accents; Auto/Full/Lite/Off glass; Space Grotesk, Inter, Android default, Serif, Notebook, Script and Tech Mono choices; compact/default/large reading sizes. A collapsing glass header, static ambient glow and floating bottom pill use local design tokens.
- **Customize v1:** live preview, theme, accent, glass quality and typography controls. Visual preferences live in the versioned `ui_settings` DataStore, migrate legacy appearance once and travel in JSON backups without changing Room.

## Fonts and licensing

Bundled SIL Open Font License fonts: Space Grotesk, Inter, JetBrains Mono, Patrick Hand and Caveat. Local Lucide (ISC, with Feather-derived icons under MIT) path data uses one 2px stroke. Complete license texts are in `app/src/main/assets/licenses/`. All application libraries are free/open-source AndroidX, Kotlin, and KSP dependencies.

Glass uses Android `RenderEffect` on API 31+ and a RuntimeShader lens on API 33+, with a translucent fallback on older/slower devices. Real backdrop blur is limited to floating layers; cards use inexpensive fake glass. No asset is fetched at runtime.

## EXECUTING Glass phase status

- **P1 complete:** true-black tokens, bundled typography/local icons, L1/L2/L3 glass, floating navigation, collapsing header, versioned `ui_settings`, Customize v1 and measured Auto quality.
- **P2 complete:** redesigned Today, Habits, Trackers and Review; Home dashboard as the fifth tab with reorderable/hideable widgets; detached Quick Add sheet; glass week/date controls with completion rings and month popover; starter habits and real empty states.
- **Next phases:** P3 motion, P4 power features and P5 device/accessibility QA are intentionally not started.
