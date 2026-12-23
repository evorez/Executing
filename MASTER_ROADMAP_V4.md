# EXECUTING — MASTER ROADMAP V4
## Complete Repository Audit, Development Tracking & Production Readiness Plan

**Product:** EXECUTING | **Company:** EVOREZ LABS | **Package:** `in.evorez.executing`  
**Platform:** Native Android (Kotlin + Jetpack Compose, Room v9, Min SDK 26, Target SDK 35)  
**Branch:** `arena/bce92a81-executing` | **Updated:** Phase P2.1C (Google OAuth & Cloud Recovery Activation + Hardening)  
**Verified Baseline:** `d659b31` (`combined_verification` `494/494`, `0` Lint errors / `145` warnings; official unsigned release APK `10,539,177 bytes`; pending P2.1C CI & offline-signed APK run)  
**Protected Config:** `applicationId = in.evorez.executing` | `versionName = 1.0.0.3` | `versionCode = 19` | `minSdk = 26` | Max Universal APK: `50,000,000 bytes`

> **Companion Audit Documents:**  
> - `FEATURE_VERIFICATION_MATRIX.md` — Detailed 60-group verification ledger (source files, UI, persistence, backup, tests, runtime status, remaining work)  
> - `KNOWN_ISSUES.md` — Owner-reported runtime defects, root causes, security/privacy/data-loss risks, and configuration blockers  
> - `RELEASE_READINESS.md` — Launch gate dashboard, external owner dependencies, infrastructure notes, and pre/post-launch checklists

---

## Status Classification Key

| Tag | Meaning |
|---|---|
| `[x]` | **IMPLEMENTED** — Source, persistence, backup & unit tests verified; no known broken runtime defect |
| `[~]` | **PARTIALLY IMPLEMENTED** — Core scaffolding exists, but scope, UI, or backend verification is incomplete |
| `[!]` | **BROKEN / REGRESSION** — Code exists, but physical testing or audit confirms functional failure |
| `[?]` | **RUNTIME UNVERIFIED** — Implemented & unit-tested, awaiting physical Android device validation |
| `[ ]` | **PENDING** — Not yet implemented |
| `[-]` | **REMOVED BY OWNER** — Permanently removed; verified absent from codebase |
| `[D]` | **DEFERRED** — Intentionally gated until a later phase (e.g., Phase B11 UI overhaul) |
| `[B]` | **BLOCKED BY CONFIGURATION** — Code implemented, blocked on external owner credentials/setup |
| `[P]` | **PROPOSED PREMIUM** — Candidate feature or tier scoped for Premium monetization |

---

## Phase 0 — Project Preservation & CI/CD Hygiene

- [x] **Stable v1.0.0.2 preservation** — Preserved in Git history and `CHANGELOG.md`; offline signed/unsigned APK archive recommended (`P0`).
- [ ] **Signed APK backup (off-device)** — Owner must verify offline copy of signed v1.0.0.2 APK (`P0`).
- [ ] **Unsigned APK backup** — Supported via `.github/workflows/release-unsigned-offline.yml` (`P1`).
- [x] **Signing certificate verification & SHA-256 verification** — Automated via `apksigner verify` and `sha256sum` in `.github/workflows/android-build.yml` (`P0`).
- [x] **Git history backup & Recoverable development checkpoints** — Full branch history on `evorez/Executing` + local tar checkpoints (`/tmp/pre-p1-b10-2c-checkpoint.tar.gz`) (`P0`).
- [B] **Encrypted signing key backup & Official release signing** — Release workflow fails closed without `ANDROID_RELEASE_KEYSTORE_BASE64` secrets; owner stores encrypted keystore offline (`P0`).
- [ ] **Off-device backup & Personal application data backup** — Owner operational discipline (`P1`).
- [x] **Source restoration verification** — Verified clean checkouts in GitHub Actions (`combined_verification`) (`P1`).
- [x] **Separate QA application (`in.evorez.executing.qa`) & Independent QA storage** — Configured in `app/build.gradle.kts` `qaRelease` buildType (`P0`).
- [x] **Automated backup strategy, GitHub Actions artifact retention & storage management** — 7–14 day sanitized artifact retention; R8 mapping & credentials excluded (`P1`).

---

## Phase P1 — Core Application

