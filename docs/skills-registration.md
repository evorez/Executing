# Skills registration — 2026-12-24

Docs-only turn. **No source change, no dependency upgrade, no push, no release.** Roadmap,
account policy (account mandatory, sign-out = lockdown) and existing user data are untouched.

## What was registered

| File | Role |
|---|---|
| `CLAUDE.md` § *Pillar skills* (new, before *Skill routing*) | routing layer: which pillar loads when, and what proof it demands |
| `.claude/skills/executing-design-system/SKILL.md` | typography, spacing, semantic colour, cards, contrast, glass, navigation, responsive, light/dark |
| `.claude/skills/executing-data-safety/SKILL.md` | offline-first Room/DataStore, migrations, account isolation, atomic backup/restore, encryption, WorkManager, verified Drive identity |
| `.claude/skills/executing-performance/SKILL.md` | cold start, scrolling, recompositions, frame deadlines, memory, APK size, low-end, battery |
| `.claude/skills/executing-release-quality/SKILL.md` | billing entitlements, i18n placeholders/RTL, accessibility, CI, migration, process death, QA |

Official references are distributed across the four skills with a **"read it when"** column, so a
task loads one reference, not the list: Material 3 and `android/skills` for design;
offline-first, MigrationTestHelper, Drive `appDataFolder` and `PeriodicWorkRequest` for data;
`android/skills`, `chrisbanes/skills` and nowinandroid for performance; the `test-android-apps`
plugin, Play Billing and MigrationTestHelper for release.

## Duplicates (declared, not hidden)

The catalogue already holds 173 skills. The four pillars are **policy + evidence gates + repo
anchors**, not new techniques, so overlap is expected — and each pillar names the technique skills
it routes into instead of copying them.

| Pillar | Overlapping existing skills | Difference that justifies the pillar |
|---|---|---|
| design-system | `mobile-android-design`, `android-design-guidelines`, `compose-component-design`, `accessibility-engineering`, `android-accessibility`, `adaptive`, `animate`, `animation-vocabulary`, `break-ui` (9) | the catalogue teaches components; the pillar adds the Executing rules: edition identity is immutable, tokens are mandatory, glass stays optional, screenshots are required before/after |
| data-safety | `android-data-layer`, `data-layer-footguns`, `android-permissions-security`, `security-and-hardening`, `android-intent-security` (5) | the catalogue teaches Room/WorkManager; the pillar adds "never SYNCED without a confirmed upload", account-mandatory isolation, and `migration_audit.py` as a gate |
| performance | `compose-performance-audit`, `auditing-compose-performance`, `debugging-recompositions`, `tracing-recompositions-at-runtime`, `visualizing-recomposition-cascades`, `jetpack-compose-performance`, `banes-compose-performance`, `optimizing-lazy-layouts`, `configuring-lazy-prefetch`, `animation-performance`, `android-benchmark-comparison`, `android-profiler`, `generating-baseline-profiles`, `enforcing-stability-in-ci`, `using-efficient-effects`, `choosing-derivedstateof`, `avoiding-subcomposition-pitfalls`, `bitmap-memory-analyzer` (18) | the catalogue teaches measurement techniques; the pillar adds "no optimisation without a before/after number from a named device" and battery/glass constraints |
| release-quality | `android-testing`, `testing-android-code`, `compose-ui-testing-patterns`, `test-driven-development`, `testing-setup`, `build-test-verify`, `ci-cd-and-automation`, `gha-security-review`, `play-policy-insights`, `play-billing-library-version-upgrade`, `release-kotlin-library`, `changelog`, `git-workflow-and-versioning`, `code-review`, `code-review-and-quality`, `reviewing-changes` (16) | the catalogue teaches testing and CI; the pillar adds "compile ≠ done", "never disable a check to go green", placeholder parity and the checklist-tick rule |

Routing table check: **44 of 45** backticked skill names in `CLAUDE.md` resolve to a real directory
under `.claude/skills/` — the 45th match was the prose word `likely`, not a route. No dangling
routes.

## Actual gaps found while writing the skills

These are facts about this repo, not wishes. Each pillar now states its own gap; this is the list.

| # | Gap | Where it bites | Pillar |
|---|---|---|---|
| 1 | `app/schemas/*.json` is not committed and only appears during a Gradle build | `MigrationTestHelper` cannot run → **no automated upgrade test** exists | data-safety, release-quality |
| 2 | No `:benchmark` / macrobenchmark module, no `baseline-prof.txt` | startup and jank are ad-hoc `adb` numbers, nothing regresses automatically | performance |
| 3 | No `lint { }` configuration in any Gradle file | lint runs only as the CI `lintRelease` task with defaults; warnings are not a gate | release-quality |
| 4 | No screenshot harness (no Roborazzi, no Paparazzi), no `docs/screenshots/` | the design pillar's before/after rule is enforced by a human, not by a check | design-system, release-quality |
| 5 | 15 instrumented test files vs 66 unit test files | device QA is mostly manual; process death and restore-under-kill are unexercised | release-quality |
| 6 | Cloud backup/restore has never been run on a device in this workspace | every "built" claim there is code-reading plus unit tests | data-safety |
| 7 | Glass cost on low-end GPUs is unmeasured | "effects are optional" is a code path, not a measured budget | performance |

## How each skill will be verified

| Skill | Verifiable today (automated) | Verifiable today (manual) | Needs building before it can be fully verified |
|---|---|---|---|
| design-system | `quality_bar.py` (raw colours, previews, literals), `audit.py` B, `preflight.py` | before/after screenshots light+dark, Urdu RTL pass, contrast by hand, TalkBack pass | screenshot tests (Roborazzi), contrast check |
| data-safety | `migration_audit.py` (6 guarantees), `audit.py` D/E, `preflight.py` | the 7 device tests in `docs/sprint1/17`, wrong-account attempt, airplane mode, disk full | schema JSONs + `MigrationTestHelper` suite |
| performance | `quality_bar.py`, `scorecard.py --gaps` | `adb shell am start -W`, Perfetto trace, APK size diff | macrobenchmark module, CI perf gate, frame-time baseline |
| release-quality | `preflight.py`, `audit.py` A–F, `migration_audit.py`, `quality_bar.py`, `guard-compile`, `pre-release-gate` | device matrix, process death, fresh install, billing sandbox | lint config as a gate, instrumented migration test |

Every pillar's definition of done ends in the same place: a command that exits 0, a number, or a
screenshot — never an adjective.
