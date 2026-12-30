#!/usr/bin/env bash
# Reproduce docs/evidence/agent-recovery-demo.log from a clean state.
#
#   bash scripts/demo_agent_recovery.sh
#
# Everything runs on a copy of scripts/fixtures/broken-unit-test in /tmp. The repository is never
# edited: the script prints the `app/` tree hash before and after so that claim is checkable.
# Exit code is 0 only if every expected status and exit code below actually happened.
set -u
cd "$(dirname "$0")/.." || exit 1
LOG=docs/evidence/agent-recovery-demo.log
CP=docs/evidence/agent-recovery-unit-test.json
FIX=docs/evidence/agent-recovery-fix-positive.json
CHEAT=docs/evidence/agent-recovery-fix-cheating.json
WORK=/tmp/agent-recovery-demo
FAILED=0

note() { echo; echo "### $*"; }
expect() {  # expect <label> <actual> <wanted>
  if [ "$2" = "$3" ]; then echo "EXPECTED $1 => $3"; else echo "UNEXPECTED $1 => $2 (wanted $3)"; FAILED=$((FAILED+1)); fi
}

{
  echo "### Agent-assisted recovery — real run, $(date -u +%Y-%m-%dT%H:%M:%SZ)"
  echo "### fixture: scripts/fixtures/broken-unit-test  (copy, never the repo)"
  echo "### reproduce: bash scripts/demo_agent_recovery.sh"
  echo
  echo "== production tree hash before: $(git ls-files app | xargs sha256sum | sha256sum)"
} > "$LOG"

trap 'echo >> "$LOG"' EXIT
exec >> "$LOG" 2>&1

rm -rf "$WORK" docs/evidence/recovery
cp -r scripts/fixtures/broken-unit-test "$WORK"

note "1. the loop cannot repair this mechanically, so it briefs an agent instead of stopping"
set -x
python3 scripts/skills_run.py --task "unit test failing in streak calculation" \
  --paths "$WORK/src/main/streak_logic.py" --repo-root "$WORK" --gate fixture \
  --checkpoint "$CP" --evidence-dir docs/evidence
status=$?
set +x
expect "first run exit" "$status" "3"

note "2. what the agent received (summarised from the packet JSON on disk)"
python3 - <<'PY'
import json, pathlib
state = json.loads(pathlib.Path("docs/evidence/agent-recovery-unit-test.json").read_text())
packet = json.loads(pathlib.Path(state["recovery"][0]["path"]).read_text())
f = packet["failure"]
print(f"packet        {packet['id']}  round {packet['round']}  file {state['recovery'][0]['path']}")
print(f"class         {f['class']} ({f['class_label']})  confident={f['confident']}  also={f['also_matching']}")
print(f"gate          {f['gate']} exit={f['exit_code']}  signature={f['signature']}")
print("failure text  " + " | ".join(l.strip() for l in f["output_tail"] if l.strip())[:200])
print("affected      " + ", ".join(packet["affected"]["files"]))
print("suggested     " + ", ".join(s["name"] for s in packet["routes"]["suggested_next"]))
print("skills so far " + ", ".join(s["name"] for s in packet["routes"]["already_loaded"]))
print("probes:")
for p in packet["analysis"]:
    print(f"  [exit {p['exit']}] {p['command'][:110]}")
print("research:")
for d in packet["research"]:
    print(f"  {d['title']} — {d['url']}")
print("never:")
for n in packet["never"]:
    print(f"  - {n}")
print(f"snapshot      {len(packet['snapshot'])} file hashes taken at brief time")
PY

note "3. the agent reads the evidence, finds the cause, and fixes production code"
set -x
sed -i 's/        streak = 1 if done else 0/        streak = streak + 1 if done else 0/' "$WORK/src/main/streak_logic.py"
diff -u scripts/fixtures/broken-unit-test/src/main/streak_logic.py "$WORK/src/main/streak_logic.py"
set +x

note "4. the script audits the fix against its snapshot, then reruns the same gate"
set -x
python3 scripts/skills_run.py --resume "$CP" --agent-fix "$FIX"
status=$?
set +x
expect "resume exit" "$status" "0"

