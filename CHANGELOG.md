# Changelog

## [1.3.9] — 2026-12-29

### Promoted to Stable `main` (from `v1.3.4-beta` – `v1.3.8-beta`)
- **Navigation Sync (`LumaTubeAppRoot.kt`):** Unified top-bar Search/Settings and bottom-bar navigation through `navigateTopLevel(...)` so tapping Home from Settings always pops cleanly.
- **Subscribe Button Clipping Fix (`ExpandablePlayerSheet.kt`):** Constrained channel info column with `Modifier.weight(1f)` and single-line ellipsis on both name and subscriber count so **Subscribe** stays unclipped on all screens.
- **Redesigned Video Description Sheet (`DescriptionFormatter.kt`, `ExpandablePlayerSheet.kt`):** Cleanly separated metadata, timestamps, mentioned channels, domain/path link cards, and spaced plain-text paragraphs.
- **Upgraded "Up Next" & Queue Builder (`PlayerController.kt`, `PlayerViewModel.kt`, `ExpandablePlayerSheet.kt`):** Added inline **Autoplay** switch, filter chips (*All • From channel • Related*), and an interactive Queue sheet (move up/down, remove, clear).
- **Synchronized Watch ↔ MiniPlayer Motion (`LumaTubeAppRoot.kt`, `ExpandablePlayerSheet.kt`):** Shared spring curve and fade spec across player header, sheet, mini-player, and drag-to-collapse snap-back.
- **Playback Resilience (`NetworkUtils.kt`, `PlayerController.kt`):** Silent stream expiration/network auto-recovery (HTTP `403`/`410`, bad HTTP status, transient timeouts) with exponential backoff (`1s → 2s → 4s`, max 3 retries) preserving position, `playWhenReady`, audio track, and subtitles; resets after 15s stable playback.
- **Interactive Chapter & SponsorBlock Seekbar (`SponsorBlockSeekBar.kt`, `PlayerControlsOverlay.kt`):** Precomputed chapter tick marks, translucent SponsorBlock overlays, active chapter + tabular timestamp drag pill, and debounced haptic boundary ticks.
- **Conflict-Free Gestures & Auto-PiP (`PlayerControlsOverlay.kt`, `MainActivity.kt`, `SettingsDataStore.kt`):** Strict left/right/center third gesture zones with `24.dp` edge guard and `abs(dy) > abs(dx) * 1.5f` threshold; added **`auto_enter_pip`** toggle (API 31+ `setAutoEnterEnabled` + `onUserLeaveHint()` fallback).
- **True OLED Pure-Black Theme (`Theme.kt`, `LumaTokens.kt`):** Strict `#000000` across `OledScheme` and `LumaTokens.Amoled` surfaces with crisp `1.dp` hairline borders (`0.25f` alpha).
- **Theme-Adaptive UI & Settings Wiring:** Added `LocalLumaTokens`, wired `pitchCorrection`, `fontScale`, and `cornerRadiusDp`, and enforced `48.dp` touch targets across mini-player, cards, controls, and search.
- **Documentation & About Sync:** Updated `README.md`, `website/index.html`, `AboutSettingsScreen`, and `CHANGELOG.md` from `v1.3.3` to `v1.3.9` (`versionCode = 18`).

## [1.3.8-beta] — 2026-12-21

### Added & Improved
- **Stream Expiration & Network Auto-Recovery (`NetworkUtils.kt`, `PlayerController.kt`):** Detects HTTP `403`, `410`, `ERROR_CODE_IO_BAD_HTTP_STATUS`, and transient network timeouts; silently re-resolves streams on `Dispatchers.IO` with exponential backoff (`1s → 2s → 4s`, max 3 retries) while preserving position, `playWhenReady`, audio track, and subtitles. Resets counters after 15s of stable playback.
- **Interactive Chapter & SponsorBlock Seekbar (`SponsorBlockSeekBar.kt`, `PlayerControlsOverlay.kt`):** Precomputes normalized `[0f..1f]` chapter ticks and SponsorBlock overlays outside `Canvas`; shows active chapter title + tabular timestamp in the floating drag pill with debounced haptic ticks on chapter crossings.
- **Conflict-Free Gestures & Auto-PiP (`PlayerControlsOverlay.kt`, `Models.kt`, `SettingsDataStore.kt`, `SettingsViewModel.kt`, `SettingsSubPages.kt`, `MainActivity.kt`):** Strict left/right/center third gesture zoning with `24.dp` edge guard and `abs(dy) > abs(dx) * 1.5f` threshold; added **`auto_enter_pip`** DataStore toggle and API 31+ `setAutoEnterEnabled` with clamped aspect ratio (`[1/2.39 .. 2.39]`) and `onUserLeaveHint()` fallback.
- **True OLED Pure-Black Surfaces (`Theme.kt`, `LumaTokens.kt`):** Enforces `#000000` across `OledScheme` and `LumaTokens.Amoled` surfaces with crisp `1.dp` hairline borders (`0.25f` alpha), leaving all other themes untouched.
- **Version:** Bumped to `v1.3.8` (`versionCode = 17`, non-debug R8-minified **`LumaTube-Beta-v1.3.8.apk`**).

