## Highlights
**LumaTube `v1.2.4`** is the public-release polish patch fixing raw HTML video descriptions, the `LIVE / 16:45` duration bug on regular VODs, `Subscribe` pill clipping, and action-rail flicker.

## What's Fixed
- **Clean HTML Descriptions (`DescriptionFormatter.kt`)**: Decodes `<br>`, HTML entities (`&apos;`, `&amp;`, `&quot;`, `&#39;`), and `<a href="...">` tags via `HtmlCompat.fromHtml` so broken URLs never appear.
- **`LIVE / 16:45` Bug Fixed (`FormatUtils.kt`)**: `formatDuration(seconds, isLive)` now shows `0:00` for VODs instead of `LIVE`, while real live streams keep the `LIVE` badge.
- **Subscribe Pill & Action Rail (`ExpandablePlayerSheet.kt`)**: Added proper padding with `softWrap = false` on `Subscribe`/`Subscribed`, `contentPadding` on the action rail, and stable `LazyRow` keys.
- **Includes All `v1.2.3` Player Upgrades**: Fixed Hold-to-2× gesture (`rememberUpdatedState` + `tryAwaitRelease`), floating **Undo Seek** pill, **A-B Repeat**, **Skip Silence**, and paused **`-1f` / `+1f`** frame-step pills.

## Download & Requirements
- **APK**: `LumaTube-v1.2.4.apk` (attached below)
- **Requirements**: Android 8.0+ (`API 26–35`) · Signed release build
- **Obtainium**: Add `https://github.com/Apurvajha1/LumaTube` for automatic update checks.
- **Website**: https://apurvajha1.github.io/LumaTube/
