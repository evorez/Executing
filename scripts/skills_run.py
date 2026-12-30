#!/usr/bin/env python3
"""Run the whole pipeline: route -> load skills -> verify -> recover -> reverify -> checkpoint.

This is the executable form of `.claude/skills/executing-pipeline/SKILL.md`. One command, one JSON
record, no model in the loop:

    python3 scripts/skills_run.py --task "missing string resource reference in a composable"

    # prove the loop on a throwaway tree, never on app/
    python3 scripts/skills_run.py --task "broken string reference in fixture" \
        --repo-root /tmp/fixture --auto-repair --checkpoint docs/evidence/pipeline-demo.json

What is automatic and what is not, stated plainly:

AUTOMATIC (a script can prove it, exit codes included)
  - routing (skills_route.py), skill loading (real file reads, sha256 recorded),
  - gate selection from the loaded skills, gate execution (skills_verify.py gates),
  - failure capture, re-routing of the failure text, loop prevention,
  - a bounded set of *known* repairs, applied only to a non-repository root,
  - reverification and the machine-readable checkpoint.

NOT AUTOMATIC (an agent or a human does it)
  - writing a novel fix. There is no repair strategy for "the animation stutters", and pretending
    otherwise is how pipelines lie. When no strategy matches, the run stops at `needs_human` with
    the failure, the re-route and the skill paths already gathered.

Safety: `--auto-repair` is refused when `--repo-root` is this repository. Editing the real tree from
a script that guessed at a fix is not a feature.
"""

from __future__ import annotations

import argparse
import difflib
import hashlib
import importlib.util
import json
import re
import subprocess
import sys
import time
from dataclasses import dataclass, field
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SKILLS_DIR = ROOT / ".claude" / "skills"


def _load(module: str, filename: str):
    spec = importlib.util.spec_from_file_location(module, ROOT / "scripts" / filename)
    mod = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    sys.modules[module] = mod
    spec.loader.exec_module(mod)
    return mod


route_mod = _load("skills_route", "skills_route.py")
verify_mod = _load("skills_verify", "skills_verify.py")

# Which gates a loaded skill asks for. Coarse on purpose: a gate that proves the domain is worth
# running even if the skill would not have named it.
SKILL_GATES: dict[str, list[str]] = {
    "executing-design-system": ["strings", "res_refs"],
    "compose-ui": ["strings", "res_refs"],
    "mobile-android-design": ["strings", "res_refs"],
    "android-design-guidelines": ["strings", "res_refs"],
    "ui-ux-pro-max": ["strings", "res_refs"],
    "executing-data-safety": ["preflight", "audits"],
    "android-data-layer": ["preflight", "res_refs"],
    "compose-data": ["preflight"],
    "state-and-background-footguns": ["preflight"],
    "data-layer-footguns": ["preflight"],
    "executing-performance": ["quality_bar"],
    "compose-performance-audit": ["quality_bar"],
    "android-profiler": ["quality_bar"],
    "generating-baseline-profiles": ["quality_bar"],
    "executing-release-quality": ["preflight", "roadmap", "v41"],
    "ci-cd-and-automation": ["preflight", "roadmap"],
    "github-actions": ["preflight"],
    "executing-pipeline": ["pipeline", "router"],
    "testing-android-code": ["preflight", "res_refs"],
    "android-testing": ["preflight", "res_refs"],
    "test-driven-development": ["preflight", "res_refs"],
}
DEFAULT_GATES = ["preflight", "res_refs"]

DIRECTIVE = re.compile(r"(never|must not|do not|don't|never)\s+[^\n]{10,160}", re.I)


@dataclass
class LoadedSkill:
    name: str
    path: str
    sha256: str
    lines: int
    headings: list[str]
    directives: list[dict]  # {line, text}
    loaded_at: str
    trigger: str  # "route" | "recovery"

    def as_dict(self) -> dict:
        return {
            "name": self.name,
            "path": self.path,
            "sha256": self.sha256,
            "lines": self.lines,
            "headings": self.headings,
            "directives": self.directives,
            "loaded_at": self.loaded_at,
            "trigger": self.trigger,
        }


