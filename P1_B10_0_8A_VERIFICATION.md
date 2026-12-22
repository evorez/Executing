# PHASE P1-B10.0.8A — COMBINED FUNCTIONAL AUDIT, CI VERIFICATION & APK DELIVERY

**Project:** EXECUTING by EVOREZ LABS
**Branch:** `arena/bce92a81-executing`
**Last CI-Verified Baseline:** `becb789`
**Protected Config:** `applicationId = in.evorez.executing`, `versionCode = 19`, `versionName = "1.0.0.3"`, `minSdk = 26`, `targetSdk = 35`

---

## Part 0 — Recoverable Checkpoint & Branch State
- Checkpoint archived & verified: `/tmp/pre-p1-b10-0-8a-checkpoint.tar.gz` (`4.1 MB`, excludes `.git` & `previews`).
- Aligned local git index with `origin/arena/bce92a81-executing` (`becb789`) via non-destructive `git reset --mixed becb789` (zero working-tree files modified).
- Reviewed `P1_B10_0_7_CHECKLIST.md`, `P1_B10_0_7A_AUDIT.md`, and `P1_B10_0_8_CHECKLIST.md`.

## Part 1–7 — Combined Functional Audit & Pre-CI Repairs

### Critical Bugs Identified & Repaired Before Initial Commit
1. **Per-Habit Streak Freeze Isolation (`StreakFreezeEngine.kt`, `CommitmentEngine.kt`, `StreakCalculator.kt`, `PersonalGrowthSyncHelper.kt`, `ExecutingViewModel.kt`, `StreakDetailsScreen.kt`, `HabitDetailScreen.kt`, `ExecutingAppShell.kt`, `MarkdownExportEngine.kt`, `MarkdownExportWorker.kt`, `ExecutingWidgets.kt`, `UniversalWidgetBoard.kt`, `VertexScreens.kt`, `NeonScreens.kt`, `LuminaScreens.kt`, `MochiScreens.kt`, `AuraScreens.kt`):**
   - **Defect:** `StreakProtectionRecord` lacked `habitIds`, and all per-habit `StreakCalculator.calculate` callsites shared the global `streakRescuedDateIsos` set. Applying a freeze for Habit A on date `D` accidentally protected Habit B on `D`, and completing Habit A on `D` suppressed Habit B's auto/manual freeze eligibility on `D`.
   - **Repair:** Added `habitIds: Set<Long> = emptySet()` to `StreakProtectionRecord`, `StreakFreezeRecoveryCandidate`, per-habit genuine completion pruning & momentum checks in `StreakFreezeEngine.reconcile`, `targetHabitId` support in `applyManualFreeze`, `protectedDatesForHabit` / `protectedDatesByHabit`, `CommitmentEngine` per-habit `protectedDatesByHabit`, `StreakCalculator.calculate(..., settings)`, and per-habit freeze buttons & displays across `StreakDetailsScreen`, `HabitDetailScreen`, widgets, Markdown export, and all 6 editions.
2. **`HabitLogEntity.completed` Typo in `ExecutingAppShell.kt`:**
   - **Defect:** `liveAllLogs.count { it.completed }` referenced a nonexistent property on `HabitLogEntity` (`state: HabitDayState`).
   - **Repair:** Updated to `liveAllLogs.count { it.state == HabitDayState.COMPLETED }`.
3. **Onboarding Locked-Edition Preview Leak (`OnboardingScreen.kt`, `ExecutingAppShell.kt`):**
   - **Defect:** Selecting a locked premium edition on Screen 4 persisted `appEdition` to `AppSettings` immediately, so tapping `Skip` on Onboarding could leave a non-entitled user on a locked edition.
   - **Repair:** Only persist `appEdition` during Screen 4 preview when `OnboardingEngine.isEditionUnlocked(edition, entitlementState)` is true, and clamp `appEdition` inside `onSkip` in `ExecutingAppShell.kt`.
4. **Lint Regressions (`PremiumComponents.kt`, `NotificationPermissionHelper.kt`):**
   - Fixed `ModifierParameter` in `PremiumTrialSlot` (`modifier: Modifier = Modifier` moved first) and `ObsoleteSdkInt` (`Build.VERSION.SDK_INT >= Build.VERSION_CODES.O` removed for `minSdk = 26`).
5. **Pre-CI Test Suite Repairs (`P1b1007PersonalGrowthTest.kt`, `P1b1007InstrumentationTest.kt`, `P1b1008ExperienceOverhaulTest.kt`, `P1b1008ExperienceInstrumentedTest.kt`):**
   - Fixed `HabitLogEntity(value = ...)` → `recordedValue = ...`, `FocusSessionEntity` constructor fields + `FocusModeType`, `CommitmentChallengeEntity(completedAtMillis = ...)` → `resolvedAtMillis = ...`, `HabitStatsSummary.totalCompleted`, `StreakCalculator.calculateExecutionStreak(..., today = fixedDate)`, `StreakFreezeEngine` consecutive prior-momentum test dates, `OnboardingScreen` constructor parameters (`currentBase`, `currentAccent`), and exact persona/sandbox labels + `.performScrollTo()`.
   - Added `streakFreeze_perHabitIsolation_habitAFreezeDoesNotProtectHabitB()` proving Habit A's freeze never protects Habit B and rejecting duplicate freezes.

---

## Part 8–14 — Final CI, Lint, Security & Official Unsigned APK Verification

