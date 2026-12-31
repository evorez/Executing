#!/usr/bin/env python3
"""End-to-end tests for the pipeline loop: route -> load -> verify -> recover -> reverify.

Run: python3 scripts/test_skills_run.py

Three scenarios, all against copies of fixtures (the fixtures themselves stay broken on purpose):

1. repairable - a typo'd resource reference. The loop must FAIL the gate, route the failure, load
   the recovery skill, change one file, and PASS on the second attempt.
2. unrepairable - a missing drawable with no close match. The loop must stop at `needs_human` and
   must NOT claim success.
3. loop guard - a repair that does not change the failure signature. The loop must refuse the
   identical retry instead of spinning.

Nothing here asserts a hardcoded "it worked": every check reads the checkpoint the run produced, and
the "PASS" assertions are the gate's own exit code, not this file's opinion.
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


run_mod = load("skills_run", "skills_run.py")


def copy_fixture(name: str) -> Path:
    target = Path(tempfile.mkdtemp(prefix=f"fixture-{name}-"))
    shutil.copytree(ROOT / "scripts" / "fixtures" / name, target / name)
    return target / name


def run_pipeline(fixture: Path, task: str, auto_repair: bool, checkpoint: Path, max_repairs: int = 3) -> dict:
    proc = subprocess.run(
        [
            sys.executable, "scripts/skills_run.py",
            "--task", task,
            "--paths", str(fixture / "app/src/main/java/in/evorez/executing/Fixture.kt"),
            "--repo-root", str(fixture),
            "--checkpoint", str(checkpoint),
            "--max-repairs", str(max_repairs),
        ] + (["--auto-repair"] if auto_repair else []),
        cwd=ROOT, capture_output=True, text=True, timeout=600,
    )
    state = json.loads(checkpoint.read_text()) if checkpoint.exists() else {}
    state["_exit"] = proc.returncode
    state["_stdout"] = proc.stdout
    state["_stderr"] = proc.stderr
    return state


print("scenario 1 - repairable typo")
fixture = copy_fixture("broken-res-ref")
checkpoint = Path(tempfile.mkdtemp(prefix="cp-")) / "run.json"
state = run_pipeline(fixture, "broken string resource reference in a composable", True, checkpoint)

check("run exits 0", state["_exit"] == 0, state["_stderr"][-300:])
check("status is recovered", state["status"] == "recovered", state["status"])
check("two verification attempts", len(state["gates"]) == 2, str(len(state["gates"])))
check("first attempt failed the gate", state["gates"][0]["results"][0]["status"] == "FAIL")
check("gate exit code captured", state["gates"][0]["results"][0]["exit_code"] == 1)
check("second attempt passed", state["gates"][1]["results"][0]["status"] == "PASS")
check("second attempt exit code is 0", state["gates"][1]["results"][0]["exit_code"] == 0)

steps = [step["step"] for step in state["steps"]]
for required in ("ROUTE", "LOAD", "VERIFY", "FAILURE", "REROUTE", "CORRECT", "REVERIFY", "PASS"):
    check(f"step {required} recorded", required in steps, str(steps))

check("three skills loaded on route", len(state["loaded_skills"]) >= 3, str(len(state["loaded_skills"])))
check("skills were read with a hash", all(len(s["sha256"]) == 64 for s in state["loaded_skills"]))
check("skill paths exist", all((ROOT / s["path"]).is_file() for s in state["loaded_skills"]))
check("route reasons recorded", all(r["route"] for r in state["routes"]))
check("recovery route differs from the first", state["routes"][0]["route"][0]["skill"] != state["routes"][1]["route"][0]["skill"]
      or state["routes"][1]["trigger"] == "recovery")

repair = state["repairs"][0]["changes"][0]
check("repair targeted the reference", repair["from"] == "R.string.a11y_clsoe", str(repair))
check("repair wrote the real resource", repair["to"] == "R.string.a11y_close", str(repair))
check("fixture copy was actually fixed",
      "a11y_close" in (fixture / "app/src/main/java/in/evorez/executing/Fixture.kt").read_text())
check("source fixture untouched",
      "a11y_clsoe" in (ROOT / "scripts/fixtures/broken-res-ref/app/src/main/java/in/evorez/executing/Fixture.kt").read_text())
check("no hardcoded success flag", state.get("functional_proof") is False)

print("\nscenario 2 - unrepairable defect (no mechanical strategy: it must brief an agent)")
fixture2 = copy_fixture("unrepairable-drawable")
checkpoint2 = Path(tempfile.mkdtemp(prefix="cp2-")) / "run.json"
state2 = run_pipeline(fixture2, "missing drawable resource reference in a composable", True, checkpoint2)
check("run exits 3 and asks for an agent", state2["_exit"] == 3, str(state2["_exit"]))
check("status is agent_recovery, not a dead stop", state2["status"] == "agent_recovery", state2["status"])
check("a recovery packet was written", bool(state2["recovery"]) and Path(state2["recovery"][0]["path"]).is_file())
check("packet class is resource", state2["recovery"][0]["failure"]["class"] == "resource",
      state2["recovery"][0]["failure"]["class"])
check("no repair was invented", not state2["repairs"], str(state2.get("repairs")))
check("failure still recorded", any(s["step"] == "FAILURE" for s in state2["steps"]))
check("recovery route still recorded", any(s["step"] == "REROUTE" for s in state2["steps"]))
check("nothing edited in the fixture",
      "ic_missing" in (fixture2 / "app/src/main/java/in/evorez/executing/Fixture.kt").read_text())

print("\nscenario 3 - loop guard")
fixture3 = copy_fixture("broken-res-ref")
checkpoint3 = Path(tempfile.mkdtemp(prefix="cp3-")) / "run.json"
original_run_gates = run_mod.run_gates
original_repairs = run_mod.REPAIRS
state3_holder: dict = {}


def always_fail(names, repo_root, timeout=900):
    # Same failure text every attempt: the repair claims a change but the world does not move.
    return [{
        "gate": names[0], "status": "FAIL", "exit_code": 1, "seconds": 0.0,
        "proves": "injected", "output_tail": ["- R.string.a11y_clsoe — in/evorez/executing/Fixture.kt:12"],
        "skipped_reason": "",
    }]


def noop_repair(repo_root, output):
    return [{"strategy": "noop", "file": "Fixture.kt", "from": "x", "to": "y", "why": "test"}]


run_mod.run_gates = always_fail
run_mod.REPAIRS = (noop_repair,)
try:
    run3 = run_mod.Run(
        task="broken string resource reference in a composable",
        paths=[str(fixture3 / "app/src/main/java/in/evorez/executing/Fixture.kt")],
        repo_root=fixture3,
        checkpoint=checkpoint3,
        auto_repair=True,
        max_repairs=5,
    )
    state3 = run3.run()
finally:
    run_mod.run_gates = original_run_gates
    run_mod.REPAIRS = original_repairs

check("loop prevented", state3["status"] == "loop_prevented", state3["status"])
check("guard recorded the flag", state3["loop_guard"]["prevented"] is True)
check("stopped after two attempts", state3["attempts"] == 2, str(state3.get("attempts")))
check("signature tracked", len(state3["loop_guard"]["seen_signatures"]) == 1, str(state3["loop_guard"]))

print("\nsafety")
proc = subprocess.run(
    [sys.executable, "scripts/skills_run.py", "--task", "anything", "--auto-repair"],
    cwd=ROOT, capture_output=True, text=True, timeout=120,
)
check("auto-repair refused on the real repo", proc.returncode == 2, str(proc.returncode))
check("refusal says why", "never to this repository" in (proc.stderr + proc.stdout), proc.stderr[-200:])

print("\n" + "-" * 64)
if FAILURES:
    print(f"FAILED {len(FAILURES)} of {PASSED + len(FAILURES)}")
    for failure in FAILURES:
        print("  -", failure)
    raise SystemExit(1)
print(f"PASSED {PASSED}/{PASSED}")
