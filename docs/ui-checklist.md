# UI overhaul — numbered checklist

Each phase carries seven separate columns of truth, and they never stand in for one another.

- **Implementation** — the source is committed and the blocking gates are green.
- **Compilation** — the Kotlin actually builds in CI.
- **Functional testing** — behaviour tests pass for the same code.
- **Rendered preview** — a PNG produced by the Phase 00 Compose render harness exists for the phase.
- **Visual inspection** — a human looked at that render and passed it.
- **Device verification** — checked on a real device/emulator (blur, motion, frame pacing).
- **Owner acceptance** — the owner signed off on the look.

Compilation, static gates and unit tests are never evidence for the last three columns. The render
harness (Phase 00) produces host-side Compose renders; it proves layout, type, colour and hierarchy,
and it does **not** prove GPU blur, animation smoothness or device behaviour.

| # | Phase | Implementation | Compilation | Functional testing | Rendered preview | Visual inspection | Device verification | Owner acceptance |
|---|-------|----------------|-------------|--------------------|------------------|-------------------|---------------------|------------------|
| 01 | Homepage structure (page grid per edition) | ✅ `cf6bb6d` | ✅ CI | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 02 | Bottom navigation — Aura-exclusive Liquid Glass capsule (owner override) | ✅ `de4c4ca` | ✅ CI | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 03 | In-screen tab rows and segmented controls (per edition) | ✅ `9372bcf` | ✅ CI | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 04 | Settings group hierarchy | ✅ `32d0c26` | ✅ CI | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 05 | Settings subpages (appearance, backup, privacy) | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 06 | Task and habit cards | ◐ geometry only `f3c2dd9` | ✅ CI | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 07 | Buttons and action controls | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 08 | Switches (squash/press) | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 09 | Sliders and pill controls | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 10 | Checkboxes and radio buttons | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 11 | Popups and contextual menus | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 12 | Bottom sheets and dialogs | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 13 | Date and time pickers | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 14 | Calendar and planner | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 15 | Journal and notebooks | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 16 | Focus timer | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 17 | Statistics and insights | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 18 | Execution Score and ranks | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 19 | Screen transitions and micro-interactions | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 20 | Remaining eligible screens/components | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 00 | Render harness + current-UI baseline | ✅ `b956e4a` | ✅ CI | ✅ 20 PNGs | ✅ run `53025446920` | ◐ 2 defects found | ⬜ | ⬜ |
| 01 | Design tokens (per-edition geometry/type + state tints) | ✅ `0dedf598` | ✅ CI | ⬜ | ⬜ | ⬜ | ⬜ | ⬜ |
| 02 | Four rebuilt homepages (CLASSIC / VERTEX / NEON / AURA) | ✅ `d80c75cc` | ✅ CI | ⬜ | ✅ run `53099245486` | ✅ two review rounds | ⬜ | ⬜ |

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

## Phase 00 — render harness and current-UI baseline (2026-12-31)

The rebuild needs real renders before any redesign can be judged, so Phase 00 builds that path
rather than a screen.

**What was measured in the agent sandbox**

| Capability | Status |
|---|---|
| Local JDK / Gradle / Android SDK | ❌ absent (`java`, `gradle` not found) |
| Local resolution of Maven Central + Google Maven | ❌ blocked (`repo1.maven.org`, `dl.google.com` unreachable) |
| Robolectric 4.14.1 on the JVM test classpath | ✅ already a `testImplementation` |
| `ui-test-junit4` for JVM tests | ❌ `androidTest` only — a JVM render cannot use `createComposeRule` |
| Roborazzi / Paparazzi / AGP screenshot plugin | ❌ absent (also absent on `main`) |
| CI emulator job (`connectedDebugAndroidTest`) | ⚠️ exists but `workflow_dispatch` + `build_target == 'qa'`; skipped on `main` |
| Download CI artifacts into the sandbox | ❌ `gh run download` fails (`EOF` from blob storage) |
| GitHub Pages for the gallery | ❌ not enabled on this repo |
| `sudo` write to `/mnt/data` | ✅ (root-owned afterwards) |

