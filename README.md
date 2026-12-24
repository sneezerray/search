# Search — Android Search Browser

[![Build APK](https://github.com/sneezerray/search/actions/workflows/build-apk.yml/badge.svg)](https://github.com/sneezerray/search/actions/workflows/build-apk.yml)

**Developed by Sneezer Ray**  
**Package ID:** `com.sneezerray.search`  
**Compile SDK / Target SDK:** 36 (minSdk 26)  
**Browser engine:** Mozilla GeckoView `145.0.20251124145406` (MPL 2.0)  
**Repository:** https://github.com/sneezerray/search  
**License:** Proprietary freeware — NOT open source (see `LICENSE`)

Search is a native Android browser built in Kotlin with Jetpack Compose (Material Design 3) and Mozilla GeckoView. It combines Safari/iOS-inspired dark glassmorphism with privacy defaults, local-first data storage, ad/tracker blocking, and encrypted local/WebDAV backup.

## Highlights

- **Mozilla GeckoView Engine:** Standalone Gecko-based rendering (not Android WebView), JavaScript controls, HTTPS-First mode, strict SSL certificate validation, desktop site mode, page zoom, media playback, Picture-in-Picture, and adaptive theme-colour loading progress.
- **Aurora Glass Homepage:** Deep-navy and purple/blue/cyan aurora theme with seasonal ambient palettes, branded Search emblem, unified search/URL bar (Google default plus DuckDuckGo, Bing, Startpage, Brave), voice search (`RecognizerIntent`), customizable shortcuts, wallpaper customization, optional Discover feed with thumbnails and local-history ranking, optional weather card, and an offline "Pipe Pathway" puzzle.
- **Floating Bottom Address Bar:** Rounded capsule with gradient loading progress reflecting GeckoView page load progress, expandable omnibox, copy/paste/clear, search & history suggestions, back/forward, reload/stop, home, tab counter, and overflow menu.
- **Tabs & Tab Groups:** Card-based tab overview, normal and incognito tabs with session isolation, duplicate tab, restore closed tabs, color-coded tab groups, and session persistence.
- **Home-Screen Widget:** One overview widget with search, favourites, weather, local privacy blocked count, and latest cached Discover headline — all from on-device data.
- **Kids Mode (Ages 9–12):** Allowlist-only HTTPS browsing with curated sites for parent review (YouTube Kids, PBS Kids, Khan Academy Kids, Scratch) and biometric/device-credential parent authentication.
- **Optional Reminders & Weather:** Opt-in once-a-day local reminder around 6 PM (max once/day) and approximate-location weather (~11 km, Open-Meteo, 45-minute cache). Permissions are requested only when you enable the feature, never at launch.
- **Privacy & Content Blocking:** Built-in ad/tracker host blocklists, custom rules, per-site allowlist and stats, per-origin Camera/Mic/Location permissions, granular Clear Browsing Data, AES-256-GCM encrypted local backup/restore, and optional HTTPS WebDAV sync.
- **In-App Updates:** Checks the public GitHub releases API of this repository for APK updates with mandatory SHA-256 verification.
- **Custom Notification Sound:** CC0-licensed "Nudge" chime on the download notification channel (attribution in `docs/ASSETS.md`).

## Project Structure

| Path | Contents |
| --- | --- |
| `app/` | Android application module (Kotlin/Compose sources, manifest, resources, assets, Room schema, unit tests) |
| `gradle/` | Gradle wrapper and version catalog (`libs.versions.toml`) |
| `app/src/main/assets/legal/` | Terms of Service, Privacy Policy, Software Notice, Proprietary License, Third-Party Licenses, Security Disclaimer |
| `docs/` | Inspection, recovery notes, asset inventory, and architecture documentation |
| `search assets/` | Developer-supplied UI reference images, icon, and instruction files |
| `.github/workflows/` | GitHub Actions CI for debug APK builds and release pipeline |
| `BUILD.md` | Build instructions |
| `FEATURES.md` | Feature and architecture documentation |
| `PRIVACY_POLICY.md` | Privacy policy |

## Building

CI builds debug and release APKs and runs unit tests on every push to `main` via `.github/workflows/build-apk.yml`.

Locally (requires JDK 17, Android SDK platform 36 and build-tools 36.0.0):

```bash
./gradlew assembleDebug testDebugUnitTest
```

ABI split debug APKs are produced under `app/build/outputs/apk/debug/` (`app-arm64-v8a-debug.apk`, `app-armeabi-v7a-debug.apk`, `app-x86_64-debug.apk`); the universal split is disabled in release/verified artifacts to reduce download size while retaining all three ABIs. CI verifies the APK ZIP, signing certificate, manifest, ABI contents, and 16-KiB native-library alignment before uploading the renamed artifacts and SHA-256 checksums as `search-verified-debug-apks`. Install on a connected device with `./gradlew installDebug`.

See `docs/RECOVERY_NOTES.md` for recovery details and `docs/ASSETS.md` for developer asset imports and CC0 sound attribution.

## Beta Release (BETA — PRE-RELEASE)

The currently published beta is **Search 2.0.0-beta.3** (`v2.0.0-beta.3`, `versionCode 4`, legal version 3), a pre-release signed with the persistent prerelease key supplied through GitHub Actions secrets.

- Release page: https://github.com/sneezerray/search/releases/tag/v2.0.0-beta.3
- ABI APKs: `Search-arm64-v8a-debug.apk`, `Search-armeabi-v7a-debug.apk`, `Search-x86_64-debug.apk`
- SHA-256 checksums: `checksums.txt` (also embedded in the release notes)
- Full notes and installation instructions: `docs/BETA_RELEASE_NOTES.md`
- Previous beta: https://github.com/sneezerray/search/releases/tag/v2.0.0-beta.1 (`versionCode 2`, runner-generated debug signing key). Android rejects in-place upgrades when the signing key differs, so beta.1 users must back up exportable browser data and uninstall beta.1 before installing beta.3.

Version `2.0.0-beta.3` adds the home-screen widget, Kids Mode, weather card, offline "Pipe Pathway" puzzle, resumable downloads, contextual permissions, daily reminder opt-in, separate legal acceptance (version 3), and storage optimization. Compared with `v2.0.0-beta.1` (which also shipped a 525,143,907 B universal APK, now omitted): arm64-v8a 208,179,039 → 116,110,874 B (−44.2%), armeabi-v7a 171,721,211 → 111,216,922 B (−35.2%), x86_64 226,559,541 → 122,535,748 B (−45.9%). All three ABIs and all features are retained. Publishing is automated by `.github/workflows/release-beta.yml` after APK and build verification passes. Beta builds are debug variants for testing only and are **not** stable production releases.

## Known Limitations

- Chrome Web Store extensions and `chrome.*` APIs are not supported; local UserScript definitions are parsed and matched but not injected into GeckoView pages in this beta.
- Reader mode uses an on-device HTML text extraction fallback instead of native GeckoView reader mode.
- GeckoView `145.0.20251124145406` is pinned to stay compatible with compile/target SDK 36, AGP 8.13.2, and Kotlin 2.2.20.
- No developer-operated backend, telemetry, or release signing keys are included in this repository; the prerelease signing key is supplied through GitHub Actions secrets. External websites, search engines, DNS operators, and network providers still see normal connection metadata.

## Legal

Bundled in-app legal pages and `app/src/main/assets/legal/`: Terms of Service, Privacy Policy, Software Notice, Proprietary License, Third-Party Licenses (including Mozilla GeckoView MPL 2.0 attribution), and Security Disclaimer. Search is proprietary freeware, not open source.
