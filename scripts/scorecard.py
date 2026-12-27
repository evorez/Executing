#!/usr/bin/env python3
"""Turn the "what is our score" argument into arithmetic over the repo.

Every axis is a weighted list of indicators measured from source. Each indicator
scores 0..1 between two stated anchors, so the points a change is worth are
visible *before* the change is written, and a reviewer can disagree with a number
instead of with a vibe.

    python3 scripts/scorecard.py                  # this app
    python3 scripts/scorecard.py --gaps           # only what loses points
    python3 scripts/scorecard.py --root /tmp/nia  # calibrate on another codebase

The instrument is only worth reading if it is calibrated, so `--root` exists to
point it at a reference implementation. Anchors are set from Google's own
nowinandroid: a 240-file, 30-module Compose app that is the closest thing the
ecosystem has to a reference. If niA does not land near the top, the anchors are
wrong, not the app it is measuring.
"""
from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

SKIP = ("/.git/", "/build/", "/.claude/", "/docs/", "/.gradle/", "/node_modules/")


def skipped(p: Path) -> bool:
    """Paths arrive relative (`.claude/…`) or absolute; normalise before matching."""
    s = "/" + p.as_posix().removeprefix("./")
    return any(k in s for k in SKIP)


def kotlin(root: Path, kind: str) -> list[Path]:
    out = []
    for p in root.rglob("*.kt"):
        s = p.as_posix()
        if skipped(p):
            continue
        if f"/src/{kind}/" in s:
            out.append(p)
    return out


def text(p: Path) -> str:
    return p.read_text(errors="ignore") if p.exists() else ""


def scan(root: Path) -> dict[str, float]:
    files = kotlin(root, "main")
    tests = kotlin(root, "test")
    atests = kotlin(root, "androidTest")
    bodies = [text(f) for f in files]
    joined = "\n".join(bodies)
    lines = [b.count("\n") + 1 for b in bodies]

    # a ViewModel is found by declaration, not by filename convention
    vm_funs = 0
    for b in bodies:
        if not re.search(r"class \w*(ViewModel|Presenter|StateHolder)\b", b):
            continue
        vm_funs = max(vm_funs, len(re.findall(r"^\s*(?:internal |private |public )?(?:suspend )?fun ", b, re.M)))

    res_dirs = [p for p in root.rglob("values") if "/src/main/res/" in p.as_posix() + "/"]
    translated = 0
    for d in root.rglob("values-*"):
        if "/src/main/res/" in d.as_posix() + "/" and d.is_dir() and not re.search(r"values-(night|v\d+)", d.name):
            translated += 1

    gradle = "\n".join(text(p) for p in root.rglob("build.gradle.kts") if not skipped(p))
    manifests = "\n".join(text(p) for p in root.rglob("AndroidManifest.xml") if "/src/main/" in p.as_posix())
    return {
        "files": len(files),
        "lines": sum(lines),
        "over_800": sum(1 for n in lines if n > 800),
        "max_file": max(lines) if lines else 0,
        "vm_funs": vm_funs,
        "unit_tests": sum(t.count("@Test") for t in map(text, tests)),
        "instrumented_tests": sum(t.count("@Test") for t in map(text, atests)),
        "coverage_tooling": float(("kover" in gradle) or ("jacoco" in gradle)),
        "text_literals": len(re.findall(r'Text\("[A-Za-z]', joined)),
        "a11y_literals": len(re.findall(r'contentDescription\s*=\s*"[A-Za-z]', joined)),
        "a11y_null": len(re.findall(r"contentDescription\s*=\s*null", joined)),
        "translated_locales": translated,
        "a11y_tests": sum(1 for t in map(text, tests + atests) if "contentDescription" in t or "semantics" in t),
        "bangs": joined.count("!!"),
        "run_catching": joined.count("runCatching"),
        "on_failure": joined.count("onFailure"),
        "items_no_key": len(re.findall(r"items\((?![^)\n]*key)", joined)),
        "select_star": len(re.findall(r"SELECT \*", joined)),
        "exported": len(re.findall(r'android:exported="true"', manifests)),
        "exports_unjustified": len([
            1 for blk in re.findall(r'<(?:activity|service|receiver|provider)\b[^>]*?android:exported="true"[^>]*?/?>', manifests, re.S)
            if not re.search(r"Widget|Tile|Alias|Share|MainActivity|Configure|Glance", blk)
        ]),
        "backup_leak": float(
            'android:allowBackup="true"' in manifests
            and not all(f'exclude domain="{d}"' in manifests or "dataExtractionRules" in manifests
                        for d in ("database", "sharedpref", "file", "root"))
        ),
        "baseline_profile": float(bool([
            q for q in root.rglob("*baseline-prof*") if not skipped(q)])),
        "report_drawn": joined.count("ReportDrawn"),
        "lint_config": (0.0 if "abortOnError = false" in gradle
                        else 1.0 if re.search(r"lint \{", gradle) else 0.5),
        "style_tooling": float(any(k in gradle for k in ("ktlint", "spotless", "detekt"))),
        "previews": joined.count("@Preview"),
        "composables": joined.count("@Composable"),
        "todos": len(re.findall(r"TODO\(|FIXME", joined)),
        "modules": len([p for p in root.rglob("build.gradle.kts") if not skipped(p)]),
    } | {
        "big_file_share": sum(1 for n in lines if n > 800) / max(len(files), 1),
        "tests_per_kloc": sum(t.count("@Test") for t in map(text, tests)) / max(sum(lines) / 1000, 1),
        "silent_failure_share": 1 - (joined.count("onFailure") / max(joined.count("runCatching"), 1)),
        "preview_share": joined.count("@Preview") / max(joined.count("@Composable"), 1),
    }


