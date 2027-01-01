# The dock — what BitChord does, what the spec asks for, what the prototype does

Three sources were compared:

1. **`TeamBitChord/BitChord` @ `7709344`** — read from source, see `BITCHORD-NAV-FINDINGS.md`.
2. **The owner's CLASSIC iOS spec** — tokens, dock geometry, the 8 required interactions.
3. **The attached reference sheet** — visual direction, including its known typos, which the
   Override Rules correct.

BitChord was inspected because it was the closest real, shipping Compose implementation of the
same idea (iOS-26-style floating liquid-glass tab bar). It was **not** copied: its navigation
stack is Apache-2.0 + GPL-3.0 + MIT code (vendored from a tab-bar library and from Echo Music),
so only the *numbers* are carried over, re-implemented in this prototype's own CSS/JS.

## Side-by-side

| | BitChord | CLASSIC spec | Prototype |
|---|---|---|---|
| Bar shape | glass capsule, `NAV_BAR_GUTTER 19dp`, rises `6dp` above the inset, `15dp` gesture floor | 56dp capsule, 16dp margins, safe-area offset | 56dp capsule, 16dp margins, safe-area offset |
| Tabs | 4 + a merged Search tab, plus a **now-playing accessory sharing the bar** | 4 fixed: Today / Plan / Focus / More | 4 fixed, no accessory |
| Tab internals | 28dp glyph, 1dp gap, 10sp/0.5sp label, `PILL_INSET 4dp` | 22dp glyph, 10.5sp label, icon 1.0→1.08 on select | 22dp glyph, 10.5sp label, 1.08 scale on select |
| Selection | separate lifted pill (`GlassSelectionPill`) that inflates 9dp, travels, squashes, sheds glass | tight translucent inner pill lens | inner lens, `dock-lens` fill, travels on a spring |
| Spring | `spring(ζ 0.72, k 320)` for travel + glyph | §06 names 0.72/420 for the lens | **ζ 0.72, k 320** (BitChord's, kept deliberately) |
| Interruption | per-frame spring state, re-targets mid-flight, keeps velocity | "interruptible" | per-frame semi-implicit integrator, 4 sub-steps, re-targets mid-flight |
| Drag | drags pick the pill up, resist at ends, tick across tabs | "drag-scrub optional" | not implemented (optional in the spec) |
| Collapse | scroll down folds the bar to the selected tab + accessory | "dock compacts on scroll down" | scroll down compacts the dock (scale .955, +2dp) and restores after 420ms idle |
| Standalone control | Search merged in/out of the pill | detached 56dp "+" circle, 10dp gap | detached 56dp "+", 10dp gap, 48dp+ target |
| Glass | `isGlassSupported` = **API 31**; lens shader needs API 33; `BLUR_RADIUS_DP 8`, `SURFACE_OPACITY 0.4`, rim 0.5dp @ 10% white; reduce-dynamic-blur → solid; `glassPerformance` → frost without lens | API 31+ real blur; API 30-/low-end/reduced-transparency → frosted fallback | CSS `backdrop-filter` + a solid-colour fallback (see below) |
| Reduced motion | travel + pop become `snap()` | respect reduced-motion | `data-rm=1` strips every transition, lens snaps |
| Haptic | `Haptic.Select` on tab change | haptic tick on completion | not possible in a browser; left to Compose |

## What was taken from BitChord

- **`GlassSpring` = dampingRatio 0.72, stiffness 320**, for the dock lens travel. The spec's own
  number for the lens was 0.72/**420**; BitChord's comment on why 0.72 and not 0.85 ("half-damped
  overshoots two or three times… that is the difference between bouncy and alive") matches the
  spec's intent, and 320 lands the travel at roughly a third of a second. Where the two
  disagreed, the spec's *character* was kept and BitChord's calibrated constant was used.
- **Interruptible per-frame springs** rather than one-shot CSS transitions for the lens and the
  week-strip circle: a re-tap mid-flight retargets from the current position *and velocity*.
- **The collapse model**: compacting the bar on scroll-down rather than hiding it.

## What was deliberately not taken

- The now-playing accessory. Executing has no transport bar, and the spec's dock is four tabs
  plus a detached "+".
- The merged Search-as-last-tab behaviour — the spec fixes four destinations.
- The lifted-pill inflation/squash pipeline (`PILL_GROW_HEIGHT 9dp`, the acceleration differentiator).
  It is beautiful and it is also a lot of moving parts for a first pass; the spec asks for a
  tight inner lens, and that is what the prototype draws.
- Any code. See the licence note above.

## Honest limits of the HTML prototype

- **The blur is not the platform's.** `backdrop-filter` in a browser is not Compose's
  `RenderEffect` backdrop pipeline, and no browser can reproduce the lens refraction shader at
  API 33+. Real blur on API 31+, the frost-only path on API 30−, and the reduce-transparency
  fallback are **Compose-time decisions**, listed in `TOKEN-MAP.md`; the prototype only shows
  the opaque-tint fallback that sits on top of them.
- **No haptics.** A browser cannot fire Android haptics. The spec's "haptic tick" is noted, not faked.
- **The Focus timer does not tick.** It is a control surface, not a clock.
- **The spring is integrated in JS**, not Compose's `animateTo` — same ζ/k, same interruption
  semantics, different solver (semi-implicit Euler, 4 sub-steps per frame). The settle
  behaviour is tuned to match; it is not bit-identical.
