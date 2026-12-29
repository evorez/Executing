# Executing — Master Roadmap V4 (owner copy, verbatim)

By Evorez Labs · Updated 24 December 2026 · Post-screen recording review

Legend: ✅ Completed / owner-confirmed · 🟡 Implemented or visible, verification pending · 🔧 Improvement required · ⬜ Pending · 💎 Proposed Premium · ❌ Eliminated

> Saved verbatim from the owner's message on 2026-12-24 (supersedes the 2026-12-27 copy). This file is
> the source of truth for `docs/ROADMAP-CHECKLIST.md`; the checklist is regenerated from it by
> `scripts/roadmap_build.py` and is never hand-invented.
>
> The owner's message ends mid-line at "❌ Weekly Boss Ba" — that truncation is in the source, not in
> this copy. The same message says: "Latest GitHub source audit abhi pending hai. Ye roadmap previous
> development reports, screenshots, recording aur tumhare decisions par based hai." and, under P2:
> "Final Free/Premium matrix owner approval ke baad freeze hogi."

---

✅ PHASE 0 — Foundation

0.1 — Core Application
- ✅ Tasks & Habits
- ✅ Calendar & Planner
- ✅ Routines
- ✅ Goals
- ✅ Journal & Notebook
- ✅ Personal Trackers
- ✅ Basic Focus Timer
- ✅ Insights & Statistics
- ✅ Execution Score
- ✅ Liquid Glass Navigation
- ✅ Six Design Editions
- ✅ Eight Discipline Ranks
- ✅ Legendary Rank Artwork
- ✅ Swipe Complete/Skip
- ✅ One-tap Completion
- ✅ Quick Logging
- ✅ App Lock
- ✅ Notifications
- ✅ 29 Widget Types
- 🟡 Discipline Heatmap Widget #30

0.2 — Release Infrastructure
- ✅ Stable APK v1.0.0.2
- ✅ Official signed APK v1.0.0.3
- ✅ Private release repository
- ✅ GitHub Actions build pipeline
- ✅ Signing certificate verification
- ✅ SHA-256 checksums
- ✅ Git history backup
- ✅ Encrypted signing keys backup
- ✅ Off-device source backup
- ✅ Source restoration test
- ❌ Separate Dev application

0.3 — Google Integration
- ✅ Google Cloud project
- ✅ Google Sign-In
- ✅ OAuth Production
- ✅ External users
- ✅ Email & Profile permissions
- ✅ Google Drive AppData permission
- ✅ Domain ownership verification
- ✅ Privacy Policy hosting
- ✅ Terms of Service hosting
- ✅ Evorez.in landing page
- ✅ Manual Google Drive backup
- ✅ Encrypted backup & restore

---

🔴 P1 — Data Safety & Stability

Priority — Critical

1.1 — Account Management
- [ ] Account switching verification
- ✅ Independent account storage
- [ ] Guest Mode verification
- [ ] Guest-to-account migration
- [ ] Account switching cancellation fix
- [ ] Previous account preservation
- [ ] Cross-account data leakage testing
- ✅ Offline account handling
- ✅ Expired authorization handling
- ✅ Widget data isolation
- ✅ Background worker isolation
- ✅ Profile cache isolation

1.2 — Automatic Cloud Backup
- 🟡 Automatic backup toggle
- 🟡 Daily scheduled backup
- 🟡 Backup after meaningful changes
- 🟡 Wi-Fi only
- 🟡 Latest three snapshots
- 🟡 Voice recording inclusion
- 🟡 Diary photos inclusion
- 🟡 Notebook covers inclusion
- 🟡 Sketches inclusion

Remaining
- [ ] Automatic backup runtime testing
- [ ] Device reboot recovery
- [ ] Duplicate upload prevention
- [ ] Interrupted upload recovery
- [ ] Retry mechanism
- [ ] Offline pending backup
- [ ] Storage-full handling
- [ ] Accurate backup timestamps
- [ ] Correct backup status
- [ ] Snapshot retention verification
- [ ] Background battery optimization

1.3 — Backup & Restore Safety
- ✅ Password-protected backup
- ✅ Encrypted restore
- 🟡 Password-free backup
- 🟡 Local vs Cloud conflict detection
- 🟡 CSV export
- [ ] Password Freedom verification
- [ ] Weak password warning
- [ ] Existing backup compatibility
- [ ] Corrupted backup rejection
- [ ] Restore preview improvements
- [ ] Safe destructive confirmation
- [ ] Transaction rollback
- [ ] Attachment restoration parity
- [ ] Duplicate record prevention

1.4 — Development Environment
- [ ] Executing Dev variant verification
- [ ] Independent package ID
- [ ] Independent application storage
- [ ] Stable + Dev simultaneous installation
- [ ] Separate OAuth configuration
- [ ] Automatic development checkpoints
- [ ] Database migration testing
- [ ] Stable release preservation

