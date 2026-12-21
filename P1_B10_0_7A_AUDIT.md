# PHASE P1-B10.0.7A — DEEP FUNCTIONAL AUDIT & TRACEABILITY MATRIX

- **Branch:** `arena/bce92a81-executing` (baseline `becb789`, `applicationId = in.evorez.executing`, `versionCode = 19`, `versionName = "1.0.0.3"`, `minSdk = 26`, `targetSdk = 35`)
- **Audit Mode:** Static source inspection across all domain engines, Room schema/migrations, DataStore preferences, Backup/Security, WorkManager/Receivers/Widgets, 6-Edition UI shells, and unit tests.
- **Runtime Environment Note:** This workspace container has no local JDK or `./gradlew` wrapper (`java: command not found`), so **nothing is marked `IMPLEMENTED AND RUNTIME VERIFIED`** in this audit until compiled and executed in Android Studio / GitHub Actions CI.

---

## 1. Feature Traceability Matrix (Pre-Repair Audit Baseline)

| # | Feature / Sub-Feature | Exact File(s) & Symbol(s) | UI Entry Point (6 Editions) | Persistence / Worker / Receiver | Pre-Repair Classification | Confirmed Gaps / Limitations |
|---|---|---|---|---|---|---|
| 1a | Voice Journal Recording & Waveform | `VoiceJournalRecorder.kt`, `VoiceJournalComponents.kt` (`VoiceJournalEditorSection`) | Journal -> Entry Editor -> Record Audio (all 6 editions via `Routes.JOURNAL`) | `VoiceJournalStorage`, `voice_journal_attachments` (`ExecutingDatabase` v7) | `PARTIALLY IMPLEMENTED` | Preview state lost on rotation (`remember` vs `rememberSaveable`); Save button lacks double-tap guard. |
| 1b | Voice Journal Playback & Audio Lifecycle | `VoiceJournalPlayer.kt`, `VoiceJournalComponents.kt` | Journal -> Entry Editor -> Play/Pause/Seek | Decrypted temp file in `cacheDir/voice_playback_tmp` | `PARTIALLY IMPLEMENTED` | Missing `AudioManager.ACTION_AUDIO_BECOMING_NOISY` receiver; `ON_STOP`/lock pauses instead of stopping & cleaning decrypted temp files. |
| 1c | Voice Audio At-Rest Encryption | `VoiceJournalStorage.kt`, `SelectiveCryptoEngine.kt`, `ExecutingViewModel.kt:saveVoiceAttachmentFromTempFile` | Settings / Privacy -> Encrypt Voice Files (`voiceJournalEncryptFiles`) | Keystore AES-256-GCM (`master_key`) | `PARTIALLY IMPLEMENTED` | `VoiceJournalStorage` gates encryption on `SelectiveEncryptionConfig.ENABLE_SELECTIVE_ENCRYPTION` (`false`), leaving audio plaintext; ViewModel/Backup check `appLockEnabled` only instead of `voiceJournalEncryptFiles \|\| appLockEnabled`. |
| 1d | Voice Backup / Restore / Share | `BackupManager.kt`, `BackupRestoreScreen.kt`, `res/xml/file_paths.xml` | Data & Backup (all 6 editions via `Routes.BACKUP_RESTORE`) | JSON v2 `voiceJournalAttachments` + `voiceAudioAssets` (Base64) | `PARTIALLY IMPLEMENTED` | `BackupManager` `10 MB` cap conflicts with `VoiceJournalStorage` `50 MB`; no pre-decode Base64 size/path-traversal/duplicate-ID guards; `BackupPreview` omits voice asset metrics/warnings; plaintext export dialog omits unencrypted audio warning; missing `FileProvider` Share Backup action. |
| 2a | Markdown Export & Obsidian Sync | `MarkdownExportEngine.kt`, `MarkdownSafStorage.kt`, `MarkdownExportSheet.kt` | Journal / Backup & Restore / Settings -> Export Markdown | SAF tree URI + SHA-256 manifest (`markdownManifestJson`) | `PARTIALLY IMPLEMENTED` | `buildWeeklyReviewDoc` matches year substring instead of exact `weekKey`; `buildMonthlyReviewDoc` omits saved `MONTHLY` review notes; `sanitizeSlug`/`sanitizeHashtag` strip non-ASCII/Hindi Unicode letters. |
| 2b | Scheduled Auto Markdown Export | `MarkdownExportWorker.kt`, `ReminderScheduler.kt:1367`, `ExecutingApplication.kt:66` | Markdown Export Sheet -> Daily Auto-Export toggle | WorkManager `PeriodicWorkRequest` + `BOOT_COMPLETED`/`TIMEZONE_CHANGED` | `PARTIALLY IMPLEMENTED` | UI promises exact `"Runs daily at ..."` timing despite approximate WorkManager scheduling; lacks AppLock plaintext-export warning in sheet. |
| 3 | Weekly Boss Fight (12 Bosses & Reconciliation) | `BossFightEngine.kt`, `BossArtworkCanvas.kt`, `BossAndVariableRewardsComponents.kt`, `ExecutingViewModel.kt` | Ranks & Rewards + Home card (`bossShowOnHome`) | `bossWeeklyStateJson`, `bossCollectionJson`, `reward_ledger` | `PARTIALLY IMPLEMENTED` | `BossArtworkCanvas` already implements 12 distinct `artVariant.mod(12)` geometric vector patterns (`0..11`), **but** Boss victory never records/revokes `SOURCE_BOSS_VICTORY` in `reward_ledger`, and Widget/Notification habit completion bypasses immediate reconciliation. |
| 4 | Streak Freeze & Coexistence | `StreakFreezeEngine.kt`, `StreakCalculator.kt`, `ExecutionStatsCalculator.kt`, `StreakDetailsScreen.kt` | Streak Details + Habit Detail + Stats + Widgets + Home | `streakFreezeEnabled`, `streakFreezeTokens`, `streakRescuedDateIsos`, `streakProtectionHistoryJson` | `PARTIALLY IMPLEMENTED` | Global `calculateExecutionStreak` honors `rescuedDateIsos`, **but** per-habit `StreakCalculator.calculate(habit, logs, today)` lacks `rescuedDateIsos`, causing divergence across Habit Detail, Stats, Widgets, Markdown Export, and all non-Classic editions. `streakRescueEnabled == false` preserved. |
| 5 | Variable Rewards & Ledger | `VariableRewardEngine.kt`, `BossAndVariableRewardsComponents.kt`, `ExecutingViewModel.kt` | Ranks & Rewards + Home completion banner | Room `reward_ledger` (`RewardLedgerEntryEntity`) | `PARTIALLY IMPLEMENTED` | Focus session completion passes `"focus_..."` key to `onCompletionGamificationEvent`, which silently ignores non-`habit_` keys; `programLedgerKey` is never recorded; Widget/Notification completions skip immediate evaluation. |
| 6 | Supportive Commitments | `CommitmentEngine.kt`, `ExecutingViewModel.kt`, `HomeScreen.kt`, `TaskEditorSheet.kt`, `HabitDetailScreen.kt` | Habit Editor + Home Reset Card + Habit Detail | Room `commitment_challenges` (`CommitmentChallengeEntity`) | `PARTIALLY IMPLEMENTED` | `reminderSent` is never delivered as a one-time Quiet-Hours/privacy-aware notification; completing the habit does not auto-complete active challenge; `HabitDetailScreen` lacks commitment history UI. |
| 7 | Guided Programs (30/66 Days) | `GuidedProgramCatalog.kt`, `GuidedProgramEngine.kt`, `GuidedProgramsSection.kt`, `TemplatesScreen.kt` | Templates & Guided Programs (`Routes.TEMPLATES`) | Room `guided_program_enrollments` | `PARTIALLY IMPLEMENTED` | Only 5 stages defined (Days 36–66 repeat Week 5); 4/8 programs lack 66-day option; `pause`/`resume` doesn't adjust `startDateIso` (day index jumps); linked habit completions don't auto-check-in today's day; completion doesn't record `SOURCE_PROGRAM_COMPLETION`. |
| 8 | Custom Launcher Icon Switcher | `LauncherIconManager.kt`, `DensityAndIconStudioCards.kt`, `AndroidManifest.xml`, `ExecutingApplication.kt:65` | Appearance Studio -> App Icon (`LauncherIconStudioCard`) | 9 `<activity-alias>` entries + `launcherIconKey` | `IMPLEMENTED BUT RUNTIME UNVERIFIED` | Safe enable-target-before-disable order + startup reconcile verified statically; `VERTEX` edition hides `AppearanceStudio` behind long-press only. |
| 9 | Layout Density (`CardDensity`) | `ExecutingDensityTokens.kt`, `ExecutingTheme.kt`, `DensityAndIconStudioCards.kt`, `ExecutingComponents.kt` | Appearance Studio -> Layout Density (`LayoutDensityStudioCard`) | `cardDensity` (`COMPACT`, `COMFORTABLE`, `SPACIOUS`) | `PARTIALLY IMPLEMENTED` | `ExecutingTheme.density` is ONLY read in `ExecutingCard` (`ExecutingComponents.kt:544`); list spacing, section gaps, margins, row min-heights, and widgets ignore it. |