**What Phase 00 therefore ships**

- `app/src/test/java/in/evorez/executing/preview/RenderPreviewScreensTest.kt` — a Robolectric
  `@GraphicsMode(NATIVE)` JVM test that hosts the app's own `EditionHomePreview` in a real
  `ComponentActivity` + `ComposeView`, lets Compose lay out, and rasterises the view tree through
  `View.draw` into a PNG. It needs **no new dependency**: `ui-test-junit4` is not used, and
  `@Config(sdk = [35])` matches the offline Android 15 Robolectric jar already cached in CI.
- `app/src/test/java/in/evorez/executing/preview/PreviewFixture.kt` — the shared deterministic
  fixtures (Morning Workout, Active Recall Session, Review Lecture Notes, Read Textbooks, Daily
  Hydration, Complete Project, Evening Reflection; done/pending/skipped/overdue; standard / empty /
  heavy sets). Test-only, so fixtures can never reach production data.
- `scripts/build_preview_gallery.py` — builds a mobile-friendly `index.html` + `manifest.json` from
  the rendered PNGs, with edition / appearance / dataset filters, fullscreen lightbox, and a header
  that states commit, phase, render method and verification status.
- `.github/workflows/preview-render.yml` — `workflow_dispatch`-able (and push-triggered on
  `arena/**`) job that runs the render test and uploads `executing-ui-previews-phase-NN`.
- `app/build.gradle.kts` — forwards `-PpreviewOutputDir=…` to the forked test JVM (three lines).

**What this does and does not prove.** A host-side Robolectric render proves layout, typography,
colour and hierarchy for the four editable editions. It does not prove GPU blur, animation
smoothness or on-device behaviour — those stay in the Device verification column.

**Blocks to report to the owner:** the sandbox has no JDK/Gradle/SDK, so nothing can be compiled or
rendered locally; renders must run in CI; and CI artifacts cannot be downloaded back into the
sandbox, so the gallery has to be published to a reachable place (Pages, a machine-owned orphan
branch, or a release asset) for the owner to open it.

**Baseline renders** are the first CI run of `preview-render.yml`: CLASSIC / VERTEX / NEON / AURA
home in light and dark, plus empty and heavy datasets for each. MOCHI and LUMINA are frozen and are
deliberately not rendered.

### Phase 00 baseline — first inspection (2026-12-31)

Renders published from run `53025446920` to the machine-owned `executing-previews` branch
(`latest/` and `phase-00/`), 20 PNGs, 8.2 MB artifact. All four editable editions render and are
visibly distinct — CLASSIC AMOLED list, VERTEX emerald instrument panel, NEON cyan-violet HUD,
AURA alabaster cards. The harness is real: `View.draw` of a live `ComposeView`, no HTML, no
image generation, no re-used file.

Two defects found by inspecting the renders, which is the point of the phase:

1. **NEON header overlap** — the `DAILY COMPLETE` label runs into the ring stroke at the left of
   the NEON summary dial. Present on every NEON render. This is pre-existing UI, not harness
   artefact, and is logged for the Phase 02 NEON rebuild.
2. **Fixture states do not render distinctly** — `skipped` and `overdue` items look identical to
   `pending`, because `EditionPreviewData.habits` carries only a `completed: Boolean`. The four
   states the owner asked for are declared in `PreviewFixture` but two of them cannot reach the
   screen until the preview model gains a state field. Recorded as a gap to close before the
   Phase 02 comparison.

Neither defect is fixed here: Phase 00 delivers the pipeline, and both belong to the screens the
later phases rebuild.

**Honest limit restated:** these are host-side renders. Blur, motion and device behaviour remain
unproven and stay red in the Device verification column.

## Phase 01 — per-edition design tokens (2026-12-31)

