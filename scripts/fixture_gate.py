#!/usr/bin/env python3
"""Run a fixture's own `check.py`. A demonstration gate, not a gate on the app.

    python3 scripts/fixture_gate.py --root scripts/fixtures/broken-unit-test

The fixtures exist so the recovery loop can be proven on a tree that is allowed to be broken. This
script runs whatever check the fixture ships, streams its real output and propagates its real exit
code. It proves the fixture's invariant and nothing about `app/`: a fixture passing here is not a
feature working, and `functional_proof` stays false.
"""

from __future__ import annotations

import argparse
import subprocess
import sys
from pathlib import Path


def main() -> int:
    parser = argparse.ArgumentParser(description="Run a fixture's check.py.")
    parser.add_argument("--root", default=None, help="fixture directory")
    args = parser.parse_args()
    root = Path(args.root).resolve() if args.root else None
    if root is None:
        print("no --root: the fixture gate only runs on a fixture tree", file=sys.stderr)
        return 2
    check = root / "check.py"
    if not check.is_file():
        print(f"no check.py in {root}: this fixture declares no check, so there is nothing to verify",
              file=sys.stderr)
        return 2
    proc = subprocess.run([sys.executable, str(check)], cwd=root, capture_output=True, text=True,
                          timeout=600)
    output = ((proc.stdout or "") + (proc.stderr or "")).strip()
    print(output)
    print(f"\nfixture check exit={proc.returncode}")
    return proc.returncode


if __name__ == "__main__":
    raise SystemExit(main())
