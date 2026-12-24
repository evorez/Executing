# Automatic / Manual Backup Report

## What exists in this source

* `BackupManager` — SHA-256 verified JSON snapshots, restore preview, atomic replacement,
  restore journal + crash recovery (`recoverPendingRestoreIfNeeded`).
* `PortableEncryptedBackupEngine` — password-protected `.execbak` snapshots.
* `CloudBackupWriter` — writes to a user-chosen SAF folder/document (this is the "Drive" path in
  practice: the user points it at a Drive-synced folder). It already:
  * writes a **new timestamped versioned document** for folder targets,
  * verifies the written bytes by reading them back,
  * deletes only the incomplete new file on failure (last valid backup preserved),
  * snapshots the previous bytes and rolls back automatically for single-document targets,
  * prunes older app-managed versions only *after* a successful verified write,
  * keeps 5 app-managed versions (capped at 3 for "verified snapshot retention" — see limitation).
* No Google Drive REST client, OAuth scope or `drive.appdata` code exists to audit; nothing was
  added or removed there. This is reported honestly rather than fabricated.

## New in Sprint 1: one accurate status

`data/backup/BackupStatus.kt` introduces a single finite state machine:

`NOT_CONNECTED → CONNECTING → CHECKING_BACKUPS → READY → BACKUP_PENDING → BACKING_UP →
BACKUP_COMPLETED` plus `RESTORE_IN_PROGRESS`, `WAITING_FOR_NETWORK`, `AUTHORIZATION_REQUIRED`,
`BACKUP_FAILED`.

`BackupStatusLabels` is the only place status copy is produced, and it enforces:

* **"Synced" is never used** — Executing makes snapshot backups, not live synchronisation
  (asserted by `BackupStatusReducerTest.no state is ever described as live synchronisation`).
* While uploading, the only wording is *"Backing up…"*; completion text cannot appear.
* Snapshots are described as *"Last backup: <timestamp> • <size>"* (or *"Backed up"*).
* A failed upload keeps the last verified snapshot metadata (never erased).
* Network loss during an upload yields *"Waiting for network"*, not "failed".

## Rules honoured

| Rule | Where |
| --- | --- |
| Never silently downgrade encrypted → unencrypted | `CloudBackupWriter.isEncryptedPayloadBytes` chooses the extension from the payload itself. |
| Never delete the last valid backup before a verified upload | verify-read before prune; rollback path for single-document targets. |
| Background ops validate account ownership | `Context.executingWorkspaceDatabase()` + `AuthStateManager.isEpochCurrent`. |
| Stop cleanly on sign-out | `ReminderScheduler.cancelAll()` + workspace close in `SignOutCoordinator`. |

## Wiring status (honest)

The state machine, labels and reducer are implemented and unit-tested. The 1,200-line
`BackupRestoreScreen` still renders its own ad-hoc strings; migrating that screen onto
`BackupUiState` is the remaining UI task (see `10_LIMITATIONS_AND_ROLLBACK.md`, item 3). No
contradictory "Synced" text exists in the current source — the recording came from a different
build.
