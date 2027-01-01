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
| Bar shape | glass capsule, `NAV_BAR_GUTTER 19dp`, rises `6dp` above the inset, `15dp` gesture floor, **62dp tall** (28dp glyph + 2×6.5 pad + 10sp label) | 56dp capsule, 16dp margins, safe-area offset | **62dp** capsule, 16dp margins, safe-area offset |
| Tabs | 4 + a merged Search tab, plus a **now-playing accessory sharing the bar** | 4 fixed: Today / Plan / Focus / More | 4 fixed, no accessory |
| Tab internals | 28dp glyph, 1dp gap, 10sp/0.5sp label, `PILL_INSET 4dp`, glyph scale 1.08 on select | 22dp glyph, 10.5sp label, icon 1.0→1.08 | 22dp glyph, 10.5sp/0.5sp label, 1.08 scale |
| Tab ink | `glassContentColor()` = black on light / white on dark, selected 100%, **unselected 65%** | — | black / `#F5F7FA`, selected 100%, unselected 65% |
| Selection fill | `glassIndicatorColor()` — **white @ 0.5 on light, white @ 0.14 on dark** ("a faint white lift, not a black scrim") | tight translucent inner pill | white @ 0.50 light, white @ 0.14 dark |
| Selection pill | separate **lifted** pill (`GlassSelectionPill`) — inflates `PILL_GROW_HEIGHT 9dp` past the bar on two under-damped lift springs, travels, deforms with measured acceleration, sheds rim + shadow when it lands | tight lens, icon 1.0→1.08 | **all of it** — see "What the prototype now does" below |
| Spring | travel `TRAVEL_STIFFNESS 280 / TRAVEL_DAMPING 31.4`; lift `LIFT_STIFFNESS 250`, damping **x 19.0 / y 22.1**; handover at `HANDOVER_START 0.92` | §06 names 0.72/420 for the lens | **280 / 31.4**, lift 250 with 19.0 / 22.1, handover at 0.92 |
| Deformation | travel stretch `STRETCH 0.16`, counter-squash `SQUASH 0.5`, a function of distance still to go | — | same pair, same rule |
| Interruption | per-frame spring state, re-targets mid-flight, keeps velocity | "interruptible" | 6 sub-steps/frame semi-implicit, retargets from x **and** v |
| Drag | drags pick the pill up, resist at ends, tick across tabs, settle on release | "drag-scrub optional" | implemented, same three behaviours |
| Collapse | scroll down folds the bar to the selected tab + accessory | "dock compacts on scroll down" | scroll down compacts the dock (scale .955, +2dp), restores after 420ms idle |
| Standalone control | the standalone tab is a **circle of the same glass** | detached 56dp "+" circle, 10dp gap | detached 56dp glass circle, 10dp gap, 48dp+ target |
| Glass | `isGlassSupported` = **API 31**; lens shader at API 33; `BLUR_RADIUS_DP 8` + `saturation(1 + .5·VIBRANCY)`; surfaceTint `#FAFAFA` / `#121212` @ `SURFACE_OPACITY` **0.5 / 0.4**; edge `0.5dp` white @ 0.10; `Shadow.Default` r 24dp y 4dp black 10%; reduce-dynamic-blur → solid fill + edge; `glassPerformance` → frost, no lens | API 31+ real blur; API 30-/low-end/reduced-transparency → frosted fallback | `backdrop-filter: blur(8px) saturate(150%)` + the same tint, edge, shadow; `@supports` opaque fallback |
| Reduced motion | travel + pop become `snap()` | respect reduced-motion | `data-rm=1` strips transitions, no lift, no stretch, lens snaps |
| Haptic | `Haptic.Select` on tab change | haptic tick on completion | not possible in a browser; left to Compose |

## What the prototype now does (the BitChord dock)

The owner's instruction was "BitChord ka liquid glass navbar bas", so the dock in
`prototype.html` is the BitChord one, rebuilt in CSS/JS:

