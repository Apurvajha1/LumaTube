# FAQ & Troubleshooting (`v1.3.1`)

## Does LumaTube need a Google account?
No. Subscriptions, watch history, watch later, playlists, and preferences live strictly on your device in Room and DataStore.

## How do I import my YouTube subscriptions or history?
Export your data from [Google Takeout](https://takeout.google.com) and import the file via **Settings → Backup & Data**. `BackupManager` auto-detects UTF-8 BOM-safe `subscriptions.csv`, `watch-history.json`, `playlists.csv`, and LumaTube backup JSON.

## Why did a dislike count briefly blink?
Fixed in `v1.3.0`: both `ExpandablePlayerSheet` and `WatchActionRail` cache the last non-zero dislike count per `videoId` and keep a minimum pill width so asynchronous updates never jump between text and numbers.

## Why do subtitles look different on Android 8–11?
Hardware blur inside `Modifier.lumaGlass()` is enabled only on Android 12+ (`API 31+`). Older devices automatically receive a crisp translucent surface with `1.dp` top-lit specular borders.

## How does the app handle playback errors?
Temporary HTTP `403`, `410`, or `429` stream URL failures trigger a fresh stream extraction while preserving playback position, speed, and play/pause state. If recovery also fails, an inline retry control is shown rather than an infinite spinner.

## Where should I report bugs?
Open an issue at [github.com/Apurvajha1/LumaTube/issues](https://github.com/Apurvajha1/LumaTube/issues) with your Android version, app version (`v1.3.1`), and steps to reproduce.

### Is Google login required?
No. LumaTube still works completely without an account. Signing in under **Settings → Google Account** is optional and only used locally to import your watch history, subscriptions, Watch Later, and Liked Videos.
