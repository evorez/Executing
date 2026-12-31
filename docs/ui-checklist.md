# UI overhaul — numbered checklist

Two columns of truth per phase. **Implemented** means the source is committed, compiles in CI and the
blocking gates are green. **Visually verified** means someone looked at the rendered result on a device
or emulator. These are never the same column, and this repo has no renderer in the agent sandbox, so
the second column only ever moves with a human or a device run.

| # | Phase | Implemented | Visually verified |
|---|-------|-------------|-------------------|
| 01 | Homepage structure (page grid per edition) | ✅ `cf6bb6d` | ⬜ |
| 02 | Bottom navigation — Aura-exclusive Liquid Glass capsule (owner override) | ✅ `de4c4ca` | ⬜ |
| 03 | In-screen tab rows and segmented controls (per edition) | ✅ `9372bcf` | ⬜ |
| 04 | Settings group hierarchy | ✅ `32d0c26` | ⬜ |
| 05 | Settings subpages (appearance, backup, privacy) | ⬜ | ⬜ |
| 06 | Task and habit cards | ◐ geometry only `f3c2dd9` | ⬜ |
| 07 | Buttons and action controls | ⬜ | ⬜ |
| 08 | Switches (squash/press) | ⬜ | ⬜ |
| 09 | Sliders and pill controls | ⬜ | ⬜ |
| 10 | Checkboxes and radio buttons | ⬜ | ⬜ |
| 11 | Popups and contextual menus | ⬜ | ⬜ |
| 12 | Bottom sheets and dialogs | ⬜ | ⬜ |
| 13 | Date and time pickers | ⬜ | ⬜ |
| 14 | Calendar and planner | ⬜ | ⬜ |
| 15 | Journal and notebooks | ⬜ | ⬜ |
| 16 | Focus timer | ⬜ | ⬜ |
| 17 | Statistics and insights | ⬜ | ⬜ |
| 18 | Execution Score and ranks | ⬜ | ⬜ |
| 19 | Screen transitions and micro-interactions | ⬜ | ⬜ |
| 20 | Remaining eligible screens/components | ⬜ | ⬜ |

## Colour and corner-radius work is explicitly not a phase

`7e6c3f4` (contrast, 32 failures → 0) and `a57d82b`/`f3c2dd9` (corner language) are foundations, not
redesign. Per the owner's rule, changing hue, spacing, border or radius alone does not count as
identity. Identity now has three structural channels in the code, all reachable per edition:
navigation container (`EditionNavContainers.kt`), page grid (`HomeScreen`), settings primitives
(`SettingsGroupLabel`, `SettingsNavRow`).

## Frozen editions

`scripts/theme_integrity.py` gates every commit: 11 owned files, 3 protected regions and 30 shared-line
fingerprints. Bypassing it requires `--reaffirm "<reason>"`, which the owner must approve. Two commits
were already caught by it and reworded instead of reaffirmed.

## Owner decision — bottom navigation, 2026-12-31

The owner reopened Phase 02 and originally directed that the Mochi bottom navbar be restored as
the shared design for all editions. That direction was then **overridden by the owner**: the
universal restore was withdrawn and the work was narrowed to **Aura only**.

Recorded decision:

- **Aura** ships its own Liquid Glass navigation capsule, `AuraLiquidGlassNavBar`
  (`ui/navigation/AuraLiquidGlassNavBar.kt`), rendered inside the shared floating pill host. The
  host keeps the real backdrop blur, the raised position, the navigation-bar inset and the scroll
  auto-hide; the bar owns the travelling lens, refraction rim, depth shadow, elastic drag physics,
  velocity-aware spring settling, proximity magnification and selection bounce, and publishes its
  lens geometry to the host's bubble reader. Lite Mode and Reduced Motion keep flat, deformation-free
  paths.
- **Classic, Vertex, Neon, Mochi and Lumina are untouched** — the shared glass engine
  (`ui/navigation/LiquidGlass*`) and the shared navigation containers are unchanged.
- Bottom navigation is therefore **intentionally consistent across the non-Aura editions** and
  differs for Aura by owner instruction. The remaining screens keep their independent edition
  identities; this decision applies to the navbar surface only.
- No baseline was reaffirmed (`scripts/theme_integrity.py` passes unchanged), no monetization,
  QA APK, release workflow or homepage change rode along.

Visually verified: still ⬜ — the agent sandbox has no renderer; compilation in CI and the static
gates are not a visual claim.

## Phase 03 — in-screen tabs and segmented controls (2026-12-31)

Every eligible in-screen tab row, secondary selector and segmented selector was replaced with a
per-edition control. The bottom navigation bars are frozen from this phase on; nothing in this
change touches `AuraLiquidGlassNavBar.kt`, the shared glass engine, or any nav container.

| Edition | Control | File |
|---|---|---|
| CLASSIC | Minimal rounded segmented control, sliding spring indicator, subtle press squash | `ui/components/ClassicSegmentedControl.kt` |
| VERTEX | Modular cells, hairline dividers, animated accent rail on the top edge, instrument-panel density | `ui/screens/vertex/VertexSegmentedControl.kt` |
| NEON | Floating individual capsules, selected capsule expands, bounded halo, Lite/Reduced-Motion aware | `ui/screens/neon/NeonSegmentedControl.kt` |
| AURA | iOS-inspired Liquid Glass control: translucent bubble, finger-following drag, elastic squash/stretch, velocity spring, inner highlight; scrollable variant auto-centres the selection | `ui/screens/aura/AuraLiquidGlassSegmented.kt` |

Shared drag physics live in `ui/components/SegmentedControlLens.kt` (1:1 tracking, velocity
projection, spring settle, Reduced Motion snap). Selectors wired: Stats period (Classic), Tasks
active/archived (Classic), Vertex task filter, stats period and goal kind, Neon habits filter,
status period and hourly interval, Aura planner mode and insights range, and the Focus screen's
section/mode/phase selectors for eligible editions only — frozen editions keep their original pills.

Verification: `bash scripts/recheck.sh` → RECHECK OK (13/14 gates, self-tests 48/48 · 39/39 ·
120/120); `theme_integrity.py` PASS with the identity baseline unchanged (no reaffirmation);
`ui_audit.py` and `quality_bar.py` report no new debt.

Visually verified: ⬜ — no renderer in the agent sandbox.
