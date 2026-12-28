# Executing — Pending Work Only

Generated from `docs/ROADMAP-V4.1-AUDIT.md` by `scripts/pending_work.py`.
Regenerate after every batch: `python3 scripts/pending_work.py --write`.

**264 open items** — impl 20 · test 204 · owner 40  |  🟡 220 · 🔧 0 · ⬜ 20 · 💎 24

## P0 — 7 open

_test (1)_

- 🟡 Discipline Heatmap Widget #30 — built, never seen on a launcher — `ExecutingWidgets.kt:2417`, grid math `LauncherWidgetModels.kt:354`

_owner (6)_

- 🟡 Goals & milestones — goal rows and milestone fields exist; device pass pending — `PreferencesDataStore.kt:1`
- 🟡 Insights & statistics — analytics tab renders; device pass pending — `FocusScreen.kt:1116`
- 🟡 Swipe Complete/Skip — wired in task rows; gesture needs a phone — `TasksScreen.kt:1071`
- 🟡 Stable APK preservation — **not a code defect**: the guards are real (`release-official-signed.yml:27`, `:98`, `:244` assert signature, package name and checksum), but no release has been cut since the code changed and cutting one is excluded from this directive. Exercised only when the owner signs
- 🟡 Separate Dev application — package suffixes `build.gradle.kts:77`, `:90`; not installed on a device here
- 🟡 Google Cloud project and OAuth production configuration — console side is the owner's; app side now takes a per-variant id `build.gradle.kts:67`

## P1 — 33 open

_test (20)_

- 🟡 Expired authorization handling — one policy decides: `CloudFailurePolicy.kt:27` maps `Unauthorized`/`InsufficientDriveConsent` → re-auth, `NetworkOrTransient` → retry; the worker then clears `driveAuthorized`, writes `DRIVE_NOT_CONNECTED` with `cloud_msg_authorization_expired_reconnect` and cancels the schedule `CloudBackupWorker.kt:128`/`:315`/`:347`; 7 tests `CloudFailurePolicyTest.kt:1`; runtime unverified
- 🟡 Automatic backup toggle — `BackupRestoreScreen.kt:111`
- 🟡 Daily scheduled backup — periodic worker wired; runtime unverified
- 🟡 Backup after meaningful changes — change-driven enqueue exists; runtime unverified
- 🟡 Wi-Fi-only option — preference exists; runtime unverified
- 🟡 Voice recording, diary photo, notebook cover and sketch inclusion — included in the payload; restore parity unverified
- 🟡 Duplicate upload prevention — hash/watermark logic exists `BackupManager.kt:1425`; runtime unverified
- 🟡 Interrupted upload recovery — resume path exists; runtime unverified
- 🟡 Retry and exponential backoff — worker backoff configured; runtime unverified
- 🟡 Offline pending backup — queued; runtime unverified
- 🟡 Storage-full and expired-token handling — quota → `REPORT`, expired token → re-auth `CloudFailurePolicy.kt:27`, coordinator `CloudBackupCoordinator.kt:130`; runtime unverified
- 🟡 Accurate timestamps and backup status — status written after verification `BackupManager.kt:621`; runtime unverified
- 🟡 Verify correct Drive account before upload, including refreshed tokens — preflight `verifyAccountEmail` `CloudBackupWorker.kt:128`, single silent refresh then re-auth; runtime unverified
- 🟡 Weak password warning — warning text exists; behaviour unverified
- 🟡 Local/cloud conflict detection — `RestoreMergePlanner.kt:75`; runtime unverified
- 🟡 Atomic transaction and rollback on failure — planner applies in one transaction; fault injection not run
- 🟡 Attachment restoration parity — restore path exists; parity unverified
- 🟡 Duplicate record prevention — merge planner dedupes; runtime unverified
- 🟡 Stable and Dev simultaneous installation — different package ids; not installed side by side here
- 🟡 Automatic development checkpoints — tool built and tested (15 assertions) `scripts/checkpoint.py:1`, `scripts/test_checkpoint.py:1`; not scheduled automatically

