# Contributing to Campus Bites

Open the repository root in Android Studio and let Gradle sync. See README.md for the tested SDK/JDK versions and setup instructions. Each developer needs their own local.properties pointing to their Android SDK; Android Studio creates it automatically.

## Working together

1. Fetch and pull the latest main branch in GitHub Desktop before starting.
2. Create a branch for one task, such as feature/order-filters or fix/login-validation.
3. Make focused changes and review the diff before committing.
4. Build and run the relevant checks below. Include results and remaining device checks in the pull request.
5. Publish your branch and open a pull request for review before merging into main.

Use the checked-in Gradle wrapper instead of a separately installed Gradle version. Commit Room schema exports in app/schemas whenever a schema changes, and supply nondestructive migrations for previously shipped versions. Tests use disposable databases.

## Checks

Run from the repository root in PowerShell:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:assembleDebugAndroidTest
```

With a connected Android device or emulator:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

The JVM suite includes native SQLite service tests and Compose behavior tests. Compiling the instrumented APK does not count as running device tests.

## Files to share

Commit source, resources, Gradle configuration and wrapper files, tests, documentation, and Room schema exports. Keep local.properties, IDE state, caches, build folders, APKs, signing keys, credentials and local .env files out of commits. Review newly added files before publishing.

CIIT and its student email restriction are defined in app/src/main/java/com/campusbites/app/config/SchoolConfig.kt. Changes to that policy should be deliberate and reviewed.

Do not commit real student data or production credentials. Existing test credentials are fictional and exist only in test sources. The app currently stores accounts and records on each installation; code collaboration does not synchronize app data between devices.
