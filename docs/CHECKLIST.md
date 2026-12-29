# Executing — master checklist

Status: 2026-12-27 · version **1.0.2.0 (vc36)** · branch `arena/c10a585d-executing`
Rule for every tick: **code evidence in the repo**, not the wish in a report. Where a tick depends on
a phone, it stays unticked.

---

## A. Data foundation
- [x] Room **v10** — `accountId` on all 36 tables, additive migration, no destructive fallback — `data/db`
- [x] Pre-upgrade snapshot before any schema change — `docs/sprint1/01-implementation-report.md`
- [x] **Option B isolation** — one Room file per Google account, `executing_acct_<sha256>.db` — `docs/sprint1/03`
- [x] Per-account attachment folders
- [x] Empty locked workspace while signed out; sign-out never deletes the account file
- [x] Legacy import — one-time prompt, copy (not move) with re-stamping, device-wide decline
- [x] Workers / services / tiles / widgets refuse to touch data with no workspace bound

## B. Backup & restore
- [x] P1.3 strict validation + diagnostics on import
- [x] Preview with merge/replace and typed `REPLACE` confirmation
- [x] Single-transaction restore + encrypted pre-restore journal + crash recovery — `docs/sprint1/04`
- [x] Attachments staged, moved only after commit
- [x] Idempotent, duplicate-free merge
- [x] Weak-password warning
- [ ] Device checklist §7 of `04` (real backup → wipe → restore on a phone)
- [ ] Round-trip on a **second device** (cross-device restore)

## C. Premium, entitlement, billing
- [x] P2 — single owner of Premium state (`domain/entitlement/EntitlementManager`, 13 files) — `docs/sprint1/05`
- [x] Free baseline locked down; sign-out resets to Free; no permissive cold start
- [x] Editions fall back to Classic with an explicit message
- [x] P13 — Play Billing wired (6 files) — `docs/sprint1/12`
- [x] P13.1 — paywall "Pay" crash root-caused and fixed — `docs/sprint1/13`
- [x] P14 — internal full-Pro path for owner testing (`FULL_PRO_UNLOCK`, 4 files) — `docs/sprint1/14`
- [ ] Real purchase + restore on a licensed test track (needs Play Console track)

## D. Product & UI
- [x] P3 — global theme, iOS card system, navigation (`ExecutingCard`, 124 call sites) — `docs/sprint1/06`
- [x] P3.2 — base UI/UX polish, Welcome 2.0, honest paywall — `docs/sprint1/07`
- [x] P11 — start-flow redesign — `docs/sprint1/09`
- [x] P5 — universal focus engine + distraction shield — `docs/sprint1/10`
- [x] P4 — widget overhaul + discipline heatmap — `docs/sprint1/11`
- [x] P16 — iOS base appearance refinement (`IosDesignLanguage.kt`) — `docs/sprint1/16`
- [x] P15 — fluff & duplication purge, Pro baseline — `docs/sprint1/15`
- [ ] Visual checklist §8 of `06` (15 steps, by eye, on device)

## E. Fixes that unblocked a release
- [x] Crash on every Google sign-in (1.0.1.0 / vc26) — `docs/sprint1/08`
- [x] Paywall "Pay" tap crash (1.0.1.x) — `docs/sprint1/13`
- [x] `stringResource` in a non-composable list initializer (1.0.2.0) — `AboutLinkItem` now carries `@StringRes`
- [x] Release gate hard-coded to a dead branch name — now a `source_branch` input

## F. Quality pass (1.0.2.0)
- [x] 370 content descriptions on icon-only controls (954 `contentDescription` sites total)
- [x] 2,009 visible-copy call sites behind `stringResource`; 37 → 1,482 keys, 0 reworded
- [x] 15 unreachable declarations removed
- [x] `preflight.py` (balance, deleted symbols, duplicates, `!!`, unkeyed items, gradient stops) — PASS
- [x] Compile guard green (debug + release Kotlin + KSP) — run `52103339540`
- [x] Signed release 1.0.2.0 delivered to the private release repo

## G. Multilingual (started today)
- [x] `AppLanguageStore` — 13+ framework `LocaleManager`, 8–12 base-Context wrap, no AppCompat
- [x] In-app switch: Settings → Appearance → **App language** (System / English / हिन्दी / اردو / Русский)
- [x] `values-hi` / `values-ur` / `values-ru` — 104 keys each (95 highest-traffic + switch labels)
- [x] `res/xml/locales_config.xml` + `android:localeConfig` (Plan B #3, after AGP's extractor failed)
- [ ] Remaining ~1,378 keys, batch by batch
- [ ] **Urdu RTL audit on device** — hand-drawn surfaces (LiquidGlass, Vertex editions, widget previews)
- [ ] Hindi/Russian overflow pass — longer labels in buttons and tabs
- [ ] Compile guard on the i18n commit (pushed as `853cf1b`, result unread)

## H. Known open debt (not started, do not pretend otherwise)
- [ ] File/ViewModel splits — **reverted** after three guard failures; tooling carries the guards now
- [ ] Tests **2.8 / 8.4** vs nowinandroid; Data axis **0.0**
- [ ] 138 `SELECT *` — needs Room compile-time column verification
- [ ] Baseline profile + `ReportDrawn` — needs a device and `isMinifyEnabled`
- [ ] Architecture score back to baseline (largest file 4,741 lines, 80 files > 800)

## Never do (standing rules)
- No `fallbackToDestructiveMigration`; never delete an account DB on sign-out
- Google Sign-In only — no Hilt, no e-mail/password, no guest mode
- Releases go to the private repo only — never a public release, never Play, without the owner's word
