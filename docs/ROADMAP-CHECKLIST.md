# Executing — Roadmap Checklist (text form)

Generated from `docs/ROADMAP-V4.1-AUDIT.md` by `scripts/roadmap_checkboxes.py`.
Titles only — the evidence (`path:line`) lives in the master roadmap.

**383 items** — [x] done **94** · [ ] pending **270** (🟡 217 · 🔧 4 · ⬜ 29 · 💎 20) · [-] eliminated **19**

P3 (UI/UX redesign) and P13 (monetization) are excluded from the current completion mandate; the OCR / timetable-scanning family is eliminated outright.

---

## 🟢 P0 — Foundation

### 0.1 Core Application
- [x] Tasks & habits: creation, editing, deletion, archives, schedules and history
- [x] Calendar & planner
- [ ] Goals & milestones _(wired, needs a device pass)_
- [x] Routines
- [x] Journal & notebooks
- [x] Personal trackers
- [x] Focus timer
- [ ] Insights & statistics _(wired, needs a device pass)_
- [x] Execution Score calculation
- [x] Discipline ranks and progression
- [ ] Swipe Complete/Skip _(wired, needs a device pass)_
- [x] One-tap completion
- [x] Quick logging
- [x] App lock and biometric fallback
- [x] Notifications
- [ ] Existing 29 widget types _(known defect)_
- [ ] Discipline Heatmap Widget #30 _(wired, needs a device pass)_

### 0.2 Release Infrastructure
- [ ] Stable APK preservation _(known defect)_
- [x] Signed APK workflow
- [x] Private release repository
- [x] GitHub Actions build pipeline
- [x] Signing certificate verification
- [x] SHA-256 checksums
- [x] Complete Git history backup
- [x] Encrypted signing-key backup
- [x] Off-device source backup
- [x] Source restoration test
- [ ] Separate Dev application _(wired, needs a device pass)_

### 0.3 Google Integration
- [ ] Google Cloud project and OAuth production configuration _(wired, needs a device pass)_
- [x] Google Sign-In
- [x] External user access
- [x] Correct email/profile permissions
- [x] Minimum required Drive AppData permissions
- [x] Domain verification
- [x] Privacy Policy and Terms hosting on evorez.in
- [x] Manual Google Drive backup
- [x] Encrypted backup and restore

## 🔴 P1 — Data Safety & Stability

### 1.1 Account Management (V4.1 — mandatory)
- [x] Mandatory Google login on first use
- [x] Exactly one active account
- [x] Sign Out returns to mandatory login
- [ ] Access existing account data offline after initial authentication _(wired, needs a device pass)_
- [ ] Persist independently isolated account storage across sequential logins _(wired, needs a device pass)_
- [ ] Preserve previous account data after sign-out _(wired, needs a device pass)_
- [x] Protect legacy local data during migration
- [ ] Handle cancelled/failed sign-in safely _(wired, needs a device pass)_
- [ ] Expired authorization handling _(wired, needs a device pass)_
- [x] Cross-account leakage tests
- [ ] Widget, cache, attachment and background-worker isolation _(wired, needs a device pass)_
- [ ] Stop stale background jobs and timers on sign-out _(wired, needs a device pass)_
- [ ] No unintended account-data deletion _(wired, needs a device pass)_
- [-] Guest Mode _(eliminated)_
- [-] Guest-to-account migration as a new feature _(eliminated)_
- [-] Account switcher _(eliminated)_

