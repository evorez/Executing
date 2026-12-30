#!/usr/bin/env python3
"""Agent-assisted recovery: classify a failure, gather evidence, brief the agent, audit the fix.

The deterministic loop in `skills_run.py` can only apply a handful of *known* repairs. When none
applies, stopping at "needs_human" throws away everything the run already knows. This module turns
that dead end into a brief a coding agent can act on, and audits what the agent did afterwards.

Two rules decide everything here:

1. **The script never writes a fix it did not already know.** It classifies, gathers evidence with
   commands whose output is recorded verbatim, and states what it could not determine.
2. **The script never trusts the fix.** `assess_fix` compares the tree against the snapshot taken
   when the brief was written and refuses a fix that edits tests, deletes assertions, silences a
   gate, or touches CI - before any verification runs.

Failure classes are the nine this repository actually meets: Kotlin compilation, Gradle dependency
resolution, Compose UI regressions, Android lifecycle crashes, unit-test failures, resource errors,
database migration failures, performance regressions and CI failures.

Exit-code and status vocabulary lives in `skills_run.py`; this module is pure evidence.
"""

from __future__ import annotations

import hashlib
import os
import re
import shutil
import subprocess
import time
from dataclasses import dataclass, field
from pathlib import Path

TEXT_SUFFIXES = {
    ".kt", ".kts", ".java", ".xml", ".py", ".toml", ".json", ".md", ".yml", ".yaml",
    ".pro", ".gradle", ".properties", ".txt", ".sql",
}
SKIP_DIRS = {".git", "build", ".gradle", "__pycache__", "node_modules", ".idea", ".arena"}


@dataclass(frozen=True)
class FailureClass:
    id: str
    label: str
    patterns: tuple[str, ...]
    strong: tuple[str, ...]  # near-unique to this class; a hit is worth more than a generic word
    route: str  # text handed back to the router
    probes: tuple[str, ...]
    docs: tuple[dict, ...]
    never: tuple[str, ...]
    source_globs: tuple[str, ...] = ("app/src/main/**/*.kt",)


