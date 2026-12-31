# Continuation — EXECUTING UI overhaul

Written because this agent session ran out of context. Everything below is verified against the remote,
not remembered.

## State at handoff

| Thing | Value |
|---|---|
| Branch | `arena/c10a585d-executing` |
| Branch tip | `8a7ebed` (docs checklist) — the code tip is `64edacd` (versionCode 38) |
| `main` | `e7db872` — merge commit of PR #10, ancestry preserved |
| PR | #10 MERGED |
| Release run | `52902582215` — `in_progress`, **awaiting owner approval**, untouched by this session |
| Protected stash | `stash@{0}` "foreign uncommitted work recovered before signed release" — **do not drop** |
| Working tree | clean |

## Implemented and CI-verified

| Phase | Commit | What it actually is |
|---|---|---|
| Foundation — contrast | `7e6c3f4` | WCAG audit in `scripts/contrast_audit.py`; 32 failing pairs → 0 across the four eligible editions, both modes. Base Appearance palette rebuilt (surface stack 1.12/1.16:1, text tiers 19.0/7.75/5.21:1). |
| Foundation — corners | `a57d82b`, `f3c2dd9` | `EditionGeometry.kt`: per-edition radius band; `ExecutingCard` consumes it. Frozen editions resolve to `EditionGeometries.Legacy`. |
| 02 Navigation | `a69c2ab` | `EditionNavContainers.kt`: four structurally different containers (flat underline / segmented panel / glowing capsule with expanding active tab / containerless rule + dot). Wired in `VertexVisuals`, `NeonVisuals`, `AuraVisuals` and the shell for CLASSIC. |
| 04 Settings | `32d0c26` | Edition-aware `SettingsGroupLabel` (4 treatments) and `SettingsNavRow` (icon frames, tints, density). |
| 01 Home | `7fbbf5f` | Page grid only — margins, section gap, top inset per edition. **Owner says this is not enough.** |
| 06 Cards | `f3c2dd9` | Geometry only. **Owner says partial.** |

Gates: `repo_gates`, `compile_guard`, `testDebugUnitTest`, `testReleaseUnitTest`, `lintRelease` green on
`64edacd`. `bash scripts/recheck.sh` → RECHECK OK.

## Pending — the real work

Phases 01 (redo), 03, 05, 06 (finish), 07–20. `docs/ui-checklist.md` tracks implementation and visual
verification as separate columns; keep it that way.

## Exact next action

Phase 01 redo: give each eligible edition a **different home composition**, not a different margin.
Concretely, in `app/src/main/java/in/evorez/executing/ui/screens/home/`:
- CLASSIC: single column, one hero summary, sections stacked in one card run.
- VERTEX: two-column grid with hairline separators and a monospaced stat strip.
- NEON: horizontally snapping carousel for the primary cards with an oversized score dial.
- AURA: editorial masthead (date + one sentence) then wide, borderless section blocks.
Suggested seam: a `HomeLayoutSpec` per edition rendered through an existing branch point in
`HomeScreen.kt` (`homeRhythmEdition` already exists there), keeping the frozen editions on the current
path. Then Phase 03 (tab rows), then 05, then finish 06.

## Failed approaches — do not repeat

- `WindowInsets.navigationBars` is a `@Composable` read; a plain `Modifier` extension that touches it
  will not compile. Mark the extension `@Composable`.
- A comment naming the frozen editions inside a **new** file trips the theme gate as
  "shared-line appeared". The gate must not be reaffirmed; keep their names out of new shared files and
  use an `else ->` fallback instead of naming them.
- Hardcoded greys in chrome trip UI002. Use `ExecutingTheme.colors` semantic tiers.
- The sandbox repeatedly resets to `e143f32` with foreign modifications (including deletions of
  `NeonScreens.kt` / `MochiScreens.kt`). Always `git fetch` + `reset --hard origin/<branch>` first, and
  never commit a tree whose diff you cannot explain.
- No JDK / Android SDK / emulator in the agent sandbox: local compile and screenshots are impossible.
  CI is the compiler. Do not claim rendering.

## Rules that must survive this handoff

LUMINA and MOCHI frozen — no reaffirmation of their baseline, no shared rendering change. Colour-only,
spacing-only and radius-only work is not a redesign. No monetization changes. No QA APK. No production
signing during the overhaul. Preserve user data, auth, backups and account isolation.
