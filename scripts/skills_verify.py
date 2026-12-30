#!/usr/bin/env python3
"""Run the repository's existing gates and report what each one actually proves.

This is the verification half of the pipeline. It does not replace `scripts/preflight.py`,
`quality_bar.py`, `final_audit.py` or CI - it runs them, records the exit codes and refuses to
pretend they mean more than they do.

    python3 scripts/skills_verify.py                      # fast gates
    python3 scripts/skills_verify.py --all                # + audits and footgun scan
    python3 scripts/skills_verify.py --gate preflight --gate strings
    python3 scripts/skills_verify.py --all --json --write docs/evidence/latest.json
    python3 scripts/skills_verify.py --ci                 # read the CI check-runs for HEAD

The distinction that matters: a green run here means *the tree is consistent*. It does not mean the
feature works. Functional proof is `:app:testDebugUnitTest`, `connectedDebugAndroidTest` and a human
on a device - none of which this script runs, all of which it names in the summary.

Exit codes: 0 all selected gates passed, 1 any gate failed, 2 nothing ran (bad selection).
"""

from __future__ import annotations

import argparse
import json
import shutil
import subprocess
import sys
import time
from dataclasses import dataclass, field
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


@dataclass(frozen=True)
class Gate:
    name: str
    command: list[str]
    proves: str
    kind: str  # static | docs | audit | ci
    slow: bool = False
    # A gate that only means something on a fixture tree. On the repository it is skipped, because
    # "no check.py here" is not a passing check.
    requires_root: bool = False
    # Gates that accept `--root` can be pointed at a fixture tree. Gates that cannot are skipped
    # rather than silently run against the wrong files.
    root_flag: str | None = None


GATES: tuple[Gate, ...] = (
    Gate(
        "preflight",
        [sys.executable, "scripts/preflight.py"],
        "braces/refs/duplicate declarations balanced, no new debt against the quality bar",
        "static",
    ),
    Gate(
        "strings",
        [sys.executable, "scripts/strings_audit.py"],
        "resources parse, no duplicate keys, placeholder arity and locale parity hold",
        "static",
    ),
    Gate(
        "res_refs",
        [sys.executable, "scripts/res_ref_check.py"],
        "every R.* referenced in code exists in resources",
        "static",
        root_flag="--root",
    ),
    Gate(
        "quality_bar",
        [sys.executable, "scripts/quality_bar.py"],
        "no debt metric above its recorded baseline",
        "static",
    ),
    Gate(
        "roadmap",
        [sys.executable, "scripts/roadmap_verify.py"],
        "every roadmap tick carries a path:line that resolves",
        "docs",
    ),
    Gate(
        "v41",
        [sys.executable, "scripts/v41_verify.py"],
        "every verified item carries evidence that exists in the tree",
        "docs",
    ),
    Gate(
        "footguns",
        [sys.executable, ".claude/skills/footgun-scan/scripts/scan.py", "--all", "app/src/main/java"],
        "known Kotlin/Compose traps are triaged, not silently present",
        "audit",
        slow=True,
    ),
    Gate(
        "fixture",
        [sys.executable, "scripts/fixture_gate.py"],
        "a fixture's own check runs and reports its real exit code (demonstration only, proves nothing about app/)",
        "static",
        root_flag="--root",
        requires_root=True,
    ),
    Gate(
        "contrast",
        [sys.executable, "scripts/contrast_audit.py"],
        "no edition palette introduces a text/surface pair below its WCAG threshold",
        "static",
    ),
    Gate(
        "theme",
        [sys.executable, "scripts/theme_integrity.py"],
        "Lumina/Mochi sources untouched and no eligible edition pair collapsed below the identity baseline",
        "static",
    ),
    Gate(
        "ui",
        [sys.executable, "scripts/ui_audit.py"],
        "no new UI debt against the recorded baseline (hardcoded copy, raw chrome colour, touch target)",
        "static",
    ),
    Gate(
        "hook",
        [sys.executable, "scripts/pipeline_hook_verify.py"],
        "the UserPromptSubmit hook wiring runs the configured command and never claims activation",
        "static",
    ),
    Gate(
        "recovery",
        [sys.executable, "scripts/test_agent_recovery.py"],
        "the agent-assisted loop classifies, briefs, audits fixes, and refuses cheats",
        "static",
    ),
    Gate(
        "router",
        [sys.executable, "scripts/test_skills_route.py"],
        "the router still ranks the real inventory correctly and the inventory matches disk",
        "static",
    ),
    Gate(
        "pipeline",
        [sys.executable, "scripts/test_skills_run.py"],
        "the loop still routes, loads, fails, recovers, and refuses both fake success and retries",
        "static",
    ),
    Gate(
        "audits",
        [sys.executable, "scripts/final_audit.py"],
        "security, permission, licence, performance and size posture (renders three documents)",
        "audit",
        slow=True,
    ),
)

