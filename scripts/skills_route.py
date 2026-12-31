#!/usr/bin/env python3
"""Deterministic skill router.

Given a task description (English or Hinglish) and the files it touches, pick the few skills that
are worth reading before writing code. It is deliberately dumb: no model, no network, no
randomness. Same input always yields the same output, so a questionable route can be argued with.

    python3 scripts/skills_route.py "scroll ruk ruk ke chal raha hai"
    python3 scripts/skills_route.py "fix restore merge" --paths app/src/main/java/in/evorez/executing/data/backup/RestoreMergePlanner.kt
    python3 scripts/skills_route.py "release apk sign" --json --top 5

Three signals, in descending weight:

1. Path rules - a file under `ui/theme/` is a design-system question whether or not the words say
   so. The most reliable signal, because it cannot be phrased around.
2. Category keywords - English and Hinglish, mapped to a small set of domains, then to skills.
3. Description overlap - IDF-weighted tokens shared with each SKILL.md `description`.

Signal 3 is why this works for skills that do not exist yet: discovery is a glob over
`.claude/skills/*/SKILL.md`, so a new skill competes on its own description without anyone editing
this file. Signals 1 and 2 are the curated part.

Exit code is 0 when at least one plausible skill was found, 1 otherwise; a route is advice, not a
gate.
"""

from __future__ import annotations

import argparse
import json
import math
import re
import sys
from collections import defaultdict
from dataclasses import dataclass, field
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SKILLS_DIR = ROOT / ".claude" / "skills"

FRONT = re.compile(r"^---\s*$(.*?)^---\s*$", re.S | re.M)
NAME = re.compile(r"^name:\s*(.+)$", re.M)
DESC = re.compile(r"^description:\s*(?:>-?|\|)?\s*(.*)$", re.M)

STOP = frozenset(
    """a an the and or of to in on for with without when while is are was were be been being this that
    these those it its as at by from into over under about than then there here you your we our i me
    my use used using can should must does do did not no if else than per via""".split()
)

# Path fragments -> the skills that own that part of the tree. Longest fragment wins; the values are
# the skills a reviewer would expect a careful engineer to open first.
PATH_RULES: list[tuple[str, list[str], str]] = [
    ("ui/theme/", ["executing-design-system"], "theme is edition identity - restyle needs written approval"),
    ("ui/navigation/liquidglass", ["executing-design-system", "compose-navigation"], "Liquid Glass navigation is product"),
    ("ui/screens/", ["executing-design-system", "compose-ui", "mobile-android-design"], "screen layout and tokens"),
    ("ui/components/", ["compose-ui", "compose-component-design", "executing-design-system"], "reusable composables"),
    ("ui/", ["executing-design-system", "compose-ui"], "UI layer"),
    ("data/backup/", ["executing-data-safety", "state-and-background-footguns"], "backup and restore are data-loss paths"),
    ("data/cloud/", ["executing-data-safety"], "cloud sync and account isolation"),
    ("data/db/", ["executing-data-safety", "android-data-layer"], "Room schema, migrations"),
    ("data/preferences/", ["executing-data-safety", "android-data-layer"], "DataStore keys and defaults"),
    ("domain/engine/", ["testing-android-code", "android-architecture"], "pure logic - unit test it, no Android imports"),
    ("platform/", ["android-data-layer", "testing-android-code"], "services and receivers - Robolectric territory"),
    ("widget/", ["glance-appwidget-updates-and-memory", "glance-canonical-layouts"], "Glance widgets"),
    ("app/src/test/", ["testing-android-code", "test-driven-development"], "JVM/Robolectric tests"),
    ("app/src/androidtest/", ["testing-android-code", "android-emulator-skill"], "instrumented tests need an emulator"),
    ("app/build.gradle", ["android-gradle-logic", "gradle-build-performance"], "build configuration"),
    ("gradle/", ["android-gradle-logic", "gradle-build-performance"], "build logic"),
    ("androidmanifest.xml", ["android-intent-security", "android-permissions-security"], "exported components and permissions"),
    ("res/values/strings", ["executing-design-system"], "user-facing copy"),
    (".github/workflows/", ["ci-cd-and-automation", "gha-security-review"], "CI is a security surface"),
    ("scripts/", ["build-test-verify"], "repo tooling"),
]

