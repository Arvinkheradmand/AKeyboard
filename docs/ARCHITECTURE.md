# Architecture

## Runtime layers

1. Android IME service: owns the system keyboard lifecycle and communicates only through the current `InputConnection`.
2. Keyboard presentation: responsive custom Canvas view; key geometry is computed from available width and height, not a screenshot bitmap.
3. Input behavior: Unicode-aware insertion/deletion, editor-action handling, language/layout state.
4. Speech module (next integration stage): Rust TinyASR runtime behind JNI; one serialized engine owner thread; model/session lifetimes must never cross that owner.
5. Model manager (next integration stage): immutable manifest, HTTPS download, streaming SHA-256, temporary file, fsync, atomic rename, and package-level deduplication.
6. Emoji subsystem (next integration stage): Unicode metadata and font fallback; grapheme/ZWJ sequences are inserted as intact strings.

## Compatibility

- App and IME baseline: API 21.
- Newer window-inset and edge-to-edge APIs must be version-gated.
- Runtime speech support is ABI- and device-memory-dependent and will be listed separately from IME support.
- Android 18/API 38 remains a preview at the research date; release builds target stable API 37.

## Privacy boundaries

- The keyboard must not log, persist, or transmit text typed into third-party apps.
- Audio buffers stay in process memory and are discarded after recognition.
- Network is only used after an explicit user action to fetch or update model files.
- The IME service does not request broad storage access.
