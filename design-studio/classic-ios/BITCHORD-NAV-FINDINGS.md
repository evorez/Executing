# BitChord navigation — findings from the real source

Inspected repository: **`TeamBitChord/BitChord`** (Kotlin / Compose, ★9.5k)
Commit inspected: **`7709344e7a1210945693155a7d61649e04b7bb0e`** — "Merge pull request #2619 from TeamBitChord/v1.12", 2026-12-24.
Cloned read-only into `/tmp/bitchord` (not part of this repo, not vendored).

Every number below is quoted from a file I actually read. Nothing here is inferred from
screenshots or from memory of the app.

## Where the navigation actually lives

| Concern | File |
|---|---|
| The bar's structure, tabs, inline/expanded behaviour | `app/src/main/java/com/music/bitchord/ui/components/GlassNavBar.kt` (536 lines) |
| The floating tab container + scroll collapse | `.../ui/components/floatingtabbar/FloatingTabBar.kt` (1363 lines) |
| The selection pill's physics | `.../ui/components/floatingtabbar/GlassSelectionPill.kt` (610 lines) |
| The plain (non-glass) bar | `.../ui/components/FloatingBottomBar.kt` (431 lines) |
| Glass rendering, blur, rim, capability gate | `.../ui/components/LiquidGlass.kt` (265 lines) |

`FloatingTabBar.kt` is **vendored** from `elyesmansour/compose-floating-tab-bar` v1.0.1
(Apache-2.0), then still further modified from `EchoMusicApp/Echo-Music`; `GlassNavBar.kt`
says its structure is Echo's `AppFloatingNavBar` + `FloatingMiniPlayer` (**GPL-3.0**), and
`GlassSelectionPill.kt` says its motion is ported from `liquid_glass_easy` 4.3.4
(MIT, © 2025 Ahmed Gamil).

**Licence note, stated plainly:** BitChord's glass navigation is a stack of Apache-2.0,
GPL-3.0 and MIT code. It is safe to *read* for geometry and spring constants; it is **not**
code to copy into a proprietary app. The Executing prototype re-implements the numbers in
its own CSS/JS rather than lifting any implementation.

## The geometry BitChord uses

From `FloatingBottomBar.kt` (constants shared with `GlassNavBar.kt`):

| Constant | Value | Note |
|---|---|---|
| `NAV_BAR_GUTTER` | `19.dp` | horizontal margin of the bar from the screen edge |
| `NAV_BAR_LIFT` | `6.dp` | how far the bar sits above the inset |
| `GESTURE_BAR_FLOOR` | `15.dp` | floor under the gesture-bar inset |
| `PILL_INSET` | `4.dp` | pill's own padding |
| `TAB_VERTICAL_PADDING` | `6.5.dp` | counterweight to `PILL_INSET` so the outer height is stable |
| `TAB_ICON_SIZE` | `28.dp` | "with the padding above the bar is **62dp**" |
| `TAB_ICON_LABEL_GAP` | `1.dp` | glyph → label |
| label style | `10.sp`, letter-spacing `0.5.sp` | "Apple's 10pt" |
| `STRETCH` | `0.16f` | indicator elongation along travel |
| `SQUASH` | `0.5f` | half, not full, area-conserving counter-squash |

Collapsed/inline row (`GlassNavBar.kt`): `INLINE_GUTTER = 28.dp`, `INLINE_SPACING = 14.dp`,
`INLINE_LIFT = 7.dp`, "48pt circles 28pt in from the screen's sides, 14pt apart".

`GlassNavBar` also carries a **now-playing accessory inside the same bar** — expanded it is a
full-width now-playing pill over the tab pill, with Search merged in as the last tab; scrolling
down folds the tabs to the selected one and narrows the transport into the gap. That is
BitChord's answer, not necessarily Executing's.

## Two springs, two bars

The plain Haze bar (`FloatingBottomBar`) rides `GlassSpring`. The **glass** bar the owner
pointed at (`GlassNavBar`) rides `GlassSelectionPill` instead, and that is the one the
prototype now implements.

## The spring numbers

