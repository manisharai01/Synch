# How to start Synch
Android app "ToDo Notes" (Java, Room database): To-Do, Ideas and Notes tabs. Gradle project name is "My Application"; package `com.yourname.todonotes`.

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
What you should see: the "ToDo Notes" app with To-Do / Ideas / Notes tabs.

## Everyday commands
| What | Command |
| --- | --- |
| Debug APK | `.\gradlew.bat assembleDebug` |
| Install on device | `.\gradlew.bat installDebug` |
| Unit tests (template test only) | `.\gradlew.bat testDebugUnitTest` |
| Release APK | `.\gradlew.bat assembleRelease` gives `app\build\outputs\apk\release\app-release-unsigned.apk` |
| Clean | `.\gradlew.bat clean` |

## If it doesn't start
- Release builds are **unsigned** (there's no `signingConfigs` in `app/build.gradle.kts`), so that APK won't install. Use the debug APK, or add a signing config first.
- `connectedAndroidTest` fails: the template `ExampleInstrumentedTest` still expects the package `com.example.myapplication`, but the app is `com.yourname.todonotes`.
- "SDK location not found": set `ANDROID_HOME` to your SDK folder, or open the project once in Android Studio so it writes `local.properties`.
- Gradle sync complains about Java: Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK = 17 or newer.

_Written 2026-11-28 from commit 867be44 (2026-06-22)._
