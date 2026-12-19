## Highlights

**LumaTube `v1.2.5`** is a focused bug-fix and stability patch keeping the **100% On-Device, Zero-Login, Zero-Shorts** architecture—running on **AndroidX Media3 `1.11.1`**, **Kotlin `2.2.10`**, **KSP `2.2.10-2.0.2`**, **Room `2.7.1`**, and **`compileSdk = 36`**.

## What's Fixed

- **Clean HTML Video Descriptions (`DescriptionFormatter.kt`):** Decodes `<br>`, HTML entities (`&apos;`, `&amp;`, `&quot;`, `&#39;`), and `<a href="...">` anchors via `HtmlCompat.fromHtml(..., HtmlCompat.FROM_HTML_MODE_LEGACY)` with raw Kotlin regexes so broken URLs never appear.
- **`LIVE / 16:45` Wrong Label Bug (`FormatUtils.kt`):** `formatDuration(seconds, isLive = false)` now renders `"LIVE"` strictly for real live streams and `"0:00"` for VODs.
- **Action Rail Keys, Edge Clipping & `Subscribe` Pill (`ExpandablePlayerSheet.kt`):** Added explicit `key`s (`like`, `dislike`, `details`, `later`, `playlist`, `audio`, `loop`), `contentPadding = PaddingValues(horizontal = 16.dp)`, and `softWrap = false` on `Subscribe` / `Subscribed`.
- **Verified Build & R8 Rules (`gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/proguard-rules.pro`):** Verified `compileSdk = 36`, `kotlin = "2.2.10"`, `ksp = "2.2.10-2.0.2"`, `room = "2.7.1"`, `media3 = "1.11.1"`, and safe R8/ProGuard keep rules for NewPipeExtractor, Rhino, Room, Media3, and kotlinx.serialization.
- **Auto-Detect Importer (`BackupManager.kt`):** Preserved UTF-8 BOM-safe `autoDetectAndImport()` for YouTube Takeout `subscriptions.csv`, `watch-history.json`, `playlists.csv`, and LumaTube backup JSON.

## Download & Requirements

- **APK:** `LumaTube-v1.2.5.apk` (attached below)
- **Requirements:** Android 8.0+ (`API 26–36`) · Signed release build
- **Obtainium:** Add `https://github.com/Apurvajha1/LumaTube` for automatic update checks.
- **Website:** https://apurvajha1.github.io/LumaTube/
