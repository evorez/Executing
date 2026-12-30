#!/usr/bin/env python3
"""Catch `R.type.name` references that no resource defines.

Why this exists: CI failed with `SecondarySettingsScreens.kt:389 Unresolved reference
'a11y_website'` — a one-line typo that cost a full 20-minute Gradle run to discover, and that
only surfaced because the file happened to be compiled. A missing resource is a *static* fact;
it can be answered in 200 ms without a JDK.

Checks the resource kinds that are resolved by name:
    R.string   -> any <string name="..."> in res/values*/**.xml
    R.plurals  -> any <plurals name="...">
    R.drawable -> res/drawable*/<name>.xml|.png|.webp|.jpg, or a <drawable> entry in values
    R.font     -> res/font*/<name>.xml|.ttf|.otf
    R.raw      -> res/raw*/<name>.*
    R.color    -> <color name="..."> (incl. colours a build script injects — see allowlist)
    R.layout   -> res/layout*/<name>.xml

Exit code 1 when a reference resolves nowhere. This is a blocking gate.
"""

from __future__ import annotations

import argparse
import collections
import pathlib
import re
import sys

# Default: this repository. `--root` exists so the same gate can be pointed at a fixture - the
# pipeline proves itself against a deliberately broken tree rather than by editing real files.
ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res"
SRC = ROOT / "app" / "src" / "main" / "java"

# Names the build itself may inject (resValue / manifest placeholders) — none today, kept empty
# on purpose so an injected name has to be recorded here, not silently tolerated.
INJECTED: set[str] = set()

KINDS = ("string", "plurals", "drawable", "font", "raw", "color", "layout")
REF = re.compile(r"\bR\.(" + "|".join(KINDS) + r")\.([A-Za-z_][A-Za-z0-9_]*)")


def xml_names(kind: str) -> set[str]:
    names: set[str] = set()
    pattern = re.compile(rf'<{kind} name="([^"]+)"')
    for path in RES.glob("values*/*.xml"):
        names.update(pattern.findall(path.read_text(encoding="utf-8", errors="ignore")))
    return names


def file_names(kind: str) -> set[str]:
    names: set[str] = set()
    for directory in RES.glob(f"{kind}*"):
        if not directory.is_dir():
            continue
        for path in directory.iterdir():
            names.add(path.name.split(".")[0])
    return names


def build_index() -> dict[str, set[str]]:
    index = {
        "string": xml_names("string"),
        "plurals": xml_names("plurals"),
        "color": xml_names("color"),
        "drawable": file_names("drawable") | xml_names("drawable"),
        "font": file_names("font"),
        "raw": file_names("raw"),
        "layout": file_names("layout"),
    }
    for kind in index:
        index[kind] |= {n for n in INJECTED if n}
    return index


def scan() -> list[tuple[str, str, str, int]]:
    index = build_index()
    findings: list[tuple[str, str, str, int]] = []
    for path in SRC.rglob("*.kt"):
        text = path.read_text(encoding="utf-8", errors="ignore")
        for match in REF.finditer(text):
            kind, name = match.group(1), match.group(2)
            if name not in index[kind]:
                line = text[: match.start()].count("\n") + 1
                findings.append((kind, name, str(path.relative_to(SRC)), line))
    return findings


def use_root(root: pathlib.Path) -> None:
    global ROOT, RES, SRC
    ROOT = root.resolve()
    RES = ROOT / "app" / "src" / "main" / "res"
    SRC = ROOT / "app" / "src" / "main" / "java"


def main() -> int:
    parser = argparse.ArgumentParser(description="Resolve every R.* reference against resources.")
    parser.add_argument("--root", default=str(ROOT), help="repository root to scan (default: this repo)")
    args = parser.parse_args()
    use_root(pathlib.Path(args.root))
    if not RES.is_dir() or not SRC.is_dir():
        print(f"no app/src/main/res or /java under {ROOT}")
        return 2
    findings = scan()
    index = build_index()
    print("## R reference check")
    print(f"- resources indexed: " + ", ".join(f"{k} {len(v)}" for k, v in sorted(index.items())))
    if not findings:
        print(f"- {len(findings)} unresolved reference(s)")
        print("\nPASS — every R.string/plurals/drawable/font/raw/color/layout reference resolves")
        return 0
    print(f"- {len(findings)} unresolved reference(s)")
    grouped: dict[str, list[str]] = collections.defaultdict(list)
    for kind, name, path, line in findings:
        grouped[f"{kind}.{name}"].append(f"{path}:{line}")
    for ref, sites in sorted(grouped.items()):
        print(f"  - R.{ref} — {', '.join(sorted(set(sites))[:4])}")
    print("\nFAIL — a reference points at a resource that does not exist")
    return 1


if __name__ == "__main__":
    sys.exit(main())
