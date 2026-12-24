# Test Results (honest)

## Environment

This sandbox has **no JDK, no Android SDK and no access to `dl.google.com` / Maven /
`services.gradle.org`**. `java`, `gradle`, `sdkmanager`, `adb` are all absent, and
`curl https://dl.google.com/dl/android/maven2/` returns `000`. Consequently:

* Kotlin compilation — **not run here** (must run in GitHub Actions / Android Studio).
* `testDebugUnitTest` — **not run here**.
* `lint` — **not run here**.
* Instrumentation tests — **not run here** (no emulator).
* Debug/Release/Dev APK — **not built here** (no APK is attached to this sprint).

Nothing below is reported as passed. Static review and brace/structure checks were done, but that
is not a substitute for a compiler.

## Tests added (written, not executed)

| Test | Covers regression item |
| --- | --- |
| `auth/AuthStateManagerTest` (12 tests) | 01–08, 11, plus epoch/revocation behaviour |
| `auth/GoogleIdTokenClaimsTest` (5 tests) | stable-identity parsing, fail-closed cases |
| `workspace/AccountWorkspacePolicyTest` (10 tests) | 09, 10, 21, 22 (naming + full adoption matrix) |
| `domain/EntitlementManagerTest` (14 tests) | 24–27, 30 (Free default, owner Free, no restore unlock) |
| `backup/BackupStatusReducerTest` (9 tests) | 16 (single accurate backup state, no "Synced") |

## Regression matrix status

| # | Requirement | Status |
| --- | --- | --- |
| 01 | Fresh install requires Google login | Implemented; unit-level covered; UI verification pending |
| 02 | Login cannot be skipped | Implemented (no guest path exists); covered |
| 03 | Login cancellation stays on login screen | Implemented; unit-covered |
| 04 | Existing user opens offline | Implemented (no network on `initialize`); device test pending |
| 05 | Restart preserves authentication | Implemented; unit-covered |
| 06 | Logout returns to login | Implemented (restart + cleared session); unit-covered |
| 07 | Back cannot bypass logout | Structural (shell not composed + process restart); device test pending |
| 08 | Restart after logout stays signed out | Implemented; unit-covered |
| 09 | Account A data protected | Implemented (per-account DB files); unit-covered |
| 10 | Account B cannot access A | Implemented; unit-covered for naming; device test pending |
| 11 | Returning A retrieves its data | Implemented (deterministic naming); unit-covered |
| 12 | Widgets show nothing after logout | Implemented via locked sandbox + refresh; device test pending |
| 13 | Notifications show nothing after logout | Implemented (`cancelAll`); device test pending |
| 14 | Background backups stop on logout | Implemented (`cancelAll` + workspace close) |
| 15 | Revoked Drive access handling | `ReauthenticationRequired` state implemented; Drive client absent in this source |
| 16 | Automatic backup execution | Existing scheduler untouched; status machine added |
| 17 | Encrypted restore | Preserved, untouched |
| 18 | Wrong password protection | Preserved, untouched (existing tests cover it) |
| 19 | Corrupted backup handling | Preserved, untouched |
| 20 | Local/cloud conflict resolution | Existing restore preview preserved; explicit choice screen unchanged |
| 21 | Existing DB migration | Unchanged schema; legacy adoption added |
| 22 | Existing app upgrade | Legacy adoption path + preserved snapshots |
| 23 | Stable/Dev coexistence | Implemented (`.dev` suffix, own label/icon/storage); not installed here |
| 24 | Default Free membership | Implemented; unit-covered |
| 25 | Owner receives Free | Implemented; unit-covered |
| 26 | Premium locking after restart | Implemented (no persisted unlock exists); unit-covered |
| 27 | Restore cannot unlock Premium | Implemented; unit-covered |
| 28 | Deep links cannot bypass auth | Implemented (gate precedes shell); device test pending |
| 29 | Deep links cannot bypass Premium | `FeatureAccessPolicy` is the single decision point; deep-link premium gating pending with the matrix UI |
| 30 | Offline feature regression | No change to local feature code paths |

## Commands to run (owner side)

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew connectedDebugAndroidTest   # needs a device/emulator
./gradlew assembleDebug assembleDev assembleRelease
```
