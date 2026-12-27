# PHASE P2.1A — COMBINED CI VERIFICATION, SECURITY AUDIT & REGRESSION REPORT

**Project:** EXECUTING by EVOREZ LABS (`in.evorez.executing`)  
**Branch:** `arena/bce92a81-executing`  
**Base Verified Commit:** `c78cdca` (`460/460` Debug & Release unit tests, `0E/125W` lint)  
**Verified Code Commit:** `afc4f76`  
**CI Run:** GitHub Actions `Build EXECUTING QA & Release APKs` Run `#51114094426` (`combined_verification`, conclusion: `success`)  
**Pre-P2.1A Checkpoint:** `/tmp/pre-p2-1a-checkpoint.tar.gz` (excluded from Git; `previews/` remains untracked)

---

## 1. Combined CI Verification Results (`afc4f76`)

| Check / Task | Result | Exact Count / Details |
|---|---|---|
| `:app:kspDebugKotlin` & `:app:kspReleaseKotlin` | **Passed** | Clean Room v8 KSP generation |
| `:app:compileDebugKotlin` & `:app:compileReleaseKotlin` | **Passed** | Zero compilation errors |
| `:app:compileDebugUnitTestKotlin` & `:app:compileReleaseUnitTestKotlin` | **Passed** | `56` unit test files compiled |
| `:app:compileDebugAndroidTestKotlin` | **Passed** | `14` instrumentation test files compiled |
| `:app:testDebugUnitTest` | **Passed** | **485 / 485** passed (**0** failed, **0** skipped) |
| `:app:testReleaseUnitTest` | **Passed** | **485 / 485** passed (**0** failed, **0** skipped) |
| Security Test Suites (Debug & Release) | **Passed** | **37 / 37** baseline (`Phase8`: 12, `Phase9`: 8, `Phase10`: 7, `Phase11`: 10) + **21 / 21** (`P21GoogleAuthAndCloudBackupTest`) + **5 / 5** (`P1b101aBossRemovalRegressionTest`) |
| `:app:lintRelease` | **Passed** | **0** errors/fatal, **135** warnings (`+10` vs `125` baseline: `+8` `GradleDependency`, `+3` `CredentialManagerSignInWithGoogle`, `-1` `ModifierParameter`) |
| Cost-Controlled Excluded Jobs | **Skipped** | `qa_release`, `production_release`, `instrumented_verification` skipped on `arena/**` (zero APK/AAB/signing/emulator cost) |

### Unit Test Inventory Delta (`460` -> `485`)
- **Retired Boss-specific tests (`-1` net in `P1b101AdvancedGamificationTest.kt`):**
  - Removed: `boss fight supports focus attacks, deterministic critical hits, undo revocation, midweek scaling, and trophies`
  - Replaced: `boss victory flex card renders across editions and hides habit names by default` -> `execution flex card renders across editions without boss fields and hides habit names by default`
  - Updated Boss-free assertions in `P1b1008ExperienceOverhaulTest.kt` (`featureDiscoveryCatalog_coversNineUniqueFeaturesAndExcludesBoss`) and `P1b1007PersonalGrowthTest.kt` (`HomePersonalGrowthState`).
- **Added test suites:**
  - `P1b101aBossRemovalRegressionTest.kt`: **5** tests (`Boss` removal, legacy backup migration, `PersonalGrowthSyncHelper`, intact gamification/editions, routes/discovery/Flex cards)
  - `P21GoogleAuthAndCloudBackupTest.kt`: **21** tests (Credential Manager auth, Drive `appDataFolder` consent & token ownership, Mode A/B encryption, dedupe, 3-gen retention, voice audio restore, entitlement sanitization, observer filtering, Part 4 security/privacy invariants)

---

## 2. Part 3 — 20-Point Cloud Security & Data Safety Audit

