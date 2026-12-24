# P2 — Free & Premium Separation (Entitlement Architecture)

**Release:** Executing `1.0.0.6` (versionCode 22)
**Branch:** `arena/cf5b18be-executing`
**Scope:** remove every path that handed out Premium silently, make one class the only owner of Premium state, gate the Premium surfaces with graceful Free fallbacks, make the paywall + "Restore Purchases" truthful, verify, and ship a signed release.

---

## 1. What was actually wrong (verified by reading the code, not assumed)

| # | Finding | Where | Result |
|---|---------|-------|--------|
| F1 | Two different entitlement truths in one app: the ViewModel resolved with `PRODUCTION_ENFORCED`, the repository (reward/claim path) defaulted to `EntitlementFeatureConfig()` — **all locks off**. | `ExecutingViewModel`, `ExecutingRepository` (2 defaults) | Fixed — one policy (`EntitlementManager.FEATURE_CONFIG`) |
| F2 | A bare `EntitlementState()` is **permissive**: `enforceThemeLocks = false`, `unlockedSpecialEditionsLimit = Int.MAX_VALUE`, `canCustomizeWidgets = true`. That was used as the initial state of the flow, so a cold start and every sign-out briefly rendered Premium surfaces as unlocked. | `ExecutingViewModel` (`stateIn` initial), `WidgetCustomizationPolicy` default args | Fixed — `EntitlementManager.FREE_BASELINE` |
| F3 | Widget customization was free for everyone: `enforceWidgetCustomizationLock = false` in production policy, and the widget policy's entitlement parameter defaulted to the permissive state. | `EntitlementEngine`, `WidgetCustomizationPolicy` | Fixed — lock enforced, entitlement read from the manager |
| F4 | Premium was resolved in a ViewModel, not in an owner — any future screen could resolve differently. | `ExecutingViewModel` | Fixed — `EntitlementManager` is the only resolver |
| F5 | "Restore Purchases" was a static "coming soon" dialog (honest, but it never checked anything). | `PremiumPlansScreen` | Fixed — real state check through the manager, still cannot grant Premium |

**No hardcoded owner/dev premium flag was found.** There is no `isPremium = true` default, no e-mail allowlist, no SharedPreferences cheat, and no fake Billing setup anywhere in `app/src/main`. The only "bypass"-named symbol is `CloudAccountController.bypassUnconfiguredAuthForDev()`, which is **auth-only**, gated by `BuildConfig.DEBUG` (`GoogleAuthConfig.isDevUnconfiguredBypassAllowed()`), grants no entitlement, and cannot exist in a release build. Left in place deliberately (removing it would touch the P1.3-verified Google-only sign-in path) and flagged here for the record.

`isPremium` also exists as *content* metadata (`Entities.kt`, `DiaryModels.kt` papers/fonts/inks/sketch tools, `DiaryTemplateCatalog`). Those are item flags, not user entitlement; they are now only ever evaluated against the state the manager publishes.

---

## 2. The single source of truth — `EntitlementManager`

New file: `app/src/main/java/in/evorez/executing/domain/entitlement/EntitlementManager.kt`

```kotlin
object EntitlementManager {
    val FEATURE_CONFIG: EntitlementFeatureConfig = EntitlementFeatureConfig.PRODUCTION_ENFORCED
    val FREE_BASELINE: EntitlementState            // enforced policy + FREE tier, fully locked
    val state: StateFlow<EntitlementState>         // observable; initial value = FREE_BASELINE
    val currentState: EntitlementState
    val isPremium: Boolean
    val canCustomizeWidgets: Boolean
    fun isEditionAccessible(edition: AppEdition): Boolean
    fun fallbackEditionFor(edition: AppEdition): AppEdition
    fun recompute(rewardRecords, billingSnapshot, authority, nowMillis, localEditionPass): EntitlementState
    fun resetForSession()                          // sign-out / locked workspace -> Free
    fun restorePurchases(): RestorePurchasesOutcome
}
```

Rules encoded:

