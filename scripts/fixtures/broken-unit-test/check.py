#!/usr/bin/env python3
"""The fixture's own check: run its unit tests exactly as a CI job would."""
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent
proc = subprocess.run(
    [sys.executable, "src/test/test_streak_logic.py", "-v"],
    cwd=ROOT, capture_output=True, text=True,
)
print(((proc.stdout or "") + (proc.stderr or "")).strip())
raise SystemExit(0 if proc.returncode == 0 else 1)
