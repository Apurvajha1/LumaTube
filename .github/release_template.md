## Highlights

**LumaTube `v1.3.1`** is the **Material 3 Expressive + Luma Glass** UI, motion, and Compose architecture upgrade—running on **AndroidX Media3 `1.11.1`**, **Kotlin `2.2.10`**, **KSP `2.2.10-2.0.2`**, **Room `2.7.1`**, and **`compileSdk = 36`**. Now includes **optional Metrolist-style Google sign-in & YouTube history/library sync** (`Settings → Google Account`), keeping cookies strictly on-device. Zero Shorts, zero Music/Cinema tabs.

## What's New

- **Design Tokens & Adaptive Luma Glass (`ui/theme/LumaTokens.kt`):** Complete 4-theme token set (**AMOLED**, **Obsidian**, **Pure Light**, **Dynamic You**), reusable `Modifier.lumaGlass()` with `1.dp` top-lit specular gradient borders and safe API 31+ hardware blur fallback, plus `TextStyle.tabular()` (`tnum`) to stop timer/counter jitter.
- **Thumbnail-Driven Ambient Glow (`ui/theme/AmbientPaletteEngine.kt`):** Extracts dual-tone `vibrant` + `mutedDark` swatches on `Dispatchers.Default` with an `LruCache<String, AmbientSwatch>(64)` keyed by `videoId` (zero extra Palette dependency).
- **Motion Physics, Haptics & Shared Shimmer (`ui/motion/`):** `LumaMotion` spatial & tactile press springs (`graphicsLayer` `0.96f` scale, zero relayout), `LumaHaptics` (`chapterTick`, `actionPulse`, `longPress`), and single-clock directional shimmer skeletons (`HeroSkeleton`, `FeedCardSkeleton`, `ChannelStripSkeleton`, `CommentSkeleton`).
- **Strict Recomposition Isolation (`ui/player/WatchActionRail.kt`):** `@Immutable WatchActionUiState` action pill rail completely decoupled from ticking `currentPositionMs` and raw `PlayerState` with explicit `key`s, `contentPadding = 16.dp`, `tactilePress()`, and `tabular()` counts.
- **Floating Glass 3-Tab Pill (`LumaTubeAppRoot.kt`):** Centered `RoundedCornerShape(32.dp)` `Modifier.lumaGlass()` navigation pill for **Home • Subs • Library**.

## Download & Requirements

- **APK:** `LumaTube-v1.3.1.apk` (attached below)
- **Requirements:** Android 8.0+ (`API 26–36`) · Signed release build
- **Obtainium:** Add `https://github.com/Apurvajha1/LumaTube` for automatic update checks.
- **Website:** https://apurvajha1.github.io/LumaTube/
