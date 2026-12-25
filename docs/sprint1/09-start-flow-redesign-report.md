# P11 — Start-flow redesign (BePresent / TAKE premium language)

Version **1.0.1.1 (versionCode 27)** · branch `arena/cf5b18be-executing`

> Note on the requested version `1.0.0.8 / 24`: that is **older** than the already shipped
> `1.0.1.0 / 26`, and Play/`versionCode` must strictly increase, so this build carries
> `1.0.1.1 / 27`. Same visual work, monotonic version.

## What was actually broken

The previous round restyled `OnboardingPage1Beginning`, which is **dead code** — the live flow is
rendered by `OnboardingScreen.kt`'s `when (page)` and points at

| page | composable |
|------|------------|
| 0 | `OnboardingScreen1WelcomeV2` |
| 1 | `OnboardingScreen2DemoV2` |
| 2 | `OnboardingScreen3PersonalizationV2` |
| 3 | `OnboardingScreen4StyleV2` |
| 4 | `OnboardingPage4FirstMission` |
| 5 | `OnboardingScreen6ReadyV2` |

So the user saw no change. This round rewrites the **reachable** pages 1–3 from scratch, plus the
permission primer sheet and the paywall hero.

## 1. Landing / auth (`OnboardingScreen1WelcomeV2`, rewritten)

- `AiryBackdrop`: token-derived sapphire-at-top → background wash (accent, alpha scaled per mode),
  so Base Light is airy, Dark/AMOLED stay dark, all six editions keep their palette.
- 96dp floating glass circle with the `E✓` mark, accent ambient/spot shadow.
- Headline `Execute Daily.\nZero Distractions.` ExtraBold 36sp, centered;
  subtitle `The offline-first habit tracker and deep focus engine.`
- Three laurel-flanked value pills, drawn with `LaurelWreath` (Canvas, no assets):
  `100% Encrypted & Local-First`, `Zero Trackers · Zero Ads`, `Works Fully Offline`.
  No fabricated user counts, no invented star ratings.
- 56dp pill CTA (`PremiumPillButton`) with soft accent shadow and the four-colour `GoogleGMark`,
  label `Continue with Google`; subtext `Private Google Drive backup · Zero trackers`;
  `Restore from backup` TextButton keeps the existing SAF restore path and error dismissal.

## 2. Feature spotlight (`OnboardingScreen2DemoV2`, rewritten)

- Headline `Block Distractions.\nProtect Your Streaks.`
- `PhoneMockupCard`: pure Compose phone frame (26dp radius, 8dp border stroke, Dynamic Island),
  an in-frame focus-shield card (`Instagram Blocked`, `0/5 Opens Today`), a `Open App` /
  `Stay Focused` button pair, and a floating snoozing `z z` badge overlapping the frame top.
- Single full-width pill `Continue`. No interactive demo state to break; nothing is claimed that
  the app cannot do.

## 3. Questionnaire (`OnboardingScreen3PersonalizationV2`, rewritten)

- The 2×3 `PersonaGoalGridRow` grid is gone.
- 4dp animated `StepProgressTrack` (step 1 of 3), headline `What do you want to build?`.
- Full-width 72dp `PremiumSelectionCard`s at 20dp radius: accent-soft icon bubble, bold title,
  one-line subtitle derived from the goal's real `packId`/`priorityId`, animated circular check.
  Selected = 2dp `accent` border + soft accent tint (accent = `#007AFF` on Base Light).
- `More focus packs` expansion, `Skip for now` (`onSkipRecommendations`) and `Continue`
  preserved with the exact existing callbacks, including `viewModel?.updateSettings { … }`
  persona persistence.

## 4. Permissions (`VisualPermissionPrimerSheet`, rewritten body)

- Keeps all five `VisualPermissionKind` specs **verbatim**, including the Accessibility prominent
  disclosure wording required for Play review — nothing was softened.
- New layout: `PRIVATE BY DESIGN` eyebrow with lock, ExtraBold headline, supporting subtitle,
  a **connected two-pin timeline** (numbered accent pins + 2dp connector): pin 1 is the concrete
  grant and its first guarantee, pin 2 is "Stays on your device" (no upload, no analytics).
- Recessed preview card, accent check bullets, 56dp accent pill primary and a muted `TextButton`
  decline ("Skip" / "Not Now" / "Use Reminder Mode Instead") that skips gracefully.

## 5. Paywall (`PremiumPlansScreen`, hero + free tier)

- Headline is now `Choose your` **`experience`** with `experience` in `accent`.
- New `PremiumSelectionSurface` card at the top of the list renders the **real free tier** —
  `FREE BASELINE`, `Core tracking & encrypted backup`, trailing label `Included` — driven by
  `entitlementState.effectiveTier == AccessTier.FREE`, not by a hardcoded claim.
- The four real price tiers, comparison, edition previews, FAQ, restore and the
  "Play Billing pending" disclosure are untouched: `EntitlementManager` remains the single source
  of truth and no purchase flow was invented.
- **No testimonial carousel.** The requested quotes/names would have been fabricated social proof,
  which is off limits for this app, and there is no real reviewer data in the build. The honest
  proof is the existing "What's included in Premium" list. If real reviews exist later they can be
  added from a real source.

## Guarantees kept

- Liquid Glass navigation bar untouched.
- Google Sign-In, Option B account isolation, Auto Backup / Safe Restore untouched.
- Every colour comes from `ExecutingTheme.colors` / `ExecutingRadii` / `ExecutingBorders`; the only
  literal colours added are the Google brand mark's four colours (fixed by brand, not by theme).
- Six editions + Dark + AMOLED: no light-only literals, no white flash (backdrop is a gradient from
  the theme background).
- Redesign is on the live render path, so it appears on an existing install too (no migration needed,
  onboarding pages are re-rendered from the same state machine).

## Verification

- `compileDebugKotlin` / `compileReleaseKotlin` fixed once after the first gate
  (`ExperimentalLayoutApi` opt-in for the page 4 `FlowRow`, which the page 3 rewrite had dropped).
- Pre-release gate (lintRelease, testDebugUnitTest, testReleaseUnitTest) run on the final commit —
  see the run link posted in chat.
- Version pin updated in `P1b1008ExperienceOverhaulTest` (`versionCode = 27`, `versionName = "1.0.1.1"`).

## What is *not* verified

Nothing was run on a device or emulator from this sandbox. All statements above are compile- and
unit-test-level evidence plus source reading. On-device checklist:

1. Fresh install → page 1 shows the glass circle, laurel pills, Google pill; `Restore from backup`
   still opens the picker and errors still dismiss.
2. Signed-in Google account: no regression in sign-in (this build keeps the 1.0.1.0 crash fix).
3. Page 3: select/deselect several goals, `More focus packs`, `Skip for now` → page 4 unchanged.
4. Trigger a permission primer (notifications, usage access, accessibility) from the action that
   needs it → timeline renders, decline skips without blocking the habit.
5. Paywall from Settings: `Choose your experience` header, `FREE BASELINE` card reads `Included`,
   tier cards still selectable, restore still reports honestly.
6. Switch Base Light → Dark → AMOLED and one non-Classic edition: no white flash, borders legible.
