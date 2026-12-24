# Privacy Policy — Search 🔎

**Developer:** Sneezer Ray  
**Application ID:** `com.sneezerray.search`  
**Version:** 2.0.0 Beta 3 (Legal version 3)  
**Full in-app legal text:** `app/src/main/assets/legal/privacy_policy.html`

Search 🔎 is a local-first browser built on Mozilla GeckoView. It operates without an account, developer backend, telemetry, cloud sync, or hidden tracking. No browser extensions marketplace is included.

## Data Stored Locally on Your Device

- **Browsing Data:** Bookmarks, bookmark folders, browsing history, search history, favourite shortcuts, download records and resumable transfer state, weather cache, Discover cache, and open normal tabs are stored locally in an on-device Room SQLite database.
- **Preferences:** Theme, search engine choice, wallpaper, Discover and local-personalization toggles, Kids Mode allowlist, daily reminder state, legal acceptance, and content-blocking preferences are stored locally via Jetpack DataStore.
- **Credentials & Sync Keys:** Optional WebDAV server URLs, usernames, app passwords, and encryption passphrases are stored exclusively inside Android Keystore-backed `EncryptedSharedPreferences`.
- **Site Permissions:** Per-origin Camera, Microphone, Location, and Protected Media decisions are saved locally and can be cleared anytime.

## Incognito Mode

- Incognito tabs do not record browsing history, search history, or saved tab sessions.
- GeckoView private sessions disable DOM disk storage and disk caching.
- Closing the last Incognito tab clears session cookies and site data. Private tabs are disabled in Kids Mode.

## Network Requests

- **Webpages & Search:** Requests go directly to the websites you visit or the search engine you select (Google by default; DuckDuckGo, Bing, Startpage, Brave available).
- **Discover Feed (Optional):** When enabled, Search fetches public RSS/Atom headlines and article thumbnails directly over HTTPS. Optional local personalization ranks cached headlines using on-device history titles only and never uploads history.
- **Weather (Optional):** After you enable weather, Search requests `ACCESS_COARSE_LOCATION`, rounds coordinates to about 0.1° (~11 km), and queries Open-Meteo directly. Results are cached locally for 45 minutes.
- **WebDAV Sync (Optional):** When explicitly configured by you, Search encrypts your snapshot locally using PBKDF2-HMAC-SHA256 and AES-256-GCM before uploading over HTTPS to your chosen WebDAV server.
- **Updates:** Checks the public GitHub releases API of this repository solely to detect updates.

## Permissions (Contextual Only)

`POST_NOTIFICATIONS` is never requested at launch. Camera, Microphone, and Location are requested only when a website prompts and you approve; `ACCESS_COARSE_LOCATION` only after you enable weather; `POST_NOTIFICATIONS` only when you opt in to the daily reminder or after a feature action requires it; Install Packages only when you explicitly install an APK update. Non-media notification sounds are enabled by default where Android permits and can be changed per channel in Android system settings.

## Kids Mode (Ages 9–12)

Allowlist-only HTTPS browsing with four curated starter sites for parent review. Biometric or Android device-credential authentication is required to change Kids Mode; no parent PIN is collected or stored. Parental filtering is best-effort and does not replace supervision.

## Security Guarantees

- Invalid HTTPS/TLS certificates are strictly blocked (`onSslError` always rejected); Search never provides a certificate-error bypass.
- The home-screen widget reads only locally cached shortcuts, weather, privacy counts, and Discover headlines; it never contacts developer servers.
- The offline "Pipe Pathway" puzzle makes no network requests.

## Contact

Questions or reports: https://github.com/sneezerray/search/issues
