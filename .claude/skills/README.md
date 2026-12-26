# Installed skills — emilkowalski/skills

Vendored copy of [emilkowalski/skills](https://github.com/emilkowalski/skills) (MIT, see `LICENSE`),
installed for this workspace so design/animation work on Executing can be reviewed against a
consistent, opinionated bar instead of improvised taste.

* **Upstream commit:** `82d613b20ae1ef6e8c1951232d8f8edabf784f95`
* **Installed:** 2026-12-24
* **Skills:** 23, each `.claude/skills/<name>/SKILL.md` (+ `RECIPES.md` / `CATALOG.md` / `AUDIT.md` where upstream ships them)
* **Extras:** `ui-cheatsheet.md`, `performance-cheatsheet.md`, `UPSTREAM-README.md` (unmodified upstream docs)

Reinstall/update: `npx skills@latest add emilkowalski/skills`, or re-copy `skills/` from a fresh clone.

## Which skills matter for this repo (Android / Jetpack Compose)

| Skill | Use it for |
|---|---|
| `emil-design-eng` | Baseline philosophy: easing, durations, shadows vs borders, press feedback. |
| `animate` | Building a Compose animation from scratch (curve, duration, properties, interruption, exit). |
| `review-animations` | Strict critique of one animation or diff before merge. |
| `improve-animations` | Codebase-wide motion audit → prioritized, self-contained fix plans. |
| `find-animation-opportunities` / `remove-animations` | Add motion where it earns its keep; strip decorative fades and delays. |
| `choreograph` | Multi-element sequences: staggered list entry, sheet + scrim + content. |
| `animation-performance` | Dropped frames — recomposition storms, animating layout instead of `graphicsLayer`. |
| `animation-vocabulary` | Naming the motion you want precisely when briefing an agent. |
| `gestures` | Drag / swipe / bottom-sheet interactions that track the finger 1:1 and can be caught mid-flight. |
| `apple-design` | Platform polish and fluid-motion principles (closest analogue to Material motion rules). |
| `break-ui` | Worst-case data: long habit names, huge streak counts, empty lists, long localized labels. |
| `interrupt-ui` | Mid-animation taps and navigation — must not jump, restart, or eat clicks. |
| `fix-layout-shift` | Content jumping on load / after state arrives. |
| `learn-taste` | End-of-session: turn design corrections into rules in `DESIGN.md`. |
| `ask-emil` | Router — picks the right skill or sequence for a vague UI request. |

**Weak fit here (kept for completeness, do not apply blindly):** `animate-expo` (React Native/Expo),
`mobile-native` and `fix-layout-shift` (web/PWA-specific: 100vh bug, sticky hover, tap highlight),
`pick-ui-library` and `ask-sonner` (JS/React ecosystem), `write-swift` (iOS),
`prototype` / `ui-research` (web-oriented workflows).

## House rules that override any skill

* Never touch the Liquid Glass Navigation Bar.
* Preserve edition identities — Neon glows, Lumina pure black, Mochi curves, Aura gradients.
* One H1 per screen, one primary action per viewport, no duplicated metrics on a card.
* Keep the entitlement architecture; unlock via the resolved baseline, never by bypassing `EntitlementManager`.
