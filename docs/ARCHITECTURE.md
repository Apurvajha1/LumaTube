# Architecture Guide (`v1.3.2`)

LumaTube follows a unidirectional **MVVM + Repository** architecture designed for 100% on-device ownership and flicker-free Compose rendering.

## Layer Responsibilities

- **Extraction (`data/remote/`):** `NewPipeYouTubeRepository` uses `NewPipeExtractor v0.27.1` backed by a shared `OkHttpClient` (`HTTP/2`, connection pool, retry on failure). Optional enrichment APIs (`SponsorBlockApi`, `ReturnYouTubeDislikeApi`, `DeArrowApi`) run asynchronously without blocking stream startup.
- **Persistence (`data/local/`):** Room `2.7.1` stores subscriptions, watch history (with resume positions), watch later, playlists, and search history. `SettingsDataStore` stores lightweight preferences.
- **Media Engine (`player/` & `core/media/`):** A single centralized `ExoPlayer` instance (Media3 `1.11.1`) renders onto `SurfaceView`. `NetworkLoadControlFactory` tunes buffering per network class, and `PlayerController` owns SponsorBlock skipping (`skippedSegmentIds` re-skip guard), undo-seek (`lastSeekOriginMs`), silence skipping, and frame stepping (`±33ms`).
- **UI Layer (`ui/`):** Pure Jetpack Compose + Material 3 composables reading immutable state snapshots.

## Recomposition Isolation (`WatchActionRail`)

Rapidly ticking playback state (`currentPositionMs`) must never recompose static action buttons. `WatchActionRail` accepts only an `@Immutable WatchActionUiState` snapshot (`likeCount`, `dislikeCount`, `isLiked`, `isDisliked`, `isSaved`) and caches the last non-zero dislike count per `videoId` so pills never flicker between text and numeric labels.

## Adaptive Glass Fallback (`Modifier.lumaGlass`)

Hardware blur is applied only on **Android 12+ (`API 31+`)** when high visual effects are enabled. On Android 8–11 (`API 26–30`) or low-power mode, `Modifier.lumaGlass()` falls back cleanly to a translucent fill with a `1.dp` top-lit vertical gradient specular border.

See also: [Design System](DESIGN_SYSTEM.md) • [Features](FEATURES.md) • [Building](BUILDING.md)

## Optional Google Session Auth (`InnerTubeAuthClient`)
- `GoogleLoginScreen` captures `SAPISID` + `SID`/`LOGIN_INFO` cookies inside a WebView matching `OkHttpDownloader.DEFAULT_USER_AGENT`.
- Cookies are stored strictly on-device in `DataStore` and injected into `OkHttpDownloader` via an `AtomicReference<String>`.
- `InnerTubeAuthClient` signs requests with `SAPISIDHASH` / `SAPISID1PHASH` / `SAPISID3PHASH` to import `FEhistory`, `FEchannels`, `VLWL`, and `VLLL` directly into Room.
