# Critical fix — crash on every Google sign-in (1.0.1.0 / 26)

**Symptom (owner-reported):** signing in with Google crashes the app **every time**; the very next cold
start works smoothly.

**Release:** `1.0.1.0` (versionCode `26`) · branch `arena/cf5b18be-executing` · release branch
`arena/bce92a81-executing` @ `44a77cc` · signed run **`51738934843`**

---

## Root cause (code, not a guess)

`CloudAccountController.handleGoogleSignInOutcome()` (Success branch) does:

```kotlin
if (SessionWorkspaceBinder.bindAccount(appContext, profile.accountKey)) {  // closes every Room instance
    SessionWorkspaceBinder.restartProcess(appContext)
    return
}
```

and the old `restartProcess()` was:

```kotlin
app.startActivity(relaunch)                 // starts MainActivity in the SAME, still-alive process
Handler(main).postDelayed({ killProcess(); exit(0) }, 350)
```

So for ~350 ms a **brand-new `MainActivity` ran inside a process whose databases had just been closed**.
`ExecutingApplication.repository` / `database` are `by lazy` singletons created in that same process, still
pointing at the closed `SupportSQLiteOpenHelper` — the first Room query threw
(`IllegalStateException: Cannot perform this operation because the connection pool has been closed`) and the
app died. When the process finally died and the launcher started it again, every singleton was rebuilt
against the newly bound workspace — which is exactly why it "works smoothly afterwards".

This was pre-existing (P1.2 Option B workspace switching), not introduced by P3. It became visible now
because sign-in always binds a workspace change.

## Fix

1. **`SessionWorkspaceBinder.restartProcess()` no longer starts the activity in the dying process.**
   It parks the launch intent with the system (`AlarmManager.set` + `PendingIntent.getActivity`,
   immutable), kills this process first, and the system then starts a **brand-new process**.
   If the alarm cannot be scheduled it falls back to the old behaviour (documented in code).
2. **The visible task is finished first** (`Application.currentActivity.finishAffinity()`), so the user never
   sees a half-initialised screen die. Activity tracking is a lightweight
   `registerActivityLifecycleCallbacks` in `ExecutingApplication`.
3. **Crash logger**: `ExecutingApplication` installs a default uncaught-exception handler that writes
   `filesDir/last_crash.txt` (timestamp, version + versionCode, thread, full stack). Next device crash is
   diagnosable without logcat/Play Console.
4. **Restart-window guard**: for ~3 s after a controlled restart is requested, an exception from a coroutine
   that raced the workspace switch is written to the crash log **instead of** surfacing as an
   "app stopped" dialog (the process is being replaced anyway). Outside that window behaviour is unchanged.

## Files modified

| File | Change |
|---|---|
| `data/workspace/SessionWorkspaceBinder.kt` | restart via AlarmManager/PendingIntent, exit before relaunch, `isRestarting` window |
| `ExecutingApplication.kt` | activity tracking (`currentActivity`), crash logger, restart-window guard |
| `app/build.gradle.kts` | `1.0.1.0` / versionCode `26` |
| `app/src/test/.../P1b1008ExperienceOverhaulTest.kt` | version pins |

## Commits

| Commit | Message |
|---|---|
| `90cbb67` | fix(critical): sign-in crash — never relaunch into the dying process (1.0.1.0 / 26) |
| `44a77cc` | fix(compile): `Application.ActivityLifecycleCallbacks` + `PrintWriter(StringWriter)` |

## Verification

* Gate **51736364200** on `44a77cc` → **success 3/3** (`lintRelease`, `testDebugUnitTest`,
  `testReleaseUnitTest`).
* Run `51735613554` failed on two compile errors in the new code (`ActivityLifecycleCallbacks` nesting and
  `PrintWriter(StringBuilder)`); both fixed in `44a77cc` — not skipped.
* **Honest limit:** the crash itself cannot be reproduced in CI (it needs a real process death + Google
  sign-in). The fix removes the deterministic cause (activity started against closed databases) and adds a
  crash log so any remaining failure is diagnosable.

## Device verification (please run exactly this)

1. Install `1.0.1.0 (26)` (About screen must show it).
2. **Sign out** → **Sign in with Google** → app should show the brief "Opening your private workspace…"
   moment, then return to a **fresh** app with no crash dialog. Repeat 3× (this was failing 100 % before).
3. Sign out → sign in with a **second** Google account → same clean behaviour, and the first account's data
   is not visible in the second (Option B isolation).
4. Sign out → sign in again with the first account → its data returns (no DB deletion).
5. If anything still crashes: the app now writes `last_crash.txt` in its private files dir — send me that
   text (Settings → Diagnostics if exposed, otherwise via any file-browser with access) and it will name the
   exact stack.
6. Widgets: after sign-in, widget shows the new account's data within a few seconds; after sign-out it goes
   to the locked state.
