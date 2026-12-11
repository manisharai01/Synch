# How to start Synch
Android app "ToDo Notes" (Java, Room database): To-Do, Ideas, Notes and Tracker tabs. Tracker times what you do (study, work, sleep, eat, gossip, or your own activities) and colours each day on a GitHub-style year heatmap. Gradle project name is "My Application"; package `com.yourname.todonotes`.

## One-time setup
- Android Studio (recent enough for Android Gradle Plugin 8.8.0) with Android SDK 35 installed (compileSdk/targetSdk 35, minSdk 24 = Android 7.0+).
- JDK 17 or newer. `.idea/misc.xml` points Android Studio at its bundled `jbr-21`; for the command line, `JAVA_HOME` must be JDK 17+.
- Gradle comes from the wrapper (Gradle 8.10.2), so don't install it yourself. The first build downloads Gradle and AGP 8.8.0 (they weren't in this PC's Gradle cache in Nov 2026).
- No `.env`, keys or signing config in this project. `local.properties` isn't in git; Android Studio creates it, and the command line uses `ANDROID_HOME`.

## Start it
**Android Studio:** File > Open > `C:\projects\Synch` > wait for Gradle sync > pick an emulator (Device Manager) or a USB-debugging phone > run config `app` > Run (Shift+F10).

**Command line** (PowerShell, from `C:\projects\Synch`):
```powershell
adb devices                      # an emulator or phone must be listed
# no device? start an emulator in its own terminal:
emulator -list-avds
emulator -avd <name-from-the-list>

.\gradlew.bat assembleDebug      # APK: app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat installDebug       # builds + installs on the connected device
adb shell am start -n com.yourname.todonotes/.MainActivity   # launch it
```
What you should see: the "ToDo Notes" app with To-Do / Ideas / Notes / Tracker tabs.

## Everyday commands
| What | Command |
| --- | --- |
| Debug APK | `.\gradlew.bat assembleDebug` |
| Install on device | `.\gradlew.bat installDebug` |
| Unit tests (tracker maths: days, streaks, heatmap colours) | `.\gradlew.bat testDebugUnitTest` |
| End-to-end tests on a device (all four tabs, the DB migration) | `.\gradlew.bat connectedDebugAndroidTest` (an emulator or phone must be connected; **wipes the app's data on it**) |
| Release APK | `.\gradlew.bat assembleRelease` gives `app\build\outputs\apk\release\app-release-unsigned.apk` |
| Clean | `.\gradlew.bat clean` |

## If it doesn't start
- Release builds are **unsigned** (there's no `signingConfigs` in `app/build.gradle.kts`), so that APK won't install. Use the debug APK, or add a signing config first.
- "SDK location not found": set `ANDROID_HOME` to your SDK folder, or open the project once in Android Studio so it writes `local.properties`.
- The database is version 2 (version 1 had no tracker tables); `AppDatabase.MIGRATION_1_2` keeps existing to-dos, ideas and notes. Room writes each version's schema to `app/schemas`; keep that folder in git, the migration test reads it. A future schema change needs version 3 plus a migration, or the app crashes on start for anyone who has it installed.
- Gradle sync complains about Java: Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK = 17 or newer.

_Written 2026-11-28 from commit 867be44 (2026-06-22); updated 2026-12-11 for the Tracker tab and the tests._