## [1.3.7-beta] — 2026-12-20

### Fixed & Improved
- **Settings → Home Navigation (`LumaTubeAppRoot.kt`):** Unified top-bar Search/Settings and bottom-bar navigation through `navigateTopLevel(...)` so tapping Home always pops back cleanly with zero back-stack desync.
- **Subscribe Button Clipping (`ExpandablePlayerSheet.kt`):** Constrained the channel text column with `Modifier.weight(1f)` and single-line ellipsis on both name and subscriber count so **Subscribe** stays unclipped on all screen sizes.
- **Redesigned Video Description Sheet (`DescriptionFormatter.kt`, `ExpandablePlayerSheet.kt`):** Separated metadata, timestamps, mentioned channels, clean domain/path link cards, and spaced plain-text paragraphs with theme-adaptive styling.
- **Upgraded Up Next & Queue Builder (`PlayerController.kt`, `PlayerViewModel.kt`, `ExpandablePlayerSheet.kt`):** Added inline **Autoplay** switch, quick filter chips (*All • From channel • Related*), and an interactive Queue sheet with reorder (`↑`/`↓`), remove, and clear controls.
- **Synchronized Player Expand/Collapse (`LumaTubeAppRoot.kt`, `ExpandablePlayerSheet.kt`):** Unified spring curve and fade spec across `MiniPlayerBar`, `ExpandablePlayerSheet`, and drag-to-collapse snap-back.
- **About LumaTube (`SettingsSubPages.kt`):** Updated version badge, diagnostic info, and **What's New** notes from `v1.3.3` to `v1.3.7 Beta`.

### Added
- **External Player Handoff (`ExpandablePlayerSheet.kt`):** One-tap **Open in external player** inside the in-player Controls sheet sending the resolved stream URL (`video/*` MIME type + `title`) to **Next Player**, **mpvEx**, or **VLC**.
- **Pocket Lecture Mode (`ExpandablePlayerSheet.kt`):** One-tap toggle enabling **Audio-Only + Skip Silence + Touch Lock** for spoken-word lectures.
- **A–B Segment Highlight Band (`SponsorBlockSeekBar.kt`):** Renders a translucent cyan loop band and endpoint markers directly on the seekbar canvas, protected by `Modifier.systemGestureExclusion()`.
- **Sleep Timer Smooth Fade-Out (`ExpandablePlayerSheet.kt`):** Smooth 10-second volume fade-out before pausing, restoring original player volume afterward.
- **Tabular Numerals (`SponsorBlockSeekBar.kt`, `PlayerControlsOverlay.kt`):** Applied `tabular()` (`fontFeatureSettings = "tnum"`) to seekbar drag preview and live duration counters.
- **Version:** Bumped to `v1.3.7` (`versionCode = 16`, non-debug R8-minified **`LumaTube-Beta-v1.3.7.apk`**).

## [1.3.6-beta] — 2026-12-19

