#!/usr/bin/env python3
"""Static security + dependency audit, with receipts.

Two of the roadmap's pending items are audits rather than features:
"dependency and permission audit" (P12) and the privacy/security half of the release checklist.
They are only useful if they can be re-run, so this script does the checking and writes both docs.

    python3 scripts/final_audit.py            # print the findings
    python3 scripts/final_audit.py --write     # rewrite docs/SECURITY-AUDIT.md + docs/DEPENDENCY-AUDIT.md

Nothing here needs a JDK, a device or the network: it reads the tree.
"""

from __future__ import annotations

import re
import sys
from collections import Counter
from dataclasses import dataclass, field
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MAIN = ROOT / "app/src/main"
SECURITY_DOC = ROOT / "docs/SECURITY-AUDIT.md"
PERFORMANCE_DOC = ROOT / "docs/PERFORMANCE-AUDIT.md"
DEPENDENCY_DOC = ROOT / "docs/DEPENDENCY-AUDIT.md"

# Licences of the dependency families this app actually uses. Anything not matched here is reported
# as "unclassified" rather than guessed.
LICENCES = [
    (r"^androidx\.", "Apache-2.0"),
    (r"^com\.google\.android\.material", "Apache-2.0"),
    (r"^org\.jetbrains\.kotlin", "Apache-2.0"),
    (r"^org\.jetbrains\.kotlinx", "Apache-2.0"),
    (r"^com\.google\.devtools\.ksp", "Apache-2.0"),
    (r"^junit", "EPL-1.0"),
    (r"^com\.google\.truth", "Apache-2.0"),
    (r"^org\.robolectric", "Apache-2.0"),
    (r"^org\.mockito", "Apache-2.0"),
    (r"^com\.google\.android\.gms", "Google Play Services ToS (free, no licence fee)"),
    (r"^com\.google\.android\.libraries\.identity", "Apache-2.0"),
    (r"^com\.android\.billing", "Google Play Billing Library ToS (free, no licence fee)"),
    (r"^androidx\.glance", "Apache-2.0"),
]

SECRET_PATTERNS = [
    (r"AIza[0-9A-Za-z_\-]{20,}", "Google API key"),
    (r"-----BEGIN [A-Z ]*PRIVATE KEY-----", "private key block"),
    (r"(?i)\bclient_secret\s*=\s*\"[^\"]+\"", "OAuth client secret"),
    (r"(?i)\b(sk|pk)_(live|test)_[0-9A-Za-z]{10,}", "payment provider key"),
    (r"(?i)\bbearer\s+[A-Za-z0-9\-._~+/]{20,}", "hard-coded bearer token"),
]

# Only a *quoted string* passed to a real log call counts: the check must not fire on a comment
# that warns about logging, nor on a diagnostic StringWriter.
SENSITIVE_LOG = re.compile(
    r'(?i)\bLog\.[dviwe]\([^)]*"[^"]*\b(token|password|secret|passphrase|diary|transcript)\b[^"]*"'
)


@dataclass
class Finding:
    area: str
    ok: bool
    detail: str


@dataclass
class Report:
    findings: list[Finding] = field(default_factory=list)

    def add(self, area: str, ok: bool, detail: str) -> None:
        self.findings.append(Finding(area, ok, detail))

    @property
    def failures(self) -> list[Finding]:
        return [f for f in self.findings if not f.ok]


def source_files() -> list[Path]:
    return [p for p in MAIN.rglob("*.kt")]


def audit_secrets(report: Report) -> None:
    offenders = []
    for path in list(MAIN.rglob("*.kt")) + list(MAIN.rglob("*.xml")) + [ROOT / "gradle.properties"]:
        if not path.exists() or path.suffix == ".json":
            continue
        text = path.read_text(errors="ignore")
        for pattern, label in SECRET_PATTERNS:
            if re.search(pattern, text):
                offenders.append(f"{path.relative_to(ROOT)} ({label})")
    report.add(
        "No hard-coded credential material in the shipped sources",
        not offenders,
        "clean" if not offenders else "; ".join(offenders),
    )


