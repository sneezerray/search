# Asset Inventory and Attribution

This document lists every developer-supplied asset, where it was imported, and its license.

## UI reference images (developer-provided)

Source folder: `/storage/ememuulated/0/Download/search assets` — copied verbatim into `search assets/`:

| File | Purpose |
| --- | --- |
| `home tab ui.jpg` | Homepage / address-bar design reference |
| `tabs ui for search.jpg` | Tab overview design reference |
| `settings ui for search.jpg` | Settings design reference |
| `Notifications ui design for search(how they appear on notification bar).jpg` | Notification design reference |
| `search new app icon.jpg` | New app icon (2048×2048, deep-navy aurora with purple/blue/cyan gradients) |
| `search master prompt-everything must be done on GitHub.txt` | Master implementation specification |
| `mandatory instructions.txt` | Additional mandatory project instructions |

Palette sampled from these images (dark glassmorphism): deep navy `#070E1E`/`#0A1022`, frosted surfaces `#161D2E`/`#28303D`, aurora purple `#7C3F90`, indigo `#27386F`, cyan `#247284`.

## Imported into the app (`app/src/main/res/`)

| File | Source | Usage |
| --- | --- | --- |
| `mipmap-mdpi/ic_launcher.png`, `mipmap-hdpi/ic_launcher.png`, `mipmap-xhdpi/ic_launcher.png`, `mipmap-xxhdpi/ic_launcher.png`, `mipmap-xxxhdpi/ic_launcher.png` | `search new app icon.jpg` (resized, quality preserved) | Legacy launcher icons |
| `mipmap-mdpi/ic_launcher_round.png`, … | `search new app icon.jpg` (circular mask) | Round launcher icons |
| `drawable-nodpi/ic_search_brand.png` | `search new app icon.jpg` (2048×2048 PNG) | In-app Search brand mark |
| `mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml` | adapted | Adaptive launcher icons (API 26+) |
| `drawable/ic_launcher_background.xml` | deep-navy vector matching the icon background | Adaptive icon background |

The obsolete adaptive-icon vector files (`ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`) were removed; the new brand asset is used for foreground/monochrome.

## Notification sound

| File | Source | License |
| --- | --- | --- |
| `raw/notification_chime.ogg` | [Wikimedia Commons: File:Nudge.ogg](https://commons.wikimedia.org/wiki/File:Nudge.ogg) | CC0 (Public Domain Dedication); Credit: google; Source: https://upload.wikimedia.org/wikipedia/commons/7/78/Nudge.ogg |

It is applied to the download notification channel in `DownloadCoordinator.ensureNotificationChannel()` via `NotificationChannel.setSound(...)`, with `AudioAttributes` usage `USAGE_NOTIFICATION` / content type `CONTENT_TYPE_SONIFICATION`.

## Blocklist assets

`assets/blocklists/ads_hosts.txt`, `assets/blocklists/trackers_hosts.txt` — restored from the companion archive (`search browser.zip`) as noted in `docs/RECOVERY_NOTES.md`.

## License

Search is proprietary freeware; its source is not released under an open-source license (see `LICENSE`).
