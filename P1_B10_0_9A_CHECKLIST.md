# PHASE P1-B10.0.9A CHECKLIST — EXECUTING LIBRARY, IMMERSIVE BOOK READER & APPLIED LEARNING

**Branch:** `arena/bce92a81-executing`
**Verified Baseline:** `dbd67892e953494a5046c6cfdb2cab7cafbe1579`
**Pre-Phase Checkpoint:** `/tmp/pre-p1-b10-0-9a-checkpoint.tar.gz`

## Protected Baseline Invariants
- `applicationId = in.evorez.executing`, `versionCode = 19`, `versionName = 1.0.0.3`, `minSdk = 26`, `targetSdk = 35`
- Baseline APK size: `9,209,668` bytes | Max target: `9,999,999` bytes | Remaining budget: `790,331` bytes
- Baseline tests: `434` Debug unit tests, `434` Release unit tests, `37` Security regression tests, `123` Lint warnings (`0` errors)
- Zero new permissions (no `INTERNET`, no `WRITE_SETTINGS`), zero paid APIs, zero cloud services, zero telemetry, zero external reading/PDF/EPUB SDKs
- Workspace-only execution (no push, merge, CI dispatch, release artifact builds, signing, or version increment)

---

## Execution Batches

### Batch A — Checkpoint, Catalog & Content Architecture
- [x] Inspect repository, Room v7 schema, BackupManager, typography, editions, navigation, and GuidedProgramEngine
- [x] Save pre-phase checkpoint `/tmp/pre-p1-b10-0-9a-checkpoint.tar.gz`
- [x] Create `P1_B10_0_9A_CHECKLIST.md`
- [x] Define `LibraryModels.kt` (catalog, book sections, depth modes, themes, highlight colors, apply actions, 7-day plans)
- [x] Define `LibraryRightsRegistry.kt` (separate provenance & rights-review metadata outside reader UI)
- [x] Define `LibraryCapabilityPolicy.kt` (metadata-only capability classification; zero billing/enforcement activation)
- [x] Implement `LibraryCatalogRepository.kt` (lazy `assets/library/` loading on `Dispatchers.IO`, bounded LRU cache, word counts & duration estimates)

### Batch B — Bookshelf, Original Covers & Book Details
- [x] Create procedural `BookCoverArtwork.kt` with 10 distinct original Compose Canvas + typography covers, spine, paper edge & progress bar
- [x] Implement `LibraryHomeScreen.kt` (minimal collapsible/hidden-empty sections, grid & compact list view, search, category filter, sort, favourites, history, highlights/notes, completed books, insights strip)
- [x] Implement `BookDetailsScreen.kt` (large cover, metadata, reading depth switcher, progress, favourite, Start/Continue, expandable overview, distinct `WHAT YOU'LL LEARN`, tappable TOC, 7-day plan preview, Apply actions)
- [x] Integrate unobtrusive Library entry points across all 6 editions (`Classic`, `Aura`, `Mochi`, `Lumina`, `Neon`, `Vertex`) + existing navigation without adding a permanent bottom tab

### Batch C — Immersive Reader & Pagination
- [x] Implement `BookPaginationEngine.kt` (real viewport/font/margin/line-spacing/orientation pagination, stable `(sectionId, paragraphIndex, charOffset)` anchors, zero fake page counts)
- [x] Implement `BookReaderScreen.kt` (distraction-free fullscreen paper canvas, edge-tap & swipe paging, optional vertical scroll mode, center-tap chrome, TOC drawer, automatic position recovery)

### Batch D — Page Animations, Themes & Typography
- [x] Implement `BookPageCurlCanvas.kt` (`PAPER_TURN` finger-following curvature/shadow/backside shading + velocity release/cancel/reverse + Reduced Motion/Lite fallback, `SLIDE`, `FADE`, `NONE`)
- [x] Implement 9 original reading themes (`SNOW`, `PAPER`, `VINTAGE`, `SEPIA`, `AMOLED`, `OBSIDIAN`, `MIDNIGHT`, `FOREST`, `GLOW`) + Custom Theme Editor with live WCAG contrast check & reset
- [x] Implement `Aa` control sheet reusing bundled fonts (`Default`, `Source Serif 4`, `Inter`, `Patrick Hand`, `IBM Plex Mono`), size, weight, line/paragraph spacing, margins, alignment/justify, direction, window-level brightness override (restored on exit), keep-screen-awake

