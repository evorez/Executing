#!/usr/bin/env python3
"""Turn the "what is our score" argument into arithmetic over the repo.

Every axis is a weighted list of indicators measured from source. Each indicator
scores 0..1 against a stated target, so the points a change is worth are visible
*before* the change is written, and a reviewer can disagree with a number instead
of with a vibe.

    python3 scripts/scorecard.py            # table + shortfall per indicator
    python3 scripts/scorecard.py --gaps     # only the indicators that lose points

Thresholds are deliberately conservative: an indicator reaches 1.0 only when the
work is finished (zero hardcoded copy, coverage actually measured, and so on).
Partial credit is linear, so 7.2 means "seven axes worth of work, each ~70% done",
not "good enough".
"""
from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

SRC = Path("app/src/main/java")
TEST = Path("app/src/test")
ANDROID_TEST = Path("app/src/androidTest")
RES = Path("app/src/main/res")
MANIFEST = Path("app/src/main/AndroidManifest.xml")
GRADLE = Path("app/build.gradle.kts")


def kt(root: Path) -> list[Path]:
    return sorted(root.rglob("*.kt")) if root.exists() else []


def text(p: Path) -> str:
    return p.read_text(errors="ignore") if p.exists() else ""


def scan() -> dict[str, float]:
    files = kt(SRC)
    bodies = [text(f) for f in files]
    joined = "\n".join(bodies)
    lines = [b.count("\n") + 1 for b in bodies]
    total_lines = sum(lines)

    tests = [text(f) for f in kt(TEST)]
    atests = [text(f) for f in kt(ANDROID_TEST)]
    res_values = [p.name for p in RES.iterdir() if p.is_dir() and p.name.startswith("values")]

    m = {
        "files": len(files),
        "lines": total_lines,
        "over_800": sum(1 for n in lines if n > 800),
        "max_file": max(lines) if lines else 0,
        "unit_tests": sum(t.count("@Test") for t in tests),
        "instrumented_tests": sum(t.count("@Test") for t in atests),
        "compose_tests": sum(1 for t in tests + atests if "createComposeRule" in t),
        "coverage_tooling": float(
            ("jacoco" in text(GRADLE)) or ("kover" in text(GRADLE))
        ),
        "text_literals": len(re.findall(r'Text\("[A-Za-z]', joined)),
        "a11y_literals": len(re.findall(r'contentDescription\s*=\s*"[A-Za-z]', joined)),
        "a11y_null": len(re.findall(r"contentDescription\s*=\s*null", joined)),
        "translated_locales": len([n for n in res_values if n not in ("values", "values-night", "values-v31", "values-night-v31")]),
        "a11y_tests": sum(1 for t in tests + atests if "contentDescription" in t or "semantics" in t),
        "bangs": joined.count("!!"),
        "run_catching": joined.count("runCatching"),
        "on_failure": joined.count("onFailure"),
        "items_no_key": len(re.findall(r"items\((?![^)\n]*key)", joined)),
        "select_star": len(re.findall(r"SELECT \*", joined)),
        # an export is fine when the platform needs it: launcher aliases, widget receivers,
        # share targets and tile services. Anything else is an unaudited doorway.
        "exported": len(re.findall(r'android:exported="true"', text(MANIFEST))),
        "exports_unjustified": len([
            1 for blk in re.findall(
                r'<(?:activity|service|receiver|provider)\b[^>]*?android:exported="true"[^>]*?/?>',
                text(MANIFEST), re.S)
            if not re.search(r"Widget|Tile|Alias|Share|MainActivity|Configure|Glance", blk)
        ]),
        # allowBackup only matters if real data escapes: check the rule files, not the flag
        "backup_leak": float(
            'android:allowBackup="true"' in text(MANIFEST)
            and not all(
                f'exclude domain="{d}"' in text(Path("app/src/main/res/xml/backup_rules.xml"))
                for d in ("database", "sharedpref", "file", "root")
            )
        ),
        "baseline_profile": float(
            any("baseline-prof" in p.name for p in Path("app").rglob("*baseline*"))
        ),
        "report_drawn": joined.count("ReportDrawn"),
        "lint_config": (0.0 if "abortOnError = false" in text(GRADLE)
                        else 1.0 if re.search(r"lint \{", text(GRADLE)) else 0.5),
        "style_tooling": float(
            any(k in text(GRADLE) for k in ("ktlint", "spotless", "detekt"))
        ),
        "previews": joined.count("@Preview"),
        "composables": joined.count("@Composable"),
        "vm_funs": len(re.findall(
            r"^\s*(?:internal |private |public )?(?:suspend )?fun ",
            text(SRC / "in/evorez/executing/ui/ExecutingViewModel.kt"), re.M)),
        "todos": len(re.findall(r"TODO\(|FIXME", joined)),
    }
    m["big_file_share"] = m["over_800"] / max(m["files"], 1)
    m["tests_per_kloc"] = m["unit_tests"] / max(m["lines"] / 1000, 1)
    m["silent_failure_share"] = 1 - (m["on_failure"] / max(m["run_catching"], 1))
    m["preview_share"] = m["previews"] / max(m["composables"], 1)
    return m