### 01 — Tasks and Habits
- [x] Boolean, Numerical, Duration, and Avoidance habits (`HabitType`, `HomeScreen.kt`, `ExecutingRepository.kt`)
- [x] Daily, Selected weekdays, Weekly frequency, Monthly frequency, Custom intervals, Rest days (`HabitScheduleEngine.kt`)
- [x] Historical editing, One-time tasks, Recurring tasks (`TasksScreen.kt`, `HabitLogEntity`)
- [x] Quick logging, Swipe completion, Swipe skip, Undo and restore, Long press Edit/Delete (`QuickLogEngine.kt`, `ExecutingSwipeActionRow.kt`)
- [x] Categories, Reminders, Search, Sorting, Archive, Duplicate prevention (`ReminderScheduler.kt`, `Daos.kt`)
- [x] Automatic Top 3 Priorities, Due Today overflow, Overdue preservation, Midnight refresh (`TopPriorityEngine.kt`, `DayClosingEngine.kt`)

### 02 — Planner and Calendar
- [x] Weekly calendar, Monthly calendar, Daily timeline, Time blocks (`CalendarScreen.kt`)
- [x] Conflict detection, Rescheduling, Deadline management, Goal integration, Today shortcut (`OverlapDetector.kt`, `GoalsScreen.kt`)
- [?] Class timetable & Calendar notifications — Rebuilt as manual-only in `97a8ccc` / `c899612` (see `P1-B10.2C`); unit-tested & requires physical device verification (`TimetableImportScreen.kt`, `CalendarScreen.kt`, `ReminderScheduler.kt`)

### 03 — Goals
- [x] Goal creation, Milestones, Numeric targets, Progress visualization, Linked habits, Linked tasks, Goal deadlines, Focus integration (`GoalsScreen.kt`, `ExecutingRepository.kt`)

### 04 — Personal Trackers
- [x] Water, Sleep, Mood (5 emojis), Energy, Screen time, Custom trackers (`TrackersScreen.kt`, `PersonalGrowthSyncHelper.kt`)
- [x] Fractional measurements, Direct increments/decrements, Interactive sliders, Tracker history, Linked habit sync (`LinkedTrackerEngine.kt`, `QuickLogEngine.kt`)

### 05 — Guided Routines
- [x] Routine creation, Ordered steps, Individual timers, Automatic next step, Manual steps, Transition countdown (`GuidedRoutineEngine.kt`, `RoutinesScreen.kt`)
- [x] Pause/Resume, Skip/Previous, Extra duration, Completion summary, Linked habit credit + duplicate credit protection (`GuidedRoutineEngine.kt`)
- [?] Lockscreen controls, Background recovery, Reboot recovery (`GuidedRoutineForegroundService.kt`) — Verify across OEM battery managers in `P1-C`
- [!] Voice announcements & Ambient sound support — Shares Focus `AudioTrack` / media FGS reliability audit (`P1-B10.2D`)

### 06 — Daily Grid
- [x] Weekly & Monthly views, Interactive completion, Sticky headers, Scroll synchronization, Today shortcut, Density controls, Accessibility indicators (`DailyGridScreen.kt`, `ExecutingDensityTokens.kt`)

### 07 — Insights
- [x] Execution Score + custom score weights, Weekly/Monthly/Yearly stats (`StatsScreen.kt`, `ExecutionScoreCalculator.kt`)
- [x] Habit heatmaps, Discipline heatmap, Focus statistics, Streak analytics, Completion rate (`ExecutionStatsCalculator.kt`, `StreakCalculator.kt`)
- [x] You vs Past You, Yesterday comparison, Custom comparison periods (`VsPastYouEngine.kt`)
- [x] Habit risk detection, Recovery recommendations, Welcome Back system, Shareable reports (`AtRiskHabitEngine.kt`, `ComebackEngine.kt`, `ReportExporter.kt`)

---

## Phase P1-B10.2C — Current Corrections (Implemented & CI-Unit-Verified in `c899612`, `[?]` Pending Device QA)

