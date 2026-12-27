# P13.1 — Paywall "Pay" tap crash: root cause + defensive fix

**Version:** `1.0.1.6` (`versionCode = 32`) · **Branch:** `arena/cf5b18be-executing`
**Installed build that crashed:** `1.0.1.5` (`31`) — P13, minified release, signed.

> **Sandbox limitation, honestly stated:** `filesDir/last_crash.txt` lives on the user's device
> (app-private storage), so it cannot be read from the build sandbox. To make it readable anyway,
> this release adds **Settings → About → Diagnostics**, which shows `last_crash.txt` and
> `billing_diagnostics.txt` and has a **Copy** button — paste that text and we get the exact stack.

---

## 1. Scanned before changing anything

| File | Finding |
|---|---|
| `data/billing/RealPlayBillingGateway.kt` | Only `launchBillingFlow`'s inner Play call was **not** guarded; `startConnection` / callbacks could surface `Throwable` on Play's own threads; no `BillingClient.isReady` gate; a missing `ProductDetails` returned early but the class itself could fail on load. |
| `domain/billing/BillingEntitlementBridge.kt` | Correct: bridge is the single writer, never sets a tier, `onPurchases`/`recomputeNow` are total functions. No crash source. |
| `ui/screens/rewards/PremiumPlansScreen.kt` | Purchase click called the gateway directly with no `runCatching`; context resolved via a local helper; a Play-side exception would escape into Compose's click lambda (process death). |
| `ExecutingApplication.kt` | `val billingGateway: BillingGateway by lazy { RealPlayBillingGateway(this) }` — **`by lazy` caches a failed initialisation and rethrows it forever**, so one bad Play Billing init crashed every later access (i.e. opening/using the paywall). |
| `app/proguard-rules.pro` | No keep rules for `com.android.billingclient.**` in an **R8-minified** release build — the classic source of `NoClassDefFoundError` / `NoSuchMethodError` on the purchase sheet. |
| Existing helpers | The safe resolver already exists as `platform.security.findHostActivity()` (tailrec, `is Activity` → return, `is ContextWrapper` → recurse, else `null`) — reused instead of adding a duplicate. |

---

## 2. Root causes fixed (all three you listed, plus two we found)

### 2.1 Null `ProductDetails` (sideloaded APK, no Play Console products)
`products.value[productId]` is **null** until Play realises the product exists. There is now no
force-unwrap anywhere in the billing path (`P13PaywallPurchaseCrashSafetyTest` asserts the paywall and
the gateway contain no `!!`). A missing product returns:

```
BillingLaunchResult.failure(-2, "This plan is not available in Google Play yet. Prices shown are a
preview — the purchase sheet opens as soon as the product is published.")
```

…and the catalogue is re-queried quietly. The dialog never blocks, never charges, never crashes.

### 2.2 `LocalContext.current as Activity` → `ClassCastException`
The paywall never casts the context. It uses the canonical resolver:

```kotlin
val hostActivity = remember(context) { runCatching { context.findHostActivity() }.getOrNull() }
```

`null` → "Google Play needs the app window to be open…" dialog instead of a crash.

### 2.3 `launchBillingFlow` while not ready → `IllegalStateException`
The gateway now opens the sheet **only** when all of these hold:

```kotlin
client != null && client.isReady && connectionState == CONNECTED
      && !activity.isFinishing && !activity.isDestroyed
```