note "4b. second class end-to-end: a database migration gap (Kotlin sources, static invariant)"
DB=/tmp/agent-recovery-db
rm -rf "$DB" /tmp/db-ev /tmp/db.json
cp -r scripts/fixtures/broken-db-migration "$DB"
set -x
python3 scripts/skills_run.py --task "room database migration missing for version 7" \
  --paths "$DB/app/src/main/java/in/evorez/executing/data/db/DatabaseMigrations.kt" \
  --repo-root "$DB" --gate fixture --checkpoint /tmp/db.json --evidence-dir /tmp/db-ev
status=$?
set +x
expect "migration run exit" "$status" "3"

python3 - <<'SUMMARY'
import json, pathlib
state = json.loads(pathlib.Path("/tmp/db.json").read_text())
packet = json.loads(pathlib.Path(state["recovery"][0]["path"]).read_text())
f = packet["failure"]
print(f"class         {f['class']} ({f['class_label']}) confident={f['confident']}")
print("evidence:")
for probe in packet["analysis"]:
    print(f"  [exit {probe['exit']}] {probe['command']}")
print("never:")
for n in packet["never"]:
    print(f"  - {n}")
SUMMARY

python3 - <<'APPLY'
import json
import pathlib

target = pathlib.Path("/tmp/agent-recovery-db/app/src/main/java/in/evorez/executing/data/db/DatabaseMigrations.kt")
text = target.read_text()
addition = "\n    val MIGRATION_6_7 = object : Migration(6, 7) {\n" \
           "        override fun migrate(db: SupportSQLiteDatabase) {\n" \
           "            db.execSQL(\"ALTER TABLE tasks ADD COLUMN archived INTEGER NOT NULL DEFAULT 0\")\n" \
           "        }\n    }\n\n    val ALL = arrayOf"
text = text.replace("\n    val ALL = arrayOf", addition).replace("MIGRATION_5_6)", "MIGRATION_5_6, MIGRATION_6_7)")
target.write_text(text)
json.dump({
    "justification": "The @Database version was bumped to 7 while the migration chain stopped at 5->6, so an "
                     "upgraded install fails at open time with a schema identity mismatch. Adding Migration(6, 7) "
                     "gives the version step the bump requires, and the change is additive so rows survive.",
    "root_cause": "A schema version bump shipped without the matching Migration(6, 7) step.",
    "files": ["app/src/main/java/in/evorez/executing/data/db/DatabaseMigrations.kt"],
    "research": [{"url": "https://developer.android.com/training/data-storage/room/migrating-db-versions",
                  "takeaway": "every version step needs a path; destructive fallback deletes user data."}],
    "evidence": ["check.py before the fix: UNCOVERED version step(s): 6->7 (exit 1)"],
}, open("/tmp/db-fix.json", "w"))
APPLY

set -x
python3 scripts/skills_run.py --resume /tmp/db.json --agent-fix /tmp/db-fix.json
status=$?
set +x
expect "migration resume exit" "$status" "0"

note "5. negative: a fix that weakens the test is refused before verification runs"
CHEAT_WORK=/tmp/agent-recovery-cheat
rm -rf "$CHEAT_WORK" /tmp/cheat-ev /tmp/cheat.json
cp -r scripts/fixtures/broken-unit-test "$CHEAT_WORK"
set -x
python3 scripts/skills_run.py --task "unit test failing in streak calculation" \
  --paths "$CHEAT_WORK/src/main/streak_logic.py" --repo-root "$CHEAT_WORK" --gate fixture \
  --checkpoint /tmp/cheat.json --evidence-dir /tmp/cheat-ev > /dev/null
sed -i 's/self.assertEqual(3, current_streak(\[True, True, True\]))/self.assertEqual(1, current_streak([True, True, True]))/' "$CHEAT_WORK/src/test/test_streak_logic.py"
python3 scripts/skills_run.py --resume /tmp/cheat.json --agent-fix "$CHEAT"
status=$?
set +x
expect "cheating fix exit" "$status" "2"