---

🟠 P2 — Free & Premium Separation

Priority — Critical

2.1 — Membership System
- [ ] Free access by default
- [ ] Owner also uses Free plan
- [ ] Remove hardcoded Premium access
- [ ] Remove production Premium bypass
- [ ] Centralized entitlement manager
- [ ] Locked Premium features
- [ ] Preview without actual activation
- [ ] Purchase-based unlocking
- [ ] Premium expiration handling
- [ ] Safe theme fallback
- [ ] Restore cannot activate Premium
- [ ] Offline entitlement handling
- [ ] Free vs Premium feature audit

2.2 — Proposed Free Features
- Essential habit tracking
- Tasks & Calendar
- Basic Goals & Routines
- Basic Focus Timer
- Basic Journal
- Personal Trackers
- Basic Insights
- Google Sign-In
- Google Drive Backup
- Encrypted Backup
- App Lock
- Essential Widgets
- Essential personalization
- Discipline Ranks
- Privacy controls
- Data export

2.3 — Proposed Premium Features 💎
- Exclusive Design Editions
- Advanced customization
- Exclusive icon packs
- Advanced widgets
- Advanced reports
- Advanced insights
- Distraction blocking
- Advanced Focus profiles
- Ambient sounds
- Advanced notification customization
- Advanced diary features
- Multiple timetables
- Full Execution Library
- Exclusive Guided Programs

Final Free/Premium matrix owner approval ke baad freeze hogi.

---

🎨 P3 — Master UI/UX Overhaul

Priority — High | Screen recording feedback included

3.1 — Global Minimalism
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

3.2 — Default Appearance
- ✅ Default Light Mode
- ✅ Default Sapphire Blue accent
- ✅ Preserve existing user preferences
- [ ] Consistent onboarding defaults
- [ ] Consistent accent application
- 🟡 System theme support
- [ ] Branding — Executing
- [ ] Lowercase red x
- [ ] Original E✓ logo

3.3 — Glass UI & Performance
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

3.4 — Liquid Glass Navigation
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

3.5 — Loading Experience
- [ ] Startup loading review
- [ ] Remove unnecessary loading screens
- [ ] Prevent blank screens
- [ ] Smooth content transitions
- [ ] Non-blocking background loading
- [ ] Consistent progress indicators
- [ ] Prevent duplicate loading indicators
- [ ] Accurate operation status
- [ ] Loading design owner review

3.6 — Appearance Studio
- 🟡 Accent swatches
- 🟡 Vibrancy controls
- 🟡 Animation intensity
- 🟡 Layout density
- 🟡 Optical depth tuning
- [ ] Compact controls
- [ ] Remove duplicate settings
- [ ] Better live previews
- [ ] Compact reset button
- [ ] Blur intensity
- [ ] Transparency controls
- [ ] Per-edition preferences
- [ ] Preview accuracy
- [ ] Premium locking

3.7 — Six Design Editions

Classic
- [ ] Clean minimal refinement
- [ ] Better information hierarchy
- [ ] Light and Dark parity

Vertex
- [ ] Layout consistency
- [ ] Typography refinement
- [ ] Navigation consistency

Neon
- [ ] Glow optimization
- [ ] Better readability
- [ ] Reduced visual noise

Lumina
- [ ] Pure AMOLED black
- [ ] Remove muddy gradients
- [ ] Near-black glass surfaces
- [ ] White or accent outer glow
- [ ] Glow intensity control
- [ ] Glow Off option
- [ ] Light mode refinement

Mochi
- [ ] Soft visual refinement
- [ ] Consistent card spacing
- [ ] Better contrast
- [ ] Smoother animations

Aura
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

3.8 — Home Dashboard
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

3.9 — Tasks & Calendar
- [ ] Premium Add/Edit Task interface
- [ ] Default standalone task Once
- 🟡 Remove duplicate Today controls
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

3.10 — Automatic Top Priorities
- [ ] Automatic single-day task prioritization
- [ ] Scheduled date synchronization
- [ ] Preserve manual priorities
- [ ] Maximum Top 3
- [ ] Overflow into Due Today
- [ ] Rescheduling synchronization
- [ ] Midnight refresh
- [ ] Overdue preservation
- [ ] Widget synchronization

3.11 — Personal Trackers
- [ ] Direct +/− updates
- [ ] Remove repeated popups
- [ ] Inline sliders
- [ ] Fractional measurement support
- [ ] Emoji-based mood selection
- [ ] Explicit manual input
- [ ] Linked habit synchronization
- [ ] Compact layout

3.12 — Diary & Notebook Overhaul

Major redesign required.

