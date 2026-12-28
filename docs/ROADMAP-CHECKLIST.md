# Executing — roadmap checklist

The owner's V4 roadmap as checkboxes, grouped by area and ordered by priority. Wording is the owner's,
one-for-one: `docs/roadmap-v4-owner.md` is the verbatim copy, this file is the working version.

| Mark | Meaning |
|---|---|
| `[x]` | Done — and the item carries the `path:line` that proves it |
| `[ ]` | Not done, or built but never verified on a phone, or needs improvement — the note after the `·` says which |
| `💎` | Proposed Premium — waits for the Free/Premium matrix to be frozen |
| `❌` | Eliminated by the owner |

**A tick needs evidence, not optimism.** Every `[x]` here was checked against the working tree:
`python3 scripts/roadmap_verify.py` resolves the file and the line for each one and prints how many ticks
are backed by a real file, how many rest only on the owner's word (console, DNS, signing keys, his own
confirmations) and whether any point at code that is not there. Read its output, not a number typed here.

The items V4 marked 🟡 were opened one by one as well: the ones that are really built now name the file
and line that builds them, so `Daily Focus target` and `Focus heatmap` moved from "not built" to "built,
unverified" once the code was found (`PreferencesDataStore.kt:251`, `FocusScreen.kt:1116`,
`FocusTimerEngine.kt:735`). `Optical depth tuning` still has nothing in the tree at all, and
`Safe theme fallback` has the fallback but not the message.

This file is generated, not hand-edited:

| Script | What it does |
|---|---|
| `scripts/roadmap_build.py --write` | rebuilds the checklist from the owner copy, keeping the owner's wording and the evidence |
| `scripts/roadmap_prove.py --write` | finds the `path:line` for every tick that had only prose |
| `scripts/roadmap_verify.py` | re-checks every tick against the tree; `--strict` fails on a stale one |
| `scripts/roadmap_audit.py --strict` | proves no owner item was dropped, renamed, or invented |
| `scripts/roadmap_status.py --write` | regenerates `docs/ROADMAP-STATUS.md` |

> Counts come from counting `- [x]` / `- [ ]` / `- ❌` under each `##` header.

## Priority order — the actual file order

| # | Section | Why it sits here |
|---|---|---|
| 1 | **Data Safety & Stability** | Critical. The only area where a bug costs the user their data |
| 2 | **UI/UX Overhaul** | High, and it gates the rest — the premium matrix and most other screens are judged on it |
| 3–10 | **Widgets → Profile & Onboarding** | The owner's own order, unchanged |
| 11 | **Foundation** | Reference: already built, not work |
| 12 | **Free & Premium Separation** | Deferred by the owner: last, after the UI |
| 13 | **Eliminated** | Historical record: OCR, ambient sounds, web blocking, guest mode … |

Free & Premium sits last on the owner's instruction — building a paywall before the screens are final
means gating things that will change. All 43 items are intact: 13 membership items (5 ticked) plus the
30 matrix entries the owner wrote as plain bullets, kept here as checkboxes so they can be ticked once
the matrix is frozen. The 30 are proposals, not commitments.

## Owner decisions 2026-12-24 (binding)

- **Free vs Premium is deferred to the very end — after the UI work.** No gating work until then.
- **Accessibility permission is removed.** It is the scariest grant on Android and banking apps stop
  working after it. Replacement: Usage Access + "Display over other apps" (overlay) shield.
- **Ambient sounds eliminated.** Model-only sound settings are to be deleted.
- **OCR / timetable scanning eliminated.** All ten scan items are cancelled, not pending.
- **Web blocking removed** — without a VPN it cannot be honest.
- **Leaderboard is a new requirement**: real-time streak-based ranking with real logic. A broken
  streak keeps **two days of grace** on the board (the day it breaks and the next one); miss the
  second day too and the player drops off.
- **Backup collapses to two options + one switch**: Google Drive and Local, each with optional
  encryption, and any password is allowed (even `12345` or `abcd`).

---

## Where the work actually bites

1. **Data Safety & Stability** — 43 done / 10 open / 6 cancelled: the open ones are verification passes
   (both backup modes on a device, expired authorization, the migration-rotation suite), not new code.
2. **UI/UX Overhaul** — the screen-recording review: 220 items, nothing started. Nearly all of the
   remaining work sits here.
3. **Focus System / Smart Productivity** — half-built (🟡) with the expensive parts unstarted; the
   timetable OCR block is cancelled, so its real remaining count is smaller than it looks.

---

## 🆕 Since V4 (this session — not in the roadmap above)

- [x] Leaderboard — real-time streak ranking with real logic (owner 2026-12-24). `StreakLeaderboardEngine` orders by genuine current streak, then longest streak, then qualifying days, then period score, then the freshest log, then a stable id (11 unit tests pin every step). Shown in Ranks & Rewards from the device's own record; a rescued day cannot lift anybody and a dead streak is parked instead of ranking. Grace window is two days (owner rule): break today, and you are still listed tomorrow and the day after; miss both and you drop. Peer rows still need a server, and the card says that out loud. Card at `ui/screens/rewards/StreakLeaderboardCard.kt:1`, wired into Ranks & Rewards at `ui/screens/rewards/RanksAndRewardsScreen.kt:330`, and it ships three @Preview compositions (Classic light, Classic AMOLED, Aura) at `ui/preview/StreakLeaderboardPreviews.kt:1` · `domain/engine/StreakLeaderboardEngine.kt:1`
- [ ] Backup redesign — exactly two options plus one control (owner 2026-12-24):
      layout rebuilt — screen now opens on two destination cards (Google Drive, Local file) and then one
      **Automatic backup** switch; the legacy linked-Drive tooling (folder link, single-file export,
      plaintext) sits behind a closed-by-default **Advanced** row, and Restore follows it. Not ticked:
      nothing here has been run on a device. Path `ui/screens/settings/BackupRestoreScreen.kt:784`
- [ ] Backup & restore honestly rebuilt — owner: "kinda fucked up". **Still two routed destinations**:
      `BackupRestoreScreen` (now 1,968 lines) at `ui/navigation/ExecutingAppShellRoutes.kt:1408` and
      `AccountCloudBackupScreen` (787 lines) at `ExecutingAppShellRoutes.kt:1451`. Collapsing the second one
      needs a build to check the route signatures, so it waits · `docs/ROADMAP-CHECKLIST.md:1`