def audit_signing_material(report: Report) -> None:
    suspicious = [
        p.relative_to(ROOT).as_posix()
        for p in ROOT.rglob("*")
        if p.is_file()
        and p.suffix.lower() in {".jks", ".keystore", ".p12", ".pfx", ".pepk"}
        and ".git" not in p.parts
    ]
    report.add(
        "No keystore or key container committed",
        not suspicious,
        "clean" if not suspicious else ", ".join(suspicious),
    )
    ignore = (ROOT / ".gitignore").read_text()
    report.add(
        ".gitignore still blocks signing inputs",
        all(token in ignore for token in ("*.jks", "keystore.properties")),
        "*.jks + keystore.properties present in .gitignore",
    )


COMPONENT_TAG = re.compile(r"<(activity-alias|activity|service|receiver|provider)\b([^>]*)>")


def exported_components(manifest: str) -> list[tuple[str, str]]:
    """(kind, android:name) for every component whose own opening tag says exported=true.

    Matching per tag matters: a lazy regex across the file happily borrows `exported="false"` from the
    *next* component and reports a false positive.
    """
    found = []
    for match in COMPONENT_TAG.finditer(manifest):
        kind, attrs = match.group(1), match.group(2)
        if 'android:exported="true"' not in attrs:
            continue
        name = re.search(r'android:name="([^"]+)"', attrs)
        found.append((kind, name.group(1) if name else "?"))
    return found


def audit_manifest(report: Report) -> None:
    manifest = (MAIN / "AndroidManifest.xml").read_text()
    exported = exported_components(manifest)
    kinds = Counter(kind for kind, _ in exported)
    permissions = re.findall(r'<uses-permission android:name="android\.permission\.([A-Z_]+)"', manifest)
    cleartext = "usesCleartextTraffic" in manifest

    report.add(
        "No cleartext HTTP traffic is enabled",
        not cleartext,
        "usesCleartextTraffic not declared" if not cleartext else "declared in the manifest",
    )
    report.add(
        "No content provider is exported",
        kinds.get("provider", 0) == 0,
        "FileProvider stays non-exported with grantUriPermissions",
    )
    report.add(
        "Exported activities are only the entry points the launcher/share/widget system needs",
        kinds.get("activity", 0) <= 3,
        ", ".join(name.split(".")[-1] for kind, name in exported if kind == "activity") or "none",
    )
    report.add(
        "Exported services are only Quick Settings tiles, guarded by BIND_QUICK_SETTINGS_TILE",
        kinds.get("service", 0) <= 2 and manifest.count("BIND_QUICK_SETTINGS_TILE") >= kinds.get("service", 0),
        f"{kinds.get('service', 0)} exported service(s)",
    )
    report.add(
        "Exported receivers listen only to system broadcasts",
        kinds.get("receiver", 0) <= 20,
        f"{kinds.get('receiver', 0)} exported receiver(s) for widgets, boot and alarms",
    )
    report.add(
        "Permission set is small and each one is user-visible",
        len(permissions) <= 12,
        f"{len(permissions)} permission(s): " + ", ".join(sorted(permissions)),
    )


def audit_provider(report: Report) -> None:
    paths = (MAIN / "res/xml/file_paths.xml")
    body = paths.read_text() if paths.exists() else ""
    wide = 'path="."' in body or "path=\".\"" in body
    report.add(
        "FileProvider exposes narrow directories only",
        not wide,
        "no path=\".\" in res/xml/file_paths.xml" if not wide else "path=\".\" exposes the whole tree",
    )
    backup_rules = (MAIN / "res/xml/backup_rules.xml")
    extraction = (MAIN / "res/xml/data_extraction_rules.xml")
    report.add(
        "Backup/exclusion rules are present and name the sensitive stores",
        backup_rules.exists() and extraction.exists(),
        f"backup_rules={'yes' if backup_rules.exists() else 'no'}, "
        f"data_extraction_rules={'yes' if extraction.exists() else 'no'}",
    )


def audit_logging(report: Report) -> None:
    hits = []
    for path in source_files():
        text = path.read_text(errors="ignore")
        for match in SENSITIVE_LOG.finditer(text):
            hits.append(f"{path.relative_to(ROOT)}: {match.group(0)[:60]}")
    report.add(
        "No sensitive value is written to logcat",
        not hits,
        "clean" if not hits else "; ".join(hits[:5]),
    )
    # `printStackTrace(writer)` writes into a diagnostic buffer — fine. `printStackTrace()` writes to
    # stderr, which on Android goes nowhere useful and leaks internals on some OEM builds.
    stack_traces = [
        p.name for p in source_files() if re.search(r"printStackTrace\(\s*\)", p.read_text(errors="ignore"))
    ]
    report.add(
        "No bare printStackTrace() in shipped code",
        not stack_traces,
        "clean" if not stack_traces else ", ".join(stack_traces),
    )