FUNCTIONAL_TRUTH = (
    "NOT proven here: that any feature behaves correctly. That needs `:app:testDebugUnitTest`,",
    "`connectedDebugAndroidTest` (38/56 executed on the emulator last run) and a human on a device.",
    "Compilation and consistency are not functional success.",
)


@dataclass
class Result:
    gate: Gate
    status: str
    exit_code: int | None
    seconds: float
    tail: str
    skipped_reason: str = ""

    def as_dict(self) -> dict:
        return {
            "gate": self.gate.name,
            "kind": self.gate.kind,
            "status": self.status,
            "exit_code": self.exit_code,
            "seconds": round(self.seconds, 1),
            "proves": self.gate.proves,
            "command": " ".join(self.gate.command),
            "tail": self.tail.splitlines()[-6:],
            "skipped_reason": self.skipped_reason,
        }


def run_gate(gate: Gate, timeout: int, repo_root: Path | None = None) -> Result:
    started = time.monotonic()
    command = list(gate.command)
    if repo_root is None and gate.requires_root:
        return Result(gate, "SKIP", None, 0.0, "", f"{gate.name} only runs on a fixture (--repo-root)")
    if repo_root is not None:
        if gate.root_flag is None:
            return Result(gate, "SKIP", None, 0.0, "", f"{gate.name} has no {repo_root} parameter")
        command += [gate.root_flag, str(repo_root)]
    try:
        proc = subprocess.run(
            command,
            cwd=ROOT,
            capture_output=True,
            text=True,
            timeout=timeout,
        )
    except subprocess.TimeoutExpired:
        return Result(gate, "TIMEOUT", None, time.monotonic() - started, "", f"exceeded {timeout}s")
    except FileNotFoundError as exc:
        return Result(gate, "SKIP", None, time.monotonic() - started, "", f"cannot run: {exc}")
    output = (proc.stdout or "") + (proc.stderr or "")
    status = "PASS" if proc.returncode == 0 else "FAIL"
    return Result(gate, status, proc.returncode, time.monotonic() - started, output.strip())


def ci_state() -> dict:
    """Read the CI reality for HEAD. Read-only: this never triggers a run."""
    if shutil.which("gh") is None:
        return {"status": "SKIP", "reason": "gh CLI not installed", "checks": []}
    try:
        head = subprocess.run(
            ["git", "rev-parse", "HEAD"], cwd=ROOT, capture_output=True, text=True, timeout=30
        ).stdout.strip()
        proc = subprocess.run(
            ["gh", "api", f"repos/evorez/Executing/commits/{head}/check-runs",
             "--jq", '.check_runs[] | "\\(.name)\\t\\(.conclusion // .status)"'],
            cwd=ROOT, capture_output=True, text=True, timeout=90,
        )
    except (subprocess.TimeoutExpired, OSError) as exc:
        return {"status": "SKIP", "reason": f"gh unavailable: {exc}", "checks": []}
    if proc.returncode != 0:
        return {"status": "SKIP", "reason": (proc.stderr or "gh failed").strip()[:200], "checks": []}
    checks = [line for line in proc.stdout.splitlines() if line.strip()]
    failed = [c for c in checks if c.split("\t")[-1] not in ("success", "neutral", "skipped")]
    return {
        "status": "FAIL" if failed else ("PASS" if checks else "UNKNOWN"),
        "head": head,
        "checks": checks,
        "failed": failed,
        "reason": "" if checks else "no check-runs yet for this commit",
    }


