#!/usr/bin/env python3
"""Print the roadmap in the owner's own document format, with the marks brought up to date.

The owner reads and stores a plain-text document: emoji marks, `P1 — Name` headings, numbered
subsections, prose lines kept where they wrote them. The checklist is the source of truth for state
(what is done, what is partial, what is cancelled), and `docs/roadmap-v4-owner.md` is the source of
truth for wording and order. This prints the two merged: same document, honest marks.

Mark mapping:
    [x]                              -> ✅  (code-backed tick)
    open, "built, unverified"        -> 🟡  (code exists, never run on a phone)
    open, "needs improvement"        -> 🔧
    open, "not built" / plain open   -> ⬜
    cancelled                        -> ❌
    proposed Premium                 -> the item keeps its 💎

Usage:
    python3 scripts/roadmap_text.py            # print the document
    python3 scripts/roadmap_text.py --part 1   # only one part (1..4) for pasting
"""
from __future__ import annotations

import argparse
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[1]
OWNER = ROOT / "docs" / "roadmap-v4-owner.md"
CHECK = ROOT / "docs" / "ROADMAP-CHECKLIST.md"

MARKS = re.compile("[\U0001F300-\U0001FAFF\u2190-\u21FF\u2600-\u27BF\uFE0F]")
LEAD = re.compile(r"^(✅|🟡|🔧|⬜|💎|❌)\s*")
CHECKBOX = re.compile(r"^\[[ xX]\]\s*")
PHASE = re.compile(r"^(✅|🔴|🟠|🎨|📱|🎯|🧠|🎭|📖|📊|📚|👤|❌)\s*(PHASE 0|P\d+|Eliminated Features)")

PARTS = {
    1: ("PHASE0", "P1", "P2"),
    2: ("P3",),
    3: ("P4", "P5", "P6", "P7"),
    4: ("P8", "P9", "P10", "P11", "ELIM"),
}


def key(text: str) -> str:
    t = MARKS.sub("", text)
    t = re.sub(r"[*`_✓ⓘ]", "", t)
    return re.sub(r"\s+", " ", t).strip().lower()


def phase_id(title: str) -> str:
    if "PHASE 0" in title:
        return "PHASE0"
    if "Eliminated" in title:
        return "ELIM"
    m = re.search(r"\bP(\d+)\b", title)
    return f"P{m.group(1)}" if m else "?"


SECTION_TO_PHASE = {
    "Foundation": "PHASE0",
    "Data Safety": "P1",
    "Free & Premium": "P2",
    "UI/UX": "P3",
    "Widgets": "P4",
    "Focus System": "P5",
    "Smart Productivity": "P6",
    "Personalization": "P7",
    "Journal & Routines": "P8",
    "Insights": "P9",
    "Learning & Programs": "P10",
    "Profile & Onboarding": "P11",
    "Eliminated": "ELIM",
}


def checklist_state() -> dict[tuple[str, str], str]:
    """(section, item) -> '✅' | '🟡' | '🔧' | '⬜' | '❌'. Section-scoped, because the same words
    ("Personal Trackers", "App Lock") appear both as a built feature and as a Free-plan entry."""
    out: dict[tuple[str, str], str] = {}
    pid = ""
    for raw in CHECK.read_text().splitlines():
        if raw.startswith("## "):
            for name, mapped in SECTION_TO_PHASE.items():
                if name in raw:
                    pid = mapped
                    break
            else:
                pid = ""
            continue
        m = re.match(r"^- (\[[ x]\]|❌)\s+(.*)$", raw)
        if not m:
            continue
        body = m.group(2)
        name = body.split(" · ")[0]
        slots = {(pid, key(name))}
        if " — " in name:  # a cancelled item keeps its reason after the dash; index both forms
            slots.add((pid, key(name.split(" — ")[0])))
        if m.group(1) == "[x]":
            mark = "✅"
        elif m.group(1) == "❌":
            mark = "❌"
        elif "built, unverified" in body:
            mark = "🟡"
        elif "needs improvement" in body:
            mark = "🔧"
        else:
            mark = "⬜"
        for slot in slots:
            out[slot] = mark
    return out


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--part", type=int, choices=sorted(PARTS))
    args = ap.parse_args()

    state = checklist_state()
    lines = OWNER.read_text().splitlines()
    keep_part_of: str | None = None
    out: list[str] = [
        "🪽 Executing — Master Roadmap V4",
        "",
        "By Evorez Labs",
        "",
        "Updated 24 December 2026 · Post-screen recording review",
        "",
        "- ✅ Completed / owner-confirmed",
        "- 🟡 Implemented or visible, verification pending",
        "- 🔧 Improvement required",
        "- ⬜ Pending",
        "- 💎 Proposed Premium",
        "- ❌ Eliminated",
        "",
        "Latest GitHub source audit abhi pending hai. Ye roadmap previous development reports, "
        "screenshots, recording aur tumhare decisions par based hai.",
        "",
    ]
    started = False
    for raw in lines:
        stripped = raw.strip()
        pm = PHASE.match(stripped)
        if pm:
            keep_part_of = phase_id(pm.group(2))
            started = True
        if not started:
            continue  # the owner copy's own file header, replaced by the block above
        if args.part:
            wanted = keep_part_of in PARTS[args.part] if keep_part_of else (args.part == 1)
            if not wanted:
                continue
        if not stripped:
            if out and out[-1] != "":
                out.append("")
            continue
        if stripped == "---":
            out.extend(["", "---", ""])
            continue
        im = re.match(r"^-\s+(.*\S)\s*$", raw)
        if not im:
            out.append(stripped)  # heading, "Priority — …", edition name, prose
            continue
        text = im.group(1)
        text = LEAD.sub("", text)
        text = CHECKBOX.sub("", text).strip()
        if text[:1] and MARKS.match(text[:1]) and not LEAD.match(text):  # a stray mark: 🟟
            text = text[1:].strip()
        premium = "💎" in text
        bare = text.replace("💎", "").strip()
        mark = state.get((keep_part_of or "", key(bare)))
        if premium and mark in (None, "⬜"):
            mark = "⬜"
        elif premium and mark in ("✅", "🟡", "🔧", "❌"):
            pass
        out.append(f"- {mark or '⬜'} {bare}" + (" 💎" if premium else ""))

    print("\n".join(out).strip())
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