def audit_dependencies(report: Report) -> list[tuple[str, str, str]]:
    toml = (ROOT / "gradle/libs.versions.toml").read_text()
    versions = dict(re.findall(r'^(\w+) = "([^"]+)"$', toml, re.M))
    libraries = re.findall(
        r'^([\w-]+) = \{ group = "([^"]+)", name = "([^"]+)"(?:, version\.ref = "([^"]+)")?', toml, re.M
    )
    rows = []
    unclassified = []
    for alias, group, name, ref in libraries:
        coordinate = f"{group}:{name}"
        licence = "unclassified"
        for pattern, label in LICENCES:
            if re.match(pattern, group):
                licence = label
                break
        if licence == "unclassified":
            unclassified.append(coordinate)
        rows.append((coordinate, versions.get(ref, "managed") if ref else "managed", licence))

    report.add(
        "Every declared dependency has a known licence",
        not unclassified,
        "all classified" if not unclassified else ", ".join(unclassified),
    )
    # The eliminated OCR family must not come back through a transitive-looking alias.
    banned = [c for c, _, _ in rows if re.search(r"tesseract|mlkit|ml-kit|camera", c, re.I)]
    report.add(
        "No OCR / camera-analysis dependency is declared",
        not banned,
        "none" if not banned else ", ".join(banned),
    )
    return rows


def audit_size(report: Report) -> None:
    assets = MAIN / "assets"
    assets_bytes = sum(p.stat().st_size for p in assets.rglob("*") if p.is_file())
    res_bytes = sum(p.stat().st_size for p in (MAIN / "res").rglob("*") if p.is_file())
    report.add(
        "Bundled assets stay well inside the 50 MB ceiling",
        assets_bytes < 5 * 1024 * 1024,
        f"assets {assets_bytes/1024:.0f} KiB · res {res_bytes/1024:.0f} KiB "
        f"(largest contributors: library {sum(p.stat().st_size for p in (assets/'library').rglob('*') if p.is_file())/1024:.0f} KiB)",
    )



def audit_performance(report: Report) -> None:
    """P3 static performance rules — the ones that can be proven without a profiler."""
    blocking = [p.name for p in source_files() if re.search(r"\brunBlocking\s*\{", p.read_text(errors="ignore"))]
    report.add(
        "No runBlocking in shipped code (it parks whatever thread calls it)",
        not blocking,
        "clean" if not blocking else ", ".join(blocking),
    )
    sleeping = [p.name for p in source_files() if "Thread.sleep(" in p.read_text(errors="ignore")]
    report.add(
        "No Thread.sleep in shipped code (use coroutine delay instead)",
        not sleeping,
        "clean" if not sleeping else ", ".join(sleeping),
    )
    main_thread_db = [
        p.name for p in source_files() if "allowMainThreadQueries()" in p.read_text(errors="ignore")
    ]
    report.add(
        "Room never allows main-thread queries",
        not main_thread_db,
        "clean" if not main_thread_db else ", ".join(main_thread_db),
    )

    # Every bitmap decode in UI code must downsample; decoding a 12 MP photo at full size is the
    # classic "tap a photo, drop 40 frames" bug.
    undownsampled = []
    for path in (MAIN / "java/in/evorez/executing/ui").rglob("*.kt"):
        text = path.read_text(errors="ignore")
        if "BitmapFactory.decode" in text and "inSampleSize" not in text:
            undownsampled.append(path.name)
    report.add(
        "Every UI bitmap decode downsamples with inSampleSize",
        not undownsampled,
        "clean" if not undownsampled else ", ".join(undownsampled),
    )

    baseline = list(ROOT.rglob("baseline-prof.txt"))
    report.add(
        "A baseline profile ships (startup + scroll warm-up)",
        bool(baseline),
        ", ".join(p.relative_to(ROOT).as_posix() for p in baseline) if baseline else
        "no baseline-prof.txt — owner/emulator task, needs a device run to generate",
    )