def load_skill(name: str, trigger: str) -> LoadedSkill | None:
    skill_md = SKILLS_DIR / name / "SKILL.md"
    if not skill_md.is_file():
        return None
    raw = skill_md.read_bytes()
    text = raw.decode("utf-8", errors="ignore")
    headings = [line.strip() for line in text.splitlines() if line.startswith("## ")]
    directives = []
    for number, line in enumerate(text.splitlines(), 1):
        match = DIRECTIVE.search(line)
        if match and len(directives) < 5:
            directives.append({"line": number, "text": match.group(0).strip()[:160]})
    return LoadedSkill(
        name=name,
        path=str(skill_md.relative_to(ROOT)),
        sha256=hashlib.sha256(raw).hexdigest(),
        lines=len(text.splitlines()),
        headings=headings[:8],
        directives=directives,
        loaded_at=time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
        trigger=trigger,
    )


def gates_for(skills: list[str]) -> list[str]:
    wanted: list[str] = []
    for skill in skills:
        for gate in SKILL_GATES.get(skill, []):
            if gate not in wanted:
                wanted.append(gate)
    return wanted or list(DEFAULT_GATES)


def run_gates(names: list[str], repo_root: Path | None, timeout: int = 900) -> list[dict]:
    known = {gate.name: gate for gate in verify_mod.GATES}
    results = []
    for name in names:
        gate = known.get(name)
        if gate is None:
            results.append({"gate": name, "status": "SKIP", "reason": "unknown gate"})
            continue
        result = verify_mod.run_gate(gate, timeout, repo_root)
        results.append(
            {
                "gate": result.gate.name,
                "status": result.status,
                "exit_code": result.exit_code,
                "seconds": round(result.seconds, 2),
                "proves": result.gate.proves,
                "output_tail": result.tail.splitlines()[-8:],
                "skipped_reason": result.skipped_reason,
            }
        )
    return results


# ---------------------------------------------------------------------------------------------
# Repairs. Each strategy gets the failing gate's real output; nothing here is keyed to a fixture
# path or to an expected string.
# ---------------------------------------------------------------------------------------------

RES_LINE = re.compile(r"^\s*-\s*R\.(string|plurals|drawable|color|font|raw|layout)\.([A-Za-z0-9_]+)\s+—\s+(.+)$")
KT_REF = re.compile(r"R\.%(kind)s\.%(name)s\b")

RES_DIRS = {
    "string": ("values", "strings.xml", "string", "strings"),
    "plurals": ("values", "strings.xml", "plurals", "plurals"),
    "color": ("values", "colors.xml", "color", "colors"),
    "drawable": ("drawable", None, None, None),
    "font": ("font", None, None, None),
    "raw": ("raw", None, None, None),
    "layout": ("layout", None, None, None),
}


def existing_names(repo_root: Path, kind: str) -> set[str]:
    folder, _, _, _ = RES_DIRS[kind]
    names: set[str] = set()
    for path in (repo_root / "app/src/main/res").glob(f"{folder}*/*.xml"):
        text = path.read_text(encoding="utf-8", errors="ignore")
        names.update(re.findall(rf'<{kind}\s+name="([^"]+)"', text))
    return names


def repair_close_reference(repo_root: Path, output: str) -> list[dict]:
    """A missing R.* name that is a near-miss of an existing one is a typo: fix the reference."""
    changes = []
    for line in output.splitlines():
        match = RES_LINE.match(line)
        if not match:
            continue
        kind, name, sites = match.group(1), match.group(2), match.group(3)
        candidates = difflib.get_close_matches(name, sorted(existing_names(repo_root, kind)), n=1, cutoff=0.75)
        if not candidates:
            continue
        target = candidates[0]
        pattern = re.compile(rf"R\.{kind}\.{re.escape(name)}\b")
        for site in re.findall(r"([\w./-]+\.kt):\d+", sites):
            path = repo_root / "app/src/main/java" / site
            if not path.is_file():
                continue
            text = path.read_text(encoding="utf-8")
            if not pattern.search(text):
                continue
            path.write_text(pattern.sub(f"R.{kind}.{target}", text), encoding="utf-8")
            changes.append(
                {
                    "strategy": "repair_close_reference",
                    "file": str(path.relative_to(repo_root)),
                    "from": f"R.{kind}.{name}",
                    "to": f"R.{kind}.{target}",
                    "why": f"{name} is not a resource; {target} is, and they are {difflib.SequenceMatcher(None, name, target).ratio():.2f} similar",
                }
            )
    return changes


