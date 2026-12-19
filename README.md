<div align="center">
  <img src="docs/assets/lumatube-icon.svg" width="88" alt="LumaTube icon" />
  <h1>LumaTube</h1>
  <p><strong>100% on-device, ad-free, distraction-free Android YouTube client built with Kotlin, Jetpack Compose, Material 3 &amp; Media3.</strong></p>

  <p>
    <img src="https://img.shields.io/badge/release-v1.3.0-ff2e63?style=flat-square" alt="Release v1.3.0" />
    <img src="https://img.shields.io/badge/Kotlin-2.0.21-7f52ff?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Media3-1.5.1-34d399?style=flat-square" alt="Media3" />
    <img src="https://img.shields.io/badge/API-26--35-4da3ff?style=flat-square&logo=android&logoColor=white" alt="Android API 26-35" />
    <img src="https://img.shields.io/badge/Shorts-Removed-111118?style=flat-square" alt="Zero Shorts" />
    <img src="https://img.shields.io/badge/Account-None%20(100%25%20Local)-ff7b3d?style=flat-square" alt="Account-Free" />
  </p>

  <p>
    <a href="https://apurvajha1.github.io/LumaTube/"><strong>Website</strong></a> ·
    <a href="https://github.com/Apurvajha1/LumaTube/releases/latest"><strong>Download APK</strong></a> ·
    <a href="docs/ARCHITECTURE.md"><strong>Architecture</strong></a> ·
    <a href="CHANGELOG.md"><strong>Changelog</strong></a>
  </p>
</div>

## Architecture

```mermaid
flowchart LR
    UI["Compose UI (Luma Glass + M3)"] --> VM["ViewModels (StateFlow)"]
    VM --> REPO["LibraryRepository / BackupManager"]
    VM --> YT["NewPipeYouTubeRepository"]
    VM --> API["SponsorBlock · RYD · DeArrow"]
    UI --> PC["PlayerController (Media3 ExoPlayer)"]
    PC --> CORE["core/media (LoadControl, Equalizer, SubtitlePreset, SilenceSkip)"]
    REPO --> DB["Room Database (Migrations)"]
    VM --> DS["DataStore Preferences"]
```

## Module Layout

```text
app/src/main/java/com/lumatube/app/
├── core/
│   ├── common/          # UiState.kt, LocaleHelper.kt (en / hi / es)
│   └── media/           # EqualizerManager, EqualizerPreset, NetworkLoadControlFactory,
│                        # SubtitlePreset, ShareTimestampHelper
├── data/
│   ├── local/           # LumaTubeDatabase, Entities, Daos, SettingsDataStore
│   ├── model/           # Models.kt (AppSettings, VideoItem, QualityPreset)
│   ├── remote/          # NewPipeYouTubeRepository, OkHttpDownloader, RYD, DeArrow, SponsorBlock
│   └── repository/      # LibraryRepository, BackupManager
├── di/                  # AppContainer (HTTP/2 OkHttpClient, Room, NewPipe)
├── player/              # PlayerController, PlaybackService
└── ui/                  # home, search, library, channel, player, settings, components, theme
```

## Code Highlights

### Network-Aware Media3 Buffering (`NetworkLoadControlFactory.kt`)

```kotlin
val (minBufferMs, maxBufferMs, playbackBufferMs, rebufferMs) = if (isUnmetered) {
    intArrayOf(15_000, 60_000, 1_500, 3_000)
} else {
    intArrayOf(10_000, 35_000, 2_000, 4_000)
}
return DefaultLoadControl.Builder()
    .setBufferDurationsMs(minBufferMs, maxBufferMs, playbackBufferMs, rebufferMs)
    .setPrioritizeTimeOverSizeThresholds(true)
    .build()
```

### Timestamped Share Links & Frame Stepping (`ShareTimestampHelper.kt`, `PlayerController.kt`)

```kotlin
fun stepFrame(forward: Boolean) {
    val deltaMs = if (forward) 33L else -33L
    val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
    exoPlayer.seekTo(target)
    _state.update { it.copy(positionMs = target) }
}
```

### Quick Build & Locale Verification

```bash
git clone https://github.com/Apurvajha1/LumaTube.git
cd LumaTube
python3 scripts/check_i18n_and_release.py
gradle assembleDebug
```

### Portable Local Backup Format

```json
{
  "version": 1,
  "subscriptions": [{ "channelId": "UC...", "channelName": "Example" }],
  "playlists": [{ "name": "Watch Later", "videoIds": ["dQw4w9WgXcQ"] }]
}
```

## Feature Matrix

| Category | Included in `v1.3.0` |
| :--- | :--- |
| **Privacy** | 100% on-device Room + DataStore, zero Google login, zero cookies, zero Shorts |
| **Media3 Player** | `SurfaceView` ExoPlayer, `skipSilenceEnabled`, frame stepping (`±33ms`), `EqualizerPreset`, Loudness Boost, 5 `SubtitlePreset` styles, PiP, Focus Mode |
| **Community APIs** | SponsorBlock auto-skip, Return YouTube Dislike (RYD) counts, optional DeArrow anti-clickbait |
| **UI & Motion** | Luma Glass AMOLED (`#FF2E63` → `#FF7B3D`), floating pill bottom bar, connected M3 Expressive Settings w/ live search, `tnum` numerals |
| **i18n & Portability** | English, हिन्दी, Español (`LocaleHelper`), Google Takeout CSV & JSON backup/restore |

## Download & Install

- **Latest Release**: Download **`LumaTube-v1.3.0.apk`** from [GitHub Releases](https://github.com/Apurvajha1/LumaTube/releases/latest) (Android 8.0+, API 26–35).
- **Obtainium**: Track `https://github.com/Apurvajha1/LumaTube` for automatic APK update checks.

## Contributing & License

See [`CONTRIBUTING.md`](CONTRIBUTING.md), [`ROADMAP.md`](ROADMAP.md), and [`SECURITY.md`](SECURITY.md).
