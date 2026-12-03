# Build and release

## Requirements

- JDK 17
- Android SDK, compile SDK 35
- No network dependency at runtime; the app declares no `INTERNET` permission

## Toolchain

| Component | Version |
| --- | --- |
| Gradle | 8.9 |
| Android Gradle Plugin | 8.5.2 |
| Kotlin | 2.0.21 |
| Compose BOM | 2024.09.03 |
| minSdk | 26 |
| targetSdk / compileSdk | 35 |
| Java target | 17 |

Dependencies are declared in `gradle/libs.versions.toml`. There is no dependency that
requires an account, a key or a cloud service.

## The Gradle wrapper

`gradle/wrapper/gradle-wrapper.properties` is committed, but `gradle-wrapper.jar` — a binary
— is not present in this repository. Either:

- open the project in Android Studio, which supplies the wrapper, or
- run `gradle wrapper --gradle-version 8.9` once with a local Gradle, or
- use the Gradle installation directly (`gradle :app:assembleDebug`), which is what CI does.

## Commands

```bash
# Engine rules only — no Android SDK required
gradle :engine:test

# Debug build
gradle :app:assembleDebug

# Release build (needs a signing config, see below)
gradle :app:assembleRelease
gradle :app:bundleRelease
```

## Signing a release

Create `keystore.properties` at the repository root (it is git-ignored):

```properties
storeFile=/absolute/path/to/glass-blast.jks
storePassword=…
keyAlias=glassblast
keyPassword=…
```

Then add a `signingConfigs` block reading that file in `app/build.gradle.kts` and reference
it from the `release` build type. Never commit the keystore or the properties file.

## Release checklist

1. `gradle :engine:test` — green.
2. `gradle :app:assembleRelease` — green, and `lint` reports no errors.
3. Install on a low-end and a modern device; check 60 fps during a multi-line clear.
4. Play one full Classic run, one level, one daily and one Zen session.
5. Kill the app mid-game; confirm Resume restores the exact board and next pieces.
6. Toggle every setting and confirm each has a visible effect.
7. Confirm the APK requests no network permission.
8. Update `versionCode` and `versionName` in `app/build.gradle.kts`.

## CI

`.github/workflows/android.yml` runs the engine tests and assembles a debug APK on every
push. The APK is uploaded as a workflow artefact, which is the fastest way to get a
buildable binary off a phone-only workflow.
