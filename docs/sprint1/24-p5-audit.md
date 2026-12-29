# P5 (Universal Focus) — source walk + rating

Date: 2026-12-24 · Branch `arena/c10a585d-executing`
Rule: every tick carries `path:line`. Open items carry a written reason.

Result: **29 done / 8 open** (was 1 done, of which 16 items were marked "built, unverified" by the owner and 20 had no annotation at all).

---

## Built (verified)

| Area | Evidence |
|---|---|
| Dedicated Focus tab | `Routes.FOCUS` → `FocusScreen` (`ExecutingAppShell.kt:537`) |
| Countdown / Stopwatch / Pomodoro | `FocusModeType` = STOPWATCH, COUNTDOWN, POMODORO (`Models.kt:60-64`); `FocusTimerEngine` branches on all three |
| Deep Work / Study / Gym / Sleep profiles | `FocusProfilesCatalog.BUILT_IN_PROFILES` — `deep_work` (50/10/20, brown noise), `study`, `reading`, `sleep_wind_down`, `coding`, `exam_mode`, `gym`, `creative_work` |
| Scheduled Focus | `FocusScheduleRule` + `ReminderScheduler.TYPE_FOCUS_SCHEDULE` (alarm code 800_002) arms it |
| Custom durations | Profile editor writes any `durationMinutes`, short/long break, cycle count (`FocusSheetsAndDialogs.kt:500-530`) |
| Focus history | `FocusSession` rows via `focusSessionDao().getAllSessions()`, included in backups |
| Background session recovery | `FocusSessionCoordinator.recoverOnStart` called from `ensureFocusRecoveryOnStart` (`ExecutingViewModel.kt:2257`) |
| Shield entry | Per-profile blocker config + shield card in `FeatureDiscoveryCatalog` |
| Interactive demonstration | "Show Shield Preview" / "Simulate Return to Focus" (`FeatureDiscoveryCatalog.kt:483`) |
| Actual app blocking (💎) | `FocusAccessibilityGuardService : AccessibilityService` (`platform/focus/FocusAccessibilityGuardService.kt:39`) |
| Reels blocking | reel view ids in the same service (`reel_recycler`, `reel_player_page_container`) |
| Shorts blocking | `YOUTUBE_SHORTS_VIEW_TOKENS` (`shorts_player`, `shorts_container`) |
| Custom allowlist | `FocusAppRestrictionConfig.allowedPackages` (`FocusModels.kt:198`) |
| App opening limits | `limitMinutesFor(dayOfWeek)` + opening counts in `FocusUsageEngine` |
| Intentional opening confirmation | `allowIntentionalOpening` + `customDelaySeconds` hold-to-open |
| Strict Mode | `FocusBlockerMode.STRICT` — "locks out blocked apps… deliberate hold-to-exit" |
| Emergency exit | `onTriggerEmergencyExit` (`FocusScreen.kt:1480`, `FocusProtectionSheets.kt:321`) |
| Permission audit | `FocusCapabilities.snapshot()` → usage-access / overlay / accessibility state |
| QS Focus tile (💎) | `platform/focus/FocusTileService`, manifest `QS_TILE`, premium-gated with an honest upsell instead of a dead tile |
| Start / stop without opening app | `FocusSessionCoordinator.toggleFromTile` |
| Notification actions | Pause / +5m / End (`FocusForegroundService.kt:337-339`) |
| Focus widget sync | `WidgetRefresher.refreshForDomains(..., FOCUS)` at `FocusSessionCoordinator.kt:163,252,333` |

## Open (real reasons)

1. **Daily Focus target** — searched `dailyFocusTarget`, `focusTarget`, `focusGoal`, `targetMinutes`, `goalMinutes`: no hits in domain or preferences.
2. **Focus heatmap** — the engine *builds* cells (`FocusTimerEngine.buildFocusHeatmap`, `:759`, `FocusHeatmapCell`), but `FocusHeatmapCell` appears in `ui/` only as an unused import (`FocusScreen.kt:103`). Data produced, never drawn.
3. **Ambient sounds 💎** — `FocusAmbientSound` + per-profile `ambientVolume` are modelled and persisted, but no audio engine plays them (only `ExecutingSoundEngine` haptics and `VoiceJournalPlayer` exist).
4. **Website blocking 💎** — no `VpnService`, no DNS filter, no web-view interception anywhere in `platform/`.
5. **Screen-time reminders** — `buildScreenTimeInsights` produces insights, but no alarm/notification nudges off them.
6. **Play policy compliance** — mentioned only inside roadmap/owner docs; no compliance artifact (accessibility-service justification, Play Console declaration) in the repo.
7. **Long-press settings** — `FocusTileService` has no `onLongClick` handler.
8. **Lockscreen controls** — no `MediaSession`/media-style notification; the foreground notification is not a lockscreen control surface.

## Method

Section-sliced replace (P5 boundary → P6 boundary), 28/28 applied, then a diff→phase map confirmed **0 ticks outside P5**. The header "1 done / 37 items" was recomputed from the checkbox census: 29 done + 8 open = 37 ✓.

`preflight.py` PASS. Totals: **179 done / 451 open / 9 cancelled**.
Not compiled: no JDK in sandbox; docs-only batch.
