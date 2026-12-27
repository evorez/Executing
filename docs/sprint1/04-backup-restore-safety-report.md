# P1.3 — Backup & restore safety hardening

Branch `arena/cf5b18be-executing` · signed commit **`1445194167497711fd019e9a37f588c26990a27f`** ·
version **1.0.0.5 / versionCode 21** · package `in.evorez.executing` · Room v10, Option B isolation intact.

Everything below is **compile-verified and unit-test-verified only** (lint + both unit-test variants).
No device or emulator was available, so no runtime behaviour claimed here has been observed.

---

## 0. Change-by-change status

| # | Requirement | Status |
| --- | --- | --- |
| 1 | Strict validation before any write; audit checksum ordering; clear rejections; log for diagnostics | **Done** — validation already ran before any data touch (`restoreFromJson` validates first, before the lifecycle mutex and before any DAO call). Every rejection now goes through `reject()`, which logs the reason and surfaces it verbatim in the UI |
| 2 | Preview before commit (date, creating app version, counts, target account, merge vs replace, typed confirm) | **Done** — new `RestorePreviewDialog`; backups now carry an optional `appVersionName` (old backups decode fine) |
| 3 | Transactional restore + pre-restore snapshot + staged attachments + crash recovery | **Done** — the restore was already a single Room transaction with an encrypted `PendingRestoreJournal` that auto-recovers on next launch; attachments are now written to `cacheDir/restore_stage_*` and only moved into the workspace **after** the DB commit; stale staging is swept at the start of the next restore |
| 4 | Duplicate prevention on merge, stated conflict rule, idempotent re-merge | **Done** — new pure `RestoreMergePlanner` (7 unit tests, see §4) |
| 5 | Auto-restore only into its own account; manual restore stamps the bound account; no foreign accountId | **Verified unchanged** — auto-restore already requires `signedInAccountKey == targetKey`; `accountId` is `@Transient`, so every restored row defaults to the currently bound account; merge keeps the local binding and never imports a foreign one |
| 6 | Weak-password warning (allow), old backups still restorable, honest restore status | **Done** — explicit under-8-character warning (non-blocking), plus `RestorePhase` (IDLE/PARSING/PREVIEWING/RESTORING/SUCCESS/FAILED) and failure messages that state your data was left untouched |
| 7 | Gate green, bump, pure FF, signed dispatch | **Done** — see §5 |

---

## 1. Files modified

```
app/src/main/java/in/evorez/executing/data/backup/RestoreMergePlanner.kt      NEW  merge rules, pure logic
app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt           RestoreMode, reject() diagnostics,
                                                                                  appVersionName, staging, merge wiring
app/src/main/java/in/evorez/executing/platform/journal/DiaryMediaStorage.kt  stagingDir parameter
app/src/main/java/in/evorez/executing/platform/journal/VoiceJournalStorage.kt stagingDir parameter
app/src/main/java/in/evorez/executing/ui/screens/settings/BackupRestoreScreen.kt  preview dialog, merge/replace,
                                                                                  typed REPLACE, weak-password warning,
                                                                                  restore phases
app/src/main/java/in/evorez/executing/ui/ExecutingViewModel.kt               restore mode parameter
app/src/main/java/in/evorez/executing/ui/navigation/ExecutingAppShellRoutes.kt  mode wiring
app/src/test/java/in/evorez/executing/P13RestoreMergePlannerTest.kt          NEW  7 merge-rule tests
app/src/test/java/in/evorez/executing/P1b1008ExperienceOverhaulTest.kt       version pin 1.0.0.5 / 21
app/build.gradle.kts                                                         versionName 1.0.0.5, versionCode 21
docs/sprint1/04-backup-restore-safety-report.md                              this file
```

Not touched: file-per-account isolation, auto/cloud backup system, legacy import flow, Google Sign-In,
DAOs' query text, themes, Premium enforcement.

## 2. Commits

| Commit | What |
| --- | --- |
| `f6bb14d` | P1.3 implementation (Changes 1–7) |
| `e99d8d3` | `android.util.Log` import for diagnostics |
| `87ab03b` | test fixture fix (`PersonalTrackerEntity.name`, `AppSettings` package) |
| `1445194` | diagnostics guarded so plain JVM unit tests (no `android.util.Log`) pass — **the signed commit** |

## 3. How restore is protected now

```
file picked
  └─ readBoundedBackupUtf8          size ceiling, empty file
  └─ validateAndPreview             app tag, schemaVersion range, checksum (raw + re-serialised),
     │                              duplicate-ID / invalid-date / orphan-reference checks
     │                              → any failure: reject() + log, ZERO data touched
  └─ RestorePreviewDialog           date, creating app version, counts, attachments size, target account,
                                    MERGE (default) vs REPLACE (requires typing REPLACE)
  └─ restore (one mutex, one transaction)
       ├─ pre-restore snapshot (all 36 tables + settings) → encrypted journal on noBackupFilesDir
       ├─ attachments decoded into cacheDir/restore_stage_*  (NOT the workspace)
       ├─ Room transaction: clear (REPLACE) or merged union (MERGE), then insert
       ├─ commit
       ├─ staged attachments moved into the per-account attachment folder
       ├─ journal phase flip → settings applied → journal deleted
       └─ on any failure: transaction rolls back, staging discarded; if the process dies,
          the journal is replayed on next launch (DB + settings restored, or completed if the
          DB had already committed)
```

## 4. Change 4 — the conflict rule I chose (stated explicitly)