_owner (13)_

- 🟡 Access existing account data offline after initial authentication — local DB per account; needs a phone
- 🟡 Persist independently isolated account storage across sequential logins — `AccountWorkspace.kt:58`, device test pending
- 🟡 Preserve previous account data after sign-out — sign-out clears session, not data; device test pending
- 🟡 Handle cancelled/failed sign-in safely — diagnostics cover it `GoogleAuthConfig.kt:20`, device test pending
- 🟡 Widget, cache, attachment and background-worker isolation — widgets read the account-scoped DB `ExecutingWidgets.kt:1031`; device test pending
- 🟡 Stop stale background jobs and timers on sign-out — refresh/sign-out paths exist `BackupManager.kt:1877`; device test pending
- 🟡 No unintended account-data deletion — no destructive path found in sign-out; device test pending
- 🟡 Snapshot retention verification — delete side only runs on a device `CloudBackupWriter.kt:172`
- 🟡 Automatic backup device/runtime testing — needs a phone
- 🟡 Restore cannot activate Premium or expose another account's data — entitlement is not in the payload; device test pending
- 🟡 Separate OAuth configuration — **new this cycle**: per-variant `GOOGLE_WEB_CLIENT_ID` `build.gradle.kts:67`, precedence `GoogleAuthConfig.kt:96`, 11 tests `GoogleAuthClientIdTest.kt:1` (written, not run). Console client still needed.
- 🟡 Real Room migration tests across supported versions — suite written with `MigrationTestHelper` `MigrationChainInstrumentedTest.kt:29`; needs an emulator. Static proof: `migration_audit.py` exit 0
- 🟡 Stable release preservation — same disposition as the APK row: guard proven, release not exercised (owner, on-sign)

## P2 — 17 open

_test (13)_

- 🟡 Safe fallback when Premium expires — fallback path exists; unverified
- 🟡 Offline entitlement handling — cached entitlement; unverified
- 🟡 Internal full-Pro testing isolated from production builds — debug-only policy `InternalAccessPolicy.kt:1`
- 🟡 Essential habits, tasks, calendar, goals and routines — shipped unlocked, but no gate exists to prove it stays free; the entitlement matrix is not frozen `EntitlementManager.kt:34`
- 🟡 Basic Focus, Journal, trackers and insights — shipped unlocked, same matrix caveat `EntitlementManager.kt:34`
- 💎 Exclusive editions and advanced customization — edition identities exist, gating not frozen
- 💎 Exclusive icon packs
- 💎 Advanced widgets, reports and insights
- 💎 Distraction Shield and advanced Focus profiles — shield exists `FocusCapabilities.kt:78`, gating not frozen
- 💎 Ambient sounds and notification customization — **ambient sounds eliminated and removed from the code this cycle**
- 💎 Advanced diary functionality
- 💎 Multiple timetables
- 💎 Full Execution Library and exclusive guided programs

_owner (4)_

- 🟡 Free access by default, including owner — baseline resolved in `EntitlementManager.kt:34`; matrix not frozen, so unverified
- 🟡 No production Premium bypass — `InternalAccessPolicy.kt:1` restricts dev unlock to debug; needs a device
- 🟡 Locked Premium features and non-activating previews — `FocusPremiumPolicy.kt:1`; device pass pending
- 🟡 Purchase-based unlocking and expiration handling — **the resolver half is proven**: a trusted grant unlocks every gated surface, an expired one unlocks nothing, the boundary is exclusive (`now == expiresAt` is already expired), a future-dated grant does not unlock early, a lifetime grant never expires, a `PREMIUM_LITE` grant keeps ads, and the shipped authority still refuses unverified claims (`app/src/test/java/in/evorez/executing/P2EntitlementExpiryTest.kt:1`, `EntitlementEngine.kt:223`, `EntitlementEngine.kt:236`). Remaining: the Play round-trip itself — a real purchase on a license-tester account (👤 owner action)

