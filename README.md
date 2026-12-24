# Search — Android Search Browser

**Developed by Sneezer Ray**  
**Package ID:** `com.sneezerray.search`  
**Compile SDK / Target SDK:** 36 (minSdk 26)  
**Browser engine:** Mozilla GeckoView `145.0.20251124145406` (MPL 2.0)  
**Repository:** https://github.com/sneezerray/search  
**License:** Proprietary freeware — NOT open source (see `LICENSE`)

Search is a native Android browser built in Kotlin with Jetpack Compose (Material Design 3) and Mozilla GeckoView. It combines Safari/iOS-inspired dark glassmorphism with privacy defaults, local-first data storage, ad/tracker blocking, and encrypted local/WebDAV backup.

## Highlights

- **Mozilla GeckoView Engine:** Standalone Gecko-based rendering (not Android WebView), JavaScript controls, HTTPS-only mode, strict SSL certificate validation, desktop site mode, page zoom, media playback, and Picture-in-Picture.
- **Aurora Glass Homepage:** Deep-navy and purple/blue/cyan aurora theme, branded Search emblem, unified search/URL bar (Google default plus DuckDuckGo, Bing, Startpage, Brave), voice search (`RecognizerIntent`), customizable shortcuts, wallpaper customization, and an optional Discover feed.
- **Floating Bottom Address Bar:** Rounded capsule with gradient loading progress reflecting GeckoView page load progress, expandable omnibox, copy/paste/clear, search & history suggestions, back/forward, reload/stop, home, tab counter, and overflow menu.
- **Tabs & Tab Groups:** Card-based tab overview, normal and incognito tabs with session isolation, duplicate tab, restore closed tabs, color-coded tab groups, and session persistence.
- **Privacy & Content Blocking:** Built-in ad/tracker host blocklists, custom rules, per-site allowlist and stats, per-origin Camera/Mic/Location permissions, granular Clear Browsing Data, AES-256-GCM encrypted local backup/restore, and optional HTTPS WebDAV sync.
- **In-App Updates:** Checks the GitHub releases API of this repository for signed APK updates with mandatory SHA-256 verification.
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

CI builds the debug APK and runs unit tests on every push to `main` via `.github/workflows/build-apk.yml`.

Locally (requires JDK 17, Android SDK platform 36 and build-tools 36.0.0):

```bash
./gradlew assembleDebug testDebugUnitTest
```

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`. Install on a connected device with `./gradlew installDebug`.

See `docs/RECOVERY_NOTES.md` for recovery details and `docs/ASSETS.md` for developer asset imports and CC0 sound attribution.

## Releases

Beta builds are published as **pre-releases** tagged `v2.0.0-beta.1` with checksums and debug/ABI APKs attached by GitHub Actions. Beta releases are not stable production builds.