### Manual Timetable (Owner-Mandated Simplification)
- [-] Camera option, Gallery option, Scanner UI, and Legacy OCR fallback removed (`TimetableImageProcessor.kt`, `TimetableOcrBridge.kt`, `platform/timetable/`, `timetable_tmp` deleted)
- [?] Subject name, Teacher name, Classroom, Start/End times, Weekday selection, Multiple periods (`TimetableImportScreen.kt`, `TimetableScheduleResolver.kt`)
- [?] Break and lunch slots (`TimetableSlotKind.BREAK`/`LUNCH` with automatic reminder suppression)
- [?] Subject colors (`TimetableSubjectPalette` rendered in builder & `CalendarScreen.kt`)
- [?] Semester dates, Weekly recurrence, Copy weekday schedules (`TimetableManualEditorEngine.duplicateDaySchedule`, `copyMondayToSelectedDays`)
- [?] Conflict detection, Class reminders, Multiple timetables, Batch editing (`replaceTimetableBatch`), and existing timetable data preservation (`Room v9` schema preserved)

### System Bar & Safe-Inset Corrections
- [?] Status bar overlap, Timetable overlap, Premium preview overlap (`ConfigureEdgeToEdgeDialogWindow`, `rememberSafeAreaInsets()`)
- [?] Display cutout handling (`LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` / `SHORT_EDGES` in `MainActivity.kt` & `ExecutingComponents.kt`)
- [?] Status bar icon contrast (`ExecutingSystemBarsEffect` with `targetWindow` for dialogs; `MainActivity.kt` `WindowInsetsControllerCompat`)
- [?] Keyboard insets, Navigation bar insets, Duplicate padding removal (`WindowInsets(0,0,0,0)` on `Scaffold`s + explicit `TopAppBar` `windowInsets` bypassing `EditionFloatingPillShell` `WindowInsetsCompat.CONSUMED`)
- [?] Gesture navigation, Three-button navigation, Landscape compatibility, All six editions (`Diary*`, `Library*`, `AccountCloudBackupScreen`, `ExecutingTimePickerDialog`, `FullScreenEditionPreview`, `GoogleSignInScreen`)

### Premium Page Minimal Restoration
- [?] Original E-check branding (`R.drawable.executing_logo`) & Compact heading (`"Choose your Executing plan"`)
- [?] Immediately visible pricing (`₹99`, `₹249`, `₹799`, `₹1,499` above the fold) with minimal golden accents (`PremiumPlansScreen.kt`)
- [?] Collapsible benefits, Collapsible comparison, Collapsible FAQ, Optional edition previews (`EditionPreviewCarousel` + `FullScreenEditionPreview`)
- [?] Continue Free, No unnecessary marketing paragraphs, No fake discounts, No fabricated trials, Safe purchase bottom CTA bar

---

## Phase P1-B10.2D — Focus System 2.0 (PRIORITY P0 — Owner-Reported Runtime Defects)

> **Owner Physical Device Test Findings:** (1) Zero working Focus ambient sounds; (2) Selective Instagram Reels blocking fails; (3) Selective YouTube Shorts blocking fails; (4) Full app blocking works; (5) Website-level blocking is missing.

### Focus Engine
- [x] Countdown, Stopwatch, Pomodoro, Custom duration, Custom profiles (Study, Deep Work, Gym, Sleep), Scheduled Focus, Daily Focus goals, History, Heatmap, Background recovery, Notification controls, Quick Settings Tile, Lockscreen controls, Habit/Task/Goal/Routine integration (`FocusScreen.kt`, `FocusTimerEngine.kt`, `FocusForegroundService.kt`, `FocusSessionCoordinator.kt`, `FocusTileService.kt`)

### Real Ambient Sound System (`[!]` P0 Defect)
- [!] Rain, Brown Noise, White Noise (currently broken `AudioTrack.MODE_STATIC` procedural noise)
- [ ] Thunderstorm, Forest, Ocean Waves, Fireplace, Coffee Shop, Night Crickets, Flowing River, Pink Noise, Soft Wind (7+ requested sounds missing or need real audio replacement)
- [!] Real audible playback, Instant preview, Independent volume, Seamless looping, Background playback (`FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK` missing), Audio focus handling, Bluetooth/Headphone compatibility, Pause & Resume, Battery efficiency, Original/licensed audio assets
- [ ] `[P]` Audio mixing (Premium candidate)

### Selective Short-Form Blocking (`[!]` P0 Defect)
- [!] Instagram Reels selective blocking (preserve IG messaging & normal posts) — Currently fails due to `depth <= 6` / `childCount <= 12` cap, Compose/Litho obfuscated IDs, and global negative-token short-circuit on off-screen tabs (`FocusAccessibilityGuardService.kt`)
- [!] YouTube Shorts selective blocking (preserve YT search & normal videos) — Same root cause
- [ ] Facebook Reels selective support where feasible
- [x] Independent full application blocking (verified working by owner)