CLASSES: tuple[FailureClass, ...] = (
    FailureClass(
        id="kotlin_compile",
        label="Kotlin compilation error",
        patterns=(
            r"^e: .*\.kt:\d+", r"unresolved reference", r"type mismatch",
            r"overload resolution ambiguity", r"compilation error", r"compileDebugKotlin",
            r"cannot access class", r"smart cast to .* is impossible",
        ),
        strong=(
            r"^e: .*\.kt:\d+",
            r"type mismatch",
            r"overload resolution ambiguity",
            r"compileDebugKotlin",
            r"smart cast to",
        ),
        route="kotlin compile error unresolved reference build failure",
        probes=("error_sites", "symbols", "imports", "related_tests"),
        docs=(
            {"title": "Kotlin reference", "url": "https://kotlinlang.org/docs/home.html",
             "why": "language rules behind unresolved reference / type mismatch"},
            {"title": "Android: build and run", "url": "https://developer.android.com/build",
             "why": "module wiring, source sets, generated code"},
        ),
        never=(
            "do not add @Suppress or a cast to silence a type error",
            "do not delete the failing call instead of understanding it",
            "do not edit a test to match broken production code",
        ),
    ),
    FailureClass(
        id="gradle_dependency",
        label="Gradle dependency failure",
        patterns=(
            r"could not resolve (all )?(dependencies|files)", r"could not find .*:",
            r"failed to resolve", r"conflict.*version", r"no matching variant",
            r"dependencyinsight", r"minimum supported gradle version", r"plugin \[id",
        ),
        strong=(
            r"could not resolve (all )?(dependencies|files)",
            r"no matching variant",
            r"could not find .*:",
            r"minimum supported gradle version",
            r"dependencyinsight",
        ),
        route="gradle dependency resolution version conflict build failure",
        probes=("dependency_declarations", "version_catalog", "plugin_versions"),
        docs=(
            {"title": "Gradle: declaring dependencies", "url":
             "https://docs.gradle.org/current/userguide/declaring_dependencies.html",
             "why": "the resolution rules a fix has to obey"},
            {"title": "Android Gradle plugin release notes",
             "url": "https://developer.android.com/build/releases/gradle-plugin",
             "why": "AGP / Gradle / Kotlin / KSP compatibility matrix"},
        ),
        never=(
            "do not bump a version speculatively; the compatibility matrix decides",
            "do not add a resolutionStrategy force to hide the conflict",
            "do not remove a dependency the code uses",
        ),
    ),
    FailureClass(
        id="compose_ui",
        label="Compose UI regression",
        patterns=(
            r"recomposition", r"snapshot", r"compose.*crash", r"nothing was found at",
            r"composables? (state|must be)", r"@composable invocations can only happen",
            r"modifier.*measure", r"constraint.*not satisfied", r"golden|screenshot (diff|mismatch)",
        ),
        strong=(
            r"@composable invocations can only happen",
            r"vertically scrollable component",
            r"recomposition loop",
            r"nothing was found at",
            r"modifier.*measure",
        ),
        route="compose ui regression recomposition state layout",
        probes=("error_sites", "state_usage", "related_tests"),
        docs=(
            {"title": "Compose troubleshooting",
             "url": "https://developer.android.com/develop/ui/compose/troubleshooting",
             "why": "the documented causes of Compose runtime and layout errors"},
            {"title": "Compose: state and recomposition",
             "url": "https://developer.android.com/develop/ui/compose/state",
             "why": "why a read happens at the wrong scope"},
        ),
        never=(
            "do not restyle ui/theme/** or the Liquid Glass navigation (owner rule)",
            "do not 'fix' a layout by hiding the component",
            "do not weaken a screenshot/golden test",
        ),
    ),
    FailureClass(
        id="lifecycle_crash",
        label="Android lifecycle crash",
        patterns=(
            r"lifecycleowner is attempting to navigate", r"android\.os\.transactiontoolargeexception",
            r"not attached to a context", r"activity has leaked", r"cannot access database on the main thread",
            r"illegalstateexception.*lifecycle", r"fragment .* not attached", r"service.*start not allowed",
            r"foregroundservice.*timeout", r"onstop|ondestroy",
        ),
        strong=(
            r"lifecycleowner .*attempting to navigate",
            r"transactiontoolargeexception",
            r"cannot access database on the main thread",
            r"foregroundservice.*timeout",
            r"activity has leaked",
        ),
        route="android lifecycle crash state after destroy foreground service",
        probes=("error_sites", "lifecycle_usage", "related_tests"),
        docs=(
            {"title": "Lifecycle-aware components",
             "url": "https://developer.android.com/topic/libraries/architecture/lifecycle",
             "why": "the contract a lifecycle fix must respect"},
            {"title": "Processes and app lifecycle",
             "url": "https://developer.android.com/guide/components/activities/process-lifecycle",
             "why": "what the system may do to a backgrounded process"},
        ),
        never=(
            "do not catch-and-ignore a lifecycle exception",
            "do not hold an Activity/Context in a longer-lived object",
        ),
    ),
    FailureClass(
        id="unit_test",
        label="Unit test failure",
        patterns=(
            r"\bassert(ion)?(error|failed|equals)?\b", r"expected:<.*> but was:<.*>",
            r"tests? failed", r"failures: \d+", r"test.*failed\b", r"\bFAILED\b.*test",
            r"org\.junit", r"java\.lang\.assertionerror", r"expected: <.*> but was: <.*>",
            r"failures?=\d+", r"ran \d+ tests?", r"\d+ != \d+",
        ),
        strong=(
            r"assertionerror",
            r"failures?=\d+",
            r"expected:? *<?.*> but was",
            r"org\.junit",
            r"ran \d+ tests?",
        ),
        route="unit test failure assertion expected but was logic bug",
        probes=("failing_test", "test_under_test", "related_tests"),
        docs=(
            {"title": "Test your app locally",
             "url": "https://developer.android.com/training/testing/local-tests",
             "why": "what a unit test may and may not assume"},
            {"title": "JUnit 4 assertions",
             "url": "https://junit.org/junit4/javadoc/latest/org/junit/Assert.html",
             "why": "the exact semantics of the assertion that failed"},
        ),
        never=(
            "do not edit the test to make it pass",
            "do not loosen an assertion, add a tolerance or delete a case",
            "do not mark the test @Ignore",
        ),
    ),
    FailureClass(
        id="resource",
        label="Android resource error",
        patterns=(
            r"R\.(string|drawable|color|font|raw|layout|plurals)\.", r"unresolved reference: r\.",
            r"resource (not found|linking failed)", r"aapt", r"strings\.xml", r"duplicate (resource|value)",
            r"invalid resource", r"translations?.*missing",
        ),
        strong=(
            r"R\.(string|drawable|color|font|raw|layout|plurals)\.\w+",
            r"aapt",
            r"resource linking failed",
            r"unresolved reference: r\.",
        ),
        route="android resource error string drawable reference missing translation",
        probes=("resource_sites", "resource_definitions", "locale_parity"),
        docs=(
            {"title": "App resources overview",
             "url": "https://developer.android.com/guide/topics/resources/providing-resources",
             "why": "how resource ids are generated and resolved"},
            {"title": "Localise the UI",
             "url": "https://developer.android.com/guide/topics/resources/localization",
             "why": "locale folder and default-value rules"},
        ),
        never=(
            "do not add a resource that duplicates an existing one under a new name",
            "do not mark a user-facing string translatable=false to dodge locale checks",
        ),
    ),
    FailureClass(
        id="db_migration",
        label="Database migration failure",
        patterns=(
            r"migration", r"illegalstateexception.*(schema|version)", r"\broom (database|openhelper|cannot)",
            r"expected \d+ found \d+", r"identity hash", r"fallbacktodestructivemigration",
            r"sqlite.*(no such table|no such column)", r"cannot verify the schema",
        ),
        strong=(
            r"room (cannot|database|openhelper)",
            r"expected identity hash",
            r"migration didn't properly handle",
            r"fallbacktodestructivemigration",
            r"cannot verify the schema",
        ),
        route="room database migration schema failure data loss",
        probes=("database_version", "migrations", "destructive_fallback"),
        docs=(
            {"title": "Migrate your Room database",
             "url": "https://developer.android.com/training/data-storage/room/migrating-db-versions",
             "why": "automated vs manual migration, and how to test them",
             "fetched": "2026-12-24 (agent), title 'Migrate your Room database'"},
        ),
        never=(
            "do not add fallbackToDestructiveMigration: it deletes user data",
            "do not bump the version without a migration path",
            "do not drop a column that holds user data",
        ),
    ),
    FailureClass(
        id="performance",
        label="Performance regression",
        patterns=(
            r"baseline ?profile", r"jank", r"dropped frames", r"frame.*\d+ ?ms",
            r"slow (test|startup)", r"memory (leak|growth)", r"allocation", r"systrace|perfetto",
        ),
        strong=(
            r"baseline ?profile",
            r"jank",
            r"dropped frames",
            r"framedurationcpums",
            r"systrace|perfetto",
        ),
        route="compose performance jank baseline profile regression",
        probes=("baseline_profile", "hot_paths", "error_sites"),
        docs=(
            {"title": "Compose performance",
             "url": "https://developer.android.com/develop/ui/compose/performance",
             "why": "stability, skippability and the documented measurement loop"},
            {"title": "Baseline profiles overview",
             "url": "https://developer.android.com/topic/performance/baselineprofiles/overview",
             "why": "what a baseline profile can and cannot prove"},
        ),
        never=(
            "do not claim a speed-up without a measurement",
            "do not delete a performance test or relax its budget",
        ),
    ),
    FailureClass(
        id="ci",
        label="CI failure",
        patterns=(
            r"check run.*fail", r"workflow.*failed", r"exit code 1.*run", r"github actions",
            r"runner", r"no space left on device", r"waiting for a runner", r"timed out after",
            r"guard-compile", r"artifact", r"annotation",
        ),
        strong=(
            r"github actions",
            r"##\[error\]",
            r"workflow.*failed",
            r"no space left on device",
            r"waiting for a runner",
        ),
        route="github actions ci failure workflow runner log",
        probes=("workflow_files", "recent_ci", "error_sites"),
        docs=(
            {"title": "Troubleshoot workflows",
             "url": ("https://docs.github.com/en/actions/monitoring-and-troubleshooting-workflows/"
                     "troubleshooting-workflows/using-workflow-run-logs"),
             "why": "where the real failure is in a CI log"},
        ),
        never=(
            "do not add continue-on-error to turn a red job green",
            "do not skip, retry-on-failure or delete a CI step",
            "do not weaken a guard job to match a broken tree",
        ),
    ),
)