---

## 2. Six-Edition Parity Matrix (Pre-Repair)

| Capability | CLASSIC | VERTEX | NEON | LUMINA | MOCHI | AURA |
|---|---|---|---|---|---|---|
| Voice Journal (`Routes.JOURNAL`) | Reachable | Reachable | Reachable | Reachable | Reachable | Reachable |
| Markdown Export (`MarkdownExportSheet`) | Reachable | Reachable (Journal/Backup) | Reachable | Reachable | Reachable | Reachable |
| Ranks, Boss & Rewards (`Routes.RANKS_REWARDS`) | Reachable + Home Card | Reachable (no Home strip) | Reachable (no Home strip) | Reachable (no Home strip) | Reachable (no Home strip) | Reachable (no Home strip) |
| Streak Freeze (`Routes.STREAK_DETAILS` + `HabitDetail`) | Reachable | Reachable | Reachable | Reachable | Reachable | Reachable |
| Guided Programs (`Routes.TEMPLATES`) | Reachable | Reachable | Reachable | Reachable | Reachable | Via Settings only (`onOpenTemplates` missing on `AuraScreens`) |
| Launcher Icons & Density (`Routes.APPEARANCE_STUDIO`) | Reachable | **Hidden (long-press only)** | Reachable | Reachable | Reachable | Reachable |
| Home Boss / Commitment / Reward Strip | Present | **Missing** | **Missing** | **Missing** | **Missing** | **Missing** |