## P3 — 40 open

_impl (4)_

- ⬜ Eliminate blank screens and stuck loading states — no device trace, cannot be claimed
- ⬜ Optimize glass/blur rendering and GPU overdraw
- ⬜ 60/90/120Hz frame performance testing
- ⬜ Memory-leak and ANR checks

_test (32)_

- 🟡 Startup performance and non-blocking background loading
- 🟡 Accurate operation progress and error status
- 🟡 Reduce unnecessary recompositions — guards added in the diary editor this cycle
- 🟡 Adaptive graphics quality, Lite Mode and Reduced Motion — motion policy honoured
- 🟡 Battery-efficient idle state
- 🟡 Date/time, priority, category, recurrence and duration persistence — persisted; restore parity unverified
- 🟡 Custom duration input and reminder scheduling
- 🟡 Notes and Smart Paste preservation — `SmartPasteParser.kt:1`
- 🟡 Edit/delete/complete/skip/restore/undo actions
- 🟡 Timeline opens at selected date
- 🟡 Rescheduling, recurring instances, midnight and timezone handling — `BootTimezoneReceiver` covers timezone
- 🟡 Automatic single-day task prioritization
- 🟡 Preserve manual priorities
- 🟡 Maximum Top 3
- 🟡 Overflow into Due Today
- 🟡 Scheduled date/rescheduling synchronization
- 🟡 Midnight refresh and overdue preservation
- 🟡 Widget synchronization — `WidgetRefresher.refreshAll`, 23 call sites
- 🟡 Accurate priority count
- 🟡 Direct increment/decrement — widget side wired `ExecutingWidgets.kt:1674`
- 🟡 Inline value editing and fractional measurements
- 🟡 Mood selection and explicit manual input
- 🟡 Linked-habit synchronization
- 🟡 Prevent concurrent editor refresh and duplicate notebook creation
- 🟡 Font/formatting persistence
- 🟡 Preserve photos, sketches and attachments
- 🟡 Drag/reorder, resize and hide/show supported cards — `UniversalWidgetBoard.kt:1`
- 🟡 Save and restore custom layouts
- 🟡 Reset dashboard and preserve per-edition preferences
- 🟡 Accurate progress and statistics
- 🟡 Accurate permissions and privacy disclosures — manifest disclosures match the code paths found
- 🟡 Remove outdated functional claims — this audit corrected four (widget count, Daily Focus target, Focus heatmap, translations)

_owner (4)_

- 🟡 Fix random stutters and transition flicker — the reported symptom (diary "cursor jumps / blink") was a state bug, fixed at the source and pinned by tests. The static half is now automated: `scripts/final_audit.py` proves no `runBlocking`, no `Thread.sleep`, no main-thread Room and no undownsampled bitmap decode (`docs/PERFORMANCE-AUDIT.md`), and it caught a real instance — the settings avatar decoded a phone-camera photo at full resolution (`AccountCloudBackupScreen.kt:122`). Frame timing still needs a device
- 🟡 Functional parity across design editions — six editions compile from one engine, but parity is a device question
- 🟡 Data consistency during rapid typing, rotation and process death — needs a device
- 🟡 Premium locking actually enforced — `EntitlementManager.kt:34`; device pass pending

## P4 — 11 open

_test (11)_

