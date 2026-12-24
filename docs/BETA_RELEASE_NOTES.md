# BETA — PRE-RELEASE. Not a stable production release.

**Search v2.0.0 Beta 1** (`versionCode 2`, `versionName 2.0.0-beta.1`, package `com.sneezerray.search`, Android 8.0 / API 26+, compile and target SDK 36).

This is the first GeckoView-based beta of Search. It is intended for testing and feedback; expect beta defects and incomplete parity with desktop browsers.

## New features and changes

- **Mozilla GeckoView engine**: Android WebView has been completely removed. Tabs now run on `GeckoSession` / `GeckoView` with a shared `GeckoRuntime`, GeckoView content blocking, permission and prompt delegates, download interception, SSL/load-error handling, find-in-page via `SessionFinder`, and incognito private-mode sessions.
- **Privacy controls**: host-based ad/tracker blocking lists, custom block patterns, HTTPS-only mode, global privacy control, safe browsing / tracking protection settings, and per-site permission memory.
- **Local-first features**: tab management and tab pool, bookmarks, browsing/search history, downloads manager with notification chime, reader-mode extraction, RSS/Discover feed, settings/backup/WebDAV sync, and local UserScript definitions.
- **Legal documentation**: bundled HTML documents under `app/src/main/assets/legal/` (Terms of Service, Privacy Policy, Software Notice, Proprietary License, Third-Party Licenses, Security Disclaimer), plus in-app Privacy Policy and Terms pages.

## Known limitations

- GeckoView `145.0.20251124145406` is pinned for compile/target SDK 36 compatibility with Android Gradle Plugin 8.13.2 and Kotlin 2.2.20.
- Chrome Web Store extensions and `chrome.*` APIs are **not** supported. UserScript definitions are stored, parsed, and matched locally; automatic page-script injection into GeckoView is not active in this beta.
- Reader mode uses an on-device HTML text extraction fallback rather than GeckoView's native reader mode.
- Some complex desktop sites may render or behave differently. HTML5 media compatibility depends on the codecs available in the pinned GeckoView build and the device.
- Content blocking is local host/navigation filtering; it does not hide your IP address or anonymize traffic from websites, DNS operators, or your network.
- This build is unsigned for distribution (debug-signed by Android Gradle Plugin for testing only). No release signing key, API token, or secret is stored in the repository.

## Installation instructions

1. Download the **universal** APK (`app-universal-debug.apk`) or the ABI-specific APK matching your device (`arm64-v8a`, `x86_64`).
2. Verify the file against `checksums.txt` (`sha256sum -c checksums.txt`).
3. Allow installation from this source when Android prompts, then install the APK (for example: `adb install -r app-universal-debug.apk`).
4. Do not expect automatic upgrades between pre-releases; install newer beta APKs manually.

## Testing disclaimer

This beta is provided **AS IS**, without warranty, for testing only. Back up important data before use. Report issues at https://github.com/sneezerray/search/issues — do not include personal data in reports.

## Build and signing information

- Built entirely on GitHub Actions (Ubuntu runner, Temurin JDK 17, Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.20, Android SDK 36 / build-tools 36.0.0).
- Debug build with `minifyEnabled = false`, signed with the local Android debug keystore generated on the runner for test installation only. No release keystore or signing secrets are included.
- Browser engine: `org.mozilla.geckoview:geckoview:145.0.20251124145406` from `https://maven.mozilla.org/maven2/` (MPL 2.0).
- Build provenance: CI workflow `.github/workflows/build-apk.yml`, release workflow `.github/workflows/release-beta.yml`, SHA-256 checksums in `checksums.txt`.