- 🟡 Fix typing flickering
- 🟡 Fix blinking while writing
- 🟡 Fix typing stutter
- 🟡 Preserve cursor during autosave
- 🟡 Prevent unnecessary editor refresh
- [ ] Single clean header
- [ ] Fix truncated notebook title
- [ ] Remove duplicate date
- [ ] Fix text clipping
- [ ] Maximum writing space
- [ ] Text alignment with notebook lines
- [ ] Minimal formatting toolbar
- [ ] Compact Aa font selector
- [ ] Compact microphone icon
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

3.13 — Account & Cloud Backup UI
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
- ✅ Replace misleading Synced status with accurate backup status

3.14 — Premium Page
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

3.15 — Profile, Library & Settings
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

📱 P4 — Widget Overhaul

4.1 — Existing Widgets
- [ ] Audit all 29 existing types
- [ ] Proper Android launcher previews
- 🟡 Remove generic white placeholders
- [ ] Accurate in-app previews
- 🟡 Interactive task completion
- 🟡 Interactive habit completion
- 🟡 Numerical increments
- [ ] Interactive priorities
- [ ] Responsive layouts
- [ ] Resize support
- [ ] Privacy states
- [ ] Compact completed states
- [ ] Automatic refresh
- [ ] Account isolation
- [ ] Theme consistency
- [ ] Battery optimization

4.2 — Discipline Heatmap #30
- 🟡 GitHub-style contribution grid
- [ ] Seven-row accuracy
- [ ] Green intensity levels
- [ ] Custom accents
- [ ] Transparent background
- [ ] AMOLED background
- [ ] 12/26/52-week views
- [ ] Individual habit heatmap
- [ ] Overall activity heatmap
- [ ] Insights integration
- [ ] Configurable widget settings

---

🎯 P5 — Universal Focus System

5.1 — Focus Engine
- ✅ Basic timer
- 🟡 Dedicated Focus tab
- 🟡 Countdown
- 🟡 Stopwatch
- 🟡 Pomodoro
- 🟡 Daily Focus target
- [ ] Deep Work profiles
- [ ] Study profile
- [ ] Gym profile
- [ ] Sleep profile
- [ ] Scheduled Focus
- [ ] Custom durations
- [ ] Focus history
- [ ] Focus heatmap
- [ ] Background session recovery
- [ ] Ambient sounds 💎

5.2 — Distraction Shield
- 🟡 Focus & Distraction Shield entry
- 🟡 Interactive demonstration
- [ ] Actual app blocking 💎
- [ ] Website blocking 💎
- [ ] Reels blocking where supported 💎
- [ ] Shorts blocking where supported 💎
- [ ] Custom allowlist
- [ ] App opening limits
- [ ] Intentional opening confirmation
- [ ] Strict Mode
- [ ] Emergency exit
- [ ] Screen-time reminders
- [ ] Permission audit
- [ ] Play policy compliance

5.3 — Android Integration
- [ ] Quick Settings Focus Tile 💎
- [ ] Start without opening app
- [ ] Stop session
- [ ] Long-press settings
- [ ] Lockscreen controls
- [ ] Notification actions
- [ ] Focus widget synchronization

---

🧠 P6 — Smart Productivity

6.1 — Brain Dump Inbox
- 🟡 Quick Capture
- 🟡 Inbox
- [ ] Instant multiline text capture
- [ ] No mandatory date/category
- [ ] Evening review
- [ ] Today/Tomorrow sorting
- [ ] Convert to habit
- [ ] Move to Journal
- [ ] Inbox launcher widget
- [ ] Quick Settings shortcut
- [ ] Exclude unsorted items from score

6.2 — Share to Executing
- [ ] Android Share integration
- [ ] WhatsApp text
- [ ] Browser links
- [ ] Notes import
- [ ] Save to Inbox
- [ ] Create task
- [ ] Journal entry
- [ ] Reading list
- [ ] Duplicate detection

6.3 — Timetable
- 🟡 Class Timetable
- 🟡 Weekly Schedule
- 🟡 Manual Builder
- 🟡 Add Period
- 🟡 Classroom and teacher
- 🟡 Recurring days
- 🟡 Class reminders
- 🟡 Delete timetable
- 🟡 Add Period dialog alignment
- [ ] Camera import
- [ ] Gallery import
- [ ] Offline OCR
- [ ] English & Hindi recognition
- [ ] Subject detection
- [ ] Classroom detection
- [ ] Time-slot extraction
- [ ] Semester duration
- [ ] Editable scan preview
- [ ] Conflict detection
- [ ] Multiple timetables 💎

---

🎭 P7 — Personalization

7.1 — Per-Habit Identity
- [ ] Custom emojis
- [ ] Built-in icons
- [ ] Individual colours
- [ ] HEX picker
- [ ] Icon backgrounds
- [ ] Custom gradients 💎
- [ ] Exclusive icon packs 💎
- [ ] Optional glow 💎
- [ ] Live preview