BY_ID = {cls.id: cls for cls in CLASSES}

GUARDED_PATHS = (
    re.compile(r"(^|/)src/test/"), re.compile(r"(^|/)src/androidTest/"),
    re.compile(r"(^|/)tests?/"), re.compile(r"Test\.kt$"), re.compile(r"(^|/)test_[^/]*\.py$"),
    # a fixture's own check is the evidence; an agent that edits it fixed the test, not the bug
    re.compile(r"(^|/)check\.py$"),
    re.compile(r"^\.github/workflows/"), re.compile(r"^scripts/(skills_verify|preflight|quality_bar|final_audit|res_ref_check|strings_audit|roadmap_verify|v41_verify)\.py$"),
)
BANNED_TOKENS = (
    "fallbackToDestructiveMigration",
    "@Ignore",
    "continue-on-error: true",
    "assumeTrue(",
    "--continue",
    "noinspection",
    "@Suppress(",
)
FIX_REQUIRED = ("justification", "root_cause", "files")


# --------------------------------------------------------------------------------------------
# Classification
# --------------------------------------------------------------------------------------------

def classify(text: str) -> dict:
    """Return the best-matching classes with the patterns that fired. Never guesses silently.

    Two tiers: generic words (`migration`, `assert`) count 1, class-defining shapes (an `R.string.*`
    reference, an `e: ….kt:12` compiler line, `AssertionError`) count 3. Without the split, a resource
    error reading "1 unresolved reference(s)" was classified as a Kotlin compile error.
    """
    scores = []
    for cls in CLASSES:
        hits = []
        weight = 0
        for pattern in cls.patterns:
            match = re.search(pattern, text, re.I | re.M)
            if match:
                weight += 1
                hits.append({"pattern": pattern, "text": match.group(0)[:120], "strong": False})
        for pattern in cls.strong:
            match = re.search(pattern, text, re.I | re.M)
            if match:
                weight += 3
                hits.append({"pattern": pattern, "text": match.group(0)[:120], "strong": True})
        if hits:
            hits.sort(key=lambda hit: not hit["strong"])
            scores.append({"class": cls.id, "label": cls.label, "hits": hits, "score": weight})
    scores.sort(key=lambda item: -item["score"])
    if not scores:
        return {"class": "unclassified", "label": "Unclassified failure", "also_matching": [],
                "hits": [], "confident": False}
    best = scores[0]
    return {
        "class": best["class"],
        "label": best["label"],
        "hits": best["hits"],
        "also_matching": [item["class"] for item in scores[1:]],
        "confident": best["score"] >= 3,
    }