1. **A 62dp liquid-glass capsule.** `blur(8px) saturate(150%)` — BitChord's `BLUR_RADIUS_DP 8`
   and `saturation(1 + 0.5·VIBRANCY)`; surface tint `rgba(250,250,250,.50)` on light,
   `rgba(18,18,18,.40)` on dark — its `#FAFAFA` / `#121212` at `SURFACE_OPACITY` 0.5 / 0.4;
   a `0.5px` white 10% edge — `GLASS_EDGE_WIDTH/COLOR`; `Shadow.Default` r 24 y 4 black 10%.
2. **The white-lift selection pill.** `glassIndicatorColor()`: white @ 0.50 on light, white @
   0.14 on dark — "a faint white lift over the bar's dark glass rather than a black scrim".
   At rest it is a flat fill with no rim and no shadow.
3. **A pill that gets picked up.** On a tab change it inflates **9dp taller than the bar**
   (`PILL_GROW_HEIGHT`) on the under-damped lift springs (250 stiffness, damping 19.0 in x /
   22.1 in y), travels on **280 / 31.4**, and sits back down once it has landed
   (`HANDOVER_START 0.92`). While lifted it carries the pill's contact shadow (r 12dp, y 2dp,
   black 30%) and a bright inner rim, both shed as it lands.
4. **A pill that deforms.** Travel stretch `STRETCH 0.16` along the direction of travel,
   `SQUASH 0.5` in height, driven only by how far behind its target it still is.
5. **Interruptible travel.** The spring is stepped per frame; a re-tap mid-flight retargets
   from the current position *and velocity* — measured: a second tap at 70ms leaves `v = 12.8`
   and still lands exactly on the new tab.
6. **Drag-scrub.** A horizontal drag lifts and carries the pill, resists past the ends
   (each extra tab of overscroll costs a fifth, and stops at 0.2 of a tab), ticks across tab
   boundaries and settles on release; the stop it lands on is selected, and the trailing click
   is swallowed so the tab it started on is not re-selected.
7. **Tab ink.** `glassContentColor()`: black on light, white on dark, unselected at 65%.
8. **A glass "+".** BitChord's standalone tab is a circle of the same glass, so the detached
   quick-add is too — same tint, same blur, same edge, same shadow.

## What was deliberately not taken

- The now-playing accessory. Executing has no transport bar, and the spec's dock is four tabs
  plus a detached "+".
- The merged Search-as-last-tab behaviour — the spec fixes four destinations.
- **The lens refraction.** Compose draws a real lens through the bar and its tab row on API 33+
  (`lens(refractionHeight, refractionAmount, chromaticAberration = true)`). A browser cannot
  refract what is behind an element; the lifted pill gets a rim and a shadow in its place. This
  is the one part of the BitChord dock that is a stand-in, not a port.
- **The glass-to-flat hand-off.** BitChord fades the fill out as the material comes on
  (`fillColor.alpha * (1 − material)`) so the lifted pill is clear and becomes a flat fill on
  landing. The prototype keeps the fill at all times — it has no material to hand off to.
- **The acceleration squash derivative** (`PillSquashModel`): the prototype uses the same
  distance-based stretch the plain bar uses, not the measured-acceleration pipeline.
- Any code. See the licence note above.

## Honest limits of the HTML prototype

- **The blur is not the platform's.** `backdrop-filter` in a browser is not Compose's
  `RenderEffect` backdrop pipeline, and no browser can reproduce the lens refraction shader at
  API 33+. Real blur on API 31+, the frost-only path on API 30−, and the reduce-transparency
  fallback are **Compose-time decisions**, listed in `TOKEN-MAP.md`; the prototype only shows
  the opaque-tint fallback that sits on top of them.
- **BitChord's glass draws a lens; this one draws a rim and a shadow.** Stated above, repeated
  here because it is the largest visual difference that remains.
- **BitChord's glass renders at a third of full resolution** (`glassResolutionScale`) for cost
  reasons. CSS has no such dial; only the blur radius and saturation carry over.
- **No haptics.** A browser cannot fire Android haptics. The spec's "haptic tick" is noted, not faked.
- **The Focus timer does not tick.** It is a control surface, not a clock.
- **The spring is integrated in JS**, not Compose's `animateTo` — same ζ/k, same interruption
  semantics, different solver (semi-implicit Euler, 4 sub-steps per frame). The settle
  behaviour is tuned to match; it is not bit-identical.
