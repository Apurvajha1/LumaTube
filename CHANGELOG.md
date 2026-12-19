# Changelog

All notable changes to **LumaTube** are documented here.

## [1.1.0] — 100% On-Device, Expressive Settings & Luma Glass UI

### Removed
- **Zero Google Login / Zero Cookies**: Deleted `AccountStore`, `YouTubeAccountFeedApi`, `AccountSyncManager`, and `GoogleLoginScreen`. All subscriptions, history, playlists, and recommendations now live strictly on-device in Room + DataStore.
- **Zero Shorts**: Distraction-free; `/shorts/<id>` URLs redirect to standard video playback.

### Added
- **Expressive Settings Overhaul**: Inline Settings search pill, `100% On-Device` hero status card with quick **Backup** chip, connected M3 Expressive segmented card groups (`20dp` outer / `4dp` inner), tinted squircle icon badges, and live status pills.
- **On-Device Recommendation Engine**: Local `For You` feed blending watch history, search history, local subscriptions, and trending with keyword/channel mute filters.
- **Multi-Language UI (i18n)**: English, हिन्दी (Hindi), and Español (Spanish) with `LocaleHelper` and in-app Language Picker.
- **Media3 Player Enhancements**: `NetworkLoadControlFactory`, `EqualizerManager` Loudness Boost, 5 `SubtitlePreset` styles with live preview, Return YouTube Dislike (RYD) counts, optional DeArrow, Focus Mode, and SponsorBlock.

## [1.0.0] — Official First Release
- Initial public release of LumaTube.
