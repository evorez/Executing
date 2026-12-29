#!/usr/bin/env python3
"""Emit a compact copy of the roadmap checklist: checkboxes only, no evidence.

`docs/ROADMAP-CHECKLIST.md` is the working file, where every tick carries the `path:line` that proves
it. That detail is right for the repo and wrong for reading on a phone, so this writes a second view
from it — same items, same ticks, same order, evidence stripped after the middle dot.

Usage:
    python3 scripts/roadmap_list.py            # write docs/ROADMAP-LIST.md
    python3 scripts/roadmap_list.py --check    # exit 1 when the compact copy is out of date
"""
from __future__ import annotations

import argparse
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[1]
SRC = ROOT / "docs" / "ROADMAP-CHECKLIST.md"
OUT = ROOT / "docs" / "ROADMAP-LIST.md"

SKIP_SECTIONS = ("Priority order", "Owner decisions", "Where the work")


def strip_evidence(text: str) -> str:
    text = text.split(" · ")[0]
    text = text.split(" — not done")[0]
    return re.sub(r"\s+", " ", text).strip()


def render() -> str:
    out: list[str] = [
        "# Executing — roadmap list",
        "",
        "Compact view of `docs/ROADMAP-CHECKLIST.md`: the same items in the same order, without the "
        "evidence paragraphs. Take the proof from the checklist, this is the reading copy.",
        "",
        "`[x]` done · `[ ]` open · `❌` cancelled by the owner · `💎` proposed Premium",
        "",
    ]
    in_phase = False
    subs: list[str] = []
    lines = SRC.read_text().splitlines()
    for i, raw in enumerate(lines):
        if raw.startswith("## "):
            title = raw[3:].strip()
            if any(title.startswith(s) for s in SKIP_SECTIONS):
                in_phase = False
                continue
            name, _, counts = title.partition("  ·  ")
            name = re.sub(r"\(Priority[^)]*\)", "", name).strip()
            name = name.replace(" · **DEFERRED — owner rule: after the UI phase**", " (deferred — after the UI)")
            name = name.replace("🆕 Since V4 (this session — not in the roadmap above)", "🆕 This session (not in the owner's roadmap)")
            out.append("")
            out.append(re.sub(r"\s{2,}", " ", f"## {name}"))
            if counts.strip():
                out.append(f"*{counts.strip()}*")
            out.append("")
            in_phase = True
            subs = []
            continue
        if not in_phase:
            continue
        if raw.startswith("### "):
            out.append(f"**{raw[4:].strip()}**")
            continue
        m = re.match(r"^- (\[[ x]\]|❌) (.*)$", raw)
        if m:
            mark = "❌" if m.group(1) == "❌" else ("[x]" if m.group(1) == "[x]" else "[ ]")
            body = strip_evidence(m.group(2))
            wrapped = i + 1 < len(lines) and lines[i + 1].startswith("      ")
            if wrapped and not body.endswith((".", ")", "`", "!", "?")):
                body += " …"
            if mark == "❌":
                out.append(f"- ❌ {body}")
            else:
                out.append(f"- {mark} {body}")
            continue
        if raw.strip() and not raw.startswith("      "):
            # a bare line inside a section is a sub-heading the checklist writes without "###"
            if re.match(r"^[A-Z][^·]{2,60}$", raw.strip()) and not raw.startswith("- "):
                out.append(f"**{raw.strip()}**")
    text = "\n".join(out)
    text = re.sub(r"\n{3,}", "\n\n", text)
    return text.rstrip() + "\n"


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true")
    args = ap.parse_args()
    text = render()
    if args.check:
        current = OUT.read_text() if OUT.exists() else ""
        if current != text:
            print("docs/ROADMAP-LIST.md is out of date — run scripts/roadmap_list.py")
            return 1
        print("docs/ROADMAP-LIST.md is current")
        return 0
    OUT.write_text(text)
    items = len(re.findall(r"^- ", text, re.M))
    print(f"wrote {OUT.relative_to(ROOT)} · {items} items · {text.count(chr(10))} lines")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
