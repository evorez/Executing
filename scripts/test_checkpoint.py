#!/usr/bin/env python3
"""Tests for scripts/checkpoint.py — run against throwaway git repos, never this one.

    python3 scripts/test_checkpoint.py

Six checks, each one a way the checkpoint tool could quietly lose work:
  1. a clean tree is a no-op (no empty commit, exits clean)
  2. a dirty tree becomes exactly one commit, staged with everything
  3. the message carries branch, UTC stamp and the file count
  4. `--dry-run` commits nothing
  5. nothing is pushed and no remote is required
  6. `--list` finds the checkpoint it just made, newest first
"""
from __future__ import annotations

import datetime as dt
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import checkpoint  # noqa: E402

FAILS: list[str] = []


def check(name: str, cond: bool, detail: str = "") -> None:
    print(("  ok   " if cond else "  FAIL ") + name + (f" — {detail}" if detail and not cond else ""))
    if not cond:
        FAILS.append(name)


def make_repo(tmp: Path) -> Path:
    repo = tmp / "repo"
    repo.mkdir()
    run = lambda *a: subprocess.run(("git",) + a, cwd=repo, capture_output=True, text=True, check=True)
    run("init", "-q", "-b", "dev-branch")
    run("config", "user.email", "t@example.com")
    run("config", "user.name", "test")
    (repo / ".gitignore").write_text("ignored/\n")
    (repo / "a.txt").write_text("one\n")
    run("add", "-A")
    run("commit", "-q", "-m", "base")
    return repo


def count_commits(repo: Path) -> int:
    out = subprocess.run(
        ("git", "rev-list", "--count", "HEAD"), cwd=repo, capture_output=True, text=True, check=True
    )
    return int(out.stdout.strip())


def main() -> int:
    with tempfile.TemporaryDirectory() as tmpdir:
        repo = make_repo(Path(tmpdir))

        print("clean tree is a no-op")
        before = count_commits(repo)
        result = checkpoint.take(dry_run=False, cwd=repo)
        check("returns None", result is None, str(result))
        check("no commit created", count_commits(repo) == before)

        print("dirty tree becomes exactly one commit")
        (repo / "a.txt").write_text("two\n")
        (repo / "b.txt").write_text("new\n")
        (repo / "ignored").mkdir()
        (repo / "ignored" / "c.txt").write_text("ignored file\n")
        before = count_commits(repo)
        sha = checkpoint.take(dry_run=False, cwd=repo)
        check("returns a sha", bool(sha and len(sha) == 40), str(sha))
        check("one new commit", count_commits(repo) == before + 1)

        print("everything staged, ignored file left alone")
        shown = subprocess.run(
            ("git", "show", "--name-only", "--pretty=format:", "HEAD"),
            cwd=repo, capture_output=True, text=True, check=True,
        ).stdout.split()
        check("tracked change present", "a.txt" in shown, str(shown))
        check("new file present", "b.txt" in shown, str(shown))
        check("ignored file absent", not any("ignored/" in s for s in shown), str(shown))

        print("message carries branch, UTC stamp and count")
        subject = subprocess.run(
            ("git", "log", "-1", "--pretty=%s"), cwd=repo, capture_output=True, text=True, check=True
        ).stdout.strip()
        check("branch in message", "checkpoint(dev-branch):" in subject, subject)
        check("stamp in message", "T" in subject and subject.rstrip().endswith("2 file(s)"), subject)
        stamp = subject.split("): ")[1].split(" · ")[0]
        dt.datetime.strptime(stamp, "%Y-%m-%dT%H:%M:%SZ")  # raises if the format drifts

        print("dry run commits nothing")
        (repo / "b.txt").write_text("changed again\n")
        before = count_commits(repo)
        check("returns None", checkpoint.take(dry_run=True, cwd=repo) is None)
        check("no commit created", count_commits(repo) == before)

        print("nothing pushed, no remote needed")
        remotes = subprocess.run(
            ("git", "remote"), cwd=repo, capture_output=True, text=True, check=True
        ).stdout.strip()
        check("repo has no remote and tool still worked", remotes == "", remotes)

        print("--list finds the checkpoint")
        found = checkpoint.last_checkpoint("dev-branch", cwd=repo)
        check("last checkpoint is HEAD", found == sha, f"{found} vs {sha}")
        check("other branch names do not match", checkpoint.last_checkpoint("main", cwd=repo) is None)

        print("deterministic message format")
        fixed = dt.datetime(2026, 12, 24, 10, 30, 5, tzinfo=dt.timezone.utc)
        check(
            "format string is stable",
            checkpoint.message("dev-branch", fixed, 3) == "checkpoint(dev-branch): 2026-12-24T10:30:05Z · 3 file(s)",
            checkpoint.message("dev-branch", fixed, 3),
        )

    print()
    if FAILS:
        print(f"FAILED {len(FAILS)}: " + ", ".join(FAILS))
        return 1
    print("PASS — checkpoint tool loses nothing and pushes nothing")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
