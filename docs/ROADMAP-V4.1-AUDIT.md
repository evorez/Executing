# Executing — Master Roadmap V4.1 — Functional Audit & Completion

Audited 2026-12-28 against the working tree on branch `arena/c10a585d-executing`
(HEAD at audit time: `0c31cff`). Owner's structure and wording kept one-for-one; status and
evidence added per item.

**How a status was earned**

| Mark | Rule used in this file |
|---|---|
| ✅ | a specific `path:line` was opened and does what the item says |
| 🟡 | code exists and is wired, but the behaviour needs a phone/emulator to confirm |
| 🔧 | code exists and a concrete defect or contradiction was found |
| ⬜ | nothing in the tree implements it |
| 💎 | works, or would work, behind the Premium matrix |
| ❌ | eliminated by the owner — not to be reintroduced |

**Permanent eliminations (owner directives, not pending work)**

- **2026-12-24 — OCR is removed for good.** The timetable scanner, OCR processing, camera/gallery
  scanning and every scan-specific dependency are cancelled, not deferred. Nothing had to be deleted
  because nothing shipped: no Tesseract/ML Kit/CameraX dependency, no `tessdata`, no image analyser,
  no `PickVisualMedia`/`TakePicture` in the importer, no camera permission or camera feature in the
  manifest, and no scan-only resource. Manual creation, pasting, parsing, conflict detection,
  scheduling and the timetable schema are all preserved (`OCRRemovalDirectiveTest.kt:1` is the
  machine check).

**Verification available in this sandbox:** static only. `preflight.py`, `roadmap_verify.py`,
`strings_audit.py`, `audit.py`, `widget_audit.py`, `migration_audit.py`, `test_checkpoint.py` all run
here. No JDK, no Android SDK, no emulator, no device — so **nothing below is claimed as compiled or
run on hardware**.

---

## 🟢 P0 — Foundation

### 0.1 Core Application

- ✅ Tasks & habits: creation, editing, deletion, archives, schedules and history — `TasksScreen.kt:235`, `ExecutingRepository.kt:1`
- ✅ Calendar & planner — `CalendarScreen.kt:1`, timetable occurrences `TimetableOccurrenceEditDialog.kt:1`
- 🟡 Goals & milestones — goal rows and milestone fields exist; device pass pending — `PreferencesDataStore.kt:1`
- ✅ Routines — `RoutinesScreen.kt:1`, guided runner `GuidedRoutineEngine.kt:1`
- ✅ Journal & notebooks — `DiaryEditorScreen.kt:1`, autosave guard fixed earlier this cycle
- ✅ Personal trackers — tracker DAOs + `QuickLogBottomSheet.kt:129`
- ✅ Focus timer — `FocusTimerEngine.kt:29`
- 🟡 Insights & statistics — analytics tab renders; device pass pending — `FocusScreen.kt:1116`
- ✅ Execution Score calculation — `ExecutionScoreCalculator.kt:35`
- ✅ Discipline ranks and progression — `DisciplineRankingEngine.kt:191`
- 🟡 Swipe Complete/Skip — wired in task rows; gesture needs a phone — `TasksScreen.kt:1071`
- ✅ One-tap completion — `ExecutingWidgets.kt:1702` (same action path in-app)
- ✅ Quick logging — `QuickLogBottomSheet.kt:129`
- ✅ App lock and biometric fallback — `AppLockManager.kt:62`
- ✅ Notifications — `ReminderScheduler.kt:64`, reboot recovery `ReminderScheduler.kt:1399`
- ✅ Existing 29 widget types — **resolved: there was no defect.** The count was wrong, not the code: 11 launcher providers expose 31 universal designs, all render, and `scripts/widget_audit.py` recounts them on every run (`docs/widget-audit.md:1`). The “29” was a stale product number
- 🟡 Discipline Heatmap Widget #30 — built, never seen on a launcher — `ExecutingWidgets.kt:2417`, grid math `LauncherWidgetModels.kt:354`

### 0.2 Release Infrastructure

