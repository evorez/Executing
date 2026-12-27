# Sprint 1 — Implementation Report

Branch `arena/cf5b18be-executing` · base `999a5fa85dfbad3ce475606d80d4f2640de275fb` · version **1.0.0.3 (19)** ·
package `in.evorez.executing`.

This report is written against the **correct source lineage**. It replaces the earlier Sprint 1
documents that were produced against `main` (`df90185`) and are archived with tag
`archive/sprint1-df90185-lineage`.

Everything below is either **implemented and compiled by CI**, or explicitly marked as **not done**.
No test is reported as passing unless it actually ran.

---

## 1. Source audit (short form; details in `00-corrected-lineage-audit.md`)

| Item | Value |
| --- | --- |
| Development source | `arena/bce92a81-executing` @ `999a5fa` (568 files, 339 Kotlin, 57 test files) |
| Auth | Credential Manager (`GoogleCredentialManagerClient`), `GoogleSignInScreen`, `AuthStartupPolicy` |
| Drive | `GoogleDriveAuthClient`, `GoogleDriveAppDataClient`, scope `drive.appdata` only |
| Backup | `CloudBackupCoordinator` (verify-before-prune), `CloudBackupWorker/Scheduler/ChangeObserver` |
| Database | Room v9, 20 DAOs, `DatabaseMigrations.ALL_MIGRATIONS`, **no** destructive fallback |
| Entitlements | `EntitlementEngine`, `PremiumPlanCatalog` (₹99 / ₹249 / ₹799 / ₹1,499) |
| Cloud retention | `CloudAccountExtensionSettings.MAX_CLOUD_GENERATIONS = 3` ✔ matches §08 |

## 2. Implementation checklist

| § | Requirement | Status |
| --- | --- | --- |
| 02 | Google Sign-In mandatory, one account, no guest, no bypass | **Done** (startup policy + shell gate) |
| 02 | No in-app account switcher | **Done** (both "Switch Account" buttons removed) |
| 03 | Never show dashboard before auth resolves | **Done** for startup and mid-session sign-out |
| 03 | Central 7-state auth manager (Initializing … AuthenticationError) | **Not done** — current state lives in `CloudAccountUiState`; see §17 |
| 04 | Confirmed sign-out, private surfaces cleared, back stack cleared | **Mostly done** — see §3 below |
| 04 | "Close active account database access" | **Not done** — requires the restart-based switch (§5) |
| 05 | Per-account data isolation | **Foundation only** — see §4 |
| 06 | Legacy migration with explicit confirmation | **Model only** — decision store implemented, no UI |
| 07 | Offline-first, no auth call per launch | **Preserved** (policy reads persisted session; no network on launch) |
| 08 | Drive backup stability, 3-snapshot retention | **Verified existing** (retention already 3, verify-before-prune); no code change needed |
| 09 | Single backup state, no "Synced" during upload | **Partial** — SYNCED now reads "Backed up"; full state machine not built |
| 10 | Restore safety / conflict choices | **Pre-existing and preserved** (`resolvePostDiscoveryDecision`, conflict prompt) — not re-verified on device |
| 11 | Dev variant `in.evorez.executing.dev` | **Not done** |
| 12 | Genuine Free, no owner bypass | **Done** — production authority returns no trusted entitlement |
| 13 | Enforcement in themes/editions | **Done** (enforcement ON + continuous reconciliation) |
| 14 | Billing boundaries | **Pre-existing** (`PlayBillingEntitlementSnapshot`, `PremiumPlanCatalog`, pricing) |
| 15 | Eliminated features absent | **Verified absent** (no guest mode, no leaderboards, no boss battles) |
| 16 | No visual redesign | **Respected** |
| 17 | 30 regression scenarios executed | **Not done** — no device available (see §7) |

## 3. Logout behaviour (as implemented)

`CloudAccountController.signOut()` now runs, in order:

