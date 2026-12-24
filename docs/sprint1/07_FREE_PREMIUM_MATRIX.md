# Free vs Premium Classification Matrix

Owner decision: **everybody starts Free, including the owner.** The resolver takes no e-mail, no
owner flag and no local "premium" preference, so the old bypasses cannot be reintroduced without
changing the API.

## Implemented Premium bypasses removed / verified absent

| Bypass | Status |
| --- | --- |
| Hardcoded Premium access | Absent — `ProductionEntitlementAuthority` returns `null` for every grant. |
| Owner unlimited access | Absent — no owner/e-mail input exists in `EntitlementManager.resolve`. |
| Email-based unlocks | Absent — no e-mail parameter anywhere in the entitlement path. |
| Fake subscriptions | Absent — no billing client; `BillingSignal` is `NONE` in production. |
| Default Premium activation | Absent — default tier is `FREE`. |
| Debug flags affecting production | Absent — enforcement flags are compile-time defaults, not debug-gated. |
| Permanent Premium previews | Absent — `FeatureAccess.PREVIEW_ONLY` never activates functionality. |
| Rank-based Premium passes | Rewards are recorded but grant nothing without a trusted authority (unit tested). |
| Locally editable activation flags | Absent — nothing in DataStore can unlock Premium. |

## Membership states

`FREE`, `PURCHASE_PENDING`, `PREMIUM_ACTIVE`, `PREMIUM_EXPIRED`, `PREMIUM_REVOKED`,
`VERIFICATION_UNAVAILABLE` (`domain/engine/EntitlementManager.kt`).

If real billing is unavailable → production stays Free. Purchases present without a trusted
authority → `VERIFICATION_UNAVAILABLE` (still Free). Purchases are never simulated.

## Feature matrix (`domain/engine/FeatureAccessPolicy.kt`)

Always Free (locked out = user loses their own records, explicitly forbidden):

habit tracking · tasks & calendar · routines & goals · basic focus · basic journal · essential
insights · Google Sign-In · Drive backup · encrypted backup & restore · app lock · personal data
access · privacy controls · data export.

Premium classified (discoverable, lock indicator, never functional on Free *when enforced*):
advanced analytics & reports · premium design editions · widget customization · unlimited active
tasks.

### Enforcement today

`EntitlementFeatureConfig` ships with `enforceTaskLimits = false`, `enforceThemeLocks = false`,
`enforceWidgetCustomizationLock = false`. That is deliberate: switching them on now would create
**new paywalls**, which this sprint forbids and which would break the "preserve every design
edition" requirement. The matrix is implemented and unit-tested, and every gate reads it, so
enabling a flag is a one-line, behaviour-predictable change.

### Ambiguous classifications — owner review requested

1. **Advanced analytics / PDF & PNG reports** — no enforcement flag exists; currently free.
2. **Special editions beyond Premium-Lite count** — `EntitlementFeatureConfig.premiumLiteSpecialEditionsCount = 2`; unclear which editions are "special".
3. **Appearance/font preferences** — device-level, shared across accounts by design. Decide
   whether they should become per-account.
4. **Widget customization** — flag exists but the premium story is undefined.
5. **Premium expiry fallback** — implementation keeps the user's selected edition until they
   switch, which is the least destructive option; confirm.
