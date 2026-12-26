# P16 — iOS base appearance refinement

**Version:** `1.0.1.9` / `versionCode 35` (previous `1.0.1.8` / `34`)
**Skills applied:** `apple-design`, `emil-design-eng`, `learn-taste` (vendored in `.claude/skills/`)

---

## 1. What "base appearance" means here

The app has two design layers:

* **base appearance** — the shared design system every edition renders through: motion tokens,
  typography scale, semantic colours, control shapes, interaction feedback, chrome metrics;
* **edition identity** — Neon glow, Lumina pure black, Mochi clay, Aura gradients, Vertex terminal.

P16 only touches layer one. No edition visual file, no Liquid Glass Navigation Bar, and no
`ui/screens/{vertex,neon,lumina,mochi,aura}/*` file was modified.

## 2. What was wrong (audit against the skills)

| Tell | Why it reads as Android | Fix |
|---|---|---|
| Ripple on every press | `UIControl` has no ripple; iOS dims the control itself (`isHighlighted`) for the duration of the touch | New `IosPressIndication` (`IndicationNodeFactory`) provided through `LocalIndication`, dimming content to 84 % inside an alpha layer so the dim follows the component's own shape |
| Material corner steps | Sheet/dialog default 28dp corners | `ExecutingIOS.sheetShape()` = 16dp top corners; theme `large` → sheet shape, `extraLarge` → 18dp dialog shape; 30 `ModalBottomSheet` call sites normalised |
| Material alert dialog | Stacked text + filled button in a 28dp box | `ExecutingConfirmDialog` rebuilt as `UIAlertController`: centred title/message, hairline rule, two equal-width actions split by a hairline |
| Material control height | 40dp outlined buttons | `ExecutingIOS.controlHeight` = 50dp capsule for secondary actions, 44dp minimum hit area |
| Loose, uniform tracking | One letter-spacing for every size is always wrong somewhere (Apple's rule) | Size-specific tracking: display −1.3 → −0.8, headlines −0.5 → −0.24, body neutral, `bodySmall` +0.08, labels +0.06 → +0.5 |
| Overshooting springs | Material motion bounces where UIKit settles | Critically damped default spring (damping 1.0, stiffness 420), UIKit entrance/exit curves, 320ms slide |
| Blue-tinted greys | Material outline colours | UIKit system colours: grouped background `#F2F2F7`, `#1C1C1E` / `#2C2C2E` dark surface stack, `#C6C6C8` / `#38383A` separators, pure-black label in light mode |

## 3. Files

**New**
* `ui/theme/IosDesignLanguage.kt` — `ExecutingIOS` metrics/shapes/curves plus `IosPressIndication`
  (press-dim node). One place to change a UIKit constant app-wide.

**Theme**
* `ui/theme/ExecutingTheme.kt` — provides `LocalIndication` (ripple-free) and UIKit shapes to
  `MaterialTheme`.
* `ui/theme/DesignTokens.kt` — motion curves and default spring now delegate to `ExecutingIOS`.
* `ui/theme/AppearancePalette.kt` — Classic/AMOLED light + dark palette moved to UIKit system colours.
* `ui/theme/FontStudioTypefaces.kt` — Apple size-specific tracking table.

**Shared components**
* `ui/components/ExecutingComponents.kt` — iOS alert, 50dp secondary capsule.

**Sheets (shape normalised, 30 call sites, 18 files)**
`DailyQuoteFooter`, `ExecutionFlexCardSheet`, `FeatureDiscoveryCatalog`, `VisualPermissionPrimerSheet`,
`PremiumComponents`, `FocusProtectionSheets`, `FocusSheetsAndDialogs`, `DiaryCoverEditorSheet`,
`DiaryDecorationsComponents`, `DiaryEditorScreen`, `DiaryTypographyStudioSheet`, `BookDetailsScreen`,
`BookReaderSheets`, `KnowledgeCardSheet`, `LibraryHomeScreen`, `RanksAndRewardsScreen`,
`MarkdownExportSheet`, `GuidedProgramsSection`. Call sites that already supply their own `shape`
(20 of 50) were left alone.

**Tests / version**
* `P3ThemeFoundationTest.kt` — colour pins updated to the UIKit values (same guarantees, new values).
* `P1b1008ExperienceOverhaulTest.kt` — version pins `1.0.1.9` / `35`.
* `app/build.gradle.kts` — `versionCode 35`, `versionName "1.0.1.9"`.

## 4. Deliberately preserved

* Liquid Glass Navigation Bar — untouched (standing rule).
* Edition palettes, `ThemeAccentCatalog`, `ColorVibrancyEngine` — untouched.
* Entitlement architecture — untouched; Pro still resolves from `InternalAccessPolicy.FULL_PRO_UNLOCK`.
* Accessibility switches: reduced motion, lite mode and power saver still short-circuit the new curves
  (the tokens keep the existing `snap()` paths); Dynamic Type still routes through
  `fontScaleMultiplier`; 44dp is a floor, the app's 48dp targets stay.
* No layout, spacing or content changes — type metrics (font size, line height) are untouched, only
  tracking moved, so no reflow risk.

## 5. Verification

`lintRelease`, `testDebugUnitTest` and `testReleaseUnitTest` all green in the Pre-Release Gate on
`dc486c3` (gate run 51955016108, after one retry of the pre-existing Robolectric flake
`P21GoogleAuthAndCloudBackupTest.18` — the release-variant run of the same class passed on the first
attempt, so it is test nondeterminism, not a P16 regression).

Build history for this sprint:

| Commit | What |
|---|---|
| `f9433ef` | P16 — iOS base appearance (first attempt; failed `compileReleaseKotlin` on two API details) |
| `dc486c3` | P16.1 — `Modifier.Node` import + `CornerBasedShape` return types; gate green |