---

## 3. Pre-Existing Test & Schema Defects Caught

1. `P1b1007PersonalGrowthTest.kt:169`: Asserted `commitmentDeadlineDays == 2`, whereas `HabitEntity` (`Entities.kt:125`) and `MIGRATION_6_7` (`DatabaseMigrations.kt:366`) both specify `1`.
2. `P1b1007PersonalGrowthTest.kt:446`: Asserted `ALL_PROGRAMS.first().supportedDurations` contains `30, 66`, whereas `study_reset` only declared `listOf(30)`.
3. `P1b1007PersonalGrowthTest.kt:458`: Referenced `summary.completedCount`, which does not exist on `ProgramProgressSummary` (`completedDaysCount` + `recoveryDaysCount`).
4. Missing `androidTest` instrumentation coverage for Room `4->7`, `5->7`, `6->7` migrations and Compose UI smoke flows.

---

## 4. Repair Plan (Batches A–H)

- **Batch A:** Voice Journal encryption (independent of `ENABLE_SELECTIVE_ENCRYPTION`), `ACTION_AUDIO_BECOMING_NOISY`, `ON_STOP` stop+cleanup, double-tap & rotation preservation, unified `10 MB` backup cap, bounded Base64/path/ID validation, `BackupPreview` voice metadata/warnings, `FileProvider` Share Backup.
- **Batch B:** Markdown exact weekly/monthly review keys, Unicode-safe slugs/hashtags, honest WorkManager copy + AppLock export notice.
- **Batch C:** 12 distinct vector Boss Canvas designs (`0..11`), Boss victory `reward_ledger` grant & Undo revocation, Focus/Program variable rewards, unified `PersonalGrowthSyncHelper` for Widget + Notification + ViewModel habit completions.
- **Batch D:** Per-habit `StreakCalculator.calculate(..., rescuedDateIsos)` (when `streakProtectionEnabled == true`, without inflating `completionRatePercent`), Commitment auto-completion on habit log, one-time Quiet-Hours/privacy-aware Commitment reminder notification, Commitment history in `HabitDetailScreen`.
- **Batch E:** Guided Programs 10-stage 66-day progression for all 8 programs, pause/resume `startDateIso` shift, future-start clarity, automatic linked-habit day check-in.
- **Batch F:** Wire `ExecutingTheme.density` into shared UI components/screens/widgets; create shared `HomePersonalGrowthStrip`; wire visible `AppearanceStudio` & `Templates` & `HomePersonalGrowthStrip` parity across all 6 editions.
- **Batch G & H:** Fix `P1b1007PersonalGrowthTest.kt`, expand unit tests for every repaired defect, add `P1b1007InstrumentationTest.kt` in `androidTest`, run static identifier/lint/manifest/constraint audits, and update `P1_B10_0_7A_AUDIT.md`.

---

## 5. Post-Repair Implementation & Static Verification Status (Batches A–H)

> **Build / Execution Status:** `IMPLEMENTED — STATICALLY VERIFIED, RUNTIME/GRADLE EXECUTION PENDING` (sandbox lacks local JDK/`./gradlew`; full compilation, unit tests, lint, and instrumentation runs must execute on GitHub Actions CI or Android Studio).