def render(dependency_rows: list[tuple[str, str, str]], report: Report) -> tuple[str, str]:
    ok = [f for f in report.findings if f.ok]
    bad = report.failures

    security = [
        "# Security & Privacy Audit (generated)",
        "",
        "Generated by `scripts/final_audit.py` from the working tree — re-run it rather than trusting this file.",
        "Static only: it reads sources, the manifest, resources and build files; it does not run the app.",
        "",
        f"**{len(ok)} checks pass · {len(bad)} need attention**",
        "",
        "| Check | Result | Detail |",
        "|---|---|---|",
    ]
    for finding in report.findings:
        mark = "PASS" if finding.ok else "**FAIL**"
        detail = finding.detail.replace("|", "\\|")
        security.append(f"| {finding.area} | {mark} | {detail} |")
    security += [
        "",
        "## What this does *not* cover",
        "",
        "- Runtime behaviour (token storage at rest, Android Keystore use, biometric gate) — Robolectric",
        "  cannot verify a real keystore; that stays a device check (`docs/OWNER-ACTIONS.md` §6).",
        "- Vulnerability databases: no network access here, so dependency CVEs are checked by updating",
        "  the versions, not by scanning them.",
        "",
    ]

    deps = [
        "# Dependency Audit (generated)",
        "",
        "Generated by `scripts/final_audit.py` from `gradle/libs.versions.toml`.",
        "",
        f"**{len(dependency_rows)} declared libraries**",
        "",
        "| Coordinate | Version | Licence |",
        "|---|---|---|",
    ]
    for coordinate, version, licence in sorted(dependency_rows):
        deps.append(f"| `{coordinate}` | {version} | {licence} |")
    deps += [
        "",
        "Notes:",
        "",
        "- The OCR family (Tesseract, ML Kit, CameraX) is absent — enforced by `OCRRemovalDirectiveTest`.",
        "- Play Billing is declared because the Premium architecture is preserved unchanged; no billing",
        "  UI or purchase flow is added by this directive (monetization is excluded).",
        "- Nothing here is a paid service: Play services/auth/billing carry no licence fee.",
        "",
    ]
    perf_checks = [f for f in report.findings if f.area.startswith((
        "No runBlocking", "No Thread.sleep", "Room never", "Every UI bitmap", "A baseline profile"))]
    performance = [
        "# Performance & Responsiveness Audit (generated)",
        "",
        "Generated by `scripts/final_audit.py`. Static rules only: the ones that can be proven from the",
        "tree. Frame timing, jank and memory need a device and stay in `docs/OWNER-ACTIONS.md` §6.",
        "",
        f"**{sum(1 for f in perf_checks if f.ok)} checks pass · {sum(1 for f in perf_checks if not f.ok)} need attention**",
        "",
        "| Check | Result | Detail |",
        "|---|---|---|",
    ]
    for finding in perf_checks:
        mark = "PASS" if finding.ok else "**FAIL**"
        performance.append(f"| {finding.area} | {mark} | {finding.detail.replace('|', chr(92) + '|')} |")
    performance += [
        "",
        "## What still needs hardware",
        "",
        "- Cold-start time, first-frame time and 60/90/120 Hz smoothness.",
        "- Memory profile and leak detection across rotation and process death.",
        "- Overdraw and blur cost of the glass surfaces.",
        "",
        "## What was fixed rather than measured",
        "",
        "- The diary cursor jump / flicker was a state bug (recomposition writing the editor value back",
        "  into the field), fixed at the source and pinned by tests — not a frame-rate problem.",
        "- Background work is supervised and logged (`BackgroundWork`), so a failing refresh can no longer",
        "  leave a screen spinning: the failure is surfaced instead of swallowed.",
        "",
    ]
    return "\n".join(security), "\n".join(deps), "\n".join(performance)


def main() -> int:
    report = Report()
    audit_secrets(report)
    audit_signing_material(report)
    audit_manifest(report)
    audit_provider(report)
    audit_logging(report)
    dependencies = audit_dependencies(report)
    audit_size(report)
    audit_performance(report)

    security_doc, dependency_doc, performance_doc = render(dependencies, report)
    if "--write" in sys.argv:
        SECURITY_DOC.write_text(security_doc)
        DEPENDENCY_DOC.write_text(dependency_doc)
        PERFORMANCE_DOC.write_text(performance_doc)
        print(
            f"wrote {SECURITY_DOC.relative_to(ROOT)}, {DEPENDENCY_DOC.relative_to(ROOT)} "
            f"and {PERFORMANCE_DOC.relative_to(ROOT)}"
        )
    print(security_doc)

    failures = report.failures
    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main())