- 🟡 Interactive task/habit completion — `ExecutingWidgets.kt:1702`, `:1625`; launcher run pending
- 🟡 Numerical increments — `ExecutingWidgets.kt:1674`; launcher run pending
- 🟡 Interactive priorities — `ExecutingWidgets.kt:1702`; launcher run pending
- 🟡 Data synchronization with app — same refresh path; launcher run pending
- 🟡 GitHub-style contribution data — `LauncherWidgetModels.kt:354`; never rendered on a launcher here
- 🟡 Accurate seven-day rows and intensity calculations — pure grid math, no unit test yet
- 🟡 12/26/52-week ranges — `LauncherHeatmapRange`, `LauncherWidgetModels.kt:322`
- 🟡 Individual habit and overall activity heatmaps
- 🟡 Insights integration
- 🟡 Configurable widget settings and background/accent preferences
- 🟡 Correct date alignment, timezone and refresh behavior

## P5 — 13 open

_test (8)_

- 💎 Website blocking — not implementable within the current permission set: a normal app cannot read another browser's page content or URL. Browser packages are recognised (`FocusTimerEngine.kt:247`) so a browser can be limited **as an app**, which is the honest version of this feature
- 💎 Reels/Shorts blocking — the app-level half ships: short-form-only restriction per package and per Focus profile (`FocusProtectionRuntime.kt:146`, `FocusBlockerMode`). Selecting a surface inside another app's UI is not possible without Accessibility, so the remainder is not implementable
- 🟡 Custom allowlist
- 🟡 Screen-time reminders — usage access + reminder path exists
- 🟡 Current Google Play policy compliance — overlay-based approach is policy-safe; blocking would need an Accessibility-service review before it ships
- 🟡 Never block necessary system/emergency controls — an emergency exit path exists (`FocusShieldActivity.kt:151`) and the Shield only overlays, but no explicit system-app allowlist was found
- 🟡 Long-press settings shortcut
- 🟡 Focus widget synchronization

_owner (5)_

- 🟡 Daily Focus target — stored goal + progress bar `PreferencesDataStore.kt:251`, `FocusScreen.kt:1116`; device pass pending
- 🟡 Focus history and heatmap — history rows + heatmap `FocusTimerEngine.kt:735`, `FocusScreen.kt:1526`; device pass pending
- 🟡 Accurate elapsed time after process death — recovery recomputes from timestamps; device test pending
- 💎 Actual app blocking — **complete within the platform**: the Shield covers the distracting app and offers only the way back (`FocusCapabilities.kt:96`, `FocusProtectionRuntime.kt:348`). What Android forbids a normal app — force-stopping another app's process — needs Accessibility or device-owner provisioning, and the Accessibility grant was removed on the owner's instruction. Nothing further is implementable without reversing that decision
- 🟡 Start/stop session without opening app — tile path exists; device test pending

## P6 — 15 open

_test (15)_

- 🟡 Evening review
- 🟡 Today/Tomorrow sorting
- 🟡 Convert to habit or task
- 🟡 Move to Journal
- 🟡 Inbox launcher widget — provider exists `docs/widget-audit.md:1`
- 🟡 Quick Settings shortcut
- 🟡 Exclude unsorted items from Execution Score — scoring inputs are explicit; unverified
- 🟡 WhatsApp text, browser URLs and notes import
- 🟡 Save to Inbox
- 🟡 Create task or Journal entry
- 🟡 Add/edit/delete period — `TimetableOccurrenceEditDialog.kt:1`
- 🟡 Classroom, teacher, recurring days and reminders
- 🟡 Delete timetable safely
- 🟡 Semester duration
- 💎 Multiple timetables

## P7 — 17 open

_test (15)_

- 🟡 Custom emojis, built-in icons and individual colours
- 🟡 HEX colour picker and icon background settings
- 💎 Custom gradients, exclusive icon packs and glow options
- 🟡 Persistent per-habit customization
- 🟡 App icon switching without losing shortcut functionality
- 🟡 Existing original E✓ variants: Obsidian, Crimson, Platinum, Champagne Gold
- 💎 Edition-matching icons
- 🟡 Persistent Compact/Comfortable/Spacious density — `LauncherWidgetContentDensity`, widget side wired
- 🟡 Category-based sounds
- 💎 Exclusive sound packs
- 🟡 Silent mode
- 🟡 Smart Quiet Hours — quiet-hours preferences exist
- 🟡 Weekday/weekend schedules
- 🟡 Single morning summary
- 🟡 Important reminder exceptions

