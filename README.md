# LumaTube

LumaTube is an open-source, ad-free Android YouTube client built with Kotlin, Jetpack Compose, Material You, Media3, and NewPipeExtractor. It runs fast, blocks video ads and sponsors out of the box, builds personalized local recommendations, and never asks for your Google password.

## Highlights

- **Personalized "For You" Feed** — Local on-device recommendation engine blends Trending with fresh videos based on your watch history, subscriptions, and search history (zero cloud tracking).
- **Connect Your YouTube Subscriptions (Privately)** — Import your real YouTube subscriptions in seconds via Google Takeout `subscriptions.csv` (Settings → Connect YouTube Account) or full JSON backup/restore.
- **Custom Theme Builder + 8 Presets** — Choose **OLED**, **Midnight**, **Emerald**, **Amethyst**, **Sakura**, **Sunset**, **Light**, **System**, or build your own **Custom Theme** with 10 accent swatches and 4 background bases — all with smooth animated color transitions.
- **Fast Media3 Video Player** — Tuned `DefaultLoadControl` (1.5s start buffer), OkHttp connection pooling, `NewPipeExtractor v0.27.1`, automatic Adaptive → Progressive → HLS fallback, and crisp Material 3 scrollable action pills.
- **Ad-Block & SponsorBlock** — Strips video ads automatically, highlights sponsor/intro/outro segments on the seek bar, supports auto-skip or manual Skip Segment pill, and includes a **Hide Shorts** filter.
- **Smooth Animations & Gestures** — Spring-animated expandable mini-player, smooth theme color morphing, `animateContentSize` descriptions, double-tap ±10s seek, vertical swipe brightness/volume, and pinch-to-zoom fill/fit.
- **Local Library & Background Play** — Subscriptions, watch history (with resume timestamps), watch later, custom playlists, `MediaSessionService` background audio, lock-screen controls, and Picture-in-Picture (PiP).

## Tech Stack

| Layer | Library |
| --- | --- |
| Language & Async | Kotlin 2.0, Coroutines, StateFlow |
| UI & Animations | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | Clean MVVM + lightweight manual DI (`AppContainer`) |
| Stream Extraction | NewPipeExtractor `v0.27.1` (isolated behind `YouTubeRepository`) |
| Playback | AndroidX Media3 `1.5.1` (ExoPlayer, HLS, OkHttp DataSource, `MediaSessionService`) |
| Storage | Room `2.6.1` (SQLite) + Preferences DataStore `1.1.1` |
| Networking & Images | OkHttp `4.12` (connection pool), Coil `2.7` (128 MB disk cache), Kotlinx Serialization |
| SDK | Min SDK 26 (Android 8.0+), Target/Compile SDK 35 |

## How to Import Your YouTube Subscriptions

1. In LumaTube, open **Settings → Connect YouTube Account**.
2. Tap **1. Export from Google Takeout** (signs in privately in your browser) and download your YouTube `subscriptions.csv`.
3. Tap **2. Import subscriptions.csv** and select the downloaded file. All your subscribed channels sync locally right away!

## Build & Release (GitHub Actions)

- Push to `main` builds a **debug APK** (`LumaTube-debug` artifact).
- Push a version tag (`v*`, e.g., `v1.2.0`) to build a **signed release APK** and publish it to **GitHub Releases** using repository secrets:
  - `RELEASE_KEYSTORE_BASE64`
  - `KEYSTORE_PASSWORD`
  - `KEY_ALIAS`
  - `KEY_PASSWORD`

## Install & Auto-Update with Obtainium

1. Open **Obtainium** → **Add App**.
2. Paste `https://github.com/Apurvajha1/LumaTube`.
3. Choose **GitHub** and tap **Add**. Obtainium will pull every signed release APK automatically.

## License

Open-source under the GNU General Public License v3.0 (GPL-3.0). See [gnu.org/licenses/gpl-3.0](https://www.gnu.org/licenses/gpl-3.0.html) for terms.
