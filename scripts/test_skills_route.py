#!/usr/bin/env python3
"""Tests for the deterministic skill router and the gate verifier.

Run: python3 scripts/test_skills_route.py

No pytest, no fixtures on disk, no network. These run against the real inventory, which is the
point: a router tested against three toy skills proves nothing about 175 real ones.

The drift test is the important one. `.claude/skills/README.md` is a hand-maintained document and it
was wrong by four skills (the four `executing-*` pillars were on disk but absent from the inventory
table). A hand count will always drift; the glob cannot.
"""

from __future__ import annotations

import importlib.util
import json
import re
import subprocess
import sys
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
    assert spec.loader is not None
    # dataclasses resolve annotations through sys.modules; register before executing.
    sys.modules[module] = mod
    spec.loader.exec_module(mod)
    return mod


route_mod = load("skills_route", "skills_route.py")
verify_mod = load("skills_verify", "skills_verify.py")


def names(task: str, paths: list[str] | None = None, top: int = 3) -> list[str]:
    return [hit.skill.name for hit in route_mod.route(task, paths or [], top)]


print("discovery")
inventory = route_mod.discover()
dirs = sorted(p.parent.name for p in (ROOT / ".claude" / "skills").glob("*/SKILL.md"))
check("finds every SKILL.md on disk", len(inventory) == len(dirs), f"{len(inventory)} != {len(dirs)}")
check("inventory is not tiny", len(inventory) >= 170, f"only {len(inventory)}")
check("names are unique", len({s.name for s in inventory}) == len(inventory))
check("every skill path has a SKILL.md", all((s.path / "SKILL.md").is_file() for s in inventory))

readme = (ROOT / ".claude" / "skills" / "README.md").read_text(encoding="utf-8", errors="ignore")
headline = re.search(r"\*\*(\d+) (?:active )?skills", readme)
check("README headline matches the glob", bool(headline) and int(headline.group(1)) == len(inventory),
      f"README says {headline.group(1) if headline else '?'}, disk has {len(inventory)}")

print("\nrouting - English")
check("performance", "compose-performance-audit" in names("scroll is janky and the ui stutters"),
      str(names("scroll is janky and the ui stutters")))
check("data safety", "executing-data-safety" in names("backup restore fails with a wrong account"),
      str(names("backup restore fails with a wrong account")))
check("release", "executing-release-quality" in names("signed release apk versionCode bump"),
      str(names("signed release apk versionCode bump")))
check("design", "executing-design-system" in names("screen spacing and colour tokens look off"),
      str(names("screen spacing and colour tokens look off")))
testing_domain = {"android-testing", "testing-android-code", "test-driven-development"}
check("testing", bool(testing_domain & set(names("write unit tests for the engine"))),
      str(names("write unit tests for the engine")))
check("security", any(s in names("exported receiver and fileprovider permission") for s in
                      ("android-permissions-security", "android-intent-security")),
      str(names("exported receiver and fileprovider permission")))

print("\nrouting - Hinglish")
hinglish = [
    ("scroll ruk ruk ke chal raha hai", ("compose-performance-audit", "executing-performance")),
    ("screen ka colour aur spacing theek karo", ("executing-design-system", "compose-ui")),
    ("backup restore kharab ho gaya", ("executing-data-safety",)),
    ("release apk sign karke bhejo", ("executing-release-quality",)),
    ("test likho aur check karo", ("testing-android-code", "android-testing")),
]
for task, expected in hinglish:
    got = names(task)
    check(task, any(name in got for name in expected), str(got))

print("\nrouting - paths and shape")
by_path = names("", ["app/src/main/java/in/evorez/executing/ui/theme/Color.kt"])
check("path alone routes to design system", by_path and by_path[0] == "executing-design-system", str(by_path))
backup_path = names("", ["app/src/main/java/in/evorez/executing/data/backup/RestoreMergePlanner.kt"])
check("backup path routes to data safety", backup_path and backup_path[0] == "executing-data-safety", str(backup_path))

three = names("fix the focus timer", top=3)
expanded = names("fix the focus timer", top=3)
check("top is honoured", len(three) <= 3, str(three))
check("deterministic", names("fix the focus timer") == three, str(three))
expanded = [hit.skill.name for hit in route_mod.route("fix the focus timer", [], 6)]
check("expanding widens the fan-out", len(expanded) >= len(three), f"{len(three)} -> {len(expanded)}")

# Regression: a 5-char prefix rule once matched "screen" -> "screenreader" and pulled accessibility
# guidance into every layout question. A compound of double the length is a different word.
layout_route = names("screen layout and spacing")
check("'screen' does not hijack accessibility",
      not any(n.startswith(("android-accessibility", "accessibility-engineering")) for n in layout_route),
      str(layout_route))
check("'screen' still reaches design", any(n in layout_route for n in
      ("executing-design-system", "compose-ui", "mobile-android-design")), str(layout_route))

# Regression: generating-baseline-profiles was appended to the performance category but a [:6]
# slice dropped it from scoring, so the one skill that actually generates baseline profiles never
# appeared for a baseline-profile failure.
baseline_route = names("no baseline-prof.txt, startup and scroll profile missing, need baseline profile")
check("baseline failure reaches the baseline-profile skill",
      "generating-baseline-profiles" in baseline_route, str(baseline_route))

nonsense = names("zzzz qqqq wwww")
check("nonsense does not crash", isinstance(nonsense, list), str(nonsense))
check("no skill invented", all(n in {s.name for s in inventory} for n in nonsense), str(nonsense))

print("\nverification registry")
gate_names = [gate.name for gate in verify_mod.GATES]
check("gate names unique", len(set(gate_names)) == len(gate_names), str(gate_names))
for gate in verify_mod.GATES:
    target = gate.command[1]
    check(f"gate {gate.name} points at a real file", (ROOT / target).exists(), target)
check("every gate states what it proves", all(gate.proves for gate in verify_mod.GATES))
check("verifier disclaims functional proof", "not proven" in " ".join(verify_mod.FUNCTIONAL_TRUTH).lower())

print("\nverifier runs end to end")
proc = subprocess.run(
    [sys.executable, "scripts/skills_verify.py", "--gate", "res_refs", "--json"],
    cwd=ROOT, capture_output=True, text=True, timeout=300,
)
check("verifier exits 0 on a passing gate", proc.returncode == 0, proc.stderr[-200:])
try:
    payload = json.loads(proc.stdout)
    check("json marks functional_proof false", payload.get("functional_proof") is False, str(payload.get("functional_proof")))
    check("json records the gate", payload["results"][0]["gate"] == "res_refs")
except json.JSONDecodeError as exc:
    check("json output parses", False, str(exc))

print("\n" + "-" * 64)
if FAILURES:
    print(f"FAILED {len(FAILURES)} of {PASSED + len(FAILURES)}")
    for failure in FAILURES:
        print("  -", failure)
    raise SystemExit(1)
print(f"PASSED {PASSED}/{PASSED}")
