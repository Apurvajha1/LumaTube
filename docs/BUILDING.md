# Building LumaTube

## Requirements
- **JDK**: 17 (Temurin recommended)
- **Android SDK**: `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`, `build-tools;35.0.0`
- **Gradle**: `8.10.2` (AGP `8.7.3`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28`)

## Local Debug Build (CLI / Android Studio)
```bash
git clone https://github.com/Apurvajha1/LumaTube.git
cd LumaTube
./gradlew assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions Release Pipeline
Workflow: `.github/workflows/build.yml` (`timeout-minutes: 15`, `ubuntu-latest`):
- **Push to `main` / Pull Requests**: Runs `gradle assembleDebug` and uploads `LumaTube-debug` artifact.
- **Push tag matching `v*`**: Decodes keystore, runs `gradle assembleRelease`, uploads `LumaTube-release`, and publishes the signed APK to **GitHub Releases** via `softprops/action-gh-release@v2`.

### Required Repository Secrets (for signed releases)
| Secret | Description |
| :--- | :--- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded `.jks` signing keystore |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Signing key alias |
| `KEY_PASSWORD` | Signing key password |

## ProGuard / R8 Keep Rules (`app/proguard-rules.pro`)
Release builds enable `isMinifyEnabled = true` and `isShrinkResources = true`. Keep rules protect:
- **NewPipeExtractor & Rhino JS engine**: `org.mozilla.javascript.**`, `org.mozilla.classfile.ClassFileWriter`, `org.schabi.newpipe.extractor.**`, plus `-dontwarn` for `javax.script.**`, `jdk.dynalink.**`, and `java.beans.**`.
- **Kotlinx Serialization**: `$$serializer` classes and `Companion` members under `com.lumatube.app.**`.
- **OkHttp**: `-dontwarn` for `okhttp3.**`, `okio.**`, and `javax.annotation.**`.
