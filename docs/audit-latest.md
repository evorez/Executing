# Static audit — 1539 string keys, 288 Kotlin files

## A. Translations
- `values-hi`: 781 of 1539 keys missing (49% done)
- `values-ur`: 781 of 1539 keys missing (49% done)
- `values-ru`: 781 of 1539 keys missing (49% done)
- next keys by call-site count: `ui_screen_lock_settings`, `ui_share_to_executing`, `ui_offline_capture_zero_background_tracking`, `ui_no_shareable_text_was_provided_by_the_sending_app`, `ui_shared_content`, `ui_optional_note`, `ui_return_to_focus`, `ui_strict_mode_lock_hold_4s_for_emergency_exit`, `ui_never_mind_stay_focused`, `ui_time_to_execute`, `ui_task_alarm`, `ui_snooze_10m`, `ui_no_saved_quotes_yet_tap_the_heart_icon_on_any_daily_quote`, `ui_today_s_actual_progress`, `ui_move_unfinished_to_tomorrow_explicit_only`

## B. Hardcoded user-facing copy outside res/
- 138 site(s)
  - `in/evorez/executing/data/backup/AchievementShareCardGenerator.kt:315` — "EARNED ON $formattedDate"
  - `in/evorez/executing/domain/engine/DisciplineRankingEngine.kt:29` — "Unranked"
  - `in/evorez/executing/domain/engine/DisciplineRankingEngine.kt:38` — "Minimal Steel Shield"
  - `in/evorez/executing/domain/engine/DisciplineRankingEngine.kt:47` — "Bronze Insignia"
  - `in/evorez/executing/domain/engine/DisciplineRankingEngine.kt:56` — "Silver Crossed Blades"
  - `in/evorez/executing/domain/engine/DisciplineRankingEngine.kt:65` — "Precision Golden Emblem"
  - `in/evorez/executing/domain/engine/DisciplineRankingEngine.kt:74` — "Amethyst Crystal & Wings"
  - `in/evorez/executing/domain/engine/DisciplineRankingEngine.kt:83` — "Sapphire & Platinum Crown"
  - `in/evorez/executing/domain/engine/DisciplineRankingEngine.kt:92` — "Titanium & Emerald Crest"
  - `in/evorez/executing/domain/engine/DisciplineRankingEngine.kt:101` — "Obsidian, Platinum & Gold Crest"
  - `in/evorez/executing/domain/engine/GuidedProgramCatalog.kt:79` — "Scholar's Rhythm"
  - `in/evorez/executing/domain/engine/GuidedProgramCatalog.kt:168` — "Iron Foundation"

## C. Public functions with no call site
- 87 candidate(s)
  - `activeDatabaseName` in `data/db/ExecutingDatabase.kt`
  - `addFocusProgressToHabit` in `data/repository/ExecutingRepository.kt`
  - `advanceChallengeStep` in `domain/engine/StreakFreezeEngine.kt`
  - `advanceDays` in `domain/engine/ExecutingClock.kt`
  - `attemptStreakRescue` in `domain/engine/StreakCalculator.kt`
  - `bindLegacy` in `data/workspace/AccountWorkspace.kt`
  - `buildInboxEntity` in `domain/engine/InboxEngine.kt`
  - `cacheByteSize` in `widget/LauncherWidgetVisualRenderer.kt`
  - `cacheEntryCount` in `widget/LauncherWidgetVisualRenderer.kt`
  - `cacheMaxBytes` in `widget/LauncherWidgetVisualRenderer.kt`
  - `cachedBookCount` in `data/repository/LibraryCatalogRepository.kt`
  - `canCreateCustomProfiles` in `domain/entitlement/FocusPremiumPolicy.kt`
  - `canShareAsEarned` in `data/backup/AchievementShareCardGenerator.kt`
  - `classifyBook` in `domain/engine/LibraryCapabilityPolicy.kt`
  - `classifyTheme` in `domain/engine/LibraryCapabilityPolicy.kt`

## D. Swallowed failures (cloud/backup/workspace)
- 23 site(s)
  - `in/evorez/executing/data/backup/BackupManager.kt:268`
  - `in/evorez/executing/data/backup/BackupManager.kt:563`
  - `in/evorez/executing/data/backup/BackupManager.kt:588`
  - `in/evorez/executing/data/backup/BackupManager.kt:593`
  - `in/evorez/executing/data/backup/BackupManager.kt:730`
  - `in/evorez/executing/data/backup/BackupManager.kt:1120`
  - `in/evorez/executing/data/backup/BackupManager.kt:1403`
  - `in/evorez/executing/data/backup/BackupManager.kt:1406`
  - `in/evorez/executing/data/backup/BackupManager.kt:1776`
  - `in/evorez/executing/data/backup/CloudBackupWriter.kt:131`

## F. Format-specifier parity in translations
- 0 mismatch(es)

## E. Standing-rule violations
- 0 site(s)
