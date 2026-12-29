#!/usr/bin/env python3
"""Find the defects I keep finding by hand, so every batch starts from a list instead of a hunch.

    python3 scripts/audit.py            # summary
    python3 scripts/audit.py --full     # every hit
    python3 scripts/audit.py --write    # also write docs/audit-latest.md

Checks, in the order that matters for data safety:

  A  untranslated keys        values/ keys missing from values-hi / -ur / -ru
  B  hardcoded UI copy        user-facing strings built in data/domain/platform instead of res/
  C  dead public functions    fun/val with no call site outside its own file (CsvExporter was one)
  D  swallowed failures       runCatching … getOrNull() in cloud/backup with no log or status write
  E  standing-rule violations destructive migration, empty catch, guest mode

Not a compiler and not a replacement for one: it cannot see types, only text.
"""
from __future__ import annotations

import argparse
import collections
import pathlib
import re
import sys

MAIN = pathlib.Path("app/src/main/java")
RES = pathlib.Path("app/src/main/res")
PKG_ROOT = "in.evorez.executing"

FUNC = re.compile(r"^\s*(?:public |internal )?(?:suspend )?fun\s+(?:<[^>]+>\s+)?`?([A-Za-z_]\w*)`?\s*\(")
VAL = re.compile(r"^\s*(?:public |internal )?val\s+([A-Za-z_]\w*)\s*[:=]")
# Any assignment to something named …Message / …Label / …Title / …Text that starts with a capital
# and is long enough to be a sentence. The first version only caught the bare names, which is why it
# reported zero sites while CloudBackupWorker was full of hardcoded status copy.
# Any assignment to something named …Message / …Label / …Title / …Text that starts with a capital.
# The first version matched only the bare names, so it reported zero sites while CloudBackupWorker
# was full of hardcoded status copy.
UI_PROP = re.compile(
    r"\b\w*(?:Message|Label|Title|Subtitle|Summary|Text|Hint|Description)\s*=\s*\"([A-Z][^\"\n]{7,})\""
)



PKG_PATH = MAIN / PKG_ROOT.replace(".", "/")


def kt_files(*dirs: str) -> list[pathlib.Path]:
    """Paths are relative to the package root, not to app/src/main/java - the first version globbed
    app/src/main/java/data, found nothing, and cheerfully reported zero defects."""
    out: list[pathlib.Path] = []
    for d in dirs:
        out.extend((PKG_PATH / d).rglob("*.kt"))
    return sorted(set(out))


def string_keys(path: pathlib.Path) -> dict[str, str]:
    if not path.exists():
        return {}
    return dict(re.findall(r'<string name="([^"]+)"[^>]*>(.*?)</string>', path.read_text(), re.S))


def check_translations() -> dict:
    base = string_keys(RES / "values/strings.xml")
    usage = collections.Counter()
    for f in kt_files("."):
        usage.update(re.findall(r"R\.string\.([A-Za-z0-9_]+)", f.read_text(errors="ignore")))
    rows = {}
    for code in ("hi", "ur", "ru"):
        have = set(string_keys(RES / f"values-{code}/strings.xml"))
        missing = [k for k in base if k not in have]
        missing.sort(key=lambda k: -usage.get(k, 0))
        rows[code] = missing
    return {"base": len(base), "missing": rows, "usage": usage}



def check_placeholder_parity() -> list[tuple[str, str, str, str]]:
    """A translated string must keep exactly the format specifiers its English original has.

    A missing %1$d is a runtime crash, not a cosmetic bug, so this is checked for every key
    in every locale rather than sampled.
    """
    pat = re.compile(r"%(\d+\$)?[sdif]")
    base = string_keys(RES / "values/strings.xml")
    bad = []
    for code in ("hi", "ur", "ru"):
        for key, value in string_keys(RES / f"values-{code}/strings.xml").items():
            if key not in base:
                continue
            expected = sorted(pat.findall(base[key]))
            actual = sorted(pat.findall(value))
            if expected != actual:
                bad.append((code, key, ",".join(expected) or "-", ",".join(actual) or "-"))
    return bad


def check_hardcoded_copy() -> list[tuple[str, int, str]]:
    hits = []
    for f in kt_files("data", "domain", "platform", "widget"):
        for i, line in enumerate(f.read_text(errors="ignore").splitlines(), 1):
            if line.lstrip().startswith(("//", "*", "/*")):
                continue
            m = UI_PROP.search(line)
            if m:
                hits.append((str(f.relative_to(MAIN)), i, m.group(1)))
    return hits


def check_dead_functions() -> list[tuple[str, str]]:
    """Functions whose name appears exactly once in the whole tree: their own declaration.

    The first version treated every constant as a function and every same-file use as a call site,
    which produced 2,151 "candidates" and zero signal. This one only looks at `fun`, and counts the
    declaration itself as one occurrence.
    """
    decls: dict[str, pathlib.Path] = {}
    for f in kt_files("data", "domain", "platform", "widget"):
        for line in f.read_text(errors="ignore").splitlines():
            m = FUNC.match(line)
            if m and not line.lstrip().startswith(("//", "*", "@")):
                decls.setdefault(m.group(1), f)
    corpus = {f: f.read_text(errors="ignore") for f in kt_files(".")}
    dead = []
    for name, owner in sorted(decls.items()):
        if len(name) < 5:
            continue
        total = sum(len(re.findall(rf"\b{re.escape(name)}\b", text)) for text in corpus.values())
        if total <= 1:
            dead.append((str(owner.relative_to(PKG_PATH)), name))
    return dead


