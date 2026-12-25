# RESUME HERE — state of the work (read this first in a new chat)

Last updated: 2026-12-24. Everything below is **committed and pushed to GitHub**; nothing lives only in
a chat window.

## Where the code is

| Anchor | Value |
| --- | --- |
| Repo | `evorez/Executing` |
| Working branch | `arena/cf5b18be-executing` (P3 head `ec2b354`) |
| Release gate branch | `arena/bce92a81-executing` @ `d0185c4e44f329d197210762908af5531064ec2f` |
| Signed release commit | `d0185c4e44f329d197210762908af5531064ec2f` (version **1.0.0.8** / versionCode **24**) |
| Tags | `p1.3-v1.0.0.5` (1445194), `p2-v1.0.0.6` (9853738), `p3-v1.0.0.7` (ec2b354), `p3.2-v1.0.0.8` (d0185c4) |

To recover a fresh checkout: `git fetch --all && git checkout arena/cf5b18be-executing`.

## What is done

- **Room v10** — `accountId` on all 36 tables, additive migration, pre-upgrade snapshot, no destructive
  fallback.
- **Option B isolation** — one Room file per Google account (`executing_acct_<sha256>.db`), per-account
  attachment folders, empty locked workspace while signed out, sign-in binds + relaunches, sign-out is a
  full lockdown (never deletes the account file).
- **Legacy import** — one-time prompt, copy (not move) with re-stamping, permanent device-wide decline.
- **Background safety** — workers, services, tiles and widgets refuse to touch data when no workspace is
  bound.
- **P1.3 backup/restore hardening** — strict validation with diagnostics, preview with merge/replace and
  typed `REPLACE`, single-transaction restore with encrypted pre-restore journal and crash recovery,
  attachments staged then moved after commit, duplicate-free idempotent merge, weak-password warning.
  Details and the full device checklist: `docs/sprint1/04-backup-restore-safety-report.md`.
- **P2 Free/Premium separation** — one owner of Premium state (`domain/entitlement/EntitlementManager`),
  locked-down Free baseline (no permissive cold start, sign-out resets to Free), repository no longer
  defaults to "all locks off", advanced widget customization is Premium with read-only Free fallback,
  editions fall back to Classic with an explicit message, honest "Restore Purchases" that cannot grant
  Premium. Report: `docs/sprint1/05-free-premium-entitlement-report.md`.

## What is outstanding

1. **Approve the signed build** of 1.0.0.8: GitHub Actions run `51727255660` → *Review deployments →
   production-signing → Approve*. The unsigned handoff build runs automatically; the signed APK then goes
   to the private release in `evorez/Executing-` (never to a public release or Play). Older 1.0.0.5 run
   `51674660956` is superseded.
2. **Device testing** of everything above — nothing has been run on a phone yet. Checklists:
   `docs/sprint1/04-backup-restore-safety-report.md` §7 (backup/restore) and
   `docs/sprint1/05-free-premium-entitlement-report.md` §8 (Free-mode fallback, 10 steps) and
   `docs/sprint1/06-p3-theme-ios-cards-report.md` §8 (15-step visual checklist).

## Rules that must keep applying

- Google Sign-In only. No Hilt, no e-mail/password, no guest mode.
- Every deliverable is an **official signed release** (`in.evorez.executing`); delivery via private repo
  artifact/release only — never a public release, never Play.
- Never `fallbackToDestructiveMigration`; never delete an account's database on sign-out.
- Keep `production` OAuth client ID in `res/values/google_auth.xml`; Premium enforcement stays on.
- CI: `pre-release-gate.yml` (lint ∥ debug tests ∥ release tests) is the fast gate (~15–20 min);
  `guard-compile.yml` is the ~8 min compile check. `release-official-signed.yml` runs from protected
  `main` and needs the owner's approval on the `production-signing` environment.