### 1.2 Automatic Cloud Backup
- [ ] Automatic backup toggle _(wired, needs a device pass)_
- [ ] Daily scheduled backup _(wired, needs a device pass)_
- [ ] Backup after meaningful changes _(wired, needs a device pass)_
- [ ] Wi-Fi-only option _(wired, needs a device pass)_
- [x] Latest three valid snapshots
- [ ] Voice recording, diary photo, notebook cover and sketch inclusion _(wired, needs a device pass)_
- [x] Device reboot recovery
- [ ] Duplicate upload prevention _(wired, needs a device pass)_
- [ ] Interrupted upload recovery _(wired, needs a device pass)_
- [ ] Retry and exponential backoff _(wired, needs a device pass)_
- [ ] Offline pending backup _(wired, needs a device pass)_
- [ ] Storage-full and expired-token handling _(wired, needs a device pass)_
- [ ] Accurate timestamps and backup status _(wired, needs a device pass)_
- [ ] Snapshot retention verification _(wired, needs a device pass)_
- [x] Background battery optimization
- [ ] Verify correct Drive account before upload, including refreshed tokens _(wired, needs a device pass)_
- [x] Never report SYNCED unless upload actually succeeds
- [x] Never prune the last valid backup before verifying its replacement
- [ ] Automatic backup device/runtime testing _(wired, needs a device pass)_

### 1.3 Backup & Restore Safety
- [x] Password-protected backup and encrypted restore
- [x] Password-free backup option and Password Freedom verification
- [ ] Weak password warning _(wired, needs a device pass)_
- [ ] Local/cloud conflict detection _(wired, needs a device pass)_
- [x] Existing backup compatibility
- [x] Corrupted backup rejection
- [x] CSV export
- [x] Restore preview functionality
- [x] Destructive-operation confirmation
- [ ] Atomic transaction and rollback on failure _(wired, needs a device pass)_
- [ ] Attachment restoration parity _(wired, needs a device pass)_
- [ ] Duplicate record prevention _(wired, needs a device pass)_
- [ ] Restore cannot activate Premium or expose another account's data _(wired, needs a device pass)_

### 1.4 Development Environment
- [x] Independent Dev package ID and storage
- [ ] Stable and Dev simultaneous installation _(wired, needs a device pass)_
- [ ] Separate OAuth configuration _(wired, needs a device pass)_
- [ ] Automatic development checkpoints _(wired, needs a device pass)_
- [ ] Real Room migration tests across supported versions _(wired, needs a device pass)_
- [ ] Stable release preservation _(known defect)_
- [x] No destructive database fallback

## 🟠 P2 — Free & Premium Separation

### 2.1 Membership
- [ ] Free access by default, including owner _(wired, needs a device pass)_
- [ ] No production Premium bypass _(wired, needs a device pass)_
- [x] Centralized entitlement manager
- [ ] Locked Premium features and non-activating previews _(wired, needs a device pass)_
- [ ] Purchase-based unlocking and expiration handling _(wired, needs a device pass)_
- [ ] Safe fallback when Premium expires _(wired, needs a device pass)_
- [x] Restore cannot grant Premium
- [ ] Offline entitlement handling _(wired, needs a device pass)_
- [x] Audit every Free/Premium gate
- [ ] Internal full-Pro testing isolated from production builds _(wired, needs a device pass)_

### 2.2 Proposed Free Features
- [ ] Essential habits, tasks, calendar, goals and routines _(wired, needs a device pass)_
- [ ] Basic Focus, Journal, trackers and insights _(wired, needs a device pass)_
- [x] Google Sign-In and Drive Backup
- [x] Encrypted backup, app lock and data export
- [x] Essential widgets and personalization
- [x] Discipline ranks and privacy controls

### 2.3 Proposed Premium Features 💎
- [ ] Exclusive editions and advanced customization _(premium-gated)_
- [ ] Exclusive icon packs _(premium-gated)_
- [ ] Advanced widgets, reports and insights _(premium-gated)_
- [ ] Distraction Shield and advanced Focus profiles _(premium-gated)_
- [ ] Ambient sounds and notification customization _(premium-gated)_
- [ ] Advanced diary functionality _(premium-gated)_
- [ ] Multiple timetables _(premium-gated)_
- [ ] Full Execution Library and exclusive guided programs _(premium-gated)_

## ⚙️ P3 — Functional Corrections & Performance (UI excluded)

