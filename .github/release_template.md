## Highlights
LumaTube combines a distraction-free, ad-free Android YouTube experience with **Luma Glass** AMOLED design, hardware-backed encrypted sign-in, and fast parallel sync.

## New Features
- **Return YouTube Dislike (RYD)** API client with in-memory caching & silent fallback.
- **DeArrow (Anti-Clickbait)** optional toggle in *Settings → Content* for cleaner titles & thumbnails.
- **Keyword & Channel Mute Filters** to hide unwanted topics and clickbait channels from *For You*.
- **Focus / Study Mode** toggle to watch lectures and tutorials without recommendation distractions.
- **Luma Glass Design System** with translucent pill surfaces, hairline borders, and pink→orange gradient accents.

## Bug Fixes
- **Search Back-Stack Fix**: Added `BackHandler` and explicit top-bar back arrow (`←`) so leaving Search always returns cleanly to Home.
- **Sign-In Rescue**: Hardware-backed Android Keystore AES-256-GCM encryption in `AccountStore`, reactive 450ms cookie polling in `GoogleLoginScreen`, persistent `visitorData`/`dataSyncId`/`authUser`, and parallelized `AccountSyncManager`.

## Speed Improvements
- Tuned shared `OkHttpClient` (HTTP/2, 16-connection pool, 8s connect / 15s read timeouts).
- Parallel `async`/`await` account sync (`profile`, `history`, `subscriptions`, `Watch Later`, `Liked`).
- Enabled **R8 full mode** (`android.enableR8.fullMode=true`) with verified ProGuard keep rules.

## Download & Requirements
- **APK**: `LumaTube-v<version>.apk` (attached below)
- **Requirements**: Android 8.0+ (`API 26–35`) · Signed release build
- **Obtainium**: Add `https://github.com/Apurvajha1/LumaTube` for automatic update checks.
- **Website**: https://apurvajha1.github.io/LumaTube/