* **Fresh install = Free.** Initial value is `FREE_BASELINE`, not a permissive default.
* **Sign-out = Free.** `ExecutingApplication` calls `resetForSession()` whenever the workspace is locked down (no session).
* **Only `recompute` can change the tier**, and only from grants that `EntitlementAuthority` actually authorises. `ProductionEntitlementAuthority` authorises nothing, so production is Free for every account — including the owner's — until real Play Billing ships.
* **No ViewModel or screen resolves entitlement.** `ExecutingViewModel.entitlementState` is now literally `EntitlementManager.state`; the view model only *feeds* the manager from rewards + settings + clock.

---

## 3. Feature gating and safe fallbacks

| Surface | Free behaviour | Premium behaviour | Fallback on loss of Premium |
|---|---|---|---|
| **Editions / themes** (Vertex, Neon, Lumina, Mochi, Aura) | Classic only | all six | `startEditionEntitlementReconciliation()` writes `CLASSIC` back to preferences, emits *"…requires Executing Premium — switched to Classic. Your data and preferences are unchanged."*, and repaints widgets. Render-time guards (`OnboardingEngine.isEditionUnlocked`, safe-edition resolution in `ExecutingAppShellRoutes`) keep an unsafe edition off-screen even before the reconciliation lands. |
| **Advanced widget customization** | widgets render fully, **read-only**, default layout; add/replace/edit entry points are unavailable | add, replace, reorder, resizable slots, edit mode | `WidgetCustomizationPolicy.canEnterEditMode()` returns `false`; empty-slot targets and the gallery are suppressed. Nothing crashes, no blank board: the board keeps rendering its stored layout. |
| **Temporary reward passes** | still honoured while valid (via `temporaryUnlockedEditions` / `activeTemporaryEditionPass`) | — | expiry is reconciled by the setting-owner; edition falls back to Classic |
| **Task limits** | not enforced (deliberate: no new paywall on core tracking) | — | — |

`EntitlementManager.fallbackEditionFor()` gives the UI one canonical safe target (Classic, or a still-valid temporary edition).

---

## 4. Premium UI prep

* `PremiumPlanCatalog.resolveMembershipSummary()` already refuses to fabricate billing history: it reports **"Current plan: Free"** / **"Premium: Coming soon"** whenever there is no trusted authority.
* **Restore Purchases** now asks the manager:

| Situation | Dialog says | Tier change |
|---|---|---|
| No billing authority wired (today) | "Google Play Billing is not active in this release, so there is no purchase to restore yet. Your plan stays Free." | none |
| Authority present, no matching grant | "No previous Executing Premium purchase was found for this account. Your plan stays Free." | none |
| Premium already active | "Executing Premium is already active on this account." | none |

There is no code path where a tap on Restore Purchases can raise the tier. Only `recompute` + a trusted authority can.

---

## 5. Files modified

| File | Change |
|---|---|
| `domain/entitlement/EntitlementManager.kt` | **new** — single source of truth, Free baseline, single resolver call, restore-purchase reporting |
| `domain/engine/EntitlementEngine.kt` | `PRODUCTION_ENFORCED.enforceWidgetCustomizationLock = true` + policy documentation |
| `ui/ExecutingViewModel.kt` | stops resolving entitlement; exposes `EntitlementManager.state`; new `startEntitlementResolution()` feeder |
| `data/repository/ExecutingRepository.kt` | both permissive `EntitlementFeatureConfig()` defaults → `EntitlementManager.FEATURE_CONFIG` |
| `ui/components/widgets/WidgetCustomizationPolicy.kt` | entitlement parameter defaults to `EntitlementManager.currentState` (no permissive caller default) |
| `ExecutingApplication.kt` | locked workspace / signed-out → `EntitlementManager.resetForSession()` |
| `ui/screens/rewards/PremiumPlansScreen.kt` | honest, state-driven Restore Purchases |
| `app/build.gradle.kts` | `1.0.0.6` / versionCode `22` |
| `app/src/test/java/in/evorez/executing/P2EntitlementManagerTest.kt` | **new** — 6 tests |
| `app/src/test/java/in/evorez/executing/P1b1008ExperienceOverhaulTest.kt` | version pins updated to `1.0.0.6` / `22` |

