# Account isolation — Option B (file-per-account) implementation report

Branch `arena/cf5b18be-executing` · tip `2c2e29c` (base `df90185`) · version **1.0.0.3 / 19** · Room **v10**.

**Owner decision recorded here: OPTION B — one Room database file per account.** Option A (adding
`WHERE accountId = :x` to all 178 `@Query` methods and threading an account through 361 call sites) is
**cancelled**. Isolation does not depend on query filtering; it depends on which database *file* the
process has open. The v10 `accountId` column stays exactly as it is — the migration, the sentinel
`UNCLAIMED_LOCAL`, the indexes and the SQL defaults are unchanged — because the legacy-import flow and
the export contract still use it.

---

## 0. Change-by-change status

| # | Requirement | Status |
| --- | --- | --- |
| 1 | Stable account id, own DB file named with SHA-256 of the id, per-account attachment folder, new rows stamped with that workspace's account, one workspace at a time | **Implemented** — `AccountWorkspace.accountDatabaseName()` = `executing_acct_<sha256-token>.db`; attachments under `voice_journal/<token>/`, `diary_media/<token>/`; `AccountScope` stamps every insert |
| 2 | Sign in → bind workspace then open its DB; returning account keeps data; startup with a valid session binds automatically; no session → Login, no account DB opened; binding happens **before** the restore offer | **Implemented** — bind in `CloudAccountController.handleGoogleSignInOutcome` *before* `authorizeDriveAndDiscoverInternal`, then one controlled relaunch; the owed discovery/restore offer is resumed from the persisted `CHECKING` status on the next composition (`ExecutingAppShell`) |
| 3 | One-time legacy import dialog, accept → copy + re-stamp + copy attachments + record; decline → **permanent device-level flag, never prompt again for any account, ever**; never silently assign | **Implemented** — `LegacyDataImporter` + dialog in `ExecutingAppShell`; decline recorded in `AccountWorkspace.isLegacyImportDeclinedDeviceWide` |
| 4 | Sign-out = full lockdown, not deletion | **Implemented** — `SessionWorkspaceBinder.lockDown()`: cancel that account's cloud-backup work + all reminders, move pointer to the empty locked file, close every DB handle, request a widget repaint, relaunch to Login with a cleared back stack. **The account's DB file is never deleted.** |
| 5 | Export strips `accountId`; restore stamps the current account; auto-restore only same account; attachments carry no account path; manual/auto backup, retention, checksum verify unchanged | **Implemented** — `accountId` is `@Transient` on all 36 entities (never serialized, never decoded), restore therefore defaults to the bound account; `canonicalJson` accepts the legacy `accountId` key so older backups still restore; retention/checksum paths untouched |
| 6 | Workers/widgets/notifications verify a bound workspace, else abort touching no data | **Implemented** — guards in `CloudBackupWorker`, `MarkdownExportWorker`, `ReminderSyncWorker`, `ReminderReceiver`, `AlarmRingingService`, `InboxTileService`, `GuidedRoutineForegroundService`, widget snapshot + inbox reads |
| 7 | Compile with zero errors (debug + release + lint + unit tests, KSP); release artifact; commit/push incrementally | **Compile green** (see §4). Lint + unit tests: see §4 — *this is the one item still open at the time of writing.* |

---

## 1. How the mechanism works

```
sign in (Google, existing identity)
   └─ SessionWorkspaceBinder.bindAccount(accountKey)
        ├─ AccountWorkspace.bindAccount  → pointer = executing_acct_<token>.db
        ├─ ExecutingDatabase.closeAllInstances()
        └─ restartProcess()  (relaunch intent + killProcess after 350 ms)
              └─ fresh process: Application.onCreate → AccountScope.refresh()
                   └─ Room opens ONLY this account's file

sign out
   └─ SessionWorkspaceBinder.lockDown()
        ├─ cancel that account's backup work + reminders
        ├─ pointer = executing_locked.db (always empty)
        ├─ closeAllInstances(), widget repaint, relaunch to Login
        └─ the account's own file stays on disk, untouched

signed-out startup (reboot, no session)
   └─ pointer is the locked file → no account DB is opened; widgets render empty
```