- `GlassSpring = spring(dampingRatio = 0.72f, stiffness = 320f)` — indicator and glyph travel.
  The comment is explicit about *why* 0.72: "half-damped overshoots two or three times, and a
  run of diminishing bounces is what makes a control read as a spring rather than as a material."
- `GlassSelectionPill` (ported motion, `PillPhysics.Stiffness` object): `TRAVEL_STIFFNESS = 280.0`,
  `TRAVEL_DAMPING = 31.4`, `LIFT_STIFFNESS = 250.0`, `LIFT_DAMPING_X = 19.0`,
  `LIFT_DAMPING_Y = 22.1`, `MATERIAL_STIFFNESS = 1000.0`, `MATERIAL_DAMPING = 63.3`,
  `HANDOVER_START = 0.92`, `HANDOVER_TAU = 0.09`, `GLASS_RETURN_TAU = 0.05`, `FOLLOW_TAU = 0.05`.
- `PILL_GROW_HEIGHT = 9.dp` — the pill inflates *past* the bar while lifted and overshoots on
  two under-damped springs, one per axis; it deflates where it stands.
- Deformation is measured, not keyframed: the pill's drawn position is differentiated twice
  over a `SAMPLE_WINDOW = 0.3` s window, scaled by `SENSITIVITY = 0.00007`, clamped to
  `MAX_DEFORMATION = 0.12`, eased with `RESPONSE_TIME = 0.18`.
- Drag is the same lift held open by a finger: horizontal drags pick the pill up, **resist at
  the ends, tick across tab boundaries** and settle on release.
- Reduce-animation: both the indicator travel and the glyph pop become `snap()`.

## Glass, and when it is not drawn

- `isGlassSupported(sdkInt) = sdkInt >= Build.VERSION_CODES.S` → **API 31**. Below that the
  bar is the plain `FloatingBottomBar`.
- Glass parameters are fixed, not user sliders: `VIBRANCY = 1f`, `BLUR_RADIUS_DP = 8f`,
  `LENS_HEIGHT = 0.5f`, `LENS_AMOUNT = 0.5f`, `LENS_MAX_DP = 48f`, `SURFACE_OPACITY = 0.4f`.
- Resolution scale is a **third** (`glassResolutionScale`): "nine times fewer pixels than
  full resolution through the colour matrix, the blur and the lens shader, on as many as six
  surfaces at once in the middle of the fold".
- "Reduce dynamic blur" fills solid; `glassPerformance` drops the lens and frosts instead.
- Rim: `GLASS_EDGE_WIDTH = 0.5.dp`, `GLASS_EDGE_COLOR = Color.White.copy(alpha = 0.10f)`.
- There is a second, cheaper path `Modifier.glassRimOnly` for flat, stable pages, because
  "a blur and lens of `liquidGlass` would sample a single colour and change nothing a reader
  could see".
- Lens refraction needs `Build.VERSION_CODES.TIRAMISU` (API 33); below that the lens shader is
  dropped and the blur frosts.

## What I could not inspect (honest gaps)

- **Device behaviour.** I read source; I did not run BitChord on hardware. Any claim about
  measured frame rate, or about how the blur looks on a specific panel, is unavailable to me.
- **The shader itself.** The lens/backdrop render is a vendored `backdrop` library plus
  `Highlight`/`Shadow`/`lens` effects; I read the call sites and constants, not the shader maths.
- **Their exact release build / Play listing.** Only the public repository at the commit above.
- **Licence compatibility.** Not resolved here: GPL-3.0 code in the navigation stack means the
  numbers are portable as design facts, the code is not.

## How the Executing prototype uses this

See `NAV-DECISION.md` for the comparison. In short: the prototype's dock now follows
`GlassSelectionPill` — travel **280 / 31.4**, lift **250** with damping **19.0 / 22.1**, a
**9dp** inflate (`PILL_GROW_HEIGHT`), handover **0.92**, stretch **0.16**, squash **0.5**, a
**drag** that resists at the ends and ticks across tabs, and the **white-lift** indicator
(0.5 light / 0.14 dark). Everything is re-implemented in CSS/JS; no vendored or GPL code is
copied.