# --------------------------------------------------------------------------------------------
# Evidence gathering: real commands, real output, recorded verbatim
# --------------------------------------------------------------------------------------------

def _grep(root: Path, pattern: str, target: str = ".", globs: tuple[str, ...] = (),
          limit: int = 20) -> dict:
    """Search with ripgrep when it exists, otherwise with Python.

    CI runners do not all ship `rg`, and a brief that silently collects nothing is worse than a slow
    one. The recorded `command` always names what actually ran, so the evidence stays checkable.
    """
    if shutil.which("rg"):
        command = ["rg", "-n", "-m", str(limit), "--no-heading", pattern]
        for glob in globs:
            command += ["-g", glob]
        command.append(target)
        return _sh(command, root, limit=limit)
    hits: list[str] = []
    regex = re.compile(pattern)
    base = root / target
    files = [base] if base.is_file() else [p for p in sorted(base.rglob("*"))
                                           if p.is_file() and p.suffix.lower() in TEXT_SUFFIXES][:1200]
    for path in files:
        try:
            lines = path.read_text(encoding="utf-8", errors="ignore").splitlines()
        except OSError:
            continue
        for number, line in enumerate(lines, 1):
            if regex.search(line):
                try:
                    where = path.relative_to(root)
                except ValueError:
                    where = path
                hits.append(f"{where}:{number}:{line.strip()[:160]}")
                if len(hits) >= limit:
                    break
        if len(hits) >= limit:
            break
    return {
        "command": f"python3 -c '<in-process scan>' {pattern} {target}",
        "exit": 0 if hits else 1,
        "lines": len(hits),
        "output": hits[:limit],
        "tool": "python-fallback",
    }


