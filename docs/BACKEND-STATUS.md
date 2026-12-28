# Back-end status — UI side kept aside

Date: 2026-12-24 · Branch `arena/c10a585d-executing`
Scope: data layer, engines, platform services/workers, backup & cloud, security, i18n data, tooling.
UI/screens (P3) excluded by owner's instruction. Every line below was checked in source this session.

---

## 1. Size of the back-end, counted

| Thing | Count | Where |
|---|---|---|
| Tables in `@Database` | 36 | `data/db/`, proven by `scripts/migration_audit.py` |
| DAO interfaces | 20 | `data/db/Daos.kt` |
| Domain engines | 47 | `domain/engine/*.kt` |
| Workers | 5 | `CloudBackupWorker`, `FocusUsageSyncWorker`, `MarkdownExportWorker`, `MidnightWidgetRefreshWorker`, `ReminderSyncWorker` |
| Platform packages | 10 | display, export, focus, haptics, inbox, journal, notifications, refresh, routines, security |
| Unit / instrumented tests | 66 / 15 | `app/src/test`, `app/src/androidTest` |
| Schema migrations | 1 → 10, contiguous | `DatabaseMigrations.kt`, `CURRENT_VERSION = 10` |

## 2. Solid — verified, not assumed

**Data safety**
- Per-account Room file (`AccountWorkspace.databaseName()`, `executing_acct_<sha256>.db`); widgets and workers refuse to run with no workspace bound.
- Sign-out is a full teardown: cancels that account's backup work, clears credentials, invalidates the Drive token, deletes the cached avatar, clears account metadata, cancels reminders, repaints widgets, then `lockDown()` + `restartProcess()`. Owner-confirmed on device to land on the sign-in gate.
- Migration chain v1→v10 with no `fallbackToDestructiveMigration`, all 36 tables present, the two legacy `DELETE FROM` statements annotated (`docs/migration-audit.md`).

**Backup / cloud**
- Portable backup: AES-256-GCM, PBKDF2-HMAC-SHA256, 210,000 iterations, CSPRNG salt + fresh IV (`PortableEncryptedBackupEngine`).
- Scheduler: 24h periodic, 4h flex, battery-friendly, `UNMETERED` when Wi-Fi-only; `CloudBackupChangeObserver` with 60s debounce after meaningful changes.
- Retention: `pruneOldVersionedBackups` keeps the new snapshot + 2 previous.
- Restore: `RestoreMergePlanner` merges by id, restore never grants entitlement (`Restore cannot activate Premium` proven by code).
- Reboot / app-update recovery re-derives the whole schedule (`BootTimezoneReceiver` → `CloudBackupScheduler.reconcileSchedule`).

**Engines**
- Focus: three timer modes, 8 built-in profiles, `FocusSessionCoordinator` (recover, tile toggle, domain-scoped widget refresh), accessibility guard with reels/Shorts tokens, allowlist, opening limits, STRICT hold-to-exit.
- Insights: at-risk scoring with reasons, week/month comparison over 8 metrics, comeback/welcome-back engine with 7-day threshold.
- Inbox: sanitises untrusted `ACTION_SEND` payloads, multiline split, duplicate detection, share-destination routing.
- Library: 30 book JSONs, 5 reading tables (states, highlights, bookmarks, sessions, applied actions), 367 original quotes in 8 categories, 31 rights-provenance records (`26` copyrighted-commentary-owner-review, `3` public-domain-verified, `1` verify-edition).
- Entitlement: `domain/entitlement` — `EntitlementManager`, `FocusPremiumPolicy`, `InternalAccessPolicy`; the owner-build bypass is `FULL_PRO_UNLOCK`, not in the release path.

**Security**
- `AppLockManager` on `BiometricPrompt` with re-lock suppression for system activity; `SelectiveCryptoEngine` for field-level secrets.

## 3. Gaps — ordered by risk to the user

1. **P2 entitlement matrix (6 of 43)** — every free/premium line is still undecided, so no gate is applied anywhere except Focus. This is the single biggest back-end hole and it is an owner decision, not a coding one.
2. **23 swallowed failures in cloud/backup** (`docs/audit-latest.md` §D), all in `BackupManager`/`CloudBackupWriter`. Highest: `BackupManager.kt:1120` — voice audio is dropped from a snapshot without telling anyone. Silent data loss beats every other bug.
3. **Local DB is not encrypted at rest** — no SQLCipher/`openHelperFactory` anywhere; protection is the Android sandbox plus App Lock. Backup files *are* encrypted, the live DB is not. Decide: accept, or add SQLCipher.
4. **No `app/schemas/*.json`** — schema export is on but no JSON is committed, so `MigrationTestHelper` cannot run and step-by-step upgrades stay untested.
5. **Backup has never actually run** — scheduler, retention and restore are code-verified only; no Drive account was ever connected in a test. Same for reboot recovery.
6. **Focus data produced but unused** — `FocusTimerEngine.buildFocusHeatmap` builds cells nothing renders; ambient sounds are modelled with volume per profile but no player exists; no daily focus target anywhere.
7. **No web filtering** — website blocking would need a `VpnService`/DNS layer; none exists.
8. **Insights holes** — no yesterday/yearly/custom-period window, no recovery suggestion (reasons only), skip events are not tracked separately from misses.
9. **Widgets have no actions** — zero `PendingIntent` action constants in `widget/`; every widget surface only opens the app.
10. **OCR import is eliminated, not missing** — the owner removed timetable scanning permanently on 2026-12-24. No ML Kit, Tesseract, CameraX or camera permission ships; the manual importer and paste parser are the supported path (`TimetableParsingEngine.kt`, `OCRRemovalDirectiveTest.kt:1`).
11. **138 user-facing strings live outside `res/`** (`audit §B`) — mostly engine output (`DisciplineRankingEngine`, `GuidedProgramCatalog`), so they can never be translated to hi/ur/ru.
12. **87 public functions with no call site** (`audit §C`) — dead back-end code that still compiles and still has to be maintained.
13. **No performance instrumentation** — no `:benchmark` module, no baseline profile, no `lint {}` block; low-end behaviour is unmeasured.
14. **86 Urdu bidi edge cases** and 781 missing translation keys (`strings_audit.py`, exit 0 — reported, not failing).

## 4. Blocked in this sandbox

| Blocker | What it stops |
|---|---|
| No JDK (`java`, `javac`, `kotlinc` absent) | everything compiles-not: Gradle build, `MigrationTestHelper`, benchmark, lint, any device test |
| No device | reboot recovery, biometric App Lock, accessibility guard, notification sounds, backup runtime |
| No Drive account | the entire cloud path end-to-end |
| Owner decision | P2 pricing matrix, DB-at-rest encryption, push permission |

## 5. Next back-end batches (in this order)

1. `BackupManager` §D sweep — replace each swallowed failure with a recorded diagnostic; start at `:1120`.
2. Move engine strings into `res/values/strings.xml` (§B) in `DisciplineRankingEngine` + `GuidedProgramCatalog` first, then re-run parity.
3. Delete or wire the 87 orphaned functions (§C) — pick one third, verify no reflection use, remove.
4. Add `VpnService` scaffold for web blocking, or explicitly cancel the roadmap line.
5. Wire `buildFocusHeatmap` into Insights and add a daily focus target field — both are small and both are already half-built.

Compiled: no. Docs-and-audit only.
