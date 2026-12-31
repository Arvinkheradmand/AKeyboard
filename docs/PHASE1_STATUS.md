# Phase 1 — Foundation and language data

**Implementation status: complete.** This status describes code implementation only. Tests, builds, and device verification belong to Phase 7.

## Implemented

- Android 14+ safe keyboard-enabled status detection through the public `InputMethodManager.enabledInputMethodList` API. The restricted `Settings.Secure.ENABLED_INPUT_METHODS` read is not used.
- Pinned FlorisBoard source revision: `9093de6d931686152ad0570b82fe5cbde10bd8cb`.
- Importer requires all 77 declared character-layout definitions and refuses to write a partial asset.
- Importer preserves structured keys and validates selector branches, popup data, directions, authors, key codes, and Unicode scalar values.
- The runtime repository validates the pinned source revision, exact layout count, unique IDs, row structure, direction, and Unicode scalar values.
- The runtime repository preserves authors, modifiers, source layout aliases, primary and alternate labels, code points, key kinds, and original key JSON for later phases.
- Pinned Vazirmatn Regular/Medium/Bold font assets and the OFL license are provisioned as local APK assets during the build. No network access is needed while the keyboard is in use.
- Script-aware font resolution loads Vazirmatn for Persian and Arabic-script language codes and falls back safely to Android's system font chain if an asset cannot be loaded.

## Deliberate boundary

- The 77 imported layouts are data foundations, not a claim that all layouts are selectable in the keyboard UI. Real language selection and layout integration belong to Phase 2.
- Multilingual typography beyond the current Vazirmatn/system fallback belongs to Phase 3.
- No tests, builds, or device verification are claimed here. They are reserved for Phase 7.
