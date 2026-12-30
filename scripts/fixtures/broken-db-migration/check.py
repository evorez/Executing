#!/usr/bin/env python3
"""Static Room migration check for the fixture: every version step must have a migration path.

This is a real invariant, not a scripted message: the version in `@Database` is parsed out of the
Kotlin source and compared with the `Migration(from, to)` steps that exist. A gap is exactly what
crashes a shipped app at open time with Room's identity-hash error.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent
DB = ROOT / "app/src/main/java/in/evorez/executing/data/db"
database_source = (DB / "AppDatabase.kt").read_text()
migrations_source = (DB / "DatabaseMigrations.kt").read_text()

version_match = re.search(r"@Database\((?:.|\n)*?version\s*=\s*(\d+)", database_source)
if not version_match:
    print("## Room migration check\n- no @Database version found")
    sys.exit(1)
version = int(version_match.group(1))

steps = sorted((int(a), int(b)) for a, b in re.findall(r"Migration\((\d+),\s*(\d+)\)", migrations_source))
covered = {(a, b) for a, b in steps}
missing = [f"{n}->{n + 1}" for n in range(1, version) if (n, n + 1) not in covered]
destructive = "fallbackToDestructiveMigration" in database_source + migrations_source

print("## Room migration check")
print(f"- @Database version: {version}")
print(f"- declared migrations: {', '.join(f'{a}->{b}' for a, b in steps)}")
if destructive:
    print("- fallbackToDestructiveMigration present: true (it deletes user data)")
if missing:
    print(f"- UNCOVERED version step(s): {', '.join(missing)}")
    print()
    print("FAIL — a version bump without a migration path crashes at open time: "
          "Room cannot verify the schema, the identity hash does not match.")
    sys.exit(1)
print(f"- every version step 1..{version} has a migration path")
print()
print("PASS — the migration chain covers the declared schema version")
