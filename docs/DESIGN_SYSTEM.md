# Design System (`v1.3.1`)

LumaTube pairs **Material 3 Expressive** geometry with **Luma Glass** frosted translucent surfaces and **AMOLED `#000000`** backgrounds.

## Color Tokens (`ui/theme/LumaTokens.kt`)

| Token | AMOLED | Obsidian | Pure Light |
| --- | --- | --- | --- |
| `canvas` | `#000000` | `#09090B` | `#F7F7FA` |
| `surfaceLow` | `#0D0D11` | `#121216` | `#EFEFF4` |
| `surfaceContainer` | `#14141A` | `#1A1A20` | `#FFFFFF` |
| `surfaceHigh` | `#1E1E26` | `#24242C` | `#F2F2F7` |
| `hairlineTop` | `White @ 12%` | `White @ 13%` | `Black @ 10%` |
| `hairlineBottom` | `White @ 3%` | `White @ 4%` | `Black @ 4%` |
| `glassOverlay` | `#121216 @ 72%` | `#18181E @ 76%` | `#FFFFFF @ 82%` |

## Typography & Numerals

- Use `TextStyle.tabular()` (`fontFeatureSettings = "tnum"`) on every duration badge, timer, view count, like/dislike count, and progress indicator to prevent horizontal jitter.

## Motion Physics & Haptics (`ui/motion/`)

- **Spatial Spring:** `spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)`
- **Press Spring:** `spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)` scaling to `0.96f` inside `graphicsLayer` (zero relayout).
- **Ambient Transition:** `tween(600, easing = FastOutSlowInEasing)`
- **Haptics (`LumaHaptics`):** `chapterTick()`, `actionPulse()`, and `longPress()`.
- **Shared Shimmer:** One `rememberInfiniteTransition` shared across `HeroSkeleton`, `FeedCardSkeleton`, `ChannelStripSkeleton`, and `CommentSkeleton`.

## Settings Card Geometry

Connected segmented groups use `20.dp` outer corners, `4.dp` inner corners, and `2.dp` hairline gaps.
