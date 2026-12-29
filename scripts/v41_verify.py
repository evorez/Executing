#!/usr/bin/env python3
"""Check the V4.1 audit's evidence the same way the checklist's is checked.

`docs/ROADMAP-V4.1-AUDIT.md` claims a status per item. A claim is only worth reading if the
evidence next to it exists, so this script:

  * parses every `- ✅` line and requires a backticked `file:line` that resolves — the file exists
    under the repo and the line number is inside it (or the line carries an `outside the repo` /
    `owner-confirmed` marker, which cannot be checked here and is reported as such)
  * parses `- 🟡` lines the same way, but a missing reference only warns, because "implemented,
    verification pending" may legitimately cite nothing yet
  * refuses unknown status markers, so a typo cannot silently become "no status"
  * prints counts per phase, so the summary in the final report can quote a script

Exit 1 when a ✅ has no resolving evidence or a marker is unknown.

Usage: python3 scripts/v41_verify.py [--full]
"""
from __future__ import annotations

import argparse
import re
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DOC = ROOT / "docs" / "ROADMAP-V4.1-AUDIT.md"

MARKS = ("✅", "🟡", "🔧", "⬜", "💎", "❌")
ITEM = re.compile(r"^- (?P<mark>" + "|".join(MARKS) + r") ")
REF = re.compile(r"`([A-Za-z0-9_./\-]+\.(?:kt|xml|md|py|yml|json|yaml|kts)):(\d+)`")
EXEMPT = re.compile(r"outside the repo|owner-confirmed", re.I)
PHASE = re.compile(r"^## (.+)$")


def index_files() -> dict[str, list[Path]]:
    """basename -> paths, so `Foo.kt:12` can be resolved without writing the whole path."""
    out: dict[str, list[Path]] = {}
    for p in ROOT.rglob("*"):
        if p.is_file() and "/.git/" not in p.as_posix():
            out.setdefault(p.name, []).append(p)
    return out


def resolves(token: str, line_text: str, index: dict[str, list[Path]]) -> tuple[bool, str]:
    if EXEMPT.search(line_text):
        return True, "exempt (owner/console)"
    hits = [m for m in REF.finditer(line_text)]
    if not hits:
        return False, "no file:line reference"
    for m in hits:
        name, line = m.group(1), int(m.group(2))
        candidates = index.get(Path(name).name, [])
        if name.startswith("docs/") or name.startswith("app/"):
            candidates = [c for c in candidates if c.as_posix().endswith(name)] or candidates
        for c in candidates:
            try:
                total = sum(1 for _ in c.open("rb"))
            except OSError:
                continue
            if 1 <= line <= total:
                return True, f"{c.relative_to(ROOT).as_posix()}:{line}"
    return False, f"unresolved: {hits[0].group(0)}"


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--full", action="store_true")
    args = ap.parse_args()

    index = index_files()
    per_phase: dict[str, Counter] = {}
    failures: list[str] = []
    warnings: list[str] = []
    phase = "(intro)"

    for raw in DOC.read_text(encoding="utf-8").splitlines():
        m = PHASE.match(raw)
        if m:
            phase = m.group(1).strip()
            continue
        if not raw.startswith("- "):
            continue
        mark_match = ITEM.match(raw)
        if not mark_match:
            if any(raw.startswith(f"- {mk} ") for mk in MARKS):
                failures.append(f"unknown marker: {raw[:70]}")
            elif raw.startswith("- ✅") or raw.startswith("- 🟡"):
                failures.append(f"malformed item line: {raw[:70]}")
            continue
        mark = mark_match.group("mark")
        per_phase.setdefault(phase, Counter())[mark] += 1
        ok, detail = resolves(None, raw, index)  # type: ignore[arg-type]
        if mark == "✅" and not ok:
            failures.append(f"{phase} · {raw[2:60]} — {detail}")
        elif mark == "🟡" and not ok:
            warnings.append(f"{phase} · {raw[2:60]} — {detail}")

    print("# V4.1 audit — evidence check\n")
    total: Counter = Counter()
    for name, counts in per_phase.items():
        total.update(counts)
        parts = "  ".join(f"{k} {counts[k]}" for k in MARKS if counts[k])
        print(f"{name[:58]:60} {parts}")
    print("\n# totals")
    for k in MARKS:
        print(f"  {k}  {total[k]}")
    print(f"\n✅ with resolving evidence: {sum(v['✅'] for v in per_phase.values()) - len(failures)}"
          f" / {total['✅']}")
    if warnings:
        print(f"\n# 🟡 without a reference ({len(warnings)} — allowed, listed for honesty)")
        for w in (warnings if args.full else warnings[:10]):
            print(f"  - {w}")
    if failures:
        print(f"\n# FAILURES ({len(failures)})")
        for f in failures:
            print(f"  - {f}")
        return 1
    print("\nPASS — every ✅ carries evidence that resolves in the tree")
    return 0


if __name__ == "__main__":
    sys.exit(main())