1. cancel account-scoped cloud workers (`CloudBackupScheduler.cancelAllForAccount`)
2. clear wrapped backup credential (`CloudBackupCredentialStore.clearForAccount`)
3. invalidate the Drive access token in memory
4. delete cached profile avatar
5. `googleAuthClient.signOut()` (clears Credential Manager session state)
6. clear account metadata in preferences
7. **new:** `ReminderScheduler.cancelAll()` — cancels scheduled alarms, WorkManager sync and any posted notification
8. **new:** `WidgetRefreshScheduler.refreshAll()` — repaints widgets so no personal content remains
9. clear pending post-auth navigation and error state

Then the shell's new guard observes `sessionAuthenticated == false` and navigates to `AUTH_GATE` with
`popUpTo(graph.startDestinationId) { inclusive = true }`, so Back cannot re-enter the dashboard.

The single Sign Out action on the sign-in screen now opens a confirmation dialog (previously it
signed out immediately). Not done on logout: device account removal, permission revocation, local
record deletion, Drive backup deletion — all deliberately untouched, per owner instruction.

## 4. Data isolation (what exists, and the decision I need)

**Implemented foundation** — `data/workspace/AccountWorkspace.kt`:

- workspace name derived from the stable account key (`sha256("google_sub:<sub>")`), never e-mail/name
- one DB file per account: `executing_acct_<24-hex>.db`
- `executing.db` remains the legacy / unassigned store and is never deleted
- `executing_locked.db` is an empty sandbox for the signed-out state
- legacy assignment is a stored, per-account **explicit decision** (`ADOPT` / `SEPARATE`); unknown
  decisions throw instead of silently defaulting
- `ExecutingDatabase` now caches one instance per workspace file and exposes `closeAllInstances()`;
  the default file is unchanged, so existing installs behave exactly as before

**Not wired yet:** binding on sign-in / lockdown on sign-out. Doing it correctly needs one decision,
because `ExecutingApplication.database` is a process-lifetime lazy and `ExecutingRepository` captures
it — a workspace switch inside a live process leaves a stale handle.

- **Option A (restart-based switch):** persist the pointer, `closeAllInstances()`, then restart the
  process. Correct and simple, but it aborts the current post-sign-in discovery/auto-restore flow,
  which today only runs inside the sign-in path (no startup discovery exists). Requires moving
  discovery/restore to a startup step first.
- **Option B (hot switch):** rebuild repository + view model on account change. Larger blast radius
  across 339 files.

I recommend A + a startup discovery step, and I did not ship either half-finished, because a botched
switch risks the owner's data. This is the one place where I stopped short of implementation.

## 5. Database / migration report

No schema change, no version bump (still Room **v9**), no new migration, no destructive fallback.
`DatabaseMigrations.ALL_MIGRATIONS` untouched. Workspace files are additive; the legacy file stays
readable by the current build, so rollback is simply installing the previous build.

## 6. Free / Premium matrix (as enforced today)

| Surface | Free | Premium | Enforced? |
| --- | --- | --- | --- |
| Core habits, tasks, calendar, routines, goals, journal, focus, trackers | ✔ | ✔ | n/a |
| Google Sign-In, Drive backup, encrypted backup/restore, App Lock, export | ✔ | ✔ | n/a |
| Classic edition | ✔ | ✔ | ✔ |
| Vertex / Neon / Lumina / Mochi / Aura editions | locked unless active temporary reward pass | ✔ | **✔ enforced** |
| Active-task cap (6) | no cap | no cap | **not enforced** (see below) |
| Widget customisation | unrestricted | unrestricted | **not enforced** (see below) |

Removed bypasses: default `enforceThemeLocks = false`, edition-lock checks skipped on restore/expiry,
owner/premium shortcuts (none existed in this source), in-app account switching, and the shell's
`AUTH_GATE → HOME` navigation that ignored authentication.

