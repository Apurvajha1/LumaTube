# Building, R8 & CI (`v1.3.0`)

## Prerequisites

- **JDK 17**
- **Android SDK 36** (`compileSdk = 36`, `targetSdk = 35`, `minSdk = 26`)
- **Python 3** (for `scripts/check_i18n_and_release.py`)

## Verified Toolchain (`gradle/libs.versions.toml`)

- **Kotlin:** `2.2.10`
- **KSP:** `2.2.10-2.0.2`
- **AndroidX Media3:** `1.11.1` *(requires `compileSdk = 36` and Kotlin `2.2.10`)*
- **Room:** `2.7.1`
- **NewPipeExtractor:** `v0.27.1`

## Build Commands

```bash
# Check en/hi/es string parity and version metadata
python3 scripts/check_i18n_and_release.py

# Debug build
./gradlew assembleDebug

# Signed/minified release build (emits LumaTube-v1.3.0.apk)
./gradlew assembleRelease
```

## R8 / ProGuard (`app/proguard-rules.pro`)

Release builds enable `isMinifyEnabled = true` and `isShrinkResources = true`. Keep rules preserve:

- `org.mozilla.javascript.**` and `org.mozilla.classfile.ClassFileWriter` (Rhino engine for NewPipeExtractor)
- `org.schabi.newpipe.extractor.**`
- Room `@Entity` / `@Dao` / `RoomDatabase` subclasses
- `androidx.media3.**`
- `kotlinx.serialization` generated serializers and companions

## Common Build Troubleshooting

- **AAR metadata error requiring SDK 36:** Ensure `compileSdk = 36` in `app/build.gradle.kts` and `android.suppressUnsupportedCompileSdk=36` in `gradle.properties`.
- **Kotlin metadata mismatch (`2.2.0` vs `2.0.0`):** Media3 `1.11.1` pulls `kotlin-stdlib:2.2.10`; keep Kotlin `2.2.10`, KSP `2.2.10-2.0.2`, and Room `2.7.1` aligned.
- **Transient JitPack/Maven download timeout on CI:** Rerun the failed GitHub Actions job (`gh run rerun <run_id> --failed`).
