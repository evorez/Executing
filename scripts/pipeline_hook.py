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

import importlib.util
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TRIVIAL = {"hi", "hello", "thanks", "ok", "yes", "no"}


def load_router():
    spec = importlib.util.spec_from_file_location("skills_route", ROOT / "scripts" / "skills_route.py")
    module = importlib.util.module_from_spec(spec)
    sys.modules["skills_route"] = module
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


def main() -> int:
    try:
        payload = json.load(sys.stdin)
    except (json.JSONDecodeError, ValueError):
        return 0
    prompt = str(payload.get("prompt") or payload.get("user_prompt") or "").strip()
    if len(prompt) < 12 or prompt.lower() in TRIVIAL:
        return 0
    try:
        router = load_router()
        hits = router.route(prompt, [], 3)
    except Exception as exc:  # never break a prompt on a router bug
        print(f"[pipeline] router unavailable: {exc}", file=sys.stderr)
        return 0
    if not hits:
        return 0
    print("[pipeline] route before planning: "
          + ", ".join(f"{hit.skill.name} {hit.score:.1f}" for hit in hits), file=sys.stderr)
    print("[pipeline] then: python3 scripts/skills_run.py --task \"<the task>\" --paths <files>",
          file=sys.stderr)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
