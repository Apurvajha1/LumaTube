# YouTube Account Sync Guide

LumaTube supports both **full authenticated YouTube account sync** and **anonymous local guest mode**.

## How Sign-In & Cookie Capture Work (`GoogleLoginScreen.kt`)
1. WebView loads Google's YouTube login page using **`OkHttpDownloader.DEFAULT_USER_AGENT`** — matching the exact `User-Agent` used later by OkHttp InnerTube calls.
2. LumaTube waits strictly for **`onPageFinished`** on `youtube.com` (never `onPageStarted`) and verifies that **both**:
   - At least one SAPISID key exists (`SAPISID`, `__Secure-1PAPISID`, or `__Secure-3PAPISID`), **and**
   - A session identifier exists (`SID`, `__Secure-1PSID`, `__Secure-3PSID`, or `LOGIN_INFO`).
3. `CookieManager.getInstance().flush()` persists cookies, merges values across `www.youtube.com`, `m.youtube.com`, `youtube.com`, and `accounts.google.com`, stores them locally in `AccountStore` (DataStore), and immediately launches `AccountSyncManager.syncAll()`.

## Authenticated InnerTube Requests (`YouTubeAccountFeedApi.kt`)
- **Live Config Extraction**: Lazily fetches `INNERTUBE_API_KEY` and `INNERTUBE_CLIENT_VERSION` from `https://www.youtube.com/`.
- **Multi-Variant `Authorization` Header**:
  ```text
  SAPISIDHASH <ts>_<sha1(ts + " " + SAPISID + " https://www.youtube.com")>
  SAPISID1PHASH <ts>_<sha1(ts + " " + __Secure-1PAPISID + " https://www.youtube.com")>
  SAPISID3PHASH <ts>_<sha1(ts + " " + __Secure-3PAPISID + " https://www.youtube.com")>
  ```
- **Required Headers**: `Cookie`, `Authorization`, `Origin`, `X-Origin`, `Referer`, `X-Goog-AuthUser: 0`, `X-YouTube-Client-Name: 1`, `X-YouTube-Client-Version`, `Sec-Fetch-Site: same-origin`.

## Endpoints Used
| Purpose | Endpoint / `browseId` |
| :--- | :--- |
| Personalized **For You** Feed | `youtubei/v1/browse` (`FEwhat_to_watch` + continuation tokens) |
| Subscriptions Feed | `youtubei/v1/browse` (`FEsubscriptions`) |
| Watch History | `youtubei/v1/browse` (`FEhistory`) |
| Watch Later | `youtubei/v1/browse` (`VLWL`) |
| Liked Videos | `youtubei/v1/browse` (`VLLL`) |
| Shorts Feed | `youtube.com/shorts` / `FEshorts` |
| Like / Remove Like / Dislike | `youtubei/v1/like/like`, `removelike`, `dislike` |
| Subscribe / Unsubscribe | `youtubei/v1/subscription/subscribe`, `unsubscribe` |

## Expired Sessions & Guest Mode
- **Expired Sessions (`HTTP 401`/`403`)**: LumaTube never silently replaces a signed-in **For You** feed with generic trending videos. It throws `YouTubeAuthExpiredException`, displays an exact error banner on Home & Account settings, and offers a one-tap **Sign in again** action.
- **Guest Mode**: If you never sign in, browsing, search, playback, history, Watch Later, subscriptions, and custom playlists all continue working locally in Room.
