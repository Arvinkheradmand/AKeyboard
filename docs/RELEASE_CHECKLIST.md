# Release checklist

- [ ] Build debug and release-validation APKs.
- [ ] Run JVM unit tests.
- [ ] Install and enable the IME on API 21, 23, 28, 33, 35, 36, and 37.
- [ ] Test portrait, landscape, split-screen, screen density, navigation insets, and keyboard height.
- [ ] Test English, Persian, Arabic, RTL ordering, localized punctuation/digits, cursor behavior, and editor actions in multiple host apps.
- [ ] Test grapheme deletion for combining marks, flags, modifiers, keycaps, and ZWJ emoji.
- [ ] Test emoji category navigation, recent history, local search in all three languages, and skin-tone selection.
- [ ] Test microphone permission grant/deny/revoke, password-field exclusion, interruptions, stop/restart, and final composition behavior.
- [ ] Build and load TinyASR on every declared ABI; test model loading, streaming partials, finalization, and repeated session teardown.
- [ ] Test model download resume, invalid range responses, cancel, pause, retry, incorrect checksum, corrupt gzip, low storage, and atomic replacement.
- [ ] Resolve the upstream model licensing metadata discrepancy before redistributing any model weights.
- [ ] Replace the debug signing identity with an owner-controlled production signing key before publishing.
