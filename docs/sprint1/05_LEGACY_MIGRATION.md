# Database & Legacy Migration Report

## Nothing destructive

* No Room schema change was made. Entities, DAOs and `version = 4` are untouched.
* `DatabaseMigrations.ALL_MIGRATIONS` is still the only migration path and
  `fallbackToDestructiveMigration()` is still absent.
* Existing backup formats (JSON, portable encrypted `.execbak`) are unchanged, so backups made
  by 1.0.0.x restore into a workspace unchanged.

## Pre-account ("guest era") data

Earlier builds wrote everything to `executing.db` with no owner. That file is now the **legacy
workspace** and is never used directly any more.

Decision matrix (`LegacyWorkspacePolicy.plan`, unit tested):

| Legacy data | Account workspace | Recorded decision | Plan |
| --- | --- | --- | --- |
| no | — | — | `NoLegacyData` (fresh start) |
| yes | exists | any | `UseExistingAccountWorkspace` (never overwritten) |
| yes | no | none | `PromptUser` (explicit confirmation required) |
| yes | no | ADOPT | `AdoptLegacyIntoAccount` |
| yes | no | KEEP_SEPARATE | `PreserveLegacyAndStartEmpty` |

`LegacyWorkspaceAdopter.adoptInto()`:
1. refuses invalid account ids and existing workspaces;
2. copies `executing.db` + `-wal`/`-shm`/`-journal` into the account file **with all databases
   closed**;
3. renames the originals to `executing_legacy_preserved_<timestamp>.db*` — never deletes;
4. records the decision per account in the session store.

Data is therefore never assigned to "the first Google account selected": an explicit,
per-account confirmation is required, and the untouched legacy file remains on disk for a
one-command rollback.

## Rollback

`git reset --hard df90185` restores the pre-sprint source. On-device, the app will use
`executing.db` again if you point a 1.0.0.x build at it; the preserved snapshots are named
`executing_legacy_preserved_*` if they need to be restored by hand.
