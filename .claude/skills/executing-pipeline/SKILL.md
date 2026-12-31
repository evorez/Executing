---
name: executing-pipeline
description: The mandatory engineering pipeline for this repository - understand, analyse, inspect source, select and read the relevant skills, research when the repo cannot answer, implement, test, verify, then loop on failure. Load this FIRST for any substantial task, before picking a domain skill. It routes with scripts/skills_route.py, verifies with scripts/skills_verify.py, and runs the route-load-verify-recover loop as an executable script (scripts/skills_run.py) with a machine-readable checkpoint. It forbids claiming success from a compile.
metadata:
  owner: repo
  introduced: 2026-12-29
---

# Executing — the pipeline

Twelve steps. They are cheap; skipping them is what costs days. Each step names a command so the
step is a fact you can paste into a report, not a mood.

```
Understand → Analyse → Inspect source → Select skills → Read skills → Research web
   → Re-evaluate → Implement → Test → Verify
        ✅ success → regression check → evidence → complete
        ❌ failure → diagnose → reconsider assumptions → re-route → research alternative
                   → implement again → reverify
```

## 0. The loop is executable — `scripts/skills_run.py`

Steps 4, 10 and the whole ❌ branch are implemented in one deterministic script. Use it as the
default for any task you can express as "this text + these files", and read its checkpoint as the
record of what actually happened:

```bash
python3 scripts/skills_run.py \
  --task "<what you are about to do>" \
  --paths <files you will touch> \
  --checkpoint docs/evidence/<task>.json
```

It does exactly this, and prints each step:

| Step | What it does | Where the proof lands |
|---|---|---|
| `ROUTE` | `skills_route.py` over all `SKILL.md` files | `routes[].route[]` with score and reason |
| `LOAD` | reads each selected `SKILL.md` | `loaded_skills[]`: path, sha256, line count, headings |
| `VERIFY` | runs the gates its loaded skills call for | `gates[].results[]`: status, **exit code**, output tail |
| `FAILURE` | captures the real failing text | `steps[].signature` |
| `REROUTE` | routes **the failure text**, loads the new skill | `routes[].trigger == "recovery"` |
| `CORRECT` | applies a known repair only when it is provably safe | `repairs[].changes[]`: file, from, to, why |
| `REVERIFY` | reruns the same gates | `gates[]` attempt 2+ |
| `RECOVERY` | no known repair matched: builds an agent brief (class, evidence, skills, docs) | `recovery[]`, packet JSON under `docs/evidence/recovery/` |
| `AGENTFIX` | audits a fix the agent declares, against the snapshot taken at brief time | `agent_fixes[].verdict` |
| `PROGRESS` | compares the new failure with the old one | `progress[]` |
| `HALT` | stops on `max_repairs`, a **repeated signature**, or a fix that changed nothing | `loop_guard`, `status` |

| Status | Exit | Meaning |
|---|---|---|
| `passed` / `recovered` | 0 | green on the first try / after a deterministic repair |
| `recovered_agent` | 0 | green after an agent fix that was audited, not trusted |
| `agent_recovery` | 3 | stopped on purpose, with a packet — an agent must act |
| `refused_unsafe_fix` | 2 | the fix edited tests, CI or a gate, or explained nothing |
| `exhausted` | 1 | a fix produced no measurable change; the loop will not spin |
| `loop_prevented` | 1 | same failure twice with no information gained |
| `needs_human` | 1 | nothing to work with: no skill matched at all |

`functional_proof` is always `false`: a green gate says the tree is consistent, never that the
feature works.

## 0b. Agent-assisted recovery — when no scripted repair exists

The script knows two repairs: a resource reference one typo away from a real resource, and a string
used but never defined. Everything else used to end at `needs_human`, which threw away the evidence
the run had already collected. It now ends at `agent_recovery` with a packet:

```bash
# 1. the loop stops with evidence, exit 3
python3 scripts/skills_run.py --task "<do>" --paths <file> --repo-root /tmp/copy \
  --checkpoint docs/evidence/<task>.json --evidence-dir docs/evidence
# 2. the agent reads the packet, fixes the cause, records the fix, and the same gates rerun
python3 scripts/skills_run.py --resume docs/evidence/<task>.json --agent-fix fix.json
```

The packet (`docs/evidence/recovery/<id>.json`) carries, per failure:

| Field | Content |
|---|---|
| `failure` | gate, exit code, signature, **class**, whether the classification is confident |
| `routes` | skills already loaded (path + sha256) and further skills the failure text routes to |
| `analysis` | the commands that were run (`rg`, `sed`, `ls`, `gh run list`) with their exit code and output |
| `affected` | files named by the failure, symbols extracted from it, tests that touch them |
| `research` | official documentation entry points for that class, with why each matters |
| `never` | the shortcuts this class forbids — editing the test, silencing the error, deleting the data |
| `snapshot` | sha256 of every text file at brief time; the fix audit diffs against this |

