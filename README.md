<div align="center">

<img src="https://img.shields.io/badge/LumaTube-v1.4.0-FF4D6D?style=for-the-badge&logo=youtube&logoColor=white" alt="LumaTube v1.4.0" />

# LumaTube

**A fast, ad-free, open-source YouTube client for Android built with Kotlin, Jetpack Compose, Material 3, and Media3.**

[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-34D399?style=flat-square&logo=android&logoColor=white)](https://github.com/Apurvajha1/LumaTube)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-A78BFA?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![License](https://img.shields.io/badge/License-GPL--3.0-4DA3FF?style=flat-square)](https://www.gnu.org/licenses/gpl-3.0.html)
[![Releases](https://img.shields.io/github/v/release/Apurvajha1/LumaTube?style=flat-square&color=FB923C)](https://github.com/Apurvajha1/LumaTube/releases)

[Features](#-highlights) • [Documentation](#-documentation) • [Install & Build](#-build--install) • [Privacy](#-account--privacy)

</div>

---

## ✨ Highlights

| Area | What You Get |
| --- | --- |
| **Account-Powered Feed** | Sign in with your Google/YouTube account to pull your **real personalized Home recommendations** (`FEwhat_to_watch`) and **Subscriptions** (`FEsubscriptions`). Signed out? LumaTube blends a private, on-device **For You** feed from your local history and searches. |
| **YouTube-Style Drag & Player** | Drag **down** from the center of the video or the header bar to smoothly shrink back to Home. Left/right edges control **brightness & volume**, **hold for 2× speed**, **double-tap seek** (5s–30s), **lock controls**, **loop**, **sleep timer**, **ambient glow**, and **live timestamp preview** while scrubbing. |
| **Deep Customization** | 9 curated themes (**OLED**, **Midnight**, **Emerald**, **Amethyst**, **Sakura**, **Sunset**, **Light**, **System**, and a **Custom Theme Builder**), Material You Dynamic Color, compact video cards, configurable startup tab, default speed, and haptic feedback. |
| **Ad-Block & SponsorBlock** | Built-in ad stripping, SponsorBlock seek bar markers, auto-skip or manual Skip Segment pill, per-category toggles, and a **Hide Shorts** filter. |
| **Modern Adaptive Icon** | Deep obsidian-indigo gradient background, glowing coral-to-amber play prism, and Android 13+ monochrome themed icon support. |

## 🏗️ Architecture

```mermaid
flowchart LR
    UI["Jetpack Compose UI<br/>(Home • Player • Settings • Library)"] --> VM["ViewModels<br/>(StateFlow MVVM)"]
    VM --> REPO["YouTubeRepository<br/>(NewPipeExtractor v0.27.1)"]
    VM --> ACC["YouTubeAccountFeedApi<br/>(InnerTube + SAPISIDHASH)"]
    VM --> DB["Room + DataStore<br/>(History • Subs • Settings)"]
    UI --> PL["PlayerController<br/>(Media3 ExoPlayer + PiP)"]
    PL --> SB["SponsorBlockApi"]
    ACC --> COOK["AccountStore<br/>(Local Encrypted-by-OS Sandbox)"]
```

## 📚 Documentation

- **[Architecture & Tech Stack](docs/ARCHITECTURE.md)** — Module layout, gesture arbitration, and playback pipeline.
- **[Customization & Player Guide](docs/CUSTOMIZATION.md)** — Every theme, gesture, playback, and SponsorBlock setting explained.
- **[Account, Feeds & Privacy](docs/PRIVACY_AND_ACCOUNT.md)** — How optional Google sign-in, `SAPISIDHASH` recommendations, and Takeout CSV import work locally.

## 🚀 Build & Install

### GitHub Actions CI/CD
- Every push to `main` builds a **debug APK** artifact (`LumaTube-debug`).
- Every version tag (`v*`, e.g., `v1.4.0`) builds a **signed release APK** and publishes it automatically to **[GitHub Releases](https://github.com/Apurvajha1/LumaTube/releases)**.

### Auto-Update with Obtainium
1. Open **Obtainium** → **Add App**.
2. Paste `https://github.com/Apurvajha1/LumaTube`.
3. Select **GitHub** and tap **Add**. Obtainium notifies you whenever a new signed release is published.

## 🔒 Account & Privacy

LumaTube works completely **without an account** or with your **optional Google/YouTube sign-in**. When signed in, session cookies stay strictly inside Android's local app sandbox (`DataStore`) and are sent only to `youtube.com` / `googlevideo.com` to fetch your recommendations, subscriptions, and authenticated streams. Signing out clears all stored session cookies and WebView data immediately.

## 🛠️ Tech Stack

| Layer | Technology |
| --- | --- |
| Language & Async | Kotlin `2.0.21`, Coroutines, `StateFlow` |
| UI & Navigation | Jetpack Compose, Material 3, Navigation Compose |
| Video & Audio | AndroidX Media3 `1.5.1` (ExoPlayer, HLS, OkHttp DataSource, `MediaSessionService`) |
| Extraction | NewPipeExtractor `v0.27.1` + authenticated YouTube InnerTube feed client |
| Storage & Network | Room `2.6.1`, Preferences DataStore `1.1.1`, OkHttp `4.12`, Coil `2.7`, Kotlinx Serialization |
| Target | Min SDK `26` (Android 8.0+) • Compile/Target SDK `35` (Android 15) |

## 📄 License

Licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [gnu.org/licenses/gpl-3.0](https://www.gnu.org/licenses/gpl-3.0.html).
