# LumaTube Architecture

LumaTube follows **MVVM + Repository** architecture using manual dependency injection (`AppContainer`) — keeping build times fast and avoiding unnecessary reflection overhead.

## High-Level Data Flow

```mermaid
flowchart TD
    UI["Jetpack Compose UI\n(Home, Shorts, Search, Library, Settings, Player)"]
    VM["ViewModels\n(HomeViewModel, PlayerViewModel, SearchViewModel, LibraryViewModel, SettingsViewModel)"]
    REPO["Repositories & Managers\n(YouTubeRepository, YouTubeAccountFeedApi, AccountSyncManager, LibraryRepository, BackupManager)"]
    NP["NewPipeExtractor (v0.27.1)\nPublic Streams, Search & Channels"]
    IT["Authenticated InnerTube API\nFEwhat_to_watch, FEhistory, VLLL, FEsubscriptions, Like/Subscribe"]
    SB["SponsorBlockApi\nSkip Segments"]
    DB["Local Persistence\nRoom (2.6.1) & DataStore (1.1.1)"]
    PLAYER["Media3 / ExoPlayer (1.5.1)\nPlayerController + PlaybackService"]

    UI --> VM
    VM --> REPO
    REPO --> NP
    REPO --> IT
    REPO --> SB
    REPO --> DB
    VM --> PLAYER
    PLAYER --> UI
```

## Layer Breakdown

- **UI Layer (`app/src/main/java/com/lumatube/app/ui/`)**:
  - `home/`: Personalized `For You`, `Trending`, `Subscriptions`, and category feeds with `PullToRefreshBox` and continuation-token infinite scroll.
  - `shorts/`: Full-bleed `VerticalPager` powered by a **single shared, recycled `ExoPlayer`**, loading and playing **only the active page** while keeping the thumbnail visible until the first rendered frame.
  - `player/`: `ExpandablePlayerSheet` (video surface, `PlayerControlsOverlay`, `SponsorBlockSeekBar`, **Like/Dislike** pills, scrollable Description `ModalBottomSheet`, Queue sheet, `AddToPlaylistDialog`) and `MiniPlayerBar`.
  - `settings/`: Expressive Material 3 hub (`SettingsScreen`) with live status pills and categorized sub-pages (`Appearance`, `Player`, `Content/Shorts/SponsorBlock`, `Account & Sync`, `Storage & Backup`, `About`).
  - `library/`, `search/`, `channel/`, `auth/`: Dedicated ViewModels + Compose screens with shimmer skeletons and empty/error states.
- **Data Layer (`app/src/main/java/com/lumatube/app/data/`)**:
  - `remote/`: `YouTubeRepository` (NewPipeExtractor), `YouTubeAccountFeedApi` (authenticated InnerTube + HTML `ytInitialData` fallback), `SponsorBlockApi`, `OkHttpDownloader`.
  - `local/`: `LumaTubeDatabase` (Room entities/DAOs for history, subscriptions, Watch Later, playlists, search history), `SettingsDataStore`, `AccountStore`.
  - `repository/`: `LibraryRepository`, `AccountSyncManager`, `BackupManager`.
- **Playback Layer (`app/src/main/java/com/lumatube/app/player/`)**:
  - `PlayerController`: Owns the main `ExoPlayer` instance, OkHttp media data source, progressive/DASH/HLS fallback, SponsorBlock ticker, and mini-player ↔ full-player expansion state.
  - `PlaybackService`: Media3 `MediaSessionService` enabling background audio playback and system media controls.
- **Dependency Injection (`di/AppContainer.kt`)**:
  - Single application-scoped graph providing `OkHttpClient`, `Json`, `AccountStore`, `SettingsDataStore`, `LumaTubeDatabase`, repositories, `AccountSyncManager`, `BackupManager`, and `PlayerController`.