## 6. Commits

| Commit | Message |
|---|---|
| `b2fb3ca` | P2: central EntitlementManager as the single Premium source of truth |
| `7d9aa89` | P2 fix: locked-down Free baseline instead of the permissive `EntitlementState()` default |
| `9853738` | P2: update legacy widget-policy tests to the new Premium contract (`Phase12…`, `Phase13…`) |

---

## 7. Verification

### Compile-verified (CI, no device)
* Pre-release gate run **51681919322** on `9853738` — **success 3/3** (`lintRelease` ✅, `testDebugUnitTest` ✅, `testReleaseUnitTest` ✅).
  Two earlier runs failed and were fixed, not skipped: run `51679182252` exposed the permissive `EntitlementState()` cold-start default + a stale `versionCode = 21` pin; run `51680575100` exposed two legacy phase tests that still asserted "widget customization is free for everyone".
* New unit tests (`P2EntitlementManagerTest`):
  1. fresh install is Free and every Premium surface is locked (including the cold-start baseline),
  2. production policy enforces theme + widget locks and no task paywall,
  3. unverified reward rows cannot unlock Premium,
  4. Premium arrives only through `recompute` with a trusted grant, and downgrades cleanly (Classic fallback, widgets read-only),
  5. Restore Purchases reports state and never grants,
  6. sign-out returns to Free.

### Needs a physical device (honest: nothing below was run on hardware)
See §8.

### Signed release
`release-official-signed.yml` dispatched with `SIGN_OFFICIAL_RELEASE` for source commit `98537380037d458f52d5ca6e486ac6cdd39a8371` on branch `arena/bce92a81-executing` (pure fast-forward from `1445194`, no force). Run: **51683971527** — the unsigned handoff build runs automatically, then the `production-signing` job waits for the owner's manual approval (bot token cannot approve).

---

## 8. Physical-device checklist — proving graceful Free-mode fallback

1. **Fresh install** (uninstall first) → sign in → open Appearance Studio: Vertex/Neon/Lumina/Mochi/Aura show as locked; app stays on Classic. No flicker of a premium theme.
2. **Deep link / restored preferences**: restore a backup taken while an edition was premium, or set an edition in an older build, then open the app → it lands on Classic and shows *"…requires Executing Premium — switched to Classic"*. No blank screen, no crash, no data loss.
3. **Widgets on Free**: add widgets to the home screen → all render with content, pull-to-actions work, **no** add/replace/edit affordances; the board is never empty and never shows an empty-slot target.
4. **Widget edit attempt**: long-press the widget → no editor opens (or an upsell path), no crash.
5. **Premium screen**: shows "Current plan: Free" / "Premium: Coming soon"; plan cards display real prices only when Billing is configured.
6. **Restore Purchases** on Free → dialog reports no verified purchase; back out → plan is still **Free** (verify in the Premium status card).
7. **Sign out** → app locks the workspace → open app → Free everywhere (no premium theme, no widget editing). Sign in again → still Free (no remembered Premium).
8. **Owner account check**: install same APK on the owner's device with the owner Google account → Free exactly like any other account (no e-mail-based exemption).
9. **Premium simulation** (only when Billing is later wired): with a real authorised purchase, editions and widget editing unlock; cancel/expire → next launch falls back per steps 2–3 without data loss.
10. **Rotation / process death** on the Premium screen and in widget edit mode → no crash, state stays consistent with the manager.

---

## 9. Honest limits

* **No Play Billing yet.** Every account, including the owner's, is Free. That is the intended state for this release: `ProductionEntitlementAuthority` authorises nothing.
* **Nothing was run on a device**; all behaviour claims above are compile + unit-test verified. §8 is the proof procedure.
* Widget edit entry points are *hidden* rather than showing an inline lock badge, because the widget board has no navigation callback to the Premium screen. Adding a badge/upsell stub is a small follow-up, not a correctness gap.
* `bypassUnconfiguredAuthForDev()` (debug-only auth bypass, no entitlement effect) was intentionally left in place.