| Entity | "Already exists" identity | Conflict winner |
| --- | --- | --- |
| Habit | normalised name + start date + schedule type + days mask | newer `createdAtMillis` |
| Task | normalised title + date | newer `createdAtMillis` |
| Journal entry | date + normalised title | newer `updatedAtMillis` |
| Tracker | tracker key | **the device always wins** (a built-in tracker's unit/target is never imported over) |
| Habit log | habit + date | newer `updatedAtMillis` |
| Tracker log | tracker + date | newer `updatedAtMillis` |
| Goal / Milestone | title (+ horizon / goal) | newer `createdAtMillis` (milestones keep local completion state) |
| Routine | name + days mask | newer `createdAtMillis` |
| Notebook | slug, else title | newer `updatedAtMillis` |
| Reward | reward id | newer `updatedAtMillis` |
| Everything else | exact content equality (id ignored) | existing kept |

Why this rule set: content identity (not the backup's database id) is what makes a second merge a
no-op, and "newer wins on conflict" resolves genuine edits without ever resurrecting a deleted
duplicate. When a conflict is won by the backup, the **local id is kept**, so every foreign key
(habit logs, milestones, routine steps, attachments) still points at the right row. New rows get ids
above the local maximum. Settings, App Lock and the account binding are never taken from a merge.

Proven by `P13RestoreMergePlannerTest`: merging the same file twice adds 0 records; an identical
habit arriving with a different id does not duplicate; a newer incoming journal entry replaces content
but keeps the local id; local tracker configuration survives; merge never replaces local settings.

## 5. Verification

| Check | Result |
| --- | --- |
| Pre-release gate run [`51669358679`](https://github.com/evorez/Executing/actions/runs/51669358679) on `1445194` — `lintRelease` | **success** (first attempt failed on a dependency-resolution flake, `Could not resolve releaseUnitTestCompileClasspath`; the rerun of that job passed with no code change) |
| Same run — `testDebugUnitTest` | **success** |
| Same run — `testReleaseUnitTest` | **success** |
| New tests | 7 / 7 in `P13RestoreMergePlannerTest` |
| Fast-forward `arena/bce92a81-executing` | `c67c0e1 → 1445194`, verified **0 ahead / 35 behind** before pushing — no force |
| Signed release dispatch | `release-official-signed.yml` from protected `main`, `source_commit=1445194…`, `SIGN_OFFICIAL_RELEASE` |
| Previous signed release (1.0.0.4, `c67c0e1`) | **success** end-to-end — both jobs green after your approval |

## 6. Honest limits — what needs your device

1. **Nothing here has been run.** No emulator or device exists in this environment; the only runtime
   evidence is the unit-test suite.
2. **Merge on real data** is the least certain area: the planner is unit-tested with synthetic
   entities, but a real library of habits/logs/timetable rows has combinations I could not synthesise.
3. **Staged attachments**: if the process dies between the DB commit and the file move, the DB is
   committed and some media may be missing. Metadata rows survive with the existing
   "missing media tolerated" behaviour (size 0) rather than failing the restore.
4. **Pre-restore snapshot** is the encrypted logical journal (all 36 tables + settings), not a raw
   copy of the SQLite file. A raw copy of an open WAL database can be inconsistent, so the logical
   snapshot is the safer recovery source — and it is what `recoverPendingRestoreIfNeeded` replays.
5. Restore **replace** into a workspace also resets the seeded built-in trackers' values to the
   backup's; App Lock stays local by design.

## 7. Physical-device checklist

1. **Valid backup restore (merge).** Sign in as A, create 2 habits, 1 task, 1 journal entry, 1 diary
   photo. Backup now → delete one habit → restore the file → choose **Merge** → the deleted habit
   returns, the other records are untouched, no duplicates appear in the lists.
2. **Valid backup restore (replace).** Same file → restore again → choose **Replace**, confirm the
   button stays disabled until you type `REPLACE` → after restore the app contains exactly the
   backup's content, and the typed confirmation was required.
3. **Corrupt file.** Make a copy of a backup and (a) truncate it to half its size, (b) change one
   character inside `"data"`, (c) delete `checksumSha256`. Each attempt must show a clear reason
   ("invalid format" / "integrity check failed (checksum mismatch)" / "missing checksum") and leave
   every record and attachment untouched. `adb logcat -s BackupManager` should show the reason.
4. **Kill mid-restore.** Start a **Replace** restore of a backup with several diary photos and kill
   the app (`adb shell am force-stop in.evorez.executing`) while it is restoring. Reopen: the app must
   come back with **either** your old data **or** the restored data — never a mix, never an empty
   database. Check `adb shell run-as in.evorez.executing ls no_backup/` for
   `executing_pending_restore.json` being cleaned up.
5. **Merge twice (idempotency).** Merge the same backup twice in a row. Counts before the second
   merge and after it must be identical (no duplicate habits, tasks, journal entries or trackers).
6. **Restore into a different account.** Sign out of A, sign in as B, restore A's backup manually →
   it must land in B's workspace (B's own file), with no trace of A's workspace being touched. Then
   sign back into A → A's data must be exactly as it was before.
7. **Auto-restore account safety.** With A's Drive backup present, sign in as B and let discovery
   run → nothing is restored into B and no error dialog appears. Sign back in as A → the restore
   offer appears for A.
8. **Weak password.** Create an encrypted backup with a 6-character password → the app must warn but
   still allow it; the created file must restore with that password.
