# Feature & Architecture Documentation — Search 🔎

## 1. Browser Engine (`android.webkit.WebView`)

- Real Chromium-based WebView rendering via `TabPoolManager`.
- Configurable JavaScript, Cookie Policy (`Allow all`, `Block third-party`, `Block all`), HTTPS-First upgrade, Desktop User-Agent toggle, and per-tab text zoom (`75%–200%`).
- Custom inline SSL Error blocking screen (strictly cancels invalid TLS certificates) and network error recovery view.
- External scheme handoff (`intent://`, `mailto:`, `tel:`) protected by explicit user confirmation.

## 2. Homepage & Floating Bottom Bar

- Supplied Search 🔎 brand icon (`ic_search_brand.png`) plus adaptive Red/Yellow/Green/Blue magnifying glass launcher icon (`ic_launcher_foreground.xml`).
- Curated gradient wallpapers, custom device photo wallpaper, editable favourite shortcuts, voice search (`RecognizerIntent`), and toggleable Discover RSS/Atom feed.
- Floating bottom capsule with live Google-gradient loading progress, expandable omnibox, copy/paste/clear, search & history suggestions, back/forward, reload/stop, home, tab badge, and menu sheet.

## 3. Tabs, Groups & Sessions

- Safari-inspired grid overview with Normal, Tab Groups, and Incognito filters.
- Create, close, duplicate, restore recently closed tabs (`ClosedTabStack`), create/rename/color-code/delete Tab Groups, and move tabs between groups.
- Automatic session persistence for normal tabs; complete isolation and cleanup for Incognito tabs.

## 4. Browser Tools

- **Bookmarks & Folders:** Nested folders, add/delete bookmarks, quick star toggle.
- **History & Search History:** Filterable lists with individual deletion and granular Clear Browsing Data.
- **Downloads Manager:** Native Android `DownloadManager` integration with filename sanitization, risky file-type confirmation, `FileProvider` opening/sharing, and notification channel.
- **Find in Page & Reader Mode:** Live `findAllAsync` match navigation and JavaScript DOM article extraction with customizable font size and Sepia theme.
- **Media, Uploads & PiP:** Fullscreen HTML5 video view (`onShowCustomView`), Android 8.0+ Picture-in-Picture, and file/image upload chooser (`onShowFileChooser`).

## 5. Extensions (Modular UserScript Engine & Limitations)

Android's `WebView` engine does not support Chrome Web Store `.crx` packages or `chrome.*` extension APIs. Rather than claiming unsupported Chrome extension compatibility, Search implements a modular `ExtensionEngine` supporting `@name`, `@version`, `@description`, `@match`, and `@run-at` (`document-start` / `document-end`) UserScripts. Four toggleable built-in utility scripts ship out of the box, and users can install custom scripts directly in the Extensions sheet.

## 6. Ad & Tracker Blocking

`ContentBlockerEngine` intercepts subresource requests in `shouldInterceptRequest` using a domain-suffix matcher populated from packaged ad and tracker lists, custom user rules, and per-site allowlists. Per-tab and lifetime blocked counts are displayed in the Site Shield sheet. First-party inline scripts or CNAME-cloaked endpoints cannot be guaranteed to be blocked by WebView request interception alone.

## 7. Account Sync & Encrypted Backup

Search works fully without an account. `SyncRepository` builds a portable JSON snapshot of bookmarks, folders, history, shortcuts, tab groups, normal tabs, and settings, encrypted with PBKDF2-HMAC-SHA256 (120,000 iterations) + AES-256-GCM. Users can export/import encrypted backups via Android Storage Access Framework or sync directly to their own HTTPS WebDAV server (`WebDavSyncClient`).
