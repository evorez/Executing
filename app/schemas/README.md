# Room schemas

`room.schemaLocation` is `app/schemas` (`app/build.gradle.kts`, `ksp { }` block), so the first
Gradle build writes one JSON per database version here: `1.json` … `10.json`.

Why this folder matters:

- `MigrationTestHelper` reads these files as **androidTest assets**. That source set is now wired
  (`sourceSets { getByName("androidTest").assets.srcDir("$projectDir/schemas") }`), which it was
  not before 2026-12-24 — so the test could never have run even if the files existed.
- `docs/migration-audit.md` proves the migration chain from source; these JSONs are the artifact
  that lets the same chain be *executed* step by step.

Rule: after any entity or migration change, build once and **commit the new JSON**. An uncommitted
schema means the next person's `MigrationTestHelper` run covers a different history than the app.

Status: empty today because this sandbox has no JDK and Gradle has never run here. That is a
missing artifact, not a passing test.
