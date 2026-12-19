# LumaTube Roadmap & Release Cycle

**Legend:** `✅ Completed` · `🚧 In Progress` · `📋 Planned` · `💡 Under Consideration`

## Release Cycle Policy

LumaTube follows **Semantic Versioning** (`vMAJOR.MINOR.PATCH`):

| Release Type | Cadence | Scope |
| :--- | :--- | :--- |
| **Patch (`v1.x.y`)** | As needed | Extraction fixes (NewPipeExtractor / InnerTube), login patches, crash fixes, and minor UI bugs. |
| **Minor (`v1.x.0`)** | Scheduled feature batches | New player tools, sync upgrades, performance tuning, and theme refinements. |
| **Major (`v2.0.0+`)** | Milestones | Major architectural changes or new multi-device systems. |

**Channel Policy:**
- **Stable**: Signed APKs published on [GitHub Releases](https://github.com/Apurvajha1/LumaTube/releases) and tracked by **Obtainium**.
- **Pre-release / CI**: Debug APK artifacts built automatically on every push to `main` inside [GitHub Actions](https://github.com/Apurvajha1/LumaTube/actions).

---

## Version-by-Version Plan

### `v1.0.0` — Official First Release (Foundation & Core Overhaul) `✅ Completed`
- **Real YouTube Account Sync**
  - ✅ WebView login using matched `OkHttpDownloader.DEFAULT_USER_AGENT`
  - ✅ Safe `onPageFinished` cookie capture verifying both `SAPISID` and `SID` / `LOGIN_INFO`
  - ✅ Live `INNERTUBE_API_KEY` & `INNERTUBE_CLIENT_VERSION` extraction
  - ✅ Multi-variant `SAPISIDHASH` / `SAPISID1PHASH` / `SAPISID3PHASH` headers
  - ✅ Personalized **For You** feed (`FEwhat_to_watch`) with continuation-token infinite scroll
  - ✅ Automatic library import: History (`FEhistory`), Subscriptions (`FEsubscriptions`), Watch Later (`VLWL`), Liked Videos (`VLLL`)
  - ✅ Authenticated **Like / Remove Like / Dislike / Subscribe / Unsubscribe** endpoints
  - ✅ Explicit session-expiry error handling (no silent trending fallback when signed in)
- **Video Player (`ExpandablePlayerSheet`)**
  - ✅ Media3/ExoPlayer playback with edge brightness/volume swipes, double-tap skip, hold-for-2× speed
  - ✅ Speed up to `3.0×`, Sleep Timer, Loop, Audio-only, Background Playback, Picture-in-Picture (PiP)
  - ✅ Working **Like / Dislike** pills with formatted counts, spring scale bounce & haptic feedback
  - ✅ Scrollable **Description `ModalBottomSheet`** with clickable timestamps & links
  - ✅ SponsorBlock auto-skip with seekbar markers & **Stats for Nerds**
  - ✅ Preserved `AddToPlaylistDialog` and null-safe quality switching
- **Shorts Player (`ShortsScreen`)**
  - ✅ Single shared, recycled `ExoPlayer` inside `VerticalPager`
  - ✅ Progressive → adaptive `MergingMediaSource` → HLS stream fallback
  - ✅ Right action rail (*Like, Dislike, Save, Share, Open Player*, rotating audio disc)
  - ✅ Double-tap heart burst, tap-to-pause, floating mute toggle & bottom progress bar
  - ✅ Complete **Show Shorts** removal toggle
- **UI, Icon & Documentation**
  - ✅ Expressive Material 3 Settings hub with live status pills & 6 categorized sub-pages
  - ✅ Rich About page with `v1.0.0` badge, in-app highlights, GitHub Releases update check, Credits & **Copy Debug Info**
  - ✅ Library summary count grid (*Subs, History, Later, Lists*)
  - ✅ Sharp modern geometric Adaptive + Android 13+ Monochrome launcher icon
  - ✅ Flagship `README.md`, `CHANGELOG.md`, `ROADMAP.md`, `CONTRIBUTING.md`, `SECURITY.md`, issue/PR templates, and `docs/` suite
  - ✅ R8/ProGuard Rhino keep rules & `timeout-minutes: 15` GitHub Actions release pipeline

---

### `v1.1.0` — Player Power-User & Offline Upgrade `✅ Completed`
- 📋 Offline video & audio download manager with queue, progress notification, pause/resume, and storage quota controls
- 📋 Storyboard thumbnail preview bubble while scrubbing the seekbar
- ✅ Enhanced subtitle / CC styling presets (5 one-tap presets with live preview in Settings & live Media3 SubtitleView styling)
- ✅ Local playlist import/export (JSON & CSV) with duplicate detection & UTF-8 BOM safety
- 📋 Drag-to-reorder Up Next queue inside the player sheet
- 💡 Chromecast / DLNA casting exploration

---

### `v1.2.0` — Clean Architecture, Auth Rescue, Luma Glass & Audio `✅ Completed`
- 📋 Advanced feed filters (hide watched videos, duration range, live-only)
- ✅ Keyword & channel muting rules applied across Home, Subscriptions & Search
- 📋 Dedicated audio-only podcast/music mode with chapter navigation
- ✅ Equalizer / loudness boost toggle via Android AudioEffect (`EqualizerManager`)
- ✅ Network-aware Media3 `DefaultLoadControl` tuning (`NetworkLoadControlFactory`)

---

### `v1.2.5+` — Multi-Device & Long-Term Ideas `💡 Under Consideration`
- 💡 Adaptive two-pane layouts for tablets & foldables
- 💡 Landscape-first / Android TV interface polish
- 💡 Optional passphrase-encrypted JSON backup archives
- 💡 Community-requested integrations & localization packs
