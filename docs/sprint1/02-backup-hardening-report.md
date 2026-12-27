# Backup hardening — audit & changes (Change 1–10)

Scope: automatic Google Drive backup, per branch `arena/cf5b18be-executing`.
Base: verified source `999a5fa` (+ Sprint 1 auth/session work). Version unchanged: **1.0.0.3 / 19**.

---

## 0. Premise corrections (please read before the rest)

The brief assumed a codebase that does not exist here. Verified against the actual tree:

| Assumption in the brief | Reality in this repo | Evidence |
| --- | --- | --- |
| "Auth is Google + Email/Password" | **Google Sign-In only** (Credential Manager + ID token). There is no email/password auth, no FirebaseAuth, no password login screen. The only "password" is the *backup encryption passphrase*. | `grep -rniE "signInWithEmail|EmailAuthProvider|FirebaseAuth" app/src/main` → 0 hits |
| "All Room data is account-scoped via an account identifier column" | **No account column exists.** Room is v9 with 20 DAOs and no `accountId`/`accountKey`/`ownerId` column anywhere. Isolation is currently at the *process/file* level, not row level. | `grep -rniE "accountId\|accountKey\|ownerId" app/src/main/java/.../data/db/` → 0 hits |
| "Hilt" | **No Hilt.** Manual DI via `ExecutingApplication` lazy singletons. | `grep -rn "dagger.hilt\|@HiltAndroidApp\|@Inject"` → 0 hits; no hilt in `libs.versions.toml` |
| "Guest Mode has already been removed" | Correct for this source: no guest mode/skip-login exists. There *was* a debug-only unconfigured-OAuth escape hatch, now clearly debug-gated. | `AuthStartupPolicy`, `GoogleAuthConfig.isDevUnconfiguredBypassAllowed()` |
| "Automatic backup partially implemented" | **Largely implemented and more complete than assumed**: per-account unique work, debounce, Wi-Fi/unmetered constraints, exponential backoff, retry cap, quota classification, duplicate fingerprint, 3-snapshot retention, verify-before-prune. | `CloudBackupScheduler`, `CloudBackupWorker`, `CloudBackupCoordinator` |

