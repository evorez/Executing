#!/usr/bin/env python3
"""Check the UserPromptSubmit hook as far as it can be checked without the harness.

    python3 scripts/pipeline_hook_verify.py            # verify the wiring
    python3 scripts/pipeline_hook_verify.py --json

What this proves, by actually doing it:

  - `.claude/settings.json` parses and registers a `UserPromptSubmit` command;
  - the registered command resolves, and the script it names exists and imports;
  - that exact command, run the way a harness runs it (cwd = project root, JSON on stdin,
    `CLAUDE_PROJECT_DIR` set, output and exit code captured), routes a real prompt and exits 0;
  - junk stdin exits 0 silently, because a router bug must never block a prompt.

What it cannot prove, and does not claim: that any particular agent harness fires
`UserPromptSubmit` for a live prompt. That needs a session inside the harness. This script exits 0
when the wiring is correct and prints `activation: unverified (no harness in this environment)` -
it never prints "hook fired".
"""

from __future__ import annotations

import argparse
import json
import os
import shutil
import subprocess
import tempfile
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SETTINGS = ROOT / ".claude" / "settings.json"
HARNESSES = ("claude", "codex", "cursor-agent", "gemini")


def load_settings() -> dict:
    return json.loads(SETTINGS.read_text(encoding="utf-8"))


def hook_commands(settings: dict) -> list[str]:
    commands = []
    for entry in settings.get("hooks", {}).get("UserPromptSubmit", []):
        for hook in entry.get("hooks", []):
            if hook.get("type") == "command" and hook.get("command"):
                commands.append(hook["command"])
    return commands


def trace_dir() -> Path:
    """Verifier runs write their own trace, never into the repository's evidence file."""
    path = Path(tempfile.mkdtemp(prefix="hook-verify-"))
    return path


def live_trace_entries(path: Path | None = None) -> list[dict]:
    """Entries the *harness* wrote, i.e. real fires, not this script's own invocations."""
    path = path or (ROOT / "docs" / "evidence" / "hook-activation.jsonl")
    if not path.is_file():
        return []
    entries = []
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line:
            continue
        try:
            entry = json.loads(line)
        except json.JSONDecodeError:
            continue
        if entry.get("source") == "harness" and entry.get("routed"):
            entries.append(entry)
    return entries


def run_hook(command: str, payload: str) -> dict:
    env = dict(os.environ)
    env["CLAUDE_PROJECT_DIR"] = str(ROOT)
    env["PIPELINE_HOOK_VERIFY"] = "1"
    env["PIPELINE_HOOK_TRACE"] = "1"
    env["PIPELINE_HOOK_TRACE_DIR"] = str(trace_dir())
    try:
        proc = subprocess.run(
            ["/bin/sh", "-c", command], cwd=ROOT, input=payload, capture_output=True,
            text=True, timeout=60, env=env,
        )
    except subprocess.TimeoutExpired:
        return {"exit": None, "stderr": "", "stdout": "", "timeout": True}
    return {"exit": proc.returncode, "stderr": proc.stderr.strip(), "stdout": proc.stdout.strip()}