| Batch | Scope | Key Files Updated | Status |
|---|---|---|---|
| **A** | Voice Journal AES-GCM independent of `ENABLE_SELECTIVE_ENCRYPTION`, `ACTION_AUDIO_BECOMING_NOISY`, `ON_STOP` cleanup, rotation/double-tap guards, unified `10 MB` cap, path/Base64/ID validation, metadata-only warning, `FileProvider` `.execbak` share | `VoiceJournalStorage.kt`, `VoiceJournalRecorder.kt`, `VoiceJournalPlayer.kt`, `VoiceJournalComponents.kt`, `ExecutingViewModel.kt`, `BackupManager.kt`, `BackupRestoreScreen.kt`, `res/xml/file_paths.xml` | Complete |
| **B** | Markdown exact Weekly/Monthly `periodKey` matching, Unicode `\p{L}\p{N}` slug/hashtag support, honest WorkManager copy, App Lock plaintext warning | `MarkdownExportEngine.kt`, `MarkdownExportSheet.kt` | Complete |
| **C** | `PersonalGrowthSyncHelper` authoritative coordinator for Boss Victory ledger + Undo revocation, Focus/Program Variable Rewards (`upsertRewardLedgerEntry`), Commitments + Quiet-Hours notification, and linked Guided Program check-in across UI, Widgets (`IncrementHabitWidgetAction`, `ToggleHabitWidgetAction`), and Notifications (`NotificationActionReceiver`) | `VariableRewardEngine.kt`, `ExecutingRepository.kt`, `PersonalGrowthSyncHelper.kt`, `ReminderScheduler.kt`, `ExecutingWidgets.kt`, `ExecutingViewModel.kt` | Complete |
| **D** | Per-habit `rescuedDateIsos` propagation across `ExecutionStatsCalculator`, `StreakCalculator`, `MarkdownExportEngine`, `ExecutingWidgets`, `ExecutingAppShell`, `UniversalWidgetBoard`, `HabitDetailScreen`, and all 6 editions (`VertexScreens`, `NeonScreens`, `LuminaScreens`, `MochiScreens`, `AuraScreens`) — **35/35** callsites verified; `HabitDetailScreen` Streak Freeze hero status, Freeze-shaded 84-day heatmap, and `COMMITMENT HISTORY` card | `ExecutionStatsCalculator.kt`, `StreakCalculator.kt`, `MarkdownExportEngine.kt`, `ExecutingWidgets.kt`, `ExecutingAppShell.kt`, `UniversalWidgetBoard.kt`, `HabitDetailScreen.kt`, `VertexScreens.kt`, `NeonScreens.kt`, `LuminaScreens.kt`, `MochiScreens.kt`, `AuraScreens.kt` | Complete |
| **E** | All 8 Guided Programs expanded to `supportedDurations = listOf(30, 66)` with 10 distinct progressive stages (`Week 1..10`); `GuidedProgramEngine.pause/resume` shifts `startDateIso` forward; `ProgramProgressSummary.daysUntilStart` surfaced in `GuidedProgramsSection` | `GuidedProgramCatalog.kt`, `GuidedProgramEngine.kt`, `GuidedProgramsSection.kt` | Complete |
| **F** | Real `ExecutingTheme.density` spacing in `TaskIconTile`, `SectionHeader`, `ExecutingSwipeActionRow`, `HomeScreen`, `TasksScreen`, `StatsScreen`, `JournalScreen`, `SettingsScreen`, and all 5 edition Home tabs; shared `HomePersonalGrowthStrip` (`LocalHomePersonalGrowthState`) wired across **all 6 editions**; visible `AppearanceStudio` entry in `VertexAppearanceScreen`; `Templates & Programs` menu entry in `AuraTopBrandBar` | `ExecutingComponents.kt`, `ExecutingSwipeActionRow.kt`, `BossAndVariableRewardsComponents.kt`, `ExecutingAppShell.kt`, `HomeScreen.kt`, `TasksScreen.kt`, `StatsScreen.kt`, `JournalScreen.kt`, `SettingsScreen.kt`, `VertexScreens.kt`, `NeonScreens.kt`, `LuminaScreens.kt`, `MochiScreens.kt`, `AuraScreens.kt`, `AuraVisuals.kt` | Complete |
| **G & H** | Fixed all pre-existing defects in `P1b1007PersonalGrowthTest.kt` (`commitmentDeadlineDays == 1`, safe filenames, `BossReconcileResult.currentState`, `completedDaysCount`/`recoveryDaysCount`, `db.commitmentChallengeDao()`), added 5 new unit tests covering all P1-B10.0.7A fixes, added `P1b1007InstrumentationTest.kt` (Android Keystore + Compose UI across 6 editions), verified XML + 35/35 `StreakCalculator` callsites statically | `app/src/test/java/in/evorez/executing/P1b1007PersonalGrowthTest.kt`, `app/src/androidTest/java/in/evorez/executing/P1b1007InstrumentationTest.kt`, `P1_B10_0_7A_AUDIT.md` | Complete (static) |