### Changed
- **Non-Debug Beta Builds (`app/build.gradle.kts`, `.github/workflows/build.yml`):** Added R8-minified, non-debug **`beta` buildType** (`applicationIdSuffix = ".beta"`, `isDebuggable = false`, `arm64-v8a` only, launcher label `LumaTube Beta`), emitting **`LumaTube-Beta-v1.3.6.apk`** and publishing automatically as a **Pre-release** under the Releases tab on `Apurvajha1/LumaTube-Beta`.
- **UI Pass 1 — Floating Glass Chrome & Mini-Player (`LumaTubeAppRoot.kt`, `MiniPlayerBar.kt`):** `64.dp` floating glass pill bar with scroll auto-hide, `1.0f → 1.12f → 1.0f` icon pop + haptics; docked `8.dp`-hovering Mini-Player with `48.dp` thumb, `basicMarquee()` title, squircle Play/Pause button, `drawWithContent` progress hairline, and drag-up/swipe-dismiss.
- **UI Pass 2 — Home Editorial Overhaul (`HomeScreen.kt`):** Frosted Search/Settings header pills, Intent Mode chips (*All • Quick (<10m) • Learn • Deep Dive • Live*), Featured Hero Card with ambient glow & Watch Later pill, swipe-to-queue with Undo Snackbar, and shared shimmer skeletons.
- **UI Pass 3 — Watch Screen & Controls (`PlayerControlsOverlay.kt`, `ExpandablePlayerSheet.kt`):** `300ms` delayed buffering spinner, `22.dp` squircle Play/Pause morph, animated `SubtitleView` margin sync, tactile `0.96f` action pills, and `28.dp`-rounded AMOLED bottom sheets.
- **UI Pass 4 — Subscriptions (`LibraryScreen.kt`):** `56.dp` circular creator avatar strip with `1.06f` selected ring & long-press menu, group pills (*All • Tech • Study • Favorites*), and glass empty state card with Import Subscriptions pill.
- **UI Pass 5 — Library (`LibraryScreen.kt`):** 2×2 connected Bento Quick Grid (`20.dp` outer / `8.dp` inner, live Watch Later queued runtime) and overlapping stacked thumbnail previews on Playlist cards.
- **UI Pass 6 — Settings (`SettingsScreen.kt`):** Collapsible `LargeTopAppBar`, `40.dp` tinted squircle icon badges, and live `C++ DSP On` / `Kotlin DSP` status pill.
- **Version:** Bumped to `v1.3.6` (`versionCode = 15`).

## [1.3.5] — 2026-12-19

### Added
- **Native C++17 NDK Audio DSP (`luma-dsp`):** Zero-dependency CMake/NDK module under `app/src/main/cpp/` (`CMakeLists.txt`, `luma_dsp.h`, `luma_dsp.cpp`, `jni_bridge.cpp`).
  - **Soft-Knee Voice Boost & Limiter:** Clean vocal gain boost (`0` to `+18 dB`) with smooth `tanh` peak limiting and speech presence lift so lectures/podcasts stay crisp without clipping.
  - **RMS Silence / Energy Analyzer:** Fast frame-level RMS dBFS calculation (`[-96, 0 dB]`) for detecting quiet pauses in spoken audio.
- **Safe JNI Bridge (`NativeDspBridge.kt`):** Loads `luma-dsp` safely with automatic pure-Kotlin no-op / RMS fallback on unsupported ABIs.

### Changed
- **Fast-Build ABI Split (`app/build.gradle.kts`, `.github/workflows/build.yml`):** `debug` builds target `arm64-v8a` only; `release` builds target `arm64-v8a` + `armeabi-v7a`; CI installs `cmake;3.22.1`.
- **Version:** Bumped to `v1.3.5` (`versionCode = 14`, `LumaTube-Beta-v1.3.5.apk` / `LumaTube-v1.3.5.apk`).

## [1.3.4-beta] — 2026-12-19

### Added
- **Private Beta Build Support (`app/build.gradle.kts`, `app/src/debug/res/values/strings.xml`):** Distinct launcher label **`LumaTube Beta`**, side-by-side `applicationIdSuffix = ".debug"`, and dynamic APK output **`LumaTube-Beta-v1.3.4.apk`**.
- **Unified Motion System (`LumaMotion.kt`):** Standardized `SpatialSpring`, `ExpressiveBounce`, `SmoothFade`, `OverlayFade`, `rememberReducedMotion()` (respects `ANIMATOR_DURATION_SCALE == 0f`), `Modifier.tactilePress()`, and `Modifier.staggeredEntrance()`.