def main() -> int:
    parser = argparse.ArgumentParser(description="Verify the UserPromptSubmit hook wiring.")
    parser.add_argument("--json", action="store_true")
    parser.add_argument("--expect-live", action="store_true",
                        help="require at least one hook fire recorded by a real harness session")
    parser.add_argument("--trace-path", default=None,
                        help="read activation evidence from this file instead of docs/evidence")
    args = parser.parse_args()

    checks: list[dict] = []

    def check(name: str, ok: bool, detail: str = "", informational: bool = False) -> None:
        checks.append({"check": name, "ok": ok, "detail": detail, "informational": informational})

    if not SETTINGS.is_file():
        check("settings file exists", False, str(SETTINGS))
        return report(checks, args.json)

    try:
        settings = load_settings()
        check(".claude/settings.json parses", True)
    except json.JSONDecodeError as exc:
        check(".claude/settings.json parses", False, str(exc))
        return report(checks, args.json)

    commands = hook_commands(settings)
    check("UserPromptSubmit registers a command hook", bool(commands), ", ".join(commands))

    present = [name for name in HARNESSES if shutil.which(name)]
    check("a harness binary is available in this environment", bool(present),
          f"found: {', '.join(present)}" if present else
          "none — activation cannot be observed here, only the wiring",
          informational=True)

    for command in commands:
        script = command.split()[-1]
        check(f"hook script exists: {script}", (ROOT / script).is_file(),
              str(ROOT / script))
        routed = run_hook(command, json.dumps({
            "prompt": "backup restore fail ho raha hai, dusra account ka data dikh raha hai",
            "session_id": "verify",
        }))
        check("hook exits 0 on a real prompt", routed["exit"] == 0, str(routed["exit"]))
        check("hook prints a route on stderr", "[pipeline] route before planning:" in routed["stderr"],
              routed["stderr"].splitlines()[0][:160] if routed["stderr"] else "no stderr")

        junk = run_hook(command, "{not json at all")
        check("hook exits 0 on junk stdin", junk["exit"] == 0, str(junk["exit"]))
        check("hook stays silent on junk stdin", junk["stderr"] == "", junk["stderr"][:120])

        routed_payload = routed["stderr"]
        checks.append({"check": "sample route output", "ok": True,
                       "detail": routed_payload[:400], "informational": True})

    trace_file = Path(args.trace_path) if args.trace_path else (ROOT / "docs" / "evidence" / "hook-activation.jsonl")
    live = live_trace_entries(trace_file)
    checks.append({
        "check": "live harness activation recorded",
        "ok": bool(live),
        "live": True,
        "detail": (f"{len(live)} harness fire(s) recorded in {trace_file.relative_to(ROOT) if trace_file.is_relative_to(ROOT) else trace_file}; "
                   f"last route {live[-1].get('route')} at {live[-1].get('at')}" if live else
                   "no harness fire recorded. Open one session with PIPELINE_HOOK_TRACE=1 in this repo, "
                   "submit any prompt of 12+ characters, then rerun with --expect-live."),
        "informational": not args.expect_live,
        "live": True,
    })

    if not args.expect_live:
        checks.append({
        "check": "live harness activation",
        "ok": False,
        "informational": True,
        "detail": ("unverified: no agent harness is installed in this sandbox, so no live prompt "
                   "could be submitted. The wiring above ran for real; whether a harness fires it "
                   "needs one session inside the harness."),
        })
    return report(checks, args.json)


def report(checks: list[dict], as_json: bool) -> int:
    wiring = [c for c in checks if not c.get("informational") and not c.get("live")]
    failed = [c for c in wiring if not c["ok"]]
    live_required = [c for c in checks if c.get("live") and not c.get("informational")]
    live_missing = [c for c in live_required if not c["ok"]]
    live_ok = [c for c in checks if c.get("live") and c["ok"]]
    if as_json:
        print(json.dumps({"checks": checks, "wiring_ok": not failed,
                          "activation": "unverified", "functional_proof": False}, indent=2))
    else:
        for entry in checks:
            mark = ("ok  " if entry["ok"] else "FAIL") if not entry.get("informational") else "note"
            print(f"{mark} {entry['check']}")
            if entry["detail"]:
                print(f"     {entry['detail']}")
        print()
        print(f"wiring: {'OK' if not failed else 'FAILED'}")
        if live_ok and not live_missing:
            print(f"activation: RECORDED — {live_ok[0]['detail']}")
        elif live_missing:
            print("activation: MISSING — no harness fire recorded yet (see the note above)")
        else:
            print("activation: unverified (no harness in this environment)")
        print("exit 0 means the wiring runs; only a recorded fire means a harness fired it.")
    if failed or live_missing:
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
