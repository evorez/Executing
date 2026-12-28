#!/usr/bin/env python3
"""Classify every pending roadmap item by *how it can actually be verified*.

The roadmap has ~270 open items and they are not all "needs a phone": parsers, engines and policies
are JVM tests, services and receivers are Robolectric, widgets and migrations need an emulator, and
Drive/OAuth/Play work needs the owner. This script assigns each pending row to exactly one bucket so
the remaining work can be planned instead of hand-waved.

    python3 scripts/verification_matrix.py            # print
    python3 scripts/verification_matrix.py --write     # rewrite docs/VERIFICATION-MATRIX.md

Bucket precedence: owner/external > physical device > emulator > Robolectric > JVM unit.
"""

from __future__ import annotations

import re
import sys
from collections import Counter, defaultdict
from dataclasses import dataclass
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ROADMAP = ROOT / "docs/ROADMAP-V4.1-AUDIT.md"
TARGET = ROOT / "docs/VERIFICATION-MATRIX.md"

ROW = re.compile(r"^- (✅|🟡|🔧|⬜|💎|❌) (.+)$")
PHASE = re.compile(r"^## (?:[^\w]*)(P\d+)")
SECTION = re.compile(r"^### (.+)$")

JVM, ROBOLECTRIC, EMULATOR, DEVICE, OWNER = (
    "JVM unit",
    "Robolectric",
    "Emulator instrumentation",
    "Physical device only",
    "Owner / external service",
)
BUCKETS = [JVM, ROBOLECTRIC, EMULATOR, DEVICE, OWNER]

# 1. Anything that needs an account, console, store or release is the owner's, whatever else it says.
OWNER_HINTS = (
    "drive", "oauth", "play console", "play store", "billing", "license tester", "admob",
    "google cloud", "signing", "signed release", "release only", "privacy policy", "rights review",
    "content accuracy", "public-domain", "licensed content", "book-cover", "versioncode",
    "50mb", "application-size", "policy compliance", "device smoke", "upgrade/migration",
)

# 2. Things only the real hardware can answer.
DEVICE_HINTS = (
    "vibration", "vibrate", "sound", "audio", "tone", "waveform", "biometric", "battery",
    "performance", "stutter", "frame", "hz", "memory", "anr", "overlay", "tile", "lockscreen",
    "hardware", "camera", "wallpaper", "refresh rate", "bluetooth", "notification channel",
    "haptic", "mic", "recording",
)

# 3. Widgets, launchers, migrations and process death need a running Android image.
EMULATOR_HINTS = (
    "widget", "launcher", "app icon", "shortcut", "migration", "process death", "rotation",
    "restore", "reboot", "timezone", "notification", "onboarding", "screen",
)

PATH_RULES = [
    (re.compile(r"domain/engine/"), JVM),
    (re.compile(r"domain/(model|entitlement|billing)/"), JVM),
    (re.compile(r"ui/"), EMULATOR),
    (re.compile(r"widget/"), EMULATOR),
    (re.compile(r"platform/(focus|journal|notifications)/"), ROBOLECTRIC),
    (re.compile(r"data/(db|preferences|backup|cloud)/"), ROBOLECTRIC),
]


@dataclass
class Item:
    phase: str
    section: str
    mark: str
    title: str
    bucket: str
    evidence: str


def classify(text: str, section: str) -> tuple[str, str]:
    lowered = text.lower()

    for hint in OWNER_HINTS:
        if hint in lowered:
            return OWNER, f"mentions “{hint}”"

    for hint in DEVICE_HINTS:
        if hint in lowered:
            return DEVICE, f"mentions “{hint}”"

    for pattern, bucket in PATH_RULES:
        match = pattern.search(text)
        if match:
            return bucket, f"evidence in `{match.group(0)}`"

    for hint in EMULATOR_HINTS:
        if hint in lowered:
            return EMULATOR, f"mentions “{hint}”"

    lowered_section = section.lower()
    if any(word in lowered_section for word in ("performance", "dashboard", "personalization")):
        return DEVICE, "section is behaviour/polish on hardware"
    if any(word in lowered_section for word in ("engine", "logic", "safety", "separation", "productivity")):
        return JVM, "section is logic"
    return ROBOLECTRIC, "default: framework behaviour observable under Robolectric"


