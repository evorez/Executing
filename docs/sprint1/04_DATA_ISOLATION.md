# Data Isolation Report

## Strategy (ADR-001): one SQLite file per account

`data/workspace/AccountWorkspaceNaming.workspaceDatabaseName(accountId)` =
`executing_ws_<sha256(accountId)[0..23]>.db`.

Chosen over a shared table with an `accountId` column because:
* physical separation — a forgotten `WHERE` clause cannot leak another account's rows;
* no schema migration of the 15 existing entities (rollback-safe by construction);
* deterministic naming ⇒ signing back in with Account A reopens *exactly* Account A's file.

Ownership key = the Google **`sub`** claim (`accountId`). Display names and e-mail strings are
never used for ownership because both can change.

## What is isolated

Habits, logs, routines, goals, milestones, tasks, planner blocks, journal, trackers & tracker
logs, focus sessions, templates, reviews, reward records, insights/stats/score (derived from the
per-account DB), premium/reward rows, profile identity (session store per account), cached media
(cache cleared on sign-out), and all backup metadata that lives in the account DB.

Appearance/font/nav preferences stay device-level by design (they are not personal records);
this is called out for owner review in `07_FREE_PREMIUM_MATRIX.md` / limitations.

## Entry points covered

| Entry point | Handling |
| --- | --- |
| App UI | Gate in `MainActivity` before any authenticated composition. |
| Widgets | `Context.executingWorkspaceDatabase()` → account DB or locked sandbox. |
| Notifications / receivers / alarm service | Same resolver; `ReminderScheduler.cancelAll()` on sign-out. |
| Boot / timezone receiver | Resolves through the same helper ⇒ locked sandbox while signed out. |
| Deep links (`navigate_to` extras) | Only consumed inside the authenticated shell. |
| Share intents / shortcuts / QS tiles | Not registered as separate entry points; they route through `MainActivity`. |
| Restore recovery | `pendingRestoreRecovery` waits for `Authenticated && workspaceReady`. |
| Background workers | Epoch guard (`AuthStateManager.isEpochCurrent`) + workspace resolver. |

## Account A → sign out → Account B

1. A's DB handle is closed and evicted; A's file stays on disk (preserved, untouched).
2. B signs in → B's own file is created empty (or its existing file is reopened).
3. Nothing merges: there is no code path that copies rows between two workspace files.
4. A signs back in → A's file reopens with every record intact.