_owner (2)_

- 🟡 Per-habit sounds and device tone selection
- 🟡 Sound preview and vibration patterns — **vibration patterns are real now**: a habit's channel carries a per-sound waveform via `NotificationChannel.setVibrationPattern` (`HabitSoundCatalog.kt:144`, applied at `HabitSoundCatalog.kt:210`), deterministic per sound token, alternating off/on, under 1.5 s, pinned by `P7VibrationPatternTest.kt:1`. Remaining: the *preview* — hearing the tone / feeling the pattern before saving — is a settings UI surface, and per-habit tone selection needs a device to confirm the channel is honoured

## P8 — 21 open

_test (19)_

- 🟡 Accurate waveform data
- 🟡 Encrypted local recordings
- 🟡 Mood and tags
- 🟡 Backup/restore of audio
- 💎 Audio trimming
- 🟡 Obsidian compatibility — UTF-8 vault layout; external-reader check pending
- 🟡 Custom destination folder — SAF picker
- 💎 Automatic daily export
- 🟡 Weekly/monthly export
- 💎 Custom templates
- 🟡 Optional journal inclusion
- 🟡 Protection against overwriting existing notes
- 🟡 Individual step timers
- 🟡 Automatic next step
- 🟡 Pause/Skip/Previous/Extend
- 💎 Voice announcements and ambient sounds — ambient half removed with the eliminated feature
- 🟡 Completion summary
- 🟡 Linked habit progress
- 🟡 State recovery after interruption

_owner (2)_

- 🟡 Recording, pause/resume and playback — recorder exists; device test pending
- 💎 Offline transcription where supported — **not supported by the Android platform for recorded audio.** `SpeechRecognizer` is microphone-only: it cannot transcribe an existing file, and it cannot share the microphone with the recorder capturing the entry. Delivering this needs an on-device speech model dependency (owner decision, `docs/OWNER-ACTIONS.md` §7.3); a fake “transcribing…” state would be worse than not shipping it

## P9 — 15 open

_test (15)_

- 🟡 Yesterday, weekly, monthly and yearly comparisons — comparison engine exists; yearly unverified
- 💎 Custom periods
- 🟡 Consistency improvement calculation
- 🟡 Focus time comparison
- 🟡 Historical performance data
- 🟡 Offline risk detection
- 🟡 Declining consistency — flag logic exists (`no open habits with enough history are flagged today` is a real empty state)
- 🟡 Increasing skips and missed schedules
- 🟡 Streak risk warnings
- 🟡 Recovery suggestions
- 💎 Advanced analysis
- 🟡 Resume existing routines
- 🟡 Fresh Start and Start Small actions
- 🟡 Preserve historical data
- 🟡 Respect widget activity

## P10 — 27 open

_test (27)_

- 🟡 Reading progress, reading depths and bookmarks
- 🟡 Continue Reading
- 🟡 Original insights and content accuracy audit
- 🟡 Public-domain/licensed content verification
- 🟡 Book-cover rights audit
- 🟡 Apply lessons as habits
- 🟡 Offline reading — books are bundled assets
- 💎 Premium library separation
- 🟡 365+ original quotes — quote catalogue exists
- 🟡 Automatic daily rotation
- 🟡 Favourites and sharing
- 🟡 Optional availability
- 🟡 Student, Developer and Fitness
- 🟡 Creator, Entrepreneur and Professional
- 🟡 Mindfulness and Self-improvement
- 🟡 Start from Scratch
- 🟡 Editable imports without duplicates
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

## P11 — 15 open

_impl (1)_

- ⬜ Appropriate in-app review request — no in-app review API in the tree

_test (14)_

