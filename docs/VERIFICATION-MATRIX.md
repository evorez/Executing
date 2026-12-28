# Verification Matrix (generated)

Generated from `docs/ROADMAP-V4.1-AUDIT.md` by `scripts/verification_matrix.py`.
Every pending row is assigned exactly one way it can be proven, in this precedence:
owner/external → physical device → emulator → Robolectric → JVM unit.

**270 pending items classified**

| Bucket | Items | Share |
|---|---|---|
| JVM unit | 6 | 2% |
| Robolectric | 166 | 61% |
| Emulator instrumentation | 47 | 17% |
| Physical device only | 31 | 11% |
| Owner / external service | 20 | 7% |

## Per phase

| Phase | JVM unit | Robolectric | Emulator | Physical device | Owner / external | Total |
|---|---|---|---|---|---|---|
| P0 | 0 | 2 | 4 | 1 | 1 | 8 |
| P1 | 2 | 19 | 6 | 2 | 4 | 33 |
| P2 | 0 | 15 | 1 | 1 | 0 | 17 |
| P3 | 4 | 15 | 10 | 11 | 0 | 40 |
| P4 | 0 | 3 | 8 | 0 | 0 | 11 |
| P5 | 0 | 6 | 6 | 4 | 1 | 17 |
| P6 | 0 | 13 | 2 | 0 | 0 | 15 |
| P7 | 0 | 11 | 2 | 4 | 0 | 17 |
| P8 | 0 | 15 | 0 | 7 | 0 | 22 |
| P9 | 0 | 13 | 1 | 1 | 0 | 15 |
| P10 | 0 | 23 | 1 | 0 | 3 | 27 |
| P11 | 0 | 11 | 4 | 0 | 0 | 15 |
| P12 | 0 | 9 | 1 | 0 | 2 | 12 |
| P13 | 0 | 11 | 1 | 0 | 9 | 21 |

## Reconciliation: “217 verification items” vs “206-item device list”

Those two numbers measure different axes and neither was a device count:

- **217** is the number of rows marked 🟡 (“code exists, needs confirmation”) across *all* kinds —
  implementation, verification and owner rows together.
