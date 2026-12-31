# Security Policy

## Supported Versions

Only the latest release on `main` receives security fixes. Since **9arini** is distributed from source / APK builds, rebuild from the latest commit or install the newest release before reporting an issue.

| Version / Environment | Supported |
| :--- | :--- |
| Latest release (`1.0` / `main`) | Yes |
| Older releases or outdated forks | No: update first |
| Android 6.0 – Android 14 (API 23 – 34) | Yes (`minSdk 23`, `targetSdk 34`) |
| Below Android 6.0 (below API 23) | No: unsupported |

## Reporting a Vulnerability

Please report security problems privately, not in a public GitHub issue:

- **GitHub:** **Security → Advisories → Report a vulnerability** (the repository's private security advisories). This is the preferred way.

Include what an attacker can do, your **9arini** version/commit, your Android version and API level (emulator or physical device), and clear steps to reproduce the issue (a proof of concept or relevant Logcat output helps).

Because **9arini** handles data and files that can originate outside the app, reports involving any of the following are welcome:
- Documents, PDFs, or images picked and exported via Android's **Storage Access Framework (SAF)** (`content://` URIs)
- User-entered metadata, upload dialog inputs (`showUploadDialog()`), and search or filter queries stored in SQLite
- Explicit/implicit `Intent`s, `Bundle` extras, and internal `BroadcastReceiver` messages
- Background file copying in `FileCopyService`
- Remote audio streams loaded in `LockInActivity`

## What Happens Next

1. We review and acknowledge your report as soon as possible, usually within a few days.
2. If the issue is confirmed, we fix it on `main` and ship it in the next release, prioritizing genuine security vulnerabilities.
3. Once the fixed release is out, we publish a security advisory and credit you unless you prefer to stay anonymous.

## Scope

**In scope:**
- The **9arini** Android app (`tn.isi.qarini`) running on **Android 6.0 (API 23)** through **Android 14 (API 34)** (`compileSdk 34` / `targetSdk 34`)
- App screens and components: `SplashActivity`, `MainActivity`, `MaterialDetailActivity`, `MaterialDetailsFragment`, and `LockInActivity` (session timer, focus reminders, and local/remote audio playback)
- Local persistence (`AppDatabase` / `qarini.db` SQLite schema, parameterized queries, foreign keys, and local data handling)
- File and background pipelines: SAF `OPEN` / `CREATE` / `VIEW` URI handling, `FileCopyService` (`ExecutorService`), and broadcast receiver export/access controls
- `AndroidManifest.xml` component exposure and app configuration

**Out of scope:**
- Problems requiring an attacker who already has root access, an unlocked bootloader, or code execution inside the device's app sandbox
- Bugs in the Android OS itself, device manufacturer (OEM) software, Google Play services, external PDF/file viewer apps, or third-party audio/CDN hosts (report those directly to Google, the OEM, or the relevant provider)
- Unsupported devices running below Android 6.0 (below API 23)
- Non-security issues such as copyright concerns on sample files or UI/translation bugs (use a regular GitHub issue instead)
