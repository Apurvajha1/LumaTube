# Changelog

All notable changes to **LumaTube** are documented in this file.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and Semantic Versioning.

## [2.0.0] - 2026-12-18

### Fixed
- **Google Login & Session Capture (`GoogleLoginScreen.kt`)**: Fixed the critical `User-Agent` mismatch (WebView logged in with Android Mobile Chrome while OkHttp sent Windows Firefox 140) and stopped prematurely exiting on `onPageStarted` before `SID` / `LOGIN_INFO` / `__Secure-3PSID` cookies finished writing.
- **InnerTube Auth & Feed (`YouTubeAccountFeedApi.kt`)**: Added live `INNERTUBE_API_KEY` and `INNERTUBE_CLIENT_VERSION` extraction from `youtube.com` plus full multi-variant `Authorization` headers (`SAPISIDHASH` + `SAPISID1PHASH` + `SAPISID3PHASH`). Propagated `YouTubeAuthExpiredException` cleanly instead of silently faking generic trending results.
- **Sync Error Reporting (`AccountSyncManager.kt`)**: Stopped silently swallowing per-feed sync failures; exact HTTP/error messages are now surfaced in `lastSyncSummary`.
- **Shorts Playback (`ShortsScreen.kt`)**: Replaced the static thumbnail `VerticalPager` with a single shared, recycled `ExoPlayer` instance that plays only the visible Short (progressive → adaptive `MergingMediaSource` → HLS fallback).
- **Description Scrolling (`ExpandablePlayerSheet.kt`)**: Replaced the inline `AnimatedVisibility` trapped inside a `detectVerticalDragGestures` parent with a dedicated scrollable `ModalBottomSheet` supporting clickable timestamps and links.

### Added
- Working **Like / Dislike** pills in the video player and Shorts action rail with formatted counts, spring scale bounce, haptic feedback, and authenticated InnerTube endpoints (`like/like`, `like/removelike`, `like/dislike`, `subscription/subscribe`, `subscription/unsubscribe`).
- InnerTube **continuation token** pagination for infinite scroll on the signed-in `For You` feed.
- **Rich About Page**: Gradient hero badge, `v2.0.0 • Build 8` pill, in-app What's New card, Check for Updates (GitHub Releases), Bug Report link, Local-First Privacy & Credits, and **Copy Debug Info**.
- **Library Summary Grid**: Quick-access count chips (*Subs*, *History*, *Later*, *Lists*) at the top of `LibraryScreen`.
- `CHANGELOG.md` and `docs/TROUBLESHOOTING.md`.

### Changed
- **Settings Redesign (`SettingsScreen.kt`)**: Upgraded to grouped Material 3 Expressive rounded cards with tinted icon containers, concise subtitles, and live status pills (*Signed In / Expired / Guest*, theme, playback speed, *Shorts ON/OFF*).
- Bumped app version to `2.0.0` (`versionCode = 8`).

## [1.6.0] - 2026-12-17
- Added inline `ExoPlayer` Shorts playback, Like/Dislike pills, scrollable Description sheet, and continuation token parsing.

## [1.5.0] - 2026-12-17
- Added standalone Settings hub with 6 categorized sub-pages, `AccountSyncManager`, `showShorts` toggle, `Stats for Nerds`, and `timeout-minutes: 15` in GitHub Actions.
