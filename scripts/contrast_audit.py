#!/usr/bin/env python3
"""WCAG contrast audit for every edition palette, read straight out of AppearancePalette.kt.

Design review by eye cannot see a 3.1:1 caption on white; arithmetic can. This script extracts each
edition's colour map and checks the pairs that decide whether text is readable and whether surfaces
are distinguishable at all:

    text tiers on every surface they sit on   -> WCAG AA 4.5:1 (body), 3.0:1 (large/UI)
    onAccent on accent                        -> 4.5:1
    accent on surface                         -> 3.0:1
    success / warning / danger on surface     -> 4.5:1
    surface stack separation                  -> 1.10:1 (visible edge) and 1.05:1 (raised step)

Ratchet, like scripts/ui_audit.py: `--write` records the current failure count, and the gate fails only
when it rises. Existing palettes are allowed to carry debt; a new palette may not add any.

It never renders. Passing means "every declared pair clears its threshold" — not that the screen looks
right.
"""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PALETTE = ROOT / "app/src/main/java/in/evorez/executing/ui/theme/AppearancePalette.kt"
BASELINE = ROOT / "docs/contrast-baseline.json"

BUILDERS = {
    "CLASSIC": "buildExecutingColors",
    "VERTEX": "buildVertexExecutingColors",
    "NEON": "buildNeonExecutingColors",
    "LUMINA": "buildLuminaExecutingColors",
    "MOCHI": "buildMochiExecutingColors",
    "AURA": "buildAuraExecutingColors",
}
# Editions that are allowed to be redesigned; protected ones are reported but never gated.
PROTECTED = {"LUMINA", "MOCHI"}

BODY = 4.5
UI = 3.0
SURFACE_STEP = 1.10
RAISED_STEP = 1.05

TEXT_PAIRS = [
    ("textPrimary", "background", BODY),
    ("textPrimary", "surface", BODY),
    ("textPrimary", "surfaceElevated", BODY),
    ("textPrimary", "surfaceMuted", BODY),
    ("textSecondary", "background", BODY),
    ("textSecondary", "surface", BODY),
    ("textSecondary", "surfaceElevated", BODY),
    ("textTertiary", "background", BODY),
    ("textTertiary", "surface", BODY),
    ("textTertiary", "surfaceElevated", BODY),
    ("onAccent", "accent", BODY),
    ("accent", "surface", UI),
    ("success", "surface", BODY),
    ("warning", "surface", BODY),
    ("danger", "surface", BODY),
]
# Depth is not the same problem in both modes. Dark surfaces step upward by fill, so a raised card
# must be measurably lighter than the card beneath it. In light mode a raised card is the same white
# as the card and earns its depth from the shadow, so gating it on luminance would demand a dingy
# grey card. Light mode is therefore checked on the two separations it really owns: canvas vs card,
# and the muted/selected fill vs card.
SURFACE_PAIRS = [
    ("surface", "background", SURFACE_STEP),
    ("background", "surfaceRecessed", 1.03),
    ("surfaceMuted", "surface", RAISED_STEP),
]

HEX_RE = re.compile(r"(?P<name>[a-zA-Z][a-zA-Z0-9]*)\s*=\s*Color\(0x(?P<hex>[0-9A-Fa-f]{6,8})\)")


def _read(path: Path) -> str:
    try:
        return path.read_text(encoding="utf-8")
    except OSError:
        return ""


def _function_body(text: str, name: str) -> str:
    match = re.search(r"^\s*(?:private |internal |public )?fun\s+" + re.escape(name) + r"\s*\(", text, re.M)
    if not match:
        return ""
    depth, started = 0, False
    for index in range(match.start(), len(text)):
        char = text[index]
        if char == "{":
            depth += 1
            started = True
        elif char == "}":
            depth -= 1
            if started and depth == 0:
                return text[match.start():index + 1]
    return ""


def _luminance(rgb: tuple[int, int, int]) -> float:
    def channel(value: int) -> float:
        scaled = value / 255.0
        return scaled / 12.92 if scaled <= 0.03928 else ((scaled + 0.055) / 1.055) ** 2.4

    r, g, b = (channel(c) for c in rgb)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def contrast(hex_a: str, hex_b: str) -> float:
    def rgb(value: str) -> tuple[int, int, int]:
        value = value[-6:]
        return int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16)

    a, b = _luminance(rgb(hex_a)), _luminance(rgb(hex_b))
    lighter, darker = max(a, b), min(a, b)
    return (lighter + 0.05) / (darker + 0.05)


