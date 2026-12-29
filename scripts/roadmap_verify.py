#!/usr/bin/env python3
"""Check that every ticked roadmap item still points at code that exists.

A tick in the roadmap is a claim: "this is done, here is the proof". The proof is a path, usually
with a line number, written after the middle dot. Files get renamed, deleted and split — so the claim
rot without anybody noticing. This script walks every ticked item, resolves each code reference
against the working tree, and reports the ones that no longer resolve.

Statuses per item:
    ok        at least one reference resolved, every reference resolved
    stale     a referenced file is gone, or the line is past the end of the file
    no-ref    ticked but the evidence carries no file reference at all

Usage:
    python3 scripts/roadmap_verify.py                 # summary + problems
    python3 scripts/roadmap_verify.py --list ok       # per-item detail
    python3 scripts/roadmap_verify.py --strict        # exit 1 when anything is stale
"""
from __future__ import annotations

import argparse
import collections
import pathlib
import re
import subprocess

ROOT = pathlib.Path(__file__).resolve().parents[1]
CHECK = ROOT / "docs" / "ROADMAP-CHECKLIST.md"
FALLBACK = ROOT / "docs" / "ROADMAP-CHECKLIST.md"

EXT = r"kts|kt|java|xml|json|yaml|yml|gradle|toml|pro|md|py"
REF = re.compile(r"([A-Za-z0-9_./-]+\.(?:" + EXT + r"))(?::(\d+)(?:-(\d+))?)?")

SKIP_DIRS = {"node_modules", ".git", "build", ".gradle", "__pycache__"}


def tracked_files() -> dict[str, list[str]]:
    """basename -> paths, from git, so a bare `Foo.kt` can still be resolved."""
    try:
        out = subprocess.run(["git", "ls-files"], cwd=ROOT, capture_output=True, text=True, check=True).stdout
    except (subprocess.CalledProcessError, FileNotFoundError):
        out = "\n".join(str(p.relative_to(ROOT)) for p in ROOT.rglob("*") if p.is_file())
    index: dict[str, list[str]] = collections.defaultdict(list)
    for line in out.splitlines():
        path = line.strip()
        if not path or any(part in SKIP_DIRS for part in path.split("/")):
            continue
        index[path.rsplit("/", 1)[-1]].append(path)
    return index


def resolve(ref: str, line: str, index: dict[str, list[str]]) -> tuple[bool, str]:
    candidates: list[str] = []
    if (ROOT / ref).is_file():
        candidates.append(ref)
    candidates.extend(index.get(ref.rsplit("/", 1)[-1], []))
    if not candidates:
        return False, "file not found"
    for path in candidates:
        full = ROOT / path
        if line:
            try:
                total = sum(1 for _ in full.open(encoding="utf-8", errors="ignore"))
            except OSError:
                continue
            if int(line) > total:
                continue
        return True, path
    return False, f"line {line} past end of {candidates[0]}"


def items(path: pathlib.Path) -> list[dict]:
    out: list[dict] = []
    section = ""
    lines = path.read_text().splitlines()
    i = 0
    while i < len(lines):
        raw = lines[i]
        if raw.startswith("## "):
            section = raw[3:].strip()
            i += 1
            continue
        m = re.match(r"^- \[([ x])\] (.*)$", raw)
        if not m:
            i += 1
            continue
        text, ev = m.group(2), []
        j = i + 1
        while j < len(lines) and lines[j].startswith("      "):
            ev.append(lines[j].strip())
            j += 1
        out.append({"done": m.group(1) == "x", "section": section, "text": text, "evidence": " ".join(ev)})
        i = j
    return out


def check(entry: dict, index: dict[str, list[str]]) -> dict:
    refs = REF.findall(entry["text"] + " " + entry["evidence"])
    problems: list[str] = []
    good = 0
    for name, start, _end in refs:
        if len(name) < 4 or name.startswith(("http", "www")):
            continue
        if "*" in name or name.startswith(("_", ".claude")):
            continue  # a glob or a skill file proves nothing about the app
        ok, detail = resolve(name, start, index)
        if ok:
            good += 1
        else:
            problems.append(f"{name}{':' + start if start else ''} — {detail}")
    if not refs:
        status = "no-ref"
    elif problems:
        status = "stale"
    elif good:
        status = "ok"
    else:
        status = "no-ref"
    return {"status": status, "problems": problems, "refs": len(refs), "good": good}


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--list", choices=["ok", "stale", "no-ref"], help="print every item with this status")
    ap.add_argument("--strict", action="store_true", help="exit 1 when an item is stale")
    args = ap.parse_args()

    path = CHECK if CHECK.exists() else FALLBACK
    if not path.exists():
        print("no checklist found")
        return 2

    index = tracked_files()
    entries = items(path)
    done = [e for e in entries if e["done"]]
    results = [(e, check(e, index)) for e in done]

    tally = collections.Counter(r["status"] for _, r in results)
    print(f"file            : {path.relative_to(ROOT)}")
    print(f"ticked items    : {len(done)} of {len(entries)}")
    print(f"  ok            : {tally['ok']}")
    print(f"  stale         : {tally['stale']}")
    print(f"  no-ref        : {tally['no-ref']}")

    print("\nper section (ok / stale / no-ref):")
    per: dict[str, collections.Counter] = collections.defaultdict(collections.Counter)
    for e, r in results:
        per[e["section"]][r["status"]] += 1
    for section, counter in per.items():
        print(f"  {counter['ok']:>3} / {counter['stale']:>2} / {counter['no-ref']:>2}   {section[:70]}")

    if tally["stale"]:
        print("\nstale ticks — the evidence no longer resolves:")
        for e, r in results:
            if r["status"] == "stale":
                print(f"  [{e['section'][:28]}] {e['text'][:80]}")
                for p in r["problems"]:
                    print(f"      {p}")

    if tally["no-ref"]:
        print("\nticked with no file reference at all:")
        for e, r in results:
            if r["status"] == "no-ref":
                print(f"  [{e['section'][:28]}] {e['text'][:80]}")

    if args.list:
        for e, r in results:
            if r["status"] == args.list:
                print(f"\n{e['section']} :: {e['text']}\n  {e['evidence'][:200]}")

    if args.strict and tally["stale"]:
        print("\nFAIL — a tick points at code that is not there")
        return 1
    print("\nPASS — every tick with a reference resolves" if not tally["stale"] else "\nFAIL")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
