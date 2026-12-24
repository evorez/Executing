# Roadmap Status — Sprint 1

| Sprint 1 requirement | Status |
| --- | --- |
| 01 Source audit & preservation | **Done** (`01_SOURCE_AUDIT.md`), checkpoint = branch base `df90185` |
| 02 Mandatory account architecture | **Done** — Google Sign-In gate, one account, no guest/switch/bypass |
| 03 Application startup | **Done** — gated in `MainActivity` before ViewModel creation |
| 04 Complete logout | **Done** — single action, confirmation, ordered teardown, restart |
| 05 Account data isolation | **Done** — per-account SQLite files + locked sandbox |
| 06 Existing user migration | **Policy + adopter done**, prompt UI pending |
| 07 Offline functionality | **Preserved** — `initialize()` is offline; no per-launch auth |
| 08 Drive backup stability | **Audited**; no Drive client exists to change; SAF writer preserved |
| 09 Backup status corrections | **Done at model level** (state machine + labels + tests); UI migration pending |
| 10 Restore safety | **Preserved** from 1.0.0.x (preview, confirmation, atomic replace) |
| 11 Development application | **Done** — `.dev` variant, label, icon, storage, provider authority |
| 12 Free/Premium separation | **Done** — `EntitlementManager`, Free by default for everyone |
| 13 Feature access enforcement | **Matrix + single decision point done**; enforcement flags deliberately off |
| 14 Future billing foundation | **Done as boundary** (`BillingEntitlementInput`), no integration |
| 15 Eliminated features | **Not introduced**; no guest, no multi-account, no new gamification |
| 16 Strict scope control | **Respected** — no visual redesign; only auth/logout/backup/paywall touch points |
| 17 Regression testing | **Tests written, not executed** (no SDK/JDK) — see `08_TEST_RESULTS.md` |
| 18 Delivery requirements | This document set + commits on `arena/cf5b18be-executing` |

## Sprint 2 candidates (not started)

* Finish legacy-adoption UI + backup status UI migration.
* Premium matrix UI (lock indicators) once the owner signs off classifications.
* Real Google Play Billing + server-verified entitlements.
* Google Drive `drive.appdata` integration (replacing the SAF folder flow).
* General visual refinement (explicitly out of scope for Sprint 1).
