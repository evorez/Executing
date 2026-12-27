# P13 — Google Play Billing Integration & Entitlement Wiring

**Version:** `1.0.1.5` (`versionCode = 31`) · **Branch:** `arena/cf5b18be-executing` · **Build:** `in.evorez.executing`

Yeh report batati hai ki P13 me kya **pehle se tha (existed)** aur kya **naya bana (built)** — aur
Play Console me exactly kaunse Product IDs create karne hain.

---

## 1. Product IDs for Google Play Console (exactly as coded)

Create these in **Play Console → Monetize → Products** for `in.evorez.executing`.

| Type | Product ID | Plan | Fallback price shown if Play doesn't answer |
|---|---|---|---|
| Subscription | `executing_pro_monthly` | Monthly | `₹99/mo` |
| Subscription | `executing_pro_quarterly` | Quarterly | `₹249/quarter` |
| Subscription | `executing_pro_yearly` | Yearly | `₹799/yr` |
| In-app product (one-time) | `executing_pro_lifetime` | Lifetime | `₹1,499 Lifetime` |

- Subscriptions need a **base plan** each (auto-renewing). The first offer token Play returns is used
  for the purchase sheet (`offerToken`); base plan IDs and prices can change in Console without a code
  change — the paywall always shows the **live localized `formattedPrice`** Play returns.
- `executing_pro_lifetime` is a **non-consumable** one-time product; it is never consumed.

---

## 2. What already existed (audited first, not rebuilt)

| Area | Existed | Kept as is |
|---|---|---|
| Entitlement engine | `EntitlementEngine.kt`: `EntitlementGrant`, `EntitlementState`, `PlayBillingEntitlementSnapshot`, `EntitlementResolver.resolve`, `EntitlementAuthority` | ✅ unchanged behaviour, still the only resolver |
| Single source of truth | `EntitlementManager` (`FREE_BASELINE`, `recompute`, `resetForSession`, `state`) | ✅ still the only place a tier is set |
| Production policy | `ProductionEntitlementAuthority` (authorised **nothing**, so production stayed Free) | ✅ kept, still used by tests/legacy helpers |
| Plan catalogue | `PremiumPlanCatalog` (`PremiumPlanId`, `heroPrice`, `resolveMembershipSummary`) | ✅ reused for pricing/fallbacks |
| Paywall UI | `PremiumPlansScreen` (plans, benefits, FAQ, status card, "coming soon" dialog) | ✅ restructured, not rewritten |
| Test harness guard | `TestRuntime.isJvmTestRun` (`data/workspace/TestRuntime.kt`) | ✅ now also gates `BillingClient` construction |
| Account isolation | `AccountWorkspace`, `SessionWorkspaceBinder`, per-account DB files | ✅ untouched; billing proof follows the same key |

**Before P13 there was no billing at all:** no `billing-ktx` dependency, no Play client, no purchase
proof, and the paywall's "Continue" button only opened a "Purchases coming soon" dialog. Nothing could
raise the tier above Free.

---

## 3. What was built

### 3.1 Domain contract (Android-free)

`app/src/main/java/in/evorez/executing/domain/billing/`

- **`BillingModels.kt`** — `BillingConnectionState`, `BillingProductType`, `BillingProduct`,
  `BillingPurchase` (`isActiveAt`, `isLifetime`, `needsAcknowledgment`), `BillingLaunchResult`, and
  `BillingProducts` (ids, `subscriptionIds`/`inAppIds`/`allIds`, `planIdFor`, `productIdFor`,
  `isLifetime`, `typeOf`, `fallbackPriceFor`). No Play type crosses this boundary.
- **`BillingGateway.kt`** — the only billing surface: `connectionState`, `products`, `purchases`,
  `lastError`, `startConnection`, `launchBillingFlow(activity, productId, offerToken)`,
  `queryPurchasesAsync`, `restorePurchases((Boolean, String) -> Unit)`, `endConnection`.
- **`BillingPurchaseLedger.kt`** — proof of what Play actually reported, in memory plus a
  per-workspace JSON file `filesDir/billing_entitlement_<safe-account-key>.json`;
  `OFFLINE_GRACE_MILLIS = 7 days`. Context-free until `attach()` (so JVM tests never touch disk).