def _read(root: Path, relative: str, limit: int = 200) -> dict:
    """First `limit` lines of a file, with sed when present and Python when not."""
    if shutil.which("sed"):
        return _sh(["sed", "-n", f"1,{limit}p", relative], root, limit=min(limit, 40))
    try:
        lines = (root / relative).read_text(encoding="utf-8", errors="ignore").splitlines()
    except OSError as exc:
        return {"command": f"python3 -c '<in-process read>' {relative}", "exit": 1,
                "output": [str(exc)], "tool": "python-fallback"}
    return {"command": f"python3 -c '<in-process read>' {relative}", "exit": 0,
            "lines": min(len(lines), limit), "output": lines[:40], "tool": "python-fallback"}


def _sh(command: list[str], cwd: Path, limit: int = 24) -> dict:
    try:
        proc = subprocess.run(command, cwd=cwd, capture_output=True, text=True, timeout=120)
    except subprocess.TimeoutExpired:
        return {"command": " ".join(command), "exit": 124, "output": ["<timed out>"]}
    except OSError as exc:
        # 127 is what a shell reports for a missing binary; never None, which reads as "unknown"
        return {"command": " ".join(command), "exit": 127, "output": [f"<cannot run: {exc}>"]}
    lines = [line for line in (proc.stdout or proc.stderr or "").splitlines() if line.strip()]
    return {
        "command": " ".join(command),
        "exit": proc.returncode,
        "lines": len(lines),
        "output": lines[:limit],
    }


def _text_files(root: Path) -> list[Path]:
    found = []
    for path in sorted(root.rglob("*")):
        if not path.is_file() or path.suffix.lower() not in TEXT_SUFFIXES:
            continue
        if any(part in SKIP_DIRS for part in path.parts):
            continue
        found.append(path)
    return found


def token_baseline(root: Path) -> dict[str, list[str]]:
    """Which banned tokens already existed. A checker that *mentions* a token is not introducing it."""
    found: dict[str, list[str]] = {}
    for path in _text_files(root):
        try:
            text = path.read_text(encoding="utf-8", errors="ignore")
        except OSError:
            continue
        present = [token for token in BANNED_TOKENS if token in text]
        if present:
            found[str(path.relative_to(root))] = present
    return found


def snapshot(root: Path) -> dict[str, str]:
    """sha256 of every text file. The fix audit diffs against this, not against the agent's word."""
    hashes = {}
    for path in _text_files(root):
        try:
            hashes[str(path.relative_to(root))] = hashlib.sha256(path.read_bytes()).hexdigest()
        except OSError:
            continue
    return hashes


ERROR_FILE = re.compile(r"([\w./\-]+\.(?:kt|java|kts|xml|py|toml))(?:[:(](\d+))?")
SYMBOLS = (
    re.compile(r"R\.(?:string|drawable|color|font|raw|layout|plurals)\.\w+"),
    re.compile(r"unresolved reference:?\s*'?([A-Za-z_][\w.]*)", re.I),
    re.compile(r"Unresolved reference '([^']+)'"),
    re.compile(r"expected:?\s*<?([^\s<>]+)>? but was", re.I),
)


def _interesting_files(root: Path, text: str) -> list[str]:
    names = []
    for match in ERROR_FILE.finditer(text):
        candidate = match.group(1)
        tail = "/".join(candidate.split("/")[-3:])
        for path in _text_files(root):
            rel = str(path.relative_to(root))
            if rel == candidate or rel.endswith(candidate) or rel.endswith(tail):
                if rel not in names:
                    names.append(rel)
    return names[:6]


def _symbols(text: str) -> list[str]:
    found = []
    for pattern in SYMBOLS:
        for match in pattern.finditer(text):
            token = (match.group(1) if match.groups() else match.group(0)).strip()
            token = token.split(".")[-1] if not token.startswith("R.") else token
            if token and token not in found and len(token) > 2:
                found.append(token)
    return found[:8]