Consequence: row-level account scoping (Change 9's "account identifier column") cannot be
"verified" because it does not exist. See §9 for what isolation actually relies on and what remains.

---

## 1. Per-change verdict

| # | Change | Verdict | Action taken |
| --- | --- | --- | --- |
| 1 | Auto-backup runtime verification | **Present**; runtime execution cannot be proven from source or CI | No code change. Debounce = 60 s + `ExistingWorkPolicy.REPLACE` (burst-collapsing) at `CloudBackupScheduler.scheduleDebouncedIfEligible`; daily = 24 h periodic, 4 h flex; Wi-Fi = `NetworkType.UNMETERED` constraint. |
| 2 | Reboot / app-update recovery | **Gap — fixed** | Boot receiver rescheduled reminders, focus, export and widgets but **never the cloud backup schedule**. Added `CloudBackupScheduler.reconcileSchedule(context, snapshot)` on `BOOT_COMPLETED` + `MY_PACKAGE_REPLACED`. |
| 3 | Duplicate upload prevention | **Gap — fixed** | Existing check only compared the local `lastCloudBackupPayloadDigest`. Crash after upload / before state write produced a duplicate. Snapshots now store a plaintext `contentDigest` in Drive `appProperties`; `performBackup()` recognises a matching snapshot (digest, or ciphertext SHA-256 in unencrypted mode) and repairs local state instead of re-uploading. |
| 4 | Interrupted upload recovery | **Structurally safe; retry present** | Uploads use a single atomic `uploadType=multipart` POST, so a half-written remote snapshot cannot exist. Restore verifies SHA-256 before use. Retry = exponential backoff (`30 s`) with `MAX_RETRY_ATTEMPTS = 5`, then `Result.failure()` + persisted error message. |
| 5 | Offline pending queue | **Present (WorkManager-native)** | Work is enqueued with `CONNECTED`/`UNMETERED` constraints, so it waits for connectivity, survives process death and reboot, and reports `WAITING_NETWORK`. No custom queue needed. |
| 6 | Storage-full / quota | **Present** | `RemoteCloudError.QuotaExceeded` (403 `storageQuotaExceeded`) → `Result.failure()` (retrying cannot help), persisted user-facing message. Next scheduled period re-attempts automatically once space frees up. |
| 7 | Accurate timestamps & status | **Largely present** | `lastCloudBackupAtMillis` is written only in the success path; UI formats it with `DateFormat.getDateTimeInstance()` (device locale/zone). Status enums cover IDLE/BACKING_UP/WAITING_NETWORK/FAILED/PASSWORD_REQUIRED/SYNCED, and the SYNCED label now reads "Backed up" (earlier change). |
| 8 | 3-snapshot retention | **Present** | `MAX_CLOUD_GENERATIONS = 3`; prune runs **after** upload + verification; delete failures are wrapped in `runCatching` (never block the backup) and are retried naturally on the next run because pruning re-evaluates the list. |
| 9 | Account-scoped isolation | **Storage-level isolation is inherent; row-level scoping absent** | Drive `appDataFolder` is per Google account, so accounts physically cannot see each other's snapshots; each snapshot is tagged with `accountKey` and the worker refuses to run for a mismatched account and verifies the Drive account e-mail. Room itself is **not** row-scoped — see §9. |
| 10 | Battery / background efficiency | **Present** | Unmetered/connected constraints, `requiresBatteryNotLow` on the periodic job, no wake locks (`grep PowerManager/PARTIAL_WAKE_LOCK` in `data/cloud` → 0), no polling, work runs off the main thread via `CoroutineWorker`. |

---

## 2. Files modified

```
app/src/main/java/in/evorez/executing/platform/notifications/ReminderScheduler.kt   (+6  boot reconcile)
app/src/main/java/in/evorez/executing/data/cloud/GoogleDriveAppDataClient.kt        (+15 contentDigest metadata)
app/src/main/java/in/evorez/executing/domain/model/CloudAuthModels.kt              (+4  summary field)
app/src/main/java/in/evorez/executing/data/cloud/CloudBackupCoordinator.kt         (+36 crash-window dedupe)
```

Nothing else was touched. Manual backup, encrypted restore, retention and restore verification are
byte-for-byte unchanged in behaviour.

---

## 3. Compile & test evidence

| Check | Result |
| --- | --- |
| CI run `51596835215` — KSP + compile (debug/release) + `lintRelease` + all unit tests | **success** on `41d8f10` |
| Instrumented / device tests | **not run** (workflow skips without a device) |
| Runtime behaviours (daily fire, Doze, reboot) | **not verified** — requires a physical device |

---

## 4. CI result

Run **51596835215** on commit `41d8f10` — **success**: KSP, Kotlin compile (debug + release +
unit-test + androidTest sources), `:app:lintRelease`, and `testDebugUnitTest` + `testReleaseUnitTest`
all passed. `instrumented_verification` was skipped by the workflow (no device), so nothing about
on-device behaviour is claimed as tested.

---

## 5. What you should verify on a physical device

1. **Daily schedule (Change 1):** enable auto backup + daily; note "last backup"; use `adb shell cmd jobscheduler run -f in.evorez.executing <jobId>` or wait; confirm the timestamp advances and the Drive snapshot count changes.
2. **Debounce:** edit 10 habits in a minute; confirm exactly **one** new snapshot appears ~60 s later, not ten.
3. **Wi-Fi only:** enable the toggle, turn Wi-Fi off (mobile data on), force a change; confirm status shows "Waiting for network" and no upload happens; re-enable Wi-Fi and confirm it runs.
4. **Reboot (Change 2):** enable daily backup, reboot, then check `adb shell dumpsys jobscheduler | grep executing` (or WorkManager inspector) that the periodic work is still scheduled; also kill+clear WorkManager via `adb shell am force-stop` then reboot.
5. **Duplicate prevention (Change 3):** run "Backup now" twice with no edits → second must report "Already up to date" and add no snapshot. Then hard-kill the app (`adb shell am force-stop`) during/just after an upload and relaunch → confirm no duplicate snapshot.
6. **Quota (Change 6):** fill the Drive quota (or use a test account), trigger a backup → expect a clear failure message and no retry storm.
7. **Retention (Change 8):** take 5 backups → exactly 3 remain, newest kept.
8. **Interrupted upload (Change 4):** enable airplane mode mid-upload; confirm no partial snapshot appears in Drive and the retry succeeds later.

---

## 6. Items I did not change, and why

- **Row-level account column** (Change 9): adding `accountId` to every entity would require a Room
  schema bump + migration across 20 DAOs and ~339 files of queries, and would break the working
  restore path. It is the correct long-term design, but it cannot be done safely in this pass without
  device testing. Reported, not silently skipped.
- **Change 7 state names**: the enum still uses internal names (`SYNCED`, `IDLE`); only the user-facing
  label changed. Renaming the enum would touch persisted values in preferences across existing
  installed users — deliberately avoided.
- **`CloudBackupWriter.MAX_VERSIONED_BACKUPS = 5`**: that constant governs *local folder* (SAF) backups,
  not Drive; Drive retention is 3. Left as-is to avoid silently deleting users' local folder backups.
