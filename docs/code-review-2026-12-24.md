# Code review — 2026-12-24

Run with the `code-review` skill (Standards + Spec axes) over the branch diff,
plus `footgun-scan` and `scripts/scorecard.py`. Scope: everything on
`arena/cf5b18be-executing` above `f113db2`.

## Spec axis

| requirement | verdict |
|---|---|
| Skills are workspace-only, never applied to `app/` logic | ✅ nothing under `.claude/` touches runtime code |
| No junk skills; ≥100 app-relevant | ✅ 191 skills, all app-relevant |
| Copy goes through resources (`stringResource`) | ✅ 370 a11y + 1,641 visible-copy call sites, 1,482 resources |
| Never change code silently | ✅ every edit announced with the file it touched |
| Don't break theme identities / Liquid Glass nav | ✅ `ui/theme/**` and `LiquidGlassNavBar.kt` untouched |
| Entitlements via resolved baseline, no bypass | ✅ none touched |
| Version pinning tests updated with a bump | n/a — no version bump this round |

## Standards axis

| # | finding | severity | verdict |
|---|---|---|---|
| 1 | 672/735 `runCatching` never inspect the failure | high | **not automated** — see below |
| 2 | 31 `contentDescription` literals remain | low | **fixed for 9 of them**, rest blocked |
| 3 | 210/287 files had unsorted imports before this branch | low | **won't fix** — cosmetic, pre-existing |
| 4 | `BigDecimal`-free but `!!` still at 27 | low | tracked, not new |
| 5 | No `lint { }` gate; AGP default only | medium | **blocked** — see below |
| 6 | 80 files over 800 lines, one at 4,764 | high | **blocked** — needs a compiler |
| 7 | `semantics { }` blocks cannot use `stringResource` | — | documented + enforced by the extractor |
| 8 | 473 `contentDescription = null` unclassified | medium | needs per-site judgement |
| 9 | footgun-scan on the changed files: 0 new hits | — | clean |

### Why finding 1 is not fixed mechanically

39 of the critical-path sites are in *statement position*, but reading them shows
the dominant pattern is already diagnostic:

```kotlin
runCatching { Log.w("BackupManager", "restore rejected (no data touched): $reason") }
```

The wrapper exists so that logging can never throw inside a JVM unit test — the
file documents it. Appending `onFailure` there is circular. The sites that
actually matter are ones swallowing a *user-visible* action, and each needs a
decision about what the user should see instead. A blanket rewrite would turn
deliberate best-effort paths into crash paths, which is the opposite of the goal.

### Why finding 5 is blocked

`lint { abortOnError = true }` is one line, but this sandbox cannot run lint, so
nobody knows the current error count. If it is non-zero, that line turns a green
build red — exactly the kind of "fix" that breaks the push it was meant to
improve. It needs one run on a machine with an Android SDK: `./gradlew lint`, look
at the count, then decide.

### Why finding 6 is blocked

Splitting a 4,764-line file or moving 183 of 208 ViewModel functions is not a
text edit: `internal` visibility, imports at every call site and receiver scope
all have to be right, and there is no Kotlin compiler here. The previous attempt
in this repo (the habit-actions slice) needed a follow-up commit touching 32 files
to fix imports that only CI could reveal. Doing that blind, with a push freeze in
effect, is how you hand someone a red build.

## Scoreboard

`python3 scripts/scorecard.py` — 8 axes, 24 indicators, anchors in the script.

| axis | before | after |
|---|---|---|
| Architecture | 2.1 | 2.2 |
| Tests | 1.7 | 1.7 |
| Accessibility + i18n | 4.4 | **6.4** |
| Correctness | 5.3 | 5.3 |
| Performance | 0.0 | 0.0 |
| Data | 5.4 | 5.4 |
| Security | 9.4 | 9.4 |
| Build + UI engineering | 2.4 | 2.4 |
| **overall** | **3.4** | **3.8** |

Quality bar: `text_literals` 1,234 → **153**, `big_files` 81 → **80**,
`raw_colors` 1,194, `not_null` 27, `a11y_literals` 31. `preflight.py`: PASS.

## What is left, in the order it is worth doing

