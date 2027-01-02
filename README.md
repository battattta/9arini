<div align="center">
<img alt="9arini logo" width="110" src="https://github.com/user-attachments/assets/b975ec9f-847d-4e53-a77a-58a1ccfc45da" />

  # 9arini

**University exams, courses, and notes in one native Android app.**

Built in Java 17 with SQLite, Fragments, Services and the Storage Access Framework. Runs smoothly on Android 6.0 through Android 14 with EN/FR localization, Dark/Light themes, and a built-in **Lock In** focus timer.

`v1.0-alpha` runs locally on SQLite (`qarini.db`) with built-in sample data while remote backend sync is planned for a future release.

![Release](https://img.shields.io/badge/release-v1.0--alpha-red?style=flat-square)
![Platform](https://img.shields.io/badge/platform-Android%206.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)
![SDK](https://img.shields.io/badge/API-23--34-grey?style=flat-square)
![Language](https://img.shields.io/badge/Java-17-orange?style=flat-square)
![License](https://img.shields.io/badge/license-MIT-blue?style=flat-square)

Built by [@battattta](https://github.com/battattta) & [@Ssh-formatik](https://github.com/Ssh-formatik)

[Features](#features) · [Installation](#downloading--installing) · [Build from source](#getting-started-local-development) · [Roadmap](#roadmap) · [Contributing](CONTRIBUTING.md)

</div>


<p align="center">
  <img width="1920" height="1080" alt="app" src="https://github.com/user-attachments/assets/4fe49d31-783f-4d76-acb1-b94b88b41d02" />
</p>

<p align="center">
  <img width="240" alt="home screen" src="https://github.com/user-attachments/assets/7cd304db-7a94-4bc8-9af6-f8c13cc6bc18" />
  &nbsp;
  <img width="240" alt="Lock-In Setup" src="https://github.com/user-attachments/assets/1d0baa66-0d8c-4a35-b7c6-78726dbd6b72" />
  &nbsp;
  <img width="240" alt="Focus" src="https://github.com/user-attachments/assets/a42272ca-48de-47f5-8775-c9285c243bb5" />
</p>


## Features

* **Browse & Filter Academic Resources:** Filter exams, courses, and notes by program, study year, semester, document year, subject, teacher, and exam type.
* **Built-in Sample Archive:** Includes demo PDFs so you can explore the app immediately after installing.
* **Share & Manage Documents:** Upload new study materials (a single PDF or multiple images) using Android's **Storage Access Framework (SAF)** with `content://` URIs and persistable permissions (`takePersistableUriPermission`).
* **Ratings & Quick Actions:** Local 1–5 star ratings and long-press actions on resource cards to view details, open, or download.
* **Resource Detail Screen:** Explicit `Intent` and `Bundle` navigation from `MainActivity` cards to `MaterialDetailActivity` and its dedicated `MaterialDetailsFragment`.
* **Background File Downloads:** `FileCopyService` handles byte-stream copying off the UI thread using `Executors.newSingleThreadExecutor()` and self-stops via `stopSelfResult(startId)`. Live copy status updates are delivered through `CopyStatusReceiver`, registered dynamically with `ContextCompat.RECEIVER_NOT_EXPORTED` for Android 14 compatibility.
* **Missing Subject Requests:** Request missing subjects and test a local-only moderator preview mode for approving them.
* **Lock In Focus Mode:** Countdown timer (`15`, `25`, `45`, `60` min or custom), five themes with a 14-bar equalizer, local MP3 playback or streamed Quran audio, and exit reminder notifications.
* **Bilingual & Themed UI:** Full **English** and **French** localization with **Dark** and **Light** themes.

## Tech Stack & Requirements

| Component | Details |
| :--- | :--- |
| **Language** | Java 17 |
| **Platform** | Native Android (`minSdk 23` / Android 6.0, `compileSdk 34`, `targetSdk 34`) |
| **Build System** | Gradle 8.13 (via included `gradlew` / `gradlew.bat` wrapper) |
| **Database** | Local SQLite (`qarini.db`, schema v3) |
| **Architecture / Android APIs** | Activities, Fragments, `Intent` + `Bundle`, SAF (`OPEN` / `VIEW` / `CREATE`), `Service` + `ExecutorService`, `BroadcastReceiver` |

## Getting Started (Local Development)

1. **Clone the repository:**

   ```bash
   git clone https://github.com/battattta/9arini.git
   cd 9arini
   ```

2. **Open in Android Studio:**
   * Ensure **Java 17** is selected as the Gradle JDK.
   * Install **Android SDK 34** if prompted.

3. **Sync & Run:**
   * Run **Gradle Sync** and wait for dependencies to resolve.
   * Build and run the app on an Android emulator or physical device (API 23–34).

> **Note for contributors:** Do not commit local files such as `local.properties`, `.idea/`, `.gradle/`, `build/`, `app/build/`, or machine-specific paths in `gradle.properties` (like `org.gradle.java.home`).

## Downloading & Installing

Pre-built APKs are published on the [**Releases**](../../releases) page:

1. Download the latest `9arini-*.apk` (for example, `9arini-1.0-alpha.apk`) on an Android **6.0 (API 23)** or later device.
2. Open the APK to install it (Android may ask you to allow installs from your browser or file manager).
3. There is no in-app updater yet—check the Releases page for newer versions.

## Roadmap

* [x] Native Android UI with EN/FR support and Dark/Light themes
* [x] Local SQLite database (`qarini.db`) with sample exams and filters
* [x] SAF document picking/viewing/creating with persistable URI permissions
* [x] Background `FileCopyService` (`ExecutorService`) and `CopyStatusReceiver`
* [x] `Lock In` focus timer with themes, equalizer, and audio playback
* [ ] Remote backend API and cloud file storage for cross-device exam discovery and sharing
* [ ] User accounts and real moderator workflows
* [ ] In-app update notifications

## Contributing & Security

* **Contributing:** See [CONTRIBUTING.md](CONTRIBUTING.md) for development setup, EN/FR string sync rules, and the required local Android Studio testing checklist.
* **Security:** See [SECURITY.md](SECURITY.md) for supported Android versions (API 23–34) and how to report vulnerabilities privately.

## Authors & Credits

* **[@battattta](https://github.com/battattta)** — Core app logic, database/SAF architecture, and study archive features
* **[@Ssh-formatik](https://github.com/Ssh-formatik)** — UI design & layout, and concept/implementation of the **Lock In** focus mode

## License

This project's source code is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

> *Note: Any bundled third-party media or sample documents (such as demo PDFs or audio files) are excluded from the MIT License and remain the property of their respective owners.*