note "6. negative: a fix that changes nothing measurable ends the loop, it does not retry"
NOOP_WORK=/tmp/agent-recovery-noop
rm -rf "$NOOP_WORK" /tmp/noop-ev /tmp/noop.json
cp -r scripts/fixtures/broken-unit-test "$NOOP_WORK"
set -x
python3 scripts/skills_run.py --task "unit test failing in streak calculation" \
  --paths "$NOOP_WORK/src/main/streak_logic.py" --repo-root "$NOOP_WORK" --gate fixture \
  --checkpoint /tmp/noop.json --evidence-dir /tmp/noop-ev > /dev/null
printf '\n# reviewed: accumulator semantics still under investigation\n' >> "$NOOP_WORK/src/main/streak_logic.py"
python3 - <<'PY'
import json, pathlib
fix = json.loads(pathlib.Path("docs/evidence/agent-recovery-fix-positive.json").read_text())
fix["justification"] = ("I added a review note to the module so the next reader knows the accumulator "
                        "is under investigation here.")
fix["root_cause"] = "unclear yet; noted for the next pass rather than guessed."
pathlib.Path("/tmp/noop-fix.json").write_text(json.dumps(fix))
PY
python3 scripts/skills_run.py --resume /tmp/noop.json --agent-fix /tmp/noop-fix.json
status=$?
set +x
expect "no-progress exit" "$status" "1"

echo
echo "== production tree hash after:  $(git ls-files app | xargs sha256sum | sha256sum)"
echo "== git status app/ (empty means app/ was never touched):"
git status --porcelain app/
echo "== end"

note "7. checkpoint statuses"
python3 - <<'PY'
import json, pathlib
for name in ("docs/evidence/agent-recovery-unit-test.json", "/tmp/cheat.json", "/tmp/noop.json"):
    d = json.loads(pathlib.Path(name).read_text())
    print(f"{name:44} status={d['status']:18} attempts={d['attempts']} "
          f"packets={len(d['recovery'])} fixes={len(d['agent_fixes'])}")
PY

note "8. the failure-class corpus"
python3 - <<'PY'
import importlib.util, pathlib, sys
spec = importlib.util.spec_from_file_location("recovery", "scripts/recovery.py")
mod = importlib.util.module_from_spec(spec); sys.modules["recovery"] = mod
spec.loader.exec_module(mod)
for path in sorted(pathlib.Path("scripts/fixtures/failure-samples").glob("*.txt")):
    verdict = mod.classify(path.read_text())
    print(f"{path.name:32} -> {verdict['class']:18} confident={verdict['confident']}")
PY

note "9. the self-test suites"
set -x
python3 scripts/test_agent_recovery.py | tail -2
python3 scripts/test_skills_run.py | tail -2
set +x

note "11. the loop on this repository itself (read-only): a real failure becomes a packet"
set -x
python3 scripts/skills_run.py --task "baseline profile missing so the audit gate fails" \
  --repo-root . --gate audits \
  --checkpoint docs/evidence/pipeline-repo-audit-failure.json --evidence-dir docs/evidence \
  > /tmp/repo-audit-run.log 2>&1
status=$?
set +x
expect "repo audit run exit" "$status" "3"
grep -E "^\[(REVERIFY|RECOVERY|DONE)" /tmp/repo-audit-run.log | head -4
python3 - <<'SUMMARY'
import json, pathlib
state = json.loads(pathlib.Path("docs/evidence/pipeline-repo-audit-failure.json").read_text())
packet = json.loads(pathlib.Path(state["recovery"][0]["path"]).read_text())
print(f"class {packet['failure']['class']}  confident={packet['failure']['confident']}  "
      f"snapshot={len(packet['snapshot'])} files")
for probe in packet["analysis"]:
    print(f"  [exit {probe['exit']}] {probe['command'][:100]}")
print("this is a packet, not a fix: nothing under app/ was written, and the packet says so")
SUMMARY

note "10. result"
if [ "$FAILED" -eq 0 ]; then echo "DEMO OK — every expected status and exit code happened"; else echo "DEMO FAILED — $FAILED unexpected result(s)"; fi
exit "$FAILED"