### 3.1 Runtime Performance
- [ ] Startup performance and non-blocking background loading _(wired, needs a device pass)_
- [ ] Eliminate blank screens and stuck loading states _(not implemented)_
- [ ] Accurate operation progress and error status _(wired, needs a device pass)_
- [ ] Reduce unnecessary recompositions _(wired, needs a device pass)_
- [ ] Optimize glass/blur rendering and GPU overdraw _(not implemented)_
- [ ] Fix random stutters and transition flicker _(known defect)_
- [ ] Adaptive graphics quality, Lite Mode and Reduced Motion _(wired, needs a device pass)_
- [ ] 60/90/120Hz frame performance testing _(not implemented)_
- [ ] Battery-efficient idle state _(wired, needs a device pass)_
- [ ] Memory-leak and ANR checks _(not implemented)_

### 3.2 Tasks & Calendar Logic
- [x] Default standalone task: Once
- [ ] Date/time, priority, category, recurrence and duration persistence _(wired, needs a device pass)_
- [ ] Custom duration input and reminder scheduling _(wired, needs a device pass)_
- [ ] Notes and Smart Paste preservation _(wired, needs a device pass)_
- [ ] Edit/delete/complete/skip/restore/undo actions _(wired, needs a device pass)_
- [ ] Timeline opens at selected date _(wired, needs a device pass)_
- [ ] Rescheduling, recurring instances, midnight and timezone handling _(wired, needs a device pass)_
- [ ] Functional parity across design editions _(wired, needs a device pass)_

### 3.3 Automatic Top Priorities
- [ ] Automatic single-day task prioritization _(wired, needs a device pass)_
- [ ] Preserve manual priorities _(wired, needs a device pass)_
- [ ] Maximum Top 3 _(wired, needs a device pass)_
- [ ] Overflow into Due Today _(wired, needs a device pass)_
- [ ] Scheduled date/rescheduling synchronization _(wired, needs a device pass)_
- [ ] Midnight refresh and overdue preservation _(wired, needs a device pass)_
- [ ] Widget synchronization _(wired, needs a device pass)_
- [ ] Accurate priority count _(wired, needs a device pass)_

### 3.4 Trackers
- [ ] Direct increment/decrement _(wired, needs a device pass)_
- [ ] Inline value editing and fractional measurements _(wired, needs a device pass)_
- [ ] Mood selection and explicit manual input _(wired, needs a device pass)_
- [ ] Linked-habit synchronization _(wired, needs a device pass)_

### 3.5 Diary & Notebook
- [x] Fix typing flicker, blinking and stutter
- [x] Preserve cursor/selection during autosave
- [ ] Prevent concurrent editor refresh and duplicate notebook creation _(wired, needs a device pass)_
- [ ] Font/formatting persistence _(wired, needs a device pass)_
- [x] Mood, weather, tags, writing goals and word count
- [ ] Preserve photos, sketches and attachments _(wired, needs a device pass)_
- [x] Reliable autosave and recovery
- [ ] Data consistency during rapid typing, rotation and process death _(wired, needs a device pass)_

### 3.6 Dashboard Customization
- [ ] Drag/reorder, resize and hide/show supported cards _(wired, needs a device pass)_
- [ ] Save and restore custom layouts _(wired, needs a device pass)_
- [ ] Reset dashboard and preserve per-edition preferences _(wired, needs a device pass)_
- [ ] Accurate progress and statistics _(wired, needs a device pass)_

### 3.7 Application Consistency
- [x] Preserve appearance preferences without redesign
- [ ] Premium locking actually enforced _(wired, needs a device pass)_
- [x] Third-party licence records
- [ ] Accurate permissions and privacy disclosures _(wired, needs a device pass)_
- [x] Functional Privacy Policy and Terms links
- [ ] Remove outdated functional claims _(wired, needs a device pass)_

## 📱 P4 — Widgets