# Domain lexicon. `hinglish` entries exist because the owner writes in both languages and a router
# that only understands English quietly returns nothing useful.
CATEGORIES: dict[str, dict] = {
    "performance": {
        "keywords": ["jank", "janky", "stutter", "lag", "laggy", "slow", "fps", "frame", "janky",
                     "recomposition", "recompose", "allocation", "memory", "leak", "anr", "startup",
                     "baseline", "profile", "profiling", "battery", "overdraw"],
        "hinglish": ["ruk", "rukta", "atak", "atakta", "dheema", "dheere", "jhatka", "bhaari", "garam"],
        "skills": ["compose-performance-audit", "executing-performance", "debugging-recompositions",
                   "optimizing-lazy-layouts", "banes-compose-performance", "android-profiler",
                   "generating-baseline-profiles"],
    },
    "design": {
        "keywords": ["ui", "ux", "design", "layout", "screen", "colour", "color", "spacing", "type",
                     "typography", "theme", "token", "glass", "card", "contrast", "density", "style",
                     "resource", "resources", "string", "strings", "copy", "i18n", "locale",
                     "translation", "localization"],
        "hinglish": ["dikh", "dikhta", "dikhai", "rang", "design", "screen", "chhota", "bada", "gol"],
        "skills": ["executing-design-system", "compose-ui", "mobile-android-design",
                   "android-design-guidelines", "ui-ux-pro-max"],
    },
    "data": {
        "keywords": ["room", "database", "db", "migration", "schema", "backup", "restore", "drive",
                     "datastore", "preferences", "account", "signout", "sync", "conflict", "entity",
                     "dao", "transaction", "encrypt", "export", "import"],
        "hinglish": ["data", "saman", "backup", "restore", "khata", "account"],
        "skills": ["executing-data-safety", "android-data-layer", "compose-data",
                   "state-and-background-footguns", "data-layer-footguns"],
    },
    "testing": {
        "keywords": ["test", "tests", "testing", "spec", "coverage", "robolectric", "junit", "flake",
                     "flaky", "assert", "regression", "verify", "verification"],
        "hinglish": ["test", "check", "janch", "pakka"],
        "skills": ["testing-android-code", "android-testing", "test-driven-development",
                   "compose-ui-testing-patterns", "testing-setup"],
    },
    "bugs": {
        "keywords": ["bug", "crash", "broken", "wrong", "regression", "diagnose", "debug", "error",
                     "exception", "null", "fail", "fails", "failing", "issue"],
        "hinglish": ["kharab", "bigad", "toot", "band", "gadbad", "galat", "fail"],
        "skills": ["diagnosing-bugs", "find-bugs", "debugging-and-error-recovery", "triage"],
    },
    "build": {
        "keywords": ["gradle", "r8", "proguard", "shrink", "ksp", "kapt", "compile", "build",
                     "dependency", "version", "agp", "kotlin", "module"],
        "hinglish": ["build", "compile"],
        "skills": ["android-gradle-logic", "gradle-build-performance", "r8-analyzer",
                   "configuring-r8-for-compose"],
    },
    "release": {
        "keywords": ["release", "apk", "aab", "sign", "signing", "keystore", "versioncode",
                     "versionname", "publish", "store", "workflow", "ci", "github", "artifact"],
        "hinglish": ["release", "bhejo", "publish", "sign"],
        "skills": ["executing-release-quality", "ci-cd-and-automation", "github-actions",
                   "shipping-and-launch"],
    },
    "security": {
        "keywords": ["security", "permission", "exported", "intent", "secret", "token", "credential",
                     "privacy", "vulnerability", "injection", "fileprovider", "jni"],
        "hinglish": ["secret", "suraksha", "permission"],
        "skills": ["android-permissions-security", "android-intent-security", "security-and-hardening",
                   "security-review"],
    },
    "accessibility": {
        "keywords": ["accessibility", "a11y", "talkback", "contentdescription", "contrast", "rtl",
                     "screenreader", "focusable", "touch", "target", "localization", "translation"],
        "hinglish": ["accessibility", "a11y"],
        "skills": ["android-accessibility", "accessibility-engineering", "executing-design-system"],
    },
    "architecture": {
        "keywords": ["refactor", "architecture", "structure", "split", "god", "class", "module",
                     "viewmodel", "state", "hoisting", "coupling", "layer"],
        "hinglish": ["refactor", "structure", "banto", "split"],
        "skills": ["codebase-design", "improve-codebase-architecture", "android-architecture",
                   "compose-architecture", "code-simplification"],
    },
    "review": {
        "keywords": ["review", "diff", "pr", "pull", "critique", "audit", "checklist", "quality"],
        "hinglish": ["review", "dekho", "audit"],
        "skills": ["code-review", "code-review-and-quality", "reviewing-changes", "footgun-scan"],
    },
    "planning": {
        "keywords": ["plan", "spec", "roadmap", "ticket", "breakdown", "design", "scope", "requirement",
                     "estimate", "approach"],
        "hinglish": ["plan", "soch", "kaise", "tayyar"],
        "skills": ["to-spec", "planning-and-task-breakdown", "to-tickets", "sharpen",
                   "spec-driven-development"],
    },
    "animation": {
        "keywords": ["animation", "animate", "transition", "motion", "gesture", "spring", "fade",
                     "slide", "easing"],
        "hinglish": ["animation", "hilta", "saral"],
        "skills": ["compose-animations", "animation-performance", "animate", "find-animation-opportunities"],
    },
    "billing": {
        "keywords": ["billing", "purchase", "subscription", "premium", "entitlement", "play", "price",
                     "product", "refund", "ads"],
        "hinglish": ["paisa", "payment", "kharid", "premium", "billing"],
        "skills": ["play-billing-library-version-upgrade", "play-policy-insights"],
    },
    "research": {
        "keywords": ["research", "compare", "library", "sdk", "upstream", "docs", "read", "article",
                     "video", "podcast"],
        "hinglish": ["research", "dekho", "padho"],
        "skills": ["research", "ui-research", "agent-reach", "grounded-writing"],
    },
}

