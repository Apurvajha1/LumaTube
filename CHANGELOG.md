# Changelog

All notable changes to **LumaTube** are documented here.

## [1.2.0] — Power-User Media3 Player & Code-Heavy GitHub Hub

### Added
- **5-Band EQ Presets (`EqualizerPreset.kt`)**: Added `FLAT`, `BASS_BOOST`, `VOCAL_LECTURE`, `CINEMA`, and `NIGHT` presets wired to `EqualizerManager`.
- **Silence Skipper & Frame Stepping (`PlayerController.kt`)**: Added `setSilenceSkippingEnabled(enabled)` via Media3 `exoPlayer.skipSilenceEnabled` and `stepFrame(forward)` (`±33ms` precision stepping).
- **Timestamped Sharing (`ShareTimestampHelper.kt`)**: Formats `https://youtu.be/<id>?t=<seconds>` links with optional timestamp inclusion.

### Changed
- **Code-Heavy `README.md` & `website/`**: Removed `docs/screenshots/` and all screenshot placeholders; replaced with Mermaid architecture diagram, ASCII module tree, verified Kotlin/JSON/Bash snippets, and feature matrix.
- **Release Metadata**: Bumped `versionCode = 3` and `versionName = "1.2.0"` (`LumaTube-v1.2.0.apk`).
