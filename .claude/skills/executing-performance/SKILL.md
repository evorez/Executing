---
name: executing-performance
description: Measures Executing instead of guessing - cold start, scrolling, recompositions, frame deadlines, memory, APK size and low-end behaviour - while keeping glass effects optional and battery untouched. Requires a real number before and after any optimisation.
---

# Executing — performance

## Load this when

- A screen is reported as slow, janky, flashing, lagging or "heavy".
- A blur/glass effect, gradient, shadow or large list is added or changed.
- Cold start, first-frame, navigation transition or app-size behaviour is questioned.
- A change adds work to the main thread, to composition, or to app startup.

## Non-negotiables

1. **Measure, then change, then measure again.** No optimisation lands without a before/after
   number and the method that produced it. "Feels faster" is not evidence.
2. **Glass stays optional.** Every blur/glass surface must have a working path with the effect off,
   and that path must not simply hide content.
3. **Battery is a feature.** No new periodic wake-ups, no new exact alarms, no polling loop, no
   foreground service without a stated reason; WorkManager constraints carry the policy.
4. Correctness beats speed: never drop a `key`, a `remember`, or an invalidation to win a frame.
5. Never disable a check to make a benchmark look good (see `executing-release-quality`).
6. Low-end first: a change is judged on the slowest device the app supports, not on the newest one.

## Official references — load only what the task needs

| Reference | Read it when |
|---|---|
| https://github.com/android/skills | first stop for a Compose performance question; it holds the platform guidance |
| https://github.com/chrisbanes/skills | recomposition, stability, lazy-layout and effect patterns for Compose |
| https://github.com/android/nowinandroid | how a reference app wires Macrobenchmark and Baseline Profiles |

A single slow screen needs `chrisbanes/skills` only. Adding a measured benchmark module needs
nowinandroid. Nothing here needs the data-safety references.

## Repo anchors

- `scripts/quality_bar.py` — measured debt (raw colours, literals, unkeyed items, `!!`)
- `scripts/scorecard.py --gaps` — eight axes with stated anchors; `--compare` re-reads a reference app
- `ui/theme/ExecutingMotionPolicy.kt` — where motion is allowed to be reduced
- `ui/theme/ColorVibrancyEngine.kt`, glass surfaces — the expensive half of the design system
- `CLAUDE.md` § Quality bar — the ratchet that must not rise

## Evidence required

| Claim | Proof |
|---|---|
| "Cold start improved" | `adb shell am start -W` cold/warm numbers, 5 runs, median, device named |
| "Scrolling is smooth" | frame timings (Perfetto/JankStats) or Macrobenchmark `FrameTimingMetric` before/after |
| "Fewer recompositions" | recomposition count or trace of the same interaction before/after |
| "Smaller APK" | `assembleRelease` AAB/APK size, per-ABI split if relevant |
| "Battery unchanged" | no new wake locks/alarms/services, or a stated battery test |
| "Low-end OK" | the change reasoned against the weakest supported device, ideally measured there |

## Verification

1. Before/after numbers from a named device and a repeatable method, recorded in the PR.
2. `python3 scripts/quality_bar.py` — no metric above baseline; ratchet down when it improves.
3. `python3 scripts/scorecard.py --gaps` — quote the shortfall list, never a bare score.
4. CI stays green (`guard-compile`, `pre-release-gate`); a performance claim never merges by
   disabling a test.

## Known gaps (as of 2026-12-24)

- **No benchmark module**: there is no `:benchmark` / macrobenchmark source set and no
  `baseline-prof.txt`, so startup and jank numbers are ad-hoc `adb` measurements, not regressions.
- **No CI performance gate**: nothing fails a pull request for a slower cold start.
- No stored frame-time baseline, so "before" has to be re-measured every time.
- Glass cost on low-end GPUs is unmeasured; the "optional" path exists but has never been profiled.
