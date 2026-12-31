# Phase 5 — Typing features

## Implemented

- Offline suggestions and conservative autocorrection for English, Persian, and Arabic, with a best-effort Android system spell-checker fallback for other language profiles when a compatible system dictionary is installed.
- Next-word prediction from bundled common phrase transitions plus in-memory word-pair learning for the current IME session.
- Swipe-path capture across key centers and offline vocabulary matching.
- Clipboard history is disk-backed and captured only while the IME is active. The current policy is documented below.
- Spacebar drag cursor movement using editor DPAD events.
- One-handed centered keyboard geometry and a center gap for split mode.
- Long-press character alternatives, repeat-delete, pressed-key scale feedback, optional key click sounds, and existing configurable haptics.
- Settings for suggestions, autocorrection, swipe, sound, one-handed mode, and split mode, localized in English, Persian, and Arabic.
- Sensitive fields suppress suggestions, dictation, and clipboard capture/display.

## Boundaries

- Bundled lexical coverage is intentionally compact and covers English, Persian, and Arabic. Other language profiles rely on the Android system spell checker when one is installed and configured; Android does not guarantee a dictionary for every profile.
- Swipe decoding uses the bundled local vocabulary. It does not claim Gboard-scale neural prediction or support every writing system equally.
- Next-word learning remains session-only. Clipboard clips are stored locally in the app-private directory, compressed, and individually expired after five hours.
- All build, automated test, instrumentation, emulator, and device verification remains deferred to Phase 7.


## Clipboard and typing quality upgrade (pre-Phase 7)

- Replaced the 12-item, 4,000-character in-memory clipboard queue with a SQLite metadata index and gzip-compressed app-private payload files.
- Clipboard policy: up to 500 entries, five-hour per-entry expiration, 10 MiB per item, and 50 MiB total compressed storage. Entries are de-duplicated by SHA-256 and oldest entries are evicted when limits are reached.
- Long text is retained without trimming, so newlines, indentation, and code formatting survive capture and paste.
- Added searchable history, full-text preview, copy/paste actions, per-entry deletion, and clear-all confirmation.
- Added periodic JobScheduler cleanup. Expired entries are treated as unavailable at their expiry timestamp and physically cleaned on the next access or scheduled cleanup window.
- Improved candidate ranking with prefix matches, frequency ordering, edit distance with adjacent-transposition support, and English keyboard-neighbour weighting. Added code-token suggestions and conservative correction rules.
- Structured fields suppress automatic correction. Source-code detection uses editor hints, known IDE/terminal package identifiers, and source-syntax context; ordinary multiline chat remains eligible for normal correction.
- Refined keyboard colors, keycaps, spacing, and suggestion strip toward the iOS visual language while retaining Android-native input behavior.
- No build, test, emulator, or workflow was run; all validation remains reserved for Phase 7.