- **`PlayBillingEntitlementAuthority.kt`** — authorises a grant only when its purchase token has
  valid ledger evidence (re-derives lifetime/expiry from the proof, not from the caller).
- **`BillingEntitlementBridge.kt`** — the single writer: `purchases` → ledger → authority →
  `EntitlementManager.recompute`; `recomputeNow`, `onSessionReset`, `describeRestore`.

### 3.2 Play Billing 6.2.1 client

`app/src/main/java/in/evorez/executing/data/billing/`

- **`RealPlayBillingGateway.kt`** — `BillingClient` with the **modern** `queryProductDetailsAsync`
  (`querySkuDetailsAsync`/`SkuDetails` are not used anywhere), SUBS **and** INAPP queries, purchases
  for both product types, **automatic `acknowledgePurchase`** for every settled unacknowledged
  purchase (no Google 3-day auto-refund), `PendingPurchases` enabled, `onBillingServiceDisconnected`
  → exponential backoff reconnect (1s → 60s cap), and truthful failure messages instead of hangs.
- **`FakeBillingGateway.kt`** — pure Kotlin fake for JVM tests/previews (`emitPurchases`,
  `simulateUnavailable`, `defaultProducts()`), so **`BillingClient` is never constructed in a test**.

`gradle/libs.versions.toml` + `app/build.gradle.kts`: `com.android.billingclient:billing-ktx:6.2.1`.

### 3.3 Injection & lifecycle (`ExecutingApplication`)

- `val billingGateway: BillingGateway` — manual DI singleton, exactly like every other repo singleton;
  returns `FakeBillingGateway` when `TestRuntime.isJvmTestRun` is true.
- `startBillingEntitlements()` — attaches the ledger, `prepareForAccount(boundKey)`, restores the
  7-day offline grace via `recomputeNow()`, connects Play, and collects `gateway.purchases` →
  `BillingEntitlementBridge.onPurchases(boundAccountKey, …)`. Skipped entirely in test runs.
- Sign-out / locked workspace → `BillingEntitlementBridge.onSessionReset()` (back to `FREE_BASELINE`).
- Account switch → `rebuildWorkspaceSingletons()` forgets the previous account's proof and prepares the
  ledger for the new workspace, so **Account A's purchase can never unlock Account B**.

### 3.4 Entitlement flow (no shortcuts)

```
Play purchases ─▶ BillingGateway.purchases ─▶ BillingEntitlementBridge
      ─▶ BillingPurchaseLedger (token proof + 7-day grace, per account)
      ─▶ PlayBillingEntitlementAuthority (verify token, re-derive expiry)
      ─▶ EntitlementManager.recompute (single source of truth)
```

`EntitlementManager` itself now defaults to the bridge snapshot + verified authority, remembers the last
reward records/local pass, and `resetForSession()` clears them. `ExecutingViewModel`'s entitlement
collector and the two reward call sites (`syncRewardsWithRanking`, `claimTemporaryPremiumReward`) all
use the verified billing snapshot/authority, so a purchase and a reward can never disagree.

### 3.5 Paywall (`PremiumPlansScreen`)

- Prices: live localized `formattedPrice` from Play when the product exists; otherwise the catalogue
  price; otherwise the fallback table above. **Never blank, never hangs, never crashes** — including
  before the products exist in Play Console, offline, or on a review device.
- Status chip: `Google Play` / `Connecting…` / `Offline · Play unavailable` (honest, no fake spinner).
- Plan tap → `launchBillingFlow` with the real `offerToken` for subscriptions; a failure opens a plain
  dialog with Play's message (no silent dead button, no fake success screen).
- Restore Purchases → `restorePurchases` → Snackbar-style dialog: "Purchases restored — Executing Pro
  is active." vs "No active Executing Pro purchase was found for this account." vs an honest
  "unavailable" message. It never grants Premium by itself.
- Footer copy no longer says purchases are disabled; it states Play manages billing/cancellation.

### 3.6 Tests — `P13PlayBillingEntitlementTest` (10 cases)

Pure JVM (`Truth`, no `BillingClient`, no disk):

1. active subscription elevates Free → Pro (+ ads off, `canCustomizeWidgets` true, trusted authority),
2. lifetime purchase → Pro + `isLifetime`,
3. sign-out returns to Free and drops the proof,
4. expired purchase keeps the Free baseline,
5. missing/pending purchase keeps the Free baseline,
6. **unacknowledged purchase is flagged for acknowledgement** (`needsAcknowledgment`, pending excluded)
   and still grants Pro meanwhile,
