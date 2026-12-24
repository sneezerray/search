# Project Inspection Results

**Source folder inspected:** `/storage/emulated/0/Download/Search/`  
**Inspection method:** Recursive file inventory (read-only; no files in the source folder were modified or deleted).

## Summary

The folder contains a **complete native Android source project**, not an APK-only dump. There were **no `.apk`, `.aab`, `.jks`, or `.keystore` files** in the folder. JADX/Apktool decompilation was therefore not required or performed.

## Inventory (excluding generated build caches)

| Category | Details |
| --- | --- |
| Kotlin main sources | 35 `.kt` files (~11,083 lines) under `app/src/main/java/com/sneezerray/search/` |
| Unit test sources | 3 `.kt` files: `ExtensionEngineTest`, `UrlUtilsTest`, `UpdateVersionTest` |
| Manifest | `app/src/main/AndroidManifest.xml` (application `.SearchApplication`, launcher `.MainActivity`, FileProvider, download receiver, intent filters) |
| Resources | `values/strings.xml`, `values/themes.xml`, `values-night/themes.xml`; directories for `drawable`, `drawable-nodpi`, `mipmap-anydpi-v26`, `mipmap-xxxhdpi`, and `xml` existed but were **empty** |
| Assets | `app/src/main/assets/blocklists/` existed but was **empty** |
| Room schema | `app/schemas/com.sneezerray.search.data.local.SearchDatabase/1.json` |
| Gradle configuration | `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `gradle/wrapper/{gradle-wrapper.jar,gradle-wrapper.properties}`, `gradlew`, `gradlew.bat`, `app/build.gradle.kts`, `app/proguard-rules.pro` |
| Documentation | `README.md`, `BUILD.md`, `FEATURES.md`, `PRIVACY_POLICY.md` |
| AI Studio scaffolding (excluded from repo) | `.aistudio/`, `.env.example`, `metadata.json`, `package.json`, `bun.lock`, `index.html`, `tsconfig.json`, `vite.config.ts`, `src/App.tsx`, `src/main.tsx`, `src/index.css`, `public/assets/aistudio/*`, `local.properties` |
| Generated caches (excluded from repo) | `app/build/` (1,855 files, ~192 MB: Kotlin/Java compile caches, KSP caches, compiled `.class` files, unit test HTML/XML reports, `output-metadata.json`, manifest merger log), `.gradle/` (~4.6 MB) |

## Identity & Configuration Found

- Application name: `Search` (brand display `Search 🔎`), developer credit `Developed by Sneezer Ray`
- Package / application ID: `com.sneezerray.search`
- Source `app/build.gradle.kts` declared `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`, `versionCode = 2`, `versionName = "1.0.1"`; target identity specifies **Compile SDK 36 / Target SDK 36**
- Gradle wrapper: `8.10.2`; AGP `8.7.3`; Kotlin `2.0.21`; KSP `2.0.21-1.0.28`; Compose BOM `2024.11.00`; Room `2.6.1`
- Cached unit test results from a previous run (`app/build/test-results/testDebugUnitTest/`) show 5 tests (2 in `ExtensionEngineTest`, 3 in `UrlUtilsTest`) with 0 failures, timestamped 2026-11-29; `UpdateVersionTest` was added afterwards and has no cached result

## Missing / Damaged Items Detected

1. Launcher icon resources (`@mipmap/ic_launcher`, `@mipmap/ic_launcher_round`), adaptive icon drawables, and brand image were missing (empty directories).
2. XML resources referenced by the manifest were missing: `@xml/backup_rules`, `@xml/data_extraction_rules`, `@xml/file_paths`, `@xml/network_security_config`.
3. Built-in blocklist assets (`blocklists/ads_hosts.txt`, `blocklists/trackers_hosts.txt`) loaded by `ContentBlockerEngine` were missing (empty directory).
4. `local.properties` contained a device-specific SDK path (`sdk.dir=/data/data/com.termux/files/home/android-sdk`) — excluded from the repository.
5. No license file or established license terms were present.

## Companion Recovery Source

A companion archive `/storage/emulated/0/Download/search browser.zip` from the same project (dated 2026-11-23) contained all of the missing resource files and blocklist assets. Its `app/src/main/res/mipmap-xxxhdpi/ic_launcher.png` matches the AI Studio brand PNG in `public/assets/aistudio/` (SHA-256 prefix `6c44e012`), confirming asset provenance.
