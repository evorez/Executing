#!/usr/bin/env python3
"""Rebuild docs/ROADMAP-CHECKLIST.md from the owner's verbatim roadmap.

Why this exists: the owner replaces the roadmap whenever they re-audit it. Hand-editing a 640-item
checklist is how wording drifts and items vanish — that already happened twice, and both times it
was me. So the checklist is generated, not edited:

    owner copy        ==parse==>  ordered blocks per phase (sub-heading / item / prose note)
    old checklist     ==parse==>  (phase, item) -> state + evidence lines already proven here

    state = our repo evidence if the item was ticked before, else the V4 mark decides the rest
    text  = the owner's words, byte for byte; evidence can only be appended after "·"

Rules that keep it honest:
  * never reword the owner's item text — evidence goes after the "·", nothing else changes
  * a 🟡 item stays open unless the repo has a `path:line` for it — "visible" is not "working"
  * ❌ stays ❌ even if the previous checklist had it ticked (owner decision beats our tick)
  * evidence that existed before is carried over verbatim, including its continuation lines
  * items that only exist in the old checklist are reported, never silently kept — except the short
    KEEP list below, which is owner rules added between V4 revisions and must not be lost

Usage:
    python3 scripts/roadmap_build.py            # dry run: counts, carry-over, state changes
    python3 scripts/roadmap_build.py --write    # regenerate the checklist
"""
from __future__ import annotations

import argparse
import collections
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[1]
OWNER = ROOT / "docs" / "roadmap-v4-owner.md"
CHECK = ROOT / "docs" / "ROADMAP-CHECKLIST.md"

MARKS = re.compile("[\U0001F300-\U0001FAFF\u2190-\u21FF\u2600-\u27BF\uFE0F]")
LEAD_MARK = re.compile(r"^(✅|🟡|🔧|⬜|💎|❌)\s*")
CHECKBOX = re.compile(r"^\[[ xX]\]\s*")
ITEM = re.compile(r"^-\s+(.*\S)\s*$")
PHASE = re.compile(r"^(✅|🔴|🟠|🎨|📱|🎯|🧠|🎭|📖|📊|📚|👤|❌)\s*(PHASE 0|P\d+|Eliminated Features)")
SUBHEAD = re.compile(r"^(\d+\.\d+\s+—\s+.+)$")
EDITION = re.compile(r"^(Classic|Vertex|Neon|Lumina|Mochi|Aura|Remaining)$")

# Section titles are the owner's own words, without the priority numbering: the owner asked for the
# list by area, not "P1/P2/P3". The emoji stays as the only ordering hint.
SECTION_NAMES = {
    "P1": "Data Safety & Stability",
    "P2": "Free & Premium Separation",
    "P3": "UI/UX Overhaul",
    "P4": "Widgets",
    "P5": "Focus System",
    "P6": "Smart Productivity",
    "P7": "Personalization",
    "P8": "Journal & Routines",
    "P9": "Insights",
    "P10": "Learning & Programs",
    "P11": "Profile & Onboarding",
    "PHASE0": "Foundation",
    "ELIM": "Eliminated",
}

# Emitted in this order. Everything else the owner writes stays in its own section order.
PRIORITY_ORDER = ["P1", "P3", "P4", "P5", "P6", "P7", "P8", "P9", "P10", "P11", "PHASE0", "P2", "ELIM"]

# Owner rules that arrived between V4 revisions. They are not in the latest paste, so they are
# re-emitted at the end of their phase and labelled, instead of disappearing with the paste.
KEEP: dict[str, list[str]] = {
    "P1": [
        "account mandatory",
        "sign-out = full lockdown",
        "sign-out lockdown verification (added by me)",
        "password freedom",
        "room `migrationtesthelper` suite (added to the checklist)",
    ]
}


def key(text: str) -> str:
    t = MARKS.sub("", text)
    t = re.sub(r"[*`_✓ⓘ]", "", t)
    t = re.sub(r"\s+", " ", t).strip().lower()
    return t


def phase_id(title: str) -> str:
    if "PHASE 0" in title:
        return "PHASE0"
    if "Eliminated" in title:
        return "ELIM"
    m = re.search(r"\bP(\d+)\b", title)
    return f"P{m.group(1)}" if m else "?"


def parse_owner() -> list[dict]:
    phases: list[dict] = []
    current: dict | None = None
    sub = ""
    for raw in OWNER.read_text().splitlines():
        line = raw.rstrip()
        stripped = line.strip()
        pm = PHASE.match(stripped)
        if pm:
            current = {"id": phase_id(pm.group(2)), "title": stripped, "priority": "", "blocks": []}
            phases.append(current)
            sub = ""
            continue
        if current is None or not stripped:
            continue
        if set(stripped) == {"-"} or set(stripped) == {"="}:
            continue
        if stripped.startswith("Priority —"):
            current["priority"] = stripped
            continue
        sm = SUBHEAD.match(stripped)
        if sm:
            sub = sm.group(1)
            current["blocks"].append({"t": "sub", "text": stripped})
            continue
        if EDITION.match(stripped):
            sub = stripped
            current["blocks"].append({"t": "edition", "text": stripped})
            continue
        im = ITEM.match(line)
        if im:
            text = im.group(1)
            mark = ""
            lm = LEAD_MARK.match(text)
            if lm:
                mark = lm.group(1)
                text = text[lm.end():]
            text = CHECKBOX.sub("", text).strip()
            current["blocks"].append({"t": "item", "sub": sub, "text": text, "mark": mark})
            continue
        # prose the owner wrote between items — quoted, never dropped
        current["blocks"].append({"t": "note", "text": stripped})
    return phases


