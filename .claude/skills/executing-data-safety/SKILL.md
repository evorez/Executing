---
name: executing-data-safety
description: Protects user data in Executing - offline-first Room/DataStore, explicit migrations, isolated Google accounts, atomic backup and restore, encryption, safe WorkManager retry/cancel and verified Drive identity. Never reports SYNCED without a confirmed upload.
---

# Executing — data safety

## Load this when

- Anything touches Room (`Entities.kt`, `Daos.kt`, `DatabaseMigrations.kt`, `ExecutingDatabase.kt`).
- Anything touches backup or restore: `BackupManager`, `CloudBackupCoordinator`,
  `CloudBackupWorker`, `CloudBackupScheduler`, `CloudBackupWriter`, restore merge planner.
- Anything touches Google sign-in, account switching, sign-out, `AccountWorkspace`,
  workspace isolation, `CloudAccountController`.
- Anything touches WorkManager scheduling, retry, constraints or cancellation.
- Any schema version bump, any new entity or column.

## Non-negotiables

1. **Never report `SYNCED` without a confirmed upload.** A failed identity check, a stale token, a
   dead network or a full Drive must end as `WAITING_NETWORK` / `FAILED` / `DRIVE_NOT_CONNECTED`
   with the real reason — never as success.
2. **Never `fallbackToDestructiveMigration`.** New schema version ⇒ explicit `Migration(a, b)` in
   `DatabaseMigrations.kt`, registered in `ALL_MIGRATIONS`, plus an entity list that matches
   `@Database(entities = [...])` exactly.
3. **Existing user data is the constraint, not the variable.** A restore writes in one transaction,
   stages attachments before commit, and keeps an encrypted pre-restore journal. A partially applied
   restore is a bug even if the app still opens.
4. **Account is mandatory and sign-out is lockdown.** No guest mode, no account switcher. Sign-out
   empties the workspace to `executing_locked.db`, clears avatar/metadata and restarts. The previous
   account's file stays on disk, never deleted, never opened again.
5. **Never upload into the wrong account.** Every cloud call re-checks `signedInAccountKey` and the
   Drive identity; a mismatch aborts before any write.
6. **Every swallowed failure must leave a trace.** `runCatching` on a destructive or syncing path
   needs `onFailure` or a `Log.w` naming what did not happen. Silent null is allowed only for
   probes (`is…`, `detect…`, `init` by design).
7. Encryption is never downgraded silently: a password-protected generation is only replaced by
   another password generation or an explicit owner-chosen switch.
8. Offline first: the local database is the source of truth. The cloud is a copy, never a gate.

## Official references — load only what the task needs

| Reference | Read it when |
|---|---|
| https://developer.android.com/topic/architecture/data-layer/offline-first | designing a new repository/sync path, or deciding what the UI reads while offline |
| https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper | writing or unblocking an upgrade test |
| https://developers.google.com/workspace/drive/api/guides/appdata | Drive identity, `appDataFolder` scope, file ownership and naming |
| https://developer.android.com/reference/androidx/work/PeriodicWorkRequest | schedule windows, flex, constraints, backoff and cancellation |
| https://github.com/android/nowinandroid | reference structure for offline-first repositories and sync workers |

A DAO query change needs none of them; a new sync path needs offline-first + WorkManager; a schema
bump needs MigrationTestHelper.

## Repo anchors

- `app/src/main/java/in/evorez/executing/data/db/` — entities, DAOs, migrations, database
- `data/backup/BackupManager.kt`, `RestoreMergePlanner.kt`, `CloudBackupWriter.kt`
- `data/cloud/CloudAccountController.kt`, `CloudBackupWorker.kt`, `CloudBackupCoordinator.kt`,
  `CloudBackupScheduler.kt`, `CloudBackupCredentialStore.kt`, `CloudBackupChangeObserver.kt`
- `data/workspace/AccountWorkspace.kt`, `LegacyDataImporter.kt`
- `scripts/migration_audit.py` → `docs/migration-audit.md` (six upgrade guarantees)
- `scripts/audit.py` — check D (swallowed failures), check E (standing rules)
- `docs/sprint1/17-auto-backup-fix.md`, `docs/sprint1/19-backup-status-never-sticks.md`
- `KNOWN_ISSUES.md` — KI-003 fresh-install sign-in

## Evidence required

| Change | Proof |
|---|---|
| Schema bump | `migration_audit.py` all six green, `app/schemas/N.json` present, upgrade tested from the previous version |
| Backup/sync path | the status matrix: which error maps to which state, and why it cannot read SYNCED |
| Restore | rollback path named, attachments staged, merge rules unchanged or documented |
| Account change | isolation check: wrong-account upload impossible, sign-out leaves the other DB untouched |
| Swallowed failure fixed | the `Log.w`/message that now names it, and the user-visible state |

## Verification

1. `python3 scripts/migration_audit.py --write` → exit 0 (exit 1 when a step, entity or rule is off).
2. `python3 scripts/audit.py` → no new D site; E must stay 0.
3. `python3 scripts/preflight.py` → PASS.
4. Instrumented/manual matrix that still has no automation: reboot persistence, kill mid-upload,
   airplane mode, Drive quota, disk full, restore on a fresh install (list in `docs/sprint1/17`).

## Known gaps (as of 2026-12-24)

- `app/schemas/*.json` is not committed (Room only writes it during a Gradle build), so
  `MigrationTestHelper` cannot run and there is **no automated upgrade test**.
- The cloud backup/restore path has never been executed on a device in this workspace; every
  "built" claim about it is code-reading plus unit tests, not observation.
- Storage-full and process-death during restore are handled in code but untested.