### 4.1 Existing Widgets
- [x] Audit all 29 types and configuration behavior
- [ ] Interactive task/habit completion _(wired, needs a device pass)_
- [ ] Numerical increments _(wired, needs a device pass)_
- [ ] Interactive priorities _(wired, needs a device pass)_
- [x] Resize support
- [x] Privacy states
- [x] Automatic refresh
- [x] Account isolation
- [x] Battery optimization
- [ ] Data synchronization with app _(wired, needs a device pass)_

### 4.2 Discipline Heatmap #30
- [ ] GitHub-style contribution data _(wired, needs a device pass)_
- [ ] Accurate seven-day rows and intensity calculations _(wired, needs a device pass)_
- [ ] 12/26/52-week ranges _(wired, needs a device pass)_
- [ ] Individual habit and overall activity heatmaps _(wired, needs a device pass)_
- [ ] Insights integration _(wired, needs a device pass)_
- [ ] Configurable widget settings and background/accent preferences _(wired, needs a device pass)_
- [ ] Correct date alignment, timezone and refresh behavior _(wired, needs a device pass)_

## 🎯 P5 — Universal Focus System

### 5.1 Focus Engine
- [x] Countdown, Stopwatch and Pomodoro
- [ ] Daily Focus target _(wired, needs a device pass)_
- [x] Deep Work, Study, Gym and Sleep profiles
- [x] Scheduled Focus and custom durations
- [ ] Focus history and heatmap _(wired, needs a device pass)_
- [x] Background session recovery
- [ ] Accurate elapsed time after process death _(wired, needs a device pass)_
- [-] Ambient sounds 💎 _(eliminated)_

### 5.2 Distraction Shield
- [ ] Actual app blocking 💎 _(not implemented)_
- [ ] Website blocking where supported 💎 _(not implemented)_
- [ ] Reels/Shorts blocking where supported 💎 _(not implemented)_
- [ ] Custom allowlist _(wired, needs a device pass)_
- [ ] App opening limits _(not implemented)_
- [ ] Intentional opening confirmation _(not implemented)_
- [ ] Strict Mode with safe emergency exit _(not implemented)_
- [ ] Screen-time reminders _(wired, needs a device pass)_
- [x] Permission audit and explicit user consent
- [ ] Current Google Play policy compliance _(wired, needs a device pass)_
- [ ] Never block necessary system/emergency controls _(wired, needs a device pass)_

### 5.3 Android Integration
- [x] Quick Settings Focus Tile 💎
- [ ] Start/stop session without opening app _(wired, needs a device pass)_
- [ ] Long-press settings shortcut _(wired, needs a device pass)_
- [ ] Lockscreen and notification controls _(not implemented)_
- [ ] Focus widget synchronization _(wired, needs a device pass)_

## 🧠 P6 — Smart Productivity

### 6.1 Brain Dump Inbox
- [x] Quick Capture and multiline text capture
- [x] No mandatory date/category
- [ ] Evening review _(wired, needs a device pass)_
- [ ] Today/Tomorrow sorting _(wired, needs a device pass)_
- [ ] Convert to habit or task _(wired, needs a device pass)_
- [ ] Move to Journal _(wired, needs a device pass)_
- [ ] Inbox launcher widget _(wired, needs a device pass)_
- [ ] Quick Settings shortcut _(wired, needs a device pass)_
- [ ] Exclude unsorted items from Execution Score _(wired, needs a device pass)_

### 6.2 Share to Executing
- [x] Native Android Share integration
- [ ] WhatsApp text, browser URLs and notes import _(wired, needs a device pass)_
- [ ] Save to Inbox _(wired, needs a device pass)_
- [ ] Create task or Journal entry _(wired, needs a device pass)_
- [x] Reading list
- [x] Duplicate detection

