# Sprint 1 — Corrected Source Lineage & Audit

**Status:** audit of the *correct* source completed; first (small) implementation increment landed on the
correct lineage. This document supersedes every earlier Sprint 1 document that was written against
`main` (`df90185`), which was the wrong base.

---

## 1. Lineage verification (owner correction confirmed)

| Check | Command | Result |
| --- | --- | --- |
| Branch exists on GitHub | `gh api repos/evorez/Executing/branches` | `arena/bce92a81-executing` @ `999a5fa85dfbad3ce475606d80d4f2640de275fb` |
| Fetched locally | `git fetch origin refs/heads/arena/bce92a81-executing:...` | new branch, object present |
| Commit subject | `git log -1 999a5fa` | `fix(auth): distinguish GMS 28436 cooldown from config errors …` (2026-12-23) |
| Version in that commit | `git show 999a5fa:app/build.gradle.kts` | `versionCode = 19`, `versionName = "1.0.0.3"`, `applicationId = "in.evorez.executing"` |
| Size | `git ls-tree -r --name-only 999a5fa \| wc -l` | 568 files — 339 Kotlin sources, 57 test files |
| Relation to `main` | `compare/main...arena/bce92a81-executing` | `diverged`, ahead 124, behind 6 |
| Baseline build health | Actions run `51347782834` | **success** on `999a5fa` |

**Why the earlier audit was wrong.** The local clone was configured with a single-branch refspec
(`remote.origin.fetch = +refs/heads/arena/cf5b18be-executing*`), so `git fetch --all/--prune` never
created `origin/arena/bce92a81-executing`, and `git log --all` therefore proved nothing. The
conclusion "the repository has no Google auth / Drive code" was true only of `main` — it is **false**
for the real source, which contains a complete Credential Manager + Drive `appDataFolder` stack.

### Discrepancy that remains open (owner action)

Actions run `51521305951` — *Official Signed Release APK (Protected Main + Private Release Delivery)* —
has `head_branch: main` and `head_sha: df90185`, i.e. the official signed release was built from
`main`, **not** from `999a5fa`. If the intent was "the official APK is 1.0.0.3 from `bce92a81`", the
workflow's checked-out ref and the stated release commit do not agree and should be re-verified by the
owner before any further release.

---

## 2. What the correct source already implements (do not rewrite)

- **Auth:** `GoogleCredentialManagerClient`, `GoogleSignInScreen`, `CloudAccountModalHost`,
  `AuthStartupPolicy`, `CloudAccountController`; Web Client ID from
  `res/values/google_auth.xml`; non-PII `AuthDiagnosticSnapshot`; Play Services preflight.
- **Drive:** `GoogleDriveAuthClient` (incremental `drive.appdata` scope), `GoogleDriveAppDataClient`,
  `ProfileAvatarDownloader`.
- **Backup/restore:** `CloudBackupCoordinator` (verify-before-prune), `CloudBackupWorker`,
  `CloudBackupScheduler`, `CloudBackupChangeObserver`, `CloudBackupCredentialStore`,
  `CloudBackupWriter` (SAF folder backups, rollback on failed verification), `BackupManager`,
  portable encrypted backup engine.
- **Membership:** `EntitlementEngine` / `EntitlementResolver`, `PremiumPlanCatalog`, `PremiumComponents`.
- **Tests:** 57 test files incl. `P21GoogleAuthAndCloudBackupTest`, `RewardsAndEntitlementEngineTest`.

---

## 3. Violations found in the correct source, and what was done

| # | Violation | Evidence | Fix in this branch |
| --- | --- | --- | --- |
| 1 | **Dashboard reachable while signed out.** Auth gate was evaluated *after* the data shortcut. | `AuthStartupPolicy.resolveStartupDestination()` returned `HOME` when `onboardingCompleted \|\| hasPopulatedLocalData`, before any account check. | Authentication is now checked **first**; signed-out → `AUTH_GATE` always. Data untouched. |
| 2 | Same shortcut duplicated inline, bypassing the policy. | `CloudAccountController.continueLocalSignedInWithoutDrive()` computed `if (onboardingCompleted \|\| hasData) HOME else ONBOARDING`. | Now resolved through `AuthStartupPolicy`, so an unauthenticated caller is sent to `AUTH_GATE`. |
| 3 | **In-app account switching** (forbidden: exactly one active account). | `GoogleSignInScreen.kt:267` "Switch Account"; `AccountCloudBackupScreen.kt:225` "Switch Account". | Both actions removed; only Sign Out remains. Another account = full sign-out → native chooser. |
| 4 | **Premium enforcement disabled in production.** | `ExecutingViewModel` built `EntitlementFeatureConfig(enforceTaskLimits = false, enforceThemeLocks = false)` in 3 places, so `isEditionAccessible()` returned `true` for every edition. | New `EntitlementFeatureConfig.PRODUCTION_ENFORCED` used at all three sites: special editions now require a verified entitlement. |
| 5 | Selectable editions drifted out of entitlement on restore / expiry / restart. | Only the onboarding path consulted `isEditionAccessible`; every other write went straight to `prefs.update { it.copy(appEdition = …) }` (Appearance Studio ×3, Vertex ×1). | New continuous reconciliation in the view model watches `(settings, entitlement)` and falls back to Classic whenever the selected edition is not accessible — covers manual selection, restored preferences, expiry and revocation. |

