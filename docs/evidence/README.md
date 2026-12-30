# Evidence

Generated, not written by hand. Recreate any of it with the command in the file.

| File | Produced by | Shows |
|---|---|---|
| `pipeline-demo-fixture.json` | `scripts/skills_run.py … --checkpoint docs/evidence/pipeline-demo-fixture.json` | one full loop on an isolated fixture: route, loaded skills (sha256), gate exit codes, failure signature, correction, reverified pass |
| `pipeline-demo-fixture.log` | same run, `set -x`, plus a before/after tree hash | the commands, the exit codes, and that `app/` was byte-identical before and after |
| `agent-recovery-unit-test.json` | `scripts/skills_run.py … --evidence-dir docs/evidence` + `--resume --agent-fix` | the agent-assisted loop on a fixture: `agent_recovery` (exit 3) → audited fix → `recovered_agent` (exit 0) |
| `agent-recovery-demo.log` | `set -x` around those runs | commands, exit codes, the packet summary, the diff, a refused cheating fix (exit 2), a no-progress fix (`exhausted`, exit 1), and the `app/` tree hash unchanged |
| `agent-recovery-fix-*.json` | written by the agent | the recorded justification/root cause used in the demo, including the one the guard refused |
| `recovery/*.json` | `scripts/skills_run.py` | the packets themselves: class, probes with exit codes, affected files, docs, prohibitions, snapshot |
| `latest.json` | `scripts/skills_verify.py --all --json --write docs/evidence/latest.json` | gate results for the current tree |

Statuses in a checkpoint are `passed`, `recovered`, `needs_human`, `loop_prevented`. Only the first
two exit 0. `functional_proof` is false everywhere: gates prove consistency, not behaviour.
