# BETA — PRE-RELEASE. Not a stable production release.

Package `com.sneezerray.search`, Android 8.0 / API 26+, compile and target SDK 36.

This GeckoView-based beta (2.0.0 Beta 4) is intended for testing and feedback; expect beta defects and incomplete parity with desktop browsers.

## New in Beta 4

- **iOS-style redesign**: dark liquid glass theme, Safari-inspired Start Page with Favorites, Privacy Report and Frequently Visited, two-row bottom toolbar and iOS switches.
- **Animations**: drifting bubbles, staggered card entrance, press springs and a tab overview zoom.
- **New app icon** to match.
- Dark is now the default theme. Light and System remain in Settings.
- Browser engine and stored data format are unchanged from Beta 3.
- The new interface has not yet been tested on a physical device.
- Beta 3 and earlier Beta 4 installs can be updated in place; all use the prerelease signing key.

## New features and changes

- **Mozilla GeckoView engine**: Android WebView has been completely removed. Tabs now run on `GeckoSession` / `GeckoView` with a shared `GeckoRuntime`, GeckoView content blocking, permission and prompt delegates, download interception, SSL/load-error handling, find-in-page via `SessionFinder`, incognito private-mode sessions, adaptive theme-colour loading progress, and seasonal ambient palettes.
- **Privacy controls**: host-based ad/tracker blocking lists, custom block patterns, HTTPS-First mode, global privacy control, safe browsing / tracking protection settings, and per-site permission memory. Contextual-only permissions; `POST_NOTIFICATIONS` is never requested at launch.
- **Local-first features**: tab management and tab pool, bookmarks, browsing/search history, resumable downloads (pause/resume/cancel/retry, Range/ETag, speed/ETA notifications, CC0 chime), reader-mode extraction, RSS/Discover feed with thumbnails and on-device history ranking, optional approximate-location weather (Open-Meteo, ~11 km, 45-minute cache), optional once-a-day 6 PM reminder (max once/day), one offline "Pipe Pathway" puzzle, settings/backup/WebDAV sync, home-screen overview widget, and local UserScript definitions.
- **Kids Mode (ages 9–12)**: allowlist-only HTTPS browsing with YouTube Kids, PBS Kids, Khan Academy Kids, and Scratch for parent review, biometric / Android device-credential parent authentication, and disabled private tabs, downloads, Discover, and external links.
- **Legal acceptance (version 3)**: mandatory first-launch separate acceptance of Terms of Service, Privacy Policy, and Software Notice, with full bundled HTML documents under `app/src/main/assets/legal/` readable in-app and in Settings → About & legal.
- **Storage optimization**: WebP brand icon, compressed JNI libraries, and ABI-only APK splits (arm64-v8a, armeabi-v7a, x86_64) without removing features or ABIs.

## Known limitations

- GeckoView `145.0.20251124145406` is pinned for compile/target SDK 36 compatibility with Android Gradle Plugin 8.13.2 and Kotlin 2.2.20.
- Chrome Web Store extensions and `chrome.*` APIs are **not** supported. UserScript definitions are stored, parsed, and matched locally; automatic page-script injection into GeckoView is not active in this beta.
- Reader mode uses an on-device HTML text extraction fallback rather than GeckoView's native reader mode.
- Some complex desktop sites may render or behave differently. HTML5 media compatibility depends on the codecs available in the pinned GeckoView build and the device.
- Content blocking is local host/navigation filtering; it does not hide your IP address or anonymize traffic from websites, DNS operators, or your network.
- Prerelease APKs are debug builds signed with the repository's persistent prerelease signing key; the private key is supplied through GitHub Actions secrets and is never included in the repository, logs, or release assets.
- APKs from builds before persistent prerelease signing was configured may not upgrade in place because they were signed with runner-generated debug keys. Android does not allow an app to change signing keys during an upgrade; uninstalling the old build removes its local data. Back up any data that can be exported before migrating.

## Installation instructions

1. Download the ABI-specific APK matching your device (`Search-arm64-v8a-debug.apk`, `Search-armeabi-v7a-debug.apk`, or `Search-x86_64-debug.apk`).
2. Verify the file against `checksums.txt` (`sha256sum -c checksums.txt`).
3. Allow installation from this source when Android prompts, then install the APK (for example: `adb install -r Search-arm64-v8a-debug.apk`).
4. Upgrading from `v2.0.0-beta.1` requires uninstalling the old build first: beta.1 used a runner-generated debug key, while beta.3 begins the persistent signing identity. Back up exportable browser data before uninstalling. Future prereleases signed with the same persistent key can upgrade in place.

## Testing disclaimer

This beta is provided **AS IS**, without warranty, for testing only. Back up important data before use. Report issues at https://github.com/sneezerray/search/issues — do not include personal data in reports.

## Build and signing information

- Built entirely on GitHub Actions (Ubuntu runner, Temurin JDK 17, Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.20, Android SDK 36 / build-tools 36.0.0).
- Debug and release APKs are built in CI; release APKs are not published. The prerelease debug APKs use a stable signing key provided to Actions as repository secrets.
- Browser engine: `org.mozilla.geckoview:geckoview:145.0.20251124145406` from `https://maven.mozilla.org/maven2/` (MPL 2.0).
- Build provenance: CI workflow `.github/workflows/build-apk.yml`, release workflow `.github/workflows/release-beta.yml`, SHA-256 checksums in `checksums.txt`.

## Repository signing setup

Before creating a prerelease tag, configure these repository Actions secrets: `SEARCH_SIGNING_KEYSTORE_BASE64` (base64-encoded JKS/PKCS12 keystore), `SEARCH_SIGNING_STORE_PASSWORD`, `SEARCH_SIGNING_KEY_ALIAS`, and `SEARCH_SIGNING_KEY_PASSWORD`. Keep the keystore and passwords private and back them up securely; losing the private key prevents future upgrades. The prerelease workflow fails before upload if signing secrets are absent or invalid.
