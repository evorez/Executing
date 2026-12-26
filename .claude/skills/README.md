# Installed skills

Two vendored bundles, both Markdown-first and license-clean. **Nothing here changes the app** — these
are reference instructions for whoever (human or agent) works on the repository next. No skill has been
applied to `app/src` yet.

| Bundle | Source | License | Pinned commit | Skills |
|---|---|---|---|---|
| Design & motion | [emilkowalski/skills](https://github.com/emilkowalski/skills) | MIT (`LICENSE`) | `82d613b` | 23 |
| Android platform | [android/skills](https://github.com/android/skills) | Apache-2.0 (`LICENSE-android-skills.txt`) | `c3391a1` | 6 |

Installed 2026-12-24. Upstream READMEs are kept verbatim as `UPSTREAM-README*.md`.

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
