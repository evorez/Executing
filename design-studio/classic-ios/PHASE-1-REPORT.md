# EXECUTING — CLASSIC iOS redesign · Phase 1 report

**Status: Phase 1 prototype complete and verified. No Kotlin was written or modified.
Awaiting owner approval before anything moves into Compose.**

## What was built

A single self-contained offline HTML file — nothing loads from the network, it opens from disk
on a phone or a desktop. **Second pass:** the dock is now BitChord's liquid glass navbar
(`NAV-DECISION.md`); everything else is unchanged.



| File | What |
|---|---|
| `Executing-Classic-iOS-Prototype.html` | 194 KB, fonts inlined, **the deliverable** |
| `prototype.html` | the readable source (fonts are injected by `build.py`) |
| `build.py` | inlines the woff2 fonts → the single-file build |
| `shoot.py` | renders the PNG set below |
| `test_interactions.py` | 65 behavioural checks in headless chromium |
| `audit_targets.py` | 48dp touch-target audit at 360dp |
| `renders/` | 25 PNGs (this folder is gitignored build output) |

### Three views, both appearances

- **Today** — eyebrow `FRIDAY, JAN 1`, collapsing large title `Today` + quiet `2 of 7` pill,
  frosted circular `•••`, compact week strip `M 28 … S 3` with `F 1` selected, one inset task
  card, collapsible `Completed · 2`.
- **Daily Brief** — `2 of 7 completed · 5 remaining today`, featured **UP NEXT** card
  (`Active Recall Session`, `4:00 PM · 45 min`, hairline progress, blue **Start** pill),
  **LATER TODAY** timeline with tabular times, collapsible `Completed earlier · 2`.
- **Organizer** — `Friday, Jan 1 · 2/7`, segmented `All | Habits | Projects`, collapsible
  categories `Study 0/3`, `Project 0/1`, `Evening 0/1`, `Health 2/2 completed` (collapsed, with
  its green all-done dot).
- **Focus** — reachable from `Start` and from the dock; the shared-element entry target.
- **More** — placeholder destination so the dock can be evaluated end to end.

### Controls

Today / Daily Brief / Organizer · Focus · More, Light / Dark, 5 datasets
(Typical · Empty · Heavy · All done · Overdue), **Reduced motion**, **Fullscreen** — all in the
studio bar that sits under the phone, plus `?chrome=0` for clean renders and `?fs=1.3` for the
font-scale stress.

## The 8 required interactions

All eight are implemented and each is asserted by `test_interactions.py`:

1. **Completion + undo** — 0.94 press scale, ring fill + checkmark draw, 180–220ms
   left-to-right strikethrough, row moving into `Completed`, undo pill floating above the dock.
2. **Collapsing large title** — scroll past 46px: the large title fades/scale-shrinks, a frosted
   inline title with a hairline appears.
3. **Dock** — **BitChord's liquid glass navbar** (owner instruction): a 62dp glass capsule
   (`blur(8px) saturate(150%)`, `#FAFAFA`/`#121212` tint at 0.5/0.4, 0.5dp white 10% edge,
   `Shadow.Default`), a white-lift selection pill (0.50 light / 0.14 dark), a pill that
   **inflates 9dp past the bar** while it travels (lift springs 250, damping 19.0/22.1), sits
   back down at 0.92 of the way, stretches 0.16 / squashes 0.5 with distance remaining, takes
   a contact shadow + rim while lifted, is **interruptible** (retargets mid-flight with its
   velocity), and can be **dragged** across the bar with resistance at the ends. The glyph
   scales 1.0 → 1.08; the dock compacts on scroll-down. The detached "+" is the same glass
   circle BitChord's standalone tab is. Details in `NAV-DECISION.md`.
4. **"+"** — 0.92 press, sheet rises on a spring with a dim scrim, input takes focus.
5. **Segmented thumb** — thumb glides, list crossfades in 160ms.
6. **Chevron** — 0 ↔ −90° rotation with a clip/height collapse of the group body.
7. **Week strip** — the accent circle springs and slides between days, list crossfades.
8. **Focus entry** — Start opens Focus with a container transform anchored to the Start pill.

Motion touches only transform / opacity / clip / measured height. **No idle loops.**

## Verification

| Check | Result |
|---|---|
| `build.py` | 194 KB single file, 4 woff2 inlined |
| `shoot.py` | **25 PNGs** — 3 widths (360/390/412dp) × light+dark, brief + organizer × light+dark, 4 extra datasets, focus, quick-add × light+dark, **2 lifted-pill frames**, 1.3x font scale × light+dark, grayscale × 2 views × light+dark |
| `test_interactions.py` | **65 passed, 0 failed** (incl. 13 for the BitChord pill) |
| `audit_targets.py` | **156 interactive boxes at 360dp, 0 below the 48dp floor** |
| Page errors | none |