| # | work | points | blocker |
|---|---|---|---|
| 1 | coverage tooling (kover) + one measured run | +0.63 | needs Maven resolution — unverifiable here |
| 2 | baseline profile + `ReportDrawn` | +0.63 | needs a device/emulator |
| 3 | ViewModel slices 2-5 (208 → 25 functions) | +0.52 | needs a compiler |
| 4 | split `VertexScreens.kt` (4,764) and the three edition screens | +0.45 | needs a compiler |
| 5 | 589 string templates → plurals/format args | +0.39 | human copy decisions |
| 6 | unit tests 2.9 → 12 per kloc | +0.36 | needs a compiler + a test run |
| 7 | translated locales (`values-hi` …) | +0.32 | **product decision**, needs a translator |
| 8 | 473 null descriptions triaged | +0.17 | per-site judgement |
| 9 | 138 `SELECT *` | +0.22 | Room verifies columns at compile time |

Nothing above is blocked by knowledge. Every one of them is blocked by "this
sandbox has no Android SDK and the branch is under a push freeze".


## Calibration (added after the score was questioned)

A score is only meaningful next to a reference reading on the same instrument, so
`--root` was added and the scorecard was pointed at Android's own nowinandroid
(`git clone --depth 1`, 241 files, 20,128 lines, 37 modules):

| axis | this app | nowinandroid | gap |
|---|---|---|---|
| Architecture | **0.0** | 9.8 | -9.8 |
| Tests | 2.9 | 8.4 | -5.5 |
| Accessibility + i18n | 5.2 | 8.0 | -2.8 |
| Correctness | 5.6 | 5.6 | 0.0 |
| Performance | 0.0 | 1.1 | -1.1 |
| Data | 0.0 | 9.5 | -9.5 |
| Security | **9.4** | 5.7 | **+3.7** |
| Build + UI engineering | 2.6 | 7.9 | -5.3 |
| **overall** | **3.3** | **7.2** | -3.9 |

Two things this proves:

1. **The instrument is not broken.** The reference implementation lands at 7.2,
   not 9.9, so the anchors reward finished work rather than participation. A
   top-tier Compose app does not reach 10 on these anchors either.
2. **The same tree measured before and after this branch** (f113db2 extracted to
   `/tmp/base`, identical anchors): **2.4 → 3.3**, with Accessibility + i18n
   **0.4 → 5.2**. The earlier "3.4 → 3.8" was quoted on looser anchors; this is
   the apples-to-apples number.

### Why 3.3 and not 7

Three axes are pinned at **exactly 0.0** and they carry 19 of 63 weight points:

- **Architecture 0.0** — all three indicators sit *below* their floor: largest
  file 4,741 (floor 3,000), 27.9% of files over 800 lines (floor 25%), 208
  functions in one ViewModel (floor 150). Nothing scores until at least one
  clears its floor.
- **Data 0.0** — 138 `SELECT *` against a floor of 120.
- **Performance 0.0** — no baseline profile, zero `ReportDrawn`.

The gap decomposes as: Architecture 1.56 of the 3.9, Tests 0.96, Build 0.59,
Accessibility 0.49, Data 0.45, Performance 0.10, offset by Security being 0.29
*better* than the reference.


## footgun-scan triage (skill-mandated: every hit gets an open trap, not a guess)

28 hits across 5 shapes. The skill's rule is that a hit is wrong unless the trap's
own exception applies, so each one was read against its reference page.

| shape | hits | verdict |
|---|---|---|
| `slider-value-range` | 18 | **2 fixed**, 4 dismissed, 12 open |
| `job-relaunched-without-cancel` | 4 | open — needs a reading of each effect's keys |
| `pointer-input-unit` | 3 | open — needs a density/unit check per site |
| `migration-sql-interpolated` | 2 | dismissed — values are compile-time constants |
| `migration-graph-changed` | 1 | open — belongs with the Room schema review |

### Fixed (both were real instances of the trap)

- `FontStudioScreen.kt:63` — the slider asserts `0.85f..1.25f`, the pref was read
  raw, so any stored or imported scale outside that band parked the thumb while
  the label printed the true percentage, and the first touch rewrote it.
- `AppearanceStudioScreen.kt:141` — same shape for `blurIntensity` against
  `0f..1f`. Note the neighbouring `glassIntensity` and `luminaGlowIntensity`
  already clamped on read, so these two were the ones that had been missed.

### Dismissed

- Book reader font size (`BookReaderSheets.kt`, `PreferencesDataStore.kt:407/431`)
  is clamped to `13f..30f` on both load and save, so the slider's range is honest.
- `migration-sql-interpolated`: the interpolated parts are constants in this
  codebase, not user data.

### Open

The remaining 12 slider sites read a draft seeded from persisted appearance
state whose true distribution nobody has written down — the fix is to size the
range from real data, and that is a product question per slider, not a rewrite.
The same is true of the 4 relaunched jobs and 3 pointer-unit sites: each needs
one reading with its consumer in view.
