# Build instructions

## Pinned toolchain

- JDK 17
- Android SDK platform 37 and Build Tools 36.0.0
- Android NDK 28.2.13676358
- Rust stable with Android targets `aarch64-linux-android`, `armv7-linux-androideabi`, and `x86_64-linux-android`
- `cargo-ndk`
- Gradle 9.6.0

## Native libraries

From the repository root:

```sh
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
cargo install cargo-ndk --locked
cd native
cargo ndk --platform 21 -t arm64-v8a -t armeabi-v7a -t x86_64 -o ../app/src/main/jniLibs build --release
cd ..
```

## Emoji font

The workflow downloads Noto Color Emoji from pinned commit `e20cbc2bbec1926686be9f9bee7d1d2cfa1fea0e`, verifies SHA-256 `15671215ab769fdc7162a045d56fd7d7e477c51b04e6b3c761d914d8fdd6cc44`, and packages the OFL license beside the font.

## Build and tests

```sh
gradle --no-daemon :app:assembleDebug
gradle --no-daemon :app:assembleRelease
gradle --no-daemon :app:testDebugUnitTest
```

The debug APK is signed with Android's debug key. The release-validation APK is also signed with the debug key solely to allow installation for validation. It is not a production signing identity. Never commit a private production keystore or its passwords.
