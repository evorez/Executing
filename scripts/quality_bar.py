#!/usr/bin/env python3
"""Measure the Executing quality bar (see CLAUDE.md).

Advisory by default: prints a table and always exits 0 so it is safe to run in hooks.
Use --fail to exit 1 when the *changed* files break a rule.

    python3 scripts/quality_bar.py              # whole repo vs baseline
    python3 scripts/quality_bar.py --changed    # only files changed vs origin/main
    python3 scripts/quality_bar.py --files a.kt b.kt
"""
from __future__ import annotations

import argparse
import re
import subprocess
import sys
from pathlib import Path

SRC = Path("app/src/main/java")
THEME = SRC / "in/evorez/executing/ui/theme"
UI = SRC / "in/evorez/executing/ui"

BASELINE = {
    "big_files": 81,
    "not_null": 27,
    "run_catching": 735,
    "on_failure": 63,
    "items_no_key": 10,
    "text_literals": 153,
    "a11y_literals": 31,
    "previews": 18,
    "raw_colors": 1194,
    "wall_clock": 68,
}

# Metrics where more is better: losing one is the regression.
FLOORS = {"previews"}

RULES = {
    "big_files": "no new file above 800 lines",
    "not_null": "zero new !! in backup/restore/onboarding/billing",
    "items_no_key": "zero new unkeyed lazy items",
    "text_literals": "new copy via stringResource",
    "a11y_literals": "TalkBack labels via stringResource(R.string.a11y_*)",
    "previews": "no screen loses its @Preview (floor)",
    "wall_clock": "zero new System.currentTimeMillis() in ui/",
}


def changed_files() -> list[Path]:
    try:
        out = subprocess.run(
            ["git", "diff", "--name-only", "--diff-filter=ACMR", "origin/main...HEAD"],
            capture_output=True, text=True, check=True,
        ).stdout
        files = [Path(p) for p in out.split() if p.endswith(".kt")]
        untracked = subprocess.run(
            ["git", "ls-files", "--others", "--exclude-standard"],
            capture_output=True, text=True,
        ).stdout.split()
        files += [Path(p) for p in untracked if p.endswith(".kt")]
        return [f for f in files if f.exists()]
    except (subprocess.CalledProcessError, FileNotFoundError):
        return []


def measure(files: list[Path]) -> dict[str, int]:
    counts = {k: 0 for k in BASELINE}
    for f in files:
        text = f.read_text(errors="ignore")
        lines = text.count("\n") + 1
        if lines > 800:
            counts["big_files"] += 1
        counts["not_null"] += text.count("!!")
        counts["run_catching"] += text.count("runCatching")
        counts["on_failure"] += text.count("onFailure")
        for m in re.finditer(r"items\(", text):
            tail = text[m.start():m.start() + 400]
            if "key" not in tail.split(")")[0]:
                counts["items_no_key"] += 1
        counts["text_literals"] += len(re.findall(r'Text\("[A-Za-z]', text))
        counts["a11y_literals"] += len(re.findall(r'contentDescription\s*=\s*"[A-Za-z]', text))
        counts["previews"] += text.count("@Preview")
        if THEME not in f.parents:
            counts["raw_colors"] += len(re.findall(r"Color\(0x", text))
        if UI in f.parents:
            counts["wall_clock"] += text.count("System.currentTimeMillis()")
    return counts


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--changed", action="store_true")
    ap.add_argument("--files", nargs="*", type=Path)
    ap.add_argument("--fail", action="store_true")
    args = ap.parse_args()

    if args.files:
        files, scope = [f for f in args.files if f.suffix == ".kt"], "given files"
    elif args.changed:
        files, scope = changed_files(), "changed vs origin/main"
    else:
        files, scope = sorted(SRC.rglob("*.kt")), "whole app"

    if not files:
        print("no Kotlin files in scope")
        return 0

    got = measure(files)
    print(f"quality bar — scope: {scope} ({len(files)} files)\n")
    print(f"{'metric':16s}{'now':>8s}{'baseline':>10s}   rule")
    print("-" * 72)
    violations = []
    for key, base in BASELINE.items():
        now = got[key]
        if key in FLOORS:
            # a floor, not a cap: previews may only grow
            bad = now < base and key in RULES
        else:
            bad = now > base and key in RULES
        if bad:
            violations.append(f"{key}: {now} > baseline {base} — {RULES[key]}")
        flag = "  ✗" if bad else ""
        print(f"{key:16s}{now:>8d}{base:>10d}   {RULES.get(key, '')}{flag}")

    if violations:
        print("\nviolations:")
        for v in violations:
            print(f"  - {v}")
        if args.fail:
            return 1
    else:
        print("\nno new violations against the bar")
    return 0


if __name__ == "__main__":
    sys.exit(main())
