# Feature & Architecture Documentation — Search 🔎

**Version:** 2.0.0 Beta 3 (Legal document version 3)  
**Engine:** Mozilla GeckoView `145.0.20251124145406` (MPL 2.0)

## 1. Browser Engine (`org.mozilla.geckoview`)

- Real Gecko-based rendering through `TabPoolManager`: one `GeckoSession` and one `GeckoView` per tab, with a lazy process-wide `GeckoRuntime`. Android `WebView` is **not** used anywhere.
- Configurable JavaScript, Cookie Policy (`Allow all`, `Block third-party`, `Block all`), HTTPS-First upgrade, desktop site mode, per-tab text zoom (`75%–200%`), find-in-page, and reader-mode text extraction.
- Strict TLS validation: `GeckoSession.ProgressDelegate.onSslError` is always rejected; no certificate-error bypass. Network error recovery view and reload/stop controls.
- Adaptive loading progress: tint from each page's `theme_color` web app manifest (toggleable in Settings), plus subtle seasonal ambient palettes derived from the device calendar.
- External scheme handoff (`intent://`, `mailto:`, `tel:`) protected by explicit user confirmation; disabled in Kids Mode.

## 2. Homepage & Floating Bottom Bar

- Branded Search emblem (`ic_search_brand.webp`, 512 px WebP) plus adaptive launcher icon; iOS/Safari-inspired dark glassmorphism.
- Curated gradient wallpapers, custom device photo wallpaper, editable favourite shortcuts, voice search (`RecognizerIntent`), optional Discover feed with article thumbnails and local-history-based topic ranking, optional weather card, offline "Pipe Pathway" puzzle entry, and a single overview home-screen widget.
- Floating bottom capsule with GeckoView loading progress, expandable omnibox, copy/paste/clear, search & history suggestions, back/forward, reload/stop, home, tab counter, and menu sheet.

## 3. Tabs, Groups & Sessions

- Safari-inspired grid overview with Normal, Tab Groups, and Incognito filters.
- Create, close, duplicate, restore recently closed tabs (`ClosedTabStack`), create/rename/color-code/delete Tab Groups, and move tabs between groups.
- Automatic session persistence for normal tabs; complete isolation and cleanup for Incognito tabs. Private tabs are disabled while Kids Mode is active.

## 4. Browser Tools

- **Bookmarks & Folders:** Nested folders, add/delete bookmarks, quick star toggle.
- **History & Search History:** Filterable lists with individual deletion and granular Clear Browsing Data.
- **Downloads Manager:** Resumable custom OkHttp transfer engine with HTTP Range/ETag support, pause/resume/cancel/retry, speed/ETA notifications, filename sanitization, risky file-type confirmation, `FileProvider` opening/sharing, and a notification channel with a CC0 "Nudge" chime.
- **Find in Page & Reader Mode:** GeckoView `findAllAsync` match navigation and on-device HTML text extraction with customizable font size and Sepia theme.
- **Media, Uploads & PiP:** Fullscreen HTML5 video view, Android 8.0+ Picture-in-Picture, and file/image upload chooser via GeckoView permission delegates.

## 5. Extensions (Modular UserScript Definitions & Limitations)

GeckoView does not support Chrome Web Store `.crx` packages or `chrome.*` extension APIs, and Search has no extensions marketplace. `ExtensionEngine` parses `@name`, `@version`, `@description`, `@match`, and `@run-at` (`document-start` / `document-end`) UserScripts with four built-in utility definitions and user-installed scripts in the Extensions sheet. Matching is implemented; script injection into GeckoView pages is **not** enabled in this beta.

## 6. Ad & Tracker Blocking

`ContentBlockerEngine` evaluates top-level and subresource requests in GeckoView's `NavigationDelegate` / `RequestInterceptorDelegate` using domain-suffix matcher lists, custom user rules, and per-site allowlists. Per-tab and lifetime blocked counts appear in the Site Shield sheet, and the home-screen widget displays the local blocked total. First-party inline scripts or CNAME-cloaked endpoints cannot be guaranteed to be blocked by host-based filtering alone.

## 7. Account-Free Sync & Encrypted Backup

Search works fully without an account, Google sign-in, or cloud sync. `SyncRepository` builds a portable JSON snapshot of bookmarks, folders, history, shortcuts, tab groups, normal tabs, and settings, encrypted with PBKDF2-HMAC-SHA256 (120,000 iterations) + AES-256-GCM. Users can export/import encrypted backups via Android Storage Access Framework or sync directly to their own HTTPS WebDAV server (`WebDavSyncClient`) with credentials kept in Android Keystore-backed `EncryptedSharedPreferences`.

## 8. Kids Mode (Ages 9–12)

- Allowlist-only HTTPS browsing with four curated starter sites for parent review: YouTube Kids, PBS Kids, Khan Academy Kids, and Scratch. Parents can add or remove domains.
- Biometric or Android device-credential authentication (`ParentAuthManager`, `BIOMETRIC_WEAK or DEVICE_CREDENTIAL`) is required to enable, disable, or edit Kids Mode; Search never collects or stores a parent PIN.
- Disables private tabs, downloads, Discover, external app links, site permission prompts, and file uploads. Navigation and subresource requests are guarded in `TabPoolManager`.
- Best-effort local allowlisting, not a substitute for parental supervision or device/network-level controls.

## 9. Home-Screen Widget, Weather & Daily Reminder

- `SearchOverviewWidgetProvider`: one overview widget with search, up to four favourites, weather, local privacy blocked count, and the latest cached Discover headline. All data is read from the device's local Room/DataStore state.
- Weather (opt-in): `WeatherRepository` requests `ACCESS_COARSE_LOCATION` only after the user enables weather, rounds coordinates to ~0.1° (~11 km), queries Open-Meteo directly, and caches results locally for 45 minutes. Fahrenheit/Celsius toggle.
- Daily reminder (opt-in): `DailyReminderScheduler` + `DailyReminderReceiver` schedule a local notification around 6 PM, at most once per day (tracked by `dailyReminderLastEpochDay`), rescheduled after boot. `POST_NOTIFICATIONS` is never requested at launch; it is requested only when the user opts in.
- Non-media notification sounds are enabled by default where Android permits and remain controllable per channel in Android system settings.

## 10. Legal Acceptance, Personalization & Offline Game

- First-launch legal gate (`LegalAcceptanceScreen`) requires separate unchecked confirmations for Terms of Service, Privacy Policy, and Software Notice for `LEGAL_DOCUMENT_VERSION = 3`, with every bundled HTML document readable in-app and in Settings → About & legal.
- Default browser offer during onboarding and once after the third launch (`defaultBrowserOffered`), with no repeated nagging or coercive copy.
- Local personalization toggle ranks Discover headlines using on-device browsing history titles only; no history is uploaded.
- One offline creative interactive puzzle, "Pipe Pathway" (`OfflinePipePuzzleScreen`): rotate pipe tiles to connect source to target, with no network access or tracking.
