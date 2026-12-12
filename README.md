# EXECUTING

**Less intention. More execution.**  
An **EVOREZ LABS** Product · *Evolving & Rising* · [https://evorez.in](https://evorez.in)

EXECUTING is a native, offline-first Android productivity ecosystem built with **Kotlin** and **Jetpack Compose**. It brings together habit tracking, a spreadsheet-style Daily Grid, routines, goals, a timeline planner, Focus Mode, a private notebook journal, personal lifestyle trackers, analytics, home screen widgets, and validated local backups into one cohesive personal execution system.

---

## Core Highlights

- **100% Offline & Privacy-First:** Zero accounts, zero ads, zero tracking SDKs, zero `INTERNET` permission. Your data stays on your device.
- **Floating Liquid Glass Navigation:** Signature capsule bottom bar with continuous 1:1 horizontal finger tracking, velocity-aware spring settling, API 33+ AGSL optical refraction with graceful API 26–32 fallbacks, and a single authoritative active lens.
- **Appearance Studio:** 5 independent base appearances (`Obsidian AMOLED`, `Evorez Dark`, `Paper Ledger`, `Porcelain White`, `System`) × 5 signature accent palettes (`Crimson` default, `Sapphire`, `Amethyst`, `Emerald`, `Golden`).
- **Font Studio:** 5 locally bundled open-source fonts (`Inter`, `Patrick Hand`, `Source Serif 4`, `IBM Plex Mono`, `Manrope`) with SIL Open Font License files included in `app/src/main/assets/licenses/fonts/`.
- **Complete Habit & Grid Engine:** Boolean, Numerical, Duration, and Avoidance habits; Daily, Weekday, Weekly, Monthly, Every-N-Days, Custom schedules, and Rest Days; sticky Daily Grid; undoable check-ins; Routines without duplicate records; Goals & Milestones.
- **Planner, Focus & Journal:** Timeline blocks with overlap detection and vertical drag rescheduling, Top 3 Priorities with explicit user-confirmed rollover, wall-clock accurate Focus Mode (`Stopwatch`, `Countdown`, `Pomodoro`) with foreground service notification, private Notebook Journal with autosave, and 2-minute Daily Debrief.
- **Insights, Reports & Widgets:** Annual GitHub-style activity heatmap, transparent customizable Execution Score (`50/30/20`), local PNG/PDF Weekly & Monthly reports, and 4 interactive Jetpack Glance home screen widgets.
- **Validated Backup & Restore:** SHA-256 verified JSON backups with restore preview and atomic replacement, plus RFC-4180 CSV export via Android's Storage Access Framework.

---

## Requirements & Building the App (Beginner Guide)

Because this repository was authored in a headless Linux sandbox without a local JDK or Android SDK, follow these steps on your computer to build and install the APK:

### Option A — Android Studio (Recommended for Beginners)
1. Install **Android Studio** (Ladybug or newer, with **JDK 17** and **Android SDK Platform 35**).
2. Open Android Studio → **Open** → select the `Executing` repository folder.
3. Wait for Gradle Sync to finish downloading dependencies (requires internet access on your machine the first time).
4. Connect an Android phone (with **USB Debugging** enabled in Developer Options) or launch an Android Emulator (API 26–35).
5. Click the green **Run ▶** button to build and install the debug app, or use **Build → Build Bundle(s) / APK(s) → Build APK(s)** to generate `app-debug.apk`.

### Option B — Command Line (macOS / Linux / Windows)
Make sure **JDK 17** and **Android SDK 35** (`ANDROID_HOME`) are installed, and either open in Android Studio once to generate `gradle/wrapper/gradle-wrapper.jar` or run with a local `gradle` installation:

```bash
# Run unit tests
gradle testDebugUnitTest

# Build debug APK
gradle assembleDebug

# Install onto a connected device via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The built APK will appear at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## Minimum & Target Android Support
- **Minimum SDK:** Android 8.0 (API 26)
- **Target / Compile SDK:** Android 15 (API 35)
- **Refresh Rates:** Frame-pacing compatible with 60Hz, 90Hz, and 120Hz displays via native Compose scheduling and `Display.Mode` preference selection.
