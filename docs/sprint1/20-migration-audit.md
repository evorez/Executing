# 20 — Room migration audit

Date: 2026-12-24 · Branch `arena/c10a585d-executing` · Not pushed.

## Why a script and not a test

The owner's standing requirement is a Room migration audit. The honest state: a *runtime*
`MigrationTestHelper` suite cannot run in this environment, because Room writes
`app/schemas/N.json` only during a Gradle build, and those files are not in the repo. Until they
are committed, any step-by-step upgrade test would fail on a missing asset rather than on a real
migration bug.

So the audit is static and repeatable instead: `python3 scripts/migration_audit.py --write` reads
the source and checks the six properties that actually decide whether an upgrade loses data.

## Result — all six pass

| # | Check | Result |
|---|---|---|
| 1 | Chain contiguous v1 → v10 | 9 of 9 steps declared |
| 2 | Every migration registered in `ALL_MIGRATIONS` | 9 of 9, no orphans |
| 3 | Every `@Entity` listed in `@Database` | 36 of 36 |
| 4 | No `fallbackToDestructiveMigration*` anywhere | none |
| 5 | `exportSchema = true` + `room.schemaLocation` | yes / `$projectDir/schemas` |
| 6 | No unguarded `DROP TABLE` / `DELETE FROM` in migrations | none |

Two `DELETE FROM` statements in `MIGRATION_1_2` (`planner_blocks`, `tasks`) are real but
intentional: the rows are copied into the unified habits tables immediately above them. They now
carry a `// migration-audit:` annotation with that reason, so the script can tell a deliberate
legacy cleanup from data loss instead of flagging both.

## What was actually found

Nothing broken. The upgrade path is contiguous, fully registered, non-destructive, exports its
schema and keeps a pre-upgrade file copy (`snapshotBeforeSchemaUpgrade` →
`<db>.pre_v10_snapshot`) before Room opens the database.

## Plan B

If a future schema bump lands without its migration, `migration_audit.py` fails with the exact
step that is missing — run it before every release tag. If `MigrationTestHelper` is wanted later,
the sequence is: build once to generate `app/schemas/*.json`, commit them, then add the instrumented
test; nothing in the current code blocks that.

## Unverified

Not compiled and not run on a device. The audit reads source only; it cannot prove that a
migration's SQL produces the schema Room expects. That proof needs the exported schema JSONs.