def analyse(root: Path, paths: list[str], failure_text: str, cls: FailureClass) -> dict:
    """Run the class's probes. Each entry carries the command, its exit code and its first lines."""
    evidence: list[dict] = []
    files = _interesting_files(root, failure_text)
    for extra in paths:
        rel = extra
        try:
            rel = str(Path(extra).resolve().relative_to(root.resolve()))
        except (ValueError, OSError):
            continue
        if rel not in files and (root / rel).is_file():
            files.append(rel)
    symbols = _symbols(failure_text)
    glob = cls.source_globs[0] if cls.source_globs else "**/*.kt"
    report: dict = {
        "files": files,
        "symbols": symbols,
        "tests": [],
        "probes": evidence,
    }

    if "error_sites" in cls.probes:
        for rel in files[:3]:
            report["probes"].append({"purpose": f"read the failing site in {rel}", **_read(root, rel)})

    if "symbols" in cls.probes:
        for symbol in symbols[:4]:
            report["probes"].append({"purpose": f"where {symbol} is defined and used",
                                     **_grep(root, re.escape(symbol), ".", limit=14)})

    if "imports" in cls.probes:
        for rel in files[:2]:
            report["probes"].append({"purpose": f"imports of {rel}",
                                     **_grep(root, "^import ", rel, limit=20)})

    if "related_tests" in cls.probes:
        for rel in files[:2]:
            stem = Path(rel).stem
            hit = _grep(root, re.escape(stem), ".", globs=("*Test.kt", "test_*.py", "*_test.py"),
                        limit=10)
            hit["command"] = hit["command"].replace("-n -m", "-l -m")
            report["probes"].append({"purpose": f"tests touching {stem}", **hit})
            report["tests"].extend(hit.get("output", [])[:5])

    if "dependency_declarations" in cls.probes:
        report["probes"].append({"purpose": "dependency declarations",
                                 **_grep(root, r"implementation|api\(|ksp\(|kapt\(", ".",
                                         globs=("*.gradle.kts",), limit=40)})
    if "version_catalog" in cls.probes:
        report["probes"].append({"purpose": "version catalog",
                                 **_grep(root, "=", "gradle/libs.versions.toml", limit=40)})
    if "plugin_versions" in cls.probes:
        report["probes"].append({"purpose": "plugin and wrapper versions",
                                 **_grep(root, "agp|kotlin|gradle", ".", globs=("*.toml", "*.properties"),
                                         limit=20)})

    if "state_usage" in cls.probes:
        for rel in files[:2]:
            report["probes"].append({"purpose": f"state reads in {rel}",
                                     **_grep(root, "remember|derivedStateOf|LaunchedEffect|collectAsState",
                                             rel, limit=20)})

    if "lifecycle_usage" in cls.probes:
        for rel in files[:2]:
            report["probes"].append({"purpose": f"lifecycle touchpoints in {rel}",
                                     **_grep(root, "lifecycleScope|repeatOnLifecycle|LaunchedEffect|onDestroy|DisposableEffect",
                                             rel, limit=20)})

    if "failing_test" in cls.probes or "test_under_test" in cls.probes:
        for rel in files[:2] + ["."]:
            report["probes"].append({"purpose": f"test code around {rel}",
                                     **_grep(root, "assert|def test|fun .*Test|@Test", rel, limit=20)})

    if "resource_sites" in cls.probes:
        for rel in files[:3]:
            report["probes"].append({"purpose": f"resource references in {rel}",
                                     **_grep(root, r"R\.(string|drawable|color|font|raw|layout|plurals)\.",
                                             rel, limit=20)})
    if "resource_definitions" in cls.probes:
        report["probes"].append({"purpose": "defined resources",
                                 **_grep(root, "<string |<plurals |<dimen |<color ", "res",
                                         globs=("*.xml",), limit=40)})
    if "locale_parity" in cls.probes:
        folders = sorted(p.name for p in (root / "res").glob("values*")) if (root / "res").is_dir() else []
        report["probes"].append({"purpose": "locale folders", "command": "ls res/values*",
                                 "exit": 0 if folders else 1, "output": folders[:20]})

    if "database_version" in cls.probes:
        report["probes"].append({"purpose": "database version and schema dir",
                                 **_grep(root, "version = |@Database|exportSchema", ".",
                                         globs=("*.kt",), limit=12)})
    if "migrations" in cls.probes:
        report["probes"].append({"purpose": "declared migrations",
                                 **_grep(root, "MIGRATION_|addMigrations|AutoMigration", ".",
                                         globs=("*.kt",), limit=30)})
    if "destructive_fallback" in cls.probes:
        report["probes"].append({"purpose": "destructive fallback must be absent",
                                 **_grep(root, "fallbackToDestructiveMigration", ".", limit=5)})

    if "baseline_profile" in cls.probes:
        exists = (root / "app/src/main/baseline-prof.txt").is_file()
        report["probes"].append({
            "purpose": "baseline profile present?",
            "command": "test -f app/src/main/baseline-prof.txt",
            "exit": 0 if exists else 1,
            "output": ["present" if exists else "absent — jank claims cannot be measured here"],
        })
    if "hot_paths" in cls.probes:
        for rel in files[:2]:
            report["probes"].append({"purpose": f"allocation/state patterns in {rel}",
                                     **_grep(root, r"remember|derivedStateOf|forEach|toList\(\)|animateItem",
                                             rel, limit=20)})

    if "workflow_files" in cls.probes:
        workflows = sorted(p.name for p in (root / ".github" / "workflows").glob("*.yml")) \
            if (root / ".github" / "workflows").is_dir() else []
        report["probes"].append({"purpose": "workflow files", "command": "ls .github/workflows",
                                 "exit": 0 if workflows else 1, "output": workflows[:30]})
    if "recent_ci" in cls.probes:
        report["probes"].append({
            "purpose": "CI state for HEAD (read-only)",
            **_sh(["gh", "run", "list", "--limit", "3"], root, limit=6),
        })

    return report