### Website Blocking (`[ ]` P0 Missing)
- [ ] Consent-based Accessibility browser URL-bar domain matching (no VPN, no system DNS modification, no TLS interception)
- [ ] Supported browser compatibility matrix: Chrome, Brave, Firefox, Microsoft Edge
- [ ] Custom website blocklist, Domain & Subdomain matching, Website allowlist, Scheduled & Focus-session restrictions
- [ ] Explicit user disclosure & consent, Zero browsing history retention, Zero typed search/credential collection, Zero unrelated page-content inspection, Google Play Accessibility policy review

### App Protection
- [x] Full App Blocker (owner-verified)
- [~] Daily time limits, Daily opening limits, Intentional opening, Custom temporary allowance, Strict Mode, Emergency Exit, Cooldowns, Screen-time insights, Revoked-permission handling, Reminder-only fallback, Essential exclusions, Real-time limit verification (`FocusProtectionRuntime.kt`, `FocusUsageEngine.kt` — requires physical OEM verification in `P1-B10.2D` / `P1-C`)

---

## Phase P1-B10.3 — Fitness & Workout (Priority P2 — Planned)

- [ ] **Exercise Library:** Home, Gym, Bodyweight, Equipment & Muscle-group filtering, Instructions, Original illustrations, Custom exercises
- [ ] **Workout Builder:** Custom plans, Weekly splits (Push/Pull/Legs, Upper/Lower, Full Body, Beginner), Custom training/rest days, Exercise reordering
- [ ] **Live Workout:** Sets, Reps, Weight, Duration, Distance, Rest timer, Previous performance, PRs, Pause/Resume, Background recovery, Lockscreen controls, Summary
- [ ] **Fitness Insights:** Workout calendar, Volume, Strength progression, Bodyweight, Body measurements, History, Charts, Habit integration, Backup/restore, Advanced templates `[P]` _(zero fabricated medical/calorie claims)_

---

## Phase P1-B10.4 — Virtual Pets (Priority P2 — Optional Gamification)

- [ ] Four original pets, Individual selection & naming, Baby/Teen/Adult stages (12 distinct evolution designs), Individual natural environments
- [ ] Habit-based growth, Feeding, Interaction, Happiness system, Idle/Happy/Sleeping animations, Evolution celebrations, Pet collection, Lightweight rendering
- [ ] Optional Home widget, Complete disable toggle, `[P]` Premium cosmetic accessories, Backup & restoration _(No permanent death, no guilt punishment, no pay-to-win, no Boss Fight)_

---

## Phase P1-B10.5 — Profile & Cosmetics (Priority P2)

- [~] **Personal Profile:** Username, Editable photo, Google avatar sync, Featured rank, Lifetime stats exist per edition; **missing** unified Personal Profile hub with Personal bio, Achievement showcase, Execution journey timeline, Program badge showcase, Shareable profile card, Profile privacy controls
- [~] **Additional Cosmetics:** 10 launcher icon aliases + basic habit colors/emojis/sounds exist (`LauncherIconManager.kt`, `HabitSoundCatalog.kt`); **missing** Profile frames, Animated frames `[P]`, Custom backgrounds `[P]`, Exclusive rank effects, Exclusive icon packs, Habit gradients/glow, Premium celebration effects, Extra notification sound packs, Custom vibration patterns
- [~] **Execution Flex Cards:** Story (9:16 / WhatsApp Status), Square (1:1), Portrait (4:5), Rank artwork, Execution Score, Heatmap, Focus hours, Daily-to-lifetime reports, Privacy controls, High-res PNG (`ExecutionFlexCardGenerator.kt`); **missing** Custom backgrounds & Optional animated cards `[P]`

---

## Phase P1-B10.6 — Leaderboards (Priority P3 — Requires Backend)

- [ ] Global, Country, and Friends rankings; Weekly, Monthly, and Seasonal windows (`GlobalLeaderboardContract.kt` is currently a disabled stub)
- [ ] Genuine streak verification, Public profile privacy, Opt-in participation, Report & block, Competitive fairness, Server-side score validation, Anti-cheat protection
- _Constraint:_ Google Drive `appDataFolder` cannot serve as a leaderboard backend; requires dedicated backend (e.g., Supabase/Firebase/Cloud Run) and explicit owner approval before activating paid infrastructure.

