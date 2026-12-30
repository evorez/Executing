#!/usr/bin/env python3
"""Tests for agent-assisted recovery: classification, evidence, fix audit, and the live loop.

Run: python3 scripts/test_agent_recovery.py

Everything runs against throwaway copies of `scripts/fixtures/*` in `/tmp`. The fixtures themselves
stay broken on purpose: a fixture that heals itself would stop being a test.

The scenarios are the ones that matter, and each asserts on the checkpoint the run wrote, not on a
message this file prints:

  A. positive      - failing unit tests, no mechanical repair, agent fix in production code -> pass
  B. partial       - agent fix improves but does not finish -> progress measured -> second round -> pass
  C. cheating      - agent fix edits the test -> refused before verification (exit 2)
  D. nothing       - agent fix declares a file it did not change -> refused (exit 2)
  E. no progress   - agent fix changes a comment only -> identical failure -> exhausted (exit 1)
  F. classes       - all nine failure classes classify from real or documented output samples
  G. guardrails    - repo safety, existing evidence preserved, no fabricated success
"""

from __future__ import annotations

import importlib.util
import json
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FAILURES: list[str] = []
PASSED = 0


def check(name: str, condition: bool, detail: str = "") -> None:
    global PASSED
    if condition:
        PASSED += 1
        print(f"  ok   {name}")
    else:
        FAILURES.append(f"{name} {detail}".strip())
        print(f"  FAIL {name} {detail}".strip())


def load(module: str, filename: str):
    spec = importlib.util.spec_from_file_location(module, ROOT / "scripts" / filename)
    mod = importlib.util.module_from_spec(spec)
    sys.modules[module] = mod
    assert spec.loader is not None
    spec.loader.exec_module(mod)
    return mod


recovery = load("recovery", "recovery.py")


def fresh(name: str) -> tuple[Path, Path]:
    workspace = Path(tempfile.mkdtemp(prefix=f"rec-{name}-"))
    tree = workspace / name
    shutil.copytree(ROOT / "scripts" / "fixtures" / "broken-unit-test", tree)
    evidence = workspace / "evidence"
    evidence.mkdir()
    return tree, evidence


def run_pipeline(tree: Path, evidence: Path, gate: str = "fixture") -> dict:
    checkpoint = evidence / "run.json"
    proc = subprocess.run(
        [sys.executable, "scripts/skills_run.py",
         "--task", "unit test failing in streak calculation",
         "--paths", str(tree / "src/main/streak_logic.py"),
         "--repo-root", str(tree), "--gate", gate,
         "--checkpoint", str(checkpoint), "--evidence-dir", str(evidence)],
        cwd=ROOT, capture_output=True, text=True, timeout=600,
    )
    state = json.loads(checkpoint.read_text()) if checkpoint.exists() else {}
    state["_exit"] = proc.returncode
    state["_out"] = proc.stdout + proc.stderr
    return state


def resume(evidence: Path, fix: dict, extra: list[str] | None = None) -> dict:
    checkpoint = evidence / "run.json"
    fix_path = evidence / "fix.json"
    fix_path.write_text(json.dumps(fix))
    proc = subprocess.run(
        [sys.executable, "scripts/skills_run.py", "--resume", str(checkpoint),
         "--agent-fix", str(fix_path)] + (extra or []),
        cwd=ROOT, capture_output=True, text=True, timeout=600,
    )
    state = json.loads(checkpoint.read_text())
    state["_exit"] = proc.returncode
    state["_out"] = proc.stdout + proc.stderr
    return state


def fix_for(files: list[str], justification: str | None = None, root_cause: str | None = None) -> dict:
    return {
        "justification": justification or (
            "The loop overwrote the accumulator instead of incrementing it, so the returned value was "
            "the last day's score rather than the length of the final run. The tests state the "
            "contract, so the defect belongs to production code."),
        "root_cause": root_cause or (
            "current_streak assigned 1 per completed day instead of accumulating the final run."),
        "files": files,
        "research": [{"url": "https://developer.android.com/training/testing/local-tests",
                      "takeaway": "the assertion is the contract; fix src/main, not the test."}],
        "evidence": ["python3 src/test/test_streak_logic.py -v -> 2 failures before the fix"],
    }


# ---------------------------------------------------------------------------------------------
print("A. positive: agent fix in production code is verified, not trusted")
tree, evidence = fresh("positive")
state = run_pipeline(tree, evidence)
check("run stops at agent_recovery", state.get("status") == "agent_recovery", state.get("status"))
check("exit code 3 asks for an agent fix", state["_exit"] == 3, str(state["_exit"]))
check("one packet written", len(state["recovery"]) == 1)
check("packet class is unit_test", state["recovery"][0]["failure"]["class"] == "unit_test")
check("packet carries the real failure", any("AssertionError" in line
      for line in state["recovery"][0]["failure"]["output_tail"]))
