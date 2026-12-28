#!/usr/bin/env python3
"""Attach a real path:line to every ticked roadmap item that lacks one.

The roadmap has 233 ticks, but only a fraction carried a file reference; the rest named a symbol
(`CloudBackupScheduler.reconcileSchedule`) or just prose. A tick without a path is an opinion, so this
script goes the other way round: it takes the identifiers out of the item's own wording, greps the
tree for them, and writes back the first real hit as `· path:line`.

What it will not do:
  * invent a reference — when nothing matches, the item is reported, never ticked with a guess
  * overwrite a reference that already resolves
  * touch unticked items

Usage:
    python3 scripts/roadmap_prove.py              # dry run: how many could be proved
    python3 scripts/roadmap_prove.py --write      # append the resolved references
    python3 scripts/roadmap_prove.py --unproved   # list the ticks nothing in the tree matches
"""
from __future__ import annotations

import argparse
import pathlib
import re
import subprocess

ROOT = pathlib.Path(__file__).resolve().parents[1]
CHECK = ROOT / "docs" / "ROADMAP-CHECKLIST.md"
FALLBACK = ROOT / "docs" / "ROADMAP-CHECKLIST.md"

BACKTICK = re.compile(r"`([^`]{2,60})`")
CAMEL = re.compile(r"\b([A-Z][a-z]+(?:[A-Z][a-z0-9]+){1,3})\b")
SNAKE = re.compile(r"\b([A-Z][A-Z0-9]*(?:_[A-Z0-9]+)+)\b")
DOTTED = re.compile(r"\b([A-Z][A-Za-z0-9]+\.[a-z][A-Za-z0-9]+)\b")


