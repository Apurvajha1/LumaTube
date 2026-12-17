<div align="center">

<img src="app/src/main/res/drawable/ic_launcher_foreground.xml" width="96" alt="LumaTube" />

# LumaTube

**An open-source, ad-free, local-first Android YouTube client with real personalized recommendations, inline Shorts playback, SponsorBlock, and Expressive Material 3.**

[![Release v1.0.0](https://img.shields.io/badge/Release-v1.0.0-FF2E63?style=for-the-badge)](https://github.com/Apurvajha1/LumaTube/releases)
[![Build Status](https://img.shields.io/github/actions/workflow/status/Apurvajha1/LumaTube/build.yml?branch=main&style=for-the-badge)](https://github.com/Apurvajha1/LumaTube/actions)
[![Android API](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge)](LICENSE)

[Features](#feature-showcase) • [Download](#installation) • [Obtainium](#obtainium) • [Sync & Privacy](#privacy--how-account-sync-works) • [Architecture](docs/ARCHITECTURE.md) • [Troubleshooting](docs/TROUBLESHOOTING.md)

</div>

---

## Feature Showcase

| Area | Highlights |
| :--- | :--- |
| **Real YouTube Sync** | Authenticated InnerTube (`youtubei/v1/browse`) with live `INNERTUBE_API_KEY` & `clientVersion` extraction, multi-variant `SAPISIDHASH` / `1PHASH` / `3PHASH` headers, continuation-token infinite scroll, and automatic History, Subscriptions, Watch Later & Liked Videos import into Room. |
| **Video Player** | AndroidX Media3/ExoPlayer with edge brightness & volume swipes, double-tap skip, hold-for-2× speed, speed up to `3.0×`, Sleep Timer, Loop, Background Audio & PiP, SponsorBlock auto-skip, **Stats for Nerds**, working **Like / Dislike** pills (spring bounce + haptics), and a scrollable **Description sheet** with clickable timestamps & links. |
| **Inline Shorts Player** | Full-bleed `VerticalPager` powered by a **single recycled ExoPlayer** (only the visible Short plays), progressive → adaptive `MergingMediaSource` → HLS fallback, double-tap heart burst, right action rail (*Like, Dislike, Save, Share, Open Player*), rotating disc, mute toggle, and a **Show Shorts** removal toggle in Settings. |
| **Material 3 Expressive UI** | Grouped rounded Settings cards with live status pills, OLED Black (`#000000`), 9 palettes, Custom Theme Builder, Library summary count grid, crisp Adaptive + Android 13+ Monochrome launcher icon, and a rich About page with changelog & debug info copy. |
| **Local-First Privacy** | Zero ads, zero telemetry, Takeout CSV import, JSON backup/restore, and session cookies stored strictly on-device. |

## Installation

### GitHub Releases (Recommended)
1. Visit [**LumaTube Releases**](https://github.com/Apurvajha1/LumaTube/releases).
2. Download the latest signed release `.apk` for **v1.0.0**.
3. Install on any Android 8.0+ (API 26+) device.

### Obtainium
Add the repository URL below in **Obtainium** to receive automatic signed release updates:
```text
https://github.com/Apurvajha1/LumaTube
```

### Build from Source
```bash
git clone https://github.com/Apurvajha1/LumaTube.git
cd LumaTube
./gradlew assembleDebug
```
Requires JDK 17 and Android SDK API 35.

## Privacy & How Account Sync Works

- Signing in via **Settings → Account & Sync** captures YouTube session cookies (`SAPISID`, `__Secure-1PAPISID`, `__Secure-3PAPISID`, `SID`, `LOGIN_INFO`) inside WebView using the **exact same `User-Agent`** as `OkHttpDownloader` and waits for `onPageFinished` before saving.
- Cookies are stored locally inside Android DataStore and sent **only** directly to `youtube.com`.
- If a session expires (`HTTP 401`/`403`), LumaTube surfaces the exact error and shows a **Sign in again** banner instead of silently substituting generic trending videos.
- See [`docs/SYNC_GUIDE.md`](docs/SYNC_GUIDE.md) for the full technical flow.

## Documentation

- [`CHANGELOG.md`](CHANGELOG.md) — Official `v1.0.0` release notes
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — MVVM layers, player pipeline & DI
- [`docs/SYNC_GUIDE.md`](docs/SYNC_GUIDE.md) — Authenticated InnerTube & cookie sync guide
- [`docs/CUSTOMIZATION.md`](docs/CUSTOMIZATION.md) — Theme engine & preferences
- [`docs/PRIVACY_AND_ACCOUNT.md`](docs/PRIVACY_AND_ACCOUNT.md) — Privacy model
- [`docs/TROUBLESHOOTING.md`](docs/TROUBLESHOOTING.md) — Common fixes & CI notes

## Contributing

Issues and pull requests are welcome at [`Apurvajha1/LumaTube`](https://github.com/Apurvajha1/LumaTube). Licensed under **GPL-3.0**.
