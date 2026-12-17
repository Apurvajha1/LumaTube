# LumaTube

LumaTube is an open-source, ad-free Android YouTube client built with Kotlin, Jetpack Compose, Material You, Media3, and NewPipeExtractor. It runs smoothly with YouTube-style drag gestures, blocks video ads and sponsors out of the box, supports Metrolist-style Google account sign-in via an in-app WebView, and builds personalized local recommendations.

## What's New in v1.3.0

- **Real Google Account Login (Metrolist-style)** — Sign in directly inside an in-app WebView (Settings → Google Account). Session cookies are stored locally in DataStore and attached only to YouTube requests so you can use your signed-in session without any third-party servers.
- **YouTube-Style Drag Controls & Gestures** — Swipe **up** on the mini-player to expand, swipe **left/right** to dismiss with spring physics, drag **down** on the expanded player with GPU-accelerated `graphicsLayer` translation and scale, and scrub the seek bar with a live **floating timestamp preview pill**.
- **Crash & Stability Fixes** — Added coroutine exception guards and safe `Uri.parse` handling in `PlayerController`, switched foreground service startup to avoid Android 14+ background launch crashes, fixed Kotlin regex escape sequences in `FormatUtils`, and deduplicated LazyColumn keys across Home, Search, and Up Next queues.

## Highlights

- **Personalized "For You" Feed** — Local on-device recommendation engine blends Trending with fresh videos based on your watch history, subscriptions, and search history (zero cloud tracking).
- **Google Account Sign-In + Takeout Import** — Sign in with the Metrolist-style WebView flow, or import your real YouTube subscriptions privately via Google Takeout `subscriptions.csv` and JSON backup/restore.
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

## How to Sign In or Import Subscriptions

1. **Google Account (Metrolist-style)**: Open **Settings → Google Account**, tap **Sign in with Google**, and finish logging in. Session cookies stay local on your device and can be cleared anytime with **Sign out**.
2. **Google Takeout Import**: Open **Settings → Connect YouTube Account**, export `subscriptions.csv` from Google Takeout, and tap **Import subscriptions.csv** to sync all subscribed channels locally.

## Build & Release (GitHub Actions)

- Push to `main` builds a **debug APK** (`LumaTube-debug` artifact).
- Push a version tag (`v*`, e.g., `v1.3.0`) to build a **signed release APK** and publish it to **GitHub Releases** using repository secrets:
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