def repair_define_missing(repo_root: Path, output: str) -> list[dict]:
    """No near-miss exists, so the reference asks for something real: define it."""
    changes = []
    for line in output.splitlines():
        match = RES_LINE.match(line)
        if not match:
            continue
        kind, name = match.group(1), match.group(2)
        if kind not in ("string",):
            continue
        if difflib.get_close_matches(name, sorted(existing_names(repo_root, kind)), n=1, cutoff=0.75):
            continue  # the typo strategy should have handled it
        values = repo_root / "app/src/main/res/values/strings.xml"
        if not values.is_file():
            continue
        text = values.read_text(encoding="utf-8")
        if f'name="{name}"' in text:
            continue
        human = name.replace("_", " ")
        entry = f'    <string name="{name}" translatable="false">{human}</string>\n'
        text = text.replace("</resources>", entry + "</resources>")
        values.write_text(text, encoding="utf-8")
        changes.append(
            {
                "strategy": "repair_define_missing",
                "file": str(values.relative_to(repo_root)),
                "added": entry.strip(),
                "why": f"no existing string is close to {name}, so the reference expects a new resource",
            }
        )
    return changes


REPAIRS = (repair_close_reference, repair_define_missing)


def failure_signature(gate: str, output: str) -> str:
    interesting = [line.strip() for line in output.splitlines() if line.strip().startswith("- R.")]
    if not interesting:
        interesting = [line.strip() for line in output.splitlines() if line.strip()][:3]
    return hashlib.sha256((gate + "|" + "|".join(interesting)).encode()).hexdigest()[:16]


class Run:
    def __init__(self, task: str, paths: list[str], repo_root: Path, checkpoint: Path, auto_repair: bool, max_repairs: int):
        self.task = task
        self.paths = paths
        self.repo_root = repo_root
        self.checkpoint = checkpoint
        self.auto_repair = auto_repair
        self.max_repairs = max_repairs
        self.started = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
        self.state: dict = {
            "schema": 1,
            "task": task,
            "paths": paths,
            "repo_root": str(repo_root),
            "fixture": repo_root.resolve() != ROOT.resolve(),
            "started_at": self.started,
            "status": "running",
            "steps": [],
            "routes": [],
            "loaded_skills": [],
            "gates": [],
            "repairs": [],
            "loop_guard": {"seen_signatures": [], "prevented": False},
            "functional_proof": False,
        }

    def log(self, step: str, detail: str, **extra) -> None:
        entry = {"step": step, "at": time.strftime("%H:%M:%SZ", time.gmtime()), "detail": detail}
        entry.update(extra)
        self.state["steps"].append(entry)
        print(f"[{step:<9}] {detail}")
        for key, value in extra.items():
            if isinstance(value, list):
                for item in value:
                    print(f"             - {item}")
            else:
                print(f"             {key}: {value}")
        self.save()

    def save(self) -> None:
        self.checkpoint.parent.mkdir(parents=True, exist_ok=True)
        self.checkpoint.write_text(json.dumps(self.state, indent=2) + "\n", encoding="utf-8")

    def route(self, task: str, trigger: str) -> tuple[list[str], list[LoadedSkill]]:
        hits = route_mod.route(task, self.paths, 3)
        names = [hit.skill.name for hit in hits]
        self.state["routes"].append(
            {
                "task": task,
                "trigger": trigger,
                "route": [hit.as_dict() for hit in hits],
            }
        )
        loaded: list[LoadedSkill] = []
        for name in names:
            skill = load_skill(name, trigger)
            if skill is None:
                continue
            if any(item["name"] == name for item in self.state["loaded_skills"]):
                continue
            loaded.append(skill)
            self.state["loaded_skills"].append(skill.as_dict())
        return names, loaded

    def run(self) -> dict:
        # 1. ROUTE
        names, loaded = self.route(self.task, "route")
        self.log(
            "ROUTE",
            f"{len(names)} skill(s) selected from {len(route_mod.discover())} candidates",
            skills=names,
        )
        if not names:
            self.state["status"] = "needs_human"
            self.log("HALT", "no skill matched; widen the task text or pass --paths")
            return self.state

        # 2. LOAD
        self.log(
            "LOAD",
            f"{len(loaded)} SKILL.md file(s) read",
            skills=[f"{s.path}  sha256={s.sha256[:12]}  {s.lines} lines" for s in loaded],
        )

        # 3. VERIFY
        gate_names = gates_for([item["name"] for item in self.state["loaded_skills"]])
        if self.repo_root.resolve() != ROOT.resolve():
            supported = {gate.name for gate in verify_mod.GATES if gate.root_flag}
            skipped = [g for g in gate_names if g not in supported]
            gate_names = [g for g in gate_names if g in supported]
            if skipped:
                self.log("SKIP", f"gates without a --root parameter cannot run on a fixture: {skipped}")
        self.log("VERIFY", f"running {gate_names} against {self.repo_root}", gates=gate_names)

        attempt = 0
        while True:
            attempt += 1
            results = run_gates(gate_names, self.repo_root if self.repo_root.resolve() != ROOT.resolve() else None)
            self.state["gates"].append({"attempt": attempt, "results": results})
            failed = [r for r in results if r["status"] in ("FAIL", "TIMEOUT")]
            for result in results:
                print(f"             {result['gate']:<12} {result['status']:<7} exit={result.get('exit_code')}")
            if not failed:
                self.state["status"] = "passed" if attempt == 1 else "recovered"
                self.log("PASS", f"all {len(results)} gate(s) green on attempt {attempt}")
                break

            first = failed[0]
            output = "\n".join(first.get("output_tail", []))
            signature = failure_signature(first["gate"], output)
            self.log(
                "FAILURE",
                f"{first['gate']} exited {first.get('exit_code')}",
                signature=signature,
                output=first.get("output_tail", []),
            )

            if signature in self.state["loop_guard"]["seen_signatures"]:
                self.state["loop_guard"]["prevented"] = True
                self.state["status"] = "loop_prevented"
                self.log("HALT", f"identical failure seen before ({signature}); not retrying")
                break
            self.state["loop_guard"]["seen_signatures"].append(signature)

            if attempt > self.max_repairs:
                self.state["status"] = "needs_human"
                self.log("HALT", f"{self.max_repairs} repair attempt(s) exhausted")
                break

            # 4. REROUTE on the real failure text
            failure_text = " ".join(
                [first["gate"], output.replace("\n", " ")]
            )[:600]
            recovery_names, recovery_loaded = self.route(failure_text, "recovery")
            self.log(
                "REROUTE",
                "failure routed again",
                skills=recovery_names,
                loaded=[s.path for s in recovery_loaded],
            )

            # 5. CORRECT - only known strategies, only outside the repository
            if not self.auto_repair:
                self.state["status"] = "needs_human"
                self.log("HALT", "no --auto-repair: fix is an agent's job, failure + route recorded")
                break
            if self.repo_root.resolve() == ROOT.resolve():
                self.state["status"] = "needs_human"
                self.log("HALT", "refusing to auto-edit the repository itself")
                break

            changes: list[dict] = []
            for strategy in REPAIRS:
                changes.extend(strategy(self.repo_root, output))
            if not changes:
                self.state["status"] = "needs_human"
                self.log("HALT", "no known repair strategy matched this failure")
                break
            self.state["repairs"].append({"attempt": attempt, "changes": changes})
            self.log("CORRECT", f"{len(changes)} file change(s)", changes=[
                f"{c['file']}: {c.get('from', '')}{c.get('added', '')} {c['why']}" for c in changes
            ])

            # 6. REVERIFY - the loop re-runs the same gates, no shortcuts
            self.log("REVERIFY", f"attempt {attempt + 1}")

        self.state["finished_at"] = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
        self.state["attempts"] = attempt
        self.log(
            "DONE",
            f"status={self.state['status']}",
            note="functional behaviour still unproven; see skills_verify summary",
        )
        return self.state