### Deliberately **not** flipped, and why (owner classification requested)

| Flag | State | Reason |
| --- | --- | --- |
| `enforceTaskLimits` | **off** | The 6-active-task cap is an internal Phase-03 default. Enforcing it would create a **new** paywall on core task tracking, contradicting "Free essentials: tasks + calendar" and "no arbitrary new paywalls". Needs an owner decision on whether a cap exists at all and at what value. |
| `enforceWidgetCustomizationLock` | **off** | Not wired to any production seam: widget editing is gated by `WidgetCustomizationPolicy.isCustomizationEnabled(settings)` (`UniversalWidgetBoard.kt:516`). Enabling the flag alone would be inert; wiring it is a separate, reviewable change. |

---

## 4. Commits on this branch

```
afdf577 fix(auth): make Google Sign-In the mandatory first gate
4884cda feat(premium): enable real entitlement enforcement with no bypass
999a5fa (base) fix(auth): distinguish GMS 28436 cooldown …
```

Baseline `versionCode 19` / `versionName 1.0.0.3` and the production OAuth client ID are **unchanged**.
No DB schema change, no migration, no new dependency, no visual redesign.

---

## 5. Honest status against the Sprint 1 scope

**Not yet implemented on this branch** (so not claimed anywhere):

- Per-account local data isolation for more than one Google identity (today a single `executing.db`
  is shared by whoever signs in; the removal of in-app switching closes the *UI* path, not the
  storage boundary). Requires the per-account workspace work that was prototyped on the archived
  branch, re-implemented against `CloudAccountExtensionSettings.signedInAccountKey`.
- Legacy/unassigned data adoption flow with explicit confirmation.
- Hardened logout teardown (process restart, widget/notification purge) beyond the existing
  cancel-workers / clear-credentials / clear-metadata sequence in `CloudAccountController.signOut()`.
- Drive snapshot retention = 3 verified snapshots (`CloudBackupWriter.MAX_VERSIONED_BACKUPS` is still
  5 for SAF folder backups; Drive-side retention reviewed but not changed).
- Backup status state machine, restore-safety prompts, dev variant `in.evorez.executing.dev`, and the
  30 regression tests of item 17.

All of the above are planned as reviewable increments on this same lineage — never as a cherry-pick of
the archived branch, whose six commits mix `main`-based architecture with the real source.

---

## 6. Verification evidence for this branch

Branch `arena/cf5b18be-executing` now **descends directly from `999a5fa`** (it was reset onto the
verified commit; the old `main`-lineage work is preserved separately as tag
`archive/sprint1-df90185-lineage` → `e8bbfc2` and on the previous remote tip).

| Check | Result |
| --- | --- |
| `git merge-base --is-ancestor 999a5fa HEAD` | true — `999a5fa` is the parent of `afdf577` |
| `versionCode` / `versionName` | 19 / `1.0.0.3` (unchanged from the verified baseline) |
| Actions `51561288969` — Build Official Unsigned Release APK | **success** (commit `4884cda`) |
| Actions `51561288949` — Build QA & Release APKs, step *Run Combined KSP, Compile, Lint & Unit Tests (Debug + Release)* | **success** (commit `4884cda`) |
| Check runs on `4884cda` | `build_unsigned_release: success`, `combined_verification: success`, `H3-Combined-Report: success` |
| Archived branch `e8bbfc2` build | **failure** (run `51559050442`) — further evidence it was not a mergeable base |

Not executed here and therefore **not** claimed as passing: instrumented (device) tests
(`instrumented_verification` was skipped by the workflow), and the 30 manual regression scenarios of
item 17. No APK was installed or exercised on a device from this sandbox.

---

## 7. Rollback

- Revert the two commits: `git revert 4884cda afdf577` (no schema, data or dependency changes, so no
  migration rollback is involved).
- Restore the previous state of this branch entirely: `git reset --hard 999a5fa` (verified baseline).
- The archived `main`-lineage work is untouched and reachable via the tag `archive/sprint1-df90185-lineage`.