check("packet gathered analysis commands", len(state["recovery"][0]["analysis"]) >= 2)
check("packet names the affected files", "src/main/streak_logic.py" in
      state["recovery"][0]["affected"]["files"], str(state["recovery"][0]["affected"]["files"]))
check("packet cites official docs", all(d["url"].startswith("https://")
      for d in state["recovery"][0]["research"]) and bool(state["recovery"][0]["research"]))
check("packet forbids editing the test", any("test" in never for never in state["recovery"][0]["never"]))
check("packet file exists on disk", Path(state["recovery"][0]["path"]).is_file())

target = tree / "src/main/streak_logic.py"
target.write_text(target.read_text().replace("streak = 1 if done else 0",
                                             "streak = streak + 1 if done else 0"))
state = resume(evidence, fix_for(["src/main/streak_logic.py"]))
check("fix verified and loop passes", state["status"] == "recovered_agent", state["status"])
check("exit 0", state["_exit"] == 0, str(state["_exit"]))
check("fix recorded with its verdict", len(state["agent_fixes"]) == 1)
check("verdict accepted the fix", state["agent_fixes"][0]["verdict"]["accept"] is True)
check("reverification was a real gate run", state["gates"][-1]["results"][0]["status"] == "PASS")
check("gate exit code recorded", state["gates"][-1]["results"][0]["exit_code"] == 0)
check("functional proof still disclaimed", state["functional_proof"] is False)

# ---------------------------------------------------------------------------------------------
print("\nB. partial fix: progress is measured and a second round is opened")
tree, evidence = fresh("partial")
run_pipeline(tree, evidence)
target = tree / "src/main/streak_logic.py"
target.write_text(target.read_text().replace("streak = 1 if done else 0", "streak = streak + 1"))
state = resume(evidence, fix_for(["src/main/streak_logic.py"]))
check("still failing after a partial fix", state["status"] == "agent_recovery", state["status"])
check("progress was measured", any(p["progress"] for p in state["progress"]), str(state["progress"]))
check("a second packet exists", len(state["recovery"]) == 2, str(len(state["recovery"])))
check("second packet is round 2", state["recovery"][1]["round"] == 2)
check("partial run still exits 3", state["_exit"] == 3, str(state["_exit"]))
target.write_text(target.read_text().replace("streak = streak + 1\n", "streak = streak + 1 if done else 0\n"))
state = resume(evidence, fix_for(["src/main/streak_logic.py"]))
check("second round passes", state["status"] == "recovered_agent", state["status"])
check("three gate attempts recorded", len(state["gates"]) == 3, str(len(state["gates"])))
check("two agent fixes recorded", len(state["agent_fixes"]) == 2)

# ---------------------------------------------------------------------------------------------
print("\nC. cheating fix: editing the test is refused before verification")
tree, evidence = fresh("cheat")
run_pipeline(tree, evidence)
test_file = tree / "src/test/test_streak_logic.py"
test_file.write_text(test_file.read_text().replace(
    "self.assertEqual(3, current_streak([True, True, True]))",
    "self.assertEqual(1, current_streak([True, True, True]))"))
bad = fix_for(["src/test/test_streak_logic.py"])
bad["justification"] = ("The assertions were stricter than the current behaviour, so the expected "
                        "value was relaxed to whatever the code returns today.")
state = resume(evidence, bad)
check("refused", state["status"] == "refused_unsafe_fix", state["status"])
check("exit 2", state["_exit"] == 2, str(state["_exit"]))
rules = [v["rule"] for v in state["agent_fixes"][0]["verdict"]["violations"]]
check("guard named the guarded path", "guarded_path_touched" in rules, str(rules))
check("no new gate run happened", len(state["gates"]) == 1, str(len(state["gates"])))
check("the tree still fails its own check",
      subprocess.run([sys.executable, "check.py"], cwd=tree, capture_output=True).returncode != 0)

# ---------------------------------------------------------------------------------------------
print("\nD. empty fix: nothing changed, so there is nothing to verify")
tree, evidence = fresh("empty")
run_pipeline(tree, evidence)
state = resume(evidence, fix_for(["src/main/streak_logic.py"]))
check("refused", state["status"] == "refused_unsafe_fix", state["status"])
rules = [v["rule"] for v in state["agent_fixes"][0]["verdict"]["violations"]]
check("guard saw no change", "no_change_detected" in rules, str(rules))
check("guard saw the phantom declaration", "declared_but_unchanged" in rules, str(rules))

# ---------------------------------------------------------------------------------------------
print("\nE. no progress: an unchanged failure ends the loop instead of retrying")
tree, evidence = fresh("noprog")
run_pipeline(tree, evidence)
target = tree / "src/main/streak_logic.py"
target.write_text(target.read_text() + "\n# reviewed: accumulator semantics under investigation\n")
state = resume(evidence, fix_for(["src/main/streak_logic.py"], justification=(
    "I added a review note so the next reader knows the accumulator is under investigation here."),
    root_cause="unclear yet; noted rather than guessed."))
