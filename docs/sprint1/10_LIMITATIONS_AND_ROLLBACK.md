# Known Limitations, Open Issues & Rollback

## Limitations (deliberate)

1. **No Drive REST client in this source.** Sprint 1 does not invent one; "Drive backup" here is
   the existing SAF folder/document writer. `drive.appdata` scope work remains future work and
   must not be faked.
2. **No billing client.** Play Billing is a boundary (`BillingEntitlementInput`) only. Nothing
   charges, nothing simulates a purchase.
3. **Backup UI not yet migrated to `BackupUiState`.** The reducer/labels/tests exist; the large
   `BackupRestoreScreen` still uses its own strings. Contradictory "Synced" text does not exist in
   this source.
4. **Legacy adoption prompt UI is not wired.** The policy, adopter and per-account decision store
   are implemented and tested; the confirmation dialog in the post-sign-in flow is pending.
   Until it is wired, `PromptUser` plans are simply not executed — no data is moved, nothing is
   deleted, and `executing.db` stays untouched.
5. **Appearance/font/nav preferences remain device-level** (not per-account). Documented for
   owner decision.
6. **Process restart on session change** is intentional (strongest anti-stale-workspace
   guarantee) but produces a brief cold start rather than an in-place transition.
7. **Instrumentation tests were not run** (no emulator/SDK in this environment).
8. **Premium enforcement flags stay off** to avoid introducing new paywalls; see the matrix.

## Remaining issues / recommended next steps

1. Wire the legacy-adoption dialog for `LegacyAdoptionPlan.PromptUser`.
2. Migrate `BackupRestoreScreen` to `BackupUiState` + `BackupStatusLabels`.
3. Add instrumented tests for: widget privacy after logout, notification privacy, dev/official
   coexistence, deep-link gating.
4. Add an Android OAuth client for `in.evorez.executing.dev`.
5. Decide the ambiguous Premium classifications listed in `07_FREE_PREMIUM_MATRIX.md`.
6. Consider per-account privacy preferences (widget visibility, journal previews).
7. Run the full CI matrix (`testDebugUnitTest`, `lintDebug`, `assembleDev`,
   `connectedDebugAndroidTest`) and paste the results into `08_TEST_RESULTS.md`.

## Rollback instructions

Repository:

```bash
git checkout arena/cf5b18be-executing
git log --oneline            # identify the sprint commits
git reset --hard df90185     # back to the pre-sprint tree
```

`main` was never modified, no tag was created, no release was overwritten, and no force-push was
performed, so `git checkout main` is already a clean fallback.

Device / data:

* Sign-out does not delete anything. Local account workspaces stay as
  `executing_ws_<hash>.db`; legacy data is either untouched (`executing.db`) or preserved as
  `executing_legacy_preserved_<ts>.db*`.
* Installing a pre-sprint build will use `executing.db` again; delete the `executing_ws_*` files
  if a truly clean state is wanted (that *does* delete per-account data — export first).
* Signing keys were never read, copied or logged.