def check_swallowed() -> tuple[list[tuple[str, int]], list[tuple[str, int, str]]]:
    """Sites where a failure is swallowed with no trace.

    A site is acknowledged (and moved to the second list) when the code, or one of the two lines
    above it, carries `swallow-ok: <reason>`. That forces the reviewer to write down *why* the
    failure is harmless instead of hoping nobody notices — added 2026-12-24.
    """
    hits: list[tuple[str, int]] = []
    acknowledged: list[tuple[str, int, str]] = []
    for f in kt_files("data/cloud", "data/backup", "data/workspace"):
        lines = f.read_text(errors="ignore").splitlines()
        for i, line in enumerate(lines):
            if "runCatching" not in line:
                continue
            window = "\n".join(lines[i:i + 3])
            if "getOrNull()" not in window and "getOrElse" not in window:
                continue
            if "Log." in window or "lastCloudStatus" in window or "statusMessage" in window:
                continue
            note = ""
            for back in (0, 1, 2):
                if i - back >= 0 and "swallow-ok:" in lines[i - back]:
                    note = lines[i - back].split("swallow-ok:", 1)[1].strip()
                    break
            if note:
                acknowledged.append((str(f.relative_to(MAIN)), i + 1, note))
            else:
                hits.append((str(f.relative_to(MAIN)), i + 1))
    return hits, acknowledged


def check_rules() -> list[tuple[str, int, str]]:
    hits = []
    for f in kt_files("."):
        for i, line in enumerate(f.read_text(errors="ignore").splitlines(), 1):
            if "fallbackToDestructiveMigration(" in line and not line.lstrip().startswith("//"):
                hits.append((str(f.relative_to(MAIN)), i, "destructive migration"))
            if re.search(r"catch\s*\([^)]*\)\s*\{\s*\}", line):
                hits.append((str(f.relative_to(MAIN)), i, "empty catch"))
            if re.search(r"\bGuestMode\b|\bguestMode\b", line) and not line.lstrip().startswith("//"):
                hits.append((str(f.relative_to(MAIN)), i, "guest mode (forbidden by rule)"))
    return hits


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--full", action="store_true")
    ap.add_argument("--write", action="store_true")
    a = ap.parse_args()

    tr = check_translations()
    copy = check_hardcoded_copy()
    dead = check_dead_functions()
    placeholders = check_placeholder_parity()
    swallowed, swallowed_ok = check_swallowed()
    rules = check_rules()

    report = [f"# Static audit — {tr['base']} string keys, {len(list(kt_files('.')))} Kotlin files", ""]

    report.append("## A. Translations")
    for code, missing in tr["missing"].items():
        report.append(f"- `values-{code}`: {len(missing)} of {tr['base']} keys missing "
                      f"({100 * (tr['base'] - len(missing)) // max(tr['base'], 1)}% done)")
    top = tr["missing"]["hi"][:15]
    if top:
        report.append("- next keys by call-site count: " + ", ".join(f"`{k}`" for k in top))

    report.append("\n## B. Hardcoded user-facing copy outside res/")
    report.append(f"- {len(copy)} site(s)")
    for f, i, text in (copy if a.full else copy[:12]):
        report.append(f"  - `{f}:{i}` — \"{text[:70]}\"")

    report.append("\n## C. Public functions with no call site")
    report.append(f"- {len(dead)} candidate(s)")
    for f, name in (dead if a.full else dead[:15]):
        report.append(f"  - `{name}` in `{f}`")

    report.append("\n## D. Swallowed failures (cloud/backup/workspace)")
    report.append(f"- {len(swallowed)} site(s)")
    for f, i in (swallowed if a.full else swallowed[:10]):
        report.append(f"  - `{f}:{i}`")
    if swallowed_ok:
        report.append(f"- {len(swallowed_ok)} reviewed-benign site(s) (`swallow-ok: <reason>`)")
        for f, i, note in (swallowed_ok if a.full else swallowed_ok[:10]):
            report.append(f"  - `{f}:{i}` — {note}")

    report.append("\n## F. Format-specifier parity in translations")
    report.append(f"- {len(placeholders)} mismatch(es)")
    for code, key, exp, act in placeholders[:20]:
        report.append(f"  - `{code}/{key}` — expected [{exp}], found [{act}]")

    report.append("\n## E. Standing-rule violations")
    report.append(f"- {len(rules)} site(s)")
    for f, i, why in rules:
        report.append(f"  - `{f}:{i}` — {why}")

    text = "\n".join(report) + "\n"
    print(text)
    if a.write:
        pathlib.Path("docs/audit-latest.md").write_text(text)
        print("wrote docs/audit-latest.md")
    return 0 if (not rules and not placeholders) else 1


if __name__ == "__main__":
    sys.exit(main())
