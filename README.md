<div align="center">

# LumaTube

**An open-source, ad-free, local-first Android YouTube client built with Kotlin, Jetpack Compose, Material 3 Expressive, AndroidX Media3, and NewPipeExtractor.**

[![Latest Release](https://img.shields.io/github/v/release/Apurvajha1/LumaTube?style=for-the-badge&color=FF2E63)](https://github.com/Apurvajha1/LumaTube/releases)
[![Build Status](https://img.shields.io/github/actions/workflow/status/Apurvajha1/LumaTube/build.yml?branch=main&style=for-the-badge)](https://github.com/Apurvajha1/LumaTube/actions)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge)](LICENSE)
[![Android API](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)

</div>

---

## Key Features

- **Real Authenticated YouTube Feed (`youtubei/v1/browse`)**: Sign in via Google/YouTube to load your personalized **For You** home feed (`FEwhat_to_watch`) with continuation-token infinite scroll, live `INNERTUBE_API_KEY` & `clientVersion` extraction, and multi-variant `SAPISIDHASH` / `SAPISID1PHASH` / `SAPISID3PHASH` headers.
- **Full Account Sync & Interactive Actions**: Sync **Watch History** (`FEhistory`), **Subscriptions** (`FEsubscriptions`), **Watch Later** (`VLWL`), and **Liked Videos** (`VLLL`) into local Room storage, and send real **Like / Dislike / Subscribe** actions back to YouTube.
- **Inline Shorts Player + Removal Toggle**: Full-bleed vertical **Shorts** feed powered by a single shared, recycled **ExoPlayer** instance (only the active Short decodes/plays), double-tap heart burst to Like, right action rail (**Like**, **Dislike**, **Save**, **Share**, **Open Player**, rotating audio disc), and a mute toggle. Disable **Settings → Content, Shorts & SponsorBlock → Show Shorts** to hide Shorts completely.
- **Power-User Media3 Video Player**: Background audio & PiP, edge swipe brightness/volume, double-tap skip, hold for **2× speed**, playback speed up to **3.0×**, SponsorBlock auto-skip, **Stats for Nerds**, Sleep Timer, Loop, **Like / Dislike** pills with spring bounce + haptics, and a dedicated **scrollable Description sheet** with clickable timestamps and URLs.
- **Expressive Material 3 Settings & Theme Engine**: Grouped rounded cards with live status pills (*Signed In / Expired / Guest*, *Shorts ON/OFF*, *Theme*), **OLED Black (`#000000`)**, **9 palettes**, Custom Theme Builder, density & font scaling, and a rich **About** screen with changelog, credits, GitHub update check, and **Copy Debug Info**.
- **Privacy-First Local Storage**: No telemetry, no ads, no third-party tracking servers. Takeout CSV import, JSON backup/restore, and encrypted local cookie storage.

## Installation

### GitHub Releases (Recommended)
1. Open [**LumaTube Releases**](https://github.com/Apurvajha1/LumaTube/releases).
2. Download the latest signed release `.apk`.
3. Install it on Android 8.0+ (API 26+).

### Obtainium
Add `https://github.com/Apurvajha1/LumaTube` in **Obtainium** to track and install GitHub Release APK updates automatically.

### Build from Source
```bash
git clone https://github.com/Apurvajha1/LumaTube.git
cd LumaTube
./gradlew assembleDebug
```
Requires JDK 17 and Android SDK API 35.

## How YouTube Account Sync Works & Privacy

- When you sign in via **Settings → Account & Sync**, `GoogleLoginScreen` uses the same `User-Agent` as `OkHttpDownloader` and waits for `onPageFinished` on `youtube.com` so `SID`, `LOGIN_INFO`, `SAPISID`, `__Secure-1PAPISID`, and `__Secure-3PAPISID` finish writing before capturing them.
- Cookies are stored locally on your device inside DataStore and **never** sent anywhere except directly to `youtube.com`.
- If a session expires or returns HTTP `401`/`403`, LumaTube surfaces the exact error and shows a **Sign in again** banner instead of silently substituting generic trending videos.

## Troubleshooting

See [`docs/TROUBLESHOOTING.md`](docs/TROUBLESHOOTING.md) for quick fixes for login, Shorts playback, R8/ProGuard, and GitHub Actions CI builds.

## Documentation

- [`CHANGELOG.md`](CHANGELOG.md) — Release history (Keep a Changelog format)
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — MVVM layers, player pipeline & DI
- [`docs/CUSTOMIZATION.md`](docs/CUSTOMIZATION.md) — Theme engine & preferences
- [`docs/PRIVACY_AND_ACCOUNT.md`](docs/PRIVACY_AND_ACCOUNT.md) — Local-first auth & cookies
- [`docs/TROUBLESHOOTING.md`](docs/TROUBLESHOOTING.md) — Common issues & fixes

## License

Licensed under **GPL-3.0**. Built with Kotlin, Jetpack Compose, Material 3, AndroidX Media3/ExoPlayer, NewPipeExtractor, Room, DataStore, OkHttp, Coil, and SponsorBlock.
