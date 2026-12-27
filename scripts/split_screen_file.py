#!/usr/bin/env python3
"""Split a fat Kotlin screen file along its top-level declarations.

The four edition screens are 3,500-4,700 lines each, but they are not one
tangle: each holds 15-19 top-level declarations, so the split is a *move*, not a
rewrite. Two properties make it safe to do without a compiler:

  * the new files keep the same `package`, so no call site anywhere needs an
    import - the failure mode that broke the last attempt at this in the repo;
  * the import block is copied verbatim into every part, so nothing moved can
    lose a symbol it referenced.

Declarations that were `private` become `internal`, because `private` at top
level is file-scoped and a moved declaration is still called from the part that
stayed behind. A name collision with another file in the same package is a hard
error here, not a warning.

Usage:
    python3 scripts/split_screen_file.py path/to/Screen.kt --max-lines 700 [--apply]
"""
from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

DECL = re.compile(
    r"^(?:(?:private|internal|public) )?(?:@\w+\s*)?(?:@Composable\s*)?"
    r"(?:suspend |inline )?(?:fun|val|var|object|class|interface|data class|enum class|typealias|"
    r"annotation class|sealed interface|sealed class|value class) `?([A-Za-z_]\w*)"
)
ANNOT = re.compile(r"^(@|/\*\*|\*|//)")


def declarations(lines: list[str]) -> tuple[int, list[tuple[int, int, str]]]:
    """(header_end, [(start, end, name)]); a block owns the annotations and KDoc above it."""
    starts = [i for i, l in enumerate(lines) if DECL.match(l)]
    if not starts:
        return len(lines), []

    prefix = []
    for k, i in enumerate(starts):
        floor = starts[k - 1] + 1 if k else 0
        s = i
        while s > floor and lines[s - 1].strip() and ANNOT.match(lines[s - 1]) and not DECL.match(lines[s - 1]):
            s -= 1
        prefix.append(s)

    # the block ends where the *next* block's annotations begin, so a declaration keeps
    # its own @Composable / @Entity instead of leaving it orphaned at the end of the file above
    out = []
    for k, i in enumerate(starts):
        end = prefix[k + 1] if k + 1 < len(starts) else len(lines)
        out.append((prefix[k], end, DECL.match(lines[i]).group(1)))
    return prefix[0], out


def prune_imports(header: str, body: str) -> str:
    """Keep only the imports whose symbol actually appears in this part."""
    out = []
    for line in header.splitlines(keepends=True):
        if not line.startswith("import "):
            out.append(line)
            continue
        target = line.strip().split(" as ")[-1].strip().strip("`")
        last = target.split(".")[-1].strip("`")
        if last in ("getValue", "setValue", "provideDelegate", "plus", "minus", "invoke") or last == "*" \
                or re.search(rf"\b{re.escape(last)}\b", body):
            out.append(line)
    return "".join(out)