CATEGORY_WEIGHT = 4.0
PATH_WEIGHT = 6.0
OVERLAP_WEIGHT = 3.0


@dataclass
class Skill:
    name: str
    description: str
    path: Path
    references: list[str] = field(default_factory=list)
    has_scripts: bool = False

    @property
    def text(self) -> str:
        return f"{self.name} {self.description}"


@dataclass
class Hit:
    skill: Skill
    score: float
    reasons: list[str]

    def as_dict(self) -> dict:
        return {
            "skill": self.skill.name,
            "score": round(self.score, 2),
            "why": self.reasons,
            "read": str(self.skill.path / "SKILL.md"),
            "references": self.skill.references,
            "has_scripts": self.skill.has_scripts,
        }


def parse_frontmatter(text: str) -> tuple[str, str]:
    block = FRONT.search(text)
    head = block.group(1) if block else text[:2000]
    name = NAME.search(head)
    desc = DESC.search(head)
    description = ""
    if desc:
        first = desc.group(1).strip()
        if first and not first.startswith(">"):
            description = first
        # YAML block scalars continue on indented lines; take them until a new key appears.
        start = head.find(desc.group(0)) + len(desc.group(0))
        for line in head[start:].splitlines():
            if not line.strip():
                continue
            if re.match(r"^[a-zA-Z_-]+:", line):
                break
            description += " " + line.strip()
    return (name.group(1).strip() if name else ""), description.strip()