Three workspace files exist and none is ever deleted:

| File | Meaning |
| --- | --- |
| `executing.db` | the pre-isolation (legacy) store, rows still `UNCLAIMED_LOCAL`. Never opened as a workspace |
| `executing_acct_<token>.db` | one isolated workspace per Google account (`token` = first 24 hex chars of SHA-256) |
| `executing_locked.db` | empty sandbox used while signed out |

Account identity comes from the existing signed-in key (`sha256("google_sub:<sub>")`, i.e. the Google
user id — not the e-mail, not a display name).

---

## 2. Files modified (this workstream only; `git diff --name-status 0d720df..HEAD`)

**New**

```
app/src/main/java/in/evorez/executing/data/workspace/SessionWorkspaceBinder.kt   bind / lockDown / controlled relaunch
app/src/main/java/in/evorez/executing/data/workspace/AccountScope.kt            process-wide account id for row stamping
app/src/main/java/in/evorez/executing/data/workspace/LegacyDataImporter.kt      one-time legacy import (rows + attachments)
.github/workflows/guard-compile.yml                                             fast compile gate with annotations
docs/sprint1/03-account-isolation-report.md                                     this file
```

**Modified**

```
app/src/main/java/in/evorez/executing/data/workspace/AccountWorkspace.kt        device-wide decline flag, attachment folder naming
app/src/main/java/in/evorez/executing/data/db/Entities.kt                       36 × accountId = AccountScope.currentAccountId, @Transient
app/src/main/java/in/evorez/executing/data/db/DatabaseMigrations.kt             MIGRATION_9_10, ACCOUNT_SCOPED_TABLES (36)
app/src/main/java/in/evorez/executing/data/db/ExecutingDatabase.kt              CURRENT_VERSION = 10, pre-upgrade snapshot, closeAllInstances
app/src/main/java/in/evorez/executing/data/cloud/CloudAccountController.kt      bind before discovery; lockDown + relaunch on sign-out
app/src/main/java/in/evorez/executing/ExecutingApplication.kt                   lock when unbound, AccountScope.refresh, session↔pointer reconcile, locked widget repaint
app/src/main/java/in/evorez/executing/ui/navigation/ExecutingAppShell.kt        resume owed discovery, one-time legacy import dialog
app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt              canonicalJson tolerates legacy accountId key
app/src/main/java/in/evorez/executing/data/cloud/CloudBackupWorker.kt           abort when no workspace is bound
app/src/main/java/in/evorez/executing/platform/export/MarkdownExportWorker.kt   abort when no workspace is bound
app/src/main/java/in/evorez/executing/platform/notifications/ReminderScheduler.kt  worker + receiver guards
app/src/main/java/in/evorez/executing/platform/notifications/AlarmRingingService.kt stop a ring that outlived a sign-out
app/src/main/java/in/evorez/executing/platform/inbox/InboxTileService.kt        locked tile instead of a DB read
app/src/main/java/in/evorez/executing/platform/routines/GuidedRoutineForegroundService.kt  stop when unbound
app/src/main/java/in/evorez/executing/platform/journal/VoiceJournalStorage.kt   per-account attachment folder
app/src/main/java/in/evorez/executing/platform/journal/DiaryMediaStorage.kt     per-account attachment folder
app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt                locked snapshot, immediate repaint scheduler, inbox guard
app/src/test/java/in/evorez/executing/P1b1004FocusAndBackupTest.kt              v10 contract
app/src/test/java/in/evorez/executing/P1b101aBossRemovalRegressionTest.kt       v10 contract
app/src/test/java/in/evorez/executing/Phase7RegressionAndStressTest.kt          v10 contract + 36 scoped tables
.github/workflows/android-build.yml                                            job-level concurrency (stale matrix cancelled)
.github/workflows/build-debug-apk.yml                                          removed — release-only artifact path
```

Not touched: DAOs, `@Query` text, UI design, themes, Premium enforcement, signing workflows.

---

## 3. Commits (branch `arena/cf5b18be-executing`, all pushed)

