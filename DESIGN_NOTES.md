# EXECUTING — current design notes

## Architecture

- **Offline contract:** no `INTERNET` permission, analytics, paid assets, remote fonts or runtime downloads. Update checks hand off to an external browser only when the user taps them.
- **Storage:** Room remains the ledger source of truth. Preferences DataStore holds legacy settings and the versioned `ui_settings_json` visual preferences; neither is reset when the Room schema changes.
- **Visual settings:** `UiSettings` now contains only schema version, theme, legacy accent value, font family, 50%–200% scale and Home widget order/visibility. Unknown keys from older backups are ignored by `LedgerJson`, so removing obsolete visual options does not block imports.
- **Opaque surfaces:** `EvoCard` and the shared `opaqueSurface` modifier paint fully opaque theme tokens with a 1dp hairline. Cards, date controls, stat tiles and empty states do not capture or sample the content behind them. The floating bottom navigation is the one deliberate exception.
- **Navigation:** the floating pill is permanent except while the IME is visible. Its only renderer is the independent MeeTube-style Glassy Glass implementation in `MeeTubeBottomNavigation.kt`: the normal page is recorded as a backdrop, frosted and lightly refracted on API 31+, with a swollen clear optical lens during taps/drags on API 33+. Older versions and reduced-motion mode keep the same tabs with an opaque/near-opaque capsule and simpler transitions. Back always routes non-Home destinations Home before delegating to the activity.
- **Typography:** Space Grotesk display, Inter body and JetBrains Mono numerals are bundled. The user-facing scale is exactly 50%–200%; no typography style falls below 12sp at the default scale.

## About and diagnostics

- `AboutContent` uses the real package name, `versionName` and `longVersionCode`.
- `LocalDiagnostics` stores at most 50 caught/fatal events in `filesDir/local-diagnostics.json`. A default uncaught-exception handler records fatal crashes and delegates to the previous handler; nothing is uploaded.
- Copy log, Copy crash and Clear operate on that real local file. Backup import/export failures and update-browser failures are recorded as caught events.
- The About update row opens `https://github.com/evorez/Executing/releases/latest`. The app itself does not check, download or install an APK.

## Verification boundaries

Unit, token and Robolectric tests validate persistence, accessible contrast, navigation geometry, rendering non-emptiness and smoke paths. They do not establish pixel-level fidelity, hardware touch feel, IME behavior or physical-device appearance; those require an actual device.
