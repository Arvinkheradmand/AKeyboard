# Build instructions

Last toolchain verification: 2026-12-31.

## Pinned toolchain

| Component | Version |
|---|---|
| JDK | 17 |
| Android Gradle Plugin | 9.4.1 |
| Kotlin Gradle Plugin | 2.4.10 |
| Gradle | 9.9.3 |
| Android SDK Platform | API 37.0 |
| Android Build Tools | 37.0.0 |
| Android NDK | 28.2.13676358 |
| Minimum Android API | 21 |
| Target Android API | 37 |

Android 17 is stable. The SDK platform package identifier is `platforms;android-37.0`, not `platforms;android-37`. Android 17 SDK setup documentation specifies compileSdk/targetSdk 37. Android Gradle Plugin 9.4 supports API 37 and requires Gradle 9.6 or newer.

## Install SDK components

Accept SDK licenses, then install the exact packages:

```bash
yes | sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-37.0" "build-tools;37.0.0" "ndk;28.2.13676358"
```

Set the SDK environment variables for your shell. Example on Linux:

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/28.2.13676358"
```

## Build the native TinyASR library

Install Rust stable, the Android targets, and cargo-ndk:

```bash
rustup toolchain install stable
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo install cargo-ndk --locked
cargo ndk --platform 21 -t arm64-v8a -t armeabi-v7a -t x86_64 -o app/src/main/jniLibs build --release --manifest-path native/Cargo.toml
```

The native dependency is pinned to TinyASR commit `c2e03f26442ab2e4b9e14c3919a85eede2f86d84`.

## Build and test the Android app

Use Gradle 9.9.3:

```bash
gradle --no-daemon :app:assembleDebug
gradle --no-daemon :app:testDebugUnitTest
```

Debug APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Release signing

A production release must use a private signing key controlled by the project owner. Do not commit the keystore, passwords, or signing secrets. The CI debug artifact is not a production release. Release signing configuration and secret-backed release publishing are not yet enabled.

## Official references

- Android 17 SDK setup: https://developer.android.com/about/versions/17/setup-sdk
- Android Gradle Plugin compatibility: https://developer.android.com/build/releases/about-agp
- Android Gradle Plugin 9.4.1: https://developer.android.com/build/releases/agp-9-4-0-release-notes
- Gradle 9.9.3: https://docs.gradle.org/9.9.3/release-notes.html