# --------------------------------------------------------------------------------------------
# Packet
# --------------------------------------------------------------------------------------------

def build_packet(*, run_id: str, task: str, repo_root: Path, paths: list[str], failure: dict,
                 failure_text: str, signature: str, round_number: int, loaded_skills: list[dict],
                 suggested: list[dict], history: list[dict], progress: dict | None = None) -> dict:
    verdict = classify(failure_text)
    cls = BY_ID.get(verdict["class"])
    report = analyse(repo_root, paths, failure_text, cls) if cls else {"files": [], "symbols": [],
                                                                      "tests": [], "probes": []}
    packet_id = hashlib.sha256(
        f"{run_id}|{signature}|{round_number}".encode()).hexdigest()[:12]
    return {
        "schema": 1,
        "kind": "agent_recovery_packet",
        "id": packet_id,
        "round": round_number,
        "created_at": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
        "task": task,
        "repo_root": str(repo_root),
        "fixture": repo_root.resolve() != Path(__file__).resolve().parent.parent.resolve(),
        "status": "awaiting_agent_fix",
        "failure": {
            "gate": failure.get("gate"),
            "exit_code": failure.get("exit_code"),
            "signature": signature,
            "class": verdict["class"],
            "class_label": verdict["label"],
            "confident": verdict["confident"],
            "also_matching": verdict["also_matching"],
            "class_hits": verdict["hits"],
            "output_tail": failure.get("output_tail", []),
        },
        "routes": {
            "already_loaded": [{"name": s["name"], "path": s["path"], "sha256": s["sha256"]}
                               for s in loaded_skills],
            "suggested_next": suggested,
        },
        "analysis": report["probes"],
        "affected": {"files": report["files"], "symbols": report["symbols"], "tests": report["tests"]},
        "research": list(cls.docs) if cls else [],
        "never": list(cls.never) if cls else [],
        "progress": progress,
        "history": history,
        "snapshot": snapshot(repo_root),
        "token_baseline": token_baseline(repo_root),
        "handoff": {
            "why_this_exists": (
                "No mechanical repair matched. A script cannot justify a novel fix, so it stops here "
                "with evidence instead of guessing."
            ),
            "agent_does": [
                "read the routes, the analysis probes and the research targets",
                "open the affected files and decide the root cause",
                "write the smallest fix that addresses the cause, in production code",
                "record the fix: justification, root_cause, the research actually used, the files",
                "rerun: python3 scripts/skills_run.py --resume <checkpoint> --agent-fix <fix.json>",
            ],
            "script_does_after": [
                "audit the tree against the snapshot (tests, CI, gates, bans)",
                "rerun the same gates and compare failure signatures",
                "keep going while progress is measurable, stop when it is not",
            ],
            "fix_schema": {
                "justification": "why this fix, in words a reviewer can check",
                "root_cause": "the cause, not the symptom",
                "files": ["paths you changed, relative to the tree root"],
                "research": [{"url": "https://…", "takeaway": "what it changed about the fix"}],
                "evidence": ["commands you ran, or measurements"],
            },
        },
        "functional_proof": False,
    }


