# Multilingual: what shipped, and Plan B

## What is in the build

- `core/i18n/AppLanguage.kt` — enum (`SYSTEM`, `ENGLISH`, `HINDI`, `URDU`, `RUSSIAN`) plus
  `AppLanguageStore`, which applies the choice without AppCompat.
- Settings → Appearance → **App language** — the in-app switch (mandatory as soon as the app
  ships more than one language; Android 12 and below has no system setting to fall back on).
- `res/values-hi`, `res/values-ur`, `res/values-ru` — 104 strings each: the 95 highest-traffic
  keys by call-site count, plus the switch's own labels.
- `res/xml/locales_config.xml` + `android:localeConfig` — Android 13's Settings → Apps →
  Executing → Language lists all four languages. Hand-written: AGP 8.7's `generateLocaleConfig`
  failed in CI (`extractSupportedLocales`) and the job log lives on a host this workspace cannot
  reach, so the failure was unreadable. Plan B #3 below is what shipped.

Every other key falls back to English automatically, because Android resource resolution is
per-key. A half-translated app is not a broken app — it is a partly-English one.

## Why not AppCompat

The documented backport (`AppCompatDelegate.setApplicationLocales` + `autoStoreLocales`) requires
`androidx.appcompat` and an `AppCompatActivity`. This app has neither, and `MainActivity` extends
`FragmentActivity` with a custom splash/edge-to-edge theme. Swapping the base class to gain a
language API risks the theme to save twenty lines, so the store does the work directly:

| Android | Who owns the choice | How it is applied |
|---|---|---|
| 13+ | framework `LocaleManager` | before first composition, and mirrored to prefs |
| 8–12 | our `SharedPreferences` | `attachBaseContext` wraps the Context with the chosen locale |

`attachBaseContext` is the only hook that runs before the first resource lookup, which is why one
synchronous pref read exists outside DataStore.

## Plan B (each trigger is written down, so the decision is not made under pressure)

1. **Urdu RTL breaks a custom-drawn surface** (LiquidGlass, Vertex editions, widget previews draw
   their own geometry and do not all read `LocalLayoutDirection`).
   → Remove `URDU` from the `AppLanguage` enum. `values-ur` stays in the tree, so re-enabling is
   one line once the surface is fixed. Hindi and Russian are unaffected.
2. **Translation quality is bad for a group of keys** (long Hindi/Russian labels truncating in
   buttons).
   → Delete only those keys from that language file. English returns per key; no code change.
3. **`generateLocaleConfig` fails (this happened on the first try).**
   → Shipped: `res/xml/locales_config.xml` (`<locale android:name="hi"/>` …) plus
   `android:localeConfig="@xml/locales_config"` on `<application>`. The generated task
   `extractSupportedLocales` failed on this module and its log was unreachable, so the manual file
   is the answer, not a retry loop. Keep it in step with the `values-*` folders — that is now a
   checklist item for any new language.
4. **`recreate()` loses in-flight state on a screen that cannot rebuild it** (a running focus
   session, an open editor).
   → Persist a `restart_pending` flag, apply the locale, and restart on next cold start instead of
   recreating mid-session.
5. **RTL mirroring makes an icon point the wrong way.**
   → The few directional icons must be `Icons.AutoMirrored.*`. Anything hand-flipped by
   `scaleX = -1f` is a bug in both directions; remove the flip, not the locale.

**Rollback is one revert.** String files are additive, the switch is one card in one screen, and
the only behavioural change outside it is `attachBaseContext` returning the same Context whenever
the language is `SYSTEM`.