---

## Existing Smart Productivity Audit

- [x] **Brain Dump Inbox:** Instant/multiline capture, Evening review, Quick capture, Task/Habit/Journal conversion, Widget, Quick Settings tile, Duplicate detection, Read Later, Privacy masking (`InboxScreen.kt`, `InboxEngine.kt`, `InboxTileService.kt`)
- [x] **Share to EXECUTING:** Android Share sheet text/links/notes -> Inbox, Task, Journal, Reading list (`ShareReceiverActivity.kt`)
- [x] **Personalization:** Individual habit emojis, Icon selection, HEX colors, Recents, Appearance previews, Launcher icons, Compact/Standard/Comfortable density (`AppearanceStudioScreen.kt`, `DensityAndIconStudioCards.kt`)
- [~] **Notifications:** Per-habit sounds, Custom ringtone, Preview, Silent, Vibration, Quiet Hours, Weekdays, Morning Summary, Exceptions, Privacy (`ReminderScheduler.kt`, `AlarmActivity.kt` — OEM alarm reliability unverified in `P1-C`)

---

## Digital Diary — Completeness Audit (P1-B10.2A & P1-B10.2B)

- [x] Personal notebook collection, 30 covers (8 standard + 22 designer) + custom photo covers, 12 paper patterns, 16+ paper materials (`DiaryModels.kt`, `DiaryLibraryScreen.kt`)
- [x] Handwriting fonts, Custom ink colors, Glow effects, Physical page turns, Continuous writing, Typography Studio, Autosave, Draft recovery, Undo/Redo, Markdown, Multiple entries (`DiaryEditorScreen.kt`)
- [?] Stickers & decorations, Photos, Sketching (Stylus pressure, Zoom/Pan), Voice recordings (`DiaryMediaStorage.kt`, `VoiceJournalRecorder.kt` — unit tested; physical device mic/RAM test pending)
- [x] Notebook authentication, Auto-relock, Screenshot protection, Journal calendar, Search, Memories, 16 templates, Reading Journal (`DiaryPrivacyGuard.kt`, `DiaryCalendarAndSearchScreen.kt`, `DiaryTemplateCatalog.kt`)
- [x] PDF, PNG, Markdown, Plain text export; Cloud backup, Room v9 migration, Attachment encryption, Legacy restoration (`DiaryPdfExportEngine.kt`, `SelectiveFieldProtector.kt`, `BackupManager.kt`)
- [ ] **Proposed Extras:** Audio trimming, Offline transcription (where supported), `[P]` Advanced stationery, `[P]` Premium handwriting tools

---

## Executing Library, Quotes, Personas & Programs Audit

- [x] 30 researched self-help books across 5 categories (`app/src/main/assets/library/books/*.json` — *Atomic Habits* verified present with original independent summary, 5+ page depth, lessons, exercises, critical perspective, 7-day plan, Apply Lesson, 30 original covers)
- [~] Realistic bookshelf, Physical page turning, Progress/History, Highlights, Bookmarks, Notes, Word selection, Dictionary integration, Reader themes/paper/glow, Knowledge Cards, Reading Journal (`BookReaderScreen.kt`, `KnowledgeCardSheet.kt` — verify dictionary intent & insets on device)
- [ ] **Commercial copyright & trademark rights review** across 30 named book titles prior to Play Store launch (`P4`)
- [x] **Daily Quotes:** 376 original quotes across 8 categories, Rotation, Favorites, Saved Quotes, Share, Copy, Hide (`DailyQuoteCatalog.kt`, `DailyQuoteEngine.kt`)
- [x] **Persona Packs:** Student, Developer, Fitness, Creator, Minimalist, Entrepreneur, Professional, Mindfulness, Self-Improvement, Build Your Own (`BuiltInTemplates.kt`)
- [x] **Guided Programs:** 10 catalog programs (30-day, 66-day, 21-day Digital Detox, 90-day Executor Challenge), Daily missions, Progressive difficulty, Recovery reviews, Program & Book challenge badges (`GuidedProgramCatalog.kt`, `ProgramCompletionBadges.kt`)

