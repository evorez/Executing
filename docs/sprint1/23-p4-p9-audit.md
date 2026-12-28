# P4 (Widgets) & P9 (Insights) — source walk + ratings

Date: 2026-12-24 · Branch: `arena/c10a585d-executing`
Rule in force: **no tick without `path:line` evidence.** Open items keep a written reason.

Result: **P4 → 20 done / 7 open** (was 0/27) · **P9 → 14 done / 8 open** (was 0/22).
Roadmap totals move from 117 → **151 done**, 479 open, 9 cancelled.

---

## P4 — Widget Overhaul

### Built (evidence)

| Item | Evidence |
|---|---|
| Proper launcher previews | all 11 `res/xml/widget_*_info.xml` carry `android:previewImage`; 20 preview drawables in `res/drawable` |
| Accurate in-app previews | `widget/LauncherWidgetPreviewComponents.kt` (1,801 lines) |
| Responsive layouts | `LauncherWidgetSizeTier.resolveFromDpSize` + `targetCellWidth/Height` |
| Resize support | every provider: `resizeMode="horizontal|vertical"` + `minResizeWidth/Height` |
| Privacy states | `LauncherWidgetPrivacyPolicy.resolveHideDetails` → `hideDetails`, 6 render call sites |
| Automatic refresh | `WidgetRefresher.refreshAll` (`widget/ExecutingWidgets.kt:243`), 23 call sites |
| Account isolation | `ExecutingDatabase.getInstance` → `AccountWorkspace.databaseName()`, so only the signed-in account's DB |
| Theme consistency | `LauncherWidgetAppearanceMode.FOLLOW_APP` + 6 edition gallery widgets |
| Battery optimization | `updatePeriodMillis="86400000"`, no in-widget polling loop |
| Contribution grid | `DisciplineHeatmapGrid` + palette `GREEN` |
| Seven-row accuracy | `cellCount = weeks * 7`, ISO Mon→Sun (`ExecutingWidgets.kt:2416`) |
| Intensity levels | per-cell 0..1 fraction → 0..100 encoded bands |
| Custom accents | palette `ACCENT` follows app accent |
| Transparent background | `LauncherWidgetOpacityPreset.TRANSPARENT` (0.0f) + opacity slider |
| AMOLED background | `BaseAppearance.AMOLED` → dark (`LauncherWidgetVisualRenderer.kt:81`) |
| 12/26/52-week views | `LauncherHeatmapRange` W12/W26/W52 + AUTO |
| Individual habit heatmap | `config.heatmapHabitId` |
| Overall activity heatmap | same widget, `heatmapHabitId = null` |
| Insights linkage | widget and Insights share `DisciplineHeatmapGrid.datesFor` |
| Configurable settings | `HomescreenWidgetsSettingsScreen` + `ExecutingWidgetConfigureActivity` + `widgetFeatures="reconfigurable"` |

### Open (real reasons)

1. **29 types audit** — the app actually ships **11** providers (6 edition gallery + checklist, daily progress, top priorities, quick focus, quick inbox). The "29" in the roadmap is not backed by the manifest; need an owner decision whether 29 is a target.
2. **No white placeholders** — a visual claim; cannot be certified without a device screenshot.
3. **Interactive home-screen checks (×4)** — `grep` finds **zero** `PendingIntent`/custom action constants in `widget/`. Widgets only open the app via `deepLinkIntent(context, route)`; the manifest declares no widget action besides `APPWIDGET_UPDATE` / `APPWIDGET_CONFIGURE`. Ticking those would have been a lie.
4. **Compact completed states** — density exists (`COMPACT/AUTO/DETAILED`) but there is no completed-specific collapsed layout.

---

## P9 — Intelligent Insights

### Built (evidence)

| Item | Evidence |
|---|---|
| Weekly comparison | `VsPastYouEngine` `WEEK_OVER_WEEK` (previous week via `firstDayOfWeek`) |
| Monthly comparison | `MONTH_OVER_MONTH`, using previous month's real length |
| Consistency improvement | metric `consistency` (`VsPastYouEngine.kt:133`) |
| Focus time comparison | metric `focus_minutes` (`:148`) |
| Historical charts | Aura Insights sparkline + 30-day heatmap (`AuraScreens.kt:2932`), `MochiClayWeeklyChart` (weekly bars) |
| Offline risk detection | `AtRiskHabitEngine` is pure local computation over logs, no network path |
| Declining consistency | 7-day rate vs 21-day baseline reason |
| Missed schedules | consecutive-miss reason ("Missed N scheduled days in a row") |
| Streak risk warnings | streak-fragility reason ("N-day streak open today") |
| 7-day inactivity detection | `ComebackEngine.WELCOME_BACK_MIN_INACTIVE_DAYS = 7` |
| Continue existing routine | `WelcomeBackAction.CONTINUE` → `resolveWelcomeBack` |
| Fresh Start | `WelcomeBackAction.FRESH_START` → `resolveWelcomeBack` |
| Start Small | `simplifyCandidates` / `simplifyCandidateHabitIds` |
| Preserve historical data | suggestion message states "All past history stays intact"; no delete path in it |

### Open (real reasons)

1. **Yesterday comparison** — `VsPastYouEngine` has only `WEEK_OVER_WEEK` and `MONTH_OVER_MONTH`. No day window.
2. **Yearly comparison** — same reason; no year window.
3. **Custom periods 💎** — no arbitrary start/end window API.
4. **Increasing skips** — the engine counts *misses*, not skip events; skip tracking does not exist separately.
5. **Recovery suggestions** — at-risk output is *reasons*; no suggested action per habit.
6. **Advanced analysis 💎** — premium tier not built.
7. **Friendly welcome screen** — logic + `welcomeBackSuggestion: StateFlow` exist in `ExecutingViewModel:424-446`, but **no screen consumes it** (grep across `ui/` finds only the ViewModel). Backend without a face.
8. **Respect widget activity** — inactivity is measured from genuine foreground visits; widget-only usage does not count as activity. Arguably correct, but the roadmap line asks the opposite, so it stays open pending a decision.

---

## Method note (P8 lesson applied)

Checklist edits are **section-sliced** (`index("## … P4 …")` → `index("## … P5 …")`) and then verified by mapping every diff hunk back to its phase. This run: 13 hunks, **0 ticks outside P4/P9**. The P8 run had exactly one such leak (P5 "Lockscreen controls"), which is why this check is now mandatory before commit.

Also caught here: the first header arithmetic said `18 done / 9 open`, while the checkbox census said `20 done / 7 open`. The census wins — header corrected. This is the same class of error as the original "journal 0": a number stated before it was counted.

## Verification

- `scripts/preflight.py` → PASS
- `scripts/strings_audit.py` → exit 0
- `scripts/roadmap_status.py --write` → `docs/ROADMAP-STATUS.md` (P4 20/7, P9 14/8, total 151/479/9)
- Not compiled: no JDK in this sandbox; this batch is docs-only, no Kotlin touched.