### 6.3 Timetable
- [x] Manual timetable and weekly schedule
- [ ] Add/edit/delete period _(wired, needs a device pass)_
- [ ] Classroom, teacher, recurring days and reminders _(wired, needs a device pass)_
- [ ] Delete timetable safely _(wired, needs a device pass)_
- [-] Camera and Gallery import _(eliminated)_
- [-] Offline OCR _(eliminated)_
- [-] English & Hindi recognition where supported _(eliminated)_
- [x] Subject, classroom and time-slot extraction
- [ ] Semester duration _(wired, needs a device pass)_
- [-] Editable scan results _(eliminated)_
- [x] Timetable conflict detection
- [ ] Multiple timetables _(premium-gated)_

## 🎭 P7 — Personalization Functionality

### 7.1 Per-Habit Identity
- [ ] Custom emojis, built-in icons and individual colours _(wired, needs a device pass)_
- [ ] HEX colour picker and icon background settings _(wired, needs a device pass)_
- [ ] Custom gradients, exclusive icon packs and glow options _(premium-gated)_
- [ ] Persistent per-habit customization _(wired, needs a device pass)_

### 7.2 Launcher & Density
- [ ] App icon switching without losing shortcut functionality _(wired, needs a device pass)_
- [ ] Existing original E✓ variants: Obsidian, Crimson, Platinum, Champagne Gold _(wired, needs a device pass)_
- [ ] Edition-matching icons _(premium-gated)_
- [ ] Persistent Compact/Comfortable/Spacious density _(wired, needs a device pass)_

### 7.3 Notifications
- [ ] Per-habit sounds and device tone selection _(wired, needs a device pass)_
- [ ] Sound preview and vibration patterns _(wired, needs a device pass)_
- [ ] Category-based sounds _(wired, needs a device pass)_
- [ ] Exclusive sound packs _(premium-gated)_
- [ ] Silent mode _(wired, needs a device pass)_
- [ ] Smart Quiet Hours _(wired, needs a device pass)_
- [ ] Weekday/weekend schedules _(wired, needs a device pass)_
- [ ] Single morning summary _(wired, needs a device pass)_
- [ ] Important reminder exceptions _(wired, needs a device pass)_
- [x] Reboot, timezone and permission-denial recovery

## 📖 P8 — Journal & Routines

### 8.1 Voice Journal
- [ ] Recording, pause/resume and playback _(wired, needs a device pass)_
- [ ] Accurate waveform data _(wired, needs a device pass)_
- [ ] Encrypted local recordings _(wired, needs a device pass)_
- [ ] Mood and tags _(wired, needs a device pass)_
- [ ] Backup/restore of audio _(wired, needs a device pass)_
- [ ] Offline transcription where supported _(not implemented)_
- [ ] Audio trimming _(premium-gated)_

### 8.2 Markdown Export
- [x] Markdown export
- [ ] Obsidian compatibility _(wired, needs a device pass)_
- [ ] Custom destination folder _(wired, needs a device pass)_
- [ ] Automatic daily export _(premium-gated)_
- [ ] Weekly/monthly export _(wired, needs a device pass)_
- [ ] Custom templates _(premium-gated)_
- [x] YAML frontmatter
- [ ] Optional journal inclusion _(wired, needs a device pass)_
- [ ] Protection against overwriting existing notes _(wired, needs a device pass)_

### 8.3 Guided Routine Mode
- [x] Step-by-step routine execution
- [ ] Individual step timers _(wired, needs a device pass)_
- [ ] Automatic next step _(wired, needs a device pass)_
- [ ] Pause/Skip/Previous/Extend _(wired, needs a device pass)_
- [ ] Voice announcements and ambient sounds _(premium-gated)_
- [ ] Lockscreen controls _(not implemented)_
- [ ] Completion summary _(wired, needs a device pass)_
- [ ] Linked habit progress _(wired, needs a device pass)_
- [ ] State recovery after interruption _(wired, needs a device pass)_

## 📊 P9 — Intelligent Insights

