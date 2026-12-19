# Features & Import Formats (`v1.3.1`)

## Watch Screen & Player

- **Centralized Media3 `1.11.1` Engine:** `SurfaceView` rendering with network-aware `DefaultLoadControl` buffering.
- **SponsorBlock Integration:** Anonymous segment lookup with `skippedSegmentIds` re-skip guard so rewinding or undoing does not trigger infinite skip loops.
- **Return YouTube Dislike & DeArrow:** Optional community ratings (cached per `videoId` to avoid pill flicker) and cleaner titles/thumbnails.
- **Clean HTML Descriptions (`DescriptionFormatter.kt`):** Converts `<br>`, decodes HTML entities (`&apos;`, `&amp;`, `&quot;`, `&#39;`), normalizes `<a href="...">` anchors, and extracts valid URLs and seekable timestamps.
- **VOD Duration Safety (`FormatUtils.kt`):** Displays `"LIVE"` strictly when `isLive == true`; regular VODs always show `MM:SS`.
- **Precision Controls:** Hold-to-2× speed, A-B segment repeat, ±33ms frame stepping, silence skipper, 3-second undo-seek, audio-only mode, 5-band EQ + loudness boost, subtitle presets, and PiP.

## On-Device Import & Backup (`BackupManager.kt`)

Open **Settings → Backup & Data** to export or import local data with UTF-8 BOM safety:

- **Google Takeout `subscriptions.csv`:** Imports channel ID, URL, and display name.
- **Google Takeout `watch-history.json`:** Deduplicates video IDs and imports titles/channels locally.
- **Playlist CSV (`playlists.csv`):** Restores custom playlists with duplicate filtering.
- **LumaTube Backup JSON:** Full lossless snapshot of subscriptions, history, watch later, and playlists.

See also: [Architecture](ARCHITECTURE.md) • [FAQ](FAQ.md)

## Optional Google Account Sync
Open **Settings → Google Account** to sign in via an on-device WebView and import:
- **Watch History** (`FEhistory`, Shorts excluded)
- **Subscriptions** (`FEchannels`)
- **Watch Later** (`VLWL`)
- **Liked Videos** (`VLLL` → saved locally as a `Liked Videos` playlist)

Signing out clears session cookies while keeping your locally imported Room library intact.

### Two-Way Sync (v1.3.1)
- **Profile Display:** Shows your YouTube profile photo, channel name, and `@handle` in **Settings** and **Settings → Google Account**.
- **Send Watch History to YouTube:** Toggleable playback reporting via `videostatsPlaybackUrl` so watched videos sync back to your YouTube history.
- **Full Playlist Import & Export:** Imports user playlists from `FElibrary` and exports local Room playlists back to YouTube as private playlists via **Export Local Playlists to YouTube**.