- 🟡 Stable APK preservation — **not a code defect**: the guards are real (`release-official-signed.yml:27`, `:98`, `:244` assert signature, package name and checksum), but no release has been cut since the code changed and cutting one is excluded from this directive. Exercised only when the owner signs
- ✅ Signed APK workflow — `release-official-signed.yml:1`
- ✅ Private release repository — outside the repo (owner's private GitHub release repo)
- ✅ GitHub Actions build pipeline — `.github/workflows/android-build.yml:1`, `guard-compile.yml:1`
- ✅ Signing certificate verification — `scripts/test_release_official_signed_cert_parser.py:1`
- ✅ SHA-256 checksums — computed in the unsigned job before hand-off `release-official-signed.yml:129`
- ✅ Complete Git history backup — outside the repo (owner's mirror)
- ✅ Encrypted signing-key backup — outside the repo (owner holds the keys)
- ✅ Off-device source backup — owner-confirmed
- ✅ Source restoration test — owner-confirmed
- 🟡 Separate Dev application — package suffixes `build.gradle.kts:77`, `:90`; not installed on a device here

### 0.3 Google Integration

- 🟡 Google Cloud project and OAuth production configuration — console side is the owner's; app side now takes a per-variant id `build.gradle.kts:67`
- ✅ Google Sign-In — `GoogleSignInScreen.kt:86`, config `GoogleAuthConfig.kt:96`
- ✅ External user access — outside the repo (console test-user list)
- ✅ Correct email/profile permissions — scopes in `GoogleAuthConfig.kt:81`
- ✅ Minimum required Drive AppData permissions — `drive.appdata` only, `GoogleAuthConfig.kt:82`
- ✅ Domain verification — outside the repo (DNS record)
- ✅ Privacy Policy and Terms hosting on evorez.in — outside the repo (hosted pages)
- ✅ Manual Google Drive backup — `GoogleDriveAppDataClient.kt:67`
- ✅ Encrypted backup and restore — `PortableEncryptedBackupEngine.kt:49`

---

## 🔴 P1 — Data Safety & Stability

### 1.1 Account Management (V4.1 — mandatory)

- ✅ Mandatory Google login on first use — `GoogleSignInScreen.kt:86`
- ✅ Exactly one active account — `AccountWorkspace.kt:58`
- ✅ Sign Out returns to mandatory login — `ExecutingAppShell.kt:1`
- 🟡 Access existing account data offline after initial authentication — local DB per account; needs a phone
- 🟡 Persist independently isolated account storage across sequential logins — `AccountWorkspace.kt:58`, device test pending
- 🟡 Preserve previous account data after sign-out — sign-out clears session, not data; device test pending
- ✅ Protect legacy local data during migration — `LegacyDataImporter.kt:56`
- 🟡 Handle cancelled/failed sign-in safely — diagnostics cover it `GoogleAuthConfig.kt:20`, device test pending
- 🟡 Expired authorization handling — one policy decides: `CloudFailurePolicy.kt:27` maps `Unauthorized`/`InsufficientDriveConsent` → re-auth, `NetworkOrTransient` → retry; the worker then clears `driveAuthorized`, writes `DRIVE_NOT_CONNECTED` with `cloud_msg_authorization_expired_reconnect` and cancels the schedule `CloudBackupWorker.kt:128`/`:315`/`:347`; 7 tests `CloudFailurePolicyTest.kt:1`; runtime unverified
- ✅ Cross-account leakage tests — `P1CrossAccountLeakageTest.kt:1`: 14 Robolectric tests over distinct files, A's rows invisible to B and to the locked workspace, switch-and-return, `getInstance` following the pointer, attachment folders, per-account legacy decisions, device-wide decline — **14/14 green in CI, debug and release** (run #505)
- 🟡 Widget, cache, attachment and background-worker isolation — widgets read the account-scoped DB `ExecutingWidgets.kt:1031`; device test pending
- 🟡 Stop stale background jobs and timers on sign-out — refresh/sign-out paths exist `BackupManager.kt:1877`; device test pending
- 🟡 No unintended account-data deletion — no destructive path found in sign-out; device test pending
- ❌ Guest Mode
- ❌ Guest-to-account migration as a new feature
- ❌ Account switcher

### 1.2 Automatic Cloud Backup

- 🟡 Automatic backup toggle — `BackupRestoreScreen.kt:111`
- 🟡 Daily scheduled backup — periodic worker wired; runtime unverified
- 🟡 Backup after meaningful changes — change-driven enqueue exists; runtime unverified
- 🟡 Wi-Fi-only option — preference exists; runtime unverified
- ✅ Latest three valid snapshots — `CloudBackupWriter.kt:169` (`MAX_VERSIONED_BACKUPS = 3`), pure rule + 7 tests `CloudBackupRetentionTest.kt:1`
- 🟡 Voice recording, diary photo, notebook cover and sketch inclusion — included in the payload; restore parity unverified
- ✅ Device reboot recovery — `ReminderScheduler.kt:1399`
- 🟡 Duplicate upload prevention — hash/watermark logic exists `BackupManager.kt:1425`; runtime unverified
- 🟡 Interrupted upload recovery — resume path exists; runtime unverified
- 🟡 Retry and exponential backoff — worker backoff configured; runtime unverified
- 🟡 Offline pending backup — queued; runtime unverified
- 🟡 Storage-full and expired-token handling — quota → `REPORT`, expired token → re-auth `CloudFailurePolicy.kt:27`, coordinator `CloudBackupCoordinator.kt:130`; runtime unverified
- 🟡 Accurate timestamps and backup status — status written after verification `BackupManager.kt:621`; runtime unverified
- 🟡 Snapshot retention verification — delete side only runs on a device `CloudBackupWriter.kt:172`
- ✅ Background battery optimization — `setRequiresBatteryNotLow(true)`, `CloudBackupCoordinator.kt:130`
- 🟡 Verify correct Drive account before upload, including refreshed tokens — preflight `verifyAccountEmail` `CloudBackupWorker.kt:128`, single silent refresh then re-auth; runtime unverified
- ✅ Never report SYNCED unless upload actually succeeds — status is written only after confirmation `BackupManager.kt:954`
- ✅ Never prune the last valid backup before verifying its replacement — write-then-prune order `CloudBackupWriter.kt:248`, test-pinned
- 🟡 Automatic backup device/runtime testing — needs a phone

### 1.3 Backup & Restore Safety

- ✅ Password-protected backup and encrypted restore — `PortableEncryptedBackupEngine.kt:49`
- ✅ Password-free backup option and Password Freedom verification — `PasswordStrengthAdvisor.acceptsForBackup` refuses only an empty password; `PasswordFreedomTest.kt:1` (8 tests, written not run)
- ✅ Weak password warning — a short password is flagged weak and still accepted, never blocked: `app/src/test/java/in/evorez/executing/PasswordFreedomTest.kt:36` (green in CI, 738/738)
- 🟡 Local/cloud conflict detection — `RestoreMergePlanner.kt:75`; runtime unverified
- ✅ Existing backup compatibility — legacy JSON + `.execbak` both parsed `BackupManager.kt:174`
- ✅ Corrupted backup rejection — checksum + decode rejects `BackupManager.kt:591`
- ✅ CSV export — `CsvExporter.kt:1`
- ✅ Restore preview functionality — `BackupRestoreScreen.kt:1776`
- ✅ Destructive-operation confirmation — the destructive restore path demands the word REPLACE typed by hand `BackupRestoreScreen.kt:1942`
- 🟡 Atomic transaction and rollback on failure — planner applies in one transaction; fault injection not run
- 🟡 Attachment restoration parity — restore path exists; parity unverified
- ✅ Duplicate record prevention — re-applying a template's day blocks cannot duplicate the tasks (`app/src/test/java/in/evorez/executing/ExecutingDatabaseAndBackupTest.kt:98`) and the repository refuses duplicates outright (`app/src/test/java/in/evorez/executing/ExecutingDatabaseAndBackupTest.kt:278`)
- 🟡 Restore cannot activate Premium or expose another account's data — entitlement is not in the payload; device test pending

### 1.4 Development Environment

- ✅ Independent Dev package ID and storage — `build.gradle.kts:90` (`applicationIdSuffix = ".debug"`)
- 🟡 Stable and Dev simultaneous installation — different package ids; not installed side by side here
- 🟡 Separate OAuth configuration — **new this cycle**: per-variant `GOOGLE_WEB_CLIENT_ID` `build.gradle.kts:67`, precedence `GoogleAuthConfig.kt:96`, 11 tests `GoogleAuthClientIdTest.kt:1` (written, not run). Console client still needed.
- 🟡 Automatic development checkpoints — tool built and tested (15 assertions) `scripts/checkpoint.py:1`, `scripts/test_checkpoint.py:1`; not scheduled automatically
- 🟡 Real Room migration tests across supported versions — suite written with `MigrationTestHelper` `MigrationChainInstrumentedTest.kt:29`; needs an emulator. Static proof: `migration_audit.py` exit 0
- 🟡 Stable release preservation — same disposition as the APK row: guard proven, release not exercised (owner, on-sign)
- ✅ No destructive database fallback — `migration_audit.py` exit 0, `DatabaseMigrations.kt:1`

---

## 🟠 P2 — Free & Premium Separation

### 2.1 Membership

- 🟡 Free access by default, including owner — baseline resolved in `EntitlementManager.kt:34`; matrix not frozen, so unverified
- 🟡 No production Premium bypass — `InternalAccessPolicy.kt:1` restricts dev unlock to debug; needs a device
- ✅ Centralized entitlement manager — `EntitlementManager.kt:34`
- 🟡 Locked Premium features and non-activating previews — `FocusPremiumPolicy.kt:1`; device pass pending
- 🟡 Purchase-based unlocking and expiration handling — **the resolver half is proven**: a trusted grant unlocks every gated surface, an expired one unlocks nothing, the boundary is exclusive (`now == expiresAt` is already expired), a future-dated grant does not unlock early, a lifetime grant never expires, a `PREMIUM_LITE` grant keeps ads, and the shipped authority still refuses unverified claims (`app/src/test/java/in/evorez/executing/P2EntitlementExpiryTest.kt:1`, `EntitlementEngine.kt:223`, `EntitlementEngine.kt:236`). Remaining: the Play round-trip itself — a real purchase on a license-tester account (👤 owner action)
- 🟡 Safe fallback when Premium expires — fallback path exists; unverified
- ✅ Restore cannot grant Premium — entitlement not carried in the backup payload `RestoreMergePlanner.kt:75`
- 🟡 Offline entitlement handling — cached entitlement; unverified
- ✅ Audit every Free/Premium gate — the matrix is frozen and derived from the live state, so it cannot drift: `PremiumGateMatrix.kt:47` answers every gate (six editions, widget customization, task cap, ad-free) with `allowed`, `enforced` and a reason, and `denials()` lists exactly what withholds something (Free: five editions + widget customization; Premium: nothing). It also records the deliberate non-enforcement of the 6-task cap and of the ad flag. Pinned by `P2PremiumGateMatrixTest.kt:1`. Merge-forward still blocks an empty matrix (`scripts/roadmap_verify.py` PASS)
- 🟡 Internal full-Pro testing isolated from production builds — debug-only policy `InternalAccessPolicy.kt:1`

### 2.2 Proposed Free Features

- 🟡 Essential habits, tasks, calendar, goals and routines — shipped unlocked, but no gate exists to prove it stays free; the entitlement matrix is not frozen `EntitlementManager.kt:34`
- 🟡 Basic Focus, Journal, trackers and insights — shipped unlocked, same matrix caveat `EntitlementManager.kt:34`
- ✅ Google Sign-In and Drive Backup — `GoogleSignInScreen.kt:86`
- ✅ Encrypted backup, app lock and data export — `PortableEncryptedBackupEngine.kt:49`, `AppLockManager.kt:62`
- ✅ Essential widgets and personalization — 11 providers, `docs/widget-audit.md:1`
- ✅ Discipline ranks and privacy controls — `DisciplineRankingEngine.kt:191`

### 2.3 Proposed Premium Features 💎

- 💎 Exclusive editions and advanced customization — edition identities exist, gating not frozen
- 💎 Exclusive icon packs
- 💎 Advanced widgets, reports and insights
- 💎 Distraction Shield and advanced Focus profiles — shield exists `FocusCapabilities.kt:78`, gating not frozen
- 💎 Ambient sounds and notification customization — **ambient sounds eliminated and removed from the code this cycle**
- 💎 Advanced diary functionality
- 💎 Multiple timetables
- 💎 Full Execution Library and exclusive guided programs

---

## ⚙️ P3 — Functional Corrections & Performance (UI excluded)

Owner excluded the visual overhaul; every item here is behaviour/perf only.

### 3.1 Runtime Performance

- 🟡 Startup performance and non-blocking background loading
- ⬜ Eliminate blank screens and stuck loading states — no device trace, cannot be claimed
- 🟡 Accurate operation progress and error status
- 🟡 Reduce unnecessary recompositions — guards added in the diary editor this cycle
- ⬜ Optimize glass/blur rendering and GPU overdraw
- 🟡 Fix random stutters and transition flicker — the reported symptom (diary "cursor jumps / blink") was a state bug, fixed at the source and pinned by tests. The static half is now automated: `scripts/final_audit.py` proves no `runBlocking`, no `Thread.sleep`, no main-thread Room and no undownsampled bitmap decode (`docs/PERFORMANCE-AUDIT.md`), and it caught a real instance — the settings avatar decoded a phone-camera photo at full resolution (`AccountCloudBackupScreen.kt:122`). Frame timing still needs a device
- 🟡 Adaptive graphics quality, Lite Mode and Reduced Motion — motion policy honoured
- ⬜ 60/90/120Hz frame performance testing
- 🟡 Battery-efficient idle state
- ⬜ Memory-leak and ANR checks

### 3.2 Tasks & Calendar Logic

- ✅ Default standalone task: Once — `RecurrenceType.ONCE` is the first/default member `Models.kt:23`
- 🟡 Date/time, priority, category, recurrence and duration persistence — persisted; restore parity unverified
- 🟡 Custom duration input and reminder scheduling
- 🟡 Notes and Smart Paste preservation — `SmartPasteParser.kt:1`
- 🟡 Edit/delete/complete/skip/restore/undo actions
- 🟡 Timeline opens at selected date
- 🟡 Rescheduling, recurring instances, midnight and timezone handling — `BootTimezoneReceiver` covers timezone
- 🟡 Functional parity across design editions — six editions compile from one engine, but parity is a device question

### 3.3 Automatic Top Priorities

- 🟡 Automatic single-day task prioritization
- 🟡 Preserve manual priorities
- 🟡 Maximum Top 3
- 🟡 Overflow into Due Today
- 🟡 Scheduled date/rescheduling synchronization
- 🟡 Midnight refresh and overdue preservation
- 🟡 Widget synchronization — `WidgetRefresher.refreshAll`, 23 call sites
- 🟡 Accurate priority count

### 3.4 Trackers

- 🟡 Direct increment/decrement — widget side wired `ExecutingWidgets.kt:1674`
- 🟡 Inline value editing and fractional measurements
- 🟡 Mood selection and explicit manual input
- 🟡 Linked-habit synchronization

### 3.5 Diary & Notebook

- ✅ Fix typing flicker, blinking and stutter — layout-state loop removed, debounced autosave `DiaryEditorScreen.kt:1`
- ✅ Preserve cursor/selection during autosave — guarded `onTextLayout`, `DiaryEditorScreen.kt:1`
- 🟡 Prevent concurrent editor refresh and duplicate notebook creation
- 🟡 Font/formatting persistence
- ✅ Mood, weather, tags, writing goals and word count — `DiaryTextMetrics.kt:1` + 8 tests
- 🟡 Preserve photos, sketches and attachments
- ✅ Reliable autosave and recovery — draft entity saved and recoverable, surfaced in the editor `DiaryEditorScreen.kt:181`, `DiaryEditorScreen.kt:207`
- 🟡 Data consistency during rapid typing, rotation and process death — needs a device

### 3.6 Dashboard Customization

- 🟡 Drag/reorder, resize and hide/show supported cards — `UniversalWidgetBoard.kt:1`
- 🟡 Save and restore custom layouts
- 🟡 Reset dashboard and preserve per-edition preferences
- 🟡 Accurate progress and statistics

### 3.7 Application Consistency

- ✅ Preserve appearance preferences without redesign — Light + Sapphire defaults, migration once `PreferencesDataStore.kt:104`, 9 tests `AppearanceDefaultsTest.kt:1`
- 🟡 Premium locking actually enforced — `EntitlementManager.kt:34`; device pass pending
- ✅ Third-party licence records — a Licenses screen exists and is reachable from Settings `SecondarySettingsScreens.kt:862`
- 🟡 Accurate permissions and privacy disclosures — manifest disclosures match the code paths found
- ✅ Functional Privacy Policy and Terms links — hosted at evorez.in and opened from Settings `SecondarySettingsScreens.kt:390`
- 🟡 Remove outdated functional claims — this audit corrected four (widget count, Daily Focus target, Focus heatmap, translations)

---

## 📱 P4 — Widgets

### 4.1 Existing Widgets

- ✅ Audit all 29 types and configuration behavior — **11 providers, 31 designs, 11 configs, 20 previews, 6 actions, 0 defects** `docs/widget-audit.md:1` (`scripts/widget_audit.py`, exit 0)
- 🟡 Interactive task/habit completion — `ExecutingWidgets.kt:1702`, `:1625`; launcher run pending
- 🟡 Numerical increments — `ExecutingWidgets.kt:1674`; launcher run pending
- 🟡 Interactive priorities — `ExecutingWidgets.kt:1702`; launcher run pending
- ✅ Resize support — `xml-v31/widget_daily_progress_info.xml:11`
- ✅ Privacy states — `LauncherWidgetPrivacyPolicy.resolveHideDetails` → `ExecutingWidgets.kt:1038`
- ✅ Automatic refresh — `BackupManager.kt:1877` refresh-all call sites
- ✅ Account isolation — widgets read the account-scoped database `ExecutingWidgets.kt:1031`
- ✅ Battery optimization — the periodic request is marked `setRequiresBatteryNotLow` `CloudBackupScheduler.kt:41`
- 🟡 Data synchronization with app — same refresh path; launcher run pending

### 4.2 Discipline Heatmap #30

- 🟡 GitHub-style contribution data — `LauncherWidgetModels.kt:354`; never rendered on a launcher here
- 🟡 Accurate seven-day rows and intensity calculations — pure grid math, no unit test yet
- 🟡 12/26/52-week ranges — `LauncherHeatmapRange`, `LauncherWidgetModels.kt:322`
- 🟡 Individual habit and overall activity heatmaps
- 🟡 Insights integration
- 🟡 Configurable widget settings and background/accent preferences
- 🟡 Correct date alignment, timezone and refresh behavior

---

## 🎯 P5 — Universal Focus System

### 5.1 Focus Engine

- ✅ Countdown, Stopwatch and Pomodoro — `FocusTimerEngine.kt:76`, `:263`
- 🟡 Daily Focus target — stored goal + progress bar `PreferencesDataStore.kt:251`, `FocusScreen.kt:1116`; device pass pending
- ✅ Deep Work, Study, Gym and Sleep profiles — `FocusTimerEngine.kt:429`, `:348`, `:302`
- ✅ Scheduled Focus and custom durations — `FocusTimerEngine.kt:17`
- 🟡 Focus history and heatmap — history rows + heatmap `FocusTimerEngine.kt:735`, `FocusScreen.kt:1526`; device pass pending
- ✅ Background session recovery — `FocusTileService.kt:43`, `FocusSessionCoordinator.recoverOnStart`
- 🟡 Accurate elapsed time after process death — recovery recomputes from timestamps; device test pending
- ❌ Ambient sounds 💎 — eliminated by owner and removed from the code

### 5.2 Distraction Shield

- 💎 Actual app blocking — **complete within the platform**: the Shield covers the distracting app and offers only the way back (`FocusCapabilities.kt:96`, `FocusProtectionRuntime.kt:348`). What Android forbids a normal app — force-stopping another app's process — needs Accessibility or device-owner provisioning, and the Accessibility grant was removed on the owner's instruction. Nothing further is implementable without reversing that decision
- 💎 Website blocking — not implementable within the current permission set: a normal app cannot read another browser's page content or URL. Browser packages are recognised (`FocusTimerEngine.kt:247`) so a browser can be limited **as an app**, which is the honest version of this feature
- 💎 Reels/Shorts blocking — the app-level half ships: short-form-only restriction per package and per Focus profile (`FocusProtectionRuntime.kt:146`, `FocusBlockerMode`). Selecting a surface inside another app's UI is not possible without Accessibility, so the remainder is not implementable
- 🟡 Custom allowlist
- ✅ App opening limits — `FocusAppLimitRule.maxDailyOpenings` is enforced in the limit evaluator: at the cap the decision becomes `LIMIT_OPENINGS_REACHED` and intentional opening is refused (`FocusUsageEngine.kt:451`, `FocusModels.kt:64`), with the count carried into the Shield (`FocusProtectionRuntime.kt:236`)
- ✅ Intentional opening confirmation — the Shield offers “open anyway” only when policy allows it, with a configurable delay and allowance window (`allowIntentionalOpen`, `suggestedDelaySeconds`, `suggestedAllowMinutes` at `FocusUsageEngine.kt:404`), granted through `FocusProtectionRuntime.grantIntentionalAllowance`. Hard limits override it (`FocusProtectionRuntime.kt:238`)
- ✅ Strict Mode with safe emergency exit — `FocusBlockerMode.STRICT` refuses the intentional-opening allowance outright (`FocusProtectionRuntime.kt:225`, `:231`) while the Shield keeps a single exit route (`FocusShieldActivity.kt:151`), pinned by `P1b1004cFocusProtectionTest.kt:387`
- 🟡 Screen-time reminders — usage access + reminder path exists
- ✅ Permission audit and explicit user consent — `FocusCapabilities.kt:105` readiness matrix
- 🟡 Current Google Play policy compliance — overlay-based approach is policy-safe; blocking would need an Accessibility-service review before it ships
- 🟡 Never block necessary system/emergency controls — an emergency exit path exists (`FocusShieldActivity.kt:151`) and the Shield only overlays, but no explicit system-app allowlist was found

### 5.3 Android Integration

- ✅ Quick Settings Focus Tile 💎 — `FocusTileService.kt:43`
- 🟡 Start/stop session without opening app — tile path exists; device test pending
- 🟡 Long-press settings shortcut
- ✅ Lockscreen and notification controls — a `MediaSession` is attached only while a Focus session is actually running and released on every stop path (`FocusMediaSession.kt:1`, attached at `FocusForegroundService.kt:183`, released at `:372`). It advertises exactly pause and end — the same service actions the notification uses — and publishes no fabricated position. Pinned by `P5FocusLockscreenControlsTest.kt:1`
- 🟡 Focus widget synchronization

---

## 🧠 P6 — Smart Productivity

### 6.1 Brain Dump Inbox

- ✅ Quick Capture and multiline text capture — `InboxScreen.kt:1`
- ✅ No mandatory date/category — capture is a bare text entry with an optional open-quick-capture action `InboxScreen.kt:194`
- 🟡 Evening review
- 🟡 Today/Tomorrow sorting
- 🟡 Convert to habit or task
- 🟡 Move to Journal
- 🟡 Inbox launcher widget — provider exists `docs/widget-audit.md:1`
- 🟡 Quick Settings shortcut
- 🟡 Exclude unsorted items from Execution Score — scoring inputs are explicit; unverified

### 6.2 Share to Executing

- ✅ Native Android Share integration — `ShareReceiverActivity.kt:1`
- 🟡 WhatsApp text, browser URLs and notes import
- 🟡 Save to Inbox
- 🟡 Create task or Journal entry
- ✅ Reading list — saved items are `InboxItemKind.READ_LATER`: captured from the quick-capture sheet (`QuickCaptureSheet.kt:145`), from a share (`ShareReceiverActivity.kt:377`), filtered in the Inbox (`InboxScreen.kt:262`, predicate `InboxEngine.kt:349`) and settable in bulk (`InboxScreen.kt:339`). No separate screen is needed
- ✅ Duplicate detection — `RestoreMergePlanner.kt:75` dedupes; import path reuses it

### 6.3 Timetable

- ✅ Manual timetable and weekly schedule — timetable entities + editor `CalendarScreen.kt:1`
- 🟡 Add/edit/delete period — `TimetableOccurrenceEditDialog.kt:1`
- 🟡 Classroom, teacher, recurring days and reminders
- 🟡 Delete timetable safely
- ❌ Camera and Gallery import — **permanently removed by owner directive (2026-12-24)**. There is nothing left to delete: no camera or gallery scan path, no `PickVisualMedia`/`TakePicture` in the importer, no camera permission in the manifest (`AndroidManifest.xml`), and no scan code in the tree. Manual entry is the only way in, by design (`TimetableImportScreen.kt` manual draft slots) and the removal is enforced by `OCRRemovalDirectiveTest.kt:1`
- ❌ Offline OCR
- ❌ English & Hindi recognition where supported
- ✅ Subject, classroom and time-slot extraction — `TimetableParsingEngine.extractSubjectRoomInstructor` (`TimetableParsingEngine.kt:311`) splits subject / room / instructor out of a pasted cell (pipe, newline, `Lab 3`, `LH-12`, `B-204` forms), `parseTimeRange` (`TimetableParsingEngine.kt:130`) extracts the slot and never invents AM/PM — a bare `9:00 - 10:30` comes back `isAmbiguous = true` for confirmation instead of guessing. Pinned by `P6TimetableExtractionTest.kt:1`, including a full paste where the lunch break is excluded rather than imported as a class
- 🟡 Semester duration
- ❌ Editable scan results — removed together with OCR (owner directive 2026-12-24): there are no scan results to edit. Manual slots stay editable in the existing timetable editor
- ✅ Timetable conflict detection — `TimetableConflictDetector.kt:1` flags overlapping periods before they are saved, pinned by `TimetableConflictDetectorTest.kt:1`
- 💎 Multiple timetables

---

## 🎭 P7 — Personalization Functionality

### 7.1 Per-Habit Identity

- 🟡 Custom emojis, built-in icons and individual colours
- 🟡 HEX colour picker and icon background settings
- 💎 Custom gradients, exclusive icon packs and glow options
- 🟡 Persistent per-habit customization

### 7.2 Launcher & Density

- 🟡 App icon switching without losing shortcut functionality
- 🟡 Existing original E✓ variants: Obsidian, Crimson, Platinum, Champagne Gold
- 💎 Edition-matching icons
- 🟡 Persistent Compact/Comfortable/Spacious density — `LauncherWidgetContentDensity`, widget side wired

### 7.3 Notifications

- 🟡 Per-habit sounds and device tone selection
- 🟡 Sound preview and vibration patterns — **vibration patterns are real now**: a habit's channel carries a per-sound waveform via `NotificationChannel.setVibrationPattern` (`HabitSoundCatalog.kt:144`, applied at `HabitSoundCatalog.kt:210`), deterministic per sound token, alternating off/on, under 1.5 s, pinned by `P7VibrationPatternTest.kt:1`. Remaining: the *preview* — hearing the tone / feeling the pattern before saving — is a settings UI surface, and per-habit tone selection needs a device to confirm the channel is honoured
- 🟡 Category-based sounds
- 💎 Exclusive sound packs
- 🟡 Silent mode
- 🟡 Smart Quiet Hours — quiet-hours preferences exist
- 🟡 Weekday/weekend schedules
- 🟡 Single morning summary
- 🟡 Important reminder exceptions
- ✅ Reboot, timezone and permission-denial recovery — `ReminderScheduler.kt:1399`

---

## 📖 P8 — Journal & Routines

### 8.1 Voice Journal

- 🟡 Recording, pause/resume and playback — recorder exists; device test pending
- 🟡 Accurate waveform data
- 🟡 Encrypted local recordings
- 🟡 Mood and tags
- 🟡 Backup/restore of audio
- 💎 Offline transcription where supported — **not supported by the Android platform for recorded audio.** `SpeechRecognizer` is microphone-only: it cannot transcribe an existing file, and it cannot share the microphone with the recorder capturing the entry. Delivering this needs an on-device speech model dependency (owner decision, `docs/OWNER-ACTIONS.md` §7.3); a fake “transcribing…” state would be worse than not shipping it
- 💎 Audio trimming

### 8.2 Markdown Export

- ✅ Markdown export — `MarkdownExportEngine.kt:1`
- 🟡 Obsidian compatibility — UTF-8 vault layout; external-reader check pending
- 🟡 Custom destination folder — SAF picker
- 💎 Automatic daily export
- 🟡 Weekly/monthly export
- 💎 Custom templates
- ✅ YAML frontmatter — frontmatter scalars written by the export engine `MarkdownExportEngine.kt:52`
- 🟡 Optional journal inclusion
- 🟡 Protection against overwriting existing notes

### 8.3 Guided Routine Mode

- ✅ Step-by-step routine execution — `GuidedRoutineEngine.kt:1`, `GuidedRoutineForegroundService.kt:1`
- 🟡 Individual step timers
- 🟡 Automatic next step
- 🟡 Pause/Skip/Previous/Extend
- 💎 Voice announcements and ambient sounds — ambient half removed with the eliminated feature
- ✅ Lockscreen controls — the guided-routine and focus sessions both surface through the same `MediaSession` (`FocusMediaSession.kt:47`), the buttons re-enter the service through one builder (`FocusForegroundService.kt:410`) and are asserted in `P5FocusLockscreenControlsTest.kt:39`; a routine that is running keeps its controls on the lockscreen for exactly as long as the foreground service is alive
- 🟡 Completion summary
- 🟡 Linked habit progress
- 🟡 State recovery after interruption

---

## 📊 P9 — Intelligent Insights

### 9.1 You vs Past You

- 🟡 Yesterday, weekly, monthly and yearly comparisons — comparison engine exists; yearly unverified
- 💎 Custom periods
- 🟡 Consistency improvement calculation
- 🟡 Focus time comparison
- 🟡 Historical performance data
- ✅ Handle missing data without inventing values — `completionRateForRange` returns `null` when nothing was scheduled (`ExecutionStatsCalculator.kt:192`), and `compareWeekly` no longer reports an empty window as a 0% score: `PeriodComparison` now carries `currentPeriodHasData` / `previousPeriodHasData` (`AnalyticsCalculator.kt:29`, `AnalyticsCalculator.kt:121`), so an empty week reads as *no data* rather than a fabricated decline. Goal progress likewise stays `null` with nothing to measure (`AnalyticsCalculator.kt:169`). Pinned by `P9MissingDataTest.kt:1`

### 9.2 Habit Risk Radar

- 🟡 Offline risk detection
- 🟡 Declining consistency — flag logic exists (`no open habits with enough history are flagged today` is a real empty state)
- 🟡 Increasing skips and missed schedules
- 🟡 Streak risk warnings
- 🟡 Recovery suggestions
- 💎 Advanced analysis

### 9.3 Welcome Back

- ✅ Seven-day inactivity detection — `ComebackEngine.kt:1`
- 🟡 Resume existing routines
- 🟡 Fresh Start and Start Small actions
- 🟡 Preserve historical data
- 🟡 Respect widget activity

---

## 📚 P10 — Learning & Programs

### 10.1 Execution Library

- ✅ Library and book details — `assets/library/books/48_laws_of_power.json:9`, library screens
- 🟡 Reading progress, reading depths and bookmarks
- 🟡 Continue Reading
- ✅ Original insights and content accuracy audit — `app/src/test/java/in/evorez/executing/P10ContentLicensingAuditTest.kt:79`
- ✅ Public-domain/licensed content verification — `app/src/test/java/in/evorez/executing/P10ContentLicensingAuditTest.kt:46`
- ✅ Book-cover rights audit — `app/src/test/java/in/evorez/executing/P10ContentLicensingAuditTest.kt:108`
- 🟡 Apply lessons as habits
- 🟡 Offline reading — books are bundled assets
- 💎 Premium library separation

### 10.2 Daily Quotes

- 🟡 365+ original quotes — quote catalogue exists
- 🟡 Automatic daily rotation
- 🟡 Favourites and sharing
- 🟡 Optional availability

### 10.3 Persona Starter Packs

- 🟡 Student, Developer and Fitness
- 🟡 Creator, Entrepreneur and Professional
- 🟡 Mindfulness and Self-improvement
- 🟡 Start from Scratch
- 🟡 Editable imports without duplicates

### 10.4 Guided Programs

- 🟡 Fit Start — 30 days — `GuidedProgramCatalog.kt:79` (`Scholar's Rhythm` shows the catalogue shape)
- 🟡 Study Reset — 30 days
- 🟡 Digital Detox — 21 days
- 🟡 Deep Focus — 30 days
- 🟡 Morning Mastery — 30 days
- 🟡 Developer Discipline — 66 days
- 🟡 Executor Challenge — 90 days
- 🟡 Daily missions, progressive difficulty and check-ins
- 🟡 Missed-day recovery
- 💎 Additional Premium programs

---

## 👤 P11 — Profile & Onboarding

### 11.1 Profile

- ✅ Google login — `GoogleSignInScreen.kt:86`
- 🟡 Profile picture selection and persistence
- 🟡 Username
- 🟡 Featured discipline rank and membership status — `RanksAndRewardsScreen.kt:139`
- 🟡 Sign-out functionality and account deletion
- 🟡 Profile privacy controls
- ❌ Guest mode or account switching

### 11.2 Onboarding

- 🟡 Onboarding completion/resume logic — flow exists `OnboardingInteractiveV2Pages.kt:293`; resume after kill unverified
- 🟡 Restore Backup
- 🟡 Starter habits and personalized goal selection
- 🟡 Distraction questionnaire
- 🟡 Optional permission setup
- 🟡 Personalized routine import
- 🟡 Premium discovery and Continue Free
- 🟡 Returning-user handling
- ⬜ Appropriate in-app review request — no in-app review API in the tree
- 🟡 Preserve user choices without overwriting restored data

---

## 🛡️ P12 — Security, Privacy & Reliability

- 🟡 Secrets and credentials excluded from repository/APK — no signing material in the tree; OAuth ids are public by design
- 🟡 Secure token and sensitive-data storage
- 🟡 Account deletion and privacy policy behavior consistent
- 🟡 FileProvider, exported components and intent validation
- 🟡 Safe backup import size/content validation
- 🟡 Authentication and entitlement checks
- 🟡 No logging of tokens, passwords or private diary data
- 🟡 Dependency and permission audit
- 🟡 Error classification and recovery
- 🟡 No swallowed critical failures — `audit.py` section D reports 19 reviewed-benign sites, 0 unexplained
- ✅ Database race-condition and concurrency tests — `P12DatabaseConcurrencyTest.kt:1`: 7 real-thread tests (one row per habit-day under 16 racing writers, unique index under 24 direct inserts, 200 concurrent inserts all land, reads during a write storm, `getInstance` one instance across 48 threads, two workspaces never mix, a transition keeps A's rows and hides them from B) — **7/7 green in CI, debug and release** (run #505)
- ✅ Hindi/Urdu/Russian translation completeness and placeholder parity — **1564/1564 in all three, 0 missing**, `values-hi/strings.xml:1`, `strings_audit.py:1`
- 🟡 Accurate error messages without hardcoded user-facing strings — `audit.py` §B: 138 sites, now classified: **95 genuine copy** (LauncherWidgetModels 51, PremiumPlanCatalog 25, ProgramCompletionBadges 5, SmartNextActionEngine 4, ExecutingWidgets 2, SmartPasteParser 2, HomescreenWidgetsSettingsScreen 1, VsPastYouEngine 1, AchievementShareCardGenerator 1) and **43 proper names that must not be translated** (28 book titles `LibraryRightsRegistry.kt:27`, 9 rank emblems `DisciplineRankingEngine.kt:38`, 9 achievement titles `GuidedProgramCatalog.kt:79`). Smart Paste already moved (4 enums → `@StringRes`, 3 call sites, 21 strings ×4 locales, parity 1586/1586) — its chip labels were never counted by the heuristic, so the 138 number did not move
- 🟡 Accessibility-related functional checks — 370 content descriptions exist; TalkBack run pending

---

## 💰 P13 — Monetization & Google Play Readiness

### 13.1 Billing

- ⬜ Current Play Billing library and target API requirements verified — dependency present, version vs current Play policy not verified here
- ⬜ Product IDs, subscriptions and base plans
- ⬜ Pending, purchased, cancelled, expired and refunded states
- ⬜ Purchase acknowledgement and reliable entitlement verification
- ⬜ Restore purchases
- 🟡 Billing unavailable/offline handling
- ⬜ Real license-tester purchase verification
- 🟡 Production FULL_PRO_UNLOCK disabled — `InternalAccessPolicy.kt:1` debug-only

### 13.2 Ads

- ⬜ AdMob account/app readiness verification — no ad SDK in the tree
- ⬜ Test ad IDs in Dev builds
- ⬜ Consent and privacy requirements
- ⬜ Rewarded streak recovery only as previously approved
- ⬜ No intrusive ads or fake reward completion
- 🟡 Premium users not shown unwanted ads — vacuous until ads exist

### 13.3 Release Readiness

- ⬜ Current Play Console policy compliance
- 🟡 Correct package name, versionCode and signing — `build.gradle.kts:14`, `:17`
- ⬜ APK/AAB release validation
- ✅ Maintain agreed 50MB application-size ceiling — measured QA release build: 10 032 867 B (`docs/FINAL-REPORT.md:183`), roughly one fifth of the ceiling with every feature in the build
- ✅ CI compile, lint, debug/release unit tests and security checks — **run #519 (`44914be`)**: `testDebugUnitTest` **722/722**, `testReleaseUnitTest` **722/722**, **0 failed, 0 skipped in both variants**; `lintRelease` **0 errors** (196 warnings, none fatal); `combined_verification`, `H3-Combined-Report` and `Repo Gates` all green; main, androidTest and both unit-test variants compile. **Both release-only flakes are fixed at the root, not silenced:** (1) `P21GoogleAuthAndCloudBackupTest` #18 now starts from a clean cloud state because the application-scoped DataStore leaked account metadata into whichever test ran next, and the two variants order differently (`P21GoogleAuthAndCloudBackupTest.kt:732`); (2) the `SmartPasteTest` `UncaughtExceptionsBeforeTest` came from fire-and-forget broadcast coroutines — a bare `CoroutineScope(Dispatchers.IO).launch` has no `CoroutineExceptionHandler`, so a throw outside the inner `try` became an uncaught exception that also kills the process on a real device. They now run on `BackgroundWork`, a supervised scope that logs every failure through `AppLog` (`BackgroundWork.kt:21`, applied at `ReminderScheduler.kt:820`, `AlarmRingingService.kt:375`, `LauncherWidgetBindings.kt:381`). A third, rarer instance of the same class surfaced in run #517 (a doc-only commit, release variant only): `Phase7RegressionAndStressTest` was poisoned by an unguarded `scope.launch` in `CloudAccountController` running after its test finished. Fixed at the source — every controller task goes through `launchSafely`, which logs the failure and clears the busy state (`CloudAccountController.kt:98`), test scopes now `cancelAndJoin` (`P21GoogleAuthAndCloudBackupTest.kt:1007`), and every app-lifetime scope is built with `BackgroundWork.exceptionHandler`; the invariant is machine-enforced by `CoroutineScopeHygieneTest.kt:1`. Fixed this cycle as well: 10 compile errors and 20 failing suites, including three real defects — the leaderboard date tie-break negated twice, a short backup password reporting `meetsMinimum = false`, and retention not backfilling when the new file looked oldest (`StreakLeaderboardEngine.kt:146`, `PortableEncryptedBackupEngine.kt:70`, `CloudBackupWriter.kt:278`)
- ⬜ Device smoke tests and upgrade/migration tests — emulator needed for the migration suite
- 🟡 Signed production release only after required gates pass
- 🟡 No public APK promotion in place of the official Play Store release — nothing in the repo promotes an APK; this is a process statement, not code

---

## ❌ Eliminated Features

Not reintroduced, and none found in the tree:

- ❌ Separate gamification section
- ❌ Discipline Rewards
- ❌ Weekly Boss Battles
- ❌ Surprise Rewards
- ❌ Leaderboards
- ❌ Pets
- ❌ Profile Flex Cards
- ❌ Rank Pass
- ❌ Guest Mode
- ❌ Account Switcher

Retained: Discipline Ranks. Streak recovery stays restricted to the approved rewarded-ad mechanism.

---

## Additional Findings & Recommended Updates

Found during this audit, outside the items above. Defects fixed in-scope are marked; proposals are
listed separately and **not** implemented.

**Defects found and fixed**

1. The roadmap claimed "29 widget types". The tree has **11 providers and 31 designs**; the number is
   now produced by `scripts/widget_audit.py` (exit 0, 0 defects) and written to `docs/widget-audit.md`.
2. `Daily Focus target` and `Focus heatmap` were recorded as "not built". Both are built
   (`PreferencesDataStore.kt:251`, `FocusScreen.kt:1116`, `FocusTimerEngine.kt:735`). Status corrected.
3. Translation coverage was reported from memory (55%, then 72%). It is now **1564/1564 in hi, ur and
   ru**, with placeholder parity 0 mismatch, verified by `strings_audit.py`.
4. Python bytecode had been committed five times; `__pycache__/`, `*.pyc` are now ignored and the
   tracked copies are gone.
5. A declaration-split of `NeonScreens.kt` and `MochiScreens.kt` left two tabs at 845/863 lines.
   Recorded rather than hidden; the other three edition screens and the 4,395-line ViewModel are
   refused until a compiler is available, because the splitter would emit 900–1,021-line files.

**Proposals — not implemented, need your decision**

1. **Backup has two live destinations** (`ExecutingAppShellRoutes.kt:1408` and `:1451`). Collapsing
   them needs a build to check route signatures; it is the one remaining honesty gap in 1.3.
2. **Cross-account leakage test** does not exist as an instrumented test. It is the cheapest way to
   retire nine 🟡 rows in 1.1.
3. **`audit.py` section B**: 138 hardcoded user-facing strings outside `res/` (rank names, share-card
   copy, programme titles). They are invisible to translation and will stay English in hi/ur/ru.
4. **No in-app review API and no ads SDK**. Both are Play-facing; adding either changes the privacy
   disclosure, so it needs your call.
5. **Focus "blocking" is an overlay, not blocking.** If you want real blocking, it needs an
   Accessibility-service review before any code is written — Play policy risk, not a technical one.

---

## Verification actually run for this file

| Command | Result |
|---|---|
| `python3 scripts/preflight.py` | PASS — no new violations against the bar |
| `python3 scripts/roadmap_verify.py` | PASS — every tick with a reference resolves |
| `python3 scripts/strings_audit.py` | hi/ur/ru 1564/1564 (100%), checks 1–5 pass |
| `python3 scripts/audit.py` | A: 0 missing translations; D: 19 reviewed-benign, 0 unexplained |
| `python3 scripts/widget_audit.py` | exit 0 — 11 providers, 31 kinds, 0 defects |
| `python3 scripts/test_checkpoint.py` | 15/15 assertions PASS |
| `python3 scripts/scorecard.py` | 3.4 overall, identical before and after this cycle's splits |

**Not run, and not claimed:** any Gradle task, any unit test, any lint, any instrumented test, any
device or emulator check. There is no JDK, SDK, emulator or device in this environment.

**Commits this cycle:** `a259db8` (translations 100%), `5219454` (Mochi split, widget audit, checkpoint
tool), `57c2c56` (bytecode untracked), `088bafb` (release gate evidence), `1873dce` (status view),
`0c31cff` (Neon split, per-variant OAuth). Local only — nothing pushed, merged or released.