`fix.json` is small and checkable — `justification`, `root_cause`, `files`, `research`, `evidence`.
The audit (`assess_fix`) runs **before** any verification and refuses: a changed test file, `.github/`
or a gate script; a deleted file; a change the fix did not declare; a declared file that did not
change; no change at all; `fallbackToDestructiveMigration`, `@Ignore`, `@Suppress(`, `--continue`,
`continue-on-error: true` introduced.

Two classes are now proven end-to-end on fixtures, not only classified:
`broken-unit-test` (the test is the contract, the fix belongs in `src/main`) and `broken-db-migration`
(`@Database(version = 7)` with migrations stopping at `5->6`, which a real static check in the fixture
detects). The db fixture also proves two guard rules: editing the fixture's own `check.py` is
`guarded_path_touched`, and adding `fallbackToDestructiveMigration` is `banned_token_introduced`.
That second rule uses a token **baseline** per file, so a checker that merely *mentions*
`fallbackToDestructiveMigration` does not trip it.

The remaining seven classes are classification + probes + documentation only: no JDK, no Gradle, no
emulator and no browser engine exists in this sandbox, so Kotlin/Gradle/Room/Compose/lifecycle/CI
failures cannot be reproduced here. Do not describe those as verified recovery.

Nine classes are supported, each with its own probes, docs and prohibitions: `kotlin_compile`,
`gradle_dependency`, `compose_ui`, `lifecycle_crash`, `unit_test`, `resource`, `db_migration`,
`performance`, `ci`. Classification is two-tier — generic words count 1, class-defining shapes (an
`R.string.*` reference, `e: ….kt:12`, `AssertionError`) count 3 — because a resource error reading
"1 unresolved reference(s)" must not be filed as a Kotlin compile error.

**The loop continues only while something moves.** After a fix the script compares failure
signatures: a new signature, fewer failing gates or a changed exit code is progress, and a new packet
(round 2, 3, up to `--max-rounds`) is issued with the progress evidence attached. The same signature
after a fix is `exhausted`, not a retry.

**Who does what, in this mode.** The script classifies, gathers evidence, audits the fix against the
snapshot, reruns the gates and measures movement. The agent reads the evidence, decides the cause,
writes the fix and justifies it. Neither half is allowed to claim the other's work: a packet is not a
fix, and a fix is not a pass until the same gate exits 0.

**Automatic start.** `.claude/settings.json` registers `scripts/pipeline_hook.py` as a
`UserPromptSubmit` hook: a new prompt is routed before anything is planned, and the route is printed
to the agent. The hook script is tested directly (`echo '{"prompt": "..."}' | python3
scripts/pipeline_hook.py`); whether the harness fires it depends on the harness honouring the
settings file, which this sandbox cannot prove. When you are the agent, run the route yourself — do
not assume the hook fired.

**What is script-executable vs what is agent-driven** — do not blur this:

- **Script**: routing, loading and hashing skills, running gates, capturing exit codes and output,
  computing failure signatures, the loop guard, the two mechanical repairs (a reference that is one
  typo away from a real resource; a string used but never defined), the checkpoint.
- **Agent**: deciding that the request is in scope at all, reading a `SKILL.md` and letting it change
  the plan, choosing the real fix when no mechanical repair applies, judging whether a gate proves
  the thing the user asked for, and writing the human-facing evidence.

A checkpoint with `status: recovered` is a script fact. A ticket saying "the pipeline will handle it"
is not. Never present the second as the first.

Trials run on isolated copies, never on `app/`:

```bash
cp -r scripts/fixtures/broken-res-ref /tmp/broken-res-ref
python3 scripts/skills_run.py --task "broken string resource reference in a composable" \
  --paths /tmp/broken-res-ref/app/src/main/java/in/evorez/executing/Fixture.kt \
  --repo-root /tmp/broken-res-ref --auto-repair \
  --checkpoint docs/evidence/pipeline-demo-fixture.json
python3 scripts/test_skills_run.py      # repairable / brief-an-agent / loop-guard
python3 scripts/test_agent_recovery.py  # positive, partial, cheating, empty, no-progress, 9 classes
```

Run every check at once with `bash scripts/recheck.sh` (`--all` adds the slow audit gates).

`--auto-repair` is refused (exit 2) when `--repo-root` is this repository. Gates that take no
`--root` (preflight, strings, quality_bar, roadmap, v41, footguns, audits) report `SKIP` on a fixture
rather than a false pass.

## 1–3. Understand, analyse, inspect

- Restate the request in one sentence, including what is **excluded**. If the wording allows two
  readings, say which one you took.
- Read `CLAUDE.md` — rules, quality bar, "do not fix these". This file does not repeat them.
- Inspect before deciding: `rg` the symbol, read the file, read the test that already covers it. A
  plan built on an imagined file is the most expensive kind of wrong.

