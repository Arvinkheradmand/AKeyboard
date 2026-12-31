# Phase 5 — Typing features

## Implemented

- Offline suggestions and conservative autocorrection for English, Persian, and Arabic, with a best-effort Android system spell-checker fallback for other language profiles when a compatible system dictionary is installed.
- Next-word prediction from bundled common phrase transitions plus in-memory word-pair learning for the current IME session.
- Swipe-path capture across key centers and offline vocabulary matching.
- Clipboard history (up to 12 text clips) captured only while the IME is active; it is memory-only and is cleared with the service process.
- Spacebar drag cursor movement using editor DPAD events.
- One-handed centered keyboard geometry and a center gap for split mode.
- Long-press character alternatives, repeat-delete, pressed-key scale feedback, optional key click sounds, and existing configurable haptics.
- Settings for suggestions, autocorrection, swipe, sound, one-handed mode, and split mode, localized in English, Persian, and Arabic.
- Sensitive fields suppress suggestions, dictation, and clipboard capture/display.

## Boundaries

- Bundled lexical coverage is intentionally compact and covers English, Persian, and Arabic. Other language profiles rely on the Android system spell checker when one is installed and configured; Android does not guarantee a dictionary for every profile.
- Swipe decoding uses the bundled local vocabulary. It does not claim Gboard-scale neural prediction or support every writing system equally.
- Clipboard and next-word learning are session-only. No typed text, learned phrase, or clipboard item is written to persistent storage.
- All build, automated test, instrumentation, emulator, and device verification remains deferred to Phase 7.
