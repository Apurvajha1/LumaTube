## Highlights
**LumaTube `v1.2.3`** fixes **Hold-to-2× speed** inside `PlayerControlsOverlay.kt` and upgrades the `2× Speed` HUD pill to **Luma Glass** styling.

## What's Fixed
- **Hold-to-2× Stale Closure Bug**: Wrapped `state.isPlaying` and `onLongPress2xChanged` with `rememberUpdatedState` and switched to `tryAwaitRelease()` so holding anywhere on a playing video reliably triggers `2× Speed` and restores your previous speed on release.
- **Luma Glass `2× Speed` Pill**: Auto-hides distracting overlay controls while holding and shows a frosted pill with a `#FF2E63` hairline border.
- **Includes All `v1.2.2` Watch Screen Controls**: Floating **Undo Seek** pill, **A-B Repeat** pill, **Skip Silence** toggle pill, and paused **`-1f` / `+1f`** frame-step pills in the action rail below the video.

## Download & Requirements
- **APK**: `LumaTube-v1.2.3.apk` (attached below)
- **Requirements**: Android 8.0+ (`API 26–35`) · Signed release build
- **Obtainium**: Add `https://github.com/Apurvajha1/LumaTube` for automatic update checks.
- **Website**: https://apurvajha1.github.io/LumaTube/
