# Changelog

All notable changes to **LumaTube** are documented here. The project follows [Semantic Versioning](https://semver.org/).

## [1.0.0] — Official First Release

### Added
- **Luma Glass AMOLED UI**: Floating translucent pill bottom bar, `#FF2E63` → `#FF7B3D` gradient progress indicators, ambient Home glow, hairline glass borders, and tabular numeral (`tnum`) typography.
- **Encrypted Google Sign-In & Two-Way History Sync**: Hardware-backed Android Keystore AES-256-GCM storage, reactive cookie polling with **Complete Sign-In**, Brand Account `X-Goog-PageId` support, `videostatsPlaybackUrl` start pings, and periodic 30-second `videostatsWatchtimeUrl` updates.
- **Media3 Player & Power Features**: Network-aware `DefaultLoadControl` (`NetworkLoadControlFactory`), `EqualizerManager` Loudness Boost, 5 `SubtitlePreset` styles with live preview, Return YouTube Dislike (RYD) counts, optional DeArrow toggle, Focus Mode, SponsorBlock, and Keyword/Channel mute filters.
- **Multi-Language Support (i18n)**: Full string resources for **English**, **हिन्दी (Hindi)**, and **Español (Spanish)** with an in-app **Language Picker** and RTL support.
- **Zero Shorts & Full Deep Links**: Removed Shorts tabs, screens, and toggles; `/shorts/<id>` URLs redirect to standard video playback.
- **Release Tooling & Website**: Animated `website/` landing page (GitHub Pages), `scripts/check_i18n_and_release.py`, and signed `LumaTube-v1.0.0.apk` GitHub Actions releases.
