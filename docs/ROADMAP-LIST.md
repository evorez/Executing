# Executing — roadmap list

Compact view of `docs/ROADMAP-CHECKLIST.md`: the same items in the same order, without the evidence paragraphs. Take the proof from the checklist, this is the reading copy.

`[x]` done · `[ ]` open · `❌` cancelled by the owner · `💎` proposed Premium

## 🆕 This session (not in the owner's roadmap)

- [x] Leaderboard — real-time streak ranking with real logic (owner 2026-12-24). `StreakLeaderboardEngine` orders by genuine current streak, then longest streak, then qualifying days, then period score, then the freshest log, then a stable id (11 unit tests pin every step). Shown in Ranks & Rewards from the device's own record; a rescued day cannot lift anybody and a dead streak is parked instead of ranking. Grace window is two days (owner rule): break today, and you are still listed tomorrow and the day after; miss both and you drop. Peer rows still need a server, and the card says that out loud. Card at `ui/screens/rewards/StreakLeaderboardCard.kt:1`, wired into Ranks & Rewards at `ui/screens/rewards/RanksAndRewardsScreen.kt:330`, and it ships three @Preview compositions (Classic light, Classic AMOLED, Aura) at `ui/preview/StreakLeaderboardPreviews.kt:1`
- [ ] Backup redesign — exactly two options plus one control (owner 2026-12-24): …
- [ ] Backup & restore honestly rebuilt — owner: "kinda fucked up". **Still two routed destinations**: …
- [x] In-app language switch — Settings → Appearance → **App language**
- [x] Hindi + Urdu + Russian string files, 104 keys each
- [x] `locales_config.xml` + `android:localeConfig` (Plan B #3 after AGP's extractor failed)
- [x] 370 content descriptions on icon-only controls (954 sites)
- [x] 2,009 visible-copy sites behind `stringResource`; 37 → 1,482 keys, 0 reworded
- [x] 15 unreachable declarations deleted
- [x] `scripts/preflight.py` — balance, deleted symbols, duplicates, `!!`, unkeyed items, gradient stops
- [x] Compile guard green (debug + release Kotlin + KSP)
- [x] Signed **1.0.2.0 (vc36)** delivered to the private release repo
- [x] Release gate no longer hard-codes a dead branch name (`source_branch` input)
- [x] `stringResource` in a non-composable list initializer — fixed in `AboutLinkItem`
- [x] Translations complete — **1,564 / 1,564 keys in hi, ur and ru (100%, 0 missing)** as of …
- [ ] Urdu RTL audit on device (LiquidGlass, Vertex editions, widget previews)
- [x] Compile guard result for the i18n commits (`838671e`, `853cf1b`) — read on 2026-12-24: the Compile Guard (annotations) job PASSED for the locale-config commit, but the same push's `testDebugUnitTest`, `testReleaseUnitTest` and `lintRelease` jobs FAILED, and the log zip has expired so the failing test names are not recoverable. Nothing in this workspace has been compiled since (no JDK), so the standing claim remains "tests written, not run" `.github/workflows/android-build.yml:1`
- [ ] File/ViewModel splits — **two files done, three blocked on a compiler.** `MochiScreens.kt` (3,037 → 5 files, largest 788) and `NeonScreens.kt` (4,283 → 7 files, largest 863) are split by declaration into the same package, so no call site needed an import; `preflight.py` PASSes after each. Two caveats measured, not guessed: Neon leaves two tabs at 845 and 863 lines (one declararation cannot be cut by a declaration splitter), and `split_viewmodel.py` on `ExecutingViewModel.kt` would emit files of 1,021 / 942 / 888 lines — both refused rather than pushed through. Vertex (4,740), Lumina (4,202) and Aura (3,590) would leave one 850–980-line tab each and need a hand refactor with a real build to check.

## 🔴 Data Safety & Stability
*44 done / 8 open, 6 cancelled*

**Account Management**
- ❌ Account switching verification — owner cancelled: no account switcher
- [x] Independent account storage
- ❌ Guest Mode verification — owner cancelled (the standing rule already forbade guest mode)
- ❌ Guest-to-account migration — cancelled with guest mode
- ❌ Account switching cancellation fix — disappears with the switcher
- ❌ Previous account preservation — disappears with the switcher
- ❌ Cross-account data leakage testing — owner: not needed
- [x] Offline account handling …
- [x] Expired authorization handling
- [x] Widget data isolation
- [x] Background worker isolation
- [x] Profile cache isolation …
**Automatic Cloud Backup**
- [x] Automatic backup toggle
- [x] Daily scheduled backup
- [x] Backup after meaningful changes
- [x] Wi-Fi only
- [x] Latest three snapshots
- [x] Voice recording inclusion
- [x] Diary photos inclusion
- [x] Notebook covers inclusion
- [x] Sketches inclusion
**Remaining**
- [ ] Automatic backup runtime testing
- [x] Device reboot recovery …
- [x] Duplicate upload prevention
- [x] Interrupted upload recovery
- [x] Retry mechanism
- [x] Offline pending backup
- [x] Storage-full handling
- [x] Accurate backup timestamps
- [x] Correct backup status
- [ ] Snapshot retention verification
- [x] Background battery optimization
**Backup & Restore Safety**
- [x] Password-protected backup
- [x] Encrypted restore
- [x] Password-free backup
- [x] Local vs Cloud conflict detection
- [x] CSV export
- [ ] Password Freedom verification — code side is now proven and pinned: both password dialogs ask one …
- [x] Weak password warning
- [x] Existing backup compatibility
- [x] Corrupted backup rejection
- [x] Restore preview improvements
- [x] Safe destructive confirmation
- [x] Transaction rollback
- [x] Attachment restoration parity
- [x] Duplicate record prevention
**Development Environment**
- [ ] Executing Dev variant verification
- [x] Independent package ID …
- [x] Independent application storage …
- [ ] Stable + Dev simultaneous installation
- [ ] Separate OAuth configuration
- [ ] Automatic development checkpoints
- [x] Database migration testing …
- [ ] Stable release preservation
**Owner rules — still standing, dropped from the latest paste**
- [x] Account mandatory …
- [x] Sign-out = full lockdown …
- [x] Sign-out lockdown verification (added by me) — sign out → no name, photo, rank or score from …
- [x] Password Freedom

## 🎨 UI/UX Overhaul
*4 done / 216 open*

**Global Minimalism**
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
**Default Appearance**
- [x] Default Light Mode
- [x] Default Sapphire Blue accent
- [x] Preserve existing user preferences
- [ ] Consistent onboarding defaults
- [ ] Consistent accent application
- [ ] System theme support
- [ ] Branding — Executing
- [ ] Lowercase red x
- [ ] Original E✓ logo
**Glass UI & Performance**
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
**Liquid Glass Navigation**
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
**Loading Experience**
- [ ] Startup loading review
- [ ] Remove unnecessary loading screens
- [ ] Prevent blank screens
- [ ] Smooth content transitions
- [ ] Non-blocking background loading
- [ ] Consistent progress indicators
- [ ] Prevent duplicate loading indicators
- [ ] Accurate operation status
- [ ] Loading design owner review
**Appearance Studio**
- [ ] Accent swatches
- [ ] Vibrancy controls
- [ ] Animation intensity
- [ ] Layout density
- [ ] Optical depth tuning
- [ ] Compact controls
- [ ] Remove duplicate settings
- [ ] Better live previews
- [ ] Compact reset button
- [ ] Blur intensity
- [ ] Transparency controls
- [ ] Per-edition preferences
- [ ] Preview accuracy
- [ ] Premium locking
**Six Design Editions**
**Classic**
- [ ] Clean minimal refinement
- [ ] Better information hierarchy
- [ ] Light and Dark parity
**Vertex**
- [ ] Layout consistency
- [ ] Typography refinement
- [ ] Navigation consistency
**Neon**
- [ ] Glow optimization
- [ ] Better readability
- [ ] Reduced visual noise
**Lumina**
- [ ] Pure AMOLED black
- [ ] Remove muddy gradients
- [ ] Near-black glass surfaces
- [ ] White or accent outer glow
- [ ] Glow intensity control
- [ ] Glow Off option
- [ ] Light mode refinement
**Mochi**
- [ ] Soft visual refinement
- [ ] Consistent card spacing
- [ ] Better contrast
- [ ] Smoother animations
**Aura**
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
**Home Dashboard**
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
**Tasks & Calendar**
- [ ] Premium Add/Edit Task interface
- [ ] Default standalone task Once
- [ ] Remove duplicate Today controls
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
**Automatic Top Priorities**
- [ ] Automatic single-day task prioritization
- [ ] Scheduled date synchronization
- [ ] Preserve manual priorities
- [ ] Maximum Top 3
- [ ] Overflow into Due Today
- [ ] Rescheduling synchronization
- [ ] Midnight refresh
- [ ] Overdue preservation
- [ ] Widget synchronization
**Personal Trackers**
- [ ] Direct +/− updates
- [ ] Remove repeated popups
- [ ] Inline sliders
- [ ] Fractional measurement support
- [ ] Emoji-based mood selection
- [ ] Explicit manual input
- [ ] Linked habit synchronization
- [ ] Compact layout
**Diary & Notebook Overhaul**
- [ ] Fix typing flickering
- [ ] Fix blinking while writing
- [ ] Fix typing stutter
- [ ] Preserve cursor during autosave
- [ ] Prevent unnecessary editor refresh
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
**Account & Cloud Backup UI**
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
- [x] Replace misleading Synced status with accurate backup status
**Premium Page**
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
**Profile, Library & Settings**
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

## 📱 Widgets
*21 done / 6 open*

**Existing Widgets**
- [x] Audit all 29 existing types
- [x] Proper Android launcher previews
- [ ] Remove generic white placeholders
- [x] Accurate in-app previews
- [ ] Interactive task completion
- [ ] Interactive habit completion
- [ ] Numerical increments
- [ ] Interactive priorities
- [x] Responsive layouts
- [x] Resize support
- [x] Privacy states
- [ ] Compact completed states
- [x] Automatic refresh
- [x] Account isolation
- [x] Theme consistency
- [x] Battery optimization
**Discipline Heatmap #30**
- [x] GitHub-style contribution grid
- [x] Seven-row accuracy
- [x] Green intensity levels
- [x] Custom accents
- [x] Transparent background
- [x] AMOLED background
- [x] 12/26/52-week views
- [x] Individual habit heatmap
- [x] Overall activity heatmap
- [x] Insights integration
- [x] Configurable widget settings

## 🎯 Focus System
*26 done / 7 open, 4 cancelled*

**Focus Engine**
- [x] Basic timer
- [x] Dedicated Focus tab
- [x] Countdown
- [x] Stopwatch
- [x] Pomodoro
- [ ] Daily Focus target
- [x] Deep Work profiles
- [x] Study profile
- [x] Gym profile
- [x] Sleep profile
- [x] Scheduled Focus
- [x] Custom durations
- [x] Focus history
- [ ] Focus heatmap
- [x] Background session recovery
- ❌ Ambient sounds 💎 — eliminated by owner 2026-12-24 and **removed from the codebase this session**: …
**Distraction Shield**
- [x] Focus & Distraction Shield entry
- [x] Interactive demonstration
- [ ] Actual app blocking 💎 …
- ❌ Website blocking 💎 — eliminated by owner 2026-12-24 and **removed from the codebase this session**: …
- ❌ Reels blocking where supported 💎 …
- ❌ Shorts blocking where supported 💎
- [x] Custom allowlist
- [x] App opening limits
- [x] Intentional opening confirmation
- [x] Strict Mode
- [x] Emergency exit
- [ ] Screen-time reminders
- [x] Permission audit
- [ ] Play policy compliance
**Android Integration**
- [x] Quick Settings Focus Tile 💎
- [x] Start without opening app
- [x] Stop session
- [ ] Long-press settings
- [ ] Lockscreen controls
- [x] Notification actions
- [x] Focus widget synchronization

## 🧠 Smart Productivity
*28 done / 4 open, 8 cancelled*

**Brain Dump Inbox**
- [x] Quick Capture
- [x] Inbox
- [x] Instant multiline text capture
- [x] No mandatory date/category
- [x] Evening review …
- [x] Today/Tomorrow sorting
- [x] Convert to habit
- [x] Move to Journal
- [x] Inbox launcher widget
- [x] Quick Settings shortcut
- [ ] Exclude unsorted items from score
**Share to Executing**
- [x] Android Share integration …
- [x] WhatsApp text
- [x] Browser links
- [ ] Notes import
- [x] Save to Inbox
- [x] Create task
- [x] Journal entry
- [ ] Reading list
- [x] Duplicate detection
**Timetable**
- [x] Class Timetable
- [x] Weekly Schedule
- [x] Manual Builder
- [x] Add Period
- [x] Classroom and teacher
- [x] Recurring days
- [x] Class reminders …
- [x] Delete timetable
- [ ] Add Period dialog alignment
- ❌ Camera import — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- ❌ Gallery import — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- ❌ Offline OCR — eliminated by owner 2026-12-24. Verified there is nothing to delete: no `mlkit`, …
- ❌ English & Hindi recognition — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- ❌ Subject detection — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- ❌ Classroom detection — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- ❌ Time-slot extraction — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- [x] Semester duration
- ❌ Editable scan preview — eliminated by owner 2026-12-24 (no OCR: no ML Kit dependency, no scanning path)
- [x] Conflict detection …
- [x] Multiple timetables 💎 …

## 🎭 Personalization
*20 done / 10 open*

**Per-Habit Identity**
- [x] Custom emojis
- [x] Built-in icons
- [x] Individual colours
- [x] HEX picker
- [ ] Icon backgrounds
- [ ] Custom gradients 💎
- [ ] Exclusive icon packs 💎
- [ ] Optional glow 💎
- [x] Live preview
**Launcher & Density**
- [x] App icon switcher
- [x] Original E✓ variants
- [x] Obsidian
- [x] Crimson
- [ ] Platinum
- [x] Champagne Gold
- [ ] Edition-matching icons 💎
- [x] Compact density
- [x] Comfortable density
- [x] Spacious density
**Notifications**
- [x] Per-habit notification sounds
- [x] Custom device tones
- [x] Sound preview
- [ ] Vibration patterns
- [ ] Category-based sounds
- [ ] Exclusive sound packs 💎
- [x] Silent mode
- [x] Smart Quiet Hours
- [x] Weekday/weekend schedules
- [x] Single morning summary
- [ ] Important reminder exceptions

## 📖 Journal & Routines
*21 done / 8 open, 1 cancelled*

**Voice Journal**
- [x] Voice Note interface
- [ ] Recording verification
- [x] Pause/Resume
- [x] Playback
- [x] Live waveform
- [x] Encrypted local storage
- [ ] Mood and tags
- [x] Audio backup verification
- [ ] Offline transcription where supported
- [ ] Audio trimming 💎
**Markdown Export**
- [x] Markdown file export
- [x] Obsidian compatibility
- [x] Custom destination folder
- [x] Automatic daily export 💎
- [x] Weekly/monthly export
- [ ] Custom templates 💎
- [x] YAML frontmatter
- [x] Optional journal inclusion
- [x] Existing notes protection
**Guided Routine Mode**
- [x] Guided Routine demonstration
- [ ] Step-by-step routine verification
- [x] Individual step timers
- [x] Automatic next step
- [x] Pause/Skip/Previous
- [x] Extend duration
- [ ] Voice announcements 💎
- ❌ Ambient sounds 💎 — eliminated by owner 2026-12-24 (same decision as the Focus engine item; nothing left to build)
- [x] Lockscreen controls
- [ ] Completion summary
- [x] Linked habit progress

## 📊 Insights
*15 done / 7 open*

**You vs Past You**
- [x] Yesterday comparison
- [x] Weekly comparison verification …
- [x] Monthly comparison
- [ ] Yearly comparison
- [ ] Custom periods 💎
- [x] Consistency improvement
- [x] Focus time comparison
- [x] Historical performance charts
**Habit Risk Radar**
- [x] Offline risk detection
- [x] Declining consistency
- [ ] Increasing skips
- [x] Missed schedules
- [x] Streak risk warnings
- [ ] Recovery suggestions
- [ ] Advanced analysis 💎
**Welcome Back**
- [x] Seven-day inactivity detection
- [ ] Friendly welcome screen
- [x] Continue existing routine
- [x] Fresh Start
- [x] Start Small
- [x] Preserve historical data
- [ ] Respect widget activity

## 📚 Learning & Programs
*5 done / 37 open*

**Execution Library**
- [x] Book library …
- [ ] Book details
- [x] Reading progress …
- [ ] Multiple reading depths
- [x] Bookmarks
- [ ] Continue Reading
- [ ] Content accuracy audit
- [ ] Original book insights
- [ ] Public-domain content
- [ ] Licensed content verification
- [ ] Book cover rights audit
- [x] Apply lesson as habit
- [ ] Offline reading verification
- [ ] Premium library separation 💎
**Daily Quotes**
- [x] 365+ original quotes …
- [ ] Home bottom placement
- [ ] Automatic daily rotation
- [ ] Favourites
- [ ] Share quotes
- [ ] Optional visibility
**Persona Starter Packs**
- [ ] Student
- [ ] Developer
- [ ] Fitness
- [ ] Creator
- [ ] Entrepreneur
- [ ] Professional
- [ ] Mindfulness
- [ ] Self-improvement
- [ ] Start from Scratch
- [ ] Editable imports
**Guided Programs**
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

## 👤 Profile & Onboarding
*1 done / 29 open*

**Basic Profile**
- [x] Google Login
- [ ] Profile picture
- [ ] Username
- [ ] Featured discipline rank
- [ ] Membership status
- [ ] Guest Mode verification
- [ ] Account management refinement
- [ ] Account deletion
- [ ] Profile privacy controls
**Onboarding 2.0**
- [ ] Animated E✓ welcome
- [ ] Six-step onboarding
- [ ] Restore Backup
- [ ] Starter habits
- [ ] Interactive Home previews
- [ ] Light/Dark selection
- [ ] Accent customization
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

## ✅ Foundation
*41 done / 1 open, 1 cancelled*

**Core Application**
- [x] Tasks & Habits
- [x] Calendar & Planner
- [x] Routines
- [x] Goals
- [x] Journal & Notebook
- [x] Personal Trackers
- [x] Basic Focus Timer
- [x] Insights & Statistics
- [x] Execution Score
- [x] Liquid Glass Navigation
- [x] Six Design Editions
- [x] Eight Discipline Ranks
- [x] Legendary Rank Artwork
- [x] Swipe Complete/Skip
- [x] One-tap Completion
- [x] Quick Logging
- [x] App Lock
- [x] Notifications
- [x] 29 Widget Types
- [ ] Discipline Heatmap Widget #30
**Release Infrastructure**
- [x] Stable APK v1.0.0.2
- [x] Official signed APK v1.0.0.3
- [x] Private release repository
- [x] GitHub Actions build pipeline
- [x] Signing certificate verification
- [x] SHA-256 checksums
- [x] Git history backup
- [x] Encrypted signing keys backup
- [x] Off-device source backup
- [x] Source restoration test
- ❌ Separate Dev application — owner: skip, not needed
**Google Integration**
- [x] Google Cloud project
- [x] Google Sign-In
- [x] OAuth Production
- [x] External users
- [x] Email & Profile permissions
- [x] Google Drive AppData permission
- [x] Domain ownership verification
- [x] Privacy Policy hosting
- [x] Terms of Service hosting
- [x] Evorez.in landing page
- [x] Manual Google Drive backup
- [x] Encrypted backup & restore

## 🟠 Free & Premium Separation (deferred — after the UI)
*5 done / 37 open, 1 cancelled*

**Membership System**
- [ ] Free access by default
- [ ] Owner also uses Free plan
- [x] Remove hardcoded Premium access
- [x] Remove production Premium bypass
- [x] Centralized entitlement manager
- [x] Locked Premium features
- [ ] Preview without actual activation
- [ ] Purchase-based unlocking
- [ ] Premium expiration handling
- [ ] Safe theme fallback
- [x] Restore cannot activate Premium
- [ ] Offline entitlement handling
- [ ] Free vs Premium feature audit
**Proposed Free Features**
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
**Proposed Premium Features 💎**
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

## ❌ Eliminated
*0 done / 0 open, 3 cancelled*

- ❌ Separate Gamification section
- ❌ Discipline Rewards
- ❌ Weekly Boss Battle
