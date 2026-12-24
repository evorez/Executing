# Changelog

All notable changes to **EXECUTING** (by EVOREZ LABS) are documented here.

## [1.1.0.0] — Sprint 1: Account Architecture, Data Safety & Free/Premium Separation

### Added
- **Mandatory account gate:** centralized `AuthStateManager` (Initializing / SignedOut / SigningIn / Authenticated / ReauthenticationRequired / SigningOut / AuthenticationError), Google Sign-In through Credential Manager, and a branded sign-in screen. There is no guest path, no skip and no in-app account switcher.
- **Offline-first sessions:** the persisted session resolves with zero network calls; a first login (or a login after sign-out) is the only time Google authentication is required.
- **Per-account workspaces:** each Google account owns a physically separate SQLite file (`executing_ws_<sha256(sub)>.db`). Signed-out code paths get a locked in-memory sandbox instead of any private file.
- **Non-destructive legacy migration:** `LegacyWorkspacePolicy` + `LegacyWorkspaceAdopter` copy pre-account data on explicit confirmation only, and always preserve the original as `executing_legacy_preserved_<ts>.db*`.
- **Complete sign-out:** single action with confirmation, ordered teardown (`SignOutCoordinator`): session invalidation → reminders cancelled → notifications cleared → caches dropped → workspace closed → widgets re-rendered → session erased → controlled process restart.
- **Development application:** new `dev` build type (`in.evorez.executing.dev`, label *Executing Dev*, own launcher icon, own storage/authority), installable side by side with the official app.
- **Centralized membership:** `EntitlementManager` with FREE / PURCHASE_PENDING / PREMIUM_ACTIVE / PREMIUM_EXPIRED / PREMIUM_REVOKED / VERIFICATION_UNAVAILABLE and a complete `FeatureAccessPolicy` Free/Premium matrix. Everyone, including the owner, starts Free.
- **Single backup status machine:** `BackupStatus` + `BackupStatusReducer` + `BackupStatusLabels` eliminate contradictory backup copy; snapshots are never described as live "Synced" state.
- **Sprint documentation:** `docs/sprint1/` (source audit, auth architecture, logout, isolation, migration, backup, matrix, test results, owner setup, limitations/rollback, roadmap).
- **Tests:** `AuthStateManagerTest`, `GoogleIdTokenClaimsTest`, `AccountWorkspacePolicyTest`, `EntitlementManagerTest`, `BackupStatusReducerTest`.

### Changed
- `ExecutingApplication` now resolves `database`/`repository` through the signed-in account's workspace instead of a global singleton; startup recovery waits for an authenticated workspace.
- `MainActivity` renders splash/sign-in until `Authenticated && workspaceReady`, before the ViewModel is constructed.
- Background components (widgets, receivers, alarm service, reminder scheduler) resolve the database through `Context.executingWorkspaceDatabase()`.
- Google OAuth web client id is supplied by `executingGoogleWebClientId` (never committed).
- `versionCode 20`, `versionName 1.1.0.0`.

### Removed
- Any possibility of guest mode / authentication bypass in production builds.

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
