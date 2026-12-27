# PHASE P1-B10.0.9B CHECKLIST — REAL SELF-HELP BOOK LIBRARY, RESEARCHED EDITORIAL SUMMARIES, ADVANCED PROGRAMS & READER QUALITY IMPROVEMENTS

**Branch:** `arena/bce92a81-executing`
**Verified Baseline:** `dbd6789` (with P1-B10.0.9A implemented in workspace)
**Pre-Phase 9B Checkpoint:** `/tmp/pre-p1-b10-0-9b-checkpoint.tar.gz`

## Protected Baseline Invariants
- `applicationId = in.evorez.executing`, `versionCode = 19`, `versionName = 1.0.0.3`, `minSdk = 26`, `targetSdk = 35`
- Baseline APK size: `9,209,668` bytes | Max target: `9,999,999` bytes
- Measured P1-B10.0.9B `assets/library/` size: `746,407` B raw / `280,735` B Deflate-9 (~200 KB delta over P1-B10.0.9A; well under `9,999,999` B APK cap)
- Zero new permissions (no `INTERNET`, no `WRITE_SETTINGS`), zero external runtime APIs, zero telemetry, zero paid dependencies
- Room v8 preserved cleanly; immutable bundled book content never duplicated inside personal backups
- Workspace-only execution (no push, merge, CI dispatch, release artifact builds, signing, or version increment)

---

## Execution Batches

### BATCH A — Safety, Checkpoint & Existing 10-Book / Reader Audit
- [x] Inspect git status and preserve uncommitted P1-B10.0.9A workspace changes
- [x] Save recoverable checkpoint `/tmp/pre-p1-b10-0-9b-checkpoint.tar.gz` (51 MB)
- [x] Audit existing 10 book JSONs (`629w–968w` summary-only; all below Part 3 minimum 1,250 summary words)
- [x] Audit existing reader (`BookReaderScreen`, `BookPageCurlCanvas`, `BookReaderTheme`, `BookReaderSheets`, `BookCoverArtwork`), Persona Packs (`BuiltInTemplates`, `OnboardingV2Catalog`), Guided Programs (`GuidedProgramCatalog`, `GuidedProgramEngine`), and Rewards (`RanksAndRewardsScreen`, `RewardLedgerEntryEntity`)
- [x] Create `P1_B10_0_9B_CHECKLIST.md`

### BATCH B — Live Internet Research & Upgrade Existing 10 Books (Books 01–10)
- [x] Conduct live internet research (`web_search`/`fetch_page`) for all 30 titles across official author/publisher sites, Wikipedia/bibliographic sources, authorized previews, reputable reviews, academic commentary, and verified public-domain editions
- [x] Create and maintain `P1_B10_0_9B_BOOK_RESEARCH.md` recording title, author, publication details, consulted sources + URLs, verified concepts, limitations, rights-review status, word counts, and reading durations
- [x] Upgrade all 10 existing books (`atomic_habits` flagship + remaining 9) to >= 1,250 summary-only words (`1250w–1442w` summary excl. critical), 5+ editorial summary sections, 5+ learning outcomes, 5–10 key principles, 3+ real-life examples, common mistakes, critical perspective, 3+ exercises, 7-day plan, apply Habit/Task/Focus actions, 3+ reflection questions, takeaways, and further reading

### BATCH C — Research & Author Books 11–20
- [x] Author books 11–20 (`indistractable`, `getting_things_done`, `subtle_art`, `mindset`, `courage_to_be_disliked`, `thinking_fast_and_slow`, `mountain_is_you`, `power_of_now`, `rich_dad_poor_dad`, `richest_man_in_babylon`) meeting all Part 3–7 editorial & factual-accuracy standards

### BATCH D — Research & Author Books 21–30 & Quality Audit
- [x] Author remaining books (`cant_hurt_me`, `discipline_is_destiny`, `the_one_thing`, `essentialism`, `almanack_of_naval_ravikant`, `zero_to_one`, `48_laws_of_power`, `how_to_win_friends`, `ikigai`, `ego_is_the_enemy`) and build full 30-book `catalog.json` + `LibraryRightsRegistry.kt`
- [x] Run programmatic + manual content quality control across all 30 books (zero duplicate paragraphs, zero invented quotes/stats, accurate summary-only word counts >= 1,250w, balanced financial/psychology/philosophy/power framing, 6 books per `BookCategory`)

