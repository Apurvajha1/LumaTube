# LumaTube Troubleshooting

## Google Login Doesn't Show Personalized Recommendations
1. **Sign out and sign in again** after updating to **v2.0.0** — earlier builds used a mismatched Mobile Chrome WebView `User-Agent` and captured cookies prematurely during `onPageStarted`.
2. Wait until the YouTube home page finishes loading completely before tapping **Done**.
3. Open **Settings → Account & Sync** and check the status summary. If YouTube returns HTTP `401`/`403`, tap **Sign in again**.

## Shorts Fail to Load or Buffer
- **LumaTube v2.0.0** uses a single recycled `ExoPlayer` inside `VerticalPager`. Make sure only one Short plays at a time and wait briefly for the thumbnail to crossfade into video.
- If a specific Short fails extraction (age-restricted or DRM-protected), swipe to the next Short or tap **Player** on the right rail to retry in the full player.
- To remove Shorts completely, toggle **Settings → Content, Shorts & SponsorBlock → Show Shorts** off.

## GitHub Actions Build Notes
- Workflow `.github/workflows/build.yml` uses `ubuntu-latest`, JDK 17, direct `sdkmanager "platforms;android-35" "build-tools;35.0.0"`, and `timeout-minutes: 15`.
- Signed release builds require secrets: `RELEASE_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`.
- `app/proguard-rules.pro` includes `-dontwarn` rules for NewPipeExtractor's Rhino JavaScript engine (`org.mozilla.javascript.**`, `javax.script.**`, `jdk.dynalink.**`, `java.beans.**`).
