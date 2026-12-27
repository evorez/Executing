#!/usr/bin/env python3
"""First i18n seam: move English TalkBack labels out of Kotlin literals.

The app shipped 900+ `contentDescription` values as raw Kotlin strings and had
**zero** `stringResource` call sites, so screen readers always spoke English no
matter the device locale. This script is the mechanical half of the fix:

  * collect every `contentDescription = "literal"` (no interpolation, no escapes)
  * write `a11y_*` entries into res/values/strings.xml, de-duplicated by value
  * rewrite the call site to `contentDescription = stringResource(R.string.a11y_x)`
  * add the `stringResource` + `R` imports wherever they are missing

It is idempotent: already-migrated call sites are skipped, so re-running after a
new screen appears only touches the new lines.

Usage:
    python3 scripts/extract_a11y_strings.py --dry-run   # report only
    python3 scripts/extract_a11y_strings.py             # apply
Exit code 0 always; prints what it did.
"""
from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

MAIN = Path("app/src/main/java")
STRINGS = Path("app/src/main/res/values/strings.xml")
IMPORT_SR = "import androidx.compose.ui.res.stringResource"
IMPORT_R = "import `in`.evorez.executing.R"

LITERAL = re.compile(r'contentDescription\s*=\s*"((?:\\.|[^"\\])*)"')


SEMANTICS = re.compile(r"(semantics|clearAndSetSemantics)\s*\{")


def protected_spans(text: str) -> list[tuple[int, int]]:
    """`semantics { }` lambdas are not @Composable: stringResource() would not compile there."""
    spans = []
    for m in SEMANTICS.finditer(text):
        i, depth = m.end(), 1
        while i < len(text) and depth:
            if text[i] == "{":
                depth += 1
            elif text[i] == "}":
                depth -= 1
            i += 1
        spans.append((m.start(), i))
    return spans


def snake(value: str) -> str:
    s = re.sub(r"[^0-9a-zA-Z]+", "_", value).strip("_").lower()
    s = re.sub(r"_+", "_", s)
    return ("a11y_" + s)[:60].rstrip("_")


def escape_xml(value: str) -> tuple[str, bool]:
    needs_fmt = "%" in value
    out = (
        value.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("'", "\\'")
        .replace('"', '\\"')
    )
    while "--" in out:
        out = out.replace("--", "- -")
    return out, needs_fmt


def existing_names(xml: str) -> set[str]:
    return set(re.findall(r'<string name="([^"]+)"', xml))


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry-run", action="store_true")
    args = ap.parse_args()

    xml = STRINGS.read_text()
    taken = existing_names(xml)
    by_value: dict[str, str] = {}
    # pre-load values already extracted so names stay stable across runs
    for m in re.finditer(r'<string name="(a11y_[^"]+)"[^>]*>(.*?)</string>', xml, re.S):
        by_value.setdefault(m.group(2), m.group(1))

    plan: list[tuple[Path, str, str]] = []  # file, old line, new line
    new_strings: list[tuple[str, str, bool]] = []
    skipped = 0

    for f in sorted(MAIN.rglob("*.kt")):
        text = f.read_text(errors="ignore")
        spans = protected_spans(text)
        pieces: list[str] = []
        cursor = 0
        changed = False
        for m in LITERAL.finditer(text):
            value = m.group(1)
            inside = any(a <= m.start() < b for a, b in spans)
            if inside or "$" in value or "\\" in value or not value.strip():
                skipped += 1
                continue
            name = by_value.get(value)
            if name is None:
                name = snake(value)
                base, n = name, 2
                while name in taken:
                    name = f"{base}_{n}"
                    n += 1
                taken.add(name)
                by_value[value] = name
                escaped, needs_fmt = escape_xml(value)
                new_strings.append((name, escaped, needs_fmt))
            new = f"contentDescription = stringResource(R.string.{name})"
            pieces.append(text[cursor:m.start()])
            pieces.append(new)
            cursor = m.end()
            plan.append((f, m.group(0), new))
            changed = True
        if not changed:
            continue
        pieces.append(text[cursor:])
        text = "".join(pieces)
        has_sr, has_r = IMPORT_SR in text, IMPORT_R in text
        if not has_sr or not has_r:
            anchor = re.search(r"^package .+$", text, re.M)
            add = ("" if has_sr else IMPORT_SR + "\n") + ("" if has_r else IMPORT_R + "\n")
            text = text[: anchor.end()] + "\n\n" + add + text[anchor.end():].lstrip("\n")
        if not args.dry_run:
            f.write_text(text)

    if new_strings and not args.dry_run:
        block = "\n    <!-- TalkBack labels: extracted from Kotlin by scripts/extract_a11y_strings.py -->\n"
        for name, escaped, needs_fmt in new_strings:
            attr = ' formatted="false"' if needs_fmt else ""
            block += f'    <string name="{name}"{attr}>{escaped}</string>\n'
        xml = xml.replace("</resources>", block + "</resources>")
        STRINGS.write_text(xml)

    files = len({p for p, _, _ in plan})
    print(f"{'DRY RUN — ' if args.dry_run else ''}call sites: {len(plan)}  files: {files}")
    print(f"new string resources: {len(new_strings)}  skipped (interpolation/escape): {skipped}")
    if args.dry_run:
        for p, old, new in plan[:10]:
            print(f"  {p}: {old} -> {new}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
