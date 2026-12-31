# AKeyboard implementation roadmap

This roadmap separates language coverage from speech-recognition coverage. The 75 TinyASR language/script variants are not automatically 75 keyboard layouts; each keyboard layout needs verified key ordering, characters, modifiers, dead keys, direction, and locale metadata.

## Phase 1 — Reliable foundation and layout data (implementation committed; CI gate pending)

- Keep the IME service stable on current Android releases and preserve API 21 compatibility where supported.
- Import the 77 upstream default character-layout definitions from a pinned FlorisBoard revision, validate the entire data set, and bundle it as a local asset.
- Keep layout data offline at runtime and retain upstream attribution and Apache-2.0 notices.
- Introduce a typed layout repository with validation before connecting the layouts to the UI.

## Phase 2 — Language and script support

- Build an explicit locale registry for the requested 75 language/script variants.
- Connect every language to a real layout or clearly mark it unavailable; never silently show QWERTY for an unsupported script.
- Implement RTL, digit systems, punctuation, combining marks, dead keys, alternate characters, and language-specific symbol layers.
- Add language search, favourites, multiple enabled layouts, and predictable language switching.

## Phase 3 — Typography and responsive rendering

- Initial implementation: bundle pinned Vazirmatn Regular/Medium/Bold for Persian and Arabic-script labels and app UI.
- Remaining: add and test script-appropriate Noto families for all supported scripts; current non-Arabic scripts still rely on Android system fallback.
- Measure key labels by glyph bounds, not UTF-16 length. Preserve grapheme clusters and combining sequences.
- Adapt key sizes, spacing, rows, and toolbar density to width, height, orientation, insets, font scale, and tablet/one-handed/split modes.
- Verify small phones, tall phones, foldables, tablets, landscape, and accessibility font scaling.

## Phase 4 — Emoji and symbols

- Replace the hand-maintained subset with current Unicode RGI emoji sequences and CLDR localized annotations.
- Use the open Noto Color Emoji font under OFL-1.1, with source revision and license pinned.
- Implement complete category navigation, localized search, recents, variants, flags, ZWJ sequences, skin tones, and correct insertion as a single grapheme.
- Verify rendering against Android API levels; unsupported glyphs must fall back safely.

## Phase 5 — Typing intelligence and interaction

- Add configurable suggestions, autocorrection, dictionaries, next-word prediction, clipboard, cursor control, number row, one-handed and split modes.
- Add swipe typing only if a maintainable open-source implementation is available and its license is compatible; otherwise do not pretend a decorative gesture is glide typing.
- Implement key press/release, long press, repeat delete, popups, sound/haptics, and fluid but low-cost animations.
- Keep all optional processing on-device and make privacy settings explicit.

## Phase 6 — Voice, settings, and verification

- Connect the microphone key to permission state, language-specific ASR models, partial/final text, pause/stop, and graceful failure.
- Provide searchable language/layout settings, app language, theme, font, sound, haptics, privacy, and model management.
- Run automated unit, instrumentation, accessibility, and layout tests; then verify on representative real devices and Android versions.
- Publish only after every claimed feature has passed its relevant verification gate.

## Acceptance rule

A feature is not complete because a button or setting exists. It is complete only when its full interaction path works, its failure states are handled, and it has a test or a documented device-verification result.
