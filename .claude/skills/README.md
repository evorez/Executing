# Installed skills — inventory & usage

**176 active skills**: 171 vendored from 15 licence-clean upstreams, plus **5 repo-authored skills**
(the four `executing-*` pillars and the pipeline) that exist only here. Every skill is Markdown-first
(`SKILL.md` + references); the only binary was an unreferenced 1.6 MB screenshot, which was dropped.

**Nothing here changes the app.** These are instruction files for whoever (human or agent) works on the
repository next. No skill has been applied to `app/src` — the app tree is byte-identical to release
commit `d2a438e`.

Installed 2026-12-24. Third-party licences sit beside the skills they cover (`LICENSE*`). Upstream
READMEs are kept verbatim as `UPSTREAM-README*.md`.

---

## Bundles

| Bundle | Source | License | Pinned | Skills |
|---|---|---|---|---|
| Android platform | [android/skills](https://github.com/android/skills) | Apache-2.0 (`LICENSE-android-skills.txt`) | `c3391a1` | 22 |
| Compose & Kotlin craft | [chrisbanes/skills](https://github.com/chrisbanes/skills) | Apache-2.0 (`LICENSE-chrisbanes-skills.txt`) | `1936f73` | 16 |
| Compose performance | [skydoves/compose-performance-skills](https://github.com/skydoves/compose-performance-skills) | Apache-2.0 (`LICENSE-skydoves-compose-performance-skills.txt`) | `1b32f81` | 21 |
| Android delivery | [bitwarden/android](https://github.com/bitwarden/android) | Apache-2.0 (`LICENSE-bitwarden-android.txt`) | `5065b15` | 8 |
| Kotlin footguns | [maxrave-dev/kotlin-footguns](https://github.com/maxrave-dev/kotlin-footguns) | MIT (`LICENSE-maxrave-kotlin-footguns.txt`) | `2c391bc` | 7 |
| Engineering quality | [addyosmani/agent-skills](https://github.com/addyosmani/agent-skills) | MIT (`LICENSE-addyosmani-agent-skills.txt`) | `702dac3` | 20 |
| Engineering workflow | [mattpocock/skills](https://github.com/mattpocock/skills) | MIT (`LICENSE-mattpocock-skills.txt`) | `688f28b` | 20 |
| PR/CI & security | [getsentry/skills](https://github.com/getsentry/skills) | Apache-2.0 (`LICENSE-getsentry-skills.txt`) | `6bc9c0e` | 10 |
| CI authoring | [callstackincubator/agent-skills](https://github.com/callstackincubator/agent-skills) | MIT (`LICENSE-callstackincubator-agent-skills.txt`) | `59e9d17` | 1 |
| Design & motion | [emilkowalski/skills](https://github.com/emilkowalski/skills) | MIT (`LICENSE`) | `82d613b` | 17 |
| Research & reading | [Panniantong/Agent-Reach](https://github.com/Panniantong/Agent-Reach) | MIT (`LICENSE-agent-reach.txt`) | `main` @ `1.6.3` | 1 |
| UI/UX intelligence | [nextlevelbuilder/ui-ux-pro-max-skill](https://github.com/nextlevelbuilder/ui-ux-pro-max-skill) | MIT (`LICENSE-ui-ux-pro-max.txt`) | `main` @ `2.1.0` | 1 |
| Android UI singles | [wshobson/agents](https://github.com/wshobson/agents) · [ehmo/platform-design-skills](https://github.com/ehmo/platform-design-skills) · [drjacky/claude-android-ninja](https://github.com/drjacky/claude-android-ninja) | MIT (`LICENSE-wshobson-agents.txt`, `LICENSE-ehmo-platform-design-skills.txt`, `LICENSE-drjacky-android-ninja.txt`) | `6bd8827` · `571fd52` · `5d40f86` | 3 |

Deliberately **not** installed: Flutter, React Native, web/frontend, Django, Solana, TV/Wear/Auto/XR,
Media3, Kotlin Multiplatform. `vercel/*` publishes no Android or Compose skills, so it contributed none.

---

## Inventory

### Android platform — `android/skills` (22)
`adaptive` · `agp-9-upgrade` · `android-cli` · `android-intent-security` · `android-jni-security` ·
`android-permissions-security` · `android-profiler` · `anr-audit-and-fix` · `appfunctions` ·
`bitmap-memory-analyzer` · `compose-m2-to-m3-migration` · `edge-to-edge` · `glance-appwidget-updates-and-memory` ·
`glance-canonical-layouts` · `jetpack-compose-performance` · `migrate-xml-views-to-jetpack-compose` ·
`navigation-3` · `navigation-event` · `play-billing-library-version-upgrade` · `play-policy-insights` ·
`r8-analyzer` · `testing-setup`

### Compose & Kotlin craft — `chrisbanes/skills` (16)
`android-benchmark-comparison` · `banes-compose-performance` · `changelog` · `compose-animations` ·
`compose-component-design` · `compose-focus-navigation` · `compose-state-and-effects` ·
`compose-ui-testing-patterns` · `gradle-run` · `grounded-writing` · `kotlin-api-design` ·
`kotlin-concurrency-and-flow` · `kotlin-control-flow` · `release-kotlin-library` · `sharpen` · `to-plan`

### Compose performance — `skydoves/compose-performance-skills` (21)
`auditing-compose-performance` · `avoiding-subcomposition-pitfalls` · `choosing-derivedstateof` ·
`collecting-flows-safely` · `configuring-lazy-prefetch` · `configuring-r8-for-compose` ·
`debugging-recompositions` · `deferring-state-reads` · `diagnosing-compose-stability` ·
`enforcing-stability-in-ci` · `generating-baseline-profiles` · `migrating-to-modifier-node` ·
`optimizing-lazy-layouts` · `ordering-modifier-chains` · `stabilizing-compose-types` ·
`testing-compose-in-release-mode` · `tracing-recompositions-at-runtime` ·
`understanding-stability-inference` · `using-efficient-effects` · `using-strong-skipping-correctly` ·
`visualizing-recomposition-cascades`

### Android delivery — `bitwarden/android` (8)
`build-test-verify` · `evaluating-sdk-internal-updates` · `implementing-android-code` ·
`interacting-with-android-device` · `planning-android-implementation` · `refining-android-requirements` ·
`reviewing-changes` · `testing-android-code`

### Kotlin footguns — `maxrave-dev/kotlin-footguns` (7)
`compose-screens-footguns` · `compose-visuals-footguns` · `data-layer-footguns` ·
`desktop-and-build-footguns` · `engineering-method-footguns` · `footgun-scan` ·
`state-and-background-footguns`

### Engineering quality — `addyosmani/agent-skills` (20)
`accessibility-engineering` · `api-and-interface-design` · `ci-cd-and-automation` ·
`code-review-and-quality` · `code-simplification` · `constraint-driven-development` ·
`context-engineering` · `debugging-and-error-recovery` · `documentation-and-adrs` ·
`doubt-driven-development` · `git-workflow-and-versioning` · `incremental-implementation` ·
`observability-and-instrumentation` · `performance-optimization` · `planning-and-task-breakdown` ·
`security-and-hardening` · `shipping-and-launch` · `spec-driven-development` · `test-driven-development` ·
`using-agent-skills`

### Engineering workflow — `mattpocock/skills` (20)
`ask-matt-eng` · `code-review` · `codebase-design` · `diagnosing-bugs` · `domain-modeling` · `grill-me` ·
`grilling` · `handoff` · `implement` · `implement-spec` · `improve-codebase-architecture` · `pr` ·
`research` · `retro` · `tdd` · `to-spec` · `to-tickets` · `triage` · `wait-what` · `writing-for-agents`

### PR/CI & security — `getsentry/skills` (10)
`agents-md` · `commit` · `create-branch` · `find-bugs` · `gha-security-review` · `iterate-pr` ·
`pr-writer` · `review-loop` · `security-review` · `skill-scanner`

### CI authoring — `callstackincubator/agent-skills` (1)
`github-actions`

### Design & motion — `emilkowalski/skills` (17)
`animate` · `animation-performance` · `animation-vocabulary` · `apple-design` · `ask-emil` · `break-ui` ·
`choreograph` · `emil-design-eng` · `find-animation-opportunities` · `gestures` · `improve-animations` ·
`interrupt-ui` · `learn-taste` · `prototype` · `remove-animations` · `review-animations` · `ui-research`

### Android UI singles (3)
`android-design-guidelines` · `android-kotlin-compose` · `mobile-android-design`

---

### Research & reading — `Panniantong/Agent-Reach` (1)

`agent-reach` — read-only capture of platform content an agent's own tools cannot see: YouTube
transcripts, Reddit threads, GitHub repos/issues, X posts, Xiaohongshu notes, Bilibili, V2EX,
Xueqiu quotes, LinkedIn/Boss job descriptions, podcasts. Ships as a Python CLI plus this skill; the
CLI is **not** a dependency of the app and nothing under `app/` references it. See
`.claude/skills/agent-reach/INSTALL.md` for the bootstrap command and for what cannot work in a
headless sandbox.

### UI/UX intelligence — `nextlevelbuilder/ui-ux-pro-max-skill` (1)

`ui-ux-pro-max` — a searchable local design database, not prose: 80 styles (51 active), 194 product
palettes with reasoning profiles, 74 font pairings, 141 UX guidelines, 105 icons, 20 GSAP presets,
25 chart types and 23 stack guidelines including `jetpack-compose`. Queried from the shell:

```bash
python3 .claude/skills/ui-ux-pro-max/scripts/search.py "minimal dark dashboard" --domain style
python3 .claude/skills/ui-ux-pro-max/scripts/search.py "list item animation" --stack jetpack-compose
```

Stdlib-only Python, no network for search. The sibling skills in that upstream (`design`, `ui-styling`,
`brand`, `design-system`, `slides`, `banner-design`) were **not** installed: they generate logos,
slides, banners and social images through Gemini/MuAPI, which is marketing work this app does not
need and would add API-key handling to the repo. Say so if you want `design-system` added.

### Repo-authored — written for this project (5)

`executing-design-system` · `executing-data-safety` · `executing-performance` ·
`executing-release-quality` — the four non-negotiables in `CLAUDE.md` as domain skills — plus
`executing-pipeline`, the master skill that sequences them. They are not
vendored and carry no upstream licence; they are maintained here, routed by
`python3 scripts/skills_route.py`, and they outrank a generic skill by design (see `PATH_RULES` and
`CATEGORIES` in that script).

## Which skills get loaded for which job

Skills are only worth installing if they are actually opened. Working set by task:

| Task | Skills loaded |
|---|---|
| Planning a roadmap item | `to-spec` → `planning-and-task-breakdown` → `to-tickets` → `sharpen` |
| Writing Kotlin/Compose | `implementing-android-code` · `kotlin-control-flow` · `kotlin-api-design` · `compose-component-design` · `compose-state-and-effects` |
| Screen look & motion | `mobile-android-design` · `android-design-guidelines` · `compose-animations` · `animate` · `review-animations` |
| Slow/flickering UI | `banes-compose-performance` · `auditing-compose-performance` · `debugging-recompositions` · `optimizing-lazy-layouts` · `collecting-flows-safely` |
| Reviewing a diff | `code-review` · `code-review-and-quality` · `doubt-driven-development` · `reviewing-changes` · `footgun-scan` |
| Builds / Gradle / R8 | `build-test-verify` · `gradle-run` · `r8-analyzer` · `configuring-r8-for-compose` · `agp-9-upgrade` |
| Tests | `testing-android-code` · `compose-ui-testing-patterns` · `test-driven-development` · `enforcing-stability-in-ci` |
| Billing | `play-billing-library-version-upgrade` · `play-policy-insights` · `security-and-hardening` |
| CI / release | `ci-cd-and-automation` · `github-actions` · `gha-security-review` · `shipping-and-launch` · `git-workflow-and-versioning` |
| Bug report from a user | `diagnosing-bugs` · `find-bugs` · `debugging-and-error-recovery` |

---

## Archive

`.claude/skills-archive/` holds six skills from the design bundle that describe platforms this app does
not ship on — `write-swift` (iOS), `animate-expo` (React Native), `mobile-native` and `fix-layout-shift`
(web/PWA), `pick-ui-library` and `ask-sonner` (JavaScript ecosystem). They stayed in the repo for
reference but are not part of the active set, so the installed list has no off-topic entries.

---

## Bundle 4 — added after a `gh` skill search (2026-12-24)

| Source | Stars | License | Installed |
|---|---|---|---|
| [new-silvermoon/awesome-android-agent-skills](https://github.com/new-silvermoon/awesome-android-agent-skills) | 1032 | Apache-2.0 (`LICENSE-new-silvermoon-android-agent-skills.txt`) | 14 |
| [Meet-Miyani/compose-skill](https://github.com/Meet-Miyani/compose-skill) | 310 | MIT (`LICENSE-meet-miyani-compose-skill.txt`) | 6 |
| [aldefy/compose-skill](https://github.com/aldefy/compose-skill) | 615 | MIT (`LICENSE-aldefy-compose-skill.txt`) | 1 |
| [yschimke/compose-ai-tools](https://github.com/yschimke/compose-ai-tools) | 133 | Apache-2.0 (`LICENSE-yschimke-compose-ai-tools.txt`) | 3 |

`android-architecture` · `android-data-layer` · `android-viewmodel` · `android-gradle-logic` ·
`android-coroutines` · `kotlin-concurrency-expert` · `compose-performance-audit` ·
`gradle-build-performance` · `android-testing` · `android-emulator-skill` · `android-accessibility` ·
`compose-navigation` · `compose-ui` · `xml-to-compose-migration` ·
`compose-expert` · `compose` · `compose-architecture` · `compose-data` · `compose-feature` ·
`compose-platform` · `compose-project` ·
`flake-triage` · `render-evidence` · `steward`

Skipped on purpose: `android-retrofit` and `rxjava-to-coroutines-migration` (this app has neither),
`coil-compose` (no Coil). **Total active skills: 176.**

_This number is machine-checked: `python3 scripts/test_skills_route.py` compares it with a glob over
`.claude/skills/*/SKILL.md` and fails on drift. It drifted by four (the pillar skills were missing
from this table) until the check existed._
