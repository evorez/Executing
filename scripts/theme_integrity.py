#!/usr/bin/env python3
"""Two guarantees the compiler cannot give.

A. PROTECTED EDITIONS — Lumina and Mochi must render exactly as they render today.
   Their owned sources and their palette builders are fingerprinted. Any drift fails the
   gate until someone refreshes the lock with a written reason:

       python3 scripts/theme_integrity.py --reaffirm "why this cannot change their rendering"

B. EDITION IDENTITY — every eligible edition must differ on independent design dimensions,
   not just accent colour. The script measures the dimensions from the source itself and
   fails when the weakest pair of eligible editions gets closer than the recorded baseline.

What this cannot do: it never renders anything. A passing run means "Lumina/Mochi sources are
untouched and the editions still differ in the dimensions measured below" — never "it looks good".

Dimensions measured (all read from source, none hand-written):
    colours  distinct 0xAARRGGBB literals in the edition's palette builder + owned screens
    alpha    distinct `.copy(alpha = …)` values
    radii    distinct RoundedCornerShape(x.dp) values
    fonts    distinct FontFamily/R.font references
    motion   distinct ExecutingMotion.* tokens
    nav      navigation container the shell assigns to the edition
    screens  number of edition-owned screen files
    geometry corner-radius band from EditionGeometries.forEdition
"""

from __future__ import annotations

import hashlib
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
UI = ROOT / "app/src/main/java/in/evorez/executing/ui"
PALETTE = UI / "theme/AppearancePalette.kt"
SHELL = UI / "navigation/ExecutingAppShell.kt"
BASELINE = ROOT / "docs/theme-integrity-baseline.json"

PROTECTED = {"LUMINA": UI / "screens/lumina", "MOCHI": UI / "screens/mochi"}
# CLASSIC is the Base Appearance; it owns no screen directory — it is the shared default.
ELIGIBLE = ["CLASSIC", "VERTEX", "NEON", "AURA"]
OWNED_DIRS = {
    "CLASSIC": None,
    "VERTEX": UI / "screens/vertex",
    "NEON": UI / "screens/neon",
    "AURA": UI / "screens/aura",
    "LUMINA": UI / "screens/lumina",
    "MOCHI": UI / "screens/mochi",
}
BUILDERS = {
    "CLASSIC": "buildExecutingColors",
    "VERTEX": "buildVertexExecutingColors",
    "NEON": "buildNeonExecutingColors",
    "LUMINA": "buildLuminaExecutingColors",
    "MOCHI": "buildMochiExecutingColors",
    "AURA": "buildAuraExecutingColors",
}
GEOMETRY = UI / "theme/EditionGeometry.kt"
MOTION_TOKENS = UI / "theme/ExecutingMotionTokens.kt"
DIMENSIONS = ["colours", "alpha", "radii", "fonts", "motion", "nav", "screens", "geometry"]

COLOUR_RE = re.compile(r"0x([0-9A-Fa-f]{8})")
ALPHA_RE = re.compile(r"\.copy\(\s*alpha\s*=\s*([0-9.]+)f?")
RADIUS_RE = re.compile(r"RoundedCornerShape\(\s*([0-9.]+)\.dp")
FONT_RE = re.compile(r"(?:FontFamily\.[A-Za-z0-9_]+|R\.font\.[a-z0-9_]+)")
MOTION_RE = re.compile(r"ExecutingMotion\.[A-Za-z0-9_]+")
EDITION_REF_RE = re.compile(r"AppEdition\.(CLASSIC|VERTEX|NEON|LUMINA|MOCHI|AURA)")


def _read(path: Path) -> str:
    try:
        return path.read_text(encoding="utf-8")
    except OSError:
        return ""


def _sha(text: str) -> str:
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def _kt_files(directory: Path | None) -> list[Path]:
    if directory is None or not directory.is_dir():
        return []
    return sorted(p for p in directory.rglob("*.kt") if p.is_file())


def extract_function(text: str, name: str) -> str:
    """Return the body of `fun <name>(...)` including its signature, by brace matching."""
    match = re.search(r"^\s*(?:private |internal |public )?fun\s+" + re.escape(name) + r"\s*\(", text, re.M)
    if not match:
        return ""
    depth = 0
    started = False
    for index in range(match.start(), len(text)):
        char = text[index]
        if char == "{":
            depth += 1
            started = True
        elif char == "}":
            depth -= 1
            if started and depth == 0:
                return text[match.start():index + 1]
    return text[match.start():]


def extract_branch(text: str, marker: str) -> str:
    """Return the source of `when` branch `marker -> ...` up to the next `AppEdition.` branch."""
    index = text.find(marker + " ->")
    if index < 0:
        return ""
    end = text.find("AppEdition.", index + len(marker) + 4)
    branch = text[index:end if end > 0 else len(text)]
    return "\n".join(line.strip() for line in branch.splitlines() if line.strip())