- **206** is the number of rows of kind *test* (the roadmap's `_test_` sections) in any mark, which
  includes ⬜ not-implemented and 💎 premium rows that are not verification at all.
- The device-only subset is **31** rows, and the owner subset is **20**.
  Everything else in this document is automatable here (JVM + Robolectric + emulator).

## Items by bucket

### JVM unit — 6

_P1_
- [ ] **P1** Weak password warning — section is logic
- [ ] **P1** Duplicate record prevention — section is logic
_P3_
- [ ] **P3** Custom duration input and reminder scheduling — section is logic
- [ ] **P3** Notes and Smart Paste preservation — section is logic
- [ ] **P3** Timeline opens at selected date — section is logic
- [ ] **P3** Functional parity across design editions — section is logic

### Robolectric — 166

_P0_
- [ ] **P0** Stable APK preservation — default: framework behaviour observable under Robolectric
- [ ] **P0** Separate Dev application — default: framework behaviour observable under Robolectric
_P1_
- [ ] **P1** Access existing account data offline after initial authentication — default: framework behaviour observable under Robolectric
- [ ] **P1** Persist independently isolated account storage across sequential logins — default: framework behaviour observable under Robolectric
- [ ] **P1** Preserve previous account data after sign-out — default: framework behaviour observable under Robolectric
- [ ] **P1** Handle cancelled/failed sign-in safely — default: framework behaviour observable under Robolectric
- [ ] **P1** Stop stale background jobs and timers on sign-out — default: framework behaviour observable under Robolectric
- [ ] **P1** No unintended account-data deletion — default: framework behaviour observable under Robolectric
- [ ] **P1** Daily scheduled backup — default: framework behaviour observable under Robolectric
- [ ] **P1** Wi-Fi-only option — default: framework behaviour observable under Robolectric
- [ ] **P1** Duplicate upload prevention — default: framework behaviour observable under Robolectric
- [ ] **P1** Interrupted upload recovery — default: framework behaviour observable under Robolectric
- [ ] **P1** Retry and exponential backoff — default: framework behaviour observable under Robolectric
- [ ] **P1** Offline pending backup — default: framework behaviour observable under Robolectric
- [ ] **P1** Storage-full and expired-token handling — default: framework behaviour observable under Robolectric
- [ ] **P1** Accurate timestamps and backup status — default: framework behaviour observable under Robolectric
- [ ] **P1** Snapshot retention verification — default: framework behaviour observable under Robolectric
- [ ] **P1** Automatic backup device/runtime testing — default: framework behaviour observable under Robolectric
- [ ] **P1** Stable and Dev simultaneous installation — default: framework behaviour observable under Robolectric
- [ ] **P1** Automatic development checkpoints — default: framework behaviour observable under Robolectric
- [ ] **P1** Stable release preservation — default: framework behaviour observable under Robolectric
_P2_
- [ ] **P2** Free access by default, including owner — default: framework behaviour observable under Robolectric
- [ ] **P2** No production Premium bypass — default: framework behaviour observable under Robolectric
- [ ] **P2** Locked Premium features and non-activating previews — default: framework behaviour observable under Robolectric
- [ ] **P2** Purchase-based unlocking and expiration handling — default: framework behaviour observable under Robolectric
- [ ] **P2** Safe fallback when Premium expires — default: framework behaviour observable under Robolectric
- [ ] **P2** Offline entitlement handling — default: framework behaviour observable under Robolectric
- [ ] **P2** Internal full-Pro testing isolated from production builds — default: framework behaviour observable under Robolectric
- [ ] **P2** Essential habits, tasks, calendar, goals and routines — default: framework behaviour observable under Robolectric
- [ ] **P2** Basic Focus, Journal, trackers and insights — default: framework behaviour observable under Robolectric
- [ ] **P2** Exclusive editions and advanced customization — default: framework behaviour observable under Robolectric
- [ ] **P2** Exclusive icon packs — default: framework behaviour observable under Robolectric
- [ ] **P2** Distraction Shield and advanced Focus profiles — default: framework behaviour observable under Robolectric
- [ ] **P2** Advanced diary functionality — default: framework behaviour observable under Robolectric
- [ ] **P2** Multiple timetables — default: framework behaviour observable under Robolectric
- [ ] **P2** Full Execution Library and exclusive guided programs — default: framework behaviour observable under Robolectric
_P3_
- [ ] **P3** Automatic single-day task prioritization — default: framework behaviour observable under Robolectric
- [ ] **P3** Preserve manual priorities — default: framework behaviour observable under Robolectric
- [ ] **P3** Maximum Top 3 — default: framework behaviour observable under Robolectric
- [ ] **P3** Overflow into Due Today — default: framework behaviour observable under Robolectric
- [ ] **P3** Scheduled date/rescheduling synchronization — default: framework behaviour observable under Robolectric
- [ ] **P3** Midnight refresh and overdue preservation — default: framework behaviour observable under Robolectric
- [ ] **P3** Accurate priority count — default: framework behaviour observable under Robolectric
- [ ] **P3** Inline value editing and fractional measurements — default: framework behaviour observable under Robolectric
- [ ] **P3** Mood selection and explicit manual input — default: framework behaviour observable under Robolectric
- [ ] **P3** Linked-habit synchronization — default: framework behaviour observable under Robolectric
- [ ] **P3** Prevent concurrent editor refresh and duplicate notebook creation — default: framework behaviour observable under Robolectric
- [ ] **P3** Font/formatting persistence — default: framework behaviour observable under Robolectric
- [ ] **P3** Preserve photos, sketches and attachments — default: framework behaviour observable under Robolectric
- [ ] **P3** Premium locking actually enforced — default: framework behaviour observable under Robolectric
- [ ] **P3** Accurate permissions and privacy disclosures — default: framework behaviour observable under Robolectric
_P4_
- [ ] **P4** Accurate seven-day rows and intensity calculations — default: framework behaviour observable under Robolectric
- [ ] **P4** Individual habit and overall activity heatmaps — default: framework behaviour observable under Robolectric
- [ ] **P4** Insights integration — default: framework behaviour observable under Robolectric
_P5_
- [ ] **P5** Website blocking where supported 💎 — default: framework behaviour observable under Robolectric
- [ ] **P5** Reels/Shorts blocking where supported 💎 — default: framework behaviour observable under Robolectric
- [ ] **P5** Custom allowlist — default: framework behaviour observable under Robolectric
- [ ] **P5** App opening limits — default: framework behaviour observable under Robolectric
- [ ] **P5** Intentional opening confirmation — default: framework behaviour observable under Robolectric
- [ ] **P5** Strict Mode with safe emergency exit — default: framework behaviour observable under Robolectric
_P6_
- [ ] **P6** Evening review — default: framework behaviour observable under Robolectric
- [ ] **P6** Today/Tomorrow sorting — default: framework behaviour observable under Robolectric
- [ ] **P6** Convert to habit or task — default: framework behaviour observable under Robolectric
- [ ] **P6** Move to Journal — default: framework behaviour observable under Robolectric
- [ ] **P6** Exclude unsorted items from Execution Score — default: framework behaviour observable under Robolectric
- [ ] **P6** WhatsApp text, browser URLs and notes import — default: framework behaviour observable under Robolectric
- [ ] **P6** Save to Inbox — default: framework behaviour observable under Robolectric
- [ ] **P6** Create task or Journal entry — default: framework behaviour observable under Robolectric
- [ ] **P6** Add/edit/delete period — default: framework behaviour observable under Robolectric
- [ ] **P6** Classroom, teacher, recurring days and reminders — default: framework behaviour observable under Robolectric
- [ ] **P6** Delete timetable safely — default: framework behaviour observable under Robolectric
- [ ] **P6** Semester duration — default: framework behaviour observable under Robolectric
- [ ] **P6** Multiple timetables — default: framework behaviour observable under Robolectric
_P7_
- [ ] **P7** Custom emojis, built-in icons and individual colours — default: framework behaviour observable under Robolectric
- [ ] **P7** HEX colour picker and icon background settings — default: framework behaviour observable under Robolectric
- [ ] **P7** Custom gradients, exclusive icon packs and glow options — default: framework behaviour observable under Robolectric
- [ ] **P7** Persistent per-habit customization — default: framework behaviour observable under Robolectric
- [ ] **P7** Existing original E✓ variants: Obsidian, Crimson, Platinum, Champagne Gold — default: framework behaviour observable under Robolectric
- [ ] **P7** Edition-matching icons — default: framework behaviour observable under Robolectric
- [ ] **P7** Silent mode — default: framework behaviour observable under Robolectric
- [ ] **P7** Smart Quiet Hours — default: framework behaviour observable under Robolectric
- [ ] **P7** Weekday/weekend schedules — default: framework behaviour observable under Robolectric
- [ ] **P7** Single morning summary — default: framework behaviour observable under Robolectric
- [ ] **P7** Important reminder exceptions — default: framework behaviour observable under Robolectric
_P8_
- [ ] **P8** Mood and tags — default: framework behaviour observable under Robolectric
- [ ] **P8** Offline transcription where supported — default: framework behaviour observable under Robolectric
- [ ] **P8** Obsidian compatibility — default: framework behaviour observable under Robolectric
- [ ] **P8** Custom destination folder — default: framework behaviour observable under Robolectric
- [ ] **P8** Automatic daily export — default: framework behaviour observable under Robolectric
- [ ] **P8** Weekly/monthly export — default: framework behaviour observable under Robolectric
- [ ] **P8** Custom templates — default: framework behaviour observable under Robolectric
- [ ] **P8** Optional journal inclusion — default: framework behaviour observable under Robolectric
- [ ] **P8** Protection against overwriting existing notes — default: framework behaviour observable under Robolectric
- [ ] **P8** Individual step timers — default: framework behaviour observable under Robolectric
- [ ] **P8** Automatic next step — default: framework behaviour observable under Robolectric
- [ ] **P8** Pause/Skip/Previous/Extend — default: framework behaviour observable under Robolectric
- [ ] **P8** Completion summary — default: framework behaviour observable under Robolectric
- [ ] **P8** Linked habit progress — default: framework behaviour observable under Robolectric
- [ ] **P8** State recovery after interruption — default: framework behaviour observable under Robolectric
_P9_
- [ ] **P9** Yesterday, weekly, monthly and yearly comparisons — default: framework behaviour observable under Robolectric
- [ ] **P9** Custom periods — default: framework behaviour observable under Robolectric
- [ ] **P9** Consistency improvement calculation — default: framework behaviour observable under Robolectric
- [ ] **P9** Focus time comparison — default: framework behaviour observable under Robolectric
- [ ] **P9** Offline risk detection — default: framework behaviour observable under Robolectric
- [ ] **P9** Declining consistency — default: framework behaviour observable under Robolectric
- [ ] **P9** Increasing skips and missed schedules — default: framework behaviour observable under Robolectric
- [ ] **P9** Streak risk warnings — default: framework behaviour observable under Robolectric
- [ ] **P9** Recovery suggestions — default: framework behaviour observable under Robolectric
- [ ] **P9** Advanced analysis — default: framework behaviour observable under Robolectric
- [ ] **P9** Resume existing routines — default: framework behaviour observable under Robolectric
- [ ] **P9** Fresh Start and Start Small actions — default: framework behaviour observable under Robolectric
- [ ] **P9** Preserve historical data — default: framework behaviour observable under Robolectric
_P10_
- [ ] **P10** Reading progress, reading depths and bookmarks — default: framework behaviour observable under Robolectric
- [ ] **P10** Continue Reading — default: framework behaviour observable under Robolectric
- [ ] **P10** Apply lessons as habits — default: framework behaviour observable under Robolectric
- [ ] **P10** Offline reading — default: framework behaviour observable under Robolectric
- [ ] **P10** Premium library separation — default: framework behaviour observable under Robolectric
- [ ] **P10** 365+ original quotes — default: framework behaviour observable under Robolectric
- [ ] **P10** Favourites and sharing — default: framework behaviour observable under Robolectric
- [ ] **P10** Optional availability — default: framework behaviour observable under Robolectric
- [ ] **P10** Student, Developer and Fitness — default: framework behaviour observable under Robolectric
- [ ] **P10** Creator, Entrepreneur and Professional — default: framework behaviour observable under Robolectric
- [ ] **P10** Mindfulness and Self-improvement — default: framework behaviour observable under Robolectric
- [ ] **P10** Start from Scratch — default: framework behaviour observable under Robolectric
- [ ] **P10** Editable imports without duplicates — default: framework behaviour observable under Robolectric
- [ ] **P10** Fit Start — default: framework behaviour observable under Robolectric
- [ ] **P10** Study Reset — default: framework behaviour observable under Robolectric
- [ ] **P10** Digital Detox — default: framework behaviour observable under Robolectric
- [ ] **P10** Deep Focus — default: framework behaviour observable under Robolectric
- [ ] **P10** Morning Mastery — default: framework behaviour observable under Robolectric
- [ ] **P10** Developer Discipline — default: framework behaviour observable under Robolectric
- [ ] **P10** Executor Challenge — default: framework behaviour observable under Robolectric
- [ ] **P10** Daily missions, progressive difficulty and check-ins — default: framework behaviour observable under Robolectric
- [ ] **P10** Missed-day recovery — default: framework behaviour observable under Robolectric
- [ ] **P10** Additional Premium programs — default: framework behaviour observable under Robolectric
_P11_
- [ ] **P11** Profile picture selection and persistence — default: framework behaviour observable under Robolectric
- [ ] **P11** Username — default: framework behaviour observable under Robolectric
- [ ] **P11** Sign-out functionality and account deletion — default: framework behaviour observable under Robolectric
- [ ] **P11** Profile privacy controls — default: framework behaviour observable under Robolectric
- [ ] **P11** Starter habits and personalized goal selection — default: framework behaviour observable under Robolectric
- [ ] **P11** Distraction questionnaire — default: framework behaviour observable under Robolectric
- [ ] **P11** Optional permission setup — default: framework behaviour observable under Robolectric
- [ ] **P11** Personalized routine import — default: framework behaviour observable under Robolectric
- [ ] **P11** Premium discovery and Continue Free — default: framework behaviour observable under Robolectric
- [ ] **P11** Returning-user handling — default: framework behaviour observable under Robolectric
- [ ] **P11** Appropriate in-app review request — default: framework behaviour observable under Robolectric
_P12_
- [ ] **P12** Secure token and sensitive-data storage — default: framework behaviour observable under Robolectric
- [ ] **P12** FileProvider, exported components and intent validation — default: framework behaviour observable under Robolectric
- [ ] **P12** Safe backup import size/content validation — default: framework behaviour observable under Robolectric
- [ ] **P12** Authentication and entitlement checks — default: framework behaviour observable under Robolectric
- [ ] **P12** No logging of tokens, passwords or private diary data — default: framework behaviour observable under Robolectric
- [ ] **P12** Dependency and permission audit — default: framework behaviour observable under Robolectric
- [ ] **P12** Error classification and recovery — default: framework behaviour observable under Robolectric
- [ ] **P12** No swallowed critical failures — default: framework behaviour observable under Robolectric
- [ ] **P12** Accessibility-related functional checks — default: framework behaviour observable under Robolectric
_P13_
- [ ] **P13** Product IDs, subscriptions and base plans — default: framework behaviour observable under Robolectric
- [ ] **P13** Pending, purchased, cancelled, expired and refunded states — default: framework behaviour observable under Robolectric
- [ ] **P13** Purchase acknowledgement and reliable entitlement verification — default: framework behaviour observable under Robolectric
- [ ] **P13** Real license-tester purchase verification — default: framework behaviour observable under Robolectric
- [ ] **P13** Production FULL_PRO_UNLOCK disabled — default: framework behaviour observable under Robolectric
- [ ] **P13** Test ad IDs in Dev builds — default: framework behaviour observable under Robolectric
- [ ] **P13** Consent and privacy requirements — default: framework behaviour observable under Robolectric
- [ ] **P13** Rewarded streak recovery only as previously approved — default: framework behaviour observable under Robolectric
- [ ] **P13** No intrusive ads or fake reward completion — default: framework behaviour observable under Robolectric
- [ ] **P13** Premium users not shown unwanted ads — default: framework behaviour observable under Robolectric
- [ ] **P13** APK/AAB release validation — default: framework behaviour observable under Robolectric

### Emulator instrumentation — 47

_P0_
- [ ] **P0** Insights & statistics — mentions “screen”
- [ ] **P0** Swipe Complete/Skip — mentions “screen”
- [ ] **P0** Existing 29 widget types — mentions “widget”
- [ ] **P0** Discipline Heatmap Widget #30 — mentions “widget”
_P1_
- [ ] **P1** Widget, cache, attachment and background-worker isolation — mentions “widget”
- [ ] **P1** Automatic backup toggle — mentions “restore”
- [ ] **P1** Local/cloud conflict detection — mentions “restore”
- [ ] **P1** Attachment restoration parity — mentions “restore”
- [ ] **P1** Restore cannot activate Premium or expose another account's data — mentions “restore”
- [ ] **P1** Real Room migration tests across supported versions — mentions “migration”
_P2_
- [ ] **P2** Advanced widgets, reports and insights — mentions “widget”
_P3_
- [ ] **P3** Eliminate blank screens and stuck loading states — mentions “screen”
- [ ] **P3** Date/time, priority, category, recurrence and duration persistence — mentions “restore”
- [ ] **P3** Edit/delete/complete/skip/restore/undo actions — mentions “restore”
- [ ] **P3** Rescheduling, recurring instances, midnight and timezone handling — mentions “timezone”
- [ ] **P3** Widget synchronization — mentions “widget”
- [ ] **P3** Direct increment/decrement — mentions “widget”
- [ ] **P3** Data consistency during rapid typing, rotation and process death — mentions “process death”
- [ ] **P3** Drag/reorder, resize and hide/show supported cards — mentions “widget”
- [ ] **P3** Save and restore custom layouts — mentions “restore”
- [ ] **P3** Remove outdated functional claims — mentions “widget”
_P4_
- [ ] **P4** Interactive task/habit completion — mentions “widget”
- [ ] **P4** Numerical increments — mentions “widget”
- [ ] **P4** Interactive priorities — mentions “widget”
- [ ] **P4** Data synchronization with app — mentions “launcher”
- [ ] **P4** GitHub-style contribution data — mentions “widget”
- [ ] **P4** 12/26/52-week ranges — mentions “widget”
- [ ] **P4** Configurable widget settings and background/accent preferences — mentions “widget”
- [ ] **P4** Correct date alignment, timezone and refresh behavior — mentions “timezone”
_P5_
- [ ] **P5** Daily Focus target — mentions “screen”
- [ ] **P5** Focus history and heatmap — mentions “screen”
- [ ] **P5** Accurate elapsed time after process death — mentions “process death”
- [ ] **P5** Screen-time reminders — mentions “screen”
- [ ] **P5** Long-press settings shortcut — mentions “shortcut”
- [ ] **P5** Focus widget synchronization — mentions “widget”
_P6_
- [ ] **P6** Inbox launcher widget — mentions “widget”
- [ ] **P6** Quick Settings shortcut — mentions “shortcut”
_P7_
- [ ] **P7** App icon switching without losing shortcut functionality — mentions “app icon”
- [ ] **P7** Persistent Compact/Comfortable/Spacious density — mentions “widget”
_P9_
- [ ] **P9** Respect widget activity — mentions “widget”
_P10_
- [ ] **P10** Automatic daily rotation — mentions “rotation”
_P11_
- [ ] **P11** Featured discipline rank and membership status — mentions “screen”
- [ ] **P11** Onboarding completion/resume logic — mentions “onboarding”
- [ ] **P11** Restore Backup — mentions “restore”
- [ ] **P11** Preserve user choices without overwriting restored data — mentions “restore”
_P12_
- [ ] **P12** Accurate error messages without hardcoded user-facing strings — mentions “widget”
_P13_
- [ ] **P13** Restore purchases — mentions “restore”

### Physical device only — 31

_P0_
- [ ] **P0** Goals & milestones — mentions “tone”
_P1_
- [ ] **P1** Voice recording, diary photo, notebook cover and sketch inclusion — mentions “recording”
- [ ] **P1** Atomic transaction and rollback on failure — mentions “mic”
_P2_
- [ ] **P2** Ambient sounds and notification customization — mentions “sound”
_P3_
- [ ] **P3** Startup performance and non-blocking background loading — mentions “performance”
- [ ] **P3** Accurate operation progress and error status — section is behaviour/polish on hardware
- [ ] **P3** Reduce unnecessary recompositions — section is behaviour/polish on hardware
- [ ] **P3** Optimize glass/blur rendering and GPU overdraw — section is behaviour/polish on hardware
- [ ] **P3** Fix random stutters and transition flicker — mentions “stutter”
- [ ] **P3** Adaptive graphics quality, Lite Mode and Reduced Motion — section is behaviour/polish on hardware
- [ ] **P3** 60/90/120Hz frame performance testing — mentions “performance”
- [ ] **P3** Battery-efficient idle state — mentions “battery”
- [ ] **P3** Memory-leak and ANR checks — mentions “memory”
- [ ] **P3** Reset dashboard and preserve per-edition preferences — section is behaviour/polish on hardware
- [ ] **P3** Accurate progress and statistics — section is behaviour/polish on hardware
_P5_
- [ ] **P5** Actual app blocking 💎 — mentions “overlay”
- [ ] **P5** Never block necessary system/emergency controls — mentions “overlay”
- [ ] **P5** Start/stop session without opening app — mentions “tile”
- [ ] **P5** Lockscreen and notification controls — mentions “lockscreen”
_P7_
- [ ] **P7** Per-habit sounds and device tone selection — mentions “sound”
- [ ] **P7** Sound preview and vibration patterns — mentions “vibration”
- [ ] **P7** Category-based sounds — mentions “sound”
- [ ] **P7** Exclusive sound packs — mentions “sound”
_P8_
- [ ] **P8** Recording, pause/resume and playback — mentions “recording”
- [ ] **P8** Accurate waveform data — mentions “waveform”
- [ ] **P8** Encrypted local recordings — mentions “recording”
- [ ] **P8** Backup/restore of audio — mentions “audio”
- [ ] **P8** Audio trimming — mentions “audio”
- [ ] **P8** Voice announcements and ambient sounds — mentions “sound”
- [ ] **P8** Lockscreen controls — mentions “lockscreen”
_P9_
- [ ] **P9** Historical performance data — mentions “performance”

### Owner / external service — 20

_P0_
- [ ] **P0** Google Cloud project and OAuth production configuration — mentions “oauth”
_P1_
- [ ] **P1** Expired authorization handling — mentions “drive”
- [ ] **P1** Backup after meaningful changes — mentions “drive”
- [ ] **P1** Verify correct Drive account before upload, including refreshed tokens — mentions “drive”
- [ ] **P1** Separate OAuth configuration — mentions “oauth”
_P5_
- [ ] **P5** Current Google Play policy compliance — mentions “policy compliance”
_P10_
- [ ] **P10** Original insights and content accuracy audit — mentions “content accuracy”
- [ ] **P10** Public-domain/licensed content verification — mentions “public-domain”
- [ ] **P10** Book-cover rights audit — mentions “book-cover”
_P12_
- [ ] **P12** Secrets and credentials excluded from repository/APK — mentions “oauth”
- [ ] **P12** Account deletion and privacy policy behavior consistent — mentions “privacy policy”
_P13_
- [ ] **P13** Current Play Billing library and target API requirements verified — mentions “billing”
- [ ] **P13** Billing unavailable/offline handling — mentions “billing”
- [ ] **P13** AdMob account/app readiness verification — mentions “admob”
- [ ] **P13** Current Play Console policy compliance — mentions “play console”
- [ ] **P13** Correct package name, versionCode and signing — mentions “signing”
- [ ] **P13** Maintain agreed 50MB application-size ceiling — mentions “50mb”
- [ ] **P13** Device smoke tests and upgrade/migration tests — mentions “device smoke”
- [ ] **P13** Signed production release only after required gates pass — mentions “release only”
- [ ] **P13** No public APK promotion in place of the official Play Store release — mentions “play store”