def main() -> int:
    parser = argparse.ArgumentParser(description="Run route -> load -> verify -> recover -> checkpoint.")
    parser.add_argument("--task", required=True)
    parser.add_argument("--paths", nargs="*", default=[])
    parser.add_argument("--repo-root", default=str(ROOT), help="tree to verify (a fixture, not the repo)")
    parser.add_argument("--checkpoint", default="docs/evidence/pipeline-last-run.json")
    parser.add_argument("--auto-repair", action="store_true", help="apply known repairs; refused on the repo itself")
    parser.add_argument("--max-repairs", type=int, default=3)
    parser.add_argument("--json", action="store_true")
    args = parser.parse_args()

    repo_root = Path(args.repo_root).resolve()
    if args.auto_repair and repo_root == ROOT.resolve():
        print("refused: --auto-repair only applies to a fixture root, never to this repository.", file=sys.stderr)
        return 2

    run = Run(
        task=args.task,
        paths=args.paths,
        repo_root=repo_root,
        checkpoint=ROOT / args.checkpoint,
        auto_repair=args.auto_repair,
        max_repairs=args.max_repairs,
    )
    state = run.run()
    if args.json:
        print(json.dumps(state, indent=2))
    else:
        print(f"\ncheckpoint: {args.checkpoint}")
        print(f"status: {state['status']} after {state.get('attempts', 0)} attempt(s)")
    return 0 if state["status"] in ("passed", "recovered") else 1


if __name__ == "__main__":
    raise SystemExit(main())
