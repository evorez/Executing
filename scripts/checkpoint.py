#!/usr/bin/env python3
"""Local development checkpoints — one timestamped commit per call, never a push.

Why this exists: the roadmap asks for "automatic development checkpoints" so a long
refactor session can never lose work between commits. The rule in this repo is
local-only (`lfg changes only on workspace`), so a checkpoint is a plain commit on the
current branch with a machine-readable message; nothing is pushed and no remote is
touched.

What a checkpoint is:
    checkpoint(<branch>): <YYYY-MM-DDTHH:MM:SSZ> · <n> file(s)

Behaviour, all decided by the numbers rather than by vibes:
  * a clean tree is a no-op that says so and exits 0 — no empty commit is ever made
  * files listed in `.gitignore` stay untracked; the checkpoint stages with `git add -A`
    *inside the repo only*
  * the previous checkpoint sha for this branch is printed so a diff is one command away
  * `--list` shows this branch's checkpoints newest first
  * history is never rewritten: a checkpoint is cheaper to keep than to explain, and
    `git reset` on someone's working branch is exactly the kind of help nobody asked for

Usage:
    python3 scripts/checkpoint.py              # take a checkpoint
    python3 scripts/checkpoint.py --dry-run    # show what would be committed
    python3 scripts/checkpoint.py --list       # this branch's checkpoints
"""
from __future__ import annotations

import argparse
import datetime as dt
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PREFIX = "checkpoint("


def git(*args: str, cwd: Path = ROOT) -> str:
    """Run git and return stdout; raise with stderr on failure."""
    proc = subprocess.run(
        ("git",) + args, cwd=cwd, capture_output=True, text=True, check=False
    )
    if proc.returncode != 0:
        raise RuntimeError(f"git {' '.join(args)} failed: {proc.stderr.strip()}")
    return proc.stdout


def branch(cwd: Path = ROOT) -> str:
    name = git("rev-parse", "--abbrev-ref", "HEAD", cwd=cwd).strip()
    if not name or name == "HEAD":
        raise RuntimeError("not on a branch (detached HEAD) — checkpoint refused")
    return name


def changed_paths(cwd: Path = ROOT) -> list[str]:
    """Tracked + untracked-but-not-ignored paths, one per line."""
    out = git("status", "--porcelain", cwd=cwd)
    paths: list[str] = []
    for line in out.splitlines():
        if not line.strip():
            continue
        path = line[3:].strip()
        if " -> " in path:  # rename
            path = path.split(" -> ", 1)[1]
        paths.append(path)
    return paths


def message(branch_name: str, now: dt.datetime, count: int) -> str:
    return f"{PREFIX}{branch_name}): {now:%Y-%m-%dT%H:%M:%SZ} · {count} file(s)"


def last_checkpoint(branch_name: str, cwd: Path = ROOT) -> str | None:
    out = git("log", "--format=%H %s", "-n", "200", cwd=cwd)
    for line in out.splitlines():
        sha, _, subject = line.partition(" ")
        if subject.startswith(f"{PREFIX}{branch_name}):"):
            return sha
    return None


def take(dry_run: bool, cwd: Path = ROOT, now: dt.datetime | None = None) -> str | None:
    """Create one checkpoint. Returns the new sha, or None when there was nothing to save."""
    name = branch(cwd)
    paths = changed_paths(cwd)
    if not paths:
        print(f"nothing to checkpoint on `{name}` — tree is clean")
        return None
    stamp = (now or dt.datetime.now(dt.timezone.utc)).replace(microsecond=0)
    subject = message(name, stamp, len(paths))
    if dry_run:
        print(f"would commit on `{name}`:\n  {subject}")
        for p in paths[:40]:
            print(f"    {p}")
        if len(paths) > 40:
            print(f"    … and {len(paths) - 40} more")
        return None
    git("add", "-A", cwd=cwd)
    git("commit", "-q", "-m", subject, cwd=cwd)
    sha = git("rev-parse", "HEAD", cwd=cwd).strip()
    previous = last_checkpoint(name, cwd)
    print(f"checkpoint {sha[:8]} on `{name}` · {len(paths)} file(s)")
    if previous and previous != sha:
        print(f"  previous checkpoint: {previous[:8]}  (git diff {previous[:8]}..{sha[:8]})")
    print("  local only — nothing pushed")
    return sha


def main() -> int:
    ap = argparse.ArgumentParser(description="Local development checkpoints (never pushes)")
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--list", action="store_true")
    args = ap.parse_args()

    try:
        if args.list:
            name = branch()
            out = git("log", "--format=%h %s", "-n", "500")
            rows = [
                l for l in out.splitlines() if l.partition(" ")[2].startswith(f"{PREFIX}{name}):")
            ]
            if not rows:
                print(f"no checkpoints on `{name}` yet")
            for r in rows:
                print(r)
            return 0
        take(args.dry_run)
        return 0
    except RuntimeError as exc:
        print(f"checkpoint failed: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
