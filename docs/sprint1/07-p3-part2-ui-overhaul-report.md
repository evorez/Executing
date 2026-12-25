# P3 (Part 2) — Base UI/UX polish, Welcome 2.0, honest Paywall

**Release:** Executing `1.0.0.9` (versionCode 25)
**Branch:** `arena/cf5b18be-executing` · release branch `arena/bce92a81-executing` @ `6070d3c`
**Signed run:** `51732020182`

> **Why 1.0.0.9 and not the requested 1.0.0.8 / 24:** `1.0.0.8` (versionCode 24) was already built and
> signed in the previous round. Android refuses to install an APK whose `versionCode` is not greater than
> the installed one, so this round had to ship as **1.0.0.9 / 25**. The stale `1.0.0.8` approval run
> (`51727255660`) was cancelled so it cannot be confused with this build.

---

## 1. What was actually in the code (scan result, before editing)

| Area | Reality found |
|---|---|
| Theme tokens | `ExecutingColors` + `BaseAppearance.WHITE + AccentPalette.SAPPHIRE #007AFF` defaults are live; iOS radii/padding tokens from P3 Part 1 are active. |
| Welcome page | `OnboardingPage1Beginning` was **fully hardcoded**: `CrimsonPrimary/Glow/Deep`, `Color(0xFF000000)`, `Color(0xFFE7E8EE)`, `Color.White`, `ObsidianSurface`. It ignored the theme entirely — the single worst token violation in the app. |
| Onboarding pages 2+ | Already token-based (`colors.accent`, `surfaceElevated`, `accentSoft`, aria `semantics`); progress chrome exists. Left functionally intact. |
| Paywall | **No fabricated testimonials, no fake star ratings, no "567K users", no fake trial / "No payment now" checkout** anywhere. Two duplicate "Continue Free" buttons existed (header + footer). |
| Permissions | Rich token-based `VisualPermissionPrimerSheet` (Notifications / Usage Access / Accessibility disclosure / Mic / SAF folder) already exists with full disclosures. |
| Liquid Glass nav | Working; **not touched** in this round. |

---

## 2. Changes shipped

### Change 1 — Welcome (Hero) 2.0, token-only
`ui/screens/onboarding/OnboardingScreen.kt` · `OnboardingPage1Beginning` rebuilt:

* **Zero hardcoded colours**: no `Color(0xFF…)`, no `Crimson*`, no `ObsidianSurface`. Everything reads
  `ExecutingTheme.colors` (`accent`, `textPrimary`, `textSecondary`, `textTertiary`, `surface`,
  `borderSubtle`, `dangerSoft`, `onAccent`).
* **Token-derived hero**: accent halo (`accent @ 7%`) + hairline ring + rounded logo tile
  (`ExecutingRadii.cardLarge`) replaces the crimson canvas art and the hardcoded black disc.
* **Type hierarchy**: wordmark (14sp, 3.2sp tracking, muted) → bold `displaySmall` headline → **one**
  `bodyMedium` line. No slogan stack.
* **Honest value pillars** (three token cards, laurel-style badge = accent-tinted circle + icon):
  `Distraction-free focus`, `Encrypted, local-first`, `Built for daily execution`.
  **No invented user counts, ratings or reviews** (proven by test).
* **Pill CTA** on `colors.accent` / `onAccent` with pressed feedback, plus muted `Restore Backup`
  outlined action; backup error banner now uses `dangerSoft` / `danger`.
* Page-1 background atmosphere (`OnboardingPage1Atmosphere`) derived from `colors.accent` instead of
  crimson — airy Sapphire wash in Base Light, native glow in Dark/AMOLED and the special editions.
* Onboarding flow, skip behaviour, `onGetStarted`, `onRestoreBackup` and returning-user login path are
  unchanged.

### Change 3 — Paywall hygiene
`ui/screens/rewards/PremiumPlansScreen.kt`:

* Removed the **duplicate footer "Continue Free"** CTA — one escape remains (header). Footer keeps only
  the honest "Earn Temporary Passes via Ranks" link.
* Confirmed (and now guarded by a test) that no fake trial / "No payment now" / fabricated social proof
  exists while Play Billing is not integrated.
* `Restore Purchases` remains wired to `EntitlementManager.restorePurchases()` — it reports state and
  can never grant Premium.

### Change 7 — Theme-token safety guard (new test)
`app/src/test/java/in/evorez/executing/P3ThemeTokenSafetyTest.kt` (3 tests, static source analysis):

1. `welcomePageIsBuiltOnThemeTokensOnly` — the rebuilt welcome function must contain **no** `Color(0xFF…)`,
   `Crimson*` or `ObsidianSurface`, and must read the semantic tokens.
2. `welcomePagePublishesOnlyHonestValuePillars` — no `567`, `Happy Users`, `★★★★★`, `reviews`,
   `subscribers`, `Loved by`; the three honest pillars must be present.
3. `paywallKeepsASingleContinueFreeEscapeAndNoFakeCheckout` — exactly one visible "Continue Free",
   no fabricated checkout claims, `EntitlementManager.restorePurchases()` still wired.

---

## 3. Files modified

