#!/usr/bin/env python3
"""Local pre-push gate for this repo.

The agent sandbox has no Android SDK and CI is expensive, so this script catches
the classes of mistake a compiler or reviewer would catch later:

  1. unbalanced braces / parentheses in every changed Kotlin file
  2. references to type/function symbols that the working diff deleted
  3. duplicate top-level declarations with the same name and arity
  4. `!!` left in backup / restore / onboarding / billing paths
  5. unkeyed Compose lazy `items(` / `itemsIndexed(`
  6. `Color.Transparent` gradient stops (grey banding)
  7. the quality bar (scripts/quality_bar.py) over the whole app

Usage:
    python3 scripts/preflight.py            # working tree vs HEAD
    python3 scripts/preflight.py --staged   # staged diff only
Exit code 1 if any hard check fails.
"""
from __future__ import annotations

import argparse
import re
import subprocess
import sys
from pathlib import Path

KT = sorted(Path("app/src").rglob("*.kt"))
CRITICAL = ("backup", "restore", "onboarding", "billing")

TYPE_KW = r"(?:data\s+|sealed\s+|abstract\s+|open\s+|enum\s+|annotation\s+|value\s+)*"
MODS = r"(?:internal\s+|private\s+|public\s+|protected\s+|expect\s+|actual\s+|inline\s+|suspend\s+|const\s+|lateinit\s+)*"

DECL_RE = re.compile(
    rf"^\s*{MODS}{TYPE_KW}(?:class|object|interface|typealias)\s+`?([A-Za-z_]\w*)`?", re.M
)
FUN_RE = re.compile(rf"^\s*{MODS}fun\s+(?:<[^>]+>\s*)?(?:[\w.]+\.)?`?([A-Za-z_]\w*)`?", re.M)


def git(*args: str) -> str:
    return subprocess.run(["git", *args], capture_output=True, text=True).stdout


def changed_files(staged: bool) -> list[Path]:
    flag = ["--cached"] if staged else []
    tracked = git("diff", "--name-only", *flag, "--diff-filter=ACMR").split()
    untracked = [] if staged else git("ls-files", "--others", "--exclude-standard").split()
    return [Path(p) for p in tracked + untracked if p.endswith(".kt") and Path(p).exists()]


def deleted_symbols(staged: bool) -> set[str]:
    """Types and functions removed by the diff; locals (indent >= 8) never count."""
    flag = ["--cached"] if staged else []
    out: set[str] = set()
    for line in git("diff", *flag, "-U0").splitlines():
        if not line.startswith("-") or line.startswith("---"):
            continue
        body = line[1:]
        if len(body) - len(body.lstrip(" ")) >= 8:
            continue
        m = re.match(rf"^ {{0,4}}{MODS}{TYPE_KW}(?:class|object|interface|typealias)\s+`?([A-Za-z_]\w*)`?", body)
        if m:
            out.add(m.group(1))
            continue
        m = re.match(rf"^ {{0,4}}{MODS}fun\s+(?:<[^>]+>\s*)?(?:[\w.]+\.)?`?([A-Za-z_]\w*)`?", body)
        if m:
            out.add(m.group(1))
    return out


def strip_literals(text: str) -> str:
    """Drop comments and string/char literals so their brackets do not skew counts."""
    text = re.sub(r'"""(?:.|\n)*?"""', '""', text)
    text = re.sub(r'"(?:\\.|[^"\\\n])*"', '""', text)
    text = re.sub(r"'(?:\\.|[^'\\\n])+'", "''", text)
    text = re.sub(r"/\*(?:.|\n)*?\*/", "", text)
    return re.sub(r"//[^\n]*", "", text)


def declared_now() -> tuple[set[str], set[str]]:
    types: set[str] = set()
    funs: set[str] = set()
    for f in KT:
        text = f.read_text(errors="ignore")
        types.update(DECL_RE.findall(text))
        funs.update(FUN_RE.findall(text))
    return types, funs


def check_balance(files: list[Path]) -> list[str]:
    problems = []
    for f in files:
        t = strip_literals(f.read_text(errors="ignore"))
        b, p = t.count("{") - t.count("}"), t.count("(") - t.count(")")
        if b or p:
            problems.append(f"{f}: braces {b:+d}, parens {p:+d}")
    return problems


def check_dangling(names: set[str], files: list[Path]) -> list[str]:
    if not names:
        return []
    types, funs = declared_now()
    alive = types | funs
    missing = sorted(n for n in names if n not in alive and len(n) >= 5)
    problems = []
    for name in missing:
        pattern = re.compile(rf"\b{re.escape(name)}\b")
        for f in KT:
            hits = len(pattern.findall(f.read_text(errors="ignore")))
            if hits:
                problems.append(f"{f}: still references deleted `{name}` ({hits}x)")
    return problems