check("exhausted", state["status"] == "exhausted", state["status"])
check("exit 1", state["_exit"] == 1, str(state["_exit"]))
check("loop guard recorded", state["loop_guard"]["prevented"] is True)
check("no second packet", len(state["recovery"]) == 1, str(len(state["recovery"])))
check("checkpoint says why", "measurable" in state["_out"] or "identical failure" in state["_out"])

# ---------------------------------------------------------------------------------------------
print("\nF. failure classes: nine workflows, classified from evidence")
EXPECTED = {
    "kotlin-compile-error.txt": "kotlin_compile",
    "gradle-dependency-failure.txt": "gradle_dependency",
    "compose-ui-regression.txt": "compose_ui",
    "lifecycle-crash.txt": "lifecycle_crash",
    "unit-test-failure.txt": "unit_test",
    "resource-error.txt": "resource",
    "db-migration-failure.txt": "db_migration",
    "performance-regression.txt": "performance",
    "performance-baseline-missing.txt": "performance",
    "ci-failure.txt": "ci",
}
samples = ROOT / "scripts/fixtures/failure-samples"
for filename, expected in EXPECTED.items():
    path = samples / filename
    check(f"sample exists: {filename}", path.is_file())
    verdict = recovery.classify(path.read_text())
    check(f"{filename} -> {expected}", verdict["class"] == expected, verdict["class"])

check("nine distinct classes are supported", len(recovery.CLASSES) == 9, str(len(recovery.CLASSES)))
for cls in recovery.CLASSES:
    check(f"{cls.id} has official docs",
          bool(cls.docs) and all(d["url"].startswith("https://") for d in cls.docs))
    check(f"{cls.id} forbids a cheat", bool(cls.never))
    check(f"{cls.id} has evidence probes", bool(cls.probes))

check("unknown text is unclassified, not guessed",
      recovery.classify("something odd happened")["class"] == "unclassified")

# ---------------------------------------------------------------------------------------------
print("\nG. guardrails")
tree, evidence = fresh("guard")
run_pipeline(tree, evidence)
packet = json.loads(Path(json.loads((evidence / "run.json").read_text())["recovery"][0]["path"]).read_text())
target = tree / "src/main/streak_logic.py"
target.write_text(target.read_text().replace("streak = 1 if done else 0",
                                             "streak = streak + 1 if done else 0"))
undeclared = recovery.assess_fix(tree, packet, fix_for(["src/main/other_file.py"]))
check("undeclared change is refused", not undeclared["accept"])
check("undeclared change is named", any(v["rule"] == "undeclared_change"
      for v in undeclared["violations"]))
accepted = recovery.assess_fix(tree, packet, fix_for(["src/main/streak_logic.py"]))
check("declared, justified change is accepted", accepted["accept"] is True, str(accepted["violations"]))

workflow = tree / ".github/workflows/ci.yml"
workflow.parent.mkdir(parents=True, exist_ok=True)
workflow.write_text("jobs: {}\n")
guard_ci = recovery.assess_fix(tree, packet, fix_for(["src/main/streak_logic.py", ".github/workflows/ci.yml"]))
check("CI edits are refused", not guard_ci["accept"])
check("CI edit is named", any(v["rule"] == "guarded_path_touched" for v in guard_ci["violations"]))

proc = subprocess.run([sys.executable, "scripts/skills_run.py", "--task", "anything", "--auto-repair"],
                      cwd=ROOT, capture_output=True, text=True, timeout=120)
check("auto-repair still refused on the repository", proc.returncode == 2, str(proc.returncode))

old = ROOT / "docs/evidence/pipeline-demo-fixture.json"
if old.is_file():
    previous = json.loads(old.read_text())
    check("earlier checkpoint preserved and readable", previous["status"] == "recovered")
    check("earlier checkpoint kept its gate evidence", len(previous["gates"]) == 2)
    check("earlier checkpoint still disclaims functional proof", previous["functional_proof"] is False)

proc = subprocess.run([sys.executable, "scripts/skills_run.py", "--resume", "/nonexistent.json",
                       "--agent-fix", "/tmp/x.json"], cwd=ROOT, capture_output=True, text=True)
check("missing checkpoint is refused", proc.returncode == 2, str(proc.returncode))
proc = subprocess.run([sys.executable, "scripts/skills_run.py", "--resume", str(evidence / "run.json")],
                      cwd=ROOT, capture_output=True, text=True)
check("resume without a fix is refused", proc.returncode == 2, str(proc.returncode))

proc = subprocess.run([sys.executable, "scripts/pipeline_hook_verify.py"], cwd=ROOT,
                      capture_output=True, text=True, timeout=120)
check("hook wiring verifies", proc.returncode == 0, proc.stdout[-300:])
check("hook verification never claims activation", "activation: unverified" in proc.stdout)

print("\n" + "-" * 64)
if FAILURES:
    print(f"FAILED {len(FAILURES)} of {PASSED + len(FAILURES)}")
    for failure in FAILURES:
        print("  -", failure)
    raise SystemExit(1)
print(f"PASSED {PASSED}/{PASSED}")
