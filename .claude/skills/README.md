# Installed skills

Eight vendored bundles, all Markdown-first and license-clean. **Nothing here changes the app** — these
are reference instructions for whoever (human or agent) works on the repository next. No skill has been
applied to `app/src` yet.

| Bundle | Source | License | Pinned commit | Skills |
|---|---|---|---|---|
| Design & motion | [emilkowalski/skills](https://github.com/emilkowalski/skills) | MIT (`LICENSE`) | `82d613b` | 23 |
| Android platform | [android/skills](https://github.com/android/skills) | Apache-2.0 (`LICENSE-android-skills.txt`) | `c3391a1` | 6 |
| Engineering workflow | [mattpocock/skills](https://github.com/mattpocock/skills) | MIT | `688f28b` | 3 |
| Engineering quality | [addyosmani/agent-skills](https://github.com/addyosmani/agent-skills) | MIT | `702dac3` | 4 |
| Compose craft | [chrisbanes/skills](https://github.com/chrisbanes/skills) | Apache-2.0 | `1936f73` | 4 |
| Compose performance | [skydoves/compose-performance-skills](https://github.com/skydoves/compose-performance-skills) | Apache-2.0 | `1b32f81` | 2 |
| CI authoring | [callstackincubator/agent-skills](https://github.com/callstackincubator/agent-skills) | MIT | `59e9d17` | 1 |
| Pipeline security | [getsentry/skills](https://github.com/getsentry/skills) | Apache-2.0 | `6bc9c0e` | 1 |

Installed 2026-12-24. Upstream READMEs are kept verbatim as `UPSTREAM-README*.md`; every third-party
licence is kept beside the skills it covers. **44 skills total.**

---

## Bundle 3 — Engineering workflow & quality (how the work gets done)

These are process skills: they change *how* a change is planned, reviewed and shipped, not what the
app looks like.

| Skill | Installs | Why it is here |
|---|---|---|
| `code-review` (mattpocock) | 1.0M | Adversarial review of a diff before it becomes a release |
| `diagnosing-bugs` | — | Structured bug hunt — the flaky-test class of problem in this repo |
| `to-spec` | 959K | Turn a vague request into a checkable spec (the roadmap items are exactly this) |
| `code-review-and-quality` (addyosmani) | 112.9K | Quality bar: naming, error paths, dead code |
| `git-workflow-and-versioning` | 92.4K | Commit/branch/tag discipline around the release tags |
| `doubt-driven-development` | 89.1K | Forces an explicit "what could be wrong here" pass |
| `ci-cd-and-automation` | — | Authoring the gate/release workflows safely |
| `github-actions` (callstack) | 14.6K | Action syntax, caching, permissions, matrix jobs |
| `gha-security-review` (getsentry) | 27.6K | Audits workflow files for injection/secret leaks — our signing pipeline |
| `compose-performance` (chrisbanes) | — | Recomposition/layout cost, from a Compose core engineer |
| `compose-state-and-effects` | — | State hoisting, effect correctness |
| `compose-component-design` | — | Component API + slot design for the design system |
| `compose-ui-testing-patterns` | — | Compose test rules and fakes |
| `using-strong-skipping-correctly` (skydoves) | 210 | Strong-skipping compiler mode pitfalls |
| `deferring-state-reads` | — | Deferring reads to the draw phase (perf) |

Note: `diagnosing-bugs` ships `scripts/hitl-loop.template.sh` (a template, never run automatically).
Chris Banes' `compose-performance` is installed as `banes-compose-performance` to avoid clashing with
the `android/skills` one.

---

## Bundle 2 — Android platform skills (`android/skills`, Google-maintained, ★11.2K)

Installed into `.claude/skills/` at the user's request for the workspace only. The repository's own
install path is `android skills add <name> --project=.`, which needs the Android CLI; the files were
vendored directly so the sandbox needs no toolchain.

| Skill | Installs | Maps to this repo | Applied? |
|---|---|---|---|
| `jetpack-compose-performance` | 2.8K | The ~130-screen Compose tree, per-frame recomposition in trackers/heatmaps | No |
| `edge-to-edge` | 5.4K | WindowInsets handling behind `ExecutingSystemBarsEffect` and the nav clearance | No |
| `play-billing-library-version-upgrade` | 2.9K | Play Billing 7 → current, the `PremiumPlansScreen` / `EntitlementManager` path | No |
| `play-policy-insights` | 2.9K | Play review risk for the signed release track | No |
| `r8-analyzer` | 4.9K | `isMinifyEnabled` release build and the R8 keep rules | No |
| `glance-appwidget-updates-and-memory` | — | The four Jetpack Glance widgets under `ui/components/widgets` | No |

`play-policy-insights` and `r8-analyzer` ship Python helpers under `scripts/`; they only run when the
skill is invoked deliberately.

---

## Bundle 1 — Design & motion skills (`emilkowalski/skills`, MIT)

| Skill | Use it for |
|---|---|
| `emil-design-eng` | Baseline philosophy: easing, durations, shadows vs borders, press feedback |
| `animate` | Building a Compose animation from scratch (curve, duration, properties, interruption, exit) |
| `review-animations` | Strict critique of one animation or diff before merge |
| `improve-animations` | Codebase-wide motion audit → prioritized, self-contained fix plans |
| `find-animation-opportunities` / `remove-animations` | Add motion where it earns its keep; strip decorative fades and delays |
| `choreograph` | Multi-element sequences: staggered list entry, sheet + scrim + content |
| `animation-performance` | Dropped frames — recomposition storms, animating layout instead of `graphicsLayer` |
| `animation-vocabulary` | Naming the motion you want precisely when briefing an agent |
| `gestures` | Drag / swipe / bottom-sheet interactions that track the finger 1:1 |
| `apple-design` | Platform polish and fluid-motion principles (closest analogue to Material motion rules) |
| `break-ui` | Worst-case data: long habit names, huge streak counts, empty lists |
| `interrupt-ui` | Mid-animation taps and navigation — must not jump, restart, or eat clicks |
| `fix-layout-shift` | Content jumping on load / after state arrives |
| `learn-taste` | End-of-session: turn design corrections into rules |
| `ask-emil` | Router — picks the right skill or sequence for a vague UI request |

**Weak fit here (kept for completeness, do not apply blindly):** `animate-expo` (React Native/Expo),
`mobile-native` and `fix-layout-shift` (web/PWA: 100vh bug, sticky hover, tap highlight),
`pick-ui-library` and `ask-sonner` (JS ecosystem), `write-swift` (iOS),
`prototype` / `ui-research` (web workflows).

---

## House rules that override any skill

* Never touch the Liquid Glass Navigation Bar.
* Preserve edition identities — Neon glows, Lumina pure black, Mochi curves, Aura gradients.
* One H1 per screen, one primary action per viewport, no duplicated metrics on a card.
* Keep the entitlement architecture; unlock via the resolved baseline, never by bypassing `EntitlementManager`.
