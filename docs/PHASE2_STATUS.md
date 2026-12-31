# Phase 2 — Real language and layout support

**Implementation status: complete.** This is an implementation-completion statement only. Tests, builds, and device verification remain exclusively in Phase 7.

## Implemented

- A fixed registry of exactly 75 selectable language/layout profiles.
- Every profile has a stable preference ID, BCP-47 language tag, native display name, flag or neutral icon, and a distinct layout ID from the pinned 77-layout FlorisBoard pack.
- The catalog checks its 75-entry and unique-profile/layout invariants in code.
- The layout repository validates that every profile points to a layout present in the bundled pinned data.
- The keyboard canvas now renders its actual character rows from the selected layout data rather than the former hardcoded Persian/Arabic/English-only rows.
- The selected layout controls key order and RTL/LTR arrangement. Shift selection uses the layout's alternate branch when provided and locale-aware uppercase handling otherwise.
- Per-profile digit glyphs, comma, question mark, and space labels are applied to the symbol and bottom rows.
- The settings screen includes a searchable language manager. Users can enable or disable profiles, select the current profile, and keep more than one profile active.
- Active profile order and current selection persist in preferences. The globe key cycles only through active profiles.
- Existing stored English, Persian, and Arabic preferences remain compatible; those three profiles are active by default for existing installs.

## Scope clarification

The 75 entries are language/layout profiles, not 75 unrelated base languages. Some are distinct keyboard arrangements for the same language (for example QWERTY/QWERTZ, Dvorak, Colemak, and Persian variants). This distinction is explicit in the registry and prevents counting layout variants as separate language families.

## Deferred

- Advanced shaping/font packs for all scripts and missing-glyph handling are Phase 3.
- Full emoji catalogue behavior remains Phase 4.
- Swipe typing, predictions, clipboard, and other typing enhancements remain Phase 5.
- Tests, builds, and device verification are not part of this phase and remain in Phase 7.
