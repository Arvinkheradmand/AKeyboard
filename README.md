# AKeyboard

A responsive, offline-first Android input method inspired by the visual language and interaction patterns of iOS 26. This project is independent and is not affiliated with Apple.

## Project status

The repository was empty when implementation began. The first commit establishes the project and engineering constraints; feature completion is tracked explicitly rather than inferred from UI presence.

- Minimum Android version: 5.0 (API 21).
- Compile/target SDK baseline: Android 17 (API 37), the latest stable Android release verified on 2026-12-31. Android 18/API 38 is still beta and is not the release target.
- Keyboard runtime: Kotlin, `InputMethodService`, and a responsive custom Canvas view.
- Speech engine: the original Telegram TinyASR Rust implementation, integrated locally through JNI.
- Emoji: Noto Color Emoji / Unicode metadata, subject to per-asset license and platform compatibility checks.
- Privacy: typed text and microphone audio are not sent to a server.

## Upstream research

Research was refreshed on 2026-12-31:

- TinyASR source: https://github.com/dkaraush/tinyasr
- TinyASR model repository: https://huggingface.co/TelegramMessenger/TinyASR
- Noto Emoji: https://github.com/googlefonts/noto-emoji
- Twemoji: https://github.com/twitter/twemoji
- Apple iOS 26 keyboard and language behavior references: Apple Support iOS 26 guides and independent iOS 26 keyboard observations.

### TinyASR integration constraints

The upstream C header and Rust API were inspected directly.

- Audio input is mono, 16 kHz, float PCM in [-1, 1].
- A recognition session accepts exactly one language code. It does not select among multiple languages.
- Automatic selection must run TinyLID first, then create a session using the selected code.
- Streaming sessions provide partial/commit/end-of-turn events; a separate full-context transcription API is available.
- The engine includes Silero VAD support and can load ASR/VAD assets from files.
- Upstream advertises 75 languages and script variants; the runtime model repository contains shared language packs, not one model per language. The manifest must be generated from verified upstream package metadata, never by assuming one file per language.
- Current upstream Cargo metadata, README and LICENSE identify Apache-2.0. Re-check the exact upstream revision and any model-host metadata before redistributing binaries. Keep the upstream license and attribution notices.

### Android compatibility policy

API 21 is the declared minimum for the app shell and keyboard. Native ABI availability and each optional feature must be verified independently. No feature is declared compatible merely because the APK installs. Android 17/API 37 is the stable target; Android 18/API 38 was beta at the research date.

## Build

See [docs/BUILD.md](docs/BUILD.md) for the pinned toolchain and build commands. The current CI pipeline builds a debug APK and runs unit tests. A signed production release is blocked until a release signing key is configured securely; never commit a keystore or its passwords.

The keyboard shell, native speech bridge, microphone capture pipeline, and model installer are under active implementation. Do not treat the current debug APK as a finished production keyboard.

## Privacy

The keyboard requires no network access for typing. Network access is only used by explicitly initiated model downloads and updates. Model downloads must be checksum-verified and installed atomically. No typed content or microphone recordings are uploaded.

## Licensing

See `THIRD_PARTY_NOTICES.md` for upstream attributions and license boundaries. Do not redistribute Apple assets, Apple Color Emoji, or proprietary iOS resources.
