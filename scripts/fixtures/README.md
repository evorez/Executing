# Fixtures

Throwaway trees and raw failure samples. They exist so the pipeline and the recovery loop can be
tested and demonstrated on code that is *allowed* to be broken. Copy them to `/tmp` before a run:
`cp -r scripts/fixtures/broken-unit-test /tmp/`.

| Path | What it is | Used by |
|---|---|---|
| `broken-res-ref/` | a typo'd `R.string` reference — the one class a deterministic repair can fix | `test_skills_run.py`, `res_ref_check.py --root` |
| `unrepairable-drawable/` | a missing drawable with no close match: no mechanical repair applies, so the loop must brief an agent | `test_skills_run.py` |
| `broken-unit-test/` | a real failing unit test (`check.py` runs it) with a bug in production code — the agent-assisted positive case, and the negative cases (editing the test, changing nothing) | `test_agent_recovery.py` |
| `broken-db-migration/` | `@Database(version = 7)` with migrations stopping at `5->6`; `check.py` parses the version and the `Migration(from, to)` steps and fails on the gap — a real static invariant | `test_agent_recovery.py` scenario H, `demo_agent_recovery.sh` |
| `failure-samples/*.txt` | raw failure text per class. Each file states its provenance: `captured` from a run in this repo, or `synthesized` from a documented tool format (no JDK/emulator here, so no Kotlin/Gradle/Room output can be produced) | `test_agent_recovery.py` |

Nothing here is a gate on `app/`. `scripts/fixture_gate.py --root <fixture>` runs a fixture's own
`check.py`; a fixture passing proves the fixture's invariant and nothing about the product.