def render(results: list[Result], ci: dict | None, skills: list[str]) -> str:
    lines = []
    if skills:
        lines.append("skills consulted: " + ", ".join(skills))
        lines.append("")
    lines.append(f"{'gate':<12} {'status':<8} {'exit':<5} {'secs':<6} proves")
    lines.append("-" * 96)
    for result in results:
        lines.append(
            f"{result.gate.name:<12} {result.status:<8} {('-' if result.exit_code is None else str(result.exit_code)):<5} "
            f"{result.seconds:<6.1f} {result.gate.proves}"
        )
    failures = [r for r in results if r.status in ("FAIL", "TIMEOUT")]
    skipped = [r for r in results if r.status == "SKIP"]
    lines.append("")
    for result in failures:
        lines.append(f"FAILED {result.gate.name} (exit {result.exit_code}):")
        tail = result.tail.splitlines()[-8:] if result.tail else []
        lines.extend("    " + line for line in tail)
        lines.append("")

    if ci is not None:
        lines.append(f"CI     {ci['status']}  {ci.get('reason', '')}".rstrip())
        for check in ci.get("checks", []):
            mark = "  " if check.split("\t")[-1] in ("success", "neutral", "skipped") else "! "
            lines.append(f"    {mark}{check}")
        lines.append("")

    passed = len([r for r in results if r.status == "PASS"])
    lines.append(
        f"SUMMARY {passed}/{len(results)} passed, {len(failures)} failed, {len(skipped)} skipped"
    )
    lines.extend(FUNCTIONAL_TRUTH)
    if failures:
        lines.append("NEXT    diagnose the first failure, then re-route: "
                     "python3 scripts/skills_route.py \"<the failure text>\"")
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser(description="Run existing repo gates and report what they prove.")
    parser.add_argument("--gate", action="append", default=[], help="gate name (repeatable)")
    parser.add_argument("--all", action="store_true", help="include slow audit gates")
    parser.add_argument("--skills", default="", help="comma-separated skills that were consulted")
    parser.add_argument("--json", action="store_true")
    parser.add_argument("--write", metavar="PATH", help="write the evidence record as JSON")
    parser.add_argument("--ci", action="store_true", help="also read CI check-runs for HEAD")
    parser.add_argument("--timeout", type=int, default=900, help="per-gate timeout in seconds")
    parser.add_argument("--repo-root", default=None, help="run the gates against this tree instead of the repo")
    args = parser.parse_args()

    known = {gate.name for gate in GATES}
    unknown = [name for name in args.gate if name not in known]
    if unknown:
        print(f"unknown gate(s): {', '.join(unknown)}; known: {', '.join(sorted(known))}", file=sys.stderr)
        return 2

    selected = [gate for gate in GATES if (gate.name in args.gate) or (not args.gate and (args.all or not gate.slow))]
    if not selected:
        print("nothing selected", file=sys.stderr)
        return 2

    repo_root = Path(args.repo_root).resolve() if args.repo_root else None
    results = [run_gate(gate, args.timeout, repo_root) for gate in selected]
    ci = ci_state() if args.ci else None
    skills = [s for s in args.skills.split(",") if s]

    if args.json:
        print(json.dumps(
            {
                "head": ci.get("head") if ci else None,
                "ci": ci,
                "skills": skills,
                "results": [r.as_dict() for r in results],
                "functional_proof": False,
            },
            indent=2,
        ))
    else:
        print(render(results, ci, skills))

    if args.write:
        payload = {
            "generated_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
            "skills": skills,
            "results": [r.as_dict() for r in results],
            "ci": ci,
            "functional_proof": False,
        }
        target = ROOT / args.write
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")
        print(f"\nwrote {args.write}")

    # A skip is not a failure: a gate that cannot run on this tree said so out loud. Only a real
    # FAIL/TIMEOUT, or a run where nothing executed at all, is a non-zero exit.
    if any(r.status in ("FAIL", "TIMEOUT") for r in results):
        return 1
    return 0 if any(r.status == "PASS" for r in results) else 2


if __name__ == "__main__":
    raise SystemExit(main())
