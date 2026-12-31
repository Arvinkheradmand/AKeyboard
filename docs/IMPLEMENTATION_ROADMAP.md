# AKeyboard implementation roadmap

The 75 keyboard language/script variants and speech-recognition model coverage are separate capabilities. The 77 FlorisBoard definitions are layout data, not a claim that 77 languages are already supported.

## Phase 1 — Foundation and language data

- Keep the IME service stable on current Android releases and preserve API 21 compatibility where supported.
- Import the 77 upstream default character-layout definitions from a pinned FlorisBoard revision, validate the entire data set, and bundle it as a local build asset.
- Keep layout data offline at runtime and retain upstream attribution and Apache-2.0 notices.
- Provide a typed runtime repository that validates schema, revision, count, direction, key branches, and Unicode scalar values.
- Provision pinned Vazirmatn Regular/Medium/Bold font assets and OFL license text as build-time local assets; use a script-aware resolver with a safe system fallback.
- Implementation status: code foundation complete. Comprehensive tests and device verification are deferred to Phase 7.

## Phase 2 — Real language support

- Add an explicit 75-profile language/layout registry with native names, BCP-47 tags, suitable flags or neutral script icons, and a registered layout ID per profile. Any upstream alias is preserved explicitly in the layout metadata.
- Render the selected upstream layout as the actual keyboard input rows; do not silently substitute QWERTY when a profile's layout is missing.
- Apply per-profile key order, case alternatives, punctuation, digit glyphs, space labels, and RTL/LTR row direction.
- Add searchable language management, persistent multiple active profiles, and globe-key cycling through the active order.
- Implementation status: code complete; validation remains in Phase 7.

## Phase 3 — Professional typography and rendering

- Use Vazirmatn for Persian and bundled Noto families for Arabic, Urdu, Devanagari, Bengali, Thai, Tamil, Korean, Japanese, Simplified Chinese, Hebrew, Armenian, and Georgian; retain Android fallback for other scripts.
- Resolve fonts by language/script lazily and cache Typeface instances; use locale-aware Canvas text paint for script shaping and diacritics.
- Preserve combining marks and grapheme clusters; never split a multi-code-point key label during drawing or insertion.
- Implementation status: script-aware font assets, resolver, and rendering integration complete. Automated and device validation remains in Phase 7.
- Adaptive geometry across font scale, insets, tablet, one-handed, and split modes remains tracked for the later responsive-layout implementation.

## Phase 4 — Complete emoji

- Load the full CLDR 48.2 emoji annotation repertoire for English, Persian, and Arabic from a pinned immutable revision; preserve each full Unicode sequence.
- Bundle the pinned Noto Color Emoji font under OFL-1.1 and preserve its license notice.
- Populate the picker with the annotated Unicode sequence catalog, categories, localized names/keywords, recent history, country/subdivision flags, keycaps, ZWJ sequences, and modifier variants.
- Support long-press skin-tone selection by inserting/replacing a modifier after the actual modifier-base code point, rather than blindly after the first code point.
- Implementation status: catalog, localized annotations, rendering font, categories, recents, search and tone selection integrated. Full behavior validation is reserved for Phase 7.
- Provide safe rendering fallback across Android versions.

## Phase 5 — Typing features

- Add offline word suggestions and conservative autocorrection for bundled English, Persian, and Arabic vocabularies; use the Android system spell checker as a best-effort fallback for other installed language dictionaries.
- Add session-only next-word learning, swipe-path recognition, clipboard history, cursor dragging on the spacebar, one-handed and split geometry.
- Add long-press character alternatives, repeat delete, pressed-key animation, configurable key sounds, and haptics.
- Expose independent settings for suggestions, autocorrection, swipe, sound, haptics, one-handed, and split modes. Keep clipboard history in memory only and never persist typed content.
- Implementation status: integrated code complete; validation is reserved for Phase 7.

## Phase 6 — Voice, settings, and final quality

- Connect microphone input to runtime permission state, language-specific offline ASR models, partial/final text, stop/restart controls, and graceful failure.
- Provide independent speech-language selection: follow keyboard language, select a fixed speech language, or detect within the best compatible installed model pack.
- Add a visible dictation-active/stop state to the keyboard and suppress voice input in sensitive fields.
- Complete keyboard appearance controls (system/light/dark), adjustable key-label scale, sound and haptic controls, voice typing enablement, clipboard privacy, and session-only personalized prediction controls.
- Keep audio buffers in memory, do not persist audio or recognized text, and require explicit model downloads.
- Implementation status: integrated code complete; validation is reserved for Phase 7.

## Phase 7 — Full review and testing

- Review every implementation item from Phases 1–6 against the actual integrated code.
- Run automated unit, instrumentation, accessibility, and layout tests, then verify representative Android versions and device sizes.
- Fix all discovered issues before producing final builds and release artifacts.

## Completion rule

Phases 1–6 are implementation phases: a phase is complete when its listed code is fully implemented and integrated. Testing, build validation, and device verification are not phase-completion gates; they are reserved for Phase 7.