### Batch E — Highlights, Bookmarks & Notes
- [x] Implement text selection / paragraph-span action sheet (Highlight in 5 colors, Copy, Add/Edit Note, Change Color, Remove, Share permitted excerpt, System text-processing action)
- [x] Preserve highlight anchors across typography/theme changes and detect content-version mismatches safely (`isAnchoredValid`)
- [x] Implement bookmarks (add/remove/optional title, jump to location) and reading history / unread / explicit completion

### Batch F — Original Educational Content & Exercises (10 Books)
- [x] Author 10 compact structured JSON book files in `app/src/main/assets/library/books/` + `catalog.json` with verified titles, authors, original summaries, key concepts, thematic insights, real-life applications, common mistakes, critical perspectives, exercises, 7-day plans, reflection questions, takeaways & further reading
- [x] Verify public-domain editions/translations (*Meditations* — George Long 1862; *The Art of War* — Lionel Giles 1910) and flag unresolved modern/transitional rights (*Think and Grow Rich* 1937 + 7 modern copyrighted works) in `LibraryRightsRegistry`

### Batch G — Read to Execute & Seven-Day Practical Challenges
- [x] Implement `"Apply This Lesson"` editable preview flow (`Habit`, `Task`, `Focus`, `Routine`, `Journal`, `Goal`), duplicate detection via `book_applied_actions`, and explicit confirmation reusing existing ViewModel/Repository flows
- [x] Integrate per-book 7-Day Action Plans with existing `GuidedProgramEngine` + `guided_program_enrollments` (editable actions, start date, daily check-in, pause/resume/leave, completion summary)

### Batch H — Reading Insights & Knowledge Sharing
- [x] Implement `LibraryStatsEngine.kt` (books started/completed, genuine active reading minutes pausing on background/lock/inactivity, active days, highlights, reflections, applied lessons, optional daily reading goal)
- [x] Implement `KnowledgeCardGenerator.kt` & `KnowledgeCardSheet.kt` extending `ExecutionFlexCardGenerator` formats (`Story 9:16`, `Square 1:1`, `Portrait 4:5`), book attribution, reading theme colors, optional branding, preview, and explicit consent for personal reflections

### Batch I — Database, Backup & Privacy Integration
- [x] Add Room v8 entities (`BookReadingStateEntity`, `BookHighlightEntity`, `BookBookmarkEntity`, `BookReadingSessionEntity`, `BookAppliedActionEntity`), DAOs, and non-destructive `MIGRATION_7_8`
- [x] Add reader preferences to `AppSettings` / `PreferencesRepository`
- [x] Extend `SelectiveFieldProtector` & `BackupManager` (encrypted, unencrypted, legacy compatibility, missing book tolerance, version upgrades, transactional restore, excluding bundled book text & transient reader UI state)

### Batch J — Performance Audit, Regression Tests & Visual Previews
- [x] Verify lazy loading, bounded 2-book cache, bounded adjacent-page rendering, zero Home startup decoding, and no continuous animations/workers
- [x] Add unit & Robolectric regression tests (`P1b1009aLibraryTest.kt`) covering Part 22 requirements + `MIGRATION_7_8`, and update v8 migration assertions in `P1b1004FocusAndBackupTest.kt` and `Phase7RegressionAndStressTest.kt`
- [x] Add Compose instrumentation tests (`P1b1009aLibraryInstrumentationTest.kt`) covering Part 22 reader interactions
- [x] Generate 18 visual previews under `previews/p1_b10_0_9a/` (rendered mockups using bundled `Inter` & `Source Serif 4` fonts since no local JDK/Android SDK/emulator is installed in the sandbox)
- [x] Static cross-checks & compressed asset budget audit (74.2 KB deflate-9 asset delta = 9.6% of 790,331 B remaining APK budget)

## Verification Environment Note
- This sandbox environment does not include `gradlew`, JDK, Android SDK, or an Android emulator, so `./gradlew testDebugUnitTest`, `./gradlew testReleaseUnitTest`, `./gradlew lintRelease`, and connected instrumentation tests were **not** executed locally and remain to be run in CI/Android Studio.
- Static verification performed locally in sandbox:
  - Full JSON schema, section count (15 sections/book), 7-day plan, apply-action, and reading-time audit across `catalog.json` + all 10 `books/*.json` (`202,688` B uncompressed, `75,932` B deflate-9 compressed).
  - Cross-file symbol, import, Room `MIGRATION_7_8` column/index parity, `BackupManager` field/encryption parity, and `ExecutingViewModel` call-site verification across all new and modified Kotlin files.
