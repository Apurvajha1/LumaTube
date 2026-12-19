<div align="center">

<p align="center"><img src="docs/assets/hero-banner.svg" width="100%" alt="LumaTube v1.3.2" /></p>

**Long-form YouTube. Rebuilt for focus.**

An open-source, 100% on-device, privacy-first Android client (with optional on-device Google sign-in) engineered with **Kotlin**, **Jetpack Compose**, **Luma Glass AMOLED UI**, and **AndroidX Media3 `1.11.1`**.

[![Latest Release](https://img.shields.io/github/v/release/Apurvajha1/LumaTube?color=FF2E63&label=release)](https://github.com/Apurvajha1/LumaTube/releases/tag/v1.3.2)
[![Build Status](https://img.shields.io/github/actions/workflow/status/Apurvajha1/LumaTube/build.yml?label=CI%20build)](https://github.com/Apurvajha1/LumaTube/actions)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Media3](https://img.shields.io/badge/Media3-1.11.1-34D399)](https://developer.android.com/media/media3)
[![API](https://img.shields.io/badge/API-26%E2%80%9336-blue)](https://developer.android.com)
[![Website](https://img.shields.io/badge/Website-Live-FF7B3D)](https://apurvajha1.github.io/LumaTube/)

</div>


## Table of Contents

- [Why LumaTube?](#why-lumatube)
- [Core Features](#core-features)
- [Architecture Overview](#architecture-overview)
- [Tech Stack](#tech-stack)
- [Installation & First-Run Setup](#installation--first-run-setup)
- [Building From Source](#building-from-source)
- [Documentation](#documentation)
- [Contributing & Code Rules](#contributing--code-rules)
- [License & Credits](#license--credits)

## Why LumaTube?

<p align="center"><img src="docs/assets/pillars-grid.svg" width="100%" alt="LumaTube Core Pillars" /></p>

- **100% On-Device & Account-Free:** Subscriptions, watch history, watch later, playlists, and preferences live locally in Room and DataStore.
- **AMOLED Luma Glass UI:** True `#000000` canvas, `1.dp` top-lit specular glass borders, tabular numerals (`tnum`), and safe API 31+ blur fallback.
- **Zero-Flicker Watch Screen:** Isolated `WatchActionRail` never receives ticking `currentPositionMs`; dislike counts cache per `videoId` so pill widths never jump.
- **Flagship Media3 `1.11.1` Playback:** Centralized `ExoPlayer` on `SurfaceView`, SponsorBlock with re-skip guard, A-B repeat, frame stepping, silence skipping, PiP, and audio-only mode.

## Core Features

| Area | Highlights |
| --- | --- |
| **UI & Motion** | 4 themes (AMOLED, Obsidian, Pure Light, Dynamic You), `Modifier.lumaGlass()`, `LumaMotion` springs, `tactilePress()`, shared-clock shimmer skeletons, 3-locale i18n (`en`, `hi`, `es`) |
| **Playback (`Media3 1.11.1`)** | `SurfaceView` rendering, network-tuned `DefaultLoadControl`, auto-retry on HTTP `403`/`410`/`429`, Hold-to-2× speed, A-B repeat, ±33ms frame step, silence skipper, 5-band EQ & loudness boost, subtitle presets |
| **Privacy & Data** | Local Room (`2.7.1`) + DataStore, UTF-8 BOM-safe Takeout importer (`subscriptions.csv`, `watch-history.json`, `playlists.csv`), LumaTube JSON backup/restore |
| **Power Tools** | SponsorBlock (with `skippedSegmentIds` re-skip guard), Return YouTube Dislike (cached), DeArrow, clean HTML description parsing (`HtmlCompat.fromHtml`), seekable timestamps |

## Architecture Overview

<p align="center"><img src="docs/assets/architecture-flow.svg" width="100%" alt="LumaTube Architecture Pipeline" /></p>

```mermaid
flowchart LR
    NP["NewPipeExtractor v0.27.1"] --> REPO["Repositories (OkHttp)"]
    REPO --> DB["Room 2.7.1 + DataStore"]
    DB --> STATE["@Immutable StateFlow"]
    STATE --> UI["Compose UI + Luma Glass"]
    STATE --> PLAYER["Media3 1.11.1 SurfaceView"]
```

```text
app/src/main/java/com/lumatube/app/
├── core/common/       # DescriptionFormatter, LocaleHelper, UiState
├── core/media/        # NetworkLoadControlFactory, Equalizer, SubtitlePreset, ShareTimestampHelper
├── data/local/        # Room entities, DAOs, LumaTubeDatabase, SettingsDataStore
├── data/remote/       # NewPipeYouTubeRepository, SponsorBlock, RYD, DeArrow, OkHttpDownloader
├── data/repository/   # LibraryRepository, BackupManager (auto-detect Takeout importer)
├── player/            # PlayerController, PlaybackService
├── ui/motion/         # LumaMotion, LumaHaptics, LumaSkeletons
├── ui/theme/          # LumaTokens, AmbientPaletteEngine, Color, Type, Theme
├── ui/player/         # ExpandablePlayerSheet, WatchActionRail, PlayerControlsOverlay, MiniPlayerBar
├── ui/home/           # Home feed & ViewModel
├── ui/search/         # Search & ViewModel
├── ui/library/        # Local Subscriptions, History, Watch Later & Playlists
└── ui/settings/       # Settings hub, Appearance/Language, Player, Content, Backup, About
```

## Tech Stack

| Layer | Technology | Version |
| --- | --- | --- |
| Language | Kotlin | `2.2.10` |
| Annotation Processing | KSP | `2.2.10-2.0.2` |
| UI Framework | Jetpack Compose BOM | `2024.12.01` |
| Playback | AndroidX Media3 (`exoplayer`, `dash`, `hls`, `okhttp`, `session`, `ui`) | `1.11.1` |
| Extraction | NewPipeExtractor | `v0.27.1` |
| Local Database | Room | `2.7.1` |
| Preferences | DataStore Preferences | `1.1.1` |
| Networking & Images | OkHttp / Coil | `4.12.0` / `2.7.0` |
| Serialization | kotlinx.serialization JSON | `1.7.3` |
| Android SDK | `minSdk 26` / `compileSdk 36` / `targetSdk 35` | API 26–36 |

## Installation & First-Run Setup

1. Download **`LumaTube-v1.3.2.apk`** from [GitHub Releases](https://github.com/Apurvajha1/LumaTube/releases/tag/v1.3.2) (or add `https://github.com/Apurvajha1/LumaTube` in **Obtainium**).
2. Install on Android 8.0+ (`API 26–36`).
3. *(Optional)* Open **Settings → Backup & Data** to import Google Takeout `subscriptions.csv`, `watch-history.json`, `playlists.csv`, or a LumaTube JSON backup.

## Building From Source

Prerequisites: **JDK 17** and **Android SDK 36**.

```bash
git clone https://github.com/Apurvajha1/LumaTube.git
cd LumaTube

# Verify string parity across en/hi/es and release version metadata
python3 scripts/check_i18n_and_release.py

# Build debug or release APK
./gradlew assembleDebug
./gradlew assembleRelease
```

Release APKs are emitted dynamically as `LumaTube-v<versionName>.apk` (currently **`LumaTube-v1.3.2.apk`**). GitHub Actions signs and publishes tagged releases automatically via `.github/workflows/build.yml`.

## Documentation

- [Architecture & State Isolation](docs/ARCHITECTURE.md)
- [Design System & Luma Glass Tokens](docs/DESIGN_SYSTEM.md)
- [Features & Import Formats](docs/FEATURES.md)
- [Building, R8 & CI Guide](docs/BUILDING.md)
- [FAQ & Troubleshooting](docs/FAQ.md)
- [Changelog](CHANGELOG.md)

## Contributing & Code Rules

- Keep PRs focused, with **zero placeholder comments**, **zero silent `catch {}` blocks**, and `@Immutable` UI state models for hot-path composables.
- Run `python3 scripts/check_i18n_and_release.py` before opening a PR whenever editing strings or version numbers.

## License & Credits

LumaTube is licensed under the **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)**. See **[NOTICE](NOTICE)** for full third-party notices and disclaimers.

| Component / Service | License |
| --- | --- |
| **LumaTube** | [GPL-3.0](LICENSE) |
| [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) (`v0.27.1`) | GPL-3.0 |
| [AndroidX Media3 / ExoPlayer](https://developer.android.com/media/media3) (`1.11.1`) | Apache-2.0 |
| [Jetpack Compose, Material 3, Room (`2.7.1`) & DataStore](https://developer.android.com/jetpack) | Apache-2.0 |
| [Kotlin (`2.2.10`), Coroutines & Serialization](https://github.com/JetBrains/kotlin) | Apache-2.0 |
| [OkHttp (`4.12.0`)](https://github.com/square/okhttp) | Apache-2.0 |
| [Coil (`2.7.0`)](https://github.com/coil-kt/coil) | Apache-2.0 |
| [Rhino JS Engine](https://github.com/mozilla/rhino) *(via NewPipeExtractor)* | MPL-2.0 |
| [SponsorBlock](https://sponsor.ajay.app) | CC BY-NC-SA 4.0 / AGPL-3.0 |
| [Return YouTube Dislike](https://returnyoutubedislike.com) | GPL-3.0 |
| [DeArrow](https://dearrow.ajay.app) | CC BY-NC-SA 4.0 |