def _variant_maps(body: str) -> dict[str, dict[str, str]]:
    """Split a builder into its light/dark ExecutingColors(...) call and map colour names to hex."""
    variants: dict[str, dict[str, str]] = {}
    for match in re.finditer(r"ExecutingColors\(", body):
        depth, end = 0, len(body)
        for index in range(match.end() - 1, len(body)):
            if body[index] == "(":
                depth += 1
            elif body[index] == ")":
                depth -= 1
                if depth == 0:
                    end = index
                    break
        block = body[match.end():end]
        colours = {m.group("name"): m.group("hex") for m in HEX_RE.finditer(block)}
        if not colours:
            continue
        label = "dark" if re.search(r"isDark\s*=\s*true", block) else "light"
        if label in variants:
            label = f"{label}2"
        variants[label] = colours
    return variants


def palette() -> dict[str, dict[str, dict[str, str]]]:
    text = _read(PALETTE)
    return {edition: _variant_maps(_function_body(text, builder)) for edition, builder in BUILDERS.items()}


def findings() -> list[dict]:
    rows: list[dict] = []
    for edition, variants in palette().items():
        for variant, colours in sorted(variants.items()):
            for fg, bg, threshold in TEXT_PAIRS + SURFACE_PAIRS:
                if fg not in colours or bg not in colours:
                    continue
                ratio = round(contrast(colours[fg], colours[bg]), 2)
                rows.append({
                    "edition": edition,
                    "variant": variant,
                    "protected": edition in PROTECTED,
                    "pair": f"{fg}/{bg}",
                    "ratio": ratio,
                    "threshold": threshold,
                    "pass": ratio >= threshold,
                })
    return rows


def _load() -> dict:
    try:
        return json.loads(BASELINE.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return {}


def main(argv: list[str]) -> int:
    rows = findings()
    if not rows:
        print("no palettes parsed from AppearancePalette.kt", file=sys.stderr)
        return 2

    failing = [r for r in rows if not r["pass"]]
    eligible_fail = [r for r in failing if not r["protected"]]
    protected_fail = [r for r in failing if r["protected"]]

    if "--write" in argv:
        data = {
            "failures": len(failing),
            "eligible_failures": len(eligible_fail),
            "checks": len(rows),
            "detail": [
                {k: r[k] for k in ("edition", "variant", "pair", "ratio", "threshold")}
                for r in failing
            ],
        }
        BASELINE.write_text(json.dumps(data, indent=2, sort_keys=True) + "\n", encoding="utf-8")
        print(f"baseline written: {BASELINE.relative_to(ROOT)} — {len(failing)} failing pair(s) of {len(rows)}")
        return 0

    verbose = "--list" in argv
    if verbose:
        for r in sorted(rows, key=lambda r: (r["edition"], r["variant"], r["pair"])):
            mark = "ok  " if r["pass"] else "FAIL"
            print(f"{mark} {r['edition']:<8} {r['variant']:<6} {r['pair']:<32} {r['ratio']:>5}:1 "
                  f"(needs {r['threshold']})")
        print()

    print("edition   variant  failing pairs")
    print("-" * 40)
    for edition in BUILDERS:
        for variant in ("light", "dark"):
            subset = [r for r in failing if r["edition"] == edition and r["variant"] == variant]
            tag = " (protected)" if edition in PROTECTED else ""
            names = ", ".join(r["pair"] for r in subset) if subset else "—"
            print(f"{edition:<9} {variant:<8} {len(subset)}{tag}: {names}")

    baseline = _load()
    recorded = int(baseline.get("eligible_failures", len(eligible_fail)))
    if "--json" in argv:
        print(json.dumps({"failing": failing, "checks": len(rows)}, indent=2))
        return 0

    print()
    if len(eligible_fail) > recorded:
        print(f"FAIL — {len(eligible_fail)} contrast failure(s) in eligible editions, baseline {recorded}")
        return 1
    print(f"PASS — {len(eligible_fail)} contrast failure(s) in eligible editions "
          f"(baseline {recorded}); {len(protected_fail)} in protected editions are reported, never gated")
    print("Not proven here: that text is readable on a real screen, at real font scales, on real hardware.")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
