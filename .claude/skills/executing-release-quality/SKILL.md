---
name: executing-release-quality
description: Decides whether Executing is actually shippable - billing entitlements, i18n placeholders and RTL, accessibility, CI, migrations, process death, unit and instrumented QA. Compile alone is never done, and no lint, test or check is ever disabled to obtain green.
---

# Executing — release quality

## Load this when

- A change is about to be called "done", merged, tagged or released.
- CI, workflows, Gradle gates or release signing are touched.
- Billing, entitlements, free/premium gating or Play policy is touched.
- Strings, locales, RTL, accessibility or the roadmap checklist are touched.
- A bug report says "it crashes on my phone" or "it lost my data".

## Non-negotiables

1. **Compile ≠ done.** Green `guard-compile` proves it builds. Done means: tests run, checks pass,
   evidence recorded, checklist ticked with the proof next to it.
2. **Never disable lint, a test, a rule or a check to get a green build.** Not with
   `abortOnError false`, not with `@Ignore`, not with a deleted assertion. If a check is wrong,
   fix the check and say why in the same change.
3. **Placeholders are load-bearing.** Every translated string keeps the format specifiers of its
   English original; a dropped `%1$d` is a crash. `scripts/audit.py` check F must report 0.
4. **RTL is a feature.** Urdu ships right-to-left: mirrored layouts, no hardcoded side, icons that
   flip only when they should.
5. **Entitlements go through `EntitlementManager`** and the resolved baseline. Never bypass it,
   never force `isLifetime`, never `!!` a `ProductDetails`, never call `launchBillingFlow` while
   the client is not ready.
6. **Migrations are release-blocking.** `migration_audit.py` exit 0, or the release does not ship.
7. `versionCode` / `versionName` only increase, and the version-pinning tests move in the same change.
8. Releases go through `release-official-signed.yml`. No direct merges to `main`, no force-push,
   no unsigned artifact shipped as a release.
9. Existing user data is never placed at risk to make a release easier.

## Official references — load only what the task needs

| Reference | Read it when |
|---|---|
| https://github.com/openai/plugins/tree/main/plugins/test-android-apps | designing the QA pass: what to drive on a device, in what order, what to record |
| https://github.com/android/skills | platform guidance on testing and Compose test patterns |
| https://developer.android.com/google/play/billing | billing correctness, acknowledgement, pending purchases, policy |
| https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper | verifying an upgrade before a release that bumps the schema |
| https://github.com/android/nowinandroid | reference CI shape and test layering |

A pure copy change needs none of them. A billing change needs Play Billing first. A release that
bumps the schema needs MigrationTestHelper before anything else.

## Repo anchors

- `.github/workflows/guard-compile.yml` — compile gate (annotations are readable from the sandbox)
- `.github/workflows/pre-release-gate.yml` — `lintRelease` + unit tests, parallel
- `.github/workflows/release-official-signed.yml` — signed release path
- `scripts/preflight.py`, `quality_bar.py`, `audit.py` (A–F), `migration_audit.py`
- `docs/ROADMAP-CHECKLIST.md` — the only task list; tick with evidence, date, commit
- `FEATURE_VERIFICATION_MATRIX.md`, `KNOWN_ISSUES.md`, `IMPLEMENTATION_STATUS.md`

## Verification (the order that counts)

1. `python3 scripts/preflight.py` → PASS.
2. `python3 scripts/audit.py` → A coverage reported, B not rising, D triaged, **E 0**, **F 0**.
   `python3 scripts/strings_audit.py` → exit 0: parse, duplicates, XML hygiene, placeholder parity,
   call-site arity all clean; coverage and Urdu bidi edges printed as numbers.
3. `python3 scripts/migration_audit.py` → exit 0.
4. `python3 scripts/quality_bar.py` → no metric above baseline.
5. CI: `compile_guard` green; read failures from check-run annotations, never from job logs.
6. Device pass for anything user-visible: cold start, rotation, process death, airplane mode,
   fresh install, sign-out lockdown.
7. Checklist updated with the commit hash and the evidence. No tick without one.

## Known gaps (as of 2026-12-24)

- **No lint configuration in the project** (`lint { }` block absent); lint only runs as the CI
  `lintRelease` task with defaults, so warnings are not a gate and nothing stops a regression
  locally.
- **No screenshot/UI regression tests** (no Roborazzi, no Paparazzi).
- **15 instrumented tests vs 66 unit test files** — device QA is mostly manual.
- No automated upgrade test (no `app/schemas/*.json`).
- Process-death and restore-under-kill behaviour has never been exercised in this workspace.
