# Architecture

## Runtime layers

1. **IME service**: owns the Android input-method lifecycle and interacts with the host editor through `InputConnection`.
2. **Keyboard rendering**: Canvas drawing; key geometry is recomputed from actual dimensions and orientation. The iOS-inspired visual profile uses a shorter three-slot suggestion strip, half-key middle-row stagger, continuous key rows, iPhone-like neutral light/dark palettes, rounded white keycaps, restrained key shadows, and a wide space bar. Script-aware Typeface instances are loaded lazily from pinned local Noto/Vazirmatn assets, and text paint receives the active locale for shaping.
3. **Input behavior**: language-specific layouts, suggestions/autocorrection, session-only next-word prediction, swipe traces, clipboard history, spacebar cursor movement, one-handed/split geometry, long-press alternatives, repeat delete, pressed-key feedback, editor actions, and grapheme-aware deletion.
4. **Emoji**: CLDR-annotated Unicode emoji sequences, localized English/Persian/Arabic search, category discovery, recent history, flags, keycaps, ZWJ sequences, Noto Color Emoji rendering, and long-press skin-tone selection. Emoji sequences are inserted as complete Unicode strings.
5. **Preferences and app locale**: keyboard language, application language, independent speech language, system/light/dark keyboard theme, key-label scale, suggestions, autocorrection, swipe, key sounds, haptics, one-handed/split layout, voice typing, clipboard history, personalized prediction, and recent emoji settings are stored locally. Clipboard contents and learned word pairs remain in memory only; typed words are not persisted.
6. **Model manager**: user-initiated HTTPS downloads, range resume, runtime checksum verification, gzip validation, bounded expansion, private storage, and atomic installation.
7. **Speech capture**: `AudioRecord` captures mono 16 kHz audio in memory. Partial/final recognition is passed to the host editor using composing/commit operations.
8. **Native engine**: pinned TinyASR Rust crate through JNI. One serialized worker owns model/session lifecycle and optional TinyLID detection.

## Threading and lifecycle

- Native model/session calls are serialized on one worker.
- A second capture cannot start while the first is still active.
- Stop interrupts the recorder; cleanup releases it in every path.
- A session is destroyed before its model handle.
- If TinyLID cannot load, automatic dictation falls back to the selected keyboard language; fixed speech-language selection remains independent from the keyboard layout.
- Automatic language detection is bounded to the language codes exposed by the compatible installed ASR pack.
- Sensitive fields disable dictation and clipboard capture/display; dictation stop and input-view teardown discard unfinished results.
- Lifecycle stops discard unfinished recognition; password fields never expose dictation.

## Compatibility

- Minimum Android API: 21.
- Target/compile SDK: 37.
- JNI libraries use legacy packaging for older Android versions.
- Declared native ABIs: arm64-v8a, armeabi-v7a, x86_64.
- API 21 and every ABI remain subject to the final CI and device matrix.

## Privacy boundaries

- No typed text is logged, stored, or transmitted.
- Audio buffers remain in process memory and are discarded after recognition.
- Network is used only for explicit model downloads.
- No broad storage permission is requested.
- Android backup and cleartext network traffic are disabled.


## Clipboard storage and retention

Clipboard payloads are stored as gzip-compressed files in the application's private files directory. SQLite stores only metadata, SHA-256 de-duplication keys, previews, byte counts, creation timestamps, and individual expiry timestamps. The policy is 500 entries, 5 hours per entry, 10 MiB per entry, and 50 MiB aggregate compressed payload storage. Search and full-text preview load payloads on demand. A periodic JobScheduler task physically removes expired files; every read also enforces expiry immediately.

Clipboard capture excludes password/sensitive editor fields and clips marked with Android's sensitive clip metadata. The store is local and does not upload clipboard contents.