def discover() -> list[Skill]:
    skills: list[Skill] = []
    for skill_md in sorted(SKILLS_DIR.glob("*/SKILL.md")):
        directory = skill_md.parent
        name, description = parse_frontmatter(skill_md.read_text(encoding="utf-8", errors="ignore"))
        refs = sorted(p.name for p in (directory / "references").glob("*.md")) if (directory / "references").is_dir() else []
        skills.append(
            Skill(
                name=name or directory.name,
                description=description,
                path=directory,
                references=refs,
                has_scripts=(directory / "scripts").is_dir(),
            )
        )
    return skills


def tokens(text: str) -> list[str]:
    lowered = text.lower().replace("_", " ")
    raw = re.findall(r"[a-z0-9]+", lowered)
    return [t for t in raw if len(t) > 1 and t not in STOP]


def build_idf(skills: list[Skill]) -> dict[str, float]:
    df: dict[str, int] = defaultdict(int)
    for skill in skills:
        for token in set(tokens(skill.text)):
            df[token] += 1
    total = max(len(skills), 1)
    return {token: math.log((total + 1) / (count + 1)) + 1.0 for token, count in df.items()}


def match_token(token: str, vocabulary: set[str]) -> str | None:
    """Exact first, then a *narrow* prefix rule.

    An early version matched on a 5-character shared prefix, which made "screen" hit
    "screenreader" and pulled accessibility guidance into every layout question. Stems are still
    useful ("recompos" -> "recomposition"), so the rule stays, tightened: the query token must be at
    least six characters and the candidate may overrun it by at most three. A compound word of
    double the length is a different word.
    """
    if token in vocabulary:
        return token
    if len(token) < 6:
        return None
    for candidate in sorted(vocabulary):
        if len(candidate) - len(token) > 3:
            continue
        if candidate.startswith(token) or token.startswith(candidate):
            return candidate
    return None


def route(task: str, paths: list[str], top: int) -> list[Hit]:
    skills = discover()
    by_name = {skill.name: skill for skill in skills}
    idf = build_idf(skills)
    query_tokens = tokens(task)
    lowered_paths = [p.lower().replace("\\", "/") for p in paths]

    scores: dict[str, float] = defaultdict(float)
    reasons: dict[str, list[str]] = defaultdict(list)

    # 1. Path rules.
    for fragment, owners, why in PATH_RULES:
        matched = [p for p in lowered_paths if fragment in p]
        if not matched:
            continue
        for rank, owner in enumerate(owners):
            if owner not in by_name:
                continue
            scores[owner] += PATH_WEIGHT / (1 + rank)
            reasons[owner].append(f"path: {fragment} ({why})")

    # 2. Category keywords, English and Hinglish.
    for category, spec in CATEGORIES.items():
        hits: list[str] = []
        wildcard = {t for t in spec["keywords"] if "*" in t}
        plain = {t for t in spec["keywords"] if "*" not in t} | set(spec["hinglish"])
        for token in query_tokens:
            if token in spec["hinglish"]:
                hits.append(f"{token} (hinglish)")
                continue
            found = match_token(token, plain)
            if found:
                hits.append(f"{found}{'' if found == token else f' <- {token}'}")
                continue
            for multi in wildcard:
                if multi.strip("*") in token:
                    hits.append(f"{multi} <- {token}")
                    break
        if not hits:
            continue
        unique = sorted(set(hits))
        # No truncation: a skill appended to a category must be scoreable, and the rank decay
        # already keeps the tail small. A [:6] slice silently dropped generating-baseline-profiles.
        for rank, skill in enumerate(spec["skills"]):
            if skill not in by_name:
                continue
            scores[skill] += CATEGORY_WEIGHT / (1 + 0.2 * rank) * min(len(unique), 3)
            reasons[skill].append(f"{category}: {', '.join(unique[:3])}")

    # 3. IDF-weighted description overlap, which is what lets an unknown future skill compete.
    if query_tokens:
        for skill in skills:
            vocab = set(tokens(skill.text))
            shared = sorted({t for t in query_tokens if match_token(t, vocab)})
            if not shared:
                continue
            weight = sum(idf.get(t, 1.0) for t in shared) / (1.0 + math.log(1 + len(query_tokens)))
            # Capped: generic words ("write", "code") appear in half the descriptions, and without a
            # ceiling a chatty description outranks a curated category. Discovery still works,
            # because a genuinely on-topic description clears the cap comfortably.
            scores[skill.name] += OVERLAP_WEIGHT * min(weight, 2.5)
            reasons[skill.name].append(f"description: {', '.join(shared[:4])}")
            # Three or more distinct query terms in a description is not a coincidence; it is the
            # skill talking about exactly this problem. Without the bonus a narrowly-titled skill
            # (generating-baseline-profiles) loses to a broad one that shares a single word.
            if len(shared) >= 3:
                scores[skill.name] += 3.0
                reasons[skill.name].append(f"description specificity: {len(shared)} query terms")

    if paths and not scores:
        reasons.setdefault("_", [])

    ranked = sorted(
        ((name, score) for name, score in scores.items() if name in by_name),
        key=lambda item: (-item[1], item[0]),
    )
    return [Hit(by_name[name], score, sorted(set(reasons[name]))) for name, score in ranked[:max(top, 1)]]


