# EXECUTING — PRODUCTION & STORE RELEASE READINESS (V4)

**Product:** EXECUTING | **Company:** EVOREZ LABS | **Package:** `in.evorez.executing`  
**Protected Config:** `versionName = "1.0.0.3"` | `versionCode = 19` | `minSdk = 26` | `targetSdk = 35` | **Max Universal APK:** `50,000,000 bytes`  
**Verified Official Unsigned Release APK Baseline (`d659b31`):** `10,539,177 bytes` (~10.05 MiB, 78.9% headroom below 50 MB ceiling)

> **Executive Verdict: NOT READY FOR PRODUCTION LAUNCH.**  
> Core offline productivity (Habits, Tasks, Planner, Trackers, Insights, Diary, Library, Quotes, Programs, Ranks, Local Security) is substantially built and unit-tested (`494/494` Debug & Release on `c899612`/`d659b31`, `0` lint errors / `145` warnings; prior P1-B10.2B `8fd60e2` `497/497`). In Phase P2.1C, the official Web OAuth Client ID is configured and auth/Drive backup recovery tests are hardened, pending physical device verification on the offline-signed official release APK. **Production launch remains blocked** by P0 functional defects in Focus System 2.0 (ambient sounds & selective Reels/Shorts/website blocking), physical device verification of P2.1C Google Sign-In/Drive recovery, missing Google Play Billing (`P3`) & server entitlement validation (`P2.3`), uncompleted physical-device QA (`P1-C`), and Play Store legal/policy readiness (`P4`).

---

## 1. Readiness Gate Dashboard

| Gate | Phase | Current State | Blocker Details |
|---|---|---|---|
| **Build & Unit CI** | Phase 0 / P1 | `[x]` Verified (`d659b31`) | Run `51246108254` green (`494/494` Debug & Release, `0` lint errors, `145` warnings; Security Suites `Phase8` 12/12, `Phase9` 8/8, `Phase10` 7/7, `Phase11` 10/10). Official Unsigned Release APK (`10,539,177 bytes`) built cleanly. |
| **Manual Timetable / Insets / Premium** | P1-B10.2C | `[?]` Unverified on device | Implemented & CI-verified; requires owner physical-phone check. |
| **Focus Ambient & Selective Blocking** | P1-B10.2D | `[!]` **BLOCKER (P0)** | Ambient sounds broken (`AudioTrack` static loop); IG Reels & YT Shorts selective guard fails; website domain blocking missing. |
| **Google Sign-In & Drive Recovery** | P2.1C | `[?]` **Config & CI Verified / Device Pending** | Web Client ID configured in `google_auth.xml`; **REAL GOOGLE LOGIN NOT YET DEVICE VERIFIED** & **LIVE DRIVE BACKUP NOT YET DEVICE VERIFIED** (sign official release APK offline & test on physical phone). |
| **Security & Anti-Cheat** | P2.2 | `[~]` Local ready / Server pending | Local AES-GCM, Keystore, App Lock, clock-skew guard ready; server time & Play Integrity pending. |
| **Billing & Entitlements** | P2.3 / P3 | `[ ]` **BLOCKER (P1)** | Pricing catalog (`₹99/₹249/₹799/₹1,499`) ready; Google Play `BillingClient` & server receipt validation missing. |
| **Rewarded Ads (AdMob)** | P3 | `[ ]` Optional/P2 | AdMob SDK + UMP consent not integrated; Streak Shield works locally without ads. |
| **Global UI/UX Overhaul** | B11 | `[D]` Gated by owner | Must wait until functional feature phases conclude; requires explicit owner sign-off to start. |
| **Performance & Device QA** | P1-C | `[ ]` Not run | Needs physical testing (60/90/120Hz, low-RAM devices, clean/upgrade installs, reboot/alarms, permission revocation). |
| **Play Console & Legal** | P4 | `[ ]` Not started | Console registration, Privacy Policy, ToS, Account Deletion URL, Data Safety, Accessibility/FGS/ExactAlarm disclosures, 30-book IP review. |

---

## 2. Owner Configuration Dependencies (External to Code)

1. **Google Cloud Console (`GOOGLE_AUTH_SETUP.md`):**
   - Enable Google Drive API (`drive.appdata` scope).
   - Configure OAuth Consent Screen (App name, support email, privacy policy URL, test users while in Testing).
   - Create OAuth 2.0 **Web Client ID** and insert into `app/src/main/res/values/google_auth.xml` (`executing_google_web_client_id`).
   - Register **3 Android OAuth Clients** for `in.evorez.executing` (and `.qa` for QA testing) using exact SHA-1 fingerprints: QA keystore SHA-1, Production Upload/Release SHA-1, and Play App Signing SHA-1.
