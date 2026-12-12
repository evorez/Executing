# EXECUTING architecture

## Layers

| Layer | Package | Owns |
|-------|---------|------|
| Data | `Com.Evorez.executing.data` | Room entities/DAO, repositories, DataStore settings, backup codec |
| Domain | `Com.Evorez.executing.core` | Pure Kotlin: dates, habit math, score, discipline, report text, JSON |
| UI | `Com.Evorez.executing.ui.*` | Compose screens, components, theme tokens, motion |
| Platform | `reminders`, `security`, `widget` | Alarm broadcasts, PIN hashing, Glance widget |

## Rules

1. **`core` stays Android-free** except for pure math/type imports. Anything that needs a
   `Context`, Room or DataStore belongs in `data` or a platform package.
2. **Writes go through repositories.** Screens may observe flows from the DAO, but every
   mutation (`setHabitLog`, `toggleTask`, `moveTimeBlock`, `addFocusMinutes`, …) is a repository
   method so validation, sorting and backup semantics stay in one place.
3. **Theme values come from tokens.** `EvoTokens` holds the palette and geometry;
   `ExecutingTokens` resolves them per theme and exposes semantic roles (`accent`, `card`,
   `hairline`, `elevation`). Screens must not introduce one-off colours or radii.
4. **Settings are split by meaning.** Behavioural settings (reminders, water goal, focus minutes)
   live in `SettingsRepository`; visual preferences (theme, accent, font) live in the
   versioned `UiSettings` blob. Both are included in backups.
5. **No network, no account, no analytics.** The manifest declares no `INTERNET` permission.
   Sharing uses the system sheet; update checks open the browser.

## Known boundaries still to tighten

- `HomeScreen`, `HabitsScreen` and `PlannerScreen` still observe DAO flows directly. Reads are
  safe, but a future `ObserveHome`/`ObservePlanner` repository surface would let those screens
  be tested without a database.
- `ReviewScreen` is large (~1.2k lines) and mixes week, month and goal concerns behind
  `statsPage`; splitting it by section is the next safe refactor.
