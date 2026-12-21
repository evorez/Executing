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

## Part 8–14 — CI, Lint, Instrumentation & Release APK Results
_Pending live CI execution (`android-build.yml` & `release-unsigned-offline.yml`). Will be updated with exact verified numbers upon completion._
