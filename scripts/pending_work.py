#!/usr/bin/env python3
"""Print the *pending* half of docs/ROADMAP-V4.1-AUDIT.md — and nothing else.

`ROADMAP-V4.1-AUDIT.md` is the full record; this script answers the owner's question
"what is still open, by phase?" without making anyone read 380 rows. Done work (✅) and
eliminated features (❌) are dropped; everything that still owes something is kept,
grouped by phase and by the kind of work it needs:

    impl   code has to be written or changed
    test   code exists, proof is missing (device, emulator, CI run)
    owner  only the owner can decide or do it (accounts, store, process)

Run:  python3 scripts/pending_work.py            # to stdout
      python3 scripts/pending_work.py --write    # regenerate docs/PENDING-WORK.md
"""

from __future__ import annotations

import argparse
import dataclasses
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parent.parent
ROADMAP = ROOT / "docs" / "ROADMAP-V4.1-AUDIT.md"
OUT = ROOT / "docs" / "PENDING-WORK.md"
TEXT_OUT = ROOT / "docs" / "PENDING-WORK.txt"

ROW = re.compile(r"^- (✅|🟡|🔧|⬜|💎|❌) (.+)$")
PHASE = re.compile(r"^## \S+ (P\d+.*)$")

OWNER_WORDS = (
    "owner", "play console", "play store", "console", "store listing", "device",
    "phone", "emulator", "legal", "privacy policy", "signed release", "signing",
    "admob", "license tester", "hardware",
)
IMPL_WORDS = (
    "missing", "not implemented", "nothing in the tree", "absent", "no test file",
    "needs to be written", "todo", "unimplemented", "no ad sdk", "no destructive path",
)


@dataclasses.dataclass
class Item:
    mark: str
    phase: str
    text: str

    @property
    def kind(self) -> str:
        low = self.text.lower()
        if self.mark == "⬜":
            return "impl"
        if any(w in low for w in OWNER_WORDS):
            return "owner"
        if any(w in low for w in IMPL_WORDS):
            return "impl"
        return "test"


def parse() -> list[Item]:
    items: list[Item] = []
    phase = "P0"
    for line in ROADMAP.read_text(encoding="utf-8").splitlines():
        m = PHASE.match(line.strip())
        if m:
            phase = m.group(1).split("—")[0].strip()
            continue
        if line.startswith("### "):
            continue
        m = ROW.match(line.strip())
        if not m:
            continue
        mark, text = m.groups()
        if mark in ("✅", "❌"):
            continue
        items.append(Item(mark=mark, phase=phase, text=text.strip()))
    return items


MARKS = {"🟡": "[wip]", "⬜": "[todo]", "💎": "[premium]", "🔧": "[bug]", "✅": "[done]"}
SECTION = re.compile(r"^_(impl|test|owner) \((\d+)\)_$")


def render_text(markdown: str) -> str:
    """The same list as plain text: bracketed marks instead of emoji, no markdown emphasis.

    Some readers want a literal list to paste into a ticket or an email, so the export is
    generated here rather than hand-maintained — a hand copy would drift within a week.
    """
    out: list[str] = []
    for line in markdown.splitlines():
        if line.startswith("# "):
            title = line[2:]
            out.extend([title.upper(), "=" * len(title), ""])
            continue
        if line.startswith("## "):
            head = line[3:]
            out.extend(["", head.upper(), "-" * len(head), ""])
            continue
        section = SECTION.match(line)
        if section:
            out.append(f"{section.group(1)} ({section.group(2)})")
            continue
        for mark, plain in MARKS.items():
            line = line.replace(mark, plain)
        out.append(line.replace("**", "").replace("`", ""))
    return "\n".join(out).replace("\n\n\n", "\n\n").rstrip() + "\n"


def render(items: list[Item]) -> str:
    out: list[str] = []
    out.append("# Executing — Pending Work Only")
    out.append("")
    out.append("Generated from `docs/ROADMAP-V4.1-AUDIT.md` by `scripts/pending_work.py`.")
    out.append("Regenerate after every batch: `python3 scripts/pending_work.py --write`.")
    out.append("")
    total = len(items)
    by_kind = {k: sum(1 for i in items if i.kind == k) for k in ("impl", "test", "owner")}
    by_mark = {m: sum(1 for i in items if i.mark == m) for m in ("🟡", "🔧", "⬜", "💎")}
    out.append(
        f"**{total} open items** — impl {by_kind['impl']} · test {by_kind['test']} · "
        f"owner {by_kind['owner']}  |  🟡 {by_mark['🟡']} · 🔧 {by_mark['🔧']} · "
        f"⬜ {by_mark['⬜']} · 💎 {by_mark['💎']}"
    )
    out.append("")
    phases: dict[str, list[Item]] = {}
    for item in items:
        phases.setdefault(item.phase, []).append(item)
    for phase in sorted(phases, key=lambda p: int(re.sub(r"\D", "", p) or 0)):
        rows = phases[phase]
        out.append(f"## {phase} — {len(rows)} open")
        out.append("")
        for kind in ("impl", "test", "owner"):
            group = [r for r in rows if r.kind == kind]
            if not group:
                continue
            out.append(f"_{kind} ({len(group)})_")
            out.append("")
            for r in group:
                out.append(f"- {r.mark} {r.text}")
            out.append("")
    return "\n".join(out).rstrip() + "\n"


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--write", action="store_true", help="regenerate docs/PENDING-WORK.md")
    args = ap.parse_args()
    text = render(parse())
    if args.write:
        OUT.write_text(text, encoding="utf-8")
        plain = render_text(text)
        TEXT_OUT.write_text(plain, encoding="utf-8")
        print(f"wrote {OUT.relative_to(ROOT)} ({len(text.splitlines())} lines)")
        print(f"wrote {TEXT_OUT.relative_to(ROOT)} ({len(plain.splitlines())} lines)")
    else:
        print(text)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
