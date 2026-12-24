# Sprint 1 — Source Audit

By Evorez Labs · Executing · `in.evorez.executing`

## 1. What this repository actually contains (evidence-based)

| Question | Finding |
| --- | --- |
| Latest development branch | `main` (`df90185`, merge of PR #6). Only branch present besides the working branch. |
| Version in source | `versionCode 17`, `versionName 1.0.0.1` (`app/build.gradle.kts`). |
| Package | `in.evorez.executing`, namespace identical, `compileSdk 35`, `minSdk 26`. |
| Language / UI | Kotlin 2.0.21, Jetpack Compose (BOM 2024.11.00), Room 2.6.1, DataStore 1.1.1, WorkManager, Glance. |
| Authentication | **None.** No Credential Manager, no Google Sign-In, no `AuthorizationClient`, no Drive API anywhere in `app/src`. |
| Google Drive | **None.** `data/backup/CloudBackupWriter.kt` writes to a *Storage Access Framework* document/tree URI (Spotlight/Files/Drive-synced folder chosen by the user). There is no Drive REST client, no `drive.appdata` scope, no OAuth flow. |
| Signing | `release` + `qaRelease` (+ `.qa` id suffix) driven purely by environment variables `EXECUTING_RELEASE_*` / `EXECUTING_QA_*`. `debug` uses the standard debug key. No keystore or secret is stored in the repository. |
| Premium | `domain/engine/EntitlementEngine.kt` with `AccessTier` (Free / Premium Lite / Full Premium) and `ProductionEntitlementAuthority`, which **denies everything** until a trusted Play Billing/backend authority exists. `EntitlementFeatureConfig` ships with all enforcement flags `false`. No e-mail allow-list, no hardcoded owner unlock, no `isPremium` preference. |
| Database | Room, 15 entities, 11 DAOs, `version = 4`, explicit `DatabaseMigrations.ALL_MIGRATIONS`, `exportSchema = true`, `fallbackToDestructiveMigration()` deliberately absent. |
| Backups | SHA-256 verified JSON + portable encrypted `.execbak`, restore journal with crash recovery, SAF export, PNG/PDF reports. |
| Tests | 34 JVM unit-test classes + 3 instrumented classes. |
| CI | `android-build.yml` (verify/QA/production), `release-official-signed.yml`, `release-unsigned-offline.yml`. |

## 2. The v1.0.0.3 question (important for the owner)

The brief states *known version 1.0.0.3 / versionCode 19*. That build is **not** in this
repository. It exists only as the Drive snapshot patch `01a26625-…patch`
(=`google_drive/01a26625-ff10-7f9d-8d4c-a59dbce92a81.patch`, 12.07 MB), which was imported in the
previous turn and inspected here:

* 569 file entries, 567 new, 1 deletion (`EXECUTING-debug.apk`), 50 binary *stubs*
  (`Binary files … differ` — fonts, icons, badge `.webp`, sounds, `gradle-wrapper.jar`).
* It is a **superset** of `main`: all 275 current files are present (107 byte-identical,
  168 changed) plus 294 extra files (P1/P2 checklists, `GOOGLE_AUTH_SETUP.md`,
  `MASTER_ROADMAP_V4.md`, `RELEASE_READINESS.md`, extra `platform/*` folders).
* `app/build.gradle.kts` in the snapshot says `versionCode 19 / 1.0.0.3` and adds
  `androidx.credentials`, `credentials-play-services-auth`, `googleid` dependencies —
  **but no Kotlin source in the snapshot uses them either.** Google Sign-In is documented,
  not implemented, in that snapshot too.

**Decision taken:** Sprint 1 is implemented on the real, complete, buildable `main` tree, and the
1.0.0.3-only pieces that this sprint needs (Credential Manager dependencies + OAuth setup notes)
are brought forward deliberately. Nothing from `main` is deleted, no binary asset is invented,
and the patch remains untouched in `google_drive/` for the owner to merge or discard.

## 3. Owner-confirmed working functionality vs. this source

| Claimed working | Status in this repository |
| --- | --- |
| Google Sign-In | **Not present** — implemented for the first time in this sprint. |
| Google OAuth production | **Not present** — the OAuth web client id is now a build input (`executingGoogleWebClientId`). |
| Manual Google Drive backup | **Partially**: SAF-folder backup exists (user picks a Drive-synced folder). No Drive API integration exists to preserve. |
| Encrypted backup & restore | Present and untouched. |
| Official signed APK delivery | Present (env-var driven signing, GitHub Actions). Untouched. |
| Privacy Policy / Terms hosting | Not in this repository (hosted externally). No code to change. |

## 4. Preservation checkpoint

* Branch: `arena/cf5b18be-executing` (based on `df90185`).
* Rollback: `git reset --hard df90185` on the working branch, or delete the branch — `main` was
  never modified and no tag/release was created.
* Nothing was force-pushed; no protected branch was rewritten; no release asset was touched.

## 5. Implemented vs. partially implemented (before Sprint 1)

Fully implemented: habits (4 types, full scheduling), daily grid, routines, goals & milestones,
tasks, planner/calendar with overlap detection, journal + debrief, personal trackers, focus mode
(incl. foreground service), insights/stats/heatmap, execution score, discipline ranks, rewards
records, widgets (10 receivers), backup/restore/export, app lock, appearance & font studio,
onboarding, 6 design editions.

Partial / stubbed: Premium commerce (no billing client, authority denies), cloud backup (SAF
only), leaderboards (contract disabled on purpose), rewarded ads (reserved).

**Absent:** accounts, session, multi-account isolation, development application, single backup
state machine. These are what this sprint adds.
