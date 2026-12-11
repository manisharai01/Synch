# How to start Synch
Android app "Synch" (called "ToDo Notes" up to version 1.0; Java, Room database): To-Do, Ideas, Notes and Tracker tabs. Tracker times what you do (study, work, sleep, eat, gossip, or your own activities) and colours each day on a GitHub-style year heatmap. Gradle project name is "My Application"; package (application id) `com.yourname.todonotes`. Keep that id even though the app is now called Synch: a new id installs as a separate app and leaves the old one's data behind.

## One-time setup
- Android Studio (recent enough for Android Gradle Plugin 8.8.0) with Android SDK 35 installed (compileSdk/targetSdk 35, minSdk 24 = Android 7.0+).
- JDK 17 or newer. `.idea/misc.xml` points Android Studio at its bundled `jbr-21`; for the command line, `JAVA_HOME` must be JDK 17+.
- Gradle comes from the wrapper (Gradle 8.10.2), so don't install it yourself. The first build downloads Gradle and AGP 8.8.0 (they weren't in this PC's Gradle cache in Nov 2026).
- No `.env` or API keys in this project. The release signing key is local only (see below). `local.properties` isn't in git; Android Studio creates it, and the command line uses `ANDROID_HOME`.

## Start it
**Android Studio:** File > Open > `C:\projects\Synch` > wait for Gradle sync > pick an emulator (Device Manager) or a USB-debugging phone > run config `app` > Run (Shift+F10).

**Command line** (PowerShell, from `C:\projects\Synch`):
```powershell
adb devices                      # an emulator or phone must be listed
# no device? start an emulator in its own terminal:
emulator -list-avds
emulator -avd <name-from-the-list>

.\gradlew.bat assembleDebug      # APK: app\build\outputs\apk\debug\Synch-debug.apk
.\gradlew.bat installDebug       # builds + installs on the connected device
adb shell am start -n com.yourname.todonotes/.MainActivity   # launch it
```
What you should see: "Synch" (green S-in-a-ring icon) with To-Do / Ideas / Notes / Tracker tabs.

## Everyday commands
| What | Command |
| --- | --- |
| Debug APK | `.\gradlew.bat assembleDebug` |
| Install on device | `.\gradlew.bat installDebug` |
| Unit tests (tracker maths: days, streaks, heatmap colours) | `.\gradlew.bat testDebugUnitTest` |
| End-to-end tests on a device (all four tabs, restarts, the DB migration) | `.\gradlew.bat connectedDebugAndroidTest` (an emulator or phone must be connected; **wipes the app's data on it**) |
| Release APK (signed, installable) | `.\gradlew.bat assembleRelease` gives `app\build\outputs\apk\release\Synch-release.apk`. Raise `versionCode` in `app/build.gradle.kts` for each APK you hand out. |
| Clean | `.\gradlew.bat clean` |

## Your data
Everything is stored on the phone, in the app's private storage (`databases/todonotes_database` plus the `tracker` preferences). It stays through closing the app, force-stopping it, Android killing it, reboots, Android clearing caches, and updates (installing a newer `Synch-release.apk` over the old one). On 2026-12-11 each of these was checked on an emulator with data in all four tabs and a running timer, including updating "ToDo Notes" 1.0 to Synch 1.1. It is deleted by uninstalling, by "Clear storage" in the app's system settings, and by a factory reset. If Google backup is on, Android may restore it after a reinstall. Updates only install over the old app when they are signed with the same key (next section).

The logo is drawn as vectors in `res/drawable/ic_launcher_*.xml`. The PNGs in `res/mipmap-*` are renders of the same design, for Android 7.

## If it doesn't start
- Release builds are signed with the key that `keystore.properties` (project root) points to: `%USERPROFILE%\keystores\todonotes-release.jks`. Neither file is in git. Without `keystore.properties`, `assembleRelease` gives an unsigned APK that won't install.
- The end-to-end tests run on the debug build only. Against a release build they crash in `j$.time` (java.time for Android 7): release builds trim that library separately in the app and in the test APK, and the test APK's copy hides the app's. The release APK itself is fine. Check it by installing it and using it.
- **Back up the keystore and `keystore.properties`.** Every update of the installed app must be signed with that same key. Losing it means uninstalling the app to install a new version, and uninstalling deletes its data.
- A phone with a debug build installed (signed with Android Studio's debug key) refuses the release APK ("App not installed" / signatures do not match), and the other way round. Switching means uninstalling first, which deletes the app's data.
- "SDK location not found": set `ANDROID_HOME` to your SDK folder, or open the project once in Android Studio so it writes `local.properties`.
- The database is version 2 (version 1 had no tracker tables); `AppDatabase.MIGRATION_1_2` keeps existing to-dos, ideas and notes. Room writes each version's schema to `app/schemas`; keep that folder in git, the migration test reads it. A future schema change needs version 3 plus a migration, or the app crashes on start for anyone who has it installed.
- Gradle sync complains about Java: Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK = 17 or newer.

_Written 2026-11-28 from commit 867be44 (2026-06-22); updated 2026-12-11 for the Tracker tab, the tests, release signing and the rename to Synch._