2. **Signing Keys (`Phase 0`):**
   - Maintain encrypted offline backup of `in.evorez.executing` release keystore (and v1.0.0.2 archive).
   - Either sign `release-unsigned-offline.yml` output locally or provision protected GitHub Secrets (`ANDROID_RELEASE_KEYSTORE_BASE64`, etc.).
3. **Google Play Console & Merchant Account (`P4`):**
   - Developer registration, identity & device verification, merchant/bank setup (for INR `₹99/₹249/₹799/₹1,499` billing), closed testing track compliance, and legal review of the 30-book Library catalog.
4. **Public Legal & Marketing Hosting (`P4` / `P5`):**
   - Host Privacy Policy, Terms of Service, and Account/Cloud Data Deletion page on `evorez.in` (or official domain).

---

## 3. Server-Dependent Features & Potential Paid Infrastructure

| Feature | Why Local-Only Fails | Potential Infrastructure | Free-Tier / Cost Notes |
|---|---|---|---|
| **Google Sign-In & Drive Backup (`P2.1C`)** | Auth tokens & user cloud storage | Google Cloud OAuth + Google Drive `appDataFolder` | **$0/mo** within Google OAuth & Drive API quotas (uses user's own Drive quota). |
| **Server-Verified Billing & Refunds (`P2.3`)** | Client purchase flags can be spoofed; refunds/revocations occur offline | Cloud Functions / Cloud Run + Play Developer API RTDN webhooks | Very low volume fits GCP/Firebase free tier initially; scales with active subscribers (pay-as-you-go). |
| **Play Integrity & Trusted Time (`P2.2`)** | Local device clock & APK state can be manipulated | Backend verification endpoint calling Play Integrity API | Standard Play Integrity API tier free up to daily quota; server hosting minimal until scale. |
| **Leaderboards (`P1-B10.6`)** | Google Drive `appDataFolder` is private per-user and **cannot** serve as a shared/anti-cheat leaderboard | PostgreSQL/Supabase or Firestore + server score validator | Free tiers (Supabase/Firebase Spark) have strict MAU/row/read caps & pause/throttle on overload; **do not activate paid infra without explicit owner approval**. |

---

## 4. Checklists for Launch Execution

### Mandatory Launch Checklist (Cannot Ship Production Without)
- [ ] Fix Focus Ambient Sound System (12 real sounds, reliable playback/looping/background FGS) (`P1-B10.2D`).
- [ ] Fix Selective Instagram Reels & YouTube Shorts blocking (`P1-B10.2D`).
- [ ] Implement opt-in Website Domain Blocking (Chrome/Brave/Firefox/Edge) (`P1-B10.2D`).
- [ ] Configure Google Cloud Web Client ID + Android SHA-1 OAuth clients & verify live Sign-In + Drive backup/restore (`P2.1C`).
- [ ] Implement Google Play Billing (`₹99`, `₹249`, `₹799`, `₹1,499`) + purchase restore + server-verified entitlements/refund handling (`P2.3`, `P3`).
- [ ] Integrate Play Integrity / server time checks where authoritative (`P2.2`).
- [ ] Complete Phase B11 Final Global UI/UX Owner Review across all 6 editions (`B11`).
- [ ] Complete Phase P1-C physical-device QA (clean install, v1.0.0.2 upgrade, Room migration, low-end RAM/battery/60-120Hz, APK <= 50 MB).
- [ ] Complete Phase P4 Play Console setup, Privacy Policy/ToS/Deletion URLs, Data Safety, Accessibility/ExactAlarm/FGS declarations, 30-book IP/copyright clearance, and signed AAB upload.

### Recommended Pre-Launch Checklist (Strongly Recommended)
- [ ] Complete Fitness & Workout module (`P1-B10.3`) if scheduled for v1.x launch.
- [ ] Complete Virtual Pets (`P1-B10.4`) or scope cleanly as post-launch milestone.
- [ ] Unify Personal Profile & Cosmetics (`P1-B10.5`) across all 6 editions.
- [ ] Integrate AdMob optional rewarded ads with UMP consent (`P3`) if launching ad-supported Streak Shield.
- [ ] Prepare Play Store branding assets & `evorez.in` product page (`P5`).

### Optional Post-Launch Checklist
- [ ] Global / Country / Friends Leaderboards (`P1-B10.6`) once backend budget & anti-cheat are owner-approved.
- [ ] Digital Diary proposed extras (audio trimming, offline transcription, advanced stationery/handwriting tools).
- [ ] Animated Flex Cards & extra cosmetic packs.
- [ ] Store ASO iteration, Reels marketing, retention analytics & regular content updates (`P6`).
