#!/usr/bin/env python3
"""Move ViewModel member functions into extension files in the *same* package.

`ExecutingViewModel` is 4,388 lines with 208 member functions. The obvious split
- delegate objects, or extension files in a sub-package - needs an import at every
call site; the last attempt at this in the repo needed a follow-up commit touching
32 files to fix exactly that, which only CI caught.

Putting the extensions in the ViewModel's own package removes that failure mode:
same package means no import anywhere, and an extension on the same class is
callable from the remaining members as if it had never moved.

What it does: every `private` declaration inside the class body becomes
`internal` first (an extension cannot see `private`), then the chosen functions
become `internal fun ExecutingViewModel.name(...)` in new files.

Usage:
    python3 scripts/split_viewmodel.py app/src/main/java/.../ExecutingViewModel.kt --max-lines 600 [--apply]
"""
from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path


def _strip(line: str, in_block: list[bool]) -> str:
    """Remove comments and string literals from one line, keeping brace counts honest."""
    out, i = [], 0
    while i < len(line):
        if in_block[0]:
            j = line.find("*/", i)
            if j < 0:
                return "".join(out)
            in_block[0] = False
            i = j + 2
            continue
        if line.startswith("//", i):
            break
        if line.startswith("/*", i):
            in_block[0] = True
            i += 2
            continue
        c = line[i]
        if c == '"':
            if line.startswith('"""', i):
                j = line.find('"""', i + 3)
                if j < 0:
                    return "".join(out)
                i = j + 3
                continue
            i += 1
            while i < len(line) and line[i] != '"':
                i += 2 if line[i] == "\\" else 1
            i += 1
            continue
        if c == "'":
            i += 1
            while i < len(line) and line[i] != "'":
                i += 2 if line[i] == "\\" else 1
            i += 1
            continue
        out.append(c)
        i += 1
    return "".join(out)


def depths(text: str) -> list[int]:
    """Brace depth at the start of every line."""
    out, depth, in_block = [], 0, [False]
    for line in text.splitlines():
        out.append(depth)
        code = _strip(line, in_block)
        depth += code.count("{") - code.count("}")
    out.append(depth)
    return out


FUN = re.compile(r"^(\s*)(private |internal |public )?(inline )?(suspend )?fun\s+(<[^>]+>\s+)?`?(\w+)`?")


