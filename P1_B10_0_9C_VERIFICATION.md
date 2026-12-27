# Phase P1-B10.0.9C Verification & Hardening Log

- **Branch:** `arena/bce92a81-executing`
- **Base Commit:** `25241d278fb723970dbb08bcd3df9fb44fc4a55a`
- **Date:** 2026-12-11
- **Protected App Baseline:** `applicationId = in.evorez.executing`, `versionCode = 19`, `versionName = 1.0.0.3`, `minSdk = 26`, `targetSdk = 35`

---

## 1. Complete Audit Findings & Corrective Fixes Implemented

### Part 1 — 30-Book Editorial Quality, Word Counts & Provenance Research
- **Audit Finding:** All 30 books in `app/src/main/assets/library/books/*.json` and `P1_B10_0_9B_BOOK_RESEARCH.md` previously contained genuine publisher/ISBN/URL metadata, zero duplicate paragraphs, zero placeholder markers, and honest `RightsReviewStatus` annotations (`PUBLIC_DOMAIN_VERIFIED` for *Meditations* and *The Art of War*; `PUBLIC_DOMAIN_VERIFY_EDITION` for *Think and Grow Rich* / *The Richest Man in Babylon* / *How to Win Friends*; `COPYRIGHTED_COMMENTARY_OWNER_REVIEW` for the remaining 25 titles). However, each book previously stored only **1** `BOOK_SUMMARY` section (`s04_summary`, 732–876 pure `BOOK_SUMMARY` words), below the 5-section / 1,250+ pure `BOOK_SUMMARY` word floor, and `P1b1009bLibraryAndProgramsTest.kt` referenced stale field names (`it.type == BookSectionType.SUMMARY`).
- **Fix Applied:**
  - Expanded every single one of all **30 books** to **5 dedicated `BOOK_SUMMARY` sections** (`s04_summary`, `s04_2_summary`, `s04_3_summary`, `s04_4_summary`, `s04_5_summary`) with tailored, book-specific prose (zero boilerplate templates, zero duplicate paragraphs, zero placeholder text).
  - Verified pure `BOOK_SUMMARY` word counts across all 30 books: **1,256–1,325 words** (all >= 1,250); Deeper depth totals **2,347–2,832 words** per book.
  - Synchronized `app/src/main/assets/library/catalog.json` (`quickWordCount`, `standardWordCount`, `deeperWordCount`, and reading minute estimates) cleanly; total library assets measure **882,670 B** raw / **323,358 B** compressed.
  - Fixed `P1b1009bLibraryAndProgramsTest.kt` (`it.sectionType == BookSectionType.BOOK_SUMMARY`) and `P1b1009aLibraryTest.kt` (`sections.size >= 15`).

### Part 2 — Pagination Engine & `TextMeasurer` Integration
- **Audit Finding:** `BookReaderScreen.kt` previously passed `measureParagraphLines = null` to `BookPaginationEngine.paginate`, and `BookPaginationEngine.paginate` risked a non-advancing loop if `currentSlices.isEmpty()` coincided with `linesFit < 2` or `splitEnd <= 0` on tiny viewports or oversized fonts; `chromeReserve` (`64dp`) also underestimated `PhysicalBookPageContent` chrome height (`~85dp`).
- **Fix Applied:**
  - Added `MeasuredTextLayout` and `measureLayout` callback to `BookPaginationEngine.paginate(...)`, updated `chromeReserve` to `92f * density`, and guaranteed forward cursor progress (`splitEnd >= 1` when `currentSlices.isEmpty()`, plus `adjustSplitForUnicode` preserving surrogate pairs and combining marks).
  - Wired Compose `rememberTextMeasurer()` inside `BookReaderScreen.kt` using the exact body and heading `TextStyle`s (`fontFamily`, `fontWeight`, `fontSizeSp`, `lineSpacingMultiplier`, `textAlign`) to measure exact line breaks and fitting character offsets.
  - Added `paginationEngine_handlesTinyViewportHugeFontLongWordAndMeasureLayoutWithoutLoop` unit test covering narrow viewports, 30sp fonts, unbroken 100+ char words, Unicode accents/emoji, and `measureLayout`.

