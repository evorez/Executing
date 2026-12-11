# EXECUTING — current design notes

## Architecture

- **Offline contract:** no `INTERNET` permission, analytics, paid assets, remote fonts or runtime downloads. Update checks hand off to an external browser only when the user taps them.
- **Storage:** Room remains the ledger source of truth. Preferences DataStore holds legacy settings and the versioned `ui_settings_json` visual preferences; neither is reset when the Room schema changes.
- **Visual settings:** `UiSettings` is schema v3. It holds the schema version, theme, legacy accent value, font family, 50%–200% scale, Home widget order/visibility, and the navigation preferences (`navStyle`, `navGlassIntensity`, `navAnimationIntensity`, `navLabels`, `navHaptics`, `navReducedMotion`, `navQuality`). Unknown keys from older backups are ignored by `LedgerJson` and every new field has a default, so a v1 or v2 payload still decodes into a usable bar.
- **Opaque surfaces:** `EvoCard` and the shared `opaqueSurface` modifier paint fully opaque theme tokens with a 1dp hairline. Cards, date controls, stat tiles and empty states do not capture or sample the content behind them. The floating bottom navigation is the one deliberate exception.
- **Navigation:** the floating capsule is permanent except while the IME is visible, and it is rendered only by `GlassNavigation.kt`. `GlassBackdropHost` records the page band under the capsule into a `GraphicsLayer`; on API 31+ that sample is frosted for the container and drawn magnified inside the selection lens, so the lens is a real optical element rather than a second pill. Older versions, the `LOW` quality setting and the `MINIMAL`/`CLASSIC` materials skip the sample and fall back to a tinted capsule, so the lightweight path never depends on a hardware layer.
- **One authoritative lens:** `NavController` separates `committedIndex` (the selected destination) from `pointerX` (the finger). A drag writes only the frame, never the destination; navigation commits once, on release, to the tab nearest the release point, with the release velocity folded into the spring. All motion is integrated by one vsync-driven coroutine and applied in the draw phase, so a moving lens never recomposes the bar and there is exactly one selection indicator. Back always routes non-Home destinations Home before delegating to the activity.
- **Typography:** Space Grotesk display, Inter body and JetBrains Mono numerals are bundled. The user-facing scale is exactly 50%–200%; no typography style falls below 12sp at the default scale.

## About and diagnostics

- `AboutContent` uses the real package name, `versionName` and `longVersionCode`.
- `LocalDiagnostics` stores at most 50 caught/fatal events in `filesDir/local-diagnostics.json`. A default uncaught-exception handler records fatal crashes and delegates to the previous handler; nothing is uploaded.
- Copy log, Copy crash and Clear operate on that real local file. Backup import/export failures and update-browser failures are recorded as caught events.
- The About update row opens `https://github.com/evorez/Executing/releases/latest`. The app itself does not check, download or install an APK.

## Verification boundaries

Unit, token and Robolectric tests validate persistence, accessible contrast, navigation geometry, rendering non-emptiness and smoke paths. They do not establish pixel-level fidelity, hardware touch feel, IME behavior or physical-device appearance; those require an actual device.