| Commit | What |
| --- | --- |
| `fee4dd7` | v9→v10 `accountId` schema groundwork |
| `6b72d35`, `768dbfb` | schema-contract tests updated to v10 (migration chain, 36 scoped tables, opened DB version) |
| `46a3629` | first evidence table in this report |
| `42ebeb2` | **Option B binding**: bind after sign-in before discovery, lockDown on sign-out, startup reconcile |
| `11348d7` | extension-call fix + compile guard workflow |
| `a05fc6a` | composable capture fix |
| `3d5065e` | CI: release-only path, cancel stale matrices |
| `977d1e6` | **legacy import**, per-account attachments, `AccountScope` row stamping |
| `1ff5d2f` | sign-out stops account work; background components refuse unbound data |
| `56bf1d8` | guard placement fixes |
| `2c2e29c` | **backup payload account-agnostic**, restore stamps the bound account |

---

## 4. Verification — what is proven and what is not

| Check | Result |
| --- | --- |
| `compile_guard` run `51631897965` on `56bf1d8` — KSP + `compileDebugKotlin` + `compileReleaseKotlin` + `compileDebugUnitTestKotlin` | **success** (zero errors) |
| `compile_guard` run `51633592566` on `2c2e29c` (tip) — KSP + debug + release + unit-test sources | **success** (zero errors) |
| Full QA matrix (`lintRelease`, `testDebugUnitTest`, `testReleaseUnitTest`) on `2c2e29c` | *pending at the time of writing — this report is updated when the run finishes* |
| Release APK (`assembleRelease`, R8) | **success** — run `51633732162` on `2c2e29c`, artifact `executing-1.0.0.3-release-unsigned`, 10,597,932 bytes → https://github.com/evorez/Executing/actions/runs/51633732162/artifacts |
| Instrumented (`androidTest`) tests | **never executed** — no emulator/device in this environment |
| Any runtime behaviour of isolation, import, lockdown, widgets or backup round-trip | **never executed** — no device |

**Honest statement:** everything above is *compile-verified* at best. Nothing in Changes 1–6 has been
run on a device or emulator by me. The checklist in §6 is what proves it, and only you can run it.

### Known consequences you should expect on the device

1. **Sign-in relaunches the app.** A workspace switch cannot happen inside a live process, because
   Room, `ExecutingRepository` and `ExecutingViewModel` all hold the file handle for the process
   lifetime. So the post-login Drive discovery / restore offer appears on the *next* launch, not
   instantly. This is by design, not a skipped restore.
2. **First launch after the update** on an install that had data: the session exists, the pointer is
   reconciled to that account's new empty file, and the app relaunches once. The old data stays in
   `executing.db` and is offered by the import dialog.
3. **`INSERT OR IGNORE`** during import: rows whose primary key already exists in the account's file
   are skipped, so a second import cannot duplicate anything.
4. **Attachments** already stored at the old shared root remain there until the import copies them;
   after the import the account reads them from its own folder.

---

## 5. Best-effort risks (what I could not rule out by reading the code)

1. `LegacyDataImporter` uses raw `ATTACH DATABASE` on the live Room connection, with foreign-key
   enforcement disabled for the duration of the copy. If a device's SQLite build rejects the attach,
   the copy fails **and nothing is recorded** — the dialog is offered again. It never half-commits.
2. The legacy file may be older than v9. Columns missing there are filled with their defaults; a table
   that cannot be copied is skipped and logged (`adb logcat -s LegacyDataImporter`), never silently
   dropped from the account's own data.
3. `FocusSessionCoordinator` itself has no binding check; it is only reachable from the UI and from
   `ReminderReceiver`/`AlarmRingingService`, both of which are guarded. If you want belt-and-braces
   there too, say so and I will add it.
4. Widget mutations already had `requireUnlockedForWidgetMutation`; reads now short-circuit when
   unbound, but every one of the 31 providers was not individually re-read end to end.

---

## 6. Physical-device checklist (run this on the release APK)

Preparation: `adb install` the release APK; `adb logcat -s SessionWorkspaceBinder LegacyDataImporter`
in a second terminal. Have two Google accounts available (A = your normal account, B = any other).

1. **Isolation A→B.** Sign in with A → create 2 habits, 1 task, 1 journal entry, 1 voice note, 1 diary
   photo → Sign out (expect: back on the Google sign-in screen; Back does nothing) → sign in with B.
   **Expect:** completely empty app, no habit/task/journal/photo from A, no import dialog for A's data
   (A's data is neither legacy nor B's).