### 9.1 You vs Past You
- [ ] Yesterday, weekly, monthly and yearly comparisons _(wired, needs a device pass)_
- [ ] Custom periods _(premium-gated)_
- [ ] Consistency improvement calculation _(wired, needs a device pass)_
- [ ] Focus time comparison _(wired, needs a device pass)_
- [ ] Historical performance data _(wired, needs a device pass)_
- [x] Handle missing data without inventing values

### 9.2 Habit Risk Radar
- [ ] Offline risk detection _(wired, needs a device pass)_
- [ ] Declining consistency _(wired, needs a device pass)_
- [ ] Increasing skips and missed schedules _(wired, needs a device pass)_
- [ ] Streak risk warnings _(wired, needs a device pass)_
- [ ] Recovery suggestions _(wired, needs a device pass)_
- [ ] Advanced analysis _(premium-gated)_

### 9.3 Welcome Back
- [x] Seven-day inactivity detection
- [ ] Resume existing routines _(wired, needs a device pass)_
- [ ] Fresh Start and Start Small actions _(wired, needs a device pass)_
- [ ] Preserve historical data _(wired, needs a device pass)_
- [ ] Respect widget activity _(wired, needs a device pass)_

## 📚 P10 — Learning & Programs

### 10.1 Execution Library
- [x] Library and book details
- [ ] Reading progress, reading depths and bookmarks _(wired, needs a device pass)_
- [ ] Continue Reading _(wired, needs a device pass)_
- [ ] Original insights and content accuracy audit _(wired, needs a device pass)_
- [ ] Public-domain/licensed content verification _(wired, needs a device pass)_
- [ ] Book-cover rights audit _(wired, needs a device pass)_
- [ ] Apply lessons as habits _(wired, needs a device pass)_
- [ ] Offline reading _(wired, needs a device pass)_
- [ ] Premium library separation _(premium-gated)_

### 10.2 Daily Quotes
- [ ] 365+ original quotes _(wired, needs a device pass)_
- [ ] Automatic daily rotation _(wired, needs a device pass)_
- [ ] Favourites and sharing _(wired, needs a device pass)_
- [ ] Optional availability _(wired, needs a device pass)_

### 10.3 Persona Starter Packs
- [ ] Student, Developer and Fitness _(wired, needs a device pass)_
- [ ] Creator, Entrepreneur and Professional _(wired, needs a device pass)_
- [ ] Mindfulness and Self-improvement _(wired, needs a device pass)_
- [ ] Start from Scratch _(wired, needs a device pass)_
- [ ] Editable imports without duplicates _(wired, needs a device pass)_

### 10.4 Guided Programs
- [ ] Fit Start _(wired, needs a device pass)_
- [ ] Study Reset _(wired, needs a device pass)_
- [ ] Digital Detox _(wired, needs a device pass)_
- [ ] Deep Focus _(wired, needs a device pass)_
- [ ] Morning Mastery _(wired, needs a device pass)_
- [ ] Developer Discipline _(wired, needs a device pass)_
- [ ] Executor Challenge _(wired, needs a device pass)_
- [ ] Daily missions, progressive difficulty and check-ins _(wired, needs a device pass)_
- [ ] Missed-day recovery _(wired, needs a device pass)_
- [ ] Additional Premium programs _(premium-gated)_

## 👤 P11 — Profile & Onboarding

### 11.1 Profile
- [x] Google login
- [ ] Profile picture selection and persistence _(wired, needs a device pass)_
- [ ] Username _(wired, needs a device pass)_
- [ ] Featured discipline rank and membership status _(wired, needs a device pass)_
- [ ] Sign-out functionality and account deletion _(wired, needs a device pass)_
- [ ] Profile privacy controls _(wired, needs a device pass)_
- [-] Guest mode or account switching _(eliminated)_