def extract_val_block(text: str, name: str) -> str:
    """Return `val <name> = <Constructor>(...)` matched to its closing parenthesis."""
    match = re.search(r"val\s+" + re.escape(name) + r"\s*=", text)
    if not match:
        return ""
    open_at = text.find("(", match.end())
    if open_at < 0:
        return ""
    depth = 0
    for index in range(open_at, len(text)):
        char = text[index]
        if char == "(":
            depth += 1
        elif char == ")":
            depth -= 1
            if depth == 0:
                return text[match.start():index + 1]
    return text[match.start():]


def protected_snapshot() -> dict:
    files: dict[str, str] = {}
    for directory in PROTECTED.values():
        for path in _kt_files(directory):
            files[path.relative_to(ROOT).as_posix()] = _sha(_read(path))

    palette = _read(PALETTE)
    regions: dict[str, str] = {}
    for edition in PROTECTED:
        body = extract_function(palette, BUILDERS[edition])
        if not body:
            files[f"MISSING::{BUILDERS[edition]}"] = ""
        regions[f"AppearancePalette.kt::{BUILDERS[edition]}"] = _sha(body)

    # The geometry both protected editions resolve to. If Legacy moves, they move.
    legacy = extract_val_block(_read(GEOMETRY), "Legacy")
    if not legacy:
        files["MISSING::EditionGeometries.Legacy"] = ""
    regions["EditionGeometry.kt::Legacy"] = _sha(legacy)

    # Every shared file that mentions a protected edition: fingerprint the exact lines.
    shared: dict[str, str] = {}
    for path in sorted(UI.rglob("*.kt")):
        if any(path.is_relative_to(d) for d in PROTECTED.values()):
            continue
        lines = [
            line.strip()
            for line in _read(path).splitlines()
            if re.search(r"\b(LUMINA|Mochi|MOCHI|Lumina)\b", line) or "MOCHI" in line.upper()
        ]
        if lines:
            shared[path.relative_to(ROOT).as_posix()] = _sha("\n".join(lines))
    return {"files": files, "regions": regions, "shared_lines": shared}


def _nav_variant() -> dict[str, str]:
    """Derive each edition's navigation container from the shell's own dispatch."""
    shell = _read(SHELL)
    unified = re.search(r"usesUnifiedShell\s*=\s*settings\.appEdition\s*==\s*AppEdition\.CLASSIC", shell)
    floating = re.search(r"editionHasFloatingNav\s*=\s*[^\n]*appEdition\s*!=\s*AppEdition\.CLASSIC", shell)
    if unified and floating:
        return {edition: ("unified" if edition == "CLASSIC" else "floating_pill") for edition in BUILDERS}
    return {edition: "unknown" for edition in BUILDERS}


def identity() -> dict[str, dict]:
    palette = _read(PALETTE)
    motion_tokens = _read(MOTION_TOKENS)
    geometry = _read(GEOMETRY)
    nav = _nav_variant()
    matrix: dict[str, dict] = {}
    for edition, builder in BUILDERS.items():
        corpus = extract_function(palette, builder)
        owned = _kt_files(OWNED_DIRS[edition])
        corpus += "\n".join(_read(p) for p in owned)
        matrix[edition] = {
            "colours": sorted({m.upper() for m in COLOUR_RE.findall(corpus)}),
            "alpha": sorted({m for m in ALPHA_RE.findall(corpus)}),
            "radii": sorted({m for m in RADIUS_RE.findall(corpus)}, key=float),
            "fonts": sorted(set(FONT_RE.findall(corpus))),
            "motion": extract_branch(motion_tokens, f"AppEdition.{edition}") or "",
            "nav": nav.get(edition, "unknown"),
            "screens": len(owned),
            "geometry": extract_branch(geometry, f"AppEdition.{edition}"),
        }
    return matrix


def _diff_dimensions(left: dict, right: dict) -> list[str]:
    return [dim for dim in DIMENSIONS if left[dim] != right[dim]]


def pairwise(matrix: dict[str, dict]) -> list[dict]:
    rows = []
    for i, a in enumerate(ELIGIBLE):
        for b in ELIGIBLE[i + 1:]:
            differing = _diff_dimensions(matrix[a], matrix[b])
            rows.append({
                "pair": f"{a}~{b}",
                "distance": len(differing),
                "dimensions": differing,
                "missing": [d for d in DIMENSIONS if d not in differing],
            })
    return rows