### BATCH E — 30 Original Book Covers & Reader Quality Improvements
- [x] Upgrade `BookCoverArtwork.kt` with 30 distinct procedural Canvas + typography cover compositions matching every `coverSpec.motifKey` (spine crease, paper edges, bottom contrast scrim, readable at shelf size)
- [x] Fix Part 10 theme & `CustomReaderTheme` fidelity (`BookReaderTheme.kt`, `BookReaderSheets.kt`): `GLOW` white-on-black luminous glow rendering, `FOREST` high-contrast sage palette, `headingColor`, `glowColor`, `glowIntensity`, `customHighlightColor`, `paperTextureIntensity`
- [x] Implement Part 11 real individual-word & partial-sentence text selection (`BookReaderSelectionSupport.kt`, `BookReaderScreen.kt`): `TextLayoutResult.getOffsetForPosition` word hit-testing, draggable start/end selection handles, multi-word highlight/note/copy/apply/color-edit/remove, system `ACTION_PROCESS_TEXT` / dictionary lookup, zero page-turn gesture conflicts, anchor preservation across pagination/theme/font changes
- [x] Verify `BookPageCurlCanvas.kt` finger-following curl physics, previous-page reveal, gesture reversal, `curlAnim.isRunning` double-turn guard, Reduced Motion fallback, and Slide/Fade/None modes

### BATCH F — Four Advanced Persona Starter Packs
- [x] Add `ENTREPRENEUR`, `PROFESSIONAL`, `MINDFULNESS`, and `SELF_IMPROVEMENT` starter packs to `BuiltInTemplates.kt`, `OnboardingEngine.kt`, `TemplatesScreen.kt`, and expandable onboarding selection in `OnboardingInteractiveV2Pages.kt` (preserving 6 initial Step 3 cards)
- [x] Support individual selection, editable names/targets/schedules, custom icons/colors (`colorKey`), duplicate prevention, transactional import, and explicit existing habit linking (`linkedHabitIdsByItemName`) in `ExecutingRepository.kt` / `ExecutingViewModel.kt` / `TemplatesScreen.kt`

### BATCH G — 21-Day Digital Detox & 90-Day Executor Challenge
- [x] Upgrade `GuidedProgramCatalog.kt` & `GuidedProgramEngine.kt` to support variable stage durations (`stageDays`, `stageLabelPrefix`) & per-day individual missions cleanly while preserving existing 30/66-day programs
- [x] Implement **21-Day Digital Detox** (`3×7d` stages, 21 distinct daily missions, Focus launch, zero automatic app blocking or medical claims)
- [x] Implement **90-Day Executor Challenge** (`6×15d` phases, 90 distinct missions, weekly/phase checkpoints & timeline, adjustable intensity, Focus integration, recovery days, reflections, completion summary, pause/resume/restart/leave)

### BATCH H — Program Completion Badges & Rewards Integration
- [x] Create original lightweight Canvas program completion badges (`ProgramCompletionBadges.kt`, `ProgramBadgeArtwork.kt`) for all 10 catalog programs and dynamic `book_challenge_*` 7-day learning challenges
- [x] Store idempotent badges in `reward_ledger` (`xpDelta = 0`, separate from Discipline Ranks, zero permanent Premium entitlements) + shareable PNG badge card + display in `RanksAndRewardsScreen.kt` (`Badges` tab) and `GuidedProgramsSection.kt`

### BATCH I — Storage, Performance, Privacy, Backup & Automated Tests
- [x] Verify Room v8 compatibility, personal backup round-trip (`BackupManager.kt`) preserving book progress/highlights/bookmarks/programs/badges without duplicating bundled book assets, and 2-book LRU lazy loading (`LibraryCatalogRepository.kt`)
- [x] Measure exact compressed asset size (`746,407` B raw / `280,735` B Deflate-9) vs `9,999,999` B APK cap
- [x] Add automated tests (`P1b1009bLibraryAndProgramsTest.kt`, `P1b1009bReaderSelectionInstrumentedTest.kt`) and align `P1b1007PersonalGrowthTest.kt` / `P1b1009aLibraryTest.kt` / `P1b1009aLibraryInstrumentationTest.kt`
- [x] Generate updated visual mockup previews (`previews/p1_b10_0_9b/`) clearly labeled as rendered mockups and complete static verification across all 27 touched Kotlin files & 30 JSON books
