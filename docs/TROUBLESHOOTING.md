# LumaTube Troubleshooting

## Google Login Doesn't Show Personalized Recommendations
1. **Sign out and sign in again** after updating to **v2.0.0** — earlier builds used a mismatched Mobile Chrome WebView `User-Agent` and captured cookies prematurely during `onPageStarted`.
2. Wait until the YouTube home page finishes loading completely before tapping **Done**.
3. Open **Settings → Account & Sync** and check the status summary. If YouTube returns HTTP `401`/`403`, tap **Sign in again**.

## YouTube Links Don't Open in LumaTube
- On Android, go to **App Info → LumaTube → Open by default → Add link** and enable `youtube.com`, `www.youtube.com`, `m.youtube.com`, `music.youtube.com`, and `youtu.be`.
- Shared text links (even with extra text around the URL) and timestamps (`?t=123s`, `&t=1m30s`) are parsed automatically. `/shorts/<id>` links open as standard landscape/normal videos.

## Login Gets Stuck or Doesn't Sync
- After signing in on YouTube, tap the pinned **Complete Sign-In** button at the bottom of the login screen to flush cookies across `youtube.com` and `accounts.google.com`.
- Use **Settings → About LumaTube → Copy Diagnostic Info** to inspect `signedIn`, `cookiePresent`, `sapisidPresent`, `authExpired`, `handle`, and `lastSyncStatus` without exposing any raw cookies or secrets.

## GitHub Actions Build Notes
- Workflow `.github/workflows/build.yml` uses `ubuntu-latest`, JDK 17, direct `sdkmanager "platforms;android-35" "build-tools;35.0.0"`, and `timeout-minutes: 15`.
- Signed release builds require secrets: `RELEASE_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`.
- `app/proguard-rules.pro` includes `-dontwarn` rules for NewPipeExtractor's Rhino JavaScript engine (`org.mozilla.javascript.**`, `javax.script.**`, `jdk.dynalink.**`, `java.beans.**`).