def up(value: float, best: float, worst: float = 0.0) -> float:
    """Higher is better, linear between anchors."""
    if best == worst:
        return 0.0
    return max(0.0, min(1.0, (value - worst) / (best - worst)))


def down(value: float, best: float, worst: float) -> float:
    """Lower is better, linear between anchors."""
    if best == worst:
        return 0.0
    return max(0.0, min(1.0, (worst - value) / (worst - best)))


def axes(m: dict[str, float]) -> list[tuple[str, list[tuple[str, float, float, str]]]]:
    """(axis, [(indicator, weight, score 0..1, measurement)]). Anchors are stated inline."""
    return [
        ("Architecture", [
            ("largest file", 3, down(m["max_file"], 800, 5000), f"{m['max_file']} lines"),
            ("files over 800 lines", 3, down(m["big_file_share"], 0.0, 0.5), f"{m['over_800']}/{m['files']}"),
            ("god-ViewModel decomposition", 4, down(m["vm_funs"], 20, 250), f"{m['vm_funs']} functions in one class"),
            ("average file size", 2, down(m["lines"] / max(m["files"], 1), 150, 800), f"{m['lines'] / max(m['files'], 1):.0f} lines/file"),
        ]),
        ("Tests", [
            ("coverage tooling", 4, m["coverage_tooling"], "no jacoco/kover"),
            ("unit tests per 1k lines", 3, up(m["tests_per_kloc"], 12, 0), f"{m['tests_per_kloc']:.1f}"),
            ("instrumented/UI tests", 2, up(m["instrumented_tests"], 150, 0), f"{int(m['instrumented_tests'])}"),
            ("accessibility tests", 2, up(m["a11y_tests"], 10, 0), f"{int(m['a11y_tests'])}"),
        ]),
        ("Accessibility + i18n", [
            ("hardcoded UI copy", 4, down(m["text_literals"], 0, 2000), f"{int(m['text_literals'])} literals"),
            ("TalkBack labels localized", 3, down(m["a11y_literals"], 0, 150), f"{int(m['a11y_literals'])} literals"),
            ("locales translated", 2, up(m["translated_locales"], 3, 0), f"{int(m['translated_locales'])} beyond default"),
            ("descriptions triaged", 2, down(m["a11y_null"], 0, 900), f"{int(m['a11y_null'])} nulls unaudited"),
        ]),
        ("Correctness", [
            ("silent failure share", 3, down(m["silent_failure_share"], 0.30, 1.0), f"{m['on_failure']} onFailure / {m['run_catching']} runCatching"),
            ("force unwraps", 2, down(m["bangs"], 0, 100), f"{int(m['bangs'])}"),
            ("unkeyed lazy items", 2, down(m["items_no_key"], 0, 40), f"{int(m['items_no_key'])}"),
            ("known-gap markers", 1, down(m["todos"], 0, 20), f"{int(m['todos'])} TODO/FIXME"),
        ]),
        ("Performance", [
            ("baseline profile", 4, m["baseline_profile"], "absent (Google: 15-30% startup)"),
            ("fully-drawn reporting", 2, up(m["report_drawn"], 10, 0), f"{int(m['report_drawn'])} sites"),
        ]),
        ("Data", [
            ("SELECT * in DAOs", 3, down(m["select_star"], 0, 300), f"{int(m['select_star'])}"),
        ]),
        ("Security", [
            ("unjustified exported components", 3, down(m["exports_unjustified"], 0, 20), f"{int(m['exports_unjustified'])} of {int(m['exported'])} exports need a second look"),
            ("backup data leak", 2, 1.0 - m["backup_leak"], "allowBackup=true with every domain excluded"),
        ]),
        ("Build + UI engineering", [
            ("lint gate", 3, m["lint_config"], "no lint { } block"),
            ("style tooling", 2, m["style_tooling"], "no ktlint/spotless/detekt"),
            ("preview coverage", 2, up(m["preview_share"], 0.25, 0.0), f"{m['previews']}/{m['composables']} composables"),
        ]),
    ]


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--gaps", action="store_true")
    args = ap.parse_args()

    m = scan()
    total_w = total_e = 0.0
    rows = []
    for name, inds in axes(m):
        w = sum(i[1] for i in inds)
        e = sum(i[1] * i[2] for i in inds)
        total_w += w
        total_e += e
        rows.append((name, 10 * e / w, [(i, i[1] * (1 - i[2])) for i in inds]))

    print("scorecard — measured from source, not asserted\n")
    print(f"{'axis':26s} score   lost")
    print("-" * 52)
    for name, score, lost in rows:
        print(f"{name:26s} {score:5.1f}   {sum(l[1] for l in lost):5.1f}")
    overall = 10 * total_e / total_w
    print("-" * 52)
    print(f"{'OVERALL':26s} {overall:5.1f}")

    if args.gaps:
        print("\nwhere the points go (weight x shortfall, worst first):")
        flat = [(name, ind, cost) for name, _, lost in rows for ind, cost in lost if cost > 0.05]
        for name, ind, cost in sorted(flat, key=lambda r: -r[2])[:14]:
            print(f"  {cost:4.1f}  {name:22s} {ind[0]:44s} {ind[3]}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
