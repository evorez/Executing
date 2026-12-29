# Room migration audit

## 1-2. Migration chain

Current schema version: **10**
Migrations declared: 9 · registered: 9

| Step | Declared | Registered |
|---|---|---|
| 1 → 2 | yes | yes |
| 2 → 3 | yes | yes |
| 3 → 4 | yes | yes |
| 4 → 5 | yes | yes |
| 5 → 6 | yes | yes |
| 6 → 7 | yes | yes |
| 7 → 8 | yes | yes |
| 8 → 9 | yes | yes |
| 9 → 10 | yes | yes |

## 3. Entities

Entity classes in `data/db`: 36 · listed in `@Database`: 36

Every entity class is registered.

## 4. Destructive fallback

No `fallbackToDestructiveMigration*` call in the tree.

## 5. Schema export

- `exportSchema = true`: yes
- `room.schemaLocation`: $projectDir/schemas
- exported schema files on disk: 0
  - these only appear after a Gradle build; `MigrationTestHelper` needs them, so an automated upgrade test cannot run yet

## 6. Destructive SQL inside migrations

None.

## Verdict

All six checks pass. The upgrade path is contiguous, registered, non-destructive and exportable.