### Changed
- **App-Wide Transitions (`LumaTubeAppRoot.kt`):** Shared-axis horizontal slide + fade `NavHost` transitions, mirrored pop transitions for predictive back, spring-animated mini-player enter/exit, and animated active tab pill color + `ExpressiveBounce` icon scale pop.
- **Mini-Player (`MiniPlayerBar.kt`):** Upgraded drag snapping to `SpatialSpring`, added rubber-band resistance past `-140f`, haptics on expand/dismiss, and moved the `2.5.dp` progress hairline into `drawWithContent` (zero row relayout/recomposition on playback ticks).
- **Home & Cards (`HomeScreen.kt`, `VideoCard.kt`):** Smooth `AnimatedContent` crossfade + slide when switching feed tabs, staggered upward entrance for the first visible batch, and `0.98f` tactile card press inside `graphicsLayer`.
- **Player & Watch Screen (`PlayerControlsOverlay.kt`, `ExpandablePlayerSheet.kt`):** Crisp `200ms` overlay fade, **Squircle Play/Pause morph** (`32.dp ↔ 20.dp` corner radius + icon scale/fade + haptic pulse), and animated **Subscribe → Subscribed** morph with checkmark pop.
- **Settings (`SettingsScreen.kt`):** Crisp `0.98f` tactile press feedback on connected rows; bumped subtitle to `Version 1.3.4 Beta`.
- **Version:** Bumped to `v1.3.4` (`versionCode = 13`, `LumaTube-Beta-v1.3.4.apk`).

## [1.3.3] — 2026-12-19

### Fixed
- **Audio Track / Auto-Dubbing Bug (`Models.kt`, `YouTubeRepository.kt`, `PlayerController.kt`):** Extracted `audioLocale`, `audioTrackName`, and `AudioTrackType` from NewPipeExtractor streams, grouped duplicates by language (keeping highest bitrate), and sorted **Original** audio tracks first instead of picking a random dubbed stream by bitrate.
- **Audio Track Switching:** Added `selectedAudioTrack` state and `selectAudioTrack(track)` to `PlayerController.kt`, preserving current playback position, quality, and subtitles while switching tracks.
- **Build Fix (`InnerTubeAuthClient.kt`):** Removed invalid `isShort = false` parameter on `VideoItem` constructor from `v1.3.2`.

### Changed
- **Decluttered Watch Action Rail (`ExpandablePlayerSheet.kt`):** Trimmed the cramped 15-pill `LazyRow` below the video down to 7 spacious actions: **Like**, **Dislike** (zero-flicker cached count), **Details**, **Later**, **Playlist**, **Share**, and **Controls**.
- **In-Player Controls Sheet (`PlayerControlsOverlay.kt`, `ExpandablePlayerSheet.kt`):** Added a `MoreVert` button in the video player overlay and a **Controls** pill that opens an in-player bottom sheet with **Audio Track** picker, **Audio-Only**, **Loop**, **Sleep Timer**, **Focus Mode**, **Skip Silence**, **A-B Repeat**, **Frame Step (`-1f` / `+1f` when paused)**, **Up Next Queue**, and **Open in Browser**.
- **Version:** Bumped to `v1.3.3` (`versionCode = 12`, `LumaTube-v1.3.3.apk`).

## [1.3.2] — 2026-12-19

### Added
- **Real YouTube Home Recommendations (`InnerTubeAuthClient.fetchHomeFeed`):** When signed in, **For You** loads your actual `FEwhat_to_watch` YouTube Home feed with true continuation-token pagination—no more generic Trending mixed in.
- **Auto-Imported YouTube App History (`InnerTubeAuthClient.importHistoryOnly`):** Automatically imports your latest YouTube app watch history (`FEhistory`) into Room on refresh/first load so it appears in History and powers recommendations.

### Changed
- **Smarter Related-Video Recommendations (`HomeViewModel.kt`):** Rebuilt signed-out/fallback For You to pull real `relatedVideos` graphs from your watched history (including imported YouTube app history) + fresh subscription uploads (~70/30 blend), with channel diversity caps and watched-video filtering.
- **Auto-Refresh on Auth Change:** `HomeViewModel` now watches `googleCookie` and refreshes **For You** immediately when signing in or out.
- **Version:** Bumped to `v1.3.2` (`versionCode = 11`, `LumaTube-v1.3.2.apk`).

## [1.3.1] — 2026-12-19

