# Required Owner-Side Setup

## 1. Google OAuth web client id (mandatory)

The build reads a **web** client id, because Credential Manager verifies Google ID tokens against
a server client:

```properties
# gradle.properties (or ~/.gradle/gradle.properties, or -PexecutingGoogleWebClientId=...)
executingGoogleWebClientId=000000000000-xxxxxxxxxxxxxxxx.apps.googleusercontent.com
```

If it is absent the build still compiles, the sign-in button is disabled and the gate explains
why. **It never falls back to guest mode.**

Google Cloud Console steps:
1. APIs & Services → Credentials → Create OAuth client ID → **Web application**.
2. For the official app add authorised origins/redirects as required by your project.
3. Create a **second** OAuth client for the development package `in.evorez.executing.dev`
   (Android client type, package name + your debug SHA-1). Android clients are keyed by
   *package name + signing certificate*, so the `.dev` package needs its own entry or Google
   Sign-In will fail only in the dev build.
4. Keep the official `in.evorez.executing` Android client untouched.

Debug keystore SHA-1 (default debug key):

```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android | grep SHA1
```

## 2. Build variants

| Variant | applicationId | Label | Notes |
| --- | --- | --- | --- |
| `release` | `in.evorez.executing` | Executing | Official. Env-var signing only. |
| `qaRelease` | `in.evorez.executing.qa` | Executing | QA, separate signing env vars. |
| `debug` | `in.evorez.executing.debug` | Executing | Needs its own Android OAuth client. |
| **`dev`** | **`in.evorez.executing.dev`** | **Executing Dev** | Independent storage, own icon, own DB, installs alongside the official app. |

`./gradlew assembleDev` produces `app-dev.apk`. The dev build uses the standard debug signing
key; it never receives release/QA signing material.

## 3. Nothing else is required

* No new permissions were added (no `INTERNET` permission is declared, matching the privacy
  claim — Credential Manager performs its network calls in Google Play services, not in-process).
* No secrets, keystores or tokens are in the repository.
* Existing CI workflows are untouched; the release pipeline still requires its own secrets.

## 4. First-run smoke test the owner should do

1. Install `assembleDev` on a device with a Google account.
2. Confirm the sign-in screen appears with no dashboard flash and no "skip".
3. Sign in → the app restarts → dashboard appears.
4. Kill the app, enable airplane mode, reopen → still signed in, all local features work.
5. Settings → Sign Out → confirm the dialog → you land on the sign-in screen.
6. Press Back → you cannot return to the dashboard.
7. Sign in with a **second** Google account → an empty workspace, no trace of the first account.
8. Sign out, sign back in with the first account → all original data is intact.
