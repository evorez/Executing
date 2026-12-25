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

---

## Follow-up — 1.0.1.2 / versionCode 28: why the crash survived the 1.0.1.0 fix

Device report: *"Google sign-in completes, then the app crashes / disappears, and the start-flow
screens are unreadable in white mode."*

The 1.0.1.0 fix stopped the closed-pool crash but replaced it with a different failure: it parked
the relaunch in an `AlarmManager` **activity** `PendingIntent` and then killed the process. On
Android 10+ an activity PendingIntent fired by an alarm is a **background activity start** and is
silently blocked, so the process died and nothing ever brought the app back — from the user's side
indistinguishable from a crash.

### New approach: in-process workspace switch (no process death)

| Layer | Change |
|---|---|
| `ExecutingApplication` | `database`, `repository`, `pendingRestoreRecovery` are resettable `@Volatile` refs (were `by lazy`). New `rebuildWorkspaceSingletons()` drops the closed-pool handles, refreshes `AccountScope`, and rebinds `CloudBackupChangeObserver` to the new DB. |
| `CloudBackupChangeObserver` | `install()` was CAS-once, so after a switch it stayed attached to the *closed* DB's invalidation tracker. It now keeps the attached DB/observer and rebinds on the next `install()`. |
| `SessionWorkspaceBinder.restartProcess()` | No longer kills or alarms. It finishes the stale activity, rebuilds the workspace singletons, then starts the launcher activity again **from the foreground** (allowed), so every view model is rebuilt against the newly bound file. |
| `ExecutingApplication.onCreate` reconcile | Binds + rebuilds only; no relaunch from `Application.onCreate` (also a blocked background start). |

### White-mode start flow fixes

Onboarding page 1 forced `Brush.verticalGradient(ObsidianBg …)` plus `Color.White` chrome no matter
the appearance setting, so the theme-coloured headline and value pills rendered **black on navy**
(exactly the screenshot the owner sent). Page 1 now uses the live background gradient and theme
chrome, and the spotlight mockup's floating badge is a clean 72dp tile (moon + "z z") with a
focus-shield status chip and two habit rows inside the frame instead of empty space.

### Verification

Gate run `51774485599` (lintRelease, testDebugUnitTest, testReleaseUnitTest) — **success 3/3**
after two re-runs whose only failures were runner dependency-resolution timeouts, not code.

### Still needs a device

The in-process switch is a behavioural change that cannot be exercised in this sandbox. Device
checklist:

1. Fresh install → Google sign-in → the app must come **straight back** into the workspace (no
   black screen, no "app stopped").
2. Sign out → the app must return to the sign-in gate and no previous-account data may appear.
3. Sign in with a second Google account → isolated (empty) workspace, first account's data intact
   when switching back.
4. Base Light: page 1 headline, laurels, pill and "Restore from backup" must be legible on the
   pearl background; step bar must use the accent, not crimson.
5. If anything still crashes, the exception is written to `filesDir/last_crash.txt` inside the app
   sandbox — that file names the exact stack.
