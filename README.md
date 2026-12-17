# LumaTube

LumaTube is an open-source, ad-free Android YouTube client built with Kotlin, Jetpack Compose, Material You (with pure `#000000` OLED dark mode), Media3, and NewPipeExtractor. No Google account is required — subscriptions, watch history, watch later, and custom playlists stay locally on your device.

## Features

- **Home & Subscriptions Feed** — Switch between Trending and your local Subscriptions feed (newest-first) with pull-to-refresh, infinite pagination, and shimmer skeletons.
- **Instant Search** — Debounced search suggestions, filter chips for Videos / Channels / Playlists, and local search history with one-tap clear.
- **Seamless Media3 Player** — Spring-animated expandable mini-player (swipe down to dock, tap to expand, swipe sideways to dismiss) backed by `MediaSessionService` for uninterrupted background audio, lock-screen/notification controls, and Picture-in-Picture (PiP).
- **Adaptive Streams & Controls** — Merges video + audio streams via Media3 `MergingMediaSource`, supports 144p–1080p+/Auto quality selection, playback speed (0.5x–2.0x), captions/subtitles, and audio-only mode.
- **Touch Gestures** — Double-tap left/right to seek ±10s, vertical swipe left for brightness / right for volume, pinch-to-zoom fill/fit.
- **SponsorBlock Integration** — Queries the public SponsorBlock API asynchronously, highlights segments directly on the seek bar, and supports both auto-skip and manual Skip Segment pill modes.
- **Local Library & Backup** — Subscriptions, Watch History (with resume timestamps), Watch Later, custom Playlists, and full JSON export/import via Android Storage Access Framework.
- **Material You & OLED Dark** — Dynamic Color on Android 12+, pure `#000000` OLED dark mode, System, and Light themes.

## Tech Stack

| Layer | Library |
| --- | --- |
| Language & Async | Kotlin 2.0, Coroutines, StateFlow |
| UI | Jetpack Compose, Material 3 (Dynamic Color + OLED `#000000`), Navigation Compose |
| Architecture | Clean MVVM + lightweight manual DI (`AppContainer`) |
| Stream Extraction | NewPipeExtractor `v0.26.3` (isolated behind `YouTubeRepository`) |
| Playback | AndroidX Media3 `1.5.1` (ExoPlayer, HLS, OkHttp DataSource, `MediaSessionService`) |
| Storage | Room `2.6.1` (SQLite) + Preferences DataStore `1.1.1` |
| Networking & Images | OkHttp `4.12`, Coil `2.7` (memory + 128 MB disk cache), Kotlinx Serialization |
| SDK | Min SDK 26 (Android 8.0+), Target/Compile SDK 35 |

## Build Instructions

### Option 1: GitHub Actions (Recommended)
1. Push this repository to GitHub.
2. Every push to `main` builds a **debug APK** and uploads it as the `LumaTube-debug` workflow artifact.
3. Pushing a version tag (`v*`, e.g., `v1.0.0`) builds a **signed release APK** and publishes a GitHub Release automatically using these repository secrets:
   - `RELEASE_KEYSTORE_BASE64` — base64-encoded `.jks` keystore
   - `KEYSTORE_PASSWORD`
   - `KEY_ALIAS`
   - `KEY_PASSWORD`

### Option 2: Local Build (Android Studio / CLI)
```bash
./gradlew assembleDebug
```
The output APK is located at `app/build/outputs/apk/debug/app-debug.apk`.
Note: If building from CLI without a wrapper jar, install Gradle 8.10.2 and run `gradle assembleDebug`.

## Installing with Obtainium

1. Open **Obtainium** and tap **Add App**.
2. Paste your GitHub repository URL: `https://github.com/<your-username>/LumaTube`.
3. Select **GitHub** as the source and enable **Include prereleases** only if you publish pre-releases.
4. Tap **Add** to install signed release APKs directly from GitHub Releases and receive automatic update checks.

## Project Structure

```
app/src/main/java/com/lumatube/app/
├── data/
│   ├── local/        # Room entities, DAOs, database, DataStore settings
│   ├── model/        # Immutable UI & backup serialization models
│   ├── remote/       # OkHttpDownloader, NewPipe YouTubeRepository, SponsorBlockApi
│   └── repository/   # LibraryRepository, JSON BackupManager
├── di/               # Lightweight manual DI container
├── player/           # PlaybackService (MediaSessionService), PlayerController
├── ui/
│   ├── channel/      # Channel details & paginated videos
│   ├── components/   # VideoCard, shimmer skeletons, error/empty states
│   ├── home/         # Trending & Subscriptions feed
│   ├── library/      # Subscriptions, History, Watch Later, Playlists
│   ├── navigation/   # NavHost, bottom bar, expandable player host
│   ├── player/       # ExpandablePlayerSheet, MiniPlayerBar, gestures, SponsorBlockSeekBar
│   ├── search/       # Debounced suggestions, filter chips, history
│   ├── settings/     # Theme, quality, PiP, SponsorBlock, JSON backup
│   └── theme/        # Material You + OLED #000000 theme
└── util/             # Formatting & network helpers
```

## License

Open-source under the GNU General Public License v3.0 (GPL-3.0). See [gnu.org/licenses/gpl-3.0](https://www.gnu.org/licenses/gpl-3.0.html) for terms.