def render(task: str, paths: list[str], hits: list[Hit], total_skills: int) -> str:
    out = [
        f'TASK   "{task}"',
        f"PATHS  {', '.join(paths) if paths else '(none given)'}",
        f"INDEX  {total_skills} skills discovered by glob - new skills compete on their description",
        "",
    ]
    if not hits:
        out.append("ROUTE  no match. Widen the words, pass --paths, or browse .claude/skills/README.md.")
        return "\n".join(out)

    out.append(f"ROUTE  top {len(hits)}")
    for index, hit in enumerate(hits, 1):
        out.append(f"  {index}. {hit.skill.name:<34} {hit.score:6.2f}")
        for reason in hit.reasons:
            out.append(f"       - {reason}")
        if hit.skill.references:
            out.append(f"       references: {', '.join(hit.skill.references)}")
        if hit.skill.has_scripts:
            out.append("       has scripts - the skill can be executed, not just read")
    out += [
        "",
        "NEXT   read the SKILL.md files above before writing code; open references/ only when the",
        "       answer depends on a number the SKILL.md does not carry.",
        "VERIFY python3 scripts/skills_verify.py --skills " + ",".join(h.skill.name for h in hits),
        "",
        "A route is advice, not proof. Nothing here compiles, tests or runs the app.",
    ]
    return "\n".join(out)


def main() -> int:
    parser = argparse.ArgumentParser(description="Deterministic skill router (no model, no network).")
    parser.add_argument("task", help="what you are about to do, English or Hinglish")
    parser.add_argument("--paths", nargs="*", default=[], help="files or directories the change touches")
    parser.add_argument("--top", type=int, default=3, help="how many skills to return (default 3)")
    parser.add_argument("--expand", action="store_true", help="double the fan-out when the route looks thin")
    parser.add_argument("--json", action="store_true", help="machine-readable output")
    args = parser.parse_args()

    top = args.top * 2 if args.expand else args.top
    hits = route(args.task, args.paths, top)
    total = len(discover())

    if args.json:
        print(
            json.dumps(
                {
                    "task": args.task,
                    "paths": args.paths,
                    "indexed_skills": total,
                    "route": [hit.as_dict() for hit in hits],
                },
                indent=2,
            )
        )
    else:
        print(render(args.task, args.paths, hits, total))
    return 0 if hits else 1


if __name__ == "__main__":
    raise SystemExit(main())
