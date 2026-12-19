# Contributing to LumaTube

Thanks for helping improve **LumaTube**! Follow the guide below to keep builds green and documentation accurate.

## Workflow
1. Fork [`Apurvajha1/LumaTube`](https://github.com/Apurvajha1/LumaTube) and create a feature branch from `main`.
2. Make focused, minimal changes without breaking existing GitHub Actions workflows, signing configs, R8/ProGuard rules, or `AddToPlaylistDialog`.
3. Follow **Conventional Commits** style (e.g., `fix(shorts): handle HLS fallback`, `feat(player): add storyboard preview`, `docs: update user guide`).
4. Open a Pull Request against `main` using the PR template.

## Code & UI Guidelines
- **Kotlin + Jetpack Compose + Material 3**: Keep composables stateless where practical, pass state down via `StateFlow` / `collectAsStateWithLifecycle()`, and use `key` / `contentType` on `LazyColumn`/`LazyRow` lists.
- **No Unhandled Auth Fallbacks**: Never silently substitute anonymous trending feeds when the user is signed in. Surface `YouTubeAuthExpiredException` clearly.
- **R8 / ProGuard Safety**: Test or verify keep rules whenever adding serialization models or third-party reflection libraries.

## Testing Checklist Before Opening a PR
- Verify Kotlin syntax and XML resources parse cleanly.
- Confirm CI workflow (`Build LumaTube APK`) passes on your branch.
- Test affected flows on a physical Android device or emulator (especially playback, Shorts switching, and dark/OLED contrast).
- Check that no personal tokens, cookies, or keystores are committed.

## Documentation Update Checklist (Mandatory)
Every feature or fix PR must keep repository documentation in sync:
- [ ] Update `CHANGELOG.md` under the upcoming or current version.
- [ ] Update `ROADMAP.md` if a planned milestone item changed status.
- [ ] Update relevant files in `docs/` (`ARCHITECTURE.md`, `YOUTUBE_SYNC_GUIDE.md`, `USER_GUIDE.md`, `BUILDING.md`, or `TROUBLESHOOTING.md`) when behavior changes.
- [ ] Update `README.md` only if user-facing features, install steps, or badges changed.