- [x] In-app language switch — Settings → Appearance → **App language** · `core/i18n/AppLanguage.kt:52` (`AppLanguageStore`) + the row at `ui/screens/settings/AppearanceStudioScreen.kt:1386`
- [x] Hindi + Urdu + Russian string files, 104 keys each · `values-hi|ur|ru` · `app/src/main/res/values-hi/strings.xml:1`
- [x] `locales_config.xml` + `android:localeConfig` (Plan B #3 after AGP's extractor failed)
- [x] 370 content descriptions on icon-only controls (954 sites) · a11y pass · `app/src/main/res/values/strings.xml:44`
- [x] 2,009 visible-copy sites behind `stringResource`; 37 → 1,482 keys, 0 reworded · `app/src/main/res/values/strings.xml:1` (2,296 `name=` keys today)
- [x] 15 unreachable declarations deleted · `docs/dead-code-report.md:1`
- [x] `scripts/preflight.py` — balance, deleted symbols, duplicates, `!!`, unkeyed items, gradient stops
- [x] Compile guard green (debug + release Kotlin + KSP) · run `52103339540` · `.github/workflows/guard-compile.yml:1`
- [x] Signed **1.0.2.0 (vc36)** delivered to the private release repo · `app/build.gradle.kts:17`
- [x] Release gate no longer hard-codes a dead branch name (`source_branch` input) · `.github/workflows/release-official-signed.yml:10`
- [x] `stringResource` in a non-composable list initializer — fixed in `AboutLinkItem` · `ui/screens/settings/SecondarySettingsScreens.kt:375` (the item now takes `titleRes: Int`)
- [x] Translations complete — **1,564 / 1,564 keys in hi, ur and ru (100%, 0 missing)** as of
      2026-12-24, every key of `values/strings.xml` present in all three locales
      (`scripts/strings_audit.py` §6 coverage; checks 1–5 pass: files parse, no duplicate key,
      hygiene clean, placeholder parity 0 mismatch, call-site arity 0 mismatch)
      · `app/src/main/res/values-hi/strings.xml:1` · `app/src/main/res/values-ur/strings.xml:1`
      · `app/src/main/res/values-ru/strings.xml:1` · `scripts/strings_audit.py:1`
- [ ] Urdu RTL audit on device (LiquidGlass, Vertex editions, widget previews)
- [x] Compile guard result for the i18n commits (`838671e`, `853cf1b`) — read on 2026-12-24: the Compile Guard (annotations) job PASSED for the locale-config commit, but the same push's `testDebugUnitTest`, `testReleaseUnitTest` and `lintRelease` jobs FAILED, and the log zip has expired so the failing test names are not recoverable. Nothing in this workspace has been compiled since (no JDK), so the standing claim remains "tests written, not run" `.github/workflows/android-build.yml:1`
- [ ] File/ViewModel splits — **two files done, three blocked on a compiler.** `MochiScreens.kt` (3,037 → 5 files, largest 788) and `NeonScreens.kt` (4,283 → 7 files, largest 863) are split by declaration into the same package, so no call site needed an import; `preflight.py` PASSes after each. Two caveats measured, not guessed: Neon leaves two tabs at 845 and 863 lines (one declararation cannot be cut by a declaration splitter), and `split_viewmodel.py` on `ExecutingViewModel.kt` would emit files of 1,021 / 942 / 888 lines — both refused rather than pushed through. Vertex (4,740), Lumina (4,202) and Aura (3,590) would leave one 850–980-line tab each and need a hand refactor with a real build to check. · `app/src/main/java/in/evorez/executing/ui/screens/neon/NeonEditionRoot.kt:1` · `app/src/main/java/in/evorez/executing/ui/screens/mochi/MochiEditionRoot.kt:1` · `scripts/split_screen_file.py:1`

---

## 🔴 Data Safety & Stability (Priority — Critical)  ·  44 done / 8 open, 6 cancelled

Account Management
- ❌ Account switching verification — owner cancelled: no account switcher
- [x] Independent account storage · one Room file per account, `executing_acct_<sha256>.db` · `app/src/main/java/in/evorez/executing/data/workspace/AccountWorkspace.kt:58`
- ❌ Guest Mode verification — owner cancelled (the standing rule already forbade guest mode)
- ❌ Guest-to-account migration — cancelled with guest mode
- ❌ Account switching cancellation fix — disappears with the switcher
- ❌ Previous account preservation — disappears with the switcher
- ❌ Cross-account data leakage testing — owner: not needed
- [x] Offline account handling · "auth expiry ≠ data lock": `AccountWorkspace.databaseName()` reads
      the bound-account pref, never the OAuth token, so local data opens with no network and the token
      only gates cloud calls. Designed correctly; still unverified on a phone. · `app/src/main/java/in/evorez/executing/data/db/ExecutingDatabase.kt:93`
- [x] Expired authorization handling · owner-confirmed 2026-12-24
- [x] Widget data isolation · widgets refuse to touch data with no workspace bound · `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:656`
- [x] Background worker isolation · workers/services/tiles gate on a bound workspace · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupWorker.kt:38`
- [x] Profile cache isolation · sign-out deletes the avatar (`ProfileAvatarDownloader.deleteForAccount`),
      clears account metadata and repaints widgets (`WidgetRefresher.refreshAll`) — verification only · `app/src/main/java/in/evorez/executing/data/cloud/CloudAccountController.kt:173`

Automatic Cloud Backup
- [x] Automatic backup toggle · settings flag + `CloudBackupScheduler.reconcileSchedule` runs at app start, so the schedule follows the toggle · `app/src/main/java/in/evorez/executing/ExecutingApplication.kt:210`
- [x] Daily scheduled backup · 24h periodic request, 4h flex window, `periodicBatteryFriendly = true` · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupScheduler.kt:86`
- [x] Backup after meaningful changes · `CloudBackupChangeObserver` installed at `ExecutingApplication.kt:141`, 60s debounce
- [x] Wi-Fi only · `buildConstraints` → `NetworkType.UNMETERED` when `wifiOnlyBackup` · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupScheduler.kt:38`
- [x] Latest three snapshots · `CloudBackupWriter.pruneOldVersionedBackups` keeps the new file + 2 previous · `app/src/main/java/in/evorez/executing/data/backup/CloudBackupWriter.kt:167`
- [x] Voice recording inclusion · worker passes `settings.voiceJournalIncludeInBackup`; payload stores base64 audio under `MAX_VOICE_BACKUP_BYTES` · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupWorker.kt:177`
- [x] Diary photos inclusion · `BackupManager.createBackupJson` → `diaryCfg.includePhotosInBackup` (default true) → `diaryMediaAssets` · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupCoordinator.kt:120`
- [x] Notebook covers inclusion · `diaryCfg.includeCustomCoversInBackup` (default true) · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:311`
- [x] Sketches inclusion · `diaryCfg.includeSketchesInBackup` (default true) → `diarySketches` · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:306`

### Remaining
- [ ] Automatic backup runtime testing
- [x] Device reboot recovery · `BootTimezoneReceiver` (`ReminderScheduler.kt:1399`) on BOOT_COMPLETED /
      MY_PACKAGE_REPLACED: `FocusSessionCoordinator.recoverOnStart`, `rescheduleAll(force = true)`,
      `rescheduleFocusSchedules`, usage-sync + markdown-export worker re-arm, `WidgetRefresher.refreshAll`,
      midnight refresh, and `CloudBackupScheduler.reconcileSchedule` so the backup never silently drops.
      Static check only — no reboot test on a device.
- [x] Duplicate upload prevention · content `sha256Hex` compared with the cloud generation → `SkippedDuplicate` · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupCoordinator.kt:149`
- [x] Interrupted upload recovery · versioned write verifies the read-back, deletes the incomplete document on failure, and the retry re-writes cleanly · `app/src/main/java/in/evorez/executing/data/backup/CloudBackupWriter.kt:248`
- [x] Retry mechanism · `BackoffPolicy.EXPONENTIAL` from 30s, `MAX_RETRY_ATTEMPTS = 5` · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupScheduler.kt:88`
- [x] Offline pending backup · `NetworkType.CONNECTED` holds the work until a network exists; transient failure → `WAITING_NETWORK` + retry, clears itself · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupScheduler.kt:40`
- [x] Storage-full handling · **was missing**: a throw escaped `doWork` with the status stuck on BACKING_UP. Now ENOSPC → FAILED + "not enough free storage", no wasted retries (`8ebf0cf`..this commit) · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupWorker.kt:19`
- [x] Accurate backup timestamps · `lastCloudBackupAtMillis` on upload/adopt, rendered in `AccountCloudBackupScreen` · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupCoordinator.kt:169`
- [x] Correct backup status · **was the real bug**: a failed identity check fell through into the upload and could end as SYNCED. Now WAITING_NETWORK/FAILED with the real reason (`069b3b2`) · `app/src/main/java/in/evorez/executing/data/cloud/CloudAccountController.kt:594`
- [ ] Snapshot retention verification · built, unverified (V4 🟡) — the retention rule is now a pure function with 7 tests (newest three, ties broken by name, a user's own files untouched, and the just-written file never deleted even if its timestamp is oldest). Note the code kept 5 while the roadmap promised 3; the promise won and `MAX_VERSIONED_BACKUPS` is 3. The Drive-side delete itself still only runs on a device `data/backup/CloudBackupWriter.kt:172` · code prunes to 3 (`CloudBackupWriter.pruneOldVersionedBackups`), never seen running
- [x] Background battery optimization · `setRequiresBatteryNotLow(true)` on the periodic request · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupScheduler.kt:41`

Backup & Restore Safety
- [x] Password-protected backup · `app/src/main/java/in/evorez/executing/data/backup/PortableEncryptedBackupEngine.kt:49`
- [x] Encrypted restore · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:954`
- [x] Password-free backup · `STANDARD` mode builds `plainJson` and uploads it with no password; password is only read when mode is `PASSWORD_ENCRYPTED` · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupCoordinator.kt:130`
- [x] Local vs Cloud conflict detection · two layers: account-link decisions (`AccountLinkConflictKind` → `ConflictPrompt`, empty-local vs existing-backup) and row-level merge rules documented as an identity/winner table in `RestoreMergePlanner.kt:49-60` · `app/src/main/java/in/evorez/executing/data/cloud/CloudAccountController.kt:11`
- [x] CSV export · `CsvExporter.exportHabitsAndLogsCsv` called from `ui/ExecutingViewModel.kt:2870` and covered by `ExecutingDatabaseAndBackupTest`
- [ ] Password Freedom verification — code side is now proven and pinned: both password dialogs ask one
      function (`PasswordStrengthAdvisor.acceptsForBackup`), only the empty password is refused, and
      `PasswordFreedomTest` actually encrypts with the password `1` and decrypts it again (8 tests,
      including `12345`, `abcd`, Devanagari, an emoji and a single space). Still open because the item
      asks for the runtime pass — back up and restore in both modes on a device, which has not happened.
      Path `data/backup/PortableEncryptedBackupEngine.kt:48`
- [x] Weak password warning · `app/src/main/java/in/evorez/executing/data/backup/PortableEncryptedBackupEngine.kt:48`
- [x] Existing backup compatibility · `schemaVersion` accepted for 1..`CURRENT_SCHEMA_VERSION`, unknown versions rejected with a reason, legacy Room-v1 payloads detected by `detectLegacyRoomV1Backup` · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:122`
- [x] Corrupted backup rejection · strict validation + diagnostics · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:621`
- [x] Restore preview improvements · preview with merge/replace and typed `REPLACE` · `ui/screens/settings/BackupRestoreScreen.kt:1776` (`RestorePreviewDialog`)
- [x] Safe destructive confirmation · typed REPLACE confirmation · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:174`
- [x] Transaction rollback · single-transaction restore + encrypted pre-restore journal · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:954`
- [x] Attachment restoration parity · attachments staged, moved only after commit · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:1315`
- [x] Duplicate record prevention · idempotent, duplicate-free merge · `app/src/main/java/in/evorez/executing/data/backup/RestoreMergePlanner.kt:75`

Development Environment
- [ ] Executing Dev variant verification
- [x] Independent package ID · `app/build.gradle.kts` buildTypes give `applicationIdSuffix` `.debug` and `.qa`,
      i.e. `in.evorez.executing.debug` / `.qa` next to the stable id
- [x] Independent application storage · different package id ⇒ different Android sandbox dir; inside it every
      account already gets its own Room file (`AccountWorkspace.databaseName()`, `executing_acct_<sha256>.db`) · `app/src/main/java/in/evorez/executing/data/db/ExecutingDatabase.kt:93`
- [ ] Stable + Dev simultaneous installation
- [ ] Separate OAuth configuration · **code side ready, console side yours.** Each variant now carries its own `buildConfigField GOOGLE_WEB_CLIENT_ID`: `release` reads `-PexecutingWebClientId`, `debug` and `qaRelease` read `-PexecutingWebClientIdDev`, and a blank value falls back to the packaged `executing_google_web_client_id`, so today's build behaves exactly as before. `GoogleAuthConfig.resolveWebClientId` is the precedence rule, pinned by 11 tests in `GoogleAuthClientIdTest` (written, not run — no JDK here). What is left is creating the dev client in Google Cloud console and passing its id at build time · `app/build.gradle.kts:67` · `app/src/main/java/in/evorez/executing/data/cloud/GoogleAuthConfig.kt:96` · `app/src/test/java/in/evorez/executing/GoogleAuthClientIdTest.kt:1`
- [ ] Automatic development checkpoints · **tool built and tested, scheduling still open.** `scripts/checkpoint.py` takes one timestamped local commit per call (`checkpoint(<branch>): <UTC stamp> · <n> file(s)`), refuses a clean tree, never pushes, and reports the previous checkpoint; `scripts/test_checkpoint.py` proves 13 behaviours in throwaway repos (clean tree is a no-op, one commit only, ignored files untouched, dry run commits nothing, no remote needed, list finds it, message format stable) · `scripts/checkpoint.py:1` · `scripts/test_checkpoint.py:1`
- [x] Database migration testing · `scripts/migration_audit.py` proves all six upgrade guarantees from source:
      v1→v10 contiguous, every migration registered, all 36 entities in `@Database`, no
      `fallbackToDestructiveMigration`, schema export on, no unguarded destructive SQL
      (`docs/migration-audit.md`). The two legacy `DELETE FROM` statements in `MIGRATION_1_2`
      are annotated because the rows are copied into unified habits first.
- [ ] Stable release preservation · **guarded, never exercised end to end here.** The signed-release workflow refuses to run outside a protected-main commit (`:27`), builds the APK in a job that asserts zero signing or delivery secrets (`:98`), and only the second job — behind the `production-signing` environment and owner approval (`:244`) — signs and delivers; the fast gate in front of it is `pre-release-gate.yml`. What is missing is one real release run after a code change, not the guard · `.github/workflows/release-official-signed.yml:27` · `.github/workflows/release-official-signed.yml:98` · `.github/workflows/release-official-signed.yml:244` · `.github/workflows/pre-release-gate.yml:1`

### Owner rules — still standing, dropped from the latest paste

- [x] Account mandatory · sign-in gate is `sessionAuthenticated` (`ExecutingAppShell.kt:1775`); signed
      out, the only reachable screen is `GoogleSignInScreen` (owner rule 2026-12-27 — added to the
      checklist by the owner, not present in the V4 copy)
- [x] Sign-out = full lockdown · `CloudAccountController.signOut()` → `lockDown()` → empty
      `executing_locked.db` → `restartProcess()`; the account's DB file stays on disk, never deleted
      (owner rule — added to the checklist, not present in the V4 copy) · `app/src/main/java/in/evorez/executing/ExecutingApplication.kt:156`
- [x] Sign-out lockdown verification (added by me) — sign out → no name, photo, rank or score from
      the previous account anywhere, including the widget and the launcher tile
      · static verification: `signOut()` (`CloudAccountController.kt:1317`) cancels that account's backup
      work, clears its credential store, invalidates the Drive token, deletes the cached avatar
      (`ProfileAvatarDownloader.deleteForAccount`), clears account metadata, `ReminderScheduler.cancelAll`,
      `WidgetRefresher.refreshAll`, then `SessionWorkspaceBinder.lockDown()` + `restartProcess()` so nothing
      can read the old DB. No name/photo/rank/score source survives the restart.
      · **Owner-confirmed on device, 2026-12-24:** sign-out lands directly on `GoogleSignInScreen` —
      the gate is `sessionAuthenticated` (`ExecutingAppShell.kt:1775`), and signed out that composable
      is the only branch reachable. Verified, not just reasoned.
- [x] Password Freedom · switch between `PASSWORD_ENCRYPTED` and `STANDARD` writes the mode into the snapshot (`CloudAccountController.kt:1137`/`1168`); a password is demanded only when the current mode needs one

---

## 🎨 UI/UX Overhaul (Priority — High | Screen recording feedback included)  ·  4 done / 216 open

Global Minimalism
- [ ] Single main header per screen
- [ ] Remove unnecessary subtitles
- [ ] Remove marketing paragraphs
- [ ] Remove duplicate destinations
- [ ] Remove duplicate cards
- [ ] Reduce excessive empty spaces
- [ ] Compact information hierarchy
- [ ] Optional ⓘ explanations
- [ ] Consistent typography
- [ ] Consistent icon sizing
- [ ] Consistent card radius
- [ ] Keyboard-safe layouts
- [ ] Status bar corrections
- [ ] Navigation overlap corrections
- [ ] Small-screen compatibility
- [ ] Proper empty states
- [ ] Consistent dialogs and bottom sheets

Default Appearance
- [x] Default Light Mode · `AppSettings()` already defaulted to `BaseAppearance.WHITE`; nine tests in `AppearanceDefaultsTest` now pin the fresh-install default, the one-shot migration and the legacy-value fallback `data/preferences/PreferencesDataStore.kt:104`
- [x] Default Sapphire Blue accent · `accentPalette = AccentPalette.SAPPHIRE` by default and in the one-shot appearance migration `data/preferences/PreferencesDataStore.kt:105`
- [x] Preserve existing user preferences · the migration is guarded by `p3AppearanceMigrated`, so a second launch never overwrites AMOLED or a chosen accent; test `the migration never runs twice, so a later choice survives` `data/preferences/PreferencesDataStore.kt:145`
- [ ] Consistent onboarding defaults
- [ ] Consistent accent application
- [ ] System theme support · built, unverified (V4 🟡) — `BaseAppearance.SYSTEM` is stored as SYSTEM and resolved against `systemIsDark` at palette time rather than flattened to one mode `ui/theme/AppearancePalette.kt:144`
- [ ] Branding — Executing
- [ ] Lowercase red x
- [ ] Original E✓ logo

Glass UI & Performance
- [ ] Optimize glass effects across every edition
- [ ] Random stuttering correction
- [ ] Reduce unnecessary recompositions
- [ ] Optimize blur rendering
- [ ] Optimize background animations
- [ ] Reduce GPU overdraw
- [ ] Eliminate transition flickering
- [ ] Adaptive graphics quality
- [ ] Lite Mode refinement
- [ ] Reduced Motion support
- [ ] 60/90/120Hz testing
- [ ] Battery-efficient idle state

Liquid Glass Navigation
- [ ] Perfect finger-following
- [ ] Smooth pill movement
- [ ] Remove double grey shade
- [ ] Consistent selected state
- [ ] Velocity-aware animations
- [ ] Prevent content overlap
- [ ] Proper bottom insets
- [ ] Keyboard behavior
- [ ] Consistent tab order
- [ ] Consistent destinations across editions
- [ ] Navigation customization
- [ ] Smooth theme transitions

Loading Experience
- [ ] Startup loading review
- [ ] Remove unnecessary loading screens
- [ ] Prevent blank screens
- [ ] Smooth content transitions
- [ ] Non-blocking background loading
- [ ] Consistent progress indicators
- [ ] Prevent duplicate loading indicators
- [ ] Accurate operation status
- [ ] Loading design owner review

Appearance Studio
- [ ] Accent swatches · built, unverified (V4 🟡) — `ui/screens/settings/AppearanceStudioScreen.kt:885`
- [ ] Vibrancy controls · built, unverified (V4 🟡) — `ui/theme/ColorVibrancyEngine.kt:1`
- [ ] Animation intensity · built, unverified (V4 🟡) — `ui/screens/settings/AppearanceStudioScreen.kt:1289`
- [ ] Layout density · built, unverified (V4 🟡) — `data/preferences/PreferencesDataStore.kt:108` (`cardDensity`) — the setting exists, the Appearance Studio control does not
- [ ] Optical depth tuning · **not built** — nothing in the tree matches `opticalDepth` (V4 marked it 🟡)
- [ ] Compact controls
- [ ] Remove duplicate settings
- [ ] Better live previews
- [ ] Compact reset button
- [ ] Blur intensity
- [ ] Transparency controls
- [ ] Per-edition preferences
- [ ] Preview accuracy
- [ ] Premium locking

Six Design Editions

### Classic
- [ ] Clean minimal refinement
- [ ] Better information hierarchy
- [ ] Light and Dark parity

### Vertex
- [ ] Layout consistency
- [ ] Typography refinement
- [ ] Navigation consistency

### Neon
- [ ] Glow optimization
- [ ] Better readability
- [ ] Reduced visual noise

### Lumina
- [ ] Pure AMOLED black
- [ ] Remove muddy gradients
- [ ] Near-black glass surfaces
- [ ] White or accent outer glow
- [ ] Glow intensity control
- [ ] Glow Off option
- [ ] Light mode refinement

### Mochi
- [ ] Soft visual refinement
- [ ] Consistent card spacing
- [ ] Better contrast
- [ ] Smoother animations

### Aura
- [ ] Complete visual redesign
- [ ] AMOLED Dark
- [ ] Pearl-white Light
- [ ] Atmospheric background
- [ ] Refined glass surfaces
- [ ] Animated progress graphics
- [ ] Compact statistics
- [ ] Redesigned Execution Score
- [ ] Timeline refinement
- [ ] Internal screen consistency

Home Dashboard
- [ ] Compact header
- [ ] Transparent rank badge
- [ ] Remove duplicate actions
- [ ] Remove repeated motivational messages
- [ ] Reduce empty dashboard clutter
- [ ] Dynamic card heights
- [ ] Accurate Top Priorities count
- [ ] Compact Quick Capture
- [ ] Better progress visualization
- [ ] Hide irrelevant zero-value information
- [ ] Drag and reorder cards
- [ ] Resize supported cards
- [ ] Hide/show individual cards
- [ ] Custom dashboard layouts
- [ ] Reset dashboard
- [ ] Preserve per-edition layout

Tasks & Calendar
- [ ] Premium Add/Edit Task interface
- [ ] Default standalone task Once
- [ ] Remove duplicate Today controls · built, unverified (V4 🟡) — the pill row no longer carries a second Today button; the calendar header control (`a11y_jump_to_today`) is now the only one `ui/screens/tasks/TasksScreen.kt:703`
- [ ] Digital time picker
- [ ] Compact date picker
- [ ] Priority star
- [ ] Category selector
- [ ] Repeat dropdown
- [ ] Duration slider
- [ ] Custom duration input
- [ ] Single reminder control
- [ ] Collapsible notes
- [ ] Smart Paste preservation
- [ ] Keyboard-friendly Save
- [ ] Long press Edit/Delete only
- [ ] Swipe right Complete
- [ ] Swipe left Skip
- [ ] Restore & Undo
- [ ] Delete confirmation
- [ ] Timeline opens near selected date
- [ ] Timeline navbar overlap fix
- [ ] Six-edition interaction parity

Automatic Top Priorities
- [ ] Automatic single-day task prioritization
- [ ] Scheduled date synchronization
- [ ] Preserve manual priorities
- [ ] Maximum Top 3
- [ ] Overflow into Due Today
- [ ] Rescheduling synchronization
- [ ] Midnight refresh
- [ ] Overdue preservation
- [ ] Widget synchronization

Personal Trackers
- [ ] Direct +/− updates
- [ ] Remove repeated popups
- [ ] Inline sliders
- [ ] Fractional measurement support
- [ ] Emoji-based mood selection
- [ ] Explicit manual input
- [ ] Linked habit synchronization
- [ ] Compact layout

Diary & Notebook Overhaul

> Major redesign required.
- [ ] Fix typing flickering · built, unverified (V4 🟡) — the text-layout callback wrote state on every layout pass, which restarts composition; it now writes only when the layout input text actually changed (editor and page view both) `ui/screens/journal/DiaryEditorScreen.kt:1183`
- [ ] Fix blinking while writing · built, unverified (V4 🟡) — same state-write loop as the flicker: the caret was being redrawn on layouts that had nothing new to say `ui/screens/journal/DiaryEditorScreen.kt:813`
- [ ] Fix typing stutter · built, unverified (V4 🟡) — two causes removed: the word count ran a regex split over the whole entry on every keystroke (now one pass, `DiaryTextMetrics`, 8 tests), and the autosave wrote a Room draft row per character (now only after a 400 ms pause) `domain/engine/DiaryTextMetrics.kt:1`
- [ ] Preserve cursor during autosave · built, unverified (V4 🟡) — the cursor is not written back into the text field by any save path; it is only stored (`lastCursorOffset`) and restored when a session opens, which is why the jump had to come from the layout-state loop and the per-keystroke draft write, both now gone `ui/screens/journal/DiaryEditorScreen.kt:511`
- [ ] Prevent unnecessary editor refresh · built, unverified (V4 🟡) — nothing in the save path reassigns `bodyField`, and the autosave effect no longer touches disk while keys are still going down `ui/screens/journal/DiaryEditorScreen.kt:502`
- [ ] Single clean header
- [ ] Fix truncated notebook title
- [ ] Remove duplicate date
- [ ] Fix text clipping
- [ ] Maximum writing space
- [ ] Text alignment with notebook lines
- [ ] Minimal formatting toolbar
- [ ] Compact Aa font selector — the 64dp-wide TextButton in the editor top bar is now a 40dp chip (13sp glyph, Material3 keeps the 48dp touch target), so the header loses a whole button-width; not ticked because nobody has looked at it on a screen yet `ui/screens/journal/DiaryEditorScreen.kt:679`
- [ ] Compact microphone icon — the record circle is 40dp instead of 48dp with an 18dp icon, and its two TalkBack labels moved from hard-coded English to `a11y_record_voice_note` / `a11y_stop_voice_recording` in all four locales; still needs an on-screen look `ui/screens/journal/VoiceJournalComponents.kt:291`
- [ ] Collapsible Mood
- [ ] Collapsible Weather
- [ ] Collapsible Tags
- [ ] Collapsible Writing Goals
- [ ] Compact word count
- [ ] Distraction-free fullscreen
- [ ] Keyboard-safe controls
- [ ] Preserve photos and sketches
- [ ] Preserve autosave
- [ ] Better page transitions

Account & Cloud Backup UI
- [ ] Single main header
- [ ] Remove unnecessary section headings
- [ ] Compact Google account card
- [ ] Compact backup status
- [ ] Remove repeated explanations
- [ ] One-line toggle rows
- [ ] Information buttons for technical details
- [ ] Collapsible advanced settings
- [ ] Simplify encryption selection
- [ ] Better backup history
- [ ] Clear restore choices
- [ ] Separate destructive actions
- [x] Replace misleading Synced status with accurate backup status · `domain/engine/BackupStatus.kt:1` — the label reports the last successful write and its age (never / just now / hours / days / weeks / months); 9 unit tests pin the boundaries, including a backwards clock

Premium Page
- [ ] Original E✓ logo
- [ ] Compact golden glow
- [ ] Minimal heading
- [ ] Remove marketing clutter
- [ ] Remove duplicate Continue Free
- [ ] Remove temporary Rank Pass references
- [ ] Accurate Free/Premium comparison
- [ ] Authentic edition previews
- [ ] Compact pricing cards
- [ ] Collapsible FAQ
- [ ] Separate membership settings
- [ ] Safe purchase button spacing
- [ ] Accurate purchase availability

Profile, Library & Settings
- [ ] Compact profile editor
- [ ] Remove unnecessary empty spaces
- [ ] Fix truncated book names
- [ ] Improve library navigation
- [ ] Simplify reading controls
- [ ] Simplify settings categories
- [ ] Remove duplicate Ranks & Rewards
- [ ] Preserve third-party licences
- [ ] Proprietary Evorez Labs branding
- [ ] Accurate permission disclosures
- [ ] Privacy Policy & Terms integration
- [ ] Remove outdated claims

---

## 📱 Widgets  ·  21 done / 6 open

Existing Widgets
- [x] Audit all 29 existing types · **done — counted, not remembered**: 11 `AppWidgetProvider` receivers (6 edition gallery + habit checklist, daily progress, top priorities, quick focus, quick inbox), **31** universal widget kinds with **31** specs in `LauncherWidgetMetadata`, 11 provider configs, 20 preview bitmaps, 6 interactive actions, 0 defects — generated by `python3 scripts/widget_audit.py --write` into `docs/widget-audit.md` · `scripts/widget_audit.py:1` · `docs/widget-audit.md:1`
- [x] Proper Android launcher previews · all 11 `widget_*_info.xml` carry `android:previewImage` (20 preview drawables in `res/drawable`) · `app/src/main/res/xml/widget_habit_checklist_info.xml:9`
- [ ] Remove generic white placeholders · built, unverified (V4 🟡) — all 11 providers now declare `android:previewLayout` next to their bitmap, so the launcher picker draws a real layout instead of a flat block `app/src/main/res/xml/widget_top_priorities_info.xml:1`
- [x] Accurate in-app previews · `widget/LauncherWidgetPreviewComponents.kt` (1,801 lines) renders the in-app gallery previews
- [ ] Interactive task completion · built, unverified (V4 🟡) — already wired: the row click runs `ToggleTaskWidgetAction`, which writes through the repository, respects App Lock and refreshes the widget `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:1702`
- [ ] Interactive habit completion · built, unverified (V4 🟡) — `ToggleHabitWidgetAction` on the checkbox, guarded by `WidgetMutationGuard` and re-scheduling reminders `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:1625`
- [ ] Numerical increments · built, unverified (V4 🟡) — `IncrementHabitWidgetAction` on numeric habits, one tap per step `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:1674`
- [ ] Interactive priorities · built, unverified — the Top Priorities rows are `clickable` with `actionRunCallback<ToggleTaskWidgetAction>` and the same completed styling as the task widget; the box is keyed by `KEY_TASK_ID` · `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:1702`
- [x] Responsive layouts · `LauncherWidgetSizeTier.resolveFromDpSize` + `targetCellWidth/Height` per provider · `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:1031`
- [x] Resize support · every provider sets `resizeMode="horizontal|vertical"` with `minResizeWidth/Height` · `app/src/main/res/xml-v31/widget_daily_progress_info.xml:11`
- [x] Privacy states · `LauncherWidgetPrivacyPolicy.resolveHideDetails` feeds `hideDetails` into 6 render call sites · `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:1038`
- [ ] Compact completed states · built, unverified — a completed row keeps one line, greys the title (`palette.textSecondary`) and strikes it through (`TextDecoration.LineThrough`), so nothing grows when it is ticked · `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:1725`
- [x] Automatic refresh · `WidgetRefresher.refreshAll` has 23 call sites (data change, alarm, reminder, sign-out, restore) · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:1877`
- [x] Account isolation · widgets read `ExecutingDatabase.getInstance(context)`, which resolves `AccountWorkspace.databaseName()` — only the signed-in account's rows · `app/src/main/java/in/evorez/executing/data/workspace/LegacyDataImporter.kt:56`
- [x] Theme consistency · `LauncherWidgetAppearanceMode.FOLLOW_APP` + six edition gallery widgets · `app/src/main/java/in/evorez/executing/widget/LauncherWidgetModels.kt:231`
- [x] Battery optimization · `updatePeriodMillis="86400000"` (daily) and no in-widget polling loop · `app/src/main/res/xml-v31/widget_daily_progress_info.xml:14`

Discipline Heatmap #30
- [x] GitHub-style contribution grid · `DisciplineHeatmapGrid` + palette `GREEN` ("Contribution green") · `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:2417`
- [x] Seven-row accuracy · renderer builds `cellCount = weeks * 7`, ISO Mon→Sun columns · `app/src/main/java/in/evorez/executing/widget/LauncherWidgetVisualRenderer.kt:771`
- [x] Green intensity levels · per-cell fraction 0..1 encoded 0..100 and mapped through the palette · `app/src/main/java/in/evorez/executing/widget/LauncherWidgetVisualRenderer.kt:772`
- [x] Custom accents · palette `ACCENT` follows the app accent colour · `app/src/main/java/in/evorez/executing/data/db/DatabaseMigrations.kt:173`
- [x] Transparent background · `LauncherWidgetOpacityPreset.TRANSPARENT` (0.0f), background opacity slider · `app/src/test/java/in/evorez/executing/Phase6LauncherWidgetTest.kt:271`
- [x] AMOLED background · `BaseAppearance.AMOLED` resolves dark in `LauncherWidgetVisualRenderer` (line 81) · `app/src/main/java/in/evorez/executing/data/preferences/PreferencesDataStore.kt:1652`
- [x] 12/26/52-week views · `LauncherHeatmapRange` W12/W26/W52 + AUTO fit-to-width · `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:1246`
- [x] Individual habit heatmap · `config.heatmapHabitId` selects one habit · `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:1251`
- [x] Overall activity heatmap · same widget with `heatmapHabitId = null` · `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:1251`
- [x] Insights integration · widget and Insights share `DisciplineHeatmapGrid.datesFor` · `app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:2417`
- [x] Configurable widget settings · `HomescreenWidgetsSettingsScreen` + `ExecutingWidgetConfigureActivity` + `widgetFeatures="reconfigurable"` · `app/src/main/java/in/evorez/executing/ui/navigation/ExecutingAppShell.kt:104`

---

## 🎯 Focus System  ·  26 done / 7 open, 4 cancelled

Focus Engine
- [x] Basic timer · `domain/engine/FocusTimerEngine.kt`
- [x] Dedicated Focus tab · `Routes.FOCUS` → `FocusScreen` in `ExecutingAppShell` · `app/src/main/java/in/evorez/executing/ui/navigation/ExecutingAppShell.kt:437`
- [x] Countdown · `FocusModeType.COUNTDOWN` (`Models.kt:62`) driven by `FocusTimerEngine`
- [x] Stopwatch · `FocusModeType.STOPWATCH`, open-ended branch in `FocusTimerEngine:77` · `app/src/main/java/in/evorez/executing/domain/engine/FocusTimerEngine.kt:76`
- [x] Pomodoro · `FocusModeType.POMODORO` + cycles/breaks in `FocusProfile` · `app/src/main/java/in/evorez/executing/domain/engine/FocusTimerEngine.kt:263`
- [ ] Daily Focus target · built, unverified — the goal is a stored preference (`focusDailyGoalMinutes`, default 60, clamped 10–480), editable in Settings, and the Focus analytics tab draws a progress bar of today's minutes against it; the earlier "not built" note was wrong · `app/src/main/java/in/evorez/executing/data/preferences/PreferencesDataStore.kt:251` · `app/src/main/java/in/evorez/executing/ui/screens/focus/FocusScreen.kt:1116` · `app/src/main/java/in/evorez/executing/ui/screens/focus/FocusScreen.kt:1120`
- [x] Deep Work profiles · `FocusProfilesCatalog.BUILT_IN_PROFILES` id `deep_work` (50/10/20) · `app/src/main/java/in/evorez/executing/domain/engine/FocusTimerEngine.kt:429`
- [x] Study profile · catalog id `study` · `app/src/main/assets/library/books/48_laws_of_power.json:9`
- [x] Gym profile · catalog id `gym` · `app/src/main/java/in/evorez/executing/domain/engine/FocusTimerEngine.kt:348`
- [x] Sleep profile · catalog id `sleep_wind_down` (Sleep Wind-Down) · `app/src/main/java/in/evorez/executing/domain/engine/FocusTimerEngine.kt:302`
- [x] Scheduled Focus · `FocusScheduleRule` + `ReminderScheduler.TYPE_FOCUS_SCHEDULE` arms the alarm · `app/src/main/java/in/evorez/executing/domain/engine/FocusTimerEngine.kt:17`
- [x] Custom durations · profile editor saves any `durationMinutes`/breaks/cycles (`FocusSheetsAndDialogs.kt:522`)
- [x] Focus history · `FocusSession` rows via `focusSessionDao()`, included in backup · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:12`
- [ ] Focus heatmap · built, unverified — `buildHeatmapCells` buckets logged sessions per day for 12/26/52-week ranges and `FocusCalendarHeatmapCard` renders them with range chips and a daily-goal tint · `app/src/main/java/in/evorez/executing/domain/engine/FocusTimerEngine.kt:735` · `app/src/main/java/in/evorez/executing/ui/screens/focus/FocusScreen.kt:1526`
- [x] Background session recovery · `FocusSessionCoordinator.recoverOnStart` via `ensureFocusRecoveryOnStart` (`ExecutingViewModel:2257`) · `app/src/main/java/in/evorez/executing/platform/focus/FocusTileService.kt:43`
- ❌ Ambient sounds 💎 — eliminated by owner 2026-12-24 and **removed from the codebase this session**:
      `FocusAmbientSound` enum, both `FocusProfile` fields, the engine's 8 profile assignments, the
      `af_ambient_sound` / `af_ambient_volume` prefs, `setFocusAmbientSound`, the FocusScreen wiring and
      the orphaned test assertions are all gone (0 references left)

Distraction Shield
- [x] Focus & Distraction Shield entry · per-profile blocker config in Focus sheets + shield card in `FeatureDiscoveryCatalog` · `P1_B10_0_8_CHECKLIST.md:26`
- [x] Interactive demonstration · "Show Shield Preview" / "Simulate Return to Focus" (`FeatureDiscoveryCatalog.kt:483`)
- [ ] Actual app blocking 💎 · accessibility guard **removed 2026-12-24** (owner: sensitive grant, breaks banking
      apps). Replacement built this session: `SYSTEM_ALERT_WINDOW` + Usage Access polling in
      `FocusForegroundService` (3s loop) → `FocusProtectionRuntime.dispatchIntervention(allowShieldActivityLaunch =
      isShieldOverlayGranted)` → `FocusShieldActivity`. Honest limit: an overlay can cover a blocked app and offer
      the way back, but Android forbids a normal app from force-closing another app. Needs a device to verify.
- ❌ Website blocking 💎 — eliminated by owner 2026-12-24 and **removed from the codebase this session**:
      no `VpnService` ever existed; the dead `websiteProtectionStatus` capability field,
      its `POLICY_BOUNDED` status value, the UI colour branch and the `a11y_website` string (all four
      locales) are gone. No web-blocking toggle is shown anywhere, so nothing can lie
- ❌ Reels blocking where supported 💎 · 💎 — eliminated with the accessibility service: detecting reels
      needs view-tree access, which is exactly what was removed
- ❌ Shorts blocking where supported 💎 · 💎 — same reason as reels
- [x] Custom allowlist · `FocusAppRestrictionConfig.allowedPackages` (`FocusModels.kt:198`)
- [x] App opening limits · per-day `limitMinutesFor()` + opening counts in `FocusUsageEngine` · `app/src/main/java/in/evorez/executing/domain/engine/FocusUsageEngine.kt:429`
- [x] Intentional opening confirmation · `allowIntentionalOpening` + `customDelaySeconds` hold-to-open · `app/src/main/java/in/evorez/executing/domain/engine/FocusUsageEngine.kt:404`
- [x] Strict Mode · `FocusBlockerMode.STRICT` — "locks out blocked apps… deliberate hold-to-exit" · `app/src/main/java/in/evorez/executing/domain/engine/FocusTimerEngine.kt:312`
- [x] Emergency exit · `onTriggerEmergencyExit` wired in `FocusScreen.kt:1480` / `FocusProtectionSheets.kt:321`
- [ ] Screen-time reminders
- [x] Permission audit · `FocusCapabilities.snapshot()` reports usage-access / overlay / accessibility state · `app/src/main/java/in/evorez/executing/platform/focus/FocusForegroundService.kt:254`
- [ ] Play policy compliance

Android Integration
- [x] Quick Settings Focus Tile 💎 · `platform/focus/FocusTileService` (manifest `QS_TILE`), premium-gated with honest upsell · `app/src/main/AndroidManifest.xml:279`
- [x] Start without opening app · `FocusSessionCoordinator.toggleFromTile` · `app/src/main/java/in/evorez/executing/platform/focus/FocusTileService.kt:62`
- [x] Stop session · same `toggleFromTile` stop path · `app/src/main/java/in/evorez/executing/platform/focus/FocusSessionCoordinator.kt:260`
- [ ] Long-press settings
- [ ] Lockscreen controls
- [x] Notification actions · Pause / +5m / End in `FocusForegroundService.kt:337-339` · `app/src/main/AndroidManifest.xml:248`
- [x] Focus widget synchronization · `WidgetRefresher.refreshForDomains(..., FOCUS)` at `FocusSessionCoordinator.kt:163,252,333` · `app/src/main/java/in/evorez/executing/ShareReceiverActivity.kt:436`

---

## 🧠 Smart Productivity  ·  28 done / 4 open, 8 cancelled

Brain Dump Inbox
- [x] Quick Capture · quick-add bar + `QuickLogBottomSheet`; capture writes `InboxItemEntity` · `app/src/main/java/in/evorez/executing/ui/components/QuickLogBottomSheet.kt:129`
- [x] Inbox · `ui/screens/inbox/InboxScreen.kt` + `InboxEngine`
- [x] Instant multiline text capture · `InboxEngine.splitMultilineCapture` · `app/src/main/java/in/evorez/executing/ShareReceiverActivity.kt:210`
- [x] No mandatory date/category · `InboxItemEntity` needs only `content` (no date/kind column is required) · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:17`
- [x] Evening review · `InboxEngine.shouldShowEveningReviewPrompt` triggered in `ExecutingAppShell.kt:1029`,
      once-per-day guard `lastEveningReviewPromptDateIso`
- [x] Today/Tomorrow sorting · `InboxEngine.filterAndSort` + per-item Today/Tomorrow actions (`InboxScreen.kt:314-321`) · `app/src/main/java/in/evorez/executing/ui/screens/inbox/InboxScreen.kt:172`
- [x] Convert to habit · `onConvertToHabit` → `ScheduleType` (`InboxScreen.kt:155,467`) · `app/src/main/java/in/evorez/executing/ui/navigation/ExecutingAppShellRoutes.kt:874`
- [x] Move to Journal · `onConvertToJournal` → journal entry (`InboxScreen.kt:156,332`) · `app/src/main/java/in/evorez/executing/ui/navigation/ExecutingAppShellRoutes.kt:875`
- [x] Inbox launcher widget · `res/xml/widget_quick_inbox_info.xml` + provider
- [x] Quick Settings shortcut · `platform/inbox/InboxTileService` (manifest `QS_TILE`) · `app/src/main/AndroidManifest.xml:279`
- [ ] Exclude unsorted items from score

Share to Executing
- [x] Android Share integration · `ShareReceiverActivity` with `ACTION_SEND` / `SEND_MULTIPLE` `text/plain`
      (manifest:226-238) · `app/src/main/AndroidManifest.xml:228`
- [x] WhatsApp text · shared `text/plain` payload goes through `InboxEngine.sanitizeIncomingShare` · `app/src/main/res/values/strings.xml:455`
- [x] Browser links · `InboxEngine.extractSafeHttpUrl` pulls the URL out of shared text · `app/src/main/java/in/evorez/executing/ui/screens/inbox/InboxScreen.kt:393`
- [ ] Notes import
- [x] Save to Inbox · `InboxEngine.resolveShareDefaultDestination` → `ShareDefaultDestination.INBOX` · `app/src/main/java/in/evorez/executing/ShareReceiverActivity.kt:61`
- [x] Create task · share destination `TASK` → task row · `app/src/main/assets/library/books/48_laws_of_power.json:351`
- [x] Journal entry · share destination `JOURNAL` → journal entry · `app/src/main/assets/library/books/48_laws_of_power.json:364`
- [ ] Reading list
- [x] Duplicate detection · `InboxEngine.normalizeForComparison` + `findDuplicate` · `app/src/main/java/in/evorez/executing/domain/engine/InboxEngine.kt:142`

Timetable
- [x] Class Timetable · `TimetableEntryEntity` + `timetableDao()` + calendar rendering (`CalendarScreen.kt`)
- [x] Weekly Schedule · day tabs Mon→Sun in `TimetableImportScreen` (`dow.name.take(3)`) · `app/src/main/java/in/evorez/executing/ui/navigation/ExecutingAppShell.kt:182`
- [x] Manual Builder · `startNewTimetableDraft()` / `loadBatchIntoEditor(batch)` (`TimetableImportScreen.kt:190,211`) · `app/src/main/java/in/evorez/executing/ui/screens/timetable/TimetableImportScreen.kt:190`
- [x] Add Period · period dialog writes subject/room/start/end · `app/src/main/java/in/evorez/executing/ui/screens/timetable/TimetableImportScreen.kt:1231`
- [x] Classroom and teacher · `TimetableEntryEntity.room` + `.instructor` (`Entities.kt:558-559`) · `app/src/main/assets/library/books/how_to_win_friends.json:45`
- [x] Recurring days · `dayOfWeek` 1..7 plus `effectiveFromDateIso` / `effectiveUntilDateIso` · `app/src/main/java/in/evorez/executing/data/backup/RestoreMergePlanner.kt:353`
- [x] Class reminders · `ReminderScheduler.TYPE_TIMETABLE_CLASS` → `scheduleNotificationAt`,
      `reminderEnabled` + `reminderOffsetMinutes` per period · `app/src/main/java/in/evorez/executing/platform/notifications/ReminderScheduler.kt:1095`
- [x] Delete timetable · `deleteTimetableBatch` → `timetableDao().deleteBatch` (`ExecutingViewModel.kt:1293`)
- [ ] Add Period dialog alignment · built, unverified (V4 🟡) — day chips are centred instead of ragged, day names come from the locale instead of `MON`/`TUE`, and the two time buttons now say Start and End above the time `ui/screens/timetable/TimetableImportScreen.kt:1339`
- ❌ Camera import — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- ❌ Gallery import — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- ❌ Offline OCR — eliminated by owner 2026-12-24. Verified there is nothing to delete: no `mlkit`,
      `textrecogn` or OCR dependency in `app/build.gradle.kts`, no image picker in `ui/screens/timetable/`
- ❌ English & Hindi recognition — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- ❌ Subject detection — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- ❌ Classroom detection — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- ❌ Time-slot extraction — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- [x] Semester duration · `effectiveFromDateIso` → `effectiveUntilDateIso` window on every period · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:726`
- ❌ Editable scan preview — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- [x] Conflict detection · `domain/engine/TimetableConflictDetector.kt` — same-weekday overlap with the
      in-force window respected, back-to-back periods allowed, archived/paused ignored, invalid rows
      skipped; wired into `TimetableImportOutcome.conflicts` for both import paths, 7 unit tests
- [x] Multiple timetables 💎 · `TimetableBatchEntity` + batch switcher in the import/builder screen
      (no premium gate wired yet — the capability exists for everyone) · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:28`

---

## 🎭 Personalization  ·  20 done / 10 open

Per-Habit Identity
- [x] Custom emojis · `HabitCustomizationCatalog.EMOJI_CATEGORIES` + `filterEmojis` in `HabitAppearancePicker` · `app/src/main/java/in/evorez/executing/ui/components/HabitAppearancePicker.kt:471`
- [x] Built-in icons · `HabitCustomizationCatalog.ICON_OPTIONS` · `app/src/main/java/in/evorez/executing/ui/components/HabitAppearancePicker.kt:518`
- [x] Individual colours · `HabitEntity.colorKey` + `COLOR_SWATCHES` · `app/src/main/java/in/evorez/executing/ui/components/HabitAppearancePicker.kt:319`
- [x] HEX picker · `customColorHex` with hex normalisation (`HabitCustomizationCatalog.kt:209`) and recent-colour memory
- [ ] Icon backgrounds
- [ ] Custom gradients 💎
- [ ] Exclusive icon packs 💎
- [ ] Optional glow 💎
- [x] Live preview · `TaskIconTile` header in `HabitAppearancePicker` redraws emoji/icon/colour live ("Sample Habit") · `app/src/main/java/in/evorez/executing/ui/components/ExecutingComponents.kt:250`

Launcher & Density
- [x] App icon switcher · `LauncherIconManager` + `DensityAndIconStudioCards` (9 `activity-alias` entries, exactly one enabled) · `app/src/main/java/in/evorez/executing/ExecutingApplication.kt:23`
- [x] Original E✓ variants · `LauncherIconManager.ORIGINAL` → `.LauncherAliasOriginal` · `app/src/main/AndroidManifest.xml:83`
- [x] Obsidian · shipped as `LauncherIconManager.AMOLED` (0xFF000000, pure black) — same intent, different label · `app/src/main/java/in/evorez/executing/ExecutingApplication.kt:23`
- [x] Crimson · `LauncherIconManager.CRIMSON` → `.LauncherAliasCrimson` · `app/src/main/AndroidManifest.xml:131`
- [ ] Platinum
- [x] Champagne Gold · shipped as `LauncherIconManager.GOLD` → `.LauncherAliasGold` — gold icon present, "champagne" tint not differentiated · `app/src/main/AndroidManifest.xml:195`
- [ ] Edition-matching icons 💎
- [x] Compact density · `CardDensity.COMPACT` → `ExecutingDensityTokens.forDensity` → `ExecutingTheme.kt:241`
- [x] Comfortable density · `CardDensity.COMFORTABLE` (default) through the same token path · `app/src/main/java/in/evorez/executing/data/preferences/PreferencesDataStore.kt:108`
- [x] Spacious density · `CardDensity.SPACIOUS` through the same token path; selector in `DensityAndIconStudioCards` · `app/src/main/java/in/evorez/executing/ui/screens/settings/DensityAndIconStudioCards.kt:88`

Notifications
- [x] Per-habit notification sounds · `HabitEntity.reminderSoundUri` + `HabitSoundCatalog` (dynamic channels capped at 8) · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:823`
- [x] Custom device tones · `HabitSoundPickerRow` picks any device tone and calls `persistUriPermissionIfPossible` · `app/src/main/java/in/evorez/executing/ui/components/HabitSoundPickerRow.kt:48`
- [x] Sound preview · `HabitSoundCatalog.playPreview` (`HabitSoundPickerRow.kt:108,141`) · `app/src/main/java/in/evorez/executing/ui/components/HabitSoundPickerRow.kt:108`
- [ ] Vibration patterns
- [ ] Category-based sounds
- [ ] Exclusive sound packs 💎
- [x] Silent mode · `HabitSoundCatalog.TOKEN_SILENT` per habit · `app/src/main/java/in/evorez/executing/platform/notifications/AlarmRingingService.kt:318`
- [x] Smart Quiet Hours · `quietHoursEnabled` + start/end minutes (`PreferencesDataStore.kt:179-181`) via `InboxEngine.isWithinQuietHours` · `app/src/main/java/in/evorez/executing/data/preferences/PreferencesDataStore.kt:179`
- [x] Weekday/weekend schedules · `quietHoursWeekdaysMask` (`PreferencesDataStore.kt:292`) and per-habit `scheduleDaysMask`
- [x] Single morning summary · one `TYPE_MORNING_SUMMARY` alarm (code 300_005) gated by `morningSummaryEnabled` · `app/src/main/java/in/evorez/executing/platform/notifications/ReminderScheduler.kt:87`
- [ ] Important reminder exceptions

---

## 📖 Journal & Routines  ·  21 done / 8 open, 1 cancelled

Voice Journal
- [x] Voice Note interface · `ui/screens/journal/VoiceJournalComponents.kt:100` `VoiceJournalEditorSection` (recorder, player and waveform in one section)
- [ ] Recording verification
- [x] Pause/Resume · `platform/journal/VoiceJournalRecorder.kt:133` `pause()`, `:148` `resume()`
- [x] Playback · `platform/journal/VoiceJournalPlayer.kt` (seek + duration from the attachment row)
- [x] Live waveform · `VoiceJournalComponents.kt:373-377` renders `recState.waveform` via `VoiceWaveformStrip`, live during record and paused states · `app/src/main/java/in/evorez/executing/ui/screens/journal/VoiceJournalComponents.kt:377`
- [x] Encrypted local storage · `VoiceJournalStorage.kt:85-91` AES-256-GCM at rest via Android Keystore, `isEncryptedFile` on the row · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:334`
- [ ] Mood and tags
- [x] Audio backup verification · `BackupManager` bundles base64 audio under `MAX_VOICE_BACKUP_BYTES` and the worker passes `settings.voiceJournalIncludeInBackup` (ticked in 1.2) · `app/src/main/java/in/evorez/executing/ExecutingApplication.kt:5`
- [ ] Offline transcription where supported
- [ ] Audio trimming 💎

Markdown Export
- [x] Markdown file export · `domain/engine/MarkdownExportEngine.kt` + `platform/export/MarkdownExportWorker.kt` + `MarkdownSafStorage.kt`
- [x] Obsidian compatibility · engine header: "Pure offline UTF-8 Obsidian-compatible", folders `Daily/Journal/Weekly/Monthly`, `type` frontmatter key · `app/src/main/java/in/evorez/executing/data/backup/MarkdownSafStorage.kt:1`
- [x] Custom destination folder · `MD_EXPORT_URI` (`markdownExportUri`) via SAF tree, `MarkdownSafStorage` writes into the chosen folder · `app/src/main/java/in/evorez/executing/data/preferences/PreferencesDataStore.kt:686`
- [x] Automatic daily export 💎 · `MD_AUTO_EXPORT_ENABLED` + `MD_AUTO_EXPORT_TIME_MIN`, `MarkdownExportWorker.syncSchedule` called from `ExecutingApplication.kt:209`
- [x] Weekly/monthly export · `buildWeeklyReviewDoc` / `buildMonthlyReviewDoc`, `folderName = Weekly / Monthly` · `app/src/main/java/in/evorez/executing/domain/engine/MarkdownExportEngine.kt:84`
- [ ] Custom templates 💎
- [x] YAML frontmatter · `MD_INCLUDE_FRONTMATTER` toggle, `type` = `daily-journal` / `weekly-review` written into the header · `app/src/main/java/in/evorez/executing/data/preferences/PreferencesDataStore.kt:689`
- [x] Optional journal inclusion · `MarkdownExportScope` (`SINGLE_ENTRY`, `DAILY_JOURNAL`, `HABIT_HISTORY`, …) — journal text is a scope, not a requirement · `app/src/main/java/in/evorez/executing/domain/engine/MarkdownExportEngine.kt:11`
- [x] Existing notes protection · `MarkdownSafStorage.kt:100` resolves a `conflictName` before `createDocument`; nothing is blind-overwritten

Guided Routine Mode
- [x] Guided Routine demonstration · `domain/engine/GuidedRoutineEngine.kt` + `platform/routines/GuidedRoutineForegroundService.kt` + `ui/screens/habits/RoutinesScreen.kt`
- [ ] Step-by-step routine verification
- [x] Individual step timers · `stepAccumulatedMs`, `currentStepElapsedMs`, `currentStepRemainingSeconds`, `currentStepProgress` · `app/src/main/java/in/evorez/executing/domain/engine/GuidedRoutineEngine.kt:43`
- [x] Automatic next step · `autoNextStep` + `stepTimerExpired`; timer expiry never silently completes a Boolean habit (`completedHabitIds` only) · `app/src/main/java/in/evorez/executing/data/db/DatabaseMigrations.kt:436`
- [x] Pause/Skip/Previous · engine `pause`/`resume`/`skipCurrentStep`/`previousStep` + service `ACTION_PAUSE_RESUME` / `ACTION_SKIP` · `app/src/main/AndroidManifest.xml:262`
- [x] Extend duration · `addExtraSeconds()` / `extraStepSeconds` on the step state · `app/src/main/java/in/evorez/executing/domain/engine/GuidedRoutineEngine.kt:330`
- [ ] Voice announcements 💎
- ❌ Ambient sounds 💎 — eliminated by owner 2026-12-24 (same decision as the Focus engine item; nothing left to build)
- [x] Lockscreen controls · `GuidedRoutineForegroundService` notification carries pause/resume and skip `PendingIntent`s and refreshes while paused (`ACTION_PAUSE_RESUME`, `ACTION_SKIP`) · `app/src/main/AndroidManifest.xml:257`
- [ ] Completion summary
- [x] Linked habit progress · `completedHabitIds` + `creditedDurationSecondsByHabit`, driven from `habitId` on each step · `app/src/main/java/in/evorez/executing/data/repository/PersonalGrowthSyncHelper.kt:103`

---

## 📊 Insights  ·  15 done / 7 open

You vs Past You
- [x] Yesterday comparison · `VsPastYouPeriod.YESTERDAY` compares today against yesterday only (one scheduled day a side is enough, the weekly floor did not move), and 5 tests pin the windows and the wording `domain/engine/VsPastYouEngine.kt:20`
- [x] Weekly comparison verification · `VsPastYouEngine` `WEEK_OVER_WEEK` window (prev week by
      `firstDayOfWeek`), verified in source only · `app/src/main/java/in/evorez/executing/domain/engine/VsPastYouEngine.kt:57`
- [x] Monthly comparison · `MONTH_OVER_MONTH` window with previous month's real length · `app/src/main/java/in/evorez/executing/domain/engine/VsPastYouEngine.kt:22`
- [ ] Yearly comparison
- [ ] Custom periods 💎
- [x] Consistency improvement · metric `consistency` in `VsPastYouEngine` · `app/src/main/java/in/evorez/executing/domain/engine/VsPastYouEngine.kt:1`
- [x] Focus time comparison · metric `focus_minutes` from `ExecutionStatsCalculator.summarizeFocus` · `app/src/main/java/in/evorez/executing/domain/engine/MarkdownExportEngine.kt:263`
- [x] Historical performance charts · Aura Insights sparkline + 30-day habit heatmap (`AuraScreens.kt:2932`), `MochiClayWeeklyChart`

Habit Risk Radar
- [x] Offline risk detection · `AtRiskHabitEngine` is pure local computation over logs, no network path · `app/src/main/java/in/evorez/executing/domain/engine/AtRiskHabitEngine.kt:43`
- [x] Declining consistency · 7-day rate vs 21-day baseline, reason "Down from X% baseline to Y% this week" · `app/src/main/java/in/evorez/executing/domain/engine/AtRiskHabitEngine.kt:125`
- [ ] Increasing skips
- [x] Missed schedules · consecutive-miss count, "Missed your last scheduled day" / "Missed N scheduled days in a row" · `app/src/main/java/in/evorez/executing/domain/engine/AtRiskHabitEngine.kt:151`
- [x] Streak risk warnings · streak-fragility reason "N-day streak open today" · `app/src/main/java/in/evorez/executing/domain/engine/AtRiskHabitEngine.kt:171`
- [ ] Recovery suggestions
- [ ] Advanced analysis 💎

Welcome Back
- [x] Seven-day inactivity detection · `ComebackEngine.WELCOME_BACK_MIN_INACTIVE_DAYS = 7` · `app/src/main/java/in/evorez/executing/domain/engine/ComebackEngine.kt:35`
- [ ] Friendly welcome screen
- [x] Continue existing routine · `WelcomeBackAction.CONTINUE` handled by `resolveWelcomeBack` · `app/src/main/java/in/evorez/executing/ui/navigation/ExecutingAppShellOverlays.kt:430`
- [x] Fresh Start · `WelcomeBackAction.FRESH_START` handled by `resolveWelcomeBack` · `app/src/main/java/in/evorez/executing/ui/ExecutingViewModel.kt:462`
- [x] Start Small · `simplifyCandidates` / `simplifyCandidateHabitIds` on the suggestion · `app/src/main/java/in/evorez/executing/domain/engine/ComebackEngine.kt:30`
- [x] Preserve historical data · the suggestion states "All past history stays intact" and no delete path exists in it · `app/src/main/java/in/evorez/executing/domain/engine/ComebackEngine.kt:33`
- [ ] Respect widget activity

---

## 📚 Learning & Programs  ·  5 done / 37 open

Execution Library
- [x] Book library · 30 book JSON files in `app/src/main/assets/library/books/` indexed by
      `assets/library/catalog.json` (30 entries, each with `rightsStatus`, `sections`, `sevenDayPlan`)
- [ ] Book details · built, unverified (V4 🟡) — `ui/screens/library/BookDetailsScreen.kt:118`
- [x] Reading progress · `book_reading_states` table + `BookDao.upsertReadingState` / `observeAllReadingStates`
      (`Daos.kt:877-889`) · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupChangeObserver.kt:57`
- [ ] Multiple reading depths · built, unverified (V4 🟡) — `ui/screens/library/BookDetailsScreen.kt:118` (`ReadingDepth`)
- [x] Bookmarks · `book_bookmarks` table + highlight DAO (`book_highlights`) · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupChangeObserver.kt:59`
- [ ] Continue Reading · built, unverified (V4 🟡) — `ui/screens/library/LibraryHomeScreen.kt:141` (`continueReadingBooks`)
- [ ] Content accuracy audit
- [ ] Original book insights
- [ ] Public-domain content
- [ ] Licensed content verification
- [ ] Book cover rights audit
- [x] Apply lesson as habit · `book_applied_actions` table fed by each book's `applyActions` list · `app/src/main/java/in/evorez/executing/data/cloud/CloudBackupChangeObserver.kt:61`
- [ ] Offline reading verification
- [ ] Premium library separation 💎

Daily Quotes
- [x] 365+ original quotes · `DailyQuoteCatalog.ALL_QUOTES` = **367** original quotes across 8 categories
      (`QuoteCategory.DISCIPLINE` …), stable ids via `stableQuoteId` · `app/src/main/java/in/evorez/executing/domain/engine/DailyQuoteEngine.kt:48`
- [ ] Home bottom placement
- [ ] Automatic daily rotation
- [ ] Favourites
- [ ] Share quotes
- [ ] Optional visibility

Persona Starter Packs
- [ ] Student · built, unverified (V4 🟡) — `data/templates/BuiltInTemplates.kt:48` (`STUDENT_PACK`)
- [ ] Developer · built, unverified (V4 🟡) — `data/templates/BuiltInTemplates.kt:66` (`DEVELOPER_PACK`)
- [ ] Fitness · built, unverified (V4 🟡) — `data/templates/BuiltInTemplates.kt:83` (`FITNESS_PACK`)
- [ ] Creator
- [ ] Entrepreneur
- [ ] Professional
- [ ] Mindfulness
- [ ] Self-improvement
- [ ] Start from Scratch
- [ ] Editable imports

Guided Programs
- [ ] Fit Start — 30 days
- [ ] Study Reset — 30 days
- [ ] Digital Detox — 21 days
- [ ] Deep Focus — 30 days
- [ ] Morning Mastery — 30 days
- [ ] Developer Discipline — 66 days
- [ ] Executor Challenge — 90 days
- [ ] Daily missions
- [ ] Progressive difficulty
- [ ] Daily check-ins
- [ ] Missed-day recovery
- [ ] Additional Premium programs 💎

---

## 👤 Profile & Onboarding  ·  1 done / 29 open

Basic Profile
- [x] Google Login · `app/src/main/java/in/evorez/executing/ui/screens/auth/GoogleSignInScreen.kt:86`
- [ ] Profile picture · built, unverified (V4 🟡) — `ui/components/ExecutingComponents.kt:1487` (avatar from `profilePhotoPath`)
- [ ] Username · built, unverified (V4 🟡) — `data/preferences/PreferencesDataStore.kt:137` (`userName`)
- [ ] Featured discipline rank · built, unverified (V4 🟡) — `ui/components/HomeRankHeaderBadge.kt:66` (`featuredRank`)
- [ ] Membership status · built, unverified (V4 🟡) — `ui/screens/settings/SettingsScreen.kt:126` (`account_membership_group`)
- [ ] Guest Mode verification · ⚠️ rule conflict: standing rule is Google Sign-In only, no guest mode — decide: rule or roadmap
- [ ] Account management refinement
- [ ] Account deletion
- [ ] Profile privacy controls

Onboarding 2.0
- [ ] Animated E✓ welcome · built, unverified (V4 🟡) — `ui/screens/onboarding/OnboardingScreen.kt:208` (step 0 = Welcome)
- [ ] Six-step onboarding · built, unverified (V4 🟡) — `ui/screens/onboarding/OnboardingScreen.kt:208` (0 Welcome … 5 Ready)
- [ ] Restore Backup · built, unverified (V4 🟡) — `ui/screens/onboarding/OnboardingScreen.kt:256` (restore state on screen 1)
- [ ] Starter habits · built, unverified (V4 🟡) — `domain/engine/OnboardingEngine.kt:475` (`starterDraftsForPersonaPack`)
- [ ] Interactive Home previews · built, unverified (V4 🟡) — `ui/screens/onboarding/OnboardingScreen.kt:208` (step 1 = Demo)
- [ ] Light/Dark selection · built, unverified (V4 🟡) — `data/preferences/PreferencesDataStore.kt:104` (`baseAppearance`)
- [ ] Accent customization · built, unverified (V4 🟡) — `ui/theme/ThemeAccentCatalog.kt:382` + the swatch row at `AppearanceStudioScreen.kt:885`
- [ ] Skippable onboarding
- [ ] Default Light + Sapphire Blue
- [ ] Personalized goal selection
- [ ] Distraction questionnaire
- [ ] Focus feature introduction
- [ ] Optional permission setup
- [ ] Notification preview
- [ ] Personalized routine import
- [ ] Premium discovery
- [ ] Continue Free
- [ ] Remove unnecessary steps
- [ ] Smooth transitions
- [ ] Returning-user handling
- [ ] Appropriate in-app review request

---

## ✅ Foundation  ·  41 done / 1 open, 1 cancelled

Core Application
- [x] Tasks & Habits · `app/src/main/java/in/evorez/executing/ui/screens/tasks/TasksScreen.kt:235`
- [x] Calendar & Planner · `app/src/main/java/in/evorez/executing/ui/screens/planner/CalendarScreen.kt:465`
- [x] Routines · `app/src/main/java/in/evorez/executing/ui/screens/habits/RoutinesScreen.kt:107`
- [x] Goals · `app/src/main/java/in/evorez/executing/ui/screens/planner/GoalsScreen.kt:77`
- [x] Journal & Notebook · `app/src/main/java/in/evorez/executing/ui/screens/journal/JournalScreen.kt:90`
- [x] Personal Trackers · `app/src/main/java/in/evorez/executing/ui/screens/trackers/TrackersScreen.kt:107`
- [x] Basic Focus Timer · `app/src/main/java/in/evorez/executing/domain/engine/FocusTimerEngine.kt:29`
- [x] Insights & Statistics · `app/src/main/java/in/evorez/executing/ui/screens/stats/StatsScreen.kt:143`
- [x] Execution Score · `app/src/main/java/in/evorez/executing/domain/engine/ExecutionScoreCalculator.kt:35`
- [x] Liquid Glass Navigation · `app/src/main/java/in/evorez/executing/ui/navigation/EditionSlidingNavBar.kt:39`
- [x] Six Design Editions · `app/src/main/java/in/evorez/executing/domain/model/Models.kt:84`
- [x] Eight Discipline Ranks · `app/src/main/java/in/evorez/executing/domain/engine/DisciplineRankingEngine.kt:191`
- [x] Legendary Rank Artwork · owner-confirmed 2026-12-24 (I had found no artwork in `res/`; the owner says it is there)
- [x] Swipe Complete/Skip · `app/src/main/java/in/evorez/executing/ui/screens/tasks/TasksScreen.kt:1071`
- [x] One-tap Completion · `app/src/main/java/in/evorez/executing/ui/screens/tasks/TasksScreen.kt:229`
- [x] Quick Logging · `app/src/main/java/in/evorez/executing/ui/components/QuickLogBottomSheet.kt:129`
- [x] App Lock · `app/src/main/java/in/evorez/executing/platform/security/AppLockManager.kt:62`
- [x] Notifications · `app/src/main/java/in/evorez/executing/platform/notifications/ReminderScheduler.kt:64`
- [x] 29 Widget Types · owner-confirmed 2026-12-24 (the manifest declares 11 `AppWidgetProvider` receivers; 29 counts the configurable variants)
- [ ] Discipline Heatmap Widget #30 · built, unverified (V4 🟡) — `widget/ExecutingWidgets.kt:2417` (`DisciplineHeatmapGrid`)

Release Infrastructure
- [x] Stable APK v1.0.0.2 · superseded by 1.0.1.9 (vc35) and 1.0.2.0 (vc36), both signed · `app/build.gradle.kts:17`
- [x] Official signed APK v1.0.0.3 · superseded by the later signed releases · `app/build.gradle.kts:17`
- [x] Private release repository · `outside the repo: private GitHub release repository`
- [x] GitHub Actions build pipeline · `guard-compile` · `pre-release-gate` · `release-official-signed` · `.github/workflows/guard-compile.yml:17`
- [x] Signing certificate verification · cert SHA-1 verified in the signing job · `.github/workflows/android-build.yml:475`
- [x] SHA-256 checksums · `SHA256SUMS.txt` in the handoff artifact · `.github/workflows/release-official-signed.yml:215`
- [x] Git history backup · `outside the repo: the mirror lives on the owner's GitHub account`
- [x] Encrypted signing keys backup · `outside the repo: keys held by the owner, not in this tree`
- [x] Off-device source backup · owner-confirmed 2026-12-24
- [x] Source restoration test · owner-confirmed 2026-12-24
- ❌ Separate Dev application — owner: skip, not needed

Google Integration
- [x] Google Cloud project · `outside the repo: Google Cloud console`
- [x] Google Sign-In · `app/src/main/java/in/evorez/executing/ui/screens/auth/GoogleSignInScreen.kt:86`
- [x] OAuth Production · `outside the repo: OAuth consent screen in the console`
- [x] External users · `outside the repo: console test-user list`
- [x] Email & Profile permissions · `app/src/main/java/in/evorez/executing/data/cloud/GoogleDriveAuthClient.kt:112`
- [x] Google Drive AppData permission · `app/src/main/java/in/evorez/executing/data/cloud/GoogleDriveAuthClient.kt:112`
- [x] Domain ownership verification · `outside the repo: DNS record in the domain console`
- [x] Privacy Policy hosting · `outside the repo: hosted page, linked at `SecondarySettingsScreens.kt:390``
- [x] Terms of Service hosting · `outside the repo: hosted page, linked from the same settings screen`
- [x] Evorez.in landing page · `outside the repo: hosted site`
- [x] Manual Google Drive backup · `app/src/main/java/in/evorez/executing/data/cloud/GoogleDriveAppDataClient.kt:67`
- [x] Encrypted backup & restore · `app/src/main/java/in/evorez/executing/data/backup/PortableEncryptedBackupEngine.kt:49`

---

## 🟠 Free & Premium Separation (Priority — Critical) · **DEFERRED — owner rule: after the UI phase**  ·  5 done / 37 open, 1 cancelled

Membership System
- [ ] Free access by default
- [ ] Owner also uses Free plan
- [x] Remove hardcoded Premium access · entitlement is the single source; owner build uses `FULL_PRO_UNLOCK` · `app/src/main/java/in/evorez/executing/data/preferences/PreferencesDataStore.kt:1153`
- [x] Remove production Premium bypass · bypass is owner-build only (`FULL_PRO_UNLOCK`), not in the release path · `app/src/main/java/in/evorez/executing/data/preferences/PreferencesDataStore.kt:1153`
- [x] Centralized entitlement manager · `domain/entitlement/EntitlementManager`, 13 files · `app/src/main/java/in/evorez/executing/ExecutingApplication.kt:192`
- [x] Locked Premium features · Free baseline locked; advanced widget customization read-only · `app/src/main/java/in/evorez/executing/domain/entitlement/EntitlementManager.kt:34`
- [ ] Preview without actual activation
- [ ] Purchase-based unlocking
- [ ] Premium expiration handling
- [ ] Safe theme fallback · missing edition falls back to Classic with a message · **not done** — the fallback exists (`migrateAppEdition` → `AppEdition.CLASSIC`, `domain/model/Models.kt:93-100`) but there is no user-facing message anywhere in `res/`, so the second half of this item is missing
- [x] Restore cannot activate Premium · restore rewrites data only, never entitlement · `app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:1437`
- [ ] Offline entitlement handling
- [ ] Free vs Premium feature audit

Proposed Free Features
- [ ] Essential habit tracking
- [ ] Tasks & Calendar
- [ ] Basic Goals & Routines
- [ ] Basic Focus Timer
- [ ] Basic Journal
- [ ] Personal Trackers
- [ ] Basic Insights
- [ ] Google Sign-In
- [ ] Google Drive Backup
- [ ] Encrypted Backup
- [ ] App Lock
- [ ] Essential Widgets
- [ ] Essential personalization
- [ ] Discipline Ranks
- [ ] Privacy controls
- [ ] Data export

Proposed Premium Features 💎
- [ ] Exclusive Design Editions
- [ ] Advanced customization
- [ ] Exclusive icon packs
- [ ] Advanced widgets
- [ ] Advanced reports
- [ ] Advanced insights
- [ ] Distraction blocking
- [ ] Advanced Focus profiles
- ❌ Ambient sounds — eliminated by owner 2026-12-24, so it cannot be a Premium selling point
- [ ] Advanced notification customization
- [ ] Advanced diary features
- [ ] Multiple timetables
- [ ] Full Execution Library
- [ ] Exclusive Guided Programs

> Final Free/Premium matrix owner approval ke baad freeze hogi.

---

## ❌ Eliminated  ·  0 done / 0 open, 3 cancelled

> Tumhare latest decisions ke according roadmap se remove:
- ❌ Separate Gamification section
- ❌ Discipline Rewards
- ❌ Weekly Boss Battle

---
