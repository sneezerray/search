# Search — Android Search Browser

**Developed by Sneezer Ray**  
**Package ID:** `com.sneezerray.search`  
**Compile SDK / Target SDK:** 36 (minSdk 26)  
**Repository:** https://github.com/sneezerray/search

Search is a native Android web browser built in Kotlin with Jetpack Compose (Material Design 3) and Android's Chromium-based `WebView` engine. It combines Pixel-inspired visual polish with Safari-style floating bottom-bar ergonomics, privacy defaults, built-in ad/tracker blocking, modular UserScript extensions, and encrypted local/WebDAV sync.

## Highlights

- **Native WebView Engine:** Real webpage rendering, JavaScript controls, HTTPS-first navigation, strict SSL certificate validation (never bypassed), desktop site mode, page zoom, find in page, reader mode, fullscreen HTML5 video, and Picture-in-Picture.
- **Google-Inspired Homepage:** Branded Search emblem, unified search/URL bar (Google default plus DuckDuckGo, Bing, Startpage, Brave), voice search (`RecognizerIntent`), customizable shortcuts, wallpaper customization, and an optional Discover news feed.
- **Floating Bottom Address Bar:** Rounded capsule with Google-gradient loading progress, expandable omnibox, copy/paste/clear, search & history suggestions, back/forward, reload/stop, home, tab counter, and overflow menu.
- **Tabs & Tab Groups:** Card-based tab overview, normal and incognito tabs, duplicate tab, restore closed tabs, color-coded tab groups, and session persistence.
- **Privacy, Content Blocking & Sync:** Built-in ad/tracker host blocklists, custom rules, per-site allowlist and stats, per-origin Camera/Mic/Location permissions, granular Clear Browsing Data, AES-256-GCM encrypted local backup/restore, and optional HTTPS WebDAV sync.
- **In-App Updates:** Checks the GitHub releases API of this repository for signed APK updates with mandatory SHA-256 verification.

## Project Structure

| Path | Contents |
| --- | --- |
| `app/` | Android application module (Kotlin/Compose sources, manifest, resources, assets, Room schema, unit tests) |
| `gradle/` | Gradle wrapper and version catalog (`libs.versions.toml`) |
| `docs/` | Project inspection, recovery notes, and asset inventory |
| `search assets/` | Developer-supplied UI reference images, icon, and instruction files |
| `BUILD.md` | Build instructions |
| `FEATURES.md` | Feature and architecture documentation |
| `PRIVACY_POLICY.md` | Privacy policy |

## Quick Build

```bash
./gradlew assembleDebug
```

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

Install on a connected device:

```bash
./gradlew installDebug
```

Run unit tests:

```bash
./gradlew testDebugUnitTest
```

See `docs/RECOVERY_NOTES.md` for details on how this repository was reconstructed and what has not yet been verified.

## Assets

Developer-supplied UI reference images, the new app icon, and the specification documents are preserved in `search assets/` (see `docs/ASSETS.md` for the import map and attributions, including the CC0 notification chime).