Otherwise it returns a friendly failure ("Google Play is still connecting. Tap Pay again in a
moment.") and starts a reconnect.

### 2.4 Every Play callback is now wrapped
`PurchasesUpdatedListener`, `BillingClientStateListener.onBillingSetupFinished`,
`onBillingServiceDisconnected`, the two `queryPurchasesAsync` callbacks, the product-details callback
and the acknowledge callback all run inside `runCatching` — an exception on Play's binder thread used
to kill the process, now it becomes a `lastError` line.

### 2.5 `by lazy` poisoning in `ExecutingApplication`
```kotlin
val billingGateway: BillingGateway
    get() = billingGatewayRef ?: synchronized(this) {
        billingGatewayRef ?: runCatching { RealPlayBillingGateway(this) }
            .getOrElse { FakeBillingGateway(initiallyConnected = false) }
            .also { billingGatewayRef = it }
    }
```
A failed gateway initialisation can no longer be rethrown into the paywall; the screen still renders
with fallback prices and an honest "Play unavailable" note.

### 2.6 R8 (release-only) keep rules
```
-keep class com.android.billingclient.** { *; }
-keep interface com.android.billingclient.** { *; }
-dontwarn com.android.billingclient.**
-keep class in.evorez.executing.domain.billing.** { *; }
-keep class in.evorez.executing.data.billing.** { *; }
```
Debug-signed builds often "work" while the minified release dies on the purchase sheet — exactly the
symptom reported.

---

## 3. Visible behaviour changes

- **Pay tap can never crash**: any `Throwable` (NPE, `IllegalArgumentException`,
  `IllegalStateException`, `LinkageError`, Play error) becomes an `AlertDialog` with the reason.
- **Play's own words under the button**: `Play: <message>` caption when Play reports a problem
  (products not published, service unavailable, disconnected).
- **Diagnostics**: failures are appended to `filesDir/billing_diagnostics.txt` (capped at 128 KB) and
  surfaced in **Settings → About → Diagnostics** with a **Copy** button, together with
  `last_crash.txt`.

---

## 4. Files touched (P13.1)

```
app/src/main/java/in/evorez/executing/data/billing/RealPlayBillingGateway.kt   (rewritten defensively)
app/src/main/java/in/evorez/executing/ui/screens/rewards/PremiumPlansScreen.kt (guarded click, safe activity, Play note)
app/src/main/java/in/evorez/executing/ExecutingApplication.kt                 (non-poisoning gateway accessor)
app/src/main/java/in/evorez/executing/ui/screens/settings/SecondarySettingsScreens.kt (About → Diagnostics)
app/proguard-rules.pro                                                        (Play Billing + billing keeps)
app/build.gradle.kts                                                          (1.0.1.6 / 32)
app/src/test/java/in/evorez/executing/P13PaywallPurchaseCrashSafetyTest.kt    NEW (6 guards)
app/src/test/java/in/evorez/executing/P1b1008ExperienceOverhaulTest.kt        (version pins)
```

Nothing else touched: Room, Backup/Restore, Cloud Backup, account isolation, Liquid Glass Navigation
Bar, widget rendering, ambient sounds (still eliminated).

---

## 5. Gate & delivery

- Pre-Release Gate: [#51833151423](https://github.com/evorez/Executing/actions/runs/51833151423) —
  **success 3/3** (`lintRelease`, `testDebugUnitTest`, `testReleaseUnitTest`) on `70a0cfc`.
  (Two earlier attempts failed on unrelated, pre-existing Robolectric-heavy tests —
  `Phase8SecurityRegressionTest`, then `P21GoogleAuthAndCloudBackupTest`, then
  `P1b1004cFocusProtectionTest`/`P1b1003aBehaviorAndInvariantsTest`; each rerun failed a different
  class while the release variant stayed green, i.e. CI flakiness, not this change.)
- Signed build: [#51838302251](https://github.com/evorez/Executing/actions/runs/51838302251) —
  `release-official-signed.yml`, `source_commit=f93f69c`, `SIGN_OFFICIAL_RELEASE`. The
  `production-signing` job waits for **manual approval** (Actions → run → Review deployments).
- Tag: `p13-1-v1.0.1.6`.
- Parity: `arena/bce92a81-executing` = `arena/cf5b18be-executing` (fast-forward, no force).

## 6. What to check on device (next install)

1. Tap Pay with **no products in Play Console** → dialog "This plan is not available in Google Play
   yet…", app stays alive, premium unchanged.
2. Tap Pay with products published + license tester account → Play sheet opens with the live price.
3. Airplane mode → tap Pay → "Google Play is still connecting / not connected" dialog, no crash.
4. If anything still misbehaves: **Settings → About → Diagnostics → Copy** and paste the text here.