1. **Separate Auth vs Drive Consent:** `GoogleCredentialManagerClient` signs in identity only; `GoogleDriveAuthClient` requests `https://www.googleapis.com/auth/drive.appdata` separately.
2. **Drive Token Account Ownership Verification:** `GoogleDriveAppDataClient.verifyAccountEmail()` queries Drive `/drive/v3/about?fields=user(emailAddress)` and rejects mismatched-email tokens before upload/restore/delete (`CloudAccountController` & `CloudBackupWorker`).
3. **Account Switch Isolation:** Per-account SHA-256 `accountKey`, isolated `DriveSessionTokenStore`, cancellation of previous account's `CloudBackupWorker` jobs (`cancelAllForAccount`), and clear warning before linking/switching.
4. **Local Data Protection on Linking:** Existing populated local data is never silently overwritten when linking an account (`AuthStartupPolicy` + `AccountLinkConflictDialog`).
5. **Empty-DB Overwrite Guard:** Automatic and background uploads refuse to overwrite non-empty cloud backups from an empty local database (`CloudBackupCoordinator`).
6. **Network Errors Never Treated as Empty Remote:** `DriveDiscoveryOutcome.NetworkOrTransient` (including HTTP `403` `rateLimitExceeded` / `userRateLimitExceeded`) surfaces retryable failure without clearing cached cloud state.
7. **Corrupted Backup Rejection:** `BackupManager.validateBackupSchemaAndChecksum()` verifies SHA-256 checksums and payload integrity before modifying Room/Prefs.
8. **Interrupted Restore Recovery:** `PendingRestoreJournal` tracks in-flight Room/DataStore/voice-attachment staging and commits atomically inside `CloudBackupChangeObserver.runSuppressed { ... }`.
9. **Worker Cancellation on Sign-Out / Switch / Revocation:** `CloudBackupWorker.cancelAll()` / `cancelAllForAccount()` cancels pending and scheduled work on sign-out, account switch, disconnect, and Drive token revocation.
10. **Notification & Widget Privacy During Transitions:** Journal text previews stay disabled by default (`hideSensitiveWidgets = true`), widgets refresh after restore/wipe, and app lock suppresses re-lock only for the active system chooser/consent activity (`AppLockManager`).
11. **Portable Password Backups (Mode B):** `PortableEncryptedBackupEngine` (Argon2/PBKDF2 + AES-GCM) stores zero local Keystore bindings in the backup payload so any new device can decrypt with the user's password.
12. **Zero Plaintext Secrets / Logs:** OAuth tokens remain only in volatile memory (`DriveSessionTokenStore`), Mode B passwords are zeroed (`passwordChars.fill('\u0000')`) after use, Keystore wraps optional auto-backup password locally (`CloudBackupCredentialStore`), and `data/cloud/` + `ui/screens/auth/` contain zero `android.util.Log` calls or plaintext secrets.
13. **Verified Upload Before Retention Pruning:** 3-generation pruning in `CloudBackupCoordinator` checks mid-flight account/auth state, verifies upload metadata before deleting older generations, and cleans up orphaned partial uploads.
14. **All Relevant Preference Changes Trigger Auto-Backup Without Loops:** `CloudBackupChangeObserver` observes both Room `InvalidationTracker` tables and `prefs.settingsFlow` while masking `cloudAccountV1`, `lastCloudSyncAtMillis`, `lastLocalBackupAtMillis`, and transient focus/foreground timestamps.
15. **Encrypted Payload Deduplication:** Uses `computeCanonicalContentFingerprint()` (canonical content hash of logical data rather than ciphertext bytes) so Mode B AES-GCM random IV/salt remains strong without uploading duplicate unchanged backups.
16. **Voice Audio Backup, Restore, Missing-File & Opt-In Handling:** Respects `includeAudioInCloudBackup`; restores bundled audio files safely into app storage and handles missing attachments gracefully.
17. **Entitlement Sanitization on Restore:** `BackupManager` resets unverified `proPurchased` / `purchasedEditions` / temporary edition passes on restore unless independently verified.
18. **Production Release Unconfigured OAuth Guard:** `GoogleAuthConfig.allowUnconfiguredDevBypass()` requires `BuildConfig.DEBUG`; release builds forbid bypassing Google Sign-In when `executing_google_web_client_id` is empty.
19. **Manual Local Backup / Restore Preserved:** Local JSON and password-encrypted `.execbackup` export/import in `BackupRestoreScreen.kt` remain fully intact.
20. **Navigation & UI Post-Auth Consistency:** Both `GoogleSignInScreen` (`Routes.AUTH_GATE`) and `ExecutingAppShell` (non-gate routes such as `AccountCloudBackupScreen`) consume `pendingPostAuthNavigation` cleanly, and `AccountCloudBackupScreen` resolves `ProduceStateDoesNotAssignValue` lint compliance.

