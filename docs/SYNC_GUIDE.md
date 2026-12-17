# LumaTube YouTube Account Sync Guide

## End-to-End Authentication Flow

1. **WebView Sign-In (`GoogleLoginScreen.kt`)**
   - Uses `OkHttpDownloader.DEFAULT_USER_AGENT` so Google binds session cookies to the exact same `User-Agent` used by OkHttp InnerTube requests.
   - Waits for `onPageFinished` on `youtube.com` (never `onPageStarted`) and verifies that **both** `SAPISID` (or `__Secure-1PAPISID` / `__Secure-3PAPISID`) **and** `SID` / `LOGIN_INFO` cookies are present.
   - Flushes `CookieManager` and merges cookies from `www.youtube.com`, `m.youtube.com`, `youtube.com`, and `accounts.google.com`.

2. **Authenticated InnerTube Requests (`YouTubeAccountFeedApi.kt`)**
   - Lazily extracts live `INNERTUBE_API_KEY` and `INNERTUBE_CLIENT_VERSION` from `https://www.youtube.com/`.
   - Computes the multi-variant `Authorization` header:
     - `SAPISIDHASH <ts>_<sha1(ts + " " + SAPISID + " https://www.youtube.com")>`
     - `SAPISID1PHASH <ts>_<sha1(ts + " " + __Secure-1PAPISID + " https://www.youtube.com")>`
     - `SAPISID3PHASH <ts>_<sha1(ts + " " + __Secure-3PAPISID + " https://www.youtube.com")>`
   - Sends `Cookie`, `Authorization`, `Origin`, `X-Origin`, `Referer`, `X-Goog-AuthUser: 0`, `X-YouTube-Client-Name: 1`, and `X-YouTube-Client-Version`.

3. **Library Sync (`AccountSyncManager.kt`)**
   - Imports **Watch History** (`FEhistory`), **Subscriptions** (`FEsubscriptions`), **Watch Later** (`VLWL`), and **Liked Videos** (`VLLL`) into Room immediately after login and on manual **Sync Now**.
   - Surfaces exact per-feed errors in `lastSyncSummary` and flags expired sessions cleanly instead of silently falling back to anonymous trending.

4. **Interactive Algorithm Feedback**
   - Video and Shorts **Like**, **Remove Like**, **Dislike**, **Subscribe**, and **Unsubscribe** actions call `youtubei/v1/like/*` and `youtubei/v1/subscription/*` directly when signed in.
