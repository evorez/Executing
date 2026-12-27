# P14 — Internal full-Pro build (owner device testing)

**Version:** `1.0.1.7` (`versionCode = 33`) · **Branch:** `arena/cf5b18be-executing` · **Package:** `in.evorez.executing`

Owner requirement: a signed internal build in which **every Pro feature works on device** without
Play Console products, with the paywall showing a clean "Pro Active" state and **no architecture
ripped out**.

---

## 1. The single switch

`app/src/main/java/in/evorez/executing/domain/entitlement/InternalAccessPolicy.kt` (NEW)

```kotlin
object InternalAccessPolicy {
    /** `true` only while shipping an owner/internal build with everything unlocked. */
    const val FULL_PRO_UNLOCK: Boolean = true
    val isEnabled: Boolean get() = FULL_PRO_UNLOCK
}
```

Flip that one line to `false` to return to normal Free/Premium behaviour. Nothing else changes.

---

## 2. What the switch does (`EntitlementManager`)

| Added | Purpose |
|---|---|
| `PRO_BASELINE` | Full-access `EntitlementState`: `FULL_PREMIUM`, `isLifetime = true`, ads off, no task cap, `unlockedSpecialEditionsLimit = Int.MAX_VALUE`, `canCustomizeWidgets = true`, trusted authority. |
| `baselineState` | `PRO_BASELINE` while the switch is on, `FREE_BASELINE` otherwise. Published at cold start and after every sign-out. |
| `applyInternalUnlock(state)` | Applied to **every** `recompute()` result: keeps the resolver's own output (grants, temporary passes, expiry, `isLifetime`) and raises only the access fields to Pro. Identity function when the switch is off. |

Unchanged on purpose:
- `EntitlementResolver` — still the only place grants/expiry/temporary passes are computed.
- `EntitlementManager` — still the only Free/Pro authority; no screen, preference, backup or DB row can
  grant access.
- Google Play Billing — `BillingEntitlementBridge`, `PlayBillingEntitlementLedger` and the gateway keep
  working exactly as shipped; a purchase in this build is simply redundant.

Result on device: **all six editions** (Classic, Vertex, Neon, Lumina, Mochi, Aura) accessible,
**Distraction Shield**, **custom focus profiles**, **Quick Settings focus tile**, **pro app icons**,
**multi-timetables**, **advanced widget customization** and **deep insights** all resolve as unlocked —
because they all read the same manager (via `FocusPremiumPolicy` / `WidgetCustomizationPolicy` /
`EntitlementState.isEditionAccessible`).

### Widgets need one more thing (fixed)
"Advanced widgets" also needs the in-app toggle, which defaults to **off**
(`AppSettings.widgetCustomizationEnabled = false`). Added
`PreferencesRepository.applyInternalFullAccessMigrationOnce()` (called once from
`ExecutingApplication.onCreate`): sets `widgetCustomizationEnabled = true`, no-op when the switch is off
or already enabled. The widget **policy** itself was not weakened.

---

## 3. Paywall (Change 2 — safe, honest, interactive)

`PremiumPlansScreen` with `InternalAccessPolicy.FULL_PRO_UNLOCK == true`:
- status chip in the header shows **`Pro Active`**;
- a card at the top of the list: **`EXECUTING PRO ACTIVE` — "Internal build — everything unlocked"**,
  listing the unlocked features;
- the bottom CTA reads **`Executing Pro Active`** and tapping it shows "Executing Pro is already active
  on this internal build — every feature is unlocked and no purchase is needed." (no Play sheet, no
  charge, no crash);
- Restore Purchases reports `AlreadyPremium` from the manager ("Executing Premium is already active…");
- the membership status card resolves to the active state instead of the Free/upsell copy.

Everything from P13.1 stays in force: the paywall still never casts the Compose context, never
force-unwraps `ProductDetails`, and wraps the whole purchase path in `runCatching`.

---

## 4. Tests updated for the internal baseline (all still meaningful)

