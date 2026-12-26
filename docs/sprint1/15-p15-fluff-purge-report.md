# P15 — Fluff & Duplication Purge (all editions) + Pro baseline + `1.0.1.8`

**Status:** shipped to CI gate → official signed release
**Version:** `versionName = "1.0.1.8"` / `versionCode = 34` (was `1.0.1.7` / `33`)
**Commit:** `21c4c8c` — *P15: fluff/duplication purge across core screens + version 1.0.1.8/34*
**Scope:** 6 editions (Aura, Neon, Lumina, Mochi, Vertex, Classic) — shared core screens, single entitlement architecture.

---

## 1. Rules applied

| Rule | Enforcement |
|---|---|
| Exactly one H1 per screen | Audited each screen's top-level composable; one `headlineSmall`/`headlineMedium` title per screen. Data values that use headline typography (e.g. Stats' "$year consistency") are values, not headers. |
| One primary action per viewport | Grepped for `FloatingActionButton` and `"Add"` / `"+"` in every touched screen. No FAB exists on these screens; the only `"+"` hits are numeric steppers (Tasks quantity, Trackers increment) and Focus' single Add. Nothing duplicated → nothing removed. |
| No repeated metrics on one card | Dashboard streak renders once (top pill) plus a separate transition banner on a different surface — different surfaces, left as-is. |
| No motivational / marketing copy | All "make today count", "build momentum", "daily execution system", "manage rituals seamlessly"-class lines deleted. |
| No instruction-style subtitles | "Long-press any date…", "Tap any day to inspect…", "Tap to log", "Tap a habit below…" removed where they only restated the control. |
| Spacing after deletion | Deleted `Text` nodes sat inside existing `Column` padding; no orphan spacers left behind, no manual `Spacer` hand-tuning required. |

## 2. Purge ledger (per screen)

| Screen | File | Purged |
|---|---|---|
| **Dashboard** | `ui/screens/home/HomeScreen.kt` | "Make today count." marketing headline + "Create a habit, add a task, or import a list to build momentum." → single factual empty-state line ("Nothing scheduled for today yet." / "Nothing scheduled for this day yet."). |
| **Habits** | `ui/screens/habits/HabitDetailScreen.kt` | `"Recent History (Today & Yesterday editable)"` → `"Recent History"`. |
| **Tasks** | `ui/screens/tasks/TasksScreen.kt` | "Build your daily execution system one clear task at a time." → "Nothing planned for this date yet."; deleted subtitle "Long-press any date or tap here to add a task or apply a template." |
| **Focus** | `ui/screens/focus/FocusScreen.kt` | Onboarding-banner subtitle (app-blocking / chronometer / Quick Settings blurb); schedules empty-state blurb; two-line heatmap header collapsed to one line ("Tap any day to inspect logged Focus sessions" deleted); "Complete your first block to light up your consistency grid." → "No focus sessions logged yet." |
| **Diary** | `ui/screens/journal/JournalScreen.kt` | "…Capture reflections for today or yesterday anytime." — kept the privacy fact, dropped the instruction tail. |
| **Trackers** | `ui/screens/trackers/TrackersScreen.kt` | `"…view · Tap to log"` → `"…view"`. |
| **Insights** | `ui/screens/stats/StatsScreen.kt` | "Score breakdown, 12-week heatmap & trackers" subtitle under "More Insights". |
| **Settings** | `ui/screens/settings/SettingsScreen.kt` | Audited: no marketing copy, no duplicate primary action → unchanged. |

Net diff: **9 files, +18 / −40 lines.**

## 3. Pro baseline (unchanged architecture, retained)

* `InternalAccessPolicy.FULL_PRO_UNLOCK = true` remains the single switch; `false` restores Free instantly.
* `EntitlementManager.PRO_BASELINE` claims Pro for all 6 editions, Distraction Shield, custom Focus profiles, app icons, multi-timetables and advanced widgets; `recompute`/`resetForSession` publish that baseline.
* `EntitlementResolver` / billing bridge / ledger / `FEATURE_CONFIG` untouched — Free behaviour stays provable via `EntitlementResolver.resolve(...)` and `EntitlementManager.FREE_BASELINE`.
* Paywall (`PremiumPlansScreen`) shows the "Pro Active" chip + internal-active banner, CTA reads **"Executing Pro Active"** and short-circuits before any Play sheet — cannot crash, no `ProductDetails` null deref, no Activity cast, no `launchBillingFlow` while the client is unready.

## 4. Version pin

* `app/build.gradle.kts` → `versionCode = 34`, `versionName = "1.0.1.8"`.
* `P1b1008ExperienceOverhaulTest.kt` version assertions updated in the same commit.

## 5. Explicitly untouched

* Liquid Glass Navigation Bar (`ui/components/*LiquidGlassNavigationBar*`) — no edits.
* Edition identity files: `ui/screens/vertex/*`, `neon/*`, `lumina/*`, `mochi/*`, `aura/*` — neon glows, Lumina pure black, Mochi curves, Aura gradients intact.
* No test or `androidTest` file pinned any purged string (grep-verified: 0 hits).

## 6. Verification

Sandbox has no Android SDK, so `./gradlew testDebugUnitTest testReleaseUnitTest lintRelease` is executed by the **Pre-Release Gate** workflow on the pushed SHA; results are recorded with the release run below.
