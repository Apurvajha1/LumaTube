# Changelog

All notable changes to **LumaTube** are documented in this file.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and Semantic Versioning.

## [1.0.0] - 2026-12-18

Official first release of **LumaTube** — an open-source, ad-free, local-first Android YouTube client built with Kotlin, Jetpack Compose, Material 3 Expressive, AndroidX Media3/ExoPlayer, Room, DataStore, OkHttp, Coil, and NewPipeExtractor.

### Added
- **Authenticated InnerTube Sync (`YouTubeAccountFeedApi.kt` & `AccountSyncManager.kt`)**:
  - Live `INNERTUBE_API_KEY` and `INNERTUBE_CLIENT_VERSION` extraction from `youtube.com`.
  - Multi-variant `Authorization` headers (`SAPISIDHASH`, `SAPISID1PHASH`, `SAPISID3PHASH`).
  - Continuation-token infinite scroll for the personalized **For You** (`FEwhat_to_watch`) feed.
  - Automatic account library import on login: **Watch History** (`FEhistory`), **Subscriptions** (`FEsubscriptions`), **Watch Later** (`VLWL`), and **Liked Videos** (`VLLL`).
  - Working authenticated **Like / Remove Like / Dislike / Subscribe / Unsubscribe** endpoints.
- **Inline Shorts Player (`ShortsScreen.kt`)**:
  - Single shared, recycled `ExoPlayer` inside `VerticalPager` playing only the visible Short.
  - Progressive → adaptive `MergingMediaSource` → HLS stream fallback.
  - Right action rail (*Like*, *Dislike*, *Save*, *Share*, *Open Player*, rotating audio disc), double-tap heart burst, tap-to-pause, floating mute toggle, razor-thin progress bar, and complete **Show Shorts** removal toggle.
- **Power-User Video Player (`ExpandablePlayerSheet.kt`)**:
  - Working **Like / Dislike** pills with formatted counts, spring scale bounce, and haptic feedback.
  - Scrollable **Description `ModalBottomSheet`** with clickable `MM:SS` / `HH:MM:SS` timestamp chips that seek without closing the sheet, plus clickable URLs.
  - Edge swipe brightness & volume, double-tap seek, hold-for-2× speed, speed up to `3.0×`, Sleep Timer, Loop, Background Audio & PiP, SponsorBlock auto-skip, **Stats for Nerds**, Queue sheet, and `AddToPlaylistDialog`.
- **Expressive Material 3 Redesign & Adaptive Icon**:
  - Grouped rounded Settings hub with live status pills (*Signed In / Expired / Guest*, theme, speed, *Shorts ON/OFF*).
  - Rich About page with official `v1.0.0` badge, in-app highlights, GitHub Releases update check, Bug Report link, Credits, and **Copy Debug Info**.
  - Quick-access summary count row at the top of `LibraryScreen`.
  - Modern geometric adaptive + Android 13+ monochrome launcher icon (`ic_launcher_foreground.xml`, `ic_launcher_background.xml`, `ic_launcher_monochrome.xml`).
- **Documentation**: Flagship `README.md`, `CHANGELOG.md`, `docs/SYNC_GUIDE.md`, and `docs/TROUBLESHOOTING.md`.

### Fixed
- Eliminated the `User-Agent` mismatch between `GoogleLoginScreen` (Mobile Chrome) and `OkHttpDownloader` (Windows Firefox 140).
- Prevented premature cookie capture inside `onPageStarted` before `SID` and `LOGIN_INFO` cookies finish writing.
- Replaced silent trending fallbacks when signed in with explicit `YouTubeAuthExpiredException` propagation and a one-tap **Sign in again** banner.
- Fixed nested gesture conflict that prevented scrolling video descriptions.
- Surfaced exact per-feed sync error reasons in `AccountSyncManager`.