### Added
- **Optional Google Sign-In & Profile Display (`GoogleLoginScreen.kt`, `AccountSettingsScreen.kt`):** Metrolist-style on-device WebView sign-in capturing `SAPISID` + `SID`/`LOGIN_INFO` cookies (matching `OkHttpDownloader.DEFAULT_USER_AGENT`) and showing your real YouTube **profile picture**, channel name, and `@handle`.
- **Two-Way History & Playlist Sync (`InnerTubeAuthClient.kt`, `PlayerController.kt`):**
  - Automatically imports **Watch History** (`FEhistory`, Shorts excluded), **Subscriptions** (`FEchannels`), **Watch Later** (`VLWL`), **Liked Videos** (`VLLL`), and user-created **Playlists** (`FElibrary`) into Room.
  - Sends playback history back to YouTube via authenticated `videostatsPlaybackUrl` pings (with a toggle under **Settings → Google Account**).
  - Exports local Room playlists back to your YouTube account as private playlists (`youtubei/v1/playlist/create`).

### Changed
- **Settings Redesign (`SettingsScreen.kt`):** Rebuilt in a clean Metrolist/Pixel style—top Google Account card with real profile photo, flat tonal sections without noisy per-row pills or borders (zero mid-word truncation), and proper bottom clearance above the floating navigation pill.
- **In-App Changelog & Diagnostics (`SettingsSubPages.kt`):** Updated "What's New in v1.3.1" bullets and diagnostic mode label (`Local Room DB + Optional Google Sync`).
- **Version & Docs:** Bumped to `v1.3.1` (`versionCode = 10`, `LumaTube-v1.3.1.apk`) and updated `README.md`, `website/`, `docs/`, and `.github/release_template.md`.

## [1.3.0] — 2026-12-19

### Added
- **`ui/theme/LumaTokens.kt`:** 4-theme token system (**AMOLED**, **Obsidian**, **Pure Light**, **Dynamic You**), `Modifier.lumaGlass()` (1.dp top-lit specular border + API 31+ blur fallback), and `TextStyle.tabular()` (`tnum`).
- **`ui/theme/AmbientPaletteEngine.kt`:** Dual-tone thumbnail swatch extractor on `Dispatchers.Default` with `LruCache<String, AmbientSwatch>(64)`.
- **`ui/motion/` (`LumaMotion.kt`, `LumaHaptics.kt`, `LumaSkeletons.kt`):** Spatial & press springs (`graphicsLayer` `0.96f`), haptic vocabulary, and single-clock shared shimmer skeletons.
- **`ui/player/WatchActionRail.kt`:** Isolated `@Immutable WatchActionUiState` action rail decoupled from ticking playback position.

### Changed
- **Floating Glass 3-Tab Pill (`LumaTubeAppRoot.kt`):** Upgraded bottom bar to centered `RoundedCornerShape(32.dp)` `Modifier.lumaGlass()` capsule.
- **Version:** Bumped to `v1.3.0` (`versionCode = 9`, `LumaTube-v1.3.0.apk`) on verified **Media3 `1.11.1` / Kotlin `2.2.10` / KSP `2.2.10-2.0.2` / Room `2.7.1` / `compileSdk = 36`**.


## [1.2.5] — 2026-12-19

### Fixed
- **Raw HTML Video Descriptions (`DescriptionFormatter.kt`):** Decodes `<br>`, HTML entities, and `<a href="...">` tags via `HtmlCompat.fromHtml(..., HtmlCompat.FROM_HTML_MODE_LEGACY)` with raw Kotlin regexes.
- **`LIVE / 16:45` Label Bug (`FormatUtils.kt`):** `formatDuration(seconds, isLive = false)` only returns `"LIVE"` when `isLive == true`.
- **Action Rail Flicker & Clipping (`ExpandablePlayerSheet.kt`):** Added explicit `key`s (`like`, `dislike`, `details`, `later`, `playlist`, `audio`, `loop`), `contentPadding = PaddingValues(horizontal = 16.dp)`, and `softWrap = false` on `Subscribe` / `Subscribed`.
- **Build & Toolchain Alignment:** Verified **Media3 `1.11.1`**, **`compileSdk = 36`**, **Kotlin `2.2.10`**, **KSP `2.2.10-2.0.2`**, **Room `2.7.1`**, and safe `proguard-rules.pro`.
- **Scope Cleanup:** Removed experimental `Cinema` / `Your Taste` tabs and kept the clean 4-tab bar (**Home • Search • Library • Settings**).