def parse_previous() -> dict[tuple[str, str], dict]:
    out: dict[tuple[str, str], dict] = {}
    if not CHECK.exists():
        return out
    phase = "?"
    reverse = {name.lower(): pid for pid, name in SECTION_NAMES.items()}
    lines = CHECK.read_text().splitlines()
    i = 0
    while i < len(lines):
        raw = lines[i]
        if raw.startswith("## "):
            phase = phase_id(raw)
            if phase == "?":  # section names carry no numbers any more
                for name, pid in reverse.items():
                    if name in raw.lower():
                        phase = pid
                        break
            i += 1
            continue
        m = re.match(r"^- (\[[ x]\]|❌)\s+(.*)$", raw)
        if not m:
            i += 1
            continue
        state = "done" if m.group(1) == "[x]" else ("gone" if m.group(1) == "❌" else "open")
        body = m.group(2)
        cont: list[str] = []
        j = i + 1
        while j < len(lines) and (lines[j].startswith("      ") or lines[j].startswith("    ")):
            if "owner rule — kept from the previous checklist" not in lines[j]:
                cont.append(lines[j].rstrip())
            j += 1
        body = body.replace(" (owner rule — not in this paste)", "")
        if " · " in body:
            name, inline = body.split(" · ", 1)
            inline = "· " + inline
        elif state != "done" and " — " in body:
            name, inline = body.split(" — ", 1)
            inline = "— " + inline
        else:
            name, inline = body, ""
        out[(phase, key(name))] = {"state": state, "inline": inline.rstrip(), "cont": cont, "name": name.strip()}
        i = j
    return out


def evidence_lines(prev: dict | None, mark: str, state: str) -> list[str]:
    """First line goes after the item text, the rest keeps its own indentation."""
    if not prev:
        return []
    inline, cont = prev["inline"], list(prev["cont"])
    if not re.sub(r"[·\s💎]", "", inline):
        inline = ""
    if state == "done":
        pass
    elif mark == "🟡" and not any(k in inline for k in ("built, unverified", "not built", "only 11 widget", "not done")):
        inline = (inline + " · built, unverified (V4 🟡)").strip(" ·") if inline else "· built, unverified (V4 🟡)"
    elif mark == "🔧" and "needs improvement" not in inline:
        inline = (inline + " · needs improvement (V4 🔧)").strip(" ·") if inline else "· needs improvement (V4 🔧)"
    return ([inline] if inline else []) + cont


def build() -> tuple[list[dict], str, dict, dict]:
    phases = parse_owner()
    previous = parse_previous()
    stats = collections.Counter()
    changes: list[str] = []
    used: set[tuple[str, str]] = set()

    for ph in phases:
        pid = ph["id"]
        emitted: list[str] = []
        prev_sub = None
        for block in ph["blocks"]:
            if block["t"] == "sub":
                emitted.append("")
                emitted.append(re.sub(r"^\d+\.\d+\s*—\s*", "", block["text"]))
                continue
            if block["t"] == "edition":
                emitted.append("")
                emitted.append("### " + block["text"])
                continue
            if block["t"] == "note":
                emitted.append("")
                emitted.append("> " + block["text"])
                continue

            text, mark = block["text"], block["mark"]
            lookup = key(text)
            prev = previous.get((pid, lookup))
            if prev is None and " — " in text:
                lookup = key(text.split(" — ")[0])
                prev = previous.get((pid, lookup))
                if prev and prev["inline"].startswith("—") and prev["inline"][1:].strip() in text:
                    prev = dict(prev, inline="")
            if prev:
                used.add((pid, lookup))

            if mark == "❌" or (prev and prev["state"] == "gone"):
                state, bullet = "gone", "❌"
                ev = evidence_lines(prev, mark, "gone") if prev and prev["state"] == "gone" else []
            elif prev and prev["state"] == "done":
                state, bullet = "done", "[x]"
                ev = evidence_lines(prev, mark, "done")
                stats["repo-tick-carried"] += 1
            else:
                state, bullet = "open", "[ ]"
                ev = evidence_lines(prev, mark, "open")
                if mark == "✅":
                    stats["v4-done-no-repo-evidence"] += 1
                    changes.append(f"{pid}: V4 ✅ but open here — {text}")
                elif mark == "🟡":
                    stats["v4-partial-unverified"] += 1
                elif mark == "🔧":
                    stats["v4-needs-improvement"] += 1
                if prev and prev["state"] == "done":
                    changes.append(f"{pid}: was ticked, now open — {text}")

            stats[f"{pid}:{state}"] += 1
            line = f"- {bullet} {text}"
            if ev:
                line += " " + ev[0]
            emitted.append(line)
            emitted.extend(ev[1:])

        # KEEP list: owner rules missing from this paste, labelled so nobody thinks V4 said them
        stats[f"{pid}:kept-extra"] = 0
        kept: list[str] = []
        for k in KEEP.get(pid, []):
            k = key(k)
            prev, hit = previous.get((pid, k)), (pid, k)
            if prev is None:  # the reason text may sit inside the old item's own name
                for (ppid, pkey), cand in previous.items():
                    if ppid == pid and pkey.startswith(k):
                        prev, hit = cand, (ppid, pkey)
                        break
            if not prev:
                print(f"  ! KEEP miss in {pid}: {k}")
                continue
            used.add(hit)
            state, bullet = ("done", "[x]") if prev["state"] == "done" else ("gone", "❌") if prev["state"] == "gone" else ("open", "[ ]")
            stats[f"{pid}:{state}"] += 1
            stats[f"{pid}:kept-extra"] += 1
            line = f"- {bullet} {prev['name']}"
            if prev["inline"]:
                line += " " + prev["inline"]
            kept.append(line)
            kept.extend(prev["cont"])

        if kept:
            # kept apart from the owner's own subsections: these are rules from between V4 revisions
            emitted += ["", "### Owner rules — still standing, dropped from the latest paste", ""] + kept
        ph["body"] = "\n".join(emitted)

    leftovers = [(k, v) for k, v in previous.items() if k not in used and k[0] != "?"]
    return phases, "", stats, {"changes": changes, "leftovers": leftovers}


