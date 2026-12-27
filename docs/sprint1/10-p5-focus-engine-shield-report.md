# P5 — Universal Focus Engine & Distraction Shield

Version **1.0.1.3 (versionCode 29)** · branch `arena/cf5b18be-executing`

> Requested version was `1.0.0.9 / 25`; that is older than the shipped `1.0.1.2 / 28`, and
> `versionCode` must strictly increase, so this build is `1.0.1.3 / 29`.

## 0. What the codebase scan found

The Focus stack is **already implemented** — this sprint was a gap-fill, not a from-scratch build.
Verified by reading the code (file:line references are to the commit named below):

| P5 requirement | Where it already lives |
|---|---|
| Pomodoro / Countdown / Stopwatch | `domain/model/FocusModels.kt:FocusModeType`, `FocusScreen.kt` (mode chips, phase handling), `domain/engine/FocusTimerEngine.kt` |
| Circular ring + time + tick | `FocusScreen.kt` (ring progress ~L489, `Canvas` ring ~L1636) |
| Quick duration pills 15/25/45/60/90 + custom | `FocusScreen.kt` (`presets` from `focusCustomPresetsCsv`, default `15,25,45,60,90`) |
| Profiles: Deep Work, Study, Gym, Sleep (+Reading, Coding, Exam, Creative) | `FocusTimerEngine.kt` built-in catalog, `FocusProfilesCatalog` |
| Foreground service + live countdown notification + Pause/Stop | `platform/focus/FocusForegroundService.kt` (notification id 9001, `ACTION_START`, ticker + monitor) |
| Session survives background/cfg change/reboot | `FocusSessionCoordinator.startOrResume` + `recoverOnStart`, `FocusTimerEngine.computeResilientElapsedMillis` (epoch + elapsedRealtime anchors persisted in DataStore) |
| UsageStats / Accessibility detection | `domain/engine/FocusUsageEngine.kt`, `platform/focus/FocusAccessibilityGuardService.kt`, `FocusUsageSyncWorker` |
| Searchable app selector + presets | `FocusSheetsAndDialogs.kt` profile editor (`Search installed apps`, `FocusDistractionCategory`) |
| "Open [App]?" overlay, X/Max opens, grace, "Nevermind, Stay Focused", strict hold-to-exit | `platform/focus/FocusShieldActivity.kt` (`FocusShieldContent`), `FocusProtectionRuntime` |
| Daily open limits + cooldowns | `FocusUsageEngine` `maxDailyOpenings`, `FocusProtectionRuntime` allowances/cooldowns, `FocusProtectionSheets` limit editor |
| Quick Settings tile | `platform/focus/FocusTileService.kt` (`FocusSessionCoordinator.toggleFromTile`) |

**Genuinely missing, and fixed here:** (1) entitlement gating, (2) any residual audio code.

## 1. CHANGE 4 — entitlement gating (the real gap)

Nothing in the Focus stack consulted `EntitlementManager`; every user got every feature.

New `domain/entitlement/FocusPremiumPolicy.kt` — reads **only** `EntitlementManager`:

| Gate | Free | Pro |
|---|---|---|
| `canUseDistractionShield()` | ✗ (timer + reminders only) | ✓ |
| `canCreateCustomProfiles()` | ✗ (built-in Deep Work stays usable) | ✓ |
| `canUseQuickTile()` | ✗ | ✓ |

Enforcement points (defence in depth, no path can bypass):

1. `FocusProtectionRuntime.evaluateInterventionForSession()` — the gated wrapper used by the
   Accessibility guard and the foreground usage monitor; Free always yields `ALLOW`, so a Free
   workspace is never blocked or interrupted.
2. `FocusProtectionRuntime.dispatchIntervention()` — early return for Free (covers shield intents
   from any other caller).
3. `FocusShieldActivity.onCreate` — a stale shield intent dismisses itself instead of rendering.
4. `FocusTileService` — Free tile is `STATE_UNAVAILABLE` with subtitle
   `Executing Pro · Tap to upgrade`; tapping opens the in-app Focus page.
