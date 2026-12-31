# Contributing to 9arini

Thanks for helping improve **9arini**  (/≧▽≦)/  
Bug reports, feature suggestions, translations, and pull requests are welcome.

## Reporting Bugs

Open a GitHub **Issue** and include:
- A clear title and steps to reproduce the issue
- What you expected to happen vs. what actually happened
- Your Android version / API level (emulator or physical device)
- Active app language (English or French)
- Screenshots or relevant Logcat output, if available

## Suggesting Features or Changes

Open an **Issue** describing the improvement you want to make and why it is useful for students using the app.

## Development Setup

- **Android Studio** with **Java 17** configured as the Gradle JDK
- **Android SDK 34** (`compileSdk 34`, `targetSdk 34`, `minSdk 23`)
- Included **Gradle wrapper** (`gradlew` / `gradlew.bat`, Gradle 8.13)

## Testing Locally Before Submitting

Every pull request must be built and tested locally in **Android Studio** before submission to confirm that everything works properly:

- Run **Gradle Sync** and verify the project builds cleanly with no compilation or resource errors.
- Run the app on an **Android emulator or physical device** and test the screens and flows you changed (plus related flows) to confirm there are no crashes or broken UI.
- Check **Logcat** while testing for unexpected exceptions or errors.
- Test both **English** and **French** device languages whenever you add or edit visible text.
- If your change affects Android version behavior, also test on an API level closer to `minSdk 23` if available.

## Submitting a Pull Request

1. Fork the repository and create a branch from `main`:
   ```bash
   git checkout -b fix/short-description
   ```
2. Make your changes and **test them locally in Android Studio** (following the checklist above) so you know everything runs cleanly.
3. Keep commits small and clearly described.
4. Push your branch and open a **Pull Request** explaining what changed and briefly noting what you tested locally (including device/API level and screenshots for UI updates).

## Project Guidelines

- **Keep EN/FR strings in sync:** Avoid hardcoding visible text in Java. Whenever you add or update text in `app/src/main/res/values/strings.xml`, update `app/src/main/res/values-fr/strings.xml` as well.
- **Exclude local files:** Do not commit `local.properties`, `.idea/`, `.gradle/`, `build/`, `app/build/`, or local machine paths in `gradle.properties` (such as `org.gradle.java.home`).
- **No private or copyrighted files:** Do not commit personal student data or copyrighted exam PDFs and media without permission. Use dummy or properly licensed sample files instead.
