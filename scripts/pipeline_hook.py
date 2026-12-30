#!/usr/bin/env python3
"""Prompt hook: route a new task before any work happens.

Wired from `.claude/settings.json` as a `UserPromptSubmit` hook. It reads the harness payload on
stdin (`{"prompt": "..."}`), runs the deterministic router over the repo inventory, and prints the
top skills to stderr so they are in front of the agent before it plans anything.

It never blocks: any failure, missing field or unknown payload shape exits 0 silently. Routing is
advice, not a gate.

Test locally without a harness:

    echo '{"prompt": "backup restore fail ho raha hai"}' | python3 scripts/pipeline_hook.py
"""

from __future__ import annotations

import hashlib
import importlib.util
import json
import os
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TRIVIAL = {"hi", "hello", "thanks", "ok", "yes", "no"}


def trace(entry: dict) -> None:
    """Append one line of activation evidence when tracing is on.

    Off by default: a hook must not write to the repository unless the session that owns it asked.
    `PIPELINE_HOOK_TRACE=1` turns it on, and `source` separates a real harness fire from this
    repository's own verification runs, so neither can be mistaken for the other.
    """
    if not os.environ.get("PIPELINE_HOOK_TRACE"):
        return
    directory = Path(os.environ.get("PIPELINE_HOOK_TRACE_DIR")
                     or (Path(os.environ.get("CLAUDE_PROJECT_DIR", ROOT)) / "docs" / "evidence"))
    try:
        directory.mkdir(parents=True, exist_ok=True)
        with (directory / "hook-activation.jsonl").open("a", encoding="utf-8") as handle:
            handle.write(json.dumps(entry) + "\n")
    except OSError:
        pass


def load_router():
    spec = importlib.util.spec_from_file_location("skills_route", ROOT / "scripts" / "skills_route.py")
    module = importlib.util.module_from_spec(spec)
    sys.modules["skills_route"] = module
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


def main() -> int:
    base = {
        "at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
        "source": "verifier" if os.environ.get("PIPELINE_HOOK_VERIFY") else "harness",
        "cwd": os.getcwd(),
    }
    raw = sys.stdin.read()
    try:
        payload = json.loads(raw)
    except (json.JSONDecodeError, ValueError):
        trace({**base, "routed": False, "reason": "unparseable payload"})
        return 0
    prompt = str(payload.get("prompt") or payload.get("user_prompt") or "").strip()
    if len(prompt) < 12 or prompt.lower() in TRIVIAL:
        trace({**base, "routed": False, "reason": "trivial prompt", "prompt_chars": len(prompt)})
        return 0
    try:
        router = load_router()
        hits = router.route(prompt, [], 3)
    except Exception as exc:  # never break a prompt on a router bug
        print(f"[pipeline] router unavailable: {exc}", file=sys.stderr)
        return 0
    if not hits:
        trace({**base, "routed": False, "reason": "no route", "prompt_chars": len(prompt)})
        return 0
    trace({**base, "routed": True, "prompt_chars": len(prompt),
           "prompt_sha8": hashlib.sha256(prompt.encode()).hexdigest()[:8],
           "route": [hit.skill.name for hit in hits],
           "scores": [round(hit.score, 2) for hit in hits]})
    print("[pipeline] route before planning: "
          + ", ".join(f"{hit.skill.name} {hit.score:.1f}" for hit in hits), file=sys.stderr)
    print("[pipeline] then: python3 scripts/skills_run.py --task \"<the task>\" --paths <files>",
          file=sys.stderr)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