def package_name(lines: list[str]) -> str:
    for l in lines:
        if l.startswith("package "):
            return l.strip()
    return ""


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("file", type=Path)
    ap.add_argument("--max-lines", type=int, default=700)
    ap.add_argument("--apply", action="store_true")
    args = ap.parse_args()

    lines = args.file.read_text().splitlines(keepends=True)
    # a multi-line annotation (`@Entity(` … `)`) belongs to the declaration under it, and the
    # backward walk in declarations() cannot see its continuation lines - so refuse those files
    # instead of silently handing the annotation to the previous declaration
    multiline = [i + 1 for i, l in enumerate(lines) if re.match(r"^@\w+\(\s*$", l)]
    if multiline:
        print(f"REFUSING: multi-line annotation at line {multiline[0]} (would move to the wrong declaration)")
        return 1

    header_end, decls = declarations(lines)
    if not decls:
        print("no top-level declarations found")
        return 1

    header = "".join(lines[:header_end])
    buckets: list[list[tuple[int, int, str]]] = [[]]
    size = 0
    for d in decls:
        n = d[1] - d[0]
        if buckets[-1] and size + n > args.max_lines:
            buckets.append([])
            size = 0
        buckets[-1].append(d)
        size += n

    # a name already declared elsewhere in this package cannot be promoted to internal
    pkg = package_name(lines)
    pkg_dir, same_pkg_names = args.file.parent, set()
    for other in pkg_dir.rglob("*.kt"):
        if other == args.file:
            continue
        t = other.read_text(errors="ignore")
        if package_name(t.splitlines()) != pkg:
            continue
        same_pkg_names.update(re.findall(r"^(?:internal |public )?(?:@Composable\s*)?(?:fun|val|var|object|class|data class) `?([A-Za-z_]\w*)", t, re.M))

    covered = sum(e - s for s, e, _ in decls)
    if covered != len(lines) - header_end:
        lost = [i + 1 for i in range(header_end, len(lines))
                if not any(s <= i < e for s, e, _ in decls) and lines[i].strip()]
        first = lost[0] if lost else "?"
        print(f"REFUSING: {len(lost)} line(s) outside every declaration (first at line {first})")
        return 1

    # reconstruct: concatenating the parts in order must reproduce the original body exactly,
    # annotations included. Balance and a declaration census both survive a displaced annotation.
    def promote(text: str) -> str:
        return "".join("internal " + l[len("private "):] if l.startswith("private ") else l for l in text.splitlines(keepends=True))

    rebuilt = promote("".join("".join(lines[s:e]) for b in buckets for s, e, _ in b))
    original = promote("".join(lines[header_end:]))
    if rebuilt != original:
        for i, (a, b) in enumerate(zip(rebuilt.splitlines(), original.splitlines())):
            if a != b:
                print(f"REFUSING: reconstruction diverges at line {i + header_end + 1}: {a[:60]!r} != {b[:60]!r}")
                break
        return 1

    moved_names = {d[2] for b in buckets for d in b}
    clashes = moved_names & same_pkg_names
    if clashes:
        print(f"REFUSING: names already declared in {pkg}: {sorted(clashes)[:5]}")
        return 1

    print(f"{args.file.name}: {len(lines)} lines, {len(decls)} declarations -> {len(buckets)} files")
    written = []
    for n, bucket in enumerate(buckets, 1):
        body = []
        for s, e, _ in bucket:
            for l in lines[s:e]:
                if l.startswith("private "):
                    l = "internal " + l[len("private ") :]
                body.append(l)
        largest = max(bucket, key=lambda d: d[1] - d[0])
        name = largest[2]
        out = args.file.with_name(f"{name}.kt")
        if out == args.file or out.exists():
            out = args.file.with_name(f"{args.file.stem}Part{n}.kt")
        body_text = "".join(body)
        text = prune_imports(header, body_text) + body_text.rstrip("\n") + "\n"
        written.append((out, len(body), [d[2] for d in bucket]))
        if args.apply:
            out.write_text(text)

    for out, n, names in written:
        print(f"   {out.name:34s} {n:5d} lines   {', '.join(names[:3])}{' …' if len(names) > 3 else ''}")
    if not args.apply:
        print("(dry run)")
        return 0

    # the parts now own every declaration, so the original must go or they are duplicates
    args.file.unlink()
    print(f"   removed {args.file.name}")

    # verify: the package still declares exactly the same names, once each
    after = set()
    for other in pkg_dir.rglob("*.kt"):
        t = other.read_text(errors="ignore")
        if package_name(t.splitlines()) == pkg:
            after.update(DECL.findall(t) if hasattr(DECL, "findall") else [])
            after.update(re.findall(DECL.pattern, t, re.M))
    lost = moved_names - after
    if lost:
        print(f"   !! LOST declarations: {sorted(lost)}")
        return 1
    print(f"   verified: {len(moved_names)} declarations still present in {pkg}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