| File | Change |
|---|---|
| `P2EntitlementManagerTest` | Rewritten around the policy: baseline tests derive from `EntitlementManager.baselineState`; the **Free-tier rules are now proven on `EntitlementResolver`** (which the switch never touches); internal-only tests (`internalBuildUnlocksEveryProSurface`) are skipped with `Assume.assumeTrue` in a normal build; `PRO_BASELINE` shape asserted explicitly. |
| `P13PlayBillingEntitlementTest` | "No purchase → Free" assertions became "no purchase → this build's baseline **and** zero verified billing evidence" (`BillingPurchaseLedger.hasVerifiedEvidence == false`, empty `activeBillingGrants`), so the billing rules stay pinned; the sign-out test now asserts evidence is dropped. |
| `Phase12PerformanceAndCustomizationPolicyTest` | Free-lock assertions pass an explicit Free `EntitlementState` instead of relying on the live manager. |
| `Phase13P1bUiUxRefinementTest` | Same explicit-Free-state treatment for the widget lock. |
| `P1b1008ExperienceOverhaulTest` | Version pins → `1.0.1.7` / `33`. |

Also fixed while here: `applyInternalUnlock` no longer forces `isLifetime = true`, so a monthly
subscriber is never relabelled "Lifetime" — the resolver's truth is preserved.

---

## 5. Files modified

```
NEW  app/src/main/java/in/evorez/executing/domain/entitlement/InternalAccessPolicy.kt
     app/src/main/java/in/evorez/executing/domain/entitlement/EntitlementManager.kt      (PRO_BASELINE, baselineState, applyInternalUnlock, reset)
     app/src/main/java/in/evorez/executing/data/preferences/PreferencesDataStore.kt       (widget toggle one-shot for internal build)
     app/src/main/java/in/evorez/executing/ExecutingApplication.kt                        (runs the one-shot)
     app/src/main/java/in/evorez/executing/ui/screens/rewards/PremiumPlansScreen.kt       (Pro Active state, banner, CTA, dialog)
     app/build.gradle.kts                                                                 (1.0.1.7 / 33)
     app/src/test/java/in/evorez/executing/P2EntitlementManagerTest.kt
     app/src/test/java/in/evorez/executing/P13PlayBillingEntitlementTest.kt
     app/src/test/java/in/evorez/executing/Phase12PerformanceAndCustomizationPolicyTest.kt
     app/src/test/java/in/evorez/executing/Phase13P1bUiUxRefinementTest.kt
     app/src/test/java/in/evorez/executing/P1b1008ExperienceOverhaulTest.kt
```

Untouched: Room schema/migrations, Backup/Restore, Cloud Backup, account isolation, Google Sign-In,
Liquid Glass Navigation Bar, widget rendering internals, P13.1 crash guards, ambient sounds (still absent).

---

## 6. Quality gate & delivery

- Pre-Release Gate: [#51898991482](https://github.com/evorez/Executing/actions/runs/51898991482) —
  **success 3/3** (`lintRelease`, `testDebugUnitTest`, `testReleaseUnitTest`) on `9c8c919`.
  (One earlier attempt failed on the known `debugUnitTestRuntimeClasspath` dependency-resolution flake;
  `gh run rerun --failed` fixed it — no code change.)
- Signed build: [#51901905009](https://github.com/evorez/Executing/actions/runs/51901905009) —
  `release-official-signed.yml`, `source_commit=4112636`, `SIGN_OFFICIAL_RELEASE`. The
  `production-signing` job waits for **manual approval** → Actions → run → *Review deployments*.
- Tag: `p14-v1.0.1.7`.
- Parity: `arena/bce92a81-executing` = `arena/cf5b18be-executing` (fast-forward, 0 behind, no force).

## 7. Device checklist

1. Launch → open any edition (Vertex/Neon/Lumina/Mochi/Aura) → selectable, no lock.
2. Focus → Distraction Shield, custom profile, Quick Settings tile all available.
3. Widgets → long-press widget / in-app widget board → edit mode opens (toggle auto-enabled).
4. Stats/Insights → premium sections visible.
5. Premium screen → "Pro Active" chip + internal banner + CTA reads "Executing Pro Active" (no charge).
6. Sign out / back in → still Pro (internal baseline), data isolation unchanged.
