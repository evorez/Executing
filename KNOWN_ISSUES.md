# EXECUTING — KNOWN ISSUES, DEFECTS & RISK REGISTER (V4)

**Product:** EXECUTING | **Company:** EVOREZ LABS | **Package:** `in.evorez.executing`  
**Audited HEAD:** `c899612` | **Latest Verified CI:** `c899612` (Run `51167496276`: Debug `494/494`, Release `494/494`, Lint `0` errors / `145` warnings; prior `8fd60e2` Run `51152172500`: `497/497`)

---

## 1. Highest-Priority Defects (P0 / P1)

### KI-001 `[!]` Focus Ambient Sounds Do Not Play (P0 — Owner Physical Device Defect)
- **Owner Observation:** Zero working Focus ambient sounds observed on physical phone testing.
- **Verified Root Causes in Source:**
  1. **`FocusAmbientAudioEngine.kt` (`AudioTrack.MODE_STATIC` failure):** Generates 4-second mono 22.05 kHz PCM (`88,200` shorts = `176,400` bytes) and calls `track.write(pcm, 0, pcm.size)` followed by `track.setLoopPoints(0, pcm.size, -1)` without checking either return value (`write` bytes written or `setLoopPoints` status code). On Android 10–15 AudioFlinger/HAL implementations, `MODE_STATIC` `setLoopPoints(0, bufferFrames, -1)` frequently returns `ERROR_BAD_VALUE` (`-2`) or fails to loop, while `runCatching { ... }` silently swallows all exceptions and state errors.
  2. **Missing Media Playback Foreground Service Type:** `FocusForegroundService.kt` starts with `ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE` only, and `AndroidManifest.xml` does not declare `FOREGROUND_SERVICE_MEDIA_PLAYBACK` / `mediaPlayback` on the service, risking background audio throttling when the screen locks.
  3. **Missing Sound Collection:** Only 7 procedural sounds exist (`WHITE_NOISE`, `BROWN_NOISE`, `RAIN`, `LOFI_PULSE`, `FOREST_WIND`, `SOFT_FIRE`, `LIBRARY_AIR`). Requested real audio tracks (`Thunderstorm`, `Ocean Waves`, `Coffee Shop`, `Night Crickets`, `Flowing River`, `Pink Noise`, `Soft Wind`) are absent, and procedural noise lacks rich natural timbre.
  4. **Lifecycle Coupling:** `FocusSheetsAndDialogs.kt` stops playback on dismiss if `!isSessionRunning`, and `FocusForegroundService` replays `syncPlayback` inside `settingsFlow.collect` on every `AppSettings` emission.
- **Required Fix (Phase P1-B10.2D):** Replace static `AudioTrack` PCM loop hacks with a reliable audio playback architecture (`MediaPlayer` / `ExoPlayer` / `MODE_STREAM` PCM or compressed seamless `.ogg` assets), add error telemetry/fallback, declare `mediaPlayback` foreground service type, and deliver all 12 requested real ambient sounds with instant preview, independent volume, Bluetooth/headphone focus handling, and optional Premium mixer.

### KI-002 `[!]` Selective Instagram Reels & YouTube Shorts Blocking Fails (P0 — Owner Physical Device Defect)
- **Owner Observation:** Full app blocking works, but selective blocking of Instagram Reels and YouTube Shorts fails on physical phone testing.
- **Verified Root Causes in Source (`FocusAccessibilityGuardService.kt`):**
  1. **Shallow & Limited Tree Traversal:** `collectShallowViewIds(root, depth = 0)` halts at `depth > 6`, caps children per node at `12`, and stops at `48` total view IDs. Modern Instagram (Litho/Compose) and YouTube (nested `ViewPager2`/Compose Shorts containers) commonly place player containers at depths 8–20+ or strip/obfuscate `viewIdResourceName`.
  2. **Global Negative-Token Short-Circuit:** `ShortFormViewInspector.inspect` checks `NEGATIVE_MESSAGING_AND_WATCH_TOKENS` (`direct_inbox`, `story_viewer`, `inline_player`, etc.) across the entire collected tree **before** checking `YOUTUBE_SHORTS_VIEW_TOKENS` / `INSTAGRAM_REELS_VIEW_TOKENS`. If Instagram or YouTube keeps an off-screen tab (Stories, Feed inline player, or DM inbox) mounted in the active window hierarchy, the negative token immediately forces `SAFE_NON_SHORT_FORM` and suppresses Reels/Shorts blocking.
  3. **Missing Browser Website Blocking:** Zero browser URL-bar inspection or domain blocklist exists (`Chrome`, `Brave`, `Firefox`, `Edge`).
