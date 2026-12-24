# Build Instructions — Search

## Prerequisites

- **JDK 17** (required by AGP 8.7.3 / Kotlin 2.0.21)
- **Android SDK** with:
  - Android 16 (API 36) platform (`compileSdk = 36`, `targetSdk = 36`)
  - Android SDK Build-Tools compatible with AGP 8.7.3
- **Android Studio** (Ladybug or newer with API 36 SDK installed) or Android command-line tools

## Building from Terminal

1. Set `ANDROID_HOME` (or create a local, untracked `local.properties` with `sdk.dir=/path/to/Android/Sdk`).
2. Build the debug APK with the included Gradle wrapper (`Gradle 8.10.2`):

```bash
./gradlew assembleDebug
```

The debug APK will be generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

3. Install on a connected Android device or emulator:

```bash
./gradlew installDebug
```

4. Run JVM unit tests:

```bash
./gradlew testDebugUnitTest
```

## Opening in Android Studio

1. Choose **File → Open...** and select the repository root containing `settings.gradle.kts`.
2. Allow Gradle sync to resolve AndroidX, Compose BOM, Room, WebKit, Security Crypto, Coil, and OkHttp dependencies.
3. Select the `app` run configuration and press **Run**.

## Notes

- Gradle caches, build outputs, `local.properties`, and signing material are intentionally excluded via `.gitignore`.
- No signing keys or API secrets are required to build the debug variant.