### Verified Commit & Workflow Runs
- **Verified Commit SHA:** `dbd67892e953494a5046c6cfdb2cab7cafbe1579` (`arena/bce92a81-executing`)
- **CI Build & Test Run (`android-build.yml`):** Run `50863655703` — **`success`** (`combined_verification`: 19m0s; Check-run `H3-Combined-Report` `157004672136`: **`success`**)
- **Official Unsigned Release Run (`release-unsigned-offline.yml`):** Run `50966940056` — **`success`** (`build_unsigned_release`: 9m35s; Check-run `Offline-Release-Validation` `157347483832`: **`success`**)
- **Emulator / `instrumented_verification`:** Intentionally skipped per owner directive (manual physical-device testing will be performed by owner).

### KSP, Compilation, Unit Tests & Security Suites (`50863655703`)
- `:app:kspDebugKotlin`, `:app:kspReleaseKotlin`, `:app:compileDebugKotlin`, `:app:compileReleaseKotlin`, `:app:compileDebugUnitTestKotlin`, `:app:compileDebugAndroidTestKotlin`: **PASS**
- **`testDebugUnitTest`:** **434/434 passed** (0 failed, 0 skipped)
- **`testReleaseUnitTest`:** **434/434 passed** (0 failed, 0 skipped)
- **Security Test Suites (Debug — 37/37 passed):**
  - `Phase8SecurityRegressionTest`: 12/12 passed
  - `Phase9SecurityRegressionTest`: 8/8 passed
  - `Phase10SelectiveEncryptionTest`: 7/7 passed
  - `Phase11PortableBackupRecoveryTest`: 10/10 passed
- **`lintRelease`:** **0 errors/fatal**, **123 warnings** (down from `128` warnings at baseline `becb789`)

### Post-Audit Fixes Committed Between `01415b2` and `dbd6789`
- `5ab32c4`: Increased Kotlin daemon heap in `gradle.properties` and added `roomMigration6To7_passesRealRoomSchemaValidationAndPreservesAllV6Rows` in `P1b1007PersonalGrowthTest.kt`.
- `7694641`: Split `PreferencesDataStore.kt::mapPreferences` into sub-mappers to reduce K2 FIR DFA complexity.
- `2c6805d`: Split `ExecutingAppShell.kt` into `ExecutingAppShellRoutes.kt` + `ExecutingAppShellOverlays.kt` and set `kotlin.daemon.jvmargs=-Xmx6144m`.
- `dc8bc82`: Resolved K2 FIR DFA `LogicSystem` OOM by simplifying safe-call nests in `TaskEditorSheet.kt`, `OnboardingScreen.kt`, `BackupManager.kt`, and `ExecutingAppShell.kt`.
- `665b428`, `9487070`, `5fa37be`: Resolved compile/import/signature mismatches across 14 source files, `P1b1007PersonalGrowthTest.kt`, and `P1b1007InstrumentationTest.kt`.
- `7676377`: Replaced async `Dispatchers.IO` tracker seeding in `ExecutingDatabase.Callback.onOpen` with synchronous `INSERT OR IGNORE INTO personal_trackers` (`seedBuiltInTrackersSync`) and aligned test fixtures (`P1b1003a`, `Phase7RegressionAndStressTest`, `P1b1007`, `P1b1008`).
- `dbd6789`: Restored `AuraVisuals.kt` Pearl light `bgTop = Color(0xFFFCFCFE)` and updated `MarkdownExportEngine.kt::sanitizeSlug` to preserve Unicode combining marks (`\p{M}`) so Indic/Unicode titles export intact.

### Official Unsigned Release APK Validation & Delivery (`50966940056`)
- **Filename:** `Executing-1.0.0.3-release-unsigned.apk`
- **APK Size:** **`9,209,668` bytes** (`~8.78 MiB`, within `<= 9,999,999` B limit; `+895,538` B vs `1.0.0.2` `[8,314,130 B]`, `+262,804` B vs `becb789` `[8,946,864 B]`)
- **SHA-256:** `9aaa792126b87d13db63448c4a22bb0d22a31b447ead2e8bcb4b671331f0d0f3`
- **Zipalign & Integrity:** `zipalign -c -v -p 4` `Verification successful` (`re_aligned=false`); `unzip -tq` `No errors detected`
- **Unsigned Gate:** Confirmed unsigned (`apksigner verify`: `ERROR: Missing META-INF/MANIFEST.MF`), `Debuggable: false`, zero signing secrets accessed
- **R8 & Resource Shrinking:** `:app:minifyReleaseWithR8` ran (`mapping.txt` `168,070,298` B excluded from artifact); resource shrinking ran (`resources.txt` `850,913` B)
- **Merged Manifest Validation:**
  - Package: `in.evorez.executing` | `versionCode=19` | `versionName=1.0.0.3` | `minSdkVersion=26` | `targetSdkVersion=35` | `compileSdkVersion=35` | `application-label='Executing'`
  - Permissions (`14`): `POST_NOTIFICATIONS`, `RECORD_AUDIO`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `VIBRATE`, `PACKAGE_USAGE_STATS`, `USE_BIOMETRIC`, `USE_FINGERPRINT`, `ACCESS_NETWORK_STATE`, `in.evorez.executing.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`
  - Receivers (`48`): All notification/boot/exact-alarm receivers, 11 Glance widget receivers + pin receiver + Glance internal receivers, WorkManager receivers, and ProfileInstaller receiver verified.
- **Encrypted Delivery Artifact:**
  - **Delivery Mode:** `public-repo-age-encrypted` (`allow_upload=true`)
  - **GitHub Artifact:** `executing-1.0.0.3-release-unsigned` (ID `17507974877`, `9,235,251` B zip)
  - **Bundled Files:** `Executing-1.0.0.3-release-unsigned.tar.age` (`9,230,139` B), `SHA256SUMS.txt` (`105` B), `APK-METADATA.txt` (`5,038` B)