5. `FocusScreen` — the protection sheet, the profile editor and "create profile" all route to
   `FocusProUpsellDialog` for Free users.

The pure `evaluatePackageIntervention()` deliberately keeps its old signature so the nine existing
unit-test call sites keep testing decision logic without an entitlement fixture.

Upsell dialog copy is honest: no trial, no price, no purchase button (Play Billing is not wired in
this build — same rule as `PremiumPlansScreen`), and it states what stays free.

## 2. Ambient audio — permanently removed

The rule says ambient sounds are eliminated, but the engine was still live:

- Deleted `platform/focus/FocusAmbientAudioEngine.kt` (MediaPlayer/AudioTrack synthesis).
- Removed playback sync from `FocusForegroundService`, `stop()` calls from `FocusSessionCoordinator`,
  the `FocusAmbientSoundSheet`, the sound pill on the timer (protection pill is now full width), and
  the ambient section of the profile editor.
- `FocusProfile.ambientSound/ambientVolume` and `activeFocusAmbientSound` fields are kept **only** so
  previously serialized profiles/settings still decode; nothing reads them for playback (the Focus
  screen pins the value to `NONE`).
- `P1b1004FocusAndBackupTest` now asserts the engine file does not exist and that no source under
  `platform/focus` references `MediaPlayer`/`AudioTrack`.

## 3. Invariants respected

- Liquid Glass navigation bar: untouched (no changes under `ui/navigation`).
- In-process workspace switching: untouched; no service in this change reads the DB directly.
- Account isolation / Room / Cloud Backup: untouched (no schema change, no prefs migration).
- Theme: every new surface (upsell dialog, tile subtitle) uses `ExecutingTheme.colors` tokens —
  Base Light Sapphire `#007AFF`, AMOLED black, editions unchanged.

## 4. Verification

- Parallel gate (`lintRelease`, `testDebugUnitTest`, `testReleaseUnitTest`) — run link posted in chat.
- Version pin updated in `P1b1008ExperienceOverhaulTest` (`29` / `1.0.1.3`).

## 5. Physical-device checklist

**Focus timer**
1. Focus tab → Pomodoro: start 25m, lock the phone, wait 1 min, unlock → ring/time still correct.
2. Rotate the device and background the app during a session → session and notification persist.
3. Notification: Pause → timer stops advancing; Resume → continues; Stop → session finalises and
   appears in session history.
4. Countdown with a custom pill (15m) and Stopwatch (counts up, no ring depletion) both complete and
   fire the completion feedback.
5. Reboot the phone mid-session → reopen the app: session state is recovered from Room/DataStore.

**Distraction Shield (Pro required for blocking)**
6. Free account: tap the shield pill → upsell dialog, nothing blocked, no crash.
7. Pro account: enable Accessibility Guard + Usage Access, block Instagram in the Deep Work profile,
   start Focus, then open Instagram → "Open Instagram?" overlay with `X/5 opens today`.
8. Primary CTA → app opens and a 5-minute grace window is granted (opening it again inside the
   window does not re-prompt).
9. Secondary CTA → returns to the app's focus surface / home, blocked app stays behind.
10. Set a daily open limit of 2, use both opens → the third attempt shows the limit state with no
    grace CTA.
11. Strict mode profile → grace CTA is absent; the hold-4-seconds emergency exit is the only way out.

**Quick Settings tile**
12. Pro: add "Executing Focus" tile → tap starts a session, tile turns active with countdown; tap
    again pauses. State matches the in-app Focus screen within one refresh.
13. Free: tile shows "Executing Pro · Tap to upgrade" and opens the app instead of starting.

**Regressions**
14. Sign in / sign out still complete without a process kill (v1.0.1.2 behaviour).
15. No ambient/volume affordance appears anywhere in Focus.
16. AMOLED + one non-Classic edition: upsell dialog, tile and shield readable, no light-only colours.
