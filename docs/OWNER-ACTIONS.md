# Executing — Owner Actions (isolated manual work)

Everything in this file needs a **human with a Google Play Console / device / hosting account**.
None of it can be automated from this repository, and none of it is stubbed in the app: where the
code needs an owner decision it stays off (and says so) rather than pretending to work.

Generated alongside `docs/PENDING-WORK.md`; keep both in sync when an item is completed.

Legend: 🔴 required before the next public release · 🟡 required before the claim is made · ⚪ convenience

---

## 1. Play Console · Billing 🔴

| # | Action | Why the code cannot do it | Code state |
|---|--------|---------------------------|-----------|
| 1.1 | Create the subscription + one-time products and copy the **exact** product IDs into `PremiumPlanCatalog.kt` | Product IDs only exist once created in Play Console | Catalog lists the planned IDs; nothing is invented |
| 1.2 | Add license testers (Settings → License testing) | Account-scoped console setting | — |
| 1.3 | Complete a real test purchase (sub, lifetime, cancel, refund, resume) on that account | Requires a signed build uploaded to a testing track | Resolver half proven: `P2EntitlementExpiryTest.kt:1` |
| 1.4 | Decide the free active-task cap (currently **not enforced**: `EntitlementFeatureConfig.PRODUCTION_ENFORCED`) | Product decision, would introduce a new paywall | `EntitlementEngine.kt:34` |
| 1.5 | Confirm subscription acknowledgement + grace/per-account-hold behaviour against the backend | Console + server side | Bridge exists: `PlayBillingEntitlementAuthority.kt` |

## 2. Play Console · Store & release 🔴

| # | Action | Notes |
|---|--------|-------|
| 2.1 | Upload the signed AAB to an internal track, then promote | Workflow exists (`release-official-signed.yml`); no release has been cut since the code changed |
| 2.2 | Verify `versionCode` monotonicity for the upload | `build.gradle.kts:14` |
| 2.3 | Confirm the 50 MB ceiling on the **uploaded artifact** | Only measurable from a real bundle; the repo cannot prove it |
| 2.4 | Data safety form + privacy policy URL | Must match what the app actually stores (local-only DB, Drive backup) |
| 2.5 | Complete the content rating questionnaire | Console-only |

## 3. Google Cloud · OAuth 🔴

| # | Action | Notes |
|---|--------|-------|
| 3.1 | Create/confirm the **web** OAuth client used for Drive scope | Per-variant id is injected: `build.gradle.kts:67` |
| 3.2 | Add the release SHA-1 fingerprint to the Android client | Re-auth fails without it |
| 3.3 | Publish the OAuth consent screen (Drive `drive.file` scope justification) | Review can take days |
| 3.4 | Rotate any secret that ever touched a build log | Not present in the tree (`.gitignore` guards `*.jks`, `keystore.properties`) |

## 4. Ads 🔴/⚪

| # | Action | Notes |
|---|--------|-------|
| 4.1 | Decide whether ads ship at all | **No ad SDK is in the tree**; `adsEnabled` is recorded as *not enforced* by `PremiumGateMatrix` |
| 4.2 | If yes: AdMob app + unit IDs, consent (UMP) flow, test IDs in Dev builds | Requires a paid/verified AdMob account — needs explicit approval |
| 4.3 | If no: keep the flag false and remove the paywall copy that mentions ad-free | Product decision |

## 5. Signing 🔴

| # | Action | Notes |
|---|--------|-------|
| 5.1 | Provide the upload keystore (outside the repo) + `keystore.properties` in CI secrets | Never committed; release workflow expects secrets |
| 5.2 | Enable Play App Signing and record the certificate | Console-only |
| 5.3 | Approve any signing configuration change | Not changed in this cycle |

## 6. Device QA passes 🟡

These items are marked *runtime unverified* in `docs/PENDING-WORK.md` because no phone is attached to
this environment. Each needs a 10-minute manual pass; a checklist per item already exists in the
roadmap text.

**Reconciliation (217 vs 206).** The old “206-item device list” was a hand count that mixed verification,
owner and premium rows. The authoritative breakdown is in `docs/VERIFICATION-MATRIX.md` →
*Reconciliation*: 29 rows genuinely need a phone, 17 need the owner or an external service, and the
other 215 of the 261 open rows are automatable here. Emulator instrumentation is **not** device-only —
it already runs in CI (`connectedDebugAndroidTest`, 38/56 executed), so the “no emulator attached”
wording above refers to this coding sandbox only.

| Area | What to do on the device |
|------|--------------------------|
| Backup/Drive (P1) | Connect Drive, force a backup, edit a task, watch the change-driven backup, restore on a second device |
| Focus (P5) | Start a session, kill the app, confirm elapsed time recomputes; start/stop from the tile |
| Widgets (P0/P4) | Add each widget family, confirm read-only rendering on Free, edit-mode lock on Free |
| Timetable (P6) | Paste a real timetable, confirm the AM/PM confirmation prompt, import, check conflicts. **Scanning is cancelled — do not look for a camera flow** |
| Editions (P3) | Switch between the six editions and confirm no blank screen |
| Migration (P1/P13) | Install the previous build, upgrade in place, confirm data survives (`MigrationChainInstrumentedTest`) |
| Transcription/voice (P8) | Record, pause, resume, play back |
| Notifications (P7) | Pick a per-habit sound, confirm the channel is created and the vibration toggle is honoured |

## 7. Approvals needed before more code 🔴

| # | Decision | Blocks |
|---|----------|--------|
| 7.1 | Ship the Premium focus features (real app/website/reels blocking, opening limits, strict mode, lockscreen controls) | P5 — each needs an Accessibility/UsageStats permission flow plus on-device verification, and they are Premium features |
| 7.2 | Adopt the Play In-App Review API (adds `play:review`) | P11 |
| 7.5 | Lockscreen media controls: `MediaSession` may be treated as media-session abuse by Play policy when nothing is playing | P5/P8 lockscreen controls |
| 7.3 | Introduce on-device transcription (model download, storage budget) | P8 |
| 7.4 | Release after the gates pass | P12/P13 |
