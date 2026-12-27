# P4 — Widget Overhaul + Discipline Heatmap #30

Version **1.0.1.4 (versionCode 30)** · branch `arena/cf5b18be-executing`

## 1. Audit result — what already existed (not rebuilt)

The widget stack is mature; P4 was an audit-plus-gap-fill, exactly like P5.

| Area | Already implemented |
|---|---|
| Widget catalog | 30 `UniversalWidgetKind` families (Aura, Mochi, Vertex, Neon, Lumina, Classic, Goals, Journal, Streaks, `DISCIPLINE_HEATMAP`, `VS_PAST_YOU`) in `UniversalWidgetModels.kt`, plus 11 `GlanceAppWidgetReceiver`s in the manifest |
| Launcher previews | every `res/xml/widget_*_info.xml` sets `previewImage`, min/resize bounds, `targetCellWidth/Height`, `widgetFeatures="reconfigurable"`; in-app gallery previews live in `LauncherWidgetPreviewComponents.kt` |
| Configure flow | `ExecutingWidgetConfigureActivity` (1586 lines): per-widget options, App Lock gate, live preview |
| Interaction | one-tap habit/task completion, tracker +/- and quick actions in `ExecutingWidgets.kt`, all writing through the bound workspace |
| Refresh | `WidgetRefreshScheduler` (midnight + immediate), `WidgetRefreshDomain`, battery-conscious `updatePeriodMillis=86400000` |
| Signed-out privacy | `loadUniversalGlanceSnapshot` returns an empty snapshot **before any Room query** when `!SessionWorkspaceBinder.isBound(context)`; `MOCHI_QUICK_FOCUS` never touches Room at all |
| App Lock privacy | `LauncherWidgetPrivacyPolicy.resolveHideDetails` already forces masking when `appLockEnabled`, with a per-widget override plus `hideSensitiveWidgets`; journal previews additionally respect `canShowJournalPreviews()` |
| Entitlement | `WidgetCustomizationPolicy` (Premium edit mode) driven only by `EntitlementManager`; `PRODUCTION_ENFORCED` sets `enforceWidgetCustomizationLock = true` |

## 2. What was actually missing, and what changed

### 2.1 Discipline Heatmap #30 was a fixed 28-day grid → real GitHub grid

- **New** `DisciplineHeatmapGrid` (in `LauncherWidgetModels.kt`): ISO-week column math
  (Mon → Sun rows, last column = current week, contiguous dates, future cells empty). The Insights
  heatmap and the widget now share the same date→cell mapping, so they cannot disagree.
- **New** `LauncherHeatmapRange`: 12 / 26 / 52 weeks with `AUTO (0)` deriving 8 / 12 / 26 columns
  from the widget's width, so compact widgets stay readable.
- **New** `LauncherHeatmapPalette`: Sapphire accent (default), contribution green, high-contrast mono.
- **New** `LauncherWidgetConfig` fields: `heatmapRangeWeeks`, `heatmapPaletteKey`, `heatmapHabitId`
  (`null` = overall discipline, otherwise a single habit's completion grid). Defaults only, so
  previously serialized widget configs still decode.
- `LauncherWidgetVisualRenderer.renderHeatmapBitmap` rewritten as a 7-row × N-week grid with
  width/height cell fitting, per-palette base colour, 4 intensity steps + empty track, and a cache
  key that includes weeks/palette.
- `GlanceDisciplineHeatmapContent` now builds fractions from `DisciplineHeatmapGrid.datesFor(...)`
  (per habit or overall), passes the configured range/palette and labels the header with the range
  (`12W` / `26W` / `52W`) or the habit name.

### 2.2 Account switch left the previous account's widgets on the launcher

`SessionWorkspaceBinder.bindAccount` closed the Room instances but did not repaint widgets. It now
calls `WidgetRefreshScheduler.requestImmediateRefresh` after the pointer moves, so Account A's
habits/tasks/streaks can never linger after switching to Account B.

### 2.3 Tests (CHANGE 5)

New `P4WidgetHeatmapPrivacyEntitlementTest` (7 tests):
App Lock masking precedence and journal masking; per-widget override behaviour; 7-row weekday
mapping with today's cell identity and future-cell count; 12/26/52-week windows (size, contiguity,
Monday alignment); width-adaptive + explicit range resolution; palette/range normalization; Free vs
Pro widget customization with graceful downgrade (and the production enforcement flag).

## 3. Files modified

```
app/build.gradle.kts                                               version 1.0.1.4 / 30
app/src/main/java/.../data/workspace/SessionWorkspaceBinder.kt     widget repaint on account switch
app/src/main/java/.../widget/ExecutingWidgets.kt                   heatmap #30 content (grid + range + palette + habit)
app/src/main/java/.../widget/LauncherWidgetModels.kt               range/palette enums, grid math, config fields
app/src/main/java/.../widget/LauncherWidgetVisualRenderer.kt       7×N heatmap renderer
app/src/test/java/.../P1b1008ExperienceOverhaulTest.kt             version pin 30 / 1.0.1.4
app/src/test/java/.../P4WidgetHeatmapPrivacyEntitlementTest.kt     new: privacy, grid math, entitlement
```

## 4. Verification

- Parallel gate **51816802909 = success 3/3** (`lintRelease`, `testDebugUnitTest`,
  `testReleaseUnitTest`) after two infrastructure-only re-runs (dependency-resolution timeouts).
- Fast-forward `arena/bce92a81-executing`, no force, 0 behind.
- Signed dispatch via `release-official-signed.yml` — link in chat.

## 5. Physical-device widget checklist

**Heatmap #30**

1. Place Discipline Heatmap at 4×2 → grid shows 7 weekday rows; today's cell sits in the last
   column at the correct weekday row; future days of this week are empty.
2. Resize narrow → columns drop to 8 (`AUTO`); resize wide → up to 26. Set 52 weeks in config →
   cells shrink but stay square and never overlap.
3. Switch palette accent → green → mono; switch surface Light / AMOLED black / transparent with
   no text clipping.
4. Set a habit in the heatmap mode → only that habit's completed days light up, header shows its name.
5. Compare the same period with Insights → same dates are lit in both.

**Privacy / account**

6. Enable App Lock → every placed widget masks habit/task/journal titles immediately; disabling it
   restores them.
7. Sign out → all widgets show the locked/empty state with **zero** titles, and tapping opens Sign In.
8. Sign in as Account B → widgets repaint with B's data; switching back to A restores A's.

**Interaction + entitlement**

9. One-tap complete a habit, a task and a top priority from the launcher → the widget updates
   instantly and the app shows the same state.
10. Numeric tracker +/- → value and streak update without opening the app.
11. Free account: widgets render read-only, edit/customize shows the Pro upsell; Pro account gets
    full customization. Dropping Pro → widgets keep rendering, only customization locks.
12. Midnight / manual timezone change → daily widget content rolls over without stale data.
