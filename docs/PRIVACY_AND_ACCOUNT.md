# Account, Recommendations & Privacy

LumaTube supports two ways to personalize your feed—choose whichever you prefer.

## 1. Sign In with Google / YouTube (Optional)
1. Open **Settings → Sign in with Google**.
2. Sign in through the in-app Google WebView.
3. Once signed in, LumaTube stores your YouTube session cookies locally on your device (`lumatube_account` DataStore).
4. `YouTubeAccountFeedApi` signs YouTube InnerTube `browse` requests with `SAPISIDHASH` so:
   - The **For You** tab pulls your real YouTube Home recommendations (`FEwhat_to_watch`).
   - The **Subscriptions** tab merges your real YouTube subscriptions (`FEsubscriptions`) with any local channels.
5. Tapping **Sign out** deletes the stored cookie and clears all WebView cookies immediately.

## 2. Private Mode (No Sign-In Required)
- Without signing in, **For You** blends YouTube Trending with fresh results seeded locally from your watch history, search history, and subscriptions.
- You can also import your real YouTube channels privately via **Google Takeout → `subscriptions.csv`** under **Settings → Subscriptions & Backup**.