---

## 3. Part 4 & Part 5 Verification Summary

- **Part 4 (Network & Privacy Regression):**
  - `AndroidManifest.xml` declares only `INTERNET` + `ACCESS_NETWORK_STATE` (alongside existing user-initiated local permissions); zero `AD_ID`, `CAMERA`, `READ_CONTACTS`, `ACCESS_FINE_LOCATION`, `SYSTEM_ALERT_WINDOW`, `BIND_VPN_SERVICE`, or `WRITE_SETTINGS`.
  - Zero ads, analytics, crash-reporting, or telemetry SDKs in `gradle/libs.versions.toml` / `app/build.gradle.kts`.
  - All `data/cloud/` and `ui/screens/auth/` URLs use `https://` strictly against Google Identity/Drive/OAuth endpoints (`0` `http://` URLs).
  - Updated privacy disclosures in `SecondarySettingsScreens.kt` accurately explain Google Sign-In + hidden `drive.appdata` cloud backup + offline post-auth operation.
- **Part 5 (Boss Fight Removal):**
  - Zero `boss` / `Boss` / `BOSS` symbols remain anywhere in `app/src/main/java/` or `app/src/main/res/` (verified via grep; only `"Embossed"` matched).
  - All 6 editions (`CLASSIC`, `AURA`, `MOCHI`, `VERTEX`, `NEON`, `LUMINA`), Discipline Ranks, Variable Rewards, Streak Freeze & Recovery Challenges, Guided Program / Book Challenge Badges, Temporary Edition Passes, and privacy-safe `ExecutionFlexCard` work cleanly without Boss entities, routes, or fields.
  - Historical plaintext and encrypted backups containing legacy Boss fields restore cleanly and omit obsolete Boss fields on re-export.

---

## 4. Owner-Side Cloud & OAuth Requirements (`GOOGLE_AUTH_SETUP.md`)

1. Create/select Google Cloud project and enable **Google Drive API** (`drive.googleapis.com`).
2. Configure **OAuth consent screen** (External, Privacy Policy URL, scopes `openid`, `email`, `profile`, `https://www.googleapis.com/auth/drive.appdata`, Test Users while in Testing).
3. Create **Android OAuth 2.0 Client IDs** for package `in.evorez.executing` using SHA-1 fingerprints for Debug, Release/Upload, and Google Play App Signing keystores.
4. Create a **Web application OAuth 2.0 Client ID** and paste ONLY the public Client ID into `app/src/main/res/values/google_auth.xml` (`executing_google_web_client_id`). Never add an OAuth Client Secret or Service Account key to the repo.

---

## 5. Honest Scope & Unexecuted Items

- **Not executed in CI or sandbox:** Android emulator / physical device runtime execution of `app/src/androidTest` (`14` instrumentation files compiled cleanly via `:app:compileDebugAndroidTestKotlin`, not executed on emulator due to cost-control policy), live Google Credential Manager / Google Drive `appDataFolder` network calls (requires owner-supplied Web Client ID + Google Play Services device), and APK/AAB packaging or release signing (`qa_release` and `production_release` skipped by workflow policy).
- **Protected Build Invariants Preserved:** `applicationId = "in.evorez.executing"`, `versionCode = 19`, `versionName = "1.0.0.3"`, `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`, Room schema v8, zero destructive migration fallbacks.