---

## Rewards & Gamification Audit

- [x] 8 discipline ranks + artwork (`DisciplineRankingEngine.kt`), 18 milestone rewards (`RewardsEngine.kt`), 7-day Initiate reward, Temporary Lumina & Edition passes, Auto theme restoration, Alternative cosmetics, Duplicate claim prevention
- [x] Streak Freeze, Manual/Auto recovery, Recovery challenges, Accountability commitments, Voluntary donation reminders, Variable rewards, Genuine XP protection (`StreakFreezeEngine.kt`, `CommitmentEngine.kt`, `VariableRewardEngine.kt`)
- [-] **Boss Fight permanently removed** (`P1b101aBossRemovalRegressionTest.kt` verified zero remnants)

---

## Phase P2.1C — Google Cloud Configuration & Automatic Cloud Recovery (P0)

- [x] **Client Code & Hardening Verified:** Google Credential Manager (`GoogleCredentialManagerClient.kt`), Google Login UI (`GoogleSignInScreen.kt` with Switch Account / Sign Out recovery options), Mandatory fresh-install auth & existing local user protection (`AuthStartupPolicy.kt`), Drive `appDataFolder` auto backup/restore/encryption/conflict guard/switch/isolation/deletion (`GoogleDriveAppDataClient.kt`, `CloudBackupCoordinator.kt`, `AccountCloudBackupScreen.kt`), Mode B `PASSWORD_ENCRYPTED` preservation across device restore (no silent downgrade), post-commit media orphan cleanup so DB/prefs/media rollbacks stay intact.
- [x] **APK Configuration Verified:** Official public Web OAuth Client ID (`584920958681-74m4o49vpe1n718cgs6vhjnt1qpjoluv.apps.googleusercontent.com`) configured in `app/src/main/res/values/google_auth.xml` (distinct from Android OAuth Client ID `584920958681-t7i94mf5r0f7i9ju88jotkqchjaa421j.apps.googleusercontent.com` bound to `in.evorez.executing` + release SHA-1 `70:C7:A9:26:CD:E8:63:F1:F2:6A:84:B8:F6:63:03:C9:C9:F9:BB:9D`; zero client secrets in repo).
- [?] **Device Verification Pending:** **REAL GOOGLE LOGIN NOT YET DEVICE VERIFIED** and **LIVE DRIVE BACKUP NOT YET DEVICE VERIFIED** — owner must sign the official unsigned release APK offline with the production release keystore and test Google Sign-In + live Drive `appDataFolder` backup/reinstall recovery on a physical Android phone.
- [B] **Play App Signing SHA-1:** Register Play App Signing SHA-1 in Google Cloud Console before Google Play Store distribution (`Phase P4`).

---

## Phase P2.2 — Security & Anti-Cheat

- [x] **Locally Achievable Protections:** Clock manipulation detection, Future completion prevention, Timezone abuse protection, Reboot handling, Reward verification & duplicate prevention, App Lock, Selective AES-GCM encryption, Backup corruption recovery (`SelectiveCryptoEngine.kt`, `AppLockManager.kt`, `PortableEncryptedBackupEngine.kt`)
- [ ] **Server-Dependent Protections:** Trusted server time, Server leaderboard validation, Backup-farming server validation, Play Integrity API assessment, Full account deletion audit

---

## Phase P2.3 & Phase P3 — Premium Protection & Monetization

- [x] **Pricing Catalog:** Launch pricing configured (`Monthly ₹99`, `Quarterly ₹249`, `Yearly ₹799`, `Lifetime ₹1,499`) + future schedule (`₹149/₹199`, `₹299`, `₹899`, `₹1,599`) (`PremiumPlanCatalog.kt`)
- [~] **Local Entitlements:** Free vs Premium matrix, Owner Preview as Free, No hardcoded Premium bypass, User content accessibility on expiry (`EntitlementEngine.kt`)
- [ ] **Server-Verified Entitlements:** Purchase verification, Offline grace period validation, Refund handling, Subscription expiry, Founder lifetime validation
- [ ] **Google Play Billing:** Subscriptions, Lifetime purchase, Restore purchases, Promo pricing, Subscription management, Cancellation & payment failure handling (`BillingClient` not yet integrated)
- [ ] **Rewarded Advertisements:** AdMob SDK, Optional rewarded ads, Ad-earned Streak Shield, Free recovery alternative, Frequency caps, Ad-free Premium, UMP consent, Test ad verification _(Zero forced banners; zero ads during Focus, Diary writing, or reading)_

