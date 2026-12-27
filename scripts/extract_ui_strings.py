#!/usr/bin/env python3
"""Move visible UI copy out of Kotlin literals, using the seam the a11y pass built.

`Text("…")` is the last place English text lives in the source: 1,234 of them, so
the app can render in one language and one only, no matter that 370 TalkBack
labels already come from resources. This does the mechanical half, under the same
guards the a11y extractor learned the hard way:

  * never inside `semantics { }` / `clearAndSetSemantics { }` (not @Composable)
  * never a template (`$…`) or an escaped literal — those need a human
  * never a literal whose value already exists as a resource: reuse that name
  * never from a comment or a KDoc line
  * only where the literal is the whole argument — `Text("x")`, `Text(text = "x")`

Names are `ui_*`, de-duplicated by value across the whole file set, and the file
header gets `stringResource` + `R` imports when they are missing.

Usage:
    python3 scripts/extract_ui_strings.py --dry-run
    python3 scripts/extract_ui_strings.py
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

# Text("literal")  |  Text(text = "literal")   — only when the literal stands alone
CALLS = re.compile(r'\bText\(\s*(?:text\s*=\s*)?"((?:\\.|[^"\\])*)"\s*([,)])')
SEMANTICS = re.compile(r"(semantics|clearAndSetSemantics)\s*\{")


def protected_spans(text: str) -> list[tuple[int, int]]:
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


def in_string(text: str, pos: int) -> bool:
    """Odd number of unescaped quotes before `pos` on this line means we are inside one."""
    start = text.rfind("\n", 0, pos) + 1
    quotes = re.findall(r'(?<!\\)"', text[start:pos])
    return len(quotes) % 2 == 1


def in_comment(text: str, pos: int) -> bool:
    start = text.rfind("\n", 0, pos) + 1
    prefix = text[start:pos]
    return "//" in prefix or prefix.lstrip().startswith("*")


def snake(value: str) -> str:
    s = re.sub(r"[^0-9a-zA-Z]+", "_", value).strip("_").lower()
    return ("ui_" + re.sub(r"_+", "_", s))[:60].rstrip("_")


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


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--dry-run", action="store_true")
    args = ap.parse_args()

    xml = STRINGS.read_text()
    taken = set(re.findall(r'<string name="([^"]+)"', xml))
    by_value: dict[str, str] = {}
    for m in re.finditer(r'<string name="([^"]+)"[^>]*>(.*?)</string>', xml, re.S):
        by_value.setdefault(m.group(2), m.group(1))

    plan, new_strings, skipped = [], [], 0
    for f in sorted(MAIN.rglob("*.kt")):
        text = f.read_text(errors="ignore")
        spans = protected_spans(text)
        pieces, cursor, changed = [], 0, False
        for m in CALLS.finditer(text):
            value = m.group(1)
            if (
                "$" in value
                or "\\" in value
                or len(re.sub(r"[^A-Za-z]", "", value)) < 2
                or in_comment(text, m.start())
                or in_string(text, m.start())
                or any(a <= m.start() < b for a, b in spans)
            ):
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
            new = f"Text(stringResource(R.string.{name}){m.group(2)}"
            pieces.append(text[cursor : m.start()])
            pieces.append(new)
            cursor = m.end()
            plan.append((f, m.group(0), new))
            changed = True
        if not changed:
            continue
        pieces.append(text[cursor:])
        text = "".join(pieces)
        if IMPORT_SR not in text or IMPORT_R not in text:
            anchor = re.search(r"^package .+$", text, re.M)
            add = ("" if IMPORT_SR in text else IMPORT_SR + "\n") + ("" if IMPORT_R in text else IMPORT_R + "\n")
            text = text[: anchor.end()] + "\n\n" + add + text[anchor.end() :].lstrip("\n")
        if not args.dry_run:
            f.write_text(text)

    if new_strings and not args.dry_run:
        block = "\n    <!-- Visible copy: extracted from Kotlin by scripts/extract_ui_strings.py -->\n"
        for name, escaped, needs_fmt in new_strings:
            attr = ' formatted="false"' if needs_fmt else ""
            block += f'    <string name="{name}"{attr}>{escaped}</string>\n'
        STRINGS.write_text(xml.replace("</resources>", block + "</resources>"))

    print(f"{'DRY RUN — ' if args.dry_run else ''}call sites: {len(plan)}  files: {len({p for p,_,_ in plan})}")
    print(f"new string resources: {len(new_strings)}  skipped: {skipped}")
    if args.dry_run:
        for p, old, new in plan[:8]:
            print(f"  {p.name}: {old} -> {new}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