- **Required Fix (Phase P1-B10.2D):** Redesign inspection to target active visible bounds (`isVisibleToUser`), version-resilient structural/view-ID matching scoped to active player viewport, Facebook Reels evaluation, and opt-in browser URL-bar domain blocking without reading messages, passwords, typed text, or browsing history.

### KI-003 `[?]` Fresh-Install Google Sign-In Configuration Applied — Device Verification Pending (P0)
- **Status Update (Phase P2.1C):**
  - `executing_google_web_client_id` in `app/src/main/res/values/google_auth.xml` is now configured with the official public Web OAuth Client ID (`584920958681-74m4o49vpe1n718cgs6vhjnt1qpjoluv.apps.googleusercontent.com`), matching the owner's Google Cloud Android OAuth client (`in.evorez.executing` + release SHA-1 `70:C7:A9:26:CD:E8:63:F1:F2:6A:84:B8:F6:63:03:C9:C9:F9:BB:9D`).
  - Credential Manager error handling, Drive consent/timeout mapping, `GoogleSignInScreen` Switch Account/Sign Out recovery, Mode B `PASSWORD_ENCRYPTED` preservation across restore, and post-commit media rollback cleanup are hardened and CI-tested.
- **Verification Needed:** **REAL GOOGLE LOGIN NOT YET DEVICE VERIFIED** and **LIVE DRIVE BACKUP NOT YET DEVICE VERIFIED** — owner must sign the official unsigned release APK offline with the release keystore and test Google Sign-In, Drive consent, auto-backup, and reinstall recovery on a physical phone. Note: `.qa` builds or Play App Signing require their own registered Android SHA-1 OAuth clients in Google Cloud Console.

### KI-004 `[ ]` Website-Level Domain Blocking Not Implemented (P0)
- **Status:** Missing completely. Requires consent-based Accessibility URL-bar reading for Chrome, Brave, Firefox, and Edge without VPN, custom DNS, TLS interception, or browsing-history storage, plus Google Play Accessibility policy review.

---

## 2. Runtime-Unverified Fixes & Post-Hardening Surfaces (`[?]`)

| ID | Area | Status | What Changed / Why Unverified | Verification Needed |
|---|---|---|---|---|
| KI-005 | Manual Timetable (`c899612`) | `[?]` | Deleted camera/gallery/crop/OCR (`TimetableImageProcessor`, `TimetableOcrBridge`); added manual slot editor (`CLASS`/`BREAK`/`LUNCH`), colors, copy-day, batch editing. | Physical QA: create/edit/duplicate weekly schedules, verify Calendar colors & class reminders. |
| KI-006 | System Bars & Edge-to-Edge (`c899612`) | `[?]` | Added `ConfigureEdgeToEdgeDialogWindow` for `FullScreenEditionPreview` & `ExecutingTimePickerDialog`; bypassed `EditionFloatingPillShell` `WindowInsetsCompat.CONSUMED` in Diary/Library/Cloud `Scaffold`/`TopAppBar`s via `rememberSafeAreaInsets()`; added distraction-free safe top padding; configured display cutout modes. | Physical QA on notched/punch-hole phones, gesture nav, 3-button nav, landscape, keyboard open, all 6 editions. |
| KI-007 | Premium Minimal Restoration (`c899612`) | `[?]` | Replaced bloated hero/banners with compact E-check heading, immediate ₹99/₹249/₹799/₹1,499 cards, minimal gold, collapsible benefits/comparison/previews/FAQ, and safe bottom CTA. | Physical QA on small (360dp) & tall screens to verify above-the-fold pricing and bottom bar spacing. |
| KI-008 | Digital Diary Media & Export (`8fd60e2`) | `[?]` | P1-B10.2B hardened PDF/PNG/TXT/MD export, FileProvider, URI read checks, and attachment encryption in unit tests. | Physical QA: voice recording (`RECORD_AUDIO`), stylus sketching, large photo/voice backups, RAM usage under heavy media. |
| KI-009 | Guided Routine Ambient & Reboot | `[?]` | Shares audio reliability concerns with KI-001; reboot recovery (`RECEIVE_BOOT_COMPLETED`) & exact alarms (`ReminderScheduler`) untested across OEM battery killers. | Physical QA on MIUI/OneUI/ColorOS/Pixel across reboot & Doze. |

