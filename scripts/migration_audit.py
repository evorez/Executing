#!/usr/bin/env python3
"""Room schema-upgrade audit.

The app ships one SQLite database per Google account and must never lose a row during
an upgrade. This script proves, from source alone, the six things that make that true —
it does not need a device or a Gradle build:

  1. the migration chain is contiguous from v1 to the current version (no silent gap)
  2. every migration object is registered in ALL_MIGRATIONS (Room throws on a gap at runtime)
  3. every @Entity class is listed in @Database(entities = ...) (an unregistered entity is
     dropped on the next schema upgrade)
  4. nothing in the tree calls fallbackToDestructiveMigration* (that is data loss by design)
  5. exportSchema is on and room.schemaLocation is configured
  6. no migration performs an unguarded DROP TABLE / DELETE FROM

Usage: python3 scripts/migration_audit.py [--write]
Exit code 1 when any check fails.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

MAIN = Path(__file__).resolve().parents[1] / "app" / "src" / "main" / "java" / "in" / "evorez" / "executing"
DB_DIR = MAIN / "data" / "db"


def read(p: Path) -> str:
    return p.read_text(encoding="utf-8", errors="replace")


def strip_comments(src: str) -> str:
    src = re.sub(r"/\*.*?\*/", "", src, flags=re.S)
    return re.sub(r"//[^\n]*", "", src)


def main() -> int:
    db_file = DB_DIR / "ExecutingDatabase.kt"
    mig_file = DB_DIR / "DatabaseMigrations.kt"
    if not db_file.exists():
        print("FATAL: ExecutingDatabase.kt not found")
        return 1
    db_src = read(db_file)
    mig_src = read(mig_file) if mig_file.exists() else ""

    problems: list[str] = []
    report: list[str] = ["# Room migration audit", ""]

    # --- current version -------------------------------------------------------
    m = re.search(r"const val CURRENT_VERSION\s*=\s*(\d+)", db_src)
    current = int(m.group(1)) if m else None
    if current is None:
        problems.append("CURRENT_VERSION not found")
        current = 0

    # --- declared migrations ---------------------------------------------------
    declared = sorted({(int(a), int(b)) for a, b in re.findall(r":\s*Migration\(\s*(\d+)\s*,\s*(\d+)\s*\)", mig_src)})
    registered_block = ""
    mb = re.search(r"ALL_MIGRATIONS[^=]*=\s*arrayOf\((.*?)\)\s*", mig_src, flags=re.S)
    if mb:
        registered_block = mb.group(1)
    registered_names = set(re.findall(r"MIGRATION_(\d+)_(\d+)", registered_block))
    registered = sorted({(int(a), int(b)) for a, b in registered_names})
    named = {f"MIGRATION_{a}_{b}" for a, b in declared}
    missing_reg = sorted(named - {f"MIGRATION_{a}_{b}" for a, b in registered})
    orphan_reg = sorted({f"MIGRATION_{a}_{b}" for a, b in registered} - named)

    report += ["## 1-2. Migration chain", ""]
    report.append(f"Current schema version: **{current}**")
    report.append(f"Migrations declared: {len(declared)} · registered: {len(registered)}")
    expected = {(v, v + 1) for v in range(1, current)}
    gaps = sorted(expected - set(declared))
    extra = sorted(set(declared) - expected)
    if gaps:
        problems.append(f"migration gaps: {gaps}")
    if missing_reg:
        problems.append(f"declared but not registered: {missing_reg}")
    if orphan_reg:
        problems.append(f"registered but not declared: {orphan_reg}")
    if extra:
        problems.append(f"migrations outside the 1..{current} chain: {extra}")
    report.append("")
    report.append("| Step | Declared | Registered |")
    report.append("|---|---|---|")
    for a, b in sorted(set(declared) | set(registered)):
        report.append(f"| {a} → {b} | {'yes' if (a, b) in declared else 'no'} | {'yes' if (a, b) in registered else 'no'} |")
    report.append("")

    # --- entities --------------------------------------------------------------
    db_block = re.search(r"@Database\((.*?)\)\s*\n\s*@TypeConverters", db_src, flags=re.S)
    listed = set(re.findall(r"(\w+)::class", db_block.group(1) if db_block else ""))
    all_entities = set()
    for f in DB_DIR.glob("*.kt"):
        src = strip_comments(read(f))
        if "@Entity" not in src:
            continue
        for name in re.findall(r"class\s+(\w+)", src):
            all_entities.add(name)
    # keep only classes that actually follow an @Entity annotation
    annotated = set()
    for f in DB_DIR.glob("*.kt"):
        src = strip_comments(read(f))
        parts = src.split("@Entity")
        for chunk in parts[1:]:
            hit = re.search(r"class\s+(\w+)", chunk)
            if hit:
                annotated.add(hit.group(1))
    all_entities = annotated
    unlisted = sorted(all_entities - listed)
    report += ["## 3. Entities", "", f"Entity classes in `data/db`: {len(all_entities)} · listed in `@Database`: {len(listed)}", ""]
    if unlisted:
        problems.append(f"entity classes not registered in @Database: {unlisted}")
        report.append("**Not registered:** " + ", ".join(f"`{u}`" for u in unlisted))
    else:
        report.append("Every entity class is registered.")

    # --- destructive fallback --------------------------------------------------
    destructive = []
    for f in MAIN.rglob("*.kt"):
        src = strip_comments(read(f))
        if "fallbackToDestructiveMigration" in src:
            destructive.append(str(f.relative_to(MAIN)))
    report += ["", "## 4. Destructive fallback", ""]
    if destructive:
        problems.append(f"fallbackToDestructiveMigration used in {destructive}")
        report.append("**Found in:** " + ", ".join(f"`{d}`" for d in destructive))
    else:
        report.append("No `fallbackToDestructiveMigration*` call in the tree.")

    # --- schema export ---------------------------------------------------------
    gradle = Path(__file__).resolve().parents[1] / "app" / "build.gradle.kts"
    gsrc = read(gradle) if gradle.exists() else ""
    export_on = "exportSchema = true" in db_src
    schema_loc = re.search(r'room\.schemaLocation"\s*,\s*"([^"]+)"', gsrc)
    report += ["", "## 5. Schema export", "",
               f"- `exportSchema = true`: {'yes' if export_on else 'no'}",
               f"- `room.schemaLocation`: {schema_loc.group(1) if schema_loc else 'NOT SET'}"]
    if not export_on:
        problems.append("exportSchema is not true")
    if not schema_loc:
        problems.append("room.schemaLocation not configured")
    schemas_dir = Path(schema_loc.group(1).replace("$projectDir", "app")) if schema_loc else None
    committed = sorted(p.name for p in schemas_dir.glob("*.json")) if schemas_dir and schemas_dir.exists() else []
    report.append(f"- exported schema files on disk: {len(committed)}")
    if not committed:
        report.append("  - these only appear after a Gradle build; `MigrationTestHelper` needs them, "
                      "so an automated upgrade test cannot run yet")

    # --- unguarded destructive SQL --------------------------------------------
    bad_sql = []
    src_lines = mig_src.splitlines()
    for i, line in enumerate(src_lines):
        s = line.strip()
        if s.startswith("//"):
            continue
        marker = i > 0 and "migration-audit:" in src_lines[i - 1]
        if marker:
            continue
        if re.search(r"DROP\s+TABLE\s+(?!IF\s+EXISTS)", s, re.I):
            bad_sql.append(s[:110])
        prev = ""
        if re.search(r"DELETE\s+FROM", s, re.I):
            bad_sql.append(s[:110])
    report += ["", "## 6. Destructive SQL inside migrations", ""]
    if bad_sql:
        problems.append(f"{len(bad_sql)} unguarded DROP/DELETE statement(s) in migrations")
        report += [f"- `{b}`" for b in bad_sql]
    else:
        report.append("None.")

    # --- verdict ---------------------------------------------------------------
    report += ["", "## Verdict", ""]
    if problems:
        report.append(f"**{len(problems)} problem(s)**")
        report += [f"- {p}" for p in problems]
    else:
        report.append("All six checks pass. The upgrade path is contiguous, registered, "
                      "non-destructive and exportable.")

    out = "\n".join(report) + "\n"
    print(out)
    if "--write" in sys.argv:
        target = Path(__file__).resolve().parents[1] / "docs" / "migration-audit.md"
        target.write_text(out, encoding="utf-8")
        print(f"\nwrote {target.relative_to(Path(__file__).resolve().parents[1])}")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