### Part 3 — Immersive Reader, Fullscreen, Brightness & Keep-Awake Restoration
- **Fix Applied:**
  - Implemented true fullscreen immersive system-bar toggling via `WindowCompat.getInsetsController(window, view)` (`hide(WindowInsetsCompat.Type.systemBars())` when controls are hidden; `show(...)` when controls appear; `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`).
  - Captured entry `screenBrightness` and `FLAG_KEEP_SCREEN_ON` once on reader mount and restored both alongside system bars cleanly in `DisposableEffect` on exit.

### Part 4 — Reader Themes (`FOREST` Light Soft Green Paper + `PINE` Dark Green + `GLOW` Performance)
- **Audit Finding & Resolution:** Confirmed `ReaderThemeId.FOREST` is light soft green sage paper (`0xFFE4EDDF` paper, `0xFF203326` dark forest ink, `isDark = false`, WCAG contrast `>= 11:1`). Added `ReaderThemeId.PINE` ("Deep Pine", `0xFF0E1B16`, `isDark = true`, `contrast >= 10:1`) as the optional dark green theme in `LibraryModels.kt`, `LibraryCapabilityPolicy.kt`, `BookReaderTheme.kt`, and `KnowledgeCardSheet.kt`. `GLOW` uses static text `Shadow` without continuous animation loops.

### Part 5 — Persona Packs, Guided Programs & XP-Neutral Badges
- Verified all 4 extended persona packs (`entrepreneur`, `professional`, `mindfulness`, `self_improvement`) link cleanly to habits/routines, preserve `colorKey` in `OnboardingEngine.starterDraftsForPersonaPack`, and do not duplicate existing habits when explicitly linked.
- Verified `digital_detox` (21 days, 3 weekly recovery checkpoints) and `executor_90` (90 days, 6 15-day phase recovery checkpoints) and XP-neutral `ProgramCompletionBadges` (`xpDelta == 0`, idempotent `reward_ledger`).

### Part 6 — Room Migrations & Portable Encrypted Backup Integrity
- Added explicit `roomMigration5To8_preservesExistingRowsAcrossV5V6V7V8Chain` (`v5 -> v6 -> v7 -> v8`) alongside existing `v6 -> v7` and `v7 -> v8` migration suites.
- Added `encryptedPortableBackup_preservesLibraryAndProgramsRoundTrip` verifying PBKDF2/AES-GCM encrypted export/decrypt/restore preserves highlights, bookmarks, applied actions, guided program enrollments, XP-neutral badges, and reader preferences without duplicating bundled book assets.

### Part 7 — RAM & Performance Hardening
- Keyed the 1-second active reading tracker `LaunchedEffect(bookId, isLifecycleResumed)` so zero timer coroutines wake while paused or backgrounded.
- Debounced `saveBookAnchor` DB writes (`delay(450L)`) on rapid page flips and vertical scroll `snapshotFlow`, flushing any pending anchor immediately on dispose.
- Verified bounded 2-book LRU cache (`LibraryCatalogRepository.MAX_CACHED_BOOKS == 2`) plus `ExecutingApplication.onTrimMemory` / `onLowMemory` eviction hooks, and non-animated paper grain (`160` static dots, disabled in `liteMode`).
- Note: Actual device RAM/CPU/FPS profiling and Android runtime `androidTest` execution require a physical device or emulator outside this Linux sandbox and are explicitly disclosed as pending hardware verification.

---

## 2. CI, APK Verification & Artifact Tracking (Updated After Push & Workflows)

- Pending Git commit/push to `arena/bce92a81-executing`, `android-build.yml` (`combined_verification`), and `release-unsigned-offline.yml` run inspection.