def up(value: float, best: float, worst: float = 0.0) -> float:
    return 0.0 if best == worst else max(0.0, min(1.0, (value - worst) / (best - worst)))


def down(value: float, best: float, worst: float) -> float:
    return 0.0 if best == worst else max(0.0, min(1.0, (worst - value) / (worst - best)))


def axes(m: dict[str, float]) -> list[tuple[str, list[tuple[str, float, float, str]]]]:
    return [
        ("Architecture", [
            ("largest file", 3, down(m["max_file"], 400, 3000), f"{m['max_file']} lines"),
            ("files over 800 lines", 3, down(m["big_file_share"], 0.0, 0.25), f"{m['over_800']}/{m['files']}"),
            ("functions in one ViewModel", 4, down(m["vm_funs"], 15, 150), f"{m['vm_funs']} in one class"),
        ]),
        ("Tests", [
            ("unit tests per 1k lines", 5, up(m["tests_per_kloc"], 8, 0.5), f"{m['tests_per_kloc']:.1f}"),
            ("coverage tooling", 2, m["coverage_tooling"], "kover/jacoco present"),
            ("instrumented/UI tests", 2, up(m["instrumented_tests"], 100, 0), f"{int(m['instrumented_tests'])}"),
            ("accessibility tests", 2, up(m["a11y_tests"], 8, 0), f"{int(m['a11y_tests'])}"),
        ]),
        ("Accessibility + i18n", [
            ("hardcoded UI copy", 4, down(m["text_literals"], 0, 800), f"{int(m['text_literals'])} literals"),
            ("TalkBack labels localized", 3, down(m["a11y_literals"], 0, 100), f"{int(m['a11y_literals'])} literals"),
            ("locales translated", 2, up(m["translated_locales"], 2, 0), f"{int(m['translated_locales'])}"),
            ("descriptions triaged", 2, down(m["a11y_null"], 0, 600), f"{int(m['a11y_null'])} nulls"),
        ]),
        ("Correctness", [
            ("silent failure share", 3, down(m["silent_failure_share"], 0.25, 1.0), f"{m['on_failure']} onFailure / {m['run_catching']} runCatching"),
            ("force unwraps per 1k lines", 2, down(m["bangs"] / max(m["lines"] / 1000, 1), 0.05, 0.8), f"{m['bangs']/max(m['lines']/1000,1):.2f}/kloc"),
            ("unkeyed lazy items", 2, down(m["items_no_key"], 0, 40), f"{int(m['items_no_key'])}"),
            ("known-gap markers", 1, down(m["todos"], 0, 20), f"{int(m['todos'])}"),
        ]),
        ("Performance", [
            ("baseline profile", 4, m["baseline_profile"], "present / absent"),
            ("fully-drawn reporting", 2, up(m["report_drawn"], 6, 0), f"{int(m['report_drawn'])} sites"),
        ]),
        ("Data", [
            ("SELECT * in DAOs", 3, down(m["select_star"], 0, 120), f"{int(m['select_star'])}"),
        ]),
        ("Security", [
            ("unjustified exported components", 3, down(m["exports_unjustified"], 0, 20), f"{int(m['exports_unjustified'])} of {int(m['exported'])}"),
            ("backup data leak", 2, 1.0 - m["backup_leak"], "allowBackup with exclusions"),
        ]),
        ("Build + UI engineering", [
            ("lint gate", 3, m["lint_config"], "configured / AGP default"),
            ("style tooling", 2, m["style_tooling"], "ktlint/spotless/detekt"),
            ("preview coverage", 2, up(m["preview_share"], 0.15, 0.0), f"{m['previews']}/{m['composables']}"),
        ]),
    ]


def report(root: Path, gaps: bool) -> float:
    m = scan(root)
    total_w = total_e = 0.0
    rows = []
    for name, inds in axes(m):
        w = sum(i[1] for i in inds)
        e = sum(i[1] * i[2] for i in inds)
        total_w += w
        total_e += e
        rows.append((name, 10 * e / w, [(i, i[1] * (1 - i[2])) for i in inds]))
    print(f"\n{root}  —  {m['files']} files, {m['lines']:,} lines, {m['modules']} gradle module(s)")
    print(f"{'axis':26s} score")
    for name, score, _ in rows:
        print(f"{name:26s} {score:5.1f}")
    overall = 10 * total_e / total_w
    print(f"{'OVERALL':26s} {overall:5.1f}")
    if gaps:
        flat = [(name, ind, cost) for name, _, lost in rows for ind, cost in lost if cost > 0.05]
        for name, ind, cost in sorted(flat, key=lambda r: -r[2])[:12]:
            print(f"  -{cost:4.1f}  {name:22s} {ind[0]:38s} {ind[3]}")
    return overall


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--gaps", action="store_true")
    ap.add_argument("--root", type=Path, default=Path("."))
    ap.add_argument("--compare", type=Path, help="second codebase to print side by side")
    args = ap.parse_args()
    mine = report(args.root, args.gaps)
    if args.compare:
        theirs = report(args.compare, False)
        print(f"\ncalibration delta: {mine:.1f} vs reference {theirs:.1f}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
