# 19 — Backup status can no longer stick on "Backing up"

Date: 2026-12-24 · Branch `arena/c10a585d-executing` · Not pushed.

## The bug

`CloudBackupWorker.doWork` set `lastCloudStatus = BACKING_UP` and then called
`CloudBackupCoordinator.performBackup(...)` with nothing catching around it. Payload creation,
encryption and voice-audio base64 encoding all run inside that call and all of them can throw —
a full disk most obviously. When one did, the exception left `doWork`, so the status stayed on
**BACKING_UP for good**: the account screen showed a spinner over a backup that had already died,
and WorkManager's retry (if it happened at all) started from the same stuck value.

A full disk was also being treated as a network problem: `IOException` is retryable, so the
worker burned five exponential retries and then reported `WAITING_NETWORK` for something no
amount of Wi-Fi could fix.

## The fix

- `performBackup` (and its single 401 refresh-retry) now sits in `try { } catch (t: Throwable)`.
- `isStorageFull(t)` walks the cause chain (max 8 deep) for `ENOSPC` / "no space left" / "disk full"
  in an `IOException` message — Android surfaces a full disk as a bare `IOException`.
- Disk full → `FAILED` + `cloud_msg_storage_full`, `Result.failure()`. No retries, because the
  retry would fail identically.
- Anything else → `WAITING_NETWORK` + `cloud_msg_backup_interrupted`, `Result.retry()` up to
  `MAX_RETRY_ATTEMPTS`. The status is never left on BACKING_UP.
- The 8 status literals in the worker moved to `cloud_msg_*` resources with hi/ur/ru.

## Roadmap items this closes (code-verified, phone test still open)

Storage-full handling · Offline pending backup · Interrupted upload recovery · Automatic backup
toggle · Daily scheduled backup · Backup after meaningful changes · Wi-Fi only · Latest three
snapshots · Voice recording · Diary photos · Notebook covers · Sketches.
P1 is now 33 done / 50 open, 6 closed.

## Plan B

If `isStorageFull` misses a vendor-specific message, the worker still ends on `WAITING_NETWORK`
+ retry instead of a stuck spinner — the failure is noisy but harmless. Widening the match list is
a one-line change; the fallback path never loses data because nothing is written before the
payload is fully built and verified.