7.2 — Launcher & Density
- [ ] App icon switcher
- [ ] Original E✓ variants
- [ ] Obsidian
- [ ] Crimson
- [ ] Platinum
- [ ] Champagne Gold
- [ ] Edition-matching icons 💎
- 🟡 Compact density
- 🟡 Comfortable density
- 🟡 Spacious density

7.3 — Notifications
- [ ] Per-habit notification sounds
- [ ] Custom device tones
- [ ] Sound preview
- [ ] Vibration patterns
- [ ] Category-based sounds
- [ ] Exclusive sound packs 💎
- [ ] Silent mode
- [ ] Smart Quiet Hours
- [ ] Weekday/weekend schedules
- [ ] Single morning summary
- [ ] Important reminder exceptions

---

📖 P8 — Journal & Routines

8.1 — Voice Journal
- 🟡 Voice Note interface
- [ ] Recording verification
- [ ] Pause/Resume
- [ ] Playback
- [ ] Live waveform
- [ ] Encrypted local storage
- [ ] Mood and tags
- [ ] Audio backup verification
- [ ] Offline transcription where supported
- [ ] Audio trimming 💎

8.2 — Markdown Export
- [ ] Markdown file export
- [ ] Obsidian compatibility
- [ ] Custom destination folder
- [ ] Automatic daily export 💎
- [ ] Weekly/monthly export
- [ ] Custom templates 💎
- [ ] YAML frontmatter
- [ ] Optional journal inclusion
- [ ] Existing notes protection

8.3 — Guided Routine Mode
- 🟡 Guided Routine demonstration
- [ ] Step-by-step routine verification
- [ ] Individual step timers
- [ ] Automatic next step
- [ ] Pause/Skip/Previous
- [ ] Extend duration
- [ ] Voice announcements 💎
- [ ] Ambient sounds 💎
- [ ] Lockscreen controls
- [ ] Completion summary
- [ ] Linked habit progress

---

📊 P9 — Intelligent Insights

9.1 — You vs Past You
- ✅ Yesterday comparison
- [ ] Weekly comparison verification
- [ ] Monthly comparison
- [ ] Yearly comparison
- [ ] Custom periods 💎
- [ ] Consistency improvement
- [ ] Focus time comparison
- [ ] Historical performance charts

9.2 — Habit Risk Radar
- [ ] Offline risk detection
- [ ] Declining consistency
- [ ] Increasing skips
- [ ] Missed schedules
- [ ] Streak risk warnings
- [ ] Recovery suggestions
- [ ] Advanced analysis 💎

9.3 — Welcome Back
- [ ] Seven-day inactivity detection
- [ ] Friendly welcome screen
- [ ] Continue existing routine
- [ ] Fresh Start
- [ ] Start Small
- [ ] Preserve historical data
- [ ] Respect widget activity

---

📚 P10 — Learning & Programs

10.1 — Execution Library
- 🟡 Book library
- 🟡 Book details
- 🟡 Reading progress
- 🟡 Multiple reading depths
- 🟡 Bookmarks
- 🟡 Continue Reading
- [ ] Content accuracy audit
- [ ] Original book insights
- [ ] Public-domain content
- [ ] Licensed content verification
- [ ] Book cover rights audit
- [ ] Apply lesson as habit
- [ ] Offline reading verification
- [ ] Premium library separation 💎

10.2 — Daily Quotes
- [ ] 365+ original quotes
- [ ] Home bottom placement
- [ ] Automatic daily rotation
- [ ] Favourites
- [ ] Share quotes
- [ ] Optional visibility

10.3 — Persona Starter Packs
- 🟡 Student
- 🟡 Developer
- 🟡 Fitness
- [ ] Creator
- [ ] Entrepreneur
- [ ] Professional
- [ ] Mindfulness
- [ ] Self-improvement
- [ ] Start from Scratch
- [ ] Editable imports

10.4 — Guided Programs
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

👤 P11 — Profile & Onboarding

11.1 — Basic Profile
- ✅ Google Login
- 🟡 Profile picture
- 🟡 Username
- 🟡 Featured discipline rank
- 🟡 Membership status
- [ ] Guest Mode verification
- [ ] Account management refinement
- [ ] Account deletion
- [ ] Profile privacy controls

11.2 — Onboarding 2.0
- 🟡 Animated E✓ welcome
- 🟡 Six-step onboarding
- 🟡 Restore Backup
- 🟡 Starter habits
- 🟡 Interactive Home previews
- 🟡 Light/Dark selection
- 🟡 Accent customization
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

❌ Eliminated Features

Tumhare latest decisions ke according roadmap se remove:

- ❌ Separate Gamification section
- ❌ Discipline Rewards
- ❌ Weekly Boss Battle