### Bugs found and fixed while verifying (all in the prototype source)

1. A `</script>` inside a template literal terminated the script block → the whole prototype was
   dead on load.
2. The week-strip selection circle had no positioned parent → it rendered near the large title.
3. Dark mode: group headers inherited black text from `body` → near-invisible `Completed`.
4. Rows truncated titles at 360dp (`Active Recall Sessi…`).
5. `?fs=1.3` used `zoom`, which cropped the layout → replaced with a real `calc(px * --fs)`
   text scale plus a reflow rule; the 1.3x renders now show title/meta stacking.
6. The studio bar covered the bottom of the phone, making the sheet's buttons unclickable.
7. Six targets under the 48dp floor at 360dp (week cells 45.1×63, Start 68.9×38, segmented
   buttons 107.3×34, popover rows 44 tall, undo button 62.8×34). All fixed; the week strip's
   gutters trim to 10dp at ≤380dp because seven 48dp cells need 336px and the 16dp gutters only
   leave 328px.
8. The Overdue dataset showed no missed rows at the 16:00 fixture clock → the dataset now runs
   the same reference day with the clock at 21:30, so five rows are `MISSED`.

### Dock rebuild (second pass — the BitChord glass bar)

9. Pointer capture on `pointerdown` retargeted the click away from the tab and swallowed every
   tab tap. Fixed: no capture until the finger has actually moved, plus a capture-phase click
   guard that swallows the trailing click from a drag.
10. A snap queued on `requestAnimationFrame` by `render()` clobbered a spring that had just
    started in the same tick — the pill jumped instead of travelling. Fixed: the snap only runs
    if nothing is in flight.
11. Drag resistance was measured from a position that already contained the resistance, so the
    pill could be pushed far past the first tab. Fixed: measured from where the finger went down,
    clamped to 0.2 of a tab.
12. Rest-state lens kept its contact shadow; BitChord sheds it on landing. Fixed: rim + shadow
    live on `.is-lifted` only.
13. The detached "+" was a filled blue button; BitChord's standalone tab is a circle of the same
    glass. Fixed.

## Override Rules — every typo corrected

| Sheet says | Corrected to | Where |
|---|---|---|
| Today dark `7:53 PM · 1h 50m` for Complete Project | `7:30 PM · 1h 30m`, identical in light and dark | row meta |
| Today dark `9:00 PM` only for Evening Reflection | `9:00 PM · 15m` in both appearances | row meta |
| Organizer dock highlights **Today** | the dock highlights **Plan** on Organizer, and **Plan** on Daily Brief | `.tab[aria-selected]` |
| two different "Today" icons across the sheet | **one**: a calendar-check, used in the dock and in the overflow menu | `ICON.today` |
| dock annotation labels | the prototype implements both (detached 56dp "+" with a ≥48dp target; safe-area offset above the gesture bar) but does **not** draw the annotation text — they are spec-strip notes, not app copy | — |

## The 2/6 vs 2/7 discrepancy — audited, not changed

See **`COUNT-AUDIT.md`**. Short version: `ExecutionStatsCalculator.completionSummary` excludes
`INTENTIONALLY_SKIPPED` from `scheduledCount` while counting `PENDING`. The Design Studio
fixture (15 Jan 2027) had one skipped activity → 6 scheduled → "2 of 6". The CLASSIC sheet
fixture (1 Jan 2027) has **no** skipped activity → 7 scheduled → "2 of 7". Both are correct.
No scoring code was touched.

## BitChord comparison — what was actually learned

See **`BITCHORD-NAV-FINDINGS.md`** and **`NAV-DECISION.md`**. I cloned
`TeamBitChord/BitChord` at `7709344` (24 Dec 2026) and read its navigation source rather than
guessing. The useful findings:

- its glass bar's spring is **dampingRatio 0.72, stiffness 320** (`GlassSpring`) — a calibrated
  constant with a written rationale, now used for the prototype's dock lens;
- glass is gated at **API 31**, the lens shader at **API 33**; blur radius 8dp, surface opacity
  0.4, rim 0.5dp white @ 10%;
- its navigation is vendored from Apache-2.0 / GPL-3.0 / MIT sources, so **nothing was copied** —
  only the numbers, re-implemented here. That is recorded in the findings file.

## What the prototype honestly does not prove

- `backdrop-filter` is not Compose's backdrop pipeline; API 31+ blur vs API 30− fallback is a
  Compose decision, documented in `TOKEN-MAP.md`.
- No haptics in a browser.
- The Focus timer does not tick.
- The "shared element" on Focus entry is a container transform, not a true FLIP.

## Next step — waiting on the owner

Phase 1 stops here. Before any Kotlin: the owner should look at the prototype on a phone, pick
whatever needs changing (dock geometry, the Focus entry, the collapse behaviour), and approve.
No production file was touched; `git status` shows only additions under
`design-studio/classic-ios/`.
