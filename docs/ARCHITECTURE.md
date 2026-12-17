# Architecture & Tech Stack

LumaTube follows a clean **MVVM** architecture with lightweight manual dependency injection in `AppContainer`.

## Package Layout

- `data/local/` — Room database (`LumaTubeDatabase`, DAOs, entities), `SettingsDataStore`, and `AccountStore`.
- `data/model/` — Immutable UI and domain models (`VideoItem`, `AppSettings`, `ThemeMode`, `StartupTab`, `SponsorCategory`, backup schemas).
- `data/remote/` — `NewPipeYouTubeRepository`, `OkHttpDownloader`, `YouTubeAccountFeedApi` (InnerTube `browse` endpoint with `SAPISIDHASH`), and `SponsorBlockApi`.
- `data/repository/` — `LibraryRepository` and `BackupManager` (JSON backup/restore + Google Takeout CSV import).
- `player/` — `PlayerController` (ExoPlayer, `DefaultLoadControl` 1.5s start buffer, adaptive → progressive → HLS fallback chain, SponsorBlock ticking, background playback service).
- `ui/` — Compose screens: `home`, `search`, `library`, `channel`, `player`, `auth`, `settings`, `components`, and `theme`.

## YouTube-Style Gesture Arbitration

Previous versions consumed all vertical drags across the video surface for brightness/volume, preventing drag-down-to-minimize from triggering. In v1.4.0, `PlayerControlsOverlay` splits vertical drags into three zones:

- **Left edge (`0%–20%`)** — Brightness adjustment (when enabled in Settings).
- **Center (`20%–80%`)** — Smooth drag-down-to-minimize with spring snap-back (`Animatable`), revealing the live Home feed underneath.
- **Right edge (`80%–100%`)** — Media volume adjustment (when enabled in Settings).

Dragging downward anywhere on the player handle or title header below the video also minimizes smoothly.
