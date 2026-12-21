# PHASE P1-B10.0.8 CHECKLIST — PREMIUM EXPERIENCE OVERHAUL, INTERACTIVE ONBOARDING, PAYWALL & GLOBAL UI POLISH

**Branch:** `arena/bce92a81-executing`
**Baseline:** `becb789` (P1-B10.0.7 + P1-B10.0.7A preserved in workspace)
**Protected Config:** `applicationId = in.evorez.executing`, `versionCode = 19`, `versionName = "1.0.0.3"`, `minSdk = 26`, `targetSdk = 35`
**Execution Mode:** Workspace-only (no push, no merge, no CI dispatch, no release APK build, no billing integration, no new permissions).

---

## Batch Progress

- [x] **BATCH A — Safety Checkpoint & Architecture Audit**
  - Checkpoint saved: `/tmp/pre-p1-b10-0-8-checkpoint.tar.gz` (`48 MB`).
  - Audited launch themes, `MainActivity`, `ExecutingLaunchReveal`, `OnboardingEngine`/`OnboardingScreen`, `PremiumPlanCatalog`/`PremiumPlansScreen`/`PremiumComponents`, `AuraVisuals`, Settings/Appearance/Journal/TaskEditor, and empty states.
- [x] **BATCH B — Launch Experience & 6-Screen Interactive Onboarding**
  - Added theme-matched Light (`#F8FAFC`) / Dark AMOLED (`#000000`) startup and Android 12+ splash themes (`values/themes.xml`, `values-night/themes.xml`, `values-v31/themes.xml`, `values-night-v31/themes.xml`), `MainActivity.kt` `SystemBarStyle.auto` + theme-aware loading box, and `ExecutingLaunchReveal.kt` backdrop.
  - Added 5 additive DataStore keys in `PreferencesDataStore.kt` (`onboardingLastStep`, `onboardingPersonaIds`, `dismissedFeatureDiscoveryIds`, `lastFeedbackPromptMilestoneCount`, `feedbackPromptDismissed`).
  - Implemented 6-screen interactive onboarding V2 (`OnboardingInteractiveV2Pages.kt` + `OnboardingScreen.kt` + `ExecutingViewModel.kt` + `ExecutingAppShell.kt`):
    1. Welcome (`"Less intention.\nMore execution."`, animated ring, `"Get Started"`, `"Restore Backup"`, EVOREZ LABS signature)
    2. Interactive Product Demo (`"Build momentum."`, isolated sample dashboard with live ring/score/streak/haptics and zero persistence)
    3. Personalization (`"What are you working towards?"`, 6 multi-select persona cards mapped to `BuiltInTemplates`/`OnboardingEngine`, skippable)
    4. Choose Your Style (`"Make it yours."`, swipeable 6-edition previews, Light/Dark toggle, fullscreen preview, compact swatches without color names, no silent entitlement unlock)
    5. First Plan (`"Start small."`, editable starter plan, collapsed `"Customize"` schedule/icon/color options, custom habit, `"Start Empty"`, duplicate prevention)
    6. Ready (`"You're ready."`, personalized preview + `"Start Executing"`, excluded for existing users, interrupted step recovery).
- [x] **BATCH C — Optional Feature Discovery & Contextual Permission UX**
  - Created `FeatureDiscoveryCatalog.kt` (`FeatureDiscoveryId`, `FeatureDiscoveryTipCard`, `FeatureDiscoveryTourSheet`) covering 10 non-mutating interactive visual sandboxes (`Focus Mode`, `App Protection`, `Guided Routines` Water→Stretch→Read, `Daily Grid`, `Brain Dump`, `Journal`, `Weekly Boss Fight`, `Streak Freeze`, `Execution Flex Cards`, `Guided Programs`), wired into `FocusScreen.kt` and `SettingsScreen.kt`.
  - Created `VisualPermissionPrimerSheet.kt` for Notifications, Usage Access, Accessibility Guard (full prominent informed consent disclosure), Microphone, and Backup Directory, wired into `NotificationPermissionHelper.kt`, `FocusSheetsAndDialogs.kt`, `VoiceJournalComponents.kt`, and `BackupRestoreScreen.kt` with `ON_RESUME` status refresh.
- [x] **BATCH D — Premium Paywall Redesign & Upgrade Sheets**
  - Preserved all central `PremiumPlanCatalog` pricing (`₹99 / ₹249 / ₹799 / ₹1,499`), comparison, FAQ, `"Continue Free"`, and `"Purchases coming soon"` contracts.
  - Added dormant `PremiumTrialOfferSpec.INACTIVE` + `PremiumTrialSlot` (zero fictional trials or billing dates).
  - Upgraded `PremiumUpgradeSheet` in `PremiumComponents.kt` with optional `highlightedEdition`, `contextBadge`, `"Full Preview"` interactive launch, and preservation of unsaved edits; wired cleanly into `AppearanceStudioScreen.kt`.
- [x] **BATCH E — Six-Edition Home Dashboard Polish**
  - Overhauled `AuraVisuals.kt` & `AuraScreens.kt` (luminous layered Light mist waves + radial blooms; AMOLED Dark aurora wave contours + elevated dark glass cards; Today summary badge below greeting).
  - Moved `HomePersonalGrowthStrip` below primary hero/execution summary across all 6 editions (`HomeScreen.kt`, `VertexScreens.kt`, `NeonScreens.kt`, `LuminaScreens.kt`, `MochiScreens.kt`, `AuraScreens.kt`) and refined `InboxQuickAccessBar.kt` chips.
- [x] **BATCH F — Settings, Appearance, Journal & Task Editor Polish**
  - Decluttered `SettingsScreen.kt` (collapsible `"Interface & Smart Prompts"` and `"More Behavior & Defaults"`), `AppearanceStudioScreen.kt` (collapsible `"Optical Depth Tuning"`), and `JournalScreen.kt` (collapsible `"Formatting"` chip for distraction-free writing); verified `TaskEditorSheet.kt` `"More Options"` progressive disclosure & Trackers direct +/- and mood selectors preserved.
- [x] **BATCH G — Micro-Interactions, Motion, Empty States, Feedback & Safe Insets**
  - Upgraded `ExecutingEmptyState` (`ExecutingComponents.kt`) with lightweight Canvas halo illustration + `48.dp` CTA target + `420.dp` readable max-width, and wired `InboxScreen.kt` to `ExecutingEmptyState`.
  - Created offline `FeedbackPromptPolicy.kt` & `MilestoneFeedbackCard.kt`, wired via `HomePersonalGrowthState` in `BossAndVariableRewardsComponents.kt`, `ExecutingAppShell.kt`, and `HomeScreen.kt`.
  - Audited `navigationBarsPadding()` / `imePadding()` / `rememberSafeAreaInsets()` across new sheets and editors.
- [x] **BATCH H — Regression Tests, Visual Previews & Final Audit**
  - Added `P1b1008ExperienceOverhaulTest.kt` (unit tests) and `P1b1008ExperienceInstrumentedTest.kt` (Compose instrumentation tests).
  - Generated 24 clearly labeled **simulated UI mockups** under `previews/p1_b10_0_8/` (uncommitted).
  - Static XML/Kotlin/Manifest/Config audit completed (live Gradle build/test deferred — sandbox has no local JDK).
