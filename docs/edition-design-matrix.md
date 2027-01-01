# Edition design matrix

Measured, not asserted. `python3 scripts/theme_integrity.py --identity` prints the current matrix from
source; `docs/theme-integrity-baseline.json` records the floor the `theme` gate enforces.

| Edition | Role | Colour | Geometry (card / sheet / dialog) | Motion | Nav container | Owned screens |
|---|---|---|---|---|---|---|
| **CLASSIC** | Base Appearance | `buildExecutingColors` + accent palette | 18 / 16 / 18 (reference band) | PRECISION · 75/135/200 | unified shell | shared |
| **VERTEX** | Eligible | emerald glass | 18 / 16 / 18 (reference band) | MECHANICAL · 65/115/180 · stiffest springs | floating pill | 3 |
| **NEON** | Eligible | cyan-violet glass | 18 / 16 / 18 (reference band) | ENERGY · 70/125/195 · loosest damping | floating pill | 10 |
| **AURA** | Eligible | alabaster lavender frost | 18 / 16 / 18 (reference band) | EDITORIAL · 85/160/235 | floating pill | 2 |
| **LUMINA** | **PROTECTED** | frozen | 18 / 16 / 18 (reference band) | FLUID · 85/155/225 | floating pill | 3 |
| **MOCHI** | **PROTECTED** | frozen | 20 / 16 / 18 (Mochi cards 20dp) | TACTILE · 80/150/220 | floating pill | 8 |

## What the measurement says today

- `fonts` are identical across every edition **by design**: type is the user's choice
  (`settings.fontChoice` / `headingFontChoice`), so an edition must never override it. Identity has to
  come from colour, shape, surface, motion and composition instead.
- `nav` is identical across Vertex, Neon and Aura (all on the floating pill). That is the weakest
  dimension of the three and the first candidate for structural differentiation (checkpoint 03).
- Corner language is shared across editions again: the selective UI restoration to the signed
  v1.0.2.0 reference removed the `EditionGeometry` tier and every edition resolves its corners from
  the reference tokens (`ExecutingRadii.card` for cards, `ExecutingIOS.sheetShape()`/`dialogShape()`
  for sheets and dialogs), with Mochi cards keeping their 20dp branch. Identity comes from colour,
  surface, motion, navigation and composition — the seven dimensions the gate measures today.

## Protected editions — how the promise is kept

`scripts/theme_integrity.py` fingerprints, and the `theme` gate fails on any drift:

1. **11 owned source files** under `ui/screens/lumina/**` and `ui/screens/mochi/**`, hashed whole.
2. **2 protected regions** inside shared files: `buildLuminaExecutingColors` and
   `buildMochiExecutingColors` (hashed by brace-matched function body). The third region,
   `EditionGeometries.Legacy`, was removed with `EditionGeometry.kt` by the restoration.
3. **29 shared-file line fingerprints**: every line anywhere in `ui/**` that names Lumina or Mochi.

Any change to that material requires an explicit, recorded reason:

```
python3 scripts/theme_integrity.py --reaffirm "why Lumina/Mochi still render identically"
```

The reason is stored in the baseline, so the diff carries the justification.

## What the gate cannot see

Nothing here renders. A green run means the sources are untouched and the editions still differ on the
dimensions measured above — never that a screen looks right. Screenshot comparison remains device work.
