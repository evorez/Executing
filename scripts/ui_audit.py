#!/usr/bin/env python3
"""Static UI audit: measure the design-system debt that a compiler cannot see.

    python3 scripts/ui_audit.py                 # summary table
    python3 scripts/ui_audit.py --list          # every offender with file:line
    python3 scripts/ui_audit.py --write         # store the counts as the baseline
    python3 scripts/ui_audit.py --json

The four rules come from `.claude/skills/executing-design-system/SKILL.md`, which says a raw
`Color(0x…)` in chrome, a raw dp in new chrome, an English literal in place of a string resource and
a gradient fading to `Color.Transparent` are defects, not preferences.

This is a **ratchet**: existing debt is recorded in `docs/ui-audit-baseline.json`, and the gate fails
only when a count goes *up*. It never rewrites a screen and it never claims the UI looks good — it
proves only that no new violation was introduced, and how much old debt is left.

Rules:
  UI001  user-facing English literal where a string resource belongs (Text("…"), contentDescription = "…",
         semantics { contentDescription = "…" })
  UI002  raw Color(0x…) in chrome (outside ui/theme, edition art and previews)
  UI003  interactive IconButton explicitly sized below the 48dp touch target
  UI004  gradient whose final stop is Color.Transparent (fade to the same hue at alpha 0 instead)
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
UI_ROOT = ROOT / "app/src/main/java/in/evorez/executing/ui"
WIDGET_ROOT = ROOT / "app/src/main/java/in/evorez/executing/widget"
BASELINE = ROOT / "docs/ui-audit-baseline.json"

# Edition screens own their artwork, and ui/navigation/LiquidGlass* is explicitly off-limits to edits,
# so raw colour there is not debt this audit may demand a change for.
ART_MARKERS = (
    "/theme/", "/ui/preview/", "Art.kt", "Visuals.kt", "EditionArt", "Gallery",
    "/ui/navigation/LiquidGlass", "/screens/aura/", "/screens/lumina/", "/screens/mochi/",
    "/screens/neon/", "/screens/vertex/",
)
LITERAL = re.compile(r'(?:Text\(|contentDescription = )"([A-Za-z][^"\n]{2,80})"')
SEMANTIC_LITERAL = re.compile(r'contentDescription = "([A-Za-z][^"\n]{2,80})"')
RAW_COLOR = re.compile(r"Color\(0x[0-9A-Fa-f]{6,8}\)")
ICON_BUTTON = re.compile(r"IconButton\(")
SMALL_SIZE = re.compile(r"\.size\((\d+(?:\.\d+)?)\.dp\)")
GRADIENT = re.compile(r"(verticalGradient|horizontalGradient|linearGradient|radialGradient)\s*\(")


def kotlin_files() -> list[Path]:
    files = [p for p in UI_ROOT.rglob("*.kt")] if UI_ROOT.is_dir() else []
    if WIDGET_ROOT.is_dir():
        files += list(WIDGET_ROOT.rglob("*.kt"))
    return sorted(files)


def is_art(path: Path) -> bool:
    text = str(path).replace("\\", "/")
    return any(marker in text for marker in ART_MARKERS)


def gradient_stops(source: str, start: int) -> list[str]:
    """Colours inside one gradient call, in order, from its `colors = listOf(...)` argument."""
    window = source[start:start + 800]
    match = re.search(r"colors\s*=\s*listOf\((.*?)\)", window, re.S)
    if not match:
        return []
    return [token.strip() for token in match.group(1).split(",") if token.strip()]


def audit() -> dict:
    findings: dict[str, list[dict]] = {"UI001": [], "UI002": [], "UI003": [], "UI004": []}
    for path in kotlin_files():
        source = path.read_text(encoding="utf-8", errors="ignore")
        relative = str(path.relative_to(ROOT))

        for pattern in (LITERAL, SEMANTIC_LITERAL):
            for match in pattern.finditer(source):
                literal = match.group(1)
                if literal.startswith("a11y_") or "://" in literal or "%" in literal:
                    continue
                if literal.lower().startswith(("string", "http", "content")):
                    continue
                line = source[:match.start()].count("\n") + 1
                entry = {"file": relative, "line": line, "text": literal[:60]}
                if entry not in findings["UI001"]:
                    findings["UI001"].append(entry)

        if not is_art(path):
            for match in RAW_COLOR.finditer(source):
                findings["UI002"].append({
                    "file": relative,
                    "line": source[:match.start()].count("\n") + 1,
                    "text": match.group(0),
                })

        for match in ICON_BUTTON.finditer(source):
            block = source[match.start():match.start() + 400]
            size = SMALL_SIZE.search(block)
            if size and float(size.group(1)) < 48:
                findings["UI003"].append({
                    "file": relative,
                    "line": source[:match.start()].count("\n") + 1,
                    "text": f"size({size.group(1)}.dp)",
                })

        for match in GRADIENT.finditer(source):
            stops = gradient_stops(source, match.start())
            if stops and stops[-1].startswith("Color.Transparent"):
                findings["UI004"].append({
                    "file": relative,
                    "line": source[:match.start()].count("\n") + 1,
                    "text": f"{match.group(1)} ends at Color.Transparent",
                })
    return {rule: entries for rule, entries in findings.items()}


def counts(findings: dict) -> dict:
    return {rule: len(entries) for rule, entries in findings.items()}


def load_baseline() -> dict:
    if not BASELINE.is_file():
        return {}
    data = json.loads(BASELINE.read_text(encoding="utf-8"))
    return data.get("counts", {})


def main() -> int:
    parser = argparse.ArgumentParser(description="Static UI debt audit (ratchet, not a restyle).")
    parser.add_argument("--list", action="store_true", help="print every offender")
    parser.add_argument("--write", action="store_true", help="record the current counts as the baseline")
    parser.add_argument("--json", action="store_true")
    parser.add_argument("--rule", action="append", default=[], help="only this rule (repeatable)")
    args = parser.parse_args()

    findings = audit()
    if args.rule:
        findings = {k: v for k, v in findings.items() if k in args.rule}
    current = counts(findings)

    if args.write:
        BASELINE.parent.mkdir(parents=True, exist_ok=True)
        BASELINE.write_text(json.dumps({
            "note": ("Static UI debt recorded at the time of writing. The gate fails on an increase, "
                     "never on the existing numbers; lower them as the debt is paid."),
            "counts": current,
        }, indent=2) + "\n", encoding="utf-8")
        print(f"baseline written: {BASELINE.relative_to(ROOT)}")
        for rule, value in current.items():
            print(f"  {rule} {value}")
        return 0

    baseline = load_baseline()
    regressions = []
    for rule, value in current.items():
        allowed = baseline.get(rule)
        if allowed is not None and value > allowed:
            regressions.append(f"{rule} {allowed} → {value}")
        elif allowed is not None and value < allowed:
            print(f"improved: {rule} {allowed} → {value} (lower the baseline with --write)")

    print(f"{'rule':<7}{'now':>6}{'baseline':>10}  meaning")
    print("-" * 78)
    meanings = {
        "UI001": "hardcoded English literal where a string resource belongs",
        "UI002": "raw Color(0x…) in chrome (theme/edition art excluded)",
        "UI003": "interactive IconButton smaller than the 48dp touch target",
        "UI004": "gradient fading to Color.Transparent",
    }
    for rule in sorted(current):
        print(f"{rule:<7}{current[rule]:>6}{str(baseline.get(rule, '-')):>10}  {meanings.get(rule, '')}")

    if args.list:
        print()
        for rule in sorted(findings):
            for entry in findings[rule]:
                print(f"{rule}  {entry['file']}:{entry['line']}  {entry['text']}")

    print()
    if args.json:
        print(json.dumps({"counts": current, "baseline": baseline, "regressions": regressions,
                          "findings": findings}, indent=2))
    if regressions:
        print("FAIL — new UI debt: " + ", ".join(regressions))
        return 1
    print("PASS — no new UI debt against the baseline" if baseline else
          "PASS — no baseline yet; run --write to record these counts")
    print("This audit proves only that nothing got worse. It does not see rendering: no screenshot, no "
          "visual claim.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
