# Compatibility matrix

| Area | Target | Verification status |
|---|---|---|
| Android app and IME | API 21+ | Build/device verification pending |
| Android compile/target | API 37 | Build verification pending |
| JVM | Java/Kotlin 17 | Build verification pending |
| Native engine | arm64-v8a, armeabi-v7a (NEON), x86_64 | Native build verification pending; ARMv7 dictation requires NEON; keyboard typing remains available without it |
| Keyboard layouts | English, Persian, Arabic | Multi-app RTL and input behavior tests pending |
| Emoji | Noto Color Emoji, local multilingual search | API 21-23 rendering tests pending |
| Speech recognition | TinyASR, mono 16 kHz, offline | Device/model tests pending |
| Model downloads | HTTPS, range resume, runtime SHA-256, gzip validation, atomic install | Network edge-case tests pending |
| App locale | System, English, Persian, Arabic | Device locale tests pending |

A feature is verified only after the relevant build or runtime test has passed. A newer Android device does not establish API 21 compatibility.
