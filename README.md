# AKeyboard

A responsive Android keyboard with original UI drawing inspired by the visual language of iOS 26. AKeyboard is an independent project and is not affiliated with Apple.

## Features in the current implementation

- Kotlin Android Input Method Service with custom Canvas rendering.
- English, Persian, and Arabic keyboard layouts.
- Vazirmatn typography for Persian and Arabic-script UI/key labels; other scripts currently use Android system fallback pending the multilingual font phase.
- RTL layout ordering for Persian and Arabic, localized digits and punctuation, symbol mode, shift, editor actions, and grapheme-aware deletion.
- System light/dark keyboard appearance and optional haptic feedback.
- Emoji categories, recent emoji history, local multilingual search (English, Persian, Arabic), and long-press skin-tone selection.
- Offline TinyASR model manager with 38 grouped upstream ASR packs, shared speech assets, transfer progress, pause/resume/cancel/retry, exact size display where the server exposes a size, cached size metadata, storage summary, checksum verification, decompression validation, and atomic installation.
- Streaming offline speech capture through AudioRecord and a pinned TinyASR Rust/JNI bridge. Partial text is composed in the active editor.
- Microphone dictation is hidden and blocked in password fields.
- App interface language selector: system, English, Persian, or Arabic.
- No typed text or microphone audio is uploaded. Model downloads happen only after an explicit user action.

## Language and layout coverage status

The current interactive keyboard still exposes English, Persian, and Arabic only. A pinned import pipeline imports all 77 upstream character-layout definitions and preserves structured keys for later UI integration; importing data does not by itself mean those layouts are already selectable or fully verified. TinyASR speech-language coverage is a separate capability.

See [docs/IMPLEMENTATION_ROADMAP.md](docs/IMPLEMENTATION_ROADMAP.md) for the phased implementation and acceptance criteria.

## Platform targets

- Minimum Android version: 5.0 / API 21.
- Compile and target SDK: API 37.
- Java/Kotlin target: 17.
- Native ABIs: arm64-v8a, armeabi-v7a, x86_64. ARMv7 speech inference requires a NEON-capable CPU; on older ARMv7 devices without NEON, normal keyboard typing remains available and dictation is disabled.
- API 21 compatibility is a target that still requires device verification; it is not claimed as tested.

## TinyASR upstream and model licensing

- Rust engine: https://github.com/dkaraush/tinyasr
- Model host: https://huggingface.co/TelegramMessenger/TinyASR
- Native source revision: `c2e03f26442ab2e4b9e14c3919a85eede2f86d84`.
- Model revision: `444b8ff30da9237f4b0e9532bf483d158dde40cb`.

The app registers 38 grouped ASR packs. The registry lists 73 distinct base language codes; the upstream project describes 75 language/script variants. The native engine's loaded `Models::langs()` output is authoritative for each installed pack.

The TinyASR source library is Apache-2.0. Model licensing metadata is inconsistent: the model card and model README state Apache-2.0, while the Hugging Face `models/` subtree displays a GPL-3.0 tag. Model weights are not bundled in APKs or redistributed by this repository. Downloads are fetched directly from the upstream host after explicit user action. Do not redistribute model weights until the upstream owner resolves the discrepancy.

## Build and verification

See [docs/BUILD.md](docs/BUILD.md), [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md), and [docs/RELEASE_CHECKLIST.md](docs/RELEASE_CHECKLIST.md).

The Android workflow is manual-dispatch only. It builds native libraries for the declared ABIs, assembles debug and release-validation APKs, runs unit tests, and uploads the APKs as an artifact. The release-validation APK uses the debug signing key so it can be installed for testing; it is not suitable for publishing. Production publishing requires a private key controlled by the project owner.

## Privacy and permissions

The keyboard requires no network access for ordinary typing. Microphone permission is used only for offline dictation. Audio is held in memory during recognition and is not written to disk. Typed content is not logged, stored, or transmitted. Android backup and cleartext network traffic are disabled. Password fields do not expose dictation.

## Attribution

- Noto Color Emoji: Google Fonts / Noto Emoji, SIL Open Font License 1.1.
- TinyASR: see the source and model licensing distinction above.

No Apple Color Emoji font, proprietary keyboard artwork, screenshots, or extracted system assets are redistributed.