7. offline/unavailable billing falls back honestly without crashing (restore says "No active
   subscription found.", tier stays Free),
8. verified purchase survives the **7-day** offline grace, then returns to Free,
9. every product has a localized fallback price (`₹99/mo`, `₹249/quarter`, `₹799/yr`, `₹1,499 Lifetime`),
10. product ids map to `PremiumPlanId` and back.

`P1b1008ExperienceOverhaulTest` version pinning updated to `1.0.1.5` / `31`.

---

## 4. Files touched

```
app/build.gradle.kts                                        (billing-ktx, 1.0.1.5 / 31)
gradle/libs.versions.toml                                   (billing = "6.2.1")
app/src/main/java/in/evorez/executing/ExecutingApplication.kt   (gateway DI, start, reset)
app/src/main/java/in/evorez/executing/domain/billing/BillingModels.kt            NEW
app/src/main/java/in/evorez/executing/domain/billing/BillingGateway.kt           NEW
app/src/main/java/in/evorez/executing/domain/billing/BillingPurchaseLedger.kt    NEW
app/src/main/java/in/evorez/executing/domain/billing/PlayBillingEntitlementAuthority.kt NEW
app/src/main/java/in/evorez/executing/domain/billing/BillingEntitlementBridge.kt NEW
app/src/main/java/in/evorez/executing/data/billing/RealPlayBillingGateway.kt     NEW
app/src/main/java/in/evorez/executing/data/billing/FakeBillingGateway.kt         NEW
app/src/main/java/in/evorez/executing/domain/entitlement/EntitlementManager.kt   (bridge defaults, remembered inputs, reset)
app/src/main/java/in/evorez/executing/ui/ExecutingViewModel.kt                   (verified snapshot/authority at 3 call sites)
app/src/main/java/in/evorez/executing/ui/screens/rewards/PremiumPlansScreen.kt   (live prices, purchase, restore)
app/src/test/java/in/evorez/executing/P13PlayBillingEntitlementTest.kt           NEW (10 cases)
app/src/test/java/in/evorez/executing/P1b1008ExperienceOverhaulTest.kt           (version pins)
```

Untouched on purpose: Room DB & migrations, Backup/Restore, Cloud Backup, account isolation,
Liquid Glass Navigation Bar, widget rendering, ambient sounds (still absent).

---

## 5. Build & gate

- Pre-Release Gate run: [#51825319578](https://github.com/evorez/Executing/actions/runs/51825319578) — **success 3/3**
  (`lintRelease`, `testDebugUnitTest`, `testReleaseUnitTest`) on `61151bd`.
- Official signed build: [#51828169296](https://github.com/evorez/Executing/actions/runs/51828169296) —
  `release-official-signed.yml`, `source_commit=61151bd`, `SIGN_OFFICIAL_RELEASE`. The `production-signing`
  job waits for **manual approval** (Actions → run → Review deployments).
- Parity: `arena/bce92a81-executing` = `arena/cf5b18be-executing` = `61151bd` (fast-forward, 0 behind, no force).
- Tag: `p13-v1.0.1.5`.

**Play Console checklist (owner):**
1. Create the 4 products with the exact IDs above; activate a base plan for each subscription.
2. Add the release's signing certificate to **Monetize → Monetization setup** / license testers as needed.
3. Upload the signed APK/AAB to a testing track, add license testers, then test purchase + restore.
4. Refund-free promise: every purchase is acknowledged automatically within seconds of settlement.

**Device checklist (not executed in the sandbox — no emulator):**
- [ ] Free user taps a plan → Play sheet opens with the live localized price.
- [ ] Completed monthly purchase → paywall status flips to Premium, ads off, widgets editable.
- [ ] Kill the app, turn on airplane mode, reopen → still Premium (7-day grace), no crash.
- [ ] Sign out → Free; sign in with another Google account → still Free (no leak) → buy → Pro.
- [ ] Restore Purchases with no purchase → "No active Executing Pro purchase was found…" and tier stays Free.
- [ ] Products removed/not published → paywall shows `₹99/mo` etc. and Play's error message, no blank screen.