def members(lines: list[str], dep: list[int]) -> tuple[int, int, list[tuple[int, int, str, bool]]]:
    """(class_start, class_end, [(start, end, name, is_override)]) for depth-1 functions."""
    start = next(i for i, l in enumerate(lines) if re.match(r"^class ExecutingViewModel\b", l))
    body = next(i for i in range(start, len(lines)) if "{" in lines[i])
    level = dep[body] + 1
    end = next((i for i in range(body + 1, len(lines)) if dep[i] < level), len(lines) - 1)
    decls = []
    i = body + 1
    while i <= end:
        if dep[i] == level and FUN.match(lines[i]):
            # the body opens where depth first rises above the member level; a signature may
            # span several lines, and an expression body (`= …`) opens nothing at all
            k, opened = i, False
            while k < end:
                if dep[k + 1] == level + 1:
                    opened = True
                    break
                if k > i and FUN.match(lines[k]) and dep[k] == level:
                    break
                k += 1
            if opened:
                m = k
                while m + 1 <= end and dep[m + 1] != level:
                    m += 1
                j = m
            else:
                j = k - 1 if k > i else i
            is_override = "override" in lines[i].split("fun")[0]
            # annotations above a member belong to it; leaving them behind orphans them inside
            # the class, which reads as "Expecting a top level declaration" at the closing brace
            s0 = i
            while s0 > body + 1 and lines[s0 - 1].strip().startswith("@"):
                s0 -= 1
            multline = [k for k in range(s0, i) if lines[k].rstrip().endswith("(")]
            if multline:
                print(f"REFUSING: multi-line annotation above {FUN.match(lines[i]).group(6)}")
                return 1, 1, []
            decls.append((s0, j, FUN.match(lines[i]).group(6), is_override))
            i = j + 1
        else:
            i += 1
    return body, end, decls


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("file", type=Path)
    ap.add_argument("--max-lines", type=int, default=600)
    ap.add_argument("--groups", type=int, default=4)
    ap.add_argument("--apply", action="store_true")
    args = ap.parse_args()

    text = args.file.read_text()
    lines = text.splitlines(keepends=True)
    dep = depths(text)
    body, end, decls = members(lines, dep)
    movable = [d for d in decls if not d[3]]
    print(f"{args.file.name}: {len(lines)} lines, class body {body + 1}-{end + 1}, "
          f"{len(decls)} functions ({len(movable)} movable)")

    # keep the first few (constructor-adjacent API) in place; move the rest in order
    chunk = max(1, len(movable) // args.groups)
    buckets = [movable[i : i + chunk] for i in range(0, len(movable), chunk)]
    moved = {d[2] for b in buckets for d in b}
    print(f"moving {len(moved)} functions in {len(buckets)} files")

    # Only package + imports belong in a part: anything declared before the class body
    # stays in the class file, and copying it into six parts would redeclare it six times.
    prelude = lines[:body]
    header = "".join(l for l in prelude if l.startswith(("package ", "import "))) + "\n"

    def balanced(chunk: str) -> bool:
        t = re.sub(r'"""(?:.|\n)*?"""', '""', chunk)
        t = re.sub(r'"(?:\\.|[^"\\\n])*"', '""', t)
        t = re.sub(r"/\*(?:.|\n)*?\*/", "", t)
        t = re.sub(r"//[^\n]*", "", t)
        return t.count("{") == t.count("}") and t.count("(") == t.count(")")

    out_files = []
    for idx, bucket in enumerate(buckets, 1):
        pieces = []
        for s, e, name, _ in bucket:
            first = FUN.sub(lambda m: f"internal {'inline ' if m.group(3) else ''}{'suspend ' if m.group(4) else ''}fun {m.group(5) or ''}ExecutingViewModel.{m.group(6)}", lines[s], count=1)
            first = first.lstrip(" ")
            body_lines = [first] + [l[4:] if l.startswith("    ") else l for l in lines[s + 1 : e + 1]]
            pieces.extend(body_lines)
        body_text = "".join(pieces)
        if not balanced(header + body_text):
            print(f"REFUSING: part {idx} would not be balanced — span detection is wrong")
            return 1
        out = args.file.with_name(f"ExecutingViewModelActions{idx}.kt")
        out_files.append((out, len(pieces)))
        if args.apply:
            out.write_text(
                header.rstrip("\n") + "\n\n"
                "// Moved out of ExecutingViewModel by scripts/split_viewmodel.py: same package, so every\n"
                "// call site keeps resolving without an import.\n\n" + "".join(pieces).rstrip("\n") + "\n"
            )

    keep = [l for i, l in enumerate(lines) if not any(s <= i <= e for s, e, _, _ in decls if _ is False and False)]
    drop = set()
    for s, e, name, _ in movable:
        drop.update(range(s, e + 1))
    kept = [l for i, l in enumerate(lines) if i not in drop]
    # private -> internal so extensions can reach what they need
    kept = [re.sub(r"^(\s*)private (val|var|fun|class|object|data class|sealed)", r"\1internal \2", l) for l in kept]
    # collapsing the removed bodies leaves runs of blank lines behind
    tidy, blanks = [], 0
    for l in kept:
        if l.strip() == "":
            blanks += 1
            if blanks > 1:
                continue
        else:
            blanks = 0
        tidy.append(l)
    kept = tidy
    if args.apply:
        args.file.write_text("".join(kept))

    for out, n in out_files:
        print(f"   {out.name:34s} {n:5d} lines")
    if not args.apply:
        print("(dry run)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