2. **Isolation B→A.** Sign out of B → sign in with A. **Expect:** all of §1's data back, exactly as
   left, including the photo and the voice note (offline access preserved: put the phone in airplane
   mode before this step).
3. **Legacy import — accept.** On a device that had data *before* this build: sign in with A → dialog
   "Import existing local data?" → **Import into this account**. Expect: old habits/tasks/journal
   appear, the old voice note and diary media still open, and
   `run-as in.evorez.executing ls databases/` still shows `executing.db` (copy, not move).
4. **Legacy import — decline, permanently.** Clear app data, create legacy-style data by installing
   the *previous* build first, then install this build and sign in → answer
   **"No, never ask again"** → sign out → sign in with **B** → **no dialog at all**. Sign out, sign in
   with A again → still no dialog. Wipe-and-reinstall resets it (it is a device preference), which is
   expected.
5. **Backup A → clear → restore into A.** As A: Settings → Backup now → export the JSON.
   `adb shell run-as in.evorez.executing grep -c accountId <exported file>` must print **0** (the
   payload carries no ownership field). Then clear app data, sign in as A, restore the file →
   record counts match the pre-backup preview, attachments still open, checksum verify passes.
6. **Auto-restore account safety.** With the Drive backup of A present: sign in with **B** and force a
   discovery/restore → **expect nothing is restored and nothing is merged** (B's workspace stays as it
   was). Then sign out and sign in with A → the restore offer appears again for A.
7. **Logout → widgets locked.** With A signed in and widgets on the launcher showing data: Sign out →
   **expect every widget to drop to its empty/locked state within a few seconds**, tapping a widget
   opens the sign-in screen, and no widget shows A's habit names or counts.
8. **Reboot with no login.** After signing out, reboot the phone → `adb logcat -s
   SessionWorkspaceBinder` shows no workspace bound, the app opens on the Google sign-in screen, no
   crash, no notification from A's reminders, and `adb shell run-as in.evorez.executing ls databases/`
   shows `executing_locked.db` in use (only `executing.db` and any `executing_acct_*.db` exist).
9. **Re-login after reboot.** Sign in with A → data intact, reminders re-scheduled (that is the point
   of `ReminderScheduler.cancelAll` on sign-out: they are rebuilt for the owning account).

---

## 7. Open questions

1. **Second account and the legacy store.** The decline flag is device-wide and permanent, exactly as
   you specified. So if A declines, B is never offered the legacy data — even though B might want it.
   Confirm that is intended (it matches the brief; I want it on record).
2. **Import dialog copy.** It currently says data is "copied, not moved" and offers two buttons:
   "Import into this account" / "No, never ask again". There is also a swipe/back dismissal that asks
   again on the next launch. Say the word if you want the wording or that third state changed.
3. **Locked workspace notification.** A reminder that fires for a signed-out account is dropped
   silently (no notification). If you would rather see "Sign in to see your reminders", that is a
   small follow-up.

---

## 8. CI: why it was slow, and what changed

A single `combined_verification` job ran KSP + four compile variants + `lintRelease` + two Robolectric
suites in one Gradle invocation: **70 minutes** on a cold cache (16 minutes warm). It ran on *every*
push, with no cancellation, so several fixes in a row queued several 70-minute runs — that is where
the wall-clock went.

Now:

- `guard-compile.yml` — annotation-emitting compile gate, ~8 min, runs only when code changes, and a
  newer push cancels the older run (`concurrency: compile-guard-<ref>`).
- `android-build.yml` — the same matrix, now with job-level `concurrency:
  combined-verification-<ref>` and `cancel-in-progress: true`, **scoped to that job only**, so
  `qa_release` and `production_release` keep their existing behaviour. A fix no longer queues behind
  a stale run of itself.
- `build-debug-apk.yml` removed: the deliverable is the release APK built by the existing
  `release-unsigned-offline.yml` (unsigned, R8, `in.evorez.executing`), which your signing workflow
  then signs. A debug-signed `.debug` APK is still available on request.