- 🟡 Profile picture selection and persistence
- 🟡 Username
- 🟡 Featured discipline rank and membership status — `RanksAndRewardsScreen.kt:139`
- 🟡 Sign-out functionality and account deletion
- 🟡 Profile privacy controls
- 🟡 Onboarding completion/resume logic — flow exists `OnboardingInteractiveV2Pages.kt:293`; resume after kill unverified
- 🟡 Restore Backup
- 🟡 Starter habits and personalized goal selection
- 🟡 Distraction questionnaire
- 🟡 Optional permission setup
- 🟡 Personalized routine import
- 🟡 Premium discovery and Continue Free
- 🟡 Returning-user handling
- 🟡 Preserve user choices without overwriting restored data

## P12 — 12 open

_test (10)_

- 🟡 Secure token and sensitive-data storage
- 🟡 FileProvider, exported components and intent validation
- 🟡 Safe backup import size/content validation
- 🟡 Authentication and entitlement checks
- 🟡 No logging of tokens, passwords or private diary data
- 🟡 Dependency and permission audit
- 🟡 Error classification and recovery
- 🟡 No swallowed critical failures — `audit.py` section D reports 19 reviewed-benign sites, 0 unexplained
- 🟡 Accurate error messages without hardcoded user-facing strings — `audit.py` §B: 138 sites, now classified: **95 genuine copy** (LauncherWidgetModels 51, PremiumPlanCatalog 25, ProgramCompletionBadges 5, SmartNextActionEngine 4, ExecutingWidgets 2, SmartPasteParser 2, HomescreenWidgetsSettingsScreen 1, VsPastYouEngine 1, AchievementShareCardGenerator 1) and **43 proper names that must not be translated** (28 book titles `LibraryRightsRegistry.kt:27`, 9 rank emblems `DisciplineRankingEngine.kt:38`, 9 achievement titles `GuidedProgramCatalog.kt:79`). Smart Paste already moved (4 enums → `@StringRes`, 3 call sites, 21 strings ×4 locales, parity 1586/1586) — its chip labels were never counted by the heuristic, so the 138 number did not move
- 🟡 Accessibility-related functional checks — 370 content descriptions exist; TalkBack run pending

_owner (2)_

- 🟡 Secrets and credentials excluded from repository/APK — no signing material in the tree; OAuth ids are public by design
- 🟡 Account deletion and privacy policy behavior consistent

## P13 — 21 open

_impl (15)_

- ⬜ Current Play Billing library and target API requirements verified — dependency present, version vs current Play policy not verified here
- ⬜ Product IDs, subscriptions and base plans
- ⬜ Pending, purchased, cancelled, expired and refunded states
- ⬜ Purchase acknowledgement and reliable entitlement verification
- ⬜ Restore purchases
- ⬜ Real license-tester purchase verification
- ⬜ AdMob account/app readiness verification — no ad SDK in the tree
- ⬜ Test ad IDs in Dev builds
- ⬜ Consent and privacy requirements
- ⬜ Rewarded streak recovery only as previously approved
- ⬜ No intrusive ads or fake reward completion
- ⬜ Current Play Console policy compliance
- ⬜ APK/AAB release validation
- ⬜ Maintain agreed 50MB application-size ceiling
- ⬜ Device smoke tests and upgrade/migration tests — emulator needed for the migration suite

_test (4)_

- 🟡 Billing unavailable/offline handling
- 🟡 Production FULL_PRO_UNLOCK disabled — `InternalAccessPolicy.kt:1` debug-only
- 🟡 Premium users not shown unwanted ads — vacuous until ads exist
- 🟡 Signed production release only after required gates pass

_owner (2)_

- 🟡 Correct package name, versionCode and signing — `build.gradle.kts:14`, `:17`
- 🟡 No public APK promotion in place of the official Play Store release — nothing in the repo promotes an APK; this is a process statement, not code
