# UI overhaul — numbered checklist

Two columns of truth per phase. **Implemented** means the source is committed, compiles in CI and the
blocking gates are green. **Visually verified** means someone looked at the rendered result on a device
or emulator. These are never the same column, and this repo has no renderer in the agent sandbox, so
the second column only ever moves with a human or a device run.

| # | Phase | Implemented | Visually verified |
|---|-------|-------------|-------------------|
| 01 | Homepage structure (page grid per edition) | ✅ `7fbbf5f` | ⬜ |
| 02 | Bottom navigation containers (4 independent) | ✅ `a69c2ab` | ⬜ |
| 03 | Primary / secondary tab rows | ⬜ | ⬜ |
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
