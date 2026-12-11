# EXECUTING — Architecture Documentation

**Package:** `in.evorez.executing`  
**Brand:** EVOREZ LABS  
**Architecture Style:** Clean Offline-First Single-Source-of-Truth MVVM + Pure Domain Engines

---

## 1. Layer Breakdown

```
app/src/main/java/in/evorez/executing/
├── ExecutingApplication.kt      # Lazy application-wide DB, DataStore, and Repository singletons
├── MainActivity.kt              # Edge-to-edge FragmentActivity, high-refresh-rate preference, BiometricPrompt lock
├── data/
│   ├── db/                      # Room Database, 14 Entities, 11 DAOs, TypeConverters, explicit Migrations
│   ├── preferences/             # Jetpack DataStore Preferences + immutable AppSettings model
│   ├── repository/              # ExecutingRepository (transactional mutations + Flow streams)
│   ├── templates/               # 9 offline BuiltInTemplates + serialization models
│   └── backup/                  # BackupManager (SHA-256 JSON), CsvExporter, ReportExporter (PNG/PDF)
├── domain/
│   ├── model/                   # Platform-neutral domain enums & value classes
│   └── engine/                  # Pure deterministic Kotlin engines (zero Android UI dependencies)
├── platform/
│   ├── focus/                   # FocusForegroundService (wall-clock accurate timer notification)
│   ├── notifications/           # NotificationChannels, ReminderScheduler, WorkManager sync, Boot/Action receivers
│   └── security/                # AppLockManager (BiometricPrompt + Device Credential)
├── widget/                      # 4 Jetpack Glance home screen widgets + interactive ActionCallback
└── ui/
    ├── theme/                   # DesignTokens, AppearancePalette (5x5), FontStudioTypefaces, MountainSunriseArt
    ├── navigation/              # ExecutingDestinations, NavPhysics, LiquidGlassShader, LiquidGlassNavBar, AppShell
    ├── components/              # Reusable cards, top bar, progress ring, empty states, confirmation dialogs
    └── screens/                 # Feature screens organized cleanly by domain
```

---

## 2. Single Authoritative Source of Truth

- **Structured Data (`ExecutingDatabase`):** All habits, logs, routines, goals, milestones, tasks, planner blocks, journal entries, personal trackers, focus sessions, custom templates, and reviews reside in SQLite via Room (`executing.db`). All screens and Glance widgets observe/query this single database.
- **Preferences & Active Timer State (`PreferencesRepository`):** Appearance, Font Studio, Navigation style, Home layout order, Notification settings, Privacy preferences, and active Focus timer wall-clock timestamps live in Jetpack DataStore.
- **Non-Destructive Database Strategy:** `fallbackToDestructiveMigration()` is explicitly forbidden. Future schema versions must register deterministic SQL migrations in `DatabaseMigrations.kt`, aided by Room's exported schema JSON (`ksp { arg("room.schemaLocation", "$projectDir/schemas") }`).

---

## 3. Floating Liquid Glass Navigation Design

Implemented from scratch in `LiquidGlassNavBar.kt`, `NavPhysics.kt`, and `LiquidGlassShader.kt` (studying MeeTube's interaction concepts while remaining 100% original and license-clean):

- **Decoupled State:** The continuous `lensPosition: Animatable<Float>` tracks finger drags at 1:1 immediately using `pointerInput { awaitEachGesture { ... } }` without invoking `NavController.navigate` mid-drag.
- **Velocity-Aware Spring Physics:** On pointer release, `NavPhysics.resolveReleaseTargetTab` projects velocity (`velocityPxPerSec / tabWidthPx`) and triggers `animateTo` with a spring (`dampingRatio = 0.76f`, `stiffness = 420f`) using initial velocity, committing navigation once.
- **Single Authoritative Active Lens:** Drawn on one `Canvas` layer beneath the crisp icon/label row—preventing overlapping grey slabs, duplicate pills, or disappearing icons.
- **Hardware Acceleration & Fallbacks:**
  - **API 33+ (Android 13+):** Custom AGSL `RuntimeShader` optical refraction around the moving lens (`LiquidGlassShader.kt`).
  - **API 26–32:** Layered translucent gradient capsule with specular rim highlight (`glassHighlight`) and ambient accent tint.
  - **Styles:** `Liquid Glass`, `Minimal Floating`, and `Classic`, plus `Reduced Motion` and `GraphicsQuality` controls.

---

## 4. Documented Creative Additions (Section 33)

The following thoughtful enhancements were added while keeping the interface calm, offline, and privacy-respecting:
1. **Interactive Sequential Routine Runner (`RoutinesScreen.kt`):** Allows stepping through a routine's linked habits one by one with Complete & Next / Skip Step controls without duplicating habit records.
2. **SHA-256 Integrity Verification in Backups (`BackupManager.kt`):** Every exported JSON backup computes a canonical SHA-256 digest over the payload body so corrupted or manually broken files are rejected before touching live data.
3. **Instant Undo Pill Bar (`ExecutingAppShell.kt`):** Checking/unchecking or logging a habit surfaces a 4-second non-blocking `UNDO` pill that restores the exact prior `HabitLogEntity` (or deletes the newly created row) atomically.
4. **Vector Japanese Ridge Artwork (`MountainSunriseArt.kt`):** Pure Compose `Canvas` illustration that adapts dynamically to every Base Appearance and Accent Palette with zero bitmap memory overhead.