### 11.2 Onboarding
- [ ] Onboarding completion/resume logic _(wired, needs a device pass)_
- [ ] Restore Backup _(wired, needs a device pass)_
- [ ] Starter habits and personalized goal selection _(wired, needs a device pass)_
- [ ] Distraction questionnaire _(wired, needs a device pass)_
- [ ] Optional permission setup _(wired, needs a device pass)_
- [ ] Personalized routine import _(wired, needs a device pass)_
- [ ] Premium discovery and Continue Free _(wired, needs a device pass)_
- [ ] Returning-user handling _(wired, needs a device pass)_
- [ ] Appropriate in-app review request _(not implemented)_
- [ ] Preserve user choices without overwriting restored data _(wired, needs a device pass)_

## 🛡️ P12 — Security, Privacy & Reliability
- [ ] Secrets and credentials excluded from repository/APK _(wired, needs a device pass)_
- [ ] Secure token and sensitive-data storage _(wired, needs a device pass)_
- [ ] Account deletion and privacy policy behavior consistent _(wired, needs a device pass)_
- [ ] FileProvider, exported components and intent validation _(wired, needs a device pass)_
- [ ] Safe backup import size/content validation _(wired, needs a device pass)_
- [ ] Authentication and entitlement checks _(wired, needs a device pass)_
- [ ] No logging of tokens, passwords or private diary data _(wired, needs a device pass)_
- [ ] Dependency and permission audit _(wired, needs a device pass)_
- [ ] Error classification and recovery _(wired, needs a device pass)_
- [ ] No swallowed critical failures _(wired, needs a device pass)_
- [x] Database race-condition and concurrency tests
- [x] Hindi/Urdu/Russian translation completeness and placeholder parity
- [ ] Accurate error messages without hardcoded user-facing strings _(wired, needs a device pass)_
- [ ] Accessibility-related functional checks _(wired, needs a device pass)_

## 💰 P13 — Monetization & Google Play Readiness

### 13.1 Billing
- [ ] Current Play Billing library and target API requirements verified _(not implemented)_
- [ ] Product IDs, subscriptions and base plans _(not implemented)_
- [ ] Pending, purchased, cancelled, expired and refunded states _(not implemented)_
- [ ] Purchase acknowledgement and reliable entitlement verification _(not implemented)_
- [ ] Restore purchases _(not implemented)_
- [ ] Billing unavailable/offline handling _(wired, needs a device pass)_
- [ ] Real license-tester purchase verification _(not implemented)_
- [ ] Production FULL_PRO_UNLOCK disabled _(wired, needs a device pass)_

### 13.2 Ads
- [ ] AdMob account/app readiness verification _(not implemented)_
- [ ] Test ad IDs in Dev builds _(not implemented)_
- [ ] Consent and privacy requirements _(not implemented)_
- [ ] Rewarded streak recovery only as previously approved _(not implemented)_
- [ ] No intrusive ads or fake reward completion _(not implemented)_
- [ ] Premium users not shown unwanted ads _(wired, needs a device pass)_

### 13.3 Release Readiness
- [ ] Current Play Console policy compliance _(not implemented)_
- [ ] Correct package name, versionCode and signing _(wired, needs a device pass)_
- [ ] APK/AAB release validation _(not implemented)_
- [ ] Maintain agreed 50MB application-size ceiling _(not implemented)_
- [x] CI compile, lint, debug/release unit tests and security checks
- [ ] Device smoke tests and upgrade/migration tests _(not implemented)_
- [ ] Signed production release only after required gates pass _(wired, needs a device pass)_
- [ ] No public APK promotion in place of the official Play Store release _(wired, needs a device pass)_

## ❌ Eliminated Features
- [-] Separate gamification section _(eliminated)_
- [-] Discipline Rewards _(eliminated)_
- [-] Weekly Boss Battles _(eliminated)_
- [-] Surprise Rewards _(eliminated)_
- [-] Leaderboards _(eliminated)_
- [-] Pets _(eliminated)_
- [-] Profile Flex Cards _(eliminated)_
- [-] Rank Pass _(eliminated)_
- [-] Guest Mode _(eliminated)_
- [-] Account Switcher _(eliminated)_

## Additional Findings & Recommended Updates

## Verification actually run for this file
