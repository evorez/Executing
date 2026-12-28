# P1.2 — automatic backup: what was actually broken, and what is left

Date: 2026-12-27 · branch `arena/c10a585d-executing` · **committed locally, not pushed**

## The bug that mattered

`CloudBackupWorker` verified which Google account owns the Drive before uploading:

```kotlin
when (val emailCheck = remoteClient.verifyAccountEmail(accessToken)) {
    is RemoteCloudResult.Success -> { /* check the email belongs to this account */ }
    is RemoteCloudResult.Failure -> {
        if (emailCheck.error is RemoteCloudError.InsufficientDriveConsent) { …; return Result.success() }
        // ← and then… nothing. Execution fell out of the when and carried on to the upload.
    }
}
```

So an expired token, a dead network or a **full Drive** could fail the identity check, fall through,
and the worker would still walk into the upload path and finish with `lastCloudStatus = SYNCED`.
The toggle looked green over a backup that never happened — the worst possible failure for a
data-safety feature, because the user stops worrying.

### Fix

The `Failure` branch now refuses the upload, writes the real reason into the status, and lets
WorkManager decide:

| Error | Status | WorkManager |
|---|---|---|
| `NetworkOrTransient`, `Unauthorized` | `WAITING_NETWORK` | `Result.retry()` with the existing exponential backoff, capped at 5 attempts |
| `QuotaExceeded`, `Rejected`, `NotFound` | `FAILED` | `Result.failure()` — retrying a full Drive is not a strategy |
| `InsufficientDriveConsent` | `DRIVE_NOT_CONNECTED` | work cancelled (unchanged) |

## Sign-out text

Both messages that were hardcoded English inside the controller now come from resources, and say
something the user can act on:

| Key | English |
|---|---|
| `cloud_signed_out_message` | Signed out. Your data is still on this phone — sign in with the same Google account to open it. |
| `cloud_local_data_cleared_message` | Local data cleared and the Google account signed out. |

Translated into **hi / ur / ru** alongside the other 105 keys. The old wording ("Your local data on
this device remains intact") was true but useless — it never said how to get back in.

## What was already right (verified by reading, not by guessing)

| Roadmap item | Evidence |
|---|---|
| Daily scheduled backup | `PeriodicWorkRequest` 24h with 4h flex, `ExistingPeriodicWorkPolicy.UPDATE` |
| Retry mechanism | `BackoffPolicy.EXPONENTIAL` from 30s, `MAX_RETRY_ATTEMPTS = 5` |
| Wi-Fi only | `buildConstraints(wifiOnly)` → `NetworkType.UNMETERED` |
| Battery friendly | `setRequiresBatteryNotLow(true)` on the periodic request |
| Duplicate upload prevention | content `sha256Hex` compared with the cloud generation → `SkippedDuplicate` |
| Latest three snapshots | `CloudBackupWriter.pruneOldVersionedBackups(keepUri = createdUri)` |
| Accurate timestamps | `lastCloudBackupAtMillis` set on upload / adopt, rendered in `AccountCloudBackupScreen` |
| Backup after meaningful changes | `CloudBackupChangeObserver` installed in `ExecutingApplication`, 60s debounce |
| Survives reboot | WorkManager persists periodic work; `reconcileSchedule` also runs at app start |

## What is left, and only a phone can answer it

These are the remaining P1.2 items. None of them is code I can write blind — they are observations:

1. Turn auto-backup on, wait for the daily window → does a snapshot appear in Drive AppData?
2. Kill the app mid-upload (airplane mode at ~50%) → next run uploads once, not twice, and no
   half-file is left behind.
3. Reboot the phone → does the periodic work still fire?
4. Fill Drive quota → status must read `FAILED` with the quota message, never `SYNCED`.
5. Airplane mode for a day → `WAITING_NETWORK`, and it clears itself when the network returns.
6. Storage-full on the device (not Drive) → export fails with a message, not a silent no-op.
7. Compare the timestamp in the UI with the file's timestamp in Drive.

## Unverified, and why

**This commit has not been compiled.** The owner's instruction on this turn was "no push", and the
only compiler available is CI (`guard-compile.yml`), which runs on push. What I did instead:
`preflight.py` PASS (brace/paren balance, no dangling references), XML well-formedness of all four
string files, and by hand: every symbol I used (`CloudBackupSyncStatus.WAITING_NETWORK`,
`prefs.update`, `RemoteCloudError.*`, `runAttemptCount`, `MAX_RETRY_ATTEMPTS`) exists in the same
file or package. The first push must therefore be treated as the compile check.