## [1.2.4] — Public Release Polish

### Fixed
- **Description HTML Rendering (`DescriptionFormatter.kt`, `ExpandablePlayerSheet.kt`)**: Decodes `<br>`, HTML entities, and `<a href="...">` links via `HtmlCompat.fromHtml` before extracting clickable URLs and timestamps.
- **`LIVE / 16:45` VOD Bug (`FormatUtils.kt`, `VideoCard.kt`)**: Added explicit `isLive` flag to `formatDuration` so VOD videos at `0:00` display `0:00` instead of `LIVE`.
- **Subscribe Pill Clipping & Action Rail (`ExpandablePlayerSheet.kt`)**: Added horizontal `contentPadding` and `softWrap = false` to `Subscribe`/`Subscribed`, added `contentPadding` to the action rail `LazyRow`, and keyed the leading item.

## [1.2.3] — Hold-to-2× Gesture Fix

### Fixed
- **Hold-to-2× Speed (`PlayerControlsOverlay.kt`)**: Replaced stale `state.isPlaying` capture in `pointerInput` with `rememberUpdatedState` + `tryAwaitRelease()`, auto-hides overlay controls during hold, and upgraded the `2× Speed` pill to Luma Glass styling.

## [1.2.2] — Visible Watch Screen Player Controls

### Added
- **Floating Undo Seek Pill (`ExpandablePlayerSheet.kt`)**: Shows `Undo seek • MM:SS` for 3.2s after jumps `>= 4s`.
- **A-B Repeat Action Pill (`ExpandablePlayerSheet.kt`)**: Interactive `A-B` → `Set B` → `Clear A-B` controls in the Watch Screen rail.
- **Skip Silence Pill (`ExpandablePlayerSheet.kt`)**: One-tap `Silence` / `Skip ON` toggle wired to `playerController.setSilenceSkippingEnabled(...)`.
- **Paused Frame-Step Pills (`ExpandablePlayerSheet.kt`)**: Compact `-1f` and `+1f` buttons shown when paused.

## [1.2.1] — Video Player & Watch Experience Deep Polish

### Added
- **3-Second Undo Seek (`PlayerController.kt`)**: Tracks `lastSeekOriginMs` on jumps `>= 4s` with `undoLastSeek()` and auto-expiry (`3.2s`).
- **A-B Segment Repeater (`PlayerController.kt`)**: Added `setAbPointA()`, `setAbPointB()`, `clearAbRepeat()` enforced in the playback ticker and auto-cleared on video switch.

### Fixed
- **Timestamped Share URLs (`ExpandablePlayerSheet.kt`)**: Replaced malformed `${video.videoUrl}&t=...s` string with `ShareTimestampHelper.buildShareUrl(...)` (`https://youtu.be/<id>?t=<seconds>`).
- **Caption Clearance**: Applied `setBottomPaddingFraction(0.10f)` to Media3 `SubtitleView` so captions stay clear of bottom controls.

## [1.2.0] — Power-User Media3 Player & Code-Heavy GitHub Hub

### Added
- **5-Band EQ Presets (`EqualizerPreset.kt`)**: Added `FLAT`, `BASS_BOOST`, `VOCAL_LECTURE`, `CINEMA`, and `NIGHT` presets wired to `EqualizerManager`.
- **Silence Skipper & Frame Stepping (`PlayerController.kt`)**: Added `setSilenceSkippingEnabled(enabled)` via Media3 `exoPlayer.skipSilenceEnabled` and `stepFrame(forward)` (`±33ms` precision stepping).
- **Timestamped Sharing (`ShareTimestampHelper.kt`)**: Formats `https://youtu.be/<id>?t=<seconds>` links with optional timestamp inclusion.

### Changed
- **Code-Heavy `README.md` & `website/`**: Removed `docs/screenshots/` and all screenshot placeholders; replaced with Mermaid architecture diagram, ASCII module tree, verified Kotlin/JSON/Bash snippets, and feature matrix.
- **Release Metadata**: Bumped `versionCode = 3` and `versionName = "1.2.0"` (`LumaTube-v1.2.0.apk`).
