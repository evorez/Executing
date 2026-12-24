# RESUME HERE — state of the work (read this first in a new chat)

Last updated: 2026-12-24. Everything below is **committed and pushed to GitHub**; nothing lives only in
a chat window.

## Where the code is

| Anchor | Value |
| --- | --- |
| Repo | `evorez/Executing` |
| Working branch | `arena/cf5b18be-executing` @ `f2c82913a46b4cc31a5336eac8e21174afa3c8f6` |
| Release gate branch | `arena/bce92a81-executing` @ `1445194167497711fd019e9a37f588c26990a27f` |
| Signed release commit | `1445194167497711fd019e9a37f588c26990a27f` (version **1.0.0.5** / versionCode **21**) |
| Tag | `p1.3-v1.0.0.5` |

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

## What is outstanding

1. **Approve the signed build** of 1.0.0.5: GitHub Actions run `51674660956` → *Review deployments →
   production-signing → Approve*. Unsigned build already succeeded; the signed APK then goes to the
   private release in `evorez/Executing-` (never to a public release or Play).
2. **Device testing** of everything above — nothing has been run on a phone yet. The checklist is in
   `docs/sprint1/04-backup-restore-safety-report.md` §7 (valid restore, corrupt file, kill mid-restore,
   merge twice, restore into another account, widgets locked after logout, reboot with no session).

## Rules that must keep applying

- Google Sign-In only. No Hilt, no e-mail/password, no guest mode.
- Every deliverable is an **official signed release** (`in.evorez.executing`); delivery via private repo
  artifact/release only — never a public release, never Play.
- Never `fallbackToDestructiveMigration`; never delete an account's database on sign-out.
- Keep `production` OAuth client ID in `res/values/google_auth.xml`; Premium enforcement stays on.
- CI: `pre-release-gate.yml` (lint ∥ debug tests ∥ release tests) is the fast gate (~15–20 min);
  `guard-compile.yml` is the ~8 min compile check. `release-official-signed.yml` runs from protected
  `main` and needs the owner's approval on the `production-signing` environment.