def check_duplicates(files: list[Path]) -> list[str]:
    seen: dict[tuple[str, int], Path] = {}
    problems = []
    for f in KT:
        text = f.read_text(errors="ignore")
        for m in re.finditer(r"^(?:internal |private )?(?:suspend )?fun (?:[\w.]+\.)?(\w+)\(([^)]*)\)", text, re.M):
            name, params = m.group(1), m.group(2)
            arity = len([p for p in params.split(",") if p.strip()])
            key = (name, arity)
            if key in seen and seen[key] != f:
                problems.append(f"`{name}/{arity}` declared in both {seen[key].name} and {f.name}")
            seen.setdefault(key, f)
    return problems


def check_critical_bangs(files: list[Path]) -> list[str]:
    """Delta-based: only new `!!` in critical paths blocks a push."""
    problems = []
    for f in files:
        if not any(k in str(f) for k in CRITICAL):
            continue
        before = len([l for l in head_text(f).splitlines() if "!!" in strip_literals(l)])
        now = len([l for l in f.read_text(errors="ignore").splitlines() if "!!" in strip_literals(l)])
        if now > before:
            problems.append(f"{f}: {now - before} new `!!` in a critical path (was {before}, now {now})")
    return problems


def head_text(f: Path) -> str:
    """Version of `f` at HEAD; empty when the file is new."""
    return git("show", f"HEAD:{f.as_posix()}")


def count_unkeyed(text: str) -> list[int]:
    return [text.count("\n", 0, m.start()) + 1
            for m in re.finditer(r"\b(items|itemsIndexed)\((?![^\n]*(?:key\s*=|key =))", text)]


def check_unkeyed_items(files: list[Path]) -> list[str]:
    """Delta-based: pre-existing unkeyed items in a touched file are not our debt."""
    problems = []
    for f in files:
        text = f.read_text(errors="ignore")
        before = len(count_unkeyed(head_text(f)))
        hits = count_unkeyed(text)
        if len(hits) > before:
            problems.append(f"{f}: {len(hits) - before} new unkeyed lazy `items(` (was {before}, now {len(hits)})")
    return problems


def gradient_stops(text: str) -> list[str]:
    """Gradient arguments that fade a real colour into transparent black -> grey banding."""
    out = []
    for m in re.finditer(r"(?:Brush\.\w+Gradient|listOf)\(\s*(?:listOf\()?", text):
        close = text.find(")", m.end())
        window = text[m.start(): m.end() + 300]
        if "Color.Transparent" not in window:
            continue
        inner = window[window.find("listOf(") :]
        inner = inner[: inner.find(")")] if "listOf(" in inner else window
        stops = [s.strip() for s in inner.split(",") if s.strip()]
        real = [s for s in stops if "Transparent" not in s and s.startswith(("Color", "palette", "colors", "0x"))]
        if real and "Transparent" in inner:
            out.append(window.splitlines()[0].strip())
    return out


def check_transparent_gradients(files: list[Path]) -> list[str]:
    problems = []
    for f in files:
        text = f.read_text(errors="ignore")
        before = len(gradient_stops(head_text(f)))
        hits = gradient_stops(text)
        if len(hits) > before:
            problems.append(f"{f}: {len(hits) - before} new colour->Color.Transparent gradient stop (grey banding)")
    return problems


def run_quality_bar() -> tuple[bool, str]:
    proc = subprocess.run([sys.executable, "scripts/quality_bar.py"], capture_output=True, text=True)
    return proc.returncode == 0, (proc.stdout + proc.stderr).strip()


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--staged", action="store_true")
    args = ap.parse_args()

    files = changed_files(args.staged)
    names = deleted_symbols(args.staged)
    if not files:
        print("preflight — no changed Kotlin files; running quality bar only\n")
    else:
        print(f"preflight — {len(files)} changed Kotlin file(s), {len(names)} deleted symbol(s)\n")

    checks = [
        ("brace/paren balance", check_balance(files)),
        ("references to deleted symbols", check_dangling(names, files)),
        ("duplicate declarations", check_duplicates(files)),
        ("!! in critical paths", check_critical_bangs(files)),
        ("unkeyed lazy items", check_unkeyed_items(files)),
        ("gradient stops", check_transparent_gradients(files)),
    ]
    failed = 0
    for label, problems in checks:
        if problems:
            failed += 1
            print(f"✗ {label} ({len(problems)})")
            for p in problems[:15]:
                print(f"    {p}")
        else:
            print(f"✓ {label}")

    ok, out = run_quality_bar()
    print("\nquality bar (whole app):")
    for line in out.splitlines():
        print(f"    {line}")
    if not ok:
        failed += 1

    print()
    if failed:
        print(f"FAIL — {failed} check(s) failing")
        return 1
    print("PASS — safe to push")
    return 0


if __name__ == "__main__":
    sys.exit(main())
