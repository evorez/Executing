# MeeTube liquid-glass navigation bar — reference research

This is the measurement record for the floating navigation bar reimplementation used by the
eligible editions (CLASSIC, VERTEX, NEON, AURA). It exists so the numbers in
`ui/navigation/NavLensPhysics.kt` and `ui/navigation/FloatingGlassNavBar.kt` can be traced back to
the reference, and so the licence boundary is explicit.

## Pinned upstream

| | |
|---|---|
| Repository | <https://github.com/yashoncode/meetube> |
| Commit | `5d6e4c2b3411da27b22789ae96a30635119a59cb` ("MeeTube 3.9.5 Epic", 2026-12-29) |
| Licence | GPL-3.0 |
| Pinned on | 2026-12-31 |

Files inspected at that commit:

- `mobile/src/stmobile/java/com/newtube/mobile/ui/common/NavLens.java` (551 lines)
- `mobile/src/stmobile/java/com/newtube/mobile/ui/common/Glass.java` (265 lines)
- `mobile/src/stmobile/java/com/newtube/mobile/ui/common/NavHider.java` (141 lines)
- `mobile/src/stmobile/java/com/newtube/mobile/ui/browse/MobileBrowseActivity.java` (7411 lines)
- supporting: `GlassView.java`, `GlassNavBar.java`, `NavStyle.java`, `Motion.java`, `LiquidRod.java`

## Licence boundary

MeeTube is GPL-3.0. Executing is not, so **no MeeTube source was copied, translated or linked**.
What crosses the boundary is the *observable behaviour and its measured constants* — dimensions,
durations, spring parameters and easing curves — reimplemented from scratch in Kotlin/Compose.
The reference's AGSL refraction shaders (which it already credits to Kyant's Apache-2.0 `backdrop`)
were **not** copied; Executing's own `LiquidGlassView` backdrop/lens already exists and is reused
untouched for the blur.

## Measured reference behaviour

### Navigation bar geometry (NavStyle.java)

| Quantity | Value |
|---|---|
| Bar height (labels on) | 56 dp (`NAV_DP`), plus 6 dp padding top and bottom |
| Bar height (slim, no labels) | 45 dp row + 8 dp padding = 61 dp |
| Icon size | 24 dp |
| Screen-side gap | 16 dp default (`SPACING_DEFAULT`), max 40 dp |
| Corner radius | 34 dp for the MeeTube style, clamped to half the height |
| Bar tint (dark / light) | `0x59000000` / `0x8CFFFFFF` frost, then the style tint |
| Rim | 1 dp stroke, `0x4DFFFFFF` (MeeTube) / `0x80FFFFFF` (Glassy) |
| Tab glow | radial gradient, accent at 55% alpha, radius 30 dp, centred on the lit tab |

### Selected pill → lens (NavLens.java)

| Quantity | Value |
|---|---|
| Swell beyond the tab | **+12 dp wide, +6 dp tall** (`GROW_W_DP`, `GROW_H_DP`) |
| Glide spring | stiffness **1000**, damping ratio **0.82** (~1% overshoot) |
| Swell-in time | **90 ms**, `EMPHASIZED_DECELERATE` = cubic-bezier(0.05, 0.7, 0.1, 1.0) |
| Glide start delay | **16 ms** (the swell lands first) |
| Settle-into-pill time | **140 ms**, `STANDARD` = cubic-bezier(0.2, 0, 0, 1) |
| Settle start | 70% of the way through the glide |
| Speed stretch | **+26%** wider, **-8.7%** (a third of that) flatter at peak speed |
| Stretch scale factor | proportional to the distance covered, capped at one tab width |
| Resting pill inset | 2 dp each side (4 dp lens `TAB_INSET_DP` under Liquid) |
| Bar lean | 6 dp toward the picked tab, settling over ~700 ms |
| Wiggle | two damped swings, `1.57 · e^(−4t) · sin(4πt)`, first peak normalised to 1 |

### Bar wobble on a switch (NavLens.jiggle)

| Quantity | Value |
|---|---|
| Duration | 700 ms |
| Lean toward the tab | 6 dp |
| Scale wobble | +2.8% wide / −4% tall, decaying at `e^(−4.2t) · sin(2π·2.25t)` |
| Translation decay | `e^(−3.5t) · sin(2π·1.4t)` |

### Drag handling (MobileBrowseActivity + GlassNavBar)

- Touch slop from the platform; past it a drag takes over from the tap.
- The finger's x is clamped between the first and last tab centres.
- The tab under the finger **pops out to 1.3×** (240 ms, overshoot interpolator) and back (180 ms,
  standard curve); a haptic fires on each tab boundary crossed.
- The bar itself **pops to 1.06×** while dragged (spring stiffness 420, damping ratio 0.38),
  returning to 1.0 on release.
- The lens follows the finger 1:1 (no spring) while dragging.
- On release the target is the nearest tab with velocity projection; the lens glides from **where
  the finger let go** (not from the old tab), then settles into the new pill.

### Backdrop rendering (GlassView.java)

| Quantity | Value |
|---|---|
| Blur | 8 dp default (3 dp for the clear style), backdrop saturated 1.5× |
| Refraction | 24 dp circle-profile bend along the rim, 24 dp deep |
| Chromatic dispersion | 7-band, ~1.25 dp |
| Grain | ~2.4% noise |
| Fallback | below API 31 / blur off: near-opaque tint (`0xEB` alpha), no sampling |

### Scroll auto-hide (NavHider.java)

- Travel accumulates per scroll direction; past 24 dp downward the bar slides out (height +
  bottom margin), past 24 dp upward it comes back. 220 ms decelerating slide, translation only.

### Navigation sync

- The bar's selected state is the navigation state; the lens is a purely visual consequence of it.
- A page swap waits for the lens to land (70% of the glide) rather than firing first, so the
  new page is not built under a gliding lens.
- A lens caught mid-glide by a back press or screen exit is finished immediately.

## How this maps into Executing

| Reference concept | Executing implementation |
|---|---|
| Tab-centre lookup | `NavPhysics.applyDragDelta` / `resolveReleaseTargetTab` (already in repo) |
| Swell/glide/settle timing and the speed curve | `ui/navigation/NavLensPhysics.kt` |
| Lens geometry, drag, pop, lean, settle | `ui/navigation/FloatingGlassNavBar.kt` |
| Edition tint/ink only | `ui/navigation/EligibleNavSurfaces.kt` |
| Single mount point per eligible edition | `ui/navigation/EditionNavContainers.kt` → `EngineNavBar` |
| Live backdrop blur and lens refraction | existing `ui/navigation/LiquidGlassView.kt` (untouched) |
| Scroll auto-hide | existing `EditionFloatingPillShell` / `ExecutingAppShell` (untouched) |

The protected editions never route through `EngineNavBar`: their own files call
`EditionSlidingNavBar` and the shared engine directly, so no line of this change is reachable
from them.

## Visual verification status

**Not verified visually.** This sandbox has no emulator, device or frame renderer, so no
screenshot or recording of the result exists yet — the constants above are asserted by source
measurement and by the compile/test gates, not by observation. Frame pacing was likewise not
measured (no device).
