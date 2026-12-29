# Owner confirmation (sign-out) + P7 (Personalization) audit

Date: 2026-12-24 · Branch `arena/c10a585d-executing`

## 1. Sign-out → sign-in page: now verified, not merely reasoned

The owner reported on device: signing out lands **directly on the sign-in page**. That upgrades the
P1.1 checkpoint from "static verification, device run pending" to **verified**.

Why the code agrees: the auth gate is `sessionAuthenticated`
(`ExecutingAppShell.kt:1775`), and when it is false the only branch that composes is
`GoogleSignInScreen`. Combined with `signOut()` (`CloudAccountController.kt:1317`) — which cancels that
account's backup work, clears its credential store, invalidates the Drive token, deletes the cached
avatar, clears account metadata, cancels reminders, repaints widgets, then `lockDown()` and
`restartProcess()` — no name, photo, rank or score can survive.

Checklist line updated with the owner-confirmed note and the date.

## 2. P7 — Personalization: 20 done / 10 open (was 0/30)

### 7.1 Per-Habit Identity — 5 of 9

`HabitCustomizationCatalog` + `HabitAppearancePicker`: `EMOJI_CATEGORIES` with search, `ICON_OPTIONS`,
`COLOR_SWATCHES` on `HabitEntity.colorKey`, `customColorHex` HEX picker with recent-colour memory, and
a live `TaskIconTile` preview at the top of the sheet.

**Open:** icon backgrounds, custom gradients 💎, exclusive icon packs 💎, optional glow 💎 — none of
these four exist in the appearance model; the picker has exactly three tabs (Color / Emoji / Icon).

### 7.2 Launcher & Density — 8 of 10

`LauncherIconManager` with nine `activity-alias` entries (exactly one enabled) and a switcher card in
`DensityAndIconStudioCards`; Original, AMOLED (the "Obsidian" black icon), Crimson, Gold (the
"Champagne Gold" one) all real. Densities are real too: `CardDensity.COMPACT/COMFORTABLE/SPACIOUS` →
`ExecutingDensityTokens.forDensity` → `ExecutingTheme.kt:241`.

**Open:** *Platinum* — the shipped light/grey icons are Porcelain and Monochrome, neither is a platinum
metal treatment; *edition-matching icons* 💎 — icon choice is independent of the active edition.

### 7.3 Notifications — 7 of 11

`HabitEntity.reminderSoundUri` + `HabitSoundCatalog` (Default / Silent / Soft Bell / Zen Pulse, dynamic
channels capped at 8), custom device tone with persisted URI permission, `playPreview` for auditioning,
per-habit silent, quiet hours with a weekday mask (`PreferencesDataStore.kt:179-181,292`), and a single
gated morning summary alarm (code 300_005).

**Open:** *vibration patterns* — only one fixed waveform `createWaveform(0,450,350)` with a per-habit
on/off; *category-based sounds* — sound is per habit, not per category; *sound packs* 💎 — four bundled
tones, no pack concept; *important reminder exceptions* — nothing can bypass quiet hours.

## Method

Section-sliced P7 edit (P7 → P8 boundary), 20/20 applied, diff→phase map: **0 ticks outside P7**.
Header recomputed from the census: 20 + 10 = 30 ✓.

`preflight.py` PASS · totals **230 done / 400 open / 9 cancelled**.
Not compiled: no JDK in sandbox; docs-only.