## 4. Select skills — do not guess

```bash
python3 scripts/skills_route.py "<what you are about to do>" \
  --paths <files you will touch>
```

The router is deterministic: glob discovery over `.claude/skills/*/SKILL.md`, path rules, English and
Hinglish keywords, IDF-weighted description overlap. Same input, same output, no model.

- Take the **top 3**. Add `--expand` when the task spans layers (e.g. schema + UI + CI).
- Trust a path rule over a keyword: a file under `ui/theme/` is a design-system question no matter
  how the task is phrased.
- If the route looks wrong, that is a finding — record it and route manually, don't proceed blind.

## 5. Read the skills — actually read them

Open each selected `SKILL.md`, follow its "Load this when" and non-negotiables, and open
`references/*.md` only when the answer depends on a number the SKILL.md does not carry. Then say, in
one line each, what the skill changed about your plan. If nothing changed, you either picked the
wrong skill or did not read it.

## 6. Research — only when the repo cannot answer

Repo first: source, tests, `docs/`, git history. Then official docs. Then the web (`web_search`,
`fetch_page`, or `agent-reach` for platform content). Cite what you used. An answer invented from
memory about an API that changed is a defect, not a shortcut.

## 7. Re-evaluate before writing code

After reading skills and research, re-answer: does the plan still hold? Name what changed. This is
the step that catches "the skill says this pattern is banned here".

## 8. Implement

Smallest change that satisfies the requirement. Behaviour, never aesthetics: edition identity,
themes and Liquid Glass navigation are off-limits without written owner approval (rule 1). No
feature changes ride along with a fix.

## 9. Test

Write the test that would fail if the change were wrong, and run what can run:

| Variant | Command | What it proves |
|---|---|---|
| JVM + Robolectric | `:app:testDebugUnitTest` | logic and framework behaviour |
| Compile | `:app:compileDebugKotlin` / CI `guard-compile` | that the code type-checks |
| Instrumented | CI `connectedDebugAndroidTest` | real Android runtime (emulator) |
| Device | manual checklist in `docs/OWNER-ACTIONS.md` §6 | the phone-only claims |

This sandbox has no JDK: the first real compile signal is CI. Read failures from check-run
annotations, not from logs (they are not downloadable here).

## 10. Verify — reuse the gates, never invent them

```bash
python3 scripts/skills_verify.py                 # fast gates
python3 scripts/skills_verify.py --all --ci      # + audits, footguns, CI state for HEAD
```

It runs `preflight.py`, `strings_audit.py`, `res_ref_check.py`, `quality_bar.py`,
`roadmap_verify.py`, `v41_verify.py`, `footgun-scan` and `final_audit.py`, and reports each gate's
exit code with what that gate actually proves.

**Compilation is not functional success.** A green verifier means the tree is consistent. It does
not mean the button works. Never write "verified" for behaviour you did not execute.

## ✅ On success

1. **Regression check** — rerun the gates plus the tests nearest the change; paste the numbers.
2. **Evidence** — `docs/` row or commit message carrying `path:line`, the command, and the exit
   code. A ✅ without a resolving reference is not ✅ (`scripts/roadmap_verify.py` enforces it).
3. **Complete** — say what is still unproven, by name. "Device-only: 3 items" is a complete answer;
   "all good" is not.

## ❌ On failure

1. **Diagnose** the actual message — the first error, not the tenth.
2. **Reconsider assumptions** — usually the plan, not the code.
3. **Re-route**:

   ```bash
   python3 scripts/skills_route.py "<the failure text>" --paths <the failing file>
   ```

   A compile error is a build skill; a flaky test is a test skill; a data-loss path is data safety.
4. **Research the alternative** if the first approach is genuinely blocked — say why it was blocked.
5. **Implement again**, then **reverify** from step 10. A retry without a changed assumption is just
   noise.

## Non-negotiables

1. **Never fabricate evidence.** No invented exit codes, no "tests pass" without a run, no ✅
   without `path:line`. Unverified stays ❌ and says why.
2. **Never weaken a test to make it pass.** A test that pinned a value that must change (`versionCode`)
   is a broken invariant — fix the invariant, not the assertion's teeth.
3. **Never bulk-apply a skill.** `.claude/skills/**` is reference; `app/` changes are hand-made.
4. **Never claim device behaviour** from a sandbox run.
5. **Never merge to `main` directly**; releases go through the signed workflow.
6. Keep it dependency-free — scripts use the Python standard library only, because CI runs them.

## Known limits of this pipeline

- The router is keyword-based. It does not understand "make it feel premium"; it understands paths
  and domain words. Feed it the file paths when the wording is vague.
- `final_audit.py` fails today on a missing `baseline-prof.txt`. That is a real, device-side gap, not
  a bug in the gate — do not "fix" it by deleting the check.
- CI logs are unreadable from this sandbox; use check-run annotations.