def parse() -> list[Item]:
    items: list[Item] = []
    phase = "P?"
    section = ""
    for line in ROADMAP.read_text().splitlines():
        phase_match = PHASE.match(line)
        if phase_match:
            phase = phase_match.group(1)
            section = ""
            continue
        section_match = SECTION.match(line)
        if section_match:
            section = section_match.group(1)
            continue
        row = ROW.match(line)
        if not row or row.group(1) in ("✅", "❌"):
            continue
        mark, rest = row.group(1), row.group(2)
        bucket, why = classify(rest, section)
        items.append(Item(phase, section, mark, rest.split(" — ", 1)[0], bucket, why))
    return items


def render(items: list[Item]) -> str:
    by_bucket: dict[str, list[Item]] = defaultdict(list)
    for item in items:
        by_bucket[item.bucket].append(item)

    per_phase: dict[str, Counter[str]] = defaultdict(Counter)
    for item in items:
        per_phase[item.phase][item.bucket] += 1

    total = len(items)
    lines = [
        "# Verification Matrix (generated)",
        "",
        "Generated from `docs/ROADMAP-V4.1-AUDIT.md` by `scripts/verification_matrix.py`.",
        "Every pending row is assigned exactly one way it can be proven, in this precedence:",
        "owner/external → physical device → emulator → Robolectric → JVM unit.",
        "",
        f"**{total} pending items classified**",
        "",
        "| Bucket | Items | Share |",
        "|---|---|---|",
    ]
    for bucket in BUCKETS:
        count = len(by_bucket.get(bucket, []))
        lines.append(f"| {bucket} | {count} | {count * 100 // total}% |")

    lines += [
        "",
        "## Per phase",
        "",
        "| Phase | JVM unit | Robolectric | Emulator | Physical device | Owner / external | Total |",
        "|---|---|---|---|---|---|---|",
    ]
    for phase in sorted(per_phase, key=lambda p: int(p[1:])):
        row = per_phase[phase]
        cells = [str(row[b]) for b in BUCKETS]
        lines.append(f"| {phase} | " + " | ".join(cells) + f" | {sum(row.values())} |")

    yellow = sum(1 for item in items if item.mark == "🟡")
    others = total - yellow
    device = len(by_bucket.get(DEVICE, []))
    owner = len(by_bucket.get(OWNER, []))
    automated = total - device - owner
    lines += [
        "",
        "## Reconciliation: the “217 pending” headline vs the “206-item device list”",
        "",
        "The two numbers measured different axes, and neither was a device count. With this run:",
        "",
        f"- **{yellow}** rows are marked 🟡 (“code exists, needs confirmation”) — the roadmap headline. "
        f"The other **{others}** pending rows are ⬜ not-started or 💎 premium, which are not verification at all.",
        f"- **{total}** rows are still open in total. The superseded “206-item device list” was a hand count that "
        "mixed verification rows, owner rows and premium rows; the only defensible device figure is the "
        "classification below.",
        f"- Of the {total} open rows, **{device}** need real hardware, **{owner}** need the owner or an external "
        f"service, and **{automated}** are automatable here (JVM + Robolectric + emulator).",
        f"- Device + owner together are **{device + owner}** rows — that, not 206, is the honest "
        "“cannot be finished by an agent alone” number, and every one of them is listed by name below.",
        "",
        "## Items by bucket",
        "",
    ]
    for bucket in BUCKETS:
        bucket_items = by_bucket.get(bucket, [])
        lines.append(f"### {bucket} — {len(bucket_items)}")
        lines.append("")
        current_phase = None
        for item in bucket_items:
            if item.phase != current_phase:
                current_phase = item.phase
                lines.append(f"_{item.phase}_")
            lines.append(f"- [ ] **{item.phase}** {item.title} — {item.evidence}")
        lines.append("")

    return "\n".join(lines)


def main() -> int:
    items = parse()
    text = render(items)
    if "--write" in sys.argv:
        TARGET.write_text(text)
        print(f"wrote {TARGET.relative_to(ROOT)} — {len(items)} pending items classified")
    else:
        print(text)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
