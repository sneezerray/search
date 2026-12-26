<p align="center"><img src="docs/icon.png" width="128" alt="Search browser app icon"></p>

# Search: Private Android Browser with Ad Blocker

[![Build APK](https://github.com/sneezerray/search/actions/workflows/build-apk.yml/badge.svg)](https://github.com/sneezerray/search/actions/workflows/build-apk.yml)

**Search** is a free, privacy-focused Android web browser with a built-in ad and tracker blocker, private tabs and an iOS-style liquid glass interface. It is built with Kotlin, Jetpack Compose and Mozilla GeckoView by **Sneezer Ray**.

**[Download the latest beta APK](https://github.com/sneezerray/search/releases/tag/v2.0.0-beta.4)** · Android 8.0+ · `com.sneezerray.search`

## Features

- **iOS-style design:** Safari-inspired Start Page, two-row bottom toolbar, translucent glass cards, liquid bubbles and spring animations.
- **Ad and tracker blocking:** built-in blocklists, custom rules, per-site allowlist and a Privacy Report.
- **Private browsing:** isolated incognito tabs, HTTPS-First mode and per-site camera, mic and location permissions.
- **Tabs and tab groups:** card overview, colour-coded groups, duplicate and restore closed tabs.
- **Browser tools:** bookmarks, history, resumable downloads, reader mode, find in page, desktop site, zoom and Picture-in-Picture.
- **Search engines:** Google (default), DuckDuckGo, Bing, Startpage and Brave, plus voice search.
- **Extras:** Kids Mode, Discover headlines, optional weather, offline puzzle, home-screen widget and encrypted backup or WebDAV sync.

## Install

1. Open the [release page](https://github.com/sneezerray/search/releases/tag/v2.0.0-beta.4).
2. Download `Search-arm64-v8a-debug.apk` (most phones), or `Search-armeabi-v7a-debug.apk` for 32-bit devices.
3. Back up your data under **Settings → Sync & backup** if you already use Search.
4. Open the APK and allow installation from your browser or file manager.

## Using Search

- Tap the bottom address field to search or enter a website.
- Tap **AA** for page actions: reader, zoom, desktop site, find, downloads, extensions and settings.
- The toolbar holds back, forward, home, share, bookmarks and tabs.
- Tap **Edit Start Page** to change the wallpaper. Long-press a favorite to edit favorites.
- Dark glass is the default. Switch to Light or System under **Settings → Appearance**.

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

## Beta Release (pre-release)

The current beta is **Search 2.0.0-beta.4** (`versionCode 5`). Notes and SHA-256 checksums are on the release page and in `docs/BETA_RELEASE_NOTES.md`. Beta builds are for testing, not stable releases. The in-app updater skips pre-releases.

## Known Limitations

- Chrome Web Store extensions and `chrome.*` APIs are not supported; local UserScript definitions are parsed and matched but not injected into GeckoView pages in this beta.
- Reader mode uses an on-device HTML text extraction fallback instead of native GeckoView reader mode.
- GeckoView `145.0.20251124145406` is pinned to stay compatible with compile/target SDK 36, AGP 8.13.2, and Kotlin 2.2.20.
- No developer-operated backend, telemetry, or release signing keys are included in this repository; the prerelease signing key is supplied through GitHub Actions secrets. External websites, search engines, DNS operators, and network providers still see normal connection metadata.

## Development Acknowledgements

- **Project creator and maintainer:** Sneezer Ray.
- **AI-assisted development:** ChatGPT (OpenAI) — implementation assistance, code review, debugging, and CI/release workflow improvements. AI assistance is credited transparently; it is not a human or GitHub account contributor.

## Legal

Bundled in-app legal pages and `app/src/main/assets/legal/`: Terms of Service, Privacy Policy, Software Notice, Proprietary License, Third-Party Licenses (including Mozilla GeckoView MPL 2.0 attribution), and Security Disclaimer. Search is proprietary freeware, not open source.