# Items whose proof the symbol search cannot find: either the evidence is prose and a human has to
# point at the right line, or the fact lives outside the repository (console, DNS, signing keys).
# ("ref", file:line) | ("note", text) | ("downgrade", why the tick is not earned)
MANUAL: dict[str, tuple[str, str]] = {
    "Hindi + Urdu + Russian string files": ("ref", "app/src/main/res/values-hi/strings.xml:1"),
    "370 content descriptions": ("ref", "app/src/main/res/values/strings.xml:44"),
    "15 unreachable declarations deleted": ("ref", "docs/dead-code-report.md:1"),
    "Compile guard green": ("ref", ".github/workflows/guard-compile.yml:1"),
    "Signed **1.0.2.0 (vc36)**": ("ref", "app/build.gradle.kts:17"),
    "Independent account storage": ("ref", "app/src/main/java/in/evorez/executing/data/workspace/AccountWorkspace.kt:58"),
    "Widget data isolation": ("ref", "app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:656"),
    "Background worker isolation": ("ref", "app/src/main/java/in/evorez/executing/data/cloud/CloudBackupWorker.kt:38"),
    "Interrupted upload recovery": ("ref", "app/src/main/java/in/evorez/executing/data/backup/CloudBackupWriter.kt:248"),
    "Password-protected backup": ("ref", "app/src/main/java/in/evorez/executing/data/backup/PortableEncryptedBackupEngine.kt:49"),
    "Encrypted restore": ("ref", "app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:954"),
    "Weak password warning": ("ref", "app/src/main/java/in/evorez/executing/data/backup/PortableEncryptedBackupEngine.kt:48"),
    "Corrupted backup rejection": ("ref", "app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:621"),
    "Safe destructive confirmation": ("ref", "app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:174"),
    "Transaction rollback": ("ref", "app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:954"),
    "Attachment restoration parity": ("ref", "app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:1315"),
    "Duplicate record prevention": ("ref", "app/src/main/java/in/evorez/executing/data/backup/RestoreMergePlanner.kt:75"),
    "Seven-row accuracy": ("ref", "app/src/main/java/in/evorez/executing/widget/LauncherWidgetVisualRenderer.kt:771"),
    "Green intensity levels": ("ref", "app/src/main/java/in/evorez/executing/widget/LauncherWidgetVisualRenderer.kt:772"),
    "Overall activity heatmap": ("ref", "app/src/main/java/in/evorez/executing/widget/ExecutingWidgets.kt:1251"),
    "Gym profile": ("ref", "app/src/main/java/in/evorez/executing/domain/engine/FocusTimerEngine.kt:348"),
    "Add Period": ("ref", "app/src/main/java/in/evorez/executing/ui/screens/timetable/TimetableImportScreen.kt:1231"),
    "Declining consistency": ("ref", "app/src/main/java/in/evorez/executing/domain/engine/AtRiskHabitEngine.kt:125"),
    "Missed schedules": ("ref", "app/src/main/java/in/evorez/executing/domain/engine/AtRiskHabitEngine.kt:151"),
    "Streak risk warnings": ("ref", "app/src/main/java/in/evorez/executing/domain/engine/AtRiskHabitEngine.kt:171"),
    "Preserve historical data": ("ref", "app/src/main/java/in/evorez/executing/domain/engine/ComebackEngine.kt:33"),
    "Google Login": ("ref", "app/src/main/java/in/evorez/executing/ui/screens/auth/GoogleSignInScreen.kt:86"),
    "Google Sign-In": ("ref", "app/src/main/java/in/evorez/executing/ui/screens/auth/GoogleSignInScreen.kt:86"),
    "Email & Profile permissions": ("ref", "app/src/main/java/in/evorez/executing/data/cloud/GoogleDriveAuthClient.kt:112"),
    "Manual Google Drive backup": ("ref", "app/src/main/java/in/evorez/executing/data/cloud/GoogleDriveAppDataClient.kt:67"),
    "Encrypted backup & restore": ("ref", "app/src/main/java/in/evorez/executing/data/backup/PortableEncryptedBackupEngine.kt:49"),
    "Google Drive AppData permission": ("ref", "app/src/main/java/in/evorez/executing/data/cloud/GoogleDriveAuthClient.kt:112"),
    "Obsidian compatibility": ("ref", "app/src/main/java/in/evorez/executing/data/backup/MarkdownSafStorage.kt:1"),
    "Consistency improvement": ("ref", "app/src/main/java/in/evorez/executing/domain/engine/VsPastYouEngine.kt:1"),
    "Locked Premium features": ("ref", "app/src/main/java/in/evorez/executing/domain/entitlement/EntitlementManager.kt:34"),
    "Tasks & Habits": ("ref", "app/src/main/java/in/evorez/executing/ui/screens/tasks/TasksScreen.kt:235"),
    "Calendar & Planner": ("ref", "app/src/main/java/in/evorez/executing/ui/screens/planner/CalendarScreen.kt:465"),
    "Routines": ("ref", "app/src/main/java/in/evorez/executing/ui/screens/habits/RoutinesScreen.kt:107"),
    "Goals": ("ref", "app/src/main/java/in/evorez/executing/ui/screens/planner/GoalsScreen.kt:77"),
    "Journal & Notebook": ("ref", "app/src/main/java/in/evorez/executing/ui/screens/journal/JournalScreen.kt:90"),
    "Personal Trackers": ("ref", "app/src/main/java/in/evorez/executing/ui/screens/trackers/TrackersScreen.kt:107"),
    "Basic Focus Timer": ("ref", "app/src/main/java/in/evorez/executing/domain/engine/FocusTimerEngine.kt:29"),
    "Insights & Statistics": ("ref", "app/src/main/java/in/evorez/executing/ui/screens/stats/StatsScreen.kt:143"),
    "Execution Score": ("ref", "app/src/main/java/in/evorez/executing/domain/engine/ExecutionScoreCalculator.kt:35"),
    "Liquid Glass Navigation": ("ref", "app/src/main/java/in/evorez/executing/ui/navigation/EditionSlidingNavBar.kt:39"),
    "Six Design Editions": ("ref", "app/src/main/java/in/evorez/executing/domain/model/Models.kt:84"),
    "Eight Discipline Ranks": ("ref", "app/src/main/java/in/evorez/executing/domain/engine/DisciplineRankingEngine.kt:191"),
    "Swipe Complete/Skip": ("ref", "app/src/main/java/in/evorez/executing/ui/screens/tasks/TasksScreen.kt:1071"),
    "One-tap Completion": ("ref", "app/src/main/java/in/evorez/executing/ui/screens/tasks/TasksScreen.kt:229"),
    "Quick Logging": ("ref", "app/src/main/java/in/evorez/executing/ui/components/QuickLogBottomSheet.kt:129"),
    "App Lock": ("ref", "app/src/main/java/in/evorez/executing/platform/security/AppLockManager.kt:62"),
    "Notifications": ("ref", "app/src/main/java/in/evorez/executing/platform/notifications/ReminderScheduler.kt:64"),
    "Stable APK v1.0.0.2": ("ref", "app/build.gradle.kts:17"),
    "Official signed APK v1.0.0.3": ("ref", "app/build.gradle.kts:17"),
    "Signing certificate verification": ("ref", ".github/workflows/android-build.yml:475"),
    # facts that live outside the repository — ticked on the owner's word, and labelled as such
    "Git history backup": ("note", "outside the repo: the mirror lives on the owner's GitHub account"),
    "Encrypted signing keys backup": ("note", "outside the repo: keys held by the owner, not in this tree"),
    "Google Cloud project": ("note", "outside the repo: Google Cloud console"),
    "OAuth Production": ("note", "outside the repo: OAuth consent screen in the console"),
    "External users": ("note", "outside the repo: console test-user list"),
    "Domain ownership verification": ("note", "outside the repo: DNS record in the domain console"),
    "Privacy Policy hosting": ("note", "outside the repo: hosted page, linked at `SecondarySettingsScreens.kt:390`"),
    "Terms of Service hosting": ("note", "outside the repo: hosted page, linked from the same settings screen"),
    "Evorez.in landing page": ("note", "outside the repo: hosted site"),
    "Private release repository": ("note", "outside the repo: private GitHub release repository"),
    "Restore cannot activate Premium": ("ref", "app/src/main/java/in/evorez/executing/data/backup/BackupManager.kt:1437"),

    # ticks the code does not earn — downgraded instead of decorated
    "Safe theme fallback": ("downgrade",
        "the fallback exists (`migrateAppEdition` → `AppEdition.CLASSIC`, "
        "`domain/model/Models.kt:93-100`) but there is no user-facing message anywhere in `res/`, "
        "so the second half of this item is missing"),
    "Legendary Rank Artwork": ("downgrade",
        "no legendary artwork exists: `app/src/main/res/drawable` stops at `badge_rank_8_executor.xml`, "
        "and `find res -iname '*legend*'` returns nothing"),
}

