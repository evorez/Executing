#!/usr/bin/env python3
"""Render the master roadmap as a plain-text checkbox list.

`docs/ROADMAP-V4.1-AUDIT.md` is the source of truth, but it is written for an auditor: every row
carries a long `path:line` justification. This script strips the evidence and emits one line per
item so the whole plan can be read (and pasted) as a checklist.

    python3 scripts/roadmap_checkboxes.py           # print
    python3 scripts/roadmap_checkboxes.py --write   # rewrite docs/ROADMAP-CHECKLIST.md

Mapping: ✅ -> [x] · ⬜/🟡/🔧/💎 -> [ ] with a short reason · ❌ -> [-] (eliminated, not pending).
"""

from __future__ import annotations

import re
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "docs/ROADMAP-V4.1-AUDIT.md"
TARGET = ROOT / "docs/ROADMAP-CHECKLIST.md"

ROW = re.compile(r"^- (✅|🟡|🔧|⬜|💎|❌) (.+)$")

REASON = {
    "🟡": "wired, needs a device pass",
    "⬜": "not implemented",
    "💎": "premium-gated",
    "🔧": "known defect",
}

TITLE_LIMIT = 110


def short_title(raw: str, limit: int = TITLE_LIMIT) -> str:
    """Drop the evidence after the first em-dash and clamp the length at a word boundary."""
    title = raw.split(" — ", 1)[0].strip()
    title = title.replace("**", "")
    if len(title) > limit:
        title = title[:limit].rsplit(" ", 1)[0] + " …"
    return title


def render() -> str:
    lines = SOURCE.read_text().splitlines()
    body: list[str] = []
    counts: Counter[str] = Counter()

    for line in lines:
        if line.startswith("## ") or line.startswith("### "):
            body.append("")
            body.append(line.strip())
            continue

        match = ROW.match(line)
        if not match:
            continue

        mark, rest = match.group(1), match.group(2)
        counts[mark] += 1
        title = short_title(rest)

        if mark == "✅":
            body.append(f"- [x] {title}")
        elif mark == "❌":
            body.append(f"- [-] {title} _(eliminated)_")
        else:
            body.append(f"- [ ] {title} _({REASON[mark]})_")

    pending = counts["🟡"] + counts["🔧"] + counts["⬜"] + counts["💎"]
    header = [
        "# Executing — Roadmap Checklist (text form)",
        "",
        "Generated from `docs/ROADMAP-V4.1-AUDIT.md` by `scripts/roadmap_checkboxes.py`.",
        "Titles only — the evidence (`path:line`) lives in the master roadmap.",
        "",
        f"**{sum(counts.values())} items** — [x] done **{counts['✅']}** · [ ] pending **{pending}** "
        f"(🟡 {counts['🟡']} · 🔧 {counts['🔧']} · ⬜ {counts['⬜']} · 💎 {counts['💎']}) · "
        f"[-] eliminated **{counts['❌']}**",
        "",
        "P3 (UI/UX redesign) and P13 (monetization) are excluded from the current completion mandate; "
        "the OCR / timetable-scanning family is eliminated outright.",
        "",
        "---",
    ]
    return "\n".join(header + body).rstrip() + "\n"


def main() -> int:
    text = render()
    if "--write" in sys.argv:
        TARGET.write_text(text)
        print(f"wrote {TARGET.relative_to(ROOT)} ({text.count(chr(10))} lines)")
    else:
        print(text, end="")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
