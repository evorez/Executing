---
name: executing-design-system
description: Keeps every Executing screen on one design system - typography, spacing, semantic colour tokens, cards, contrast, subtle glass, navigation and responsive layout - without changing any edition's identity. Requires before/after screenshots for every screen it touches.
---

# Executing — design system

## Load this when

- Any composable, screen, dialog, sheet, widget preview or navigation surface changes.
- A colour, type, spacing, elevation, radius, motion or glass value is touched.
- A new screen, card or list row is added.
- Copy or `contentDescription` moves into resources.
- Someone asks for a "refresh", "cleanup" or "modernise" of the UI.

## Non-negotiables

1. **Edition identity is the product.** Neon glow, Lumina pure black, Mochi curves, Aura
   gradients, Vertex precision, Classic paper — behaviour fixes only. Restyling needs the owner's
   explicit approval in writing, per edition.
2. Never edit `ui/theme/**` or `ui/navigation/LiquidGlass*` to "fix" a screen. Fix the screen.
3. **Before/after screenshots for every changed screen**, light and dark, at one phone and one
   tablet width. No screenshot, no claim. Put them in the PR description, not in the repo.
4. Spacing comes from `ExecutingSpacing` (`xxs 4 → xxxl 44`, `navClearance 136`); density from
   `ExecutingDensityTokens`; motion from `ExecutingMotionTokens` + `ExecutingMotionPolicy`.
   A raw `16.dp` in new chrome is a defect, not a preference.
5. Colour: semantic tokens from `ui/theme` (`AppearancePalette`, `ThemeAccentCatalog`). Raw
   `Color(0x…)` is allowed only for edition **art** files, never for chrome.
6. Never end a gradient on `Color.Transparent`; fade to the same hue at `alpha = 0f`.
7. Glass and blur stay **optional and switchable** — the Lite/performance path must render the
   same information with the effect off, and must not depend on a blur that some devices lack.
8. Contrast: body text ≥ 4.5:1, large text ≥ 3:1 against its actual background (including glass
   over wallpaper). Urdu is RTL — every new row mirrors, nothing is hardcoded `start`/`end` by hand.
9. All user-facing copy and every TalkBack label comes from `strings.xml`
   (`R.string.ui_*`, `R.string.a11y_*`), never an English literal.
10. Every new screen ships a `@Preview` (current baseline: 15).

## Official references — load only what the task needs

| Reference | Read it when |
|---|---|
| https://m3.material.io/ | component anatomy, states, type scale, motion, elevation — the spec behind a token decision |
| https://github.com/android/nowinandroid | how a reference Compose app structures screens, previews and theme layers |
| https://github.com/android/skills | Compose UI + accessibility guidance before hand-rolling a component |
| https://github.com/chrisbanes/skills | Compose idioms when a layout needs to be recomposition-cheap |

Do not open all four for a one-line fix. A spacing change needs none of them; a new component
needs Material 3; an accessibility complaint needs `android/skills`.

## Repo anchors

- `app/src/main/java/in/evorez/executing/ui/theme/DesignTokens.kt` — spacing, radii, motion
- `ui/theme/ExecutingDensityTokens.kt`, `ExecutingMotionTokens.kt`, `ExecutingMotionPolicy.kt`
- `ui/theme/AppearancePalette.kt`, `ThemeAccentCatalog.kt`, `ColorVibrancyEngine.kt`
- `ui/navigation/LiquidGlass*` — navigation chrome, off-limits
- `scripts/extract_ui_strings.py`, `scripts/extract_a11y_strings.py` — copy extraction
- `docs/ROADMAP-CHECKLIST.md` — UI items live under UI/UX Overhaul; tick them only with evidence

## The mechanical half — `scripts/ui_audit.py`

Rules 4, 5, 6 and 9 above are partly checkable without a screen. `python3 scripts/ui_audit.py --list`
prints every violation, `--write` records the baseline, and the `ui` gate fails only on an increase.
Lower the baseline as you pay debt down; never raise it to get green.

The audit does not replace the screenshots in rule 3 — it cannot see layout, contrast in situ,
spacing rhythm or motion. Passing the audit means "no new mechanical debt", nothing more.

## Evidence required

| Change | Proof |
|---|---|
| Screen touched | before/after screenshots, light + dark |
| New component | `@Preview` + screenshot with the effect on **and** off |
| Colour/spacing token | which token, and the old raw value it replaced |
| Copy moved to resources | key name + the hi/ur/ru entry, placeholder parity check F clean |
| Accessibility fix | TalkBack label or contrast ratio, before → after |

## Verification

1. `python3 scripts/quality_bar.py` — no metric above baseline (raw colours, previews, literals).
   `python3 scripts/strings_audit.py` — copy seams: untrimmed whitespace, unescaped apostrophes and
   Urdu bidi edges are listed per key instead of discovered on a phone.
2. `python3 scripts/audit.py` — check B (hardcoded copy) must not rise.
3. `python3 scripts/preflight.py` — PASS before any claim.
4. Screenshots attached; Urdu RTL pass on the touched screen.

## Known gaps (as of 2026-12-24)

- No screenshot-test harness: neither Roborazzi nor Paparazzi is a dependency, so a visual
  regression is caught by a human or not at all.
- No automated contrast check; ratios are measured by hand in the screenshots.
- `docs/screenshots/` does not exist — there is no stored visual baseline to diff against.
