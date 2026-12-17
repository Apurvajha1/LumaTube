<div align="center">

<img src="https://img.shields.io/badge/LumaTube-v1.5.0-FF2E63?style=for-the-badge&logo=youtube&logoColor=white" alt="LumaTube v1.5.0" />

# LumaTube

**A crisp, ad-free, open-source YouTube client for Android — real account sync, standalone Settings & Theme Studio, Shorts with a complete removal toggle, and a power-user Media3 player.**

[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-34D399?style=flat-square&logo=android&logoColor=white)](https://github.com/Apurvajha1/LumaTube)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-A78BFA?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![License](https://img.shields.io/badge/License-GPL--3.0-4DA3FF?style=flat-square)](https://www.gnu.org/licenses/gpl-3.0.html)
[![Releases](https://img.shields.io/github/v/release/Apurvajha1/LumaTube?style=flat-square&color=FB923C)](https://github.com/Apurvajha1/LumaTube/releases)

[Features](#-highlights) • [Architecture](#-architecture) • [Install & Obtainium](#-install--build) • [Docs](#-documentation)

</div>

---

## ✨ Highlights

### 1. Real YouTube Account Sync (No "Login for Show")
- Sign in through the in-app Google WebView; cookies are merged cleanly across `youtube.com`, `m.youtube.com`, and `accounts.google.com` and kept strictly inside Android's local app sandbox.
- `YouTubeAccountFeedApi` pulls your **real personalized Home recommendations** (`FEwhat_to_watch` + HTML `ytInitialData` fallback) and **Subscriptions** (`FEsubscriptions`) using `SAPISIDHASH` authentication.
- Automatic login import via `AccountSyncManager` syncs **Watch History**, **Liked Videos**, **Subscriptions**, and **Watch Later** into the local Room database—plus a manual **Sync Now** button and clear **Session expired / Re-authenticate** prompt if cookies expire.
- Works completely anonymously too if you prefer staying signed out.

### 2. Dedicated Settings Architecture & Theme Studio
- **Clean, distraction-free Home bar** — zero theme pickers or ad-free badges plastered on the Home feed.
- **Standalone Settings hub** organized into dedicated sub-pages:
  - **Appearance & Themes** — Live preview card, 9 presets (**OLED `#000000`**, **Midnight**, **Emerald**, **Amethyst**, **Sakura**, **Sunset**, **Light**, **Custom**, **System**), Custom Theme Builder, Material You Dynamic Color, ambient glow, compact cards, font scale, and corner radius.
  - **Player & Gestures** — Wi-Fi / mobile quality, speed (`0.25×`–`3.0×`), pitch correction, double-tap seek (`5s`–`30s`), hold-for-`2×` speed, edge swipe brightness/volume, auto-play, background play, PiP, and **Stats for Nerds**.
  - **Content, Shorts & SponsorBlock** — Prominent **Show Shorts** toggle, startup tab, and per-category SponsorBlock controls.
  - **Account & Sync** — Sign in/out, live sync status, and manual **Sync Now**.
  - **Storage & Backup** — Google Takeout CSV import, JSON backup/restore, and history cleanup.

### 3. Shorts Integration + Complete Removal Toggle
- Dedicated **Shorts** tab with vertical swipe-snap paging (`VerticalPager`), share overlay, and one-tap expand into the full Media3 player.
- Turning off **Show Shorts** in **Settings → Content, Shorts & SponsorBlock** completely hides the Shorts tab from bottom navigation and filters Shorts out of Home & Subscriptions.

### 4. Power-User Media3 Video Player
- Smooth **drag-down-to-Home** gesture from the video center (`20–80%`) or handle/title area with velocity-aware spring physics.
- Left-edge brightness & right-edge volume swipes, **hold-for-2× speed**, double-tap seek, **controls lock**, **loop**, **sleep timer**, **ambient glow**, **share at current timestamp (`?t=XXs`)**, **Stats for Nerds**, **captions**, **audio-only mode**, **queue sheet**, and preserved **Add to Playlist** dialog.

---

## 🏗️ Architecture

```mermaid
flowchart LR
    UI["Jetpack Compose UI<br/>(Home • Shorts • Search • Library • Settings Hub)"] --> VM["MVVM ViewModels<br/>(StateFlow)"]
    VM --> REPO["YouTubeRepository<br/>(NewPipeExtractor v0.27.1)"]
    VM --> ACC["YouTubeAccountFeedApi<br/>(InnerTube + ytInitialData)"]
    ACC --> SYNC["AccountSyncManager"]
    SYNC --> DB["Room + DataStore<br/>(History • Liked • Subs • Settings)"]
    UI --> PL["PlayerController<br/>(Media3 ExoPlayer + PiP)"]
    PL --> SB["SponsorBlockApi"]
```

## 📚 Documentation

- **[Architecture & Tech Stack](docs/ARCHITECTURE.md)**
- **[Customization & Player Guide](docs/CUSTOMIZATION.md)**
- **[Account Sync & Privacy](docs/PRIVACY_AND_ACCOUNT.md)**

## 🚀 Install & Build

- **GitHub Releases**: Download the latest signed APK from [LumaTube Releases](https://github.com/Apurvajha1/LumaTube/releases).
- **Obtainium Auto-Updates**: Open Obtainium → **Add App** → paste `https://github.com/Apurvajha1/LumaTube` → choose **GitHub**.
- **CI/CD**: Pushing to `main` builds a debug APK artifact (`LumaTube-debug`); pushing a `v*` tag builds a signed release APK with a 15-minute timeout guard and publishes it automatically to GitHub Releases.

## 📄 License

Open-source under the **GNU General Public License v3.0 (GPL-3.0)**.