def _load_baseline() -> dict:
    try:
        return json.loads(BASELINE.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return {}


def _write_baseline(reason: str | None) -> int:
    matrix = identity()
    rows = pairwise(matrix)
    data = _load_baseline()
    snapshot = protected_snapshot()
    data.update({
        "protected": snapshot,
        "identity": {edition: {dim: matrix[edition][dim] for dim in DIMENSIONS} for edition in BUILDERS},
        "min_pairwise_distance": min((r["distance"] for r in rows), default=0),
        "pairs": rows,
    })
    if reason:
        data.setdefault("reaffirmations", []).append({"reason": reason})
    BASELINE.parent.mkdir(parents=True, exist_ok=True)
    BASELINE.write_text(json.dumps(data, indent=2, sort_keys=True) + "\n", encoding="utf-8")
    print(f"baseline written: {BASELINE.relative_to(ROOT)}")
    print(f"  protected files {len(snapshot['files'])} · regions {len(snapshot['regions'])} · "
          f"shared-line fingerprints {len(snapshot['shared_lines'])}")
    print(f"  min pairwise distance among eligible editions: {data['min_pairwise_distance']}/{len(DIMENSIONS)}")
    if reason:
        print(f"  reaffirmed: {reason}")
    return 0


def _verify() -> int:
    baseline = _load_baseline()
    if not baseline:
        print("no baseline at docs/theme-integrity-baseline.json — run --write", file=sys.stderr)
        return 2

    failures: list[str] = []
    print("PROTECTED EDITIONS (Lumina, Mochi)")
    recorded = baseline.get("protected", {})
    current = protected_snapshot()
    for group, label in (("files", "source"), ("regions", "palette"), ("shared_lines", "shared-line")):
        old, new = recorded.get(group, {}), current[group]
        for key in sorted(set(old) | set(new)):
            if key not in new:
                failures.append(f"{label} removed: {key}")
            elif key not in old:
                failures.append(f"{label} appeared: {key} — record it with --reaffirm \"reason\"")
            elif old[key] != new[key]:
                failures.append(f"{label} drifted: {key}")
    drift = [f for f in failures if "drifted" in f or "removed" in f or "appeared" in f]
    if drift:
        for line in drift:
            print(f"  FAIL {line}")
        print("  refresh with a written reason: python3 scripts/theme_integrity.py "
              "--reaffirm \"why Lumina/Mochi still render identically\"")
    else:
        print(f"  PASS {len(current['files'])} files · {len(current['regions'])} palette regions · "
              f"{len(current['shared_lines'])} shared-file fingerprints unchanged")

    print("\nEDITION IDENTITY (eligible editions only)")
    matrix = identity()
    rows = pairwise(matrix)
    for row in rows:
        mark = "ok " if row["distance"] >= 3 else "LOW"
        print(f"  {mark} {row['pair']:<18} differs on {row['distance']}/{len(DIMENSIONS)}: "
              f"{', '.join(row['dimensions']) or '—'}")
        if row["missing"]:
            print(f"      identical: {', '.join(row['missing'])}")
    weakest = min((r["distance"] for r in rows), default=0)
    floor = int(baseline.get("min_pairwise_distance", 0))
    if weakest < floor:
        failures.append(f"edition identity shrank: weakest pair differs on {weakest} dimensions, baseline {floor}")
        print(f"  FAIL weakest pair {weakest} < baseline {floor}")
    else:
        print(f"  PASS weakest pair differs on {weakest} dimension(s), baseline {floor}")

    if failures:
        print(f"\nFAIL — {len(failures)} theme-integrity problem(s)")
        return 1
    print("\nPASS — protected sources untouched and no eligible pair collapsed below the baseline")
    print("Not proven here: that any edition looks good, or that it looks the same on a device.")
    return 0


def main(argv: list[str]) -> int:
    if "--write" in argv:
        reason = argv[argv.index("--reaffirm") + 1] if "--reaffirm" in argv and len(argv) > argv.index("--reaffirm") + 1 else None
        return _write_baseline(reason)
    if "--identity" in argv:
        matrix = identity()
        for edition in BUILDERS:
            row = matrix[edition]
            print(f"{edition:<8} nav={row['nav']:<12} screens={row['screens']:<3} "
                  f"colours={len(row['colours']):<3} radii={len(row['radii']):<3} "
                  f"fonts={len(row['fonts']):<3} motion={len(row['motion']):<3} alpha={len(row['alpha'])}")
            print(f"         radii={','.join(row['radii']) or '—'}")
        print()
        for row in pairwise(matrix):
            print(f"{row['pair']:<18} {row['distance']}/{len(DIMENSIONS)} differs: {', '.join(row['dimensions'])}")
        return 0
    if "--json" in argv:
        print(json.dumps({"protected": protected_snapshot(), "identity": identity(), "pairs": pairwise(identity())}, indent=2))
        return 0
    return _verify()


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
