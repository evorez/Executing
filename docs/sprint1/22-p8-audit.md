# 22 — Why P8 read 0, and what it actually is

Date: 2026-12-24 · Branch `arena/c10a585d-executing` · Not pushed.

## The question

The roadmap showed `P8 — Journal & Routines · 0 done / 30 items`. Zero on a feature area that the
app visibly has.

## The answer: it was a bookkeeping zero, not a missing feature

Nothing had ever been ticked because nobody had walked the 30 items against the source. The code
was there. After checking each item against a file and line, **21 of 30 are built**, with evidence
written next to the tick in `docs/ROADMAP-CHECKLIST.md`.

| # | Item | Evidence |
|---|---|---|
| 1 | Voice Note interface | `ui/screens/journal/VoiceJournalComponents.kt:100` |
| 2 | Pause / Resume | `VoiceJournalRecorder.kt:133` `pause()`, `:148` `resume()` |
| 3 | Playback | `platform/journal/VoiceJournalPlayer.kt` |
| 4 | Live waveform | `VoiceJournalComponents.kt:373-377` `VoiceWaveformStrip` |
| 5 | Encrypted local storage | `VoiceJournalStorage.kt:85-91` AES-256-GCM via Keystore |
| 6 | Audio backup | `BackupManager` + worker `voiceJournalIncludeInBackup` |
| 7 | Markdown file export | `MarkdownExportEngine.kt` + `MarkdownExportWorker.kt` |
| 8 | Obsidian compatibility | folders `Daily/Journal/Weekly/Monthly`, `type` frontmatter |
| 9 | Custom destination folder | `MD_EXPORT_URI` SAF tree |
| 10 | Automatic daily export | `MD_AUTO_EXPORT_ENABLED` + `syncSchedule` at app start |
| 11 | Weekly/monthly export | `buildWeeklyReviewDoc`, `buildMonthlyReviewDoc` |
| 12 | YAML frontmatter | `MD_INCLUDE_FRONTMATTER` + `type` key |
| 13 | Optional journal inclusion | `MarkdownExportScope` (journal is a scope, not a requirement) |
| 14 | Existing notes protection | `MarkdownSafStorage.kt:100` `conflictName` before `createDocument` |
| 15 | Guided Routine demonstration | `GuidedRoutineEngine` + `GuidedRoutineForegroundService` + `RoutinesScreen` |
| 16 | Individual step timers | `stepAccumulatedMs`, `currentStepRemainingSeconds` |
| 17 | Automatic next step | `autoNextStep`, `stepTimerExpired` |
| 18 | Pause/Skip/Previous | engine `pause`/`resume`/`skipCurrentStep`/`previousStep` + service actions |
| 19 | Extend duration | `addExtraSeconds()` / `extraStepSeconds` |
| 20 | Lockscreen controls | notification `ACTION_PAUSE_RESUME` / `ACTION_SKIP`, refreshes while paused |
| 21 | Linked habit progress | `completedHabitIds`, `creditedDurationSecondsByHabit` |

## What is genuinely not built (9 left open)

| Item | State |
|---|---|
| Recording verification | code complete, never recorded on a device |
| Mood and tags | partial: entry-level mood exists (`JournalEntryEntity.moodLevel`, `DiaryEntryMetaEntity.moodIntensity`), the voice note itself has **no tags column** |
| Offline transcription | **missing** — no `SpeechRecognizer`, no recognizer anywhere in the tree |
| Audio trimming 💎 | **missing** |
| Custom templates 💎 | **missing** — markdown templates are fixed, only the scope is configurable |
| Step-by-step routine verification | code complete, never driven on a device |
| Voice announcements 💎 | **missing** — no `TextToSpeech` in the repo |
| Ambient sounds 💎 | **missing** for routines (focus has `AF_AMBIENT_*`, tied to KI-001) |
| Completion summary | not found as a session-end screen; `RoutinesScreen` only shows "N of M steps complete today" |

## A mistake caught while doing this

The first tick pass replaced the **first** occurrence of `- [ ] Lockscreen controls`, which lives in
**P5 (Focus)**, not P8. A diff-to-phase check caught it; that P5 line was restored to `[ ]` and the
P8 item was ticked inside its own section. Lesson recorded: scope every checklist edit to its
section, then verify with a phase mapping of the diff — a plain string replace is not safe on a
file with repeated item names.

## Method for the next phase

Same walk, phase by phase: read the item, find the file, tick with `path:line`, and leave the item
open with a reason when the code is not there. That turns a roadmap into a measurement instead of
a mood.
