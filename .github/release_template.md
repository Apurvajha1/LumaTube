## Highlights
LumaTube `v1.2.0` combines an ad-free, distraction-free Android YouTube experience (zero Shorts) with **Luma Glass** AMOLED design, hardware-backed encrypted sign-in, two-way Watch History sync, and a tuned Media3 player.

## What's New
- **Two-Way YouTube History Sync**: Reports playback start (`videostatsPlaybackUrl`) and periodic watch progress (`videostatsWatchtimeUrl`) with Brand Account `X-Goog-PageId` support.
- **Return YouTube Dislike (RYD)**: Displays community dislike counts next to Like with silent fallback.
- **Focus / Study Mode**: One-tap Watch Screen toggle to hide recommendations while studying.
- **Subtitle / CC Presets**: 5 one-tap styling presets with live preview in *Settings → Player & Gestures* and live `SubtitleView` styling.
- **Audio & Buffering**: `NetworkLoadControlFactory` (Wi-Fi vs. cellular Media3 buffering) and `EqualizerManager` Loudness Boost toggle.
- **DeArrow & Content Filters**: Optional anti-clickbait toggle plus Keyword & Channel mute rules.

## Bug Fixes & Speed
- **Search Back-Stack Fix**: `BackHandler` and top-bar back arrow always return cleanly to Home.
- **Sign-In Rescue**: Android Keystore AES-256-GCM encryption in `AccountStore`, reactive 450ms cookie polling in `GoogleLoginScreen`, and parallel `async`/`await` account sync.
- **Zero Shorts**: Removed Shorts tabs, screens, and parsers; shared `/shorts/<id>` URLs open as standard videos.
- **CI & R8 Fixes**: Fixed Kotlin 2.0.21 `flowOf<Long?>(null)` typing and subtitle preview escaping; enabled R8 full mode with verified ProGuard rules.

## Download & Requirements
- **APK**: `LumaTube-v1.2.0.apk` (attached below)
- **Requirements**: Android 8.0+ (`API 26–35`) · Signed release build
- **Obtainium**: Add `https://github.com/Apurvajha1/LumaTube` for automatic updates.
- **Website**: https://apurvajha1.github.io/LumaTube/