`ui/theme/EditionDesignTokens.kt` gains the geometry-and-type half of the four directions
(`EditionDesignTokens`), resolved per edition in `ExecutingTheme` and exposed through
`LocalEditionDesignTokens`. The tokens carry spacing, corners, row height, a type ramp and four
behaviour flags (`rowsAsCards`, `cardHasBorder`, `allowsGlass`, `timeAwareBackdrop`), so a home
screen reads `tokens.rowHeight` rather than inventing a number. `EditionStateTints` +
`LocalEditionStateTints` add per-edition `done / pending / skipped / missed` colours so a state is
never coloured by accident. Neither layer touches a frozen edition's palette.

Gates: `contrast_audit.py` PASS (0 eligible failures, 14 protected), `theme_integrity.py` PASS,
`quality_bar.py` no new violations, `ui_audit.py` PASS. `theme_integrity` initially failed on a
comment in the new shared file that named the two frozen editions; the comment was reworded, not
the baseline.

## Phase 02 — four rebuilt homepages (2026-12-31)

The four editable homepages are rebuilt against the phase 01 tokens. Each edition keeps its
`…HomeTab` entry point and signature; only the body now calls the new composition, so the router,
callbacks and the profile sheet are untouched. State is always resolved through
`HabitScheduleEngine.resolveDayState`, so completed, pending, skipped and missed are four distinct
facts rather than a boolean.

| Edition | Composition | Signature element |
|---|---|---|
| CLASSIC | `ui/screens/home/ClassicHomeRedesign.kt` | Apple Reminders / Things 3 — one calm list, a single 84dp completion ring, a week strip, then priorities and habits |
| VERTEX | `ui/screens/vertex/VertexHomeMatrix.kt` | Linear-grade instrumentation — a weekly habit matrix you inspect by day |
| NEON | `ui/screens/neon/NeonTimeDial.kt` | AMOLED interactive Time Dial — the rim is the control; the ring is today's progress |
| AURA | `ui/screens/aura/AuraEditorialAgenda.kt` | Apple Journal / Weather — a large serif day number over a numbered editorial agenda |

`ui/components/HomePrimitives.kt` holds the shared row, ring, block label, divider, numeral and
empty line, so all four homes share one row implementation styled by tokens rather than four
copies. Widget customisation stays reachable from CLASSIC's masthead ("Customize home" opens the
existing `UniversalWidgetGallerySheet`), so removing the inline widget board lost no capability.

**Verification (separate columns, not a substitute for one another):**

- **Compilation / render:** CI runs `53098554836` and `53099245486` — `Render Compose screens to PNG
  (host-side)` succeeded, 16 PNGs published to `executing-previews/latest` (commit `d80c75cc`).
- **Visual inspection:** two rounds. The first render was inspected and its defects fixed; the
  second was inspected and re-fixed. Defects found and corrected:
  1. CLASSIC — "Customize home" floated above the date; the ring block and the empty line both
     said "nothing planned"; "HABITS COMPLETED" labelled a mostly-incomplete list; weekday
     initials and the complete/streak/duration lines were hardcoded English; a missed day was
     indistinguishable from a pending one.
  2. VERTEX — every past day resolved MISSED and rendered as the same solid block (a wall of
     error); states now differ by shape as well as hue (completed solid + tick, missed outline,
     skipped neutral + dash); weekday initials and the day label were forced to `Locale.ENGLISH`;
     "Inspect day N" duplicated the row count; a lone "SCORE 0%" card and a "+6% delta on a 0%
     score appeared on an empty day.
  3. NEON — rows were not in clock order; the empty state was stated three times.
  4. AURA — the date overline read "Friday, Week of 1"; skipped and missed details used the same
     ink; "Nothing planned for today" appeared twice; the tasks heading said "Inspect day N".
- **Device verification / Owner acceptance:** ⬜. Host-side renders cannot prove GPU blur, motion
  or on-device behaviour, and the owner has not yet signed off.