Deliberately not enforced, flagged for your decision: the 6-active-task cap (would be a *new* paywall
on core task tracking) and the widget-customisation lock (the flag is not wired to
`UniversalWidgetBoard`'s `WidgetCustomizationPolicy` seam, so enabling it would be inert).

## 7. Test & build evidence

| Check | Result |
| --- | --- |
| Run `51581722690` — *Run Combined KSP, Compile, Lint & Unit Tests (Debug + Release)* | **success** on `761b047` |
| KSP + Kotlin compile (debug, release, unit-test, androidTest sources) | **success** |
| `:app:lintRelease` | **success** |
| `:app:testDebugUnitTest` + `:app:testReleaseUnitTest` (incl. 6 new `Sprint1AccountWorkspaceTest` cases) | **success** |
| Run `51561288969` — release APK build, earlier commits | **success** |
| `instrumented_verification` (device tests) | **skipped by the workflow** — not executed, not claimed |
| 30 manual regression scenarios (§17) | **not executed** — no device available |

Two compile failures were found and fixed by CI before this passed (`WidgetRefreshScheduler.refreshAll`
does not exist; the function is on `WidgetRefresher`). Earlier commits `cbea74c`/`308757e` therefore
failed the gate — recorded here rather than hidden. Findings such as the login bypass come from source
reading; they are **not** device-verified.

### Commits on this branch above the verified baseline

```
761b047 fix(widget): repaint widgets through WidgetRefresher on sign-out
f1bd178 ci: trigger verification run for compile diagnostics
3cf37fc chore(ci): temporary failure-only compile annotation step      (reverted)
eaa05e4 chore(ci): temporary compile-diagnostics workflow              (removed)
308757e fix(auth): close login bypass and force exit on sign-out
cbea74c feat(session): account workspace boundary and complete sign-out
cdd0a8b docs(sprint1): corrected-lineage audit
4884cda feat(premium): enable real entitlement enforcement with no bypass
afdf577 fix(auth): make Google Sign-In the mandatory first gate
```

`git diff 999a5fa HEAD -- .github/` is empty: **no release workflow changed**. The two temporary
diagnostic commits only existed to surface compiler errors into check-run annotations (job logs are
not reachable from the agent sandbox) and are fully reverted.

## 8. Files changed this sprint

```
new  data/workspace/AccountWorkspace.kt
new  test/Sprint1AccountWorkspaceTest.kt
edit data/db/ExecutingDatabase.kt          (per-file instances, closeAllInstances)
edit data/cloud/CloudAccountController.kt  (complete sign-out teardown)
edit ui/navigation/ExecutingAppShell.kt    (auth gate + sign-out exit)
edit ui/screens/auth/GoogleSignInScreen.kt (No switch-account, confirmed sign-out)
edit ui/screens/settings/AccountCloudBackupScreen.kt ("Backed up", no switch-account)
edit domain/engine/AuthStartupPolicy.kt    (auth first)
edit domain/engine/EntitlementEngine.kt    (PRODUCTION_ENFORCED)
edit ui/ExecutingViewModel.kt              (enforcement + edition reconciliation)
```

## 9. Remaining issues / known limitations

1. Per-account workspace binding not wired (needs the §4 decision).
2. No legacy-adoption UI yet (model + decision store only).
3. No central 7-state auth manager; state is split across `cloudUiState` and preferences.
4. Dev variant and its separate OAuth client not created.
5. Deep-link / widget / notification entry points are contained by the navigation gate but have no
   per-entry-point authentication guard.
6. Backup status is a single enum, not a full state machine; timestamps/sizes not audited on device.
7. 30 regression scenarios unexecuted.

## 10. Rollback

- Revert this sprint: `git revert 308757e cbea74c 4884cda afdf577` (no schema, dependency or data change).
- Full reset to verified baseline: `git reset --hard 999a5fa`.
- Previous wrong-lineage work remains available at tag `archive/sprint1-df90185-lineage`.

## 11. Roadmap status

Sprint 1 is **not complete**. Authentication, logout navigation and edition entitlement enforcement are
landed and CI-verified. Account isolation, legacy adoption, dev variant and the regression matrix are
open, in that order. Sprint 2 (visual work) untouched, as required.