---

## 3. Critical Data-Loss, Privacy, Security & Legal Risks

### Data-Loss Risks
1. **Unverified Live Device Drive Recovery (`P2.1C`):** Web OAuth Client ID is now configured and client backup/restore logic is unit-tested, but live `appDataFolder` round-trips, reinstall recovery, and Mode B password restoration have not yet been executed on a physical Android phone.
2. **Large Diary Media Backup Memory Pressure:** Diary photos, sketches, and voice notes are stored as encrypted app-private files included in backup manifests; backups exceeding tens of MB have not yet been stress-benchmarked on 2–3 GB RAM phones (`P1-C`).
3. **Production Keystore & R8 Mapping Loss:** Losing the official `in.evorez.executing` upload/release keystore or R8 `mapping.txt` permanently blocks Play Store updates or crash deobfuscation (`Phase 0`).

### Privacy & Security Risks
1. **Accessibility Service Abuse Surface (`P1-B10.2D` / `P4`):** Adding browser URL-bar inspection for Website Blocking increases Google Play Accessibility policy scrutiny. Must strictly avoid reading passwords, typed search queries, DMs, or retaining browsing history, and must present a prominent in-app consent disclosure + Play Console declaration video.
2. **No Server-Side Time / Integrity / Entitlement Verification (`P2.2` / `P2.3`):** All anti-cheat (clock skew detection, future completion guard, genuine XP) and entitlement states are currently client-local. Before paid Google Play Billing or competitive Leaderboards launch, server-side Play Integrity + receipt/token validation is mandatory.
3. **30-Book Library Commercial Copyright / IP Risk (`F-040` / `P4`):** Although summaries in `app/src/main/assets/library/books/*.json` are written as original educational syntheses (`LibraryRightsRegistry.kt`), reproducing 30 named commercial book titles & authors (e.g., *Atomic Habits*) for a commercial app carries trademark/copyright/nominative-fair-use review obligations prior to Play Store publication.

### Configuration & Infrastructure Blockers
1. **Missing Play App Signing SHA-1 (`P4`):** Production release SHA-1 (`70:C7:A9:26:CD:E8:63:F1:F2:6A:84:B8:F6:63:03:C9:C9:F9:BB:9D`) is registered for offline-signed release builds; Play App Signing SHA-1 must also be added before Play Store publication.
2. **Missing GitHub Production Signing Secrets** (`ANDROID_RELEASE_KEYSTORE_BASE64`, etc.) — `production_release` workflow fails closed by design; owner signs offline via `release-unsigned-offline.yml` or supplies secrets securely.
3. **No Server Infrastructure Provisioned** — Leaderboards (`P1-B10.6`), server-verified entitlements (`P2.3`), and server anti-cheat (`P2.2`) require backend hosting (Firebase/Supabase/Cloud Run) and explicit owner cost approval before activation.
