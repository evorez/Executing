# P1 leftovers + P6 (Smart Productivity) — source walk + rating

Date: 2026-12-24 · Branch `arena/c10a585d-executing`
Rule: every tick carries `path:line`; every open item carries a written reason.

Result: **P1 → 43 done / 8 open** (was 39/12) · **P6 → 27 done / 13 open** (was 0/40).

---

## P1 — what the four ticks actually prove

| Item | Evidence | Limit |
|---|---|---|
| Sign-out lockdown verification | `CloudAccountController.signOut()` (`:1317`): cancels that account's backup work, clears its credential store, invalidates the Drive token, deletes the cached avatar, clears account metadata, `ReminderScheduler.cancelAll`, `WidgetRefresher.refreshAll`, then `lockDown()` + `restartProcess()` | static only — no phone run |
| Device reboot recovery | `BootTimezoneReceiver` (`ReminderScheduler.kt:1399`) on BOOT_COMPLETED / MY_PACKAGE_REPLACED: `recoverOnStart`, `rescheduleAll(force)`, `rescheduleFocusSchedules`, usage-sync + export worker re-arm, widget refresh, midnight refresh, `CloudBackupScheduler.reconcileSchedule` | static only — no reboot test |
| Independent package ID | `applicationIdSuffix` `.debug` / `.qa` (`app/build.gradle.kts`) | — |
| Independent application storage | different package ⇒ different sandbox; inside it each account has its own DB (`AccountWorkspace.databaseName()`) | — |

Still open in P1 (all need something this sandbox does not have): automatic backup runtime testing, snapshot retention verification (needs a real Drive run), Executing Dev variant verification, stable+dev simultaneous install, separate OAuth config, automatic dev checkpoints, `MigrationTestHelper` (blocked on Gradle schema export), stable release preservation.

## P6 — Smart Productivity

### 6.1 Brain Dump Inbox — 10 of 11

Quick Capture, Inbox, `splitMultilineCapture` (multiline), no mandatory date (`InboxItemEntity` only requires `content`), evening review (`shouldShowEveningReviewPrompt`, `ExecutingAppShell.kt:1029`), Today/Tomorrow sorting, convert to habit, move to Journal, `widget_quick_inbox_info.xml`, `InboxTileService`.
**Open:** exclude unsorted items from score — the engine has no score-exclusion concept.

### 6.2 Share to Executing — 7 of 9

`ShareReceiverActivity` + manifest `ACTION_SEND` / `SEND_MULTIPLE` (`text/plain`), WhatsApp text via the same payload, browser links via `extractSafeHttpUrl`, save to Inbox / create task / journal entry via `resolveShareDefaultDestination`, duplicate detection via `normalizeForComparison` + `findDuplicate`.
**Open:** notes import (no import path found), reading list (no `ReadingList` type anywhere).

### 6.3 Timetable — 10 of 20

`TimetableEntryEntity` (room, instructor, dayOfWeek, start/end minutes, effective window, reminder offset), `TimetableBatchEntity` + builder with day tabs, add-period dialog, `TYPE_TIMETABLE_CLASS` reminders, `deleteTimetableBatch`, semester window, multiple timetables.
**Open:** period-dialog alignment (visual, needs a screenshot), camera import, gallery import, offline OCR, English & Hindi recognition, subject detection, classroom detection, time-slot extraction, editable scan preview, conflict detection — **all ten are the same missing thing**: no ML Kit / OCR dependency and no image-picker flow in `ui/screens/timetable/`. That is one work item, not ten.

## Method

Two section-scoped edits (P1→P2 boundary, P6→P7 boundary), 31/31 replacements applied, diff→phase map says **0 ticks outside P1/P6**. Header counts recomputed from the checkbox census: P1 43+8+6 = 57 ✓, P6 27+13 = 40 ✓.

`preflight.py` PASS · totals **210 done / 420 open / 9 cancelled**.
Not compiled: no JDK in sandbox; docs-only batch.
