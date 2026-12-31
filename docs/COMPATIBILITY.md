# Compatibility matrix

| Area | Declared baseline | Verification status |
|---|---:|---|
| App and IME minimum | Android 5.0 / API 21 | Source configured; device test pending |
| Android target | Android 17 / API 37 | SDK target configured |
| Android 17 SDK package | API 37.0 | SDK package identifier verified |
| Android Gradle Plugin | 9.4.1 | Stable version selected; CI build pending |
| Kotlin Gradle Plugin | 2.4.10 | Version selected; CI build pending |
| Gradle | 9.9.3 | Version selected; CI build pending |
| TinyASR native engine | arm64-v8a, armeabi-v7a, x86_64 | JNI source pinned; ABI build pending |
| Speech model packs | Per-package mapping | Registry and exact checksums pending |
| Emoji font fallback | Android platform dependent | Noto assets not yet bundled; old-version rendering pending |

Android 17 is stable and uses API level 37. The SDK package identifier is `platforms;android-37.0`; API 37 package naming uses the minor-version suffix. API 21 remains the app minimum and must be tested separately.

A feature is marked verified only after an actual build or runtime test has passed on the named API/ABI. Installing on a newer device does not prove Android 5 compatibility.