def render(phases: list[dict], stats: collections.Counter) -> str:
    old = CHECK.read_text()
    preamble = old.split("## 🆕 Since V4")[0].rstrip()
    since = "## 🆕 Since V4" + old.split("## 🆕 Since V4", 1)[1].split("\n## ", 1)[0]
    since = since.rstrip()

    out = [preamble, "", since, ""]
    by_id = {p["id"]: p for p in phases}
    for pid in PRIORITY_ORDER:
        ph = by_id.get(pid)
        if not ph:
            continue
        done = stats[f"{pid}:done"]
        openc = stats[f"{pid}:open"]
        gone = stats[f"{pid}:gone"]
        counts = f"{done} done / {openc} open" + (f", {gone} cancelled" if gone else "")
        # "🔴 P1 — Data Safety & Stability" -> "🔴 Data Safety & Stability"
        emoji = ph["title"].split()[0] if ph["title"] else ""
        head = f'{emoji} {SECTION_NAMES.get(pid, ph["title"])}'.strip()
        if ph["priority"]:
            head += f' ({ph["priority"]})'
        if pid == "P2" and "DEFERRED" not in head:
            head += " · **DEFERRED — owner rule: after the UI phase**"
        out.append(f"## {head}  ·  {counts}")
        out.append("")
        out.append(ph["body"].strip("\n"))
        out.append("")
        out.append("---")
        out.append("")
    return "\n".join(out).rstrip() + "\n"


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--write", action="store_true")
    args = ap.parse_args()

    phases, _, stats, extra = build()
    total = {s: sum(v for k, v in stats.items() if k.endswith(":" + s)) for s in ("done", "open", "gone")}
    print(f"owner phases: {len(phases)}  items: {sum(1 for p in phases for b in p['blocks'] if b['t'] == 'item') + sum(stats[f'{p}:kept-extra'] for p in stats if p.endswith(':kept-extra'))}")
    print(f"  {total['done']} done / {total['open']} open / {total['gone']} cancelled")
    for ph in phases:
        pid = ph["id"]
        print(f"  {pid:<7} done {stats[f'{pid}:done']:>3}  open {stats[f'{pid}:open']:>3}  "
              f"gone {stats[f'{pid}:gone']:>2}  kept {stats[f'{pid}:kept-extra']}")
    print(f"repo ticks carried over: {stats['repo-tick-carried']}")
    print(f"V4 ✅ with no repo evidence (stay open): {stats['v4-done-no-repo-evidence']}  "
          f"🟡 {stats['v4-partial-unverified']}  🔧 {stats['v4-needs-improvement']}")
    if extra["changes"]:
        print("\nstate changes vs the previous checklist:")
        for c in extra["changes"]:
            print("  " + c)
    if extra["leftovers"]:
        print(f"\nold checklist entries with no owner counterpart: {len(extra['leftovers'])}")
        for (pid, _), v in sorted(extra["leftovers"]):
            print(f"  [{pid}] {v['name'][:72]} ({v['state']})")

    if not args.write:
        print("\ndry run — pass --write to regenerate the checklist")
        return 0

    CHECK.write_text(render(phases, stats))
    print(f"\nwrote {CHECK.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
