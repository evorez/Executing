#!/usr/bin/env python3
"""Prove the checklist still carries every item the owner actually wrote.

`docs/roadmap-v4-owner.md` is the verbatim owner copy. `docs/ROADMAP-CHECKLIST.md` is the working
version where items gain evidence after a `·`. Evidence is fine; a *renamed* or *dropped* item is not.

Checks:
  1. every owner item appears in the checklist by its leading wording (emoji and markdown stripped);
  2. the checklist's own additions are listed explicitly, so a stray invented item cannot hide;
  3. checkbox totals are printed so a phase header can be compared against its items.

Usage:
    python3 scripts/roadmap_audit.py
    python3 scripts/roadmap_audit.py --strict    # exit 1 if any owner item is missing
"""
from __future__ import annotations

import argparse
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[1]
OWNER = ROOT / "docs/roadmap-v4-owner.md"
CHECK = ROOT / "docs/ROADMAP-CHECKLIST.md"

# Owner rules that were added between V4 revisions. They are kept on purpose (see roadmap_build.py).
KNOWN_KEPT = (
    "account mandatory",
    "sign-out = full lockdown",
    "sign-out lockdown verification",
    "password freedom",
    "room migrationtesthelper suite",
)

MARKS = re.compile("[\U0001F300-\U0001FAFF\u2190-\u21FF\u2600-\u27BF\uFE0F\u2705\u26AA]")


def norm(text: str) -> str:
    text = MARKS.sub("", text)
    text = re.sub(r"[*`_✓✅🟡🔧⬜💎❌]", "", text)
    return re.sub(r"\s+", " ", text).strip().lower()


def owner_items() -> list[str]:
    items = []
    for line in OWNER.read_text().splitlines():
        m = re.match(r"^\s*-\s*(?:✅|🟡|🔧|⬜|💎|❌)?\s*(?:\[[ xX]\]\s*)?(.+?)\s*$", line)
        if m and len(norm(m.group(1))) >= 4:
            items.append(m.group(1))
    return items


def checklist_lines() -> list[str]:
    return [l for l in CHECK.read_text().splitlines() if re.match(r"^- \[[ x]\]|^- ❌", l)]


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--strict", action="store_true")
    args = ap.parse_args()

    owner = owner_items()
    checklist_text = norm(CHECK.read_text())

    missing = [t for t in owner if norm(t)[:55] not in checklist_text]

    owner_blob = " ".join(norm(t) for t in owner)
    extras = []
    since_v4 = False
    for line in CHECK.read_text().splitlines():
        if line.startswith("## "):
            since_v4 = "Since V4" in line
            continue
        if since_v4 or not re.match(r"^- \[[ x]\]|^- ❌", line):
            continue
        body = norm(re.sub(r"^- \[[ x]\] |^- ❌ ", "", line)).split("·")[0].split("—")[0].strip()
        if len(body) < 5:
            continue
        if body[:45] not in owner_blob:
            extras.append(line.strip()[:100])

    print(f"owner items           : {len(owner)}")
    print(f"checklist phase items : {len(checklist_lines())}")
    print(f"missing from checklist: {len(missing)}")
    for t in missing:
        print(f"  MISSING: {t}")
    kept = [e for e in extras if any(k in e.lower().replace("`", "") for k in KNOWN_KEPT)]
    unexpected = [e for e in extras if e not in kept]
    print(f"checklist-only items  : {len(extras)}  ({len(kept)} kept owner rules, {len(unexpected)} unexpected)")
    for e in kept:
        print(f"  KEPT:    {e}")
    for e in unexpected:
        print(f"  ADDED:   {e}")

    if args.strict and missing:
        print("\nFAIL — the checklist dropped or renamed an owner item")
        return 1
    if args.strict and unexpected:
        print("\nFAIL — the checklist contains items the owner never wrote")
        return 1
    print("\nPASS — every owner item is still present" if not missing else "\nFAIL")
    return 0 if not missing else (1 if args.strict else 0)


if __name__ == "__main__":
    raise SystemExit(main())