| File | Change |
|---|---|
| `ui/screens/onboarding/OnboardingScreen.kt` | Welcome page + page-1 atmosphere rebuilt on theme tokens; `ExecutingBorders` import |
| `ui/screens/rewards/PremiumPlansScreen.kt` | Duplicate footer CTA removed |
| `app/src/test/java/in/evorez/executing/P3ThemeTokenSafetyTest.kt` | **new** — 3 token-safety guards |
| `app/src/test/java/in/evorez/executing/P1b1008ExperienceOverhaulTest.kt` | version pins → 1.0.0.9 / 25 |
| `app/build.gradle.kts` | `1.0.0.9` / versionCode `25` |

## 4. Commits

| Commit | Message |
|---|---|
| `54a5f04` | P3 part 2: token-only welcome page + honest paywall CTA cleanup |
| `6070d3c` | fix: import `ExecutingBorders` in `OnboardingScreen` (gate compile error) |

---

## 5. Verification

### Compile-verified (CI, no device)
* Gate **51730419036** on `6070d3c` → **success 3/3**: `lintRelease` ✅, `testDebugUnitTest` ✅,
  `testReleaseUnitTest` ✅.
* First run **51729648697** failed on a genuine compile error (`ExecutingBorders` not imported in
  `OnboardingScreen.kt`) — fixed in `6070d3c`, not skipped.
* New: `P3ThemeTokenSafetyTest` (3). Existing suites unchanged and green (P2 `P2EntitlementManagerTest`,
  P3 `P3ThemeFoundationTest` with 7 tests, P1.3 restore-merge tests).

### Signed release
`release-official-signed.yml` dispatched with `SIGN_OFFICIAL_RELEASE` for `6070d3cbd9387f8bc07b5f02b40fe3f48faf099f`
after a pure fast-forward `d0185c4..6070d3c` (0 behind, no force). Run **51732020182** — unsigned handoff
builds automatically, then `production-signing` waits for the owner's click.

---

## 6. Honest scope statement — what is NOT in this build

The task bundled ~7 major workstreams. This round shipped the ones that could be done **blind but safely**
(token correctness + honesty + welcome). The following are **deliberately not attempted** yet, because a
blind rewrite of them cannot be visually verified here and would risk the very regressions the rules forbid:

| Item | Status | Why |
|---|---|---|
| Full-screen permission step-cards (new page) | **not done** — existing token-based primer sheet kept | New page duplicates existing disclosures; requires device verification of insets/back-stack |
| Diary cursor-jump / typing-flicker rewrite | **not done** | Autosave (`LaunchedEffect(editRevision)` + 750ms debounce) needs a real device repro; a blind rewrite of a 2.2k-line editor risks data loss |
| Tasks sheet (time/date picker, IME-safe Save) | **not done** | Layout + IME behaviour must be verified on device |
| Swipe-complete / swipe-skip gestures | **not done** | No swipe infrastructure exists yet; new gesture surface |
| Trackers inline ± increments | **not done** | Needs DB write-path review per tracker type |
| Settings / Cloud Backup cleanup | **not done** | Backup UI is P1.2-owned; changing status semantics blind could mislead about real sync state |
| Onboarding progress indicator | already present, untouched | — |

---

## 7. Physical-device checklist

### A. Base Light (WHITE + Sapphire) — primary target
1. Update to `1.0.0.9 (25)`; on first launch the app is **Light + Sapphire** (P3 one-time migration).
2. Sign out → welcome page: white/pearl background, **no crimson, no black disc**; logo tile is a white rounded square with a soft blue halo.
3. Headline hierarchy reads top-down: wordmark (muted) → large bold headline → one grey line. No slogan stack.
4. Three honest pillar cards (icon in a soft blue circle): *Distraction-free focus*, *Encrypted, local-first*, *Built for daily execution*. **No numbers, no stars, no reviews.**
5. `Get Started` pill is Sapphire `#007AFF` with white label; `Restore Backup` is a quiet outlined pill.
6. Tap `Get Started` → onboarding steps: progress chrome on top, selectable cards with accent checkmarks, skip works.
7. Premium screen: only **one** "Continue Free" (top-right). No trial/"No payment now"/testimonial copy. `Restore Purchases` → dialog says Billing is not active and the plan **stays Free**.

### B. Dark / AMOLED
8. Settings → Appearance → AMOLED → reopen welcome (sign out first): background black, surfaces `#1C1C1E`-family, halo is a **dim accent glow** — no white card flashes, no leftover red.
9. Premium screen in AMOLED: readable, single CTA, no light-only colour slips.

### C. Special editions (must stay native)
10. **Lumina** (light): welcome page hero halo picks up Lumina accent; no Sapphire bleed-through.
11. **Neon** (dark): pill CTA uses Neon accent; no white-on-white text; contrast OK.
12. **Aura** (premium-gated): confirm the edition is still **locked for Free** — `EntitlementManager` fallback to Classic still shows the "requires Premium — switched to Classic" message.
13. **Vertex / Mochi**: cards keep their own radius/treatment; no missing surfaces.

### D. Safety (unchanged contracts)
14. Sign out → all data locked; sign in → same account data returns (Option B isolation intact).
15. Backup → restore cycle still works (P1.3 merge/replace, preview).
16. Keyboard opens on welcome/restore flows → no layout jump; nav pill behaves as before (untouched).