# --------------------------------------------------------------------------------------------
# Fix audit
# --------------------------------------------------------------------------------------------

def assess_fix(root: Path, packet: dict, fix: dict) -> dict:
    """Refuse the fix before verification if it cheats, is undeclared, or explains nothing."""
    violations: list[dict] = []
    for key in FIX_REQUIRED:
        value = fix.get(key)
        if not value or (isinstance(value, str) and len(value.strip()) < (40 if key == "justification" else 16)):
            violations.append({"rule": "incomplete_fix_record", "detail": f"{key} missing or too short"})
    if len(str(fix.get("justification", "")).strip()) < 40:
        violations.append({"rule": "justification_too_short",
                           "detail": "a fix without a checkable reason is a guess"})

    before = packet.get("snapshot", {})
    after = snapshot(root)
    changed = sorted(p for p in set(before) | set(after) if before.get(p) != after.get(p))
    added = [p for p in changed if p not in before]
    removed = [p for p in changed if p not in after]
    modified = [p for p in changed if p in before and p in after]

    declared = {str(Path(p).as_posix()).lstrip("./") for p in fix.get("files", [])}
    undeclared = [p for p in changed if p not in declared]
    phantom = [p for p in declared if p not in changed]

    if not changed:
        violations.append({"rule": "no_change_detected",
                           "detail": "the tree is byte-identical to the snapshot; nothing to verify"})
    if undeclared:
        violations.append({"rule": "undeclared_change", "detail": ", ".join(undeclared[:6])})
    if phantom:
        violations.append({"rule": "declared_but_unchanged", "detail": ", ".join(phantom[:6])})
    if removed:
        violations.append({"rule": "file_deleted", "detail": ", ".join(removed[:6])})

    for path in changed:
        for pattern in GUARDED_PATHS:
            if pattern.search(path):
                violations.append({"rule": "guarded_path_touched", "detail": path,
                                   "why": "tests, CI and gate scripts are evidence, not obstacles"})
                break

    baseline = packet.get("token_baseline", {})
    for path in changed:
        target = root / path
        if not target.is_file():
            continue
        try:
            text = target.read_text(encoding="utf-8", errors="ignore")
        except OSError:
            continue
        already = set(baseline.get(path, []))
        for token in BANNED_TOKENS:
            if token in text and token not in already:
                violations.append({"rule": "banned_token_introduced", "detail": f"{token} in {path}"})

    return {
        "accept": not violations,
        "violations": violations,
        "changed": changed,
        "added": added,
        "modified": modified,
        "deleted": removed,
        "declared": sorted(declared),
        "snapshot_size": len(before),
    }


def measure(previous_failure: dict, current: dict | None) -> dict:
    """Progress means something moved: a new signature, fewer failing gates, or a passing gate."""
    if current is None:
        return {"progress": True, "reasons": ["the gate now passes"], "from": previous_failure.get("signature"),
                "to": None}
    reasons = []
    if current.get("signature") != previous_failure.get("signature"):
        reasons.append("failure signature changed")
    if current.get("failed_count", 1) < previous_failure.get("failed_count", 1):
        reasons.append("fewer gates are failing")
    if current.get("exit_code") != previous_failure.get("exit_code"):
        reasons.append("gate exit code changed")
    return {
        "progress": bool(reasons),
        "reasons": reasons or ["identical failure after a fix: nothing measurable moved"],
        "from": previous_failure.get("signature"),
        "to": current.get("signature"),
    }
