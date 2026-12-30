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
recovery_mod = _load("recovery", "recovery.py")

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
    "executing-pipeline": ["pipeline", "recovery", "router"],
    "debugging-and-error-recovery": ["res_refs"],
    "diagnosing-bugs": ["res_refs"],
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
                # the tail is for humans; classification and analysis read more of the real output.
                # Gates such as final_audit print their failing row early and their caveats last, so
                # the head matters as much as the tail.
                "output_all": result.tail.splitlines()[-400:],
                "output_head": result.tail.splitlines()[:60],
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
    def __init__(self, task: str, paths: list[str], repo_root: Path, checkpoint: Path,
                 auto_repair: bool, max_repairs: int, max_rounds: int = 3,
                 evidence_dir: Path | None = None, gate_override: list[str] | None = None,
                 state: dict | None = None):
        self.task = task
        self.paths = paths
        self.repo_root = repo_root
        self.checkpoint = checkpoint
        self.auto_repair = auto_repair
        self.max_repairs = max_repairs
        self.max_rounds = max_rounds
        self.evidence_dir = Path(evidence_dir) if evidence_dir else ROOT / "docs" / "evidence"
        self.gate_override = gate_override or []
        self.started = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
        self.state: dict = state or {
            "schema": 2,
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
            "failures": [],
            "recovery": [],
            "agent_fixes": [],
            "progress": [],
            "gate_selection": {},
            "loop_guard": {"seen_signatures": [], "prevented": False},
            "functional_proof": False,
        }
        for key, default in (("failures", []), ("recovery", []), ("agent_fixes", []),
                             ("progress", []), ("gate_selection", {})):
            self.state.setdefault(key, default)

    # -- plumbing ---------------------------------------------------------------------------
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
            {"task": task, "trigger": trigger, "route": [hit.as_dict() for hit in hits]}
        )
        loaded: list[LoadedSkill] = []
        for name in names:
            if any(item["name"] == name for item in self.state["loaded_skills"]):
                continue
            skill = load_skill(name, trigger)
            if skill is None:
                continue
            loaded.append(skill)
            self.state["loaded_skills"].append(skill.as_dict())
        return names, loaded

    # -- gate selection ---------------------------------------------------------------------
    def choose_gates(self) -> list[str]:
        if self.gate_override:
            names = list(self.gate_override)
            source = "cli override"
        else:
            names = gates_for([item["name"] for item in self.state["loaded_skills"]])
            source = "loaded skills"
            if self.repo_root.resolve() != ROOT.resolve():
                supported = {gate.name for gate in verify_mod.GATES if gate.root_flag}
                skipped = [g for g in names if g not in supported]
                names = [g for g in names if g in supported]
                if skipped:
                    self.log("SKIP", f"gates without a --root parameter cannot run on a fixture: {skipped}")
                if not names and (self.repo_root / "check.py").is_file():
                    names = ["fixture"]
                    source = "fixture check.py fallback"
        self.state["gate_selection"] = {"gates": names, "source": source}
        return names

    # -- verification -----------------------------------------------------------------------
    def verify_once(self, attempt: int, gate_names: list[str]) -> list[dict]:
        fixture_root = self.repo_root if self.repo_root.resolve() != ROOT.resolve() else None
        results = run_gates(gate_names, fixture_root)
        self.state["gates"].append({"attempt": attempt, "results": results})
        self.state["attempts"] = attempt
        for result in results:
            print(f"             {result['gate']:<12} {result['status']:<7} exit={result.get('exit_code')}")
        self.save()
        return results

    def apply_known_repairs(self, output: str) -> list[dict]:
        if not self.auto_repair or self.repo_root.resolve() == ROOT.resolve():
            return []
        changes: list[dict] = []
        for strategy in REPAIRS:
            changes.extend(strategy(self.repo_root, output))
        return changes

    # -- recovery packet --------------------------------------------------------------------
    def open_recovery(self, failure: dict, round_number: int, progress: dict | None = None) -> dict:
        suggested = []
        cls = recovery_mod.BY_ID.get(failure.get("class", ""))
        route_text = " ".join([cls.route if cls else failure.get("class", ""),
                               failure.get("failure_text", "")])[:600]
        hits = route_mod.route(route_text, self.paths, 3)
        for hit in hits:
            suggested.append({"name": hit.skill.name if hasattr(hit, "skill") else hit.skill,
                              "score": round(getattr(hit, "score", 0.0), 2),
                              "reason": getattr(hit, "reason", "")})
        known = {item["name"] for item in self.state["loaded_skills"]}
        for item in suggested:
            item["already_loaded"] = item["name"] in known
        # keep the list visible even when everything routed is already loaded: "nothing new" is
        # itself information, and an empty field looks like a bug
        suggested = suggested[:3]
        packet = recovery_mod.build_packet(
            run_id=self.state["started_at"],
            task=self.task,
            repo_root=self.repo_root,
            paths=self.paths,
            failure=failure,
            failure_text=failure.get("failure_text", ""),
            signature=failure.get("signature", ""),
            round_number=round_number,
            loaded_skills=self.state["loaded_skills"],
            suggested=suggested,
            history=[{"attempt": g["attempt"],
                      "failed": [r["gate"] for r in g["results"] if r["status"] in ("FAIL", "TIMEOUT")]}
                     for g in self.state["gates"]],
            progress=progress,
        )
        packet_path = self.evidence_dir / "recovery" / f"{packet['id']}.json"
        packet_path.parent.mkdir(parents=True, exist_ok=True)
        packet_path.write_text(json.dumps(packet, indent=2) + "\n", encoding="utf-8")
        packet["path"] = str(packet_path)
        self.state["recovery"].append(packet)
        self.log(
            "RECOVERY",
            f"packet {packet['id']} — class={packet['failure']['class']}, round {round_number}, awaiting an agent fix",
            packet=packet["path"],
            classification=[f"{packet['failure']['class']} ({packet['failure']['class_label']}) confident={packet['failure']['confident']}"],
            also_matching=packet["failure"]["also_matching"] or ["none"],
            suggested_skills=[f"{s['name']} {s['score']}"
                              + (" (already loaded)" if s.get("already_loaded") else "")
                              for s in suggested] or ["router found nothing new for this failure"],
            evidence=[f"{p['command']}  → exit {p['exit']} ({p.get('lines', 0)} line(s))"
                      for p in packet["analysis"]],
            research=[f"{d['title']} — {d['url']}" for d in packet["research"]],
            never=list(packet["never"]),
            next_step=[f"python3 scripts/skills_run.py --resume {self.checkpoint} --agent-fix <fix.json>"],
        )
        return packet

    # -- main loop --------------------------------------------------------------------------
    def run(self) -> dict:
        names, loaded = self.route(self.task, "route")
        self.log("ROUTE", f"{len(names)} skill(s) selected from {len(route_mod.discover())} candidates",
                 skills=names)
        if not names:
            self.state["status"] = "needs_human"
            self.log("HALT", "no skill matched; widen the task text or pass --paths")
            return self.finish()
        self.log("LOAD", f"{len(loaded)} SKILL.md file(s) read",
                 skills=[f"{s.path}  sha256={s.sha256[:12]}  {s.lines} lines" for s in loaded])
        gate_names = self.choose_gates()
        self.log("VERIFY", f"running {gate_names} against {self.repo_root}", gates=gate_names,
                 selected_by=self.state["gate_selection"]["source"])
        return self.loop(gate_names)

    def loop(self, gate_names: list[str], resumed: bool = False) -> dict:
        attempt = self.state.get("attempts", 0)
        while True:
            attempt += 1
            results = self.verify_once(attempt, gate_names)
            failed = [r for r in results if r["status"] in ("FAIL", "TIMEOUT")]
            if not failed:
                if self.state["agent_fixes"]:
                    self.state["status"] = "recovered_agent"
                    self.log("PASS", f"all {len(results)} gate(s) green after an agent fix (attempt {attempt})")
                else:
                    self.state["status"] = "passed" if attempt == 1 else "recovered"
                    self.log("PASS", f"all {len(results)} gate(s) green on attempt {attempt}")
                break

            first = failed[0]
            output = "\n".join((first.get("output_head") or []) + (first.get("output_all") or []))
            signature = failure_signature(first["gate"], output)
            # A long gate output hides its failing row in the middle: pick the signal lines out
            # explicitly instead of truncating whatever happened to come first.
            signals = [line.strip() for line in output.splitlines()
                       if re.search(r"fail|error|exception|missing|unresolved|mismatch|crash|denied",
                                    line, re.I)][:24]
            failure = {
                "attempt": attempt,
                "gate": first["gate"],
                "exit_code": first.get("exit_code"),
                "signature": signature,
                "failed_count": len(failed),
                "output_tail": first.get("output_tail", []),
                "failure_text": (f"{first['gate']} " + " ".join(signals) + " " +
                                 output.replace("\n", " ")[:800])[:4000],
                "class": recovery_mod.classify(output)["class"],
            }
            self.state["failures"].append(failure)
            self.log("FAILURE", f"{first['gate']} exited {first.get('exit_code')}",
                     signature=signature, output=first.get("output_tail", []))

            if signature in self.state["loop_guard"]["seen_signatures"]:
                self.state["loop_guard"]["prevented"] = True
                if self.state["agent_fixes"]:
                    self.state["status"] = "exhausted"
                    self.log("HALT", f"identical failure after an agent fix ({signature}); "
                                     "nothing measurable moved, so no further round is spent")
                else:
                    self.state["status"] = "loop_prevented"
                    self.log("HALT", f"identical failure seen before ({signature}); not retrying")
                break
            self.state["loop_guard"]["seen_signatures"].append(signature)

            # progress check after an agent fix, before anything else is spent
            if self.state["agent_fixes"]:
                previous = self.state["failures"][-2] if len(self.state["failures"]) > 1 else failure
                verdict = recovery_mod.measure(previous, failure)
                self.state["progress"].append(verdict)
                self.log("PROGRESS", "measured against the previous failure", measured=verdict["reasons"])
                if not verdict["progress"]:
                    self.state["status"] = "exhausted"
                    self.log("HALT", "no measurable progress after the agent fix; stopping instead of retrying")
                    break
                if len(self.state["recovery"]) >= self.max_rounds:
                    self.state["status"] = "exhausted"
                    self.log("HALT", f"{self.max_rounds} agent round(s) already used")
                    break
                failure["progress"] = verdict

            # reroute on the real failure text
            recovery_names, recovery_loaded = self.route(failure["failure_text"], "recovery")
            self.log("REROUTE", "failure routed again", skills=recovery_names,
                     loaded=[s.path for s in recovery_loaded])

            # deterministic repairs, only known ones, only on a fixture
            if attempt <= self.max_repairs:
                changes = self.apply_known_repairs(output)
                if changes:
                    self.state["repairs"].append({"attempt": attempt, "changes": changes})
                    self.log("CORRECT", f"{len(changes)} file change(s)", changes=[
                        f"{c['file']}: {c.get('from', '')}{c.get('added', '')} {c['why']}" for c in changes])
                    self.log("REVERIFY", f"attempt {attempt + 1}")
                    continue

            # no mechanical repair: brief an agent instead of stopping dead
            self.open_recovery(failure, len(self.state["recovery"]) + 1, failure.get("progress"))
            self.state["status"] = "agent_recovery"
            break
        return self.finish()

    def resume_with_fix(self, fix: dict) -> dict:
        packets = self.state.get("recovery") or []
        if not packets:
            self.state["status"] = "needs_human"
            self.log("HALT", "no recovery packet in this checkpoint; nothing to resume with a fix")
            return self.finish()
        packet = packets[-1]
        verdict = recovery_mod.assess_fix(self.repo_root, packet, fix)
        self.log(
            "AGENTFIX",
            f"agent fix for packet {packet['id']}: {len(verdict['changed'])} file(s) changed",
            files=verdict["changed"] or ["none"],
            root_cause=fix.get("root_cause", "")[:200],
            justification=fix.get("justification", "")[:240],
            research=[r.get("url", "") for r in fix.get("research", [])] or ["none cited"],
        )
        self.state["agent_fixes"].append({"packet": packet["id"], "fix": fix, "verdict": verdict,
                                          "at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())})
        if not verdict["accept"]:
            self.state["status"] = "refused_unsafe_fix"
            self.log("REFUSE", "fix rejected before any verification ran",
                     violations=[f"{v['rule']}: {v.get('detail', '')}" for v in verdict["violations"]])
            return self.finish()
        self.log("REVERIFY", f"attempt {self.state.get('attempts', 1) + 1} after the agent fix")
        return self.loop(self.state["gate_selection"]["gates"], resumed=True)

    def finish(self) -> dict:
        self.state["finished_at"] = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
        self.log("DONE", f"status={self.state['status']}",
                 note="functional behaviour still unproven; see skills_verify summary")
        return self.state


def main() -> int:
    parser = argparse.ArgumentParser(description="Run route -> load -> verify -> recover -> checkpoint.")
    parser.add_argument("--task", help="what you are about to do")
    parser.add_argument("--paths", nargs="*", default=[], help="files you will touch")
    parser.add_argument("--repo-root", default=str(ROOT), help="tree to verify (a fixture, not the repo)")
    parser.add_argument("--checkpoint", default="docs/evidence/pipeline-last-run.json")
    parser.add_argument("--auto-repair", action="store_true", help="apply known repairs; refused on the repo itself")
    parser.add_argument("--max-repairs", type=int, default=3, help="deterministic repair attempts")
    parser.add_argument("--max-rounds", type=int, default=3, help="agent-assisted recovery rounds")
    parser.add_argument("--gate", action="append", default=[], help="override gate selection (repeatable)")
    parser.add_argument("--evidence-dir", default=None, help="where recovery packets are written")
    parser.add_argument("--resume", metavar="CHECKPOINT", help="continue a run from its checkpoint")
    parser.add_argument("--agent-fix", metavar="FIX_JSON", help="the agent's recorded fix, with --resume")
    parser.add_argument("--json", action="store_true")
    args = parser.parse_args()

    if bool(args.resume) != bool(args.agent_fix):
        print("refused: --resume and --agent-fix go together.", file=sys.stderr)
        return 2

    if args.resume:
        checkpoint = Path(args.resume)
        if not checkpoint.is_file():
            print(f"refused: no checkpoint at {checkpoint}", file=sys.stderr)
            return 2
        state = json.loads(checkpoint.read_text(encoding="utf-8"))
        fix = json.loads(Path(args.agent_fix).read_text(encoding="utf-8"))
        run = Run(
            task=state.get("task", ""),
            paths=state.get("paths", []),
            repo_root=Path(state.get("repo_root", ROOT)).resolve(),
            checkpoint=checkpoint,
            auto_repair=False,
            max_repairs=args.max_repairs,
            max_rounds=args.max_rounds,
            evidence_dir=Path(args.evidence_dir) if args.evidence_dir else None,
            state=state,
        )
        done = run.resume_with_fix(fix)
    else:
        if not args.task:
            print("refused: --task is required unless you are resuming with --resume/--agent-fix.",
                  file=sys.stderr)
            return 2
        repo_root = Path(args.repo_root).resolve()
        if args.auto_repair and repo_root == ROOT.resolve():
            print("refused: --auto-repair only applies to a fixture root, never to this repository.",
                  file=sys.stderr)
            return 2
        run = Run(
            task=args.task,
            paths=args.paths,
            repo_root=repo_root,
            checkpoint=Path(args.checkpoint),
            auto_repair=args.auto_repair,
            max_repairs=args.max_repairs,
            max_rounds=args.max_rounds,
            evidence_dir=Path(args.evidence_dir) if args.evidence_dir else None,
            gate_override=args.gate,
        )
        done = run.run()

    if args.json:
        print(json.dumps(done, indent=2))
    else:
        print(f"\ncheckpoint: {args.checkpoint if not args.resume else args.resume}")
        print(f"status: {done['status']} after {done.get('attempts', 0)} attempt(s)")
        if done["status"] == "agent_recovery" and done.get("recovery"):
            print(f"packet: {done['recovery'][-1]['path']}")
    return EXIT_CODES.get(done["status"], 1)


EXIT_CODES = {
    "passed": 0,
    "recovered": 0,
    "recovered_agent": 0,
    "agent_recovery": 3,
    "refused_unsafe_fix": 2,
    "needs_human": 1,
    "loop_prevented": 1,
    "exhausted": 1,
    "running": 1,
}


if __name__ == "__main__":
    raise SystemExit(main())
