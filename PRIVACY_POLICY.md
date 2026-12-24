# Privacy Policy — Search 🔎

**Developer:** Sneezer Ray  
**Application ID:** `com.sneezerray.search`

Search 🔎 is designed around local-first privacy. The browser operates completely without an account and contains no analytics SDKs, crash telemetry, or hidden tracking.

## Data Stored Locally on Your Device

- **Browsing Data:** Bookmarks, bookmark folders, browsing history, search history, favourite shortcuts, download records, and open normal tabs are stored locally in an on-device Room SQLite database.
- **Preferences:** Theme, search engine choice, wallpaper selection, Discover toggle, and content-blocking preferences are stored locally via Jetpack DataStore.
- **Credentials & Sync Keys:** Optional WebDAV server URLs, usernames, app passwords, and encryption passphrases are stored exclusively inside Android Keystore-backed `EncryptedSharedPreferences`.
- **Site Permissions:** Per-origin Camera, Microphone, Location, and Protected Media decisions are saved locally and can be cleared anytime.

## Incognito Mode

- Incognito tabs do not record browsing history, search history, or saved tab sessions.
- DOM storage and disk caching are disabled for Incognito WebViews.
- Closing the last Incognito tab clears session cookies and WebStorage data.

## Network Requests

- **Webpages & Search:** Requests go directly to the websites you visit or the search engine you select (Google by default).
- **Discover Feed (Optional):** When enabled, Search fetches public RSS/Atom headlines directly over HTTPS. Turning Discover off disables all feed requests.
- **WebDAV Sync (Optional):** When explicitly configured by you, Search encrypts your snapshot locally using PBKDF2-HMAC-SHA256 and AES-256-GCM before uploading over HTTPS to your chosen WebDAV server.

## Security Guarantees

- Invalid HTTPS/SSL certificates are strictly blocked (`SslErrorHandler.cancel()`); Search never provides a certificate-error bypass.
- Permissions (`CAMERA`, `RECORD_AUDIO`, `ACCESS_FINE_LOCATION`, `POST_NOTIFICATIONS`) are requested only when required by an active site prompt or Android download notifications.
