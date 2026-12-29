# 18 — Silent failure hardening + cloud message i18n

Date: 2026-12-24 · Branch: `arena/c10a585d-executing` · Not pushed.

## Static audit moved

| Check | Before | After |
|---|---|---|
| B — hardcoded UI copy (data/domain/platform) | 185 | 157 |
| D — swallowed failures (cloud/backup/workspace) | 25 | 23 |

## What changed

**D (swallowed failures) — 5 sites that hid a real failure, now logged**

| File | Was | Now |
|---|---|---|
| `CloudBackupScheduler.kt` ×3 | WorkManager unavailable → `return`, no trace; toggle stays ON, nothing ever schedules | `Log.w(TAG, "WorkManager unavailable - automatic cloud backup is NOT scheduled")` |
| `CloudBackupChangeObserver.kt` | settings snapshot read failed → change-triggered backup silently skipped | `Log.w(...)` naming the skip |
| `CloudBackupCredentialStore.kt` | stored password unreadable → reported as "no password", user re-prompted with no reason | `Log.w(...)` saying the next backup will ask again |

The other 18 D-sites were reviewed and left alone on purpose: they are null-returning probes
(`is…`/`detect…` helpers, `init` returning null by design, `getInstance` guards) where a null is
the documented answer, not a hidden error.

**B (hardcoded copy) — `CloudAccountController.kt`**

28 user-facing status literals → 26 resource keys (`cloud_msg_*`), each with Hindi, Urdu and
Russian. Nothing in that file now builds a user-visible sentence in Kotlin.

## Verification

- `scripts/preflight.py` → PASS (no new violations; `text_literals` 153 unchanged because the
  audit counts `ui/`, and this file is `data/`).
- All four `strings.xml` parse clean (`xml.dom.minidom`).
- Brace/paren balance 0 for every touched Kotlin file.
- **Not compiled.** No Gradle build was run in this environment; the guard only runs on push and
  pushing is on hold by owner instruction. Treat the Kotlin above as unverified until CI sees it.

## Plan B

If the `cloud_msg_*` keys turn out to be duplicated by strings already present under other names,
the keys can be deleted and the call sites pointed at the existing ones — the replacements are
one-liners, so a revert of this single commit is enough to get back to the literals.
