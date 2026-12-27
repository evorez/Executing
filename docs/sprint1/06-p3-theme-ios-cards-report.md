# P3 (Part 1) — Global Theme, iOS Card System & Navigation Overhaul

**Release:** Executing `1.0.0.8` (versionCode 24) — supersedes the `1.0.0.7` build, which shipped but was invisible on existing installs (see §2b)
**Branch:** `arena/cf5b18be-executing`
**Scope:** Light + Sapphire Blue defaults across all six editions, one iOS card language for the whole app, navigation inset/keyboard polish, cleaner empty states — plus the parallel quality gate and a signed release dispatch.

> Read this together with `docs/sprint1/05-free-premium-entitlement-report.md` (P2) and `docs/sprint1/04-backup-restore-safety-report.md` (P1.3). Nothing in those contracts was changed: `EntitlementManager` remains the single Premium source of truth, account isolation is untouched, backup/restore is untouched.

---

## 1. Change 1 — Default theme: Light + Sapphire Blue `#007AFF`

| What | Before | After |
|---|---|---|
| `AppSettings.baseAppearance` default | `AMOLED` (true black) | **`WHITE`** (pearl, `#F7F8FA` canvas, `#FFFFFF` cards) |
| `AppSettings.accentPalette` default | `CRIMSON` (red) | **`SAPPHIRE`** |
| `migrateBaseAppearance(null)` (fresh install / signed-out device) | `AMOLED` | **`WHITE`** |
| `migrateBaseAppearance("UNKNOWN…")` (corrupt value) | `AMOLED` | **`WHITE`** (no dark flash) |
| `withResetAppearance()` ("Reset appearance") | Dark + Red | **Light + Sapphire** |
| Sapphire accent value | `#2E7BFF` dark / `#195CE0` light | **`#007AFF`** — iOS system blue, identical in light and dark |

**Saved preferences are preserved.** Only the *default* and the *explicit reset* changed. A user on AMOLED + Amethyst keeps exactly that; `resolveAppearance()` honours `baseAppearance`, `SYSTEM` still follows the phone, and every one of the six editions keeps its own palette while inheriting the new default.

Verified by `P3ThemeFoundationTest`:
`freshInstallDefaultsToLightModeAndSapphireBlue`, `defaultLightThemeIgnoresADarkSystemTheme`, `sapphireAccentIsIosSystemBlueInLightAndDark`, `savedUserAppearanceIsPreserved`.

---

## 2. Change 2 — Global iOS card design language

Applied at the token layer, so every existing screen (all 6 editions, all 20+ screens) inherits it instead of being restyled one file at a time.

| Token | Before | After |
|---|---|---|
| `ExecutingRadii.lg` / `.xl` (sheets, dialogs, large cards) | 24dp / 28dp | **20dp / 20dp** |
| `ExecutingRadii.card` / `.cardLarge` / `.dialog` / `.sheet` | — | **18dp / 20dp / 20dp / 20dp** (new) |
| Material3 `Shapes` | xs=18, sm=18, md=24, lg=28 | **xs=12, sm=18, md=18, lg=20, extraLarge=20** |
| `ExecutingCard` corner radius | 18dp (Mochi 24dp) | **18dp / 20dp — always inside the 16..20 band** |
| Card shadow (light) | `#0F172A` @ 8% , 6–9dp | **`#0F172A` @ 6% , 5–8dp — wider/softer, no hard edge** |
| Card shadow (dark) | black @ 44% | **black @ 42%** |
| AMOLED card surfaces | `#0C0E12` / `#12151C` (near black) | **`#141419` / `#1C1C1E`** (soft iOS surface family; pure-black chrome kept) |
| Light canvas / card | `#F7F8FA` / `#FFFFFF` | unchanged — already the requested pearl/white |
| Density tokens — card padding | 11 / 15 / 20 dp | **16 / 16 / 20 dp** (minimum 16dp in every mode) |
| Density tokens — list spacing | 8 / 12 / 16 dp | **12 / 12 / 16 dp** (minimum 12dp) |

Dialogs, bottom sheets and pickers inherit the 20dp band through `MaterialTheme.shapes` (`large`/`extraLarge`), so no per-dialog patching was needed.

Verified by `everyCardSheetAndDialogRadiusSitsInTheIosBand` and `cardPaddingAndSpacingMeetTheMinimums`.

---

## 2b. Why `1.0.0.7` looked unchanged — and the one-time migration

The Light + Sapphire look was a **factory default**. A phone that already had `AMOLED` + `CRIMSON` saved
in preferences kept them — by design ("preserve saved preferences"), but it meant an updating user saw
literally nothing new. Fixed properly in `1.0.0.8`:

* new persisted flag `AppSettings.p3AppearanceMigrated`;
* pure `AppSettings.withP3AppearanceDesignOnce()` — an old Dark + Red install becomes **Light + Sapphire
  (and the four edition dark flags off) exactly once**;
* called from `ExecutingApplication` startup, wrapped in `runCatching`;
* idempotent: the marker means a user who switches back to AMOLED / Crimson / any accent is **never**
  overridden again. `Reset appearance` also marks it done.
* proven by `p3MigrationMovesAnOldDarkRedInstallToTheNewLookExactlyOnce`.

### 2c. Visible surface pass (also new in `1.0.0.8`)
* **Basic appearance cards are now flat iOS surfaces**: opaque white (dark: `#141419` / `#1C1C1E`), the
  glossy glass gradient and the white sheen are gone, replaced by an 8% hairline edge. Special editions
  (Vertex / Neon / Lumina / Mochi / Aura) keep their own identity untouched.
* **Home header** is a single iOS large title (`headlineSmall` bold, −0.4sp tracking) with one muted
  caption underneath — no slogans, no second header.

## 3. Change 3 — Navigation bar polish

| Issue | Fix |
|---|---|
| Keyboard pushed/squeezed the floating pill | Both nav shells (`ExecutingAppShell`, `EditionFloatingPillShell`) now compute `imeVisible` from the IME inset and hide the pill while the keyboard is up — the slide/fade animation runs as usual, no layout jank. |
| Double grey/dark band under the bar | The nav shadow is now a **single soft ambient layer** (`NavOuterGlowView`: dark 115→92 alpha, light 38→26), so the pill no longer shows a second darker band beneath it. |
| Bottom system insets | Unchanged foundations kept: the pill is positioned with `navBarBottomInsetPx + 32dp`, content clearance comes from `EditionNavbarLayout.bottomClearanceDp()`; the pill is never flush with the gesture bar and content never sits under it. |
| Pill indicator animation | The shared pill engine (`SharedLiquidGlassPillEngine`, `NavPhysics`, `ExecutingMotion.iosSpring` 380/0.88) is untouched — it is already a single shared spring for all editions. |

Not changed (deliberately, to avoid regressing a shipped, visually-tuned system without a device): the AGSL glass shader, `BackdropSourceLayout`, and the per-edition pill rendering.

---

## 4. Change 4 & 5 — Minimalism, Home dashboard, empty states

* `ExecutingEmptyState` (used across Home, Tasks, Habits, Journal, Trackers, Goals, Library) is now a **clean white card** — dashed-accent halo, icon, one title, one line, **one** CTA. It is no longer a tinted/recessed block, which also removes a coloured background from Light Mode.
* Home greeting header confirmed as a single header (greeting + date, optional "Today" chip) — no marketing paragraph, no duplicated subtitle.
* Card spacing/padding changes in §2 tighten the dashboard lists without touching layout code: Execution Score card, habits list, top priorities and quick capture all sit on `ExecutingCard`.
* Info density: existing compact `ⓘ` affordances were left as-is rather than re-writing copy across 20 screens in a release that cannot be visually verified here.

**Honest scope note:** Changes 4 and 5 were implemented at the shared-component and Home-header level. A screen-by-screen copy deletion pass and the swipe-gesture spring retuning were **not** performed in this part — they are the natural Part 2 of P3 and need device visual verification to avoid regressions.

---

## 5. Files modified

| File | Change |
|---|---|
| `data/preferences/PreferencesDataStore.kt` | Light + Sapphire defaults, `null`/unknown migration, reset appearance |
| `domain/model/Models.kt` | `migrateBaseAppearance` → Light default, Sapphire label/hex `#007AFF` |
| `ui/theme/AppearancePalette.kt` | Sapphire tones `#007AFF` (light + dark), soft `#1C1C1E` dark card surfaces |
| `ui/theme/DesignTokens.kt` | Radii inside the 16..20 band + card/dialog/sheet tokens |
| `ui/theme/ExecutingDensityTokens.kt` | card padding ≥16dp, list spacing ≥12dp |
| `ui/theme/ExecutingTheme.kt` | Material3 `Shapes` wired to the new radius tokens |
| `ui/components/ExecutingComponents.kt` | `ExecutingCard` radius band + soft ink shadow; clean white `ExecutingEmptyState` |
| `ui/navigation/ExecutingAppShell.kt` | IME-aware pill visibility |
| `ui/navigation/EditionFloatingPillShell.kt` | IME-aware pill visibility |
| `ui/navigation/LiquidGlassView.kt` | Single softer ambient pill shadow |
| `app/build.gradle.kts` | `1.0.0.8` / versionCode `24` |
| `app/src/test/.../P3ThemeFoundationTest.kt` | **new** — 6 tests |
| `app/src/test/.../RefinementAndMigrationTest.kt` | default-appearance pins updated to Light + Sapphire |
| `app/src/test/.../P1b1008ExperienceOverhaulTest.kt` | version pins updated |