---

## Phase B11 — Final UI/UX Owner Review (`[D]` DEFERRED — DO NOT START AUTOMATICALLY)

> **Owner Rule:** Must occur **only after** functional feature development completes and **before** production publication. Explicitly notify the owner before starting.

- [D] Full 6-edition visual audit (Classic, Vertex, Neon, Lumina, Mochi, Aura) across Home, Liquid Glass finger-following nav, typography/spacing, empty states, status/nav/IME bars, Premium, Settings, Tasks, Focus, Diary, Library, Workout, Pets, Profile, Leaderboards, Notifications, all Widgets, Onboarding, Small screens, Accessibility, Light/Dark/AMOLED, Owner sign-off & UI/UX freeze.

---

## Phase P1-C — Performance & Final Physical QA (`[ ]` Pending Near Launch)

- [ ] Startup, RAM, CPU & battery profiling; Background worker & Room database performance; Large-dataset & memory leak testing
- [ ] 60Hz / 90Hz / 120Hz jank correction; APK optimization (currently ~7.16 MB vs 50 MB max); Low-end Android & Accessibility testing
- [ ] Physical-device regression, Crash/ANR, Clean install, v1.0.0.2 upgrade, DB migrations, Legacy/Cloud recovery, Permission revocation, Target SDK compliance, Final Release Candidate

---

## Phase P4, P5, P6 — Play Store Preparation, Branding & Official Launch

- [ ] **Phase P4 (Play Console & Policy):** Console registration, ID/Device verification, Production signing & Play App Signing, Signed AAB, Privacy Policy / ToS / Account Deletion URLs, Data Safety form, Content rating, Target audience, Permissions / Accessibility Service video & disclosure / Foreground Service (`mediaPlayback` + `specialUse`) / Exact Alarm review, Google OAuth production verification, Advertising & Billing compliance, 30-book Copyright & 3rd-party License review, Merchant & Bank verification, Internal & Closed Testing, Production approval
- [ ] **Phase P5 (Branding & Marketing):** `evorez.in` landing & EXECUTING pages, Store icon, Feature graphic, Authentic screenshots, Promo video, ASO, Instagram Reels, Student outreach, Flex Card marketing, Support & feedback
- [ ] **Phase P6 (Official Launch):** Store submission, Approval, Public launch, 100 / 1,000 / 10,000 user milestones, First paying user, Retention analysis, Bug-fix & content updates

---

## 18-Point Final Audit Summary Report

