# Changelog

All notable changes to **LumaTube** are documented in this file.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and Semantic Versioning.

## [1.2.0] — Architecture, Auth Rescue, Player Pro & Audio Overhaul

### Added
- **Clean Architecture Helpers (`core/`)**: Added `UiState` wrapper (`ChannelViewModel`, `HomeViewModel`, `LibraryViewModel`, `SearchViewModel`), `NetworkLoadControlFactory` (Wi-Fi vs. cellular Media3 buffering), `EqualizerManager` (AudioEffect loudness boost), and `SubtitlePreset` (5 one-tap CC styles with live preview in `SettingsSubPages.kt` and live `PlayerView.subtitleView` styling).
- **Return YouTube Dislike (RYD) & Focus Mode**: Displays live community dislike counts next to Like and a one-tap Focus Mode toggle in the Watch Screen.
- **Brand Account & History Sync**: Added `X-Goog-PageId` header support `reportPlaybackStart` (`playbackTracking.videostatsPlaybackUrl`), and periodic 30s `reportWatchtime` (`videostatsWatchtimeUrl`) in `YouTubeAccountFeedApi.kt`.
- **Content Filtering**: Added Keyword & Channel mute filters applied across feeds and search.

### Fixed
- **Settings Subtitle Preview**: Fixed nested quotes in `SettingsSubPages.kt` (`"Preview · ${activePreset.label}"`).
- **PlayerViewModel Typing**: Explicit `flowOf<Long?>(null)` / `flow<Long?>` typing for Kotlin 2.0.21 CI builds.
- **Search Back Navigation**: Clean `BackHandler` and top bar back arrow returning directly to Home.

### Changed
- **Zero Shorts**: Removed Shorts screens, tabs, toggles, and parsers; shared `/shorts/<id>` URLs redirect to standard video playback.
- **R8 & Networking**: Enabled `android.enableR8.fullMode=true`, tuned HTTP/2 `ConnectionPool`, and hardened `proguard-rules.pro` for Room, Media3, Rhino, NewPipeExtractor, and Kotlinx Serialization.

## [1.1.0] - 2026-12-19

### Added
- **Real Google Profile Fetching (`YouTubeAccountFeedApi.fetchAccountProfile`)**: Calls `youtubei/v1/account/account_menu` after login and syncs real display name, `@handle`, and high-res avatar URL into `AccountStore` (rendered via Coil on Settings).
- **Dynamic APK Naming (`app/build.gradle.kts`)**: Outputs `LumaTube-v<version>.apk` (e.g., `LumaTube-v1.1.0.apk`) automatically on CI & local builds.
- **Full Channel Tabs (`ChannelScreen.kt`)**: Added scrollable `Home`, `Videos` (with `Latest` / `Popular` sort chips), `Shorts`, and `About` tabs with proper empty states and null-safe rendering.
- **Clickable `@mentions` in Description Sheet (`ExpandablePlayerSheet.kt`)**: Extracts `@handle` mentions cleanly as tappable chips navigating directly to channels in LumaTube.
- **BOM-Safe JSON & CSV Playlist Import/Export (`BackupManager.kt`)**: Added `exportPlaylistsToCsv()`, `importPlaylistsCsv()` with deduplication and exact import/skip/invalid summary, plus UTF-8 BOM stripping on CSV & JSON imports.

### Fixed
- Removed force-unwrap `state.channel!!` crash risk in `ChannelScreen.kt` and added stable keys on skeleton loaders.
- Updated `SettingsScreen.kt` Account hero card to display the real Google profile picture and `@handle`.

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
