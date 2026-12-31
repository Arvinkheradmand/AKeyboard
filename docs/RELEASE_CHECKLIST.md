# Release checklist

A release is blocked until all applicable checks pass.

## Android app and IME
- [ ] Debug and release APK assemble with the pinned Gradle / AGP toolchain.
- [ ] Install and enable IME on API 21, API 23, API 28, API 33, API 35, API 36, and API 37.
- [ ] Verify text insertion, selection, cursor movement, delete, enter/editor actions, and password-field behavior.
- [ ] Verify portrait, landscape, split-screen, display-density changes, gesture navigation, and edge-to-edge insets.
- [ ] Verify RTL Persian and Arabic text shaping and cursor behavior in multiple host apps.

## Native TinyASR
- [ ] Build and load each supported Android ABI.
- [ ] Verify the pinned upstream model format and library version.
- [ ] Verify TinyLID candidate selection, fixed-language sessions, streaming partials, finalization, and full-context second pass.
- [ ] Verify repeated create/destroy cycles and bounded memory on low-RAM devices.
- [ ] Verify microphone permission denial, revocation, interruption, and lifecycle cleanup.

## Model manager
- [ ] Exact file size and SHA-256 are sourced from official model metadata.
- [ ] All language codes are validated against the embedded model metadata.
- [ ] Pause/resume, retry, cancel, interrupted downloads, wrong hash, corrupt gzip, and atomic replacement are tested.
- [ ] Shared support assets are downloaded once and model packs are deduplicated.

## Emoji
- [ ] Exact bundled font and asset licenses are included.
- [ ] Unicode coverage, flags, skin tones, families, profession/gender sequences, and ZWJ sequences are tested on API 21 and current Android.
- [ ] Search, categories, recents, frequently used, and tone picker work.
- [ ] Backspace removes an entire extended emoji grapheme.

## Privacy
- [ ] No typed text or microphone audio leaves the device.
- [ ] No input content is written to logs, analytics, crash reports, or persistent storage.
- [ ] Network requests occur only for explicit model downloads and updates.