1. **Complete Updated Markdown Checkbox Roadmap:** Provided above in `MASTER_ROADMAP_V4.md` (with detailed evidence table in `FEATURE_VERIFICATION_MATRIX.md`).
2. **Total Features Audited:** **60** feature groups in `FEATURE_VERIFICATION_MATRIX.md`.
3. **Implemented Features (`[x]`):** **25 / 60** (**41.7%**).
4. **Partially Implemented Features (`[~]`):** **8 / 60** (**13.3%**).
5. **Broken Features (`[!]`):** **2 / 60** (**3.3%**) — Focus Ambient Sound System (`KI-001`), Selective Instagram Reels & YouTube Shorts Blocking (`KI-002`).
6. **Missing / Pending Features (`[ ]`):** **13 / 60** (**21.7%**) — Website domain blocking, Fitness & Workout, Virtual Pets, Leaderboards, Diary extras, Server Anti-Cheat/Play Integrity, Server Entitlements, Play Billing, AdMob, P1-C Physical QA, P4 Play Store, P5 Marketing, P6 Launch. _(Plus `2` `[−]` Permanently Removed = **3.3%**, `1` `[D]` Deferred = **1.7%**)._
7. **Runtime-Unverified Features (`[?]`):** **8 / 60** (**13.3%**) — Manual Timetable, System Bar & Inset Fixes, Minimal Premium UI, Class Timetable/Calendar Notifications, Diary Media (Photos/Sketch/Voice), Minimal Pricing UI, plus P2.1C Google Sign-In (`F-046`) and Live Drive `appDataFolder` Backup/Recovery (`F-047`) *(APK config & CI verified; real device sign-in & live Drive sync awaiting physical phone verification with offline-signed release APK)*.
8. **Owner Configuration Dependencies (`[B]` = 1 / 60, 1.7% + P4):** Official release keystore/secrets (`F-003`); Play App Signing SHA-1 + OAuth verification (`P4`); Play Console registration, Merchant/Bank setup, Privacy Policy/ToS/Deletion URLs, and 30-book IP review.
9. **Server-Dependent Features:** Google Sign-In & Drive backup (`P2.1C`), Play Billing receipt & refund verification (`P2.3`), Play Integrity & trusted server time (`P2.2`), Leaderboards (`P1-B10.6`).
10. **Potential Paid Infrastructure Requirements:** Google Auth/Drive ($0 within user Drive quotas); Play Billing / Play Integrity verification backend (Cloud Run / Cloud Functions / Supabase — fits free/minimal tier at launch, scales with users); Leaderboard backend (PostgreSQL/Supabase/Firestore — **do not activate paid infrastructure without explicit owner approval**).
11. **Critical Data-Loss Risks:** Unconfigured OAuth blocking Drive cloud backup/restore on `qaRelease`/`release`; unbenchmarked large Diary media backups on low-RAM devices; irreversible loss of production keystore or R8 `mapping.txt` if not backed up off-device.
12. **Privacy & Security Risks:** Accessibility Service Play policy exposure when adding browser URL-bar domain blocking; client-only anti-cheat/entitlements until server verification is added; 30-book catalog commercial IP/trademark review requirement.
13. **Highest-Priority Defects:**
    1. `KI-001` (`P0`): Focus ambient sounds completely non-functional (`AudioTrack.MODE_STATIC` + missing `mediaPlayback` FGS + missing 7 of 12 sounds).
    2. `KI-002` (`P0`): Selective Instagram Reels & YouTube Shorts blocking fails (`depth <= 6` cap + global negative-token short-circuit).
    3. `KI-004` (`P0`): Website-level domain blocking missing.
    4. `KI-003` (`[?]` Resolved in config): Web OAuth Client ID (`584920958681-74m4o49vpe1n718cgs6vhjnt1qpjoluv.apps.googleusercontent.com`) configured in P2.1C; awaiting physical phone verification on offline-signed official release APK.
14. **Recommended Development Execution Order:**
    1. Owner signs the P2.1C Official Release APK offline and verifies Google Sign-In, Drive `appDataFolder` auto-backup/recovery, Manual Timetable, System Bars, and Minimal Premium on a physical phone.
    2. **Phase P1-B10.2D (Focus System 2.0)** — Fix ambient audio (12 real sounds), fix IG Reels / YT Shorts selective blocking, implement consent-based browser website blocking.
    3. **Phase P1-B10.3 -> P1-B10.4 -> P1-B10.5** — Fitness & Workout, Virtual Pets, Unified Profile & Cosmetics.
    5. **Phase P2.2 + P2.3 + P3** — Google Play Billing (`₹99/₹249/₹799/₹1,499`), server entitlement & Play Integrity verification, optional AdMob rewarded ads.
    6. **Phase P1-B10.6** (if approved for launch, else post-launch) — Leaderboards backend.
    7. **Phase B11** (only after explicit owner sign-off) — Final global UI/UX polish across all 6 editions.
    8. **Phase P1-C -> P4 -> P5 -> P6** — Physical QA, Play Console submission, marketing & public launch.
15. **Mandatory Launch Checklist:** Listed in `RELEASE_READINESS.md` §4 (Focus 2.0 fixes, OAuth config, Play Billing + server entitlements, Play Integrity, B11 UI freeze, P1-C device QA, P4 Play Console/legal/IP).
16. **Recommended Pre-Launch Checklist:** Listed in `RELEASE_READINESS.md` §4 (Workout module, Virtual Pets, Unified Profile/Cosmetics, optional AdMob, `evorez.in` & store assets).
17. **Optional Post-Launch Checklist:** Listed in `RELEASE_READINESS.md` §4 (Leaderboards backend, Diary audio trim/transcription extras, animated Flex Cards, ASO/growth).
18. **Exact Next Recommended Phase:** **Owner physical-device verification of P2.1C signed release APK**, followed by **Phase P1-B10.2D — Focus System 2.0** (do not start automatically without owner confirmation).
