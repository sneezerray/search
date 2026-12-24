# Recovery Notes

## Primary Source

All Kotlin/Compose sources, Gradle configuration, AndroidManifest, Room schema, proguard rules, unit tests, and documentation were copied verbatim from the newest available source in `/storage/emulated/0/Download/Search/` (newest source edits dated 2026-11-29). The original directory was **not modified**.

No APKs were present, so **no JADX / Apktool decompilation was performed**.

## Restored Missing Files

The following files were restored from the companion archive `/storage/emulated/0/Download/search browser.zip`, which contains the earlier complete export of the same project:

- `app/src/main/res/drawable/ic_launcher_background.xml`
- `app/src/main/res/drawable/ic_launcher_foreground.xml`
- `app/src/main/res/drawable/ic_launcher_monochrome.xml`
- `app/src/main/res/drawable-nodpi/ic_search_brand.png`
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- `app/src/main/res/mipmap-xxxhdpi/ic_launcher.png`
- `app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png`
- `app/src/main/res/xml/backup_rules.xml`
- `app/src/main/res/xml/data_extraction_rules.xml`
- `app/src/main/res/xml/file_paths.xml`
- `app/src/main/res/xml/network_security_config.xml`
- `app/src/main/assets/blocklists/ads_hosts.txt`
- `app/src/main/assets/blocklists/trackers_hosts.txt`

## Configuration Adjustments

| File | Change | Reason |
| --- | --- | --- |
| `app/build.gradle.kts` | `compileSdk = 36`, `targetSdk = 36` (was 35) | Match the specified application identity |
| `app/src/main/AndroidManifest.xml` | `tools:targetApi="36"` (was 35) | Align lint target-api hint with SDK 36 |
| `settings.gradle.kts` | `rootProject.name = "search"` (was `SearchBrowser`) | Match new repository name |
| `app/src/main/java/.../GitHubReleaseRepository.kt` | Release API / releases page URLs point to `sneezerray/search` (was `sneezerray/Search-`) | Decouple the new repository from the existing `Search-` repository |
| `.gitignore` | Replaced minimal web-project ignore with full Android/Gradle exclusions | Prevent build caches, `local.properties`, APKs, and signing keys from being committed |

## Excluded From Repository

- Generated build caches: `app/build/`, `.gradle/`, `local.properties`
- AI Studio / web-applet scaffolding (`.aistudio/`, `.env.example`, `metadata.json`, `package.json`, `bun.lock`, `index.html`, `src/App.tsx`, `src/main.tsx`, `src/index.css`, `tsconfig.json`, `vite.config.ts`, `public/assets/aistudio/`)
- Secrets and signing keys: none were found in the source folder

## License

The developer-provided master specification (`search master prompt-everything must be done on GitHub.txt`) declares Search as **proprietary freeware — NOT open source**. A `LICENSE` file stating this was added; third-party components remain under their own licenses. See `LICENSE` and `docs/ASSETS.md`.

## Icon and Notification Sound Updates

After the initial publication, the developer added new assets in `/storage/emulated/0/Download/search assets/`:

- `search new app icon.jpg` (2048×2048, deep-navy aurora with purple/blue/cyan gradients) was imported as:
  - `app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png` and `ic_launcher_round.png` (circular mask).
  - `app/src/main/res/drawable-nodpi/ic_search_brand.png` (used by the in-app brand mark).
  - Adaptive launcher icons (`mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`) now use the new brand asset as foreground and a deep-navy vector as background; the obsolete vector `ic_launcher_foreground.xml` / `ic_launcher_monochrome.xml` were removed.
- `Nudge.ogg` from Wikimedia Commons (CC0) was downloaded to `app/src/main/res/raw/notification_chime.ogg` and applied to the download notification channel via `NotificationChannel.setSound(...)`.
- The four UI reference JPEGs and the two instruction/spec TXT files were copied verbatim into `search assets/`.

See `docs/ASSETS.md` for the complete asset inventory and attribution.

## Verification Status

- **Static check:** All manifest resource references (`@mipmap/*`, `@xml/*`, `@string/*`, `@style/*`) and Kotlin `R.string.*` references resolve to files in this repository.
- **Build:** Not executed at the owner's explicit request ("after uploading dont build yet"). Compilation, install compatibility, and runtime functionality are therefore **unverified**.
- **Cached evidence:** Pre-existing unit test reports in the source folder's `app/build/test-results/` show 5 passing tests (`ExtensionEngineTest`, `UrlUtilsTest`) from an earlier build of the same sources on 2026-11-29; `UpdateVersionTest` has no cached result.
- **SDK 36 caveat:** AGP 8.7.3 is retained from the original project; building with `compileSdk = 36` requires Android SDK Platform 36 to be installed locally. If AGP reports an incompatibility with API 36, upgrading AGP (and Gradle/Kotlin accordingly) is the next step.
