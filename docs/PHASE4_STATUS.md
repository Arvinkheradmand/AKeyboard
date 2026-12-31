# Phase 4 — Complete emoji system

## Implementation

- Added a pinned CLDR 48.2.0 data provisioning task for full English, Persian, and Arabic emoji annotations.
- Added runtime loading of complete Unicode emoji strings and localized CLDR names/keywords, with a curated offline fallback if annotation assets are unavailable.
- Expanded picker categories from the CLDR repertoire while retaining recent, frequently used emoji and existing category navigation.
- Preserved full Unicode sequences for flags, keycaps, variation selectors, ZWJ families/professions, and other multi-code-point emoji.
- Added locale-aware search using Persian, Arabic, and English annotations; matching is local and does not send typed search text anywhere.
- Improved long-press skin-tone selection to locate the modifier-base code point, replace an existing tone, and preserve the rest of a composite sequence.
- Kept Noto Color Emoji as the bundled rendering face with Android fallback if the font cannot be loaded.
- Added third-party license attribution for the CLDR data. Existing Noto Color Emoji attribution remains in place.

## Validation policy

No build, test, emulator, or workflow was run for this phase. Full automated and device validation remains intentionally reserved for Phase 7.
