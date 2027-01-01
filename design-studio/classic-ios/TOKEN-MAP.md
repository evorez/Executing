# Token map — prototype CSS → Compose

What is drawn in `prototype.html` and the Compose value it stands for. **Nothing here is
implemented**; Phase 1 is the HTML prototype only.

## Colour

| Prototype var | Light | Dark | Compose intent |
|---|---|---|---|
| `--bg` | `#F2F2F7` | `#000000` | screen canvas (`AppearancePalette.background`) |
| `--card` | `#FFFFFF` | `#1C1C1E` | inset group surface (`AppearancePalette.surface`) |
| `--card-2` | `#F8F8FA` | `#161618` | recessed field / sheet input |
| `--hairline` | `#E5E5EA` | `#2C2C2E` | row divider, **starts at 52dp** (after the checkbox) |
| `--hairline-2` | `#EFEFF2` | `#242426` | segmented track, count pill fill |
| `--text` | `#111111` | `#F5F5F7` | primary label |
| `--text-2` | `#6E6E73` | `#98989D` | secondary label / meta |
| `--text-3` | `#9A9AA0` | `#6E6E73` | tertiary (chevrons, unchecked ring) |
| `--accent` | `#007AFF` | `#0A84FF` | accent |
| `--done-fill` | `#B4B4BA` | `#5A5A60` | completed checkbox fill |
| `--skipped` | `#C9A227` | `#D9B24A` | skipped ring / meta |
| `--missed` | `#FF3B30` | `#FF453A` | missed ring / meta |
| `--partial` | `#FF9500` | `#FF9F0A` | partial ring / meta |
| `--ok` | `#34C759` | `#30D158` | all-done dot in the Organizer |
| `--dock-bg` | `rgba(250,250,250,.50)` | `rgba(18,18,18,.40)` | BitChord glass: `#FAFAFA` / `#121212` at `SURFACE_OPACITY` 0.5 / 0.4 |
| `--dock-rim` | `rgba(255,255,255,.10)` | `rgba(255,255,255,.10)` | `GLASS_EDGE_WIDTH 0.5dp`, `GLASS_EDGE_COLOR` white 10% |
| `--dock-lens` | `rgba(255,255,255,.50)` | `rgba(255,255,255,.14)` | `glassIndicatorColor()` — white lift in both themes |
| `--tab-ink` | `#111111` | `#F5F7FA` | `glassContentColor()`; unselected at 65% |
| `--scrim` | `rgba(0,0,0,.32)` | `rgba(0,0,0,.50)` | sheet dim |
| `--pop-bg` | `rgba(255,255,255,.92)` | `rgba(28,28,30,.94)` | overflow popover, undo pill |

Numbers from the spec: `--gutter 16px`, `--card-radius 24px`, `--row-min 56px`,
`--tap 48px`, `--divider-inset 52px`, `--capsule-h 56px`, `--dock-gap 10px`, `--fab 56px`,
bottom pad `capsule + gap + env(safe-area-inset-bottom) + 24px`.

## Type

| Role | Size / weight / tracking | Prototype class |
|---|---|---|
| Large title | `34sp · 700 · −0.4sp` | `.hero-title` |
| Eyebrow | `11.5sp · 600 · +0.5sp`, uppercase | `.hero-eyebrow` |
| Section label | `12sp · 600 · +0.4sp`, uppercase | `.section-label` |
| Task title | `16sp · 500 · −0.01em` | `.row-title` |
| Meta | `13sp` tabular | `.row-meta`, `.tl-dur`, `.featured-meta` |
| Nav label | `10.5sp · 600` | `.tab-lbl` |
| Group title | `16sp · 600` | `.group-name` |
| Start pill | `14sp · 600` | `.start-btn` |

All numerals that can change use `font-variant-numeric: tabular-nums`.
Everything is `calc(Npx * var(--fs, 1))` so `?fs=1.3` is a real text-scale test, not a zoom
(`TOKEN-MAP` note: in Compose this is `fontScale` from `LocalDensity`, and every row must reflow
the way the 1.3x render shows — that is the one visual requirement the Compose port has to meet).

## Motion

| Token | Value | Where |
|---|---|---|
| `--dur-fast` | `160ms` | press scale, crossfades |
| `--dur-2` | `220ms` | strikethrough travel, chevron rotation |
| `--dur-3` | `340ms` | collapse, sheet rise, lens settle |
| `--ease-snappy` | `cubic-bezier(.34,1.28,.64,1)` | press/expand feedback |
| `--ease-fluid` | `cubic-bezier(.22,1,.36,1)` | collapse, sheet |
| pill travel spring | **k 280, c 31.4** (BitChord `TRAVEL_STIFFNESS/DAMPING`) | `PILL_PHYS`, `stepPill()` |
| pill lift springs | **k 250, c 19.0 (x) / 22.1 (y)**, grow 9dp, handover 0.92 | `PILL_PHYS` |
| pill deformation | `STRETCH 0.16`, `SQUASH 0.5` (distance-based) | `paintPill()` |
| week-circle spring | **ζ 0.82, k 420** | `WEEKLENS` integrator |

The dock no longer uses `GlassSpring` (ζ .72, k 320) for travel: that is the *plain*
`FloatingBottomBar`'s spring. The glass bar the owner asked for runs `GlassSelectionPill`,
whose travel spring is 280 / 31.4 and whose lift is a second pair of springs.

Spec §06 also names fluid 0.85/340 and snappy 0.78/520; the prototype's CSS durations stand in
for those on the non-spring transitions. In Compose they become three `SpringSpec`s plus these
two integrator-equivalents.

## Interactions — the 8 required, and where each lives

| # | Interaction | Prototype | Tested |
|---|---|---|---|
| 1 | Completion + undo: 0.98 press, ring pop, check draw, 180–220ms strikethrough, pause, move to Completed, undo toast | `.check:active`, `.ring`, `.strike`, `.undo` | `test_interactions.py` |
| 2 | Collapsing large title → compact inline title + hairline/frost | `.topbar`, `.phone[data-scrolled]` | idem |
| 3 | Dock lens slide + icon 1.0→1.08→1.0, compacts on scroll | `LENS`, `.tab .tab-ic`, `[data-dock]` | idem |
| 4 | "+" 0.92 press → sheet spring rise + dim + focused keyboard | `.fab:active`, `.sheet` | idem |
| 5 | Segmented thumb glide + list crossfade 160ms | `.seg-thumb`, `.group-list.is-swapping` | idem |
| 6 | Chevron 0↔180 + clip/alpha collapse | `.group-chev`, `.collapse` | idem |
| 7 | Week-strip circle springs/slides + list crossfade | `WEEKLENS` | idem |
| 8 | Focus entry shared-element transform from "Start" | `animateFocusIn` | idem |

Honest note on #1 and #8: the prototype's "shared element" is a scale/opacity container
transform anchored to the Start pill's origin, not a true FLIP between two rendered frames.
Compose does this properly with `SharedTransitionScope`; the HTML stands in for the motion.

## Compose-side decisions the prototype cannot show

- **API 31+**: real backdrop blur + saturation. **API 33+**: the lens refraction. **API 30− /
  low-end / reduced transparency**: solid fill, no blur (`@supports` fallback in the prototype).
  BitChord also has a `glassPerformance` mode that frosts without the lens — same surface, no
  refraction.
- `?fs=1.3` reflow → `LocalDensity.fontScale`; rows must stack title/meta exactly as rendered.
- Haptics on completion and tab change.
- The real clock (the prototype pins Friday 1 Jan 2027 16:00).