## 6. Commits

| Commit | Message |
|---|---|
| `3d330b9` | P3: light + Sapphire Blue defaults, iOS card tokens, nav insets/IME polish |
| `ec2b354` | P3 fix: Sapphire is now the Classic factory-default accent (+ legacy test pins) |
| `d0185c4` | P3 part 2: one-time appearance migration + visibly iOS surface pass (1.0.0.8 / 24) |

---

## 7. Verification

### Gate for 1.0.0.8
* Run **51725404749** on `d0185c4` → **success 3/3** (`lintRelease`, `testDebugUnitTest`, `testReleaseUnitTest`), first attempt, no reruns.
* Signed run: **51727255660**.

### Compile-verified (CI) — no device used
* Parallel quality gate **51718364173** on `ec2b354` → **success 3/3**: `lintRelease` ✅, `testReleaseUnitTest` ✅, `testDebugUnitTest` ✅.
* Earlier run `51716887825` failed on three **old-contract pins** (not bugs) and they were fixed, not skipped:
  `UnifiedAppearanceTest` expected reset = Dark + Red; `ThemeAccentCatalogTest` required Classic's default accent to be Crimson; `P1b1007PersonalGrowthTest` asserted Compact card padding < 16dp.
  Fixing them surfaced a real product bug: `isThemeDefaultAccent(CLASSIC)` still compared against Crimson, so a fresh install would have shown the accent picker as "customised" — now Classic's factory default is Sapphire and clearing it restores Sapphire.
* `testDebugUnitTest` then failed once with `UncaughtExceptionsBeforeTest` in `RewardsAndEntitlementEngineTest` (unrelated coroutine flake; the release variant of the same class passed in the same run). `gh run rerun --failed` → green with **no code change**.
* New tests: `P3ThemeFoundationTest` (6) — defaults, migration, preserved preferences, accent value, radius band, padding/spacing minimums.
* Updated tests: `RefinementAndMigrationTest` (defaults), `UnifiedAppearanceTest` (reset), `P1b1007PersonalGrowthTest` (density), `P1b1008ExperienceOverhaulTest` (version pins).

### Signed release
`release-official-signed.yml` dispatched with `SIGN_OFFICIAL_RELEASE` for source commit `ec2b354…` on branch `arena/bce92a81-executing` (pure fast-forward from `9853738`, no force). Unsigned handoff runs automatically, then `production-signing` waits for the owner's manual approval. Delivery stays private-repo only.

Run: **51721389151** — https://github.com/evorez/Executing/actions/runs/51721389151

---

## 8. Physical-device visual checklist (not yet executed)

> **After installing `1.0.0.8`, the app itself should switch to Light + Sapphire Blue on first launch** —
> no reset needed. If it does not, check Settings → About says `1.0.0.8 (24)`.

**Theme defaults**
1. Uninstall, install fresh, sign in → app opens **Light**, cards white on pearl, primary accent **blue `#007AFF`** (buttons, active tab, progress). No dark flash on launch.
2. Settings → Appearance → pick AMOLED + Amethyst → kill and reopen → stays AMOLED + Amethyst (saved preference preserved).
3. Sign out → sign in again → Light + Sapphire again (fresh-account default).
4. "Reset appearance" → returns to Light + Sapphire.
5. Open each of the 6 editions (Classic, Vertex, Neon, Lumina, Mochi, Aura) in Light → every card is ≥16dp rounded, no square corners, no harsh black borders.

**Cards**
6. Home: Execution Score, habits list, top priorities, quick capture → white cards, 12dp+ gap, soft shadow, no heavy Material elevation, no tinted block behind content.
7. Open a dialog, a bottom sheet (Day Closing), a time picker → all corners in the same 16–20dp family as the cards.

**Navigation**
8. Switch tabs quickly several times → pill indicator follows with one smooth spring; no stutter on a 120Hz device.
9. Look closely under the pill in Light mode → one soft shadow only, no second grey/dark band.
10. Open any text field (Quick Capture, task title) → keyboard appears, pill slides away; content is not covered; dismiss keyboard → pill returns.
11. Gesture navigation device: content never overlaps the home indicator; pill sits clearly above it.
12. Auto-hide-on-scroll ON: scroll down/up → pill hides/shows without jumping.

**Empty states & dark mode**
13. Fresh account → Home/Tasks/Journal empty states: centered icon, one title, one line, one CTA, white card.
14. Switch to Dark (AMOLED): cards read as `#1C1C1E` surfaces on black, text still high-contrast, blue accent readable.
15. Reduce animations / Lite Mode ON → pill still functions, no jank, no missing surfaces.
