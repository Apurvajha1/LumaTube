# Security Policy

## Local-First Cookie & Data Handling
- LumaTube does **not** operate any backend server, analytics endpoint, or advertising SDK.
- When you choose to sign in via **Settings → Account & Sync**, YouTube session cookies (`SAPISID`, `__Secure-1PAPISID`, `__Secure-3PAPISID`, `SID`, `LOGIN_INFO`) are stored locally on your device inside Android **DataStore** and transmitted **only** directly to `https://www.youtube.com`.
- Watch history, subscriptions, Watch Later, and custom playlists are stored locally in the on-device **Room** database.
- You can sign out at any time under **Settings → Account & Sync**, which clears stored cookies from DataStore and WebView `CookieManager`.

## Reporting a Vulnerability
If you discover a security issue (for example, cookie leakage, unintended external network calls, or unsafe exported Android components):
1. Please avoid posting active credentials, cookies, or exploit payloads in public issues.
2. Open a private report via GitHub Security Advisories on [`Apurvajha1/LumaTube`](https://github.com/Apurvajha1/LumaTube/security/advisories/new) or contact the repository maintainer directly.
3. Include your app version, Android version, and clear reproduction steps.