SOURCE_HINT = ("app/src/main", "app/src/debug", "scripts/", "core/", "domain/", "data/", "ui/", "platform/")


def candidates(text: str) -> list[str]:
    """Identifiers worth grepping, most specific first."""
    seen: list[str] = []

    def add(token: str) -> None:
        token = token.strip().strip(".,;:()[]")
        if len(token) < 4 or token in seen:
            return
        if token.endswith((".kt", ".xml", ".json", ".md", ".kts", ".py", ".yml", ".yaml")):
            return
        seen.append(token)

    for m in BACKTICK.findall(text):
        if "/" in m and not m.endswith((".kt", ".xml", ".py", ".md")):
            continue
        add(m.split(":")[0])
    for m in SNAKE.findall(text):
        add(m)
    for m in DOTTED.findall(text):
        add(m)
    for m in CAMEL.findall(text):
        add(m)
    return seen


def grep(token: str) -> list[str]:
    try:
        out = subprocess.run(
            ["git", "grep", "-n", "-F", "--", token],
            cwd=ROOT, capture_output=True, text=True, timeout=40,
        ).stdout
    except (subprocess.SubprocessError, FileNotFoundError):
        return []
    hits = []
    for line in out.splitlines():
        path, _, rest = line.partition(":")
        if path.startswith(("docs/", ".claude/")) or path.startswith("scripts/") and token.islower():
            continue
        number, _, body = rest.partition(":")
        if not number.isdigit():
            continue
        if body.strip().startswith(("*", "//", "/*")) and token not in body.split("//", 1)[-1]:
            continue
        hits.append((path, int(number)))
    # prefer real source over docs/tests, and a definition over a mention
    def rank(hit: tuple[str, int]) -> tuple[int, int]:
        path, _ = hit
        src = 0 if any(path.startswith(h) or h in path for h in SOURCE_HINT) else 1
        test = 1 if "/test" in path or "Test.kt" in path else 0
        return (src, test)

    hits.sort(key=rank)
    return [f"{p}:{n}" for p, n in hits[:3]]


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--write", action="store_true")
    ap.add_argument("--unproved", action="store_true")
    args = ap.parse_args()

    path = CHECK if CHECK.exists() else FALLBACK
    lines = path.read_text().splitlines()
    proved = skipped = downgraded = 0
    unproved: list[tuple[str, str]] = []
    out: list[str] = []

    i = 0
    while i < len(lines):
        raw = lines[i]
        m = re.match(r"^- \[x\] (.*)$", raw)
        if not m:
            out.append(raw)
            i += 1
            continue
        body = m.group(1)
        cont: list[str] = []
        j = i + 1
        while j < len(lines) and lines[j].startswith("      "):
            cont.append(lines[j])
            j += 1
        full = body + " " + " ".join(c.strip() for c in cont)

        if re.search(r"`[\w./-]+\.(?:kts|kt|xml|json|yaml|yml|gradle|md|py)(?::\d+)?`", full):
            skipped += 1
            out.append(raw)
            out.extend(cont)
            i = j
            continue

        hit = ""
        for token in candidates(full):
            found = grep(token)
            if found:
                hit = f"{found[0]} · via `{token}`"
                break

        manual = next(((kind, val) for prefix, (kind, val) in MANUAL.items() if body.startswith(prefix)), None)
        if manual and manual[0] == "downgrade":
            downgraded += 1
            out.append(raw.replace("- [x] ", "- [ ] ", 1) + f" · **not done** — {manual[1]}")
            out.extend(cont)
            i = j
            continue
        if manual and manual[0] == "ref":
            hit = manual[1]
        elif manual and manual[0] == "note":
            hit = f"(note) {manual[1]}"

        if not hit:
            unproved.append((body, full))
            out.append(raw)
            out.extend(cont)
            i = j
            continue

        proved += 1
        if hit.startswith("(note) "):
            hit = hit[len("(note) "):]
        elif " · via " not in hit:
            hit = f"{hit} (file reference added by roadmap_prove)"
        if cont:
            cont[-1] = cont[-1] + f" · `{hit}`"
        else:
            out.append(raw + f" · `{hit}`")
        if cont:
            out.append(raw)
            out.extend(cont)
        i = j

    print(f"file              : {path.relative_to(ROOT)}")
    print(f"already referenced: {skipped}")
    print(f"proved now        : {proved}")
    print(f"downgraded        : {downgraded}")
    print(f"still without proof: {len(unproved)}")
    if args.unproved:
        print("\nno identifier in the tree matches these ticks:")
        for body, _ in unproved:
            print(f"  {body[:110]}")

    if args.write:
        path.write_text("\n".join(out) + "\n")
        print(f"\nwrote {path.relative_to(ROOT)}")
        return 0
    print("\ndry run — pass --write to attach the references")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
