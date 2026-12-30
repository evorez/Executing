# Evidence

Generated, not written by hand. Recreate any of it with the command in the file.

| File | Produced by | Shows |
|---|---|---|
| `pipeline-demo-fixture.json` | `scripts/skills_run.py … --checkpoint docs/evidence/pipeline-demo-fixture.json` | one full loop on an isolated fixture: route, loaded skills (sha256), gate exit codes, failure signature, correction, reverified pass |
| `pipeline-demo-fixture.log` | same run, `set -x`, plus a before/after tree hash | the commands, the exit codes, and that `app/` was byte-identical before and after |
| `latest.json` | `scripts/skills_verify.py --all --json --write docs/evidence/latest.json` | gate results for the current tree |

Statuses in a checkpoint are `passed`, `recovered`, `needs_human`, `loop_prevented`. Only the first
two exit 0. `functional_proof` is false everywhere: gates prove consistency, not behaviour.
