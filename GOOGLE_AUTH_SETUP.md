# Google Sign-In & Google Drive Backup Setup Guide (`EXECUTING`)

This guide explains step by step how the owner (`EVOREZ LABS`) can configure Google Sign-In and private Google Drive (`appDataFolder`) backup for **EXECUTING** (`in.evorez.executing`), including **phone/Termux-friendly** commands.

> **Security Rule:** EXECUTING has **no custom backend server** and **no paid infrastructure**.  
> You only ever place the public **OAuth Web Client ID** into the app. **Never** commit an OAuth Client Secret or Service Account private key into this repository.

---

## 1. Create a Google Cloud Project

1. Open [Google Cloud Console](https://console.cloud.google.com/) in a desktop or mobile browser (enable **Desktop site** in Chrome on Android for the easiest layout).
2. Tap the project selector at the top -> **New Project**.
3. Project Name: `EXECUTING App` -> tap **Create**.
4. Make sure `EXECUTING App` is selected in the top bar.

---

## 2. Enable the Google Drive API

1. Open the navigation menu (`☰`) -> **APIs & Services** -> **Library**.
2. Search for **Google Drive API**.
3. Open **Google Drive API** and tap **Enable**.

*(Credential Manager Google Sign-In and Play Services Authorization do not require enabling any paid API.)*

---

## 3. Configure the OAuth Consent Screen

1. Go to **APIs & Services** -> **OAuth consent screen** (or **Google Auth platform** -> **Branding / Audience**).
2. Choose **External** -> **Create** (or **Get Started**).
3. Fill in:
   - **App name:** `EXECUTING`
   - **User support email:** your developer support email
   - **Developer contact information:** your developer email
   - **App domain / Privacy Policy URL:** link to your hosted Privacy Policy (required before production publishing)
4. **Scopes:** Add only the minimal scopes used by EXECUTING:
   - `openid`
   - `email`
   - `profile`
   - `https://www.googleapis.com/auth/drive.appdata` *(Hidden per-app backup folder only — EXECUTING cannot view or edit any of your personal Drive files.)*
5. **Test Users (while Publishing status is Testing):**
   - Under **Audience** / **Test users**, tap **+ Add users** and add every Gmail address you will test with before publishing.

---

## 4. Extract SHA-1 Fingerprints (Android / Termux / Desktop)

Google verifies Android apps using the **package name** (`in.evorez.executing`) + **signing certificate SHA-1**.  
Create separate Android OAuth Client IDs for every keystore you build or distribute with:
1. **Debug keystore** (local debug APK / Android Studio / Gradle debug builds)
2. **Release / Upload keystore** (sideloaded release APK or Play Upload key)
3. **Google Play App Signing certificate** (required for builds distributed via Google Play)

### Option A — On Android using Termux

Install `openjdk-17` (which includes `keytool`) once in Termux:
```bash
pkg update && pkg install openjdk-17
```

Get the SHA-1 from any `.keystore` or `.jks` file:
```bash
keytool -list -v -keystore /path/to/your-keystore.jks -alias your-key-alias
```
Copy the **`SHA1:`** line (example format: `AA:BB:CC:...`).

*(For a default Android debug keystore generated on Linux/Termux/CI, default password is `android` and alias is `androiddebugkey`:)*
```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
```

### Option B — From an already-built APK using Termux
```bash
pkg install apksigner
apksigner verify --print-certs your-app.apk
```
Copy the `Signer #1 certificate SHA-1 digest` (convert to `AA:BB:...` pairs or lowercase hex as accepted by Cloud Console).

### Option C — Google Play App Signing SHA-1 (Play Console)
1. Open [Google Play Console](https://play.google.com/console) -> select **EXECUTING**.
2. Go to **Test and release** -> **Setup** -> **App integrity** -> **App signing**.
3. Copy the **App signing key certificate -> SHA-1 certificate fingerprint**.

---

## 5. Create the Android OAuth 2.0 Client ID(s)

1. In Google Cloud Console, go to **APIs & Services** -> **Credentials** -> **+ Create Credentials** -> **OAuth client ID**.
2. Application type: **Android**.
3. Fill in:
   - **Name:** `EXECUTING Android (Debug)` (and create another for `Release` and `Play App Signing`)
   - **Package name:** `in.evorez.executing`
   - **SHA-1 certificate fingerprint:** paste the matching SHA-1 from Step 4.
4. Tap **Create**.

> **Note:** Google Cloud uses these Android OAuth Client IDs purely to trust your APK's package name + SHA-1 signature. You do **not** paste the Android Client ID into XML.

---

## 6. Create the Web Application OAuth 2.0 Client ID (Required by Credential Manager)

Android Credential Manager's `GetGoogleIdOption` / `GetSignInWithGoogleOption` requires a **Web application** client ID as `serverClientId` to issue a verifiable Google ID token:

1. In **APIs & Services** -> **Credentials** -> **+ Create Credentials** -> **OAuth client ID**.
2. Application type: **Web application**.
3. **Name:** `EXECUTING Android Credential Manager`.
4. Leave **Authorized JavaScript origins** and **Authorized redirect URIs** empty (not needed for Android Credential Manager).
5. Tap **Create**.
6. Copy ONLY the **Client ID** (looks like `123456789012-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx.apps.googleusercontent.com`).  
   - **Ignore / DO NOT copy the Client Secret.**

---

## 7. Place the Web Client ID in the Repository

Open:
```
app/src/main/res/values/google_auth.xml
```

Set `executing_google_web_client_id` to your **Web Client ID** from Step 6:
```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="executing_google_web_client_id" translatable="false">YOUR_REAL_WEB_CLIENT_ID.apps.googleusercontent.com</string>
</resources>
```

---

## 8. Exact Summary of Required Files & Values

| Item | Where to put it | Notes |
|---|---|---|
| Google Web Client ID | `app/src/main/res/values/google_auth.xml` -> `executing_google_web_client_id` | Public Web OAuth Client ID only (`.apps.googleusercontent.com`) |
| Android OAuth Client ID(s) | Google Cloud Console -> Credentials | Package `in.evorez.executing` + SHA-1 for Debug, Release, and Play App Signing |
| Google Drive API | Google Cloud Console -> API Library | Enabled (`drive.googleapis.com`) |
| OAuth Scope | Already hardcoded in `GoogleAuthConfig.kt` | `https://www.googleapis.com/auth/drive.appdata` |
| OAuth Client Secret / Service Key | **NOWHERE** | Never added to the app or Git repository |

---

## 9. Behavior When Unconfigured (Debug vs Release Builds)

If `executing_google_web_client_id` is empty:
- The build still compiles cleanly.
- No fake authentication success is ever generated.
- **Debug builds (`BuildConfig.DEBUG == true`)** display **"Developer build notice: Google OAuth Web Client ID is not configured yet"** and offer **"Continue (Unconfigured Dev Build)"** so local productivity features remain testable.

---

## 10. Physical Device & Build-Variant Verification Checklist (P2.1D)

If tapping **Sign in with Google** opens the account chooser and returns a cancellation or configuration error on a physical Android phone, check every item below in **Google Cloud Console** (`Project 584920958681`):

1. **Exact Package Name per Build Variant (`app/build.gradle.kts`):**
   - **Official Release APK:** `in.evorez.executing`
   - **QA APK (`qaRelease`):** `in.evorez.executing.qa`
   - **Debug APK (`debug`):** `in.evorez.executing.debug`
   - Every APK you install on a phone **must** have an **Android OAuth Client ID** in Google Cloud Console matching **both** its exact package name (`in.evorez.executing`, `in.evorez.executing.qa`, or `in.evorez.executing.debug`) **and** the exact **SHA-1 fingerprint** of the keystore that signed that APK (`apksigner verify --print-certs your.apk`).
2. **Official Web OAuth Client ID (`app/src/main/res/values/google_auth.xml`):**
   - `executing_google_web_client_id` must be the **Web application** Client ID (`584920958681-74m4o49vpe1n718cgs6vhjnt1qpjoluv.apps.googleusercontent.com`), **never** an Android Client ID.
   - Keep zero client secrets in the repo.
3. **OAuth Consent Screen Publishing Status & Test Users:**
   - While Publishing status is **Testing**, Google Play Services immediately aborts sign-in after account selection for any Gmail address not listed under **Audience -> Test users**.
   - Add every tester Gmail address (or publish to **In production** once your Privacy Policy & Drive `appDataFolder` verification are complete).
4. **Google Play Services & Device Accounts:**
   - Verify the phone has **Google Play Services** installed, enabled, and up to date, and at least one active Google account signed in under Android Settings.
   - Use **Trouble signing in? -> Copy Support Info (No PII)** on the sign-in screen to inspect the active `Package`, `Play Services` status, and non-PII `Code`.
- **Release builds (`BuildConfig.DEBUG == false`)** strictly disable the dev bypass button and require a valid `executing_google_web_client_id`.

---

## 10. Preparing for Production Release & Google OAuth Verification

Before opening Google Sign-In & Drive backup to all public users:
1. Add your hosted **Privacy Policy URL** on the OAuth consent screen and Play Store listing explaining:
   - Google Sign-In collects name, email, and optional profile photo strictly for account identification on the device.
   - Cloud backup uses only `drive.appdata` (private hidden app folder) — never reading your personal Google Drive files.
   - Zero ads, analytics, or third-party tracking SDKs.
2. Document **Account & Data Deletion** inside your Privacy Policy (matching EXECUTING's in-app **Account & Cloud Backup** actions: **Delete Cloud Backups**, **Delete Local Data**, **Disconnect Google Drive**, and **Sign Out**).
3. Switch the OAuth Consent Screen publishing status from **Testing** to **In Production** and submit verification if prompted by Google Cloud.
