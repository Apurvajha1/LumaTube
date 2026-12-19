<div align="center">

<img src="docs/assets/lumatube-icon.svg" width="112" height="112" alt="LumaTube App Icon" />

# LumaTube

**An open-source, ad-free, local-first Android YouTube client with real personalized recommendations, inline Shorts playback, SponsorBlock, and Expressive Material 3.**

[![Release v1.0.0](https://img.shields.io/badge/Release-v1.1.0-FF2E63?style=for-the-badge)](https://github.com/Apurvajha1/LumaTube/releases/latest)
[![Build Status](https://img.shields.io/github/actions/workflow/status/Apurvajha1/LumaTube/build.yml?branch=main&style=for-the-badge&label=CI%20Build)](https://github.com/Apurvajha1/LumaTube/actions)
[![Android API](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge)](https://www.gnu.org/licenses/gpl-3.0.en.html)
[![Obtainium Ready](https://img.shields.io/badge/Obtainium-Ready-6C5CE7?style=for-the-badge)](https://github.com/ImranR98/Obtainium)

<p>
  <a href="#features"><strong>Features</strong></a> •
  <a href="#screenshots"><strong>Screenshots</strong></a> •
  <a href="#download"><strong>Download</strong></a> •
  <a href="#release-cycle--roadmap"><strong>Release Cycle & Roadmap</strong></a> •
  <a href="#documentation"><strong>Documentation</strong></a> •
  <a href="#privacy--security"><strong>Privacy</strong></a> •
  <a href="#faq"><strong>FAQ</strong></a>
</p>

</div>

---

## Features

| Category | What LumaTube Delivers |
| :--- | :--- |
| **Playback & Media3 Engine** | Powered by **AndroidX Media3 / ExoPlayer (`1.5.1`)** with edge swipes for brightness & volume, horizontal seek preview, configurable double-tap skip, hold-for-`2×` speed, playback speed up to **`3.0×`**, Wi-Fi vs. mobile data quality defaults, audio-only mode, background playback, Picture-in-Picture (PiP), Loop, Sleep Timer, **SponsorBlock** auto-skip with seekbar markers, **Stats for Nerds**, working **Like / Dislike** pills (spring bounce + haptic), and a scrollable **Description sheet** with clickable timestamps & links. |
| **Shorts Experience** | Dedicated vertical `VerticalPager` powered by a **single shared, recycled ExoPlayer** (only the visible Short plays; progressive → adaptive `MergingMediaSource` → HLS fallback), full-bleed dark scrims, right action rail (*Like, Dislike, Save, Share, Open Player*, rotating audio disc), double-tap heart burst, tap-to-pause, mute toggle, razor-thin progress bar, and a complete **"Show Shorts" removal toggle** in Settings. |
| **Real YouTube Sync** | Authenticated InnerTube (`youtubei/v1/browse`) fetches your real **For You** feed (`FEwhat_to_watch`) with continuation-token infinite scroll, live `INNERTUBE_API_KEY` & `clientVersion` extraction, and multi-variant `SAPISIDHASH` / `1PHASH` / `3PHASH` headers. Automatically imports **Watch History** (`FEhistory`), **Subscriptions** (`FEsubscriptions`), **Watch Later** (`VLWL`), and **Liked Videos** (`VLLL`) into Room — plus full local guest mode when signed out. |
| **UI, Themes & Motion** | Metrolist-inspired **Material 3** design with **True AMOLED Black (`#000000`)**, Material You Dynamic Color, Dark/Light/System modes, 9 palettes, Custom Theme Builder, card density & font scaling, skeleton shimmer loaders, smooth floating mini-player ↔ full-player transitions, Library summary count grid, and a crisp Adaptive + Android 13+ Monochrome icon. |

---

## Screenshots

> Drop real device captures into [`docs/screenshots/`](docs/screenshots/README.md) (`for-you.png`, `watch-player.png`, `shorts.png`, `settings-themes.png`, `library-sync.png`) to populate the gallery automatically.

<div align="center">

| For You Feed | Watch Player | Shorts | Settings & Themes | Library & Sync |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/for-you.png" width="160" alt="For You Feed (add docs/screenshots/for-you.png)" /> | <img src="docs/screenshots/watch-player.png" width="160" alt="Watch Player (add docs/screenshots/watch-player.png)" /> | <img src="docs/screenshots/shorts.png" width="160" alt="Shorts (add docs/screenshots/shorts.png)" /> | <img src="docs/screenshots/settings-themes.png" width="160" alt="Settings & Themes (add docs/screenshots/settings-themes.png)" /> | <img src="docs/screenshots/library-sync.png" width="160" alt="Library & Sync (add docs/screenshots/library-sync.png)" /> |

</div>

---

## Download

### Latest Release APK (Recommended)
[**⬇ Download LumaTube-v1.1.0.apk**](https://github.com/Apurvajha1/LumaTube/releases/latest) — signed release builds are published automatically by GitHub Actions for Android `8.0+` (`API 26–35`).

### Obtainium (Automatic Updates)
Add this repository URL inside **Obtainium**:
```text
https://github.com/Apurvajha1/LumaTube
```
Obtainium tracks GitHub Releases and notifies you whenever a new signed APK ships.

<details>
<summary><strong>Build from Source (Android Studio / Gradle CLI / Termux)</strong></summary>

Requires **JDK 17** and **Android SDK API 35**.
```bash
git clone https://github.com/Apurvajha1/LumaTube.git
cd LumaTube
./gradlew assembleDebug
```
Full signing secrets, R8/ProGuard notes, and CI details are documented in [`docs/BUILDING.md`](docs/BUILDING.md).
</details>

---

## Release Cycle & Roadmap

LumaTube follows **Semantic Versioning** (`vMAJOR.MINOR.PATCH`):
- **Patch (`v1.x.y`)**: Rapid bug fixes, NewPipeExtractor/InnerTube extraction fixes, and crash patches.
- **Minor (`v1.x.0`)**: Planned feature batches (player upgrades, offline tools, discovery, and UI refinements).
- **Major (`v2.0.0+`)**: Architectural milestones.

| Version | Focus | Status |
| :--- | :--- | :--- |
| **`v1.1.0`** | Official launch — authenticated InnerTube sync, inline ExoPlayer Shorts, Like/Dislike, scrollable Description, Expressive M3 Settings/About/Library, Adaptive Icon & full docs | ✅ Completed |
| **`v1.1.0`** | Offline download manager, storyboard seekbar previews, JSON/CSV playlist import/export & subtitle presets | 📋 Planned |
| **`v1.2.0`** | Keyword/channel muting rules, enhanced audio-only mode, equalizer/loudness normalization & Wi-Fi prefetching | 📋 Planned |
| **`v1.3.0+`** | Tablet/foldable adaptive layouts, encrypted backups & community-requested integrations | 💡 Exploring |

See the full checklist in [`ROADMAP.md`](ROADMAP.md) and release notes in [`CHANGELOG.md`](CHANGELOG.md).

---

## Documentation

| Guide | Description |
| :--- | :--- |
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | MVVM + Repository layers, Mermaid data-flow diagram, Shorts ExoPlayer pool & mini-player state |
| [`docs/YOUTUBE_SYNC_GUIDE.md`](docs/YOUTUBE_SYNC_GUIDE.md) | WebView login, `SAPISIDHASH` / `1PHASH` / `3PHASH` auth, InnerTube endpoints & guest mode |
| [`docs/USER_GUIDE.md`](docs/USER_GUIDE.md) | Gestures table, SponsorBlock rules, themes, hiding Shorts, Obtainium & backup/restore |
| [`docs/BUILDING.md`](docs/BUILDING.md) | Local builds, GitHub Actions CI, release signing secrets & R8/ProGuard rules |
| [`docs/TROUBLESHOOTING.md`](docs/TROUBLESHOOTING.md) | FAQ for login/feed, Shorts buffering, extraction errors, R8 & background playback |
| [`CONTRIBUTING.md`](CONTRIBUTING.md) | Branch/PR workflow, code style, testing & mandatory documentation checklist |
| [`SECURITY.md`](SECURITY.md) | Responsible vulnerability disclosure & local cookie handling policy |

---

## Privacy & Security

- **Zero Ads & Zero Telemetry**: LumaTube contains no advertising SDKs, analytics trackers, or external backend servers.
- **On-Device Account Storage**: If you sign in, session cookies (`SAPISID`, `__Secure-1PAPISID`, `__Secure-3PAPISID`, `SID`, `LOGIN_INFO`) stay inside local Android DataStore and are sent **only** directly to `youtube.com`.
- **Local Library**: Subscriptions, watch history, Watch Later, and custom playlists live in a local **Room** database on your device.
- **Guest Mode**: Signing in is completely optional — anonymous browsing, search, playback, and local playlists work out of the box.

---

## FAQ

<details>
<summary><strong>Why doesn't my old login show personalized recommendations?</strong></summary>
Sign out and sign back in once under <strong>Settings → Account & Sync</strong> after installing <code>v1.0.0</code>. That refreshes cookies with the matched <code>User-Agent</code> and extracts the live <code>INNERTUBE_API_KEY</code>.
</details>

<details>
<summary><strong>Can I completely remove Shorts?</strong></summary>
Yes. Toggle <strong>Settings → Content, Shorts & SponsorBlock → Show Shorts</strong> off to hide the Shorts tab from navigation and filter Shorts out of Home and Search.
</details>

<details>
<summary><strong>Where are updates published?</strong></summary>
Official signed APKs are published exclusively on <a href="https://github.com/Apurvajha1/LumaTube/releases">GitHub Releases</a> and work seamlessly with <strong>Obtainium</strong>.
</details>

---

<div align="center">
  Built with Kotlin, Jetpack Compose, Material 3, AndroidX Media3, NewPipeExtractor, Room, DataStore, OkHttp, Coil & SponsorBlock.
  <br />
  Licensed under <strong>GPL-3.0</strong>.
</div>
